package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(tableName = "persistent_notifications")
data class PersistentNotification(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val subtitle: String? = null,
    val message: String,
    val createdAt: Instant,
    val isUnread: Boolean = true
)
