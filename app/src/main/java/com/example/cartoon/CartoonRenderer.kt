package com.example.cartoon

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.StudioFont
import com.example.data.model.TrackType
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Evaluates audio-reactive lip-sync mouth openness (0f..1f) and viseme mouth shapes from active
 * AUD timeline tracks and project playback time, supporting Talking/Silent & Mouth Flap toggles.
 */
object AudioLipSyncEvaluator {

    fun evaluateMouthOpenness(
        globalTimeMs: Long,
        audioItems: List<TimelineTrackItemEntity>,
        lipSyncEnabled: Boolean,
        isTalkingState: Boolean,
    ): Float {
        return evaluateLipSyncState(
            globalTimeMs = globalTimeMs,
            audioItems = audioItems,
            lipSyncEnabled = lipSyncEnabled,
            talkingEnabled = isTalkingState,
            mouthFlapEnabled = true,
            mouthShapeOverride = CartoonMouthShape.AUTO,
        ).openness
    }

    fun evaluateLipSyncState(
        globalTimeMs: Long,
        audioItems: List<TimelineTrackItemEntity>,
        lipSyncEnabled: Boolean,
        talkingEnabled: Boolean,
        mouthFlapEnabled: Boolean = true,
        mouthShapeOverride: CartoonMouthShape = CartoonMouthShape.AUTO,
        assignedAudioTrackId: Long? = null,
    ): LipSyncFrameState {
        var peakEnergy = 0f
        var foundActiveAudio = false
        val hasAssignedTrackInProject = assignedAudioTrackId != null && audioItems.any { it.id == assignedAudioTrackId }
        val candidateAudioItems = if (assignedAudioTrackId != null) {
            audioItems.filter { it.id == assignedAudioTrackId }
        } else {
            audioItems
        }
        if (lipSyncEnabled && candidateAudioItems.isNotEmpty()) {
            for (item in candidateAudioItems) {
                if (item.trackType != TrackType.AUDIO.id || item.isMuted || item.volume <= 0.02f) continue
                if (globalTimeMs < item.startMs || globalTimeMs > item.endMs) continue
                val peaks = item.parsedWaveform()
                if (peaks.isEmpty()) continue
                foundActiveAudio = true
                val progress = ((globalTimeMs - item.startMs).toFloat() / item.durationMs.coerceAtLeast(1L).toFloat())
                    .coerceIn(0f, 0.999f)
                val exactIdx = progress * (peaks.size - 1).coerceAtLeast(1)
                val idx0 = exactIdx.toInt().coerceIn(0, peaks.lastIndex)
                val idx1 = (idx0 + 1).coerceIn(0, peaks.lastIndex)
                val frac = exactIdx - idx0
                val rawPeak = peaks[idx0] * (1f - frac) + peaks[idx1] * frac
                val voiceBoost = if (item.audioCategory == "voice") 1.35f else 1.0f
                val weighted = (rawPeak * item.volume.coerceIn(0.2f, 2f) * voiceBoost).coerceIn(0f, 1f)
                if (weighted > peakEnergy) peakEnergy = weighted
            }
        }

        val audioOpenness = if (foundActiveAudio) {
            val micro = 0.85f + 0.15f * sin(globalTimeMs * 0.032f)
            ((peakEnergy - 0.08f) / 0.72f * micro).coerceIn(0f, 1f)
        } else {
            0f
        }

        // Manual viseme override when not AUTO
        if (mouthShapeOverride != CartoonMouthShape.AUTO) {
            val forcedOpen = when (mouthShapeOverride) {
                CartoonMouthShape.CLOSED -> 0f
                CartoonMouthShape.TEETH_FV -> 0.24f
                CartoonMouthShape.SMALL_O -> 0.42f
                CartoonMouthShape.ROUND_OO -> 0.52f
                CartoonMouthShape.SMILE_EE -> 0.56f
                CartoonMouthShape.WIDE_AH -> 0.90f
                CartoonMouthShape.AUTO -> 0f
            }
            return LipSyncFrameState(
                openness = forcedOpen,
                mouthShape = mouthShapeOverride,
                isTalkingActive = forcedOpen > 0.05f,
                audioEnergy = peakEnergy,
            )
        }

        val openness = when {
            foundActiveAudio -> audioOpenness
            hasAssignedTrackInProject && lipSyncEnabled -> 0f
            talkingEnabled && mouthFlapEnabled -> {
                val tSec = globalTimeMs / 1000.0
                val wave = 0.52 + 0.34 * sin(tSec * 14.5) + 0.22 * sin(tSec * 23.0 + 1.1) + 0.12 * cos(tSec * 7.2)
                val syllableGate = if (sin(tSec * 3.1) > -0.68) 1.0 else 0.15
                (wave * syllableGate).toFloat().coerceIn(0.06f, 0.96f)
            }
            talkingEnabled -> 0.45f
            else -> 0f
        }

        val resolvedViseme = if (openness <= 0.06f) {
            CartoonMouthShape.CLOSED
        } else {
            val phonemeStep = ((globalTimeMs / 130L) % 5L).toInt()
            when {
                openness > 0.72f -> CartoonMouthShape.WIDE_AH
                openness > 0.48f -> when (phonemeStep) {
                    0, 3 -> CartoonMouthShape.SMILE_EE
                    1 -> CartoonMouthShape.ROUND_OO
                    else -> CartoonMouthShape.WIDE_AH
                }
                openness > 0.24f -> when (phonemeStep) {
                    0, 2 -> CartoonMouthShape.SMALL_O
                    1, 4 -> CartoonMouthShape.ROUND_OO
                    else -> CartoonMouthShape.TEETH_FV
                }
                else -> CartoonMouthShape.TEETH_FV
            }
        }

        return LipSyncFrameState(
            openness = openness,
            mouthShape = resolvedViseme,
            isTalkingActive = openness > 0.06f,
            audioEnergy = peakEnergy,
        )
    }
}

/**
 * Procedural 2D Cartoon Vector Renderer shared across:
 * 1. CartoonStudioScreen interactive multi-layer Canvas
 * 2. VideoPreviewStage live timeline preview
 * 3. VideoRenderer (Media3 Export Studio MP4 output)
 */
object CartoonRenderer {

    private const val INK_COLOR = 0xFF141824.toInt()

    private data class AnimationKinematics(
        val offsetXFraction: Float = 0f,
        val offsetYFraction: Float = 0f,
        val scaleMultiplier: Float = 1f,
        val extraRotationDeg: Float = 0f,
        val alpha: Float = 1f,
        val walkCycle: Float = 0f,
        val waveCycle: Float = 0f,
        val breatheScaleY: Float = 1f,
        val forceTalk: Boolean = false,
        val isSeated: Boolean = false,
        val isSleeping: Boolean = false,
        val isLaughing: Boolean = false,
        val isCrying: Boolean = false,
    )

    // -------------------------------------------------------------------------
    // Scene Backgrounds (Built-In Illustrated Scenes + High-Res PNG Export)
    // -------------------------------------------------------------------------

    fun drawSceneBackground(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: CartoonBackgroundStyle,
        timeMs: Long = 0L,
    ) {
        if (width <= 1f || height <= 1f) return
        when (style) {
            CartoonBackgroundStyle.OFFICE_DESK -> CartoonStoryOverlayRenderer.drawOfficeDeskScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.DUKAAN_SHOP -> CartoonAnimalsVehiclesRenderer.drawDukaanShopScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.VILLAGE_HILLS -> drawVillageHillsScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.COZY_ROOM -> drawCozyRoomScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.CITY_STREET -> drawCityStreetScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.CLASSROOM -> drawClassroomScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.SCHOOL -> drawSchoolScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.STREET -> drawStreetScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.STUDIO -> drawStudioScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.GREEN_SCREEN -> drawGreenScreenScene(canvas, width, height)
            CartoonBackgroundStyle.PARK -> drawParkScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.FOREST_JUNGLE -> CartoonAnimalsVehiclesRenderer.drawForestJungleScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.MARKET_BAZAAR -> CartoonAnimalsVehiclesRenderer.drawMarketBazaarScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.NIGHT_ROOFTOP -> CartoonAnimalsVehiclesRenderer.drawNightRooftopScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.NIGHT_SKY -> drawNightSkyScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.CUSTOM_MEDIA -> drawStudioBackdropFallback(canvas, width, height)
        }
    }

    suspend fun renderBackgroundBitmapToFile(
        context: Context,
        projectId: Long,
        style: CartoonBackgroundStyle,
        width: Int = 1080,
        height: Int = 1920,
    ): File = withContext(Dispatchers.IO) {
        val safeW = (width.coerceIn(540, 1920) / 2) * 2
        val safeH = (height.coerceIn(540, 1920) / 2) * 2
        val bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawSceneBackground(canvas, safeW.toFloat(), safeH.toFloat(), style, timeMs = 1_200L)

        val dir = File(context.filesDir, "projects/project_$projectId/cartoon_scenes")
        if (!dir.exists()) dir.mkdirs()
        val outFile = File(dir, "scene_${style.id}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 96, fos)
        }
        bmp.recycle()
        outFile
    }

    private fun drawStudioBackdropFallback(canvas: Canvas, w: Float, h: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0xFF0A1228.toInt(), 0xFF122347.toInt(), 0xFF070C18.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
    }

    private fun drawSchoolScene(canvas: Canvas, w: Float, h: Float, timeMs: Long) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = INK_COLOR
            strokeWidth = max(2.2f, min(w, h) * 0.0045f)
            strokeJoin = Paint.Join.ROUND
        }
        val tSec = timeMs / 1000f

        // Morning blue sky
        paint.shader = LinearGradient(
            0f, 0f, 0f, h * 0.62f,
            intArrayOf(0xFF38BDF8.toInt(), 0xFFBAE6FD.toInt(), 0xFFFFF7ED.toInt()),
            floatArrayOf(0f, 0.65f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        val drift = ((tSec * 9f) % (w * 1.2f))
        drawCloud(canvas, ((w * 0.20f + drift) % (w * 1.2f)) - w * 0.1f, h * 0.12f, min(w, h) * 0.055f)
        drawCloud(canvas, ((w * 0.72f + drift * 0.6f) % (w * 1.2f)) - w * 0.1f, h * 0.18f, min(w, h) * 0.045f)

        // Campus lawn & courtyard walkway
        paint.color = 0xFF66BB6A.toInt()
        canvas.drawRect(0f, h * 0.58f, w, h, paint)
        paint.color = 0xFFCBD5E1.toInt()
        val walkway = Path().apply {
            moveTo(w * 0.42f, h * 0.62f)
            lineTo(w * 0.58f, h * 0.62f)
            lineTo(w * 0.72f, h)
            lineTo(w * 0.28f, h)
            close()
        }
        canvas.drawPath(walkway, paint)

        // Brick School Building
        val bLeft = w * 0.14f
        val bRight = w * 0.86f
        val bTop = h * 0.34f
        val bBottom = h * 0.63f
        paint.color = 0xFFD97757.toInt()
        canvas.drawRect(bLeft, bTop, bRight, bBottom, paint)
        canvas.drawRect(bLeft, bTop, bRight, bBottom, stroke)

        // Roof & Bell Clock Tower
        val roof = Path().apply {
            moveTo(bLeft - w * 0.03f, bTop)
            lineTo(w * 0.5f, h * 0.24f)
            lineTo(bRight + w * 0.03f, bTop)
            close()
        }
        paint.color = 0xFF7C2D12.toInt()
        canvas.drawPath(roof, paint)
        canvas.drawPath(roof, stroke)

        // Center clock medallion
        val clockR = min(w, h) * 0.042f
        paint.color = 0xFFFFFFFF.toInt()
        canvas.drawCircle(w * 0.5f, h * 0.31f, clockR, paint)
        canvas.drawCircle(w * 0.5f, h * 0.31f, clockR, stroke)
        canvas.drawLine(w * 0.5f, h * 0.31f, w * 0.5f, h * 0.31f - clockR * 0.6f, stroke)
        canvas.drawLine(w * 0.5f, h * 0.31f, w * 0.5f + clockR * 0.48f, h * 0.31f, stroke)

        // Arched school double door
        paint.color = 0xFF451A03.toInt()
        val doorRect = RectF(w * 0.44f, bBottom - (bBottom - bTop) * 0.46f, w * 0.56f, bBottom)
        canvas.drawRoundRect(doorRect, 12f, 12f, paint)
        canvas.drawRoundRect(doorRect, 12f, 12f, stroke)

        // Classroom windows
        paint.color = 0xFFBAE6FD.toInt()
        listOf(0.20f, 0.31f, 0.63f, 0.74f).forEach { wx ->
            val win = RectF(w * wx, bTop + (bBottom - bTop) * 0.25f, w * (wx + 0.07f), bTop + (bBottom - bTop) * 0.62f)
            canvas.drawRect(win, paint)
            canvas.drawRect(win, stroke)
        }

        // Flagpole on right courtyard
        val poleX = w * 0.88f
        canvas.drawLine(poleX, h * 0.28f, poleX, h * 0.66f, stroke)
        paint.color = 0xFFF59E0B.toInt()
        val wave = sin(tSec * 4.5f) * 6f
        val flag = Path().apply {
            moveTo(poleX, h * 0.29f)
            lineTo(poleX + w * 0.09f, h * 0.31f + wave)
            lineTo(poleX, h * 0.35f)
            close()
        }
        canvas.drawPath(flag, paint)
        canvas.drawPath(flag, stroke)
    }

    private fun drawStreetScene(canvas: Canvas, w: Float, h: Float, timeMs: Long) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = INK_COLOR
            strokeWidth = max(2.2f, min(w, h) * 0.0045f)
        }
        val tSec = timeMs / 1000f

        // Daylight street sky
        paint.shader = LinearGradient(
            0f, 0f, 0f, h * 0.58f,
            intArrayOf(0xFF60A5FA.toInt(), 0xFFBFDBFE.toInt(), 0xFFE0F2FE.toInt()),
            floatArrayOf(0f, 0.6f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        val drift = ((tSec * 10f) % (w * 1.2f))
        drawCloud(canvas, ((w * 0.28f + drift) % (w * 1.2f)) - w * 0.1f, h * 0.14f, min(w, h) * 0.052f)

        // Colorful daytime neighborhood shopfronts
        val shops = listOf(
            Triple(0.02f..0.32f, 0xFFFB923C.toInt(), 0xFFEF4444.toInt()),
            Triple(0.34f..0.66f, 0xFF34D399.toInt(), 0xFF059669.toInt()),
            Triple(0.68f..0.98f, 0xFFFBBF24.toInt(), 0xFF2563EB.toInt()),
        )
        shops.forEach { (xr, wallCol, awningCol) ->
            val top = h * 0.34f
            val bot = h * 0.64f
            paint.color = wallCol
            canvas.drawRect(w * xr.start, top, w * xr.endInclusive, bot, paint)
            canvas.drawRect(w * xr.start, top, w * xr.endInclusive, bot, stroke)
            // Striped shop awning
            paint.color = awningCol
            canvas.drawRect(w * xr.start, top + (bot - top) * 0.32f, w * xr.endInclusive, top + (bot - top) * 0.48f, paint)
            canvas.drawRect(w * xr.start, top + (bot - top) * 0.32f, w * xr.endInclusive, top + (bot - top) * 0.48f, stroke)
            // Shop window
            paint.color = 0xFFE0F2FE.toInt()
            canvas.drawRect(
                w * (xr.start + 0.04f),
                top + (bot - top) * 0.54f,
                w * (xr.endInclusive - 0.04f),
                bot - (bot - top) * 0.08f,
                paint,
            )
            canvas.drawRect(
                w * (xr.start + 0.04f),
                top + (bot - top) * 0.54f,
                w * (xr.endInclusive - 0.04f),
                bot - (bot - top) * 0.08f,
                stroke,
            )
        }

        // Sidewalk & Asphalt road with dashed center stripes
        paint.color = 0xFFD6D3D1.toInt()
        canvas.drawRect(0f, h * 0.64f, w, h * 0.74f, paint)
        paint.color = 0xFF334155.toInt()
        canvas.drawRect(0f, h * 0.74f, w, h, paint)
        paint.color = 0xFFFACC15.toInt()
        for (i in 0..4) {
            val sx = w * (0.06f + i * 0.21f)
            canvas.drawRoundRect(RectF(sx, h * 0.85f, sx + w * 0.12f, h * 0.875f), 6f, 6f, paint)
        }
    }

    private fun drawStudioScene(canvas: Canvas, w: Float, h: Float, timeMs: Long) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val tSec = timeMs / 1000f

        // Cyclorama studio gradient backdrop
        paint.shader = LinearGradient(
            0f, 0f, 0f, h * 0.72f,
            intArrayOf(0xFF0F172A.toInt(), 0xFF1E293B.toInt(), 0xFF334155.toInt()),
            floatArrayOf(0f, 0.6f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Studio stage floor with subtle reflection sheen
        paint.shader = LinearGradient(
            0f, h * 0.68f, 0f, h,
            intArrayOf(0xFF1E293B.toInt(), 0xFF0B1120.toInt()),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, h * 0.68f, w, h, paint)
        paint.shader = null

        // Center stage spotlight glow
        val pulse = 0.92f + 0.08f * sin(tSec * 2.5f)
        paint.shader = RadialGradient(
            w * 0.5f, h * 0.58f, min(w, h) * 0.55f * pulse,
            intArrayOf(0x6638BDF8, 0x227C3AED, 0x00000000),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(w * 0.5f, h * 0.58f, min(w, h) * 0.55f * pulse, paint)
        paint.shader = null

        // Overhead truss bar + dual glowing studio softboxes
        paint.color = 0xFF0F172A.toInt()
        canvas.drawRect(0f, h * 0.05f, w, h * 0.08f, paint)
        listOf(0.22f, 0.78f).forEach { lx ->
            val cone = Path().apply {
                moveTo(w * (lx - 0.05f), h * 0.14f)
                lineTo(w * (lx + 0.05f), h * 0.14f)
                lineTo(w * (lx + 0.24f), h * 0.74f)
                lineTo(w * (lx - 0.24f), h * 0.74f)
                close()
            }
            paint.color = 0x1AFFFBEB
            canvas.drawPath(cone, paint)

            paint.color = 0xFF1E293B.toInt()
            canvas.drawRoundRect(RectF(w * (lx - 0.08f), h * 0.07f, w * (lx + 0.08f), h * 0.15f), 8f, 8f, paint)
            paint.color = 0xFFFEF3C7.toInt()
            canvas.drawRoundRect(RectF(w * (lx - 0.065f), h * 0.085f, w * (lx + 0.065f), h * 0.14f), 6f, 6f, paint)
        }
    }

    private fun drawGreenScreenScene(canvas: Canvas, w: Float, h: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        // Pure evenly-lit broadcast chroma key green (#00B140)
        paint.color = 0xFF00B140.toInt()
        canvas.drawRect(0f, 0f, w, h, paint)

        // Subtle uniform lighting center sheen for realistic green screen preview
        paint.shader = RadialGradient(
            w * 0.5f, h * 0.45f, max(w, h) * 0.72f,
            intArrayOf(0x1C34D399, 0x0000B140),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
    }

    private fun drawVillageHillsScene(canvas: Canvas, w: Float, h: Float, timeMs: Long) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val tSec = timeMs / 1000f

        // 1. Bright morning sky gradient
        paint.shader = LinearGradient(
            0f, 0f, 0f, h * 0.65f,
            intArrayOf(0xFF38BDF8.toInt(), 0xFF93E5FF.toInt(), 0xFFFEF3C7.toInt()),
            floatArrayOf(0f, 0.62f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // 2. Warm Sun + Halo
        val sunX = w * 0.80f
        val sunY = h * 0.16f
        val sunR = min(w, h) * 0.085f
        paint.shader = RadialGradient(
            sunX, sunY, sunR * 2.4f,
            intArrayOf(0xAAFFE082.toInt(), 0x00FFE082),
            floatArrayOf(0.25f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(sunX, sunY, sunR * 2.4f, paint)
        paint.shader = null
        paint.color = 0xFFFFD54F.toInt()
        canvas.drawCircle(sunX, sunY, sunR, paint)

        // 3. Drifting puffy clouds
        val cloudDrift = ((tSec * 12f) % (w * 1.25f))
        drawCloud(canvas, ((w * 0.18f + cloudDrift) % (w * 1.2f)) - w * 0.1f, h * 0.14f, min(w, h) * 0.06f)
        drawCloud(canvas, ((w * 0.58f + cloudDrift * 0.7f) % (w * 1.2f)) - w * 0.1f, h * 0.22f, min(w, h) * 0.048f)

        // 4. Distant soft hills
        paint.color = 0xFF66BB6A.toInt()
        val backHill = Path().apply {
            moveTo(0f, h * 0.56f)
            quadTo(w * 0.28f, h * 0.39f, w * 0.56f, h * 0.52f)
            quadTo(w * 0.82f, h * 0.62f, w, h * 0.48f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(backHill, paint)

        // 5. Foreground lush meadow
        paint.color = 0xFF43A047.toInt()
        val frontHill = Path().apply {
            moveTo(0f, h * 0.64f)
            quadTo(w * 0.35f, h * 0.55f, w * 0.70f, h * 0.64f)
            quadTo(w * 0.88f, h * 0.68f, w, h * 0.62f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(frontHill, paint)

        // 6. Winding golden-tan village dirt path
        paint.color = 0xFFD7B27C.toInt()
        val path = Path().apply {
            moveTo(w * 0.42f, h * 0.63f)
            quadTo(w * 0.54f, h * 0.78f, w * 0.24f, h)
            lineTo(w * 0.68f, h)
            quadTo(w * 0.64f, h * 0.78f, w * 0.50f, h * 0.63f)
            close()
        }
        canvas.drawPath(path, paint)

        // 7. Village cottage with terracotta roof, door, window, chimney
        val houseW = min(w, h) * 0.28f
        val houseH = houseW * 0.78f
        val houseLeft = w * 0.12f
        val houseTop = h * 0.56f - houseH * 0.55f
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = INK_COLOR
            strokeWidth = max(2.5f, min(w, h) * 0.005f)
            strokeJoin = Paint.Join.ROUND
        }
        // Chimney + animated smoke puffs
        paint.color = 0xFFB7472A.toInt()
        val chimX = houseLeft + houseW * 0.74f
        canvas.drawRect(chimX, houseTop - houseH * 0.38f, chimX + houseW * 0.14f, houseTop, paint)
        canvas.drawRect(chimX, houseTop - houseH * 0.38f, chimX + houseW * 0.14f, houseTop, stroke)
        paint.color = 0xCCFFFFFF.toInt()
        for (i in 0..2) {
            val lift = ((tSec * 0.6f + i * 0.33f) % 1f)
            canvas.drawCircle(
                chimX + houseW * 0.07f + sin(lift * 5f) * houseW * 0.05f,
                houseTop - houseH * 0.42f - lift * houseH * 0.42f,
                houseW * (0.045f + lift * 0.04f),
                paint,
            )
        }
        // Cottage walls
        paint.color = 0xFFFFF3E0.toInt()
        val wallRect = RectF(houseLeft, houseTop, houseLeft + houseW, houseTop + houseH)
        canvas.drawRoundRect(wallRect, 6f, 6f, paint)
        canvas.drawRoundRect(wallRect, 6f, 6f, stroke)
        // Pitched terracotta roof
        val roof = Path().apply {
            moveTo(houseLeft - houseW * 0.1f, houseTop + houseH * 0.04f)
            lineTo(houseLeft + houseW * 0.5f, houseTop - houseH * 0.48f)
            lineTo(houseLeft + houseW * 1.1f, houseTop + houseH * 0.04f)
            close()
        }
        paint.color = 0xFFD84315.toInt()
        canvas.drawPath(roof, paint)
        canvas.drawPath(roof, stroke)
        // Wooden door & glowing window
        paint.color = 0xFF6D4C41.toInt()
        val doorRect = RectF(houseLeft + houseW * 0.16f, houseTop + houseH * 0.42f, houseLeft + houseW * 0.42f, houseTop + houseH)
        canvas.drawRoundRect(doorRect, 5f, 5f, paint)
        canvas.drawRoundRect(doorRect, 5f, 5f, stroke)
        paint.color = 0xFFFFE082.toInt()
        val winRect = RectF(houseLeft + houseW * 0.56f, houseTop + houseH * 0.32f, houseLeft + houseW * 0.84f, houseTop + houseH * 0.62f)
        canvas.drawRect(winRect, paint)
        canvas.drawRect(winRect, stroke)

        // 8. Swaying cartoon village trees
        val sway = sin(tSec * 1.8f) * min(w, h) * 0.008f
        drawCartoonTree(canvas, w * 0.84f, h * 0.62f, min(w, h) * 0.13f, sway)
        drawCartoonTree(canvas, w * 0.68f, h * 0.58f, min(w, h) * 0.09f, sway * 0.7f)
    }

    private fun drawCityStreetScene(canvas: Canvas, w: Float, h: Float, timeMs: Long) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = INK_COLOR
            strokeWidth = max(2.2f, min(w, h) * 0.0045f)
        }

        // Sunset-to-twilight city sky
        paint.shader = LinearGradient(
            0f, 0f, 0f, h * 0.68f,
            intArrayOf(0xFF1A237E.toInt(), 0xFF3949AB.toInt(), 0xFFFF8A65.toInt()),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Skyline buildings
        val buildings = listOf(
            Triple(0.02f, 0.22f, 0.46f),
            Triple(0.20f, 0.40f, 0.32f),
            Triple(0.38f, 0.62f, 0.40f),
            Triple(0.60f, 0.80f, 0.26f),
            Triple(0.78f, 0.99f, 0.44f),
        )
        val bColors = intArrayOf(0xFF283593.toInt(), 0xFF1E293B.toInt(), 0xFF334155.toInt(), 0xFF1E3A5F.toInt(), 0xFF273449.toInt())
        buildings.forEachIndexed { idx, (x0, x1, topFrac) ->
            val rect = RectF(w * x0, h * topFrac, w * x1, h * 0.70f)
            paint.color = bColors[idx % bColors.size]
            canvas.drawRect(rect, paint)
            canvas.drawRect(rect, stroke)

            // Glowing apartment windows
            val cols = 3
            val rows = 5
            val padX = rect.width() * 0.14f
            val padY = rect.height() * 0.08f
            val winW = (rect.width() - padX * (cols + 1)) / cols
            val winH = (rect.height() - padY * (rows + 1)) / rows
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val lit = ((idx * 7 + r * 3 + c * 5) % 3) != 0
                    paint.color = if (lit) 0xFFFFE082.toInt() else 0xFF0F172A.toInt()
                    val wx = rect.left + padX + c * (winW + padX)
                    val wy = rect.top + padY + r * (winH + padY)
                    canvas.drawRect(wx, wy, wx + winW, wy + winH * 0.78f, paint)
                }
            }
        }

        // Sidewalk & Asphalt Street
        paint.color = 0xFF94A3B8.toInt()
        canvas.drawRect(0f, h * 0.68f, w, h * 0.76f, paint)
        paint.color = 0xFF1E293B.toInt()
        canvas.drawRect(0f, h * 0.76f, w, h, paint)

        // Crosswalk stripes + road dashes
        paint.color = 0xFFF8FAFC.toInt()
        for (i in 0..4) {
            val sx = w * (0.08f + i * 0.19f)
            canvas.drawRoundRect(RectF(sx, h * 0.85f, sx + w * 0.11f, h * 0.885f), 4f, 4f, paint)
        }

        // Glowing Streetlamp
        val lampX = w * 0.86f
        paint.color = 0xFF0F172A.toInt()
        canvas.drawRect(lampX - 4f, h * 0.44f, lampX + 4f, h * 0.72f, paint)
        canvas.drawRect(lampX - w * 0.08f, h * 0.44f, lampX + 4f, h * 0.455f, paint)
        val glowX = lampX - w * 0.07f
        val glowY = h * 0.46f
        val pulse = 0.85f + 0.15f * sin(timeMs * 0.004f)
        paint.shader = RadialGradient(
            glowX, glowY, min(w, h) * 0.15f * pulse,
            intArrayOf(0xAAFFF59D.toInt(), 0x00FFF59D),
            floatArrayOf(0.15f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(glowX, glowY, min(w, h) * 0.15f * pulse, paint)
        paint.shader = null
        paint.color = 0xFFFFF59D.toInt()
        canvas.drawCircle(glowX, glowY, min(w, h) * 0.018f, paint)
    }

    private fun drawClassroomScene(canvas: Canvas, w: Float, h: Float, timeMs: Long) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = INK_COLOR
            strokeWidth = max(2.4f, min(w, h) * 0.0045f)
        }

        // Warm classroom wall + wooden floor
        paint.color = 0xFFFEF9E7.toInt()
        canvas.drawRect(0f, 0f, w, h * 0.72f, paint)
        paint.color = 0xFFD4A373.toInt()
        canvas.drawRect(0f, h * 0.72f, w, h, paint)
        paint.color = 0xFFBC8A5F.toInt()
        canvas.drawRect(0f, h * 0.71f, w, h * 0.735f, paint)

        // Green chalkboard with wooden frame
        val board = RectF(w * 0.16f, h * 0.18f, w * 0.84f, h * 0.54f)
        paint.color = 0xFF8D5524.toInt()
        canvas.drawRoundRect(RectF(board.left - 12f, board.top - 12f, board.right + 12f, board.bottom + 14f), 10f, 10f, paint)
        paint.color = 0xFF1B5E20.toInt()
        canvas.drawRoundRect(board, 6f, 6f, paint)
        canvas.drawRoundRect(board, 6f, 6f, stroke)

        // Chalk writing on board
        val chalk = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xDDFFFFFF.toInt()
            textSize = min(w, h) * 0.048f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("A + B = C", board.left + board.width() * 0.10f, board.top + board.height() * 0.42f, chalk)
        chalk.textSize = min(w, h) * 0.032f
        canvas.drawText("1  2  3  ★", board.left + board.width() * 0.12f, board.top + board.height() * 0.72f, chalk)

        // Wall Clock above board
        val cx = w * 0.5f
        val cy = h * 0.095f
        val cr = min(w, h) * 0.048f
        paint.color = Color.WHITE
        canvas.drawCircle(cx, cy, cr, paint)
        canvas.drawCircle(cx, cy, cr, stroke)
        val angle = (timeMs / 1000f) * 0.6f
        canvas.drawLine(cx, cy, cx + cos(angle) * cr * 0.65f, cy + sin(angle) * cr * 0.65f, stroke)
        canvas.drawLine(cx, cy, cx, cy - cr * 0.55f, stroke)

        // Student desks in foreground corners
        paint.color = 0xFFA47148.toInt()
        val leftDesk = RectF(w * 0.05f, h * 0.78f, w * 0.34f, h * 0.86f)
        val rightDesk = RectF(w * 0.66f, h * 0.78f, w * 0.95f, h * 0.86f)
        canvas.drawRoundRect(leftDesk, 8f, 8f, paint)
        canvas.drawRoundRect(leftDesk, 8f, 8f, stroke)
        canvas.drawRoundRect(rightDesk, 8f, 8f, paint)
        canvas.drawRoundRect(rightDesk, 8f, 8f, stroke)
    }

    private fun drawParkScene(canvas: Canvas, w: Float, h: Float, timeMs: Long) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val tSec = timeMs / 1000f

        paint.shader = LinearGradient(
            0f, 0f, 0f, h * 0.6f,
            intArrayOf(0xFF29B6F6.toInt(), 0xFFB3E5FC.toInt()),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        drawCloud(canvas, w * 0.22f, h * 0.15f, min(w, h) * 0.055f)
        drawCloud(canvas, w * 0.74f, h * 0.19f, min(w, h) * 0.05f)

        // Rolling green park lawn
        paint.color = 0xFF66BB6A.toInt()
        canvas.drawRect(0f, h * 0.56f, w, h, paint)

        // Shimmering park pond
        paint.color = 0xFF4FC3F7.toInt()
        canvas.drawOval(RectF(w * 0.56f, h * 0.62f, w * 0.96f, h * 0.76f), paint)

        // Curved walkway
        paint.color = 0xFFE6D5B8.toInt()
        val walk = Path().apply {
            moveTo(0f, h * 0.78f)
            quadTo(w * 0.5f, h * 0.70f, w, h * 0.82f)
            lineTo(w, h * 0.96f)
            quadTo(w * 0.5f, h * 0.84f, 0f, h * 0.94f)
            close()
        }
        canvas.drawPath(walk, paint)

        // Wooden Park Bench
        val bx = w * 0.14f
        val by = h * 0.64f
        val bw = min(w, h) * 0.28f
        paint.color = 0xFF8D5524.toInt()
        canvas.drawRoundRect(RectF(bx, by, bx + bw, by + bw * 0.14f), 4f, 4f, paint)
        canvas.drawRoundRect(RectF(bx, by + bw * 0.18f, bx + bw, by + bw * 0.30f), 4f, 4f, paint)
        paint.color = 0xFF263238.toInt()
        canvas.drawRect(bx + bw * 0.12f, by + bw * 0.30f, bx + bw * 0.18f, by + bw * 0.48f, paint)
        canvas.drawRect(bx + bw * 0.82f, by + bw * 0.30f, bx + bw * 0.88f, by + bw * 0.48f, paint)

        val sway = sin(tSec * 1.5f) * min(w, h) * 0.007f
        drawCartoonTree(canvas, w * 0.12f, h * 0.58f, min(w, h) * 0.13f, sway)
        drawCartoonTree(canvas, w * 0.88f, h * 0.58f, min(w, h) * 0.14f, -sway)
    }

    private fun drawNightSkyScene(canvas: Canvas, w: Float, h: Float, timeMs: Long) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val tSec = timeMs / 1000f

        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0xFF050A1B.toInt(), 0xFF0F1F4B.toInt(), 0xFF1B2E5E.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Twinkling stars
        for (i in 0 until 28) {
            val sx = ((i * 73 + 19) % 94 + 3) / 100f * w
            val sy = ((i * 41 + 11) % 52 + 4) / 100f * h
            val twinkle = 0.45f + 0.55f * abs(sin(tSec * 2.2f + i * 0.7f))
            paint.color = Color.argb((twinkle * 255).roundToInt(), 255, 248, 220)
            canvas.drawCircle(sx, sy, min(w, h) * (0.004f + (i % 3) * 0.002f), paint)
        }

        // Glowing golden crescent moon
        val mx = w * 0.78f
        val my = h * 0.17f
        val mr = min(w, h) * 0.085f
        paint.shader = RadialGradient(
            mx, my, mr * 2.6f,
            intArrayOf(0x88F5C542.toInt(), 0x00F5C542),
            floatArrayOf(0.25f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(mx, my, mr * 2.6f, paint)
        paint.shader = null
        paint.color = 0xFFFFE082.toInt()
        canvas.drawCircle(mx, my, mr, paint)
        paint.color = 0xFF0C183D.toInt()
        canvas.drawCircle(mx + mr * 0.36f, my - mr * 0.16f, mr * 0.86f, paint)

        // Silhouette hills
        paint.color = 0xFF0A1430.toInt()
        val hill1 = Path().apply {
            moveTo(0f, h * 0.66f)
            quadTo(w * 0.34f, h * 0.52f, w * 0.72f, h * 0.66f)
            quadTo(w * 0.88f, h * 0.72f, w, h * 0.62f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(hill1, paint)

        paint.color = 0xFF060C1F.toInt()
        val hill2 = Path().apply {
            moveTo(0f, h * 0.78f)
            quadTo(w * 0.5f, h * 0.68f, w, h * 0.78f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(hill2, paint)

        // Floating golden fireflies
        for (i in 0 until 8) {
            val fx = w * (0.12f + i * 0.11f) + sin(tSec * 1.4f + i) * w * 0.03f
            val fy = h * (0.64f + (i % 3) * 0.08f) + cos(tSec * 1.8f + i) * h * 0.025f
            paint.color = 0xCCF5C542.toInt()
            canvas.drawCircle(fx, fy, min(w, h) * 0.008f, paint)
        }
    }

    private fun drawCozyRoomScene(canvas: Canvas, w: Float, h: Float, timeMs: Long) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = INK_COLOR
            strokeWidth = max(2.5f, min(w, h) * 0.005f)
            strokeJoin = Paint.Join.ROUND
        }
        val tSec = timeMs / 1000f

        // 1. Warm cream-amber room wall with subtle wallpaper stripes
        paint.shader = LinearGradient(
            0f, 0f, 0f, h * 0.72f,
            intArrayOf(0xFFFFF4DC.toInt(), 0xFFF7E1BA.toInt()),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h * 0.72f, paint)
        paint.shader = null

        paint.color = 0x16B87A3D
        val stripeStep = max(28f, w * 0.075f)
        var sx = 0f
        while (sx < w) {
            canvas.drawRect(sx, 0f, sx + stripeStep * 0.32f, h * 0.70f, paint)
            sx += stripeStep
        }

        // 2. Baseboard trim + warm wooden plank floor
        paint.color = 0xFFDCC2A0.toInt()
        canvas.drawRect(0f, h * 0.685f, w, h * 0.715f, paint)
        canvas.drawLine(0f, h * 0.685f, w, h * 0.685f, stroke)

        paint.shader = LinearGradient(
            0f, h * 0.715f, 0f, h,
            intArrayOf(0xFFB87A4B.toInt(), 0xFF8D552E.toInt()),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, h * 0.715f, w, h, paint)
        paint.shader = null

        paint.color = 0x334A2611
        for (i in 1..4) {
            val py = h * (0.715f + i * 0.068f)
            canvas.drawLine(0f, py, w, py, stroke.apply { strokeWidth = max(1.5f, min(w, h) * 0.003f) })
        }
        stroke.strokeWidth = max(2.5f, min(w, h) * 0.005f)

        // 3. Sunny cartoon window with drifting clouds
        val winRect = RectF(w * 0.10f, h * 0.14f, w * 0.44f, h * 0.42f)
        paint.shader = LinearGradient(
            winRect.left, winRect.top, winRect.left, winRect.bottom,
            intArrayOf(0xFF60C8FA.toInt(), 0xFFBBEBFF.toInt()),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(winRect, 12f, 12f, paint)
        paint.shader = null
        canvas.save()
        canvas.clipRect(winRect)
        val cloudX = winRect.left + ((tSec * 10f) % (winRect.width() * 1.2f))
        drawCloud(canvas, cloudX, winRect.top + winRect.height() * 0.36f, winRect.width() * 0.16f)
        canvas.restore()
        // Window frame panes
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0xFFFFFFFF.toInt()
            strokeWidth = max(7f, min(w, h) * 0.015f)
        }
        canvas.drawRoundRect(winRect, 12f, 12f, framePaint)
        canvas.drawLine(winRect.centerX(), winRect.top, winRect.centerX(), winRect.bottom, framePaint)
        canvas.drawLine(winRect.left, winRect.centerY(), winRect.right, winRect.centerY(), framePaint)
        canvas.drawRoundRect(winRect, 12f, 12f, stroke)

        // 4. Framed wall artwork on right side
        val artRect = RectF(w * 0.58f, h * 0.16f, w * 0.84f, h * 0.36f)
        paint.color = 0xFF5D4037.toInt()
        canvas.drawRoundRect(artRect, 8f, 8f, paint)
        canvas.drawRoundRect(artRect, 8f, 8f, stroke)
        val innerArt = RectF(artRect.left + 10f, artRect.top + 10f, artRect.right - 10f, artRect.bottom - 10f)
        paint.color = 0xFFFFF8E1.toInt()
        canvas.drawRect(innerArt, paint)
        paint.color = 0xFF4CAF50.toInt()
        val miniHill = Path().apply {
            moveTo(innerArt.left, innerArt.bottom)
            quadTo(innerArt.centerX(), innerArt.top + innerArt.height() * 0.35f, innerArt.right, innerArt.bottom)
            close()
        }
        canvas.drawPath(miniHill, paint)
        paint.color = 0xFFFFCA28.toInt()
        canvas.drawCircle(innerArt.right - innerArt.width() * 0.24f, innerArt.top + innerArt.height() * 0.28f, innerArt.height() * 0.15f, paint)

        // 5. Standing warm floor lamp with gentle glow
        val lampX = w * 0.86f
        val lampBaseY = h * 0.75f
        val lampTopY = h * 0.42f
        paint.color = 0xFF4E342E.toInt()
        canvas.drawRect(lampX - 4f, lampTopY, lampX + 4f, lampBaseY, paint)
        canvas.drawOval(RectF(lampX - w * 0.05f, lampBaseY - 8f, lampX + w * 0.05f, lampBaseY + 8f), paint)
        val lampGlow = 0.55f + 0.15f * sin(tSec * 2.5f)
        paint.shader = RadialGradient(
            lampX, lampTopY + h * 0.06f, min(w, h) * 0.22f,
            intArrayOf(Color.argb((lampGlow * 120).roundToInt(), 255, 224, 130), 0x00FFE082),
            floatArrayOf(0.2f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(lampX, lampTopY + h * 0.06f, min(w, h) * 0.22f, paint)
        paint.shader = null
        val shade = Path().apply {
            moveTo(lampX - w * 0.045f, lampTopY - h * 0.055f)
            lineTo(lampX + w * 0.045f, lampTopY - h * 0.055f)
            lineTo(lampX + w * 0.075f, lampTopY + h * 0.025f)
            lineTo(lampX - w * 0.075f, lampTopY + h * 0.025f)
            close()
        }
        paint.color = 0xFFFFCA28.toInt()
        canvas.drawPath(shade, paint)
        canvas.drawPath(shade, stroke)

        // 6. Cozy teal cartoon sofa
        val sofaLeft = w * 0.16f
        val sofaRight = w * 0.74f
        val sofaTop = h * 0.54f
        val sofaBottom = h * 0.74f
        paint.color = 0xFF1F7A8C.toInt()
        val backRest = RectF(sofaLeft + w * 0.04f, sofaTop, sofaRight - w * 0.04f, sofaBottom - h * 0.04f)
        canvas.drawRoundRect(backRest, 22f, 22f, paint)
        canvas.drawRoundRect(backRest, 22f, 22f, stroke)
        paint.color = 0xFF2896A8.toInt()
        val seat = RectF(sofaLeft, sofaTop + h * 0.09f, sofaRight, sofaBottom)
        canvas.drawRoundRect(seat, 18f, 18f, paint)
        canvas.drawRoundRect(seat, 18f, 18f, stroke)
        // Sofa armrests
        val armW = w * 0.07f
        val leftArm = RectF(sofaLeft, sofaTop + h * 0.06f, sofaLeft + armW, sofaBottom)
        val rightArm = RectF(sofaRight - armW, sofaTop + h * 0.06f, sofaRight, sofaBottom)
        canvas.drawRoundRect(leftArm, 14f, 14f, paint)
        canvas.drawRoundRect(leftArm, 14f, 14f, stroke)
        canvas.drawRoundRect(rightArm, 14f, 14f, paint)
        canvas.drawRoundRect(rightArm, 14f, 14f, stroke)

        // 7. Soft oval area rug on foreground floor
        val rugRect = RectF(w * 0.12f, h * 0.78f, w * 0.88f, h * 0.94f)
        paint.color = 0xFFD95D39.toInt()
        canvas.drawOval(rugRect, paint)
        canvas.drawOval(rugRect, stroke)
        val innerRug = RectF(rugRect.left + w * 0.06f, rugRect.top + h * 0.025f, rugRect.right - w * 0.06f, rugRect.bottom - h * 0.025f)
        paint.color = 0xFFF4A261.toInt()
        canvas.drawOval(innerRug, paint)
    }

    private fun drawCloud(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xEBFFFFFF.toInt() }
        canvas.drawCircle(cx - r * 0.85f, cy + r * 0.15f, r * 0.68f, paint)
        canvas.drawCircle(cx, cy - r * 0.12f, r * 0.92f, paint)
        canvas.drawCircle(cx + r * 0.88f, cy + r * 0.12f, r * 0.72f, paint)
        canvas.drawRoundRect(RectF(cx - r * 1.3f, cy, cx + r * 1.3f, cy + r * 0.82f), r * 0.4f, r * 0.4f, paint)
    }

    private fun drawCartoonTree(canvas: Canvas, baseX: Float, baseY: Float, radius: Float, swayX: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = INK_COLOR
            strokeWidth = max(2f, radius * 0.045f)
        }
        // Trunk
        paint.color = 0xFF6D4C41.toInt()
        val trunk = RectF(baseX - radius * 0.16f, baseY - radius * 0.9f, baseX + radius * 0.16f, baseY + radius * 0.35f)
        canvas.drawRoundRect(trunk, 4f, 4f, paint)
        canvas.drawRoundRect(trunk, 4f, 4f, stroke)
        // Puffy canopy
        val topX = baseX + swayX
        val topY = baseY - radius * 1.15f
        paint.color = 0xFF2E7D32.toInt()
        canvas.drawCircle(topX - radius * 0.45f, topY + radius * 0.15f, radius * 0.56f, paint)
        canvas.drawCircle(topX + radius * 0.45f, topY + radius * 0.18f, radius * 0.54f, paint)
        paint.color = 0xFF43A047.toInt()
        canvas.drawCircle(topX, topY - radius * 0.12f, radius * 0.66f, paint)
    }

    // -------------------------------------------------------------------------
    // Phase 9 Unified Cartoon Preview & Export Frame Composer
    // -------------------------------------------------------------------------

    fun drawCartoonFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        backgroundStyle: CartoonBackgroundStyle,
        layers: List<CartoonLayerSpec>,
        globalTimeMs: Long,
        audioItems: List<TimelineTrackItemEntity> = emptyList(),
        context: Context? = null,
        selectedLayerId: String? = null,
        showKeyframePath: Boolean = false,
        drawBackground: Boolean = true,
    ) {
        if (width <= 1f || height <= 1f) return
        if (drawBackground) {
            drawSceneBackground(canvas, width, height, backgroundStyle, globalTimeMs)
        }
        val layerIds = layers.mapTo(HashSet()) { it.layerId }
        val ridersByVehicle = layers
            .filter { !it.attachedVehicleId.isNullOrBlank() && it.seatRole != CartoonSeatRole.NONE && it.attachedVehicleId in layerIds }
            .groupBy { it.attachedVehicleId!! }

        layers.sortedBy { it.zOrder }.forEach { layer ->
            val isAttachedRider = !layer.attachedVehicleId.isNullOrBlank() &&
                layer.seatRole != CartoonSeatRole.NONE &&
                layer.attachedVehicleId in layerIds
            if (isAttachedRider) return@forEach

            drawCartoonLayer(
                canvas = canvas,
                width = width,
                height = height,
                spec = layer,
                globalTimeMs = globalTimeMs,
                audioItems = audioItems,
                isSelected = layer.layerId == selectedLayerId,
                showKeyframePath = showKeyframePath && layer.layerId == selectedLayerId,
                context = context,
                allLayers = layers,
            )

            ridersByVehicle[layer.layerId]?.sortedBy { it.seatRole.ordinal }?.forEach { rider ->
                drawCartoonLayer(
                    canvas = canvas,
                    width = width,
                    height = height,
                    spec = rider,
                    globalTimeMs = globalTimeMs,
                    audioItems = audioItems,
                    isSelected = rider.layerId == selectedLayerId,
                    showKeyframePath = false,
                    context = context,
                    allLayers = layers,
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Animated Multi-Layer Cartoon Drawing (Characters, Props, Speech Bubbles)
    // -------------------------------------------------------------------------

    fun drawCartoonLayer(
        canvas: Canvas,
        width: Float,
        height: Float,
        spec: CartoonLayerSpec,
        globalTimeMs: Long,
        audioItems: List<TimelineTrackItemEntity> = emptyList(),
        isSelected: Boolean = false,
        showKeyframePath: Boolean = false,
        context: Context? = null,
        allLayers: List<CartoonLayerSpec> = emptyList(),
    ) {
        if (width <= 1f || height <= 1f) return
        val evaluated = if (allLayers.isNotEmpty() && !spec.attachedVehicleId.isNullOrBlank() && spec.seatRole != CartoonSeatRole.NONE) {
            CartoonAnimationEngine.evaluateLayerWithHierarchy(spec, allLayers, globalTimeMs, width, height)
        } else {
            CartoonAnimationEngine.evaluateLayerAt(spec, globalTimeMs)
        }
        if (!evaluated.isActiveAtTime) return

        val localMs = (globalTimeMs - spec.startMs).coerceAtLeast(0L)

        // Optional keyframe movement path preview inside Cartoon Studio
        if (showKeyframePath && spec.motionKeyframes.size >= 2) {
            drawKeyframePathGuide(canvas, width, height, spec.motionKeyframes)
        }

        val cx = width * evaluated.posX
        val cy = height * evaluated.posY
        val baseUnit = min(width, height) * 0.34f * evaluated.scale

        canvas.save()
        canvas.translate(cx, cy)
        if (abs(evaluated.rotationDeg) > 0.05f) canvas.rotate(evaluated.rotationDeg)
        val flipAllowed = spec.layerType != CartoonLayerType.SPEECH_BUBBLE && spec.layerType != CartoonLayerType.TEXT
        val effectiveFlipH = evaluated.forceFlipOverride ?: (spec.flipHorizontal xor evaluated.autoFlipHorizontal)
        val sx = if (effectiveFlipH && flipAllowed) -1f else 1f
        val sy = if (spec.flipVertical && flipAllowed) -1f else 1f
        if (sx != 1f || sy != 1f) {
            canvas.scale(sx, sy)
        }

        val animKin = AnimationKinematics(
            alpha = evaluated.opacity,
            walkCycle = evaluated.walkCycle,
            waveCycle = evaluated.waveCycle,
            breatheScaleY = evaluated.breatheScaleY,
            forceTalk = evaluated.forceTalk,
            isSeated = evaluated.isSeated,
            isSleeping = evaluated.isSleeping,
            isLaughing = evaluated.isLaughing,
            isCrying = evaluated.isCrying,
        )

        when (spec.layerType) {
            CartoonLayerType.BACKGROUND -> {
                val cardW = baseUnit * 1.9f
                val cardH = baseUnit * 1.4f
                canvas.save()
                canvas.translate(-cardW / 2f, -cardH / 2f)
                drawSceneBackground(canvas, cardW, cardH, spec.backgroundStyle, globalTimeMs)
                canvas.restore()
            }
            CartoonLayerType.CHARACTER -> {
                val baseExpr = spec.expressionAt(localMs)
                val activeExpr = when {
                    evaluated.isLaughing -> CartoonExpression.LAUGHING
                    evaluated.isCrying -> CartoonExpression.SAD
                    else -> baseExpr
                }
                val isTalking = !evaluated.isSleeping &&
                    (spec.talkingEnabled || activeExpr == CartoonExpression.TALKING || evaluated.forceTalk)
                val lipSyncState = if (evaluated.isSleeping) {
                    LipSyncFrameState()
                } else {
                    AudioLipSyncEvaluator.evaluateLipSyncState(
                        globalTimeMs = globalTimeMs,
                        audioItems = audioItems,
                        lipSyncEnabled = spec.audioLipSyncEnabled,
                        talkingEnabled = isTalking,
                        mouthFlapEnabled = spec.mouthFlapEnabled,
                        mouthShapeOverride = spec.mouthShapeOverride,
                        assignedAudioTrackId = spec.assignedAudioTrackId,
                    )
                }
                if (spec.actorKind != CartoonActorKind.PERSON) {
                    CartoonAnimalsVehiclesRenderer.drawAnimalOrVehicle(
                        canvas = canvas,
                        unit = baseUnit,
                        spec = spec,
                        expression = activeExpr,
                        lipSync = lipSyncState,
                        walkCycle = animKin.walkCycle,
                        breatheScaleY = animKin.breatheScaleY,
                        alpha = animKin.alpha,
                        globalTimeMs = globalTimeMs,
                    )
                } else {
                    drawCartoonCharacter(
                        canvas = canvas,
                        unit = baseUnit,
                        spec = spec,
                        expression = activeExpr,
                        lipSync = lipSyncState,
                        anim = animKin,
                        globalTimeMs = globalTimeMs,
                    )
                }
            }
            CartoonLayerType.PROP -> {
                val propAlpha = (evaluated.opacity * 255f).roundToInt().coerceIn(0, 255)
                val accent = spec.propAccentArgb.toInt()
                val tintedAccent = Color.argb(propAlpha, Color.red(accent), Color.green(accent), Color.blue(accent))
                drawStandaloneProp(
                    canvas = canvas,
                    unit = baseUnit * 0.72f,
                    propType = spec.propType,
                    accentColor = tintedAccent,
                    timeMs = globalTimeMs,
                )
            }
            CartoonLayerType.SPEECH_BUBBLE -> {
                drawCartoonBubble(
                    canvas = canvas,
                    unit = baseUnit,
                    spec = spec,
                    alpha = evaluated.opacity,
                    context = context,
                )
            }
            CartoonLayerType.TEXT -> {
                drawCartoonTextLayer(
                    canvas = canvas,
                    unit = baseUnit,
                    spec = spec,
                    alpha = evaluated.opacity,
                    context = context,
                )
            }
            CartoonLayerType.AUDIO -> {
                if (isSelected) {
                    drawCartoonAudioBadge(canvas, baseUnit, spec, globalTimeMs)
                }
            }
            CartoonLayerType.VIDEO -> {
                drawCartoonVideoLayerFrame(canvas, baseUnit, spec, evaluated.opacity, globalTimeMs)
            }
        }

        if (isSelected) {
            drawSelectionFrame(canvas, baseUnit, spec.layerType, spec.isLocked)
        }

        canvas.restore()
    }

    private fun drawKeyframePathGuide(
        canvas: Canvas,
        width: Float,
        height: Float,
        keyframes: List<CartoonMotionKeyframe>,
    ) {
        val sorted = keyframes.sortedBy { it.timeOffsetMs }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0xCC00E5FF.toInt()
            strokeWidth = 3f
            pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF5C542.toInt() }
        val path = Path()
        sorted.forEachIndexed { idx, kf ->
            val x = width * kf.posX
            val y = height * kf.posY
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            canvas.drawCircle(x, y, 7f, dotPaint)
        }
        canvas.drawPath(path, linePaint)
    }

    private fun resolveStudioTypeface(context: Context?, fontId: String): Typeface {
        val studioFont = StudioFont.fromId(fontId)
        if (context != null) {
            val loaded = runCatching { ResourcesCompat.getFont(context, studioFont.fontRes) }.getOrNull()
            if (loaded != null) return Typeface.create(loaded, Typeface.BOLD)
        }
        return when (studioFont) {
            StudioFont.PLAYFAIR -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            StudioFont.JETBRAINS_MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            else -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    private fun drawCartoonCharacter(
        canvas: Canvas,
        unit: Float,
        spec: CartoonLayerSpec,
        expression: CartoonExpression,
        lipSync: LipSyncFrameState,
        anim: AnimationKinematics,
        globalTimeMs: Long,
    ) {
        val isStick = spec.characterStyle == CartoonCharacterStyle.DOODLE_STICK
        val isChibi = spec.characterStyle == CartoonCharacterStyle.CHIBI_TOON
        val effectiveOutfit = when (spec.outfitStyle) {
            CartoonOutfitStyle.DEFAULT_STYLE -> when (spec.characterStyle) {
                CartoonCharacterStyle.VILLAGE_HERO -> CartoonOutfitStyle.KURTA_SCARF
                CartoonCharacterStyle.MODERN_CREATOR -> CartoonOutfitStyle.STREET_HOODIE
                else -> CartoonOutfitStyle.CASUAL_TEE
            }
            else -> spec.outfitStyle
        }
        val isVillage = effectiveOutfit == CartoonOutfitStyle.KURTA_SCARF
        val isHoodie = effectiveOutfit == CartoonOutfitStyle.STREET_HOODIE

        val alphaInt = (anim.alpha * 255f).roundToInt().coerceIn(0, 255)
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(alphaInt, Color.red(INK_COLOR), Color.green(INK_COLOR), Color.blue(INK_COLOR))
            strokeWidth = max(2.6f, unit * if (isStick) 0.045f else 0.032f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        fun colorWithAlpha(argb: Long): Int {
            val c = argb.toInt()
            return Color.argb(alphaInt, Color.red(c), Color.green(c), Color.blue(c))
        }

        // Ground shadow oval (wider when sleeping)
        fill.color = Color.argb((alphaInt * 0.25f).roundToInt(), 0, 0, 0)
        if (anim.isSleeping) {
            canvas.drawOval(RectF(-unit * 0.72f, unit * 0.48f, unit * 0.72f, unit * 0.64f), fill)
        } else {
            canvas.drawOval(RectF(-unit * 0.34f, unit * 0.64f, unit * 0.34f, unit * 0.76f), fill)
        }

        // Sleep mode rotates body into a horizontal resting pose and renders floating Zzz
        if (anim.isSleeping) {
            canvas.save()
            canvas.translate(unit * 0.08f, unit * 0.32f)
            canvas.rotate(-84f)
        }

        // Optional backpack behind character
        if (CartoonPropType.BAG in spec.attachedProps) {
            drawAttachedBag(canvas, unit, colorWithAlpha(CartoonPropType.BAG.defaultAccentArgb), ink)
        }

        val headRadius = unit * if (isChibi) 0.36f else 0.28f
        val headCy = -unit * if (isChibi) 0.24f else 0.34f
        val torsoTop = headCy + headRadius * 0.88f
        val torsoBottom = unit * if (isChibi) 0.38f else 0.32f
        val hipY = torsoBottom
        val footY = unit * 0.68f
        val stride = anim.walkCycle * unit * 0.16f

        // Long hair back layer behind torso/head
        if (!isStick && spec.hairStyle == CartoonHairStyle.LONG_FLOWING) {
            fill.color = colorWithAlpha(spec.hairColorArgb)
            val backHair = RectF(-headRadius * 1.10f, headCy - headRadius * 0.25f, headRadius * 1.10f, torsoTop + unit * 0.30f)
            canvas.drawRoundRect(backHair, headRadius * 0.45f, headRadius * 0.45f, fill)
            canvas.drawRoundRect(backHair, headRadius * 0.45f, headRadius * 0.45f, ink)
        }

        // 1. Legs & Shoes (supports Sitting pose + Walk/Run stride)
        val isSitting = anim.isSeated || spec.animationType == CartoonAnimationType.SIT
        if (isStick) {
            if (isSitting) {
                canvas.drawLine(-unit * 0.02f, hipY, unit * 0.16f, hipY + unit * 0.12f, ink)
                canvas.drawLine(unit * 0.16f, hipY + unit * 0.12f, unit * 0.18f, footY - unit * 0.08f, ink)
                canvas.drawLine(unit * 0.02f, hipY, unit * 0.22f, hipY + unit * 0.12f, ink)
                canvas.drawLine(unit * 0.22f, hipY + unit * 0.12f, unit * 0.26f, footY - unit * 0.08f, ink)
            } else {
                canvas.drawLine(-unit * 0.02f, hipY, -unit * 0.16f - stride, footY, ink)
                canvas.drawLine(unit * 0.02f, hipY, unit * 0.16f + stride, footY, ink)
            }
        } else if (isSitting) {
            val legW = unit * 0.12f
            fill.color = colorWithAlpha(spec.pantsColorArgb)
            val thighs = RectF(-unit * 0.16f, hipY - unit * 0.04f, unit * 0.26f, hipY + legW)
            canvas.drawRoundRect(thighs, legW * 0.45f, legW * 0.45f, fill)
            canvas.drawRoundRect(thighs, legW * 0.45f, legW * 0.45f, ink)
            val shins = RectF(unit * 0.14f, hipY + unit * 0.04f, unit * 0.14f + legW, footY - unit * 0.08f)
            canvas.drawRoundRect(shins, legW * 0.45f, legW * 0.45f, fill)
            canvas.drawRoundRect(shins, legW * 0.45f, legW * 0.45f, ink)
            fill.color = Color.argb(alphaInt, 36, 42, 56)
            canvas.drawOval(RectF(shins.left - unit * 0.02f, footY - unit * 0.14f, shins.right + unit * 0.10f, footY - unit * 0.02f), fill)
        } else {
            val legW = unit * if (isChibi) 0.14f else 0.12f
            fill.color = colorWithAlpha(spec.pantsColorArgb)
            val leftLeg = RectF(-unit * 0.17f - stride * 0.4f, hipY - unit * 0.04f, -unit * 0.17f - stride * 0.4f + legW, footY - unit * 0.05f)
            val rightLeg = RectF(unit * 0.05f + stride * 0.4f, hipY - unit * 0.04f, unit * 0.05f + stride * 0.4f + legW, footY - unit * 0.05f)
            canvas.drawRoundRect(leftLeg, legW * 0.45f, legW * 0.45f, fill)
            canvas.drawRoundRect(leftLeg, legW * 0.45f, legW * 0.45f, ink)
            canvas.drawRoundRect(rightLeg, legW * 0.45f, legW * 0.45f, fill)
            canvas.drawRoundRect(rightLeg, legW * 0.45f, legW * 0.45f, ink)

            // Shoes
            fill.color = Color.argb(alphaInt, 36, 42, 56)
            canvas.drawOval(RectF(leftLeg.left - unit * 0.03f, footY - unit * 0.10f, leftLeg.right + unit * 0.06f, footY + unit * 0.02f), fill)
            canvas.drawOval(RectF(rightLeg.left - unit * 0.02f, footY - unit * 0.10f, rightLeg.right + unit * 0.07f, footY + unit * 0.02f), fill)
        }

        // 2. Torso / Outfit (with breathing scale + customizable Outfit Styles)
        canvas.save()
        canvas.scale(1f, anim.breatheScaleY, 0f, torsoBottom)
        if (isStick) {
            canvas.drawLine(0f, torsoTop, 0f, torsoBottom, ink)
            fill.color = colorWithAlpha(spec.shirtColorArgb)
            canvas.drawOval(RectF(-unit * 0.09f, torsoTop, unit * 0.09f, torsoTop + unit * 0.12f), fill)
        } else {
            val torsoHalfW = unit * if (isChibi) 0.22f else 0.24f
            val torsoRect = RectF(-torsoHalfW, torsoTop, torsoHalfW, torsoBottom + if (isVillage) unit * 0.12f else 0f)
            fill.color = colorWithAlpha(spec.shirtColorArgb)
            canvas.drawRoundRect(torsoRect, unit * 0.11f, unit * 0.11f, fill)
            canvas.drawRoundRect(torsoRect, unit * 0.11f, unit * 0.11f, ink)

            when (effectiveOutfit) {
                CartoonOutfitStyle.KURTA_SCARF -> {
                    fill.color = Color.argb(alphaInt, 245, 197, 66)
                    canvas.drawRect(-unit * 0.035f, torsoTop + unit * 0.02f, unit * 0.035f, torsoTop + unit * 0.24f, fill)
                    val scarf = Path().apply {
                        moveTo(-torsoHalfW * 0.9f, torsoTop + unit * 0.02f)
                        lineTo(-torsoHalfW * 0.45f, torsoTop + unit * 0.02f)
                        lineTo(-torsoHalfW * 0.72f, torsoBottom + unit * 0.14f)
                        lineTo(-torsoHalfW * 1.05f, torsoBottom + unit * 0.08f)
                        close()
                    }
                    fill.color = Color.argb(alphaInt, 216, 67, 21)
                    canvas.drawPath(scarf, fill)
                    canvas.drawPath(scarf, ink)
                }
                CartoonOutfitStyle.STREET_HOODIE -> {
                    val pocket = RectF(-torsoHalfW * 0.56f, torsoBottom - unit * 0.16f, torsoHalfW * 0.56f, torsoBottom - unit * 0.03f)
                    fill.color = Color.argb((alphaInt * 0.22f).roundToInt(), 0, 0, 0)
                    canvas.drawRoundRect(pocket, unit * 0.04f, unit * 0.04f, fill)
                    val cordPaint = Paint(ink).apply {
                        color = Color.argb(alphaInt, 255, 255, 255)
                        strokeWidth = max(2f, unit * 0.018f)
                    }
                    canvas.drawLine(-unit * 0.055f, torsoTop + unit * 0.03f, -unit * 0.06f, torsoTop + unit * 0.18f, cordPaint)
                    canvas.drawLine(unit * 0.055f, torsoTop + unit * 0.03f, unit * 0.06f, torsoTop + unit * 0.18f, cordPaint)
                }
                CartoonOutfitStyle.SUIT_JACKET -> {
                    // White shirt V-neck + crimson tie
                    val shirtV = Path().apply {
                        moveTo(-torsoHalfW * 0.34f, torsoTop + 1f)
                        lineTo(torsoHalfW * 0.34f, torsoTop + 1f)
                        lineTo(0f, torsoTop + unit * 0.22f)
                        close()
                    }
                    fill.color = Color.argb(alphaInt, 248, 250, 252)
                    canvas.drawPath(shirtV, fill)
                    val tie = Path().apply {
                        moveTo(-unit * 0.03f, torsoTop + unit * 0.03f)
                        lineTo(unit * 0.03f, torsoTop + unit * 0.03f)
                        lineTo(unit * 0.045f, torsoTop + unit * 0.22f)
                        lineTo(0f, torsoTop + unit * 0.27f)
                        lineTo(-unit * 0.045f, torsoTop + unit * 0.22f)
                        close()
                    }
                    fill.color = Color.argb(alphaInt, 220, 38, 38)
                    canvas.drawPath(tie, fill)
                    canvas.drawPath(tie, ink)
                }
                CartoonOutfitStyle.SCHOOL_UNIFORM -> {
                    // Crisp white collar + school tie + chest badge
                    val collarL = Path().apply {
                        moveTo(-torsoHalfW * 0.42f, torsoTop + 1f)
                        lineTo(0f, torsoTop + unit * 0.11f)
                        lineTo(-torsoHalfW * 0.18f, torsoTop + unit * 0.14f)
                        close()
                    }
                    val collarR = Path().apply {
                        moveTo(torsoHalfW * 0.42f, torsoTop + 1f)
                        lineTo(0f, torsoTop + unit * 0.11f)
                        lineTo(torsoHalfW * 0.18f, torsoTop + unit * 0.14f)
                        close()
                    }
                    fill.color = Color.argb(alphaInt, 255, 255, 255)
                    canvas.drawPath(collarL, fill)
                    canvas.drawPath(collarR, fill)
                    fill.color = Color.argb(alphaInt, 245, 197, 66)
                    canvas.drawCircle(torsoHalfW * 0.45f, torsoTop + unit * 0.14f, unit * 0.042f, fill)
                }
                CartoonOutfitStyle.SPORT_JERSEY -> {
                    // Athletic chest stripe + white number accent
                    fill.color = Color.argb(alphaInt, 255, 255, 255)
                    canvas.drawRect(-torsoHalfW + 2f, torsoTop + unit * 0.10f, torsoHalfW - 2f, torsoTop + unit * 0.18f, fill)
                    fill.color = Color.argb(alphaInt, 245, 197, 66)
                    canvas.drawRect(-torsoHalfW + 2f, torsoTop + unit * 0.18f, torsoHalfW - 2f, torsoTop + unit * 0.22f, fill)
                }
                CartoonOutfitStyle.CASUAL_TEE, CartoonOutfitStyle.DEFAULT_STYLE -> {
                    // Subtle crew-neck collar ring
                    canvas.drawArc(
                        RectF(-torsoHalfW * 0.36f, torsoTop - unit * 0.04f, torsoHalfW * 0.36f, torsoTop + unit * 0.08f),
                        0f,
                        180f,
                        false,
                        ink,
                    )
                }
            }
            // Role-specific torso flourishes (Police star badge/belt, Doctor stethoscope/cross, Woman flared dress)
            CartoonAnimalsVehiclesRenderer.drawPersonTorsoFlourish(
                canvas = canvas,
                unit = unit,
                role = spec.personRole,
                torsoTop = torsoTop,
                torsoBottom = torsoBottom,
                torsoHalfW = torsoHalfW,
                shirtColor = colorWithAlpha(spec.shirtColorArgb),
                ink = ink,
                alphaInt = alphaInt,
            )
        }

        // 3. Arms + Hand-Held Attached Props (Megaphone, Mic, Stick) & Story Poses (Typing / Pointing)
        val shoulderY = torsoTop + unit * 0.07f
        val leftShoulderX = if (isStick) 0f else -unit * 0.22f
        val rightShoulderX = if (isStick) 0f else unit * 0.22f

        val isWaving = spec.animationType == CartoonAnimationType.WAVE_HAND
        val isDeskTyping = spec.animationType == CartoonAnimationType.DESK_TYPING
        val isPointing = spec.animationType == CartoonAnimationType.POINT_EXPLAIN
        val holdingHandProp = CartoonPropType.MEGAPHONE in spec.attachedProps ||
            CartoonPropType.MIC in spec.attachedProps

        val leftHandX = when {
            isDeskTyping -> unit * (0.04f + anim.waveCycle * 0.03f)
            isPointing -> -unit * 0.30f
            else -> -unit * 0.34f
        }
        val leftHandY = when {
            isDeskTyping -> shoulderY + unit * (0.20f + anim.waveCycle * 0.045f)
            else -> shoulderY + unit * 0.26f - stride * 0.4f
        }

        val rightHandX = when {
            isWaving -> unit * (0.40f + anim.waveCycle * 0.08f)
            isDeskTyping -> unit * (0.34f - anim.waveCycle * 0.03f)
            isPointing -> unit * (0.50f + anim.waveCycle * 0.04f)
            holdingHandProp -> unit * 0.34f
            else -> unit * 0.34f
        }
        val rightHandY = when {
            isWaving -> shoulderY - unit * (0.28f - anim.waveCycle * 0.07f)
            isDeskTyping -> shoulderY + unit * (0.20f - anim.waveCycle * 0.045f)
            isPointing -> shoulderY - unit * (0.16f - anim.waveCycle * 0.05f)
            holdingHandProp -> headCy + headRadius * 0.35f
            else -> shoulderY + unit * 0.26f + stride * 0.4f
        }

        val armPaint = Paint(ink).apply {
            color = if (isStick) ink.color else colorWithAlpha(spec.shirtColorArgb)
            strokeWidth = max(3f, unit * if (isStick) 0.045f else 0.095f)
        }
        canvas.drawLine(leftShoulderX, shoulderY, leftHandX, leftHandY, armPaint)
        canvas.drawLine(rightShoulderX, shoulderY, rightHandX, rightHandY, armPaint)
        if (!isStick) {
            val armOutline = Paint(ink).apply { strokeWidth = max(2f, unit * 0.024f) }
            canvas.drawLine(leftShoulderX, shoulderY, leftHandX, leftHandY, armOutline)
            canvas.drawLine(rightShoulderX, shoulderY, rightHandX, rightHandY, armOutline)
        }

        // Hands
        fill.color = colorWithAlpha(spec.skinColorArgb)
        val handR = unit * 0.062f
        canvas.drawCircle(leftHandX, leftHandY, handR, fill)
        canvas.drawCircle(leftHandX, leftHandY, handR, ink)
        canvas.drawCircle(rightHandX, rightHandY, handR, fill)
        canvas.drawCircle(rightHandX, rightHandY, handR, ink)

        // Walking stick in left hand
        if (CartoonPropType.STICK in spec.attachedProps) {
            val stickPaint = Paint(ink).apply {
                color = colorWithAlpha(CartoonPropType.STICK.defaultAccentArgb)
                strokeWidth = max(3f, unit * 0.045f)
            }
            canvas.drawLine(leftHandX - unit * 0.02f, leftHandY - unit * 0.06f, leftHandX - unit * 0.08f, footY + unit * 0.02f, stickPaint)
        }
        canvas.restore()

        // 4. Head, Ears, Customizable Hair Styles
        fill.color = colorWithAlpha(spec.skinColorArgb)
        if (!isStick) {
            canvas.drawCircle(-headRadius * 0.96f, headCy + headRadius * 0.06f, headRadius * 0.22f, fill)
            canvas.drawCircle(-headRadius * 0.96f, headCy + headRadius * 0.06f, headRadius * 0.22f, ink)
            canvas.drawCircle(headRadius * 0.96f, headCy + headRadius * 0.06f, headRadius * 0.22f, fill)
            canvas.drawCircle(headRadius * 0.96f, headCy + headRadius * 0.06f, headRadius * 0.22f, ink)
        }
        canvas.drawCircle(0f, headCy, headRadius, fill)
        canvas.drawCircle(0f, headCy, headRadius, ink)

        if (!isStick && spec.hairStyle != CartoonHairStyle.BALD) {
            drawCharacterHair(canvas, headCy, headRadius, spec.hairStyle, colorWithAlpha(spec.hairColorArgb), ink)
        }

        // 5. Facial Expressions, Face Style & Viseme Lip-Sync Mouth
        drawCharacterFace(
            canvas = canvas,
            headCy = headCy,
            r = headRadius,
            expression = expression,
            faceStyle = spec.faceStyle,
            lipSync = lipSync,
            hairColor = colorWithAlpha(spec.hairColorArgb),
            isChibi = isChibi,
            ink = ink,
            alphaInt = alphaInt,
            globalTimeMs = globalTimeMs,
            isSleeping = anim.isSleeping,
            isCrying = anim.isCrying,
        )

        // 6. Head & Hand Accessories (Glasses, Hat, Megaphone, Mic)
        if (CartoonPropType.GLASSES in spec.attachedProps) {
            drawAttachedGlasses(canvas, headCy, headRadius, colorWithAlpha(CartoonPropType.GLASSES.defaultAccentArgb), ink)
        }
        if (CartoonPropType.HAT in spec.attachedProps) {
            drawAttachedHat(canvas, headCy, headRadius, colorWithAlpha(CartoonPropType.HAT.defaultAccentArgb), ink)
        }
        CartoonAnimalsVehiclesRenderer.drawPersonHeadFlourish(
            canvas = canvas,
            headCy = headCy,
            headRadius = headRadius,
            role = spec.personRole,
            ink = ink,
            alphaInt = alphaInt,
        )
        if (CartoonPropType.MEGAPHONE in spec.attachedProps) {
            canvas.save()
            canvas.translate(rightHandX + unit * 0.14f, rightHandY - unit * 0.04f)
            drawStandaloneProp(canvas, unit * 0.36f, CartoonPropType.MEGAPHONE, CartoonPropType.MEGAPHONE.defaultAccentArgb.toInt(), globalTimeMs)
            canvas.restore()
        } else if (CartoonPropType.MIC in spec.attachedProps) {
            canvas.save()
            canvas.translate(rightHandX + unit * 0.06f, rightHandY - unit * 0.08f)
            canvas.rotate(-22f)
            drawStandaloneProp(canvas, unit * 0.28f, CartoonPropType.MIC, CartoonPropType.MIC.defaultAccentArgb.toInt(), globalTimeMs)
            canvas.restore()
        }

        if (anim.isSleeping) {
            canvas.restore()
            val phase = (globalTimeMs % 1800L) / 1800f
            val zPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(alphaInt, 125, 211, 252)
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
            }
            for (i in 0..2) {
                val p = (phase + i * 0.33f) % 1f
                zPaint.alpha = ((1f - p) * alphaInt).roundToInt().coerceIn(20, 255)
                zPaint.textSize = max(12f, unit * (0.14f + p * 0.12f))
                canvas.drawText(
                    "Z",
                    -unit * 0.18f + p * unit * 0.24f,
                    unit * 0.02f - p * unit * 0.36f,
                    zPaint,
                )
            }
        }
    }

    private fun drawCharacterHair(
        canvas: Canvas,
        headCy: Float,
        r: Float,
        hairStyle: CartoonHairStyle,
        hairColor: Int,
        ink: Paint,
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = hairColor
        }
        when (hairStyle) {
            CartoonHairStyle.SPIKY -> {
                val spiky = Path().apply {
                    moveTo(-r * 1.02f, headCy - r * 0.14f)
                    lineTo(-r * 0.85f, headCy - r * 1.18f)
                    lineTo(-r * 0.42f, headCy - r * 0.90f)
                    lineTo(-r * 0.14f, headCy - r * 1.38f)
                    lineTo(r * 0.16f, headCy - r * 0.94f)
                    lineTo(r * 0.56f, headCy - r * 1.30f)
                    lineTo(r * 0.78f, headCy - r * 0.86f)
                    lineTo(r * 1.04f, headCy - r * 0.14f)
                    quadTo(0f, headCy - r * 0.62f, -r * 1.02f, headCy - r * 0.14f)
                    close()
                }
                canvas.drawPath(spiky, fill)
                canvas.drawPath(spiky, ink)
            }
            CartoonHairStyle.CURLY -> {
                val puffs = listOf(
                    Triple(-r * 0.78f, headCy - r * 0.48f, r * 0.34f),
                    Triple(-r * 0.44f, headCy - r * 0.86f, r * 0.36f),
                    Triple(0f, headCy - r * 0.96f, r * 0.38f),
                    Triple(r * 0.44f, headCy - r * 0.86f, r * 0.36f),
                    Triple(r * 0.78f, headCy - r * 0.48f, r * 0.34f),
                )
                puffs.forEach { (px, py, pr) ->
                    canvas.drawCircle(px, py, pr, fill)
                    canvas.drawCircle(px, py, pr, ink)
                }
            }
            CartoonHairStyle.SIDE_PART -> {
                val partPath = Path().apply {
                    moveTo(-r * 1.02f, headCy - r * 0.08f)
                    quadTo(-r * 0.94f, headCy - r * 1.20f, r * 0.18f, headCy - r * 1.16f)
                    quadTo(r * 1.02f, headCy - r * 1.08f, r * 1.04f, headCy - r * 0.16f)
                    quadTo(r * 0.48f, headCy - r * 0.50f, -r * 0.25f, headCy - r * 0.76f)
                    quadTo(-r * 0.65f, headCy - r * 0.36f, -r * 1.02f, headCy - r * 0.08f)
                    close()
                }
                canvas.drawPath(partPath, fill)
                canvas.drawPath(partPath, ink)
            }
            CartoonHairStyle.PONYTAIL -> {
                // Side ponytail tuft + crown cap
                val tail = Path().apply {
                    moveTo(r * 0.82f, headCy - r * 0.65f)
                    quadTo(r * 1.56f, headCy - r * 0.74f, r * 1.48f, headCy + r * 0.24f)
                    quadTo(r * 1.12f, headCy - r * 0.06f, r * 0.86f, headCy - r * 0.35f)
                    close()
                }
                canvas.drawPath(tail, fill)
                canvas.drawPath(tail, ink)
                val cap = Path().apply {
                    moveTo(-r * 1.02f, headCy - r * 0.12f)
                    quadTo(-r * 0.96f, headCy - r * 1.16f, 0f, headCy - r * 1.12f)
                    quadTo(r * 0.96f, headCy - r * 1.16f, r * 1.02f, headCy - r * 0.12f)
                    quadTo(0f, headCy - r * 0.56f, -r * 1.02f, headCy - r * 0.12f)
                    close()
                }
                canvas.drawPath(cap, fill)
                canvas.drawPath(cap, ink)
            }
            CartoonHairStyle.LONG_FLOWING, CartoonHairStyle.SHORT_CLASSIC -> {
                val hairPath = Path().apply {
                    moveTo(-r * 1.02f, headCy - r * 0.12f)
                    quadTo(-r * 0.96f, headCy - r * 1.18f, 0f, headCy - r * 1.12f)
                    quadTo(r * 0.96f, headCy - r * 1.18f, r * 1.02f, headCy - r * 0.12f)
                    quadTo(r * 0.55f, headCy - r * 0.62f, 0f, headCy - r * 0.48f)
                    quadTo(-r * 0.55f, headCy - r * 0.64f, -r * 1.02f, headCy - r * 0.12f)
                    close()
                }
                canvas.drawPath(hairPath, fill)
                canvas.drawPath(hairPath, ink)
            }
            CartoonHairStyle.BALD -> Unit
        }
    }

    private fun drawCharacterFace(
        canvas: Canvas,
        headCy: Float,
        r: Float,
        expression: CartoonExpression,
        faceStyle: CartoonFaceStyle,
        lipSync: LipSyncFrameState,
        hairColor: Int,
        isChibi: Boolean,
        ink: Paint,
        alphaInt: Int,
        globalTimeMs: Long,
        isSleeping: Boolean = false,
        isCrying: Boolean = false,
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val eyeOffsetX = r * 0.36f
        val eyeY = headCy - r * 0.05f
        val eyeR = r * when {
            isChibi || faceStyle == CartoonFaceStyle.BIG_ANIME -> 0.20f
            faceStyle == CartoonFaceStyle.BOLD_COMIC -> 0.16f
            else -> 0.14f
        }

        // Periodic natural blink every ~3.4 seconds
        val blinkCycle = globalTimeMs % 3400L
        val isBlinking = blinkCycle in 3260L..3380L && expression != CartoonExpression.SURPRISED

        // Rosy cheeks for Happy / Laughing / Chibi / Soft Cute face style
        if (!isSleeping && (expression == CartoonExpression.HAPPY ||
            expression == CartoonExpression.LAUGHING ||
            isChibi ||
            faceStyle == CartoonFaceStyle.SOFT_CUTE)
        ) {
            fill.color = Color.argb((alphaInt * 0.38f).roundToInt(), 255, 110, 128)
            canvas.drawOval(RectF(-r * 0.68f, eyeY + eyeR * 0.9f, -r * 0.34f, eyeY + eyeR * 1.9f), fill)
            canvas.drawOval(RectF(r * 0.34f, eyeY + eyeR * 0.9f, r * 0.68f, eyeY + eyeR * 1.9f), fill)
        }

        // Subtle cartoon nose accent for Bold Comic / Beard Stubble styles
        if (faceStyle == CartoonFaceStyle.BOLD_COMIC || faceStyle == CartoonFaceStyle.BEARD_STUBBLE) {
            canvas.drawArc(
                RectF(-r * 0.09f, eyeY + r * 0.08f, r * 0.09f, eyeY + r * 0.28f),
                -30f,
                165f,
                false,
                ink,
            )
        }

        // Eyes
        if (isSleeping) {
            val sleepArc = Paint(ink).apply { strokeWidth = max(2.4f, r * 0.08f) }
            canvas.drawArc(RectF(-eyeOffsetX - eyeR, eyeY - eyeR * 0.2f, -eyeOffsetX + eyeR, eyeY + eyeR * 0.9f), 15f, 150f, false, sleepArc)
            canvas.drawArc(RectF(eyeOffsetX - eyeR, eyeY - eyeR * 0.2f, eyeOffsetX + eyeR, eyeY + eyeR * 0.9f), 15f, 150f, false, sleepArc)
        } else if (expression == CartoonExpression.LAUGHING || isBlinking) {
            val arcPaint = Paint(ink).apply { strokeWidth = max(2.4f, r * 0.08f) }
            canvas.drawArc(RectF(-eyeOffsetX - eyeR, eyeY - eyeR * 0.5f, -eyeOffsetX + eyeR, eyeY + eyeR), 195f, 150f, false, arcPaint)
            canvas.drawArc(RectF(eyeOffsetX - eyeR, eyeY - eyeR * 0.5f, eyeOffsetX + eyeR, eyeY + eyeR), 195f, 150f, false, arcPaint)
        } else {
            val scaleEye = if (expression == CartoonExpression.SURPRISED) 1.24f else 1f
            fill.color = Color.argb(alphaInt, 255, 255, 255)
            canvas.drawCircle(-eyeOffsetX, eyeY, eyeR * scaleEye, fill)
            canvas.drawCircle(-eyeOffsetX, eyeY, eyeR * scaleEye, ink)
            canvas.drawCircle(eyeOffsetX, eyeY, eyeR * scaleEye, fill)
            canvas.drawCircle(eyeOffsetX, eyeY, eyeR * scaleEye, ink)

            fill.color = Color.argb(alphaInt, 18, 22, 34)
            val pupilR = eyeR * if (expression == CartoonExpression.SURPRISED) 0.46f else 0.58f
            canvas.drawCircle(-eyeOffsetX + eyeR * 0.14f, eyeY, pupilR, fill)
            canvas.drawCircle(eyeOffsetX + eyeR * 0.14f, eyeY, pupilR, fill)

            // Eye specular glint
            fill.color = Color.argb(alphaInt, 255, 255, 255)
            canvas.drawCircle(-eyeOffsetX + eyeR * 0.28f, eyeY - eyeR * 0.24f, pupilR * 0.36f, fill)
            canvas.drawCircle(eyeOffsetX + eyeR * 0.28f, eyeY - eyeR * 0.24f, pupilR * 0.36f, fill)
        }

        // Eyebrows (thicker for Expressive Brows / Bold Comic)
        val browThickness = when (faceStyle) {
            CartoonFaceStyle.EXPRESSIVE_BROWS -> max(3.6f, r * 0.14f)
            CartoonFaceStyle.BOLD_COMIC -> max(3.0f, r * 0.11f)
            else -> max(2.4f, r * 0.085f)
        }
        val browPaint = Paint(ink).apply { strokeWidth = browThickness }
        val browY = eyeY - eyeR * 1.55f
        when (expression) {
            CartoonExpression.ANGRY -> {
                canvas.drawLine(-eyeOffsetX - eyeR, browY - r * 0.05f, -eyeOffsetX + eyeR, browY + r * 0.10f, browPaint)
                canvas.drawLine(eyeOffsetX - eyeR, browY + r * 0.10f, eyeOffsetX + eyeR, browY - r * 0.05f, browPaint)
            }
            CartoonExpression.SAD -> {
                canvas.drawLine(-eyeOffsetX - eyeR, browY + r * 0.08f, -eyeOffsetX + eyeR, browY - r * 0.06f, browPaint)
                canvas.drawLine(eyeOffsetX - eyeR, browY - r * 0.06f, eyeOffsetX + eyeR, browY + r * 0.08f, browPaint)
                val tearFlow = ((globalTimeMs % 900L) / 900f)
                fill.color = Color.argb(alphaInt, 56, 189, 248)
                if (isCrying) {
                    // Animated dual tear streams for CRY_SAD action
                    for (tIdx in 0..1) {
                        val dropP = (tearFlow + tIdx * 0.5f) % 1f
                        val dy = eyeY + eyeR * 0.9f + dropP * r * 0.52f
                        canvas.drawOval(RectF(-eyeOffsetX - eyeR * 0.72f, dy - r * 0.07f, -eyeOffsetX - eyeR * 0.28f, dy + r * 0.10f), fill)
                        canvas.drawOval(RectF(eyeOffsetX + eyeR * 0.28f, dy - r * 0.07f, eyeOffsetX + eyeR * 0.72f, dy + r * 0.10f), fill)
                    }
                } else {
                    canvas.drawCircle(eyeOffsetX + eyeR * 0.6f, eyeY + eyeR * 1.4f, r * 0.07f, fill)
                }
            }
            CartoonExpression.SURPRISED -> {
                canvas.drawArc(RectF(-eyeOffsetX - eyeR, browY - r * 0.16f, -eyeOffsetX + eyeR, browY + r * 0.06f), 195f, 150f, false, browPaint)
                canvas.drawArc(RectF(eyeOffsetX - eyeR, browY - r * 0.16f, eyeOffsetX + eyeR, browY + r * 0.06f), 195f, 150f, false, browPaint)
            }
            else -> {
                canvas.drawLine(-eyeOffsetX - eyeR * 0.85f, browY, -eyeOffsetX + eyeR * 0.85f, browY - r * 0.03f, browPaint)
                canvas.drawLine(eyeOffsetX - eyeR * 0.85f, browY - r * 0.03f, eyeOffsetX + eyeR * 0.85f, browY, browPaint)
            }
        }

        // Optional Mustache & Chin Beard for BEARD_STUBBLE face style
        val mouthY = headCy + r * 0.42f
        val mouthW = r * 0.38f
        if (faceStyle == CartoonFaceStyle.BEARD_STUBBLE) {
            fill.color = hairColor
            val beard = RectF(-r * 0.58f, mouthY + r * 0.05f, r * 0.58f, headCy + r * 0.96f)
            canvas.drawArc(beard, 0f, 180f, true, fill)
            val mustache = Path().apply {
                moveTo(0f, mouthY - r * 0.14f)
                quadTo(-r * 0.24f, mouthY - r * 0.22f, -r * 0.42f, mouthY - r * 0.02f)
                quadTo(-r * 0.18f, mouthY - r * 0.02f, 0f, mouthY - r * 0.06f)
                quadTo(r * 0.18f, mouthY - r * 0.02f, r * 0.42f, mouthY - r * 0.02f)
                quadTo(r * 0.24f, mouthY - r * 0.22f, 0f, mouthY - r * 0.14f)
                close()
            }
            canvas.drawPath(mustache, fill)
        }

        // Mouth (Phase 3 Multi-Viseme Lip-Sync / Talking / Expressive)
        if (lipSync.openness > 0.06f && lipSync.mouthShape != CartoonMouthShape.CLOSED) {
            when (lipSync.mouthShape) {
                CartoonMouthShape.SMALL_O -> {
                    val oW = r * (0.14f + lipSync.openness * 0.12f)
                    val oH = r * (0.14f + lipSync.openness * 0.18f)
                    val rect = RectF(-oW, mouthY - oH * 0.45f, oW, mouthY + oH * 0.75f)
                    fill.color = Color.argb(alphaInt, 128, 22, 42)
                    canvas.drawOval(rect, fill)
                    canvas.drawOval(rect, ink)
                }
                CartoonMouthShape.ROUND_OO -> {
                    val oR = r * (0.18f + lipSync.openness * 0.12f)
                    val rect = RectF(-oR, mouthY - oR * 0.55f, oR, mouthY + oR * 0.85f)
                    fill.color = Color.argb(alphaInt, 112, 18, 36)
                    canvas.drawOval(rect, fill)
                    fill.color = Color.argb(alphaInt, 244, 114, 134)
                    canvas.drawOval(RectF(-oR * 0.55f, mouthY + oR * 0.12f, oR * 0.55f, rect.bottom - 2f), fill)
                    canvas.drawOval(rect, ink)
                }
                CartoonMouthShape.SMILE_EE -> {
                    val eeH = r * (0.12f + lipSync.openness * 0.14f)
                    val rect = RectF(-mouthW * 1.05f, mouthY - eeH * 0.45f, mouthW * 1.05f, mouthY + eeH * 0.75f)
                    fill.color = Color.argb(alphaInt, 255, 255, 255)
                    canvas.drawRoundRect(rect, eeH * 0.45f, eeH * 0.45f, fill)
                    canvas.drawRoundRect(rect, eeH * 0.45f, eeH * 0.45f, ink)
                    canvas.drawLine(rect.left + 3f, mouthY + eeH * 0.12f, rect.right - 3f, mouthY + eeH * 0.12f, ink)
                }
                CartoonMouthShape.TEETH_FV -> {
                    val fvH = r * 0.14f
                    val rect = RectF(-mouthW * 0.78f, mouthY - fvH * 0.4f, mouthW * 0.78f, mouthY + fvH * 0.7f)
                    fill.color = Color.argb(alphaInt, 128, 22, 42)
                    canvas.drawRoundRect(rect, 6f, 6f, fill)
                    fill.color = Color.argb(alphaInt, 255, 255, 255)
                    canvas.drawRect(rect.left + 2f, rect.top + 1f, rect.right - 2f, mouthY + fvH * 0.22f, fill)
                    canvas.drawRoundRect(rect, 6f, 6f, ink)
                }
                CartoonMouthShape.WIDE_AH, CartoonMouthShape.AUTO, CartoonMouthShape.CLOSED -> {
                    val openH = r * (0.10f + lipSync.openness * 0.30f)
                    val mouthRect = RectF(-mouthW * 0.88f, mouthY - openH * 0.45f, mouthW * 0.88f, mouthY + openH)
                    fill.color = Color.argb(alphaInt, 128, 22, 42)
                    canvas.drawOval(mouthRect, fill)
                    fill.color = Color.argb(alphaInt, 244, 114, 134)
                    canvas.drawOval(
                        RectF(mouthRect.left + mouthW * 0.25f, mouthY + openH * 0.2f, mouthRect.right - mouthW * 0.25f, mouthRect.bottom - openH * 0.08f),
                        fill,
                    )
                    if (lipSync.openness > 0.35f) {
                        fill.color = Color.argb(alphaInt, 255, 255, 255)
                        canvas.drawRect(mouthRect.left + mouthW * 0.2f, mouthRect.top + 1f, mouthRect.right - mouthW * 0.2f, mouthRect.top + openH * 0.28f, fill)
                    }
                    canvas.drawOval(mouthRect, ink)
                }
            }
        } else {
            when (expression) {
                CartoonExpression.HAPPY -> {
                    canvas.drawArc(RectF(-mouthW, mouthY - r * 0.16f, mouthW, mouthY + r * 0.24f), 15f, 150f, false, ink)
                }
                CartoonExpression.LAUGHING -> {
                    val laughRect = RectF(-mouthW, mouthY - r * 0.12f, mouthW, mouthY + r * 0.30f)
                    fill.color = Color.argb(alphaInt, 148, 26, 48)
                    canvas.drawArc(laughRect, 0f, 180f, true, fill)
                    fill.color = Color.argb(alphaInt, 255, 255, 255)
                    canvas.drawRect(laughRect.left + r * 0.06f, mouthY + r * 0.08f, laughRect.right - r * 0.06f, mouthY + r * 0.15f, fill)
                    canvas.drawArc(laughRect, 0f, 180f, true, ink)
                }
                CartoonExpression.ANGRY -> {
                    val frown = RectF(-mouthW * 0.8f, mouthY - r * 0.02f, mouthW * 0.8f, mouthY + r * 0.28f)
                    canvas.drawArc(frown, 200f, 140f, false, ink)
                }
                CartoonExpression.SAD -> {
                    val sadRect = RectF(-mouthW * 0.72f, mouthY, mouthW * 0.72f, mouthY + r * 0.26f)
                    canvas.drawArc(sadRect, 205f, 130f, false, ink)
                }
                CartoonExpression.SURPRISED -> {
                    fill.color = Color.argb(alphaInt, 128, 22, 42)
                    val oRect = RectF(-r * 0.16f, mouthY - r * 0.12f, r * 0.16f, mouthY + r * 0.24f)
                    canvas.drawOval(oRect, fill)
                    canvas.drawOval(oRect, ink)
                }
                CartoonExpression.IDLE, CartoonExpression.TALKING -> {
                    canvas.drawLine(-mouthW * 0.65f, mouthY + r * 0.04f, mouthW * 0.65f, mouthY + r * 0.04f, ink)
                }
            }
        }
    }

    private fun drawAttachedGlasses(canvas: Canvas, headCy: Float, r: Float, accent: Int, ink: Paint) {
        val eyeY = headCy - r * 0.05f
        val lensW = r * 0.42f
        val lensH = r * 0.30f
        val tint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(90, Color.red(accent), Color.green(accent), Color.blue(accent))
        }
        val frame = Paint(ink).apply {
            color = accent
            strokeWidth = max(2.5f, r * 0.085f)
        }
        val left = RectF(-r * 0.58f, eyeY - lensH * 0.55f, -r * 0.58f + lensW, eyeY + lensH * 0.55f)
        val right = RectF(r * 0.58f - lensW, eyeY - lensH * 0.55f, r * 0.58f, eyeY + lensH * 0.55f)
        canvas.drawRoundRect(left, 6f, 6f, tint)
        canvas.drawRoundRect(right, 6f, 6f, tint)
        canvas.drawRoundRect(left, 6f, 6f, frame)
        canvas.drawRoundRect(right, 6f, 6f, frame)
        canvas.drawLine(left.right, eyeY, right.left, eyeY, frame)
    }

    private fun drawAttachedHat(canvas: Canvas, headCy: Float, r: Float, accent: Int, ink: Paint) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        val brimY = headCy - r * 0.72f
        // Crown
        val crown = RectF(-r * 0.85f, brimY - r * 0.68f, r * 0.85f, brimY + r * 0.14f)
        canvas.drawArc(crown, 180f, 180f, true, fill)
        canvas.drawArc(crown, 180f, 180f, true, ink)
        // Hat band
        fill.color = 0xFF1A237E.toInt()
        canvas.drawRect(-r * 0.80f, brimY - r * 0.14f, r * 0.80f, brimY + r * 0.02f, fill)
        // Cap visor / brim
        fill.color = accent
        val brim = RectF(-r * 1.12f, brimY - r * 0.04f, r * 1.24f, brimY + r * 0.12f)
        canvas.drawRoundRect(brim, r * 0.08f, r * 0.08f, fill)
        canvas.drawRoundRect(brim, r * 0.08f, r * 0.08f, ink)
    }

    private fun drawAttachedBag(canvas: Canvas, unit: Float, accent: Int, ink: Paint) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        val bagRect = RectF(-unit * 0.42f, -unit * 0.02f, -unit * 0.14f, unit * 0.34f)
        canvas.drawRoundRect(bagRect, unit * 0.08f, unit * 0.08f, fill)
        canvas.drawRoundRect(bagRect, unit * 0.08f, unit * 0.08f, ink)
    }

    // -------------------------------------------------------------------------
    // Standalone Props (Megaphone, Hat, Glasses, Stick, Mic, Bag)
    // -------------------------------------------------------------------------

    fun drawStandaloneProp(
        canvas: Canvas,
        unit: Float,
        propType: CartoonPropType,
        accentColor: Int,
        timeMs: Long,
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = INK_COLOR
            strokeWidth = max(2.4f, unit * 0.045f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        if (CartoonStoryOverlayRenderer.drawStoryOverlayProp(canvas, unit, propType, accentColor, timeMs)) {
            return
        }

        when (propType) {
            CartoonPropType.MEGAPHONE, CartoonPropType.NONE -> {
                // Handle
                fill.color = 0xFF334155.toInt()
                val handle = RectF(-unit * 0.32f, unit * 0.06f, -unit * 0.14f, unit * 0.44f)
                canvas.drawRoundRect(handle, 6f, 6f, fill)
                canvas.drawRoundRect(handle, 6f, 6f, ink)
                // Cone body
                val cone = Path().apply {
                    moveTo(-unit * 0.44f, -unit * 0.12f)
                    lineTo(unit * 0.36f, -unit * 0.42f)
                    lineTo(unit * 0.36f, unit * 0.30f)
                    lineTo(-unit * 0.44f, unit * 0.12f)
                    close()
                }
                fill.color = Color.WHITE
                canvas.drawPath(cone, fill)
                canvas.drawPath(cone, ink)
                // Rim + Back cap
                fill.color = accentColor
                val rim = RectF(unit * 0.28f, -unit * 0.44f, unit * 0.44f, unit * 0.32f)
                canvas.drawRoundRect(rim, 8f, 8f, fill)
                canvas.drawRoundRect(rim, 8f, 8f, ink)
                val cap = RectF(-unit * 0.52f, -unit * 0.14f, -unit * 0.36f, unit * 0.14f)
                canvas.drawRoundRect(cap, 6f, 6f, fill)
                canvas.drawRoundRect(cap, 6f, 6f, ink)
                // Animated comic sound waves!
                val wavePaint = Paint(ink).apply {
                    color = 0xFFF5C542.toInt()
                    strokeWidth = max(2.5f, unit * 0.045f)
                }
                val pulse = ((timeMs / 260L) % 3L).toInt()
                for (i in 0..2) {
                    val r = unit * (0.20f + i * 0.14f)
                    wavePaint.alpha = if (i <= pulse) 240 else 85
                    canvas.drawArc(
                        RectF(unit * 0.34f - r * 0.2f, -unit * 0.06f - r, unit * 0.34f + r, -unit * 0.06f + r),
                        -42f,
                        84f,
                        false,
                        wavePaint,
                    )
                }
            }
            CartoonPropType.HAT -> {
                drawAttachedHat(canvas, unit * 0.38f, unit * 0.56f, accentColor, ink)
            }
            CartoonPropType.GLASSES -> {
                drawAttachedGlasses(canvas, 0f, unit * 0.85f, accentColor, ink)
            }
            CartoonPropType.STICK -> {
                val wood = Paint(ink).apply {
                    color = accentColor
                    strokeWidth = max(4f, unit * 0.12f)
                }
                canvas.drawLine(-unit * 0.25f, -unit * 0.52f, unit * 0.25f, unit * 0.52f, wood)
                canvas.drawArc(RectF(-unit * 0.44f, -unit * 0.62f, -unit * 0.14f, -unit * 0.34f), 180f, 200f, false, wood)
            }
            CartoonPropType.MIC -> {
                fill.color = 0xFF1E293B.toInt()
                val handle = RectF(-unit * 0.12f, -unit * 0.04f, unit * 0.12f, unit * 0.52f)
                canvas.drawRoundRect(handle, 8f, 8f, fill)
                canvas.drawRoundRect(handle, 8f, 8f, ink)
                fill.color = accentColor
                canvas.drawCircle(0f, -unit * 0.24f, unit * 0.24f, fill)
                canvas.drawCircle(0f, -unit * 0.24f, unit * 0.24f, ink)
                canvas.drawLine(-unit * 0.22f, -unit * 0.24f, unit * 0.22f, -unit * 0.24f, ink)
            }
            CartoonPropType.BAG -> {
                fill.color = accentColor
                val body = RectF(-unit * 0.36f, -unit * 0.34f, unit * 0.36f, unit * 0.44f)
                canvas.drawRoundRect(body, unit * 0.14f, unit * 0.14f, fill)
                canvas.drawRoundRect(body, unit * 0.14f, unit * 0.14f, ink)
                fill.color = 0xFFF5C542.toInt()
                val pocket = RectF(-unit * 0.24f, unit * 0.04f, unit * 0.24f, unit * 0.34f)
                canvas.drawRoundRect(pocket, unit * 0.08f, unit * 0.08f, fill)
                canvas.drawRoundRect(pocket, unit * 0.08f, unit * 0.08f, ink)
                canvas.drawArc(RectF(-unit * 0.16f, -unit * 0.52f, unit * 0.16f, -unit * 0.24f), 180f, 180f, false, ink)
            }
            else -> Unit
        }
    }

    // -------------------------------------------------------------------------
    // Speech Bubbles, Thought Clouds & Stylized Comic Titles
    // -------------------------------------------------------------------------

    private fun drawCartoonBubble(
        canvas: Canvas,
        unit: Float,
        spec: CartoonLayerSpec,
        alpha: Float,
        context: Context? = null,
    ) {
        val text = spec.bubbleText.trim().ifBlank { "Hello!" }
        val alphaInt = (alpha * 255f).roundToInt().coerceIn(0, 255)
        val bgRaw = spec.bubbleBgArgb.toInt()
        val txtRaw = spec.bubbleTextArgb.toInt()
        val borderRaw = spec.bubbleBorderArgb.toInt()
        val fontSizeScale = (spec.bubbleFontSizeSp / 18f).coerceIn(0.55f, 2.4f)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alphaInt, Color.red(txtRaw), Color.green(txtRaw), Color.blue(txtRaw))
            textSize = (unit * (if (spec.bubbleStyle == CartoonBubbleStyle.COMIC_TITLE) 0.21f else 0.155f) * fontSizeScale)
                .coerceIn(11f, 160f)
            typeface = resolveStudioTypeface(context, spec.bubbleFontId)
        }

        val maxW = (unit * 1.75f).roundToInt().coerceAtLeast(115)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, textPaint, maxW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.1f)
            .build()

        var maxLineW = 0f
        for (i in 0 until layout.lineCount) {
            maxLineW = max(maxLineW, layout.getLineWidth(i))
        }
        val padH = unit * 0.18f
        val padV = unit * 0.13f
        val boxW = max(unit * 0.65f, maxLineW + padH * 2f)
        val boxH = max(unit * 0.36f, layout.height + padV * 2f)
        val rect = RectF(-boxW / 2f, -boxH / 2f, boxW / 2f, boxH / 2f)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(alphaInt, Color.red(bgRaw), Color.green(bgRaw), Color.blue(bgRaw))
        }
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb((alphaInt * 0.32f).roundToInt(), 0, 0, 0)
        }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(alphaInt, Color.red(borderRaw), Color.green(borderRaw), Color.blue(borderRaw))
            strokeWidth = max(2.6f, unit * 0.028f)
            strokeJoin = Paint.Join.ROUND
        }

        when (spec.bubbleStyle) {
            CartoonBubbleStyle.SPEECH_LEFT, CartoonBubbleStyle.SPEECH_RIGHT -> {
                val tailDir = if (spec.bubbleStyle == CartoonBubbleStyle.SPEECH_LEFT) -1f else 1f
                val corner = unit * 0.16f
                canvas.drawRoundRect(RectF(rect.left + 4f, rect.top + 6f, rect.right + 4f, rect.bottom + 6f), corner, corner, shadow)
                canvas.drawRoundRect(rect, corner, corner, fill)
                canvas.drawRoundRect(rect, corner, corner, ink)

                val tail = Path().apply {
                    moveTo(tailDir * boxW * 0.14f, rect.bottom - 2f)
                    lineTo(tailDir * boxW * 0.36f, rect.bottom + unit * 0.22f)
                    lineTo(tailDir * boxW * 0.30f, rect.bottom - 2f)
                    close()
                }
                canvas.drawPath(tail, fill)
                canvas.drawPath(tail, ink)
            }
            CartoonBubbleStyle.THOUGHT_CLOUD -> {
                val corner = boxH * 0.45f
                canvas.drawRoundRect(rect, corner, corner, fill)
                canvas.drawRoundRect(rect, corner, corner, ink)
                // Trailing thought puffs
                canvas.drawCircle(-boxW * 0.18f, rect.bottom + unit * 0.10f, unit * 0.065f, fill)
                canvas.drawCircle(-boxW * 0.18f, rect.bottom + unit * 0.10f, unit * 0.065f, ink)
                canvas.drawCircle(-boxW * 0.28f, rect.bottom + unit * 0.22f, unit * 0.042f, fill)
                canvas.drawCircle(-boxW * 0.28f, rect.bottom + unit * 0.22f, unit * 0.042f, ink)
            }
            CartoonBubbleStyle.SHOUT_BURST -> {
                val spikes = 14
                val outerRx = boxW * 0.62f
                val outerRy = boxH * 0.72f
                val innerRx = boxW * 0.48f
                val innerRy = boxH * 0.52f
                val burst = Path()
                for (i in 0 until spikes * 2) {
                    val angle = i * PI / spikes
                    val rx = if (i % 2 == 0) outerRx else innerRx
                    val ry = if (i % 2 == 0) outerRy else innerRy
                    val px = (cos(angle) * rx).toFloat()
                    val py = (sin(angle) * ry).toFloat()
                    if (i == 0) burst.moveTo(px, py) else burst.lineTo(px, py)
                }
                burst.close()
                canvas.drawPath(burst, fill)
                canvas.drawPath(burst, ink)
            }
            CartoonBubbleStyle.ROUNDED_BUBBLE -> {
                val pillCorner = boxH * 0.5f
                canvas.drawRoundRect(RectF(rect.left + 4f, rect.top + 6f, rect.right + 4f, rect.bottom + 6f), pillCorner, pillCorner, shadow)
                canvas.drawRoundRect(rect, pillCorner, pillCorner, fill)
                canvas.drawRoundRect(rect, pillCorner, pillCorner, ink)
            }
            CartoonBubbleStyle.RECTANGULAR_BUBBLE -> {
                canvas.drawRect(RectF(rect.left + 5f, rect.top + 6f, rect.right + 5f, rect.bottom + 6f), shadow)
                canvas.drawRect(rect, fill)
                ink.strokeWidth = max(3.2f, unit * 0.034f)
                canvas.drawRect(rect, ink)
            }
            CartoonBubbleStyle.CUSTOM_TEXT_BUBBLE -> {
                // Clean translucent custom dialogue banner with double border accent
                val corner = unit * 0.12f
                fill.color = Color.argb((alphaInt * 0.88f).roundToInt(), Color.red(bgRaw), Color.green(bgRaw), Color.blue(bgRaw))
                canvas.drawRoundRect(rect, corner, corner, fill)
                canvas.drawRoundRect(rect, corner, corner, ink)
                val innerRect = RectF(rect.left + 5f, rect.top + 5f, rect.right - 5f, rect.bottom - 5f)
                val innerInk = Paint(ink).apply {
                    strokeWidth = max(1.5f, unit * 0.015f)
                    this.alpha = (alphaInt * 0.65f).roundToInt()
                }
                canvas.drawRoundRect(innerRect, corner * 0.7f, corner * 0.7f, innerInk)
            }
            CartoonBubbleStyle.COMIC_TITLE -> {
                // Bold slanted comic title plaque with customizable border
                canvas.save()
                canvas.skew(-0.12f, 0f)
                canvas.drawRoundRect(RectF(rect.left + 6f, rect.top + 8f, rect.right + 6f, rect.bottom + 8f), 12f, 12f, shadow)
                canvas.drawRoundRect(rect, 12f, 12f, fill)
                ink.strokeWidth = max(3.5f, unit * 0.038f)
                canvas.drawRoundRect(rect, 12f, 12f, ink)
                canvas.restore()
            }
        }

        // Centered multiline text
        canvas.save()
        canvas.translate(-layout.width / 2f, -layout.height / 2f)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawCartoonTextLayer(
        canvas: Canvas,
        unit: Float,
        spec: CartoonLayerSpec,
        alpha: Float,
        context: Context? = null,
    ) {
        val text = spec.bubbleText.trim().ifBlank { "Cartoon Title" }
        val alphaInt = (alpha * 255f).roundToInt().coerceIn(0, 255)
        val txtRaw = spec.bubbleTextArgb.toInt()
        val borderRaw = spec.bubbleBorderArgb.toInt()
        val fontSizeScale = (spec.bubbleFontSizeSp / 18f).coerceIn(0.55f, 2.4f)
        val tf = resolveStudioTypeface(context, spec.bubbleFontId)

        val strokePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(4f, unit * 0.04f)
            color = Color.argb(alphaInt, Color.red(borderRaw), Color.green(borderRaw), Color.blue(borderRaw))
            textSize = (unit * 0.24f * fontSizeScale).coerceIn(14f, 160f)
            typeface = tf
        }
        val fillPaint = TextPaint(strokePaint).apply {
            style = Paint.Style.FILL
            color = Color.argb(alphaInt, Color.red(txtRaw), Color.green(txtRaw), Color.blue(txtRaw))
        }
        val maxW = (unit * 1.9f).roundToInt().coerceAtLeast(140)
        val strokeLayout = StaticLayout.Builder.obtain(text, 0, text.length, strokePaint, maxW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        val fillLayout = StaticLayout.Builder.obtain(text, 0, text.length, fillPaint, maxW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        canvas.save()
        canvas.translate(-fillLayout.width / 2f, -fillLayout.height / 2f)
        strokeLayout.draw(canvas)
        fillLayout.draw(canvas)
        canvas.restore()
    }

    private fun drawCartoonAudioBadge(
        canvas: Canvas,
        unit: Float,
        spec: CartoonLayerSpec,
        timeMs: Long,
    ) {
        val halfW = unit * 0.72f
        val halfH = unit * 0.24f
        val rect = RectF(-halfW, -halfH, halfW, halfH)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC0F1A33.toInt() }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0xFF00E5FF.toInt()
            strokeWidth = 3f
        }
        canvas.drawRoundRect(rect, halfH, halfH, fill)
        canvas.drawRoundRect(rect, halfH, halfH, border)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF5C542.toInt()
            strokeWidth = max(3f, unit * 0.025f)
            strokeCap = Paint.Cap.ROUND
        }
        for (i in -4..4) {
            val phase = (timeMs / 120.0) + i * 0.7
            val barH = halfH * (0.25f + 0.55f * abs(sin(phase)).toFloat())
            val bx = i * (halfW * 0.16f)
            canvas.drawLine(bx, -barH, bx, barH, barPaint)
        }
    }

    private fun drawCartoonVideoLayerFrame(
        canvas: Canvas,
        unit: Float,
        spec: CartoonLayerSpec,
        alpha: Float,
        timeMs: Long,
    ) {
        val alphaInt = (alpha * 255f).roundToInt().coerceIn(0, 255)
        val halfW = unit * 0.82f
        val halfH = unit * 0.50f
        val rect = RectF(-halfW, -halfH, halfW, halfH)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alphaInt * 0.82f).roundToInt(), 15, 23, 42)
        }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(alphaInt, 41, 121, 255)
            strokeWidth = 3.5f
        }
        canvas.drawRoundRect(rect, 14f, 14f, bg)
        canvas.drawRoundRect(rect, 14f, 14f, border)
        // Play triangle indicator
        val play = Path().apply {
            val s = unit * 0.16f
            moveTo(-s * 0.5f, -s * 0.7f)
            lineTo(s * 0.85f, 0f)
            lineTo(-s * 0.5f, s * 0.7f)
            close()
        }
        val playPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alphaInt, 245, 197, 66)
        }
        canvas.drawPath(play, playPaint)
        // Subtle animated playhead bar
        val progress = ((timeMs - spec.startMs).coerceAtLeast(0L).toFloat() / spec.durationMs.coerceAtLeast(300L).toFloat()).coerceIn(0f, 1f)
        val barY = halfH - unit * 0.08f
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alphaInt * 0.4f).roundToInt(), 255, 255, 255)
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }
        val progPaint = Paint(trackPaint).apply { color = Color.argb(alphaInt, 0, 229, 255) }
        canvas.drawLine(-halfW + 14f, barY, halfW - 14f, barY, trackPaint)
        canvas.drawLine(-halfW + 14f, barY, -halfW + 14f + (halfW * 2f - 28f) * progress, barY, progPaint)
    }

    private fun drawSelectionFrame(
        canvas: Canvas,
        unit: Float,
        layerType: CartoonLayerType,
        isLocked: Boolean,
    ) {
        val halfW = when (layerType) {
            CartoonLayerType.BACKGROUND -> unit * 0.96f
            CartoonLayerType.CHARACTER -> unit * 0.56f
            CartoonLayerType.PROP -> unit * 0.46f
            CartoonLayerType.SPEECH_BUBBLE, CartoonLayerType.TEXT -> unit * 0.92f
            CartoonLayerType.AUDIO -> unit * 0.76f
            CartoonLayerType.VIDEO -> unit * 0.86f
        }
        val halfH = when (layerType) {
            CartoonLayerType.BACKGROUND -> unit * 0.72f
            CartoonLayerType.CHARACTER -> unit * 0.80f
            CartoonLayerType.PROP -> unit * 0.48f
            CartoonLayerType.SPEECH_BUBBLE, CartoonLayerType.TEXT -> unit * 0.44f
            CartoonLayerType.AUDIO -> unit * 0.28f
            CartoonLayerType.VIDEO -> unit * 0.54f
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = if (isLocked) 0xFFFF5252.toInt() else 0xFFF5C542.toInt()
            strokeWidth = 3.2f
            pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
        }
        val rect = RectF(-halfW, -halfH, halfW, halfH)
        canvas.drawRoundRect(rect, 12f, 12f, borderPaint)

        val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLocked) 0xFFFF5252.toInt() else 0xFF00E5FF.toInt()
        }
        val r = 6.5f
        canvas.drawCircle(rect.left, rect.top, r, cornerPaint)
        canvas.drawCircle(rect.right, rect.top, r, cornerPaint)
        canvas.drawCircle(rect.left, rect.bottom, r, cornerPaint)
        canvas.drawCircle(rect.right, rect.bottom, r, cornerPaint)
    }
}
