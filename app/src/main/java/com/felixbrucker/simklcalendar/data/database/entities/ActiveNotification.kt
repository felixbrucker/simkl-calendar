package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "active_notifications",
    foreignKeys = [
        ForeignKey(
            entity = CalendarItem::class,
            parentColumns = ["primaryKey"],
            childColumns = ["primaryKey"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE,
        )
    ]
)
data class ActiveNotification(
    @PrimaryKey val primaryKey: String
)
