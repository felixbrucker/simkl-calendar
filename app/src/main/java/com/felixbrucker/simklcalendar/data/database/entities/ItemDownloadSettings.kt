package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.felixbrucker.simklcalendar.data.model.EpisodeSearchStyle
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.squareup.moshi.JsonClass

@Entity(
    tableName = "item_download_settings",
    foreignKeys = [
        ForeignKey(
            entity = TrackedWatchlistItem::class,
            parentColumns = ["simklId"],
            childColumns = ["simklId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE,
        )
    ]
)
@JsonClass(generateAdapter = true)
data class ItemDownloadSettings(
    @PrimaryKey val simklId: Int,
    val downloadUnwatched: Boolean? = null,
    val downloadSeasonUnwatched: Boolean? = null,
    val qualityOverride: String? = null,
    val preferHevcOverride: Boolean? = null,
    val titleOverride: String? = null,
    val seasonOverrides: Map<Int, Int>? = null,
    val downloadSubdirectoryOverride: String? = null,
    val episodeSearchStyle: EpisodeSearchStyle? = null,
    val mediaTypeOverride: MediaType? = null,
    val episodeOffset: Int? = null
)
