package com.example

import android.media.MediaFormat
import com.example.core.CodecCapabilityProfile
import com.example.core.DeviceExportCapabilities
import com.example.core.ExportResolution
import com.example.data.model.AspectRatioPreset
import com.example.media.export.ExportFormat
import com.example.media.export.ExportQualityPreset
import com.example.media.export.ExportSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportSystemTest {

    private fun buildCapabilities(
        avcRes: List<ExportResolution>,
        avcFps: List<Int>,
        hevcRes: List<ExportResolution> = emptyList(),
        hevcFps: List<Int> = emptyList(),
        hwAccel: Boolean = true,
    ): DeviceExportCapabilities {
        val avcProfile = CodecCapabilityProfile(
            mimeType = MediaFormat.MIMETYPE_VIDEO_AVC,
            displayName = "H.264 / AVC",
            encoderName = "c2.qti.avc.encoder",
            isHardwareAccelerated = hwAccel,
            supportedResolutions = avcRes,
            supportedFrameRatesByResolution = avcRes.associateWith { avcFps },
        )
        val hevcProfile = if (hevcRes.isNotEmpty()) {
            CodecCapabilityProfile(
                mimeType = MediaFormat.MIMETYPE_VIDEO_HEVC,
                displayName = "H.265 / HEVC",
                encoderName = "c2.qti.hevc.encoder",
                isHardwareAccelerated = hwAccel,
                supportedResolutions = hevcRes,
                supportedFrameRatesByResolution = hevcRes.associateWith { hevcFps },
            )
        } else {
            null
        }
        return DeviceExportCapabilities(
            supportedResolutions = (avcRes + hevcRes).distinct(),
            supportedFrameRates = (avcFps + hevcFps).distinct().sorted(),
            primaryEncoderName = avcProfile.encoderName,
            avcProfile = avcProfile,
            hevcProfile = hevcProfile,
            supportsAacAudio = true,
            hardwareAccelerationAvailable = hwAccel,
        )
    }

    @Test
    fun clampToDeviceCapabilities_rejectsUnsupported4kAndHevcAnd60Fps() {
        val midRangeDevice = buildCapabilities(
            avcRes = listOf(ExportResolution.SD_480P, ExportResolution.HD_720P, ExportResolution.FHD_1080P),
            avcFps = listOf(24, 25, 30),
            hevcRes = emptyList(),
            hwAccel = true,
        )
        val requested = ExportSettings(
            resolution = ExportResolution.UHD_4K,
            fps = 60,
            format = ExportFormat.MP4_HEVC_AAC,
            videoBitrateMbps = 65f,
            useHardwareEncoder = true,
        )

        val clamped = requested.clampToDeviceCapabilities(midRangeDevice)

        assertEquals(ExportFormat.MP4_H264_AAC, clamped.format)
        assertEquals(ExportResolution.FHD_1080P, clamped.resolution)
        assertEquals(30, clamped.fps)
        assertTrue(clamped.videoBitrateMbps <= ExportResolution.FHD_1080P.maxBitrateMbps)
        assertTrue(clamped.useHardwareEncoder)
    }

    @Test
    fun clampToDeviceCapabilities_preserves2kAnd4k60FpsHevcWhenSupported() {
        val flagshipDevice = buildCapabilities(
            avcRes = ExportResolution.entries,
            avcFps = listOf(24, 25, 30, 50, 60),
            hevcRes = ExportResolution.entries,
            hevcFps = listOf(24, 25, 30, 50, 60),
            hwAccel = true,
        )

        val requested2k = ExportSettings(
            resolution = ExportResolution.QHD_2K,
            fps = 60,
            format = ExportFormat.MP4_HEVC_AAC,
            videoBitrateMbps = 28f,
        ).clampToDeviceCapabilities(flagshipDevice)
        assertEquals(ExportResolution.QHD_2K, requested2k.resolution)
        assertEquals(60, requested2k.fps)
        assertEquals(ExportFormat.MP4_HEVC_AAC, requested2k.format)

        val requested4k = ExportSettings(
            resolution = ExportResolution.UHD_4K,
            fps = 60,
            format = ExportFormat.MP4_HEVC_AAC,
            videoBitrateMbps = 48f,
        ).clampToDeviceCapabilities(flagshipDevice)
        assertEquals(ExportResolution.UHD_4K, requested4k.resolution)
        assertEquals(60, requested4k.fps)
        assertEquals(ExportFormat.MP4_HEVC_AAC, requested4k.format)
    }

    @Test
    fun resolveOutputDimensions_areAlways16PixelAlignedAcrossAllRatiosAndResolutions() {
        for (res in ExportResolution.entries) {
            for (ratio in AspectRatioPreset.entries) {
                val dims = ExportSettings(resolution = res, aspectRatio = ratio).resolveOutputDimensions()
                assertEquals("Width must be 16-aligned for $res $ratio", 0, dims.width % 16)
                assertEquals("Height must be 16-aligned for $res $ratio", 0, dims.height % 16)
                assertTrue(dims.width >= 256 && dims.height >= 256)
            }
        }
    }

    @Test
    fun estimateFileSizeBytes_scalesAccuratelyWithResolutionFpsBitrateAndLongDurations() {
        val noOutro = com.example.media.export.OutroConfig.defaultConfig().copy(enabled = false)
        val hd30NoOutro = ExportSettings(
            resolution = ExportResolution.HD_720P,
            fps = 30,
            videoBitrateMbps = 8f,
            audioBitrateKbps = 192,
            outroConfig = noOutro,
        )
        val hd30WithOutro = hd30NoOutro.copy(
            outroConfig = com.example.media.export.OutroConfig.defaultConfig(),
        )
        val uhd60 = ExportSettings(
            resolution = ExportResolution.UHD_4K,
            fps = 60,
            videoBitrateMbps = 50f,
            audioBitrateKbps = 320,
            outroConfig = noOutro,
        )

        val tenSecHd = hd30NoOutro.estimateFileSizeBytes(10_000L)
        // ~ (8.192 Mbps / 8) * 10s * 1.03 ≈ 10.55 MB
        assertTrue(tenSecHd in 9_500_000L..11_500_000L)

        // With default 3s NCC PRO outro enabled, total duration is 13s (~13.71 MB)
        val thirteenSecHd = hd30WithOutro.estimateFileSizeBytes(10_000L)
        assertEquals(13_000L, hd30WithOutro.totalExportDurationMs(10_000L))
        assertTrue(thirteenSecHd in 12_800_000L..14_800_000L)
        assertTrue(thirteenSecHd > tenSecHd)

        // Large 30-minute 4K 60fps export (~11.6 GB) must not overflow Int
        val thirtyMin4k = uhd60.estimateFileSizeBytes(30L * 60L * 1_000L)
        assertTrue(thirtyMin4k > 10_000_000_000L)
        assertTrue(thirtyMin4k > tenSecHd)
    }

    @Test
    fun hevcRecommendedBitrateIsMoreEfficientThanH264() {
        val h264Rate = ExportSettings.recommendedVideoBitrateMbps(
            resolution = ExportResolution.FHD_1080P,
            fps = 60,
            quality = ExportQualityPreset.HIGH,
            format = ExportFormat.MP4_H264_AAC,
        )
        val hevcRate = ExportSettings.recommendedVideoBitrateMbps(
            resolution = ExportResolution.FHD_1080P,
            fps = 60,
            quality = ExportQualityPreset.HIGH,
            format = ExportFormat.MP4_HEVC_AAC,
        )
        assertTrue(hevcRate < h264Rate)
        assertFalse(hevcRate < ExportResolution.FHD_1080P.minBitrateMbps)
    }
}
