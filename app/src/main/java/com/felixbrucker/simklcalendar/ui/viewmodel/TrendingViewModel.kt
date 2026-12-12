package com.felixbrucker.simklcalendar.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.felixbrucker.simklcalendar.data.database.entities.TrendingMediaItem
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.model.TrendingPeriod
import com.felixbrucker.simklcalendar.data.model.WatchlistStatus
import com.felixbrucker.simklcalendar.data.preferences.AppSettingsRepository
import com.felixbrucker.simklcalendar.data.preferences.TrendingUiPreferences
import com.felixbrucker.simklcalendar.data.preferences.UiRepository
import com.felixbrucker.simklcalendar.data.repository.MediaRepository
import com.felixbrucker.simklcalendar.data.repository.SyncRepository
import com.felixbrucker.simklcalendar.di.ApplicationScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class TrendingViewModel @Inject constructor(
    private val uiRepo: UiRepository,
    private val mediaRepository: MediaRepository,
    private val syncRepository: SyncRepository,
    private val appSettingsRepo: AppSettingsRepository,
    @ApplicationScope private val appScope: CoroutineScope,
    defaultDispatcher: CoroutineDispatcher
) : ViewModel() {

    val uiPreferences: StateFlow<TrendingUiPreferences> = uiRepo.trendingPreferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TrendingUiPreferences())

    val trendingPeriod: StateFlow<TrendingPeriod> = appSettingsRepo.preferencesFlow
        .map { TrendingPeriod.fromKey(it.trendingPeriod) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TrendingPeriod.DAILY)

    private val _isTrendingPeriodSyncing = MutableStateFlow(false)
    val isTrendingPeriodSyncing: StateFlow<Boolean> = _isTrendingPeriodSyncing.asStateFlow()

    companion object {
        private const val TAG = "TrendingViewModel"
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

    val minTrendingYear: StateFlow<Int> = mediaRepository.minTrendingYearFlow
        .map { it ?: 1950 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1950)

    val maxTrendingYear: StateFlow<Int> = mediaRepository.maxTrendingYearFlow
        .map { it ?: LocalDate.now().year }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LocalDate.now().year)

    val availableGenres: StateFlow<List<String>> = mediaRepository.availableTrendingGenresFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearSearchQuery() {
        _searchQuery.value = ""
    }

    data class TrendingFilterState(
        val allowedTypes: List<MediaType>,
        val excludeOnMyLists: Boolean,
        val minRating: Float,
        val minYear: Int,
        val hasDvd: Boolean,
        val includedGenres: Set<String>,
        val excludedGenres: Set<String>,
        val includeIgnored: Boolean
    )

    val ignoredSimklIds: StateFlow<Set<Int>> = mediaRepository.ignoredSimklIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    @OptIn(ExperimentalCoroutinesApi::class)
    val trendingMediaItems: Flow<PagingData<TrendingMediaItem>> = combine(
        uiPreferences,
        searchQuery
    ) { prefs, query ->
        val allowedTypes = buildList {
            if (prefs.trendingShowTv) add(MediaType.TV)
            if (prefs.trendingShowAnime) add(MediaType.ANIME)
            if (prefs.trendingShowMovies) add(MediaType.MOVIE)
        }
        val filterState = TrendingFilterState(
            allowedTypes = allowedTypes,
            excludeOnMyLists = prefs.trendingExcludeOnMyLists,
            minRating = prefs.trendingMinRating,
            minYear = prefs.trendingMinYear,
            hasDvd = prefs.trendingHasDvd,
            includedGenres = prefs.trendingIncludedGenres,
            excludedGenres = prefs.trendingExcludedGenres,
            includeIgnored = prefs.trendingIncludeIgnored
        )
        Pair(filterState, query.trim())
    }
        .distinctUntilChanged()
        .flatMapLatest { (filterState, query) ->
            mediaRepository.getFilteredTrendingMediaItemsFlow(
                allowedTypes = filterState.allowedTypes,
                excludeOnMyLists = filterState.excludeOnMyLists,
                minRating = filterState.minRating,
                minYear = filterState.minYear,
                hasDvd = filterState.hasDvd,
                includedGenres = filterState.includedGenres,
                excludedGenres = filterState.excludedGenres,
                includeIgnored = filterState.includeIgnored,
                searchQuery = query
            )
        }
        .flowOn(defaultDispatcher)
        .cachedIn(viewModelScope)

    private val _displayedSimklIds = MutableStateFlow<List<Int>>(emptyList())

    fun updateDisplayedSimklIds(ids: List<Int>) {
        if (_displayedSimklIds.value != ids) {
            _displayedSimklIds.value = ids
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val watchlistStatusMap: StateFlow<Map<Int, WatchlistStatus>> = _displayedSimklIds
        .flatMapLatest { ids ->
            if (ids.isEmpty()) {
                flowOf(emptyMap())
            } else {
                mediaRepository.getWatchlistItemsFlow(ids).map { list ->
                    list.mapNotNull { item ->
                        item.status?.let { item.simklId to it }
                    }.toMap()
                }
            }
        }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    init {
        refreshTrending()
    }

    fun refreshTrending() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                syncRepository.syncTrending()
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Failed to sync trending items")
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun toggleExcludeOnMyLists() {
        viewModelScope.launch {
            uiRepo.updateTrendingFilters { it.copy(trendingExcludeOnMyLists = !it.trendingExcludeOnMyLists) }
        }
    }

    fun toggleShowMovies() {
        viewModelScope.launch {
            uiRepo.updateTrendingFilters { it.copy(trendingShowMovies = !it.trendingShowMovies) }
        }
    }

    fun toggleShowTv() {
        viewModelScope.launch {
            uiRepo.updateTrendingFilters { it.copy(trendingShowTv = !it.trendingShowTv) }
        }
    }

    fun toggleShowAnime() {
        viewModelScope.launch {
            uiRepo.updateTrendingFilters { it.copy(trendingShowAnime = !it.trendingShowAnime) }
        }
    }

    fun setTrendingMinRating(rating: Float) {
        viewModelScope.launch {
            uiRepo.updateTrendingFilters { it.copy(trendingMinRating = rating) }
        }
    }

    fun setTrendingMinYear(year: Int) {
        viewModelScope.launch {
            uiRepo.updateTrendingFilters { it.copy(trendingMinYear = year) }
        }
    }

    fun toggleTrendingHasDvd() {
        viewModelScope.launch {
            uiRepo.updateTrendingFilters { it.copy(trendingHasDvd = !it.trendingHasDvd) }
        }
    }

    fun toggleTrendingFilterSidebarVisible() {
        viewModelScope.launch {
            uiRepo.updateTrendingFilters { it.copy(trendingFilterSidebarVisible = !it.trendingFilterSidebarVisible) }
        }
    }

    fun cycleGenreFilter(genre: String) {
        viewModelScope.launch {
            uiRepo.updateTrendingFilters { current ->
                val isIncluded = genre in current.trendingIncludedGenres
                val isExcluded = genre in current.trendingExcludedGenres
                val newIncluded = current.trendingIncludedGenres.toMutableSet()
                val newExcluded = current.trendingExcludedGenres.toMutableSet()

                when {
                    !isIncluded && !isExcluded -> {
                        newIncluded.add(genre)
                    }
                    isIncluded -> {
                        newIncluded.remove(genre)
                        newExcluded.add(genre)
                    }
                    else -> {
                        newExcluded.remove(genre)
                    }
                }
                current.copy(
                    trendingIncludedGenres = newIncluded,
                    trendingExcludedGenres = newExcluded
                )
            }
        }
    }

    fun toggleIncludeIgnored() {
        viewModelScope.launch {
            uiRepo.updateTrendingFilters { it.copy(trendingIncludeIgnored = !it.trendingIncludeIgnored) }
        }
    }

    fun toggleIgnoreMediaItem(simklId: Int, isCurrentlyIgnored: Boolean) {
        viewModelScope.launch {
            if (isCurrentlyIgnored) {
                mediaRepository.unignoreMediaItem(simklId)
            } else {
                mediaRepository.ignoreMediaItem(simklId)
            }
        }
    }
}
