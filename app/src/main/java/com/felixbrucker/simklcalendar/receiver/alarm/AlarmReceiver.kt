package com.felixbrucker.simklcalendar.receiver.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.felixbrucker.simklcalendar.data.database.daos.CalendarItemDao
import com.felixbrucker.simklcalendar.data.database.daos.ItemDownloadSettingsDao
import com.felixbrucker.simklcalendar.data.database.daos.NotificationSettingDao
import com.felixbrucker.simklcalendar.data.database.entities.CalendarItemWithWatchlist
import com.felixbrucker.simklcalendar.data.preferences.NotificationRepository
import com.felixbrucker.simklcalendar.data.model.MediaStatus
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.model.MovieReleaseType
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadRepository
import com.felixbrucker.simklcalendar.data.repository.CalendarRepository
import com.felixbrucker.simklcalendar.data.repository.DownloadRepository
import com.felixbrucker.simklcalendar.data.util.TorrentServiceHelper
import com.felixbrucker.simklcalendar.receiver.notification.NotificationManager
import com.felixbrucker.simklcalendar.worker.AutoDownloadWorker
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import timber.log.Timber
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmReceiver: BroadcastReceiver() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Inject
    lateinit var calendarRepository: CalendarRepository

    @Inject
    lateinit var downloadRepository: DownloadRepository

    @Inject
    lateinit var calendarItemDao: CalendarItemDao

    @Inject
    lateinit var notificationSettingDao: NotificationSettingDao

    @Inject
    lateinit var itemDownloadSettingsDao: ItemDownloadSettingsDao

    @Inject
    lateinit var autoDownloadRepo: AutoDownloadRepository

    @Inject
    lateinit var notificationRepo: NotificationRepository

    @Inject
    lateinit var torrentServiceHelper: TorrentServiceHelper

    @Inject
    lateinit var notificationManager: NotificationManager

    companion object {
        private const val TAG = "AlarmReceiver"
        const val EXTRA_ITEM_PRIMARY_KEY = "extra_item_primary_key"
        const val ACTION_ITEM_AIRED_ALARM = "com.felixbrucker.simklcalendar.ACTION_ITEM_AIRED_ALARM"
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        if (intent.action != ACTION_ITEM_AIRED_ALARM) {
            return
        }
        val itemPrimaryKey = intent.getStringExtra(EXTRA_ITEM_PRIMARY_KEY) ?: return

        val pendingResult = goAsync()
        scope.launch {
            try {
                onItemAired(itemPrimaryKey, context)
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error processing item aired alarm for key=$itemPrimaryKey")
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun onItemAired(itemPrimaryKey: String, context: Context) {
        var item = calendarItemDao.findItem(itemPrimaryKey)
        if (item == null) {
            Timber.tag(TAG).w("Item for key=$itemPrimaryKey not found in database")
            return
        }
        val tags = buildList {
            if (item.season != null) add("season=${item.season}")
            if (item.episodeNumber != null) add("episode=${item.episodeNumber}")
        }.joinToString(", ")
        val tagsLine = if (tags.isBlank()) "" else " ($tags)"

        Timber.tag(TAG).i("Processing item aired for '${item.title}'$tagsLine (key=$itemPrimaryKey)")

        // First, ensure the item's media status is correctly set after it aired
        calendarRepository.updateItemAiredStatus(item)

        // Second, check if this is a season finale and whether all items in the season should be
        // marked as wanted
        val calendarItem = item.calendarItem
        if (calendarItem.isSeasonFinale && calendarItem.season != null && item.type != MediaType.MOVIE) {
            val autoDownloadPrefs = autoDownloadRepo.preferencesFlow.first()
            val isDownloadSeasonUnwatchedEnabled = item.isDownloadSeasonUnwatchedEnabled(autoDownloadPrefs)
            if (isDownloadSeasonUnwatchedEnabled) {
                Timber.tag(TAG).i("Season finale aired for '${item.title}'$tagsLine, marking unwatched episodes as WANTED")
                val unwatchedItems = calendarItemDao.getUnwatchedDownloadableSeasonItems(
                    simklId = item.simklId,
                    season = calendarItem.season
                )
                unwatchedItems.forEach { item ->
                    calendarItemDao.updateMediaStatus(item.primaryKey, MediaStatus.WANTED)
                }
            }
        }

        // Refetch for status change
        item = calendarItemDao.findItem(itemPrimaryKey) ?: return

        // Third, check if we should post a notification for this item
        val shouldPostNotification = shouldPostNotificationForItem(item)
        if (shouldPostNotification) {
            Timber.tag(TAG).i("Posting notification for '${item.title}'$tagsLine")
            notificationManager.showNotification(item)
            calendarItemDao.markItemAsNotified(itemPrimaryKey)
        } else {
            Timber.tag(TAG).d("Skipping notification for '${item.title}'$tagsLine based on user preferences or notification state")
        }

        // Lastly, trigger batch search and download for all WANTED items in the background, as this
        // can take longer than the 10-second limit for receivers. Updating the notification
        // is done in the repository.
        if (item.mediaStatus == MediaStatus.WANTED) {
            AutoDownloadWorker.enqueueImmediateSearch(context)
        } else {
            Timber.tag(TAG).v("Skipping immediate search for '${item.title}'$tagsLine as item is in state ${item.mediaStatus}")
        }
    }

    private suspend fun shouldPostNotificationForItem(item: CalendarItemWithWatchlist): Boolean {
        if (item.isNotified) {
            return false
        }

        val setting = notificationSettingDao.getSettingForSimklId(item.simklId)
            ?: notificationRepo.preferencesFlow.first().toDefaultNotificationSettings().makeNotificationSettings(item)

        return when {
            item.type == MediaType.MOVIE -> if (item.movieReleaseType == MovieReleaseType.THEATER) {
                setting.notifyEveryEpisode
            } else {
                setting.notifyAiredLastEpisode
            }
            item.isSeasonFinale -> setting.notifyAiredLastEpisode || setting.notifyEveryEpisode
            else -> setting.notifyEveryEpisode
        }
    }
}
