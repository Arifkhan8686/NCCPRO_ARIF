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
    // Reel Cutout Effect metadata for OVL layers
    val cutoutStyleId: String = "none",
    val cutoutAccentArgb: Long = 0xFF00E5FFL,
    val cutoutMotionId: String = "none",
    // Cartoon Video Maker layer payload & transform metadata
    val cartoonPayload: String = "",
    val zOrder: Int = 0,
    val flipHorizontal: Boolean = false,
    val isLocked: Boolean = false,
    // 3D Animation System layer payload
    val threeDPayload: String = "",
    // Essential Editing Tools: Overlay Opacity & Blend Mode, Mask, Diamond Keyframes, Remove BG
    val opacity: Float = 1f,
    val blendMode: String = "normal",
    val maskData: String = "",
    val keyframesData: String = "",
    val removeBgData: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
) {
    val endMs: Long
        get() = startMs + durationMs.coerceAtLeast(300L)

    val isReelCutout: Boolean
        get() = trackType == "overlay" && cutoutStyleId != "none" && cutoutStyleId.isNotBlank()

    val isCartoonLayer: Boolean
        get() = cartoonPayload.isNotBlank()

    val isThreeDLayer: Boolean
        get() = threeDPayload.isNotBlank()

    val hasMask: Boolean
        get() = parsedMask().isActive

    val hasKeyframes: Boolean
        get() = parsedKeyframes().size > 0

    val hasRemoveBg: Boolean
        get() = parsedRemoveBg().enabled

    fun parsedBlendMode(): com.example.data.model.OverlayBlendMode =
        com.example.data.model.OverlayBlendMode.fromId(blendMode)

    fun parsedMask(): com.example.data.model.LayerMaskSpec =
        com.example.data.model.LayerMaskSpec.fromJsonString(maskData)

    fun parsedKeyframes(): com.example.data.model.LayerKeyframeTrack =
        com.example.data.model.LayerKeyframeTrack.fromJsonString(keyframesData)

    fun parsedRemoveBg(): com.example.data.model.RemoveBgConfig =
        com.example.data.model.RemoveBgConfig.fromJsonString(removeBgData)

    fun effectiveOverlayDisplayUri(): String {
        val rm = parsedRemoveBg()
        return if (rm.enabled && !rm.previewOriginal && rm.processedUri.isNotBlank()) {
            rm.processedUri
        } else {
            content
        }
    }

    fun parsedCartoonSpec(): com.example.cartoon.CartoonLayerSpec? {
        if (cartoonPayload.isBlank()) return null
        return com.example.cartoon.CartoonLayerSpec.fromJsonString(
            json = cartoonPayload,
            linkedTrackItemId = id,
            startMs = startMs,
            durationMs = durationMs,
            posX = posX,
            posY = posY,
            scale = scale,
            rotationDeg = rotationDegrees,
            flipHorizontalOverride = flipHorizontal,
            zOrderOverride = zOrder,
            lockedOverride = isLocked,
        )
    }

    fun parsedThreeDSpec(): com.example.threed.ThreeDLayerSpec? {
        if (threeDPayload.isBlank()) return null
        return com.example.threed.ThreeDLayerSpec.fromJsonString(
            json = threeDPayload,
            linkedTrackItemId = id,
            startMs = startMs,
            durationMs = durationMs,
            zOrderOverride = zOrder,
        )
    }

    fun parsedWaveform(): List<Float> {
        if (waveformPeaks.isBlank()) return emptyList()
        return waveformPeaks.split(',').mapNotNull { it.toFloatOrNull()?.coerceIn(0.05f, 1f) }
    }
}
