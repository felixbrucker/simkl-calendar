package com.felixbrucker.simklcalendar.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.felixbrucker.simklcalendar.data.database.entities.AnimeType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import com.squareup.moshi.JsonClass

val Context.uiDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ui_settings",
    produceMigrations = { context -> listOf(SharedPreferencesMigration(context, "ui_prefs")) }
)

@JsonClass(generateAdapter = false)
enum class ViewMode {
    CALENDAR,
    TABLE
}

@JsonClass(generateAdapter = true)
data class UiPreferences(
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
    val calendarFilterSidebarVisible: Boolean = false,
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
    val hideWatchlistItemsInSimilar: Boolean = false,
    val hideWatchlistItemsInRecommended: Boolean = false
)

@Singleton
class UiRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val dataStore = context.uiDataStore

    companion object {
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
        private val KEY_HIDE_WATCHLIST_ITEMS_IN_SIMILAR = booleanPreferencesKey("hide_watchlist_items_in_similar")
        private val KEY_HIDE_WATCHLIST_ITEMS_IN_RECOMMENDED = booleanPreferencesKey("hide_watchlist_items_in_recommended")
    }

    val preferencesFlow: Flow<UiPreferences> = dataStore.data.map { preferences ->
        val defaultAnimeTypes = AnimeType.entries.map { it.key }.toSet()
        UiPreferences(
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
            calendarFilterSidebarVisible = preferences[KEY_CALENDAR_FILTER_SIDEBAR_VISIBLE] ?: false,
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
            hideWatchlistItemsInSimilar = preferences[KEY_HIDE_WATCHLIST_ITEMS_IN_SIMILAR] ?: false,
            hideWatchlistItemsInRecommended = preferences[KEY_HIDE_WATCHLIST_ITEMS_IN_RECOMMENDED] ?: false
        )
    }

    suspend fun setViewMode(viewMode: ViewMode) {
        dataStore.edit { it[KEY_VIEW_MODE] = viewMode.name }
    }

    suspend fun updateFilters(transform: (UiPreferences) -> UiPreferences) {
        dataStore.edit { preferences ->
            val defaultAnimeTypes = AnimeType.entries.map { it.key }.toSet()
            val current = UiPreferences(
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
                calendarFilterSidebarVisible = preferences[KEY_CALENDAR_FILTER_SIDEBAR_VISIBLE] ?: false,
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
                hideWatchlistItemsInSimilar = preferences[KEY_HIDE_WATCHLIST_ITEMS_IN_SIMILAR] ?: false,
                hideWatchlistItemsInRecommended = preferences[KEY_HIDE_WATCHLIST_ITEMS_IN_RECOMMENDED] ?: false
            )
            val updated = transform(current)
            preferences[KEY_FILTER_SHOW_TV] = updated.filterShowTv
            preferences[KEY_FILTER_SHOW_ANIME] = updated.filterShowAnime
            preferences[KEY_FILTER_SHOW_MOVIES] = updated.filterShowMovies
            preferences[KEY_FILTER_ONLY_UNWATCHED] = updated.filterOnlyUnwatched
            preferences[KEY_FILTER_ONLY_PREMIERES] = updated.filterOnlyPremieres
            preferences[KEY_FILTER_ONLY_FINALES] = updated.filterOnlyFinales
            preferences[KEY_FILTER_ONLY_DIGITAL_DVD] = updated.filterOnlyDigitalDvd
            preferences[KEY_FILTER_ONLY_NOTIFICATIONS] = updated.filterOnlyNotifications
            preferences[KEY_FILTER_SHOW_EARLIER] = updated.filterShowEarlier
            preferences[KEY_CALENDAR_FILTER_SIDEBAR_VISIBLE] = updated.calendarFilterSidebarVisible
            preferences[KEY_TRENDING_EXCLUDE_ON_MY_LISTS] = updated.trendingExcludeOnMyLists
            preferences[KEY_TRENDING_SHOW_MOVIES] = updated.trendingShowMovies
            preferences[KEY_TRENDING_SHOW_TV] = updated.trendingShowTv
            preferences[KEY_TRENDING_SHOW_ANIME] = updated.trendingShowAnime
            preferences[KEY_TRENDING_MIN_RATING] = updated.trendingMinRating
            preferences[KEY_TRENDING_MIN_YEAR] = updated.trendingMinYear
            preferences[KEY_TRENDING_HAS_DVD] = updated.trendingHasDvd
            preferences[KEY_TRENDING_FILTER_SIDEBAR_VISIBLE] = updated.trendingFilterSidebarVisible
            preferences[KEY_TRENDING_INCLUDED_GENRES] = updated.trendingIncludedGenres
            preferences[KEY_TRENDING_EXCLUDED_GENRES] = updated.trendingExcludedGenres
            preferences[KEY_DISCOVER_SHOW_MOVIES] = updated.discoverShowMovies
            preferences[KEY_DISCOVER_SHOW_TV] = updated.discoverShowTv
            preferences[KEY_DISCOVER_SHOW_ANIME] = updated.discoverShowAnime
            preferences[KEY_DISCOVER_MIN_RATING] = updated.discoverMinRating
            preferences[KEY_DISCOVER_MIN_YEAR] = updated.discoverMinYear
            preferences[KEY_DISCOVER_MAX_YEAR] = updated.discoverMaxYear
            preferences[KEY_DISCOVER_HAS_DVD] = updated.discoverHasDvd
            preferences[KEY_DISCOVER_FILTER_SIDEBAR_VISIBLE] = updated.discoverFilterSidebarVisible
            preferences[KEY_DISCOVER_INCLUDED_GENRES] = updated.discoverIncludedGenres
            preferences[KEY_DISCOVER_EXCLUDED_GENRES] = updated.discoverExcludedGenres
            preferences[KEY_DISCOVER_SELECTED_ANIME_TYPES] = updated.discoverSelectedAnimeTypes
            preferences[KEY_HIDE_WATCHLIST_ITEMS_IN_SIMILAR] = updated.hideWatchlistItemsInSimilar
            preferences[KEY_HIDE_WATCHLIST_ITEMS_IN_RECOMMENDED] = updated.hideWatchlistItemsInRecommended
        }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    suspend fun setAllPreferences(prefs: UiPreferences) {
        dataStore.edit { preferences ->
            preferences[KEY_VIEW_MODE] = prefs.viewMode.name
            preferences[KEY_FILTER_SHOW_TV] = prefs.filterShowTv
            preferences[KEY_FILTER_SHOW_ANIME] = prefs.filterShowAnime
            preferences[KEY_FILTER_SHOW_MOVIES] = prefs.filterShowMovies
            preferences[KEY_FILTER_ONLY_UNWATCHED] = prefs.filterOnlyUnwatched
            preferences[KEY_FILTER_ONLY_PREMIERES] = prefs.filterOnlyPremieres
            preferences[KEY_FILTER_ONLY_FINALES] = prefs.filterOnlyFinales
            preferences[KEY_FILTER_ONLY_DIGITAL_DVD] = prefs.filterOnlyDigitalDvd
            preferences[KEY_FILTER_ONLY_NOTIFICATIONS] = prefs.filterOnlyNotifications
            preferences[KEY_FILTER_SHOW_EARLIER] = prefs.filterShowEarlier
            preferences[KEY_CALENDAR_FILTER_SIDEBAR_VISIBLE] = prefs.calendarFilterSidebarVisible
            preferences[KEY_TRENDING_EXCLUDE_ON_MY_LISTS] = prefs.trendingExcludeOnMyLists
            preferences[KEY_TRENDING_SHOW_MOVIES] = prefs.trendingShowMovies
            preferences[KEY_TRENDING_SHOW_TV] = prefs.trendingShowTv
            preferences[KEY_TRENDING_SHOW_ANIME] = prefs.trendingShowAnime
            preferences[KEY_TRENDING_MIN_RATING] = prefs.trendingMinRating
            preferences[KEY_TRENDING_MIN_YEAR] = prefs.trendingMinYear
            preferences[KEY_TRENDING_HAS_DVD] = prefs.trendingHasDvd
            preferences[KEY_TRENDING_FILTER_SIDEBAR_VISIBLE] = prefs.trendingFilterSidebarVisible
            preferences[KEY_TRENDING_INCLUDED_GENRES] = prefs.trendingIncludedGenres
            preferences[KEY_TRENDING_EXCLUDED_GENRES] = prefs.trendingExcludedGenres
            preferences[KEY_DISCOVER_SHOW_MOVIES] = prefs.discoverShowMovies
            preferences[KEY_DISCOVER_SHOW_TV] = prefs.discoverShowTv
            preferences[KEY_DISCOVER_SHOW_ANIME] = prefs.discoverShowAnime
            preferences[KEY_DISCOVER_MIN_RATING] = prefs.discoverMinRating
            preferences[KEY_DISCOVER_MIN_YEAR] = prefs.discoverMinYear
            preferences[KEY_DISCOVER_MAX_YEAR] = prefs.discoverMaxYear
            preferences[KEY_DISCOVER_HAS_DVD] = prefs.discoverHasDvd
            preferences[KEY_DISCOVER_FILTER_SIDEBAR_VISIBLE] = prefs.discoverFilterSidebarVisible
            preferences[KEY_DISCOVER_INCLUDED_GENRES] = prefs.discoverIncludedGenres
            preferences[KEY_DISCOVER_EXCLUDED_GENRES] = prefs.discoverExcludedGenres
            preferences[KEY_DISCOVER_SELECTED_ANIME_TYPES] = prefs.discoverSelectedAnimeTypes
        }
    }
}
