package com.felixbrucker.simklcalendar.ui.viewmodel

import androidx.paging.PagingData
import com.felixbrucker.simklcalendar.data.database.entities.WatchlistItem
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.model.WatchlistStatus
import com.felixbrucker.simklcalendar.data.preferences.AppSettingsPreferences
import com.felixbrucker.simklcalendar.data.preferences.AppSettingsRepository
import com.felixbrucker.simklcalendar.data.preferences.TrendingUiPreferences
import com.felixbrucker.simklcalendar.data.preferences.UiRepository
import com.felixbrucker.simklcalendar.data.repository.MediaRepository
import com.felixbrucker.simklcalendar.data.repository.SyncRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrendingViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private val uiRepo: UiRepository = mockk(relaxed = true)
    private val mediaRepository: MediaRepository = mockk(relaxed = true)
    private val syncRepository: SyncRepository = mockk(relaxed = true)
    private val appSettingsRepo: AppSettingsRepository = mockk(relaxed = true)

    private val uiPreferencesFlow = MutableStateFlow(TrendingUiPreferences())

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { uiRepo.trendingPreferencesFlow } returns uiPreferencesFlow
        every { appSettingsRepo.preferencesFlow } returns flowOf(AppSettingsPreferences())
        every { mediaRepository.availableTrendingGenresFlow } returns flowOf(listOf("Action", "Comedy", "Drama"))
        every { mediaRepository.minTrendingYearFlow } returns flowOf(1990)
        every { mediaRepository.maxTrendingYearFlow } returns flowOf(2025)
        every { mediaRepository.ignoredSimklIdsFlow } returns flowOf(emptySet())
        every { mediaRepository.getFilteredTrendingMediaItemsFlow(any(), any(), any(), any(), any(), any(), any(), any(), any()) } returns flowOf(PagingData.empty())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testAvailableGenresExposedFromRepository() = runTest {
        val viewModel = TrendingViewModel(
            uiRepo = uiRepo,
            mediaRepository = mediaRepository,
            syncRepository = syncRepository,
            appSettingsRepo = appSettingsRepo,
            appScope = testScope,
            defaultDispatcher = testDispatcher
        )

        val genres = viewModel.availableGenres.first { it.isNotEmpty() }
        assertEquals(listOf("Action", "Comedy", "Drama"), genres)
    }

    @Test
    fun testCycleGenreFilterStateTransitions() = runTest {
        var currentPrefs = TrendingUiPreferences()
        coEvery { uiRepo.updateTrendingFilters(any()) } answers {
            val transform = firstArg<(TrendingUiPreferences) -> TrendingUiPreferences>()
            currentPrefs = transform(currentPrefs)
            uiPreferencesFlow.value = currentPrefs
        }

        val viewModel = TrendingViewModel(
            uiRepo = uiRepo,
            mediaRepository = mediaRepository,
            syncRepository = syncRepository,
            appSettingsRepo = appSettingsRepo,
            appScope = testScope,
            defaultDispatcher = testDispatcher
        )

        // 1. Initial state: Neutral
        assertEquals(emptySet<String>(), currentPrefs.trendingIncludedGenres)
        assertEquals(emptySet<String>(), currentPrefs.trendingExcludedGenres)

        // 2. Cycle Action -> Included
        viewModel.cycleGenreFilter("Action")
        assertEquals(setOf("Action"), currentPrefs.trendingIncludedGenres)
        assertEquals(emptySet<String>(), currentPrefs.trendingExcludedGenres)

        // 3. Cycle Action -> Excluded
        viewModel.cycleGenreFilter("Action")
        assertEquals(emptySet<String>(), currentPrefs.trendingIncludedGenres)
        assertEquals(setOf("Action"), currentPrefs.trendingExcludedGenres)

        // 4. Cycle Action -> Neutral
        viewModel.cycleGenreFilter("Action")
        assertEquals(emptySet<String>(), currentPrefs.trendingIncludedGenres)
        assertEquals(emptySet<String>(), currentPrefs.trendingExcludedGenres)
    }

    @Test
    fun testToggleIncludeIgnoredAndIgnoreItem() = runTest {
        var currentPrefs = TrendingUiPreferences()
        coEvery { uiRepo.updateTrendingFilters(any()) } answers {
            val transform = firstArg<(TrendingUiPreferences) -> TrendingUiPreferences>()
            currentPrefs = transform(currentPrefs)
            uiPreferencesFlow.value = currentPrefs
        }

        val viewModel = TrendingViewModel(
            uiRepo = uiRepo,
            mediaRepository = mediaRepository,
            syncRepository = syncRepository,
            appSettingsRepo = appSettingsRepo,
            appScope = testScope,
            defaultDispatcher = testDispatcher
        )

        assertEquals(false, currentPrefs.trendingIncludeIgnored)
        viewModel.toggleIncludeIgnored()
        assertEquals(true, currentPrefs.trendingIncludeIgnored)

        viewModel.toggleIgnoreMediaItem(simklId = 101, isCurrentlyIgnored = false)
        coVerify { mediaRepository.ignoreMediaItem(101) }

        viewModel.toggleIgnoreMediaItem(simklId = 101, isCurrentlyIgnored = true)
        coVerify { mediaRepository.unignoreMediaItem(101) }
    }

    @Test
    fun testUpdateDisplayedSimklIdsUpdatesWatchlistStatusMap() = runTest {
        every { mediaRepository.getWatchlistItemsFlow(listOf(10, 20)) } returns flowOf(
            listOf(
                WatchlistItem(simklId = 10, mediaType = MediaType.MOVIE, status = WatchlistStatus.PLAN_TO_WATCH),
                WatchlistItem(simklId = 20, mediaType = MediaType.TV, status = WatchlistStatus.WATCHING)
            )
        )

        val viewModel = TrendingViewModel(
            uiRepo = uiRepo,
            mediaRepository = mediaRepository,
            syncRepository = syncRepository,
            appSettingsRepo = appSettingsRepo,
            appScope = testScope,
            defaultDispatcher = testDispatcher
        )

        viewModel.updateDisplayedSimklIds(listOf(10, 20))
        val statusMap = viewModel.watchlistStatusMap.first { it.isNotEmpty() }

        assertEquals(
            mapOf(10 to WatchlistStatus.PLAN_TO_WATCH, 20 to WatchlistStatus.WATCHING),
            statusMap
        )
    }
}
