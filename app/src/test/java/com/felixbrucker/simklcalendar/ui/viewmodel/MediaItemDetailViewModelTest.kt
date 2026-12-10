package com.felixbrucker.simklcalendar.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.felixbrucker.simklcalendar.data.database.daos.WatchlistItemDao
import com.felixbrucker.simklcalendar.data.database.entities.EpisodeType
import com.felixbrucker.simklcalendar.data.database.entities.MediaEpisode
import com.felixbrucker.simklcalendar.data.database.entities.MediaItem
import com.felixbrucker.simklcalendar.data.database.entities.MediaItemWithDetails
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.network.AuthenticatedSimklApiService
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadPreferences
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadRepository
import com.felixbrucker.simklcalendar.data.preferences.MediaItemDetailUiPreferences
import com.felixbrucker.simklcalendar.data.preferences.NotificationPreferences
import com.felixbrucker.simklcalendar.data.preferences.NotificationRepository
import com.felixbrucker.simklcalendar.data.preferences.UiRepository
import com.felixbrucker.simklcalendar.data.repository.CalendarRepository
import com.felixbrucker.simklcalendar.data.repository.CustomSearchLinkRepository
import com.felixbrucker.simklcalendar.data.repository.DownloadRepository
import com.felixbrucker.simklcalendar.data.repository.MediaRepository
import com.felixbrucker.simklcalendar.data.repository.NotificationSettingRepository
import com.felixbrucker.simklcalendar.data.repository.SyncRepository
import com.felixbrucker.simklcalendar.data.repository.WatchHistoryRepository
import com.felixbrucker.simklcalendar.data.util.DownloadProgress
import com.felixbrucker.simklcalendar.data.util.TorrentServiceHelper
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MediaItemDetailViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val mediaRepository: MediaRepository = mockk(relaxed = true)
    private val syncRepository: SyncRepository = mockk(relaxed = true)
    private val authenticatedSimklApiService: AuthenticatedSimklApiService = mockk(relaxed = true)
    private val calendarRepository: CalendarRepository = mockk(relaxed = true)
    private val customSearchLinkRepository: CustomSearchLinkRepository = mockk(relaxed = true)
    private val watchlistItemDao: WatchlistItemDao = mockk(relaxed = true)
    private val uiRepository: UiRepository = mockk(relaxed = true)
    private val downloadRepository: DownloadRepository = mockk(relaxed = true)
    private val notificationSettingRepository: NotificationSettingRepository = mockk(relaxed = true)
    private val autoDownloadRepo: AutoDownloadRepository = mockk(relaxed = true)
    private val notificationRepo: NotificationRepository = mockk(relaxed = true)
    private val torrentServiceHelper: TorrentServiceHelper = mockk(relaxed = true)
    private val watchHistoryRepository: WatchHistoryRepository = mockk(relaxed = true)

    private val downloadsFlow = MutableStateFlow<Map<String, DownloadProgress>>(emptyMap())
    private val isInstalledFlow = MutableStateFlow(true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { customSearchLinkRepository.customSearchLinks } returns flowOf(emptyList())
        every { uiRepository.mediaItemDetailPreferencesFlow } returns flowOf(MediaItemDetailUiPreferences())
        every { calendarRepository.getWatchlistItemFlow(any()) } returns flowOf(null)
        every { calendarRepository.getSortedCalendarItemsForSimklIdFlow(any()) } returns flowOf(emptyList())
        every { watchHistoryRepository.getWatchedEpisodesForSimklIdFlow(any()) } returns flowOf(emptyList())
        every { autoDownloadRepo.preferencesFlow } returns flowOf(AutoDownloadPreferences())
        every { notificationRepo.preferencesFlow } returns flowOf(NotificationPreferences())
        every { torrentServiceHelper.downloads } returns downloadsFlow
        every { torrentServiceHelper.isInstalled } returns isInstalledFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun episodeListUiState_transformsEpisodesAndFiltersSpecials() = runTest {
        val simklId = 123
        val savedStateHandle = SavedStateHandle(mapOf("simklId" to simklId, "mediaType" to "tv"))

        val mediaItem = MediaItem(
            simklId = simklId,
            mediaType = MediaType.TV,
            title = "Test Show",
            lastUpdatedAt = Instant.now(),
        )
        val episodes = listOf(
            MediaEpisode(simklId = simklId, season = 0, episodeNumber = 1, title = "Special 1", type = EpisodeType.SPECIAL),
            MediaEpisode(simklId = simklId, season = 1, episodeNumber = 1, title = "Pilot", type = EpisodeType.EPISODE),
            MediaEpisode(simklId = simklId, season = 1, episodeNumber = 2, title = "Episode 2", type = EpisodeType.EPISODE),
            MediaEpisode(simklId = simklId, season = 2, episodeNumber = 1, title = "S2 Pilot", type = EpisodeType.EPISODE)
        )
        val details = MediaItemWithDetails(
            mediaItem = mediaItem,
            episodes = episodes
        )

        every { mediaRepository.getMediaItemStream(simklId, MediaType.TV) } returns flowOf(details)

        val viewModel = MediaItemDetailViewModel(
            mediaRepository = mediaRepository,
            syncRepository = syncRepository,
            authenticatedSimklApiService = authenticatedSimklApiService,
            calendarRepository = calendarRepository,
            customSearchLinkRepository = customSearchLinkRepository,
            watchlistItemDao = watchlistItemDao,
            uiRepository = uiRepository,
            downloadRepository = downloadRepository,
            notificationSettingRepository = notificationSettingRepository,
            autoDownloadRepo = autoDownloadRepo,
            notificationRepo = notificationRepo,
            torrentServiceHelper = torrentServiceHelper,
            watchHistoryRepository = watchHistoryRepository,
            savedStateHandle = savedStateHandle,
            defaultDispatcher = testDispatcher
        )

        val job = launch(testDispatcher) { viewModel.episodeListUiState.collect() }

        val state = viewModel.episodeListUiState.value
        assertEquals(3, state.totalCount)

        // Since there are 2 seasons, season headers should be present
        assertTrue(state.items.any { (it is EpisodeListItemUiModel.SeasonHeader) && (it.season == 1) })
        assertTrue(state.items.any { (it is EpisodeListItemUiModel.SeasonHeader) && (it.season == 2) })

        val epRows = state.items.filterIsInstance<EpisodeListItemUiModel.EpisodeRow>()
        assertEquals(3, epRows.size)
        assertEquals("S2 Pilot", epRows[0].title)
        assertEquals("S02E01", epRows[0].episodeCode)
        assertEquals("Episode 2", epRows[1].title)
        assertEquals("S01E02", epRows[1].episodeCode)
        assertEquals("Pilot", epRows[2].title)
        assertEquals("S01E01", epRows[2].episodeCode)

        job.cancel()
    }

    @Test
    fun episodeListUiState_singleSeason_doesNotIncludeSeasonHeaders() = runTest {
        val simklId = 456
        val savedStateHandle = SavedStateHandle(mapOf("simklId" to simklId, "mediaType" to "anime"))

        val mediaItem = MediaItem(
            simklId = simklId,
            mediaType = MediaType.ANIME,
            title = "Test Anime",
            lastUpdatedAt = Instant.now(),
        )
        val episodes = listOf(
            MediaEpisode(simklId = simklId, season = 1, episodeNumber = 1, title = "Anime Ep 1", type = EpisodeType.EPISODE),
            MediaEpisode(simklId = simklId, season = 1, episodeNumber = 2, title = "Anime Ep 2", type = EpisodeType.EPISODE)
        )
        val details = MediaItemWithDetails(
            mediaItem = mediaItem,
            episodes = episodes
        )

        every { mediaRepository.getMediaItemStream(simklId, MediaType.ANIME) } returns flowOf(details)

        val viewModel = MediaItemDetailViewModel(
            mediaRepository = mediaRepository,
            syncRepository = syncRepository,
            authenticatedSimklApiService = authenticatedSimklApiService,
            calendarRepository = calendarRepository,
            customSearchLinkRepository = customSearchLinkRepository,
            watchlistItemDao = watchlistItemDao,
            uiRepository = uiRepository,
            downloadRepository = downloadRepository,
            notificationSettingRepository = notificationSettingRepository,
            autoDownloadRepo = autoDownloadRepo,
            notificationRepo = notificationRepo,
            torrentServiceHelper = torrentServiceHelper,
            watchHistoryRepository = watchHistoryRepository,
            savedStateHandle = savedStateHandle,
            defaultDispatcher = testDispatcher
        )

        val job = launch(testDispatcher) { viewModel.episodeListUiState.collect() }

        val state = viewModel.episodeListUiState.value
        assertEquals(2, state.totalCount)
        assertTrue(state.items.none { it is EpisodeListItemUiModel.SeasonHeader })
        org.junit.Assert.assertNotNull(state.singleSeasonHeader)

        val epRows = state.items.filterIsInstance<EpisodeListItemUiModel.EpisodeRow>()
        assertEquals(2, epRows.size)
        assertEquals("E02", epRows[0].episodeCode)
        assertEquals("E01", epRows[1].episodeCode)

        job.cancel()
    }

    @Test
    fun watchProgressState_countsOnlyAiredEpisodesAndReportsNotAiredCount() = runTest {
        val simklId = 789
        val savedStateHandle = SavedStateHandle(mapOf("simklId" to simklId, "mediaType" to "tv"))

        val mediaItem = MediaItem(
            simklId = simklId,
            mediaType = MediaType.TV,
            title = "Aired Test Show",
            lastUpdatedAt = Instant.now(),
        )
        val pastDate = Instant.now().minusSeconds(86400)
        val futureDate = Instant.now().plusSeconds(86400)

        val episodes = listOf(
            MediaEpisode(simklId = simklId, season = 1, episodeNumber = 1, title = "Ep 1", type = EpisodeType.EPISODE, date = pastDate),
            MediaEpisode(simklId = simklId, season = 1, episodeNumber = 2, title = "Ep 2", type = EpisodeType.EPISODE, date = pastDate),
            MediaEpisode(simklId = simklId, season = 1, episodeNumber = 3, title = "Ep 3", type = EpisodeType.EPISODE, date = futureDate),
            MediaEpisode(simklId = simklId, season = 1, episodeNumber = 4, title = "Ep 4", type = EpisodeType.EPISODE, date = null),
        )
        val details = MediaItemWithDetails(
            mediaItem = mediaItem,
            episodes = episodes
        )

        every { mediaRepository.getMediaItemStream(simklId, MediaType.TV) } returns flowOf(details)

        val viewModel = MediaItemDetailViewModel(
            mediaRepository = mediaRepository,
            syncRepository = syncRepository,
            authenticatedSimklApiService = authenticatedSimklApiService,
            calendarRepository = calendarRepository,
            customSearchLinkRepository = customSearchLinkRepository,
            watchlistItemDao = watchlistItemDao,
            uiRepository = uiRepository,
            downloadRepository = downloadRepository,
            notificationSettingRepository = notificationSettingRepository,
            autoDownloadRepo = autoDownloadRepo,
            notificationRepo = notificationRepo,
            torrentServiceHelper = torrentServiceHelper,
            watchHistoryRepository = watchHistoryRepository,
            savedStateHandle = savedStateHandle,
            defaultDispatcher = testDispatcher
        )

        val job = launch(testDispatcher) { viewModel.watchProgressState.collect() }

        val progress = viewModel.watchProgressState.value
        org.junit.Assert.assertNotNull(progress)
        assertEquals(2, progress?.totalAiredCount)
        assertEquals(0, progress?.watchedCount)
        assertEquals(2, progress?.unwatchedCount)
        assertEquals(2, progress?.notAiredCount)

        job.cancel()
    }
}
