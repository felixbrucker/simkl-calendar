package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import com.felixbrucker.simklcalendar.data.model.MediaType

@Entity(
    tableName = "recommended_media_items",
    primaryKeys = ["simklId", "recommendedSimklId"],
    foreignKeys = [
        ForeignKey(
            entity = MediaItem::class,
            parentColumns = ["simklId"],
            childColumns = ["simklId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index(value = ["simklId"]),
        Index(value = ["recommendedSimklId"])
    ]
)
data class RecommendedMediaItem(
    val simklId: Int,
    val recommendedSimklId: Int,
    val mediaType: MediaType,
    val title: String,
    val titleRomaji: String? = null,
    val year: Int? = null,
    val poster: String? = null,
    val usersPercent: String? = null,
    val usersCount: Int? = null
)
