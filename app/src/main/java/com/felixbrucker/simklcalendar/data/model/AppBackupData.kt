package com.felixbrucker.simklcalendar.data.model

import com.felixbrucker.simklcalendar.data.database.entities.CustomSearchLink
import com.felixbrucker.simklcalendar.data.database.entities.IgnoredMediaItem
import com.felixbrucker.simklcalendar.data.database.entities.ItemDownloadSettings
import com.felixbrucker.simklcalendar.data.database.entities.NotificationSetting
import com.felixbrucker.simklcalendar.data.database.entities.SeenTrendingItem
import com.felixbrucker.simklcalendar.data.preferences.AppSettingsPreferences
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadPreferences
import com.felixbrucker.simklcalendar.data.preferences.NotificationPreferences
import com.felixbrucker.simklcalendar.data.preferences.StoragePreferences
import com.felixbrucker.simklcalendar.data.preferences.UiPreferences
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AppBackupData(
    val version: Int = 1,
    val appSettings: AppSettingsPreferences? = null,
    val autoDownload: AutoDownloadPreferences? = null,
    val notification: NotificationPreferences? = null,
    val ui: UiPreferences? = null,
    val storage: StoragePreferences? = null,
    val notificationSettings: List<NotificationSetting> = emptyList(),
    val itemDownloadSettings: List<ItemDownloadSettings> = emptyList(),
    val customSearchLinks: List<CustomSearchLink> = emptyList(),
    val seenTrendingItems: List<SeenTrendingItem> = emptyList(),
    val ignoredMediaItems: List<IgnoredMediaItem> = emptyList()
)
