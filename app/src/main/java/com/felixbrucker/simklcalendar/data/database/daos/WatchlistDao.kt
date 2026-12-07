package com.felixbrucker.simklcalendar.data.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.felixbrucker.simklcalendar.data.database.entities.TrackedWatchlistItem
import com.felixbrucker.simklcalendar.data.model.MediaType
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.temporal.ChronoUnit

@Dao
interface WatchlistDao {
    @Query("SELECT * FROM tracked_watchlist_items")
    fun getAllTrackedItemsFlow(): Flow<List<TrackedWatchlistItem>>

    @Query("SELECT simklId FROM tracked_watchlist_items")
    suspend fun getAllTrackedIds(): List<Int>

    @Query("SELECT simklId FROM tracked_watchlist_items WHERE type IN (:types)")
    suspend fun getTrackedIdsByTypes(types: List<MediaType>): List<Int>

    @Query("SELECT * FROM tracked_watchlist_items WHERE simklId = :simklId LIMIT 1")
    suspend fun getItem(simklId: Int): TrackedWatchlistItem?

    @Query("SELECT * FROM tracked_watchlist_items WHERE simklId = :simklId LIMIT 1")
    fun getItemFlow(simklId: Int): Flow<TrackedWatchlistItem?>

    @Query("SELECT * FROM tracked_watchlist_items WHERE simklId IN (:simklIds)")
    suspend fun getTrackedItemsBySimklIds(simklIds: List<Int>): List<TrackedWatchlistItem>

    @Query("SELECT * FROM tracked_watchlist_items WHERE type IN (:types)")
    suspend fun getTrackedItemsByTypes(types: List<MediaType>): List<TrackedWatchlistItem>

    @Query("SELECT simklId FROM tracked_watchlist_items WHERE type = :type AND (lastSyncedAt IS NULL OR lastSyncedAt < :cutoff)")
    suspend fun getItemIdsNeedingSync(type: MediaType, cutoff: Instant): List<Int>

    @Query("""
        SELECT DISTINCT twi.simklId 
        FROM tracked_watchlist_items twi 
        LEFT JOIN media_items mi ON twi.simklId = mi.simklId 
        WHERE twi.type = :mediaType 
          AND (mi.simklId IS NULL OR mi.lastUpdatedAt < :cutoff)
    """)
    suspend fun getTrackedSimklIdsRequiringMediaItemRefresh(
        mediaType: MediaType,
        cutoff: Instant = Instant.now().minus(24, ChronoUnit.HOURS)
    ): List<Int>

    @Query("UPDATE tracked_watchlist_items SET lastSyncedAt = :lastSyncedAt WHERE simklId IN (:simklIds)")
    suspend fun updateLastSyncedAt(simklIds: List<Int>, lastSyncedAt: Instant)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<TrackedWatchlistItem>)

    @Update
    suspend fun updateItems(items: List<TrackedWatchlistItem>)

    @Query("DELETE FROM tracked_watchlist_items WHERE simklId = :simklId")
    suspend fun deleteItem(simklId: Int)

    @Query("DELETE FROM tracked_watchlist_items")
    suspend fun clearAll()
}
