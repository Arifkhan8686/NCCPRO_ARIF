package com.example.cartoon

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Fully evaluated per-frame transform & kinematic state for a single [CartoonLayerSpec] at a
 * given project playback timestamp. Shared identically between real-time Compose Canvas preview
 * (Phase 9) and Media3 MP4 export rendering (Phase 10).
 */
data class EvaluatedLayerTransform(
    val isActiveAtTime: Boolean,
    val posX: Float,
    val posY: Float,
    val scale: Float,
    val rotationDeg: Float,
    val opacity: Float,
    val walkCycle: Float = 0f,
    val waveCycle: Float = 0f,
    val breatheScaleY: Float = 1f,
    val forceTalk: Boolean = false,
    val autoFlipHorizontal: Boolean = false,
    val isSeated: Boolean = false,
    val isSleeping: Boolean = false,
    val isLaughing: Boolean = false,
    val isCrying: Boolean = false,
    val forceFlipOverride: Boolean? = null,
)

/**
 * Seat coordinate offset inside a parent vehicle's local coordinate system (in vehicle unit multiples).
 */
data class VehicleSeatOffset(
    val dxUnit: Float,
    val dyUnit: Float,
    val riderScaleRatio: Float,
)

/**
 * Kinematic delta produced by a [CartoonAnimationType] preset at a local layer timestamp.
 */
data class PresetKinematics(
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
    val scaleMultiplier: Float = 1f,
    val extraRotationDeg: Float = 0f,
    val alphaMultiplier: Float = 1f,
    val walkCycle: Float = 0f,
    val waveCycle: Float = 0f,
    val breatheScaleY: Float = 1f,
    val forceTalk: Boolean = false,
    val autoFlipHorizontal: Boolean = false,
    val isSeated: Boolean = false,
    val isSleeping: Boolean = false,
    val isLaughing: Boolean = false,
    val isCrying: Boolean = false,
)

/**
 * Phase 7: Professional Cartoon Animation & Keyframe Interpolation Engine.
 * Evaluates independent per-layer presets (Idle, Walk, Run, Pace/Roam, Sit, Sleep, Talk, Laugh, Cry,
 * Slide, Bounce, Jump, Wave, Shake, Pop-In/Out), vehicle driver/passenger hierarchy transforms,
 * start/end/duration windows, Position/Scale/Rotation/Opacity keyframes, and smooth eased transitions.
 */
object CartoonAnimationEngine {

    /**
     * Evaluates the complete transform for [spec] at [globalTimeMs], resolving any attached vehicle
     * driver/passenger seating hierarchy from [allLayers].
     */
    fun evaluateLayerWithHierarchy(
        spec: CartoonLayerSpec,
        allLayers: List<CartoonLayerSpec>,
        globalTimeMs: Long,
        canvasWidth: Float = 1080f,
        canvasHeight: Float = 1920f,
    ): EvaluatedLayerTransform {
        val ownTransform = evaluateLayerAt(spec, globalTimeMs)
        val vehicleId = spec.attachedVehicleId
        if (vehicleId.isNullOrBlank() || spec.seatRole == CartoonSeatRole.NONE) {
            return ownTransform
        }
        val vehicle = allLayers.firstOrNull { it.layerId == vehicleId } ?: return ownTransform
        if (!spec.isVisible || globalTimeMs < spec.startMs || globalTimeMs > spec.endMs) {
            return ownTransform.copy(isActiveAtTime = false, opacity = 0f)
        }
        val vehicleTransform = evaluateLayerAt(vehicle, globalTimeMs)
        if (!vehicleTransform.isActiveAtTime) {
            return ownTransform.copy(isActiveAtTime = false, opacity = 0f)
        }

        val seat = vehicleSeatOffset(vehicle.actorKind, spec.seatRole)
        val safeW = canvasWidth.coerceAtLeast(1f)
        val safeH = canvasHeight.coerceAtLeast(1f)
        val vehicleUnit = minOf(safeW, safeH) * 0.34f * vehicleTransform.scale
        val vehicleFlipped = vehicle.flipHorizontal xor vehicleTransform.autoFlipHorizontal

        val localX = seat.dxUnit * vehicleUnit * if (vehicleFlipped) -1f else 1f
        val localY = seat.dyUnit * vehicleUnit * if (vehicle.flipVertical) -1f else 1f
        val rad = Math.toRadians(vehicleTransform.rotationDeg.toDouble())
        val cosR = cos(rad).toFloat()
        val sinR = sin(rad).toFloat()
        val rotDx = localX * cosR - localY * sinR
        val rotDy = localX * sinR + localY * cosR

        val worldX = (vehicleTransform.posX + rotDx / safeW).coerceIn(-0.15f, 1.15f)
        val worldY = (vehicleTransform.posY + rotDy / safeH).coerceIn(-0.15f, 1.15f)
        val riderScale = (vehicleTransform.scale * seat.riderScaleRatio).coerceIn(0.20f, 3.0f)

        return ownTransform.copy(
            isActiveAtTime = true,
            posX = worldX,
            posY = worldY,
            scale = riderScale,
            rotationDeg = vehicleTransform.rotationDeg,
            opacity = minOf(ownTransform.opacity, vehicleTransform.opacity),
            walkCycle = 0f,
            isSeated = !ownTransform.isSleeping,
            autoFlipHorizontal = false,
            forceFlipOverride = vehicleFlipped,
        )
    }

    /**
     * Returns the exact seat anchor inside [vehicleKind] for [seatRole] in vehicle `unit` multiples.
     */
    fun vehicleSeatOffset(
        vehicleKind: CartoonActorKind,
        seatRole: CartoonSeatRole,
    ): VehicleSeatOffset {
        return when (vehicleKind) {
            CartoonActorKind.CAR -> when (seatRole) {
                CartoonSeatRole.DRIVER -> VehicleSeatOffset(dxUnit = 0.14f, dyUnit = -0.06f, riderScaleRatio = 0.46f)
                CartoonSeatRole.PASSENGER_1 -> VehicleSeatOffset(dxUnit = -0.18f, dyUnit = -0.06f, riderScaleRatio = 0.46f)
                CartoonSeatRole.PASSENGER_2 -> VehicleSeatOffset(dxUnit = -0.02f, dyUnit = -0.07f, riderScaleRatio = 0.44f)
                CartoonSeatRole.NONE -> VehicleSeatOffset(0f, 0f, 1f)
            }
            CartoonActorKind.BIKE -> when (seatRole) {
                CartoonSeatRole.DRIVER -> VehicleSeatOffset(dxUnit = 0.04f, dyUnit = -0.22f, riderScaleRatio = 0.68f)
                CartoonSeatRole.PASSENGER_1 -> VehicleSeatOffset(dxUnit = -0.24f, dyUnit = -0.20f, riderScaleRatio = 0.66f)
                CartoonSeatRole.PASSENGER_2 -> VehicleSeatOffset(dxUnit = -0.34f, dyUnit = -0.22f, riderScaleRatio = 0.64f)
                CartoonSeatRole.NONE -> VehicleSeatOffset(0f, 0f, 1f)
            }
            CartoonActorKind.AUTO -> when (seatRole) {
                CartoonSeatRole.DRIVER -> VehicleSeatOffset(dxUnit = 0.22f, dyUnit = -0.04f, riderScaleRatio = 0.52f)
                CartoonSeatRole.PASSENGER_1 -> VehicleSeatOffset(dxUnit = -0.20f, dyUnit = -0.06f, riderScaleRatio = 0.52f)
                CartoonSeatRole.PASSENGER_2 -> VehicleSeatOffset(dxUnit = -0.03f, dyUnit = -0.06f, riderScaleRatio = 0.50f)
                CartoonSeatRole.NONE -> VehicleSeatOffset(0f, 0f, 1f)
            }
            CartoonActorKind.BUS -> when (seatRole) {
                CartoonSeatRole.DRIVER -> VehicleSeatOffset(dxUnit = 0.52f, dyUnit = -0.06f, riderScaleRatio = 0.40f)
                CartoonSeatRole.PASSENGER_1 -> VehicleSeatOffset(dxUnit = 0.10f, dyUnit = -0.08f, riderScaleRatio = 0.40f)
                CartoonSeatRole.PASSENGER_2 -> VehicleSeatOffset(dxUnit = -0.28f, dyUnit = -0.08f, riderScaleRatio = 0.40f)
                CartoonSeatRole.NONE -> VehicleSeatOffset(0f, 0f, 1f)
            }
            CartoonActorKind.TRUCK -> when (seatRole) {
                CartoonSeatRole.DRIVER -> VehicleSeatOffset(dxUnit = 0.36f, dyUnit = -0.06f, riderScaleRatio = 0.44f)
                CartoonSeatRole.PASSENGER_1 -> VehicleSeatOffset(dxUnit = -0.18f, dyUnit = -0.24f, riderScaleRatio = 0.44f)
                CartoonSeatRole.PASSENGER_2 -> VehicleSeatOffset(dxUnit = -0.44f, dyUnit = -0.24f, riderScaleRatio = 0.44f)
                CartoonSeatRole.NONE -> VehicleSeatOffset(0f, 0f, 1f)
            }
            CartoonActorKind.BULLOCK_CART -> when (seatRole) {
                CartoonSeatRole.DRIVER -> VehicleSeatOffset(dxUnit = -0.10f, dyUnit = -0.14f, riderScaleRatio = 0.58f)
                CartoonSeatRole.PASSENGER_1 -> VehicleSeatOffset(dxUnit = -0.36f, dyUnit = -0.16f, riderScaleRatio = 0.56f)
                CartoonSeatRole.PASSENGER_2 -> VehicleSeatOffset(dxUnit = -0.52f, dyUnit = -0.16f, riderScaleRatio = 0.54f)
                CartoonSeatRole.NONE -> VehicleSeatOffset(0f, 0f, 1f)
            }
            else -> VehicleSeatOffset(0f, 0f, 1f)
        }
    }

    /**
     * Evaluates the complete transform for [spec] at [globalTimeMs].
     */
    fun evaluateLayerAt(
        spec: CartoonLayerSpec,
        globalTimeMs: Long,
    ): EvaluatedLayerTransform {
        if (!spec.isVisible || globalTimeMs < spec.startMs || globalTimeMs > spec.endMs) {
            return EvaluatedLayerTransform(
                isActiveAtTime = false,
                posX = spec.posX,
                posY = spec.posY,
                scale = spec.scale,
                rotationDeg = spec.rotationDeg,
                opacity = 0f,
            )
        }

        val localMs = (globalTimeMs - spec.startMs).coerceAtLeast(0L)
        val durationMs = spec.durationMs.coerceAtLeast(300L)

        val keyframed = interpolateKeyframes(spec, localMs)
        val preset = evaluatePresetKinematics(spec.animationType, localMs, durationMs)

        // Subtle smooth entry/exit fade transition (140ms) for non-pop clips so layers never pop abruptly
        val edgeTransitionAlpha = if (spec.animationType != CartoonAnimationType.POP_IN_SLIDE_OUT && durationMs >= 700L) {
            val fadeMs = 140f
            val fadeIn = (localMs / fadeMs).coerceIn(0f, 1f)
            val fadeOut = ((durationMs - localMs) / fadeMs).coerceIn(0f, 1f)
            minOf(fadeIn, fadeOut)
        } else {
            1f
        }

        return EvaluatedLayerTransform(
            isActiveAtTime = true,
            posX = (keyframed.posX + preset.offsetXFraction).coerceIn(-0.15f, 1.15f),
            posY = (keyframed.posY + preset.offsetYFraction).coerceIn(-0.15f, 1.15f),
            scale = (keyframed.scale * preset.scaleMultiplier).coerceIn(0.20f, 3.0f),
            rotationDeg = keyframed.rotationDeg + preset.extraRotationDeg,
            opacity = (keyframed.opacity * preset.alphaMultiplier * edgeTransitionAlpha).coerceIn(0f, 1f),
            walkCycle = preset.walkCycle,
            waveCycle = preset.waveCycle,
            breatheScaleY = preset.breatheScaleY,
            forceTalk = preset.forceTalk,
            autoFlipHorizontal = preset.autoFlipHorizontal,
            isSeated = preset.isSeated,
            isSleeping = preset.isSleeping,
            isLaughing = preset.isLaughing,
            isCrying = preset.isCrying,
        )
    }

    /**
     * Smoothly interpolates Position X/Y, Scale, Rotation, and Opacity across [spec.motionKeyframes].
     */
    fun interpolateKeyframes(
        spec: CartoonLayerSpec,
        localTimeMs: Long,
    ): CartoonMotionKeyframe {
        if (spec.motionKeyframes.isEmpty()) {
            return CartoonMotionKeyframe(
                timeOffsetMs = localTimeMs,
                posX = spec.posX,
                posY = spec.posY,
                scale = spec.scale,
                rotationDeg = spec.rotationDeg,
                opacity = spec.opacity,
            )
        }
        val sorted = spec.motionKeyframes.sortedBy { it.timeOffsetMs }
        if (sorted.size == 1 || localTimeMs <= sorted.first().timeOffsetMs) {
            return sorted.first().copy(timeOffsetMs = localTimeMs)
        }
        if (localTimeMs >= sorted.last().timeOffsetMs) {
            return sorted.last().copy(timeOffsetMs = localTimeMs)
        }
        for (i in 0 until sorted.lastIndex) {
            val k0 = sorted[i]
            val k1 = sorted[i + 1]
            if (localTimeMs in k0.timeOffsetMs..k1.timeOffsetMs) {
                val span = (k1.timeOffsetMs - k0.timeOffsetMs).coerceAtLeast(1L).toFloat()
                val rawT = ((localTimeMs - k0.timeOffsetMs).toFloat() / span).coerceIn(0f, 1f)
                val t = applyEasing(rawT, k1.easing)
                return CartoonMotionKeyframe(
                    timeOffsetMs = localTimeMs,
                    posX = k0.posX + (k1.posX - k0.posX) * t,
                    posY = k0.posY + (k1.posY - k0.posY) * t,
                    scale = k0.scale + (k1.scale - k0.scale) * t,
                    rotationDeg = k0.rotationDeg + (k1.rotationDeg - k0.rotationDeg) * t,
                    opacity = (k0.opacity + (k1.opacity - k0.opacity) * t).coerceIn(0f, 1f),
                    easing = k1.easing,
                )
            }
        }
        return sorted.last().copy(timeOffsetMs = localTimeMs)
    }

    /**
     * Applies smooth easing curves for natural cartoon motion interpolation.
     */
    fun applyEasing(rawT: Float, easing: CartoonKeyframeEasing): Float {
        val t = rawT.coerceIn(0f, 1f)
        return when (easing) {
            CartoonKeyframeEasing.LINEAR -> t
            CartoonKeyframeEasing.EASE_IN -> t * t * t
            CartoonKeyframeEasing.EASE_OUT -> 1f - (1f - t).pow(3)
            CartoonKeyframeEasing.EASE_IN_OUT -> t * t * (3f - 2f * t)
            CartoonKeyframeEasing.BOUNCE_OUT -> {
                val n1 = 7.5625f
                val d1 = 2.75f
                when {
                    t < 1f / d1 -> n1 * t * t
                    t < 2f / d1 -> {
                        val u = t - 1.5f / d1
                        n1 * u * u + 0.75f
                    }
                    t < 2.5f / d1 -> {
                        val u = t - 2.25f / d1
                        n1 * u * u + 0.9375f
                    }
                    else -> {
                        val u = t - 2.625f / d1
                        n1 * u * u + 0.984375f
                    }
                }
            }
        }
    }

    /**
     * Computes deterministic animation preset kinematics synchronized with [localMs] and [durationMs].
     */
    fun evaluatePresetKinematics(
        type: CartoonAnimationType,
        localMs: Long,
        durationMs: Long,
    ): PresetKinematics {
        val tSec = localMs / 1000.0
        val progress = (localMs.toFloat() / durationMs.coerceAtLeast(300L).toFloat()).coerceIn(0f, 1f)
        return when (type) {
            CartoonAnimationType.IDLE_BREATHING -> {
                val breathe = 1f + 0.028f * sin(tSec * 2.8).toFloat()
                PresetKinematics(breatheScaleY = breathe)
            }
            CartoonAnimationType.WALK_SLIDE -> {
                val walkPhase = (tSec * 6.5).toFloat()
                val bob = -abs(sin(walkPhase.toDouble())).toFloat() * 0.025f
                val slide = sin(progress * PI).toFloat() * 0.14f - 0.07f
                PresetKinematics(
                    offsetXFraction = slide,
                    offsetYFraction = bob,
                    walkCycle = sin(walkPhase.toDouble()).toFloat(),
                    extraRotationDeg = sin(walkPhase.toDouble()).toFloat() * 2.5f,
                )
            }
            CartoonAnimationType.RUN -> {
                val runPhase = (tSec * 12.0).toFloat()
                val bounce = -abs(sin(runPhase.toDouble())).toFloat() * 0.045f
                val sprintSlide = sin(progress * PI).toFloat() * 0.24f - 0.12f
                PresetKinematics(
                    offsetXFraction = sprintSlide,
                    offsetYFraction = bounce,
                    walkCycle = sin(runPhase.toDouble()).toFloat() * 1.35f,
                    extraRotationDeg = 6.5f + sin(runPhase.toDouble()).toFloat() * 3.5f,
                )
            }
            CartoonAnimationType.PACE_ROAM -> {
                val cyclePeriodMs = 4_200L
                val cycle = (localMs % cyclePeriodMs).toFloat() / cyclePeriodMs.toFloat()
                val goingRight = cycle < 0.5f
                val sweep = if (goingRight) cycle * 2f else (1f - cycle) * 2f
                val roamX = -0.22f + sweep * 0.44f
                val walkPhase = (tSec * 7.2).toFloat()
                val bob = -abs(sin(walkPhase.toDouble())).toFloat() * 0.024f
                PresetKinematics(
                    offsetXFraction = roamX,
                    offsetYFraction = bob,
                    walkCycle = sin(walkPhase.toDouble()).toFloat(),
                    extraRotationDeg = sin(walkPhase.toDouble()).toFloat() * 2.2f,
                    autoFlipHorizontal = !goingRight,
                )
            }
            CartoonAnimationType.SIT -> {
                val breathe = 1f + 0.02f * sin(tSec * 2.4).toFloat()
                PresetKinematics(
                    offsetYFraction = 0.05f,
                    breatheScaleY = breathe,
                    isSeated = true,
                )
            }
            CartoonAnimationType.SLEEP -> {
                val breathe = 1f + 0.032f * sin(tSec * 1.6).toFloat()
                PresetKinematics(
                    offsetYFraction = 0.07f,
                    breatheScaleY = breathe,
                    isSleeping = true,
                )
            }
            CartoonAnimationType.LAUGH_HAPPY -> {
                val laughBounce = abs(sin(tSec * 7.5)).toFloat()
                PresetKinematics(
                    offsetYFraction = -laughBounce * 0.042f,
                    extraRotationDeg = sin(tSec * 7.5).toFloat() * 4.2f,
                    breatheScaleY = 1f + laughBounce * 0.045f,
                    isLaughing = true,
                )
            }
            CartoonAnimationType.CRY_SAD -> {
                val sob = sin(tSec * 22.0).toFloat() * 0.008f
                val slump = sin(tSec * 4.2).toFloat() * 1.8f
                PresetKinematics(
                    offsetXFraction = sob,
                    offsetYFraction = 0.028f,
                    extraRotationDeg = -4.0f + slump,
                    breatheScaleY = 1f + 0.025f * sin(tSec * 2.6).toFloat(),
                    isCrying = true,
                )
            }
            CartoonAnimationType.SLIDE -> {
                // Smooth eased glide across stage from left-offset to target and gentle settle
                val enterP = (localMs / 520f).coerceIn(0f, 1f)
                val easedEnter = applyEasing(enterP, CartoonKeyframeEasing.EASE_OUT)
                val glide = -0.26f * (1f - easedEnter) + sin(tSec * 1.8).toFloat() * 0.015f
                PresetKinematics(
                    offsetXFraction = glide,
                    alphaMultiplier = enterP.coerceIn(0.2f, 1f),
                )
            }
            CartoonAnimationType.BOUNCE -> {
                val b = abs(sin(tSec * 5.2)).toFloat()
                PresetKinematics(
                    offsetYFraction = -b * 0.075f,
                    scaleMultiplier = 1f + (1f - b) * 0.06f,
                )
            }
            CartoonAnimationType.JUMP_FLOAT -> {
                val floatY = -abs(sin(tSec * 3.4)).toFloat() * 0.11f
                val tilt = cos(tSec * 3.4).toFloat() * 4.5f
                PresetKinematics(
                    offsetYFraction = floatY,
                    extraRotationDeg = tilt,
                )
            }
            CartoonAnimationType.WAVE_HAND -> {
                PresetKinematics(
                    breatheScaleY = 1f + 0.02f * sin(tSec * 3.2).toFloat(),
                    waveCycle = sin(tSec * 8.5).toFloat(),
                )
            }
            CartoonAnimationType.TALK_MOUTH_FLAP -> {
                val nod = sin(tSec * 6.0).toFloat() * 2.2f
                PresetKinematics(
                    extraRotationDeg = nod,
                    breatheScaleY = 1f + 0.022f * sin(tSec * 4.5).toFloat(),
                    forceTalk = true,
                )
            }
            CartoonAnimationType.DESK_TYPING -> {
                val headBob = sin(tSec * 9.0).toFloat() * 1.4f
                val tapWave = sin(tSec * 16.0).toFloat()
                PresetKinematics(
                    extraRotationDeg = headBob,
                    breatheScaleY = 1f + 0.018f * sin(tSec * 4.0).toFloat(),
                    waveCycle = tapWave,
                )
            }
            CartoonAnimationType.POINT_EXPLAIN -> {
                val gesture = sin(tSec * 5.2).toFloat()
                PresetKinematics(
                    extraRotationDeg = gesture * 2.0f,
                    breatheScaleY = 1f + 0.020f * sin(tSec * 3.4).toFloat(),
                    waveCycle = gesture,
                    forceTalk = true,
                )
            }
            CartoonAnimationType.SHAKE_REACTION -> {
                val shakeX = sin(tSec * 28.0).toFloat() * 0.024f
                val shakeRot = cos(tSec * 24.0).toFloat() * 6f
                PresetKinematics(
                    offsetXFraction = shakeX,
                    extraRotationDeg = shakeRot,
                )
            }
            CartoonAnimationType.POP_IN_SLIDE_OUT -> {
                val enterP = (localMs / 360f).coerceIn(0f, 1f)
                val exitStart = (durationMs - 380L).coerceAtLeast(360L)
                val exitP = if (localMs > exitStart) {
                    ((localMs - exitStart) / 380f).coerceIn(0f, 1f)
                } else 0f
                val popScale = if (enterP < 1f) {
                    0.35f + 0.73f * sin(enterP * PI * 0.65).toFloat()
                } else 1f
                PresetKinematics(
                    offsetXFraction = exitP * 0.35f,
                    scaleMultiplier = popScale.coerceIn(0.3f, 1.15f),
                    alphaMultiplier = (enterP * (1f - exitP)).coerceIn(0f, 1f),
                )
            }
        }
    }
}
