package com.example.threed

import com.example.core.ExportResolution
import com.example.data.model.AspectRatioPreset
import com.example.media.export.ExportDimensions
import com.example.media.export.ExportFormat
import com.example.media.export.ExportQualityPreset
import com.example.media.export.ExportSettings
import com.example.media.export.OutroConfig
import org.json.JSONObject

// -----------------------------------------------------------------------------
// PHASE 15: Unified 3D Cartoon Animation Studio Domain Aliases
// -----------------------------------------------------------------------------

typealias Cartoon3DLayerSpec = ThreeDLayerSpec
typealias Cartoon3DSceneConfig = ThreeDSceneConfig
typealias Cartoon3DTransform = ThreeDTransform
typealias Cartoon3DKeyframe = ThreeDKeyframe
typealias Cartoon3DCameraKeyframe = ThreeDCameraKeyframe
typealias Cartoon3DLightingConfig = ThreeDLightingConfig
typealias Cartoon3DCharacterConfig = ThreeDCharacterConfig
typealias Cartoon3DEnvironmentPreset = ThreeDEnvironmentPreset
typealias Cartoon3DObjectType = ThreeDObjectType
typealias Cartoon3DActionPreset = ThreeDActionPreset
typealias Cartoon3DCameraMode = ThreeDCameraMode
typealias Cartoon3DLightingPreset = ThreeDLightingPreset

// -----------------------------------------------------------------------------
// PHASE 12: 3D MATERIALS & SHADER EFFECTS MODELS
// -----------------------------------------------------------------------------

/**
 * Phase 12 material surface modes applied across 3D characters, props, and objects.
 */
enum class Cartoon3DMaterialType(
    val id: String,
    val label: String,
    val subtitle: String,
    val metallicFactor: Float,
    val glossFactor: Float,
    val roughnessFactor: Float,
    val defaultAlpha: Float,
) {
    MATTE(
        id = "matte",
        label = "Matte",
        subtitle = "Soft diffused finish",
        metallicFactor = 0.04f,
        glossFactor = 0.12f,
        roughnessFactor = 0.90f,
        defaultAlpha = 1.0f,
    ),
    GLOSSY(
        id = "glossy",
        label = "Glossy",
        subtitle = "High specular shine",
        metallicFactor = 0.18f,
        glossFactor = 0.92f,
        roughnessFactor = 0.16f,
        defaultAlpha = 1.0f,
    ),
    METALLIC(
        id = "metallic",
        label = "Metallic",
        subtitle = "Reflective brushed metal",
        metallicFactor = 0.88f,
        glossFactor = 0.85f,
        roughnessFactor = 0.22f,
        defaultAlpha = 1.0f,
    ),
    TRANSPARENT(
        id = "transparent",
        label = "Transparent",
        subtitle = "Translucent glass / hologram",
        metallicFactor = 0.25f,
        glossFactor = 0.95f,
        roughnessFactor = 0.12f,
        defaultAlpha = 0.48f,
    );

    companion object {
        fun fromId(id: String?): Cartoon3DMaterialType =
            entries.firstOrNull { it.id == id } ?: MATTE
    }
}

/**
 * Phase 12 scene-wide & object material and shader effect pipeline settings:
 * - Matte, Glossy, Metallic, Transparent materials
 * - Cartoon Shader, Outline Effect, Toon Shading (discrete cel bands)
 * - Soft Shadows & Ambient Occlusion
 */
data class Cartoon3DMaterialEffectsConfig(
    val materialType: Cartoon3DMaterialType = Cartoon3DMaterialType.MATTE,
    val transparencyAlpha: Float = 0.48f,
    val cartoonShaderEnabled: Boolean = true,
    val outlineEffectEnabled: Boolean = true,
    val outlineThickness: Float = 1.5f,
    val outlineColorArgb: Long = 0xFF0A1022L,
    val toonShadingEnabled: Boolean = true,
    val toonBands: Int = 3,
    val softShadowsEnabled: Boolean = true,
    val ambientOcclusionEnabled: Boolean = true,
    val ambientOcclusionStrength: Float = 0.55f,
) {
    fun clamped(): Cartoon3DMaterialEffectsConfig = copy(
        transparencyAlpha = transparencyAlpha.coerceIn(0.18f, 0.95f),
        outlineThickness = outlineThickness.coerceIn(0.5f, 4.0f),
        toonBands = toonBands.coerceIn(2, 5),
        ambientOcclusionStrength = ambientOcclusionStrength.coerceIn(0f, 1.0f),
    )

    fun summaryLabel(): String = buildList {
        add(materialType.label)
        if (toonShadingEnabled) add("Toon ${toonBands}B")
        if (outlineEffectEnabled) add("Outline")
        if (softShadowsEnabled) add("Soft Shadows")
        if (ambientOcclusionEnabled) add("AO")
    }.joinToString(" · ")

    fun toJson(): JSONObject = JSONObject().apply {
        put("mat", materialType.id)
        put("tAlpha", transparencyAlpha.toDouble())
        put("cartoon", cartoonShaderEnabled)
        put("outline", outlineEffectEnabled)
        put("outThick", outlineThickness.toDouble())
        put("outCol", outlineColorArgb)
        put("toon", toonShadingEnabled)
        put("toonBands", toonBands)
        put("softShd", softShadowsEnabled)
        put("ao", ambientOcclusionEnabled)
        put("aoStr", ambientOcclusionStrength.toDouble())
    }

    companion object {
        val outlineSwatches: List<Long> = listOf(
            0xFF0A1022L,
            0xFF000000L,
            0xFF1E3A8AL,
            0xFFF5C542L,
            0xFF00E5FFL,
            0xFFEF4444L,
            0xFFFFFFFFL,
        )

        fun fromJson(obj: JSONObject?): Cartoon3DMaterialEffectsConfig {
            if (obj == null) return Cartoon3DMaterialEffectsConfig()
            return Cartoon3DMaterialEffectsConfig(
                materialType = Cartoon3DMaterialType.fromId(obj.optString("mat", Cartoon3DMaterialType.MATTE.id)),
                transparencyAlpha = obj.optDouble("tAlpha", 0.48).toFloat(),
                cartoonShaderEnabled = obj.optBoolean("cartoon", true),
                outlineEffectEnabled = obj.optBoolean("outline", true),
                outlineThickness = obj.optDouble("outThick", 1.5).toFloat(),
                outlineColorArgb = obj.optLong("outCol", 0xFF0A1022L),
                toonShadingEnabled = obj.optBoolean("toon", true),
                toonBands = obj.optInt("toonBands", 3),
                softShadowsEnabled = obj.optBoolean("softShd", true),
                ambientOcclusionEnabled = obj.optBoolean("ao", true),
                ambientOcclusionStrength = obj.optDouble("aoStr", 0.55).toFloat(),
            ).clamped()
        }
    }
}

// -----------------------------------------------------------------------------
// PHASE 13: REAL-TIME 3D VIEWPORT TELEMETRY
// -----------------------------------------------------------------------------

data class Cartoon3DRenderTelemetry(
    val triangleCount: Int = 0,
    val activeObjectCount: Int = 0,
    val usedFallbackMesh: Boolean = false,
    val shaderSummary: String = "Cartoon + Toon + AO",
)

// -----------------------------------------------------------------------------
// PHASE 14: 3D VIDEO EXPORT CONFIG & UI STATE (MANDATORY 3S BRANDED OUTRO)
// -----------------------------------------------------------------------------

/**
 * Phase 14 3D Studio MP4 Export Configuration.
 * - Supports 720p, 1080p, 1440p; 30 & 60 FPS; 9:16, 16:9, 1:1.
 * - Permanently locks the mandatory 3-second (3000 ms) branded outro clip ("NCC PRO · ARIF SKP")
 *   at the end of every exported MP4 (`outroDurationSeconds = 3`, enabled by default, cannot be disabled).
 * - Saves exported MP4s to `Movies/NCCPRO/3DStudio/`.
 */
data class Cartoon3DExportConfig(
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.RATIO_9_16,
    val resolution: ExportResolution = ExportResolution.FHD_1080P,
    val fps: Int = 30,
    val outroConfig: OutroConfig = OutroConfig.defaultConfig(),
    val useHardwareEncoder: Boolean = true,
) {
    val enforcedOutro: OutroConfig
        get() = outroConfig.enforced()

    /** Locked mandatory 3-second outro duration for every 3D Studio export. */
    val outroDurationSeconds: Int
        get() = OutroConfig.MANDATORY_DURATION_SECONDS

    val targetSubFolder: String
        get() = STUDIO_3D_EXPORT_SUBFOLDER

    val targetDisplayPath: String
        get() = STUDIO_3D_EXPORT_DISPLAY_PATH

    fun resolveDimensions(): ExportDimensions = toExportSettings().resolveOutputDimensions()

    fun totalOutputDurationMs(sceneDurationMs: Long): Long {
        val safeScene = sceneDurationMs.coerceAtLeast(1_000L)
        return safeScene + OutroConfig.MANDATORY_DURATION_MS
    }

    fun toExportSettings(): ExportSettings {
        val safeResolution = when (resolution) {
            ExportResolution.HD_720P,
            ExportResolution.FHD_1080P,
            ExportResolution.QHD_2K,
            ExportResolution.UHD_4K,
            -> resolution
            else -> ExportResolution.FHD_1080P
        }
        val safeAspect = when (aspectRatio) {
            AspectRatioPreset.RATIO_9_16,
            AspectRatioPreset.RATIO_16_9,
            AspectRatioPreset.RATIO_1_1,
            -> aspectRatio
            else -> AspectRatioPreset.RATIO_9_16
        }
        val safeFps = when {
            fps >= 60 -> 60
            fps <= 24 -> 24
            else -> 30
        }
        val bitrate = ExportSettings.recommendedVideoBitrateMbps(
            resolution = safeResolution,
            fps = safeFps,
            quality = ExportQualityPreset.HIGH,
            format = ExportFormat.MP4_H264_AAC,
        )
        return ExportSettings(
            resolution = safeResolution,
            fps = safeFps,
            videoBitrateMbps = bitrate,
            audioBitrateKbps = 192,
            qualityPreset = ExportQualityPreset.HIGH,
            format = ExportFormat.MP4_H264_AAC,
            useHardwareEncoder = useHardwareEncoder,
            aspectRatio = safeAspect,
            autoSaveToGallery = true,
            outroConfig = enforcedOutro,
        )
    }

    companion object {
        const val STUDIO_3D_EXPORT_SUBFOLDER = "NCCPRO/3DStudio"
        const val STUDIO_3D_EXPORT_DISPLAY_PATH = "Movies/NCCPRO/3DStudio/"

        val supportedAspectRatios: List<AspectRatioPreset> = listOf(
            AspectRatioPreset.RATIO_9_16,
            AspectRatioPreset.RATIO_16_9,
            AspectRatioPreset.RATIO_1_1,
        )

        val supportedResolutions: List<ExportResolution> = listOf(
            ExportResolution.HD_720P,
            ExportResolution.FHD_1080P,
            ExportResolution.QHD_2K,
            ExportResolution.UHD_4K,
        )

        val supportedFrameRates: List<Int> = listOf(24, 30, 60)
    }
}

sealed class Cartoon3DExportUiState {
    data object Idle : Cartoon3DExportUiState()

    data class Preparing(val stageLabel: String) : Cartoon3DExportUiState()

    data class Exporting(
        val percent: Int,
        val stageLabel: String,
    ) : Cartoon3DExportUiState()

    data class Completed(
        val fileName: String,
        val savedFolderPath: String,
        val outputUri: String,
        val galleryUri: String,
        val durationMs: Long,
        val fileSizeBytes: Long,
        val width: Int,
        val height: Int,
        val includesMandatoryOutro: Boolean = true,
    ) : Cartoon3DExportUiState()

    data class Error(val message: String) : Cartoon3DExportUiState()
}
