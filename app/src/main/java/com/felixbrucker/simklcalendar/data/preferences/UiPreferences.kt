package com.felixbrucker.simklcalendar.data.preferences

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.felixbrucker.simklcalendar.data.database.entities.AnimeType
import com.squareup.moshi.JsonClass
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.uiDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ui_settings",
    produceMigrations = { context -> listOf(SharedPreferencesMigration(context, "ui_prefs")) }
)

@Singleton
class UiRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val dataStore = context.uiDataStore

    val mainPreferencesFlow: Flow<MainUiPreferences> = dataStore.data
        .map { MainUiPreferences.from(it) }
        .distinctUntilChanged()

    val trendingPreferencesFlow: Flow<TrendingUiPreferences> = dataStore.data
        .map { TrendingUiPreferences.from(it) }
        .distinctUntilChanged()

    val discoverPreferencesFlow: Flow<DiscoverUiPreferences> = dataStore.data
        .map { DiscoverUiPreferences.from(it) }
        .distinctUntilChanged()

    val mediaItemDetailPreferencesFlow: Flow<MediaItemDetailUiPreferences> = dataStore.data
        .map { MediaItemDetailUiPreferences.from(it) }
        .distinctUntilChanged()

    val logViewerPreferencesFlow: Flow<LogViewerUiPreferences> = dataStore.data
        .map { LogViewerUiPreferences.from(it) }
        .distinctUntilChanged()

    val preferencesFlow: Flow<UiPreferences> = combine(
        mainPreferencesFlow,
        trendingPreferencesFlow,
        discoverPreferencesFlow,
        mediaItemDetailPreferencesFlow,
        logViewerPreferencesFlow
    ) { main, trending, discover, mediaItemDetail, logViewer ->
        UiPreferences(
            main = main,
            trending = trending,
            discover = discover,
            mediaItemDetail = mediaItemDetail,
            logViewer = logViewer
        )
    }.distinctUntilChanged()

    suspend fun setViewMode(viewMode: ViewMode) {
        updateMainFilters { it.copy(viewMode = viewMode) }
    }

    suspend fun updateMainFilters(transform: (MainUiPreferences) -> MainUiPreferences) {
        dataStore.edit { preferences ->
            val current = MainUiPreferences.from(preferences)
            val updated = transform(current)
            preferences.updateWith(updated)
        }
    }

    suspend fun updateTrendingFilters(transform: (TrendingUiPreferences) -> TrendingUiPreferences) {
        dataStore.edit { preferences ->
            val current = TrendingUiPreferences.from(preferences)
            val updated = transform(current)
            preferences.updateWith(updated)
        }
    }

    suspend fun updateDiscoverFilters(transform: (DiscoverUiPreferences) -> DiscoverUiPreferences) {
        dataStore.edit { preferences ->
            val current = DiscoverUiPreferences.from(preferences)
            val updated = transform(current)
            preferences.updateWith(updated)
        }
    }

    suspend fun updateMediaItemDetailFilters(transform: (MediaItemDetailUiPreferences) -> MediaItemDetailUiPreferences) {
        dataStore.edit { preferences ->
            val current = MediaItemDetailUiPreferences.from(preferences)
            val updated = transform(current)
            preferences.updateWith(updated)
        }
    }

    suspend fun updateLogViewerFilters(transform: (LogViewerUiPreferences) -> LogViewerUiPreferences) {
        dataStore.edit { preferences ->
            val current = LogViewerUiPreferences.from(preferences)
            val updated = transform(current)
            preferences.updateWith(updated)
        }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    suspend fun setAllPreferences(prefs: UiPreferences) {
        dataStore.edit { preferences ->
            preferences.updateWith(prefs)
        }
    }
}

private val KEY_VIEW_MODE = stringPreferencesKey("view_mode")
private val KEY_FILTER_SHOW_TV = booleanPreferencesKey("filter_show_tv")
private val KEY_FILTER_SHOW_ANIME = booleanPreferencesKey("filter_show_anime")
private val KEY_FILTER_SHOW_MOVIES = booleanPreferencesKey("filter_show_movies")
private val KEY_FILTER_ONLY_UNWATCHED = booleanPreferencesKey("filter_only_unwatched")
private val KEY_FILTER_ONLY_PREMIERES = booleanPreferencesKey("filter_only_premieres")
private val KEY_FILTER_ONLY_FINALES = booleanPreferencesKey("filter_only_finales")
private val KEY_FILTER_ONLY_DIGITAL_DVD = booleanPreferencesKey("filter_only_digital_dvd")
private val KEY_FILTER_ONLY_NOTIFICATIONS = booleanPreferencesKey("filter_only_notifications")
private val KEY_FILTER_SHOW_EARLIER = booleanPreferencesKey("filter_show_earlier")
private val KEY_CALENDAR_FILTER_SIDEBAR_VISIBLE = booleanPreferencesKey("calendar_filter_sidebar_visible")
private val KEY_TRENDING_EXCLUDE_ON_MY_LISTS = booleanPreferencesKey("trending_exclude_on_my_lists")
private val KEY_TRENDING_SHOW_MOVIES = booleanPreferencesKey("trending_show_movies")
private val KEY_TRENDING_SHOW_TV = booleanPreferencesKey("trending_show_tv")
private val KEY_TRENDING_SHOW_ANIME = booleanPreferencesKey("trending_show_anime")
private val KEY_TRENDING_MIN_RATING = floatPreferencesKey("trending_min_rating")
private val KEY_TRENDING_MIN_YEAR = intPreferencesKey("trending_min_year")
private val KEY_TRENDING_HAS_DVD = booleanPreferencesKey("trending_has_dvd")
private val KEY_TRENDING_FILTER_SIDEBAR_VISIBLE = booleanPreferencesKey("trending_filter_sidebar_visible")
private val KEY_TRENDING_INCLUDED_GENRES = stringSetPreferencesKey("trending_included_genres")
private val KEY_TRENDING_EXCLUDED_GENRES = stringSetPreferencesKey("trending_excluded_genres")
private val KEY_TRENDING_INCLUDE_IGNORED = booleanPreferencesKey("trending_include_ignored")
private val KEY_DISCOVER_SHOW_MOVIES = booleanPreferencesKey("discover_show_movies")
private val KEY_DISCOVER_SHOW_TV = booleanPreferencesKey("discover_show_tv")
private val KEY_DISCOVER_SHOW_ANIME = booleanPreferencesKey("discover_show_anime")
private val KEY_DISCOVER_MIN_RATING = floatPreferencesKey("discover_min_rating")
private val KEY_DISCOVER_MIN_YEAR = intPreferencesKey("discover_min_year")
private val KEY_DISCOVER_MAX_YEAR = intPreferencesKey("discover_max_year")
private val KEY_DISCOVER_HAS_DVD = booleanPreferencesKey("discover_has_dvd")
private val KEY_DISCOVER_FILTER_SIDEBAR_VISIBLE = booleanPreferencesKey("discover_filter_sidebar_visible")
private val KEY_DISCOVER_INCLUDED_GENRES = stringSetPreferencesKey("discover_included_genres")
private val KEY_DISCOVER_EXCLUDED_GENRES = stringSetPreferencesKey("discover_excluded_genres")
private val KEY_DISCOVER_SELECTED_ANIME_TYPES = stringSetPreferencesKey("discover_selected_anime_types")
private val KEY_DISCOVER_INCLUDE_IGNORED = booleanPreferencesKey("discover_include_ignored")
private val KEY_HIDE_WATCHLIST_ITEMS_IN_SIMILAR = booleanPreferencesKey("hide_watchlist_items_in_similar")
private val KEY_HIDE_WATCHLIST_ITEMS_IN_RECOMMENDED = booleanPreferencesKey("hide_watchlist_items_in_recommended")
private val KEY_LOG_VIEWER_SELECTED_PRIORITIES = stringSetPreferencesKey("log_viewer_selected_priorities")
private val KEY_LOG_VIEWER_INCLUDED_TAGS = stringSetPreferencesKey("log_viewer_included_tags")
private val KEY_LOG_VIEWER_EXCLUDED_TAGS = stringSetPreferencesKey("log_viewer_excluded_tags")
private val KEY_LOG_VIEWER_FILTER_SIDEBAR_VISIBLE = booleanPreferencesKey("log_viewer_filter_sidebar_visible")

@JsonClass(generateAdapter = false)
enum class ViewMode {
    CALENDAR,
    TABLE
}

@JsonClass(generateAdapter = true)
data class MainUiPreferences(
    val viewMode: ViewMode = ViewMode.CALENDAR,
    val filterShowTv: Boolean = true,
    val filterShowAnime: Boolean = true,
    val filterShowMovies: Boolean = true,
    val filterOnlyUnwatched: Boolean = true,
    val filterOnlyPremieres: Boolean = false,
    val filterOnlyFinales: Boolean = false,
    val filterOnlyDigitalDvd: Boolean = false,
    val filterOnlyNotifications: Boolean = false,
    val filterShowEarlier: Boolean = false,
    val calendarFilterSidebarVisible: Boolean = false
) {
    companion object {
        fun from(preferences: Preferences): MainUiPreferences {
            return MainUiPreferences(
                viewMode = preferences[KEY_VIEW_MODE]?.let {
                    try { ViewMode.valueOf(it) } catch (_: Exception) { ViewMode.CALENDAR }
                } ?: ViewMode.CALENDAR,
                filterShowTv = preferences[KEY_FILTER_SHOW_TV] ?: true,
                filterShowAnime = preferences[KEY_FILTER_SHOW_ANIME] ?: true,
                filterShowMovies = preferences[KEY_FILTER_SHOW_MOVIES] ?: true,
                filterOnlyUnwatched = preferences[KEY_FILTER_ONLY_UNWATCHED] ?: true,
                filterOnlyPremieres = preferences[KEY_FILTER_ONLY_PREMIERES] ?: false,
                filterOnlyFinales = preferences[KEY_FILTER_ONLY_FINALES] ?: false,
                filterOnlyDigitalDvd = preferences[KEY_FILTER_ONLY_DIGITAL_DVD] ?: false,
                filterOnlyNotifications = preferences[KEY_FILTER_ONLY_NOTIFICATIONS] ?: false,
                filterShowEarlier = preferences[KEY_FILTER_SHOW_EARLIER] ?: false,
                calendarFilterSidebarVisible = preferences[KEY_CALENDAR_FILTER_SIDEBAR_VISIBLE] ?: false
            )
        }
    }
}

fun MutablePreferences.updateWith(prefs: MainUiPreferences) {
    this[KEY_VIEW_MODE] = prefs.viewMode.name
    this[KEY_FILTER_SHOW_TV] = prefs.filterShowTv
    this[KEY_FILTER_SHOW_ANIME] = prefs.filterShowAnime
    this[KEY_FILTER_SHOW_MOVIES] = prefs.filterShowMovies
    this[KEY_FILTER_ONLY_UNWATCHED] = prefs.filterOnlyUnwatched
    this[KEY_FILTER_ONLY_PREMIERES] = prefs.filterOnlyPremieres
    this[KEY_FILTER_ONLY_FINALES] = prefs.filterOnlyFinales
    this[KEY_FILTER_ONLY_DIGITAL_DVD] = prefs.filterOnlyDigitalDvd
    this[KEY_FILTER_ONLY_NOTIFICATIONS] = prefs.filterOnlyNotifications
    this[KEY_FILTER_SHOW_EARLIER] = prefs.filterShowEarlier
    this[KEY_CALENDAR_FILTER_SIDEBAR_VISIBLE] = prefs.calendarFilterSidebarVisible
}

@JsonClass(generateAdapter = true)
data class TrendingUiPreferences(
    val trendingExcludeOnMyLists: Boolean = true,
    val trendingShowMovies: Boolean = true,
    val trendingShowTv: Boolean = true,
    val trendingShowAnime: Boolean = true,
    val trendingMinRating: Float = 0f,
    val trendingMinYear: Int = 0,
    val trendingHasDvd: Boolean = false,
    val trendingFilterSidebarVisible: Boolean = false,
    val trendingIncludedGenres: Set<String> = emptySet(),
    val trendingExcludedGenres: Set<String> = emptySet(),
    val trendingIncludeIgnored: Boolean = false
) {
    companion object {
        fun from(preferences: Preferences): TrendingUiPreferences {
            return TrendingUiPreferences(
                trendingExcludeOnMyLists = preferences[KEY_TRENDING_EXCLUDE_ON_MY_LISTS] ?: true,
                trendingShowMovies = preferences[KEY_TRENDING_SHOW_MOVIES] ?: true,
                trendingShowTv = preferences[KEY_TRENDING_SHOW_TV] ?: true,
                trendingShowAnime = preferences[KEY_TRENDING_SHOW_ANIME] ?: true,
                trendingMinRating = preferences[KEY_TRENDING_MIN_RATING] ?: 0f,
                trendingMinYear = preferences[KEY_TRENDING_MIN_YEAR] ?: 0,
                trendingHasDvd = preferences[KEY_TRENDING_HAS_DVD] ?: false,
                trendingFilterSidebarVisible = preferences[KEY_TRENDING_FILTER_SIDEBAR_VISIBLE] ?: false,
                trendingIncludedGenres = preferences[KEY_TRENDING_INCLUDED_GENRES] ?: emptySet(),
                trendingExcludedGenres = preferences[KEY_TRENDING_EXCLUDED_GENRES] ?: emptySet(),
                trendingIncludeIgnored = preferences[KEY_TRENDING_INCLUDE_IGNORED] ?: false
            )
        }
    }
}

fun MutablePreferences.updateWith(prefs: TrendingUiPreferences) {
    this[KEY_TRENDING_EXCLUDE_ON_MY_LISTS] = prefs.trendingExcludeOnMyLists
    this[KEY_TRENDING_SHOW_MOVIES] = prefs.trendingShowMovies
    this[KEY_TRENDING_SHOW_TV] = prefs.trendingShowTv
    this[KEY_TRENDING_SHOW_ANIME] = prefs.trendingShowAnime
    this[KEY_TRENDING_MIN_RATING] = prefs.trendingMinRating
    this[KEY_TRENDING_MIN_YEAR] = prefs.trendingMinYear
    this[KEY_TRENDING_HAS_DVD] = prefs.trendingHasDvd
    this[KEY_TRENDING_FILTER_SIDEBAR_VISIBLE] = prefs.trendingFilterSidebarVisible
    this[KEY_TRENDING_INCLUDED_GENRES] = prefs.trendingIncludedGenres
    this[KEY_TRENDING_EXCLUDED_GENRES] = prefs.trendingExcludedGenres
    this[KEY_TRENDING_INCLUDE_IGNORED] = prefs.trendingIncludeIgnored
}

@JsonClass(generateAdapter = true)
data class DiscoverUiPreferences(
    val discoverShowMovies: Boolean = true,
    val discoverShowTv: Boolean = true,
    val discoverShowAnime: Boolean = true,
    val discoverMinRating: Float = 0f,
    val discoverMinYear: Int = 0,
    val discoverMaxYear: Int = 0,
    val discoverHasDvd: Boolean = false,
    val discoverFilterSidebarVisible: Boolean = false,
    val discoverIncludedGenres: Set<String> = emptySet(),
    val discoverExcludedGenres: Set<String> = emptySet(),
    val discoverSelectedAnimeTypes: Set<String> = AnimeType.entries.map { it.key }.toSet(),
    val discoverIncludeIgnored: Boolean = false
) {
    companion object {
        fun from(preferences: Preferences): DiscoverUiPreferences {
            val defaultAnimeTypes = AnimeType.entries.map { it.key }.toSet()
            return DiscoverUiPreferences(
                discoverShowMovies = preferences[KEY_DISCOVER_SHOW_MOVIES] ?: true,
                discoverShowTv = preferences[KEY_DISCOVER_SHOW_TV] ?: true,
                discoverShowAnime = preferences[KEY_DISCOVER_SHOW_ANIME] ?: true,
                discoverMinRating = preferences[KEY_DISCOVER_MIN_RATING] ?: 0f,
                discoverMinYear = preferences[KEY_DISCOVER_MIN_YEAR] ?: 0,
                discoverMaxYear = preferences[KEY_DISCOVER_MAX_YEAR] ?: 0,
                discoverHasDvd = preferences[KEY_DISCOVER_HAS_DVD] ?: false,
                discoverFilterSidebarVisible = preferences[KEY_DISCOVER_FILTER_SIDEBAR_VISIBLE] ?: false,
                discoverIncludedGenres = preferences[KEY_DISCOVER_INCLUDED_GENRES] ?: emptySet(),
                discoverExcludedGenres = preferences[KEY_DISCOVER_EXCLUDED_GENRES] ?: emptySet(),
                discoverSelectedAnimeTypes = preferences[KEY_DISCOVER_SELECTED_ANIME_TYPES] ?: defaultAnimeTypes,
                discoverIncludeIgnored = preferences[KEY_DISCOVER_INCLUDE_IGNORED] ?: false
            )
        }
    }
}

fun MutablePreferences.updateWith(prefs: DiscoverUiPreferences) {
    this[KEY_DISCOVER_SHOW_MOVIES] = prefs.discoverShowMovies
    this[KEY_DISCOVER_SHOW_TV] = prefs.discoverShowTv
    this[KEY_DISCOVER_SHOW_ANIME] = prefs.discoverShowAnime
    this[KEY_DISCOVER_MIN_RATING] = prefs.discoverMinRating
    this[KEY_DISCOVER_MIN_YEAR] = prefs.discoverMinYear
    this[KEY_DISCOVER_MAX_YEAR] = prefs.discoverMaxYear
    this[KEY_DISCOVER_HAS_DVD] = prefs.discoverHasDvd
    this[KEY_DISCOVER_FILTER_SIDEBAR_VISIBLE] = prefs.discoverFilterSidebarVisible
    this[KEY_DISCOVER_INCLUDED_GENRES] = prefs.discoverIncludedGenres
    this[KEY_DISCOVER_EXCLUDED_GENRES] = prefs.discoverExcludedGenres
    this[KEY_DISCOVER_SELECTED_ANIME_TYPES] = prefs.discoverSelectedAnimeTypes
    this[KEY_DISCOVER_INCLUDE_IGNORED] = prefs.discoverIncludeIgnored
}

@JsonClass(generateAdapter = true)
data class MediaItemDetailUiPreferences(
    val hideWatchlistItemsInSimilar: Boolean = false,
    val hideWatchlistItemsInRecommended: Boolean = false
) {
    companion object {
        fun from(preferences: Preferences): MediaItemDetailUiPreferences {
            return MediaItemDetailUiPreferences(
                hideWatchlistItemsInSimilar = preferences[KEY_HIDE_WATCHLIST_ITEMS_IN_SIMILAR] ?: false,
                hideWatchlistItemsInRecommended = preferences[KEY_HIDE_WATCHLIST_ITEMS_IN_RECOMMENDED] ?: false
            )
        }
    }
}

fun MutablePreferences.updateWith(prefs: MediaItemDetailUiPreferences) {
    this[KEY_HIDE_WATCHLIST_ITEMS_IN_SIMILAR] = prefs.hideWatchlistItemsInSimilar
    this[KEY_HIDE_WATCHLIST_ITEMS_IN_RECOMMENDED] = prefs.hideWatchlistItemsInRecommended
}

@JsonClass(generateAdapter = true)
data class LogViewerUiPreferences(
    val logViewerSelectedPriorities: Set<Int> = setOf(Log.INFO, Log.WARN, Log.ERROR),
    val logViewerIncludedTags: Set<String> = emptySet(),
    val logViewerExcludedTags: Set<String> = emptySet(),
    val logViewerFilterSidebarVisible: Boolean = false
) {
    companion object {
        fun from(preferences: Preferences): LogViewerUiPreferences {
            val defaultPriorities = setOf(Log.INFO, Log.WARN, Log.ERROR)
            val prioritiesString = preferences[KEY_LOG_VIEWER_SELECTED_PRIORITIES]
            val priorities = prioritiesString?.mapNotNull { it.toIntOrNull() }?.toSet() ?: defaultPriorities
            return LogViewerUiPreferences(
                logViewerSelectedPriorities = priorities,
                logViewerIncludedTags = preferences[KEY_LOG_VIEWER_INCLUDED_TAGS] ?: emptySet(),
                logViewerExcludedTags = preferences[KEY_LOG_VIEWER_EXCLUDED_TAGS] ?: emptySet(),
                logViewerFilterSidebarVisible = preferences[KEY_LOG_VIEWER_FILTER_SIDEBAR_VISIBLE] ?: false
            )
        }
    }
}

fun MutablePreferences.updateWith(prefs: LogViewerUiPreferences) {
    this[KEY_LOG_VIEWER_SELECTED_PRIORITIES] = prefs.logViewerSelectedPriorities.map { it.toString() }.toSet()
    this[KEY_LOG_VIEWER_INCLUDED_TAGS] = prefs.logViewerIncludedTags
    this[KEY_LOG_VIEWER_EXCLUDED_TAGS] = prefs.logViewerExcludedTags
    this[KEY_LOG_VIEWER_FILTER_SIDEBAR_VISIBLE] = prefs.logViewerFilterSidebarVisible
}

@JsonClass(generateAdapter = true)
data class UiPreferences(
    val main: MainUiPreferences = MainUiPreferences(),
    val trending: TrendingUiPreferences = TrendingUiPreferences(),
    val discover: DiscoverUiPreferences = DiscoverUiPreferences(),
    val mediaItemDetail: MediaItemDetailUiPreferences = MediaItemDetailUiPreferences(),
    val logViewer: LogViewerUiPreferences = LogViewerUiPreferences()
) {
    companion object {
        fun from(preferences: Preferences): UiPreferences {
            return UiPreferences(
                main = MainUiPreferences.from(preferences),
                trending = TrendingUiPreferences.from(preferences),
                discover = DiscoverUiPreferences.from(preferences),
                mediaItemDetail = MediaItemDetailUiPreferences.from(preferences),
                logViewer = LogViewerUiPreferences.from(preferences)
            )
        }
    }
}

fun MutablePreferences.updateWith(prefs: UiPreferences) {
    updateWith(prefs.main)
    updateWith(prefs.trending)
    updateWith(prefs.discover)
    updateWith(prefs.mediaItemDetail)
    updateWith(prefs.logViewer)
}
