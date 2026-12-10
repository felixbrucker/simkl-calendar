package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ignored_media_items")
data class IgnoredMediaItem(
    @PrimaryKey val simklId: Int
)
