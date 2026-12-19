package com.felixbrucker.simklcalendar.data.repository

import android.content.Context
import android.os.Environment
import android.os.StatFs
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.felixbrucker.simklcalendar.data.database.AppDatabase
import com.felixbrucker.simklcalendar.data.database.daos.CalendarItemDao
import com.felixbrucker.simklcalendar.data.database.daos.MediaItemDao
import com.felixbrucker.simklcalendar.data.model.SizeUnit
import com.felixbrucker.simklcalendar.data.preferences.StoragePreferences
import com.felixbrucker.simklcalendar.data.preferences.StorageRepository
import com.felixbrucker.simklcalendar.data.util.TorrentServiceHelper
import com.felixbrucker.simklcalendar.di.ApplicationScope
import com.felixbrucker.simklcalendar.extensions.pollWhile
import com.felixbrucker.simklcalendar.worker.AutoDownloadWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

data class StorageItemMetrics(
    val sizeBytes: Long,
    val itemCount: Int,
    val remainingSizeBytes: Long = sizeBytes
)

data class StorageCategoryMetrics(
    val totalDeviceBytes: Long,
    val freeDeviceBytes: Long,
    val otherUsedBytes: Long,
    val simklTotalBytes: Long,
    val imageCache: StorageItemMetrics,
    val mediaItemCache: StorageItemMetrics,
    val downloads: StorageItemMetrics,
    val inProgressDownloads: StorageItemMetrics
)

@Singleton
class StorageManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val storageRepo: StorageRepository,
    private val mediaItemDao: MediaItemDao,
    private val calendarDao: CalendarItemDao,
    private val torrentServiceHelper: TorrentServiceHelper,
    private val appDatabase: AppDatabase,
    @ApplicationScope private val appScope: CoroutineScope
) {
    companion object {
        private const val TAG = "StorageManager"
        private const val AVERAGE_MEDIA_ITEM_BYTES = 10 * 1024L
    }

    val preferencesFlow: Flow<StoragePreferences> = storageRepo.preferencesFlow

    suspend fun setRetainFreeSpace(value: Double, unit: SizeUnit) {
        storageRepo.setRetainFreeSpace(value, unit)
    }

    private val _isBelowRetainSpaceFlow = MutableStateFlow(false)
    val isBelowRetainSpaceFlow: StateFlow<Boolean> = _isBelowRetainSpaceFlow.asStateFlow()

    init {
        refreshStorageStatus()
        startStorageStatusRefreshFlow()
    }

    // Trigger a refresh when a download finished, a downloaded file gets removed and every 30
    // seconds while there are active downloads running.
    private fun startStorageStatusRefreshFlow() {
        appScope.launch(Dispatchers.IO) {
            combine(
                calendarDao.getDownloadingCalendarItemsFlow()
                    .map { it.isNotEmpty() }
                    .distinctUntilChanged(),
                calendarDao.getNumberOfDownloadedItemsFlow()
                    .distinctUntilChanged()
            ) { hasDownloadingItems, numberOfDownloadedItems ->
                Pair(hasDownloadingItems, numberOfDownloadedItems)
            }
                .distinctUntilChanged()
                .pollWhile(30.seconds) { (hasDownloadingItems, _) -> hasDownloadingItems }
                .collect { refreshStorageStatus() }
        }
    }

    fun refreshStorageStatus() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val below = isBelowRetainSpace()
                val wasBelow = _isBelowRetainSpaceFlow.value
                _isBelowRetainSpaceFlow.value = below

                if (wasBelow && !below) {
                    val wantedItems = calendarDao.getWantedCalendarItems().first()
                    if (wantedItems.isNotEmpty()) {
                        Timber.tag(TAG).i("Space recovered above retain threshold. Triggering auto-download search.")
                        AutoDownloadWorker.enqueueImmediateSearch(context)
                    }
                }
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error refreshing storage status")
            }
        }
    }

    suspend fun isBelowRetainSpace(): Boolean = withContext(Dispatchers.IO) {
        val prefs = storageRepo.preferencesFlow.first()
        getEffectiveFreeSizeBytes() < prefs.retainFreeSizeBytes
    }

    suspend fun isSpaceBelowThresholdAfterDownload(torrentSizeBytes: Long): Boolean = withContext(Dispatchers.IO) {
        val prefs = storageRepo.preferencesFlow.first()
        (getEffectiveFreeSizeBytes() - torrentSizeBytes) < prefs.retainFreeSizeBytes
    }

    suspend fun calculateStorageMetrics(): StorageCategoryMetrics = withContext(Dispatchers.IO) {
        val totalDeviceBytes = getLiveTotalSizeBytes()
        val freeDeviceBytes = getLiveFreeSizeBytes()

        val imageCacheMetrics = calculateImageCacheMetrics()
        val mediaItemMetrics = calculateMediaItemCacheMetrics()
        val downloadsMetrics = calculateDownloadsMetrics()
        val inProgressDownloadsMetrics = calculateInProgressDownloadsMetrics()

        val simklTotalBytes = imageCacheMetrics.sizeBytes + mediaItemMetrics.sizeBytes + downloadsMetrics.sizeBytes + inProgressDownloadsMetrics.sizeBytes
        val usedDeviceBytes = (totalDeviceBytes - freeDeviceBytes).coerceAtLeast(0L)
        val otherUsedBytes = (usedDeviceBytes - simklTotalBytes).coerceAtLeast(0L)

        StorageCategoryMetrics(
            totalDeviceBytes = totalDeviceBytes,
            freeDeviceBytes = freeDeviceBytes,
            otherUsedBytes = otherUsedBytes,
            simklTotalBytes = simklTotalBytes,
            imageCache = imageCacheMetrics,
            mediaItemCache = mediaItemMetrics,
            downloads = downloadsMetrics,
            inProgressDownloads = inProgressDownloadsMetrics
        )
    }

    @OptIn(ExperimentalCoilApi::class)
    suspend fun clearImageCache(): Unit = withContext(Dispatchers.IO) {
        try {
            val imageCacheDir = File(context.cacheDir, "image_cache")
            if (imageCacheDir.exists()) {
                imageCacheDir.deleteRecursively()
            }
            try {
                Coil.imageLoader(context).diskCache?.clear()
            } catch (_: Exception) {}
            Timber.tag(TAG).i("Image cache cleared successfully")
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error clearing image cache")
        }
        refreshStorageStatus()
    }

    suspend fun clearMediaItemCache(): Unit = withContext(Dispatchers.IO) {
        try {
            mediaItemDao.deleteAllMediaItems()
            try {
                appDatabase.openHelper.writableDatabase.execSQL("VACUUM")
            } catch (_: Exception) {}
            Timber.tag(TAG).i("Media item cache cleared successfully")
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error clearing media item cache")
        }
        refreshStorageStatus()
    }

    suspend fun clearAllCaches(): Unit = withContext(Dispatchers.IO) {
        clearImageCache()
        clearMediaItemCache()
    }

    private fun getLiveFreeSizeBytes(): Long {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            stat.availableBytes
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error reading live free space")
            0L
        }
    }

    private fun getLiveTotalSizeBytes(): Long {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            stat.totalBytes
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error reading live total space")
            0L
        }
    }

    private suspend fun getInProgressDownloadSizeBytes(): Long = withContext(Dispatchers.IO) {
        try {
            val downloadsMap = torrentServiceHelper.downloads.value
            downloadsMap.values.sumOf { dl ->
                dl.totalBytes.coerceAtLeast(0L)
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error calculating in-progress download size")
            0L
        }
    }

    private suspend fun getEffectiveFreeSizeBytes(): Long = withContext(Dispatchers.IO) {
        (getLiveFreeSizeBytes() - getInProgressDownloadSizeBytes()).coerceAtLeast(0L)
    }

    private fun calculateImageCacheMetrics(): StorageItemMetrics {
        var totalSize = 0L
        var itemCount = 0
        try {
            val imageCacheDir = File(context.cacheDir, "image_cache")
            if (imageCacheDir.exists() && imageCacheDir.isDirectory) {
                imageCacheDir.walkTopDown().filter { it.isFile }.forEach { file ->
                    totalSize += file.length()
                    itemCount++
                }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error calculating image cache metrics")
        }
        return StorageItemMetrics(totalSize, itemCount)
    }

    private suspend fun calculateMediaItemCacheMetrics(): StorageItemMetrics {
        var totalSize = 0L
        var itemCount = 0
        try {
            itemCount = mediaItemDao.getMediaItemCount()
            totalSize = itemCount * AVERAGE_MEDIA_ITEM_BYTES
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error calculating media item cache metrics")
        }
        return StorageItemMetrics(totalSize, itemCount)
    }

    private suspend fun calculateDownloadsMetrics(): StorageItemMetrics {
        var totalSize = 0L
        var itemCount = 0
        val missingKeys = mutableListOf<String>()
        val missingPaths = mutableListOf<String>()
        try {
            val itemsWithFilePath = calendarDao.getDownloadedItemFilePaths()
            for (item in itemsWithFilePath) {
                val file = File(item.filePath)
                if (file.exists() && file.isFile) {
                    totalSize += file.length()
                    itemCount++
                } else {
                    missingKeys.add(item.primaryKey)
                    missingPaths.add(item.filePath)
                }
            }
            if (missingKeys.isNotEmpty()) {
                calendarDao.clearFilePaths(missingKeys)
                Timber.tag(TAG).i("Unset ${missingKeys.size} stale filePaths where files no longer exist: $missingPaths")
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error calculating downloads metrics")
        }
        return StorageItemMetrics(totalSize, itemCount)
    }

    private fun calculateInProgressDownloadsMetrics(): StorageItemMetrics {
        var totalSize = 0L
        var remainingSize = 0L
        var itemCount = 0
        try {
            val inProgressDownloads = torrentServiceHelper.downloads.value.values
            for (dl in inProgressDownloads) {
                val dlTotal = dl.totalBytes.coerceAtLeast(0L)
                val dlRemaining = (dl.totalBytes - dl.bytesDownloaded).coerceAtLeast(0L)
                if (dlTotal > 0L) {
                    totalSize += dlTotal
                    remainingSize += dlRemaining
                    itemCount++
                }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error calculating in-progress downloads metrics")
        }
        return StorageItemMetrics(sizeBytes = totalSize, itemCount = itemCount, remainingSizeBytes = remainingSize)
    }
}
