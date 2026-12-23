package com.felixbrucker.simklcalendar.data.util

import com.felixbrucker.simklcalendar.data.database.entities.CalendarItem
import com.felixbrucker.simklcalendar.data.database.entities.CalendarItemWithWatchlist
import com.felixbrucker.simklcalendar.data.database.entities.ItemDownloadSettings
import com.felixbrucker.simklcalendar.data.database.entities.TrackedWatchlistItem
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadPreferences
import com.felixbrucker.simklcalendar.extensions.defaultDestinationSubdirectory
import com.felixbrucker.simklcalendar.extensions.destinationSubdirectory
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class MediaExtensionsTest {

    private val defaultPrefs = AutoDownloadPreferences()

    @Test
    fun testTrackedWatchlistItemDefaultDestinationSubdirectoryMovie() {
        val movieItem = TrackedWatchlistItem(
            simklId = 100,
            type = MediaType.MOVIE,
            title = "Inception",
            titleRomaji = null,
            poster = "poster.jpg"
        )

        val subdir = movieItem.defaultDestinationSubdirectory(defaultPrefs)

        assertEquals("movies", subdir)
    }

    @Test
    fun testTrackedWatchlistItemDefaultDestinationSubdirectoryTV() {
        val tvItem = TrackedWatchlistItem(
            simklId = 200,
            type = MediaType.TV,
            title = "Breaking Bad",
            titleRomaji = null,
            poster = "poster.jpg"
        )

        val subdir = tvItem.defaultDestinationSubdirectory(defaultPrefs)

        assertEquals("series/Breaking Bad", subdir)
    }

    @Test
    fun testTrackedWatchlistItemDefaultDestinationSubdirectoryAnimeWithRomaji() {
        val animeItem = TrackedWatchlistItem(
            simklId = 300,
            type = MediaType.ANIME,
            title = "Shingeki no Kyojin",
            titleRomaji = "Attack on Titan",
            poster = "poster.jpg"
        )

        val subdir = animeItem.defaultDestinationSubdirectory(defaultPrefs)

        assertEquals("anime/Attack on Titan", subdir)
    }

    @Test
    fun testCalendarItemWithWatchlistDestinationSubdirectory() {
        val calendarItem = CalendarItem(
            primaryKey = "v2_200_1_1",
            simklId = 200,
            episodeTitle = "Pilot",
            season = 1,
            episodeNumber = 1,
            date = Instant.now(),
            movieReleaseType = null,
            isSeasonPremiere = true,
            isSeasonFinale = false
        )
        val watchlistItem = TrackedWatchlistItem(
            simklId = 200,
            type = MediaType.TV,
            title = "Breaking Bad",
            titleRomaji = null,
            poster = "poster.jpg"
        )
        val itemWithWatchlist = CalendarItemWithWatchlist(
            calendarItem = calendarItem,
            watchlistItem = watchlistItem,
            downloadSettings = null
        )
        val itemWithOverride = CalendarItemWithWatchlist(
            calendarItem = calendarItem,
            watchlistItem = watchlistItem,
            downloadSettings = ItemDownloadSettings(
                simklId = 200,
                downloadSubdirectoryOverride = "custom/path"
            )
        )

        val defaultSubdir = itemWithWatchlist.destinationSubdirectory(defaultPrefs)
        val overrideSubdir = itemWithOverride.destinationSubdirectory(defaultPrefs)

        assertEquals("series/Breaking Bad", defaultSubdir)
        assertEquals("custom/path", overrideSubdir)
    }

    @Test
    fun testFormatAnimeSeasonLabelWithAnimeAndSeason() {
        val animeType = MediaType.ANIME
        val seasonNumber = 3

        val result = MediaFormatter.formatAnimeSeasonLabel(animeType, seasonNumber)

        assertEquals("Season 3", result)
    }

    @Test
    fun testFormatAnimeSeasonLabelWithNullSeasonOrNonAnime() {
        val animeType = MediaType.ANIME
        val tvType = MediaType.TV

        val animeNullResult = MediaFormatter.formatAnimeSeasonLabel(animeType, null)
        val animeZeroResult = MediaFormatter.formatAnimeSeasonLabel(animeType, 0)
        val tvResult = MediaFormatter.formatAnimeSeasonLabel(tvType, 3)

        assertEquals(null, animeNullResult)
        assertEquals(null, animeZeroResult)
        assertEquals(null, tvResult)
    }

    @Test
    fun testFormattedAnimeSeasonLabelExtensionProperties() {
        val animeItem = TrackedWatchlistItem(
            simklId = 300,
            type = MediaType.ANIME,
            title = "Demon Slayer",
            animeSeason = 3
        )
        val calendarItem = CalendarItem(
            primaryKey = "v2_300_1_1",
            simklId = 300,
            episodeTitle = "Episode 1",
            season = 1,
            episodeNumber = 1,
            date = Instant.now(),
            isSeasonPremiere = true,
            isSeasonFinale = false
        )
        val itemWithWatchlist = CalendarItemWithWatchlist(
            calendarItem = calendarItem,
            watchlistItem = animeItem
        )

        val itemLabel = animeItem.formattedAnimeSeasonLabel
        val calendarLabel = itemWithWatchlist.formattedAnimeSeasonLabel

        assertEquals("Season 3", itemLabel)
        assertEquals("Season 3", calendarLabel)
    }

    @Test(expected = IllegalArgumentException::class)
    fun testCalendarItemWithWatchlistDefaultDestinationSubdirectoryNullWatchlistItemThrows() {
        val calendarItem = CalendarItem(
            primaryKey = "v2_200_1_1",
            simklId = 200,
            episodeTitle = "Pilot",
            season = 1,
            episodeNumber = 1,
            date = Instant.now(),
            movieReleaseType = null,
            isSeasonPremiere = true,
            isSeasonFinale = false
        )
        val itemWithWatchlist = CalendarItemWithWatchlist(
            calendarItem = calendarItem,
            watchlistItem = null,
            downloadSettings = null
        )

        itemWithWatchlist.defaultDestinationSubdirectory(defaultPrefs)
    }

    @Test
    fun testTrackedWatchlistItemDestinationSubdirectory() {
        val watchlistItem = TrackedWatchlistItem(
            simklId = 200,
            type = MediaType.TV,
            title = "Breaking Bad",
            titleRomaji = null,
            poster = "poster.jpg"
        )
        val settingsWithOverride = ItemDownloadSettings(
            simklId = 200,
            downloadSubdirectoryOverride = "custom/tv"
        )

        val defaultSubdir = watchlistItem.destinationSubdirectory(null, defaultPrefs)
        val overrideSubdir = watchlistItem.destinationSubdirectory(settingsWithOverride, defaultPrefs)

        assertEquals("series/Breaking Bad", defaultSubdir)
        assertEquals("custom/tv", overrideSubdir)
    }

    @Test
    fun testFormatDestinationSubdirectoryShortSuffixWordTrimming() {
        val longTitle = "One Two Three Four Five Six Seven Eight Nine"
        val formattedShort = com.felixbrucker.simklcalendar.extensions.formatDestinationSubdirectory(
            template = "series/{TITLE_SHORT}",
            title = longTitle,
            titleRomaji = null,
            year = 2024,
            type = MediaType.TV
        )

        assertEquals("series/One Two Three Four Five", formattedShort)
    }

    @Test
    fun testFormatDestinationSubdirectoryCustomTemplateVariables() {
        val formatted = com.felixbrucker.simklcalendar.extensions.formatDestinationSubdirectory(
            template = "downloads/{MEDIA_TYPE}/{YEAR}/{TITLE_ROMAJI}",
            title = "Attack on Titan",
            titleRomaji = "Shingeki no Kyojin: The Final",
            year = 2023,
            type = MediaType.ANIME
        )

        assertEquals("downloads/anime/2023/Shingeki no Kyojin The Final", formatted)
    }

    @Test
    fun testFormatDestinationSubdirectorySegmentLengthCap() {
        val veryLongTitle = "A".repeat(200)
        val formatted = com.felixbrucker.simklcalendar.extensions.formatDestinationSubdirectory(
            template = "series/{TITLE}",
            title = veryLongTitle,
            titleRomaji = null,
            year = 2024,
            type = MediaType.TV
        )

        val segment = formatted.substringAfter("series/")
        assertEquals(127, segment.length)
        assertEquals("A".repeat(127), segment)
    }
}
