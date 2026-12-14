package com.example.threed

import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.TrackType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Evaluated per-frame 3D Lip-Sync geometry state driving jaw drop, mouth opening height,
 * mouth width, and active phoneme viseme on a 3D Cartoon Character's head rig.
 */
data class ThreeDLipSyncFrameState(
    val openness: Float,
    val mouthWidthFactor: Float,
    val jawDrop: Float,
    val mouthShape: ThreeDMouthShape,
    val isTalkingActive: Boolean,
    val audioEnergy: Float,
    val showUpperTeeth: Boolean,
)

/**
 * Evaluated per-frame 3D Facial Expression state combining active expression, intensity,
 * natural eyelid blink cycle, eyebrow angles, and secondary expression animations (tears, laugh bounce, sleep Zzz).
 */
data class ThreeDExpressionFrameState(
    val expression: ThreeDFacialExpression,
    val intensity: Float,
    val blinkClosure: Float,
    val leftBrowTiltDeg: Float,
    val rightBrowTiltDeg: Float,
    val browLiftOffset: Float,
    val eyeSquint: Float,
    val smileCurve: Float,
    val laughBounce: Float,
    val showTears: Boolean,
    val showSleepZzz: Boolean,
    val showConfusedTilt: Float,
)

/**
 * PHASE 5: Real-Time 3D Lip-Sync Engine.
 * Supports Automatic Lip-Sync from project AUD tracks, Mouth Flap oscillation, Talking Animation,
 * Multiple 3D Mouth Shapes (Visemes), and Timeline-Based Lip-Sync Cues strictly synchronized
 * to project playback time [globalTimeMs].
 */
object ThreeDLipSyncEngine {

    fun evaluateAt(
        spec: ThreeDLayerSpec,
        globalTimeMs: Long,
        audioItems: List<TimelineTrackItemEntity> = emptyList(),
    ): ThreeDLipSyncFrameState {
        val cfg = spec.characterConfig
        val lip = cfg.lipSync
        val localMs = (globalTimeMs - spec.startMs).coerceIn(0L, spec.durationMs.coerceAtLeast(1L))
        val (activeExpr, exprIntensity) = cfg.expressionAt(localMs)

        // 1. Check timeline-based lip-sync cues first (explicit timed viseme overrides)
        val activeCue = lip.timelineCues
            .sortedBy { it.timeMs }
            .lastOrNull { it.timeMs <= localMs && (localMs - it.timeMs) <= 450L }

        if (activeCue != null && activeCue.mouthShape != ThreeDMouthShape.AUTO) {
            return buildStateFromShape(
                shape = activeCue.mouthShape,
                openness = activeCue.openness.coerceIn(0f, 1f),
                audioEnergy = activeCue.openness,
            )
        }

        // 2. Manual mouth shape override
        if (lip.mouthShapeOverride != ThreeDMouthShape.AUTO) {
            val flapPulse = if (lip.mouthFlapEnabled && (lip.talkingEnabled || activeExpr == ThreeDFacialExpression.TALKING)) {
                0.68f + 0.32f * abs(sin(globalTimeMs * 0.013f))
            } else {
                1.0f
            }
            val baseOpen = when (lip.mouthShapeOverride) {
                ThreeDMouthShape.CLOSED -> 0.0f
                ThreeDMouthShape.WIDE_AH -> 0.92f * flapPulse
                ThreeDMouthShape.ROUND_OO -> 0.64f * flapPulse
                ThreeDMouthShape.SMILE_EE -> 0.45f * flapPulse
                ThreeDMouthShape.SMALL_O -> 0.36f * flapPulse
                ThreeDMouthShape.TEETH_FV -> 0.28f * flapPulse
                ThreeDMouthShape.AUTO -> 0.5f
            }
            return buildStateFromShape(
                shape = lip.mouthShapeOverride,
                openness = baseOpen,
                audioEnergy = baseOpen,
            )
        }

        // 3. Evaluate real AUD timeline track waveform energy at exact playback timestamp (+ alignment offset)
        val alignedAudioMs = (globalTimeMs + lip.timingOffsetMs).coerceAtLeast(0L)
        var peakEnergy = 0f
        var hasActiveAudio = false
        if (lip.autoLipSyncEnabled && audioItems.isNotEmpty()) {
            for (item in audioItems) {
                if (item.trackType != TrackType.AUDIO.id || item.isMuted || item.volume <= 0.02f) continue
                if (alignedAudioMs < item.startMs || alignedAudioMs > item.endMs) continue
                val peaks = item.parsedWaveform()
                if (peaks.isEmpty()) continue
                hasActiveAudio = true
                val progress = ((alignedAudioMs - item.startMs).toFloat() / item.durationMs.coerceAtLeast(1L).toFloat())
                    .coerceIn(0f, 0.999f)
                val exactIdx = progress * (peaks.size - 1).coerceAtLeast(1)
                val i0 = exactIdx.toInt().coerceIn(0, peaks.lastIndex)
                val i1 = (i0 + 1).coerceAtMost(peaks.lastIndex)
                val frac = exactIdx - i0
                val interpolated = peaks[i0] + (peaks[i1] - peaks[i0]) * frac
                val weighted = (interpolated * item.volume.coerceIn(0f, 1.8f)).coerceIn(0f, 1f)
                if (weighted > peakEnergy) peakEnergy = weighted
            }
        }

        val talkingActive = lip.talkingEnabled ||
            activeExpr == ThreeDFacialExpression.TALKING ||
            spec.actionAt(localMs) == ThreeDActionPreset.TALK
        val openness = when {
            hasActiveAudio -> {
                if (peakEnergy < 0.07f) 0f
                else {
                    val flapMod = if (lip.mouthFlapEnabled) {
                        0.72f + 0.28f * abs(sin(globalTimeMs * 0.015f))
                    } else 1f
                    (peakEnergy * 1.18f * flapMod).coerceIn(0f, 1f)
                }
            }
            talkingActive && lip.mouthFlapEnabled -> {
                val tSec = globalTimeMs / 1000f
                val syllable = abs(sin(tSec * 2f * PI.toFloat() * 3.4f))
                val modulation = 0.55f + 0.45f * sin(tSec * 2f * PI.toFloat() * 1.15f + 0.6f)
                (syllable * modulation * (0.65f + 0.35f * exprIntensity)).coerceIn(0.04f, 0.96f)
            }
            talkingActive -> (0.48f * (0.6f + 0.4f * exprIntensity)).coerceIn(0f, 1f)
            activeExpr == ThreeDFacialExpression.LAUGHING -> {
                val laughFlap = 0.55f + 0.40f * abs(sin(globalTimeMs * 0.016f))
                (laughFlap * exprIntensity).coerceIn(0.15f, 1f)
            }
            activeExpr == ThreeDFacialExpression.SURPRISED -> (0.72f * exprIntensity).coerceIn(0.1f, 0.95f)
            activeExpr == ThreeDFacialExpression.CRYING -> (0.50f * exprIntensity).coerceIn(0.1f, 0.85f)
            else -> 0f
        }

        val resolvedShape = when {
            openness <= 0.06f -> ThreeDMouthShape.CLOSED
            activeExpr == ThreeDFacialExpression.SURPRISED && !talkingActive && !hasActiveAudio -> ThreeDMouthShape.ROUND_OO
            activeExpr == ThreeDFacialExpression.LAUGHING && !hasActiveAudio -> ThreeDMouthShape.WIDE_AH
            else -> {
                val step = ((globalTimeMs / 125L) % 5L).toInt()
                when {
                    openness > 0.72f -> ThreeDMouthShape.WIDE_AH
                    openness > 0.48f -> when (step) {
                        0, 3 -> ThreeDMouthShape.SMILE_EE
                        1 -> ThreeDMouthShape.ROUND_OO
                        else -> ThreeDMouthShape.WIDE_AH
                    }
                    openness > 0.24f -> when (step) {
                        0, 2 -> ThreeDMouthShape.SMALL_O
                        1, 4 -> ThreeDMouthShape.ROUND_OO
                        else -> ThreeDMouthShape.TEETH_FV
                    }
                    else -> ThreeDMouthShape.TEETH_FV
                }
            }
        }

        return buildStateFromShape(
            shape = resolvedShape,
            openness = openness,
            audioEnergy = if (hasActiveAudio) peakEnergy else openness,
        )
    }

    private fun buildStateFromShape(
        shape: ThreeDMouthShape,
        openness: Float,
        audioEnergy: Float,
    ): ThreeDLipSyncFrameState {
        val widthFactor = when (shape) {
            ThreeDMouthShape.CLOSED -> 0.85f
            ThreeDMouthShape.WIDE_AH -> 1.15f
            ThreeDMouthShape.ROUND_OO -> 0.62f
            ThreeDMouthShape.SMILE_EE -> 1.32f
            ThreeDMouthShape.SMALL_O -> 0.52f
            ThreeDMouthShape.TEETH_FV -> 1.08f
            ThreeDMouthShape.AUTO -> 1.0f
        }
        val showTeeth = shape == ThreeDMouthShape.WIDE_AH ||
            shape == ThreeDMouthShape.SMILE_EE ||
            shape == ThreeDMouthShape.TEETH_FV
        return ThreeDLipSyncFrameState(
            openness = openness.coerceIn(0f, 1f),
            mouthWidthFactor = widthFactor,
            jawDrop = openness.coerceIn(0f, 1f) * 0.055f,
            mouthShape = shape,
            isTalkingActive = openness > 0.06f,
            audioEnergy = audioEnergy.coerceIn(0f, 1f),
            showUpperTeeth = showTeeth && openness > 0.14f,
        )
    }
}

/**
 * PHASE 3: Real-Time 3D Facial Expression Evaluator.
 * Computes smooth eyelid blinks, eyebrow tilt/lift, eye squint, smile/frown curvature,
 * laughing bounce, crying tears, sleeping Zzz, and confused head tilt from [globalTimeMs].
 */
object ThreeDExpressionEvaluator {

    fun evaluateAt(
        spec: ThreeDLayerSpec,
        globalTimeMs: Long,
    ): ThreeDExpressionFrameState {
        val localMs = (globalTimeMs - spec.startMs).coerceIn(0L, spec.durationMs.coerceAtLeast(1L))
        val (baseExpr, rawIntensity) = spec.characterConfig.expressionAt(localMs)
        val expr = if (spec.characterConfig.expressionKeyframes.isEmpty()) {
            when (spec.actionAt(localMs)) {
                ThreeDActionPreset.LAUGH -> ThreeDFacialExpression.LAUGHING
                ThreeDActionPreset.CRY -> ThreeDFacialExpression.CRYING
                ThreeDActionPreset.ANGRY -> ThreeDFacialExpression.ANGRY
                ThreeDActionPreset.HAPPY -> ThreeDFacialExpression.HAPPY
                ThreeDActionPreset.SAD -> ThreeDFacialExpression.SAD
                else -> baseExpr
            }
        } else {
            baseExpr
        }
        val k = rawIntensity.coerceIn(0f, 1f)
        val tSec = globalTimeMs / 1000f

        // Natural periodic blink every 3.4s (unless sleeping)
        val blinkPhase = (globalTimeMs % 3_400L)
        val naturalBlink = when {
            blinkPhase in 3_220L..3_290L -> (blinkPhase - 3_220L) / 70f
            blinkPhase in 3_291L..3_360L -> 1f - ((blinkPhase - 3_290L) / 70f)
            else -> 0f
        }.coerceIn(0f, 1f)

        return when (expr) {
            ThreeDFacialExpression.HAPPY -> ThreeDExpressionFrameState(
                expression = expr,
                intensity = k,
                blinkClosure = naturalBlink,
                leftBrowTiltDeg = -6f * k,
                rightBrowTiltDeg = 6f * k,
                browLiftOffset = 0.015f * k,
                eyeSquint = 0.12f * k,
                smileCurve = 0.85f * k,
                laughBounce = 0f,
                showTears = false,
                showSleepZzz = false,
                showConfusedTilt = 0f,
            )
            ThreeDFacialExpression.ANGRY -> ThreeDExpressionFrameState(
                expression = expr,
                intensity = k,
                blinkClosure = naturalBlink * 0.5f,
                leftBrowTiltDeg = 26f * k,
                rightBrowTiltDeg = -26f * k,
                browLiftOffset = -0.025f * k,
                eyeSquint = 0.38f * k,
                smileCurve = -0.80f * k,
                laughBounce = 0f,
                showTears = false,
                showSleepZzz = false,
                showConfusedTilt = 0f,
            )
            ThreeDFacialExpression.SAD -> ThreeDExpressionFrameState(
                expression = expr,
                intensity = k,
                blinkClosure = maxOf(naturalBlink, 0.25f * k),
                leftBrowTiltDeg = -20f * k,
                rightBrowTiltDeg = 20f * k,
                browLiftOffset = -0.010f * k,
                eyeSquint = 0.25f * k,
                smileCurve = -0.75f * k,
                laughBounce = 0f,
                showTears = false,
                showSleepZzz = false,
                showConfusedTilt = 0f,
            )
            ThreeDFacialExpression.SURPRISED -> ThreeDExpressionFrameState(
                expression = expr,
                intensity = k,
                blinkClosure = 0f,
                leftBrowTiltDeg = -8f * k,
                rightBrowTiltDeg = 8f * k,
                browLiftOffset = 0.048f * k,
                eyeSquint = -0.22f * k,
                smileCurve = 0f,
                laughBounce = 0f,
                showTears = false,
                showSleepZzz = false,
                showConfusedTilt = 0f,
            )
            ThreeDFacialExpression.LAUGHING -> ThreeDExpressionFrameState(
                expression = expr,
                intensity = k,
                blinkClosure = maxOf(naturalBlink, 0.55f * k),
                leftBrowTiltDeg = -10f * k,
                rightBrowTiltDeg = 10f * k,
                browLiftOffset = 0.025f * k,
                eyeSquint = 0.65f * k,
                smileCurve = 1.0f * k,
                laughBounce = abs(sin(tSec * 14f)) * 0.045f * k,
                showTears = false,
                showSleepZzz = false,
                showConfusedTilt = 0f,
            )
            ThreeDFacialExpression.CRYING -> ThreeDExpressionFrameState(
                expression = expr,
                intensity = k,
                blinkClosure = maxOf(naturalBlink, 0.42f * k),
                leftBrowTiltDeg = -24f * k,
                rightBrowTiltDeg = 24f * k,
                browLiftOffset = -0.008f * k,
                eyeSquint = 0.45f * k,
                smileCurve = -0.92f * k,
                laughBounce = abs(sin(tSec * 9f)) * 0.02f * k,
                showTears = k > 0.15f,
                showSleepZzz = false,
                showConfusedTilt = 0f,
            )
            ThreeDFacialExpression.TALKING -> ThreeDExpressionFrameState(
                expression = expr,
                intensity = k,
                blinkClosure = naturalBlink,
                leftBrowTiltDeg = -4f * k + sin(tSec * 5f) * 5f * k,
                rightBrowTiltDeg = 4f * k - sin(tSec * 5f) * 5f * k,
                browLiftOffset = (0.014f + sin(tSec * 6f) * 0.01f) * k,
                eyeSquint = 0.05f * k,
                smileCurve = 0.35f * k,
                laughBounce = 0f,
                showTears = false,
                showSleepZzz = false,
                showConfusedTilt = 0f,
            )
            ThreeDFacialExpression.SLEEPING -> ThreeDExpressionFrameState(
                expression = expr,
                intensity = k,
                blinkClosure = 0.95f * k + (1f - k) * naturalBlink,
                leftBrowTiltDeg = -4f * k,
                rightBrowTiltDeg = 4f * k,
                browLiftOffset = -0.015f * k,
                eyeSquint = 0.90f * k,
                smileCurve = 0.15f * k,
                laughBounce = sin(tSec * 1.8f) * 0.018f * k,
                showTears = false,
                showSleepZzz = k > 0.2f,
                showConfusedTilt = -10f * k,
            )
            ThreeDFacialExpression.CONFUSED -> ThreeDExpressionFrameState(
                expression = expr,
                intensity = k,
                blinkClosure = naturalBlink,
                leftBrowTiltDeg = -18f * k,
                rightBrowTiltDeg = -16f * k,
                browLiftOffset = 0.026f * k,
                eyeSquint = 0.12f * k,
                smileCurve = -0.25f * k,
                laughBounce = 0f,
                showTears = false,
                showSleepZzz = false,
                showConfusedTilt = 14f * k,
            )
        }
    }
}
