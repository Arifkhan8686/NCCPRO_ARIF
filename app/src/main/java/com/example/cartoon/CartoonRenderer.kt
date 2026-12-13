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
import com.example.data.local.TimelineTrackItemEntity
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
 * Evaluates audio-reactive lip-sync mouth openness (0f..1f) from active AUD timeline tracks,
 * falling back to natural syllable cadence when talking without an active audio clip.
 */
object AudioLipSyncEvaluator {

    fun evaluateMouthOpenness(
        globalTimeMs: Long,
        audioItems: List<TimelineTrackItemEntity>,
        lipSyncEnabled: Boolean,
        isTalkingState: Boolean,
    ): Float {
        if (lipSyncEnabled && audioItems.isNotEmpty()) {
            var peakEnergy = 0f
            var foundActiveAudio = false
            for (item in audioItems) {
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
            if (foundActiveAudio) {
                // Apply subtle syllable micro-modulation so sustained notes still feel organic
                val micro = 0.85f + 0.15f * sin(globalTimeMs * 0.032f)
                return ((peakEnergy - 0.08f) / 0.72f * micro).coerceIn(0f, 1f)
            }
        }

        if (!isTalkingState) return 0f
        // Natural multi-harmonic speech cadence when no audio track is active at this timestamp
        val tSec = globalTimeMs / 1000.0
        val wave = 0.52 + 0.34 * sin(tSec * 14.5) + 0.22 * sin(tSec * 23.0 + 1.1) + 0.12 * cos(tSec * 7.2)
        val syllableGate = if (sin(tSec * 3.1) > -0.68) 1.0 else 0.15
        return (wave * syllableGate).toFloat().coerceIn(0.06f, 0.96f)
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
    )

    // -------------------------------------------------------------------------
    // Scene Backgrounds (5 Built-In Illustrated Scenes + High-Res PNG Export)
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
            CartoonBackgroundStyle.VILLAGE_HILLS -> drawVillageHillsScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.CITY_STREET -> drawCityStreetScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.CLASSROOM -> drawClassroomScene(canvas, width, height, timeMs)
            CartoonBackgroundStyle.PARK -> drawParkScene(canvas, width, height, timeMs)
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
    ) {
        if (width <= 1f || height <= 1f) return
        if (globalTimeMs < spec.startMs || globalTimeMs > spec.endMs) return

        val localMs = (globalTimeMs - spec.startMs).coerceAtLeast(0L)
        val durationMs = spec.durationMs.coerceAtLeast(300L)

        // Optional keyframe movement path preview inside Cartoon Studio
        if (showKeyframePath && spec.motionKeyframes.size >= 2) {
            drawKeyframePathGuide(canvas, width, height, spec.motionKeyframes)
        }

        val spatial = spec.evaluateSpatialAt(localMs)
        val anim = evaluateAnimationKinematics(spec.animationType, localMs, durationMs)
        val cx = width * (spatial.posX + anim.offsetXFraction).coerceIn(-0.15f, 1.15f)
        val cy = height * (spatial.posY + anim.offsetYFraction).coerceIn(-0.15f, 1.15f)
        val baseUnit = min(width, height) * 0.34f * spatial.scale.coerceIn(0.35f, 2.5f) * anim.scaleMultiplier

        canvas.save()
        canvas.translate(cx, cy)
        val totalRot = spatial.rotationDeg + anim.extraRotationDeg
        if (abs(totalRot) > 0.05f) canvas.rotate(totalRot)
        if (spec.flipHorizontal && spec.layerType != CartoonLayerType.SPEECH_BUBBLE) {
            canvas.scale(-1f, 1f)
        }

        when (spec.layerType) {
            CartoonLayerType.CHARACTER -> {
                val activeExpr = spec.expressionAt(localMs)
                val isTalking = activeExpr == CartoonExpression.TALKING || anim.forceTalk
                val mouthOpen = AudioLipSyncEvaluator.evaluateMouthOpenness(
                    globalTimeMs = globalTimeMs,
                    audioItems = audioItems,
                    lipSyncEnabled = spec.audioLipSyncEnabled,
                    isTalkingState = isTalking,
                )
                drawCartoonCharacter(
                    canvas = canvas,
                    unit = baseUnit,
                    spec = spec,
                    expression = activeExpr,
                    mouthOpenness = mouthOpen,
                    anim = anim,
                    globalTimeMs = globalTimeMs,
                )
            }
            CartoonLayerType.PROP -> {
                drawStandaloneProp(
                    canvas = canvas,
                    unit = baseUnit * 0.72f,
                    propType = spec.propType,
                    accentColor = spec.propAccentArgb.toInt(),
                    timeMs = globalTimeMs,
                )
            }
            CartoonLayerType.SPEECH_BUBBLE -> {
                drawCartoonBubble(
                    canvas = canvas,
                    unit = baseUnit,
                    spec = spec,
                    alpha = anim.alpha,
                )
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

    private fun evaluateAnimationKinematics(
        type: CartoonAnimationType,
        localMs: Long,
        durationMs: Long,
    ): AnimationKinematics {
        val tSec = localMs / 1000.0
        val progress = (localMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        return when (type) {
            CartoonAnimationType.IDLE_BREATHING -> {
                val breathe = 1f + 0.028f * sin(tSec * 2.8).toFloat()
                AnimationKinematics(breatheScaleY = breathe)
            }
            CartoonAnimationType.WALK_SLIDE -> {
                val walkPhase = (tSec * 6.5).toFloat()
                val bob = -abs(sin(walkPhase.toDouble())).toFloat() * 0.025f
                val slide = sin(progress * PI).toFloat() * 0.08f - 0.04f
                AnimationKinematics(
                    offsetXFraction = slide,
                    offsetYFraction = bob,
                    walkCycle = sin(walkPhase.toDouble()).toFloat(),
                    extraRotationDeg = sin(walkPhase.toDouble()).toFloat() * 2.5f,
                )
            }
            CartoonAnimationType.BOUNCE -> {
                val b = abs(sin(tSec * 5.2)).toFloat()
                AnimationKinematics(
                    offsetYFraction = -b * 0.075f,
                    scaleMultiplier = 1f + (1f - b) * 0.06f,
                )
            }
            CartoonAnimationType.JUMP_FLOAT -> {
                val floatY = -sin(tSec * 3.0).toFloat() * 0.065f - 0.03f
                val tilt = cos(tSec * 3.0).toFloat() * 4.5f
                AnimationKinematics(
                    offsetYFraction = floatY,
                    extraRotationDeg = tilt,
                )
            }
            CartoonAnimationType.WAVE_HAND -> {
                AnimationKinematics(
                    breatheScaleY = 1f + 0.02f * sin(tSec * 3.2).toFloat(),
                    waveCycle = sin(tSec * 8.5).toFloat(),
                )
            }
            CartoonAnimationType.TALK_MOUTH_FLAP -> {
                val nod = sin(tSec * 6.0).toFloat() * 2.2f
                AnimationKinematics(
                    extraRotationDeg = nod,
                    breatheScaleY = 1f + 0.022f * sin(tSec * 4.5).toFloat(),
                    forceTalk = true,
                )
            }
            CartoonAnimationType.SHAKE_REACTION -> {
                val shakeX = sin(tSec * 28.0).toFloat() * 0.024f
                val shakeRot = cos(tSec * 24.0).toFloat() * 6f
                AnimationKinematics(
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
                AnimationKinematics(
                    offsetXFraction = exitP * 0.35f,
                    scaleMultiplier = popScale.coerceIn(0.3f, 1.15f),
                    alpha = (enterP * (1f - exitP)).coerceIn(0f, 1f),
                )
            }
        }
    }

    private fun drawCartoonCharacter(
        canvas: Canvas,
        unit: Float,
        spec: CartoonLayerSpec,
        expression: CartoonExpression,
        mouthOpenness: Float,
        anim: AnimationKinematics,
        globalTimeMs: Long,
    ) {
        val isStick = spec.characterStyle == CartoonCharacterStyle.DOODLE_STICK
        val isChibi = spec.characterStyle == CartoonCharacterStyle.CHIBI_TOON
        val isVillage = spec.characterStyle == CartoonCharacterStyle.VILLAGE_HERO
        val isHoodie = spec.characterStyle == CartoonCharacterStyle.MODERN_CREATOR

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

        // Ground shadow oval
        fill.color = Color.argb((alphaInt * 0.25f).roundToInt(), 0, 0, 0)
        canvas.drawOval(RectF(-unit * 0.34f, unit * 0.64f, unit * 0.34f, unit * 0.76f), fill)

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

        // 1. Legs & Shoes
        if (isStick) {
            canvas.drawLine(-unit * 0.02f, hipY, -unit * 0.16f - stride, footY, ink)
            canvas.drawLine(unit * 0.02f, hipY, unit * 0.16f + stride, footY, ink)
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

        // 2. Torso / Outfit (with breathing scale)
        canvas.save()
        canvas.scale(1f, anim.breatheScaleY, 0f, torsoBottom)
        if (isStick) {
            canvas.drawLine(0f, torsoTop, 0f, torsoBottom, ink)
            // Doodle scarf/tie accent
            fill.color = colorWithAlpha(spec.shirtColorArgb)
            canvas.drawOval(RectF(-unit * 0.09f, torsoTop, unit * 0.09f, torsoTop + unit * 0.12f), fill)
        } else {
            val torsoHalfW = unit * if (isChibi) 0.22f else 0.24f
            val torsoRect = RectF(-torsoHalfW, torsoTop, torsoHalfW, torsoBottom + if (isVillage) unit * 0.12f else 0f)
            fill.color = colorWithAlpha(spec.shirtColorArgb)
            canvas.drawRoundRect(torsoRect, unit * 0.11f, unit * 0.11f, fill)
            canvas.drawRoundRect(torsoRect, unit * 0.11f, unit * 0.11f, ink)

            if (isVillage) {
                // Traditional golden kurta placket + shoulder shawl accent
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
            } else if (isHoodie) {
                // Hoodie drawstrings + front pocket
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
        }

        // 3. Arms + Hand-Held Attached Props (Megaphone, Mic, Stick)
        val shoulderY = torsoTop + unit * 0.07f
        val leftShoulderX = if (isStick) 0f else -unit * 0.22f
        val rightShoulderX = if (isStick) 0f else unit * 0.22f
        val leftHandX = -unit * 0.34f
        val leftHandY = shoulderY + unit * 0.26f - stride * 0.4f

        val isWaving = spec.animationType == CartoonAnimationType.WAVE_HAND
        val holdingHandProp = CartoonPropType.MEGAPHONE in spec.attachedProps ||
            CartoonPropType.MIC in spec.attachedProps

        val rightHandX = when {
            isWaving -> unit * (0.40f + anim.waveCycle * 0.08f)
            holdingHandProp -> unit * 0.34f
            else -> unit * 0.34f
        }
        val rightHandY = when {
            isWaving -> shoulderY - unit * (0.28f - anim.waveCycle * 0.07f)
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

        // 4. Head, Ears, Hair
        fill.color = colorWithAlpha(spec.skinColorArgb)
        if (!isStick) {
            canvas.drawCircle(-headRadius * 0.96f, headCy + headRadius * 0.06f, headRadius * 0.22f, fill)
            canvas.drawCircle(-headRadius * 0.96f, headCy + headRadius * 0.06f, headRadius * 0.22f, ink)
            canvas.drawCircle(headRadius * 0.96f, headCy + headRadius * 0.06f, headRadius * 0.22f, fill)
            canvas.drawCircle(headRadius * 0.96f, headCy + headRadius * 0.06f, headRadius * 0.22f, ink)
        }
        canvas.drawCircle(0f, headCy, headRadius, fill)
        canvas.drawCircle(0f, headCy, headRadius, ink)

        // Hair style (unless stickman)
        if (!isStick) {
            fill.color = colorWithAlpha(spec.hairColorArgb)
            val hairPath = Path().apply {
                moveTo(-headRadius * 1.02f, headCy - headRadius * 0.12f)
                quadTo(-headRadius * 0.96f, headCy - headRadius * 1.18f, 0f, headCy - headRadius * 1.12f)
                quadTo(headRadius * 0.96f, headCy - headRadius * 1.18f, headRadius * 1.02f, headCy - headRadius * 0.12f)
                quadTo(headRadius * 0.55f, headCy - headRadius * 0.62f, 0f, headCy - headRadius * 0.48f)
                quadTo(-headRadius * 0.55f, headCy - headRadius * 0.64f, -headRadius * 1.02f, headCy - headRadius * 0.12f)
                close()
            }
            canvas.drawPath(hairPath, fill)
            canvas.drawPath(hairPath, ink)
        }

        // 5. Facial Expressions (Eyes, Brows, Blush, Dynamic Lip-Sync Mouth)
        drawCharacterFace(
            canvas = canvas,
            headCy = headCy,
            r = headRadius,
            expression = expression,
            mouthOpenness = mouthOpenness,
            isChibi = isChibi,
            ink = ink,
            alphaInt = alphaInt,
            globalTimeMs = globalTimeMs,
        )

        // 6. Head & Hand Accessories (Glasses, Hat, Megaphone, Mic)
        if (CartoonPropType.GLASSES in spec.attachedProps) {
            drawAttachedGlasses(canvas, headCy, headRadius, colorWithAlpha(CartoonPropType.GLASSES.defaultAccentArgb), ink)
        }
        if (CartoonPropType.HAT in spec.attachedProps) {
            drawAttachedHat(canvas, headCy, headRadius, colorWithAlpha(CartoonPropType.HAT.defaultAccentArgb), ink)
        }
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
    }

    private fun drawCharacterFace(
        canvas: Canvas,
        headCy: Float,
        r: Float,
        expression: CartoonExpression,
        mouthOpenness: Float,
        isChibi: Boolean,
        ink: Paint,
        alphaInt: Int,
        globalTimeMs: Long,
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val eyeOffsetX = r * 0.36f
        val eyeY = headCy - r * 0.05f
        val eyeR = r * if (isChibi) 0.20f else 0.14f

        // Periodic natural blink every ~3.4 seconds
        val blinkCycle = globalTimeMs % 3400L
        val isBlinking = blinkCycle in 3260L..3380L && expression != CartoonExpression.SURPRISED

        // Rosy cheeks for Happy / Laughing / Chibi
        if (expression == CartoonExpression.HAPPY || expression == CartoonExpression.LAUGHING || isChibi) {
            fill.color = Color.argb((alphaInt * 0.35f).roundToInt(), 255, 110, 128)
            canvas.drawOval(RectF(-r * 0.68f, eyeY + eyeR * 0.9f, -r * 0.34f, eyeY + eyeR * 1.9f), fill)
            canvas.drawOval(RectF(r * 0.34f, eyeY + eyeR * 0.9f, r * 0.68f, eyeY + eyeR * 1.9f), fill)
        }

        // Eyes
        if (expression == CartoonExpression.LAUGHING || isBlinking) {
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

        // Eyebrows
        val browPaint = Paint(ink).apply { strokeWidth = max(2.4f, r * 0.085f) }
        val browY = eyeY - eyeR * 1.55f
        when (expression) {
            CartoonExpression.ANGRY -> {
                canvas.drawLine(-eyeOffsetX - eyeR, browY - r * 0.05f, -eyeOffsetX + eyeR, browY + r * 0.10f, browPaint)
                canvas.drawLine(eyeOffsetX - eyeR, browY + r * 0.10f, eyeOffsetX + eyeR, browY - r * 0.05f, browPaint)
            }
            CartoonExpression.SAD -> {
                canvas.drawLine(-eyeOffsetX - eyeR, browY + r * 0.08f, -eyeOffsetX + eyeR, browY - r * 0.06f, browPaint)
                canvas.drawLine(eyeOffsetX - eyeR, browY - r * 0.06f, eyeOffsetX + eyeR, browY + r * 0.08f, browPaint)
                // Tear drop
                fill.color = Color.argb(alphaInt, 56, 189, 248)
                canvas.drawCircle(eyeOffsetX + eyeR * 0.6f, eyeY + eyeR * 1.4f, r * 0.07f, fill)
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

        // Mouth (Lip-Sync / Talking / Expressive)
        val mouthY = headCy + r * 0.42f
        val mouthW = r * 0.38f
        if (mouthOpenness > 0.06f) {
            val openH = r * (0.08f + mouthOpenness * 0.30f)
            val mouthRect = RectF(-mouthW * 0.85f, mouthY - openH * 0.45f, mouthW * 0.85f, mouthY + openH)
            fill.color = Color.argb(alphaInt, 128, 22, 42)
            canvas.drawOval(mouthRect, fill)
            // Tongue hint
            fill.color = Color.argb(alphaInt, 244, 114, 134)
            canvas.drawOval(
                RectF(mouthRect.left + mouthW * 0.25f, mouthY + openH * 0.2f, mouthRect.right - mouthW * 0.25f, mouthRect.bottom - openH * 0.08f),
                fill,
            )
            // Top teeth bar when wide open
            if (mouthOpenness > 0.35f) {
                fill.color = Color.argb(alphaInt, 255, 255, 255)
                canvas.drawRect(mouthRect.left + mouthW * 0.2f, mouthRect.top + 1f, mouthRect.right - mouthW * 0.2f, mouthRect.top + openH * 0.28f, fill)
            }
            canvas.drawOval(mouthRect, ink)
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
    ) {
        val text = spec.bubbleText.trim().ifBlank { "Hello!" }
        val alphaInt = (alpha * 255f).roundToInt().coerceIn(0, 255)
        val bgRaw = spec.bubbleBgArgb.toInt()
        val txtRaw = spec.bubbleTextArgb.toInt()

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alphaInt, Color.red(txtRaw), Color.green(txtRaw), Color.blue(txtRaw))
            textSize = (unit * if (spec.bubbleStyle == CartoonBubbleStyle.COMIC_TITLE) 0.21f else 0.155f).coerceIn(12f, 140f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val maxW = (unit * 1.65f).roundToInt().coerceAtLeast(110)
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
            color = Color.argb(alphaInt, Color.red(INK_COLOR), Color.green(INK_COLOR), Color.blue(INK_COLOR))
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
            CartoonBubbleStyle.COMIC_TITLE -> {
                // Bold slanted comic title plaque with gold border
                canvas.save()
                canvas.skew(-0.12f, 0f)
                canvas.drawRoundRect(RectF(rect.left + 6f, rect.top + 8f, rect.right + 6f, rect.bottom + 8f), 12f, 12f, shadow)
                canvas.drawRoundRect(rect, 12f, 12f, fill)
                ink.color = Color.argb(alphaInt, 245, 197, 66)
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

    private fun drawSelectionFrame(
        canvas: Canvas,
        unit: Float,
        layerType: CartoonLayerType,
        isLocked: Boolean,
    ) {
        val halfW = when (layerType) {
            CartoonLayerType.CHARACTER -> unit * 0.56f
            CartoonLayerType.PROP -> unit * 0.46f
            CartoonLayerType.SPEECH_BUBBLE -> unit * 0.92f
        }
        val halfH = when (layerType) {
            CartoonLayerType.CHARACTER -> unit * 0.80f
            CartoonLayerType.PROP -> unit * 0.48f
            CartoonLayerType.SPEECH_BUBBLE -> unit * 0.44f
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
