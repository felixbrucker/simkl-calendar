package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import java.time.Instant

enum class EpisodeType(val key: String) {
    EPISODE("episode"),
    SPECIAL("special"),
    UNKNOWN("unknown");

    companion object {
        fun fromKey(key: String?): EpisodeType {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: UNKNOWN
        }
    }
}

@Entity(
    tableName = "media_episodes",
    primaryKeys = ["simklId", "season", "episodeNumber"],
    foreignKeys = [
        ForeignKey(
            entity = MediaItem::class,
            parentColumns = ["simklId"],
            childColumns = ["simklId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["simklId"])]
)
data class MediaEpisode(
    val simklId: Int,
    val season: Int,
    val episodeNumber: Int,
    val title: String,
    val type: EpisodeType = EpisodeType.EPISODE,
    val aired: Boolean = false,
    val date: Instant? = null
)
