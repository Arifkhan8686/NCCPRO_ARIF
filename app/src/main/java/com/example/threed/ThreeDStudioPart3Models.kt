package com.example.threed

import org.json.JSONArray
import org.json.JSONObject

// -----------------------------------------------------------------------------
// PART 3 · SECTION 1: RENDERING TOOLS (ALL 10 REQUIRED)
// -----------------------------------------------------------------------------

enum class ThreeDRenderingTool(val id: String, val label: String, val subtitle: String) {
    REAL_TIME_PREVIEW("real_time_preview", "Real-Time Preview", "Live interactive 60fps viewport feedback"),
    RENDER_IMAGE("render_image", "Render Image", "High-res still frame capture (PNG/JPG)"),
    RENDER_ANIMATION("render_animation", "Render Animation", "Full timeline video render + 3s outro"),
    GPU_RENDERING("gpu_rendering", "GPU Rendering", "Hardware-accelerated media & shader path"),
    CPU_RENDERING("cpu_rendering", "CPU Rendering", "Precision deterministic software rasterizer"),
    SHADOWS_RENDERING("shadows_rendering", "Shadows Rendering", "Real-time soft ground & cast shadows"),
    REFLECTION("reflection", "Reflection", "Planar floor & specular environment bounce"),
    AMBIENT_OCCLUSION("ambient_occlusion", "Ambient Occlusion", "Crevice depth darkening & contact AO"),
    MOTION_BLUR("motion_blur", "Motion Blur", "Shutter velocity streaks on fast motion"),
    DENOISING("denoising", "Denoising", "Edge-preserving anti-alias noise smoothing");
}

enum class ThreeDRenderBackend(val id: String, val label: String) {
    GPU("gpu", "GPU Accelerated"),
    CPU("cpu", "CPU Precision");

    companion object {
        fun fromId(id: String?): ThreeDRenderBackend =
            entries.firstOrNull { it.id == id } ?: GPU
    }
}

data class ThreeDRenderEngineConfig(
    val realTimePreviewEnabled: Boolean = true,
    val renderBackend: ThreeDRenderBackend = ThreeDRenderBackend.GPU,
    val shadowsRenderingEnabled: Boolean = true,
    val reflectionEnabled: Boolean = false,
    val reflectionStrength: Float = 0.38f,
    val ambientOcclusionEnabled: Boolean = true,
    val ambientOcclusionStrength: Float = 0.55f,
    val motionBlurEnabled: Boolean = false,
    val motionBlurShutter: Float = 0.45f,
    val denoisingEnabled: Boolean = true,
    val denoisingStrength: Float = 0.55f,
    val renderSamples: Int = 32,
) {
    fun clamped(): ThreeDRenderEngineConfig = copy(
        reflectionStrength = reflectionStrength.coerceIn(0.05f, 0.85f),
        ambientOcclusionStrength = ambientOcclusionStrength.coerceIn(0f, 1.0f),
        motionBlurShutter = motionBlurShutter.coerceIn(0.05f, 1.0f),
        denoisingStrength = denoisingStrength.coerceIn(0f, 1.0f),
        renderSamples = renderSamples.coerceIn(8, 128),
    )

    fun summaryBadge(): String = buildList {
        add(if (renderBackend == ThreeDRenderBackend.GPU) "GPU" else "CPU")
        if (shadowsRenderingEnabled) add("Shd")
        if (reflectionEnabled) add("Refl")
        if (ambientOcclusionEnabled) add("AO")
        if (motionBlurEnabled) add("MBlur")
        if (denoisingEnabled) add("Denoise")
    }.joinToString(" · ")

    fun toJson(): JSONObject = JSONObject().apply {
        put("rt", realTimePreviewEnabled)
        put("bk", renderBackend.id)
        put("shd", shadowsRenderingEnabled)
        put("ref", reflectionEnabled)
        put("refS", reflectionStrength.toDouble())
        put("ao", ambientOcclusionEnabled)
        put("aoS", ambientOcclusionStrength.toDouble())
        put("mb", motionBlurEnabled)
        put("mbS", motionBlurShutter.toDouble())
        put("dn", denoisingEnabled)
        put("dnS", denoisingStrength.toDouble())
        put("smp", renderSamples)
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDRenderEngineConfig {
            if (obj == null) return ThreeDRenderEngineConfig()
            return ThreeDRenderEngineConfig(
                realTimePreviewEnabled = obj.optBoolean("rt", true),
                renderBackend = ThreeDRenderBackend.fromId(obj.optString("bk")),
                shadowsRenderingEnabled = obj.optBoolean("shd", true),
                reflectionEnabled = obj.optBoolean("ref", false),
                reflectionStrength = obj.optDouble("refS", 0.38).toFloat(),
                ambientOcclusionEnabled = obj.optBoolean("ao", true),
                ambientOcclusionStrength = obj.optDouble("aoS", 0.55).toFloat(),
                motionBlurEnabled = obj.optBoolean("mb", false),
                motionBlurShutter = obj.optDouble("mbS", 0.45).toFloat(),
                denoisingEnabled = obj.optBoolean("dn", true),
                denoisingStrength = obj.optDouble("dnS", 0.55).toFloat(),
                renderSamples = obj.optInt("smp", 32),
            ).clamped()
        }
    }
}

// -----------------------------------------------------------------------------
// PART 3 · SECTION 2: AI 3D STUDIO TOOLS (ALL 10 REQUIRED)
// -----------------------------------------------------------------------------

enum class ThreeDAi3DTool(val id: String, val label: String, val promptHint: String) {
    TEXT_TO_3D_MODEL("text_to_3d_model", "Text to 3D Model", "e.g. Golden cyber sports car or glowing crystal sword"),
    IMAGE_TO_3D_MODEL("image_to_3d_model", "Image to 3D Model", "Pick a reference photo to reconstruct a 3D mesh & palette"),
    AI_CHARACTER_GENERATOR("ai_character_generator", "AI Character Generator", "e.g. Cool anime ninja hero in neon blue hoodie"),
    AI_AUTO_RIGGING("ai_auto_rigging", "AI Auto Rigging", "Auto-fit 12-bone skeleton, IK handles & skin weights"),
    AI_MOTION_GENERATOR("ai_motion_generator", "AI Motion Generator", "e.g. Energetic dance jump then wave hello at camera"),
    AI_BACKGROUND_GENERATOR("ai_background_generator", "AI Background Generator", "e.g. Sunset mountain valley with trees and clouds"),
    AI_TEXTURE_GENERATOR("ai_texture_generator", "AI Texture Generator", "e.g. Brushed gold cyber hex armor with bump relief"),
    AI_LIP_SYNC("ai_lip_sync", "AI Lip Sync", "Auto-generate phoneme mouth cues synchronized to timeline"),
    AI_VOICE_GENERATOR("ai_voice_generator", "AI Voice Generator", "Synthesize character voice dialogue clip onto audio track"),
    AI_ANIMATION_ASSISTANT("ai_animation_assistant", "AI Animation Assistant", "Ask for scene direction, camera & lighting upgrades");
}

sealed class ThreeDAiUiState {
    data object Idle : ThreeDAiUiState()
    data class Running(val tool: ThreeDAi3DTool, val message: String) : ThreeDAiUiState()
    data class Success(
        val tool: ThreeDAi3DTool,
        val headline: String,
        val details: String,
        val usedCloudGemini: Boolean,
    ) : ThreeDAiUiState()
    data class Error(val tool: ThreeDAi3DTool, val message: String) : ThreeDAiUiState()
}

// -----------------------------------------------------------------------------
// PART 3 · SECTION 3: EXPORT TOOLS (ALL 10 FORMATS REQUIRED)
// -----------------------------------------------------------------------------

enum class ThreeDExportFormatTool(
    val id: String,
    val label: String,
    val extension: String,
    val mimeType: String,
    val isVideoWithOutro: Boolean,
) {
    EXPORT_MP4("export_mp4", "Export MP4", "mp4", "video/mp4", true),
    EXPORT_GIF("export_gif", "Export GIF", "gif", "image/gif", false),
    EXPORT_PNG("export_png", "Export PNG", "png", "image/png", false),
    EXPORT_JPG("export_jpg", "Export JPG", "jpg", "image/jpeg", false),
    EXPORT_GLB("export_glb", "Export GLB", "glb", "model/gltf-binary", false),
    EXPORT_GLTF("export_gltf", "Export GLTF", "gltf", "model/gltf+json", false),
    EXPORT_FBX("export_fbx", "Export FBX", "fbx", "application/octet-stream", false),
    EXPORT_OBJ("export_obj", "Export OBJ", "obj", "text/plain", false),
    EXPORT_STL("export_stl", "Export STL", "stl", "model/stl", false),
    EXPORT_TRANSPARENT_VIDEO("export_transparent_video", "Export Transparent Video", "mp4", "video/mp4", true);
}

sealed class ThreeDAssetExportUiState {
    data object Idle : ThreeDAssetExportUiState()
    data class Exporting(val format: ThreeDExportFormatTool, val percent: Int, val stageLabel: String) : ThreeDAssetExportUiState()
    data class Completed(
        val format: ThreeDExportFormatTool,
        val fileName: String,
        val filePath: String,
        val savedDisplayPath: String,
        val fileSizeBytes: Long,
        val details: String,
    ) : ThreeDAssetExportUiState()
    data class Error(val format: ThreeDExportFormatTool, val message: String) : ThreeDAssetExportUiState()
}

// -----------------------------------------------------------------------------
// PART 3 · SECTION 4: PROFESSIONAL ADVANCED TOOLS (ALL 15 REQUIRED)
// -----------------------------------------------------------------------------

enum class ThreeDProTool(val id: String, val label: String) {
    NODE_EDITOR("node_editor", "Node Editor"),
    GEOMETRY_NODES("geometry_nodes", "Geometry Nodes"),
    COMPOSITOR("compositor", "Compositor"),
    UV_UNWRAP("uv_unwrap", "UV Unwrap"),
    SCULPT_BRUSHES("sculpt_brushes", "Sculpt Brushes"),
    RETOPOLOGY("retopology", "Retopology"),
    MOTION_TRACKING("motion_tracking", "Motion Tracking"),
    CAMERA_CALIBRATION("camera_calibration", "Camera Calibration"),
    SCENE_COMPOSITING_3D("scene_compositing_3d", "3D Scene Compositing"),
    COLOR_MANAGEMENT("color_management", "Color Management"),
    ASSET_BROWSER("asset_browser", "Asset Browser"),
    MODEL_LIBRARY("model_library", "Model Library"),
    CHARACTER_LIBRARY("character_library", "Character Library"),
    ANIMATION_PRESETS("animation_presets", "Animation Presets"),
    RENDER_QUEUE("render_queue", "Render Queue");
}

enum class ThreeDColorProfile(val id: String, val label: String) {
    STANDARD_SRGB("standard_srgb", "Standard sRGB"),
    ACES_FILMIC("aces_filmic", "ACES Filmic"),
    AGX_CINEMA("agx_cinema", "AgX Cinema"),
    LINEAR_HDR("linear_hdr", "Linear HDR");

    companion object {
        fun fromId(id: String?): ThreeDColorProfile =
            entries.firstOrNull { it.id == id } ?: ACES_FILMIC
    }
}

enum class ThreeDGeometryNodeMode(val id: String, val label: String) {
    NONE("none", "Single Mesh"),
    RING_ARRAY("ring_array", "Radial Ring"),
    GRID_SCATTER("grid_scatter", "Grid Scatter"),
    SPIRAL_ORBIT("spiral_orbit", "Spiral Orbit");

    companion object {
        fun fromId(id: String?): ThreeDGeometryNodeMode =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class ThreeDSculptBrushType(val id: String, val label: String, val sculptMode: ThreeDSculptMode) {
    CLAY_BUILD("clay_build", "Clay Strips", ThreeDSculptMode.INFLATE),
    GRAB_PULL("grab_pull", "Grab & Pull", ThreeDSculptMode.TWIST),
    PINCH_SHARP("pinch_sharp", "Pinch Crease", ThreeDSculptMode.PINCH),
    SMOOTH_POLISH("smooth_polish", "Smooth Polish", ThreeDSculptMode.INFLATE);

    companion object {
        fun fromId(id: String?): ThreeDSculptBrushType =
            entries.firstOrNull { it.id == id } ?: CLAY_BUILD
    }
}

data class ThreeDRenderQueueItem(
    val id: String,
    val title: String,
    val format: ThreeDExportFormatTool,
    val resolutionLabel: String,
    val fps: Int,
    val status: String = "Queued",
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("t", title); put("fmt", format.id)
        put("res", resolutionLabel); put("fps", fps); put("st", status)
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDRenderQueueItem? {
            if (obj == null) return null
            val id = obj.optString("id", "").ifBlank { return null }
            val fmt = ThreeDExportFormatTool.entries.firstOrNull { it.id == obj.optString("fmt") }
                ?: ThreeDExportFormatTool.EXPORT_MP4
            return ThreeDRenderQueueItem(
                id = id,
                title = obj.optString("t", "3D Render Job"),
                format = fmt,
                resolutionLabel = obj.optString("res", "1080p"),
                fps = obj.optInt("fps", 30),
                status = obj.optString("st", "Queued"),
            )
        }
    }
}

data class ThreeDProPipelineConfig(
    val nodeEditorBypass: Boolean = false,
    val nodeDisplacementStrength: Float = 0f,
    val geometryNodeMode: ThreeDGeometryNodeMode = ThreeDGeometryNodeMode.NONE,
    val geometryNodeInstances: Int = 3,
    val geometryNodeRadius: Float = 1.35f,
    val compositorEnabled: Boolean = false,
    val compositorBloom: Float = 0.35f,
    val compositorVignette: Float = 0.25f,
    val compositorChromaticAberration: Float = 0.15f,
    val uvUnwrapMode: String = "Smart Box",
    val activeSculptBrush: ThreeDSculptBrushType = ThreeDSculptBrushType.CLAY_BUILD,
    val retopologyTargetRatio: Float = 0.75f,
    val motionTrackingEnabled: Boolean = false,
    val motionTrackPoints: Int = 8,
    val cameraFocalLengthMm: Float = 35f,
    val cameraSensorWidthMm: Float = 36f,
    val sceneCompositingAlphaBlend: Float = 1.0f,
    val sceneCompositingShadowCatcher: Boolean = true,
    val colorProfile: ThreeDColorProfile = ThreeDColorProfile.STANDARD_SRGB,
    val colorExposureEv: Float = 0f,
    val colorGamma: Float = 1.0f,
    val renderQueue: List<ThreeDRenderQueueItem> = emptyList(),
) {
    fun clamped(): ThreeDProPipelineConfig = copy(
        nodeDisplacementStrength = nodeDisplacementStrength.coerceIn(0f, 1f),
        geometryNodeInstances = geometryNodeInstances.coerceIn(2, 8),
        geometryNodeRadius = geometryNodeRadius.coerceIn(0.6f, 3.0f),
        compositorBloom = compositorBloom.coerceIn(0f, 1f),
        compositorVignette = compositorVignette.coerceIn(0f, 1f),
        compositorChromaticAberration = compositorChromaticAberration.coerceIn(0f, 1f),
        retopologyTargetRatio = retopologyTargetRatio.coerceIn(0.25f, 1f),
        motionTrackPoints = motionTrackPoints.coerceIn(4, 24),
        cameraFocalLengthMm = cameraFocalLengthMm.coerceIn(16f, 135f),
        cameraSensorWidthMm = cameraSensorWidthMm.coerceIn(16f, 70f),
        sceneCompositingAlphaBlend = sceneCompositingAlphaBlend.coerceIn(0.15f, 1f),
        colorExposureEv = colorExposureEv.coerceIn(-2f, 2f),
        colorGamma = colorGamma.coerceIn(0.6f, 1.8f),
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("nByp", nodeEditorBypass); put("nDisp", nodeDisplacementStrength.toDouble())
        put("gMod", geometryNodeMode.id); put("gCnt", geometryNodeInstances); put("gRad", geometryNodeRadius.toDouble())
        put("cOn", compositorEnabled); put("cBlm", compositorBloom.toDouble())
        put("cVig", compositorVignette.toDouble()); put("cChr", compositorChromaticAberration.toDouble())
        put("uvM", uvUnwrapMode); put("sBr", activeSculptBrush.id); put("ret", retopologyTargetRatio.toDouble())
        put("mtOn", motionTrackingEnabled); put("mtPt", motionTrackPoints)
        put("cFoc", cameraFocalLengthMm.toDouble()); put("cSns", cameraSensorWidthMm.toDouble())
        put("scAl", sceneCompositingAlphaBlend.toDouble()); put("scSh", sceneCompositingShadowCatcher)
        put("colP", colorProfile.id); put("colE", colorExposureEv.toDouble()); put("colG", colorGamma.toDouble())
        put("rq", JSONArray().apply { renderQueue.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDProPipelineConfig {
            if (obj == null) return ThreeDProPipelineConfig()
            val rqArr = obj.optJSONArray("rq")
            val queue = buildList {
                if (rqArr != null) {
                    for (i in 0 until rqArr.length()) {
                        ThreeDRenderQueueItem.fromJson(rqArr.optJSONObject(i))?.let { add(it) }
                    }
                }
            }
            return ThreeDProPipelineConfig(
                nodeEditorBypass = obj.optBoolean("nByp", false),
                nodeDisplacementStrength = obj.optDouble("nDisp", 0.0).toFloat(),
                geometryNodeMode = ThreeDGeometryNodeMode.fromId(obj.optString("gMod")),
                geometryNodeInstances = obj.optInt("gCnt", 3),
                geometryNodeRadius = obj.optDouble("gRad", 1.35).toFloat(),
                compositorEnabled = obj.optBoolean("cOn", false),
                compositorBloom = obj.optDouble("cBlm", 0.35).toFloat(),
                compositorVignette = obj.optDouble("cVig", 0.25).toFloat(),
                compositorChromaticAberration = obj.optDouble("cChr", 0.15).toFloat(),
                uvUnwrapMode = obj.optString("uvM", "Smart Box").ifBlank { "Smart Box" },
                activeSculptBrush = ThreeDSculptBrushType.fromId(obj.optString("sBr")),
                retopologyTargetRatio = obj.optDouble("ret", 0.75).toFloat(),
                motionTrackingEnabled = obj.optBoolean("mtOn", false),
                motionTrackPoints = obj.optInt("mtPt", 8),
                cameraFocalLengthMm = obj.optDouble("cFoc", 35.0).toFloat(),
                cameraSensorWidthMm = obj.optDouble("cSns", 36.0).toFloat(),
                sceneCompositingAlphaBlend = obj.optDouble("scAl", 1.0).toFloat(),
                sceneCompositingShadowCatcher = obj.optBoolean("scSh", true),
                colorProfile = ThreeDColorProfile.fromId(obj.optString("colP")),
                colorExposureEv = obj.optDouble("colE", 0.0).toFloat(),
                colorGamma = obj.optDouble("colG", 1.0).toFloat(),
                renderQueue = queue,
            ).clamped()
        }
    }
}
