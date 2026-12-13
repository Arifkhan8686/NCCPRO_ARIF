package com.example.media.export

import android.app.ActivityManager
import android.content.Context
import android.media.MediaFormat
import android.os.StatFs
import com.example.core.DeviceExportCapabilities
import com.example.core.ExportResolution
import com.example.data.model.AspectRatioPreset
import java.io.File
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class ExportFormat(
    val id: String,
    val label: String,
    val codecBadge: String,
    val videoMimeType: String,
    val audioMimeType: String,
    val containerExtension: String,
    val bitrateEfficiencyFactor: Float,
) {
    MP4_H264_AAC(
        id = "mp4_h264",
        label = "MP4 · H.264 (AVC) + AAC",
        codecBadge = "MP4 · H.264",
        videoMimeType = MediaFormat.MIMETYPE_VIDEO_AVC,
        audioMimeType = MediaFormat.MIMETYPE_AUDIO_AAC,
        containerExtension = "mp4",
        bitrateEfficiencyFactor = 1.0f,
    ),
    MP4_HEVC_AAC(
        id = "mp4_hevc",
        label = "MP4 · H.265 (HEVC) + AAC",
        codecBadge = "MP4 · HEVC",
        videoMimeType = MediaFormat.MIMETYPE_VIDEO_HEVC,
        audioMimeType = MediaFormat.MIMETYPE_AUDIO_AAC,
        containerExtension = "mp4",
        bitrateEfficiencyFactor = 0.72f,
    );

    companion object {
        fun fromId(id: String): ExportFormat =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MP4_H264_AAC

        fun fromCodecBadge(badge: String): ExportFormat =
            if (badge.contains("HEVC", ignoreCase = true) || badge.contains("265")) MP4_HEVC_AAC else MP4_H264_AAC
    }
}

enum class ExportQualityPreset(
    val id: String,
    val label: String,
    val description: String,
    val bitrateMultiplier: Float,
    val defaultAudioKbps: Int,
) {
    COMPACT("compact", "Compact", "Fast share & smaller size", 0.65f, 128),
    BALANCED("balanced", "Standard", "Social media ready", 0.90f, 160),
    HIGH("high", "High", "Sharp studio clarity", 1.15f, 192),
    MASTER("master", "Ultra Master", "Archival high bitrate", 1.55f, 320),
    CUSTOM("custom", "Custom", "Manual bitrate tuning", 1.0f, 192);

    companion object {
        fun fromId(id: String): ExportQualityPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.label.equals(id, ignoreCase = true) } ?: HIGH
    }
}

data class ExportDimensions(
    val width: Int,
    val height: Int,
) {
    val label: String get() = "${width}×${height}"
}

data class StoragePreflightResult(
    val availableStorageBytes: Long,
    val requiredStorageBytes: Long,
    val availableMemoryBytes: Long,
    val isLowMemory: Boolean,
    val hasEnoughStorage: Boolean,
    val warningMessage: String? = null,
)

data class ExportSettings(
    val resolution: ExportResolution = ExportResolution.FHD_1080P,
    val fps: Int = 30,
    val videoBitrateMbps: Float = 14f,
    val audioBitrateKbps: Int = 192,
    val qualityPreset: ExportQualityPreset = ExportQualityPreset.HIGH,
    val format: ExportFormat = ExportFormat.MP4_H264_AAC,
    val useHardwareEncoder: Boolean = true,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.RATIO_9_16,
    val autoSaveToGallery: Boolean = true,
    val outroConfig: OutroConfig = OutroConfig.defaultConfig(),
) {
    val videoBitrateBps: Int
        get() = (videoBitrateMbps * 1_000_000f).roundToInt().coerceIn(800_000, 100_000_000)

    val audioBitrateBps: Int
        get() = (audioBitrateKbps * 1_000).coerceIn(64_000, 320_000)

    fun totalExportDurationMs(timelineDurationMs: Long): Long {
        val base = timelineDurationMs.coerceAtLeast(0L)
        if (base <= 0L) return 0L
        return base + outroConfig.enforced().durationMs
    }

    /**
     * Resolves exact MediaCodec-safe even dimensions (divisible by 2) honoring both
     * the chosen target resolution tier (480p, 720p, 1080p, 2K, 4K) and aspect ratio.
     * Prevents non-standard 16px inflation (e.g. 1080 -> 1088) that triggers encoder/frame errors.
     */
    fun resolveOutputDimensions(): ExportDimensions {
        val longEdge = resolution.width
        val shortEdge = resolution.height
        val rawPair = when (aspectRatio) {
            AspectRatioPreset.RATIO_16_9, AspectRatioPreset.CUSTOM -> longEdge to shortEdge
            AspectRatioPreset.RATIO_9_16 -> shortEdge to longEdge
            AspectRatioPreset.RATIO_1_1 -> shortEdge to shortEdge
            AspectRatioPreset.RATIO_4_5 -> shortEdge to ((shortEdge * 5f) / 4f).roundToInt()
            AspectRatioPreset.RATIO_3_4 -> shortEdge to ((shortEdge * 4f) / 3f).roundToInt()
        }
        return ExportDimensions(
            width = alignEven(rawPair.first).coerceAtLeast(256),
            height = alignEven(rawPair.second).coerceAtLeast(256),
        )
    }

    /**
     * Accurately estimates the final MP4 size (video stream + AAC audio stream + ~3% MP4 mux overhead),
     * automatically including the NCC PRO outro duration when enabled.
     */
    fun estimateFileSizeBytes(timelineDurationMs: Long, hasAudio: Boolean = true): Long {
        val totalMs = totalExportDurationMs(timelineDurationMs)
        if (totalMs <= 0L) return 0L
        val seconds = totalMs / 1000.0
        val totalBps = videoBitrateBps.toDouble() + if (hasAudio) audioBitrateBps.toDouble() else 0.0
        val rawBytes = (totalBps / 8.0) * seconds
        return (rawBytes * 1.03).toLong().coerceAtLeast(32_768L)
    }

    /**
     * Reconciles the current settings against actual hardware/device [DeviceExportCapabilities]
     * so unsupported resolutions, frame rates, or codecs are never dispatched.
     */
    fun clampToDeviceCapabilities(capabilities: DeviceExportCapabilities): ExportSettings {
        val resolvedFormat = when {
            format == ExportFormat.MP4_HEVC_AAC && !capabilities.supportsHevc -> ExportFormat.MP4_H264_AAC
            format == ExportFormat.MP4_H264_AAC && !capabilities.supportsH264 && capabilities.supportsHevc -> ExportFormat.MP4_HEVC_AAC
            else -> format
        }
        val supportedRes = capabilities.supportedResolutionsFor(resolvedFormat.videoMimeType)
        val resolvedRes = if (resolution in supportedRes) {
            resolution
        } else {
            supportedRes.lastOrNull { it.width <= resolution.width }
                ?: supportedRes.firstOrNull()
                ?: ExportResolution.HD_720P
        }
        val supportedFps = capabilities.supportedFrameRatesFor(resolvedFormat.videoMimeType, resolvedRes)
        val resolvedFps = if (fps in supportedFps) {
            fps
        } else {
            supportedFps.lastOrNull { it <= fps } ?: supportedFps.firstOrNull() ?: 30
        }
        val clampedBitrate = videoBitrateMbps.coerceIn(resolvedRes.minBitrateMbps, resolvedRes.maxBitrateMbps)
        return copy(
            format = resolvedFormat,
            resolution = resolvedRes,
            fps = resolvedFps,
            videoBitrateMbps = clampedBitrate,
            useHardwareEncoder = useHardwareEncoder && capabilities.hardwareAccelerationAvailable,
        )
    }

    companion object {
        val AUDIO_BITRATE_OPTIONS_KBPS: List<Int> = listOf(96, 128, 192, 256, 320)

        fun recommendedVideoBitrateMbps(
            resolution: ExportResolution,
            fps: Int,
            quality: ExportQualityPreset,
            format: ExportFormat,
        ): Float {
            val fpsFactor = sqrt((fps.coerceIn(24, 60) / 30.0)).toFloat()
            val raw = resolution.defaultBitrateMbps * fpsFactor * quality.bitrateMultiplier * format.bitrateEfficiencyFactor
            val roundedHalf = (raw * 2f).roundToInt() / 2f
            return roundedHalf.coerceIn(resolution.minBitrateMbps, resolution.maxBitrateMbps)
        }

        fun createDefault(
            aspectRatio: AspectRatioPreset,
            preferredResolution: ExportResolution,
            preferredFps: Int,
            hardwareEnabled: Boolean,
            capabilities: DeviceExportCapabilities,
            outroConfig: OutroConfig = OutroConfig.defaultConfig(),
        ): ExportSettings {
            val base = ExportSettings(
                resolution = preferredResolution,
                fps = preferredFps,
                qualityPreset = ExportQualityPreset.HIGH,
                format = ExportFormat.MP4_H264_AAC,
                useHardwareEncoder = hardwareEnabled,
                aspectRatio = aspectRatio,
                outroConfig = outroConfig.enforced(),
            ).clampToDeviceCapabilities(capabilities)

            return base.copy(
                videoBitrateMbps = recommendedVideoBitrateMbps(
                    resolution = base.resolution,
                    fps = base.fps,
                    quality = base.qualityPreset,
                    format = base.format,
                ),
                audioBitrateKbps = base.qualityPreset.defaultAudioKbps,
            )
        }

        fun probeDeviceResources(context: Context): Triple<Long, Long, Boolean> {
            val targetDir = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }
            val availableStorage = runCatching {
                val stat = StatFs(targetDir.absolutePath)
                stat.availableBytes
            }.getOrDefault(Long.MAX_VALUE)

            val memInfo = ActivityManager.MemoryInfo()
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.getMemoryInfo(memInfo)
            val availableMem = if (am != null) memInfo.availMem else 512L * 1024L * 1024L
            val isLowMem = memInfo.lowMemory || availableMem < 120L * 1024L * 1024L
            return Triple(availableStorage, availableMem, isLowMem)
        }

        fun evaluatePreflight(
            availableStorageBytes: Long,
            availableMemoryBytes: Long,
            isLowMemory: Boolean,
            estimatedOutputBytes: Long,
        ): StoragePreflightResult {
            // Reserve 2.5x output size (temp audio stem + active output + Gallery copy) with 48MB floor
            val requiredStorage = maxOf((estimatedOutputBytes * 2.5).toLong(), 48L * 1024L * 1024L)
            val hasEnoughStorage = availableStorageBytes >= requiredStorage
            val warning = when {
                !hasEnoughStorage -> "Insufficient free storage. Free up space or lower bitrate/resolution."
                isLowMemory -> "Device memory is currently low. Consider 720p/1080p for best stability."
                else -> null
            }
            return StoragePreflightResult(
                availableStorageBytes = availableStorageBytes,
                requiredStorageBytes = requiredStorage,
                availableMemoryBytes = availableMemoryBytes,
                isLowMemory = isLowMemory,
                hasEnoughStorage = hasEnoughStorage,
                warningMessage = warning,
            )
        }

        fun checkStorageAndMemory(
            context: Context,
            estimatedOutputBytes: Long,
        ): StoragePreflightResult {
            val (availableStorage, availableMem, isLowMem) = probeDeviceResources(context)
            return evaluatePreflight(
                availableStorageBytes = availableStorage,
                availableMemoryBytes = availableMem,
                isLowMemory = isLowMem,
                estimatedOutputBytes = estimatedOutputBytes,
            )
        }

        fun alignEven(value: Int): Int {
            val safe = value.coerceAtLeast(2)
            return if (safe % 2 == 0) safe else safe - 1
        }
    }
}
