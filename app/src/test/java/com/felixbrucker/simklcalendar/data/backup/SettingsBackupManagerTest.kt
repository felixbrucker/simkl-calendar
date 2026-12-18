package com.felixbrucker.simklcalendar.data.backup

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import com.felixbrucker.simklcalendar.data.database.daos.CustomSearchLinkDao
import com.felixbrucker.simklcalendar.data.database.daos.IgnoredMediaItemDao
import com.felixbrucker.simklcalendar.data.database.daos.ItemDownloadSettingsDao
import com.felixbrucker.simklcalendar.data.database.daos.NotificationSettingDao
import com.felixbrucker.simklcalendar.data.database.daos.SeenTrendingItemDao
import com.felixbrucker.simklcalendar.data.database.daos.WatchlistDao
import com.felixbrucker.simklcalendar.data.database.entities.IgnoredMediaItem
import com.felixbrucker.simklcalendar.data.database.entities.SeenTrendingItem
import com.felixbrucker.simklcalendar.data.model.AppBackupData
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.preferences.AppSettingsRepository
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadRepository
import com.felixbrucker.simklcalendar.data.preferences.NotificationRepository
import com.felixbrucker.simklcalendar.data.preferences.UiRepository
import com.felixbrucker.simklcalendar.di.JsonModule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.Instant

class SettingsBackupManagerTest {

    private lateinit var context: Context
    private lateinit var contentResolver: ContentResolver
    private lateinit var seenTrendingItemDao: SeenTrendingItemDao
    private lateinit var ignoredMediaItemDao: IgnoredMediaItemDao
    private lateinit var backupManager: SettingsBackupManager

    @Before
    fun setUp() {
        context = mockk(relaxed = true)
        contentResolver = mockk(relaxed = true)
        every { context.contentResolver } returns contentResolver

        seenTrendingItemDao = mockk(relaxed = true)
        ignoredMediaItemDao = mockk(relaxed = true)

        backupManager = SettingsBackupManager(
            context = context,
            appSettingsRepo = mockk<AppSettingsRepository>(relaxed = true),
            autoDownloadRepo = mockk<AutoDownloadRepository>(relaxed = true),
            notificationRepo = mockk<NotificationRepository>(relaxed = true),
            uiRepo = mockk<UiRepository>(relaxed = true),
            storageRepo = mockk<com.felixbrucker.simklcalendar.data.preferences.StorageRepository>(relaxed = true),
            notificationSettingDao = mockk<NotificationSettingDao>(relaxed = true),
            itemDownloadSettingsDao = mockk<ItemDownloadSettingsDao>(relaxed = true),
            customSearchLinkDao = mockk<CustomSearchLinkDao>(relaxed = true),
            watchlistDao = mockk<WatchlistDao>(relaxed = true),
            seenTrendingItemDao = seenTrendingItemDao,
            ignoredMediaItemDao = ignoredMediaItemDao,
            moshi = JsonModule.provideMoshi()
        )
    }

    @Test
    fun testExportAndReadSeenAndIgnoredItems() = runTest {
        val seenItems = listOf(SeenTrendingItem(simklId = 10, mediaType = MediaType.ANIME, firstSeenAt = Instant.parse("2026-01-01T00:00:00Z")))
        val ignoredItems = listOf(IgnoredMediaItem(simklId = 20))
        coEvery { seenTrendingItemDao.getAllSeenTrendingItems() } returns seenItems
        coEvery { ignoredMediaItemDao.getAllIgnoredMediaItems() } returns ignoredItems

        val outputStream = ByteArrayOutputStream()
        val uri = mockk<Uri>()
        every { contentResolver.openOutputStream(uri) } returns outputStream

        val exportResult = backupManager.exportSettings(
            uri = uri,
            exportAppSettings = false,
            exportNotificationSettings = false,
            exportDownloadSettings = false,
            exportSeenTrendingItems = true,
            exportIgnoredMediaItems = true
        )
        assertTrue(exportResult.isSuccess)

        every { contentResolver.openInputStream(uri) } returns ByteArrayInputStream(outputStream.toByteArray())
        val readResult = backupManager.readBackupMetadata(uri)
        assertTrue(readResult.isSuccess)
        assertEquals(seenItems, readResult.getOrNull()?.seenTrendingItems)
        assertEquals(ignoredItems, readResult.getOrNull()?.ignoredMediaItems)
    }

    @Test
    fun testImportSeenAndIgnoredItemsRespectsFlags() = runTest {
        val seenItems = listOf(SeenTrendingItem(simklId = 10, mediaType = MediaType.TV, firstSeenAt = Instant.parse("2026-01-01T00:00:00Z")))
        val ignoredItems = listOf(IgnoredMediaItem(simklId = 20))
        val backupData = AppBackupData(
            seenTrendingItems = seenItems,
            ignoredMediaItems = ignoredItems
        )

        val skipResult = backupManager.importSettings(
            backupData = backupData,
            importAppSettings = false,
            importNotificationSettings = false,
            importDownloadSettings = false,
            importSeenTrendingItems = false,
            importIgnoredMediaItems = false
        )
        assertTrue(skipResult.isSuccess)
        coVerify(exactly = 0) { seenTrendingItemDao.insertSeenTrendingItems(any()) }
        coVerify(exactly = 0) { ignoredMediaItemDao.insertIgnoredItems(any()) }

        val importResult = backupManager.importSettings(
            backupData = backupData,
            importAppSettings = false,
            importNotificationSettings = false,
            importDownloadSettings = false,
            importSeenTrendingItems = true,
            importIgnoredMediaItems = true
        )
        assertTrue(importResult.isSuccess)
        coVerify(exactly = 1) { seenTrendingItemDao.insertSeenTrendingItems(seenItems) }
        coVerify(exactly = 1) { ignoredMediaItemDao.insertIgnoredItems(ignoredItems) }
    }
}
