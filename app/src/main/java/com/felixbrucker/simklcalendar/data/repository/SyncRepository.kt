package com.felixbrucker.simklcalendar.data.repository

import com.felixbrucker.simklcalendar.data.database.daos.CalendarItemDao
import com.felixbrucker.simklcalendar.data.database.daos.ItemDownloadSettingsDao
import com.felixbrucker.simklcalendar.data.database.daos.NotificationSettingDao
import com.felixbrucker.simklcalendar.data.database.daos.SeenTrendingItemDao
import com.felixbrucker.simklcalendar.data.database.daos.TrendingEntryDao
import com.felixbrucker.simklcalendar.data.database.daos.UserTokenDao
import com.felixbrucker.simklcalendar.data.database.daos.WatchedEpisodeDao
import com.felixbrucker.simklcalendar.data.database.daos.WatchlistDao
import com.felixbrucker.simklcalendar.data.database.daos.WatchlistItemDao
import com.felixbrucker.simklcalendar.data.database.entities.CalendarItem
import com.felixbrucker.simklcalendar.data.database.entities.LocalItemState
import com.felixbrucker.simklcalendar.data.database.entities.NotificationSetting
import com.felixbrucker.simklcalendar.data.database.entities.SeenTrendingItem
import com.felixbrucker.simklcalendar.data.database.entities.TrackedWatchlistItem
import com.felixbrucker.simklcalendar.data.database.entities.TrendingEntry
import com.felixbrucker.simklcalendar.data.database.entities.WatchedEpisode
import com.felixbrucker.simklcalendar.data.database.entities.WatchlistItem
import com.felixbrucker.simklcalendar.data.model.MediaStatus
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.model.MovieReleaseType
import com.felixbrucker.simklcalendar.data.model.WatchlistStatus
import com.felixbrucker.simklcalendar.data.network.AuthenticatedSimklApiService
import com.felixbrucker.simklcalendar.data.network.PublicSimklApiService
import com.felixbrucker.simklcalendar.data.network.SimklV2CalendarEntry
import com.felixbrucker.simklcalendar.data.network.SimklV2Metadata
import com.felixbrucker.simklcalendar.data.network.SyncMovieItem
import com.felixbrucker.simklcalendar.data.network.SyncSeasonItem
import com.felixbrucker.simklcalendar.data.network.SyncShowItem
import com.felixbrucker.simklcalendar.data.preferences.AppSettingsRepository
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadRepository
import com.felixbrucker.simklcalendar.data.preferences.NotificationRepository
import com.felixbrucker.simklcalendar.data.preferences.SyncMetadataRepository
import com.felixbrucker.simklcalendar.data.util.DateUtil
import com.felixbrucker.simklcalendar.data.util.MediaStatusResolver
import com.felixbrucker.simklcalendar.receiver.alarm.AlarmScheduler
import com.felixbrucker.simklcalendar.receiver.notification.NotificationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

internal data class SyncResult(
    val hasWatchlistItemChanges: Boolean = false,
    val hasCalendarItemChanges: Boolean = false,
    val hasWantedItems: Boolean = false,
    val newlyCreatedWatchlistItemIds: Set<Int> = emptySet(),
)

private data class SyncItemDetailResult(
    val newItem: TrackedWatchlistItem,
    val calendarItems: List<Pair<CalendarItem, MediaStatus>> = emptyList()
)

private data class FetchedCalendarJson(
    val mediaType: MediaType,
    val relevantEntries: List<SimklV2CalendarEntry>,
    val metadataMap: Map<String, SimklV2Metadata>
)


@Singleton
class SyncRepository @Inject constructor(
    private val tokenDao: UserTokenDao,
    private val calendarDao: CalendarItemDao,
    private val settingDao: NotificationSettingDao,
    private val watchlistDao: WatchlistDao,
    private val watchedDao: WatchedEpisodeDao,
    private val itemDownloadSettingsDao: ItemDownloadSettingsDao,
    private val publicSimklApiService: PublicSimklApiService,
    private val authenticatedSimklApiService: AuthenticatedSimklApiService,
    private val notificationRepo: NotificationRepository,
    private val appSettingsRepo: AppSettingsRepository,
    private val syncMetadataRepo: SyncMetadataRepository,
    private val autoDownloadRepo: AutoDownloadRepository,
    private val downloadRepository: DownloadRepository,
    private val mediaStatusResolver: MediaStatusResolver,
    private val alarmScheduler: AlarmScheduler,
    private val trendingEntryDao: TrendingEntryDao,
    private val watchlistItemDao: WatchlistItemDao,
    private val seenTrendingItemDao: SeenTrendingItemDao,
    private val mediaRepository: MediaRepository,
    private val notificationManager: NotificationManager,
) {

    companion object {
        private const val TAG = "SyncRepository"
    }

    suspend fun syncCalendar(force: Boolean = false) = withContext(Dispatchers.IO) {
        val token = tokenDao.getActiveToken()
        if (token == null || token.accessToken.isEmpty()) {
            Timber.tag(TAG).w("Skipping syncCalendar: user is not authenticated")
            return@withContext
        }
        val watchlistSyncResult = syncWatchlist(forceFullSync = force)
        val detailsSyncResult = syncWatchlistItemDetails(force = force)
        refreshTrackedMediaItems()
        val lastJsonSyncTimestamp = syncMetadataRepo.preferencesFlow.first().lastCalendarJsonSync
        val newlyCreatedIds = watchlistSyncResult.newlyCreatedWatchlistItemIds
        val forceCalendarJsonSync = force || newlyCreatedIds.isNotEmpty()
        // If calendar jsons haven't been synced in >6h, sync calendar jsons
        // (or force if newly created watchlist items exist)
        val calendarJsonSyncResult = syncCalendarJsons(forceFullSync = forceCalendarJsonSync)
        // Backfill missing past episodes for newly created items (if any)
        // and if month changed and > 1 day since last sync
        val backfillSyncResult = backfillPastEpisodes(
            lastSyncTimestamp = if (force) 0L else lastJsonSyncTimestamp,
            targetSimklIds = newlyCreatedIds
        )
        if (watchlistSyncResult.hasWantedItems || detailsSyncResult.hasWantedItems || calendarJsonSyncResult.hasWantedItems || backfillSyncResult.hasWantedItems) {
            downloadRepository.searchAndDownloadWantedItems()
        }
        if (watchlistSyncResult.hasCalendarItemChanges || detailsSyncResult.hasCalendarItemChanges || calendarJsonSyncResult.hasCalendarItemChanges || backfillSyncResult.hasCalendarItemChanges) {
            alarmScheduler.scheduleAllItemsAiredAlarms()
        }
    }

    /**
     * Performs lightweight watchlist and watched history synchronization.
     * Uses /sync/activities timestamp to determine if changes exist.
     * Only transfers tiny JSON payloads on delta updates.
     */
    internal suspend fun syncWatchlist(forceFullSync: Boolean = false): SyncResult = withContext(Dispatchers.IO) {
        val token = tokenDao.getActiveToken()
        if (token == null || token.accessToken.isEmpty()) {
            Timber.tag(TAG).w("Skipping syncWatchlist: user is not authenticated")
            return@withContext SyncResult()
        }
        var changesDetected = false
        val newlyCreatedIds = mutableSetOf<Int>()

        try {
            // Phase 1: Check /sync/activities to see if any library changes occurred
            val activities = authenticatedSimklApiService.getSyncActivities()

            val currentActivitiesTimestamp = activities.all
            val savedTimestamp = if (forceFullSync) null else syncMetadataRepo.preferencesFlow.first().lastActivitiesAll

            val shouldFetchDeltas = savedTimestamp == null || (currentActivitiesTimestamp != null && currentActivitiesTimestamp != savedTimestamp)

            if (shouldFetchDeltas) {
                Timber.tag(TAG).i("Watchlist Sync: Calling /sync/all-items (forceFullSync=$forceFullSync, saved=$savedTimestamp, current=$currentActivitiesTimestamp)")

                val syncResponse = authenticatedSimklApiService.getSyncAllItems(
                    dateFrom = savedTimestamp,
                )

                val collectedSimklIds = mutableSetOf<Int>()
                syncResponse.shows?.forEach { collectedSimklIds.add(it.show.ids.simkl) }
                syncResponse.anime?.forEach { collectedSimklIds.add(it.show.ids.simkl) }
                syncResponse.movies?.forEach { collectedSimklIds.add(it.movie.ids.simkl) }

                val existingTrackedMap = watchlistDao
                    .getTrackedItemsBySimklIds(collectedSimklIds.toList())
                    .associateBy { it.simklId }
                val trackedToInsert = mutableMapOf<Int, TrackedWatchlistItem>()
                val trackedToUpdate = mutableMapOf<Int, TrackedWatchlistItem>()
                val trackedToDelete = mutableSetOf<Int>()

                fun processWatchlistItem(status: WatchlistStatus, newItem: TrackedWatchlistItem) {
                    val existing = existingTrackedMap[newItem.simklId]
                    if (status != WatchlistStatus.WATCHING && status != WatchlistStatus.PLAN_TO_WATCH) {
                        if (existing != null) {
                            trackedToDelete.add(newItem.simklId)
                        }

                        return
                    }

                    if (existing == null) {
                        val currentInsert = trackedToInsert[newItem.simklId]
                        trackedToInsert[newItem.simklId] = currentInsert?.updatedWith(newItem) ?: newItem

                        return
                    }

                    val base = trackedToUpdate[newItem.simklId] ?: existing
                    val updated = base.updatedWith(newItem)
                    if (updated != base) {
                        trackedToUpdate[newItem.simklId] = updated
                    }
                }

                val newWatchedEpisodes = mutableListOf<WatchedEpisode>()

                fun extractWatched(simklId: Int, seasons: List<SyncSeasonItem>?) {
                    seasons?.forEach { seasonItem ->
                        val sNum = seasonItem.number
                        seasonItem.episodes?.forEach { epItem ->
                            if (!epItem.watchedAt.isNullOrBlank()) {
                                val watchedInstant = DateUtil.parseToInstant(epItem.watchedAt)
                                newWatchedEpisodes.add(
                                    WatchedEpisode(
                                        simklId = simklId,
                                        season = sNum,
                                        episodeNumber = epItem.number,
                                        watchedAt = watchedInstant
                                    )
                                )
                            }
                        }
                    }
                }

                val allWatchlistItems = mutableListOf<WatchlistItem>()

                // Process TV Shows
                syncResponse.shows?.forEach { item ->
                    val statusEnum = WatchlistStatus.fromString(item.status)
                    allWatchlistItems.add(WatchlistItem(simklId = item.show.ids.simkl, mediaType = MediaType.TV, status = statusEnum))
                    val trackedWatchlistItem = TrackedWatchlistItem.fromShowItem(item, type = MediaType.TV)
                    extractWatched(trackedWatchlistItem.simklId, item.seasons)
                    processWatchlistItem(
                        status = statusEnum,
                        newItem = trackedWatchlistItem,
                    )
                }

                // Process Anime
                syncResponse.anime?.forEach { item ->
                    val statusEnum = WatchlistStatus.fromString(item.status)
                    allWatchlistItems.add(WatchlistItem(simklId = item.show.ids.simkl, mediaType = MediaType.ANIME, status = statusEnum))
                    val trackedWatchlistItem = TrackedWatchlistItem.fromShowItem(item, type = MediaType.ANIME)
                    extractWatched(trackedWatchlistItem.simklId, item.seasons)
                    processWatchlistItem(
                        status = statusEnum,
                        newItem = trackedWatchlistItem,
                    )
                }

                // Process Movies
                syncResponse.movies?.forEach { item ->
                    val statusEnum = WatchlistStatus.fromString(item.status)
                    allWatchlistItems.add(WatchlistItem(simklId = item.movie.ids.simkl, mediaType = MediaType.MOVIE, status = statusEnum))
                    val trackedWatchlistItem = TrackedWatchlistItem.fromMovieItem(item)
                    processWatchlistItem(
                        status = statusEnum,
                        newItem = trackedWatchlistItem,
                    )
                }

                if (allWatchlistItems.isNotEmpty()) {
                    if (savedTimestamp == null) {
                        watchlistItemDao.clearAll()
                    }
                    watchlistItemDao.insertWatchlistItems(allWatchlistItems)
                    Timber.tag(TAG).i("Synced ${allWatchlistItems.size} WatchlistItem entries into DB")
                }


                // Remove tracked items no longer in user's active watchlist
                if (trackedToDelete.isNotEmpty()) {
                    for (simklId in trackedToDelete) {
                        watchlistDao.deleteItem(simklId)
                    }
                    Timber.tag(TAG).d("Deleted ${trackedToDelete.size} untracked watchlist items from DB")
                }

                if (trackedToInsert.isNotEmpty()) {
                    watchlistDao.insertItems(trackedToInsert.values.toList())
                    newlyCreatedIds.addAll(trackedToInsert.keys)
                    Timber.tag(TAG).d("Inserted ${trackedToInsert.size} new tracked watchlist items into DB")

                    // Initialize default notification settings for newly inserted shows
                    try {
                        val notifPrefs = notificationRepo.preferencesFlow.first()
                        val defaultAiring = notifPrefs.defaultNotifyAiring
                        val defaultSeasonFinished = notifPrefs.defaultNotifySeasonFinished
                        val defaultMovieTheater = notifPrefs.defaultNotifyMovieTheater
                        val defaultMovieDigital = notifPrefs.defaultNotifyMovieDigital

                        val newSettings = trackedToInsert.values.map { item ->
                            val isMovie = item.type == MediaType.MOVIE
                            NotificationSetting(
                                simklId = item.simklId,
                                notifyEveryEpisode = if (isMovie) defaultMovieTheater else defaultAiring,
                                notifyAiredLastEpisode = if (isMovie) defaultMovieDigital else defaultSeasonFinished
                            )
                        }
                        settingDao.insertSettings(newSettings)
                    } catch (e: Exception) {
                        Timber.tag(TAG).e(e, "Error initializing default notification settings")
                    }
                }
                if (trackedToUpdate.isNotEmpty()) {
                    watchlistDao.updateItems(trackedToUpdate.values.toList())
                    Timber.tag(TAG).d("Updated ${trackedToUpdate.size} changed tracked watchlist items in DB")
                }

                if (savedTimestamp == null) {
                    watchedDao.clearAll()
                    calendarDao.markAllUnwatched()
                } else {
                    // Remove any WatchedEpisode entities in our DB that aren't present in the list returned by the API
                    val existingWatched = watchedDao.getWatchedEpisodesForSimklIds(collectedSimklIds.toList())
                    val newWatchedEpisodesBySimklId = newWatchedEpisodes.groupBy { it.simklId }
                    val existingWatchedBySimklId = existingWatched.groupBy { it.simklId }
                    val allWatchedToRemove = mutableListOf<WatchedEpisode>()
                    newWatchedEpisodesBySimklId.forEach { (simklId, newWatchedEpisodes) ->
                        val existingEpisodes = existingWatchedBySimklId[simklId] ?: emptyList()
                        val newWatchedKeys = newWatchedEpisodes.map { Triple(it.simklId, it.season, it.episodeNumber) }.toSet()
                        val watchedToRemove = existingEpisodes.filter {
                            Triple(it.simklId, it.season, it.episodeNumber) !in newWatchedKeys
                        }
                        allWatchedToRemove.addAll(watchedToRemove)
                    }

                    if (allWatchedToRemove.isNotEmpty()) {
                        watchedDao.deleteWatchedEpisodes(allWatchedToRemove)
                        for (removed in allWatchedToRemove) {
                            calendarDao.markEpisodeWatched(
                                simklId = removed.simklId,
                                season = removed.season,
                                episodeNumber = removed.episodeNumber,
                                watchedAt = null
                            )
                        }
                        Timber.tag(TAG).d("Removed ${allWatchedToRemove.size} WatchedEpisode entities not present in API response")
                    }
                }

                if (newWatchedEpisodes.isNotEmpty()) {
                    watchedDao.insertWatchedEpisodes(newWatchedEpisodes)
                    for (watched in newWatchedEpisodes) {
                        calendarDao.markEpisodeWatched(
                            simklId = watched.simklId,
                            season = watched.season,
                            episodeNumber = watched.episodeNumber,
                            watchedAt = watched.watchedAt
                        )
                    }
                }

                if (!currentActivitiesTimestamp.isNullOrEmpty()) {
                    syncMetadataRepo.setLastActivitiesAll(currentActivitiesTimestamp)
                }
                changesDetected = true
            } else {
                Timber.tag(TAG).i("Watchlist Sync: /sync/activities timestamp unchanged ($savedTimestamp), skipping /sync/all-items")
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error during watchlist sync")
        }

        // Automatic cleanup of old watched calendar items (> 30 days)
        cleanupOldWatchedCalendarItems()

        SyncResult(
            hasWatchlistItemChanges = changesDetected,
            newlyCreatedWatchlistItemIds = newlyCreatedIds,
        )
    }

    suspend fun syncTrending(force: Boolean = false) = withContext(Dispatchers.IO) {
        val oneHourMillis = 60 * 60 * 1000L
        val nowMillis = System.currentTimeMillis()
        val mediaTypes = listOf(
            "movies" to MediaType.MOVIE,
            "tv" to MediaType.TV,
            "anime" to MediaType.ANIME
        )
        val syncMetadata = syncMetadataRepo.preferencesFlow.first()
        val notifPrefs = notificationRepo.preferencesFlow.first()
        val appSettings = appSettingsRepo.preferencesFlow.first()
        val trendingPeriod = appSettings.trendingPeriod
        val semaphore = Semaphore(16)

        coroutineScope {
            mediaTypes.map { (typeKey, mediaType) ->
                async {
                    val lastSyncKey = "trending_last_mod_${trendingPeriod}_$typeKey"
                    val lastHeaderKey = "trending_header_${trendingPeriod}_$typeKey"

                    val hasEntries = trendingEntryDao.getTrendingEntriesCountForType(mediaType) > 0

                    val lastSyncTimestamp = if (force || !hasEntries) 0L else syncMetadata.trendingLastModifiedAt[lastSyncKey] ?: 0L
                    val savedHeader = if (force || !hasEntries) null else syncMetadata.trendingLastModifiedHeader[lastHeaderKey]

                    val isOverOneHour = (nowMillis - lastSyncTimestamp) >= oneHourMillis
                    if (lastSyncTimestamp > 0L && !isOverOneHour) {
                        return@async
                    }

                    val response = semaphore.withPermit {
                        publicSimklApiService.getTrending(
                            type = typeKey,
                            period = trendingPeriod,
                            ifModifiedSince = savedHeader
                        )
                    }

                    if (response.code() == 304) {
                        syncMetadataRepo.setTrendingLastModifiedAt(lastSyncKey, nowMillis)
                        return@async
                    }

                    if (!response.isSuccessful) {
                        Timber.tag(TAG).w("HTTP ${response.code()} for trending $typeKey")
                        return@async
                    }

                    val trendingItems = response.body() ?: return@async

                    val responseHeader = response.headers()["Last-Modified"]
                    val parsedHeaderMillis = DateUtil.parseHttpDateToMillis(responseHeader) ?: nowMillis
                    syncMetadataRepo.setTrendingLastModifiedAt(lastSyncKey, parsedHeaderMillis)
                    syncMetadataRepo.setTrendingLastModifiedHeader(lastHeaderKey, responseHeader ?: "")

                    val entries = trendingItems.mapIndexed { index, item ->
                        TrendingEntry(
                            mediaType = mediaType,
                            rank = index + 1,
                            simklId = item.ids.simklId
                        )
                    }

                    trendingEntryDao.replaceTrendingEntriesForType(mediaType, entries)

                    // 1. Immediately refresh expired MediaItems for this mediaType concurrently
                    // using the shared semaphore
                    val simklIdsToRefresh = trendingEntryDao.getTrendingSimklIdsRequiringMediaItemRefresh(mediaType)
                    if (simklIdsToRefresh.isNotEmpty()) {
                        simklIdsToRefresh.map { simklId ->
                            async {
                                semaphore.withPermit {
                                    try {
                                        mediaRepository.refreshMediaItem(simklId = simklId, mediaType = mediaType)
                                    } catch (e: Exception) {
                                        Timber.tag(TAG).e(e, "Error refreshing media item for trending simklId=$simklId")
                                    }
                                }
                            }
                        }.awaitAll()
                    }

                    // 2. Obtain unseen + untracked items FIRST before updating seen_trending_items
                    val shouldNotify = when (mediaType) {
                        MediaType.MOVIE -> notifPrefs.notifyNewUntrackedTrendingMovies
                        MediaType.TV -> notifPrefs.notifyNewUntrackedTrendingTv
                        MediaType.ANIME -> notifPrefs.notifyNewUntrackedTrendingAnime
                    }

                    val untrackedItems = if (shouldNotify) {
                        trendingEntryDao.getUnseenUntrackedTrendingMediaItems(mediaType)
                    } else {
                        emptyList()
                    }

                    // 3. Insert ALL unseen trending items into seen_trending_items (independent of watchlist)
                    val unseenSimklIds = trendingEntryDao.getUnseenTrendingSimklIds(mediaType)
                    if (unseenSimklIds.isNotEmpty()) {
                        val nowInstant = Instant.ofEpochMilli(nowMillis)
                        val seenItems = unseenSimklIds.map { simklId ->
                            SeenTrendingItem(
                                simklId = simklId,
                                mediaType = mediaType,
                                firstSeenAt = nowInstant
                            )
                        }
                        seenTrendingItemDao.insertSeenTrendingItems(seenItems)
                    }

                    // 4. Post notifications for unseen + untracked items
                    if (shouldNotify && untrackedItems.isNotEmpty()) {
                        for (untrackedItem in untrackedItems) {
                            notificationManager.showTrendingNotification(untrackedItem)
                        }
                    }
                }
            }.awaitAll()
        }
    }


    /**
     * Synchronizes CDN calendar JSON files (TV, Anime, Movies) covering current month plus next 3 months (0..3).
     * Checks Last-Modified response header and only downloads files when their Last-Modified was over 6 hours ago.
     * Skips inserting episodes that were already watched over a month ago to prevent calendar backlog clutter.
     */
    internal suspend fun syncCalendarJsons(forceFullSync: Boolean = false): SyncResult = withContext(Dispatchers.IO) {
        // 1. Load local tracked items (IDs only for filtering)
        val allTrackedIds = watchlistDao.getAllTrackedIds().toSet()
        if (allTrackedIds.isEmpty()) {
            Timber.tag(TAG).i("No tracked items in watchlist, skipping calendar json sync.")
            return@withContext SyncResult()
        }

        val itemsToInsert = mutableMapOf<String, CalendarItem>()
        val itemsToUpdate = mutableMapOf<String, CalendarItem>()
        val localStatesToInsert = mutableListOf<LocalItemState>()
        val trackedToUpdate = mutableMapOf<Int, TrackedWatchlistItem>()

        val sixHoursMillis = 6 * 60 * 60 * 1000L
        val nowMillis = System.currentTimeMillis()
        val nowInstant = Instant.ofEpochMilli(nowMillis)
        val oneMonthAgo = nowInstant.minus(30, ChronoUnit.DAYS)
        val autoDownloadPrefs = autoDownloadRepo.preferencesFlow.first()

        fun processCalendarItem(
            newItem: CalendarItem,
            initialStatus: MediaStatus,
            existingItemsMap: Map<String, CalendarItem>
        ) {
            val existing = existingItemsMap[newItem.primaryKey]
            if (existing == null) {
                val currentInsert = itemsToInsert[newItem.primaryKey]
                itemsToInsert[newItem.primaryKey] = currentInsert?.updatedWith(newItem) ?: newItem
                localStatesToInsert.add(LocalItemState(newItem.primaryKey, initialStatus))
                return
            }

            val base = itemsToUpdate[newItem.primaryKey] ?: existing
            val updated = base.updatedWith(newItem)
            if (updated != base) {
                itemsToUpdate[newItem.primaryKey] = updated
            }
        }

        fun processTrackedItem(
            newItem: TrackedWatchlistItem,
            trackedItemMap: Map<Int, TrackedWatchlistItem>
        ) {
            val existing = trackedItemMap[newItem.simklId] ?: return
            val base = trackedToUpdate[newItem.simklId] ?: existing
            val updated = base.updatedWith(newItem)
            if (updated != base) {
                // Set lastSyncedAt to now when adding to trackedToUpdate for TV shows because their metadata update is complete from the calendar response.
                // Anime and Movies are excluded because they require additional handling (animeSeason property for anime, digital/DVD release date timeline logic for movies) in syncWatchlistItemDetails.
                val itemToUpdate = if (newItem.type == MediaType.TV) {
                    updated.copy(lastSyncedAt = nowInstant)
                } else {
                    updated
                }
                trackedToUpdate[newItem.simklId] = itemToUpdate
            }
        }

        // 2. Fetch CDN Calendars for current month plus next 3 months (0..3) (TV, Anime, Movies) from data.simkl.in
        val currentCal = Calendar.getInstance()
        val monthsToFetch = (0..3).map { offset ->
            val cal = Calendar.getInstance().apply {
                time = currentCal.time
                add(Calendar.MONTH, offset)
            }
            val year = cal.get(Calendar.YEAR)
            val month = cal.get(Calendar.MONTH) + 1 // 1-12
            year to month
        }

        val mediaTypes = listOf(
            "tv" to MediaType.TV,
            "anime" to MediaType.ANIME,
            "movie_release" to MediaType.MOVIE
        )

        val semaphore = Semaphore(16)
        val syncMetadata = syncMetadataRepo.preferencesFlow.first()

        // 3. Parallel API requests with minimal pre-filtering to keep only relevant data in memory
        val fetchedCalendars = coroutineScope {
            monthsToFetch.flatMap { (year, month) ->
                mediaTypes.map { (endpointType, defaultType) ->
                    async {
                        val lastModifiedPrefKey = "cal_json_last_mod_${year}_${month}_$endpointType"
                        val lastModifiedHeaderKey = "cal_json_header_${year}_${month}_$endpointType"

                        val lastModifiedTimestamp = if (forceFullSync) 0L else syncMetadata.calendarLastModifiedAt[lastModifiedPrefKey] ?: 0L
                        val savedHeader = if (forceFullSync) null else syncMetadata.calendarLastModifiedHeader[lastModifiedHeaderKey]

                        // Only sync calendar jsons when their last modified was over 6h in the past
                        val isOver6Hours = (nowMillis - lastModifiedTimestamp) >= sixHoursMillis
                        if (lastModifiedTimestamp > 0L && !isOver6Hours) {
                            return@async null
                        }

                        try {
                            val response = semaphore.withPermit {
                                publicSimklApiService.getV2Calendar(
                                    year = year,
                                    month = month,
                                    type = endpointType,
                                    ifModifiedSince = savedHeader
                                )
                            }

                            if (response.code() == 304) {
                                syncMetadataRepo.setCalendarLastModifiedAt(lastModifiedPrefKey, nowMillis)
                                return@async null
                            }

                            if (!response.isSuccessful) {
                                Timber.tag(TAG).w("HTTP ${response.code()} for calendar JSON $year/$month/$endpointType")
                                return@async null
                            }

                            val calendarResponse = response.body() ?: return@async null

                            // Track Last-Modified header from response
                            val responseLastModifiedHeader = response.headers()["Last-Modified"]
                            val parsedHeaderMillis = DateUtil.parseHttpDateToMillis(responseLastModifiedHeader) ?: nowMillis
                            syncMetadataRepo.setCalendarLastModifiedAt(lastModifiedPrefKey, parsedHeaderMillis)
                            syncMetadataRepo.setCalendarLastModifiedHeader(
                                lastModifiedHeaderKey,
                                responseLastModifiedHeader ?: ""
                            )

                            val relevantEntries = calendarResponse.calendar.filter {
                                // Exclude season 0 (specials)
                                allTrackedIds.contains(it.simklId) && it.episode?.season != 0
                            }
                            if (relevantEntries.isEmpty()) return@async null

                            FetchedCalendarJson(
                                mediaType = defaultType,
                                relevantEntries = relevantEntries,
                                metadataMap = calendarResponse.metadata
                            )
                        } catch (e: Exception) {
                            Timber.tag(TAG).e(e, "Failed fetching CDN v2 calendar for $year/$month/$endpointType")
                            null
                        }
                    }
                }
            }.awaitAll().filterNotNull()
        }

        // 4. Sequential DB queries and processing of fetched data
        for (fetched in fetchedCalendars) {
            val mediaType = fetched.mediaType
            val relevantEntries = fetched.relevantEntries
            val metadataMap = fetched.metadataMap

            // Targeted DB fetch for this JSON's content
            val relevantSimklIds = relevantEntries.map { it.simklId }.distinct()
            val currentTrackedItemMap = watchlistDao
                .getTrackedItemsBySimklIds(relevantSimklIds)
                .associateBy { it.simklId }
            val currentExistingItemsMap = calendarDao
                .getCalendarEntitiesForSimklIds(relevantSimklIds)
                .associateBy { it.primaryKey }
            val currentWatchedLookup = watchedDao
                .getWatchedEpisodesForSimklIds(relevantSimklIds)
                .groupBy { it.simklId }
            val currentSettingsMap = itemDownloadSettingsDao
                .getSettingsBySimklIds(relevantSimklIds)
                .associateBy { it.simklId }

            for (entry in relevantEntries) {
                val simklId = entry.simklId
                val meta = metadataMap[simklId.toString()]
                if (meta != null) {
                    processTrackedItem(
                        TrackedWatchlistItem(
                            simklId = simklId,
                            type = mediaType,
                            title = meta.title,
                            titleRomaji = meta.titleRomaji,
                            poster = meta.poster,
                            rating = meta.ratings?.simkl?.rating
                        ),
                        currentTrackedItemMap
                    )
                }

                if (mediaType == MediaType.MOVIE) {
                    // 1. Process Theater Release
                    DateUtil.parseToInstant(entry.date)?.let { theaterInstant ->
                        val status = mediaStatusResolver.resolve(
                            airDate = theaterInstant,
                            settings = currentSettingsMap[simklId],
                            mediaType = MediaType.MOVIE,
                            isTheaterRelease = true,
                            isWatched = false,
                            autoDownloadSettings = autoDownloadPrefs,
                            now = nowInstant,
                        )
                        processCalendarItem(
                            CalendarItem(
                                primaryKey = "v2_${simklId}_theater",
                                simklId = simklId,
                                episodeTitle = null,
                                season = null,
                                episodeNumber = null,
                                date = theaterInstant,
                                movieReleaseType = MovieReleaseType.THEATER,
                                isSeasonPremiere = false,
                                isSeasonFinale = false,
                            ),
                            initialStatus = status,
                            currentExistingItemsMap
                        )
                    }

                    // 2. Process Digital / DVD Release from metadata if available
                    meta?.dvdDate?.takeIf { it.isNotBlank() }?.let { dvdDateStr ->
                        DateUtil.parseToInstant(dvdDateStr)?.let { dvdInstant ->
                            val status = mediaStatusResolver.resolve(
                                airDate = dvdInstant,
                                settings = currentSettingsMap[simklId],
                                mediaType = MediaType.MOVIE,
                                isTheaterRelease = false,
                                isWatched = false,
                                autoDownloadSettings = autoDownloadPrefs,
                                now = nowInstant,
                            )
                            processCalendarItem(
                                CalendarItem(
                                    primaryKey = "v2_${simklId}_digital",
                                    simklId = simklId,
                                    episodeTitle = null,
                                    season = null,
                                    episodeNumber = null,
                                    date = dvdInstant,
                                    movieReleaseType = MovieReleaseType.DIGITAL,
                                    isSeasonPremiere = false,
                                    isSeasonFinale = false,
                                ),
                                initialStatus = status,
                                currentExistingItemsMap
                            )
                        }
                    }
                } else {
                    val instant = DateUtil.parseToInstant(entry.date) ?: continue

                    val ep = entry.episode
                    val seasonNum = ep?.season ?: 1
                    val epNum = ep?.episode ?: 1
                    val epTitle = ep?.title

                    val isPremiere = epNum == 1
                    val isExplicitFinale = entry.finaleType != null && entry.finaleType != 0
                    val isMetadataFinale = meta?.totalEpisodes != null &&
                        meta.totalEpisodes > 1 &&
                        epNum > 1 &&
                        epNum >= meta.totalEpisodes
                    val isFinale = isExplicitFinale || isMetadataFinale

                    val keyUnique = "v2_${simklId}_${seasonNum}_$epNum"

                    val showWatchedList = currentWatchedLookup[simklId]
                    val watchedEntry = showWatchedList?.firstOrNull {
                        it.season == seasonNum && it.episodeNumber == epNum
                    }
                    val epWatchedTimestamp = watchedEntry?.watchedAt

                    // Automatic cleanup filter: Omit episodes that have already been watched over 1 month ago
                    if (epWatchedTimestamp != null && epWatchedTimestamp.isBefore(oneMonthAgo)) {
                        continue
                    }

                    val status = mediaStatusResolver.resolve(
                        airDate = instant,
                        settings = currentSettingsMap[simklId],
                        mediaType = mediaType,
                        isTheaterRelease = false,
                        isWatched = epWatchedTimestamp != null,
                        autoDownloadSettings = autoDownloadPrefs,
                        now = nowInstant,
                    )

                    processCalendarItem(
                        CalendarItem(
                            primaryKey = keyUnique,
                            simklId = simklId,
                            episodeTitle = epTitle,
                            season = seasonNum,
                            episodeNumber = epNum,
                            date = instant,
                            movieReleaseType = null,
                            isSeasonPremiere = isPremiere,
                            isSeasonFinale = isFinale,
                            watchedAt = epWatchedTimestamp,
                        ),
                        initialStatus = status,
                        currentExistingItemsMap
                    )
                }
            }
        }

        if (trackedToUpdate.isNotEmpty()) {
            watchlistDao.updateItems(trackedToUpdate.values.toList())
            Timber.tag(TAG).d("Updated ${trackedToUpdate.size} changed tracked watchlist items with metadata in DB")
        }

        if (itemsToInsert.isNotEmpty()) {
            calendarDao.insertCalendarItems(itemsToInsert.values.toList())
            calendarDao.insertLocalItemStates(localStatesToInsert)
        }

        if (itemsToUpdate.isNotEmpty()) {
            calendarDao.updateCalendarItems(itemsToUpdate.values.toList())
        }

        // Cleanup any old watched items from calendar table
        cleanupOldWatchedCalendarItems()

        val totalCalendarItemDbChanges = itemsToInsert.size + itemsToUpdate.size
        if (totalCalendarItemDbChanges == 0) {
            Timber.tag(TAG).i("Calendar sync complete: no changes detected, skipped DB writes")
        } else {
            Timber.tag(TAG).i("Calendar sync complete: applied $totalCalendarItemDbChanges DB mutations (${itemsToInsert.size} inserted, ${itemsToUpdate.size} updated)")
        }

        syncMetadataRepo.setLastCalendarJsonSync(nowMillis)

        SyncResult(
            hasCalendarItemChanges = totalCalendarItemDbChanges > 0,
            hasWantedItems = localStatesToInsert.any { it.mediaStatus == MediaStatus.WANTED },
        )
    }

    /**
     * Fetches all episodes for tracked TV shows and Anime to backfill past episodes
     * that are missing from the CDN calendar V2 JSONs (which only cover 4 months).
     *
     * @param lastSyncTimestamp The global JSON calendar sync timestamp from BEFORE the current sync run.
     * @param targetSimklIds Optional set of specific watchlist item IDs to backfill targeted episodes for first.
     */
    internal suspend fun backfillPastEpisodes(
        lastSyncTimestamp: Long,
        targetSimklIds: Set<Int> = emptySet()
    ): SyncResult = withContext(Dispatchers.IO) {
        val userToken = tokenDao.getActiveToken()
        if (userToken == null || userToken.accessToken.isEmpty()) return@withContext SyncResult()

        val allTrackedIds = watchlistDao.getTrackedIdsByTypes(listOf(MediaType.TV, MediaType.ANIME))
        if (allTrackedIds.isEmpty()) return@withContext SyncResult()

        var hasCalendarItemChanges = false
        var hasWantedItems = false

        if (targetSimklIds.isNotEmpty()) {
            val targetedIds = allTrackedIds.filter { it in targetSimklIds }
            if (targetedIds.isNotEmpty()) {
                Timber.tag(TAG).i("Starting targeted backfill for ${targetedIds.size} shows...")
                val targetedResult = performBackfillForShows(targetedIds)
                hasCalendarItemChanges = targetedResult.hasCalendarItemChanges
                hasWantedItems = targetedResult.hasWantedItems
            }
        }

        val now = Instant.now()
        val lastSyncInstant = Instant.ofEpochMilli(lastSyncTimestamp)

        val nowCal = Calendar.getInstance()
        val lastCal = Calendar.getInstance().apply { timeInMillis = lastSyncTimestamp }

        val sameMonth = nowCal.get(Calendar.YEAR) == lastCal.get(Calendar.YEAR) &&
            nowCal.get(Calendar.MONTH) == lastCal.get(Calendar.MONTH)

        val oneDayAgo = now.minus(1, ChronoUnit.DAYS)
        val moreThanOneDayAgo = lastSyncInstant.isBefore(oneDayAgo)

        // Logic: Sync when month changed AND more than 1 day since last sync
        if (sameMonth || !moreThanOneDayAgo) {
            Timber.tag(TAG).i("Full backfill skipped: same month or < 1 day since last sync")
            return@withContext SyncResult(
                hasCalendarItemChanges = hasCalendarItemChanges,
                hasWantedItems = hasWantedItems,
            )
        }

        val remainingIds = if (targetSimklIds.isNotEmpty()) {
            allTrackedIds.filter { it !in targetSimklIds }
        } else {
            allTrackedIds
        }
        if (remainingIds.isNotEmpty()) {
            Timber.tag(TAG).i("Starting backfill for ${remainingIds.size} shows...")
            val remainingResult = performBackfillForShows(remainingIds)
            hasCalendarItemChanges = hasCalendarItemChanges || remainingResult.hasCalendarItemChanges
            hasWantedItems = hasWantedItems || remainingResult.hasWantedItems
        }

        SyncResult(
            hasCalendarItemChanges = hasCalendarItemChanges,
            hasWantedItems = hasWantedItems,
        )
    }

    @Suppress("LongMethod", "CyclomaticComplexMethod")
    private suspend fun performBackfillForShows(trackedIds: List<Int>): SyncResult {
        val now = Instant.now()
        val autoDownloadPrefs = autoDownloadRepo.preferencesFlow.first()
        var hasCalendarItemChanges = false
        var hasWantedItems = false
        var totalInserted = 0
        var totalUpdated = 0

        for (chunk in trackedIds.chunked(16)) {
            val trackedShows = watchlistDao.getTrackedItemsBySimklIds(chunk)
            if (trackedShows.isEmpty()) continue

            val trackedSimklIds = trackedShows.map { it.simklId }

            // Fetch targeted data from DB
            val existingDbItems = calendarDao.getCalendarEntitiesForSimklIds(trackedSimklIds)
            val existingItemsMap = existingDbItems.associateBy { it.primaryKey }
            val watchedLookup = watchedDao.getWatchedEpisodesForSimklIds(trackedSimklIds).groupBy { it.simklId }
            val settingsMap = itemDownloadSettingsDao.getSettingsBySimklIds(trackedSimklIds).associateBy { it.simklId }

            val itemsToInsert = mutableMapOf<String, CalendarItem>()
            val itemsToUpdate = mutableMapOf<String, CalendarItem>()
            val localStatesToInsert = mutableListOf<LocalItemState>()

            fun processCalendarItem(newItem: CalendarItem, initialStatus: MediaStatus) {
                val existing = existingItemsMap[newItem.primaryKey]
                if (existing == null) {
                    val currentInsert = itemsToInsert[newItem.primaryKey]
                    itemsToInsert[newItem.primaryKey] = currentInsert?.updatedWith(newItem) ?: newItem
                    localStatesToInsert.add(LocalItemState(newItem.primaryKey, initialStatus))
                    return
                }

                val base = itemsToUpdate[newItem.primaryKey] ?: existing
                val updated = base.updatedWith(newItem)
                if (updated != base) {
                    itemsToUpdate[newItem.primaryKey] = updated
                }
            }

            coroutineScope {
                val deferred = trackedShows.map { show ->
                    async {
                        try {
                            val episodes = if (show.type == MediaType.TV) {
                                publicSimklApiService.getTvEpisodes(show.simklId)
                            } else {
                                publicSimklApiService.getAnimeEpisodes(show.simklId)
                            }
                            show to episodes
                        } catch (e: Exception) {
                            Timber.tag(TAG).e(e, "Failed backfill for ${show.simklId}")
                            show to null
                        }
                    }
                }

                val results = deferred.awaitAll()
                val oneMonthAgo = now.minus(30, ChronoUnit.DAYS)

                for ((show, episodes) in results) {
                    if (episodes == null) continue

                    val maxEpPerSeason = episodes
                        .filter { it.type == "episode" && it.episode != null }
                        .groupBy { it.season ?: 1 }
                        .mapValues { (_, seasonEpisodes) -> seasonEpisodes.maxOf { it.episode!! } }

                    val showWatchedList = watchedLookup[show.simklId]

                    for (ep in episodes) {
                        // Only regular episodes (no specials) and already aired
                        if (ep.type != "episode" || !ep.aired) continue

                        val instant = DateUtil.parseToInstant(ep.date) ?: continue
                        val seasonNum = ep.season ?: 1
                        val epNum = ep.episode ?: continue
                        val epTitle = ep.title

                        val keyUnique = "v2_${show.simklId}_${seasonNum}_$epNum"

                        val watchedEntry = showWatchedList?.firstOrNull {
                            it.season == seasonNum && it.episodeNumber == epNum
                        }
                        val epWatchedTimestamp = watchedEntry?.watchedAt

                        // Automatic cleanup filter: Omit episodes that have already been watched over 1 month ago
                        if (epWatchedTimestamp != null && epWatchedTimestamp.isBefore(oneMonthAgo)) {
                            continue
                        }

                        val status = mediaStatusResolver.resolve(
                            airDate = instant,
                            settings = settingsMap[show.simklId],
                            mediaType = show.type,
                            isTheaterRelease = false,
                            isWatched = epWatchedTimestamp != null,
                            autoDownloadSettings = autoDownloadPrefs,
                            now = now,
                        )

                        val maxEp = maxEpPerSeason[seasonNum]
                        val isFinale = maxEp != null && epNum == maxEp

                        processCalendarItem(
                            CalendarItem(
                                primaryKey = keyUnique,
                                simklId = show.simklId,
                                episodeTitle = epTitle,
                                season = seasonNum,
                                episodeNumber = epNum,
                                date = instant,
                                movieReleaseType = null,
                                isSeasonPremiere = epNum == 1,
                                isSeasonFinale = isFinale,
                                watchedAt = epWatchedTimestamp,
                            ),
                            initialStatus = status
                        )
                    }
                }
            }

            if (itemsToInsert.isNotEmpty()) {
                calendarDao.insertCalendarItems(itemsToInsert.values.toList())
                calendarDao.insertLocalItemStates(localStatesToInsert)
                totalInserted += itemsToInsert.size
            }
            if (itemsToUpdate.isNotEmpty()) {
                calendarDao.updateCalendarItems(itemsToUpdate.values.toList())
                totalUpdated += itemsToUpdate.size
            }

            if (itemsToInsert.isNotEmpty() || itemsToUpdate.isNotEmpty()) {
                hasCalendarItemChanges = true
            }
            if (localStatesToInsert.any { it.mediaStatus == MediaStatus.WANTED }) {
                hasWantedItems = true
            }
        }

        val totalMutations = totalInserted + totalUpdated
        if (totalMutations == 0) {
            Timber.tag(TAG).i("Backfill complete: no changes detected, skipped DB writes")
        } else {
            Timber.tag(TAG).i(
                "Backfill complete: applied $totalMutations DB mutations " +
                    "($totalInserted inserted, $totalUpdated updated)"
            )
        }

        return SyncResult(
            hasCalendarItemChanges = hasCalendarItemChanges,
            hasWantedItems = hasWantedItems,
        )
    }

    /**
     * Synchronizes details (ratings, poster, title, movie release dates) for all tracked watchlist items
     * that haven't been synced in the last week (or all items if force = true).
     * Processes each media type sequentially to avoid loading all items into memory at once.
     */
    internal suspend fun syncWatchlistItemDetails(force: Boolean = false): SyncResult = withContext(Dispatchers.IO) {
        val now = Instant.now()
        val cutoff = now.minus(7, ChronoUnit.DAYS)

        val candidateIdsByType = MediaType.entries.associateWith { type ->
            if (force) {
                watchlistDao.getTrackedIdsByTypes(listOf(type))
            } else {
                watchlistDao.getItemIdsNeedingSync(type, cutoff)
            }
        }

        val allCandidateIds = candidateIdsByType.values.flatten()
        if (allCandidateIds.isEmpty()) {
            return@withContext SyncResult()
        }

        val autoDownloadPrefs = autoDownloadRepo.preferencesFlow.first()
        val trackedToUpdate = mutableMapOf<Int, TrackedWatchlistItem>()
        val itemsToInsert = mutableMapOf<String, CalendarItem>()
        val itemsToUpdate = mutableMapOf<String, CalendarItem>()
        val localStatesToInsert = mutableListOf<LocalItemState>()
        val successfullySyncedIds = mutableListOf<Int>()

        for ((type, ids) in candidateIdsByType) {
            if (ids.isEmpty()) continue

            val currentTrackedMap = watchlistDao.getTrackedItemsBySimklIds(ids).associateBy { it.simklId }
            val movieExistingItemsMap = if (type == MediaType.MOVIE) {
                calendarDao.getCalendarEntitiesForSimklIds(ids).associateBy { it.primaryKey }
            } else {
                emptyMap()
            }
            val movieSettingsMap = if (type == MediaType.MOVIE) {
                itemDownloadSettingsDao.getSettingsBySimklIds(ids).associateBy { it.simklId }
            } else {
                emptyMap()
            }

            val semaphore = Semaphore(16)
            val results = coroutineScope {
                ids.map { id ->
                    async {
                        semaphore.withPermit {
                            try {
                                when (type) {
                                    MediaType.TV -> {
                                        val details = publicSimklApiService.getTvDetails(id)
                                        val newItem = TrackedWatchlistItem(
                                            simklId = id,
                                            type = MediaType.TV,
                                            title = details.title,
                                            poster = details.poster,
                                            rating = details.ratings?.simkl?.rating
                                        )
                                        SyncItemDetailResult(newItem = newItem)
                                    }
                                    MediaType.ANIME -> {
                                        val details = publicSimklApiService.getAnimeDetails(id)
                                        // For anime, details.title is the Romaji title and no consistent English title is available from the detail API response.
                                        // We preserve the existing title (from watchlist or calendar JSON metadata) and set titleRomaji = details.title.
                                        val existingTitle = currentTrackedMap[id]?.title ?: details.title
                                        val newItem = TrackedWatchlistItem(
                                            simklId = id,
                                            type = MediaType.ANIME,
                                            title = existingTitle,
                                            titleRomaji = details.title,
                                            poster = details.poster,
                                            rating = details.ratings?.simkl?.rating,
                                            animeSeason = details.season
                                        )
                                        SyncItemDetailResult(newItem = newItem)
                                    }
                                    MediaType.MOVIE -> {
                                        val details = publicSimklApiService.getMovieDetails(id)
                                        val newItem = TrackedWatchlistItem(
                                            simklId = id,
                                            type = MediaType.MOVIE,
                                            title = details.title,
                                            poster = details.poster,
                                            rating = details.ratings?.simkl?.rating
                                        )

                                        val calItems = mutableListOf<Pair<CalendarItem, MediaStatus>>()

                                        // 1. Process Theatrical release date
                                        details.released?.takeIf { it.isNotBlank() }?.let { releasedStr ->
                                            DateUtil.parseToInstant(releasedStr)?.let { theaterInstant ->
                                                val status = mediaStatusResolver.resolve(
                                                    airDate = theaterInstant,
                                                    settings = movieSettingsMap[id],
                                                    mediaType = MediaType.MOVIE,
                                                    isTheaterRelease = true,
                                                    isWatched = false,
                                                    autoDownloadSettings = autoDownloadPrefs,
                                                    now = now,
                                                )
                                                calItems.add(
                                                    CalendarItem(
                                                        primaryKey = "v2_${id}_theater",
                                                        simklId = id,
                                                        episodeTitle = null,
                                                        season = null,
                                                        episodeNumber = null,
                                                        date = theaterInstant,
                                                        movieReleaseType = MovieReleaseType.THEATER,
                                                        isSeasonPremiere = false,
                                                        isSeasonFinale = false,
                                                    ) to status
                                                )
                                            }
                                        }

                                        // 2. Extract Digital / DVD release date from release_dates timeline
                                        details.extractDigitalOrDvdReleaseDate()?.takeIf { it.isNotBlank() }?.let { digitalStr ->
                                            DateUtil.parseToInstant(digitalStr)?.let { digitalInstant ->
                                                val status = mediaStatusResolver.resolve(
                                                    airDate = digitalInstant,
                                                    settings = movieSettingsMap[id],
                                                    mediaType = MediaType.MOVIE,
                                                    isTheaterRelease = false,
                                                    isWatched = false,
                                                    autoDownloadSettings = autoDownloadPrefs,
                                                    now = now,
                                                )
                                                calItems.add(
                                                    CalendarItem(
                                                        primaryKey = "v2_${id}_digital",
                                                        simklId = id,
                                                        episodeTitle = null,
                                                        season = null,
                                                        episodeNumber = null,
                                                        date = digitalInstant,
                                                        movieReleaseType = MovieReleaseType.DIGITAL,
                                                        isSeasonPremiere = false,
                                                        isSeasonFinale = false,
                                                    ) to status
                                                )
                                            }
                                        }

                                        SyncItemDetailResult(newItem = newItem, calendarItems = calItems)
                                    }
                                }
                            } catch (e: Exception) {
                                Timber.tag(TAG).e(e, "Failed fetching details for $type $id")
                                null
                            }
                        }
                    }
                }.awaitAll().filterNotNull()
            }

            for (res in results) {
                successfullySyncedIds.add(res.newItem.simklId)
                processTrackedItem(res.newItem, currentTrackedMap, trackedToUpdate)
                for ((calItem, status) in res.calendarItems) {
                    processCalendarItem(
                        calItem,
                        status,
                        movieExistingItemsMap,
                        itemsToInsert,
                        itemsToUpdate,
                        localStatesToInsert
                    )
                }
            }
        }

        if (trackedToUpdate.isNotEmpty()) {
            watchlistDao.updateItems(trackedToUpdate.values.toList())
            Timber.tag(TAG).d("Updated ${trackedToUpdate.size} watchlist items with details in DB")
        }

        if (itemsToInsert.isNotEmpty()) {
            calendarDao.insertCalendarItems(itemsToInsert.values.toList())
            calendarDao.insertLocalItemStates(localStatesToInsert)
        }

        if (itemsToUpdate.isNotEmpty()) {
            calendarDao.updateCalendarItems(itemsToUpdate.values.toList())
        }

        if (successfullySyncedIds.isNotEmpty()) {
            watchlistDao.updateLastSyncedAt(successfullySyncedIds, now)
        }

        val hasCalendarItemChanges = itemsToInsert.isNotEmpty() || itemsToUpdate.isNotEmpty()
        val hasWantedItems = localStatesToInsert.any { it.mediaStatus == MediaStatus.WANTED }

        SyncResult(
            hasWatchlistItemChanges = trackedToUpdate.isNotEmpty(),
            hasCalendarItemChanges = hasCalendarItemChanges,
            hasWantedItems = hasWantedItems,
        )
    }

    private suspend fun refreshTrackedMediaItems() = coroutineScope {
        val semaphore = Semaphore(16)
        MediaType.entries.flatMap { mediaType ->
            val simklIdsToRefresh = watchlistDao.getTrackedSimklIdsRequiringMediaItemRefresh(mediaType)
            simklIdsToRefresh.map { simklId ->
                async {
                    semaphore.withPermit {
                        try {
                            mediaRepository.refreshMediaItem(simklId = simklId, mediaType = mediaType)
                        } catch (e: Exception) {
                            Timber.tag(TAG).e(e, "Error refreshing media item for tracked simklId=$simklId")
                        }
                    }
                }
            }
        }.awaitAll()
    }

    private fun processCalendarItem(
        newItem: CalendarItem,
        initialStatus: MediaStatus,
        existingItemsMap: Map<String, CalendarItem>,
        itemsToInsert: MutableMap<String, CalendarItem>,
        itemsToUpdate: MutableMap<String, CalendarItem>,
        localStatesToInsert: MutableList<LocalItemState>
    ) {
        val existing = existingItemsMap[newItem.primaryKey]
        if (existing == null) {
            val currentInsert = itemsToInsert[newItem.primaryKey]
            itemsToInsert[newItem.primaryKey] = currentInsert?.updatedWith(newItem) ?: newItem
            localStatesToInsert.add(LocalItemState(newItem.primaryKey, initialStatus))
            return
        }

        val base = itemsToUpdate[newItem.primaryKey] ?: existing
        val updated = base.updatedWith(newItem)
        if (updated != base) {
            itemsToUpdate[newItem.primaryKey] = updated
        }
    }

    private fun processTrackedItem(
        newItem: TrackedWatchlistItem,
        trackedItemMap: Map<Int, TrackedWatchlistItem>,
        trackedToUpdate: MutableMap<Int, TrackedWatchlistItem>
    ) {
        val existing = trackedItemMap[newItem.simklId] ?: return
        val base = trackedToUpdate[newItem.simklId] ?: existing
        val updated = base.updatedWith(newItem)
        if (updated != base) {
            trackedToUpdate[newItem.simklId] = updated
        }
    }

    /**
     * Cleans up old calendar items that have been watched over a month ago (30 days).
     * Unwatched episodes remain in the calendar indefinitely so users don't miss past unaired/unwatched episodes.
     */
    private suspend fun cleanupOldWatchedCalendarItems(cutoffDays: Long = 30): Int = withContext(Dispatchers.IO) {
        try {
            val cutoff = Instant.now().minus(cutoffDays, ChronoUnit.DAYS)
            val deletedCount = calendarDao.deleteWatchedItemsOlderThan(cutoff)
            if (deletedCount > 0) {
                Timber.tag(TAG).i("Cleaned up $deletedCount old watched calendar items (watched over $cutoffDays days ago)")
            }
            deletedCount
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error cleaning up old watched calendar items")
            0
        }
    }

    suspend fun removeWatchlistItem(simklId: Int) {
        withContext(Dispatchers.IO) {
            watchlistDao.deleteItem(simklId)
            watchlistItemDao.deleteWatchlistItem(simklId)
            Timber.tag(TAG).i("Removed watchlist item and related data for simklId=$simklId")
        }
    }
}

internal fun TrackedWatchlistItem.Companion.fromShowItem(item: SyncShowItem, type: MediaType): TrackedWatchlistItem {
    val media = item.show

    return TrackedWatchlistItem(
        simklId = media.ids.simkl,
        type = type,
        title = media.title,
        poster = media.poster
    )
}

internal fun TrackedWatchlistItem.Companion.fromMovieItem(item: SyncMovieItem): TrackedWatchlistItem {
    val media = item.movie

    return TrackedWatchlistItem(
        simklId = media.ids.simkl,
        type = MediaType.MOVIE,
        title = media.title,
        poster = media.poster
    )
}
