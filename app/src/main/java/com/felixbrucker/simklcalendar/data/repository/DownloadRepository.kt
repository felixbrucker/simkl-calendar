package com.felixbrucker.simklcalendar.data.repository

import android.content.Context
import android.content.Intent
import com.felixbrucker.simklcalendar.data.database.daos.CalendarItemDao
import com.felixbrucker.simklcalendar.data.database.daos.ItemDownloadSettingsDao
import com.felixbrucker.simklcalendar.data.database.daos.WatchlistDao
import com.felixbrucker.simklcalendar.data.database.entities.CalendarItemWithWatchlist
import com.felixbrucker.simklcalendar.data.database.entities.ItemDownloadSettings
import com.felixbrucker.simklcalendar.data.model.MediaStatus
import com.felixbrucker.simklcalendar.data.network.TorrentSearchManager
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadRepository
import com.felixbrucker.simklcalendar.data.util.DirectoryUtils
import com.felixbrucker.simklcalendar.data.util.TorrentServiceHelper
import com.felixbrucker.simklcalendar.extensions.formatBytes
import com.felixbrucker.simklcalendar.data.util.formattedAutoDownloadLabel
import com.felixbrucker.simklcalendar.extensions.destinationSubdirectory
import com.felixbrucker.simklcalendar.receiver.download.DownloadCompletedReceiver
import com.felixbrucker.simklcalendar.receiver.notification.NotificationManager
import com.felixbrucker.torrent_search_api.SearchResultItem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@Suppress("TooManyFunctions")
@Singleton
class DownloadRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val calendarDao: CalendarItemDao,
    private val watchlistDao: WatchlistDao,
    private val itemDownloadSettingsDao: ItemDownloadSettingsDao,
    private val torrentSearchManager: TorrentSearchManager,
    private val torrentServiceHelper: TorrentServiceHelper,
    private val notificationManager: NotificationManager,
    private val storageManager: StorageManager,
    private val autoDownloadRepository: AutoDownloadRepository,
) {
    private val _downloadSubdirectories = MutableStateFlow<List<String>>(emptyList())
    val downloadSubdirectories: StateFlow<List<String>> = _downloadSubdirectories.asStateFlow()

    fun refreshDownloadSubdirectories() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                _downloadSubdirectories.value = DirectoryUtils.getDownloadSubdirectories()
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Could not load download subdirectories")
            }
        }
    }

    suspend fun saveItemDownloadSettings(settings: ItemDownloadSettings) = withContext(Dispatchers.IO) {
        itemDownloadSettingsDao.insertOrUpdate(settings)
    }

    fun getItemDownloadSettingsFlow(simklId: Int): Flow<ItemDownloadSettings?> {
        return itemDownloadSettingsDao.getSettingsFlow(simklId)
    }

    suspend fun detectTorrents(
        simklId: Int,
        customTitle: String,
    ): List<SearchResultItem> = withContext(Dispatchers.IO) {
        torrentSearchManager.detectTorrents(simklId, customTitle)
    }

    suspend fun search(
        item: CalendarItemWithWatchlist,
        customTitle: String? = null,
    ): List<SearchResultItem> = withContext(Dispatchers.IO) {
        torrentSearchManager.search(item, customTitle)
    }

    suspend fun searchSeason(
        simklId: Int,
        season: Int,
        customTitle: String? = null,
    ): List<SearchResultItem> = withContext(Dispatchers.IO) {
        torrentSearchManager.searchSeason(simklId, season, customTitle)
    }

    suspend fun downloadItemResult(
        item: CalendarItemWithWatchlist,
        resultItem: SearchResultItem
    ): Result<String> = withContext(Dispatchers.IO) {
        if (storageManager.isSpaceBelowThresholdAfterDownload(resultItem.sizeInBytes)) {
            Timber.tag(TAG).w("Downloading '${resultItem.name}' (${resultItem.sizeInBytes.formatBytes()}) would drop free space below retain limit. Skipping download.")
            return@withContext Result.failure(Exception("Free space below retained limit."))
        }

        if (item.mediaStatus != MediaStatus.WANTED) {
            calendarDao.updateMediaStatus(item.primaryKey, MediaStatus.WANTED)
        }

        val autoDownloadPreferences = autoDownloadRepository.preferencesFlow.first()
        val completionUri = generateCompletionIntentUri(item.primaryKey)
        val result = torrentServiceHelper.addTorrent(
            uri = resultItem.uri.toString(),
            name = resultItem.name,
            destinationSubdirectory = item.destinationSubdirectory(autoDownloadPreferences),
            createSubfolderByName = false,
            notifyOnCompletion = true,
            fileSelectionMode = "BIGGEST",
            onCompletionIntentUri = completionUri,
        )

        result.onSuccess { taskId ->
            calendarDao.updateDownloadTaskId(item.primaryKey, taskId, MediaStatus.DOWNLOADING, resultItem.sizeInBytes)
        }

        result
    }

    suspend fun downloadSeasonResult(
        simklId: Int,
        season: Int,
        resultItem: SearchResultItem
    ): Result<String> = withContext(Dispatchers.IO) {
        if (storageManager.isSpaceBelowThresholdAfterDownload(resultItem.sizeInBytes)) {
            Timber.tag(TAG).w("Downloading '${resultItem.name}' (${resultItem.sizeInBytes.formatBytes()}) would drop free space below retain limit. Skipping season download.")
            return@withContext Result.failure(Exception("Free space below retained limit."))
        }

        val watchlistItem = watchlistDao.getItem(simklId)
            ?: return@withContext Result.failure(Exception("Watchlist item not found for simklId $simklId"))
        val autoDownloadPreferences = autoDownloadRepository.preferencesFlow.first()
        val itemSettings = itemDownloadSettingsDao.getSettings(simklId)
        val destinationSubdirectory = watchlistItem.destinationSubdirectory(itemSettings, autoDownloadPreferences)
        val completionUri = generateSeasonCompletionIntentUri(simklId, season)

        val result = torrentServiceHelper.addTorrent(
            uri = resultItem.uri.toString(),
            name = resultItem.name,
            destinationSubdirectory = destinationSubdirectory,
            createSubfolderByName = false,
            notifyOnCompletion = true,
            fileSelectionMode = "ALL",
            onCompletionIntentUri = completionUri,
        )

        result.onSuccess { taskId ->
            calendarDao.updateSeasonDownloadTaskId(simklId, season, taskId, MediaStatus.DOWNLOADING, resultItem.sizeInBytes)
        }

        result
    }

    suspend fun searchAndDownloadItem(
        item: CalendarItemWithWatchlist
    ): Result<String> = withContext(Dispatchers.IO) {
        // 1. Set status to WANTED (if not already)
        if (item.mediaStatus != MediaStatus.WANTED) {
            calendarDao.updateMediaStatus(item.primaryKey, MediaStatus.WANTED)
        }

        if (storageManager.isBelowRetainSpace()) {
            Timber.tag(TAG).w("Free space below retained limit. Skipping auto-download batch.")
            return@withContext Result.failure(Exception("Free space below retained limit."))
        }

        // 2. Search torrents
        val results = try {
            torrentSearchManager.search(item)
        } catch (e: Exception) {
            return@withContext Result.failure(e)
        }

        if (results.isEmpty()) {
            return@withContext Result.failure(Exception("No torrent results found for this episode."))
        }

        // 3. Select first result and start download
        downloadItemResult(item, results.first())
    }

    suspend fun searchAndDownloadWantedItems(
        withDelay: Duration = 50.milliseconds,
        onProgress: (current: Int, total: Int, itemTitle: String, success: Boolean) -> Unit = { _, _, _, _ -> }
    ) = withContext(Dispatchers.IO) {
        if (storageManager.isBelowRetainSpace()) {
            Timber.tag(TAG).w("Free space below retained limit. Skipping auto-download batch.")
            return@withContext
        }

        val wantedItems = calendarDao.getWantedCalendarItems().first()

        if (wantedItems.isEmpty()) return@withContext

        wantedItems.forEachIndexed { index, item ->
            val result = searchAndDownloadItem(item)

            onProgress(index + 1, wantedItems.size, item.formattedAutoDownloadLabel, result.isSuccess)

            // Update the notification for this item, if it has one
            val updatedItem = calendarDao.findItem(item.primaryKey) ?: return@forEachIndexed
            notificationManager.updateNotification(item = updatedItem)

            delay(withDelay) // Artificial delay to prevent flicker and show progress
        }
    }

    private fun generateCompletionIntentUri(primaryKey: String): String {
        val intent = Intent(DownloadCompletedReceiver.ACTION_DOWNLOAD_COMPLETED).apply {
            setClassName(context.packageName, DownloadCompletedReceiver::class.java.name)
            putExtra(DownloadCompletedReceiver.EXTRA_ITEM_PRIMARY_KEY, primaryKey)
        }
        return intent.toUri(Intent.URI_INTENT_SCHEME)
    }

    private fun generateSeasonCompletionIntentUri(simklId: Int, season: Int): String {
        val intent = Intent(DownloadCompletedReceiver.ACTION_SEASON_DOWNLOAD_COMPLETED).apply {
            setClassName(context.packageName, DownloadCompletedReceiver::class.java.name)
            putExtra(DownloadCompletedReceiver.EXTRA_SIMKL_ID, simklId)
            putExtra(DownloadCompletedReceiver.EXTRA_SEASON, season)
        }
        return intent.toUri(Intent.URI_INTENT_SCHEME)
    }

    companion object {
        private const val TAG = "DownloadRepository"
    }
}
