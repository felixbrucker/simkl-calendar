package com.felixbrucker.simklcalendar.data.util

import com.felixbrucker.simklcalendar.data.database.entities.CalendarItemWithWatchlist
import com.felixbrucker.simklcalendar.data.database.entities.MediaItem
import com.felixbrucker.simklcalendar.data.database.entities.SeriesStatus
import com.felixbrucker.simklcalendar.data.database.entities.TrackedWatchlistItem
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.model.MovieReleaseType
import java.util.Locale

/**
 * Unified formatting utility for media items, seasons, and episodes.
 * Ensures consistent handling across notifications, detail screens, calendar cards, and toasts.
 */
object MediaFormatter {
    fun makeSeasonAndEpisodeTerm(season: Int, episode: Int): String {
        return "S${formatTwoDigits(season)}E${formatTwoDigits(episode)}"
    }

    fun makeEpisodeTerm(episode: Int): String {
        return formatTwoDigits(episode)
    }

    /**
     * Checks if this media item is an Anime and belongs to Season 1 (or season is unspecified).
     */
    fun isAnimeSeasonOne(mediaType: MediaType, season: Int?): Boolean {
        return mediaType == MediaType.ANIME && season == 1
    }

    /**
     * Formats the episode code (e.g., "E05" for Anime Season 1, "S02E05" for TV or multi-season Anime).
     */
    fun formatEpisodeCode(
        mediaType: MediaType,
        season: Int?,
        episodeNumber: Int?
    ): String {
        val epNum = episodeNumber ?: 1
        return if (isAnimeSeasonOne(mediaType, season)) {
            "E${formatTwoDigits(epNum)}"
        } else {
            val sNum = season ?: 1
            "S${formatTwoDigits(sNum)}E${formatTwoDigits(epNum)}"
        }
    }

    /**
     * Formats the episode code for calendar card subtitles (e.g., "E05" or "S02 • E05").
     */
    fun formatEpisodeCardBadge(
        mediaType: MediaType,
        season: Int?,
        episodeNumber: Int?
    ): String {
        val epNum = episodeNumber ?: 1
        return if (isAnimeSeasonOne(mediaType, season)) {
            "E${formatTwoDigits(epNum)}"
        } else {
            val sNum = season ?: 1
            "S${formatTwoDigits(sNum)} • E${formatTwoDigits(epNum)}"
        }
    }

    /**
     * Formats the season label (e.g., "Season" for Anime Season 1, "Season 2" for TV / multi-season Anime).
     */
    fun formatSeasonLabel(
        mediaType: MediaType,
        season: Int?
    ): String {
        val sNum = season ?: 1
        return if (isAnimeSeasonOne(mediaType, season)) {
            "Season"
        } else {
            "Season $sNum"
        }
    }

    /**
     * Formats the anime season label (e.g., "Season 3" for Anime when animeSeason > 0).
     */
    fun formatAnimeSeasonLabel(
        mediaType: MediaType,
        animeSeason: Int?
    ): String? {
        return if (mediaType == MediaType.ANIME && animeSeason != null && animeSeason > 0) {
            "Season $animeSeason"
        } else {
            null
        }
    }

    /**
     * Formats the detail screen header label for episode slug ("Episode" vs "Season & Episode").
     */
    fun formatEpisodeSlugHeader(
        mediaType: MediaType,
        season: Int?
    ): String {
        return if (isAnimeSeasonOne(mediaType, season)) {
            "Episode"
        } else {
            "Season & Episode"
        }
    }

    /**
     * Formats the SIMKL URL for a media item.
     */
    fun formatSimklUrl(simklId: Int, type: MediaType): String {
        val typePath = when (type) {
            MediaType.TV -> "tv"
            MediaType.ANIME -> "anime"
            MediaType.MOVIE -> "movies"
        }
        return "https://simkl.com/$typePath/$simklId"
    }

    /**
     * Formats the toast message when an episode is marked as watched.
     */
    fun formatEpisodeWatchedToast(
        showTitle: String?,
        mediaType: MediaType,
        season: Int?,
        episodeNumber: Int
    ): String {
        val epCode = formatEpisodeCode(mediaType, season, episodeNumber)
        val prefix = if (!showTitle.isNullOrBlank()) "$showTitle $epCode" else epCode
        return "Marked $prefix as watched"
    }

    /**
     * Formats the toast message when a season is marked as watched.
     */
    fun formatSeasonWatchedToast(
        showTitle: String?,
        mediaType: MediaType,
        season: Int?,
        isCompleted: Boolean = false
    ): String {
        val sNum = season ?: 1
        val target = if (isAnimeSeasonOne(mediaType, season)) {
            if (!showTitle.isNullOrBlank()) showTitle else "anime"
        } else {
            if (!showTitle.isNullOrBlank()) "$showTitle Season $sNum" else "Season $sNum"
        }
        val suffix = if (isCompleted) " (Show Completed)" else ""
        return "Marked $target as watched$suffix"
    }

    /**
     * Formats the toast message when a movie is marked as watched.
     */
    fun formatMovieWatchedToast(showTitle: String?): String {
        val target = if (!showTitle.isNullOrBlank()) showTitle else "Movie"
        return "Marked $target as watched"
    }

    /**
     * Formats the toast message when an episode is marked as unwatched.
     */
    fun formatEpisodeUnwatchedToast(
        showTitle: String?,
        mediaType: MediaType,
        season: Int?,
        episodeNumber: Int
    ): String {
        val epCode = formatEpisodeCode(mediaType, season, episodeNumber)
        val prefix = if (!showTitle.isNullOrBlank()) "$showTitle $epCode" else epCode
        return "Marked $prefix as unwatched"
    }

    /**
     * Formats the toast message when a season is marked as unwatched.
     */
    fun formatSeasonUnwatchedToast(
        showTitle: String?,
        mediaType: MediaType,
        season: Int?
    ): String {
        val sNum = season ?: 1
        val target = if (isAnimeSeasonOne(mediaType, season)) {
            if (!showTitle.isNullOrBlank()) showTitle else "anime"
        } else {
            if (!showTitle.isNullOrBlank()) "$showTitle Season $sNum" else "Season $sNum"
        }
        return "Marked $target as unwatched"
    }

    /**
     * Formats the toast message when a movie is marked as unwatched.
     */
    fun formatMovieUnwatchedToast(showTitle: String?): String {
        val target = if (!showTitle.isNullOrBlank()) showTitle else "Movie"
        return "Marked $target as unwatched"
    }

    /**
     * Formats notification content (title & message).
     */
    fun formatNotificationContent(
        showTitle: String,
        type: MediaType,
        episodeTitle: String?,
        season: Int?,
        episodeNumber: Int?,
        isFinale: Boolean,
        totalEpisodes: Int? = null,
        movieReleaseType: MovieReleaseType? = null
    ): Pair<String, String> {
        if (type == MediaType.MOVIE) {
            return if (movieReleaseType == MovieReleaseType.THEATER) {
                "Movie In Theaters Today" to "$showTitle is now in theaters!"
            } else {
                "Movie Released Today" to "$showTitle is now available on Digital / DVD!"
            }
        }

        if (isFinale) {
            val title = "Season finished airing"
            val total = totalEpisodes ?: episodeNumber
            val episodeCountStr = total?.let { "$it ${if (it == 1) "Episode" else "Episodes"}" }

            val finaleTag = when {
                isAnimeSeasonOne(type, season) -> if (episodeCountStr != null) ": $episodeCountStr" else ""
                season != null && episodeCountStr != null -> " S${formatTwoDigits(season)}: $episodeCountStr"
                season != null -> " S${formatTwoDigits(season)}"
                episodeCountStr != null -> ": $episodeCountStr"
                else -> ""
            }
            val message = "$showTitle$finaleTag"
            return title to message
        }

        val title = "New Episode Released"
        val epCode = if (episodeNumber != null) {
            " " + formatEpisodeCode(type, season, episodeNumber)
        } else {
            ""
        }
        val epName = if (!episodeTitle.isNullOrBlank()) ": \"$episodeTitle\"" else ""
        val message = "$showTitle$epCode$epName is now airing."
        return title to message
    }

    /**
     * Formats the label for an item in deletion or selection dialogs.
     */
    fun formatItemLabel(
        mediaType: MediaType,
        title: String,
        season: Int?,
        episodeNumber: Int?,
        episodeTitle: String?,
        movieReleaseType: MovieReleaseType?
    ): String {
        return if (mediaType == MediaType.MOVIE) {
            if (movieReleaseType != null) {
                "$title (${movieReleaseType.displayName})"
            } else {
                title
            }
        } else {
            val epCode = formatEpisodeCode(mediaType, season, episodeNumber)
            val epTitle = episodeTitle?.takeIf { it.isNotBlank() } ?: "TBA"
            "$epCode: $epTitle"
        }
    }

    /**
     * Formats the display title, appending (Season X) for anime items when season > 0 and not already present.
     */
    fun formatDisplayTitle(
        title: String,
        mediaType: MediaType,
        season: Int?
    ): String {
        return if (mediaType == MediaType.ANIME && season != null && season > 0) {
            if (!title.contains("Season $season", ignoreCase = true)) {
                "$title (Season $season)"
            } else {
                title
            }
        } else {
            title
        }
    }

    /**
     * Formats currency amounts (budget / box office).
     */
    fun formatCurrency(amount: Long): String {
        return when {
            amount >= 1_000_000_000 -> {
                val value = amount / 1_000_000_000.0
                String.format(Locale.US, "$%.2fB", value).replace(".00B", "B")
            }
            amount >= 1_000_000 -> {
                val value = amount / 1_000_000.0
                String.format(Locale.US, "$%.2fM", value).replace(".00M", "M")
            }
            amount >= 1_000 -> {
                val value = amount / 1_000.0
                String.format(Locale.US, "$%.1fK", value).replace(".0K", "K")
            }
            else -> "$$amount"
        }
    }

    fun formatYearRange(year: Int?, endYear: Int?, status: SeriesStatus?, mediaType: MediaType): String {
        val yearStr = year?.toString() ?: "TBA"
        return when (mediaType) {
            MediaType.MOVIE -> yearStr
            MediaType.TV, MediaType.ANIME -> {
                when {
                    year == null && endYear == null -> "TBA"
                    endYear != null -> "$yearStr - $endYear"
                    status == SeriesStatus.AIRING -> "$yearStr - Now"
                    else -> yearStr
                }
            }
        }
    }

    fun formatYearRange(mediaItem: MediaItem): String {
        val endYear = when (mediaItem.mediaType) {
            MediaType.TV -> mediaItem.seriesMetadata?.endYear
            MediaType.ANIME -> mediaItem.animeMetadata?.endYear
            MediaType.MOVIE -> null
        }
        val status = when (mediaItem.mediaType) {
            MediaType.TV -> mediaItem.seriesMetadata?.status
            MediaType.ANIME -> mediaItem.animeMetadata?.status
            MediaType.MOVIE -> null
        }
        return formatYearRange(mediaItem.year, endYear, status, mediaItem.mediaType)
    }

    fun formatMediaSubtitle(
        item: MediaItem,
        unwatchedCount: Int? = null,
        notAiredCount: Int? = null
    ): String {
        return buildString {
            append(formatYearRange(item))

            when (item.mediaType) {
                MediaType.MOVIE -> {
                    if (item.hasDvdDigital) {
                        append(" • Has DVD/Digital")
                    }
                    item.movieMetadata?.budget?.takeIf { it > 0 }?.let {
                        append(" • Budget ${formatCurrency(it)}")
                    }
                    item.movieMetadata?.boxOffice?.takeIf { it > 0 }?.let {
                        append(" • Box Office ${formatCurrency(it)}")
                    }
                }
                MediaType.TV -> {
                    item.seriesMetadata?.seasonsCount?.takeIf { it > 0 }?.let {
                        val label = if (it == 1) "1 Season" else "$it Seasons"
                        append(" • $label")
                    }
                    item.seriesMetadata?.totalEpisodes?.takeIf { it > 0 }?.let {
                        append(" • $it Episodes")
                        val counts = buildList {
                            if (unwatchedCount != null && unwatchedCount > 0) add("$unwatchedCount unwatched")
                            if (notAiredCount != null && notAiredCount > 0) add("$notAiredCount not aired yet")
                        }
                        if (counts.isNotEmpty()) {
                            append(" (${counts.joinToString(", ")})")
                        }
                    }
                    item.seriesMetadata?.status?.displayName?.let {
                        append(" • $it")
                    }
                }
                MediaType.ANIME -> {
                    item.animeMetadata?.let { meta ->
                        if (!meta.seasonQuarter.isNullOrBlank() && meta.seasonYear != null) {
                            append(" • ${meta.seasonQuarter} ${meta.seasonYear}")
                        }
                    }
                    item.animeMetadata?.animeType?.let {
                        append(" • ${it.displayName}")
                    }
                    item.seriesMetadata?.seasonsCount?.takeIf { it > 1 }?.let {
                        append(" • $it Seasons")
                    }
                    item.animeMetadata?.totalEpisodes?.takeIf { it > 0 }?.let {
                        append(" • $it Episodes")
                        val counts = buildList {
                            if (unwatchedCount != null && unwatchedCount > 0) add("$unwatchedCount unwatched")
                            if (notAiredCount != null && notAiredCount > 0) add("$notAiredCount not aired yet")
                        }
                        if (counts.isNotEmpty()) {
                            append(" (${counts.joinToString(", ")})")
                        }
                    }
                    item.animeMetadata?.status?.displayName?.let {
                        append(" • $it")
                    }
                }
            }
        }
    }
}

// Extension properties for convenience on CalendarItemWithWatchlist
val CalendarItemWithWatchlist.formattedEpisodeCode: String
    get() = MediaFormatter.formatEpisodeCode(type, season, episodeNumber)

val CalendarItemWithWatchlist.formattedItemLabel: String
    get() = MediaFormatter.formatItemLabel(type, title, season, episodeNumber, episodeTitle, movieReleaseType)

val CalendarItemWithWatchlist.formattedEpisodeCardBadge: String
    get() = MediaFormatter.formatEpisodeCardBadge(type, season, episodeNumber)

val CalendarItemWithWatchlist.formattedSeasonLabel: String
    get() = MediaFormatter.formatSeasonLabel(type, season)

val CalendarItemWithWatchlist.formattedEpisodeSlugHeader: String
    get() = MediaFormatter.formatEpisodeSlugHeader(type, season)

val CalendarItemWithWatchlist.formattedAutoDownloadLabel: String
    get() = if (type == MediaType.MOVIE) {
        title
    } else {
        "$title: ${MediaFormatter.formatEpisodeCode(type, season, episodeNumber)}"
    }

val CalendarItemWithWatchlist.formattedAnimeSeasonLabel: String?
    get() = MediaFormatter.formatAnimeSeasonLabel(type, animeSeason)

val TrackedWatchlistItem.formattedAnimeSeasonLabel: String?
    get() = MediaFormatter.formatAnimeSeasonLabel(type, animeSeason)

val MediaItem.displayTitle: String
    get() = MediaFormatter.formatDisplayTitle(title, mediaType, animeMetadata?.season)

// Fast 2-digit zero-padding helper avoiding java.util.Formatter, primitive boxing, and Object[] varargs allocations
internal fun formatTwoDigits(number: Int): String {
    return if (number in 0..9) "0$number" else number.toString()
}
