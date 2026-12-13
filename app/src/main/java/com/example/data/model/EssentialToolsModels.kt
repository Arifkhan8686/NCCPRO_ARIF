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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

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
 */
enum class MaskShape(
    val id: String,
    val label: String,
) {
    NONE("none", "None"),
    RECTANGLE("rectangle", "Rectangle"),
    CIRCLE_OVAL("circle_oval", "Circle / Oval"),
    SPLIT_LINEAR("split_linear", "Split / Linear");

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
                ).clamped()
            }.getOrDefault(NONE)
        }
    }
}

/**
 * Single diamond keyframe capturing Position X/Y, Scale, Rotation, and Opacity at a local offset.
 */
data class TransformKeyframe(
    val timeOffsetMs: Long,
    val posX: Float = 0.5f,
    val posY: Float = 0.5f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
) {
    fun clamped(): TransformKeyframe = copy(
        timeOffsetMs = timeOffsetMs.coerceAtLeast(0L),
        posX = posX.coerceIn(0.05f, 0.95f),
        posY = posY.coerceIn(0.05f, 0.95f),
        scale = scale.coerceIn(0.20f, 3.0f),
        rotationDeg = rotationDeg.coerceIn(-360f, 360f),
        opacity = opacity.coerceIn(0f, 1f),
    )
}

/**
 * Evaluated transform at a given timeline timestamp after smooth keyframe interpolation.
 */
data class EvaluatedTransform(
    val posX: Float,
    val posY: Float,
    val scale: Float,
    val rotationDeg: Float,
    val opacity: Float,
)

/**
 * Timeline keyframe track supporting add/update, delete, prev/next jump, and smoothstep interpolation.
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

    fun upsertAt(
        timeOffsetMs: Long,
        posX: Float,
        posY: Float,
        scale: Float,
        rotationDeg: Float,
        opacity: Float,
        snapThresholdMs: Long = 100L,
    ): LayerKeyframeTrack {
        val safeTime = timeOffsetMs.coerceAtLeast(0L)
        val filtered = keyframes.filterNot { abs(it.timeOffsetMs - safeTime) <= snapThresholdMs }
        val next = (filtered + TransformKeyframe(safeTime, posX, posY, scale, rotationDeg, opacity).clamped())
            .sortedBy { it.timeOffsetMs }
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
            return EvaluatedTransform(k.posX, k.posY, k.scale, k.rotationDeg, k.opacity)
        }
        if (t >= sorted.last().timeOffsetMs) {
            val k = sorted.last()
            return EvaluatedTransform(k.posX, k.posY, k.scale, k.rotationDeg, k.opacity)
        }
        for (i in 0 until sorted.lastIndex) {
            val a = sorted[i]
            val b = sorted[i + 1]
            if (t in a.timeOffsetMs..b.timeOffsetMs) {
                val span = (b.timeOffsetMs - a.timeOffsetMs).coerceAtLeast(1L).toFloat()
                val raw = ((t - a.timeOffsetMs).toFloat() / span).coerceIn(0f, 1f)
                // Smooth cubic Hermite ease-in-out
                val smooth = raw * raw * (3f - 2f * raw)
                return EvaluatedTransform(
                    posX = lerp(a.posX, b.posX, smooth),
                    posY = lerp(a.posY, b.posY, smooth),
                    scale = lerp(a.scale, b.scale, smooth),
                    rotationDeg = lerp(a.rotationDeg, b.rotationDeg, smooth),
                    opacity = lerp(a.opacity, b.opacity, smooth),
                )
            }
        }
        val last = sorted.last()
        return EvaluatedTransform(last.posX, last.posY, last.scale, last.rotationDeg, last.opacity)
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
                        ).clamped()
                    )
                }
                LayerKeyframeTrack(list.sortedBy { it.timeOffsetMs })
            }.getOrDefault(EMPTY)
        }
    }
}

/**
 * Serializable Remove BG (on-device background removal) settings for a clip or overlay layer.
 */
data class RemoveBgConfig(
    val enabled: Boolean = false,
    val threshold: Float = 0.52f,
    val edgeFeather: Float = 0.25f,
    val previewOriginal: Boolean = false,
    val processedUri: String = "",
    val usedMlKit: Boolean = false,
) {
    fun clamped(): RemoveBgConfig = copy(
        threshold = threshold.coerceIn(0.15f, 0.90f),
        edgeFeather = edgeFeather.coerceIn(0f, 1.0f),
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
                ).clamped()
            }.getOrDefault(OFF)
        }
    }
}

/**
 * Shared Canvas mask rendering engine used by both live preview and Media3 export.
 * Supports Rectangle, Circle / Oval, Split / Linear, Center X/Y, Size, Rotation, Feather, and Invert.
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

        if (mask.inverted) {
            // Invert: keep outside, hide inside the mask shape
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = matteColor
                style = Paint.Style.FILL
                if (featherPx >= 1.5f) {
                    maskFilter = BlurMaskFilter(featherPx, BlurMaskFilter.Blur.NORMAL)
                }
            }
            canvas.drawPath(path, fillPaint)
        } else {
            // Normal: fill matte over full frame, then punch out the visible feathered mask hole
            canvas.drawColor(matteColor)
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
