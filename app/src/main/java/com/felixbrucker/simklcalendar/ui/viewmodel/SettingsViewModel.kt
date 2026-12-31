package com.felixbrucker.simklcalendar.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.felixbrucker.simklcalendar.data.backup.SettingsBackupManager
import com.felixbrucker.simklcalendar.data.database.entities.CustomSearchLink
import com.felixbrucker.simklcalendar.data.database.entities.UserToken
import com.felixbrucker.simklcalendar.data.model.AppBackupData
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.model.SizeUnit
import com.felixbrucker.simklcalendar.data.model.TrendingPeriod
import com.felixbrucker.simklcalendar.data.network.TorrentProviderRegistry
import com.felixbrucker.simklcalendar.data.preferences.AppSettingsPreferences
import com.felixbrucker.simklcalendar.data.preferences.AppSettingsRepository
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadPreferences
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadRepository
import com.felixbrucker.simklcalendar.data.preferences.TorrentProviderConfig
import com.felixbrucker.simklcalendar.data.preferences.NotificationPreferences
import com.felixbrucker.simklcalendar.data.preferences.NotificationRepository
import com.felixbrucker.simklcalendar.data.preferences.StoragePreferences
import com.felixbrucker.simklcalendar.data.repository.CustomSearchLinkRepository
import com.felixbrucker.simklcalendar.data.repository.StorageCategoryMetrics
import com.felixbrucker.simklcalendar.data.repository.StorageManager
import com.felixbrucker.simklcalendar.data.repository.SyncRepository
import com.felixbrucker.simklcalendar.data.repository.UserRepository
import com.felixbrucker.simklcalendar.data.sentry.SentryManager
import com.felixbrucker.simklcalendar.data.util.TorrentServiceHelper
import com.felixbrucker.simklcalendar.receiver.alarm.AlarmScheduler
import com.felixbrucker.simklcalendar.receiver.notification.NotificationManager
import com.felixbrucker.simklcalendar.di.ApplicationScope
import android.net.Uri
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

data class StorageMetricsUiState(
    val isLoading: Boolean = false,
    val metrics: StorageCategoryMetrics? = null,
    val isNearRetainSpace: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val customSearchLinkRepository: CustomSearchLinkRepository,
    private val syncRepository: SyncRepository,
    private val appSettingsRepo: AppSettingsRepository,
    private val autoDownloadRepo: AutoDownloadRepository,
    private val notificationRepo: NotificationRepository,
    private val torrentServiceHelper: TorrentServiceHelper,
    private val alarmScheduler: AlarmScheduler,
    private val notificationManager: NotificationManager,
    private val sentryManager: SentryManager,
    private val backupManager: SettingsBackupManager,
    private val storageManager: StorageManager,
    @ApplicationScope private val appScope: CoroutineScope
) : ViewModel() {

    val userToken: StateFlow<UserToken?> = userRepository.activeUserToken
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val notificationPreferences: StateFlow<NotificationPreferences> = notificationRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotificationPreferences())

    val appSettingsPreferences: StateFlow<AppSettingsPreferences> = appSettingsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsPreferences())

    val autoDownloadPreferences: StateFlow<AutoDownloadPreferences> = autoDownloadRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AutoDownloadPreferences())

    val storagePreferences: StateFlow<StoragePreferences> = storageManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoragePreferences())

    val storageMetrics: StateFlow<StorageMetricsUiState> = combine(
        storageManager.storageCategoryMetricsFlow,
        storageManager.isNearRetainSpaceFlow
    ) { metrics, isNear ->
        StorageMetricsUiState(
            isLoading = false,
            metrics = metrics,
            isNearRetainSpace = isNear
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StorageMetricsUiState(isLoading = true)
    )

    fun refreshStorageMetrics() {
        storageManager.refreshStorageMetrics()
    }

    fun updateRetainFreeSpace(value: Double, unit: SizeUnit) {
        viewModelScope.launch {
            storageManager.setRetainFreeSpace(value, unit)
        }
    }

    fun clearImageCache() {
        viewModelScope.launch {
            storageManager.clearImageCache()
            refreshStorageMetrics()
        }
    }

    fun clearMediaItemCache() {
        viewModelScope.launch {
            storageManager.clearMediaItemCache()
            refreshStorageMetrics()
        }
    }

    fun clearAllCaches() {
        viewModelScope.launch {
            storageManager.clearAllCaches()
            refreshStorageMetrics()
        }
    }

    val customSearchLinks: StateFlow<List<CustomSearchLink>> = customSearchLinkRepository.customSearchLinks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isSentryConfigured: Boolean get() = sentryManager.isDsnConfigured
    val isSentryRunning: Boolean get() = sentryManager.isSentryRunning

    private val _isForceSyncing = MutableStateFlow(false)
    val isForceSyncing: StateFlow<Boolean> = _isForceSyncing.asStateFlow()

    private val _isTrendingPeriodSyncing = MutableStateFlow(false)
    val isTrendingPeriodSyncing: StateFlow<Boolean> = _isTrendingPeriodSyncing.asStateFlow()

    companion object {
        private const val TAG = "SettingsViewModel"
    }

    fun logoutUser() {
        userRepository.logout()
    }

    fun updateSyncInterval(hours: Int) {
        viewModelScope.launch {
            appSettingsRepo.setSyncIntervalHours(hours)
        }
    }

    fun updateSyncOnlyOnWifi(enabled: Boolean) {
        viewModelScope.launch {
            appSettingsRepo.setSyncOnlyOnWifi(enabled)
        }
    }

    fun restoreNotifications(onComplete: (Boolean, String) -> Unit) {
        appScope.launch {
            try {
                notificationManager.restoreActiveNotifications(restoreEvenIfActive = true)
                onComplete(true, "Notifications restored")
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Failed to restore notifications")
                onComplete(false, e.message ?: "Failed to restore notifications")
            }
        }
    }

    fun updateTrendingPeriod(period: TrendingPeriod) {
        appScope.launch {
            _isTrendingPeriodSyncing.value = true
            appSettingsRepo.setTrendingPeriod(period.key)
            try {
                syncRepository.syncTrending(force = true)
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Failed to sync trending items after period change")
            } finally {
                _isTrendingPeriodSyncing.value = false
            }
        }
    }

    fun updateSentryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            appSettingsRepo.setIsSentryEnabled(enabled)
        }
    }

    fun updateShowDebugActions(enabled: Boolean) {
        viewModelScope.launch {
            appSettingsRepo.setShowDebugActions(enabled)
        }
    }

    fun updateSearchInterval(hours: Int) {
        viewModelScope.launch {
            autoDownloadRepo.setSearchIntervalHours(hours)
        }
    }

    fun updateUseExactAlarms(enabled: Boolean) {
        viewModelScope.launch {
            notificationRepo.setUseExactAlarms(enabled)
        }
    }

    fun updateDefaultNotifyAiring(enabled: Boolean) {
        viewModelScope.launch {
            notificationRepo.setDefaultNotifyAiring(enabled)
        }
    }

    fun updateDefaultNotifySeasonFinished(enabled: Boolean) {
        viewModelScope.launch {
            notificationRepo.setDefaultNotifySeasonFinished(enabled)
        }
    }

    fun updateDefaultNotifyMovieTheater(enabled: Boolean) {
        viewModelScope.launch {
            notificationRepo.setDefaultNotifyMovieTheater(enabled)
        }
    }

    fun updateDefaultNotifyMovieDigital(enabled: Boolean) {
        viewModelScope.launch {
            notificationRepo.setDefaultNotifyMovieDigital(enabled)
        }
    }

    fun updateNotifyNewUntrackedTrendingMovies(enabled: Boolean) {
        viewModelScope.launch {
            notificationRepo.setNotifyNewUntrackedTrendingMovies(enabled)
        }
    }

    fun updateNotifyNewUntrackedTrendingTv(enabled: Boolean) {
        viewModelScope.launch {
            notificationRepo.setNotifyNewUntrackedTrendingTv(enabled)
        }
    }

    fun updateNotifyNewUntrackedTrendingAnime(enabled: Boolean) {
        viewModelScope.launch {
            notificationRepo.setNotifyNewUntrackedTrendingAnime(enabled)
        }
    }

    fun scheduleAllItemsAiredAlarms() {
        viewModelScope.launch {
            alarmScheduler.scheduleAllItemsAiredAlarms()
        }
    }

    fun isTorrentServiceInstalled(): Boolean {
        return torrentServiceHelper.isServiceInstalled()
    }

    fun updateAutoDownloadQuality(quality: String) {
        viewModelScope.launch {
            autoDownloadRepo.setQuality(quality)
        }
    }

    fun updateAutoDownloadPreferHevc(prefer: Boolean) {
        viewModelScope.launch {
            autoDownloadRepo.setPreferHevc(prefer)
        }
    }

    fun updateAutoDownloadUnwatchedTv(default: Boolean) {
        viewModelScope.launch {
            autoDownloadRepo.setAutoDownloadUnwatchedTv(default)
        }
    }

    fun updateAutoDownloadUnwatchedAnime(default: Boolean) {
        viewModelScope.launch {
            autoDownloadRepo.setAutoDownloadUnwatchedAnime(default)
        }
    }

    fun updateAutoDownloadUnwatchedMovie(default: Boolean) {
        viewModelScope.launch {
            autoDownloadRepo.setAutoDownloadUnwatchedMovie(default)
        }
    }

    fun updateAutoDownloadSeasonUnwatchedTv(default: Boolean) {
        viewModelScope.launch {
            autoDownloadRepo.setAutoDownloadSeasonUnwatchedTv(default)
        }
    }

    fun updateAutoDownloadSeasonUnwatchedAnime(default: Boolean) {
        viewModelScope.launch {
            autoDownloadRepo.setAutoDownloadSeasonUnwatchedAnime(default)
        }
    }

    fun updateDeleteFileOnWatched(enabled: Boolean) {
        viewModelScope.launch {
            autoDownloadRepo.setDeleteFileOnWatched(enabled)
        }
    }

    fun updateDefaultDestinationAnime(destination: String) {
        viewModelScope.launch {
            autoDownloadRepo.setDefaultDestinationAnime(destination)
        }
    }

    fun updateDefaultDestinationTv(destination: String) {
        viewModelScope.launch {
            autoDownloadRepo.setDefaultDestinationTv(destination)
        }
    }

    fun updateDefaultDestinationMovie(destination: String) {
        viewModelScope.launch {
            autoDownloadRepo.setDefaultDestinationMovie(destination)
        }
    }

    fun updateEnablePostProcessing(enabled: Boolean) {
        viewModelScope.launch {
            autoDownloadRepo.setEnablePostProcessing(enabled)
        }
    }

    fun updateFilenameTemplateAnime(template: String) {
        viewModelScope.launch {
            autoDownloadRepo.setFilenameTemplateAnime(template)
        }
    }

    fun updateFilenameTemplateTv(template: String) {
        viewModelScope.launch {
            autoDownloadRepo.setFilenameTemplateTv(template)
        }
    }

    fun updateFilenameTemplateMovie(template: String) {
        viewModelScope.launch {
            autoDownloadRepo.setFilenameTemplateMovie(template)
        }
    }

    fun updateUseDotsInsteadOfSpacesAnime(enabled: Boolean) {
        viewModelScope.launch {
            autoDownloadRepo.setUseDotsInsteadOfSpacesAnime(enabled)
        }
    }

    fun updateUseDotsInsteadOfSpacesTv(enabled: Boolean) {
        viewModelScope.launch {
            autoDownloadRepo.setUseDotsInsteadOfSpacesTv(enabled)
        }
    }

    fun updateUseDotsInsteadOfSpacesMovie(enabled: Boolean) {
        viewModelScope.launch {
            autoDownloadRepo.setUseDotsInsteadOfSpacesMovie(enabled)
        }
    }

    fun updateDeleteEmptyParentDirectoryAnime(enabled: Boolean) {
        viewModelScope.launch {
            autoDownloadRepo.setDeleteEmptyParentDirectoryAnime(enabled)
        }
    }

    fun updateDeleteEmptyParentDirectoryTv(enabled: Boolean) {
        viewModelScope.launch {
            autoDownloadRepo.setDeleteEmptyParentDirectoryTv(enabled)
        }
    }

    fun updateDeleteEmptyParentDirectoryMovie(enabled: Boolean) {
        viewModelScope.launch {
            autoDownloadRepo.setDeleteEmptyParentDirectoryMovie(enabled)
        }
    }

    fun addPreferredKeyword(keyword: String) {
        viewModelScope.launch {
            val current = autoDownloadPreferences.value.preferredKeywords.toMutableList()
            if (!current.contains(keyword)) {
                current.add(keyword)
                autoDownloadRepo.setPreferredKeywords(current)
            }
        }
    }

    fun removePreferredKeyword(keyword: String) {
        viewModelScope.launch {
            val current = autoDownloadPreferences.value.preferredKeywords.toMutableList()
            if (current.remove(keyword)) {
                autoDownloadRepo.setPreferredKeywords(current)
            }
        }
    }

    fun updatePreferredKeywordsOrder(reordered: List<String>) {
        viewModelScope.launch {
            autoDownloadRepo.setPreferredKeywords(reordered)
        }
    }

    fun addIgnoreKeyword(keyword: String) {
        viewModelScope.launch {
            val current = autoDownloadPreferences.value.ignoreKeywords.toMutableList()
            if (!current.contains(keyword)) {
                current.add(keyword)
                autoDownloadRepo.setIgnoreKeywords(current)
            }
        }
    }

    fun removeIgnoreKeyword(keyword: String) {
        viewModelScope.launch {
            val current = autoDownloadPreferences.value.ignoreKeywords.toMutableList()
            if (current.remove(keyword)) {
                autoDownloadRepo.setIgnoreKeywords(current)
            }
        }
    }

    fun updateIgnoreKeywordsOrder(reordered: List<String>) {
        viewModelScope.launch {
            autoDownloadRepo.setIgnoreKeywords(reordered)
        }
    }

    fun updateSingleItemMinSize(value: Double, unit: SizeUnit) {
        viewModelScope.launch {
            autoDownloadRepo.setSingleItemMinSize(value, unit)
        }
    }

    fun updateSingleItemMaxSize(value: Double, unit: SizeUnit) {
        viewModelScope.launch {
            autoDownloadRepo.setSingleItemMaxSize(value, unit)
        }
    }

    fun updateSeasonMinSize(value: Double, unit: SizeUnit) {
        viewModelScope.launch {
            autoDownloadRepo.setSeasonMinSize(value, unit)
        }
    }

    fun updateSeasonMaxSize(value: Double, unit: SizeUnit) {
        viewModelScope.launch {
            autoDownloadRepo.setSeasonMaxSize(value, unit)
        }
    }

    fun updateProviderConfigs(mediaType: MediaType, configs: List<TorrentProviderConfig>) {
        viewModelScope.launch {
            when (mediaType) {
                MediaType.TV -> autoDownloadRepo.setTvProviderConfigs(configs)
                MediaType.ANIME -> autoDownloadRepo.setAnimeProviderConfigs(configs)
                MediaType.MOVIE -> autoDownloadRepo.setMovieProviderConfigs(configs)
            }
        }
    }

    fun updateProviderCustomBaseUrl(providerId: String, customBaseUrl: String?) {
        viewModelScope.launch {
            autoDownloadRepo.setProviderCustomBaseUrl(providerId, customBaseUrl)
        }
    }

    suspend fun checkProviderAvailability(
        providerId: String,
        baseUrl: String? = null,
        mediaType: MediaType? = null
    ): Boolean {
        return withContext(Dispatchers.IO) {
            val provider = TorrentProviderRegistry.createProvider(
                id = providerId,
                customBaseUrl = baseUrl,
                mediaType = mediaType
            ) ?: return@withContext false
            runCatching { provider.isAvailable().isSuccess }.getOrDefault(false)
        }
    }

    fun saveCustomSearchLink(link: CustomSearchLink, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            if (link.id == 0L) {
                val currentLinks = customSearchLinks.value
                val nextPos = (currentLinks.maxOfOrNull { it.position } ?: -1) + 1
                customSearchLinkRepository.insertSearchLink(link.copy(position = nextPos))
            } else {
                customSearchLinkRepository.updateSearchLink(link)
            }
            onComplete()
        }
    }

    fun updateSearchLinksOrder(reorderedLinks: List<CustomSearchLink>, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val updated = reorderedLinks.mapIndexed { index, link ->
                link.copy(position = index)
            }
            customSearchLinkRepository.updateSearchLinks(updated)
            onComplete()
        }
    }

    fun deleteCustomSearchLink(link: CustomSearchLink, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            customSearchLinkRepository.deleteSearchLink(link)
            onComplete()
        }
    }

    fun forceWatchlistResync(onComplete: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val token = userRepository.getActiveUserToken()
            if (token == null || token.accessToken.isEmpty()) {
                onComplete(false, "User is not logged in")
                return@launch
            }
            _isForceSyncing.value = true
            try {
                syncRepository.syncCalendar(force = true)
                _isForceSyncing.value = false
                onComplete(true, "Watchlist re-synced successfully")
            } catch (e: Exception) {
                _isForceSyncing.value = false
                onComplete(false, e.message ?: "Failed to re-sync watchlist")
            }
        }
    }

    fun exportSettings(
        uri: Uri,
        exportAppSettings: Boolean,
        exportNotificationSettings: Boolean,
        exportDownloadSettings: Boolean,
        exportSeenTrendingItems: Boolean,
        exportIgnoredMediaItems: Boolean,
        onComplete: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val result = backupManager.exportSettings(
                uri = uri,
                exportAppSettings = exportAppSettings,
                exportNotificationSettings = exportNotificationSettings,
                exportDownloadSettings = exportDownloadSettings,
                exportSeenTrendingItems = exportSeenTrendingItems,
                exportIgnoredMediaItems = exportIgnoredMediaItems
            )
            if (result.isSuccess) {
                onComplete(true, "Settings exported successfully")
            } else {
                onComplete(false, result.exceptionOrNull()?.message ?: "Export failed")
            }
        }
    }

    fun readBackupMetadata(
        uri: Uri,
        onResult: (AppBackupData?) -> Unit
    ) {
        viewModelScope.launch {
            val result = backupManager.readBackupMetadata(uri)
            onResult(result.getOrNull())
        }
    }

    fun importSettings(
        backupData: AppBackupData,
        importAppSettings: Boolean,
        importNotificationSettings: Boolean,
        importDownloadSettings: Boolean,
        importSeenTrendingItems: Boolean,
        importIgnoredMediaItems: Boolean,
        onComplete: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val result = backupManager.importSettings(
                backupData = backupData,
                importAppSettings = importAppSettings,
                importNotificationSettings = importNotificationSettings,
                importDownloadSettings = importDownloadSettings,
                importSeenTrendingItems = importSeenTrendingItems,
                importIgnoredMediaItems = importIgnoredMediaItems
            )
            if (result.isSuccess) {
                onComplete(true, "Settings imported successfully")
            } else {
                onComplete(false, result.exceptionOrNull()?.message ?: "Import failed")
            }
        }
    }
}
