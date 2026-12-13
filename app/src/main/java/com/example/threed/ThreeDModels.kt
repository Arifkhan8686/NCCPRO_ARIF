package com.example.threed

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Lightweight 3D vector for transforms, mesh geometry, lighting, and camera projection.
 */
data class Vec3(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
) {
    operator fun plus(o: Vec3): Vec3 = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3): Vec3 = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float): Vec3 = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )

    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }

    companion object {
        fun lerp(a: Vec3, b: Vec3, t: Float): Vec3 {
            val c = t.coerceIn(0f, 1f)
            return Vec3(
                x = a.x + (b.x - a.x) * c,
                y = a.y + (b.y - a.y) * c,
                z = a.z + (b.z - a.z) * c,
            )
        }
    }
}

/**
 * Built-in 3D character/object presets plus external .glb/.gltf model import.
 */
enum class ThreeDModelPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val defaultPrimaryArgb: Long,
    val defaultAccentArgb: Long,
) {
    CYBER_BOT(
        id = "cyber_bot",
        label = "Cyber Hero",
        subtitle = "Articulated 3D mech character",
        defaultPrimaryArgb = 0xFF2979FFL,
        defaultAccentArgb = 0xFFF5C542L,
    ),
    STYLIZED_AVATAR(
        id = "stylized_avatar",
        label = "Studio Avatar",
        subtitle = "3D creator character rig",
        defaultPrimaryArgb = 0xFF1E3A8AL,
        defaultAccentArgb = 0xFF00E5FFL,
    ),
    HOVER_DRONE(
        id = "hover_drone",
        label = "Cinema Drone",
        subtitle = "3D aerial quad-rotor prop",
        defaultPrimaryArgb = 0xFF334155L,
        defaultAccentArgb = 0xFFF5C542L,
    ),
    PRISM_TROPHY(
        id = "prism_trophy",
        label = "Gold Crystal",
        subtitle = "Faceted 3D emblem & rings",
        defaultPrimaryArgb = 0xFFF5C542L,
        defaultAccentArgb = 0xFF00E5FFL,
    ),
    CUSTOM_GLTF(
        id = "custom_gltf",
        label = "Imported .GLB/.GLTF",
        subtitle = "Custom 3D mesh with safe fallback",
        defaultPrimaryArgb = 0xFF38BDF8L,
        defaultAccentArgb = 0xFFF5C542L,
    );

    companion object {
        val builtInPresets: List<ThreeDModelPreset> = listOf(
            CYBER_BOT,
            STYLIZED_AVATAR,
            HOVER_DRONE,
            PRISM_TROPHY,
        )

        fun fromId(id: String): ThreeDModelPreset =
            entries.firstOrNull { it.id == id } ?: CYBER_BOT
    }
}

/**
 * Procedural 3D animation actions driven smoothly over timeline playback.
 */
enum class ThreeDActionPreset(
    val id: String,
    val label: String,
) {
    IDLE("idle", "Idle"),
    WALK("walk", "Walk"),
    WAVE("wave", "Wave"),
    JUMP("jump", "Jump"),
    DANCE("dance", "Dance");

    companion object {
        fun fromId(id: String): ThreeDActionPreset =
            entries.firstOrNull { it.id == id } ?: IDLE
    }
}

/**
 * 3D stage lighting presets controlling directional light, rim glow, and sky ambience.
 */
enum class ThreeDLightingPreset(
    val id: String,
    val label: String,
    val skyTopArgb: Long,
    val skyBottomArgb: Long,
    val lightDir: Vec3,
    val lightColorRgb: Triple<Float, Float, Float>,
    val ambientStrength: Float,
    val rimColorRgb: Triple<Float, Float, Float>,
    val gridColorArgb: Long,
) {
    DAYLIGHT(
        id = "daylight",
        label = "Daylight",
        skyTopArgb = 0xFF1A3A6EL,
        skyBottomArgb = 0xFF5FA8E8L,
        lightDir = Vec3(0.55f, 0.85f, 0.45f),
        lightColorRgb = Triple(1.0f, 0.98f, 0.94f),
        ambientStrength = 0.42f,
        rimColorRgb = Triple(0.55f, 0.82f, 1.0f),
        gridColorArgb = 0x55FFFFFFL,
    ),
    SUNSET(
        id = "sunset",
        label = "Sunset",
        skyTopArgb = 0xFF1A1038L,
        skyBottomArgb = 0xFFD96B38L,
        lightDir = Vec3(-0.78f, 0.35f, 0.52f),
        lightColorRgb = Triple(1.0f, 0.68f, 0.38f),
        ambientStrength = 0.30f,
        rimColorRgb = Triple(1.0f, 0.80f, 0.35f),
        gridColorArgb = 0x55F5C542L,
    ),
    SPOTLIGHT(
        id = "spotlight",
        label = "Spotlight",
        skyTopArgb = 0xFF050A18L,
        skyBottomArgb = 0xFF0E1D3BL,
        lightDir = Vec3(0.25f, 0.95f, 0.65f),
        lightColorRgb = Triple(0.95f, 0.96f, 1.0f),
        ambientStrength = 0.22f,
        rimColorRgb = Triple(0.18f, 0.72f, 1.0f),
        gridColorArgb = 0x552979FFL,
    );

    companion object {
        fun fromId(id: String): ThreeDLightingPreset =
            entries.firstOrNull { it.id == id } ?: SPOTLIGHT
    }
}

/**
 * 3D camera behavior modes.
 */
enum class ThreeDCameraMode(
    val id: String,
    val label: String,
) {
    ORBIT("orbit", "Orbit"),
    ZOOM("zoom", "Zoom"),
    FOLLOW("follow", "Follow");

    companion object {
        fun fromId(id: String): ThreeDCameraMode =
            entries.firstOrNull { it.id == id } ?: ORBIT
    }
}

/**
 * Full 9-DOF 3D transform: Position (X, Y, Z), Rotation degrees (X, Y, Z), and Scale (X, Y, Z).
 */
data class ThreeDTransform(
    val posX: Float = 0f,
    val posY: Float = 0f,
    val posZ: Float = 0f,
    val rotX: Float = 0f,
    val rotY: Float = 0f,
    val rotZ: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val scaleZ: Float = 1f,
) {
    fun clamped(): ThreeDTransform = copy(
        posX = posX.coerceIn(-3.5f, 3.5f),
        posY = posY.coerceIn(-2.5f, 3.0f),
        posZ = posZ.coerceIn(-3.5f, 3.5f),
        rotX = rotX.coerceIn(-180f, 180f),
        rotY = rotY.coerceIn(-180f, 180f),
        rotZ = rotZ.coerceIn(-180f, 180f),
        scaleX = scaleX.coerceIn(0.25f, 2.5f),
        scaleY = scaleY.coerceIn(0.25f, 2.5f),
        scaleZ = scaleZ.coerceIn(0.25f, 2.5f),
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("px", posX.toDouble())
        put("py", posY.toDouble())
        put("pz", posZ.toDouble())
        put("rx", rotX.toDouble())
        put("ry", rotY.toDouble())
        put("rz", rotZ.toDouble())
        put("sx", scaleX.toDouble())
        put("sy", scaleY.toDouble())
        put("sz", scaleZ.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDTransform {
            if (obj == null) return ThreeDTransform()
            return ThreeDTransform(
                posX = obj.optDouble("px", 0.0).toFloat(),
                posY = obj.optDouble("py", 0.0).toFloat(),
                posZ = obj.optDouble("pz", 0.0).toFloat(),
                rotX = obj.optDouble("rx", 0.0).toFloat(),
                rotY = obj.optDouble("ry", 0.0).toFloat(),
                rotZ = obj.optDouble("rz", 0.0).toFloat(),
                scaleX = obj.optDouble("sx", 1.0).toFloat(),
                scaleY = obj.optDouble("sy", 1.0).toFloat(),
                scaleZ = obj.optDouble("sz", 1.0).toFloat(),
            ).clamped()
        }

        fun smoothStep(t: Float): Float {
            val c = t.coerceIn(0f, 1f)
            return c * c * (3f - 2f * c)
        }

        fun interpolate(a: ThreeDTransform, b: ThreeDTransform, rawT: Float): ThreeDTransform {
            val t = smoothStep(rawT)
            fun mix(v0: Float, v1: Float): Float = v0 + (v1 - v0) * t
            return ThreeDTransform(
                posX = mix(a.posX, b.posX),
                posY = mix(a.posY, b.posY),
                posZ = mix(a.posZ, b.posZ),
                rotX = mix(a.rotX, b.rotX),
                rotY = mix(a.rotY, b.rotY),
                rotZ = mix(a.rotZ, b.rotZ),
                scaleX = mix(a.scaleX, b.scaleX),
                scaleY = mix(a.scaleY, b.scaleY),
                scaleZ = mix(a.scaleZ, b.scaleZ),
            )
        }
    }
}

/**
 * Single timeline keyframe capturing 3D transform and active preset action at [timeMs].
 */
data class ThreeDKeyframe(
    val timeMs: Long,
    val transform: ThreeDTransform,
    val action: ThreeDActionPreset = ThreeDActionPreset.IDLE,
)

/**
 * Camera and lighting configuration for the 3D stage.
 */
data class ThreeDSceneConfig(
    val cameraMode: ThreeDCameraMode = ThreeDCameraMode.ORBIT,
    val orbitYawDeg: Float = -24f,
    val orbitPitchDeg: Float = 18f,
    val zoomDistance: Float = 5.4f,
    val lightingPreset: ThreeDLightingPreset = ThreeDLightingPreset.SPOTLIGHT,
    val showStageGrid: Boolean = true,
    val showBackdrop: Boolean = false,
) {
    fun clamped(): ThreeDSceneConfig = copy(
        orbitYawDeg = ((orbitYawDeg + 540f) % 360f) - 180f,
        orbitPitchDeg = orbitPitchDeg.coerceIn(-25f, 70f),
        zoomDistance = zoomDistance.coerceIn(2.6f, 10.5f),
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("cameraMode", cameraMode.id)
        put("yaw", orbitYawDeg.toDouble())
        put("pitch", orbitPitchDeg.toDouble())
        put("zoom", zoomDistance.toDouble())
        put("lighting", lightingPreset.id)
        put("grid", showStageGrid)
        put("backdrop", showBackdrop)
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDSceneConfig {
            if (obj == null) return ThreeDSceneConfig()
            return ThreeDSceneConfig(
                cameraMode = ThreeDCameraMode.fromId(obj.optString("cameraMode", ThreeDCameraMode.ORBIT.id)),
                orbitYawDeg = obj.optDouble("yaw", -24.0).toFloat(),
                orbitPitchDeg = obj.optDouble("pitch", 18.0).toFloat(),
                zoomDistance = obj.optDouble("zoom", 5.4).toFloat(),
                lightingPreset = ThreeDLightingPreset.fromId(obj.optString("lighting", ThreeDLightingPreset.SPOTLIGHT.id)),
                showStageGrid = obj.optBoolean("grid", true),
                showBackdrop = obj.optBoolean("backdrop", false),
            ).clamped()
        }
    }
}

object ThreeDPalettes {
    val primarySwatches: List<Long> = listOf(
        0xFF2979FFL,
        0xFFF5C542L,
        0xFF00E5FFL,
        0xFF1E3A8AL,
        0xFFEF4444L,
        0xFF10B981L,
        0xFFA855F7L,
        0xFFE2E8F0L,
    )
    val accentSwatches: List<Long> = listOf(
        0xFFF5C542L,
        0xFF00E5FFL,
        0xFF2979FFL,
        0xFFFF6B6BL,
        0xFF34D399L,
        0xFFFFFFFFL,
    )
}

/**
 * Persistent 3D animation layer spec stored in Room (`TimelineTrackItemEntity.threeDPayload`)
 * and evaluated identically by ThreeDStudioScreen, VideoPreviewStage, and VideoRenderer.
 */
data class ThreeDLayerSpec(
    val layerId: String,
    val linkedTrackItemId: Long? = null,
    val label: String = "Cyber Hero 3D",
    val startMs: Long = 0L,
    val durationMs: Long = 8_000L,
    val zOrder: Int = 0,
    val modelPreset: ThreeDModelPreset = ThreeDModelPreset.CYBER_BOT,
    val customModelUri: String = "",
    val customModelName: String = "",
    val primaryColorArgb: Long = ThreeDModelPreset.CYBER_BOT.defaultPrimaryArgb,
    val accentColorArgb: Long = ThreeDModelPreset.CYBER_BOT.defaultAccentArgb,
    val baseTransform: ThreeDTransform = ThreeDTransform(),
    val action: ThreeDActionPreset = ThreeDActionPreset.IDLE,
    val keyframes: List<ThreeDKeyframe> = emptyList(),
    val sceneConfig: ThreeDSceneConfig = ThreeDSceneConfig(),
) {
    fun evaluateTransformAt(localTimeMs: Long): ThreeDTransform {
        if (keyframes.isEmpty()) return baseTransform
        val sorted = keyframes.sortedBy { it.timeMs }
        val t = localTimeMs.coerceAtLeast(0L)
        if (t <= sorted.first().timeMs) return sorted.first().transform
        if (t >= sorted.last().timeMs) return sorted.last().transform
        for (i in 0 until sorted.lastIndex) {
            val k0 = sorted[i]
            val k1 = sorted[i + 1]
            if (t in k0.timeMs..k1.timeMs) {
                val span = (k1.timeMs - k0.timeMs).coerceAtLeast(1L)
                val frac = (t - k0.timeMs).toFloat() / span.toFloat()
                return ThreeDTransform.interpolate(k0.transform, k1.transform, frac)
            }
        }
        return baseTransform
    }

    fun actionAt(localTimeMs: Long): ThreeDActionPreset {
        if (keyframes.isEmpty()) return action
        val sorted = keyframes.sortedBy { it.timeMs }
        val t = localTimeMs.coerceAtLeast(0L)
        return sorted.lastOrNull { it.timeMs <= t }?.action ?: sorted.first().action
    }

    fun withKeyframe(
        localTimeMs: Long,
        transform: ThreeDTransform = baseTransform,
        actionOverride: ThreeDActionPreset = action,
    ): ThreeDLayerSpec {
        val clampedTime = localTimeMs.coerceIn(0L, durationMs.coerceAtLeast(300L))
        val filtered = keyframes.filterNot { abs(it.timeMs - clampedTime) <= 120L }
        val updated = (filtered + ThreeDKeyframe(clampedTime, transform.clamped(), actionOverride))
            .sortedBy { it.timeMs }
        return copy(
            baseTransform = transform.clamped(),
            action = actionOverride,
            keyframes = updated,
        )
    }

    fun withoutKeyframeAt(timeMs: Long): ThreeDLayerSpec =
        copy(keyframes = keyframes.filterNot { abs(it.timeMs - timeMs) <= 120L })

    fun toJsonString(): String = JSONObject().apply {
        put("layerId", layerId)
        put("label", label)
        put("modelPreset", modelPreset.id)
        put("customModelUri", customModelUri)
        put("customModelName", customModelName)
        put("primaryColor", primaryColorArgb)
        put("accentColor", accentColorArgb)
        put("baseTransform", baseTransform.toJson())
        put("action", action.id)
        put("sceneConfig", sceneConfig.toJson())
        put(
            "keyframes",
            JSONArray().apply {
                keyframes.sortedBy { it.timeMs }.forEach { kf ->
                    put(
                        JSONObject().apply {
                            put("t", kf.timeMs)
                            put("action", kf.action.id)
                            put("xf", kf.transform.toJson())
                        }
                    )
                }
            }
        )
    }.toString()

    companion object {
        fun fromJsonString(
            json: String,
            linkedTrackItemId: Long? = null,
            startMs: Long = 0L,
            durationMs: Long = 8_000L,
            zOrderOverride: Int? = null,
        ): ThreeDLayerSpec? {
            if (json.isBlank()) return null
            return runCatching {
                val obj = JSONObject(json)
                val preset = ThreeDModelPreset.fromId(obj.optString("modelPreset", ThreeDModelPreset.CYBER_BOT.id))
                val kfArr = obj.optJSONArray("keyframes")
                val parsedKeyframes = buildList {
                    if (kfArr != null) {
                        for (i in 0 until kfArr.length()) {
                            val k = kfArr.optJSONObject(i) ?: continue
                            add(
                                ThreeDKeyframe(
                                    timeMs = k.optLong("t", 0L).coerceAtLeast(0L),
                                    transform = ThreeDTransform.fromJson(k.optJSONObject("xf")),
                                    action = ThreeDActionPreset.fromId(k.optString("action", ThreeDActionPreset.IDLE.id)),
                                )
                            )
                        }
                    }
                }.sortedBy { it.timeMs }

                ThreeDLayerSpec(
                    layerId = obj.optString("layerId", "threed_${System.nanoTime()}"),
                    linkedTrackItemId = linkedTrackItemId,
                    label = obj.optString("label", preset.label),
                    startMs = startMs,
                    durationMs = durationMs,
                    zOrder = zOrderOverride ?: 0,
                    modelPreset = preset,
                    customModelUri = obj.optString("customModelUri", ""),
                    customModelName = obj.optString("customModelName", ""),
                    primaryColorArgb = obj.optLong("primaryColor", preset.defaultPrimaryArgb),
                    accentColorArgb = obj.optLong("accentColor", preset.defaultAccentArgb),
                    baseTransform = ThreeDTransform.fromJson(obj.optJSONObject("baseTransform")),
                    action = ThreeDActionPreset.fromId(obj.optString("action", ThreeDActionPreset.IDLE.id)),
                    keyframes = parsedKeyframes,
                    sceneConfig = ThreeDSceneConfig.fromJson(obj.optJSONObject("sceneConfig")),
                )
            }.getOrNull()
        }

        fun createStarterScene(durationMs: Long): List<ThreeDLayerSpec> {
            val dur = durationMs.coerceIn(4_000L, 60_000L)
            val hero = ThreeDLayerSpec(
                layerId = "threed_hero_1",
                label = "Cyber Hero 3D",
                startMs = 0L,
                durationMs = dur,
                zOrder = 0,
                modelPreset = ThreeDModelPreset.CYBER_BOT,
                primaryColorArgb = ThreeDModelPreset.CYBER_BOT.defaultPrimaryArgb,
                accentColorArgb = ThreeDModelPreset.CYBER_BOT.defaultAccentArgb,
                baseTransform = ThreeDTransform(posX = 0f, posY = 0f, posZ = 0f, rotY = -12f),
                action = ThreeDActionPreset.WAVE,
                keyframes = listOf(
                    ThreeDKeyframe(
                        timeMs = 0L,
                        transform = ThreeDTransform(posX = -0.85f, posY = 0f, posZ = -0.35f, rotY = 22f),
                        action = ThreeDActionPreset.WALK,
                    ),
                    ThreeDKeyframe(
                        timeMs = (dur * 0.42f).toLong(),
                        transform = ThreeDTransform(posX = 0f, posY = 0f, posZ = 0f, rotY = 0f),
                        action = ThreeDActionPreset.WAVE,
                    ),
                    ThreeDKeyframe(
                        timeMs = (dur * 0.85f).toLong(),
                        transform = ThreeDTransform(posX = 0.25f, posY = 0f, posZ = 0.2f, rotY = -18f),
                        action = ThreeDActionPreset.DANCE,
                    ),
                ),
                sceneConfig = ThreeDSceneConfig(
                    cameraMode = ThreeDCameraMode.ORBIT,
                    orbitYawDeg = -20f,
                    orbitPitchDeg = 16f,
                    zoomDistance = 5.2f,
                    lightingPreset = ThreeDLightingPreset.SPOTLIGHT,
                    showStageGrid = true,
                    showBackdrop = false,
                ),
            )
            return listOf(hero)
        }
    }
}
