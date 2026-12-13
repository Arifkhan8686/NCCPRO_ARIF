package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "media_clips",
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
data class MediaClipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val projectId: Long,
    val uri: String,
    val displayName: String,
    val mediaType: String, // "video" or "photo"
    val durationMs: Long, // Effective timeline duration (accounting for trim and speed)
    val width: Int = 0,
    val height: Int = 0,
    val rotationDegrees: Int = 0, // Source file metadata rotation
    val fileSizeBytes: Long = 0L,
    val hasAudio: Boolean = false,
    val orderIndex: Int = 0,
    val addedAtMs: Long = System.currentTimeMillis(),
    // Phase 3 Timeline properties
    val sourceDurationMs: Long = durationMs,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = durationMs,
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f,
    val transitionType: String = "none",
    val transitionDurationMs: Long = 400L,
    // Phase 4 Video Editing properties
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val exposure: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val sharpness: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val blurRadius: Float = 0f,
    val opacity: Float = 1f,
    val editRotationDegrees: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val speed: Float = 1f,
    val isReversed: Boolean = false,
    // Phase 5 Audio Editing properties (for video clips' original audio)
    val volume: Float = 1f,
    val isMuted: Boolean = false,
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val noiseReductionLevel: Float = 0f,
    // Phase 7 Effects, Filters & Color Grading properties
    val filterId: String = "none",
    val filterIntensity: Float = 1f,
    val effectId: String = "none",
    val effectIntensity: Float = 0.8f,
    // Segment / Curve Speed Control (serialized normalized control points; empty = uniform speed)
    val speedCurveData: String = "",
    // Essential Editing Tools: Interactive Mask, Diamond Keyframes, and Remove BG
    val maskData: String = "",
    val keyframesData: String = "",
    val removeBgData: String = "",
) {
    val effectiveSourceDurationMs: Long
        get() = if (sourceDurationMs > 0L) sourceDurationMs else durationMs.coerceAtLeast(500L)

    val effectiveTrimEndMs: Long
        get() = if (trimEndMs > trimStartMs) trimEndMs else (trimStartMs + durationMs).coerceAtLeast(500L)

    val trimmedSourceSpanMs: Long
        get() = (effectiveTrimEndMs - trimStartMs).coerceAtLeast(300L)

    val hasSpeedCurve: Boolean
        get() = speedCurveData.isNotBlank() && !parsedSpeedCurve().isUniform

    val hasMask: Boolean
        get() = parsedMask().isActive

    val hasKeyframes: Boolean
        get() = parsedKeyframes().size > 0

    val hasRemoveBg: Boolean
        get() = parsedRemoveBg().enabled

    fun parsedSpeedCurve(): com.example.data.model.SpeedCurve =
        com.example.data.model.SpeedCurve.parse(speedCurveData, fallbackUniformSpeed = speed)

    fun parsedMask(): com.example.data.model.LayerMaskSpec =
        com.example.data.model.LayerMaskSpec.fromJsonString(maskData)

    fun parsedKeyframes(): com.example.data.model.LayerKeyframeTrack =
        com.example.data.model.LayerKeyframeTrack.fromJsonString(keyframesData)

    fun parsedRemoveBg(): com.example.data.model.RemoveBgConfig =
        com.example.data.model.RemoveBgConfig.fromJsonString(removeBgData)
}
