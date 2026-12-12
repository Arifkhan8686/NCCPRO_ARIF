package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExportRecordDao {

    @Query("SELECT * FROM export_records ORDER BY exportedAtMs DESC")
    fun observeAllExports(): Flow<List<ExportRecordEntity>>

    @Query("SELECT * FROM export_records WHERE id = :exportId LIMIT 1")
    suspend fun getExportById(exportId: Long): ExportRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExport(record: ExportRecordEntity): Long

    @Update
    suspend fun updateExport(record: ExportRecordEntity)

    @Query("UPDATE export_records SET savedToGalleryUri = :galleryUri WHERE id = :exportId")
    suspend fun updateGalleryUri(exportId: Long, galleryUri: String)

    @Query("DELETE FROM export_records WHERE id = :exportId")
    suspend fun deleteExportById(exportId: Long)
}
