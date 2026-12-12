package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TimelineTrackItemDao {

    @Query("SELECT * FROM timeline_track_items WHERE projectId = :projectId ORDER BY startMs ASC, id ASC")
    fun observeTrackItems(projectId: Long): Flow<List<TimelineTrackItemEntity>>

    @Query("SELECT * FROM timeline_track_items WHERE projectId = :projectId ORDER BY startMs ASC, id ASC")
    suspend fun getTrackItems(projectId: Long): List<TimelineTrackItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: TimelineTrackItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<TimelineTrackItemEntity>)

    @Update
    suspend fun updateItem(item: TimelineTrackItemEntity)

    @Query("DELETE FROM timeline_track_items WHERE id = :itemId")
    suspend fun deleteItemById(itemId: Long)

    @Query("DELETE FROM timeline_track_items WHERE projectId = :projectId")
    suspend fun deleteAllForProject(projectId: Long)
}
