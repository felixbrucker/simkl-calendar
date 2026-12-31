package com.felixbrucker.simklcalendar.extensions

import com.felixbrucker.simklcalendar.data.database.entities.CalendarItemWithWatchlist
import com.felixbrucker.simklcalendar.data.database.entities.ItemDownloadSettings
import com.felixbrucker.simklcalendar.data.database.entities.TrackedWatchlistItem
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadPreferences

fun String.takeWords(count: Int): String {
    val trimmed = this.trim()
    if (trimmed.isEmpty()) return ""
    val words = trimmed.split(Regex("\\s+"))
    return words.take(count).joinToString(" ")
}

fun formatDestinationSubdirectory(
    template: String,
    title: String,
    titleRomaji: String? = null,
    year: Int? = null,
    type: MediaType
): String {
    val rawTitle = title
    val rawRomaji = titleRomaji?.ifBlank { null } ?: title
    val rawYear = year?.toString() ?: ""
    val rawType = type.key

    val cleanTitle = rawTitle.cleanedForUseAsPath().trim()
    val shortTitle = cleanTitle.takeWords(5)

    val cleanRomaji = rawRomaji.cleanedForUseAsPath().trim()
    val shortRomaji = cleanRomaji.takeWords(5)

    val result = template
        .split('/')
        .map { segment ->
            val sb = StringBuilder(segment.length + 32)
            var i = 0
            val len = segment.length
            while (i < len) {
                val braceIndex = segment.indexOf('{', i)
                if (braceIndex == -1) {
                    sb.append(segment, i, len)
                    break
                }
                sb.append(segment, i, braceIndex)
                val closeBraceIndex = segment.indexOf('}', braceIndex + 1)
                if (closeBraceIndex == -1) {
                    sb.append(segment, braceIndex, len)
                    break
                }
                val placeholder = segment.substring(braceIndex + 1, closeBraceIndex).uppercase()
                val replacement = when (placeholder) {
                    "TITLE", "TITLE_ELLIPSED" -> cleanTitle
                    "TITLE_SHORT" -> shortTitle
                    "TITLE_ROMAJI", "TITLE_ROMAJI_ELLIPSED" -> cleanRomaji
                    "TITLE_ROMAJI_SHORT" -> shortRomaji
                    "YEAR" -> rawYear
                    "MEDIA_TYPE", "TYPE" -> rawType
                    else -> segment.substring(braceIndex, closeBraceIndex + 1)
                }
                sb.append(replacement)
                i = closeBraceIndex + 1
            }
            sb.toString().cleanedForUseAsPath().trim().take(127).trim()
        }
        .filter { it.isNotBlank() }
        .joinToString("/")

    return result
}

fun CalendarItemWithWatchlist.destinationSubdirectory(autoDownloadPreferences: AutoDownloadPreferences): String {
    downloadSettings?.downloadSubdirectoryOverride?.let { return it }
    return defaultDestinationSubdirectory(autoDownloadPreferences)
}

fun CalendarItemWithWatchlist.defaultDestinationSubdirectory(autoDownloadPreferences: AutoDownloadPreferences): String {
    return watchlistItem?.defaultDestinationSubdirectory(autoDownloadPreferences)
        ?: throw IllegalArgumentException("No watchlist item found for simklId $simklId")
}

fun TrackedWatchlistItem.destinationSubdirectory(
    itemSettings: ItemDownloadSettings?,
    autoDownloadPreferences: AutoDownloadPreferences
): String {
    itemSettings?.downloadSubdirectoryOverride?.let { return it }
    return defaultDestinationSubdirectory(autoDownloadPreferences)
}

fun TrackedWatchlistItem.defaultDestinationSubdirectory(autoDownloadPreferences: AutoDownloadPreferences): String {
    val template = when (type) {
        MediaType.ANIME -> autoDownloadPreferences.defaultDestinationAnime.ifBlank { "anime/{TITLE_ROMAJI}" }
        MediaType.TV -> autoDownloadPreferences.defaultDestinationTv.ifBlank { "series/{TITLE}" }
        MediaType.MOVIE -> autoDownloadPreferences.defaultDestinationMovie.ifBlank { "movies" }
    }
    return formatDestinationSubdirectory(
        template = template,
        title = title,
        titleRomaji = titleRomaji,
        year = null,
        type = type
    )
}
