package com.felixbrucker.simklcalendar.data.database.entities

import androidx.compose.runtime.Immutable
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Relation
import com.felixbrucker.simklcalendar.data.model.MediaType

@Entity(
    tableName = "trending_entries",
    primaryKeys = ["mediaType", "rank"],
    indices = [Index(value = ["simklId"])]
)
data class TrendingEntry(
    val mediaType: MediaType,
    val rank: Int,
    val simklId: Int
)

@Immutable
data class TrendingMediaItem(
    @Embedded val trendingEntry: TrendingEntry,
    @Relation(
        entity = MediaItem::class,
        parentColumn = "simklId",
        entityColumn = "simklId"
    )
    val mediaItem: MediaItemWithDetails? = null
)
