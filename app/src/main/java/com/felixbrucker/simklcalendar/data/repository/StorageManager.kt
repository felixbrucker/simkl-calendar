package com.felixbrucker.simklcalendar.data.repository

import android.content.Context
import android.os.Environment
import android.os.StatFs
import androidx.compose.runtime.Immutable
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

data class DeviceStorageInfo(
    val freeBytes: Long = 0L,
    val totalBytes: Long = 0L,
) {
    fun toStorageState(): StorageStateDto {
        return StorageStateDto(
            freeBytes = freeBytes,
            totalBytes = totalBytes,
        )
    }
}

data class StorageStateDto(
    val freeBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val retainFreeSizeBytes: Long = 0L,
    val pendingDownloadsSizeBytes: Long = 0L,
) {
    val effectiveFreeSizeBytes: Long
        get() = (freeBytes - pendingDownloadsSizeBytes).coerceAtLeast(0L)

    val isBelowRetainSpace: Boolean
        get() = effectiveFreeSizeBytes < retainFreeSizeBytes

    val isNearRetainSpace: Boolean
        get() = effectiveFreeSizeBytes < retainFreeSizeBytes + STORAGE_WARNING_BUFFER_BYTES

    fun isSpaceBelowThresholdAfterDownload(torrentSizeBytes: Long): Boolean {
        return (effectiveFreeSizeBytes - torrentSizeBytes) < retainFreeSizeBytes
    }

    companion object {
        private val STORAGE_WARNING_BUFFER_BYTES = 2L * SizeUnit.GB.bytesMultiplier
    }
}

@Immutable
data class StorageItemMetrics(
    val sizeBytes: Long,
    val itemCount: Int,
)

@Immutable
data class InProgressDownloadsMetrics(
    val sizeBytes: Long,
    val itemCount: Int,
    val totalItemCount: Int,
    val remainingSizeBytes: Long,
    val downloadSpeed: Long = 0L,
) {
    val downloadedBytes: Long get() {
        return (sizeBytes - remainingSizeBytes).coerceAtLeast(0L)
    }
}

@Immutable
data class ActiveDownloadProgressMetrics(
    val inProgressDownloads: InProgressDownloadsMetrics,
    val pendingDownloadsSizeBytes: Long,
)

@Immutable
data class StorageCategoryMetrics(
    val totalDeviceBytes: Long,
    val freeDeviceBytes: Long,
    val otherUsedBytes: Long,
    val simklTotalBytes: Long,
    val imageCache: StorageItemMetrics,
    val mediaItemCache: StorageItemMetrics,
    val downloads: StorageItemMetrics,
    val inProgressDownloads: InProgressDownloadsMetrics,
    val pendingDownloadsSizeBytes: Long,
) {
    val hasInProgress: Boolean by lazy {
        inProgressDownloads.itemCount > 0 ||
            inProgressDownloads.totalItemCount > 0 ||
            inProgressDownloads.downloadedBytes > 0L ||
            pendingDownloadsSizeBytes > 0L
    }
}

@Singleton
class StorageManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val storageRepo: StorageRepository,
    private val mediaItemDao: MediaItemDao,
    private val calendarDao: CalendarItemDao,
    torrentServiceHelper: TorrentServiceHelper,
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

    private val _deviceStorageInfoFlow = MutableStateFlow(readLiveDeviceStorageInfo())
    private val _imageCacheMetricsFlow = MutableStateFlow(calculateImageCacheMetrics())

    val storageStateFlow: StateFlow<StorageStateDto> = combine(
        _deviceStorageInfoFlow,
        storageRepo.preferencesFlow.map { it.retainFreeSizeBytes }.distinctUntilChanged(),
        calendarDao.getPendingDownloadsTotalSizeFlow().distinctUntilChanged()
    ) { deviceStorage, retainFreeSizeBytes, pendingDownloadsSize ->
        StorageStateDto(
            freeBytes = deviceStorage.freeBytes,
            totalBytes = deviceStorage.totalBytes,
            retainFreeSizeBytes = retainFreeSizeBytes,
            pendingDownloadsSizeBytes = pendingDownloadsSize
        )
    }.stateIn(
        scope = appScope,
        started = SharingStarted.Eagerly,
        initialValue = _deviceStorageInfoFlow.value.toStorageState()
    )

    private val isBelowRetainSpaceFlow: StateFlow<Boolean> = storageStateFlow
        .map { it.isBelowRetainSpace }
        .stateIn(
            scope = appScope,
            started = SharingStarted.Eagerly,
            initialValue = false
        )

    val isNearRetainSpaceFlow: StateFlow<Boolean> = storageStateFlow
        .map { it.isNearRetainSpace }
        .stateIn(
            scope = appScope,
            started = SharingStarted.Eagerly,
            initialValue = false
        )

    private val inProgressDownloadsMetricsFlow: Flow<InProgressDownloadsMetrics> = torrentServiceHelper.downloads
        .map { downloadsMap ->
            var totalSize = 0L
            var remainingSize = 0L
            var itemCount = 0
            var totalItemCount = 0
            var totalDownloadSpeed = 0L
            try {
                for (dl in downloadsMap.values) {
                    val dlTotal = dl.totalBytes.coerceAtLeast(0L)
                    val dlRemaining = (dl.totalBytes - dl.bytesDownloaded).coerceAtLeast(0L)
                    totalSize += dlTotal
                    remainingSize += dlRemaining
                    val speed = dl.downloadSpeed.toLong().coerceAtLeast(0L)
                    if (speed > 0) {
                        itemCount++
                        totalDownloadSpeed += speed
                    }
                    totalItemCount++
                }
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error calculating in-progress downloads metrics")
            }
            InProgressDownloadsMetrics(
                sizeBytes = totalSize,
                itemCount = itemCount,
                totalItemCount = totalItemCount,
                remainingSizeBytes = remainingSize,
                downloadSpeed = totalDownloadSpeed,
            )
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

    val activeDownloadProgressFlow: Flow<ActiveDownloadProgressMetrics> = combine(
        storageStateFlow,
        inProgressDownloadsMetricsFlow
    ) { storageState, inProgressMetrics ->
        ActiveDownloadProgressMetrics(
            inProgressDownloads = inProgressMetrics,
            pendingDownloadsSizeBytes = storageState.pendingDownloadsSizeBytes
        )
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

    private val downloadsMetricsFlow: Flow<StorageItemMetrics> = calendarDao.getDownloadedItemFilePathsFlow()
        .distinctUntilChanged()
        .map { itemsWithFilePath ->
            var totalSize = 0L
            var itemCount = 0
            val missingKeys = mutableListOf<String>()
            val missingPaths = mutableListOf<String>()
            try {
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
            StorageItemMetrics(totalSize, itemCount)
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

    val storageCategoryMetricsFlow: Flow<StorageCategoryMetrics> = combine(
        storageStateFlow,
        _imageCacheMetricsFlow,
        mediaItemDao.getMediaItemCountFlow().distinctUntilChanged(),
        downloadsMetricsFlow,
        inProgressDownloadsMetricsFlow
    ) { storageState, imageCache, mediaItemCount, downloadsMetrics, inProgressDownloadsMetrics ->
        val mediaItemMetrics = StorageItemMetrics(
            sizeBytes = mediaItemCount * AVERAGE_MEDIA_ITEM_BYTES,
            itemCount = mediaItemCount
        )

        val totalDeviceBytes = storageState.totalBytes
        val freeDeviceBytes = storageState.freeBytes

        val simklTotalBytes = imageCache.sizeBytes
            .plus(mediaItemMetrics.sizeBytes)
            .plus(downloadsMetrics.sizeBytes)
            .plus(inProgressDownloadsMetrics.downloadedBytes)
        val usedDeviceBytes = (totalDeviceBytes - freeDeviceBytes).coerceAtLeast(0L)
        val otherUsedBytes = (usedDeviceBytes - simklTotalBytes).coerceAtLeast(0L)

        StorageCategoryMetrics(
            totalDeviceBytes = totalDeviceBytes,
            freeDeviceBytes = freeDeviceBytes,
            otherUsedBytes = otherUsedBytes,
            simklTotalBytes = simklTotalBytes,
            imageCache = imageCache,
            mediaItemCache = mediaItemMetrics,
            downloads = downloadsMetrics,
            inProgressDownloads = inProgressDownloadsMetrics,
            pendingDownloadsSizeBytes = storageState.pendingDownloadsSizeBytes,
        )
    }.flowOn(Dispatchers.IO)

    init {
        observeSpaceRecovery()
        startDeviceStorageInfoRefreshFlow()
        startPeriodicDeviceStorageInfoRefreshFlow()
    }

    private fun observeSpaceRecovery() {
        appScope.launch(Dispatchers.IO) {
            isBelowRetainSpaceFlow
                .scan(false to false) { accum, current -> accum.second to current }
                .collect { (wasBelow, isBelow) ->
                    if (wasBelow && !isBelow) {
                        val wantedItems = calendarDao.getWantedCalendarItems().first()
                        if (wantedItems.isNotEmpty()) {
                            Timber.tag(TAG).i("Space recovered above retain threshold. Triggering auto-download search.")
                            AutoDownloadWorker.enqueueImmediateSearch(context)
                        }
                    }
                }
        }
    }

    // Trigger a refresh when a download finished, a downloaded file gets removed and every 30
    // seconds while there are active downloads running.
    private fun startDeviceStorageInfoRefreshFlow() {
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
                .collect { refreshDeviceStorageInfo() }
        }
    }

    private fun startPeriodicDeviceStorageInfoRefreshFlow() {
        appScope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(10.minutes)
                refreshDeviceStorageInfo()
            }
        }
    }

    fun refreshDeviceStorageInfo() {
        CoroutineScope(Dispatchers.IO).launch {
            _deviceStorageInfoFlow.value = readLiveDeviceStorageInfoAsync()
        }
    }

    fun isBelowRetainSpace(): Boolean = storageStateFlow.value.isBelowRetainSpace

    fun isSpaceBelowThresholdAfterDownload(torrentSizeBytes: Long): Boolean =
        storageStateFlow.value.isSpaceBelowThresholdAfterDownload(torrentSizeBytes)

    fun refreshStorageMetrics() {
        CoroutineScope(Dispatchers.IO).launch {
            _imageCacheMetricsFlow.value = calculateImageCacheMetricsAsync()
            refreshDeviceStorageInfo()
        }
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
        refreshStorageMetrics()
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
        refreshDeviceStorageInfo()
    }

    suspend fun clearAllCaches(): Unit = withContext(Dispatchers.IO) {
        clearImageCache()
        clearMediaItemCache()
    }

    private fun readLiveDeviceStorageInfo(): DeviceStorageInfo {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            DeviceStorageInfo(
                freeBytes = stat.availableBytes,
                totalBytes = stat.totalBytes
            )
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error reading live device storage info")
            DeviceStorageInfo(freeBytes = 0L, totalBytes = 0L)
        }
    }

    private suspend fun readLiveDeviceStorageInfoAsync(): DeviceStorageInfo = withContext(Dispatchers.IO) {
        readLiveDeviceStorageInfo()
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

    private suspend fun calculateImageCacheMetricsAsync(): StorageItemMetrics = withContext(Dispatchers.IO) {
        calculateImageCacheMetrics()
    }
}
