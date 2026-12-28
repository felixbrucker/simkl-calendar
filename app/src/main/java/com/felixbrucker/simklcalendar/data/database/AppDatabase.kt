package com.felixbrucker.simklcalendar.data.database

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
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
import com.felixbrucker.simklcalendar.data.database.entities.ActiveNotification
import com.felixbrucker.simklcalendar.data.database.entities.ActiveTrendingNotification
import com.felixbrucker.simklcalendar.data.database.entities.CalendarItem
import com.felixbrucker.simklcalendar.data.database.entities.CustomSearchLink
import com.felixbrucker.simklcalendar.data.database.entities.DiscoverCandidate
import com.felixbrucker.simklcalendar.data.database.entities.IgnoredMediaItem
import com.felixbrucker.simklcalendar.data.database.entities.ItemDownloadSettings
import com.felixbrucker.simklcalendar.data.database.entities.LocalItemState
import com.felixbrucker.simklcalendar.data.database.entities.MediaEpisode
import com.felixbrucker.simklcalendar.data.database.entities.MediaItem
import com.felixbrucker.simklcalendar.data.database.entities.MediaItemGenre
import com.felixbrucker.simklcalendar.data.database.entities.NotificationSetting
import com.felixbrucker.simklcalendar.data.database.entities.PersistentNotification
import com.felixbrucker.simklcalendar.data.database.entities.RecommendedMediaItem
import com.felixbrucker.simklcalendar.data.database.entities.RelatedMediaItem
import com.felixbrucker.simklcalendar.data.database.entities.SeenTrendingItem
import com.felixbrucker.simklcalendar.data.database.entities.SimilarMediaItem
import com.felixbrucker.simklcalendar.data.database.entities.TrackedWatchlistItem
import com.felixbrucker.simklcalendar.data.database.entities.TrendingEntry
import com.felixbrucker.simklcalendar.data.database.entities.UserToken
import com.felixbrucker.simklcalendar.data.database.entities.WatchedEpisode
import com.felixbrucker.simklcalendar.data.database.entities.WatchlistItem

@Database(
    entities = [
        UserToken::class,
        CalendarItem::class,
        NotificationSetting::class,
        TrackedWatchlistItem::class,
        WatchedEpisode::class,
        CustomSearchLink::class,
        ItemDownloadSettings::class,
        LocalItemState::class,
        ActiveNotification::class,
        ActiveTrendingNotification::class,
        MediaItem::class,
        TrendingEntry::class,
        WatchlistItem::class,
        SeenTrendingItem::class,
        MediaEpisode::class,
        RelatedMediaItem::class,
        SimilarMediaItem::class,
        RecommendedMediaItem::class,
        MediaItemGenre::class,
        IgnoredMediaItem::class,
        PersistentNotification::class,
    ],
    views = [
        DiscoverCandidate::class,
    ],
    version = 54,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 7, to = 8),
        AutoMigration(from = 8, to = 9, spec = Migration8To9::class),
        AutoMigration(from = 9, to = 10),
        AutoMigration(from = 10, to = 11),
        AutoMigration(from = 11, to = 12),
        AutoMigration(from = 12, to = 13),
        AutoMigration(from = 13, to = 14, spec = Migration13To14::class),
        AutoMigration(from = 14, to = 15),
        AutoMigration(from = 15, to = 16),
        AutoMigration(from = 16, to = 17, spec = Migration16To17::class),
        AutoMigration(from = 17, to = 18),
        AutoMigration(from = 18, to = 19, spec = Migration18To19::class),
        AutoMigration(from = 20, to = 21),
        AutoMigration(from = 24, to = 25),
        AutoMigration(from = 25, to = 26),
        AutoMigration(from = 26, to = 27),
        AutoMigration(from = 27, to = 28),
        AutoMigration(from = 28, to = 29),
        AutoMigration(from = 29, to = 30, spec = Migration29To30::class),
        AutoMigration(from = 31, to = 32),
        AutoMigration(from = 32, to = 33),
        AutoMigration(from = 33, to = 34),
        AutoMigration(from = 34, to = 35),
        AutoMigration(from = 35, to = 36),
        AutoMigration(from = 36, to = 37),
        AutoMigration(from = 37, to = 38),
        AutoMigration(from = 38, to = 39),
        AutoMigration(from = 39, to = 40),
        AutoMigration(from = 40, to = 41),
        AutoMigration(from = 41, to = 42),
        AutoMigration(from = 42, to = 43),
        AutoMigration(from = 43, to = 44),
        AutoMigration(from = 44, to = 45),
        AutoMigration(from = 45, to = 46, spec = Migration45To46::class),
        AutoMigration(from = 46, to = 47),
        AutoMigration(from = 47, to = 48),
        AutoMigration(from = 48, to = 49),
        AutoMigration(from = 49, to = 50),
        AutoMigration(from = 50, to = 51),
        AutoMigration(from = 51, to = 52),
        AutoMigration(from = 52, to = 53),
        AutoMigration(from = 53, to = 54),
    ]
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userTokenDao(): UserTokenDao
    abstract fun calendarItemDao(): CalendarItemDao
    abstract fun notificationSettingDao(): NotificationSettingDao
    abstract fun watchlistDao(): WatchlistDao
    abstract fun watchedEpisodeDao(): WatchedEpisodeDao
    abstract fun customSearchLinkDao(): CustomSearchLinkDao
    abstract fun activeNotificationDao(): ActiveNotificationDao
    abstract fun activeTrendingNotificationDao(): ActiveTrendingNotificationDao
    abstract fun itemDownloadSettingsDao(): ItemDownloadSettingsDao
    abstract fun mediaItemDao(): MediaItemDao
    abstract fun trendingEntryDao(): TrendingEntryDao
    abstract fun watchlistItemDao(): WatchlistItemDao
    abstract fun seenTrendingItemDao(): SeenTrendingItemDao
    abstract fun ignoredMediaItemDao(): IgnoredMediaItemDao
    abstract fun persistentNotificationDao(): PersistentNotificationDao

    companion object {
        fun makeDatabase(context: Context): AppDatabase {
            return Room
                .databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "simkl_calendar_database"
                )
                .addMigrations(*manualMigrations)
                .build()
        }
    }
}
