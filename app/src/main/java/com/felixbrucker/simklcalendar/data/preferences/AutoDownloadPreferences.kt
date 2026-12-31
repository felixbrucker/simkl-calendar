package com.felixbrucker.simklcalendar.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.felixbrucker.simklcalendar.data.model.SizeUnit
import com.felixbrucker.simklcalendar.data.model.convertToBytes
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.autoDownloadDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "auto_download_settings",
    produceMigrations = { context ->
        listOf(
            SharedPreferencesMigration(context, "auto_download_prefs"),
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = "notification_prefs",
                keysToMigrate = setOf("search_interval_hours")
            )
        )
    }
)

@JsonClass(generateAdapter = true)
data class TorrentProviderConfig(
    val id: String,
    val enabled: Boolean = true,
    val customBaseUrl: String? = null
)

val defaultTvProviderConfigs = listOf(
    TorrentProviderConfig(id = "tpb", enabled = true),
    TorrentProviderConfig(id = "apibay", enabled = true)
)

val defaultAnimeProviderConfigs = listOf(
    TorrentProviderConfig(id = "nyaa", enabled = true),
    TorrentProviderConfig(id = "nekobt", enabled = true),
    TorrentProviderConfig(id = "tpb", enabled = false),
    TorrentProviderConfig(id = "apibay", enabled = false)
)

val defaultMovieProviderConfigs = listOf(
    TorrentProviderConfig(id = "tpb", enabled = true),
    TorrentProviderConfig(id = "apibay", enabled = true)
)

@JsonClass(generateAdapter = true)
data class AutoDownloadPreferences(
    val quality: String = "1080p",
    val preferHevc: Boolean = true,
    val autoDownloadUnwatchedTv: Boolean = false,
    val autoDownloadUnwatchedAnime: Boolean = false,
    val autoDownloadUnwatchedMovie: Boolean = false,
    val autoDownloadSeasonUnwatchedTv: Boolean = false,
    val autoDownloadSeasonUnwatchedAnime: Boolean = false,
    val defaultDestinationAnime: String = "anime/{TITLE_ROMAJI}",
    val defaultDestinationTv: String = "series/{TITLE}",
    val defaultDestinationMovie: String = "movies",
    val enablePostProcessing: Boolean = false,
    val filenameTemplateAnime: String = "[{RELEASE_GROUP}] {TITLE_ROMAJI_SHORT} - {EPISODE_NUMBER} [{QUALITY} {SOURCE} {FORMAT} {ENCODER}]",
    val filenameTemplateTv: String = "{TITLE_SHORT}.{SEASON_EPISODE_SLUG}.{QUALITY}.{SOURCE}.{FORMAT}.{ENCODER}-{RELEASE_GROUP}",
    val filenameTemplateMovie: String = "{TITLE_SHORT}.{QUALITY}.{SOURCE}.{FORMAT}.{ENCODER}-{RELEASE_GROUP}",
    val useDotsInsteadOfSpacesAnime: Boolean = false,
    val useDotsInsteadOfSpacesTv: Boolean = true,
    val useDotsInsteadOfSpacesMovie: Boolean = true,
    val deleteFileOnWatched: Boolean = false,
    val deleteEmptyParentDirectoryAnime: Boolean = true,
    val deleteEmptyParentDirectoryTv: Boolean = true,
    val deleteEmptyParentDirectoryMovie: Boolean = false,
    val preferredKeywords: List<String> = emptyList(),
    val ignoreKeywords: List<String> = emptyList(),
    val searchIntervalHours: Int = 2,
    val singleItemMinSizeValue: Double = 100.0,
    val singleItemMinSizeUnit: SizeUnit = SizeUnit.MB,
    val singleItemMaxSizeValue: Double = 10.0,
    val singleItemMaxSizeUnit: SizeUnit = SizeUnit.GB,
    val seasonMinSizeValue: Double = 2.0,
    val seasonMinSizeUnit: SizeUnit = SizeUnit.GB,
    val seasonMaxSizeValue: Double = 40.0,
    val seasonMaxSizeUnit: SizeUnit = SizeUnit.GB,
    val tvProviderConfigs: List<TorrentProviderConfig> = defaultTvProviderConfigs,
    val animeProviderConfigs: List<TorrentProviderConfig> = defaultAnimeProviderConfigs,
    val movieProviderConfigs: List<TorrentProviderConfig> = defaultMovieProviderConfigs
) {
    val singleItemMinSizeBytes: Long
        get() = singleItemMinSizeValue.convertToBytes(singleItemMinSizeUnit)

    val singleItemMaxSizeBytes: Long
        get() = singleItemMaxSizeValue.convertToBytes(singleItemMaxSizeUnit)

    val seasonMinSizeBytes: Long
        get() = seasonMinSizeValue.convertToBytes(seasonMinSizeUnit)

    val seasonMaxSizeBytes: Long
        get() = seasonMaxSizeValue.convertToBytes(seasonMaxSizeUnit)
}

@Singleton
class AutoDownloadRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val dataStore = context.autoDownloadDataStore
    private val moshi: Moshi = Moshi.Builder().build()
    private val providerConfigListAdapter: JsonAdapter<List<TorrentProviderConfig>> by lazy {
        moshi.adapter(
            Types.newParameterizedType(List::class.java, TorrentProviderConfig::class.java)
        )
    }

    private fun parseProviderConfigs(json: String?, default: List<TorrentProviderConfig>): List<TorrentProviderConfig> {
        if (json.isNullOrBlank()) return default
        return runCatching { providerConfigListAdapter.fromJson(json) }.getOrNull() ?: default
    }

    companion object {
        private val KEY_QUALITY = stringPreferencesKey("quality")
        private val KEY_PREFER_HEVC = booleanPreferencesKey("prefer_hevc")
        private val KEY_UNWATCHED_TV = booleanPreferencesKey("auto_download_unwatched_tv")
        private val KEY_UNWATCHED_ANIME = booleanPreferencesKey("auto_download_unwatched_anime")
        private val KEY_UNWATCHED_MOVIE = booleanPreferencesKey("auto_download_unwatched_movie")
        private val KEY_SEASON_UNWATCHED_TV = booleanPreferencesKey("auto_download_season_unwatched_tv")
        private val KEY_SEASON_UNWATCHED_ANIME = booleanPreferencesKey("auto_download_season_unwatched_anime")
        private val KEY_DEFAULT_DESTINATION_ANIME = stringPreferencesKey("default_destination_anime")
        private val KEY_DEFAULT_DESTINATION_TV = stringPreferencesKey("default_destination_tv")
        private val KEY_DEFAULT_DESTINATION_MOVIE = stringPreferencesKey("default_destination_movie")
        private val KEY_ENABLE_POST_PROCESSING = booleanPreferencesKey("enable_post_processing")
        private val KEY_FILENAME_TEMPLATE_ANIME = stringPreferencesKey("filename_template_anime")
        private val KEY_FILENAME_TEMPLATE_TV = stringPreferencesKey("filename_template_tv")
        private val KEY_FILENAME_TEMPLATE_MOVIE = stringPreferencesKey("filename_template_movie")
        private val KEY_USE_DOTS_ANIME = booleanPreferencesKey("use_dots_anime")
        private val KEY_USE_DOTS_TV = booleanPreferencesKey("use_dots_tv")
        private val KEY_USE_DOTS_MOVIE = booleanPreferencesKey("use_dots_movie")
        private val KEY_DELETE_FILE_ON_WATCHED = booleanPreferencesKey("delete_file_on_watched")
        private val KEY_DELETE_EMPTY_PARENT_DIRECTORY_ANIME = booleanPreferencesKey("delete_empty_parent_directory_anime")
        private val KEY_DELETE_EMPTY_PARENT_DIRECTORY_TV = booleanPreferencesKey("delete_empty_parent_directory_tv")
        private val KEY_DELETE_EMPTY_PARENT_DIRECTORY_MOVIE = booleanPreferencesKey("delete_empty_parent_directory_movie")
        private val KEY_PREFERRED_KEYWORDS = stringPreferencesKey("preferred_keywords")
        private val KEY_IGNORE_KEYWORDS = stringPreferencesKey("ignore_keywords")
        private val KEY_SEARCH_INTERVAL_HOURS = intPreferencesKey("search_interval_hours")
        private val KEY_SINGLE_ITEM_MIN_SIZE_VALUE = doublePreferencesKey("single_item_min_size_value")
        private val KEY_SINGLE_ITEM_MIN_SIZE_UNIT = stringPreferencesKey("single_item_min_size_unit")
        private val KEY_SINGLE_ITEM_MAX_SIZE_VALUE = doublePreferencesKey("single_item_max_size_value")
        private val KEY_SINGLE_ITEM_MAX_SIZE_UNIT = stringPreferencesKey("single_item_max_size_unit")
        private val KEY_SEASON_MIN_SIZE_VALUE = doublePreferencesKey("season_min_size_value")
        private val KEY_SEASON_MIN_SIZE_UNIT = stringPreferencesKey("season_min_size_unit")
        private val KEY_SEASON_MAX_SIZE_VALUE = doublePreferencesKey("season_max_size_value")
        private val KEY_SEASON_MAX_SIZE_UNIT = stringPreferencesKey("season_max_size_unit")
        private val KEY_TV_PROVIDER_CONFIGS = stringPreferencesKey("tv_provider_configs")
        private val KEY_ANIME_PROVIDER_CONFIGS = stringPreferencesKey("anime_provider_configs")
        private val KEY_MOVIE_PROVIDER_CONFIGS = stringPreferencesKey("movie_provider_configs")
    }

    val preferencesFlow: Flow<AutoDownloadPreferences> = dataStore.data.map { preferences ->
        AutoDownloadPreferences(
            quality = preferences[KEY_QUALITY] ?: "1080p",
            preferHevc = preferences[KEY_PREFER_HEVC] ?: true,
            autoDownloadUnwatchedTv = preferences[KEY_UNWATCHED_TV] ?: false,
            autoDownloadUnwatchedAnime = preferences[KEY_UNWATCHED_ANIME] ?: false,
            autoDownloadUnwatchedMovie = preferences[KEY_UNWATCHED_MOVIE] ?: false,
            autoDownloadSeasonUnwatchedTv = preferences[KEY_SEASON_UNWATCHED_TV] ?: false,
            autoDownloadSeasonUnwatchedAnime = preferences[KEY_SEASON_UNWATCHED_ANIME] ?: false,
            defaultDestinationAnime = preferences[KEY_DEFAULT_DESTINATION_ANIME] ?: "anime/{TITLE_ROMAJI}",
            defaultDestinationTv = preferences[KEY_DEFAULT_DESTINATION_TV] ?: "series/{TITLE}",
            defaultDestinationMovie = preferences[KEY_DEFAULT_DESTINATION_MOVIE] ?: "movies",
            enablePostProcessing = preferences[KEY_ENABLE_POST_PROCESSING] ?: false,
            filenameTemplateAnime = preferences[KEY_FILENAME_TEMPLATE_ANIME] ?: "[{RELEASE_GROUP}] {TITLE_ROMAJI_SHORT} - {EPISODE_NUMBER} [{QUALITY} {SOURCE} {FORMAT} {ENCODER}]",
            filenameTemplateTv = preferences[KEY_FILENAME_TEMPLATE_TV] ?: "{TITLE_SHORT}.{SEASON_EPISODE_SLUG}.{QUALITY}.{SOURCE}.{FORMAT}.{ENCODER}-{RELEASE_GROUP}",
            filenameTemplateMovie = preferences[KEY_FILENAME_TEMPLATE_MOVIE] ?: "{TITLE_SHORT}.{QUALITY}.{SOURCE}.{FORMAT}.{ENCODER}-{RELEASE_GROUP}",
            useDotsInsteadOfSpacesAnime = preferences[KEY_USE_DOTS_ANIME] ?: false,
            useDotsInsteadOfSpacesTv = preferences[KEY_USE_DOTS_TV] ?: true,
            useDotsInsteadOfSpacesMovie = preferences[KEY_USE_DOTS_MOVIE] ?: true,
            deleteFileOnWatched = preferences[KEY_DELETE_FILE_ON_WATCHED] ?: false,
            deleteEmptyParentDirectoryAnime = preferences[KEY_DELETE_EMPTY_PARENT_DIRECTORY_ANIME] ?: true,
            deleteEmptyParentDirectoryTv = preferences[KEY_DELETE_EMPTY_PARENT_DIRECTORY_TV] ?: true,
            deleteEmptyParentDirectoryMovie = preferences[KEY_DELETE_EMPTY_PARENT_DIRECTORY_MOVIE] ?: false,
            preferredKeywords = preferences[KEY_PREFERRED_KEYWORDS]?.split("\n")?.filter { it.isNotBlank() } ?: emptyList(),
            ignoreKeywords = preferences[KEY_IGNORE_KEYWORDS]?.split("\n")?.filter { it.isNotBlank() } ?: emptyList(),
            searchIntervalHours = preferences[KEY_SEARCH_INTERVAL_HOURS] ?: 2,
            singleItemMinSizeValue = preferences[KEY_SINGLE_ITEM_MIN_SIZE_VALUE] ?: 100.0,
            singleItemMinSizeUnit = SizeUnit.fromSymbol(preferences[KEY_SINGLE_ITEM_MIN_SIZE_UNIT]),
            singleItemMaxSizeValue = preferences[KEY_SINGLE_ITEM_MAX_SIZE_VALUE] ?: 10.0,
            singleItemMaxSizeUnit = SizeUnit.fromSymbol(preferences[KEY_SINGLE_ITEM_MAX_SIZE_UNIT] ?: "GB"),
            seasonMinSizeValue = preferences[KEY_SEASON_MIN_SIZE_VALUE] ?: 2.0,
            seasonMinSizeUnit = SizeUnit.fromSymbol(preferences[KEY_SEASON_MIN_SIZE_UNIT] ?: "GB"),
            seasonMaxSizeValue = preferences[KEY_SEASON_MAX_SIZE_VALUE] ?: 40.0,
            seasonMaxSizeUnit = SizeUnit.fromSymbol(preferences[KEY_SEASON_MAX_SIZE_UNIT] ?: "GB"),
            tvProviderConfigs = parseProviderConfigs(preferences[KEY_TV_PROVIDER_CONFIGS], defaultTvProviderConfigs),
            animeProviderConfigs = parseProviderConfigs(preferences[KEY_ANIME_PROVIDER_CONFIGS], defaultAnimeProviderConfigs),
            movieProviderConfigs = parseProviderConfigs(preferences[KEY_MOVIE_PROVIDER_CONFIGS], defaultMovieProviderConfigs)
        )
    }

    suspend fun setQuality(quality: String) {
        dataStore.edit { it[KEY_QUALITY] = quality }
    }

    suspend fun setPreferHevc(prefer: Boolean) {
        dataStore.edit { it[KEY_PREFER_HEVC] = prefer }
    }

    suspend fun setAutoDownloadUnwatchedTv(enabled: Boolean) {
        dataStore.edit { it[KEY_UNWATCHED_TV] = enabled }
    }

    suspend fun setAutoDownloadUnwatchedAnime(enabled: Boolean) {
        dataStore.edit { it[KEY_UNWATCHED_ANIME] = enabled }
    }

    suspend fun setAutoDownloadUnwatchedMovie(enabled: Boolean) {
        dataStore.edit { it[KEY_UNWATCHED_MOVIE] = enabled }
    }

    suspend fun setAutoDownloadSeasonUnwatchedTv(enabled: Boolean) {
        dataStore.edit { it[KEY_SEASON_UNWATCHED_TV] = enabled }
    }

    suspend fun setAutoDownloadSeasonUnwatchedAnime(enabled: Boolean) {
        dataStore.edit { it[KEY_SEASON_UNWATCHED_ANIME] = enabled }
    }

    suspend fun setDefaultDestinationAnime(destination: String) {
        dataStore.edit { it[KEY_DEFAULT_DESTINATION_ANIME] = destination }
    }

    suspend fun setDefaultDestinationTv(destination: String) {
        dataStore.edit { it[KEY_DEFAULT_DESTINATION_TV] = destination }
    }

    suspend fun setDefaultDestinationMovie(destination: String) {
        dataStore.edit { it[KEY_DEFAULT_DESTINATION_MOVIE] = destination }
    }

    suspend fun setEnablePostProcessing(enabled: Boolean) {
        dataStore.edit { it[KEY_ENABLE_POST_PROCESSING] = enabled }
    }

    suspend fun setFilenameTemplateAnime(template: String) {
        dataStore.edit { it[KEY_FILENAME_TEMPLATE_ANIME] = template }
    }

    suspend fun setFilenameTemplateTv(template: String) {
        dataStore.edit { it[KEY_FILENAME_TEMPLATE_TV] = template }
    }

    suspend fun setFilenameTemplateMovie(template: String) {
        dataStore.edit { it[KEY_FILENAME_TEMPLATE_MOVIE] = template }
    }

    suspend fun setUseDotsInsteadOfSpacesAnime(enabled: Boolean) {
        dataStore.edit { it[KEY_USE_DOTS_ANIME] = enabled }
    }

    suspend fun setUseDotsInsteadOfSpacesTv(enabled: Boolean) {
        dataStore.edit { it[KEY_USE_DOTS_TV] = enabled }
    }

    suspend fun setUseDotsInsteadOfSpacesMovie(enabled: Boolean) {
        dataStore.edit { it[KEY_USE_DOTS_MOVIE] = enabled }
    }

    suspend fun setDeleteFileOnWatched(enabled: Boolean) {
        dataStore.edit { it[KEY_DELETE_FILE_ON_WATCHED] = enabled }
    }

    suspend fun setDeleteEmptyParentDirectoryAnime(enabled: Boolean) {
        dataStore.edit { it[KEY_DELETE_EMPTY_PARENT_DIRECTORY_ANIME] = enabled }
    }

    suspend fun setDeleteEmptyParentDirectoryTv(enabled: Boolean) {
        dataStore.edit { it[KEY_DELETE_EMPTY_PARENT_DIRECTORY_TV] = enabled }
    }

    suspend fun setDeleteEmptyParentDirectoryMovie(enabled: Boolean) {
        dataStore.edit { it[KEY_DELETE_EMPTY_PARENT_DIRECTORY_MOVIE] = enabled }
    }

    suspend fun setPreferredKeywords(keywords: List<String>) {
        dataStore.edit { it[KEY_PREFERRED_KEYWORDS] = keywords.joinToString("\n") }
    }

    suspend fun setIgnoreKeywords(keywords: List<String>) {
        dataStore.edit { it[KEY_IGNORE_KEYWORDS] = keywords.joinToString("\n") }
    }

    suspend fun setSearchIntervalHours(hours: Int) {
        dataStore.edit { it[KEY_SEARCH_INTERVAL_HOURS] = hours }
    }

    suspend fun setSingleItemMinSize(value: Double, unit: SizeUnit) {
        dataStore.edit {
            it[KEY_SINGLE_ITEM_MIN_SIZE_VALUE] = value
            it[KEY_SINGLE_ITEM_MIN_SIZE_UNIT] = unit.symbol
        }
    }

    suspend fun setSingleItemMaxSize(value: Double, unit: SizeUnit) {
        dataStore.edit {
            it[KEY_SINGLE_ITEM_MAX_SIZE_VALUE] = value
            it[KEY_SINGLE_ITEM_MAX_SIZE_UNIT] = unit.symbol
        }
    }

    suspend fun setSeasonMinSize(value: Double, unit: SizeUnit) {
        dataStore.edit {
            it[KEY_SEASON_MIN_SIZE_VALUE] = value
            it[KEY_SEASON_MIN_SIZE_UNIT] = unit.symbol
        }
    }

    suspend fun setSeasonMaxSize(value: Double, unit: SizeUnit) {
        dataStore.edit {
            it[KEY_SEASON_MAX_SIZE_VALUE] = value
            it[KEY_SEASON_MAX_SIZE_UNIT] = unit.symbol
        }
    }

    suspend fun setTvProviderConfigs(configs: List<TorrentProviderConfig>) {
        dataStore.edit { it[KEY_TV_PROVIDER_CONFIGS] = providerConfigListAdapter.toJson(configs) }
    }

    suspend fun setAnimeProviderConfigs(configs: List<TorrentProviderConfig>) {
        dataStore.edit { it[KEY_ANIME_PROVIDER_CONFIGS] = providerConfigListAdapter.toJson(configs) }
    }

    suspend fun setMovieProviderConfigs(configs: List<TorrentProviderConfig>) {
        dataStore.edit { it[KEY_MOVIE_PROVIDER_CONFIGS] = providerConfigListAdapter.toJson(configs) }
    }

    suspend fun setProviderCustomBaseUrl(providerId: String, customBaseUrl: String?) {
        val prefs = preferencesFlow.first()
        val updatedTv = prefs.tvProviderConfigs.map {
            if (it.id == providerId) it.copy(customBaseUrl = customBaseUrl) else it
        }
        val updatedAnime = prefs.animeProviderConfigs.map {
            if (it.id == providerId) it.copy(customBaseUrl = customBaseUrl) else it
        }
        val updatedMovie = prefs.movieProviderConfigs.map {
            if (it.id == providerId) it.copy(customBaseUrl = customBaseUrl) else it
        }
        dataStore.edit { preferences ->
            preferences[KEY_TV_PROVIDER_CONFIGS] = providerConfigListAdapter.toJson(updatedTv)
            preferences[KEY_ANIME_PROVIDER_CONFIGS] = providerConfigListAdapter.toJson(updatedAnime)
            preferences[KEY_MOVIE_PROVIDER_CONFIGS] = providerConfigListAdapter.toJson(updatedMovie)
        }
    }

    suspend fun setAll(prefs: AutoDownloadPreferences) {
        dataStore.edit { preferences ->
            preferences[KEY_QUALITY] = prefs.quality
            preferences[KEY_PREFER_HEVC] = prefs.preferHevc
            preferences[KEY_UNWATCHED_TV] = prefs.autoDownloadUnwatchedTv
            preferences[KEY_UNWATCHED_ANIME] = prefs.autoDownloadUnwatchedAnime
            preferences[KEY_UNWATCHED_MOVIE] = prefs.autoDownloadUnwatchedMovie
            preferences[KEY_SEASON_UNWATCHED_TV] = prefs.autoDownloadSeasonUnwatchedTv
            preferences[KEY_SEASON_UNWATCHED_ANIME] = prefs.autoDownloadSeasonUnwatchedAnime
            preferences[KEY_DEFAULT_DESTINATION_ANIME] = prefs.defaultDestinationAnime
            preferences[KEY_DEFAULT_DESTINATION_TV] = prefs.defaultDestinationTv
            preferences[KEY_DEFAULT_DESTINATION_MOVIE] = prefs.defaultDestinationMovie
            preferences[KEY_ENABLE_POST_PROCESSING] = prefs.enablePostProcessing
            preferences[KEY_FILENAME_TEMPLATE_ANIME] = prefs.filenameTemplateAnime
            preferences[KEY_FILENAME_TEMPLATE_TV] = prefs.filenameTemplateTv
            preferences[KEY_FILENAME_TEMPLATE_MOVIE] = prefs.filenameTemplateMovie
            preferences[KEY_USE_DOTS_ANIME] = prefs.useDotsInsteadOfSpacesAnime
            preferences[KEY_USE_DOTS_TV] = prefs.useDotsInsteadOfSpacesTv
            preferences[KEY_USE_DOTS_MOVIE] = prefs.useDotsInsteadOfSpacesMovie
            preferences[KEY_DELETE_FILE_ON_WATCHED] = prefs.deleteFileOnWatched
            preferences[KEY_DELETE_EMPTY_PARENT_DIRECTORY_ANIME] = prefs.deleteEmptyParentDirectoryAnime
            preferences[KEY_DELETE_EMPTY_PARENT_DIRECTORY_TV] = prefs.deleteEmptyParentDirectoryTv
            preferences[KEY_DELETE_EMPTY_PARENT_DIRECTORY_MOVIE] = prefs.deleteEmptyParentDirectoryMovie
            preferences[KEY_PREFERRED_KEYWORDS] = prefs.preferredKeywords.joinToString("\n")
            preferences[KEY_IGNORE_KEYWORDS] = prefs.ignoreKeywords.joinToString("\n")
            preferences[KEY_SEARCH_INTERVAL_HOURS] = prefs.searchIntervalHours
            preferences[KEY_SINGLE_ITEM_MIN_SIZE_VALUE] = prefs.singleItemMinSizeValue
            preferences[KEY_SINGLE_ITEM_MIN_SIZE_UNIT] = prefs.singleItemMinSizeUnit.symbol
            preferences[KEY_SINGLE_ITEM_MAX_SIZE_VALUE] = prefs.singleItemMaxSizeValue
            preferences[KEY_SINGLE_ITEM_MAX_SIZE_UNIT] = prefs.singleItemMaxSizeUnit.symbol
            preferences[KEY_SEASON_MIN_SIZE_VALUE] = prefs.seasonMinSizeValue
            preferences[KEY_SEASON_MIN_SIZE_UNIT] = prefs.seasonMinSizeUnit.symbol
            preferences[KEY_SEASON_MAX_SIZE_VALUE] = prefs.seasonMaxSizeValue
            preferences[KEY_SEASON_MAX_SIZE_UNIT] = prefs.seasonMaxSizeUnit.symbol
            preferences[KEY_TV_PROVIDER_CONFIGS] = providerConfigListAdapter.toJson(prefs.tvProviderConfigs)
            preferences[KEY_ANIME_PROVIDER_CONFIGS] = providerConfigListAdapter.toJson(prefs.animeProviderConfigs)
            preferences[KEY_MOVIE_PROVIDER_CONFIGS] = providerConfigListAdapter.toJson(prefs.movieProviderConfigs)
        }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }
}
