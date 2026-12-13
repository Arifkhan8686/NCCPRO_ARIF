package com.example.data.model

import kotlin.math.PI
import kotlin.math.sin

/**
 * Reel Cutout Effect styles inspired by trending Reels subject cutout edits.
 */
enum class ReelCutoutStyle(
    val id: String,
    val label: String,
    val shortBadge: String,
    val description: String,
    val defaultMotion: CutoutMotionPreset,
) {
    NONE(
        id = "none",
        label = "Standard PiP",
        shortBadge = "OVL",
        description = "Standard picture-in-picture overlay layer",
        defaultMotion = CutoutMotionPreset.NONE,
    ),
    CLEAN_CUTOUT(
        id = "clean_cutout",
        label = "Clean Cutout",
        shortBadge = "CUT",
        description = "Crisp subject separation with transparent edges over any clip",
        defaultMotion = CutoutMotionPreset.NONE,
    ),
    FLOATING_CUTOUT(
        id = "floating_cutout",
        label = "Floating Cutout",
        shortBadge = "FLT",
        description = "Elevated subject with soft depth shadow & smooth floating motion",
        defaultMotion = CutoutMotionPreset.FLOAT_PULSE,
    ),
    NEON_RIM(
        id = "neon_rim",
        label = "Neon Rim",
        shortBadge = "NEON",
        description = "Glowing neon contour traced around the isolated subject silhouette",
        defaultMotion = CutoutMotionPreset.POP_BEAT,
    ),
    SHADOW_POP(
        id = "shadow_pop",
        label = "Shadow Pop",
        shortBadge = "POP",
        description = "Sticker contour with dramatic offset editorial drop shadow",
        defaultMotion = CutoutMotionPreset.POP_BEAT,
    ),
    DUPLICATED_SUBJECT(
        id = "duplicated_subject",
        label = "Duplicated Subject",
        shortBadge = "CLONE",
        description = "Trending Reels ghost-clone echoes layered behind your subject",
        defaultMotion = CutoutMotionPreset.ECHO_WAVE,
    );

    companion object {
        val selectableStyles: List<ReelCutoutStyle> = listOf(
            CLEAN_CUTOUT,
            FLOATING_CUTOUT,
            NEON_RIM,
            SHADOW_POP,
            DUPLICATED_SUBJECT,
        )

        fun fromId(id: String): ReelCutoutStyle =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class CutoutMotionPreset(
    val id: String,
    val label: String,
) {
    NONE("none", "Static"),
    FLOAT_PULSE("float_pulse", "Float Pulse"),
    POP_BEAT("pop_beat", "Pop Beat"),
    SLIDE_REVEAL("slide_reveal", "Slide Reveal"),
    ECHO_WAVE("echo_wave", "Echo Wave");

    companion object {
        fun fromId(id: String): CutoutMotionPreset =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

data class ReelCutoutAccent(
    val id: String,
    val label: String,
    val argb: Long,
)

object ReelCutoutAccents {
    val swatches: List<ReelCutoutAccent> = listOf(
        ReelCutoutAccent("cyan", "Electric Cyan", 0xFF00E5FFL),
        ReelCutoutAccent("gold", "Pro Gold", 0xFFF5C542L),
        ReelCutoutAccent("blue", "Electric Blue", 0xFF2979FFL),
        ReelCutoutAccent("magenta", "Neon Pink", 0xFFFF3D8BL),
        ReelCutoutAccent("white", "Studio White", 0xFFFFFFFFL),
        ReelCutoutAccent("emerald", "Cyber Mint", 0xFF10E896L),
    )
}

/**
 * Shared keyframe transform evaluated identically by Compose live preview (`VideoPreviewStage`)
 * and Media3 GPU export (`TimelineCompositeOverlay.drawImageOverlay`).
 */
data class CutoutMotionTransform(
    val alpha: Float = 1f,
    val scaleMultiplier: Float = 1f,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
    val extraRotationDeg: Float = 0f,
)

object CutoutMotionEvaluator {
    fun evaluate(
        motion: CutoutMotionPreset,
        elapsedMs: Long,
        durationMs: Long,
    ): CutoutMotionTransform {
        val safeElapsed = elapsedMs.coerceAtLeast(0L)
        val safeDuration = durationMs.coerceAtLeast(400L)
        val entryT = (safeElapsed.toFloat() / 360f).coerceIn(0f, 1f)
        val exitRem = (safeDuration - safeElapsed).coerceAtLeast(0L)
        val exitAlpha = (exitRem.toFloat() / 220f).coerceIn(0f, 1f)
        val tSec = safeElapsed / 1000.0

        return when (motion) {
            CutoutMotionPreset.NONE -> CutoutMotionTransform(
                alpha = minOf(entryT * 1.4f, exitAlpha).coerceIn(0f, 1f),
            )
            CutoutMotionPreset.FLOAT_PULSE -> {
                val bob = (sin(tSec * 2.4) * 0.028).toFloat()
                val pulse = 1f + (sin(tSec * 1.8) * 0.035).toFloat()
                val tilt = (sin(tSec * 1.5) * 2.2).toFloat()
                CutoutMotionTransform(
                    alpha = minOf(entryT * 1.25f, exitAlpha).coerceIn(0f, 1f),
                    scaleMultiplier = pulse,
                    offsetYFraction = bob,
                    extraRotationDeg = tilt,
                )
            }
            CutoutMotionPreset.POP_BEAT -> {
                val overshoot = if (entryT < 1f) {
                    0.55f + 0.52f * sin(entryT * PI * 0.72).toFloat()
                } else {
                    1f + (sin(tSec * 4.2) * 0.045).toFloat()
                }
                CutoutMotionTransform(
                    alpha = minOf(entryT * 1.6f, exitAlpha).coerceIn(0f, 1f),
                    scaleMultiplier = overshoot.coerceIn(0.4f, 1.35f),
                )
            }
            CutoutMotionPreset.SLIDE_REVEAL -> {
                val easeOut = 1f - (1f - entryT) * (1f - entryT) * (1f - entryT)
                CutoutMotionTransform(
                    alpha = minOf(easeOut * 1.2f, exitAlpha).coerceIn(0f, 1f),
                    offsetYFraction = (1f - easeOut) * 0.22f,
                    scaleMultiplier = 0.92f + 0.08f * easeOut,
                )
            }
            CutoutMotionPreset.ECHO_WAVE -> {
                val waveX = (sin(tSec * 3.1) * 0.022).toFloat()
                val waveScale = 1f + (sin(tSec * 3.1 + 0.8) * 0.05).toFloat()
                CutoutMotionTransform(
                    alpha = minOf(entryT * 1.35f, exitAlpha).coerceIn(0f, 1f),
                    scaleMultiplier = waveScale,
                    offsetXFraction = waveX,
                )
            }
        }
    }
}
