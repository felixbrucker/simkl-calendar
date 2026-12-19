package com.felixbrucker.simklcalendar.data.database.daos

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.felixbrucker.simklcalendar.data.database.entities.DiscoverCandidate
import com.felixbrucker.simklcalendar.data.database.entities.MediaEpisode
import com.felixbrucker.simklcalendar.data.database.entities.MediaItem
import com.felixbrucker.simklcalendar.data.database.entities.MediaItemGenre
import com.felixbrucker.simklcalendar.data.database.entities.MediaItemWithDetails
import com.felixbrucker.simklcalendar.data.database.entities.RecommendedMediaItem
import com.felixbrucker.simklcalendar.data.database.entities.RelatedMediaItem
import com.felixbrucker.simklcalendar.data.database.entities.SimilarMediaItem
import com.felixbrucker.simklcalendar.data.model.MediaType
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

@Dao
interface MediaItemDao {
    @Transaction
    @Query("SELECT * FROM media_items WHERE simklId = :simklId LIMIT 1")
    fun getMediaItemWithDetailsStream(simklId: Int): Flow<MediaItemWithDetails?>

    @Transaction
    @Query("SELECT * FROM media_items WHERE simklId = :simklId LIMIT 1")
    suspend fun getMediaItemWithDetails(simklId: Int): MediaItemWithDetails?

    @Query("SELECT * FROM media_items WHERE simklId = :simklId LIMIT 1")
    suspend fun getMediaItem(simklId: Int): MediaItem?

    @Upsert
    suspend fun upsertMediaItem(item: MediaItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEpisodes(episodes: List<MediaEpisode>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelations(relations: List<RelatedMediaItem>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSimilarItems(items: List<SimilarMediaItem>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecommendedItems(items: List<RecommendedMediaItem>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGenres(genres: List<MediaItemGenre>)

    @Query("DELETE FROM media_item_genres WHERE simklId = :simklId AND genre NOT IN (:keepGenres)")
    suspend fun deleteGenresNotIn(simklId: Int, keepGenres: List<String>)

    @Query("DELETE FROM media_item_genres WHERE simklId = :simklId")
    suspend fun deleteAllGenres(simklId: Int)

    @Query("DELETE FROM related_media_items WHERE simklId = :simklId AND relatedSimklId NOT IN (:keepIds)")
    suspend fun deleteRelationsNotIn(simklId: Int, keepIds: List<Int>)

    @Query("DELETE FROM related_media_items WHERE simklId = :simklId")
    suspend fun deleteAllRelations(simklId: Int)

    @Query("DELETE FROM similar_media_items WHERE simklId = :simklId AND similarSimklId NOT IN (:keepIds)")
    suspend fun deleteSimilarNotIn(simklId: Int, keepIds: List<Int>)

    @Query("DELETE FROM similar_media_items WHERE simklId = :simklId")
    suspend fun deleteAllSimilar(simklId: Int)

    @Query("DELETE FROM recommended_media_items WHERE simklId = :simklId AND recommendedSimklId NOT IN (:keepIds)")
    suspend fun deleteRecommendedNotIn(simklId: Int, keepIds: List<Int>)

    @Query("DELETE FROM recommended_media_items WHERE simklId = :simklId")
    suspend fun deleteAllRecommended(simklId: Int)

    @Query("DELETE FROM media_episodes WHERE simklId = :simklId")
    suspend fun deleteAllEpisodes(simklId: Int)

    @Query("DELETE FROM media_episodes WHERE simklId = :simklId AND (season || '_' || episodeNumber) NOT IN (:keepKeys)")
    suspend fun deleteEpisodesNotIn(simklId: Int, keepKeys: List<String>)

    @Query("DELETE FROM media_items WHERE lastUpdatedAt < :cutoff")
    suspend fun deleteExpiredMediaItems(cutoff: Instant): Int

    @Query("SELECT COUNT(*) FROM media_items")
    fun getMediaItemCountFlow(): Flow<Int>

    @Query("DELETE FROM media_items")
    suspend fun deleteAllMediaItems(): Int

    @Query("""
        SELECT DISTINCT dc.simklId, dc.mediaType
        FROM discover_candidates dc
        LEFT JOIN media_items mi ON dc.simklId = mi.simklId
        WHERE (mi.simklId IS NULL OR mi.lastUpdatedAt < :cutoff)
    """)
    suspend fun getDiscoverCandidateSimklIdsRequiringRefresh(
        cutoff: Instant
    ): List<DiscoverCandidate>

    @Query("""
        SELECT DISTINCT mig.genre
        FROM media_item_genres mig
        INNER JOIN discover_candidates dc ON mig.simklId = dc.simklId
        WHERE mig.genre IS NOT NULL AND mig.genre <> ''
        ORDER BY mig.genre ASC
    """)
    fun getAvailableDiscoverGenresFlow(): Flow<List<String>>

    @Transaction
    @Query("""
        SELECT mi.* FROM discover_candidates dc
        INNER JOIN media_items mi ON dc.simklId = mi.simklId
        WHERE mi.mediaType IN (:allowedTypes)
        AND (:minRating <= 0.0 OR (mi.rating IS NOT NULL AND mi.rating >= :minRating))
        AND (:minYear <= 0 OR (mi.year IS NOT NULL AND mi.year >= :minYear))
        AND (:maxYear <= 0 OR (mi.year IS NOT NULL AND mi.year <= :maxYear))
        AND (:hasDvd = 0 OR mi.mediaType <> 'movie' OR (mi.movie_dvdDate IS NOT NULL AND mi.movie_dvdDate <= :currentDate))
        AND (
            (:includedGenresCount = 0) OR
            (
                (SELECT COUNT(DISTINCT genre) FROM media_item_genres WHERE simklId = mi.simklId AND genre IN (:includedGenres)) = :includedGenresCount
            )
        )
        AND (
            (:hasExcludedGenres = 0) OR
            (mi.simklId NOT IN (SELECT simklId FROM media_item_genres WHERE genre IN (:excludedGenres)))
        )
        AND (
            (:hasAnimeTypeFilter = 0) OR
            (mi.mediaType <> 'anime') OR
            (mi.anime_animeType IS NULL AND 'unknown' IN (:selectedAnimeTypes)) OR
            (mi.anime_animeType IN (:selectedAnimeTypes))
        )
        AND (
            (:includeIgnored = 1) OR
            (mi.simklId NOT IN (SELECT simklId FROM ignored_media_items))
        )
        AND (
            (:searchQuery = '' OR :searchQuery IS NULL) OR
            (
                mi.title LIKE '%' || :searchQuery || '%' OR
                mi.titleRomaji LIKE '%' || :searchQuery || '%' OR
                mi.description LIKE '%' || :searchQuery || '%' OR
                mi.simklId IN (SELECT simklId FROM media_item_genres WHERE genre LIKE '%' || :searchQuery || '%') OR
                CAST(mi.year AS TEXT) LIKE '%' || :searchQuery || '%' OR
                CAST(mi.series_endYear AS TEXT) LIKE '%' || :searchQuery || '%' OR
                CAST(mi.anime_endYear AS TEXT) LIKE '%' || :searchQuery || '%' OR
                CAST(mi.anime_seasonYear AS TEXT) LIKE '%' || :searchQuery || '%'
            )
        )
        ORDER BY COALESCE(mi.rating, 0.0) DESC
    """)
    fun getFilteredDiscoverMediaItemsPagingSource(
        allowedTypes: List<MediaType>,
        minRating: Float,
        minYear: Int,
        maxYear: Int,
        hasDvd: Boolean,
        currentDate: LocalDate,
        includedGenresCount: Int,
        includedGenres: List<String>,
        hasExcludedGenres: Boolean,
        excludedGenres: List<String>,
        hasAnimeTypeFilter: Boolean,
        selectedAnimeTypes: List<String>,
        includeIgnored: Boolean,
        searchQuery: String
    ): PagingSource<Int, MediaItemWithDetails>

    @Query("SELECT MIN(mi.year) FROM discover_candidates dc INNER JOIN media_items mi ON dc.simklId = mi.simklId WHERE mi.year > 0")
    fun getMinDiscoverYearFlow(): Flow<Int?>

    @Query("SELECT MAX(mi.year) FROM discover_candidates dc INNER JOIN media_items mi ON dc.simklId = mi.simklId WHERE mi.year > 0")
    fun getMaxDiscoverYearFlow(): Flow<Int?>
}
