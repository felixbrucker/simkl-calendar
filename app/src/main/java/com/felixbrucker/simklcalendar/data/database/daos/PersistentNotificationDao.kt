package com.felixbrucker.simklcalendar.data.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.felixbrucker.simklcalendar.data.database.entities.PersistentNotification
import kotlinx.coroutines.flow.Flow

@Dao
interface PersistentNotificationDao {
    @Query("SELECT * FROM persistent_notifications ORDER BY createdAt DESC")
    fun getPersistentNotificationsFlow(): Flow<List<PersistentNotification>>

    @Query("SELECT COUNT(*) FROM persistent_notifications WHERE isUnread = 1")
    fun getUnreadCountFlow(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: PersistentNotification): Long

    @Query("UPDATE persistent_notifications SET isUnread = 0 WHERE id = :id")
    suspend fun markAsRead(id: Long)

    @Query("DELETE FROM persistent_notifications WHERE id = :id")
    suspend fun deleteById(id: Long)
}
