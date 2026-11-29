package com.felixbrucker.simklcalendar.data.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import com.felixbrucker.simklcalendar.data.database.entities.SeenTrendingItem

@Dao
interface SeenTrendingItemDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSeenTrendingItems(items: List<SeenTrendingItem>)
}
