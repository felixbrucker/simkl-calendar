package com.felixbrucker.simklcalendar.data.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.felixbrucker.simklcalendar.data.database.entities.ActiveTrendingNotification

@Dao
interface ActiveTrendingNotificationDao {
    @Query("SELECT * FROM active_trending_notifications")
    suspend fun getAllActiveTrendingNotifications(): List<ActiveTrendingNotification>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActiveTrendingNotification(notification: ActiveTrendingNotification)

    @Query("DELETE FROM active_trending_notifications WHERE simklId = :simklId")
    suspend fun deleteActiveTrendingNotification(simklId: Int)
}
