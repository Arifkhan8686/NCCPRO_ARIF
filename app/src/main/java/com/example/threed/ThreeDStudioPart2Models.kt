package com.example.threed

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

// -----------------------------------------------------------------------------
// PART 2 · SECTION 1: TIMELINE ANIMATION & MOTION TOOLS (ALL 18 REQUIRED)
// -----------------------------------------------------------------------------

enum class ThreeDAnimationTool(val id: String, val label: String, val shortHint: String) {
    WALK_CYCLE("walk_cycle", "Walk Cycle", "Procedural bipedal stride loop"),
    RUN_CYCLE("run_cycle", "Run Cycle", "High-energy forward sprint cycle"),
    JUMP_ANIMATION("jump_animation", "Jump Animation", "Squash, launch & landing arc"),
    DANCE_ANIMATION("dance_animation", "Dance Animation", "Rhythmic upper & lower body groove"),
    FACIAL_ANIMATION("facial_animation", "Facial Animation", "Keyframed brows, eyes & smile blends"),
    LIP_SYNC("lip_sync", "Lip Sync", "Playback-synced mouth phoneme animation"),
    HAND_ANIMATION("hand_animation", "Hand Animation", "Expressive arm & hand gesture waves"),
    BODY_ANIMATION("body_animation", "Body Animation", "Torso posture, sway & breathing drive"),
    MOTION_CAPTURE("motion_capture", "Motion Capture", "Live procedural mocap kinetic driver"),
    MOTION_PATH("motion_path", "Motion Path", "3D spline trajectory & path preview"),
    ANIMATION_CURVES("animation_curves", "Animation Curves", "Linear, Ease, Bezier & Overshoot timing"),
    GRAPH_EDITOR("graph_editor", "Graph Editor", "Interactive F-Curve easing graph"),
    ANIMATION_LOOP("animation_loop", "Animation Loop", "Seamless cycle looping across timeline"),
    POSE_LIBRARY("pose_library", "Pose Library", "Instant reusable 3D character poses"),
    ANIMATION_RETARGETING("animation_retargeting", "Animation Retargeting", "Copy action & rig motion across layers"),
    DOPE_SHEET("dope_sheet", "Dope Sheet", "Multi-layer keyframe timing overview"),
    NONLINEAR_ANIMATION("nonlinear_animation", "Nonlinear Animation", "Layer & blend reusable NLA motion strips"),
    ANIMATION_PREVIEW("animation_preview", "Animation Preview", "Real-time playback & speed verification");

    companion object {
        fun fromId(id: String?): ThreeDAnimationTool =
            entries.firstOrNull { it.id == id } ?: WALK_CYCLE
    }
}

enum class ThreeDAnimationCurveType(val id: String, val label: String) {
    LINEAR("linear", "Linear"),
    EASE_IN_OUT("ease_in_out", "Ease In-Out"),
    BEZIER_BOUNCE("bezier_bounce", "Bezier Bounce"),
    OVERSHOOT("overshoot", "Overshoot"),
    STEP("step", "Step Hold");

    fun evaluate(rawT: Float): Float {
        val t = rawT.coerceIn(0f, 1f)
        return when (this) {
            LINEAR -> t
            EASE_IN_OUT -> t * t * (3f - 2f * t)
            BEZIER_BOUNCE -> {
                if (t < 0.7f) {
                    val u = t / 0.7f
                    u * u * (3f - 2f * u)
                } else {
                    val u = (t - 0.7f) / 0.3f
                    1f + sin(u * Math.PI).toFloat() * 0.14f * (1f - u)
                }
            }
            OVERSHOOT -> {
                val c1 = 1.70158f
                val c3 = c1 + 1f
                1f + c3 * (t - 1f).pow(3) + c1 * (t - 1f).pow(2)
            }
            STEP -> if (t < 0.5f) 0f else 1f
        }.coerceIn(-0.15f, 1.25f)
    }

    companion object {
        fun fromId(id: String?): ThreeDAnimationCurveType =
            entries.firstOrNull { it.id == id } ?: EASE_IN_OUT
    }
}

enum class ThreeDPosePreset(
    val id: String,
    val label: String,
    val action: ThreeDActionPreset,
    val ikLeftHandY: Float,
    val ikRightHandY: Float,
    val spineBendZ: Float,
) {
    T_POSE("t_pose", "T-Pose", ThreeDActionPreset.IDLE, 0.25f, 0.25f, 0f),
    HERO_STANCE("hero_stance", "Hero Stance", ThreeDActionPreset.IDLE, -0.10f, 0.35f, 6f),
    VICTORY_CHEER("victory_cheer", "Victory Cheer", ThreeDActionPreset.HAPPY, 0.70f, 0.70f, 0f),
    THINKING("thinking", "Thinking", ThreeDActionPreset.TALK, -0.15f, 0.42f, -8f),
    ACTION_CROUCH("action_crouch", "Action Crouch", ThreeDActionPreset.JUMP, 0.20f, -0.15f, 14f),
    WAVING_HI("waving_hi", "Wave Hello", ThreeDActionPreset.WAVE, 0f, 0.68f, -5f);

    companion object {
        fun fromId(id: String?): ThreeDPosePreset =
            entries.firstOrNull { it.id == id } ?: HERO_STANCE
    }
}

data class ThreeDNlaStrip(
    val id: String,
    val name: String,
    val action: ThreeDActionPreset = ThreeDActionPreset.WALK,
    val startMs: Long = 0L,
    val durationMs: Long = 3_000L,
    val blendWeight: Float = 1.0f,
    val loopCount: Int = 1,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("n", name)
        put("act", action.id)
        put("st", startMs)
        put("dur", durationMs)
        put("w", blendWeight.toDouble())
        put("lp", loopCount)
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDNlaStrip? {
            if (obj == null) return null
            val id = obj.optString("id", "").ifBlank { return null }
            return ThreeDNlaStrip(
                id = id,
                name = obj.optString("n", "Motion Strip"),
                action = ThreeDActionPreset.fromId(obj.optString("act")),
                startMs = obj.optLong("st", 0L).coerceAtLeast(0L),
                durationMs = obj.optLong("dur", 3_000L).coerceAtLeast(500L),
                blendWeight = obj.optDouble("w", 1.0).toFloat().coerceIn(0.1f, 1f),
                loopCount = obj.optInt("lp", 1).coerceIn(1, 8),
            )
        }
    }
}

data class ThreeDAnimationEngineConfig(
    val curveType: ThreeDAnimationCurveType = ThreeDAnimationCurveType.EASE_IN_OUT,
    val loopAnimation: Boolean = true,
    val motionPathEnabled: Boolean = false,
    val motionPathArcHeight: Float = 0.65f,
    val handGestureIntensity: Float = 0.5f,
    val bodySwayIntensity: Float = 0.35f,
    val mocapLiveEnabled: Boolean = false,
    val activePose: ThreeDPosePreset = ThreeDPosePreset.HERO_STANCE,
    val nlaStrips: List<ThreeDNlaStrip> = emptyList(),
) {
    fun clamped(): ThreeDAnimationEngineConfig = copy(
        motionPathArcHeight = motionPathArcHeight.coerceIn(0f, 2.2f),
        handGestureIntensity = handGestureIntensity.coerceIn(0f, 1f),
        bodySwayIntensity = bodySwayIntensity.coerceIn(0f, 1f),
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("crv", curveType.id)
        put("loop", loopAnimation)
        put("mpath", motionPathEnabled)
        put("mArc", motionPathArcHeight.toDouble())
        put("hand", handGestureIntensity.toDouble())
        put("body", bodySwayIntensity.toDouble())
        put("mocap", mocapLiveEnabled)
        put("pose", activePose.id)
        put("nla", JSONArray().apply { nlaStrips.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDAnimationEngineConfig {
            if (obj == null) return ThreeDAnimationEngineConfig()
            val arr = obj.optJSONArray("nla")
            val strips = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        ThreeDNlaStrip.fromJson(arr.optJSONObject(i))?.let { add(it) }
                    }
                }
            }
            return ThreeDAnimationEngineConfig(
                curveType = ThreeDAnimationCurveType.fromId(obj.optString("crv")),
                loopAnimation = obj.optBoolean("loop", true),
                motionPathEnabled = obj.optBoolean("mpath", false),
                motionPathArcHeight = obj.optDouble("mArc", 0.65).toFloat(),
                handGestureIntensity = obj.optDouble("hand", 0.5).toFloat(),
                bodySwayIntensity = obj.optDouble("body", 0.35).toFloat(),
                mocapLiveEnabled = obj.optBoolean("mocap", false),
                activePose = ThreeDPosePreset.fromId(obj.optString("pose")),
                nlaStrips = strips,
            ).clamped()
        }
    }
}

// -----------------------------------------------------------------------------
// PART 2 · SECTION 2: CAMERA TOOLS (ALL 10 REQUIRED)
// -----------------------------------------------------------------------------

enum class ThreeDCameraTool(val id: String, val label: String) {
    ADD_CAMERA("add_camera", "Add Camera"),
    CAMERA_MOVEMENT("camera_movement", "Camera Movement"),
    CAMERA_ROTATION("camera_rotation", "Camera Rotation"),
    CAMERA_ZOOM("camera_zoom", "Camera Zoom"),
    CAMERA_FOCUS("camera_focus", "Camera Focus"),
    DEPTH_OF_FIELD("depth_of_field", "Depth of Field"),
    FOLLOW_CAMERA("follow_camera", "Follow Camera"),
    TRACKING_CAMERA("tracking_camera", "Tracking Camera"),
    CAMERA_SHAKE("camera_shake", "Camera Shake"),
    MULTIPLE_CAMERAS("multiple_cameras", "Multiple Cameras");
}

data class ThreeDCameraRig(
    val id: String = "cam_main",
    val name: String = "Main Camera",
    val mode: ThreeDCameraMode = ThreeDCameraMode.ORBIT,
    val yawDeg: Float = -20f,
    val pitchDeg: Float = 15f,
    val rollDeg: Float = 0f,
    val zoomDistance: Float = 5.0f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val focusLayerId: String? = null,
    val dofEnabled: Boolean = false,
    val dofAperture: Float = 0.45f,
    val dofFocusDistance: Float = 5.0f,
    val shakeIntensity: Float = 0f,
    val shakeFrequency: Float = 8.0f,
    val followEnabled: Boolean = false,
    val trackingEnabled: Boolean = false,
) {
    fun clamped(): ThreeDCameraRig = copy(
        name = name.trim().ifBlank { "Camera" }.take(24),
        yawDeg = ((yawDeg + 540f) % 360f) - 180f,
        pitchDeg = pitchDeg.coerceIn(-25f, 82f),
        rollDeg = rollDeg.coerceIn(-90f, 90f),
        zoomDistance = zoomDistance.coerceIn(2.0f, 14.0f),
        panX = panX.coerceIn(-5f, 5f),
        panY = panY.coerceIn(-3f, 4f),
        dofAperture = dofAperture.coerceIn(0.05f, 1.0f),
        dofFocusDistance = dofFocusDistance.coerceIn(1.5f, 14.0f),
        shakeIntensity = shakeIntensity.coerceIn(0f, 1.0f),
        shakeFrequency = shakeFrequency.coerceIn(2f, 24f),
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("n", name); put("m", mode.id)
        put("yw", yawDeg.toDouble()); put("pt", pitchDeg.toDouble()); put("rl", rollDeg.toDouble())
        put("zm", zoomDistance.toDouble()); put("px", panX.toDouble()); put("py", panY.toDouble())
        put("fc", focusLayerId ?: "")
        put("dof", dofEnabled); put("ap", dofAperture.toDouble()); put("fd", dofFocusDistance.toDouble())
        put("shk", shakeIntensity.toDouble()); put("shkF", shakeFrequency.toDouble())
        put("flw", followEnabled); put("trk", trackingEnabled)
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDCameraRig? {
            if (obj == null) return null
            val id = obj.optString("id", "").ifBlank { return null }
            return ThreeDCameraRig(
                id = id,
                name = obj.optString("n", "Camera"),
                mode = ThreeDCameraMode.fromId(obj.optString("m")),
                yawDeg = obj.optDouble("yw", -20.0).toFloat(),
                pitchDeg = obj.optDouble("pt", 15.0).toFloat(),
                rollDeg = obj.optDouble("rl", 0.0).toFloat(),
                zoomDistance = obj.optDouble("zm", 5.0).toFloat(),
                panX = obj.optDouble("px", 0.0).toFloat(),
                panY = obj.optDouble("py", 0.0).toFloat(),
                focusLayerId = obj.optString("fc", "").takeIf { it.isNotBlank() },
                dofEnabled = obj.optBoolean("dof", false),
                dofAperture = obj.optDouble("ap", 0.45).toFloat(),
                dofFocusDistance = obj.optDouble("fd", 5.0).toFloat(),
                shakeIntensity = obj.optDouble("shk", 0.0).toFloat(),
                shakeFrequency = obj.optDouble("shkF", 8.0).toFloat(),
                followEnabled = obj.optBoolean("flw", false),
                trackingEnabled = obj.optBoolean("trk", false),
            ).clamped()
        }
    }
}

data class ThreeDMultiCameraConfig(
    val cameras: List<ThreeDCameraRig> = listOf(ThreeDCameraRig()),
    val activeCameraId: String = "cam_main",
) {
    val activeCamera: ThreeDCameraRig
        get() = cameras.firstOrNull { it.id == activeCameraId } ?: cameras.firstOrNull() ?: ThreeDCameraRig()

    fun updateActive(transform: (ThreeDCameraRig) -> ThreeDCameraRig): ThreeDMultiCameraConfig {
        val currentId = activeCamera.id
        val base = if (cameras.isEmpty()) listOf(ThreeDCameraRig()) else cameras
        return copy(
            cameras = base.map { if (it.id == currentId) transform(it).clamped() else it },
            activeCameraId = currentId,
        )
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("act", activeCameraId)
        put("cams", JSONArray().apply { cameras.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDMultiCameraConfig {
            if (obj == null) return ThreeDMultiCameraConfig()
            val arr = obj.optJSONArray("cams")
            val list = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        ThreeDCameraRig.fromJson(arr.optJSONObject(i))?.let { add(it) }
                    }
                }
            }.ifEmpty { listOf(ThreeDCameraRig()) }
            val active = obj.optString("act", list.first().id).ifBlank { list.first().id }
            return ThreeDMultiCameraConfig(cameras = list, activeCameraId = active)
        }
    }
}

// -----------------------------------------------------------------------------
// PART 2 · SECTION 3: LIGHTING TOOLS (ALL 10 REQUIRED)
// -----------------------------------------------------------------------------

enum class ThreeDLightingTool(val id: String, val label: String) {
    POINT_LIGHT("point_light", "Point Light"),
    SUN_LIGHT("sun_light", "Sun Light"),
    SPOT_LIGHT("spot_light", "Spot Light"),
    AREA_LIGHT("area_light", "Area Light"),
    AMBIENT_LIGHTING("ambient_lighting", "Ambient Lighting"),
    HDRI_LIGHTING("hdri_lighting", "HDRI Lighting"),
    SHADOW_CONTROL("shadow_control", "Shadow Control"),
    LIGHT_COLOR("light_color", "Light Color"),
    LIGHT_INTENSITY("light_intensity", "Light Intensity"),
    VOLUMETRIC_LIGHTING("volumetric_lighting", "Volumetric Lighting");
}

enum class ThreeDHdriPreset(val id: String, val label: String, val tintArgb: Long) {
    STUDIO_SOFTBOX("studio_softbox", "Studio Softbox", 0xFFE2F1FFL),
    GOLDEN_SUNSET("golden_sunset", "Golden Sunset", 0xFFFFB74DL),
    CYBER_NEON("cyber_neon", "Cyber Neon", 0xFF00E5FFL),
    OVERCAST_SKY("overcast_sky", "Overcast Sky", 0xFFCBD5E1L),
    NIGHT_CITY("night_city", "Night City", 0xFF3B82F6L);

    companion object {
        fun fromId(id: String?): ThreeDHdriPreset =
            entries.firstOrNull { it.id == id } ?: STUDIO_SOFTBOX
    }
}

data class ThreeDAdvancedLightingConfig(
    val areaLightEnabled: Boolean = false,
    val areaLightIntensity: Float = 0.65f,
    val areaLightWidth: Float = 2.4f,
    val hdriPreset: ThreeDHdriPreset = ThreeDHdriPreset.STUDIO_SOFTBOX,
    val hdriStrength: Float = 0.45f,
    val volumetricEnabled: Boolean = false,
    val volumetricDensity: Float = 0.45f,
    val volumetricColorArgb: Long = 0xFF38BDF8L,
    val shadowSoftness: Float = 0.60f,
) {
    fun clamped(): ThreeDAdvancedLightingConfig = copy(
        areaLightIntensity = areaLightIntensity.coerceIn(0f, 2f),
        areaLightWidth = areaLightWidth.coerceIn(0.6f, 6f),
        hdriStrength = hdriStrength.coerceIn(0f, 1.5f),
        volumetricDensity = volumetricDensity.coerceIn(0f, 1f),
        shadowSoftness = shadowSoftness.coerceIn(0f, 1f),
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("area", areaLightEnabled)
        put("areaI", areaLightIntensity.toDouble())
        put("areaW", areaLightWidth.toDouble())
        put("hdri", hdriPreset.id)
        put("hdriS", hdriStrength.toDouble())
        put("vol", volumetricEnabled)
        put("volD", volumetricDensity.toDouble())
        put("volC", volumetricColorArgb)
        put("shdS", shadowSoftness.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDAdvancedLightingConfig {
            if (obj == null) return ThreeDAdvancedLightingConfig()
            return ThreeDAdvancedLightingConfig(
                areaLightEnabled = obj.optBoolean("area", false),
                areaLightIntensity = obj.optDouble("areaI", 0.65).toFloat(),
                areaLightWidth = obj.optDouble("areaW", 2.4).toFloat(),
                hdriPreset = ThreeDHdriPreset.fromId(obj.optString("hdri")),
                hdriStrength = obj.optDouble("hdriS", 0.45).toFloat(),
                volumetricEnabled = obj.optBoolean("vol", false),
                volumetricDensity = obj.optDouble("volD", 0.45).toFloat(),
                volumetricColorArgb = obj.optLong("volC", 0xFF38BDF8L),
                shadowSoftness = obj.optDouble("shdS", 0.60).toFloat(),
            ).clamped()
        }
    }
}

// -----------------------------------------------------------------------------
// PART 2 · SECTION 4: MATERIAL & TEXTURE TOOLS (ALL 12 REQUIRED)
// -----------------------------------------------------------------------------

enum class ThreeDMaterialTool(val id: String, val label: String) {
    MATERIAL_EDITOR("material_editor", "Material Editor"),
    TEXTURE_EDITOR("texture_editor", "Texture Editor"),
    COLOR_PICKER("color_picker", "Color Picker"),
    METALLIC("metallic", "Metallic"),
    ROUGHNESS("roughness", "Roughness"),
    TRANSPARENCY("transparency", "Transparency"),
    NORMAL_MAP("normal_map", "Normal Map"),
    BUMP_MAP("bump_map", "Bump Map"),
    UV_MAPPING("uv_mapping", "UV Mapping"),
    TEXTURE_PAINTING("texture_painting", "Texture Painting"),
    PBR_MATERIALS("pbr_materials", "PBR Materials"),
    SHADER_EDITOR("shader_editor", "Shader Editor");
}

enum class ThreeDProceduralTexturePattern(val id: String, val label: String) {
    SOLID("solid", "Solid"),
    CHECKER("checker", "Checker"),
    BRICK("brick", "Brick"),
    WOOD_GRAIN("wood_grain", "Wood Grain"),
    MARBLE("marble", "Marble"),
    HEX_GRID("hex_grid", "Cyber Hex"),
    FABRIC_WEAVE("fabric_weave", "Fabric Weave"),
    PAINTED_STROKES("painted_strokes", "Hand Painted");

    companion object {
        fun fromId(id: String?): ThreeDProceduralTexturePattern =
            entries.firstOrNull { it.id == id } ?: SOLID
    }
}

enum class ThreeDPbrPreset(
    val id: String,
    val label: String,
    val metallic: Float,
    val roughness: Float,
    val transparency: Float,
    val baseColorArgb: Long,
) {
    PLASTIC_TOON("plastic_toon", "Toon Plastic", 0.12f, 0.35f, 0f, 0xFF2979FFL),
    BRUSHED_GOLD("brushed_gold", "Brushed Gold", 0.92f, 0.24f, 0f, 0xFFF5C542L),
    CHROME_MIRROR("chrome_mirror", "Chrome Mirror", 0.98f, 0.08f, 0f, 0xFFE2E8F0L),
    CLAY_MATTE("clay_matte", "Sculpt Clay", 0.02f, 0.92f, 0f, 0xFFD97706L),
    FROSTED_GLASS("frosted_glass", "Frosted Glass", 0.15f, 0.18f, 0.58f, 0xFF38BDF8L),
    EMISSIVE_NEON("emissive_neon", "Neon Cyber", 0.45f, 0.15f, 0f, 0xFF00E5FFL);

    companion object {
        fun fromId(id: String?): ThreeDPbrPreset =
            entries.firstOrNull { it.id == id } ?: PLASTIC_TOON
    }
}

enum class ThreeDShaderNodeMode(val id: String, val label: String) {
    PBR_STANDARD("pbr_standard", "PBR Principled"),
    TOON_CEL("toon_cel", "Toon Cel Shader"),
    HOLOGRAM_SCAN("hologram_scan", "Hologram Scan"),
    WIREFRAME_GLOW("wireframe_glow", "Neon Wireframe"),
    XRAY_FRESNEL("xray_fresnel", "X-Ray Fresnel");

    companion object {
        fun fromId(id: String?): ThreeDShaderNodeMode =
            entries.firstOrNull { it.id == id } ?: PBR_STANDARD
    }
}

data class ThreeDMaterialSurfaceConfig(
    val metallic: Float = 0.22f,
    val roughness: Float = 0.45f,
    val transparency: Float = 0f,
    val normalMapStrength: Float = 0f,
    val bumpMapStrength: Float = 0f,
    val uvScaleX: Float = 1.0f,
    val uvScaleY: Float = 1.0f,
    val uvOffsetX: Float = 0f,
    val uvOffsetY: Float = 0f,
    val texturePattern: ThreeDProceduralTexturePattern = ThreeDProceduralTexturePattern.SOLID,
    val paintBrushColorArgb: Long = 0xFFF5C542L,
    val paintStrokesCount: Int = 0,
    val pbrPreset: ThreeDPbrPreset = ThreeDPbrPreset.PLASTIC_TOON,
    val shaderMode: ThreeDShaderNodeMode = ThreeDShaderNodeMode.PBR_STANDARD,
) {
    val hasCustomShading: Boolean
        get() = texturePattern != ThreeDProceduralTexturePattern.SOLID ||
            normalMapStrength > 0.02f ||
            bumpMapStrength > 0.02f ||
            paintStrokesCount > 0 ||
            shaderMode != ThreeDShaderNodeMode.PBR_STANDARD ||
            transparency > 0.02f

    fun clamped(): ThreeDMaterialSurfaceConfig = copy(
        metallic = metallic.coerceIn(0f, 1f),
        roughness = roughness.coerceIn(0.05f, 1f),
        transparency = transparency.coerceIn(0f, 0.85f),
        normalMapStrength = normalMapStrength.coerceIn(0f, 1f),
        bumpMapStrength = bumpMapStrength.coerceIn(0f, 1f),
        uvScaleX = uvScaleX.coerceIn(0.25f, 4.0f),
        uvScaleY = uvScaleY.coerceIn(0.25f, 4.0f),
        uvOffsetX = uvOffsetX.coerceIn(-1f, 1f),
        uvOffsetY = uvOffsetY.coerceIn(-1f, 1f),
        paintStrokesCount = paintStrokesCount.coerceIn(0, 32),
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("met", metallic.toDouble()); put("rgh", roughness.toDouble()); put("trn", transparency.toDouble())
        put("nrm", normalMapStrength.toDouble()); put("bmp", bumpMapStrength.toDouble())
        put("uvX", uvScaleX.toDouble()); put("uvY", uvScaleY.toDouble())
        put("uoX", uvOffsetX.toDouble()); put("uoY", uvOffsetY.toDouble())
        put("pat", texturePattern.id); put("pCol", paintBrushColorArgb); put("pCnt", paintStrokesCount)
        put("pbr", pbrPreset.id); put("shd", shaderMode.id)
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDMaterialSurfaceConfig {
            if (obj == null) return ThreeDMaterialSurfaceConfig()
            return ThreeDMaterialSurfaceConfig(
                metallic = obj.optDouble("met", 0.22).toFloat(),
                roughness = obj.optDouble("rgh", 0.45).toFloat(),
                transparency = obj.optDouble("trn", 0.0).toFloat(),
                normalMapStrength = obj.optDouble("nrm", 0.0).toFloat(),
                bumpMapStrength = obj.optDouble("bmp", 0.0).toFloat(),
                uvScaleX = obj.optDouble("uvX", 1.0).toFloat(),
                uvScaleY = obj.optDouble("uvY", 1.0).toFloat(),
                uvOffsetX = obj.optDouble("uoX", 0.0).toFloat(),
                uvOffsetY = obj.optDouble("uoY", 0.0).toFloat(),
                texturePattern = ThreeDProceduralTexturePattern.fromId(obj.optString("pat")),
                paintBrushColorArgb = obj.optLong("pCol", 0xFFF5C542L),
                paintStrokesCount = obj.optInt("pCnt", 0),
                pbrPreset = ThreeDPbrPreset.fromId(obj.optString("pbr")),
                shaderMode = ThreeDShaderNodeMode.fromId(obj.optString("shd")),
            ).clamped()
        }
    }
}

// -----------------------------------------------------------------------------
// PART 2 · SECTION 5: ENVIRONMENT & WORLD TOOLS (ALL 10 REQUIRED)
// -----------------------------------------------------------------------------

enum class ThreeDWorldTool(val id: String, val label: String) {
    SKY_CREATOR("sky_creator", "Sky Creator"),
    TERRAIN_CREATOR("terrain_creator", "Terrain Creator"),
    GRASS("grass", "Grass"),
    TREES("trees", "Trees"),
    MOUNTAINS("mountains", "Mountains"),
    WATER("water", "Water"),
    CLOUDS("clouds", "Clouds"),
    BUILDINGS("buildings", "Buildings"),
    ROADS("roads", "Roads"),
    ENVIRONMENT_LIGHTING("environment_lighting", "Environment Lighting");
}

enum class ThreeDSkyTimePreset(
    val id: String,
    val label: String,
    val topArgb: Long,
    val horizonArgb: Long,
) {
    SUNRISE("sunrise", "Sunrise", 0xFF1E3A8AL, 0xFFFF9E6DL),
    NOON("noon", "Clear Noon", 0xFF0284C7L, 0xFFBAE6FDL),
    GOLDEN_HOUR("golden_hour", "Golden Hour", 0xFF312E81L, 0xFFF59E0BL),
    TWILIGHT("twilight", "Twilight", 0xFF0F172AL, 0xFF6D28D9L),
    MIDNIGHT_STARS("midnight_stars", "Midnight Stars", 0xFF040814L, 0xFF1E293BL);

    companion object {
        fun fromId(id: String?): ThreeDSkyTimePreset =
            entries.firstOrNull { it.id == id } ?: TWILIGHT
    }
}

data class ThreeDWorldConfig(
    val customSkyEnabled: Boolean = false,
    val skyPreset: ThreeDSkyTimePreset = ThreeDSkyTimePreset.TWILIGHT,
    val terrainEnabled: Boolean = false,
    val terrainHeight: Float = 0.45f,
    val grassDensity: Int = 0,
    val treeCount: Int = 0,
    val mountainHeight: Float = 0f,
    val waterEnabled: Boolean = false,
    val waterLevel: Float = 0.08f,
    val cloudDensity: Int = 0,
    val buildingCount: Int = 0,
    val roadEnabled: Boolean = false,
    val envLightStrength: Float = 0.65f,
) {
    val hasWorldElements: Boolean
        get() = customSkyEnabled || terrainEnabled || grassDensity > 0 || treeCount > 0 ||
            mountainHeight > 0.05f || waterEnabled || cloudDensity > 0 || buildingCount > 0 || roadEnabled

    fun clamped(): ThreeDWorldConfig = copy(
        terrainHeight = terrainHeight.coerceIn(0f, 1.5f),
        grassDensity = grassDensity.coerceIn(0, 24),
        treeCount = treeCount.coerceIn(0, 12),
        mountainHeight = mountainHeight.coerceIn(0f, 2.5f),
        waterLevel = waterLevel.coerceIn(0f, 0.8f),
        cloudDensity = cloudDensity.coerceIn(0, 10),
        buildingCount = buildingCount.coerceIn(0, 10),
        envLightStrength = envLightStrength.coerceIn(0.1f, 2.0f),
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("skyOn", customSkyEnabled); put("sky", skyPreset.id)
        put("ter", terrainEnabled); put("terH", terrainHeight.toDouble())
        put("grs", grassDensity); put("trs", treeCount); put("mnt", mountainHeight.toDouble())
        put("wat", waterEnabled); put("watL", waterLevel.toDouble())
        put("cld", cloudDensity); put("bld", buildingCount); put("rd", roadEnabled)
        put("envL", envLightStrength.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDWorldConfig {
            if (obj == null) return ThreeDWorldConfig()
            return ThreeDWorldConfig(
                customSkyEnabled = obj.optBoolean("skyOn", false),
                skyPreset = ThreeDSkyTimePreset.fromId(obj.optString("sky")),
                terrainEnabled = obj.optBoolean("ter", false),
                terrainHeight = obj.optDouble("terH", 0.45).toFloat(),
                grassDensity = obj.optInt("grs", 0),
                treeCount = obj.optInt("trs", 0),
                mountainHeight = obj.optDouble("mnt", 0.0).toFloat(),
                waterEnabled = obj.optBoolean("wat", false),
                waterLevel = obj.optDouble("watL", 0.08).toFloat(),
                cloudDensity = obj.optInt("cld", 0),
                buildingCount = obj.optInt("bld", 0),
                roadEnabled = obj.optBoolean("rd", false),
                envLightStrength = obj.optDouble("envL", 0.65).toFloat(),
            ).clamped()
        }
    }
}

// -----------------------------------------------------------------------------
// PART 2 · SECTION 6: VFX & PHYSICS SIMULATION TOOLS (ALL 13 REQUIRED)
// -----------------------------------------------------------------------------

enum class ThreeDVfxPhysicsTool(val id: String, val label: String) {
    PARTICLE_SYSTEM("particle_system", "Particle System"),
    FIRE_SIMULATION("fire_simulation", "Fire Simulation"),
    SMOKE_SIMULATION("smoke_simulation", "Smoke Simulation"),
    EXPLOSION_EFFECTS("explosion_effects", "Explosion Effects"),
    RAIN_EFFECTS("rain_effects", "Rain Effects"),
    SNOW_EFFECTS("snow_effects", "Snow Effects"),
    WATER_SIMULATION("water_simulation", "Water Simulation"),
    CLOTH_SIMULATION("cloth_simulation", "Cloth Simulation"),
    HAIR_SIMULATION("hair_simulation", "Hair Simulation"),
    PHYSICS_SIMULATION("physics_simulation", "Physics Simulation"),
    COLLISION_DETECTION("collision_detection", "Collision Detection"),
    RIGID_BODY("rigid_body", "Rigid Body"),
    SOFT_BODY("soft_body", "Soft Body");
}

enum class ThreeDPhysicsBodyType(val id: String, val label: String) {
    NONE("none", "Kinematic (Off)"),
    RIGID_BODY("rigid_body", "Rigid Body"),
    SOFT_BODY("soft_body", "Soft Body");

    companion object {
        fun fromId(id: String?): ThreeDPhysicsBodyType =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

data class ThreeDVfxPhysicsConfig(
    val particlesEnabled: Boolean = false,
    val particleDensity: Int = 28,
    val fireEnabled: Boolean = false,
    val fireIntensity: Float = 0.75f,
    val smokeEnabled: Boolean = false,
    val smokeOpacity: Float = 0.55f,
    val explosionEnabled: Boolean = false,
    val explosionTriggerMs: Long = 0L,
    val rainEnabled: Boolean = false,
    val rainIntensity: Float = 0.70f,
    val snowEnabled: Boolean = false,
    val snowIntensity: Float = 0.65f,
    val waterSimEnabled: Boolean = false,
    val clothSimEnabled: Boolean = false,
    val clothWindStrength: Float = 0.50f,
    val hairSimEnabled: Boolean = false,
    val hairBounce: Float = 0.55f,
    val physicsEnabled: Boolean = false,
    val gravity: Float = 9.8f,
    val collisionDetectionEnabled: Boolean = true,
    val floorBounce: Float = 0.55f,
    val bodyType: ThreeDPhysicsBodyType = ThreeDPhysicsBodyType.NONE,
    val softBodySquish: Float = 0.32f,
) {
    val hasActiveVisualVfx: Boolean
        get() = particlesEnabled || fireEnabled || smokeEnabled || explosionEnabled ||
            rainEnabled || snowEnabled || waterSimEnabled

    fun clamped(): ThreeDVfxPhysicsConfig = copy(
        particleDensity = particleDensity.coerceIn(6, 72),
        fireIntensity = fireIntensity.coerceIn(0.1f, 1.5f),
        smokeOpacity = smokeOpacity.coerceIn(0.1f, 1f),
        rainIntensity = rainIntensity.coerceIn(0.1f, 1.5f),
        snowIntensity = snowIntensity.coerceIn(0.1f, 1.5f),
        clothWindStrength = clothWindStrength.coerceIn(0f, 1.5f),
        hairBounce = hairBounce.coerceIn(0f, 1.5f),
        gravity = gravity.coerceIn(0f, 25f),
        floorBounce = floorBounce.coerceIn(0f, 0.95f),
        softBodySquish = softBodySquish.coerceIn(0f, 0.75f),
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("pt", particlesEnabled); put("ptD", particleDensity)
        put("fir", fireEnabled); put("firI", fireIntensity.toDouble())
        put("smk", smokeEnabled); put("smkO", smokeOpacity.toDouble())
        put("exp", explosionEnabled); put("expT", explosionTriggerMs)
        put("rn", rainEnabled); put("rnI", rainIntensity.toDouble())
        put("snw", snowEnabled); put("snwI", snowIntensity.toDouble())
        put("watS", waterSimEnabled)
        put("clt", clothSimEnabled); put("cltW", clothWindStrength.toDouble())
        put("hr", hairSimEnabled); put("hrB", hairBounce.toDouble())
        put("phy", physicsEnabled); put("grv", gravity.toDouble())
        put("col", collisionDetectionEnabled); put("bnc", floorBounce.toDouble())
        put("bdy", bodyType.id); put("sqh", softBodySquish.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDVfxPhysicsConfig {
            if (obj == null) return ThreeDVfxPhysicsConfig()
            return ThreeDVfxPhysicsConfig(
                particlesEnabled = obj.optBoolean("pt", false),
                particleDensity = obj.optInt("ptD", 28),
                fireEnabled = obj.optBoolean("fir", false),
                fireIntensity = obj.optDouble("firI", 0.75).toFloat(),
                smokeEnabled = obj.optBoolean("smk", false),
                smokeOpacity = obj.optDouble("smkO", 0.55).toFloat(),
                explosionEnabled = obj.optBoolean("exp", false),
                explosionTriggerMs = obj.optLong("expT", 0L),
                rainEnabled = obj.optBoolean("rn", false),
                rainIntensity = obj.optDouble("rnI", 0.70).toFloat(),
                snowEnabled = obj.optBoolean("snw", false),
                snowIntensity = obj.optDouble("snwI", 0.65).toFloat(),
                waterSimEnabled = obj.optBoolean("watS", false),
                clothSimEnabled = obj.optBoolean("clt", false),
                clothWindStrength = obj.optDouble("cltW", 0.50).toFloat(),
                hairSimEnabled = obj.optBoolean("hr", false),
                hairBounce = obj.optDouble("hrB", 0.55).toFloat(),
                physicsEnabled = obj.optBoolean("phy", false),
                gravity = obj.optDouble("grv", 9.8).toFloat(),
                collisionDetectionEnabled = obj.optBoolean("col", true),
                floorBounce = obj.optDouble("bnc", 0.55).toFloat(),
                bodyType = ThreeDPhysicsBodyType.fromId(obj.optString("bdy")),
                softBodySquish = obj.optDouble("sqh", 0.32).toFloat(),
            ).clamped()
        }
    }
}

// -----------------------------------------------------------------------------
// PART 2 · SECTION 7: 3D EDITING & TRANSFORM TOOLS (ALL 15 REQUIRED)
// -----------------------------------------------------------------------------

enum class ThreeDEditingTool(val id: String, val label: String) {
    MOVE("move", "Move"),
    ROTATE("rotate", "Rotate"),
    SCALE("scale", "Scale"),
    DUPLICATE("duplicate", "Duplicate"),
    DELETE("delete", "Delete"),
    SNAP("snap", "Snap"),
    ALIGN("align", "Align"),
    GROUP("group", "Group"),
    PARENT("parent", "Parent"),
    UNPARENT("unparent", "Unparent"),
    TRANSFORM("transform", "Transform"),
    LOCAL_AXIS("local_axis", "Local Axis"),
    WORLD_AXIS("world_axis", "World Axis"),
    OBJECT_LOCK("object_lock", "Object Lock"),
    OBJECT_VISIBILITY("object_visibility", "Object Visibility");
}

enum class ThreeDTransformSpace(val id: String, val label: String) {
    WORLD("world", "World Axis"),
    LOCAL("local", "Local Axis");

    companion object {
        fun fromId(id: String?): ThreeDTransformSpace =
            entries.firstOrNull { it.id == id } ?: WORLD
    }
}

enum class ThreeDAlignTarget(val id: String, val label: String) {
    CENTER_ORIGIN("center_origin", "Center Origin (0,0,0)"),
    FLOOR_GROUND("floor_ground", "Snap to Floor (Y=0)"),
    LEFT_STAGE("left_stage", "Align Left"),
    RIGHT_STAGE("right_stage", "Align Right"),
    FRONT_STAGE("front_stage", "Bring Forward");
}

data class ThreeDLayerHierarchyMeta(
    val parentLayerId: String? = null,
    val groupId: String? = null,
    val snapEnabled: Boolean = false,
    val snapGridStep: Float = 0.25f,
    val transformSpace: ThreeDTransformSpace = ThreeDTransformSpace.WORLD,
) {
    fun clamped(): ThreeDLayerHierarchyMeta = copy(
        snapGridStep = snapGridStep.coerceIn(0.05f, 1.0f),
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("par", parentLayerId ?: "")
        put("grp", groupId ?: "")
        put("snp", snapEnabled)
        put("stp", snapGridStep.toDouble())
        put("spc", transformSpace.id)
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDLayerHierarchyMeta {
            if (obj == null) return ThreeDLayerHierarchyMeta()
            return ThreeDLayerHierarchyMeta(
                parentLayerId = obj.optString("par", "").takeIf { it.isNotBlank() },
                groupId = obj.optString("grp", "").takeIf { it.isNotBlank() },
                snapEnabled = obj.optBoolean("snp", false),
                snapGridStep = obj.optDouble("stp", 0.25).toFloat(),
                transformSpace = ThreeDTransformSpace.fromId(obj.optString("spc")),
            ).clamped()
        }
    }
}
