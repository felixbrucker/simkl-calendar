package com.felixbrucker.simklcalendar.data.database.daos

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.felixbrucker.simklcalendar.data.database.entities.CustomSearchLink
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomSearchLinkDao {
    @Query("SELECT * FROM custom_search_links ORDER BY position ASC, id ASC")
    fun getAllSearchLinks(): Flow<List<CustomSearchLink>>

    @Query("SELECT * FROM custom_search_links ORDER BY position ASC, id ASC")
    suspend fun getAllSearchLinksList(): List<CustomSearchLink>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchLink(link: CustomSearchLink): Long

    @Update
    suspend fun updateSearchLink(link: CustomSearchLink)

    @Update
    suspend fun updateSearchLinks(links: List<CustomSearchLink>)

    @Delete
    suspend fun deleteSearchLink(link: CustomSearchLink)

    @Query("DELETE FROM custom_search_links")
    suspend fun clearAll()
}
