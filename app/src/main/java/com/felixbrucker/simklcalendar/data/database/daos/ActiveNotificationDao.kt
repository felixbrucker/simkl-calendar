package com.felixbrucker.simklcalendar.data.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.felixbrucker.simklcalendar.data.database.entities.ActiveNotification

@Dao
interface ActiveNotificationDao {
    @Query("SELECT primaryKey FROM active_notifications")
    suspend fun getAllActiveKeys(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActiveNotification(notification: ActiveNotification)

    @Query("DELETE FROM active_notifications WHERE primaryKey = :primaryKey")
    suspend fun deleteActiveNotification(primaryKey: String)
}
