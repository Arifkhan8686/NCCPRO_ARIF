package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "export_records")
data class ExportRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val projectId: Long,
    val projectTitle: String,
    val outputFileName: String,
    val outputUri: String,
    val resolution: String,
    val fps: Int,
    val bitrateMbps: Float,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val exportedAtMs: Long = System.currentTimeMillis(),
    // Phase 9 Professional Export metadata
    val codecLabel: String = "MP4 · H.264",
    val audioBitrateKbps: Int = 192,
    val qualityPreset: String = "High",
    val status: String = "completed", // "completed" or "failed"
    val errorMessage: String = "",
    val savedToGalleryUri: String = "",
    val aspectRatio: String = "9:16",
) {
    val isFailed: Boolean
        get() = status.equals("failed", ignoreCase = true)

    val isSavedToGallery: Boolean
        get() = savedToGalleryUri.isNotBlank()
}
