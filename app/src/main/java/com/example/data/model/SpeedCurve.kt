package com.example.data.model

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToLong

/**
 * Single speed control point along a clip's trimmed source timeline.
 * [positionFraction] is normalized in [0f..1f] across the trimmed source span.
 * [speed] is clamped in [0.25f..4.0f] (< 1.0x slow-motion, > 1.0x fast-motion).
 */
data class SpeedCurvePoint(
    val positionFraction: Float,
    val speed: Float,
)

enum class SpeedCurvePreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val points: List<SpeedCurvePoint>,
) {
    UNIFORM(
        id = "uniform",
        label = "Normal 1.0x",
        subtitle = "Constant clip speed",
        points = listOf(
            SpeedCurvePoint(0.0f, 1.0f),
            SpeedCurvePoint(1.0f, 1.0f),
        ),
    ),
    HERO_SLOWMO(
        id = "hero_slowmo",
        label = "Hero Slow-Mo",
        subtitle = "1.0x → 0.35x → 1.0x",
        points = listOf(
            SpeedCurvePoint(0.0f, 1.0f),
            SpeedCurvePoint(0.28f, 0.35f),
            SpeedCurvePoint(0.72f, 0.35f),
            SpeedCurvePoint(1.0f, 1.0f),
        ),
    ),
    MONTAGE_FAST(
        id = "montage_fast",
        label = "Montage Ramp",
        subtitle = "2.5x → 0.5x → 2.2x",
        points = listOf(
            SpeedCurvePoint(0.0f, 2.5f),
            SpeedCurvePoint(0.35f, 0.5f),
            SpeedCurvePoint(0.65f, 0.5f),
            SpeedCurvePoint(1.0f, 2.2f),
        ),
    ),
    BULLET_TIME(
        id = "bullet_time",
        label = "Bullet Time",
        subtitle = "1.5x → 0.25x → 1.5x",
        points = listOf(
            SpeedCurvePoint(0.0f, 1.5f),
            SpeedCurvePoint(0.35f, 0.25f),
            SpeedCurvePoint(0.65f, 0.25f),
            SpeedCurvePoint(1.0f, 1.5f),
        ),
    ),
    JUMP_CUT(
        id = "jump_cut",
        label = "Speed Burst",
        subtitle = "1.0x → 3.0x → 1.0x",
        points = listOf(
            SpeedCurvePoint(0.0f, 1.0f),
            SpeedCurvePoint(0.30f, 3.0f),
            SpeedCurvePoint(0.70f, 3.0f),
            SpeedCurvePoint(1.0f, 1.0f),
        ),
    ),
    FLASH_IN(
        id = "flash_in",
        label = "Flash In",
        subtitle = "3.5x → 0.75x → 1.0x",
        points = listOf(
            SpeedCurvePoint(0.0f, 3.5f),
            SpeedCurvePoint(0.30f, 0.75f),
            SpeedCurvePoint(1.0f, 1.0f),
        ),
    ),
}

/**
 * Piecewise-linear speed curve / segment controller supporting variable slow-motion (0.25x)
 * and fast-motion (4.0x) on specific parts of a video clip.
 *
 * Uses exact analytical integration of dt = ds / v(s) so output duration, ExoPlayer live
 * preview seeking, and Media3 Transformer export stay mathematically synchronized.
 */
data class SpeedCurve(
    val points: List<SpeedCurvePoint>,
) {
    val normalizedPoints: List<SpeedCurvePoint> = normalize(points)

    val isUniform: Boolean
        get() {
            val first = normalizedPoints.first().speed
            return normalizedPoints.all { abs(it.speed - first) < 0.02f }
        }

    val isIdentity: Boolean
        get() = isUniform && abs(normalizedPoints.first().speed - 1.0f) < 0.02f

    val hasSlowMotionSegment: Boolean
        get() = normalizedPoints.any { it.speed < 0.96f }

    val hasFastMotionSegment: Boolean
        get() = normalizedPoints.any { it.speed > 1.04f }

    /**
     * Effective average playback multiplier (sourceSpan / outputDuration).
     */
    val averageSpeed: Float
        get() {
            val refSource = 10_000L
            val out = computeOutputDurationMs(refSource).coerceAtLeast(1L)
            return (refSource.toFloat() / out.toFloat()).coerceIn(MIN_SPEED, MAX_SPEED)
        }

    /**
     * Exact output duration in milliseconds when this speed curve is applied to [sourceSpanMs].
     * For each piecewise-linear segment with source length ds and endpoint speeds v0 -> v1:
     *   if v0 ~= v1: dt = ds / v0
     *   else:        dt = ds * ln(v1 / v0) / (v1 - v0)
     */
    fun computeOutputDurationMs(sourceSpanMs: Long): Long {
        if (sourceSpanMs <= 0L) return 300L
        var totalOutputMs = 0.0
        val pts = normalizedPoints
        for (i in 0 until pts.lastIndex) {
            val p0 = pts[i]
            val p1 = pts[i + 1]
            val ds = (p1.positionFraction - p0.positionFraction).coerceAtLeast(0f) * sourceSpanMs.toDouble()
            if (ds <= 0.0) continue
            totalOutputMs += integrateSegmentDuration(ds, p0.speed.toDouble(), p1.speed.toDouble())
        }
        return totalOutputMs.roundToLong().coerceAtLeast(300L)
    }

    /**
     * Returns the interpolated playback speed at normalized [sourceFraction] in [0f..1f].
     */
    fun speedAtSourceFraction(sourceFraction: Float): Float {
        val f = sourceFraction.coerceIn(0f, 1f)
        val pts = normalizedPoints
        for (i in 0 until pts.lastIndex) {
            val p0 = pts[i]
            val p1 = pts[i + 1]
            if (f <= p1.positionFraction || i == pts.lastIndex - 1) {
                val span = (p1.positionFraction - p0.positionFraction).coerceAtLeast(0.0001f)
                val t = ((f - p0.positionFraction) / span).coerceIn(0f, 1f)
                return (p0.speed + (p1.speed - p0.speed) * t).coerceIn(MIN_SPEED, MAX_SPEED)
            }
        }
        return pts.last().speed.coerceIn(MIN_SPEED, MAX_SPEED)
    }

    /**
     * Maps a timeline offset [timelineOffsetMs] within the clip's output duration back into
     * a source offset (relative to clip.trimStartMs) in [0..sourceSpanMs].
     */
    fun sourceOffsetForTimelineOffset(
        timelineOffsetMs: Long,
        sourceSpanMs: Long,
        isReversed: Boolean = false,
    ): Long {
        if (sourceSpanMs <= 0L) return 0L
        val outputDur = computeOutputDurationMs(sourceSpanMs).coerceAtLeast(1L)
        val clampedTimeline = timelineOffsetMs.coerceIn(0L, outputDur).toDouble()
        val pts = normalizedPoints

        var accumOutMs = 0.0
        var forwardSourceMs = sourceSpanMs.toDouble()

        for (i in 0 until pts.lastIndex) {
            val p0 = pts[i]
            val p1 = pts[i + 1]
            val segSourceStart = p0.positionFraction * sourceSpanMs.toDouble()
            val ds = (p1.positionFraction - p0.positionFraction).coerceAtLeast(0f) * sourceSpanMs.toDouble()
            if (ds <= 0.0) continue
            val segOutMs = integrateSegmentDuration(ds, p0.speed.toDouble(), p1.speed.toDouble())

            if (clampedTimeline <= accumOutMs + segOutMs || i == pts.lastIndex - 1) {
                val localOut = (clampedTimeline - accumOutMs).coerceIn(0.0, segOutMs)
                val localSource = invertSegmentDuration(localOut, ds, p0.speed.toDouble(), p1.speed.toDouble())
                forwardSourceMs = (segSourceStart + localSource).coerceIn(0.0, sourceSpanMs.toDouble())
                break
            }
            accumOutMs += segOutMs
        }

        val resolved = forwardSourceMs.roundToLong().coerceIn(0L, sourceSpanMs)
        return if (isReversed) (sourceSpanMs - resolved).coerceIn(0L, sourceSpanMs) else resolved
    }

    /**
     * Maps a source offset (relative to clip.trimStartMs) into the corresponding output
     * timeline offset in [0..outputDurationMs].
     */
    fun timelineOffsetForSourceOffset(
        sourceOffsetMs: Long,
        sourceSpanMs: Long,
    ): Long {
        if (sourceSpanMs <= 0L) return 0L
        val clampedSource = sourceOffsetMs.coerceIn(0L, sourceSpanMs).toDouble()
        val pts = normalizedPoints
        var accumOutMs = 0.0

        for (i in 0 until pts.lastIndex) {
            val p0 = pts[i]
            val p1 = pts[i + 1]
            val segStart = p0.positionFraction * sourceSpanMs.toDouble()
            val segEnd = p1.positionFraction * sourceSpanMs.toDouble()
            val ds = (segEnd - segStart).coerceAtLeast(0.0)
            if (ds <= 0.0) continue

            if (clampedSource >= segEnd) {
                accumOutMs += integrateSegmentDuration(ds, p0.speed.toDouble(), p1.speed.toDouble())
            } else {
                val partialDs = (clampedSource - segStart).coerceIn(0.0, ds)
                val frac = (partialDs / ds).coerceIn(0.0, 1.0)
                val vAtEnd = p0.speed + (p1.speed - p0.speed) * frac
                accumOutMs += integrateSegmentDuration(partialDs, p0.speed.toDouble(), vAtEnd)
                break
            }
        }
        return accumOutMs.roundToLong().coerceAtLeast(0L)
    }

    /**
     * Returns the instantaneous playback rate at a given timeline offset.
     */
    fun speedAtTimelineOffset(
        timelineOffsetMs: Long,
        sourceSpanMs: Long,
        isReversed: Boolean = false,
    ): Float {
        if (sourceSpanMs <= 0L) return normalizedPoints.first().speed
        val srcOffset = sourceOffsetForTimelineOffset(timelineOffsetMs, sourceSpanMs, isReversed = isReversed)
        return speedAtSourceFraction(srcOffset.toFloat() / sourceSpanMs.toFloat())
    }

    /**
     * Adds a new control point at [fraction] with [speed] (or interpolates existing speed if null).
     * Returns the updated curve and the index of the newly added point.
     */
    fun withPointAdded(fraction: Float, speed: Float? = null): Pair<SpeedCurve, Int> {
        val clampedFrac = fraction.coerceIn(0.04f, 0.96f)
        val pts = normalizedPoints.toMutableList()
        // If too close to an existing point, nudge slightly
        var targetFrac = clampedFrac
        if (pts.any { abs(it.positionFraction - targetFrac) < 0.04f }) {
            // Pick midpoint of the largest gap
            var bestIdx = 0
            var bestGap = -1f
            for (i in 0 until pts.lastIndex) {
                val gap = pts[i + 1].positionFraction - pts[i].positionFraction
                if (gap > bestGap) {
                    bestGap = gap
                    bestIdx = i
                }
            }
            if (bestGap < 0.08f) return this to bestIdx
            targetFrac = (pts[bestIdx].positionFraction + pts[bestIdx + 1].positionFraction) / 2f
        }
        val targetSpeed = (speed ?: speedAtSourceFraction(targetFrac)).coerceIn(MIN_SPEED, MAX_SPEED)
        pts.add(SpeedCurvePoint(targetFrac, targetSpeed))
        val updated = SpeedCurve(pts)
        val newIndex = updated.normalizedPoints.indexOfFirst { abs(it.positionFraction - targetFrac) < 0.005f }
            .takeIf { it >= 0 } ?: (updated.normalizedPoints.lastIndex - 1).coerceAtLeast(0)
        return updated to newIndex
    }

    /**
     * Inserts a distinct slow-motion or fast-motion segment region centered at [centerFraction].
     */
    fun withSegmentRegion(
        centerFraction: Float,
        halfWidth: Float = 0.14f,
        segmentSpeed: Float,
    ): Pair<SpeedCurve, Int> {
        val c = centerFraction.coerceIn(0.18f, 0.82f)
        val left = (c - halfWidth).coerceIn(0.10f, c - 0.05f)
        val right = (c + halfWidth).coerceIn(c + 0.05f, 0.90f)
        val clampedSpeed = segmentSpeed.coerceIn(MIN_SPEED, MAX_SPEED)
        val leftShoulder = (left - 0.04f).coerceAtLeast(0.05f)
        val rightShoulder = (right + 0.04f).coerceAtMost(0.95f)
        val leftBaseSpeed = speedAtSourceFraction(leftShoulder)
        val rightBaseSpeed = speedAtSourceFraction(rightShoulder)

        val base = normalizedPoints.filterNot {
            it.positionFraction in (leftShoulder - 0.01f)..(rightShoulder + 0.01f) &&
                it.positionFraction > 0.001f &&
                it.positionFraction < 0.999f
        }.toMutableList()

        if (leftShoulder > 0.04f) {
            base.add(SpeedCurvePoint(leftShoulder, leftBaseSpeed))
        }
        base.add(SpeedCurvePoint(left, clampedSpeed))
        base.add(SpeedCurvePoint(right, clampedSpeed))
        if (rightShoulder < 0.96f) {
            base.add(SpeedCurvePoint(rightShoulder, rightBaseSpeed))
        }
        val updated = SpeedCurve(base)
        val idx = updated.normalizedPoints.indexOfFirst { abs(it.positionFraction - left) < 0.01f }
            .takeIf { it >= 0 } ?: 0
        return updated to idx
    }

    fun withPointUpdated(index: Int, newFraction: Float? = null, newSpeed: Float? = null): SpeedCurve {
        val pts = normalizedPoints.toMutableList()
        if (index !in pts.indices) return this
        val current = pts[index]
        val updatedFrac = when {
            index == 0 -> 0f
            index == pts.lastIndex -> 1f
            newFraction != null -> {
                val minF = pts[index - 1].positionFraction + 0.04f
                val maxF = pts[index + 1].positionFraction - 0.04f
                if (minF >= maxF) current.positionFraction else newFraction.coerceIn(minF, maxF)
            }
            else -> current.positionFraction
        }
        val updatedSpeed = (newSpeed ?: current.speed).coerceIn(MIN_SPEED, MAX_SPEED)
        pts[index] = SpeedCurvePoint(updatedFrac, updatedSpeed)
        return SpeedCurve(pts)
    }

    fun withPointRemoved(index: Int): Pair<SpeedCurve, Int> {
        val pts = normalizedPoints.toMutableList()
        if (pts.size <= 2 || index <= 0 || index >= pts.lastIndex) return this to index.coerceIn(0, pts.lastIndex)
        pts.removeAt(index)
        val next = SpeedCurve(pts)
        return next to (index - 1).coerceIn(0, next.normalizedPoints.lastIndex)
    }

    /**
     * Compact persistent string format stored in Room (`MediaClipEntity.speedCurveData`).
     * Empty string when curve is uniform to keep legacy rows tiny and backward-compatible.
     */
    fun serialize(): String {
        if (isUniform) return ""
        return normalizedPoints.joinToString("|") { pt ->
            String.format(Locale.US, "%.3f:%.2f", pt.positionFraction, pt.speed)
        }
    }

    /**
     * Builds a Media3 [SpeedProvider] stepping smoothly along this speed curve across
     * [sourceSpanMs] so Media3 Transformer's `createExperimentalSpeedChangingEffect` renders
     * synchronized variable-speed video + audio!
     */
    @OptIn(UnstableApi::class)
    fun toMedia3SpeedProvider(sourceSpanMs: Long): SpeedProvider {
        if (isUniform || sourceSpanMs <= 0L) {
            val constant = normalizedPoints.first().speed.coerceIn(MIN_SPEED, MAX_SPEED)
            return object : SpeedProvider {
                override fun getSpeed(timeUs: Long): Float = constant
                override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = C.TIME_UNSET
            }
        }

        val totalUs = (sourceSpanMs * 1_000L).coerceAtLeast(100_000L)
        // Quantize the continuous curve into smooth discrete slices (18–36 steps depending on duration)
        val stepCount = ((sourceSpanMs / 250L).toInt()).coerceIn(12, 36)
        val boundariesUs = LongArray(stepCount) { idx ->
            (idx.toLong() * totalUs) / stepCount.toLong()
        }
        val stepSpeeds = FloatArray(stepCount) { idx ->
            val midFraction = (idx + 0.5f) / stepCount.toFloat()
            speedAtSourceFraction(midFraction).coerceIn(MIN_SPEED, MAX_SPEED)
        }

        // Collapse adjacent steps that have effectively identical speed so Media3 gets minimal transitions
        val compactStarts = mutableListOf<Long>()
        val compactSpeeds = mutableListOf<Float>()
        for (i in 0 until stepCount) {
            if (compactSpeeds.isEmpty() || abs(compactSpeeds.last() - stepSpeeds[i]) >= 0.03f) {
                compactStarts.add(boundariesUs[i])
                compactSpeeds.add(stepSpeeds[i])
            }
        }

        return object : SpeedProvider {
            override fun getSpeed(timeUs: Long): Float {
                val t = timeUs.coerceAtLeast(0L)
                var chosen = compactSpeeds.first()
                for (i in compactStarts.indices) {
                    if (t >= compactStarts[i]) {
                        chosen = compactSpeeds[i]
                    } else {
                        break
                    }
                }
                return chosen
            }

            override fun getNextSpeedChangeTimeUs(timeUs: Long): Long {
                val t = timeUs.coerceAtLeast(0L)
                for (i in 1 until compactStarts.size) {
                    if (compactStarts[i] > t) {
                        return compactStarts[i]
                    }
                }
                return C.TIME_UNSET
            }
        }
    }

    companion object {
        const val MIN_SPEED = 0.25f
        const val MAX_SPEED = 4.0f
        const val MAX_POINTS = 10

        val SPEED_PRESETS = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f, 4.0f)

        fun uniform(speed: Float): SpeedCurve {
            val s = speed.coerceIn(MIN_SPEED, MAX_SPEED)
            return SpeedCurve(
                listOf(
                    SpeedCurvePoint(0f, s),
                    SpeedCurvePoint(1f, s),
                )
            )
        }

        fun fromPreset(preset: SpeedCurvePreset): SpeedCurve = SpeedCurve(preset.points)

        fun parse(raw: String, fallbackUniformSpeed: Float = 1f): SpeedCurve {
            if (raw.isBlank()) return uniform(fallbackUniformSpeed)
            val parsed = raw.split('|').mapNotNull { token ->
                val parts = token.split(':')
                if (parts.size != 2) return@mapNotNull null
                val frac = parts[0].toFloatOrNull() ?: return@mapNotNull null
                val spd = parts[1].toFloatOrNull() ?: return@mapNotNull null
                SpeedCurvePoint(
                    positionFraction = frac.coerceIn(0f, 1f),
                    speed = spd.coerceIn(MIN_SPEED, MAX_SPEED),
                )
            }
            return if (parsed.size >= 2) SpeedCurve(parsed) else uniform(fallbackUniformSpeed)
        }

        private fun normalize(raw: List<SpeedCurvePoint>): List<SpeedCurvePoint> {
            if (raw.isEmpty()) {
                return listOf(SpeedCurvePoint(0f, 1f), SpeedCurvePoint(1f, 1f))
            }
            val sorted = raw
                .map {
                    SpeedCurvePoint(
                        positionFraction = it.positionFraction.coerceIn(0f, 1f),
                        speed = it.speed.coerceIn(MIN_SPEED, MAX_SPEED),
                    )
                }
                .sortedBy { it.positionFraction }
                .take(MAX_POINTS)
                .toMutableList()

            if (sorted.first().positionFraction > 0.001f) {
                sorted.add(0, SpeedCurvePoint(0f, sorted.first().speed))
            } else {
                sorted[0] = sorted[0].copy(positionFraction = 0f)
            }
            if (sorted.last().positionFraction < 0.999f) {
                sorted.add(SpeedCurvePoint(1f, sorted.last().speed))
            } else {
                sorted[sorted.lastIndex] = sorted.last().copy(positionFraction = 1f)
            }
            return sorted
        }

        private fun integrateSegmentDuration(ds: Double, v0: Double, v1: Double): Double {
            val safeV0 = v0.coerceIn(MIN_SPEED.toDouble(), MAX_SPEED.toDouble())
            val safeV1 = v1.coerceIn(MIN_SPEED.toDouble(), MAX_SPEED.toDouble())
            if (abs(safeV1 - safeV0) < 0.001) {
                return ds / safeV0
            }
            return ds * ln(safeV1 / safeV0) / (safeV1 - safeV0)
        }

        private fun invertSegmentDuration(dt: Double, ds: Double, v0: Double, v1: Double): Double {
            val safeV0 = v0.coerceIn(MIN_SPEED.toDouble(), MAX_SPEED.toDouble())
            val safeV1 = v1.coerceIn(MIN_SPEED.toDouble(), MAX_SPEED.toDouble())
            if (abs(safeV1 - safeV0) < 0.001) {
                return (dt * safeV0).coerceIn(0.0, ds)
            }
            val k = (safeV1 - safeV0) / ds
            // Inverse of dt = (1/k) * ln((v0 + k*s) / v0) -> s = v0 * (exp(k*dt) - 1) / k
            val s = safeV0 * (exp(k * dt) - 1.0) / k
            return s.coerceIn(0.0, ds)
        }
    }
}
