package com.felixbrucker.simklcalendar.data.database.daos

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.felixbrucker.simklcalendar.data.database.entities.TrendingEntry
import com.felixbrucker.simklcalendar.data.database.entities.TrendingMediaItem
import com.felixbrucker.simklcalendar.data.model.MediaType
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Dao
interface TrendingEntryDao {
    @Query("""
        SELECT DISTINCT mig.genre
        FROM media_item_genres mig
        INNER JOIN trending_entries te ON mig.simklId = te.simklId
        WHERE mig.genre IS NOT NULL AND mig.genre <> ''
        ORDER BY mig.genre ASC
    """)
    fun getAvailableTrendingGenresFlow(): Flow<List<String>>

    @Transaction
    @Query("""
        SELECT te.* FROM trending_entries te
        LEFT JOIN media_items mi ON te.simklId = mi.simklId
        WHERE te.mediaType IN (:allowedTypes)
        AND (
            (:excludeOnMyLists = 0) OR
            (te.simklId NOT IN (SELECT simklId FROM watchlist_items))
        )
        AND (:minRating <= 0.0 OR mi.rating >= :minRating)
        AND (:minYear <= 0 OR mi.year >= :minYear)
        AND (:hasDvd = 0 OR te.mediaType <> 'movie' OR (mi.movie_dvdDate IS NOT NULL AND mi.movie_dvdDate <= :currentDate))
        AND (
            (:includedGenresCount = 0) OR
            (
                (SELECT COUNT(DISTINCT genre) FROM media_item_genres WHERE simklId = te.simklId AND genre IN (:includedGenres)) = :includedGenresCount
            )
        )
        AND (
            (:hasExcludedGenres = 0) OR
            (te.simklId NOT IN (SELECT simklId FROM media_item_genres WHERE genre IN (:excludedGenres)))
        )
        AND (
            (:includeIgnored = 1) OR
            (te.simklId NOT IN (SELECT simklId FROM ignored_media_items))
        )
        AND (
            (:searchQuery = '' OR :searchQuery IS NULL) OR
            (
                mi.title LIKE '%' || :searchQuery || '%' OR
                mi.titleRomaji LIKE '%' || :searchQuery || '%' OR
                mi.description LIKE '%' || :searchQuery || '%' OR
                te.simklId IN (SELECT simklId FROM media_item_genres WHERE genre LIKE '%' || :searchQuery || '%') OR
                CAST(mi.year AS TEXT) LIKE '%' || :searchQuery || '%' OR
                CAST(mi.series_endYear AS TEXT) LIKE '%' || :searchQuery || '%' OR
                CAST(mi.anime_endYear AS TEXT) LIKE '%' || :searchQuery || '%' OR
                CAST(mi.anime_seasonYear AS TEXT) LIKE '%' || :searchQuery || '%'
            )
        )
        ORDER BY te.rank ASC
    """)
    fun getFilteredTrendingMediaItemsPagingSource(
        allowedTypes: List<MediaType>,
        excludeOnMyLists: Boolean,
        minRating: Float,
        minYear: Int,
        hasDvd: Boolean,
        currentDate: LocalDate,
        includedGenresCount: Int,
        includedGenres: List<String>,
        hasExcludedGenres: Boolean,
        excludedGenres: List<String>,
        includeIgnored: Boolean,
        searchQuery: String
    ): PagingSource<Int, TrendingMediaItem>

    @Query("SELECT MIN(mi.year) FROM trending_entries te INNER JOIN media_items mi ON te.simklId = mi.simklId WHERE mi.year > 0")
    fun getMinTrendingYearFlow(): Flow<Int?>

    @Query("SELECT MAX(mi.year) FROM trending_entries te INNER JOIN media_items mi ON te.simklId = mi.simklId WHERE mi.year > 0")
    fun getMaxTrendingYearFlow(): Flow<Int?>

    @Query("""
        SELECT DISTINCT te.simklId 
        FROM trending_entries te 
        LEFT JOIN media_items mi ON te.simklId = mi.simklId 
        WHERE te.mediaType = :mediaType 
          AND (mi.simklId IS NULL OR mi.lastUpdatedAt < :cutoff)
    """)
    suspend fun getTrendingSimklIdsRequiringMediaItemRefresh(
        mediaType: MediaType,
        cutoff: Instant = Instant.now().minus(24, ChronoUnit.HOURS)
    ): List<Int>

    @Query("SELECT DISTINCT te.simklId FROM trending_entries te WHERE te.mediaType = :mediaType AND te.simklId NOT IN (SELECT simklId FROM seen_trending_items)")
    suspend fun getUnseenTrendingSimklIds(mediaType: MediaType): List<Int>

    @Transaction
    @Query("""
        SELECT te.* FROM trending_entries te
        WHERE te.mediaType = :mediaType
          AND te.simklId NOT IN (SELECT simklId FROM seen_trending_items)
          AND te.simklId NOT IN (SELECT simklId FROM watchlist_items)
        ORDER BY te.rank ASC
    """)
    suspend fun getUnseenUntrackedTrendingMediaItems(mediaType: MediaType): List<TrendingMediaItem>

    @Transaction
    suspend fun replaceTrendingEntriesForType(mediaType: MediaType, entries: List<TrendingEntry>) {
        deleteTrendingEntriesForType(mediaType)
        insertTrendingEntries(entries)
    }

    @Query("DELETE FROM trending_entries WHERE mediaType = :mediaType")
    suspend fun deleteTrendingEntriesForType(mediaType: MediaType)

    @Query("SELECT COUNT(*) FROM trending_entries WHERE mediaType = :mediaType")
    suspend fun getTrendingEntriesCountForType(mediaType: MediaType): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrendingEntries(entries: List<TrendingEntry>)

    @Query("DELETE FROM trending_entries")
    suspend fun clearAll()
}
