package com.felixbrucker.simklcalendar

import android.content.Context
import com.felixbrucker.simklcalendar.data.database.AppDatabase
import com.felixbrucker.simklcalendar.data.database.daos.CalendarItemDao
import com.felixbrucker.simklcalendar.data.database.daos.CustomSearchLinkDao
import com.felixbrucker.simklcalendar.data.database.daos.ItemDownloadSettingsDao
import com.felixbrucker.simklcalendar.data.database.daos.NotificationSettingDao
import com.felixbrucker.simklcalendar.data.database.daos.UserTokenDao
import com.felixbrucker.simklcalendar.data.database.daos.WatchedEpisodeDao
import com.felixbrucker.simklcalendar.data.database.daos.WatchlistDao
import com.felixbrucker.simklcalendar.data.network.RefreshMutexProvider
import com.felixbrucker.simklcalendar.data.network.TokenRefreshProvider
import com.felixbrucker.simklcalendar.data.network.interceptor.ObfuscatingLoggingInterceptor
import com.felixbrucker.simklcalendar.data.network.interceptor.PlainLoggingInterceptor
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadRepository
import com.felixbrucker.simklcalendar.data.repository.CalendarRepository
import com.felixbrucker.simklcalendar.data.repository.UserRepository
import com.felixbrucker.simklcalendar.data.util.MediaStatusResolver
import com.felixbrucker.simklcalendar.di.DatabaseModule
import com.felixbrucker.simklcalendar.di.JsonModule
import com.felixbrucker.simklcalendar.di.NetworkModule
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.test.TestScope
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

class DiModulesTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var tokenDao: UserTokenDao
    private lateinit var calendarDao: CalendarItemDao
    private lateinit var settingDao: NotificationSettingDao
    private lateinit var watchlistDao: WatchlistDao
    private lateinit var watchedDao: WatchedEpisodeDao
    private lateinit var searchLinkDao: CustomSearchLinkDao
    private lateinit var itemDownloadSettingsDao: ItemDownloadSettingsDao
    private lateinit var autoDownloadRepo: AutoDownloadRepository
    private val testScope = TestScope()

    @Before
    fun setUp() {
        context = mockk(relaxed = true)
        db = mockk(relaxed = true)
        tokenDao = mockk(relaxed = true)
        calendarDao = mockk(relaxed = true)
        settingDao = mockk(relaxed = true)
        watchlistDao = mockk(relaxed = true)
        watchedDao = mockk(relaxed = true)
        searchLinkDao = mockk(relaxed = true)
        itemDownloadSettingsDao = mockk(relaxed = true)
        autoDownloadRepo = mockk(relaxed = true)
        every { db.userTokenDao() } returns tokenDao
        every { db.calendarItemDao() } returns calendarDao
        every { db.notificationSettingDao() } returns settingDao
        every { db.watchlistDao() } returns watchlistDao
        every { db.watchedEpisodeDao() } returns watchedDao
        every { db.customSearchLinkDao() } returns searchLinkDao
        every { db.itemDownloadSettingsDao() } returns itemDownloadSettingsDao
        mockkObject(AppDatabase.Companion)
        every { AppDatabase.makeDatabase(context) } returns db
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun testDatabaseModuleProviders() {
        val providedDb = DatabaseModule.provideAppDatabase(context)
        val userTokenDao = DatabaseModule.provideUserTokenDao(db)
        val calendarItemDao = DatabaseModule.provideCalendarItemDao(db)
        val notificationSettingDao = DatabaseModule.provideNotificationSettingDao(db)
        val watchlistDaoRes = DatabaseModule.provideWatchlistDao(db)
        val watchedEpisodeDao = DatabaseModule.provideWatchedEpisodeDao(db)
        val customSearchLinkDao = DatabaseModule.provideCustomSearchLinkDao(db)
        val itemDownloadSettingsDaoRes = DatabaseModule.provideItemDownloadSettingsDao(db)

        assertNotNull(providedDb)
        assertNotNull(userTokenDao)
        assertNotNull(calendarItemDao)
        assertNotNull(notificationSettingDao)
        assertNotNull(watchlistDaoRes)
        assertNotNull(watchedEpisodeDao)
        assertNotNull(customSearchLinkDao)
        assertNotNull(itemDownloadSettingsDaoRes)
    }

    @Test
    fun testJsonModuleProviders() {
        val moshi = JsonModule.provideMoshi()

        assertNotNull(moshi)
    }

    @Test
    fun testNetworkModuleProviders() {
        val moshi = JsonModule.provideMoshi()
        val plainLoggingInterceptor = PlainLoggingInterceptor()
        val apiService = NetworkModule.providePublicSimklApiService(moshi, plainLoggingInterceptor)

        val refreshMutexProvider = mockk<RefreshMutexProvider>(relaxed = true)
        val tokenRefreshProvider = mockk<TokenRefreshProvider>(relaxed = true)
        val obfuscatingLoggingInterceptor = ObfuscatingLoggingInterceptor(tokenDao, testScope)
        val authenticatedApiService = NetworkModule.provideAuthenticatedSimklApiService(
            moshi = moshi,
            tokenDao = tokenDao,
            refreshMutexProvider = refreshMutexProvider,
            tokenRefreshProvider = tokenRefreshProvider,
            loggingInterceptor = obfuscatingLoggingInterceptor
        )

        assertNotNull(moshi)
        assertNotNull(apiService)
        assertNotNull(authenticatedApiService)
    }

    @Test
    fun testDomainRepositoryInstantiation() {
        val mediaStatusResolver = MediaStatusResolver(autoDownloadRepo)
        val userRepo = UserRepository(
            tokenDao = tokenDao,
            watchlistDao = watchlistDao,
            customSearchLinkDao = searchLinkDao,
            publicSimklApiService = mockk(relaxed = true),
            authenticatedSimklApiService = mockk(relaxed = true),
            appSettingsRepo = mockk(relaxed = true),
            autoDownloadRepo = autoDownloadRepo,
            notificationRepo = mockk(relaxed = true),
            authRepo = mockk(relaxed = true),
            syncMetadataRepo = mockk(relaxed = true),
            uiRepo = mockk(relaxed = true),
            appScope = testScope,
        )
        val calendarRepo = CalendarRepository(
            calendarDao = calendarDao,
            watchlistDao = watchlistDao,
            watchlistItemDao = mockk(relaxed = true),
            mediaStatusResolver = mediaStatusResolver
        )

        assertNotNull(userRepo)
        assertNotNull(calendarRepo)
    }
}
