package com.felixbrucker.simklcalendar.data.database.entities

import androidx.compose.runtime.Immutable
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.felixbrucker.simklcalendar.data.model.MediaStatus
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.model.MovieReleaseType
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadPreferences
import java.time.Instant
import java.time.Instant.now
import kotlin.math.abs

@Entity(
    tableName = "calendar_items",
    foreignKeys = [
        ForeignKey(
            entity = TrackedWatchlistItem::class,
            parentColumns = ["simklId"],
            childColumns = ["simklId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index(value = ["simklId"]),
        Index(value = ["date"]),
        Index(value = ["watchedAt"]),
        Index(value = ["simklId", "season"])
    ]
)
data class CalendarItem(
    @PrimaryKey val primaryKey: String, // e.g. "v2_${simklId}_${season}_${episodeNumber}" or "v2_${simklId}_theater" / "v2_${simklId}_digital"
    val simklId: Int, // Reference to TrackedWatchlistItem
    val episodeTitle: String?, // Strictly episode title (null for movies)
    val season: Int?, // Season number (null for movies)
    val episodeNumber: Int?, // Episode number (null for movies)
    val date: Instant, // Full air date/time as native Instant object
    val movieReleaseType: MovieReleaseType? = null, // Strictly for movies (THEATER, DIGITAL)
    val isSeasonPremiere: Boolean,
    val isSeasonFinale: Boolean,
    val isNotified: Boolean = false, // Track whether notification has been dispatched
    val watchedAt: Instant? = null // Timestamp of when the episode was watched
) {
    val isWatched: Boolean get() = watchedAt != null

    fun updatedWith(newItem: CalendarItem): CalendarItem {
        val isDateRescheduledToFuture = this.date != newItem.date && newItem.date.isAfter(now())
        val newIsNotified = if (isDateRescheduledToFuture) false else this.isNotified

        return this.copy(
            episodeTitle = newItem.episodeTitle,
            season = newItem.season,
            episodeNumber = newItem.episodeNumber,
            date = newItem.date,
            movieReleaseType = newItem.movieReleaseType,
            isSeasonPremiere = newItem.isSeasonPremiere,
            isSeasonFinale = newItem.isSeasonFinale,
            isNotified = newIsNotified,
            watchedAt = newItem.watchedAt
        )
    }
}

/**
 * Joined relational model combining a CalendarItem episode/movie release with its parent TrackedWatchlistItem metadata.
 */
@Immutable
data class CalendarItemWithWatchlist(
    @Embedded val calendarItem: CalendarItem,
    @Relation(
        parentColumn = "simklId",
        entityColumn = "simklId"
    )
    val watchlistItem: TrackedWatchlistItem?,
    @Relation(
        parentColumn = "primaryKey",
        entityColumn = "primaryKey"
    )
    val localState: LocalItemState? = null,
    @Relation(
        parentColumn = "simklId",
        entityColumn = "simklId"
    )
    val downloadSettings: ItemDownloadSettings? = null
) {
    val primaryKey: String get() = calendarItem.primaryKey
    val simklId: Int get() = calendarItem.simklId
    val title: String get() = watchlistItem?.title ?: "Untitled"
    val titleRomaji: String? get() = watchlistItem?.titleRomaji
    val hasUniqueTitleRomaji: Boolean
        get() = watchlistItem?.hasUniqueTitleRomaji ?: (!titleRomaji.isNullOrBlank() && !titleRomaji.equals(title, ignoreCase = true))
    val poster: String? get() = watchlistItem?.poster
    val rating: Double? get() = watchlistItem?.rating
    val animeSeason: Int? get() = watchlistItem?.animeSeason
    val type: MediaType get() = watchlistItem?.type ?: MediaType.TV
    val episodeTitle: String? get() = calendarItem.episodeTitle
    val season: Int? get() = calendarItem.season
    val episodeNumber: Int? get() = calendarItem.episodeNumber
    val date: Instant get() = calendarItem.date
    val movieReleaseType: MovieReleaseType? get() = calendarItem.movieReleaseType
    val isSeasonPremiere: Boolean get() = calendarItem.isSeasonPremiere
    val isSeasonFinale: Boolean get() = calendarItem.isSeasonFinale
    val isNotified: Boolean get() = calendarItem.isNotified
    val watchedAt: Instant? get() = calendarItem.watchedAt
    val isWatched: Boolean get() = calendarItem.isWatched
    val mediaStatus: MediaStatus get() = localState?.mediaStatus ?: MediaStatus.NOT_AIRED_YET
    val downloadTaskId: String? get() = localState?.downloadTaskId
    val filePath: String? get() = localState?.filePath
    val notificationId: Int get() = abs(primaryKey.hashCode())

    fun getSearchTitle(): String {
        require(watchlistItem != null) { "WatchlistItem not found for simklId $simklId" }

        return watchlistItem.getSearchTitle(downloadSettings)
    }

    fun isDownloadSeasonUnwatchedEnabled(autoDownloadPreferences: AutoDownloadPreferences): Boolean {
        return downloadSettings?.downloadSeasonUnwatched ?: when (type) {
            MediaType.TV -> autoDownloadPreferences.autoDownloadSeasonUnwatchedTv
            MediaType.ANIME -> autoDownloadPreferences.autoDownloadSeasonUnwatchedAnime
            MediaType.MOVIE -> false
        }
    }

    val logDescription: String by lazy {
        val tags = buildList {
            if (season != null) add("season=${season}")
            if (episodeNumber != null) add("episode=${episodeNumber}")
        }.joinToString(", ")
        val tagsLine = if (tags.isBlank()) "" else " ($tags)"

        "'${title}'$tagsLine"
    }
}

@Immutable
data class SimklCalendarStats(
    val simklId: Int,
    val unwatchedCount: Int,
    val unwatchedReleasedCount: Int,
    val nextEpisodeDate: Instant?,
    val lastAiredDate: Instant?,
    val watchedReleasedCount: Int,
    val totalReleasedCount: Int,
    val downloadedReleasedCount: Int,
    val totalDownloadableReleasedCount: Int
) {
    val hasUnwatched: Boolean get() = unwatchedCount > 0
    val hasUnwatchedReleased: Boolean get() = unwatchedReleasedCount > 0
}
