package com.felixbrucker.simklcalendar.receiver.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import timber.log.Timber
import com.felixbrucker.simklcalendar.data.database.daos.CalendarItemDao
import com.felixbrucker.simklcalendar.data.model.MediaStatus
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.repository.CalendarRepository
import com.felixbrucker.simklcalendar.data.repository.DownloadRepository
import com.felixbrucker.simklcalendar.data.repository.WatchHistoryRepository
import com.felixbrucker.simklcalendar.data.util.TorrentServiceHelper
import com.felixbrucker.simklcalendar.worker.AutoDownloadWorker
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NotificationActionReceiver: BroadcastReceiver() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Inject
    lateinit var calendarRepository: CalendarRepository

    @Inject
    lateinit var downloadRepository: DownloadRepository

    @Inject
    lateinit var watchHistoryRepository: WatchHistoryRepository

    @Inject
    lateinit var calendarItemDao: CalendarItemDao

    @Inject
    lateinit var torrentServiceHelper: TorrentServiceHelper

    @Inject
    lateinit var notificationManager: NotificationManager

    companion object {
        private const val TAG = "NotificationActionReceiver"
        const val ACTION_MARK_ITEM_WATCHED = "com.felixbrucker.simklcalendar.ACTION_MARK_ITEM_WATCHED"
        const val ACTION_MARK_SEASON_WATCHED = "com.felixbrucker.simklcalendar.ACTION_MARK_SEASON_WATCHED"
        const val ACTION_DOWNLOAD_ITEM = "com.felixbrucker.simklcalendar.ACTION_DOWNLOAD_ITEM"
        const val ACTION_DOWNLOAD_SEASON_MISSING_EPISODES =
            "com.felixbrucker.simklcalendar.ACTION_DOWNLOAD_SEASON_MISSING_EPISODES"
        const val ACTION_NOTIFICATION_DISMISSED =
            "com.felixbrucker.simklcalendar.ACTION_NOTIFICATION_DISMISSED"
        const val ACTION_TRENDING_NOTIFICATION_DISMISSED =
            "com.felixbrucker.simklcalendar.ACTION_TRENDING_NOTIFICATION_DISMISSED"
        const val EXTRA_ITEM_PRIMARY_KEY = "extra_item_primary_key"
        const val EXTRA_TRENDING_SIMKL_ID = "extra_trending_simkl_id"
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return

        when (intent.action) {
            ACTION_MARK_ITEM_WATCHED -> {
                handleMarkItemWatched(intent)
                return
            }

            ACTION_MARK_SEASON_WATCHED -> {
                handleMarkSeasonWatched(intent)
                return
            }

            ACTION_DOWNLOAD_ITEM -> {
                handleDownloadItem(intent)
                return
            }

            ACTION_DOWNLOAD_SEASON_MISSING_EPISODES -> {
                handleDownloadSeasonMissingEpisodes(intent, context)
                return
            }

            ACTION_NOTIFICATION_DISMISSED -> {
                handleNotificationDismissed(intent)
                return
            }

            ACTION_TRENDING_NOTIFICATION_DISMISSED -> {
                handleTrendingNotificationDismissed(intent)
                return
            }
        }
    }

    private fun handleMarkItemWatched(intent: Intent) {
        val itemPrimaryKey = intent.getStringExtra(EXTRA_ITEM_PRIMARY_KEY) ?: return
        Timber.tag(TAG).i("Handling mark item watched action for key=$itemPrimaryKey")

        val pendingResult = goAsync()
        scope.launch {
            try {
                val item = calendarItemDao.findItem(itemPrimaryKey) ?: return@launch

                notificationManager.updateNotification(
                    item = item,
                    loadingAction = ACTION_MARK_ITEM_WATCHED
                )

                val result = if (item.type == MediaType.MOVIE) {
                    watchHistoryRepository.markMovieWatched(simklId = item.simklId)
                } else {
                    watchHistoryRepository.markEpisodeWatched(
                        simklId = item.simklId,
                        season = item.season,
                        episodeNumber = item.episodeNumber ?: 1,
                        mediaType = item.type,
                    )
                }

                val err = result.exceptionOrNull()
                if (err != null) {
                    Timber.tag(TAG).e(err, "Error marking item as watched from notification action")
                    updateNotification(itemPrimaryKey)
                } else {
                    notificationManager.dismissNotification(item = item)
                }
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error marking episode as watched from notification action")
                updateNotification(itemPrimaryKey)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleMarkSeasonWatched(intent: Intent) {
        val itemPrimaryKey = intent.getStringExtra(EXTRA_ITEM_PRIMARY_KEY) ?: return
        Timber.tag(TAG).i("Handling mark season watched action for key=$itemPrimaryKey")

        val pendingResult = goAsync()
        scope.launch {
            try {
                val item = calendarItemDao.findItem(itemPrimaryKey) ?: return@launch

                notificationManager.updateNotification(
                    item = item,
                    loadingAction = ACTION_MARK_SEASON_WATCHED
                )

                val result = watchHistoryRepository.markSeasonWatched(
                    simklId = item.simklId,
                    season = item.season ?: 1,
                    mediaType = item.type,
                )

                val err = result.exceptionOrNull()
                if (err != null) {
                    Timber.tag(TAG).e(err, "Error marking season as watched from notification action")
                    updateNotification(itemPrimaryKey)
                } else {
                    notificationManager.dismissNotification(item = item)
                }
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error marking season as watched from notification action")
                updateNotification(itemPrimaryKey)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleDownloadItem(intent: Intent) {
        val itemPrimaryKey = intent.getStringExtra(EXTRA_ITEM_PRIMARY_KEY) ?: return
        Timber.tag(TAG).i("Handling download item action for key=$itemPrimaryKey")

        val pendingResult = goAsync()
        scope.launch {
            try {
                val item = calendarItemDao.findItem(itemPrimaryKey) ?: return@launch

                notificationManager.updateNotification(
                    item = item,
                    loadingAction = ACTION_DOWNLOAD_ITEM
                )

                // Trigger search and download
                try {
                    downloadRepository.searchAndDownloadItem(item)
                } finally {
                    torrentServiceHelper.unbind()
                }

                // Refetch again to reflect intermediate state change (WANTED -> DOWNLOADING / IGNORED)
                updateNotification(itemPrimaryKey)
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error starting download from notification action")
                updateNotification(itemPrimaryKey)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleNotificationDismissed(intent: Intent) {
        val itemPrimaryKey = intent.getStringExtra(EXTRA_ITEM_PRIMARY_KEY) ?: return
        Timber.tag(TAG).i("Handling notification dismissed action for key=$itemPrimaryKey")
        val pendingResult = goAsync()
        scope.launch {
            try {
                notificationManager.removeActiveNotification(itemPrimaryKey)
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error removing active notification on dismiss")
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleTrendingNotificationDismissed(intent: Intent) {
        val simklId = intent.getIntExtra(EXTRA_TRENDING_SIMKL_ID, -1)
        if (simklId == -1) return
        Timber.tag(TAG).i("Handling trending notification dismissed action for simklId=$simklId")
        val pendingResult = goAsync()
        scope.launch {
            try {
                notificationManager.removeActiveTrendingNotification(simklId)
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error removing active trending notification on dismiss")
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleDownloadSeasonMissingEpisodes(intent: Intent, context: Context) {
        val itemPrimaryKey = intent.getStringExtra(EXTRA_ITEM_PRIMARY_KEY) ?: return
        Timber.tag(TAG).i("Handling download season missing episodes action for key=$itemPrimaryKey")

        val pendingResult = goAsync()
        scope.launch {
            try {
                val item = calendarItemDao.findItem(itemPrimaryKey) ?: return@launch

                notificationManager.updateNotification(
                    item = item,
                    loadingAction = ACTION_DOWNLOAD_SEASON_MISSING_EPISODES
                )

                val season = item.season ?: 1

                val seasonItems = calendarItemDao.getItemsInSeasonOrRelatedItems(
                    simklId = item.simklId,
                    season = season
                )
                val ignoredItems = seasonItems.filter { it.mediaStatus == MediaStatus.IGNORED }

                for (ignored in ignoredItems) {
                    calendarRepository.updateMediaStatus(ignored.primaryKey, MediaStatus.WANTED)
                }

                // Update after all episodes are now at least WANTED
                updateNotification(
                    itemPrimaryKey,
                    loadingAction = ACTION_DOWNLOAD_SEASON_MISSING_EPISODES
                )

                // Trigger batch search and download for all WANTED items in the background, as this
                // can take longer than the 10-second limit for receivers. Updating the notification
                // is done in the repository.
                AutoDownloadWorker.enqueueImmediateSearch(context)
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error starting season download from notification action")
                updateNotification(itemPrimaryKey)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun updateNotification(itemPrimaryKey: String, loadingAction: String? = null) {
        val item = calendarItemDao.findItem(itemPrimaryKey) ?: return
        notificationManager.updateNotification(item = item, loadingAction = loadingAction)
    }
}
