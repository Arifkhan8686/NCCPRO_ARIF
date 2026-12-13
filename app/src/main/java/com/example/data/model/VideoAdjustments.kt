package com.example.data.model

import androidx.compose.ui.graphics.ColorMatrix
import com.example.data.local.MediaClipEntity
import kotlin.math.pow

data class VideoAdjustments(
    val brightness: Float = 0f,      // -1f..1f
    val contrast: Float = 0f,        // -1f..1f
    val saturation: Float = 0f,      // -1f..1f
    val exposure: Float = 0f,        // -1f..1f
    val temperature: Float = 0f,     // -1f (cool) .. 1f (warm)
    val tint: Float = 0f,            // -1f (green) .. 1f (magenta)
    val sharpness: Float = 0f,       // 0f..1f
    val highlights: Float = 0f,      // -1f..1f
    val shadows: Float = 0f,         // -1f..1f
    val blurRadius: Float = 0f,      // 0f..25f
    val opacity: Float = 1f,         // 0.05f..1f
    val rotationDegrees: Float = 0f, // -180f..180f (or 0/90/180/270)
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val speed: Float = 1f,           // 0.25f..4.0f
    val isReversed: Boolean = false,
    val speedCurveData: String = "", // Serialized SpeedCurve; empty = uniform speed
) {
    fun resolvedSpeedCurve(): SpeedCurve = SpeedCurve.parse(speedCurveData, fallbackUniformSpeed = speed)
    val hasColorGrading: Boolean
        get() = brightness != 0f || contrast != 0f || saturation != 0f ||
            exposure != 0f || temperature != 0f || tint != 0f ||
            sharpness != 0f || highlights != 0f || shadows != 0f || blurRadius > 0.01f

    val hasTransform: Boolean
        get() = rotationDegrees != 0f || flipHorizontal || flipVertical || opacity < 0.99f

    /**
     * Builds a real 4x5 RGBA ColorMatrix approximating brightness, contrast, saturation,
     * exposure, temperature, tint, highlights, shadows, and sharpness micro-contrast for
     * live photo and overlay rendering in Compose.
     */
    fun toComposeColorMatrix(): ColorMatrix {
        val exposureScale = 2f.pow(exposure * 0.7f)
        val effectiveContrast = (1f + contrast * 0.75f + sharpness * 0.22f).coerceIn(0.25f, 2.2f)
        val rScale = (1f + temperature * 0.22f + tint * 0.10f) * exposureScale * effectiveContrast
        val gScale = (1f - tint * 0.14f) * exposureScale * effectiveContrast
        val bScale = (1f - temperature * 0.22f + tint * 0.10f) * exposureScale * effectiveContrast

        val translateBase = (brightness * 95f) + (highlights * 28f) + (shadows * 36f) +
            (128f * (1f - effectiveContrast))

        val satMatrix = ColorMatrix().apply {
            setToSaturation((1f + saturation).coerceIn(0f, 2.5f))
        }
        val colorBalanceMatrix = ColorMatrix(
            floatArrayOf(
                rScale, 0f, 0f, 0f, translateBase,
                0f, gScale, 0f, 0f, translateBase,
                0f, 0f, bScale, 0f, translateBase,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        colorBalanceMatrix.timesAssign(satMatrix)
        return colorBalanceMatrix
    }

    fun compositeWithLook(
        filterId: String,
        filterIntensity: Float,
        effectId: String,
        effectIntensity: Float,
    ): VideoAdjustments {
        val filter = StudioEffectsCatalog.filterById(filterId)
        val fAmt = if (filter.id == "none") 0f else filterIntensity.coerceIn(0f, 1f)
        val eAmt = if (effectId == "none") 0f else effectIntensity.coerceIn(0f, 1f)
        val effect = StudioEffectsCatalog.effectById(effectId)

        var extraBright = 0f
        var extraContrast = 0f
        var extraSat = 0f
        var extraTemp = 0f
        var extraSharp = 0f
        var extraBlur = effect.extraBlurDp * eAmt

        when (effectId) {
            "vhs_1994" -> {
                extraContrast += 0.14f * eAmt
                extraSat -= 0.15f * eAmt
                extraTemp += 0.18f * eAmt
            }
            "ai_auto_enhance" -> {
                extraBright += 0.05f * eAmt
                extraContrast += 0.28f * eAmt
                extraSat += 0.24f * eAmt
                extraSharp += 0.55f * eAmt
            }
            "ai_portrait_glow" -> {
                extraBright += 0.08f * eAmt
                extraTemp += 0.16f * eAmt
                extraSat += 0.12f * eAmt
            }
            "ai_neon_edge" -> {
                extraContrast += 0.35f * eAmt
                extraSat += 0.40f * eAmt
            }
        }

        return copy(
            brightness = (brightness + filter.brightness * fAmt + extraBright).coerceIn(-1f, 1f),
            contrast = (contrast + filter.contrast * fAmt + extraContrast).coerceIn(-1f, 1f),
            saturation = (saturation + filter.saturation * fAmt + extraSat).coerceIn(-1f, 1f),
            exposure = (exposure + filter.exposure * fAmt).coerceIn(-1f, 1f),
            temperature = (temperature + filter.temperature * fAmt + extraTemp).coerceIn(-1f, 1f),
            tint = (tint + filter.tint * fAmt).coerceIn(-1f, 1f),
            sharpness = (sharpness + filter.sharpness * fAmt + extraSharp).coerceIn(0f, 1f),
            highlights = (highlights + filter.highlights * fAmt).coerceIn(-1f, 1f),
            shadows = (shadows + filter.shadows * fAmt).coerceIn(-1f, 1f),
            blurRadius = (blurRadius + extraBlur).coerceIn(0f, 25f),
        )
    }

    companion object {
        fun fromClip(clip: MediaClipEntity): VideoAdjustments = VideoAdjustments(
            brightness = clip.brightness,
            contrast = clip.contrast,
            saturation = clip.saturation,
            exposure = clip.exposure,
            temperature = clip.temperature,
            tint = clip.tint,
            sharpness = clip.sharpness,
            highlights = clip.highlights,
            shadows = clip.shadows,
            blurRadius = clip.blurRadius,
            opacity = clip.opacity,
            rotationDegrees = clip.editRotationDegrees,
            flipHorizontal = clip.flipHorizontal,
            flipVertical = clip.flipVertical,
            speed = clip.speed,
            isReversed = clip.isReversed,
            speedCurveData = clip.speedCurveData,
        )
    }
}
