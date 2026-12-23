package com.felixbrucker.simklcalendar.extensions

import com.felixbrucker.simklcalendar.data.database.entities.CalendarItemWithWatchlist
import com.felixbrucker.simklcalendar.data.database.entities.ItemDownloadSettings
import com.felixbrucker.simklcalendar.data.database.entities.TrackedWatchlistItem
import com.felixbrucker.simklcalendar.data.model.MediaType

fun MediaType.subdirectoryName(): String {
    return when(this) {
        MediaType.MOVIE -> "movies"
        MediaType.TV -> "series"
        MediaType.ANIME -> "anime"
    }
}

fun CalendarItemWithWatchlist.destinationSubdirectory(): String {
    downloadSettings?.downloadSubdirectoryOverride?.let { return it }
    return defaultDestinationSubdirectory()
}

fun CalendarItemWithWatchlist.defaultDestinationSubdirectory(): String {
    return watchlistItem?.defaultDestinationSubdirectory() ?: throw IllegalArgumentException("No watchlist item found for simklId $simklId")
}

fun TrackedWatchlistItem.destinationSubdirectory(itemSettings: ItemDownloadSettings?): String {
    itemSettings?.downloadSubdirectoryOverride?.let { return it }
    return defaultDestinationSubdirectory()
}

fun TrackedWatchlistItem.defaultDestinationSubdirectory(): String {
    val baseSubdirectory = type.subdirectoryName()
    if (type == MediaType.MOVIE) {
        return baseSubdirectory
    }
    val titlePath = (titleRomaji ?: title).take(127).trim().cleanedForUseAsPath()

    return "$baseSubdirectory/$titlePath"
}
