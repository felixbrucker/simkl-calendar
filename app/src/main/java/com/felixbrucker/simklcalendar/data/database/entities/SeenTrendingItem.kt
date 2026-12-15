package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.squareup.moshi.JsonClass
import java.time.Instant
import java.time.Instant.now

@Entity(
    tableName = "seen_trending_items"
)
@JsonClass(generateAdapter = true)
data class SeenTrendingItem(
    @PrimaryKey val simklId: Int,
    val mediaType: MediaType,
    val firstSeenAt: Instant = now()
)
