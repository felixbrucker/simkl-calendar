package com.felixbrucker.simklcalendar.data.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.felixbrucker.simklcalendar.data.database.entities.WatchlistItem
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchlistItemDao {
    @Query("SELECT * FROM watchlist_items WHERE simklId = :simklId LIMIT 1")
    fun getWatchlistItemFlow(simklId: Int): Flow<WatchlistItem?>

    @Query("SELECT * FROM watchlist_items WHERE simklId IN (:simklIds)")
    fun getWatchlistItemsFlow(simklIds: List<Int>): Flow<List<WatchlistItem>>

    @Query("SELECT simklId FROM watchlist_items")
    suspend fun getAllWatchlistSimklIds(): List<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatchlistItems(items: List<WatchlistItem>)

    @Query("DELETE FROM watchlist_items WHERE simklId = :simklId")
    suspend fun deleteWatchlistItem(simklId: Int)

    @Query("DELETE FROM watchlist_items")
    suspend fun clearAll()
}
