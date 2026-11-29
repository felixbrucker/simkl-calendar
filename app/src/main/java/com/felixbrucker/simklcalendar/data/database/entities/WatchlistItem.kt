package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.model.WatchlistStatus

@Entity(
    tableName = "watchlist_items",
    indices = [Index(value = ["mediaType"])]
)
data class WatchlistItem(
    @PrimaryKey val simklId: Int,
    val mediaType: MediaType,
    val status: WatchlistStatus? = null
)
