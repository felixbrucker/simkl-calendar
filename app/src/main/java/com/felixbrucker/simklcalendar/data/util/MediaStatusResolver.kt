package com.felixbrucker.simklcalendar.data.util

import com.felixbrucker.simklcalendar.data.database.entities.CalendarItemWithWatchlist
import com.felixbrucker.simklcalendar.data.database.entities.ItemDownloadSettings
import com.felixbrucker.simklcalendar.data.model.MediaStatus
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.model.MovieReleaseType
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadPreferences
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadRepository
import kotlinx.coroutines.flow.first
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaStatusResolver @Inject constructor(
    private val autoDownloadRepo: AutoDownloadRepository
) {
    suspend fun resolve(
        item: CalendarItemWithWatchlist,
        autoDownloadSettings: AutoDownloadPreferences? = null,
        now: Instant = Instant.now(),
    ): MediaStatus {
        return resolve(
            airDate = item.date,
            settings = item.downloadSettings,
            mediaType = item.type,
            isTheaterRelease = item.movieReleaseType == MovieReleaseType.THEATER,
            isWatched = item.isWatched,
            autoDownloadSettings = autoDownloadSettings,
            now = now,
        )
    }

    suspend fun resolve(
        airDate: Instant,
        settings: ItemDownloadSettings?,
        mediaType: MediaType,
        isTheaterRelease: Boolean,
        isWatched: Boolean,
        autoDownloadSettings: AutoDownloadPreferences? = null,
        now: Instant = Instant.now(),
    ): MediaStatus {
        if (airDate.isAfter(now)) return MediaStatus.NOT_AIRED_YET
        if (isTheaterRelease || isWatched) return MediaStatus.IGNORED

        val autoDownloadPreferences = autoDownloadSettings ?: autoDownloadRepo.preferencesFlow.first()
        val globalIsAutoDownloadUnwatched = when (mediaType) {
            MediaType.TV -> autoDownloadPreferences.autoDownloadUnwatchedTv
            MediaType.ANIME -> autoDownloadPreferences.autoDownloadUnwatchedAnime
            MediaType.MOVIE -> autoDownloadPreferences.autoDownloadUnwatchedMovie
        }

        val isAutoDownloadUnwatched = settings?.downloadUnwatched ?: globalIsAutoDownloadUnwatched
        return if (isAutoDownloadUnwatched) MediaStatus.WANTED else MediaStatus.IGNORED
    }
}
