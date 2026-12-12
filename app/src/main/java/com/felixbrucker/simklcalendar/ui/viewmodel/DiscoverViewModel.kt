package com.felixbrucker.simklcalendar.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.felixbrucker.simklcalendar.data.database.entities.AnimeType
import com.felixbrucker.simklcalendar.data.database.entities.MediaItemWithDetails
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.preferences.DiscoverUiPreferences
import com.felixbrucker.simklcalendar.data.preferences.UiRepository
import com.felixbrucker.simklcalendar.data.repository.MediaRepository
import com.felixbrucker.simklcalendar.data.repository.SyncRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class DiscoverViewModel @Inject constructor(
    private val uiRepo: UiRepository,
    private val mediaRepository: MediaRepository,
    private val syncRepository: SyncRepository,
    defaultDispatcher: CoroutineDispatcher
) : ViewModel() {

    val uiPreferences: StateFlow<DiscoverUiPreferences> = uiRepo.discoverPreferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DiscoverUiPreferences())

    companion object {
        private const val TAG = "DiscoverViewModel"
    }

    val minDiscoverYear: StateFlow<Int> = mediaRepository.minDiscoverYearFlow
        .map { it ?: 1950 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1950)

    val maxDiscoverYear: StateFlow<Int> = mediaRepository.maxDiscoverYearFlow
        .map { it ?: LocalDate.now().year }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LocalDate.now().year)

    val availableGenres: StateFlow<List<String>> = mediaRepository.availableDiscoverGenresFlow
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

    data class DiscoverFilterState(
        val allowedTypes: List<MediaType>,
        val minRating: Float,
        val minYear: Int,
        val maxYear: Int,
        val hasDvd: Boolean,
        val includedGenres: Set<String>,
        val excludedGenres: Set<String>,
        val selectedAnimeTypes: Set<AnimeType>,
        val includeIgnored: Boolean
    )

    val ignoredSimklIds: StateFlow<Set<Int>> = mediaRepository.ignoredSimklIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    @OptIn(ExperimentalCoroutinesApi::class)
    val discoverMediaItems: Flow<PagingData<MediaItemWithDetails>> = combine(
        uiPreferences,
        searchQuery
    ) { prefs, query ->
        val allowedTypes = buildList {
            if (prefs.discoverShowTv) add(MediaType.TV)
            if (prefs.discoverShowAnime) add(MediaType.ANIME)
            if (prefs.discoverShowMovies) add(MediaType.MOVIE)
        }
        val animeTypes = prefs.discoverSelectedAnimeTypes.map { AnimeType.fromKey(it) }.toSet()
        val filterState = DiscoverFilterState(
            allowedTypes = allowedTypes,
            minRating = prefs.discoverMinRating,
            minYear = prefs.discoverMinYear,
            maxYear = prefs.discoverMaxYear,
            hasDvd = prefs.discoverHasDvd,
            includedGenres = prefs.discoverIncludedGenres,
            excludedGenres = prefs.discoverExcludedGenres,
            selectedAnimeTypes = animeTypes,
            includeIgnored = prefs.discoverIncludeIgnored
        )
        Pair(filterState, query.trim())
    }
        .distinctUntilChanged()
        .flatMapLatest { (filterState, query) ->
            mediaRepository.getFilteredDiscoverMediaItemsFlow(
                allowedTypes = filterState.allowedTypes,
                minRating = filterState.minRating,
                minYear = filterState.minYear,
                maxYear = filterState.maxYear,
                hasDvd = filterState.hasDvd,
                includedGenres = filterState.includedGenres,
                excludedGenres = filterState.excludedGenres,
                selectedAnimeTypes = filterState.selectedAnimeTypes,
                includeIgnored = filterState.includeIgnored,
                searchQuery = query
            )
        }
        .flowOn(defaultDispatcher)
        .cachedIn(viewModelScope)

    init {
        refreshDiscover()
    }

    fun refreshDiscover() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                syncRepository.syncDiscover()
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Failed to sync discover items")
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun toggleShowMovies() {
        viewModelScope.launch {
            uiRepo.updateDiscoverFilters { it.copy(discoverShowMovies = !it.discoverShowMovies) }
        }
    }

    fun toggleShowTv() {
        viewModelScope.launch {
            uiRepo.updateDiscoverFilters { it.copy(discoverShowTv = !it.discoverShowTv) }
        }
    }

    fun toggleShowAnime() {
        viewModelScope.launch {
            uiRepo.updateDiscoverFilters { it.copy(discoverShowAnime = !it.discoverShowAnime) }
        }
    }

    fun toggleAnimeType(type: AnimeType) {
        viewModelScope.launch {
            uiRepo.updateDiscoverFilters { current ->
                val currentSet = current.discoverSelectedAnimeTypes.toMutableSet()
                if (type.key in currentSet) {
                    currentSet.remove(type.key)
                } else {
                    currentSet.add(type.key)
                }
                current.copy(discoverSelectedAnimeTypes = currentSet)
            }
        }
    }

    fun setDiscoverMinRating(rating: Float) {
        viewModelScope.launch {
            uiRepo.updateDiscoverFilters { it.copy(discoverMinRating = rating) }
        }
    }

    fun setDiscoverYearRange(minYear: Int, maxYear: Int) {
        viewModelScope.launch {
            uiRepo.updateDiscoverFilters { it.copy(discoverMinYear = minYear, discoverMaxYear = maxYear) }
        }
    }

    fun toggleDiscoverHasDvd() {
        viewModelScope.launch {
            uiRepo.updateDiscoverFilters { it.copy(discoverHasDvd = !it.discoverHasDvd) }
        }
    }

    fun toggleDiscoverFilterSidebarVisible() {
        viewModelScope.launch {
            uiRepo.updateDiscoverFilters { it.copy(discoverFilterSidebarVisible = !it.discoverFilterSidebarVisible) }
        }
    }

    fun cycleGenreFilter(genre: String) {
        viewModelScope.launch {
            uiRepo.updateDiscoverFilters { current ->
                val isIncluded = genre in current.discoverIncludedGenres
                val isExcluded = genre in current.discoverExcludedGenres
                val newIncluded = current.discoverIncludedGenres.toMutableSet()
                val newExcluded = current.discoverExcludedGenres.toMutableSet()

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
                    discoverIncludedGenres = newIncluded,
                    discoverExcludedGenres = newExcluded
                )
            }
        }
    }

    fun toggleIncludeIgnored() {
        viewModelScope.launch {
            uiRepo.updateDiscoverFilters { it.copy(discoverIncludeIgnored = !it.discoverIncludeIgnored) }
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
