package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "active_trending_notifications",
    foreignKeys = [
        ForeignKey(
            entity = MediaItem::class,
            parentColumns = ["simklId"],
            childColumns = ["simklId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE,
        )
    ]
)
data class ActiveTrendingNotification(
    @PrimaryKey val simklId: Int,
    val rank: Int
)
