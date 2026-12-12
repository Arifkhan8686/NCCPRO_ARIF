package com.example.media

import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.GaussianBlur
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.RgbAdjustment
import com.example.data.local.MediaClipEntity
import com.example.data.model.VideoAdjustments
import kotlin.math.abs
import kotlin.math.pow

/**
 * Translates NCC Pro clip color grading parameters into real Media3 OpenGL GPU [Effect] chains
 * used both in ExoPlayer live preview and later in Media3 Transformer export.
 */
object VideoEffectBuilder {

    @OptIn(UnstableApi::class)
    fun buildMedia3Effects(clip: MediaClipEntity): List<Effect> {
        val base = VideoAdjustments.fromClip(clip)
        val combined = base.compositeWithLook(
            filterId = clip.filterId,
            filterIntensity = clip.filterIntensity,
            effectId = clip.effectId,
            effectIntensity = clip.effectIntensity,
        )
        val filterPreset = com.example.data.model.StudioEffectsCatalog.filterById(clip.filterId)
        val hueShift = if (filterPreset.id == "none") 0f else filterPreset.hueShiftDegrees * clip.filterIntensity.coerceIn(0f, 1f)
        return buildMedia3Effects(combined, hueShiftDegrees = hueShift)
    }

    @OptIn(UnstableApi::class)
    fun buildMedia3Effects(
        adj: VideoAdjustments,
        hueShiftDegrees: Float = 0f,
    ): List<Effect> {
        val effects = mutableListOf<Effect>()

        val combinedBrightness = (adj.brightness * 0.65f + adj.shadows * 0.2f + adj.highlights * 0.15f)
            .coerceIn(-0.95f, 0.95f)
        if (abs(combinedBrightness) > 0.005f) {
            effects.add(Brightness(combinedBrightness))
        }

        val combinedContrast = (adj.contrast * 0.85f + adj.sharpness * 0.25f)
            .coerceIn(-0.95f, 0.95f)
        if (abs(combinedContrast) > 0.005f) {
            effects.add(Contrast(combinedContrast))
        }

        if (abs(adj.saturation) > 0.005f || abs(hueShiftDegrees) > 0.5f) {
            effects.add(
                HslAdjustment.Builder()
                    .adjustSaturation((adj.saturation * 100f).coerceIn(-100f, 100f))
                    .adjustHue(hueShiftDegrees.coerceIn(-180f, 180f))
                    .build()
            )
        }

        val hasRgbShift = abs(adj.exposure) > 0.005f ||
            abs(adj.temperature) > 0.005f ||
            abs(adj.tint) > 0.005f
        if (hasRgbShift) {
            val expScale = 2f.pow(adj.exposure * 0.7f)
            val redScale = (expScale * (1f + adj.temperature * 0.22f + adj.tint * 0.10f)).coerceIn(0.15f, 3.0f)
            val greenScale = (expScale * (1f - adj.tint * 0.14f)).coerceIn(0.15f, 3.0f)
            val blueScale = (expScale * (1f - adj.temperature * 0.22f + adj.tint * 0.10f)).coerceIn(0.15f, 3.0f)
            effects.add(
                RgbAdjustment.Builder()
                    .setRedScale(redScale)
                    .setGreenScale(greenScale)
                    .setBlueScale(blueScale)
                    .build()
            )
        }

        if (adj.blurRadius > 0.25f) {
            effects.add(GaussianBlur(adj.blurRadius.coerceIn(0.5f, 25f)))
        }

        return effects
    }
}
