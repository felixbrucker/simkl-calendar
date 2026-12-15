package com.felixbrucker.simklcalendar.worker

import android.content.Context
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import timber.log.Timber
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.hilt.work.HiltWorker
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import com.felixbrucker.simklcalendar.data.preferences.NotificationRepository
import com.felixbrucker.simklcalendar.data.repository.MediaRepository
import com.felixbrucker.simklcalendar.data.repository.SyncRepository
import com.felixbrucker.simklcalendar.data.repository.UserRepository
import com.felixbrucker.simklcalendar.extensions.isWorkCurrentlyQueued
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

@HiltWorker
class SyncCalendarWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val userRepository: UserRepository,
    private val syncRepository: SyncRepository,
    private val notificationRepository: NotificationRepository,
    private val mediaRepository: MediaRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        Timber.tag(TAG).i("Starting periodic background calendar synchronization")
        val token = userRepository.getActiveUserToken()
        if (token == null || token.accessToken.isEmpty()) {
            Timber.tag(TAG).w("User is not authenticated. Skipping periodic calendar synchronization.")
            return Result.success()
        }
        return try {
            // Step 1: Perform full calendar synchronization
            syncRepository.syncCalendar()

            // Step 2: Perform trending synchronization if enabled
            val notifPrefs = notificationRepository.preferencesFlow.first()
            if (notifPrefs.isAnyTrendingNotificationEnabled) {
                syncRepository.syncTrending()
            }

            // Step 3: Perform discover synchronization
            syncRepository.syncDiscover()

            // Step 4: Prune expired MediaItems older than 3 months
            mediaRepository.pruneExpiredMediaItems()

            Timber.tag(TAG).i("Periodic calendar synchronization succeeded")
            Result.success()
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Periodic calendar synchronization worker encountered an error")
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "SyncCalendarWorker"
        const val UNIQUE_WORK_NAME = "simkl_periodic_calendar_sync"

        /**
         * Enqueues a periodic background sync with configurable interval (in hours, min 1 hour or 15 mins for WorkManager).
         * Runs reliably even when the app is in background or closed.
         */
        fun enqueuePeriodicSync(
            context: Context,
            intervalHours: Long = 12,
            onlyOnWifi: Boolean = false
        ) {
            val constraints = if (onlyOnWifi) {
                val networkRequest = NetworkRequest.Builder()
                    .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                Constraints.Builder()
                    .setRequiredNetworkRequest(networkRequest, NetworkType.CONNECTED)
                    .build()
            } else {
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            }

            val effectiveInterval = intervalHours.coerceAtLeast(1)
            val syncRequest = PeriodicWorkRequestBuilder<SyncCalendarWorker>(effectiveInterval, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            val workManager = WorkManager.getInstance(context)
            val isCurrentlyQueued = workManager.isWorkCurrentlyQueued(UNIQUE_WORK_NAME)

            workManager.enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                syncRequest
            )

            if (!isCurrentlyQueued) {
                Timber.tag(TAG).i("Enqueued $effectiveInterval-hour periodic background calendar sync work")
            }
        }
    }
}
