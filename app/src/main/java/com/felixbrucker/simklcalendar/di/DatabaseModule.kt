package com.felixbrucker.simklcalendar.di

import android.content.Context
import com.felixbrucker.simklcalendar.data.database.AppDatabase
import com.felixbrucker.simklcalendar.data.database.daos.ActiveNotificationDao
import com.felixbrucker.simklcalendar.data.database.daos.ActiveTrendingNotificationDao
import com.felixbrucker.simklcalendar.data.database.daos.CalendarItemDao
import com.felixbrucker.simklcalendar.data.database.daos.CustomSearchLinkDao
import com.felixbrucker.simklcalendar.data.database.daos.IgnoredMediaItemDao
import com.felixbrucker.simklcalendar.data.database.daos.ItemDownloadSettingsDao
import com.felixbrucker.simklcalendar.data.database.daos.MediaItemDao
import com.felixbrucker.simklcalendar.data.database.daos.NotificationSettingDao
import com.felixbrucker.simklcalendar.data.database.daos.PersistentNotificationDao
import com.felixbrucker.simklcalendar.data.database.daos.SeenTrendingItemDao
import com.felixbrucker.simklcalendar.data.database.daos.TrendingEntryDao
import com.felixbrucker.simklcalendar.data.database.daos.UserTokenDao
import com.felixbrucker.simklcalendar.data.database.daos.WatchedEpisodeDao
import com.felixbrucker.simklcalendar.data.database.daos.WatchlistDao
import com.felixbrucker.simklcalendar.data.database.daos.WatchlistItemDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return AppDatabase.makeDatabase(context)
    }

    @Provides
    @Singleton
    fun provideUserTokenDao(db: AppDatabase): UserTokenDao = db.userTokenDao()

    @Provides
    @Singleton
    fun provideCalendarItemDao(db: AppDatabase): CalendarItemDao = db.calendarItemDao()

    @Provides
    @Singleton
    fun provideNotificationSettingDao(db: AppDatabase): NotificationSettingDao = db.notificationSettingDao()

    @Provides
    @Singleton
    fun provideWatchlistDao(db: AppDatabase): WatchlistDao = db.watchlistDao()

    @Provides
    @Singleton
    fun provideWatchedEpisodeDao(db: AppDatabase): WatchedEpisodeDao = db.watchedEpisodeDao()

    @Provides
    @Singleton
    fun provideCustomSearchLinkDao(db: AppDatabase): CustomSearchLinkDao = db.customSearchLinkDao()

    @Provides
    @Singleton
    fun provideItemDownloadSettingsDao(db: AppDatabase): ItemDownloadSettingsDao = db.itemDownloadSettingsDao()

    @Provides
    @Singleton
    fun provideActiveNotificationDao(db: AppDatabase): ActiveNotificationDao = db.activeNotificationDao()

    @Provides
    @Singleton
    fun provideActiveTrendingNotificationDao(db: AppDatabase): ActiveTrendingNotificationDao = db.activeTrendingNotificationDao()

    @Provides
    @Singleton
    fun provideMediaItemDao(db: AppDatabase): MediaItemDao = db.mediaItemDao()

    @Provides
    @Singleton
    fun provideTrendingEntryDao(db: AppDatabase): TrendingEntryDao = db.trendingEntryDao()

    @Provides
    @Singleton
    fun provideWatchlistItemDao(db: AppDatabase): WatchlistItemDao = db.watchlistItemDao()

    @Provides
    @Singleton
    fun provideSeenTrendingItemDao(db: AppDatabase): SeenTrendingItemDao = db.seenTrendingItemDao()

    @Provides
    @Singleton
    fun provideIgnoredMediaItemDao(db: AppDatabase): IgnoredMediaItemDao = db.ignoredMediaItemDao()

    @Provides
    @Singleton
    fun providePersistentNotificationDao(db: AppDatabase): PersistentNotificationDao = db.persistentNotificationDao()
}
