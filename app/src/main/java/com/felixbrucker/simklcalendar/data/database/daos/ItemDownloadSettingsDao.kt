package com.felixbrucker.simklcalendar.data.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.felixbrucker.simklcalendar.data.database.entities.ItemDownloadSettings
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDownloadSettingsDao {
    @Query("SELECT * FROM item_download_settings WHERE simklId = :simklId LIMIT 1")
    suspend fun getSettings(simklId: Int): ItemDownloadSettings?

    @Query("SELECT * FROM item_download_settings")
    suspend fun getAllItemDownloadSettings(): List<ItemDownloadSettings>

    @Query("SELECT * FROM item_download_settings WHERE simklId IN (:simklIds)")
    suspend fun getSettingsBySimklIds(simklIds: List<Int>): List<ItemDownloadSettings>

    @Query("SELECT * FROM item_download_settings WHERE simklId = :simklId LIMIT 1")
    fun getSettingsFlow(simklId: Int): Flow<ItemDownloadSettings?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(settings: ItemDownloadSettings)
}
