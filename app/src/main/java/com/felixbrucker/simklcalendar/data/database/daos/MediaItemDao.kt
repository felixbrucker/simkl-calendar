package com.felixbrucker.simklcalendar.data.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.felixbrucker.simklcalendar.data.database.entities.MediaEpisode
import com.felixbrucker.simklcalendar.data.database.entities.MediaItem
import com.felixbrucker.simklcalendar.data.database.entities.MediaItemGenre
import com.felixbrucker.simklcalendar.data.database.entities.MediaItemWithDetails
import com.felixbrucker.simklcalendar.data.database.entities.RecommendedMediaItem
import com.felixbrucker.simklcalendar.data.database.entities.RelatedMediaItem
import com.felixbrucker.simklcalendar.data.database.entities.SimilarMediaItem
import kotlinx.coroutines.flow.Flow
import java.time.Instant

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
}
