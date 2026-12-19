package com.felixbrucker.simklcalendar.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.felixbrucker.simklcalendar.data.model.MediaStatus

@Entity(
    tableName = "local_item_state",
    foreignKeys = [
        ForeignKey(
            entity = CalendarItem::class,
            parentColumns = ["primaryKey"],
            childColumns = ["primaryKey"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index(value = ["mediaStatus"])
    ]
)
data class LocalItemState(
    @PrimaryKey val primaryKey: String, // Reference to CalendarItem.primaryKey
    @ColumnInfo(defaultValue = "NOT_AIRED_YET") val mediaStatus: MediaStatus = MediaStatus.NOT_AIRED_YET,
    val downloadTaskId: String? = null,
    val filePath: String? = null,
    val downloadTaskSize: Long? = null,
)
