package com.example.core

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build

enum class ExportResolution(
    val id: String,
    val label: String,
    val shortLabel: String,
    val width: Int,
    val height: Int,
    val defaultBitrateMbps: Float,
    val minBitrateMbps: Float,
    val maxBitrateMbps: Float,
) {
    SD_480P("480p", "480p SD", "480P", 854, 480, 3.5f, 1.5f, 8f),
    HD_720P("720p", "720p HD", "720P", 1280, 720, 7.5f, 3f, 16f),
    FHD_1080P("1080p", "1080p Full HD", "1080P", 1920, 1080, 14f, 5f, 32f),
    QHD_2K("2k", "1440p 2K", "2K", 2560, 1440, 24f, 10f, 50f),
    UHD_4K("4k", "2160p 4K", "4K", 3840, 2160, 42f, 18f, 80f);

    companion object {
        fun fromId(id: String): ExportResolution =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FHD_1080P
    }
}

data class CodecCapabilityProfile(
    val mimeType: String,
    val displayName: String,
    val encoderName: String,
    val isHardwareAccelerated: Boolean,
    val supportedResolutions: List<ExportResolution>,
    val supportedFrameRatesByResolution: Map<ExportResolution, List<Int>>,
) {
    val maxSupportedFrameRates: List<Int>
        get() = supportedFrameRatesByResolution.values.flatten().distinct().sorted()

    fun frameRatesFor(resolution: ExportResolution): List<Int> =
        supportedFrameRatesByResolution[resolution].orEmpty()
}

data class DeviceExportCapabilities(
    val supportedResolutions: List<ExportResolution>,
    val supportedFrameRates: List<Int>,
    val primaryEncoderName: String,
    val avcProfile: CodecCapabilityProfile? = null,
    val hevcProfile: CodecCapabilityProfile? = null,
    val supportsAacAudio: Boolean = true,
    val hardwareAccelerationAvailable: Boolean = false,
) {
    val supportsH264: Boolean
        get() = avcProfile != null && avcProfile.supportedResolutions.isNotEmpty()

    val supportsHevc: Boolean
        get() = hevcProfile != null && hevcProfile.supportedResolutions.isNotEmpty()

    fun profileForMime(mimeType: String): CodecCapabilityProfile? = when {
        mimeType.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, ignoreCase = true) -> hevcProfile
        else -> avcProfile
    }

    fun supportedResolutionsFor(mimeType: String): List<ExportResolution> =
        profileForMime(mimeType)?.supportedResolutions ?: supportedResolutions

    fun supportedFrameRatesFor(mimeType: String, resolution: ExportResolution): List<Int> {
        val rates = profileForMime(mimeType)?.frameRatesFor(resolution)
        return if (!rates.isNullOrEmpty()) rates else supportedFrameRates
    }
}

object DeviceCapabilities {

    val CANDIDATE_FRAME_RATES: List<Int> = listOf(24, 25, 30, 50, 60)

    @Volatile
    private var cachedCapabilities: DeviceExportCapabilities? = null

    fun clearCache() {
        cachedCapabilities = null
    }

    fun queryExportCapabilities(forceRefresh: Boolean = false): DeviceExportCapabilities {
        if (!forceRefresh) {
            cachedCapabilities?.let { return it }
        }
        var avcProfile: CodecCapabilityProfile? = null
        var hevcProfile: CodecCapabilityProfile? = null
        var supportsAac = false

        runCatching {
            val codecList = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            val allInfos = codecList.codecInfos

            avcProfile = probeVideoCodec(
                codecInfos = allInfos,
                mimeType = MediaFormat.MIMETYPE_VIDEO_AVC,
                displayName = "H.264 / AVC",
            )
            hevcProfile = probeVideoCodec(
                codecInfos = allInfos,
                mimeType = MediaFormat.MIMETYPE_VIDEO_HEVC,
                displayName = "H.265 / HEVC",
            )
            supportsAac = allInfos.any { info ->
                info.isEncoder && info.supportedTypes.any {
                    it.equals(MediaFormat.MIMETYPE_AUDIO_AAC, ignoreCase = true)
                }
            }
        }

        val primaryProfile = avcProfile ?: hevcProfile
        val unionResolutions = ExportResolution.entries.filter { res ->
            (avcProfile?.supportedResolutions?.contains(res) == true) ||
                (hevcProfile?.supportedResolutions?.contains(res) == true)
        }.ifEmpty {
            // Conservative fallback only when MediaCodecList is unavailable (e.g. JVM Robolectric unit tests)
            listOf(ExportResolution.SD_480P, ExportResolution.HD_720P, ExportResolution.FHD_1080P)
        }

        val unionFps = CANDIDATE_FRAME_RATES.filter { fps ->
            (avcProfile?.maxSupportedFrameRates?.contains(fps) == true) ||
                (hevcProfile?.maxSupportedFrameRates?.contains(fps) == true)
        }.ifEmpty {
            listOf(24, 25, 30)
        }

        val hwAvailable = (avcProfile?.isHardwareAccelerated == true) ||
            (hevcProfile?.isHardwareAccelerated == true)

        return DeviceExportCapabilities(
            supportedResolutions = unionResolutions,
            supportedFrameRates = unionFps,
            primaryEncoderName = primaryProfile?.encoderName ?: "Platform AVC Encoder",
            avcProfile = avcProfile,
            hevcProfile = hevcProfile,
            supportsAacAudio = supportsAac || primaryProfile == null,
            hardwareAccelerationAvailable = hwAvailable,
        ).also { cachedCapabilities = it }
    }

    private fun probeVideoCodec(
        codecInfos: Array<MediaCodecInfo>,
        mimeType: String,
        displayName: String,
    ): CodecCapabilityProfile? {
        val encoders = codecInfos.filter { info ->
            info.isEncoder && info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) }
        }
        if (encoders.isEmpty()) return null

        // Prefer hardware-accelerated encoders first
        val sortedEncoders = encoders.sortedByDescending { isHardwareEncoder(it) }
        val primary = sortedEncoders.first()
        val hasHardware = sortedEncoders.any { isHardwareEncoder(it) }

        val resolutionToRates = linkedMapOf<ExportResolution, MutableSet<Int>>()

        for (encoder in sortedEncoders) {
            val caps = runCatching { encoder.getCapabilitiesForType(mimeType) }.getOrNull() ?: continue
            val videoCaps = caps.videoCapabilities ?: continue

            for (res in ExportResolution.entries) {
                val alignedW = alignEven(res.width)
                val alignedH = alignEven(res.height)
                val supportsLandscape = videoCaps.isSizeSupported(alignedW, alignedH)
                val supportsPortrait = videoCaps.isSizeSupported(alignedH, alignedW)
                if (!supportsLandscape && !supportsPortrait) continue

                val rates = resolutionToRates.getOrPut(res) { linkedSetOf() }
                for (fps in CANDIDATE_FRAME_RATES) {
                    val fpsDouble = fps.toDouble()
                    val ok = (supportsLandscape && videoCaps.areSizeAndRateSupported(alignedW, alignedH, fpsDouble)) ||
                        (supportsPortrait && videoCaps.areSizeAndRateSupported(alignedH, alignedW, fpsDouble))
                    if (ok) {
                        rates.add(fps)
                    }
                }
                if (rates.isEmpty()) {
                    // Size is supported; check 30/24 conservatively via supportedFrameRates range
                    val maxRate = runCatching {
                        if (supportsLandscape) videoCaps.getSupportedFrameRatesFor(alignedW, alignedH).upper
                        else videoCaps.getSupportedFrameRatesFor(alignedH, alignedW).upper
                    }.getOrNull() ?: 30.0
                    CANDIDATE_FRAME_RATES.filter { it <= maxRate }.forEach { rates.add(it) }
                }
            }
        }

        val supportedRes = ExportResolution.entries.filter {
            !resolutionToRates[it].isNullOrEmpty()
        }
        if (supportedRes.isEmpty()) return null

        val orderedMap = supportedRes.associateWith { res ->
            resolutionToRates[res].orEmpty().sorted()
        }

        return CodecCapabilityProfile(
            mimeType = mimeType,
            displayName = displayName,
            encoderName = primary.name,
            isHardwareAccelerated = hasHardware,
            supportedResolutions = supportedRes,
            supportedFrameRatesByResolution = orderedMap,
        )
    }

    private fun isHardwareEncoder(info: MediaCodecInfo): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return info.isHardwareAccelerated
        }
        val lower = info.name.lowercase()
        val isSoftware = lower.startsWith("omx.google.") ||
            lower.startsWith("c2.android.") ||
            lower.contains("sw")
        return !isSoftware
    }

    private fun alignEven(value: Int): Int = (value / 2) * 2
}
