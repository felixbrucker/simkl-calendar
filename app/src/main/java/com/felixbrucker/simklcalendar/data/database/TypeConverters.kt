package com.felixbrucker.simklcalendar.data.database

import androidx.room.TypeConverter
import com.felixbrucker.simklcalendar.data.database.entities.AnimeType
import com.felixbrucker.simklcalendar.data.database.entities.EpisodeType
import com.felixbrucker.simklcalendar.data.database.entities.RelationType
import com.felixbrucker.simklcalendar.data.database.entities.SeriesStatus
import com.felixbrucker.simklcalendar.data.model.EpisodeSearchStyle
import com.felixbrucker.simklcalendar.data.model.MediaStatus
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.model.MovieReleaseType
import com.felixbrucker.simklcalendar.data.model.WatchlistStatus
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.time.Instant
import java.time.LocalDate

class Converters {
    @TypeConverter
    fun fromTimestamp(value: Long?): Instant? {
        return value?.let { Instant.ofEpochMilli(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: Instant?): Long? {
        return date?.toEpochMilli()
    }

    @TypeConverter
    fun fromMediaType(type: MediaType?): String? {
        return type?.key
    }

    @TypeConverter
    fun toMediaType(value: String?): MediaType? {
        return value?.let { MediaType.fromKey(it) }
    }

    @TypeConverter
    fun fromMovieReleaseType(releaseType: MovieReleaseType?): String? {
        return releaseType?.name
    }

    @TypeConverter
    fun toMovieReleaseType(value: String?): MovieReleaseType? {
        return value?.let {
            try {
                MovieReleaseType.valueOf(it)
            } catch (_: Exception) {
                null
            }
        }
    }

    @TypeConverter
    fun fromMediaTypeList(types: List<MediaType>?): String? {
        return types?.joinToString(",") { it.key }
    }

    @TypeConverter
    fun toMediaTypeList(value: String?): List<MediaType>? {
        if (value.isNullOrBlank()) return emptyList()
        return value.split(",").map { key -> MediaType.fromKey(key.trim()) }
    }

    @TypeConverter
    fun fromSeasonOverrides(value: Map<Int, Int>?): String? {
        if (value == null) return null
        return value.entries.joinToString(",") { "${it.key}:${it.value}" }
    }

    @TypeConverter
    fun toSeasonOverrides(value: String?): Map<Int, Int>? {
        if (value.isNullOrBlank()) return null
        return try {
            value.split(",").associate {
                val (k, v) = it.split(":")
                k.trim().toInt() to v.trim().toInt()
            }
        } catch (_: Exception) {
            null
        }
    }

    @TypeConverter
    fun fromMediaStatus(status: MediaStatus?): String? {
        return status?.name
    }

    @TypeConverter
    fun toMediaStatus(value: String?): MediaStatus? {
        return value?.let { MediaStatus.fromString(it) }
    }

    @TypeConverter
    fun fromWatchlistStatus(status: WatchlistStatus?): String? {
        return status?.key
    }

    @TypeConverter
    fun toWatchlistStatus(value: String?): WatchlistStatus? {
        return value?.let { WatchlistStatus.fromKey(it) }
    }

    @TypeConverter
    fun fromEpisodeSearchStyle(style: EpisodeSearchStyle?): String? {
        return style?.name
    }

    @TypeConverter
    fun toEpisodeSearchStyle(value: String?): EpisodeSearchStyle? {
        return value?.let {
            try {
                EpisodeSearchStyle.valueOf(it)
            } catch (_: Exception) {
                null
            }
        }
    }

    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? {
        return value?.toString()
    }

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? {
        return value?.let {
            try {
                LocalDate.parse(it)
            } catch (_: Exception) {
                null
            }
        }
    }

    private val stringListJsonAdapter: JsonAdapter<List<String>> by lazy {
        val type = Types.newParameterizedType(List::class.java, String::class.java)
        Moshi.Builder().build().adapter(type)
    }

    @TypeConverter
    fun fromStringList(value: List<String>?): String? {
        return value?.let { stringListJsonAdapter.toJson(it) }
    }

    @TypeConverter
    fun toStringList(value: String?): List<String>? {
        return value?.let {
            try {
                stringListJsonAdapter.fromJson(it)
            } catch (_: Exception) {
                null
            }
        }
    }

    @TypeConverter
    fun fromAnimeType(type: AnimeType?): String? {
        return type?.key
    }

    @TypeConverter
    fun toAnimeType(value: String?): AnimeType? {
        return value?.let { AnimeType.fromKey(it) }
    }

    @TypeConverter
    fun fromSeriesStatus(status: SeriesStatus?): String? {
        return status?.key
    }

    @TypeConverter
    fun toSeriesStatus(value: String?): SeriesStatus? {
        return value?.let { SeriesStatus.fromKey(it) }
    }

    @TypeConverter
    fun fromEpisodeType(type: EpisodeType): String = type.key

    @TypeConverter
    fun toEpisodeType(value: String?): EpisodeType = EpisodeType.fromKey(value)

    @TypeConverter
    fun fromRelationType(type: RelationType): String = type.key

    @TypeConverter
    fun toRelationType(value: String?): RelationType = RelationType.fromKey(value)
}
