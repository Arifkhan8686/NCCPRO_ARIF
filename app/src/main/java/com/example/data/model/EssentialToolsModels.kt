package com.example.data.model

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.os.Build
import androidx.compose.ui.graphics.BlendMode
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Blend modes supported for OVL overlay layers in both live Compose preview and Media3 MP4 export.
 */
enum class OverlayBlendMode(
    val id: String,
    val label: String,
) {
    NORMAL("normal", "Normal"),
    SCREEN("screen", "Screen"),
    MULTIPLY("multiply", "Multiply"),
    OVERLAY("overlay", "Overlay"),
    ADD("add", "Add");

    fun toComposeBlendMode(): BlendMode = when (this) {
        NORMAL -> BlendMode.SrcOver
        SCREEN -> BlendMode.Screen
        MULTIPLY -> BlendMode.Multiply
        OVERLAY -> BlendMode.Overlay
        ADD -> BlendMode.Plus
    }

    fun applyToAndroidPaint(paint: Paint) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            paint.blendMode = when (this) {
                NORMAL -> android.graphics.BlendMode.SRC_OVER
                SCREEN -> android.graphics.BlendMode.SCREEN
                MULTIPLY -> android.graphics.BlendMode.MULTIPLY
                OVERLAY -> android.graphics.BlendMode.OVERLAY
                ADD -> android.graphics.BlendMode.PLUS
            }
        } else {
            paint.xfermode = when (this) {
                NORMAL -> null
                SCREEN -> PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                MULTIPLY -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                OVERLAY -> PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
                ADD -> PorterDuffXfermode(PorterDuff.Mode.ADD)
            }
        }
    }

    companion object {
        fun fromId(id: String?): OverlayBlendMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NORMAL
    }
}

/**
 * Interactive mask shapes applicable to both main video/photo clips and OVL overlay layers.
 * Includes Circle/Oval, Rectangle, Split/Linear, Mirror, Heart, Star, and Custom polygon masks.
 */
enum class MaskShape(
    val id: String,
    val label: String,
) {
    NONE("none", "None"),
    CIRCLE_OVAL("circle_oval", "Circle"),
    RECTANGLE("rectangle", "Rectangle"),
    SPLIT_LINEAR("split_linear", "Split / Linear"),
    MIRROR("mirror", "Mirror"),
    HEART("heart", "Heart"),
    STAR("star", "Star"),
    CUSTOM("custom", "Custom");

    companion object {
        fun fromId(id: String?): MaskShape =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

/**
 * Serializable mask configuration for a video clip or overlay layer.
 */
data class LayerMaskSpec(
    val shape: MaskShape = MaskShape.NONE,
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
    val widthFraction: Float = 0.68f,
    val heightFraction: Float = 0.68f,
    val rotationDeg: Float = 0f,
    val feather: Float = 0.10f,
    val inverted: Boolean = false,
    val opacity: Float = 1f,
    val trackingEnabled: Boolean = false,
    val animated: Boolean = false,
) {
    val isActive: Boolean
        get() = shape != MaskShape.NONE

    fun clamped(): LayerMaskSpec = copy(
        centerX = centerX.coerceIn(0.05f, 0.95f),
        centerY = centerY.coerceIn(0.05f, 0.95f),
        widthFraction = widthFraction.coerceIn(0.10f, 1.0f),
        heightFraction = heightFraction.coerceIn(0.10f, 1.0f),
        rotationDeg = rotationDeg.coerceIn(-180f, 180f),
        feather = feather.coerceIn(0f, 0.60f),
        opacity = opacity.coerceIn(0.05f, 1f),
    )

    fun toJsonString(): String {
        if (!isActive) return ""
        val c = clamped()
        return JSONObject().apply {
            put("shape", c.shape.id)
            put("cx", c.centerX.toDouble())
            put("cy", c.centerY.toDouble())
            put("w", c.widthFraction.toDouble())
            put("h", c.heightFraction.toDouble())
            put("rot", c.rotationDeg.toDouble())
            put("feather", c.feather.toDouble())
            put("inv", c.inverted)
            put("op", c.opacity.toDouble())
            put("track", c.trackingEnabled)
            put("anim", c.animated)
        }.toString()
    }

    companion object {
        val NONE = LayerMaskSpec(shape = MaskShape.NONE)

        fun fromJsonString(json: String?): LayerMaskSpec {
            if (json.isNullOrBlank()) return NONE
            return runCatching {
                val obj = JSONObject(json)
                LayerMaskSpec(
                    shape = MaskShape.fromId(obj.optString("shape", "none")),
                    centerX = obj.optDouble("cx", 0.5).toFloat(),
                    centerY = obj.optDouble("cy", 0.5).toFloat(),
                    widthFraction = obj.optDouble("w", 0.68).toFloat(),
                    heightFraction = obj.optDouble("h", 0.68).toFloat(),
                    rotationDeg = obj.optDouble("rot", 0.0).toFloat(),
                    feather = obj.optDouble("feather", 0.10).toFloat(),
                    inverted = obj.optBoolean("inv", false),
                    opacity = obj.optDouble("op", 1.0).toFloat(),
                    trackingEnabled = obj.optBoolean("track", false),
                    animated = obj.optBoolean("anim", false),
                ).clamped()
            }.getOrDefault(NONE)
        }
    }
}

/**
 * Easing curves for Diamond Keyframe interpolation & Custom Graph Editor.
 */
enum class KeyframeEasing(
    val id: String,
    val label: String,
) {
    SMOOTH("smooth", "Smooth"),
    EASE_IN("ease_in", "Ease In"),
    EASE_OUT("ease_out", "Ease Out"),
    LINEAR("linear", "Linear"),
    CUSTOM_BEZIER("custom", "Custom Graph");

    fun evaluate(tRaw: Float, controlP1Y: Float = 0.25f, controlP2Y: Float = 0.85f): Float {
        val t = tRaw.coerceIn(0f, 1f)
        return when (this) {
            LINEAR -> t
            SMOOTH -> t * t * (3f - 2f * t)
            EASE_IN -> t * t * t
            EASE_OUT -> 1f - (1f - t).pow(3)
            CUSTOM_BEZIER -> {
                val u = 1f - t
                // Cubic Bezier Y(t) with P0=0, P1=controlP1Y, P2=controlP2Y, P3=1
                (3f * u * u * t * controlP1Y + 3f * u * t * t * controlP2Y + t * t * t).coerceIn(0f, 1f)
            }
        }
    }

    companion object {
        fun fromId(id: String?): KeyframeEasing =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SMOOTH
    }
}

/**
 * Single diamond keyframe capturing Position X/Y, Scale, Rotation, Opacity, plus extended channels
 * (Volume, Mask Scale, Color Intensity, Speed) and Easing curve controls.
 */
data class TransformKeyframe(
    val timeOffsetMs: Long,
    val posX: Float = 0.5f,
    val posY: Float = 0.5f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val volume: Float = 1f,
    val maskScale: Float = 1f,
    val colorIntensity: Float = 1f,
    val speedFactor: Float = 1f,
    val easing: KeyframeEasing = KeyframeEasing.SMOOTH,
    val graphP1Y: Float = 0.20f,
    val graphP2Y: Float = 0.85f,
) {
    fun clamped(): TransformKeyframe = copy(
        timeOffsetMs = timeOffsetMs.coerceAtLeast(0L),
        posX = posX.coerceIn(0.05f, 0.95f),
        posY = posY.coerceIn(0.05f, 0.95f),
        scale = scale.coerceIn(0.20f, 3.0f),
        rotationDeg = rotationDeg.coerceIn(-360f, 360f),
        opacity = opacity.coerceIn(0f, 1f),
        volume = volume.coerceIn(0f, 2f),
        maskScale = maskScale.coerceIn(0.2f, 2f),
        colorIntensity = colorIntensity.coerceIn(0f, 1.5f),
        speedFactor = speedFactor.coerceIn(0.25f, 4f),
        graphP1Y = graphP1Y.coerceIn(0f, 1f),
        graphP2Y = graphP2Y.coerceIn(0f, 1f),
    )
}

/**
 * Evaluated transform at a given timeline timestamp after easing interpolation.
 */
data class EvaluatedTransform(
    val posX: Float,
    val posY: Float,
    val scale: Float,
    val rotationDeg: Float,
    val opacity: Float,
    val volume: Float = 1f,
    val maskScale: Float = 1f,
    val colorIntensity: Float = 1f,
    val speedFactor: Float = 1f,
)

/**
 * Timeline keyframe track supporting add/update, delete, prev/next jump, copy/paste, and easing interpolation.
 */
data class LayerKeyframeTrack(
    val keyframes: List<TransformKeyframe> = emptyList(),
) {
    val isEmpty: Boolean get() = keyframes.isEmpty()
    val size: Int get() = keyframes.size
    val sortedKeyframes: List<TransformKeyframe> get() = keyframes.sortedBy { it.timeOffsetMs }

    fun hasKeyframeNear(timeOffsetMs: Long, snapThresholdMs: Long = 120L): Boolean {
        return keyframes.any { abs(it.timeOffsetMs - timeOffsetMs) <= snapThresholdMs }
    }

    fun findNear(timeOffsetMs: Long, snapThresholdMs: Long = 140L): TransformKeyframe? {
        return keyframes.minByOrNull { abs(it.timeOffsetMs - timeOffsetMs) }
            ?.takeIf { abs(it.timeOffsetMs - timeOffsetMs) <= snapThresholdMs }
    }

    fun upsertAt(
        timeOffsetMs: Long,
        posX: Float,
        posY: Float,
        scale: Float,
        rotationDeg: Float,
        opacity: Float,
        volume: Float = 1f,
        maskScale: Float = 1f,
        colorIntensity: Float = 1f,
        speedFactor: Float = 1f,
        easing: KeyframeEasing = KeyframeEasing.SMOOTH,
        graphP1Y: Float = 0.20f,
        graphP2Y: Float = 0.85f,
        snapThresholdMs: Long = 100L,
    ): LayerKeyframeTrack {
        val safeTime = timeOffsetMs.coerceAtLeast(0L)
        val filtered = keyframes.filterNot { abs(it.timeOffsetMs - safeTime) <= snapThresholdMs }
        val next = (filtered + TransformKeyframe(
            timeOffsetMs = safeTime,
            posX = posX,
            posY = posY,
            scale = scale,
            rotationDeg = rotationDeg,
            opacity = opacity,
            volume = volume,
            maskScale = maskScale,
            colorIntensity = colorIntensity,
            speedFactor = speedFactor,
            easing = easing,
            graphP1Y = graphP1Y,
            graphP2Y = graphP2Y,
        ).clamped()).sortedBy { it.timeOffsetMs }
        return LayerKeyframeTrack(next)
    }

    fun deleteNear(timeOffsetMs: Long, snapThresholdMs: Long = 150L): LayerKeyframeTrack {
        val target = keyframes.minByOrNull { abs(it.timeOffsetMs - timeOffsetMs) } ?: return this
        if (abs(target.timeOffsetMs - timeOffsetMs) > snapThresholdMs) return this
        return LayerKeyframeTrack(keyframes.filterNot { it.timeOffsetMs == target.timeOffsetMs })
    }

    fun deleteExact(timeOffsetMs: Long): LayerKeyframeTrack {
        return LayerKeyframeTrack(keyframes.filterNot { it.timeOffsetMs == timeOffsetMs })
    }

    fun previousKeyframeTime(currentOffsetMs: Long, toleranceMs: Long = 80L): Long? {
        return sortedKeyframes.lastOrNull { it.timeOffsetMs < currentOffsetMs - toleranceMs }?.timeOffsetMs
    }

    fun nextKeyframeTime(currentOffsetMs: Long, toleranceMs: Long = 80L): Long? {
        return sortedKeyframes.firstOrNull { it.timeOffsetMs > currentOffsetMs + toleranceMs }?.timeOffsetMs
    }

    fun evaluateAt(
        timeOffsetMs: Long,
        fallbackPosX: Float = 0.5f,
        fallbackPosY: Float = 0.5f,
        fallbackScale: Float = 1f,
        fallbackRotationDeg: Float = 0f,
        fallbackOpacity: Float = 1f,
    ): EvaluatedTransform {
        val sorted = sortedKeyframes
        if (sorted.isEmpty()) {
            return EvaluatedTransform(
                posX = fallbackPosX,
                posY = fallbackPosY,
                scale = fallbackScale,
                rotationDeg = fallbackRotationDeg,
                opacity = fallbackOpacity,
            )
        }
        val t = timeOffsetMs.coerceAtLeast(0L)
        if (t <= sorted.first().timeOffsetMs) {
            val k = sorted.first()
            return EvaluatedTransform(k.posX, k.posY, k.scale, k.rotationDeg, k.opacity, k.volume, k.maskScale, k.colorIntensity, k.speedFactor)
        }
        if (t >= sorted.last().timeOffsetMs) {
            val k = sorted.last()
            return EvaluatedTransform(k.posX, k.posY, k.scale, k.rotationDeg, k.opacity, k.volume, k.maskScale, k.colorIntensity, k.speedFactor)
        }
        for (i in 0 until sorted.lastIndex) {
            val a = sorted[i]
            val b = sorted[i + 1]
            if (t in a.timeOffsetMs..b.timeOffsetMs) {
                val span = (b.timeOffsetMs - a.timeOffsetMs).coerceAtLeast(1L).toFloat()
                val raw = ((t - a.timeOffsetMs).toFloat() / span).coerceIn(0f, 1f)
                val eased = a.easing.evaluate(raw, a.graphP1Y, a.graphP2Y)
                return EvaluatedTransform(
                    posX = lerp(a.posX, b.posX, eased),
                    posY = lerp(a.posY, b.posY, eased),
                    scale = lerp(a.scale, b.scale, eased),
                    rotationDeg = lerp(a.rotationDeg, b.rotationDeg, eased),
                    opacity = lerp(a.opacity, b.opacity, eased),
                    volume = lerp(a.volume, b.volume, eased),
                    maskScale = lerp(a.maskScale, b.maskScale, eased),
                    colorIntensity = lerp(a.colorIntensity, b.colorIntensity, eased),
                    speedFactor = lerp(a.speedFactor, b.speedFactor, eased),
                )
            }
        }
        val last = sorted.last()
        return EvaluatedTransform(last.posX, last.posY, last.scale, last.rotationDeg, last.opacity, last.volume, last.maskScale, last.colorIntensity, last.speedFactor)
    }

    fun toJsonString(): String {
        if (keyframes.isEmpty()) return ""
        val arr = JSONArray()
        sortedKeyframes.forEach { kf ->
            arr.put(
                JSONObject().apply {
                    put("t", kf.timeOffsetMs)
                    put("x", kf.posX.toDouble())
                    put("y", kf.posY.toDouble())
                    put("s", kf.scale.toDouble())
                    put("r", kf.rotationDeg.toDouble())
                    put("o", kf.opacity.toDouble())
                    put("vol", kf.volume.toDouble())
                    put("ms", kf.maskScale.toDouble())
                    put("ci", kf.colorIntensity.toDouble())
                    put("spd", kf.speedFactor.toDouble())
                    put("ease", kf.easing.id)
                    put("p1y", kf.graphP1Y.toDouble())
                    put("p2y", kf.graphP2Y.toDouble())
                }
            )
        }
        return arr.toString()
    }

    companion object {
        val EMPTY = LayerKeyframeTrack(emptyList())

        private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

        fun fromJsonString(json: String?): LayerKeyframeTrack {
            if (json.isNullOrBlank()) return EMPTY
            return runCatching {
                val arr = JSONArray(json)
                val list = mutableListOf<TransformKeyframe>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        TransformKeyframe(
                            timeOffsetMs = obj.optLong("t", 0L),
                            posX = obj.optDouble("x", 0.5).toFloat(),
                            posY = obj.optDouble("y", 0.5).toFloat(),
                            scale = obj.optDouble("s", 1.0).toFloat(),
                            rotationDeg = obj.optDouble("r", 0.0).toFloat(),
                            opacity = obj.optDouble("o", 1.0).toFloat(),
                            volume = obj.optDouble("vol", 1.0).toFloat(),
                            maskScale = obj.optDouble("ms", 1.0).toFloat(),
                            colorIntensity = obj.optDouble("ci", 1.0).toFloat(),
                            speedFactor = obj.optDouble("spd", 1.0).toFloat(),
                            easing = KeyframeEasing.fromId(obj.optString("ease", "smooth")),
                            graphP1Y = obj.optDouble("p1y", 0.20).toFloat(),
                            graphP2Y = obj.optDouble("p2y", 0.85).toFloat(),
                        ).clamped()
                    )
                }
                LayerKeyframeTrack(list.sortedBy { it.timeOffsetMs })
            }.getOrDefault(EMPTY)
        }
    }
}

/**
 * Background removal modes: Auto AI Removal, Manual Eraser / Customized Cutout,
 * Green Screen, and Chroma Key color picker.
 */
enum class RemoveBgMode(
    val id: String,
    val label: String,
) {
    AUTO_AI("auto_ai", "Auto AI Remove"),
    MANUAL_ERASER("manual_eraser", "Manual Eraser"),
    GREEN_SCREEN("green_screen", "Green Screen"),
    CHROMA_KEY("chroma_key", "Chroma Key");

    companion object {
        fun fromId(id: String?): RemoveBgMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: AUTO_AI
    }
}

/**
 * Background replacement modes after removing the original backdrop.
 */
enum class RemoveBgReplaceMode(
    val id: String,
    val label: String,
) {
    TRANSPARENT("transparent", "Transparent"),
    BLUR("blur", "BG Blur"),
    SOLID_COLOR("solid_color", "Color / Studio"),
    IMAGE_REPLACE("image", "BG Image"),
    VIDEO_REPLACE("video", "BG Video");

    companion object {
        fun fromId(id: String?): RemoveBgReplaceMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: TRANSPARENT
    }
}

/**
 * Serializable Remove BG settings for a clip or overlay layer.
 */
data class RemoveBgConfig(
    val enabled: Boolean = false,
    val threshold: Float = 0.52f,
    val edgeFeather: Float = 0.25f,
    val previewOriginal: Boolean = false,
    val processedUri: String = "",
    val usedMlKit: Boolean = false,
    val mode: RemoveBgMode = RemoveBgMode.AUTO_AI,
    val chromaKeyHex: Long = 0xFF00B140L,
    val edgeDetection: Float = 0.55f,
    val hairRefinement: Float = 0.45f,
    val replaceMode: RemoveBgReplaceMode = RemoveBgReplaceMode.TRANSPARENT,
    val backgroundBlurRadius: Float = 0f,
    val backgroundColorHex: Long = 0xFF0A0C12L,
    val backgroundMediaUri: String = "",
    val subjectSelectionMode: String = "Auto Subject",
) {
    fun clamped(): RemoveBgConfig = copy(
        threshold = threshold.coerceIn(0.15f, 0.90f),
        edgeFeather = edgeFeather.coerceIn(0f, 1.0f),
        edgeDetection = edgeDetection.coerceIn(0f, 1.0f),
        hairRefinement = hairRefinement.coerceIn(0f, 1.0f),
        backgroundBlurRadius = backgroundBlurRadius.coerceIn(0f, 25f),
    )

    fun toJsonString(): String {
        if (!enabled && processedUri.isBlank()) return ""
        val c = clamped()
        return JSONObject().apply {
            put("enabled", c.enabled)
            put("threshold", c.threshold.toDouble())
            put("feather", c.edgeFeather.toDouble())
            put("previewOrig", c.previewOriginal)
            put("uri", c.processedUri)
            put("mlkit", c.usedMlKit)
            put("mode", c.mode.id)
            put("chroma", c.chromaKeyHex)
            put("edgeDet", c.edgeDetection.toDouble())
            put("hairRef", c.hairRefinement.toDouble())
            put("repMode", c.replaceMode.id)
            put("bgBlur", c.backgroundBlurRadius.toDouble())
            put("bgCol", c.backgroundColorHex)
            put("bgUri", c.backgroundMediaUri)
            put("subj", c.subjectSelectionMode)
        }.toString()
    }

    companion object {
        val OFF = RemoveBgConfig(enabled = false)

        fun fromJsonString(json: String?): RemoveBgConfig {
            if (json.isNullOrBlank()) return OFF
            return runCatching {
                val obj = JSONObject(json)
                RemoveBgConfig(
                    enabled = obj.optBoolean("enabled", false),
                    threshold = obj.optDouble("threshold", 0.52).toFloat(),
                    edgeFeather = obj.optDouble("feather", 0.25).toFloat(),
                    previewOriginal = obj.optBoolean("previewOrig", false),
                    processedUri = obj.optString("uri", ""),
                    usedMlKit = obj.optBoolean("mlkit", false),
                    mode = RemoveBgMode.fromId(obj.optString("mode", "auto_ai")),
                    chromaKeyHex = obj.optLong("chroma", 0xFF00B140L),
                    edgeDetection = obj.optDouble("edgeDet", 0.55).toFloat(),
                    hairRefinement = obj.optDouble("hairRef", 0.45).toFloat(),
                    replaceMode = RemoveBgReplaceMode.fromId(obj.optString("repMode", "transparent")),
                    backgroundBlurRadius = obj.optDouble("bgBlur", 0.0).toFloat(),
                    backgroundColorHex = obj.optLong("bgCol", 0xFF0A0C12L),
                    backgroundMediaUri = obj.optString("bgUri", ""),
                    subjectSelectionMode = obj.optString("subj", "Auto Subject"),
                ).clamped()
            }.getOrDefault(OFF)
        }
    }
}

/**
 * Shared Canvas mask rendering engine used by both live preview and Media3 export.
 * Supports Circle/Oval, Rectangle, Split/Linear, Mirror, Heart, Star, and Custom polygon masks,
 * with Center X/Y, Size, Rotation, Feather, Opacity, and Invert.
 */
object LayerMaskRenderer {

    /**
     * Builds the mask shape Path in local pixel coordinates [0..width, 0..height].
     */
    fun buildMaskPath(width: Float, height: Float, mask: LayerMaskSpec): Path {
        val path = Path()
        val cx = width * mask.centerX.coerceIn(0.05f, 0.95f)
        val cy = height * mask.centerY.coerceIn(0.05f, 0.95f)
        val rw = (width * mask.widthFraction.coerceIn(0.10f, 1.0f)) * 0.5f
        val rh = (height * mask.heightFraction.coerceIn(0.10f, 1.0f)) * 0.5f
        when (mask.shape) {
            MaskShape.NONE -> path.addRect(0f, 0f, width, height, Path.Direction.CW)
            MaskShape.RECTANGLE -> {
                val corner = min(rw, rh) * 0.14f
                path.addRoundRect(RectF(cx - rw, cy - rh, cx + rw, cy + rh), corner, corner, Path.Direction.CW)
            }
            MaskShape.CIRCLE_OVAL -> {
                path.addOval(RectF(cx - rw, cy - rh, cx + rw, cy + rh), Path.Direction.CW)
            }
            MaskShape.SPLIT_LINEAR -> {
                val diag = max(width, height) * 2.2f
                path.addRect(cx - diag, cy - diag, cx + diag, cy, Path.Direction.CW)
            }
            MaskShape.MIRROR -> {
                val band = rh.coerceAtLeast(height * 0.08f)
                val diag = max(width, height) * 2.2f
                path.addRect(cx - diag, cy - band, cx + diag, cy + band, Path.Direction.CW)
            }
            MaskShape.HEART -> {
                val topCurve = cy - rh * 0.35f
                path.moveTo(cx, cy + rh * 0.92f)
                path.cubicTo(cx - rw * 1.15f, cy + rh * 0.20f, cx - rw * 0.95f, cy - rh * 0.95f, cx, topCurve)
                path.cubicTo(cx + rw * 0.95f, cy - rh * 0.95f, cx + rw * 1.15f, cy + rh * 0.20f, cx, cy + rh * 0.92f)
                path.close()
            }
            MaskShape.STAR -> {
                val points = 5
                val innerRatio = 0.44f
                for (i in 0 until points * 2) {
                    val angle = -PI / 2.0 + i * PI / points
                    val rx = if (i % 2 == 0) rw else rw * innerRatio
                    val ry = if (i % 2 == 0) rh else rh * innerRatio
                    val px = cx + (cos(angle) * rx).toFloat()
                    val py = cy + (sin(angle) * ry).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
            MaskShape.CUSTOM -> {
                // Six-sided diamond/hexagon custom polygon frame
                val sides = 6
                for (i in 0 until sides) {
                    val angle = -PI / 2.0 + i * (2.0 * PI / sides)
                    val px = cx + (cos(angle) * rw).toFloat()
                    val py = cy + (sin(angle) * rh).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
        }
        if (abs(mask.rotationDeg) > 0.1f) {
            val matrix = android.graphics.Matrix()
            matrix.postRotate(mask.rotationDeg, cx, cy)
            path.transform(matrix)
        }
        return path
    }

    /**
     * Applies an alpha mask onto an active offscreen layer (e.g. an OVL overlay bitmap drawn inside saveLayer).
     * Keeps pixels inside the mask (or outside when [LayerMaskSpec.inverted] is true) with optional soft feather.
     */
    fun applyAlphaMaskToLayer(
        canvas: Canvas,
        width: Float,
        height: Float,
        mask: LayerMaskSpec,
    ) {
        if (!mask.isActive || width <= 1f || height <= 1f) return
        val path = buildMaskPath(width, height, mask)
        val featherPx = (min(width, height) * 0.14f * mask.feather.coerceIn(0f, 0.60f))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = (mask.opacity.coerceIn(0.05f, 1f) * 255f).toInt()
            style = Paint.Style.FILL
            xfermode = PorterDuffXfermode(
                if (mask.inverted) PorterDuff.Mode.DST_OUT else PorterDuff.Mode.DST_IN
            )
            if (featherPx >= 1.5f) {
                maskFilter = BlurMaskFilter(featherPx, BlurMaskFilter.Blur.NORMAL)
            }
        }
        canvas.drawPath(path, paint)
    }

    /**
     * Draws a solid black matte covering the masked-out region of a full-frame main video clip,
     * with soft feathered edges so both Compose Preview and Media3 Export produce identical masks.
     */
    fun drawClipMaskMatte(
        canvas: Canvas,
        width: Float,
        height: Float,
        mask: LayerMaskSpec,
        matteColor: Int = Color.BLACK,
    ) {
        if (!mask.isActive || width <= 1f || height <= 1f) return
        val saveCount = canvas.saveLayer(0f, 0f, width, height, null)
        val path = buildMaskPath(width, height, mask)
        val featherPx = (min(width, height) * 0.14f * mask.feather.coerceIn(0f, 0.60f))
        val effectiveMatte = Color.argb(
            (Color.alpha(matteColor) * mask.opacity.coerceIn(0.05f, 1f)).toInt(),
            Color.red(matteColor),
            Color.green(matteColor),
            Color.blue(matteColor),
        )

        if (mask.inverted) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = effectiveMatte
                style = Paint.Style.FILL
                if (featherPx >= 1.5f) {
                    maskFilter = BlurMaskFilter(featherPx, BlurMaskFilter.Blur.NORMAL)
                }
            }
            canvas.drawPath(path, fillPaint)
        } else {
            canvas.drawColor(effectiveMatte)
            val punchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
                if (featherPx >= 1.5f) {
                    maskFilter = BlurMaskFilter(featherPx, BlurMaskFilter.Blur.NORMAL)
                }
            }
            canvas.drawPath(path, punchPaint)
        }
        canvas.restoreToCount(saveCount)
    }
}
