package com.felixbrucker.simklcalendar.data.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.felixbrucker.simklcalendar.data.database.entities.WatchlistItem
import com.felixbrucker.simklcalendar.data.model.MediaType
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface WatchlistItemDao {
    @Query("SELECT * FROM watchlist_items WHERE simklId = :simklId LIMIT 1")
    fun getWatchlistItemFlow(simklId: Int): Flow<WatchlistItem?>

    @Query("SELECT * FROM watchlist_items WHERE simklId IN (:simklIds)")
    fun getWatchlistItemsFlow(simklIds: List<Int>): Flow<List<WatchlistItem>>

    @Query("SELECT simklId FROM watchlist_items")
    suspend fun getAllWatchlistSimklIds(): List<Int>

    @Query("SELECT simklId FROM watchlist_items WHERE mediaType = :mediaType")
    suspend fun getWatchlistSimklIdsByType(mediaType: MediaType): List<Int>

    @Query("""
        SELECT DISTINCT wi.simklId 
        FROM watchlist_items wi 
        LEFT JOIN media_items mi ON wi.simklId = mi.simklId 
        WHERE wi.mediaType = :mediaType 
          AND (mi.simklId IS NULL OR mi.lastUpdatedAt < :cutoff)
    """)
    suspend fun getWatchlistSimklIdsRequiringMediaItemRefresh(
        mediaType: MediaType,
        cutoff: Instant
    ): List<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatchlistItems(items: List<WatchlistItem>)

    @Query("DELETE FROM watchlist_items WHERE simklId = :simklId")
    suspend fun deleteWatchlistItem(simklId: Int)

    @Query("DELETE FROM watchlist_items")
    suspend fun clearAll()
}
