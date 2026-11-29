package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.extensions.toNormalizedAnimeTitle
import java.time.Instant

@Entity(
    tableName = "tracked_watchlist_items",
    indices = [
        Index(value = ["type"]),
        Index(value = ["title"]),
        Index(value = ["lastSyncedAt"])
    ]
)
data class TrackedWatchlistItem(
    @PrimaryKey val simklId: Int,
    val type: MediaType,
    val title: String,
    val titleRomaji: String? = null,
    val poster: String? = null,
    val rating: Double? = null,
    val animeSeason: Int? = null,
    val lastSyncedAt: Instant? = null
) {
    companion object

    val hasUniqueTitleRomaji: Boolean
        get() = !titleRomaji.isNullOrBlank() && !titleRomaji.equals(title, ignoreCase = true)

    fun updatedWith(newItem: TrackedWatchlistItem): TrackedWatchlistItem {
        val newTitle = newItem.title.ifBlank { this.title }
        val newRomaji = if (!newItem.titleRomaji.isNullOrBlank()) newItem.titleRomaji else this.titleRomaji
        val newPoster = if (!newItem.poster.isNullOrBlank()) newItem.poster else this.poster
        val newRating = newItem.rating ?: this.rating
        val newAnimeSeason = newItem.animeSeason ?: this.animeSeason
        val newLastSyncedAt = newItem.lastSyncedAt ?: this.lastSyncedAt

        return this.copy(
            type = newItem.type,
            title = newTitle,
            titleRomaji = newRomaji,
            poster = newPoster,
            rating = newRating,
            animeSeason = newAnimeSeason,
            lastSyncedAt = newLastSyncedAt
        )
    }

    fun getSearchTitle(settings: ItemDownloadSettings?): String {
        val titleOverride = settings?.titleOverride?.takeIf { it.isNotBlank() }

        return if (titleOverride != null) {
            titleOverride
        } else {
            val baseTitle = titleRomaji ?: title
            if (type == MediaType.ANIME) {
                baseTitle.toNormalizedAnimeTitle()
            } else {
                baseTitle
            }
        }
    }
}
