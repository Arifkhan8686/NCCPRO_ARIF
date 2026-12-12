package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val projectType: String, // video, photo, slideshow
    val aspectRatio: String, // 9:16, 16:9, 1:1, 4:5, 3:4, custom
    val targetFps: Int = 30,
    val targetResolution: String = "1080p",
    val durationMs: Long = 0L,
    val clipCount: Int = 0,
    val workflowPreset: String = "Standard Edit",
    val thumbnailResName: String? = null,
    val thumbnailUri: String? = null,
    val isDraft: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)
