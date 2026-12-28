package com.felixbrucker.simklcalendar.data.database.entities

import androidx.compose.runtime.Immutable
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.felixbrucker.simklcalendar.data.model.MediaType
import java.time.Instant
import java.time.LocalDate

enum class AnimeType(val key: String, val displayName: String) {
    TV("tv", "TV"),
    MOVIE("movie", "Movie"),
    OVA("ova", "OVA"),
    ONA("ona", "ONA"),
    SPECIAL("special", "Special"),
    MUSIC("music", "Music"),
    UNKNOWN("unknown", "Unknown");

    companion object {
        fun fromKey(key: String?): AnimeType {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: UNKNOWN
        }
    }
}

enum class SeriesStatus(val key: String, val displayName: String) {
    TBA("tba", "TBA"),
    ENDED("ended", "Ended"),
    AIRING("airing", "Airing"),
    UNKNOWN("unknown", "Unknown");

    companion object {
        fun fromKey(key: String?): SeriesStatus {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: UNKNOWN
        }
    }
}

@Immutable
data class MovieMetadata(
    val releaseDate: LocalDate? = null,
    val dvdDate: LocalDate? = null,
    val budget: Long? = null,
    val boxOffice: Long? = null
)

@Immutable
data class SeriesMetadata(
    val endYear: Int? = null,
    val seasonsCount: Int? = null,
    val totalEpisodes: Int? = null,
    val status: SeriesStatus? = null
)

@Immutable
data class AnimeMetadata(
    val animeType: AnimeType? = null,
    val endYear: Int? = null,
    val totalEpisodes: Int? = null,
    val seasonYear: Int? = null,
    val seasonQuarter: String? = null,
    val status: SeriesStatus? = null,
    val seasonsCount: Int? = null,
    val season: Int? = null,
)

@Immutable
@Entity(
    tableName = "media_items",
    indices = [
        Index(value = ["simklId"], unique = true),
        Index(value = ["lastUpdatedAt"]),
        Index(value = ["mediaType"]),
        Index(value = ["rating"]),
        Index(value = ["year"])
    ]
)
data class MediaItem(
    @PrimaryKey val simklId: Int,
    val mediaType: MediaType,
    val title: String,
    val titleRomaji: String? = null,
    val year: Int? = null,
    val description: String? = null,
    val poster: String? = null,
    val rating: Float? = null,
    val imdbRating: Float? = null,
    val malRating: Float? = null,
    val lastUpdatedAt: Instant = Instant.now(),
    @Embedded(prefix = "movie_") val movieMetadata: MovieMetadata? = null,
    @Embedded(prefix = "series_") val seriesMetadata: SeriesMetadata? = null,
    @Embedded(prefix = "anime_") val animeMetadata: AnimeMetadata? = null
) {
    val hasDvdDigital: Boolean by lazy {
        movieMetadata?.dvdDate != null && movieMetadata.dvdDate <= LocalDate.now()
    }

    val isSingleEpAnimeMovie by lazy {
        mediaType == MediaType.ANIME && animeMetadata?.animeType == AnimeType.MOVIE && animeMetadata.totalEpisodes == 1
    }
}
