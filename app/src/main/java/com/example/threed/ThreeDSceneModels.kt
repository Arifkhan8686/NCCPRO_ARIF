package com.example.threed

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

// -----------------------------------------------------------------------------
// PHASE 6: 3D SCENE BUILDER ENVIRONMENTS (12 Real 3D Scenes)
// -----------------------------------------------------------------------------

enum class ThreeDEnvironmentPreset(
    val id: String,
    val label: String,
    val skyTopArgb: Long,
    val skyBottomArgb: Long,
    val groundArgb: Long,
    val accentArgb: Long,
    val isGreenScreen: Boolean = false,
) {
    STUDIO(
        id = "studio",
        label = "Studio",
        skyTopArgb = 0xFF071024L,
        skyBottomArgb = 0xFF132448L,
        groundArgb = 0xFF101C36L,
        accentArgb = 0xFF2979FFL,
    ),
    VILLAGE(
        id = "village",
        label = "Village",
        skyTopArgb = 0xFF2662B4L,
        skyBottomArgb = 0xFF93C5FDL,
        groundArgb = 0xFF4D8B4FL,
        accentArgb = 0xFFD97706L,
    ),
    CITY(
        id = "city",
        label = "City",
        skyTopArgb = 0xFF0F1B3CL,
        skyBottomArgb = 0xFF36558FL,
        groundArgb = 0xFF2A3142L,
        accentArgb = 0xFFF5C542L,
    ),
    SCHOOL(
        id = "school",
        label = "School",
        skyTopArgb = 0xFF2B6CB0L,
        skyBottomArgb = 0xFF90CDF4L,
        groundArgb = 0xFF5D8A58L,
        accentArgb = 0xFFC53030L,
    ),
    CLASSROOM(
        id = "classroom",
        label = "Classroom",
        skyTopArgb = 0xFF2A364BL,
        skyBottomArgb = 0xFF4A5B74L,
        groundArgb = 0xFF8C6B4FL,
        accentArgb = 0xFF1B5E3AL,
    ),
    HOME(
        id = "home",
        label = "Home",
        skyTopArgb = 0xFF3C2F2FL,
        skyBottomArgb = 0xFF7B6458L,
        groundArgb = 0xFF9E7B56L,
        accentArgb = 0xFFD97706L,
    ),
    BEDROOM(
        id = "bedroom",
        label = "Bedroom",
        skyTopArgb = 0xFF1F2448L,
        skyBottomArgb = 0xFF4C5286L,
        groundArgb = 0xFF7A6352L,
        accentArgb = 0xFF818CF8L,
    ),
    STREET(
        id = "street",
        label = "Street",
        skyTopArgb = 0xFF1E3A5FL,
        skyBottomArgb = 0xFF567EA8L,
        groundArgb = 0xFF374151L,
        accentArgb = 0xFFF5C542L,
    ),
    GARDEN(
        id = "garden",
        label = "Garden",
        skyTopArgb = 0xFF2F80EDL,
        skyBottomArgb = 0xFFA5D8FFL,
        groundArgb = 0xFF3D9146L,
        accentArgb = 0xFFEC4899L,
    ),
    MOUNTAIN(
        id = "mountain",
        label = "Mountain",
        skyTopArgb = 0xFF1A365DL,
        skyBottomArgb = 0xFF90B8E8L,
        groundArgb = 0xFF4C6854L,
        accentArgb = 0xFFE2E8F0L,
    ),
    FOREST(
        id = "forest",
        label = "Forest",
        skyTopArgb = 0xFF133A2BL,
        skyBottomArgb = 0xFF3E7B5BL,
        groundArgb = 0xFF2E5434L,
        accentArgb = 0xFF16A34AL,
    ),
    GREEN_SCREEN(
        id = "green_screen",
        label = "Green Screen",
        skyTopArgb = 0xFF00B140L,
        skyBottomArgb = 0xFF00B140L,
        groundArgb = 0xFF00B140L,
        accentArgb = 0xFF00B140L,
        isGreenScreen = true,
    );

    companion object {
        fun fromId(id: String?): ThreeDEnvironmentPreset =
            entries.firstOrNull { it.id == id } ?: STUDIO
    }
}

// -----------------------------------------------------------------------------
// PHASE 6 & 7: 3D OBJECTS & PROPS LIBRARY (22 True 3D Object & Prop Builders)
// -----------------------------------------------------------------------------

enum class ThreeDObjectType(
    val id: String,
    val label: String,
    val defaultPrimaryArgb: Long,
    val defaultAccentArgb: Long,
) {
    CUBE("cube", "Cube", 0xFF2979FFL, 0xFFF5C542L),
    SPHERE("sphere", "Sphere", 0xFF00E5FFL, 0xFFF5C542L),
    CYLINDER("cylinder", "Cylinder", 0xFF10B981L, 0xFFF5C542L),
    PLANE("plane", "Plane", 0xFF475569L, 0xFF38BDF8L),
    TEXT_3D("text_3d", "3D Text", 0xFFF5C542L, 0xFF2979FFL),
    CUSTOM_MODEL("custom_model", "Custom 3D Model", 0xFF38BDF8L, 0xFFF5C542L),
    FURNITURE("furniture", "Furniture", 0xFF8D5524L, 0xFFF5C542L),
    VEHICLE("vehicle", "Vehicle", 0xFFEF4444L, 0xFFE2E8F0L),
    TREE("tree", "Tree", 0xFF2E7D32L, 0xFF6D4C41L),
    BUILDING("building", "Building", 0xFF334155L, 0xFFF5C542L),
    CARTOON_PROP("cartoon_prop", "Cartoon Prop", 0xFFA855F7L, 0xFFF5C542L),
    CHAIR("chair", "Chair", 0xFF9A5B32L, 0xFFF5C542L),
    TABLE("table", "Table", 0xFF7C4D2BL, 0xFFCBD5E1L),
    HOUSE("house", "House", 0xFFF3E2C6L, 0xFFC84B31L),
    CAR("car", "Car", 0xFF2563EBL, 0xFFF5C542L),
    BIKE("bike", "Bike", 0xFFEF4444L, 0xFF38BDF8L),
    PHONE("phone", "Phone", 0xFF1E293BL, 0xFF00E5FFL),
    LAPTOP("laptop", "Laptop", 0xFF334155L, 0xFF38BDF8L),
    BALL("ball", "Ball", 0xFFF59E0BL, 0xFFFFFFFFL),
    DOOR("door", "Door", 0xFF784421L, 0xFFF5C542L),
    WINDOW("window", "Window", 0xFF64748BL, 0xFFBAE6FDL),
    ROAD("road", "Road", 0xFF2D3748L, 0xFFF5C542L);

    companion object {
        fun fromId(id: String?): ThreeDObjectType =
            entries.firstOrNull { it.id == id } ?: CUBE
    }
}

// -----------------------------------------------------------------------------
// PHASE 10: PROFESSIONAL 3D CAMERA KEYFRAMES
// -----------------------------------------------------------------------------

data class ThreeDCameraKeyframe(
    val timeMs: Long,
    val yawDeg: Float,
    val pitchDeg: Float,
    val rollDeg: Float = 0f,
    val zoomDistance: Float = 5.0f,
    val panX: Float = 0f,
    val panY: Float = 0f,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("t", timeMs)
        put("yaw", yawDeg.toDouble())
        put("pitch", pitchDeg.toDouble())
        put("roll", rollDeg.toDouble())
        put("zoom", zoomDistance.toDouble())
        put("px", panX.toDouble())
        put("py", panY.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDCameraKeyframe? {
            if (obj == null) return null
            return ThreeDCameraKeyframe(
                timeMs = obj.optLong("t", 0L).coerceAtLeast(0L),
                yawDeg = obj.optDouble("yaw", -18.0).toFloat(),
                pitchDeg = obj.optDouble("pitch", 14.0).toFloat(),
                rollDeg = obj.optDouble("roll", 0.0).toFloat(),
                zoomDistance = obj.optDouble("zoom", 5.0).toFloat().coerceIn(2.0f, 14.0f),
                panX = obj.optDouble("px", 0.0).toFloat().coerceIn(-5.0f, 5.0f),
                panY = obj.optDouble("py", 0.0).toFloat().coerceIn(-3.0f, 4.0f),
            )
        }

        fun interpolate(a: ThreeDCameraKeyframe, b: ThreeDCameraKeyframe, rawT: Float): ThreeDCameraKeyframe {
            val t = ThreeDTransform.smoothStep(rawT)
            fun mix(v0: Float, v1: Float): Float = v0 + (v1 - v0) * t
            return ThreeDCameraKeyframe(
                timeMs = (a.timeMs + ((b.timeMs - a.timeMs) * t)).toLong(),
                yawDeg = mix(a.yawDeg, b.yawDeg),
                pitchDeg = mix(a.pitchDeg, b.pitchDeg),
                rollDeg = mix(a.rollDeg, b.rollDeg),
                zoomDistance = mix(a.zoomDistance, b.zoomDistance),
                panX = mix(a.panX, b.panX),
                panY = mix(a.panY, b.panY),
            )
        }
    }
}

// -----------------------------------------------------------------------------
// PHASE 11: PROFESSIONAL 3D LIGHTING CONFIG
// -----------------------------------------------------------------------------

data class ThreeDLightingConfig(
    val directionalEnabled: Boolean = true,
    val directionalIntensity: Float = 0.85f,
    val directionalColorArgb: Long = 0xFFFFF8EEL,
    val pointLightEnabled: Boolean = false,
    val pointLightIntensity: Float = 0.80f,
    val pointLightColorArgb: Long = 0xFF38BDF8L,
    val pointLightPosX: Float = 1.8f,
    val pointLightPosY: Float = 2.4f,
    val pointLightPosZ: Float = 1.6f,
    val spotLightEnabled: Boolean = true,
    val spotLightIntensity: Float = 0.65f,
    val spotLightColorArgb: Long = 0xFFF5C542L,
    val spotConeAngleDeg: Float = 38f,
    val ambientIntensity: Float = 0.40f,
    val environmentLightStrength: Float = 0.45f,
    val brightness: Float = 1.0f,
    val shadowsEnabled: Boolean = true,
    val shadowOpacity: Float = 0.55f,
) {
    fun clamped(): ThreeDLightingConfig = copy(
        directionalIntensity = directionalIntensity.coerceIn(0f, 2.0f),
        pointLightIntensity = pointLightIntensity.coerceIn(0f, 2.0f),
        pointLightPosX = pointLightPosX.coerceIn(-4.5f, 4.5f),
        pointLightPosY = pointLightPosY.coerceIn(0.4f, 6.0f),
        pointLightPosZ = pointLightPosZ.coerceIn(-4.5f, 4.5f),
        spotLightIntensity = spotLightIntensity.coerceIn(0f, 2.0f),
        spotConeAngleDeg = spotConeAngleDeg.coerceIn(15f, 80f),
        ambientIntensity = ambientIntensity.coerceIn(0f, 1.2f),
        environmentLightStrength = environmentLightStrength.coerceIn(0f, 1.2f),
        brightness = brightness.coerceIn(0.4f, 1.8f),
        shadowOpacity = shadowOpacity.coerceIn(0f, 1.0f),
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("dirOn", directionalEnabled)
        put("dirInt", directionalIntensity.toDouble())
        put("dirCol", directionalColorArgb)
        put("ptOn", pointLightEnabled)
        put("ptInt", pointLightIntensity.toDouble())
        put("ptCol", pointLightColorArgb)
        put("ptX", pointLightPosX.toDouble())
        put("ptY", pointLightPosY.toDouble())
        put("ptZ", pointLightPosZ.toDouble())
        put("spOn", spotLightEnabled)
        put("spInt", spotLightIntensity.toDouble())
        put("spCol", spotLightColorArgb)
        put("spAng", spotConeAngleDeg.toDouble())
        put("amb", ambientIntensity.toDouble())
        put("env", environmentLightStrength.toDouble())
        put("brt", brightness.toDouble())
        put("shd", shadowsEnabled)
        put("shdOp", shadowOpacity.toDouble())
    }

    companion object {
        fun fromPreset(preset: ThreeDLightingPreset): ThreeDLightingConfig = when (preset) {
            ThreeDLightingPreset.DAYLIGHT -> ThreeDLightingConfig(
                directionalEnabled = true,
                directionalIntensity = 0.95f,
                directionalColorArgb = 0xFFFFFAF0L,
                pointLightEnabled = false,
                spotLightEnabled = false,
                ambientIntensity = 0.50f,
                environmentLightStrength = 0.55f,
                brightness = 1.05f,
                shadowsEnabled = true,
                shadowOpacity = 0.42f,
            )
            ThreeDLightingPreset.SUNSET -> ThreeDLightingConfig(
                directionalEnabled = true,
                directionalIntensity = 0.92f,
                directionalColorArgb = 0xFFFFAE62L,
                pointLightEnabled = true,
                pointLightIntensity = 0.55f,
                pointLightColorArgb = 0xFFFFC95CL,
                spotLightEnabled = false,
                ambientIntensity = 0.34f,
                environmentLightStrength = 0.50f,
                brightness = 1.0f,
                shadowsEnabled = true,
                shadowOpacity = 0.52f,
            )
            ThreeDLightingPreset.SPOTLIGHT -> ThreeDLightingConfig(
                directionalEnabled = true,
                directionalIntensity = 0.72f,
                directionalColorArgb = 0xFFF2F5FFL,
                pointLightEnabled = false,
                spotLightEnabled = true,
                spotLightIntensity = 0.85f,
                spotLightColorArgb = 0xFFF5C542L,
                ambientIntensity = 0.28f,
                environmentLightStrength = 0.42f,
                brightness = 1.0f,
                shadowsEnabled = true,
                shadowOpacity = 0.62f,
            )
            ThreeDLightingPreset.STUDIO -> ThreeDLightingConfig(
                directionalEnabled = true,
                directionalIntensity = 0.88f,
                directionalColorArgb = 0xFFFAFCFFL,
                pointLightEnabled = true,
                pointLightIntensity = 0.62f,
                pointLightColorArgb = 0xFF38BDF8L,
                pointLightPosX = -2.2f,
                pointLightPosY = 2.6f,
                pointLightPosZ = 2.0f,
                spotLightEnabled = true,
                spotLightIntensity = 0.55f,
                spotLightColorArgb = 0xFFF5C542L,
                ambientIntensity = 0.48f,
                environmentLightStrength = 0.55f,
                brightness = 1.06f,
                shadowsEnabled = true,
                shadowOpacity = 0.45f,
            )
            ThreeDLightingPreset.NIGHT -> ThreeDLightingConfig(
                directionalEnabled = true,
                directionalIntensity = 0.46f,
                directionalColorArgb = 0xFF93C5FDL,
                pointLightEnabled = true,
                pointLightIntensity = 0.78f,
                pointLightColorArgb = 0xFF38BDF8L,
                pointLightPosX = 1.6f,
                pointLightPosY = 2.2f,
                pointLightPosZ = 1.8f,
                spotLightEnabled = false,
                ambientIntensity = 0.18f,
                environmentLightStrength = 0.30f,
                brightness = 0.86f,
                shadowsEnabled = true,
                shadowOpacity = 0.76f,
            )
        }

        fun fromJson(obj: JSONObject?): ThreeDLightingConfig {
            if (obj == null) return ThreeDLightingConfig()
            return ThreeDLightingConfig(
                directionalEnabled = obj.optBoolean("dirOn", true),
                directionalIntensity = obj.optDouble("dirInt", 0.85).toFloat(),
                directionalColorArgb = obj.optLong("dirCol", 0xFFFFF8EEL),
                pointLightEnabled = obj.optBoolean("ptOn", false),
                pointLightIntensity = obj.optDouble("ptInt", 0.80).toFloat(),
                pointLightColorArgb = obj.optLong("ptCol", 0xFF38BDF8L),
                pointLightPosX = obj.optDouble("ptX", 1.8).toFloat(),
                pointLightPosY = obj.optDouble("ptY", 2.4).toFloat(),
                pointLightPosZ = obj.optDouble("ptZ", 1.6).toFloat(),
                spotLightEnabled = obj.optBoolean("spOn", true),
                spotLightIntensity = obj.optDouble("spInt", 0.65).toFloat(),
                spotLightColorArgb = obj.optLong("spCol", 0xFFF5C542L),
                spotConeAngleDeg = obj.optDouble("spAng", 38.0).toFloat(),
                ambientIntensity = obj.optDouble("amb", 0.40).toFloat(),
                environmentLightStrength = obj.optDouble("env", 0.45).toFloat(),
                brightness = obj.optDouble("brt", 1.0).toFloat(),
                shadowsEnabled = obj.optBoolean("shd", true),
                shadowOpacity = obj.optDouble("shdOp", 0.55).toFloat(),
            ).clamped()
        }
    }
}

internal fun parseCameraKeyframesJson(arr: JSONArray?): List<ThreeDCameraKeyframe> {
    if (arr == null) return emptyList()
    return buildList {
        for (i in 0 until arr.length()) {
            ThreeDCameraKeyframe.fromJson(arr.optJSONObject(i))?.let { add(it) }
        }
    }.sortedBy { it.timeMs }
}

internal fun serializeCameraKeyframesJson(kfs: List<ThreeDCameraKeyframe>): JSONArray =
    JSONArray().apply { kfs.sortedBy { it.timeMs }.forEach { put(it.toJson()) } }

internal fun upsertCameraKeyframe(
    existing: List<ThreeDCameraKeyframe>,
    kf: ThreeDCameraKeyframe,
): List<ThreeDCameraKeyframe> {
    val clamped = kf.copy(timeMs = kf.timeMs.coerceAtLeast(0L))
    return (existing.filterNot { abs(it.timeMs - clamped.timeMs) <= 120L } + clamped)
        .sortedBy { it.timeMs }
}
