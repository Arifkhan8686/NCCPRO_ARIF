package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaClipDao {

    @Query("SELECT * FROM media_clips WHERE projectId = :projectId ORDER BY orderIndex ASC, id ASC")
    fun observeClipsForProject(projectId: Long): Flow<List<MediaClipEntity>>

    @Query("SELECT * FROM media_clips WHERE projectId = :projectId ORDER BY orderIndex ASC, id ASC")
    suspend fun getClipsForProject(projectId: Long): List<MediaClipEntity>

    @Query("SELECT * FROM media_clips WHERE id = :clipId LIMIT 1")
    suspend fun getClipById(clipId: Long): MediaClipEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClip(clip: MediaClipEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClips(clips: List<MediaClipEntity>)

    @Update
    suspend fun updateClip(clip: MediaClipEntity)

    @Update
    suspend fun updateClips(clips: List<MediaClipEntity>)

    @Query("DELETE FROM media_clips WHERE id = :clipId")
    suspend fun deleteClipById(clipId: Long)

    @Query("DELETE FROM media_clips WHERE projectId = :projectId")
    suspend fun deleteAllClipsForProject(projectId: Long)
}
