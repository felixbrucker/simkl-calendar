package com.felixbrucker.simklcalendar.data.util

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import timber.log.Timber
import com.felixbrucker.torrenthttpdownloader.AddTorrentParams
import com.felixbrucker.torrenthttpdownloader.IAddTorrentCallback
import com.felixbrucker.torrenthttpdownloader.ITorrentDownloadService
import com.felixbrucker.torrenthttpdownloader.TorrentProgressStats
import com.felixbrucker.simklcalendar.data.model.MediaStatus
import com.felixbrucker.simklcalendar.data.repository.CalendarRepository
import com.felixbrucker.simklcalendar.di.ApplicationScope
import com.felixbrucker.simklcalendar.extensions.pollWhile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.seconds

data class DownloadProgress(
    val taskId: String,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val downloadSpeed: Double,
)

@Singleton
class TorrentServiceHelper @Inject constructor(
    @ApplicationContext context: Context,
    private val calendarRepository: CalendarRepository,
    @ApplicationScope private val appScope: CoroutineScope
) {
    private val appContext = context.applicationContext

    private val _service = MutableStateFlow<ITorrentDownloadService?>(null)
    val service: StateFlow<ITorrentDownloadService?> = _service.asStateFlow()

    private val _isBound = MutableStateFlow(false)
    val isBound: StateFlow<Boolean> = _isBound.asStateFlow()

    private val _isInstalled = MutableStateFlow(false)
    val isInstalled: StateFlow<Boolean> = _isInstalled.asStateFlow()

    private val _downloads = MutableStateFlow<Map<String, DownloadProgress>>(emptyMap())
    val downloads: StateFlow<Map<String, DownloadProgress>> = _downloads.asStateFlow()

    init {
        refreshServiceStatus()
        startDownloadProgressObserving()
    }

    fun refreshServiceStatus() {
        val installed = checkIsInstalled()
        _isInstalled.value = installed
        if (!installed && _isBound.value) {
            unbind()
        }
    }

    private fun checkIsInstalled(): Boolean {
        return try {
            appContext.packageManager.getPackageInfo(SERVICE_PACKAGE, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            Timber.tag(TAG).i("Torrent Download Service connected")
            val serviceInterface = ITorrentDownloadService.Stub.asInterface(binder)
            _service.value = serviceInterface
            _isBound.value = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            Timber.tag(TAG).i("Torrent Download Service disconnected unexpectedly")
            _service.value = null
            _isBound.value = false
        }
    }

    fun bind(start: Boolean = false) {
        if (_isBound.value) return

        val intent = Intent(SERVICE_ACTION).apply {
            setPackage(SERVICE_PACKAGE)
        }

        try {
            if (start) {
                appContext.startForegroundService(intent)
            }
            val success = appContext.bindService(intent, connection, Context.BIND_AUTO_CREATE)
            if (!success) {
                Timber.tag(TAG).w("Failed to bind to Torrent Download Service")
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error binding to service")
        }
    }

    fun unbind() {
        if (_isBound.value) {
            appContext.unbindService(connection)
            _service.value = null
            _isBound.value = false
        }
    }

    fun getProgress(taskId: String): TorrentProgressStats? {
        val s = _service.value ?: throw Exception("Service not available")
        return s.getProgress(taskId)
    }

    private fun startDownloadProgressObserving() {
        appScope.launch(Dispatchers.IO) {
            calendarRepository.downloadingCalendarItems
                .distinctUntilChanged()
                .pollWhile(1.seconds) { items -> items.isNotEmpty() }
                .collect { items ->
                    val isBound = isBound.value
                    if (items.isEmpty()) {
                        if (isBound) {
                            unbind()
                        }
                        _downloads.value = emptyMap()

                        return@collect
                    }

                    if (!isBound) {
                        bind()

                        return@collect
                    }

                    val currentMap = mutableMapOf<String, DownloadProgress>()
                    for (item in items) {
                        val taskId = item.downloadTaskId ?: continue
                        try {
                            var stats = getProgress(taskId)
                            if (stats == null) {
                                delay(3.seconds)
                                stats = getProgress(taskId)
                            }
                            if (stats != null) {
                                currentMap[taskId] = DownloadProgress(
                                    taskId = taskId,
                                    bytesDownloaded = stats.bytesDownloaded,
                                    totalBytes = stats.totalBytes,
                                    downloadSpeed = stats.downloadSpeed
                                )
                            } else {
                                val currentEntity = calendarRepository.findCalendarItem(item.primaryKey)
                                if (currentEntity?.mediaStatus == MediaStatus.DOWNLOADING && currentEntity.downloadTaskId == taskId) {
                                    Timber.tag(TAG).w("Task $taskId still not found after 3s and status is still DOWNLOADING with same taskId, reverting for ${item.primaryKey}")
                                    calendarRepository.updateDownloadTaskId(item.primaryKey, null, MediaStatus.WANTED)
                                } else {
                                    Timber.tag(TAG).d("Task $taskId not found, but status is now ${currentEntity?.mediaStatus} or taskId changed, skipping revert")
                                }
                            }
                        } catch (e: Exception) {
                            Timber.tag(TAG).e(e, "Error polling progress for $taskId")
                        }
                    }
                    _downloads.value = currentMap
                }
        }
    }

    suspend fun addTorrent(
        uri: String,
        name: String?,
        destinationSubdirectory: String?,
        createSubfolderByName: Boolean = true,
        notifyOnCompletion: Boolean = true,
        fileSelectionMode: String = "ALL",
        onCompletionIntentUri: String? = null
    ): Result<String> {
        if (!_isBound.value) {
            bind(start = true)
        }

        val s = try {
            _service.filterNotNull().first()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        return suspendCancellableCoroutine { continuation ->
            val params = AddTorrentParams().apply {
                this.uri = uri
                this.name = name
                this.destinationSubdirectory = destinationSubdirectory
                this.createSubfolderByName = createSubfolderByName
                this.notifyOnCompletion = notifyOnCompletion
                this.fileSelectionMode = fileSelectionMode
                this.onCompletionIntentUri = onCompletionIntentUri
            }

            try {
                s.addTorrent(params, object : IAddTorrentCallback.Stub() {
                    override fun onSuccess(taskId: String) {
                        if (continuation.isActive) {
                            continuation.resume(Result.success(taskId))
                        }
                    }

                    override fun onFailure(error: String) {
                        if (continuation.isActive) {
                            continuation.resume(Result.failure(Exception(error)))
                        }
                    }
                })
            } catch (e: Exception) {
                if (continuation.isActive) {
                    continuation.resume(Result.failure(e))
                }
            }
        }
    }

    fun isServiceInstalled(): Boolean {
        return _isInstalled.value
    }

    fun openTorrentDownloaderApp(context: Context = appContext): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(SERVICE_PACKAGE) ?: return false
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to open torrent downloader app")
            false
        }
    }

    companion object {
        private const val TAG = "TorrentServiceHelper"
        private const val SERVICE_PACKAGE = "com.felixbrucker.torrenthttpdownloader"
        private const val SERVICE_ACTION = "com.felixbrucker.torrenthttpdownloader.ITorrentDownloadService"
    }
}
