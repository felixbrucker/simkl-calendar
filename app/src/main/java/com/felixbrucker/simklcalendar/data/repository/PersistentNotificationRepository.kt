package com.felixbrucker.simklcalendar.data.repository

import com.felixbrucker.simklcalendar.data.database.daos.PersistentNotificationDao
import com.felixbrucker.simklcalendar.data.database.entities.PersistentNotification
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PersistentNotificationRepository @Inject constructor(
    private val persistentNotificationDao: PersistentNotificationDao
) {
    val notificationsFlow: Flow<List<PersistentNotification>> =
        persistentNotificationDao.getPersistentNotificationsFlow()

    val unreadCountFlow: Flow<Int> =
        persistentNotificationDao.getUnreadCountFlow()

    suspend fun markAsRead(id: Long) {
        withContext(Dispatchers.IO) {
            persistentNotificationDao.markAsRead(id)
        }
    }

    suspend fun deleteNotification(id: Long) {
        withContext(Dispatchers.IO) {
            persistentNotificationDao.deleteById(id)
        }
    }

    suspend fun addNotification(
        title: String,
        subtitle: String? = null,
        message: String,
        createdAt: Instant = Instant.now(),
        isUnread: Boolean = true
    ): Long {
        return withContext(Dispatchers.IO) {
            persistentNotificationDao.insert(
                PersistentNotification(
                    title = title,
                    subtitle = subtitle,
                    message = message,
                    createdAt = createdAt,
                    isUnread = isUnread
                )
            )
        }
    }
}
