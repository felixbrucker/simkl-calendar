package com.felixbrucker.simklcalendar.data.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.felixbrucker.simklcalendar.data.database.entities.SeenTrendingItem

@Dao
interface SeenTrendingItemDao {
    @Query("SELECT * FROM seen_trending_items")
    suspend fun getAllSeenTrendingItems(): List<SeenTrendingItem>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSeenTrendingItems(items: List<SeenTrendingItem>)
}
