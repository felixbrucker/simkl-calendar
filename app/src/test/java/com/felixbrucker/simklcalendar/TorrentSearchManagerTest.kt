package com.felixbrucker.simklcalendar.data.network

import com.felixbrucker.simklcalendar.data.database.daos.*
import com.felixbrucker.simklcalendar.data.database.entities.*
import com.felixbrucker.simklcalendar.data.model.*
import com.felixbrucker.simklcalendar.data.preferences.*
import com.felixbrucker.torrent_search_api.*
import io.mockk.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.time.Instant

import com.felixbrucker.simklcalendar.data.repository.StorageManager

class TorrentSearchManagerTest {

    private lateinit var calendarDao: CalendarItemDao
    private lateinit var watchlistDao: WatchlistDao
    private lateinit var dao: ItemDownloadSettingsDao
    private lateinit var autoDownloadRepository: AutoDownloadRepository
    private lateinit var storageManager: StorageManager
    private val preferencesStateFlow = MutableStateFlow(AutoDownloadPreferences())

    @Before
    fun setUp() {
        calendarDao = mockk(relaxed = true)
        watchlistDao = mockk(relaxed = true)
        dao = mockk(relaxed = true)
        autoDownloadRepository = mockk(relaxed = true)
        storageManager = mockk(relaxed = true)
        coEvery { storageManager.isBelowRetainSpace() } returns false

        coEvery { dao.getSettings(any()) } returns null
        every { autoDownloadRepository.preferencesFlow } returns preferencesStateFlow
        preferencesStateFlow.value = AutoDownloadPreferences()

        mockkConstructor(NyaaProvider::class)
        mockkConstructor(NekoBtProvider::class)
        mockkConstructor(TpbProvider::class)
        mockkConstructor(ApiBayProvider::class)
        coEvery { anyConstructed<NyaaProvider>().search(any(), any(), any()) } returns Result.success(PaginatedSearchResult(emptyList(), 1, false))
        coEvery { anyConstructed<NekoBtProvider>().search(any(), any(), any()) } returns Result.success(PaginatedSearchResult(emptyList(), 1, false))
        coEvery { anyConstructed<TpbProvider>().search(any(), any(), any()) } returns Result.success(PaginatedSearchResult(emptyList(), 1, false))
        coEvery { anyConstructed<ApiBayProvider>().search(any(), any(), any()) } returns Result.success(PaginatedSearchResult(emptyList(), 1, false))
    }

    @After
    fun tearDown() {
        unmockkConstructor(NyaaProvider::class)
        unmockkConstructor(NekoBtProvider::class)
        unmockkConstructor(TpbProvider::class)
        unmockkConstructor(ApiBayProvider::class)
    }

    @Test
    fun testTorrentSearchManagerInitialization() {
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)

        assertNotNull(manager)
    }

    @Test
    fun testTorrentSearchTV() = runTest {
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val calendarItem = CalendarItem("v2_100_1_1", 100, "Pilot", 1, 1, Instant.now(), null, true, false)
        val watchlistItem = TrackedWatchlistItem(100, MediaType.TV, "Test Show", null, null)
        val item = CalendarItemWithWatchlist(calendarItem, watchlistItem, null)

        val results = manager.search(item)

        assertTrue(results.isEmpty())
    }

    @Test
    fun testTorrentSearchAnimeWithSettingsOverrides() = runTest {
        val customSettings = ItemDownloadSettings(
            simklId = 200,
            titleOverride = "Custom Anime Title",
            seasonOverrides = mapOf(1 to 2),
            qualityOverride = "2160p",
            preferHevcOverride = false
        )
        coEvery { dao.getSettings(200) } returns customSettings
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val calendarItem = CalendarItem("v2_200_1_5", 200, "Ep 5", 1, 5, Instant.now(), null, false, false)
        val watchlistItem = TrackedWatchlistItem(200, MediaType.ANIME, "Anime Show", "Anime Romaji", null)
        val item = CalendarItemWithWatchlist(calendarItem, watchlistItem, null, customSettings)

        val results = manager.search(item)

        assertTrue(results.isEmpty())
    }

    @Test
    fun testTorrentSearchMovie() = runTest {
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val calendarItem = CalendarItem("v2_300_theater", 300, null, null, null, Instant.now(), null, false, false)
        val watchlistItem = TrackedWatchlistItem(300, MediaType.MOVIE, "Test Movie", null, null)
        val item = CalendarItemWithWatchlist(calendarItem, watchlistItem, null)

        val results = manager.search(item)

        assertTrue(results.isEmpty())
    }

    @Test
    fun testTorrentSearchTVWithEpisodeSearchStyleOverride() = runTest {
        val customSettings = ItemDownloadSettings(
            simklId = 100,
            episodeSearchStyle = EpisodeSearchStyle.Episode
        )
        coEvery { dao.getSettings(100) } returns customSettings
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val calendarItem = CalendarItem("v2_100_1_1", 100, "Pilot", 1, 1, Instant.now(), null, true, false)
        val watchlistItem = TrackedWatchlistItem(100, MediaType.TV, "Test Show", null, null)
        val item = CalendarItemWithWatchlist(calendarItem, watchlistItem, null, customSettings)

        val results = manager.search(item)

        assertTrue(results.isEmpty())
        coVerify { anyConstructed<TpbProvider>().search(term = "Test Show 01 1080p", category = any(), orderBy = any()) }
    }

    @Test
    fun testTorrentSearchAnimeWithSeasonAndEpisodeSearchStyleOverride() = runTest {
        val customSettings = ItemDownloadSettings(
            simklId = 200,
            episodeSearchStyle = EpisodeSearchStyle.SeasonAndEpisode
        )
        coEvery { dao.getSettings(200) } returns customSettings
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val calendarItem = CalendarItem("v2_200_1_5", 200, "Ep 5", 1, 5, Instant.now(), null, false, false)
        val watchlistItem = TrackedWatchlistItem(200, MediaType.ANIME, "Anime Show", "Anime Romaji", null)
        val item = CalendarItemWithWatchlist(calendarItem, watchlistItem, null, customSettings)

        val results = manager.search(item)

        assertTrue(results.isEmpty())
        coVerify { anyConstructed<NyaaProvider>().search(term = "Anime Romaji S01E05 1080p", category = any(), orderBy = any()) }
    }

    @Test
    fun testTorrentSearchAnimeNormalizesTitle() = runTest {
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val calendarItem = CalendarItem("v2_500_1_1", 500, "Ep 1", 1, 1, Instant.now(), null, false, false)
        val watchlistItem = TrackedWatchlistItem(500, MediaType.ANIME, "Welcome to Demon School! Iruma-kun", "Mairimashita! Iruma-kun", null)
        val item = CalendarItemWithWatchlist(calendarItem, watchlistItem, null)

        val results = manager.search(item)
        val isEmpty = results.isEmpty()

        assertTrue(isEmpty)
        coVerify { anyConstructed<NyaaProvider>().search(term = "Mairimashita Iruma-kun 01 1080p", category = any(), orderBy = any()) }
    }

    @Test
    fun testTorrentSearchKeywordsCaseSensitivityAndHevc() = runTest {
        preferencesStateFlow.value = AutoDownloadPreferences(
            preferredKeywords = listOf("SubsPlease", "Erai-raws"),
            ignoreKeywords = listOf("BAD_RELEASE"),
            preferHevc = true
        )
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val now = Instant.now()
        val calendarItem = CalendarItem("v2_400_1_1", 400, "Ep 1", 1, 1, now, null, false, false)
        val watchlistItem = TrackedWatchlistItem(400, MediaType.TV, "Test Show", null, null)
        val item = CalendarItemWithWatchlist(calendarItem, watchlistItem, null)
        val itemIgnoredExact = mockk<SearchResultItem>()
        every { itemIgnoredExact.name } returns "Test Show S01E01 BAD_RELEASE"
        every { itemIgnoredExact.uploadedAt } returns now
        every { itemIgnoredExact.sizeInBytes } returns 500_000_000L
        val itemIgnoredCaseMismatch = mockk<SearchResultItem>()
        every { itemIgnoredCaseMismatch.name } returns "Test Show S01E01 bad_release"
        every { itemIgnoredCaseMismatch.uploadedAt } returns now
        every { itemIgnoredCaseMismatch.sizeInBytes } returns 500_000_000L
        val itemPreferredCaseMismatch = mockk<SearchResultItem>()
        every { itemPreferredCaseMismatch.name } returns "Test Show S01E01 subsplease"
        every { itemPreferredCaseMismatch.uploadedAt } returns now
        every { itemPreferredCaseMismatch.sizeInBytes } returns 500_000_000L
        val itemPreferredExact = mockk<SearchResultItem>()
        every { itemPreferredExact.name } returns "Test Show S01E01 SubsPlease"
        every { itemPreferredExact.uploadedAt } returns now
        every { itemPreferredExact.sizeInBytes } returns 500_000_000L
        val itemHevcLowerCase = mockk<SearchResultItem>()
        every { itemHevcLowerCase.name } returns "Test Show S01E01 hevc"
        every { itemHevcLowerCase.uploadedAt } returns now
        every { itemHevcLowerCase.sizeInBytes } returns 500_000_000L
        val itemHevcUpperCase = mockk<SearchResultItem>()
        every { itemHevcUpperCase.name } returns "Test Show S01E01 HEVC"
        every { itemHevcUpperCase.uploadedAt } returns now
        every { itemHevcUpperCase.sizeInBytes } returns 500_000_000L
        coEvery { anyConstructed<TpbProvider>().search(any(), any(), any()) } returns Result.success(
            PaginatedSearchResult(
                listOf(
                    itemIgnoredExact,
                    itemIgnoredCaseMismatch,
                    itemPreferredCaseMismatch,
                    itemPreferredExact,
                    itemHevcLowerCase,
                    itemHevcUpperCase
                ),
                1,
                false
            )
        )

        val results = manager.search(item)

        assertFalse(results.contains(itemIgnoredExact))
        assertTrue(results.contains(itemIgnoredCaseMismatch))
        assertEquals("Test Show S01E01 SubsPlease", results[0].name)
        assertEquals("Test Show S01E01 hevc", results[1].name)
        assertEquals("Test Show S01E01 HEVC", results[2].name)
    }

    @Test
    fun testTorrentSearchFiltersOutOldUploads() = runTest {
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val releaseDate = Instant.parse("2024-10-01T12:00:00Z")
        val calendarItem = CalendarItem("v2_500_1_1", 500, "Ep 1", 1, 1, releaseDate, null, false, false)
        val watchlistItem = TrackedWatchlistItem(500, MediaType.TV, "Test Show", null, null)
        val item = CalendarItemWithWatchlist(calendarItem, watchlistItem, null)
        val oldUpload = mockk<SearchResultItem>()
        every { oldUpload.name } returns "Test Show S01E01 1080p Old"
        every { oldUpload.uploadedAt } returns Instant.parse("2024-05-01T00:00:00Z")
        every { oldUpload.sizeInBytes } returns 500_000_000L
        val validUpload = mockk<SearchResultItem>()
        every { validUpload.name } returns "Test Show S01E01 1080p Valid"
        every { validUpload.uploadedAt } returns Instant.parse("2024-09-01T00:00:00Z")
        every { validUpload.sizeInBytes } returns 500_000_000L
        coEvery { anyConstructed<TpbProvider>().search(any(), any(), any()) } returns Result.success(
            PaginatedSearchResult(
                listOf(oldUpload, validUpload),
                1,
                false
            )
        )

        val results = manager.search(item)

        assertEquals(1, results.size)
        assertEquals("Test Show S01E01 1080p Valid", results[0].name)
    }

    @Test
    fun testTorrentSearchUploadDateBoundaryAndBuffer() = runTest {
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val releaseDate = Instant.parse("2024-10-01T12:00:00Z")
        val calendarItem = CalendarItem("v2_600_theater", 600, null, null, null, releaseDate, null, false, false)
        val watchlistItem = TrackedWatchlistItem(600, MediaType.MOVIE, "Test Movie", null, null)
        val item = CalendarItemWithWatchlist(calendarItem, watchlistItem, null)
        val uploadWayBeforeBuffer = mockk<SearchResultItem>()
        every { uploadWayBeforeBuffer.name } returns "Test Movie 1080p Old"
        every { uploadWayBeforeBuffer.uploadedAt } returns Instant.parse("2024-06-30T23:59:59Z")
        every { uploadWayBeforeBuffer.sizeInBytes } returns 500_000_000L
        val uploadExactBufferCutoff = mockk<SearchResultItem>()
        every { uploadExactBufferCutoff.name } returns "Test Movie 1080p Cutoff"
        every { uploadExactBufferCutoff.uploadedAt } returns Instant.parse("2024-07-01T12:00:00Z")
        every { uploadExactBufferCutoff.sizeInBytes } returns 500_000_000L
        val uploadAfterRelease = mockk<SearchResultItem>()
        every { uploadAfterRelease.name } returns "Test Movie 1080p New"
        every { uploadAfterRelease.uploadedAt } returns Instant.parse("2024-10-02T12:00:00Z")
        every { uploadAfterRelease.sizeInBytes } returns 500_000_000L
        coEvery { anyConstructed<TpbProvider>().search(any(), any(), any()) } returns Result.success(
            PaginatedSearchResult(
                listOf(uploadWayBeforeBuffer, uploadExactBufferCutoff, uploadAfterRelease),
                1,
                false
            )
        )

        val results = manager.search(item)

        assertEquals(1, results.size)
        assertEquals("Test Movie 1080p New", results[0].name)
    }

    @Test
    fun testTorrentSearchAnimeWithTitleOverridePreservesOverrideUnnormalized() = runTest {
        val customSettings = ItemDownloadSettings(
            simklId = 200,
            titleOverride = "Fate/stay night [UBW]",
            seasonOverrides = mapOf(1 to 1),
            qualityOverride = "1080p",
            preferHevcOverride = false
        )
        coEvery { dao.getSettings(200) } returns customSettings
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val calendarItem = CalendarItem("v2_200_1_5", 200, "Ep 5", 1, 5, Instant.now(), null, false, false)
        val watchlistItem = TrackedWatchlistItem(200, MediaType.ANIME, "Fate/stay night", "Fate/stay night", null)
        val item = CalendarItemWithWatchlist(calendarItem, watchlistItem, null, customSettings)

        val results = manager.search(item)

        assertTrue(results.isEmpty())
        coVerify { anyConstructed<NyaaProvider>().search(term = "Fate/stay night [UBW] 05 1080p", category = any(), orderBy = any()) }
    }

    @Test
    fun testDetectTorrentsUnnormalizedCustomTitle() = runTest {
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val now = Instant.now()
        val calendarItem = CalendarItem("v2_200_1_1", 200, "Ep 1", 1, 1, now, null, false, false)
        val watchlistItem = TrackedWatchlistItem(200, MediaType.ANIME, "Anime Show", null, null)
        val itemWithWatchlist = CalendarItemWithWatchlist(calendarItem, watchlistItem, null)
        coEvery { watchlistDao.getItem(200) } returns watchlistItem
        coEvery { calendarDao.findFirstItemForSimklId(200) } returns itemWithWatchlist
        val mockResult = mockk<SearchResultItem>()
        every { mockResult.name } returns "[SubsPlease] Boku Hero Academia (S4 | 4th | IV) 01 (1080p)"
        every { mockResult.uploadedAt } returns now
        every { mockResult.sizeInBytes } returns 500_000_000L
        coEvery { anyConstructed<NyaaProvider>().search(any(), any(), any()) } returns Result.success(
            PaginatedSearchResult(listOf(mockResult), 1, false)
        )

        val results = manager.detectTorrents(simklId = 200, customTitle = "Boku Hero Academia (S4 | 4th | IV)")
        val resultsSize = results.size
        val firstResult = results[0]

        assertEquals(1, resultsSize)
        assertEquals(mockResult, firstResult)
        coVerify { anyConstructed<NyaaProvider>().search(term = "Boku Hero Academia (S4 | 4th | IV) 01 1080p", category = any(), orderBy = any()) }
    }

    @Test
    fun testDetectTorrentsTVShowUsesBaseItemMediaType() = runTest {
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val now = Instant.now()
        val calendarItem = CalendarItem("v2_300_1_1", 300, "Pilot", 1, 1, now, null, false, false)
        val watchlistItem = TrackedWatchlistItem(300, MediaType.TV, "TV Show", null, null)
        val itemWithWatchlist = CalendarItemWithWatchlist(calendarItem, watchlistItem, null)
        coEvery { watchlistDao.getItem(300) } returns watchlistItem
        coEvery { calendarDao.findFirstItemForSimklId(300) } returns itemWithWatchlist
        val mockResult = mockk<SearchResultItem>()
        every { mockResult.name } returns "TV Show S01E01 1080p"
        every { mockResult.uploadedAt } returns now
        every { mockResult.sizeInBytes } returns 500_000_000L
        coEvery { anyConstructed<TpbProvider>().search(any(), any(), any()) } returns Result.success(
            PaginatedSearchResult(listOf(mockResult), 1, false)
        )

        val results = manager.detectTorrents(simklId = 300, customTitle = "Custom TV Title [1080p]")
        val resultsSize = results.size
        val firstResult = results[0]

        assertEquals(1, resultsSize)
        assertEquals(mockResult, firstResult)
        coVerify { anyConstructed<TpbProvider>().search(term = "Custom TV Title [1080p] S01E01 1080p", category = any(), orderBy = any()) }
    }

    @Test(expected = IllegalStateException::class)
    fun testSearchSeasonThrowsWhenNotFound() = runTest {
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        coEvery { watchlistDao.getItem(999) } returns null

        manager.searchSeason(999, 1)
    }

    @Test
    fun testSearchSeasonSuccess() = runTest {
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val now = Instant.now()
        val watchlistItem = TrackedWatchlistItem(100, MediaType.TV, "Test Show", null, null)
        val calendarItem = CalendarItem("v2_100_1_1", 100, "Pilot", 1, 1, now, null, true, false)
        val calendarItemWithWatchlist = CalendarItemWithWatchlist(calendarItem, watchlistItem, null)
        coEvery { watchlistDao.getItem(100) } returns watchlistItem
        coEvery { calendarDao.findLastItemForSimklIdInSeason(100, 1) } returns calendarItemWithWatchlist
        val mockResult = mockk<SearchResultItem>()
        every { mockResult.name } returns "Test Show Season 1 1080p"
        every { mockResult.uploadedAt } returns now
        every { mockResult.sizeInBytes } returns 10_000_000_000L
        coEvery { anyConstructed<TpbProvider>().search(any(), any(), any()) } returns Result.success(
            PaginatedSearchResult(listOf(mockResult), 1, false)
        )

        val results = manager.searchSeason(100, 1)

        assertEquals(1, results.size)
        assertEquals(mockResult, results[0])
    }

    @Test
    fun testTorrentSearchFiltersOutItemsByMinAndMaxSize() = runTest {
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val now = Instant.now()
        val calendarItem = CalendarItem("v2_100_1_1", 100, "Pilot", 1, 1, now, null, true, false)
        val watchlistItem = TrackedWatchlistItem(100, MediaType.TV, "Test Show", null, null)
        val item = CalendarItemWithWatchlist(calendarItem, watchlistItem, null)

        val tooSmall = mockk<SearchResultItem>()
        every { tooSmall.name } returns "Test Show S01E01 Small"
        every { tooSmall.uploadedAt } returns now
        every { tooSmall.sizeInBytes } returns 50_000_000L // 50MB (< 100MB default min)

        val validSize = mockk<SearchResultItem>()
        every { validSize.name } returns "Test Show S01E01 Valid"
        every { validSize.uploadedAt } returns now
        every { validSize.sizeInBytes } returns 1_000_000_000L // 1GB (within 100MB - 10GB)

        val tooBig = mockk<SearchResultItem>()
        every { tooBig.name } returns "Test Show S01E01 Huge"
        every { tooBig.uploadedAt } returns now
        every { tooBig.sizeInBytes } returns 20_000_000_000L // 20GB (> 10GB default max)

        coEvery { anyConstructed<TpbProvider>().search(any(), any(), any()) } returns Result.success(
            PaginatedSearchResult(listOf(tooSmall, validSize, tooBig), 1, false)
        )

        val results = manager.search(item)

        assertEquals(1, results.size)
        assertEquals("Test Show S01E01 Valid", results[0].name)
    }

    @Test
    fun testSearchSeasonFiltersOutItemsByMinAndMaxSize() = runTest {
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val now = Instant.now()
        val watchlistItem = TrackedWatchlistItem(100, MediaType.TV, "Test Show", null, null)
        val calendarItem = CalendarItem("v2_100_1_1", 100, "Pilot", 1, 1, now, null, true, false)
        val calendarItemWithWatchlist = CalendarItemWithWatchlist(calendarItem, watchlistItem, null)
        coEvery { watchlistDao.getItem(100) } returns watchlistItem
        coEvery { calendarDao.findLastItemForSimklIdInSeason(100, 1) } returns calendarItemWithWatchlist

        val tooSmallSeason = mockk<SearchResultItem>()
        every { tooSmallSeason.name } returns "Test Show S01 Small Season"
        every { tooSmallSeason.uploadedAt } returns now
        every { tooSmallSeason.sizeInBytes } returns 1_000_000_000L // 1GB (< 2GB default min)

        val validSeason = mockk<SearchResultItem>()
        every { validSeason.name } returns "Test Show S01 Valid Season"
        every { validSeason.uploadedAt } returns now
        every { validSeason.sizeInBytes } returns 15_000_000_000L // 15GB (within 2GB - 40GB)

        val tooBigSeason = mockk<SearchResultItem>()
        every { tooBigSeason.name } returns "Test Show S01 Huge Season"
        every { tooBigSeason.uploadedAt } returns now
        every { tooBigSeason.sizeInBytes } returns 50_000_000_000L // 50GB (> 40GB default max)

        coEvery { anyConstructed<TpbProvider>().search(any(), any(), any()) } returns Result.success(
            PaginatedSearchResult(listOf(tooSmallSeason, validSeason, tooBigSeason), 1, false)
        )

        val results = manager.searchSeason(100, 1)

        assertEquals(1, results.size)
        assertEquals("Test Show S01 Valid Season", results[0].name)
    }

    @Test(expected = IllegalStateException::class)
    fun testDetectTorrentsThrowsWhenNotFound() = runTest {
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        coEvery { watchlistDao.getItem(999) } returns null

        manager.detectTorrents(999, "Title")
    }

    @Test
    fun testFallbackToNextProviderWhenFirstProviderIsEmpty() = runTest {
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val calendarItem = CalendarItem("v2_500_1_1", 500, "Ep 1", 1, 1, Instant.now(), null, false, false)
        val watchlistItem = TrackedWatchlistItem(500, MediaType.ANIME, "Anime Show", null, null)
        val item = CalendarItemWithWatchlist(calendarItem, watchlistItem, null)

        coEvery { anyConstructed<NyaaProvider>().search(any(), eq(Category.ANIME_ENGLISH_TRANSLATED), any()) } returns Result.success(
            PaginatedSearchResult(emptyList(), 1, false)
        )
        val validResult = mockk<SearchResultItem>()
        every { validResult.name } returns "Anime Show S01E01"
        every { validResult.uploadedAt } returns Instant.now()
        every { validResult.sizeInBytes } returns 500_000_000L

        coEvery { anyConstructed<NekoBtProvider>().search(any(), eq(Category.ANIME_ENGLISH_TRANSLATED), any()) } returns Result.success(
            PaginatedSearchResult(listOf(validResult), 1, false)
        )

        val results = manager.search(item)

        assertEquals(1, results.size)
        assertEquals("Anime Show S01E01", results[0].name)
        coVerify { anyConstructed<NyaaProvider>().search(any(), eq(Category.ANIME_ENGLISH_TRANSLATED), any()) }
        coVerify { anyConstructed<NekoBtProvider>().search(any(), eq(Category.ANIME_ENGLISH_TRANSLATED), any()) }
    }

    @Test
    fun testTvShowWithMediaTypeOverrideUsesAnimeProviderAndCategoryAndFilter() = runTest {
        val customSettings = ItemDownloadSettings(
            simklId = 100,
            mediaTypeOverride = MediaType.ANIME
        )
        coEvery { dao.getSettings(100) } returns customSettings
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val calendarItem = CalendarItem("v2_100_1_1", 100, "Pilot", 1, 1, Instant.now(), null, true, false)
        val watchlistItem = TrackedWatchlistItem(100, MediaType.TV, "Test Show", null, null)
        val item = CalendarItemWithWatchlist(calendarItem, watchlistItem, null, customSettings)

        val validResult = mockk<SearchResultItem>()
        every { validResult.name } returns "Test Show S01E01"
        every { validResult.uploadedAt } returns Instant.now()
        every { validResult.sizeInBytes } returns 500_000_000L

        coEvery { anyConstructed<NyaaProvider>().search(any(), eq(Category.ANIME_ENGLISH_TRANSLATED), any()) } returns Result.success(
            PaginatedSearchResult(listOf(validResult), 1, false)
        )

        val results = manager.search(item)

        assertEquals(1, results.size)
        coVerify { anyConstructed<NyaaProvider>().search(any(), eq(Category.ANIME_ENGLISH_TRANSLATED), any()) }
    }

    @Test
    fun testEpisodeOffsetAppliesToSearchAndFiltering() = runTest {
        val customSettings = ItemDownloadSettings(
            simklId = 100,
            episodeOffset = 12
        )
        coEvery { dao.getSettings(100) } returns customSettings
        val manager = TorrentSearchManager(calendarDao, watchlistDao, dao, autoDownloadRepository)
        val calendarItem = CalendarItem("v2_100_2_1", 100, "Ep 1", 2, 1, Instant.now(), null, true, false)
        val watchlistItem = TrackedWatchlistItem(100, MediaType.ANIME, "Offset Anime", null, null)
        val item = CalendarItemWithWatchlist(calendarItem, watchlistItem, null, customSettings)

        val wrongEpisodeResult = mockk<SearchResultItem>()
        every { wrongEpisodeResult.name } returns "[SubsPlease] Offset Anime - 01 [1080p]"
        every { wrongEpisodeResult.uploadedAt } returns Instant.now()
        every { wrongEpisodeResult.sizeInBytes } returns 500_000_000L

        val offsetEpisodeResult = mockk<SearchResultItem>()
        every { offsetEpisodeResult.name } returns "[SubsPlease] Offset Anime - 13 [1080p]"
        every { offsetEpisodeResult.uploadedAt } returns Instant.now()
        every { offsetEpisodeResult.sizeInBytes } returns 500_000_000L

        coEvery { anyConstructed<NyaaProvider>().search(match { it.contains("13") }, any(), any()) } returns Result.success(
            PaginatedSearchResult(listOf(wrongEpisodeResult, offsetEpisodeResult), 1, false)
        )

        val results = manager.search(item)

        assertEquals(1, results.size)
        assertEquals("[SubsPlease] Offset Anime - 13 [1080p]", results[0].name)
        coVerify { anyConstructed<NyaaProvider>().search(match { it.contains("13") }, any(), any()) }
    }

    @Test
    fun testNegativeEpisodeOffsetAppliesToSearchTerm() {
        val settings = ItemDownloadSettings(simklId = 100, episodeOffset = -12)
        val watchlistItem = TrackedWatchlistItem(100, MediaType.TV, "Show", null, null)

        val term = makeItemSearchTerm(
            watchlistItem = watchlistItem,
            settings = settings,
            season = 2,
            episode = 13
        )

        assertEquals("Show S02E01", term)
    }
}
