package com.felixbrucker.simklcalendar.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.felixbrucker.simklcalendar.data.model.SizeUnit
import com.felixbrucker.simklcalendar.data.model.convertToBytes
import com.squareup.moshi.JsonClass
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.storageDataStore: DataStore<Preferences> by preferencesDataStore(name = "storage_settings")

@JsonClass(generateAdapter = true)
data class StoragePreferences(
    val retainFreeSpaceValue: Double = 5.0,
    val retainFreeSpaceUnit: SizeUnit = SizeUnit.GB
) {
    val retainFreeSizeBytes: Long
        get() = retainFreeSpaceValue.convertToBytes(retainFreeSpaceUnit)
}

@Singleton
class StorageRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val dataStore = context.storageDataStore

    companion object {
        private val KEY_RETAIN_FREE_SPACE_VALUE = doublePreferencesKey("retain_free_space_value")
        private val KEY_RETAIN_FREE_SPACE_UNIT = stringPreferencesKey("retain_free_space_unit")
    }

    val preferencesFlow: Flow<StoragePreferences> = dataStore.data.map { preferences ->
        StoragePreferences(
            retainFreeSpaceValue = preferences[KEY_RETAIN_FREE_SPACE_VALUE] ?: 5.0,
            retainFreeSpaceUnit = SizeUnit.fromSymbol(preferences[KEY_RETAIN_FREE_SPACE_UNIT] ?: "GB")
        )
    }

    suspend fun setRetainFreeSpace(value: Double, unit: SizeUnit) {
        dataStore.edit { preferences ->
            preferences[KEY_RETAIN_FREE_SPACE_VALUE] = value
            preferences[KEY_RETAIN_FREE_SPACE_UNIT] = unit.symbol
        }
    }

    suspend fun setAll(prefs: StoragePreferences) {
        dataStore.edit { preferences ->
            preferences[KEY_RETAIN_FREE_SPACE_VALUE] = prefs.retainFreeSpaceValue
            preferences[KEY_RETAIN_FREE_SPACE_UNIT] = prefs.retainFreeSpaceUnit.symbol
        }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }
}
