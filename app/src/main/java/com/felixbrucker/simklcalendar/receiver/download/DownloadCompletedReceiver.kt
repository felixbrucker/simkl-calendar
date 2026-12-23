package com.felixbrucker.simklcalendar.receiver.download

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.felixbrucker.simklcalendar.data.database.daos.CalendarItemDao
import com.felixbrucker.simklcalendar.data.database.daos.ItemDownloadSettingsDao
import com.felixbrucker.simklcalendar.data.database.daos.WatchlistDao
import com.felixbrucker.simklcalendar.data.database.entities.CalendarItemWithWatchlist
import com.felixbrucker.simklcalendar.data.model.MediaStatus
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadRepository
import com.felixbrucker.simklcalendar.data.repository.CalendarRepository
import com.felixbrucker.simklcalendar.data.repository.PersistentNotificationRepository
import com.felixbrucker.simklcalendar.data.util.Keyword
import com.felixbrucker.simklcalendar.data.util.MediaFilenameFormatter
import com.felixbrucker.simklcalendar.data.util.MediaFilenameParser
import com.felixbrucker.simklcalendar.data.util.contains
import com.felixbrucker.simklcalendar.receiver.notification.NotificationManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class DownloadCompletedReceiver: BroadcastReceiver() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Inject
    lateinit var calendarRepository: CalendarRepository

    @Inject
    lateinit var calendarItemDao: CalendarItemDao

    @Inject
    lateinit var watchlistDao: WatchlistDao

    @Inject
    lateinit var itemDownloadSettingsDao: ItemDownloadSettingsDao

    @Inject
    lateinit var notificationManager: NotificationManager

    @Inject
    lateinit var autoDownloadRepository: AutoDownloadRepository

    @Inject
    lateinit var persistentNotificationRepository: PersistentNotificationRepository

    companion object {
        private const val TAG = "DownloadCompletedReceiver"
        const val ACTION_DOWNLOAD_COMPLETED = "com.felixbrucker.simklcalendar.ACTION_DOWNLOAD_COMPLETED"
        const val ACTION_SEASON_DOWNLOAD_COMPLETED = "com.felixbrucker.simklcalendar.ACTION_SEASON_DOWNLOAD_COMPLETED"
        const val EXTRA_ITEM_PRIMARY_KEY = "extra_item_primary_key"
        const val EXTRA_SIMKL_ID = "extra_simkl_id"
        const val EXTRA_SEASON = "extra_season"
        const val EXTRA_FILE_PATHS = "EXTRA_FILE_PATHS"
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return

        when (intent.action) {
            ACTION_DOWNLOAD_COMPLETED -> handleSingleDownloadCompleted(intent)
            ACTION_SEASON_DOWNLOAD_COMPLETED -> handleSeasonDownloadCompleted(intent)
        }
    }

    private fun handleSingleDownloadCompleted(intent: Intent) {
        val itemPrimaryKey = intent.getStringExtra(EXTRA_ITEM_PRIMARY_KEY) ?: return
        val firstFilePath = intent.getStringArrayListExtra(EXTRA_FILE_PATHS)?.firstOrNull()

        val pendingResult = goAsync()
        scope.launch {
            try {
                var item = calendarItemDao.findItem(itemPrimaryKey)
                val processedFilePath = if (item != null && !firstFilePath.isNullOrBlank()) {
                    processCompletedFile(firstFilePath, item)
                } else {
                    firstFilePath
                }

                calendarRepository.updateDownloadCompleted(
                    itemPrimaryKey,
                    null,
                    MediaStatus.DOWNLOADED,
                    processedFilePath
                )
                Timber.tag(TAG).i(
                    "Updated item $itemPrimaryKey to DOWNLOADED status, " +
                        "cleared taskId, and persisted filePath=$processedFilePath"
                )

                item = calendarItemDao.findItem(itemPrimaryKey) ?: return@launch

                // Update notification for the item that was just downloaded (if active)
                notificationManager.updateNotification(item)

                // If it's a TV show/anime episode, also check if there's an active season finale
                // notification that needs updating to reflect the new aggregate download status.
                val season = item.season
                if (season != null) {
                    val finaleItem = calendarItemDao.getSeasonFinaleItem(item.simklId, season)
                    if (finaleItem != null && finaleItem.primaryKey != item.primaryKey) {
                        notificationManager.updateNotification(finaleItem)
                    }
                }
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error handling download completion for item $itemPrimaryKey")
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleSeasonDownloadCompleted(intent: Intent) {
        val simklId = intent.getIntExtra(EXTRA_SIMKL_ID, 0)
        val season = intent.getIntExtra(EXTRA_SEASON, 0)
        val filePaths = intent.getStringArrayListExtra(EXTRA_FILE_PATHS) ?: emptyList<String>()

        val pendingResult = goAsync()
        scope.launch {
            try {
                val watchlistItem = watchlistDao.getItem(simklId)
                require(watchlistItem != null) { "Watchlist item not found for simklId $simklId" }
                val seasonItems = calendarItemDao.getSeasonItems(simklId, season)
                val settings = itemDownloadSettingsDao.getSettings(simklId)
                val seasonWithAnimeSeason = watchlistItem.animeSeason ?: season

                for (item in seasonItems) {
                    val keyword = Keyword.makeEpisodeVariant(
                        season = seasonWithAnimeSeason,
                        episode = item.episodeNumber ?: 1,
                        mediaType = watchlistItem.type,
                        settings = settings
                    )
                    val matchingFilePath = filePaths.firstOrNull {
                        File(it).name.contains(keyword)
                    }

                    val processedFilePath = if (matchingFilePath != null) {
                        processCompletedFile(matchingFilePath, item)
                    } else {
                        matchingFilePath
                    }

                    calendarRepository.updateDownloadCompleted(
                        item.primaryKey,
                        null,
                        MediaStatus.DOWNLOADED,
                        processedFilePath
                    )
                    Timber.tag(TAG).i(
                        "Updated item %s to DOWNLOADED status, filePath=%s",
                        item.primaryKey,
                        processedFilePath
                    )

                    val updatedItem = calendarItemDao.findItem(item.primaryKey) ?: item
                    notificationManager.updateNotification(updatedItem)

                    val itemSeason = updatedItem.season
                    if (itemSeason != null) {
                        val finaleItem = calendarItemDao.getSeasonFinaleItem(updatedItem.simklId, itemSeason)
                        if (finaleItem != null && finaleItem.primaryKey != updatedItem.primaryKey) {
                            notificationManager.updateNotification(finaleItem)
                        }
                    }
                }
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error handling download completion for simkl_id=$simklId season=$season")
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun processCompletedFile(
        filePath: String,
        item: CalendarItemWithWatchlist
    ): String {
        val autoDownloadPreferences = autoDownloadRepository.preferencesFlow.first()
        if (!autoDownloadPreferences.enablePostProcessing) {
            return filePath
        }

        val file = File(filePath)
        val rawName = file.name
        Timber.tag(TAG).d("Post-processing completed file '$rawName' for item '${item.title}'")
        val metadata = MediaFilenameParser.parse(rawName)
        val mediaType = item.type
        val (template, useDots) = when (mediaType) {
            MediaType.ANIME -> Pair(autoDownloadPreferences.filenameTemplateAnime, autoDownloadPreferences.useDotsInsteadOfSpacesAnime)
            MediaType.TV -> Pair(autoDownloadPreferences.filenameTemplateTv, autoDownloadPreferences.useDotsInsteadOfSpacesTv)
            MediaType.MOVIE -> Pair(autoDownloadPreferences.filenameTemplateMovie, autoDownloadPreferences.useDotsInsteadOfSpacesMovie)
        }

        val yearFromDate = item.date.atZone(ZoneId.systemDefault()).year
        val expectedSeason = item.animeSeason ?: item.season
        val expectedEpisode = item.episodeNumber
        val foundSeason = metadata.season
        val foundEpisode = metadata.episodeNumber

        val formattedFilename = MediaFilenameFormatter.formatCompletedFilename(
            template = template,
            metadata = metadata,
            mediaType = mediaType,
            useDotsInsteadOfSpaces = useDots,
            dbTitle = item.title,
            dbTitleRomaji = item.titleRomaji,
            dbSeason = expectedSeason,
            dbEpisodeNumber = expectedEpisode,
            dbEpisodeTitle = item.episodeTitle,
            dbYear = yearFromDate
        )

        val isSeasonMismatch = foundSeason != null && expectedSeason != null && foundSeason != expectedSeason
        val isEpisodeMismatch = foundEpisode != null && expectedEpisode != null && foundEpisode != expectedEpisode

        if (isSeasonMismatch || isEpisodeMismatch) {
            val subtitle = if (isSeasonMismatch && isEpisodeMismatch) {
                "Season/Episode Mismatch"
            } else if (isSeasonMismatch) {
                "Season Mismatch"
            } else {
                "Episode Mismatch"
            }

            val expectedStr = if (expectedSeason != null && expectedEpisode != null) {
                String.format(Locale.US, "S%02dE%02d", expectedSeason, expectedEpisode)
            } else if (expectedEpisode != null) {
                String.format(Locale.US, "E%02d", expectedEpisode)
            } else {
                "Season $expectedSeason"
            }

            val foundStr = if (foundSeason != null && foundEpisode != null) {
                String.format(Locale.US, "S%02dE%02d", foundSeason, foundEpisode)
            } else if (foundEpisode != null) {
                String.format(Locale.US, "E%02d", foundEpisode)
            } else {
                "Season $foundSeason"
            }

            val message = "Item: ${item.title}\nExpected: $expectedStr, Found: $foundStr\nOriginal: $rawName\nProcessed: $formattedFilename"

            persistentNotificationRepository.addNotification(
                title = "Error during post-processing",
                subtitle = subtitle,
                message = message,
            )
        }

        if (formattedFilename != rawName && file.exists()) {
            val parent = file.parentFile
            val newFile = if (parent != null) File(parent, formattedFilename) else File(formattedFilename)
            if (file.renameTo(newFile)) {
                Timber.tag(TAG).d("Post-processing renamed file '$rawName' to '$formattedFilename'")
                return newFile.absolutePath
            } else {
                Timber.tag(TAG).w("Failed to rename post-processed file '$rawName' to '$formattedFilename'")
            }
        }

        return filePath
    }
}
