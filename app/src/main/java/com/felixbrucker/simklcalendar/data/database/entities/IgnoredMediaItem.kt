package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@Entity(tableName = "ignored_media_items")
@JsonClass(generateAdapter = true)
data class IgnoredMediaItem(
    @PrimaryKey val simklId: Int
)
