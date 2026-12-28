package com.felixbrucker.simklcalendar.data.database.daos

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.felixbrucker.simklcalendar.data.database.entities.CalendarItem
import com.felixbrucker.simklcalendar.data.database.entities.CalendarItemWithWatchlist
import com.felixbrucker.simklcalendar.data.database.entities.LocalItemState
import com.felixbrucker.simklcalendar.data.database.entities.SimklCalendarStats
import com.felixbrucker.simklcalendar.data.model.MediaStatus
import kotlinx.coroutines.flow.Flow
import java.time.Instant

data class CalendarFilteredCounts(
    val totalCount: Int,
    val earlierCount: Int
)

data class PrimaryKeyAndFilePath(
    val primaryKey: String,
    val filePath: String
)

@Dao
interface CalendarItemDao {
    @Query("""
        SELECT
            ci.simklId AS simklId,
            CAST(SUM(CASE WHEN ci.watchedAt IS NULL THEN 1 ELSE 0 END) AS INTEGER) AS unwatchedCount,
            CAST(SUM(CASE WHEN ci.watchedAt IS NULL AND ci.date <= (strftime('%s', 'now') * 1000) THEN 1 ELSE 0 END) AS INTEGER) AS unwatchedReleasedCount,
            MIN(CASE WHEN ci.date > (strftime('%s', 'now') * 1000) THEN ci.date ELSE NULL END) AS nextEpisodeDate,
            MAX(CASE WHEN ci.date <= (strftime('%s', 'now') * 1000) THEN ci.date ELSE NULL END) AS lastAiredDate,
            CAST(COALESCE(SUM(CASE WHEN ci.date <= (strftime('%s', 'now') * 1000) AND ci.watchedAt IS NOT NULL THEN 1 ELSE 0 END), 0) AS INTEGER) AS watchedReleasedCount,
            CAST(COALESCE(SUM(CASE WHEN ci.date <= (strftime('%s', 'now') * 1000) THEN 1 ELSE 0 END), 0) AS INTEGER) AS totalReleasedCount,
            CAST(COALESCE(SUM(CASE WHEN ci.date <= (strftime('%s', 'now') * 1000) AND lis.mediaStatus = 'DOWNLOADED' THEN 1 ELSE 0 END), 0) AS INTEGER) AS downloadedReleasedCount,
            CAST(COALESCE(SUM(CASE WHEN ci.date <= (strftime('%s', 'now') * 1000) AND (lis.mediaStatus = 'WANTED' OR lis.mediaStatus = 'DOWNLOADING' OR lis.mediaStatus = 'DOWNLOADED') THEN 1 ELSE 0 END), 0) AS INTEGER) AS totalDownloadableReleasedCount
        FROM calendar_items ci
        LEFT JOIN local_item_state lis ON ci.primaryKey = lis.primaryKey
        GROUP BY ci.simklId
    """)
    fun getSimklCalendarStats(): Flow<List<SimklCalendarStats>>

    @Transaction
    @Query("""
        SELECT ci.* FROM calendar_items ci
        INNER JOIN tracked_watchlist_items twi ON ci.simklId = twi.simklId
        LEFT JOIN notification_settings ns ON ci.simklId = ns.simklId
        WHERE ci.watchedAt IS NULL
        AND twi.type IN (:allowedTypes)
        AND (
            (:hasSubtypeFilter = 0) OR
            (:premieres = 1 AND ci.isSeasonPremiere = 1) OR
            (:finales = 1 AND ci.isSeasonFinale = 1) OR
            (:digitalDvd = 1 AND twi.type = 'movie' AND ci.movieReleaseType = 'DIGITAL')
        )
        AND (
            (:filterOnlyNotifications = 0) OR (
                CASE 
                    WHEN twi.type = 'movie' THEN 
                        CASE 
                            WHEN ci.movieReleaseType = 'THEATER' THEN COALESCE(ns.notifyEveryEpisode, :defaultMovieTheater)
                            ELSE COALESCE(ns.notifyAiredLastEpisode, :defaultMovieDigital)
                        END
                    ELSE 
                        CASE 
                            WHEN ci.isSeasonFinale = 1 THEN (COALESCE(ns.notifyAiredLastEpisode, :defaultSeasonFinished) OR COALESCE(ns.notifyEveryEpisode, :defaultAiring))
                            ELSE COALESCE(ns.notifyEveryEpisode, :defaultAiring)
                        END
                END = 1
            )
        )
        AND (
            :query = '' OR
            twi.title LIKE '%' || :query || '%' OR
            (twi.titleRomaji IS NOT NULL AND twi.titleRomaji LIKE '%' || :query || '%') OR
            (ci.episodeTitle IS NOT NULL AND ci.episodeTitle LIKE '%' || :query || '%')
        )
        AND (:includeEarlier = 1 OR ci.date >= :startOfToday)
        ORDER BY ci.date ASC, twi.title ASC
    """)
    fun getFilteredCalendarItemsPagingSource(
        allowedTypes: List<String>,
        hasSubtypeFilter: Boolean,
        premieres: Boolean,
        finales: Boolean,
        digitalDvd: Boolean,
        filterOnlyNotifications: Boolean,
        defaultAiring: Boolean,
        defaultSeasonFinished: Boolean,
        defaultMovieTheater: Boolean,
        defaultMovieDigital: Boolean,
        query: String,
        includeEarlier: Boolean,
        startOfToday: Instant
    ): PagingSource<Int, CalendarItemWithWatchlist>

    @Query("""
        SELECT
            CAST(COUNT(*) AS INTEGER) AS totalCount,
            CAST(COALESCE(SUM(CASE WHEN ci.date < :startOfToday THEN 1 ELSE 0 END), 0) AS INTEGER) AS earlierCount
        FROM calendar_items ci
        INNER JOIN tracked_watchlist_items twi ON ci.simklId = twi.simklId
        LEFT JOIN notification_settings ns ON ci.simklId = ns.simklId
        WHERE ci.watchedAt IS NULL
        AND twi.type IN (:allowedTypes)
        AND (
            (:hasSubtypeFilter = 0) OR
            (:premieres = 1 AND ci.isSeasonPremiere = 1) OR
            (:finales = 1 AND ci.isSeasonFinale = 1) OR
            (:digitalDvd = 1 AND twi.type = 'movie' AND ci.movieReleaseType = 'DIGITAL')
        )
        AND (
            (:filterOnlyNotifications = 0) OR (
                CASE 
                    WHEN twi.type = 'movie' THEN 
                        CASE 
                            WHEN ci.movieReleaseType = 'THEATER' THEN COALESCE(ns.notifyEveryEpisode, :defaultMovieTheater)
                            ELSE COALESCE(ns.notifyAiredLastEpisode, :defaultMovieDigital)
                        END
                    ELSE 
                        CASE 
                            WHEN ci.isSeasonFinale = 1 THEN (COALESCE(ns.notifyAiredLastEpisode, :defaultSeasonFinished) OR COALESCE(ns.notifyEveryEpisode, :defaultAiring))
                            ELSE COALESCE(ns.notifyEveryEpisode, :defaultAiring)
                        END
                END = 1
            )
        )
        AND (
            :query = '' OR
            twi.title LIKE '%' || :query || '%' OR
            (twi.titleRomaji IS NOT NULL AND twi.titleRomaji LIKE '%' || :query || '%') OR
            (ci.episodeTitle IS NOT NULL AND ci.episodeTitle LIKE '%' || :query || '%')
        )
    """)
    fun getFilteredCalendarCounts(
        allowedTypes: List<String>,
        hasSubtypeFilter: Boolean,
        premieres: Boolean,
        finales: Boolean,
        digitalDvd: Boolean,
        filterOnlyNotifications: Boolean,
        defaultAiring: Boolean,
        defaultSeasonFinished: Boolean,
        defaultMovieTheater: Boolean,
        defaultMovieDigital: Boolean,
        query: String,
        startOfToday: Instant
    ): Flow<CalendarFilteredCounts>

    @Query("""
        SELECT EXISTS (
            SELECT 1 FROM local_item_state WHERE mediaStatus = 'DOWNLOADING'
        )
    """)
    suspend fun hasDownloadingItems(): Boolean

    @Transaction
    @Query("""
        SELECT ci.* FROM calendar_items ci
        INNER JOIN tracked_watchlist_items twi ON ci.simklId = twi.simklId
        INNER JOIN local_item_state lis ON ci.primaryKey = lis.primaryKey
        WHERE lis.mediaStatus = 'DOWNLOADING'
        ORDER BY ci.date ASC, twi.title ASC
    """)
    fun getDownloadingCalendarItemsFlow(): Flow<List<CalendarItemWithWatchlist>>

    @Transaction
    @Query("""
        SELECT ci.* FROM calendar_items ci
        INNER JOIN tracked_watchlist_items twi ON ci.simklId = twi.simklId
        INNER JOIN local_item_state lis ON ci.primaryKey = lis.primaryKey
        WHERE lis.mediaStatus = 'WANTED'
        ORDER BY
            (SELECT MAX(last_ci.date) FROM calendar_items last_ci WHERE last_ci.simklId = ci.simklId) ASC,
            ci.simklId ASC,
            ci.date ASC,
            ci.season ASC,
            ci.episodeNumber ASC
    """)
    fun getWantedCalendarItems(): Flow<List<CalendarItemWithWatchlist>>

    @Transaction
    @Query("""
        SELECT ci.* FROM calendar_items ci 
        LEFT JOIN local_item_state lis ON ci.primaryKey = lis.primaryKey 
        WHERE ci.date > :now 
        OR (ci.date <= :now AND lis.mediaStatus = 'NOT_AIRED_YET')
        ORDER BY ci.date ASC
        """)
    suspend fun getCalendarItemsForAiredAlarm(now: Instant): List<CalendarItemWithWatchlist>

    @Transaction
    @Query("SELECT * FROM calendar_items WHERE simklId = :simklId ORDER BY date ASC")
    suspend fun getItemsForSimklId(simklId: Int): List<CalendarItemWithWatchlist>

    @Transaction
    @Query("SELECT * FROM calendar_items WHERE simklId = :simklId ORDER BY season ASC, episodeNumber ASC, date ASC")
    fun getSortedItemsForSimklIdFlow(simklId: Int): Flow<List<CalendarItemWithWatchlist>>

    @Transaction
    @Query("SELECT * FROM calendar_items WHERE simklId = :simklId ORDER BY date ASC LIMIT 1")
    suspend fun findFirstItemForSimklId(simklId: Int): CalendarItemWithWatchlist?

    @Transaction
    @Query("SELECT * FROM calendar_items WHERE simklId = :simklId AND season = :season ORDER BY date DESC LIMIT 1")
    suspend fun findLastItemForSimklIdInSeason(simklId: Int, season: Int): CalendarItemWithWatchlist?

    @Query("SELECT * FROM calendar_items WHERE simklId IN (:simklIds) ORDER BY date ASC")
    suspend fun getCalendarEntitiesForSimklIds(simklIds: List<Int>): List<CalendarItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalendarItems(items: List<CalendarItem>)

    @Update
    suspend fun updateCalendarItems(items: List<CalendarItem>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLocalItemStates(states: List<LocalItemState>)

    @Query("DELETE FROM calendar_items WHERE primaryKey = :primaryKey")
    suspend fun deleteCalendarItemByPrimaryKey(primaryKey: String)

    @Transaction
    @Query("SELECT * FROM calendar_items WHERE primaryKey = :primaryKey LIMIT 1")
    suspend fun findItem(primaryKey: String): CalendarItemWithWatchlist?

    @Transaction
    @Query("SELECT * FROM calendar_items WHERE primaryKey = :primaryKey LIMIT 1")
    fun getItemFlow(primaryKey: String): Flow<CalendarItemWithWatchlist?>

    @Query("UPDATE calendar_items SET isNotified = 1 WHERE primaryKey = :primaryKey")
    suspend fun markItemAsNotified(primaryKey: String)

    @Query("INSERT OR IGNORE INTO local_item_state (primaryKey) VALUES (:primaryKey)")
    suspend fun ensureLocalStateExists(primaryKey: String)

    @Query("UPDATE local_item_state SET mediaStatus = :status WHERE primaryKey = :primaryKey")
    suspend fun performUpdateMediaStatus(primaryKey: String, status: MediaStatus)

    @Transaction
    suspend fun updateMediaStatus(primaryKey: String, status: MediaStatus) {
        ensureLocalStateExists(primaryKey)
        performUpdateMediaStatus(primaryKey, status)
    }

    @Query("""
        INSERT OR IGNORE INTO local_item_state (primaryKey)
        SELECT primaryKey FROM calendar_items
        WHERE simklId = :simklId AND season = :season AND date <= :now
    """)
    suspend fun ensureLocalStatesExistForSeasonReleased(simklId: Int, season: Int, now: Instant)

    @Query("""
        INSERT OR IGNORE INTO local_item_state (primaryKey)
        SELECT primaryKey FROM calendar_items
        WHERE simklId = :simklId AND season = :season
    """)
    suspend fun ensureLocalStatesExistForSeason(simklId: Int, season: Int)

    @Query("""
        UPDATE local_item_state 
        SET mediaStatus = :status 
        WHERE primaryKey IN (
            SELECT primaryKey FROM calendar_items 
            WHERE simklId = :simklId AND season = :season AND date <= :now
        )
    """)
    suspend fun performUpdateSeasonMediaStatus(simklId: Int, season: Int, status: MediaStatus, now: Instant)

    @Transaction
    suspend fun updateSeasonMediaStatus(simklId: Int, season: Int, status: MediaStatus, now: Instant) {
        ensureLocalStatesExistForSeasonReleased(simklId, season, now)
        performUpdateSeasonMediaStatus(simklId, season, status, now)
    }

    @Query("""
        UPDATE local_item_state 
        SET mediaStatus = :status, 
            downloadTaskId = :taskId, 
            downloadTaskSize = CASE WHEN :taskId IS NULL THEN NULL ELSE :taskSize END 
        WHERE primaryKey = :primaryKey
    """)
    suspend fun performUpdateDownloadTaskId(
        primaryKey: String,
        taskId: String?,
        status: MediaStatus,
        taskSize: Long? = null
    )

    @Transaction
    suspend fun updateDownloadTaskId(
        primaryKey: String,
        taskId: String?,
        status: MediaStatus,
        taskSize: Long? = null
    ) {
        ensureLocalStateExists(primaryKey)
        performUpdateDownloadTaskId(primaryKey, taskId, status, taskSize)
    }

    @Query("""
        UPDATE local_item_state
        SET mediaStatus = :status, 
            downloadTaskId = :taskId,
            downloadTaskSize = CASE WHEN :taskId IS NULL THEN NULL ELSE :taskSize END
        WHERE primaryKey IN (
            SELECT primaryKey FROM calendar_items 
            WHERE simklId = :simklId AND season = :season
        )
    """)
    suspend fun performUpdateSeasonDownloadTaskId(
        simklId: Int,
        season: Int,
        taskId: String?,
        status: MediaStatus,
        taskSize: Long? = null
    )

    @Transaction
    suspend fun updateSeasonDownloadTaskId(
        simklId: Int,
        season: Int,
        taskId: String?,
        status: MediaStatus,
        taskSize: Long? = null
    ) {
        ensureLocalStatesExistForSeason(simklId, season)
        performUpdateSeasonDownloadTaskId(simklId, season, taskId, status, taskSize)
    }

    @Query("""
        UPDATE local_item_state 
        SET mediaStatus = :status, 
            downloadTaskId = :taskId, 
            downloadTaskSize = CASE WHEN :taskId IS NULL THEN NULL ELSE downloadTaskSize END, 
            filePath = :filePath 
        WHERE primaryKey = :primaryKey
    """)
    suspend fun performUpdateDownloadCompleted(
        primaryKey: String,
        taskId: String?,
        status: MediaStatus,
        filePath: String?
    )

    @Transaction
    suspend fun updateDownloadCompleted(
        primaryKey: String,
        taskId: String?,
        status: MediaStatus,
        filePath: String?
    ) {
        ensureLocalStateExists(primaryKey)
        performUpdateDownloadCompleted(primaryKey, taskId, status, filePath)
    }

    @Query("""
        SELECT COALESCE(SUM(task_size), 0) FROM (
            SELECT DISTINCT downloadTaskId, downloadTaskSize AS task_size
            FROM local_item_state
            WHERE mediaStatus = 'DOWNLOADING'
              AND downloadTaskId IS NOT NULL
              AND downloadTaskSize IS NOT NULL
        )
    """)
    fun getPendingDownloadsTotalSizeFlow(): Flow<Long>

    @Query("SELECT primaryKey, filePath FROM local_item_state WHERE filePath IS NOT NULL")
    fun getDownloadedItemFilePathsFlow(): Flow<List<PrimaryKeyAndFilePath>>

    @Query("SELECT COUNT(filePath) FROM local_item_state WHERE filePath IS NOT NULL")
    fun getNumberOfDownloadedItemsFlow(): Flow<Int>

    @Query("UPDATE local_item_state SET filePath = NULL WHERE primaryKey = :primaryKey")
    suspend fun clearFilePath(primaryKey: String)

    @Query("UPDATE local_item_state SET filePath = NULL WHERE primaryKey IN (:primaryKeys)")
    suspend fun clearFilePaths(primaryKeys: List<String>)

    @Query("UPDATE calendar_items SET watchedAt = :watchedAt WHERE simklId = :simklId AND season = :season AND episodeNumber = :episodeNumber")
    suspend fun markEpisodeWatched(simklId: Int, season: Int?, episodeNumber: Int, watchedAt: Instant?)

    @Query("UPDATE calendar_items SET watchedAt = :watchedAt WHERE simklId = :simklId AND season = :season")
    suspend fun markSeasonWatched(simklId: Int, season: Int, watchedAt: Instant?)

    @Query("UPDATE calendar_items SET watchedAt = :watchedAt WHERE simklId = :simklId")
    suspend fun markMovieWatched(simklId: Int, watchedAt: Instant?)

    @Query("DELETE FROM calendar_items WHERE watchedAt IS NOT NULL AND watchedAt < :cutoff")
    suspend fun deleteWatchedItemsOlderThan(cutoff: Instant): Int

    @Query("UPDATE calendar_items SET watchedAt = NULL")
    suspend fun markAllUnwatched()

    @Query("""
        UPDATE calendar_items
        SET watchedAt = NULL
        WHERE season IS NOT NULL
          AND episodeNumber IS NOT NULL
          AND watchedAt IS NOT NULL
          AND NOT EXISTS (
            SELECT 1
            FROM watched_episodes we
            WHERE we.simklId = calendar_items.simklId
              AND we.season = calendar_items.season
              AND we.episodeNumber = calendar_items.episodeNumber
          )
    """)
    suspend fun clearRemovedWatchedEpisodes()

    @Query("""
        UPDATE calendar_items
        SET watchedAt = (
            SELECT we.watchedAt
            FROM watched_episodes we
            WHERE we.simklId = calendar_items.simklId
              AND we.season = calendar_items.season
              AND we.episodeNumber = calendar_items.episodeNumber
        )
        WHERE season IS NOT NULL
          AND episodeNumber IS NOT NULL
          AND EXISTS (
            SELECT 1
            FROM watched_episodes we
            WHERE we.simklId = calendar_items.simklId
              AND we.season = calendar_items.season
              AND we.episodeNumber = calendar_items.episodeNumber
              AND we.watchedAt IS NOT calendar_items.watchedAt
          )
    """)
    suspend fun syncWatchedEpisodesFromTable()

    @Transaction
    @Query("SELECT * FROM calendar_items WHERE simklId = :simklId AND season = :season AND isSeasonFinale = 1 LIMIT 1")
    suspend fun getSeasonFinaleItem(simklId: Int, season: Int): CalendarItemWithWatchlist?

    @Transaction
    @Query("SELECT * FROM calendar_items WHERE simklId = :simklId AND (season = :season OR season IS NULL) ORDER BY date ASC")
    suspend fun getItemsInSeasonOrRelatedItems(simklId: Int, season: Int?): List<CalendarItemWithWatchlist>

    @Transaction
    @Query("""
        SELECT ci.* FROM calendar_items ci
        LEFT JOIN local_item_state lis ON ci.primaryKey = lis.primaryKey
        WHERE ci.simklId = :simklId
          AND ci.season = :season
          AND ci.watchedAt IS NULL
          AND (lis.mediaStatus IS NULL OR lis.mediaStatus NOT IN ('DOWNLOADED', 'DOWNLOADING'))
        ORDER BY ci.date ASC
    """)
    suspend fun getUnwatchedDownloadableSeasonItems(simklId: Int, season: Int): List<CalendarItemWithWatchlist>

    @Transaction
    @Query("""
        SELECT ci.* FROM calendar_items ci
        WHERE ci.simklId = :simklId
          AND ci.season = :season
        ORDER BY ci.date ASC
    """)
    suspend fun getSeasonItems(simklId: Int, season: Int): List<CalendarItemWithWatchlist>
}
