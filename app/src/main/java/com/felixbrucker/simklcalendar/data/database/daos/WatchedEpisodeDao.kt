package com.felixbrucker.simklcalendar.data.database.daos

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.felixbrucker.simklcalendar.data.database.entities.WatchedEpisode
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchedEpisodeDao {
    @Query("SELECT * FROM watched_episodes")
    fun getAllWatchedEpisodesFlow(): Flow<List<WatchedEpisode>>

    @Query("SELECT * FROM watched_episodes WHERE simklId = :simklId")
    fun getWatchedEpisodesForSimklIdFlow(simklId: Int): Flow<List<WatchedEpisode>>

    @Query("SELECT * FROM watched_episodes WHERE simklId = :simklId")
    suspend fun getWatchedEpisodesForSimklId(simklId: Int): List<WatchedEpisode>

    @Query("SELECT * FROM watched_episodes WHERE simklId IN (:simklIds)")
    suspend fun getWatchedEpisodesForSimklIds(simklIds: List<Int>): List<WatchedEpisode>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatchedEpisodes(episodes: List<WatchedEpisode>)

    @Delete
    suspend fun deleteWatchedEpisodes(episodes: List<WatchedEpisode>)

    @Query("DELETE FROM watched_episodes WHERE simklId = :simklId AND season = :season AND episodeNumber = :episodeNumber")
    suspend fun deleteWatchedEpisode(simklId: Int, season: Int, episodeNumber: Int)

    @Query("DELETE FROM watched_episodes WHERE simklId = :simklId AND season = :season")
    suspend fun deleteWatchedSeason(simklId: Int, season: Int)

    @Query("DELETE FROM watched_episodes")
    suspend fun clearAll()
}
