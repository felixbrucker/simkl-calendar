package com.felixbrucker.simklcalendar.data.repository

import com.felixbrucker.simklcalendar.data.database.daos.NotificationSettingDao
import com.felixbrucker.simklcalendar.data.database.entities.NotificationSetting
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationSettingRepository @Inject constructor(
    private val settingDao: NotificationSettingDao
) {
    val notificationSettings: Flow<List<NotificationSetting>> = settingDao.getAllSettings()

    fun getSettingForSimklIdFlow(simklId: Int): Flow<NotificationSetting?> =
        settingDao.getSettingForSimklIdFlow(simklId)

    suspend fun toggleNotificationSetting(simklId: Int, notifyEveryEpisode: Boolean, notifyAiredLastEpisode: Boolean) = withContext(Dispatchers.IO) {
        settingDao.saveSetting(
            NotificationSetting(
                simklId = simklId,
                notifyEveryEpisode = notifyEveryEpisode,
                notifyAiredLastEpisode = notifyAiredLastEpisode
            )
        )
    }
}
