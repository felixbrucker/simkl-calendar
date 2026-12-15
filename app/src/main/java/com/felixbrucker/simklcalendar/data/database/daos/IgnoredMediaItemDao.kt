package com.felixbrucker.simklcalendar.data.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.felixbrucker.simklcalendar.data.database.entities.IgnoredMediaItem
import kotlinx.coroutines.flow.Flow

@Dao
interface IgnoredMediaItemDao {
    @Query("SELECT simklId FROM ignored_media_items")
    fun getIgnoredSimklIdsFlow(): Flow<List<Int>>

    @Query("SELECT * FROM ignored_media_items")
    suspend fun getAllIgnoredMediaItems(): List<IgnoredMediaItem>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoredItem(item: IgnoredMediaItem)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoredItems(items: List<IgnoredMediaItem>)

    @Query("DELETE FROM ignored_media_items WHERE simklId = :simklId")
    suspend fun deleteIgnoredItem(simklId: Int)
}
