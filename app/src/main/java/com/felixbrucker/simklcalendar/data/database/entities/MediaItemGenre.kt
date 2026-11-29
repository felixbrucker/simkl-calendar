package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "media_item_genres",
    primaryKeys = ["simklId", "genre"],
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
        Index(value = ["genre"])
    ]
)
data class MediaItemGenre(
    val simklId: Int,
    val genre: String
)
