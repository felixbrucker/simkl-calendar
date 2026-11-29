package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import java.time.Instant

@Entity(
    tableName = "watched_episodes",
    primaryKeys = ["simklId", "season", "episodeNumber"],
    foreignKeys = [
        ForeignKey(
            entity = TrackedWatchlistItem::class,
            parentColumns = ["simklId"],
            childColumns = ["simklId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index(value = ["simklId"])
    ]
)
data class WatchedEpisode(
    val simklId: Int,
    val season: Int,
    val episodeNumber: Int,
    val watchedAt: Instant? = null
)
