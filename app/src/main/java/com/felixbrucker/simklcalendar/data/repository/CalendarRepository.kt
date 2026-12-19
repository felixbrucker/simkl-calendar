package com.felixbrucker.simklcalendar.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.felixbrucker.simklcalendar.data.database.daos.CalendarFilteredCounts
import com.felixbrucker.simklcalendar.data.database.daos.CalendarItemDao
import com.felixbrucker.simklcalendar.data.database.daos.WatchlistDao
import com.felixbrucker.simklcalendar.data.database.daos.WatchlistItemDao
import com.felixbrucker.simklcalendar.data.database.entities.CalendarItemWithWatchlist
import com.felixbrucker.simklcalendar.data.database.entities.SimklCalendarStats
import com.felixbrucker.simklcalendar.data.database.entities.TrackedWatchlistItem
import com.felixbrucker.simklcalendar.data.database.entities.WatchlistItem
import com.felixbrucker.simklcalendar.data.model.MediaStatus
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.util.MediaStatusResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

data class CalendarFilterParams(
    val showTv: Boolean,
    val showAnime: Boolean,
    val showMovies: Boolean,
    val filterOnlyPremiers: Boolean,
    val filterOnlyFinales: Boolean,
    val filterOnlyDigitalDvd: Boolean,
    val filterOnlyNotifications: Boolean,
    val query: String,
    val showEarlierReleases: Boolean = false,
    val defaultAiring: Boolean = false,
    val defaultSeasonFinished: Boolean = true,
    val defaultMovieTheater: Boolean = false,
    val defaultMovieDigital: Boolean = true
) {
    val hasSubtypeFilter: Boolean = filterOnlyPremiers || filterOnlyFinales || filterOnlyDigitalDvd
    val allowedTypes: List<String> = buildList {
        if (showTv) add(MediaType.TV.key)
        if (showAnime) add(MediaType.ANIME.key)
        if (showMovies) add(MediaType.MOVIE.key)
        if (isEmpty()) {
            add("__NONE__")
        }
    }
}

@Singleton
class CalendarRepository @Inject constructor(
    private val calendarDao: CalendarItemDao,
    private val watchlistDao: WatchlistDao,
    private val watchlistItemDao: WatchlistItemDao,
    private val mediaStatusResolver: MediaStatusResolver,
) {
    val simklCalendarStats: Flow<List<SimklCalendarStats>> = calendarDao.getSimklCalendarStats()
    val wantedCalendarItems: Flow<List<CalendarItemWithWatchlist>> = calendarDao.getWantedCalendarItems()
    val downloadingCalendarItems: Flow<List<CalendarItemWithWatchlist>> = calendarDao.getDownloadingCalendarItemsFlow()
    val watchlistItems: Flow<List<TrackedWatchlistItem>> = watchlistDao.getAllTrackedItemsFlow()

    suspend fun findCalendarItem(
        primaryKey: String
    ): CalendarItemWithWatchlist? = withContext(Dispatchers.IO) {
        calendarDao.findItem(primaryKey)
    }

    fun getCalendarItemFlow(primaryKey: String): Flow<CalendarItemWithWatchlist?> =
        calendarDao.getItemFlow(primaryKey)

    fun getSortedCalendarItemsForSimklIdFlow(simklId: Int): Flow<List<CalendarItemWithWatchlist>> =
        calendarDao.getSortedItemsForSimklIdFlow(simklId)

    suspend fun getItemsInSeasonOrRelatedItems(
        simklId: Int,
        season: Int?
    ): List<CalendarItemWithWatchlist> = withContext(Dispatchers.IO) {
        calendarDao.getItemsInSeasonOrRelatedItems(simklId, season)
    }

    fun getTrackedWatchlistItemFlow(simklId: Int): Flow<TrackedWatchlistItem?> =
        watchlistDao.getItemFlow(simklId)

    fun getWatchlistItemFlow(simklId: Int): Flow<WatchlistItem?> =
        watchlistItemDao.getWatchlistItemFlow(simklId)

    suspend fun updateMediaStatus(primaryKey: String, status: MediaStatus) = withContext(Dispatchers.IO) {
        calendarDao.updateMediaStatus(primaryKey, status)
    }

    suspend fun updateSeasonMediaStatus(simklId: Int, season: Int, status: MediaStatus) = withContext(Dispatchers.IO) {
        calendarDao.updateSeasonMediaStatus(simklId, season, status, Instant.now())
    }

    suspend fun updateDownloadTaskId(
        primaryKey: String,
        taskId: String?,
        status: MediaStatus,
        taskSize: Long? = null
    ) = withContext(Dispatchers.IO) {
        calendarDao.updateDownloadTaskId(primaryKey, taskId, status, taskSize)
    }

    suspend fun updateDownloadCompleted(primaryKey: String, taskId: String?, status: MediaStatus, filePath: String?) = withContext(Dispatchers.IO) {
        calendarDao.updateDownloadCompleted(primaryKey, taskId, status, filePath)
    }

    suspend fun updateItemAiredStatus(item: CalendarItemWithWatchlist) = withContext(Dispatchers.IO) {
        val calendarItem = item.calendarItem
        if (item.mediaStatus != MediaStatus.NOT_AIRED_YET) return@withContext

        val newStatus = mediaStatusResolver.resolve(item)
        updateMediaStatus(calendarItem.primaryKey, newStatus)
    }

    suspend fun deleteCalendarItem(primaryKey: String) = withContext(Dispatchers.IO) {
        calendarDao.deleteCalendarItemByPrimaryKey(primaryKey)
    }

    fun getFilteredCalendarItemsPaged(
        params: CalendarFilterParams,
        startOfToday: Instant
    ): Flow<PagingData<CalendarItemWithWatchlist>> {
        return Pager(
            config = PagingConfig(
                pageSize = PAGE_SIZE,
                prefetchDistance = PREFETCH_DISTANCE,
                enablePlaceholders = false,
                initialLoadSize = PAGE_SIZE
            ),
            pagingSourceFactory = {
                calendarDao.getFilteredCalendarItemsPagingSource(
                    allowedTypes = params.allowedTypes,
                    hasSubtypeFilter = params.hasSubtypeFilter,
                    premieres = params.filterOnlyPremiers,
                    finales = params.filterOnlyFinales,
                    digitalDvd = params.filterOnlyDigitalDvd,
                    filterOnlyNotifications = params.filterOnlyNotifications,
                    defaultAiring = params.defaultAiring,
                    defaultSeasonFinished = params.defaultSeasonFinished,
                    defaultMovieTheater = params.defaultMovieTheater,
                    defaultMovieDigital = params.defaultMovieDigital,
                    query = params.query,
                    includeEarlier = params.showEarlierReleases,
                    startOfToday = startOfToday
                )
            }
        ).flow.flowOn(Dispatchers.IO)
    }

    fun getFilteredCalendarCounts(
        params: CalendarFilterParams,
        startOfToday: Instant
    ): Flow<CalendarFilteredCounts> {
        return calendarDao.getFilteredCalendarCounts(
            allowedTypes = params.allowedTypes,
            hasSubtypeFilter = params.hasSubtypeFilter,
            premieres = params.filterOnlyPremiers,
            finales = params.filterOnlyFinales,
            digitalDvd = params.filterOnlyDigitalDvd,
            filterOnlyNotifications = params.filterOnlyNotifications,
            defaultAiring = params.defaultAiring,
            defaultSeasonFinished = params.defaultSeasonFinished,
            defaultMovieTheater = params.defaultMovieTheater,
            defaultMovieDigital = params.defaultMovieDigital,
            query = params.query,
            startOfToday = startOfToday
        ).flowOn(Dispatchers.IO)
    }

    companion object {
        private const val PAGE_SIZE = 30
        private const val PREFETCH_DISTANCE = 10
    }
}
