package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "timeline_track_items",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["projectId"])],
)
data class TimelineTrackItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val projectId: Long,
    val trackType: String, // "overlay", "text", "sticker", "audio"
    val label: String,
    val content: String, // Text string, sticker token, or media/audio URI
    val startMs: Long,
    val durationMs: Long,
    val posX: Float = 0.5f,
    val posY: Float = 0.5f,
    val scale: Float = 1f,
    val volume: Float = 1f,
    val isMuted: Boolean = false,
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val noiseReductionLevel: Float = 0f,
    val waveformPeaks: String = "", // Comma-separated normalized amplitudes 0f..1f
    val originalContent: String = "", // Original unprocessed audio URI for lossless NR reset
    val audioCategory: String = "music", // "music", "voice", "sfx", "extracted"
    // Phase 6 Text, Sticker & Caption styling properties
    val fontId: String = "space_grotesk",
    val fontSizeSp: Float = 20f,
    val textColorArgb: Long = 0xFFFFFFFFL,
    val strokeColorArgb: Long = 0xFF000000L,
    val strokeWidth: Float = 0f,
    val shadowEnabled: Boolean = true,
    val bgColorArgb: Long = 0xFF070C18L,
    val bgAlpha: Float = 0.72f,
    val animationType: String = "fade_in",
    val rotationDegrees: Float = 0f,
    val isSubtitle: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
) {
    val endMs: Long
        get() = startMs + durationMs.coerceAtLeast(300L)

    fun parsedWaveform(): List<Float> {
        if (waveformPeaks.isBlank()) return emptyList()
        return waveformPeaks.split(',').mapNotNull { it.toFloatOrNull()?.coerceIn(0.05f, 1f) }
    }
}
