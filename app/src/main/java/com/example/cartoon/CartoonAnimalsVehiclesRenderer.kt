package com.example.cartoon

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Rich 2D Vector/Canvas Illustrator for the Ready-Made Cartoon Story Studio:
 * - Illustrated Backgrounds: Forest / Jungle, Market / Bazaar, Night Rooftop
 * - Articulated Animated Animals: Horse, Dog, Cat, Cow (walk, run/gallop, sit, blink, bark/talk)
 * - Animated Vehicles: Car, Bike, Auto/Bus, Truck (spinning spoked wheels, bounce, headlights, exhaust)
 * - Role-Specific Person Flourishes: Police cap & badge, Doctor stethoscope & coat, Woman dress, Villager turban
 */
object CartoonAnimalsVehiclesRenderer {

    private const val INK_COLOR = 0xFF141824.toInt()

    private fun withAlpha(argb: Long, alphaInt: Int): Int {
        val c = argb.toInt()
        return Color.argb(alphaInt, Color.red(c), Color.green(c), Color.blue(c))
    }

    private fun strokePaint(unit: Float, alphaInt: Int, widthFactor: Float = 0.028f): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(alphaInt, Color.red(INK_COLOR), Color.green(INK_COLOR), Color.blue(INK_COLOR))
            strokeWidth = max(2.2f, unit * widthFactor)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

    // -------------------------------------------------------------------------
    // 1. NEW READY-MADE ILLUSTRATED BACKGROUNDS
    // -------------------------------------------------------------------------

    fun drawForestJungleScene(canvas: Canvas, w: Float, h: Float, timeMs: Long) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = strokePaint(min(w, h), 255, 0.0042f)
        val tSec = timeMs / 1000f

        // Warm sunlit sky canopy
        fill.shader = LinearGradient(
            0f, 0f, 0f, h * 0.65f,
            intArrayOf(0xFF0EA5E9.toInt(), 0xFF7DD3FC.toInt(), 0xFFD9F99D.toInt()),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, fill)
        fill.shader = null

        // Sunbeams filtering through jungle canopy
        fill.color = 0x30FEF08A
        for (i in 0..3) {
            val bx = w * (0.12f + i * 0.24f)
            val beam = Path().apply {
                moveTo(bx, 0f)
                lineTo(bx + w * 0.09f, 0f)
                lineTo(bx + w * 0.22f, h * 0.72f)
                lineTo(bx + w * 0.04f, h * 0.72f)
                close()
            }
            canvas.drawPath(beam, fill)
        }

        // Distant misty mountain/forest ridge
        fill.color = 0xFF15803D.toInt()
        val backHill = Path().apply {
            moveTo(0f, h * 0.58f)
            quadTo(w * 0.24f, h * 0.36f, w * 0.50f, h * 0.52f)
            quadTo(w * 0.78f, h * 0.34f, w, h * 0.55f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(backHill, fill)

        // Midground dense trees silhouettes
        val treePositions = floatArrayOf(0.08f, 0.24f, 0.42f, 0.68f, 0.86f, 0.96f)
        for ((idx, txFrac) in treePositions.withIndex()) {
            val tx = w * txFrac
            val trunkTop = h * (0.34f + (idx % 3) * 0.05f)
            val trunkBottom = h * 0.72f
            val trunkW = w * 0.036f
            fill.color = 0xFF5D3A1A.toInt()
            canvas.drawRoundRect(
                RectF(tx - trunkW / 2f, trunkTop, tx + trunkW / 2f, trunkBottom),
                trunkW * 0.3f, trunkW * 0.3f, fill,
            )
            canvas.drawRoundRect(
                RectF(tx - trunkW / 2f, trunkTop, tx + trunkW / 2f, trunkBottom),
                trunkW * 0.3f, trunkW * 0.3f, stroke,
            )
            val sway = sin(tSec * 1.4f + idx) * w * 0.008f
            val crownR = min(w, h) * (0.11f + (idx % 2) * 0.03f)
            fill.color = if (idx % 2 == 0) 0xFF16A34A.toInt() else 0xFF22C55E.toInt()
            canvas.drawCircle(tx + sway, trunkTop, crownR, fill)
            canvas.drawCircle(tx - crownR * 0.62f + sway, trunkTop + crownR * 0.25f, crownR * 0.72f, fill)
            canvas.drawCircle(tx + crownR * 0.64f + sway, trunkTop + crownR * 0.25f, crownR * 0.70f, fill)
            canvas.drawCircle(tx + sway, trunkTop, crownR, stroke)
        }

        // Lush forest meadow ground
        fill.shader = LinearGradient(
            0f, h * 0.64f, 0f, h,
            intArrayOf(0xFF4ADE80.toInt(), 0xFF16A34A.toInt(), 0xFF14532D.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, h * 0.64f, w, h, fill)
        fill.shader = null

        // Winding dirt jungle trail
        val trail = Path().apply {
            moveTo(w * 0.32f, h)
            quadTo(w * 0.44f, h * 0.78f, w * 0.54f, h * 0.64f)
            lineTo(w * 0.63f, h * 0.64f)
            quadTo(w * 0.58f, h * 0.80f, w * 0.68f, h)
            close()
        }
        fill.color = 0xFFD4A373.toInt()
        canvas.drawPath(trail, fill)
        canvas.drawPath(trail, stroke)

        // Sparkling jungle stream on left
        val stream = Path().apply {
            moveTo(0f, h * 0.76f)
            quadTo(w * 0.16f, h * 0.71f, w * 0.28f, h * 0.85f)
            quadTo(w * 0.20f, h * 0.94f, 0f, h * 0.96f)
            close()
        }
        fill.color = 0xFF38BDF8.toInt()
        canvas.drawPath(stream, fill)
        canvas.drawPath(stream, stroke)

        // Foreground bushes & flowers
        val bushXs = floatArrayOf(0.06f, 0.18f, 0.82f, 0.94f)
        for ((i, bx) in bushXs.withIndex()) {
            fill.color = if (i % 2 == 0) 0xFF15803D.toInt() else 0xFF166534.toInt()
            canvas.drawCircle(w * bx, h * 0.94f, min(w, h) * 0.085f, fill)
            fill.color = if (i % 2 == 0) 0xFFF43F5E.toInt() else 0xFFFACC15.toInt()
            canvas.drawCircle(w * bx - 8f, h * 0.91f, min(w, h) * 0.014f, fill)
            canvas.drawCircle(w * bx + 12f, h * 0.93f, min(w, h) * 0.012f, fill)
        }

        // Animated butterfly drifting in sunlight
        val bfx = w * (0.48f + 0.14f * sin(tSec * 1.1f))
        val bfy = h * (0.44f + 0.04f * cos(tSec * 2.5f))
        val wingFlap = 0.55f + 0.45f * abs(sin(tSec * 10f))
        val bw = min(w, h) * 0.022f
        fill.color = 0xFFF59E0B.toInt()
        canvas.drawOval(RectF(bfx - bw * wingFlap, bfy - bw * 0.6f, bfx, bfy + bw * 0.6f), fill)
        canvas.drawOval(RectF(bfx, bfy - bw * 0.6f, bfx + bw * wingFlap, bfy + bw * 0.6f), fill)
    }

    fun drawMarketBazaarScene(canvas: Canvas, w: Float, h: Float, timeMs: Long) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = strokePaint(min(w, h), 255, 0.0042f)
        val tSec = timeMs / 1000f

        // Warm golden afternoon sky
        fill.shader = LinearGradient(
            0f, 0f, 0f, h * 0.55f,
            intArrayOf(0xFF0284C7.toInt(), 0xFF7DD3FC.toInt(), 0xFFFEF3C7.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, fill)
        fill.shader = null

        // Background bazaar shopfronts
        val shopColors = intArrayOf(0xFFFDE68A.toInt(), 0xFFFECDD3.toInt(), 0xFFBAE6FD.toInt(), 0xFFD9F99D.toInt())
        val shopW = w / 4f
        for (i in 0..3) {
            val sx = i * shopW
            val topY = h * (0.24f + (i % 2) * 0.04f)
            fill.color = shopColors[i]
            val building = RectF(sx + 2f, topY, sx + shopW - 2f, h * 0.68f)
            canvas.drawRect(building, fill)
            canvas.drawRect(building, stroke)

            // Upper window
            fill.color = 0xFF334155.toInt()
            canvas.drawRoundRect(
                RectF(sx + shopW * 0.25f, topY + h * 0.05f, sx + shopW * 0.75f, topY + h * 0.14f),
                6f, 6f, fill,
            )

            // Striped market awning
            val awningTop = h * 0.44f
            val awningBottom = h * 0.52f
            val stripeCount = 5
            val sw = (shopW - 8f) / stripeCount
            for (s in 0 until stripeCount) {
                fill.color = if (s % 2 == 0) {
                    if (i % 2 == 0) 0xFFEF4444.toInt() else 0xFF0D9488.toInt()
                } else {
                    0xFFFFFBEB.toInt()
                }
                val sr = RectF(sx + 4f + s * sw, awningTop, sx + 4f + (s + 1) * sw, awningBottom)
                canvas.drawRect(sr, fill)
            }
            canvas.drawRect(RectF(sx + 4f, awningTop, sx + shopW - 4f, awningBottom), stroke)

            // Colorful fruit/spice baskets on counter
            fill.color = 0xFF92400E.toInt()
            val counter = RectF(sx + shopW * 0.08f, h * 0.58f, sx + shopW * 0.92f, h * 0.68f)
            canvas.drawRoundRect(counter, 6f, 6f, fill)
            canvas.drawRoundRect(counter, 6f, 6f, stroke)

            val produceColors = intArrayOf(0xFFF97316.toInt(), 0xFF22C55E.toInt(), 0xFFEF4444.toInt(), 0xFFFACC15.toInt())
            fill.color = produceColors[(i + 1) % produceColors.size]
            canvas.drawCircle(sx + shopW * 0.30f, h * 0.57f, min(w, h) * 0.028f, fill)
            fill.color = produceColors[(i + 2) % produceColors.size]
            canvas.drawCircle(sx + shopW * 0.68f, h * 0.57f, min(w, h) * 0.028f, fill)
        }

        // Festive bunting flags across the market lane
        val buntingPath = Path().apply {
            moveTo(0f, h * 0.16f)
            quadTo(w * 0.5f, h * 0.26f, w, h * 0.15f)
        }
        canvas.drawPath(buntingPath, stroke)
        val flagColors = intArrayOf(0xFFEF4444.toInt(), 0xFFFACC15.toInt(), 0xFF10B981.toInt(), 0xFF3B82F6.toInt(), 0xFFEC4899.toInt())
        for (i in 1..9) {
            val u = i / 10f
            val fx = w * u
            val fy = h * (0.16f + 4f * u * (1f - u) * 0.055f)
            val flutter = sin(tSec * 4f + i) * 3f
            val tri = Path().apply {
                moveTo(fx - w * 0.024f, fy)
                lineTo(fx + w * 0.024f, fy)
                lineTo(fx + flutter, fy + h * 0.045f)
                close()
            }
            fill.color = flagColors[i % flagColors.size]
            canvas.drawPath(tri, fill)
            canvas.drawPath(tri, stroke)
        }

        // Paved warm stone market road
        fill.shader = LinearGradient(
            0f, h * 0.67f, 0f, h,
            intArrayOf(0xFFD6BFA3.toInt(), 0xFFBFA280.toInt(), 0xFF9C7E5E.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, h * 0.67f, w, h, fill)
        fill.shader = null
        canvas.drawLine(0f, h * 0.67f, w, h * 0.67f, stroke)
    }

    fun drawNightRooftopScene(canvas: Canvas, w: Float, h: Float, timeMs: Long) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = strokePaint(min(w, h), 255, 0.0042f)
        val tSec = timeMs / 1000f

        // Deep midnight indigo gradient sky
        fill.shader = LinearGradient(
            0f, 0f, 0f, h * 0.72f,
            intArrayOf(0xFF060918.toInt(), 0xFF172554.toInt(), 0xFF312E81.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, fill)
        fill.shader = null

        // Twinkling stars
        for (i in 0..22) {
            val sx = ((i * 73 + 19) % 96) / 100f * w
            val sy = ((i * 37 + 11) % 44) / 100f * h
            val twinkle = (0.45f + 0.55f * sin(tSec * 2.8f + i * 1.3f)).coerceIn(0.2f, 1f)
            fill.color = Color.argb((twinkle * 255).roundToInt(), 248, 250, 252)
            canvas.drawCircle(sx, sy, max(1.6f, min(w, h) * 0.0045f), fill)
        }

        // Glowing full moon
        val moonX = w * 0.80f
        val moonY = h * 0.16f
        val moonR = min(w, h) * 0.072f
        fill.shader = RadialGradient(
            moonX, moonY, moonR * 2.4f,
            intArrayOf(0x66FEF9C3, 0x00FEF9C3),
            floatArrayOf(0.2f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(moonX, moonY, moonR * 2.4f, fill)
        fill.shader = null
        fill.color = 0xFFFEF9C3.toInt()
        canvas.drawCircle(moonX, moonY, moonR, fill)

        // Distant city skyline silhouettes with warm glowing windows
        val heights = floatArrayOf(0.32f, 0.44f, 0.28f, 0.48f, 0.36f, 0.41f, 0.30f)
        val bw = w / heights.size
        for (i in heights.indices) {
            val bx = i * bw
            val top = h * (0.64f - heights[i] * 0.55f)
            fill.color = 0xFF0F172A.toInt()
            canvas.drawRect(bx - 1f, top, bx + bw + 1f, h * 0.65f, fill)
            fill.color = 0xFFFDE047.toInt()
            var wy = top + h * 0.03f
            while (wy < h * 0.60f) {
                if ((i + (wy.toInt() / 17)) % 3 != 0) {
                    canvas.drawRect(bx + bw * 0.22f, wy, bx + bw * 0.42f, wy + h * 0.022f, fill)
                }
                if ((i + (wy.toInt() / 13)) % 2 == 0) {
                    canvas.drawRect(bx + bw * 0.58f, wy, bx + bw * 0.78f, wy + h * 0.022f, fill)
                }
                wy += h * 0.045f
            }
        }

        // Warm fairy string lights hanging across the rooftop
        val wire = Path().apply {
            moveTo(0f, h * 0.30f)
            quadTo(w * 0.5f, h * 0.42f, w, h * 0.29f)
        }
        val wirePaint = Paint(stroke).apply { color = 0xFF475569.toInt() }
        canvas.drawPath(wire, wirePaint)
        for (i in 1..8) {
            val u = i / 9f
            val lx = w * u
            val ly = h * (0.30f + 4f * u * (1f - u) * 0.06f)
            val glowR = min(w, h) * 0.026f
            fill.color = 0x44FDE047
            canvas.drawCircle(lx, ly + 4f, glowR, fill)
            fill.color = if (i % 2 == 0) 0xFFFDE047.toInt() else 0xFFFB923C.toInt()
            canvas.drawCircle(lx, ly + 4f, glowR * 0.38f, fill)
        }

        // Rooftop parapet wall & terrace floor
        fill.color = 0xFF334155.toInt()
        canvas.drawRect(0f, h * 0.60f, w, h * 0.70f, fill)
        canvas.drawRect(0f, h * 0.60f, w, h * 0.70f, stroke)
        fill.color = 0xFF475569.toInt()
        canvas.drawRect(0f, h * 0.59f, w, h * 0.625f, fill)

        fill.shader = LinearGradient(
            0f, h * 0.70f, 0f, h,
            intArrayOf(0xFF1E293B.toInt(), 0xFF0F172A.toInt()),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, h * 0.70f, w, h, fill)
        fill.shader = null
    }

    fun drawDukaanShopScene(canvas: Canvas, w: Float, h: Float, timeMs: Long) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = strokePaint(min(w, h), 255, 0.0042f)
        val tSec = timeMs / 1000f

        // Warm interior/exterior dukaan shop wall
        fill.shader = LinearGradient(
            0f, 0f, 0f, h * 0.72f,
            intArrayOf(0xFFFFFBEB.toInt(), 0xFFFEF3C7.toInt(), 0xFFFDE68A.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, fill)
        fill.shader = null

        // Red-and-cream striped shop awning at top
        val awningH = h * 0.14f
        val stripes = 8
        val sw = w / stripes
        val sway = sin(tSec * 2.0f) * 2.5f
        for (i in 0 until stripes) {
            fill.color = if (i % 2 == 0) 0xFFDC2626.toInt() else 0xFFFFFBEB.toInt()
            val sr = RectF(i * sw, 0f, (i + 1) * sw, awningH + sway)
            canvas.drawRect(sr, fill)
            canvas.drawOval(RectF(i * sw, awningH - 12f + sway, (i + 1) * sw, awningH + 14f + sway), fill)
        }
        canvas.drawLine(0f, awningH + sway, w, awningH + sway, stroke)

        // Signboard "DUKAAN"
        val signRect = RectF(w * 0.24f, h * 0.06f, w * 0.76f, h * 0.15f)
        fill.color = 0xFF1E293B.toInt()
        canvas.drawRoundRect(signRect, 10f, 10f, fill)
        canvas.drawRoundRect(signRect, 10f, 10f, stroke)
        val signText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFACC15.toInt()
            textAlign = Paint.Align.CENTER
            textSize = min(w, h) * 0.052f
            isFakeBoldText = true
        }
        canvas.drawText("★ DUKAAN ★", signRect.centerX(), signRect.centerY() + signText.textSize * 0.35f, signText)

        // Wooden display shelves packed with jars & boxes
        val shelfYs = floatArrayOf(0.28f, 0.43f)
        val jarColors = intArrayOf(0xFFEF4444.toInt(), 0xFF10B981.toInt(), 0xFFF59E0B.toInt(), 0xFF3B82F6.toInt(), 0xFFEC4899.toInt())
        for ((rowIdx, yFrac) in shelfYs.withIndex()) {
            val sy = h * yFrac
            fill.color = 0xFF78350F.toInt()
            val plank = RectF(w * 0.08f, sy, w * 0.92f, sy + h * 0.025f)
            canvas.drawRoundRect(plank, 5f, 5f, fill)
            canvas.drawRoundRect(plank, 5f, 5f, stroke)
            for (j in 0..5) {
                val jx = w * (0.14f + j * 0.13f)
                val jarH = h * (0.085f + ((j + rowIdx) % 2) * 0.02f)
                val jarRect = RectF(jx, sy - jarH, jx + w * 0.075f, sy)
                fill.color = jarColors[(j + rowIdx * 2) % jarColors.size]
                canvas.drawRoundRect(jarRect, 6f, 6f, fill)
                canvas.drawRoundRect(jarRect, 6f, 6f, stroke)
                // Jar lid
                fill.color = 0xFFF8FAFC.toInt()
                canvas.drawRoundRect(RectF(jarRect.left - 2f, jarRect.top - 5f, jarRect.right + 2f, jarRect.top + 4f), 3f, 3f, fill)
            }
        }

        // Foreground tiled floor + wooden shop counter
        fill.color = 0xFFCBD5E1.toInt()
        canvas.drawRect(0f, h * 0.72f, w, h, fill)
        fill.color = 0xFFB45309.toInt()
        val counter = RectF(w * 0.06f, h * 0.57f, w * 0.94f, h * 0.76f)
        canvas.drawRoundRect(counter, 10f, 10f, fill)
        canvas.drawRoundRect(counter, 10f, 10f, stroke)
        fill.color = 0xFF92400E.toInt()
        canvas.drawRoundRect(RectF(counter.left - 8f, counter.top - h * 0.025f, counter.right + 8f, counter.top + h * 0.02f), 8f, 8f, fill)
        canvas.drawRoundRect(RectF(counter.left - 8f, counter.top - h * 0.025f, counter.right + 8f, counter.top + h * 0.02f), 8f, 8f, stroke)

        // Hanging marigold garland glow on counter edge
        val lampGlow = 0.75f + 0.25f * sin(tSec * 3.0f)
        fill.color = Color.argb((lampGlow * 120).roundToInt(), 251, 191, 36)
        canvas.drawCircle(w * 0.16f, h * 0.20f, min(w, h) * 0.035f, fill)
        canvas.drawCircle(w * 0.84f, h * 0.20f, min(w, h) * 0.035f, fill)
    }

    // -------------------------------------------------------------------------
    // 2. ARTICULATED ANIMATED ANIMALS & VEHICLES DISPATCHER
    // -------------------------------------------------------------------------

    fun drawAnimalOrVehicle(
        canvas: Canvas,
        unit: Float,
        spec: CartoonLayerSpec,
        expression: CartoonExpression,
        lipSync: LipSyncFrameState,
        walkCycle: Float,
        breatheScaleY: Float,
        alpha: Float,
        globalTimeMs: Long,
    ) {
        val alphaInt = (alpha * 255f).roundToInt().coerceIn(0, 255)
        val ink = strokePaint(unit, alphaInt, 0.030f)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val primary = withAlpha(spec.shirtColorArgb, alphaInt)
        val secondary = withAlpha(spec.pantsColorArgb, alphaInt)
        val accent = withAlpha(spec.hairColorArgb, alphaInt)
        val isSitting = spec.animationType == CartoonAnimationType.SIT
        val isSleeping = spec.animationType == CartoonAnimationType.SLEEP
        val isRunning = spec.animationType == CartoonAnimationType.RUN
        val isMoving = spec.animationType == CartoonAnimationType.WALK_SLIDE ||
            spec.animationType == CartoonAnimationType.RUN ||
            spec.animationType == CartoonAnimationType.PACE_ROAM ||
            spec.animationType == CartoonAnimationType.SLIDE

        // Soft ground shadow (wider when sleeping)
        fill.color = Color.argb((alphaInt * 0.26f).roundToInt(), 0, 0, 0)
        if (isSleeping && !spec.actorKind.isVehicle) {
            canvas.drawOval(RectF(-unit * 0.62f, unit * 0.36f, unit * 0.62f, unit * 0.54f), fill)
        } else {
            canvas.drawOval(RectF(-unit * 0.56f, unit * 0.44f, unit * 0.56f, unit * 0.58f), fill)
        }

        canvas.save()
        if (isSleeping && !spec.actorKind.isVehicle) {
            // Animals lie/curl flat near the ground while sleeping
            canvas.translate(0f, unit * 0.20f)
            canvas.scale(1.06f, 0.84f)
        } else if (isSitting && (spec.actorKind == CartoonActorKind.HORSE || spec.actorKind == CartoonActorKind.COW || spec.actorKind == CartoonActorKind.BULL)) {
            // Large quadrupeds lower haunches noticeably when seated
            canvas.translate(0f, unit * 0.14f)
        }

        when (spec.actorKind) {
            CartoonActorKind.HORSE -> drawHorse(canvas, unit, primary, secondary, accent, ink, fill, walkCycle, breatheScaleY, isSitting, lipSync, expression, globalTimeMs, alphaInt, isSleeping)
            CartoonActorKind.DOG -> drawDog(canvas, unit, primary, secondary, accent, ink, fill, walkCycle, breatheScaleY, isSitting, lipSync, expression, globalTimeMs, alphaInt, isSleeping)
            CartoonActorKind.CAT -> drawCat(canvas, unit, primary, secondary, accent, ink, fill, walkCycle, breatheScaleY, isSitting, lipSync, expression, globalTimeMs, alphaInt, isSleeping)
            CartoonActorKind.COW -> drawCow(canvas, unit, primary, secondary, accent, ink, fill, walkCycle, breatheScaleY, isSitting, lipSync, expression, globalTimeMs, alphaInt, isSleeping)
            CartoonActorKind.BULL -> drawBull(canvas, unit, primary, secondary, accent, ink, fill, walkCycle, breatheScaleY, isSitting, lipSync, expression, globalTimeMs, alphaInt, isSleeping)
            CartoonActorKind.CAR -> drawCar(canvas, unit, primary, secondary, accent, ink, fill, isMoving, isRunning, globalTimeMs, alphaInt)
            CartoonActorKind.BIKE -> drawBike(canvas, unit, primary, secondary, accent, ink, fill, isMoving, isRunning, globalTimeMs, alphaInt)
            CartoonActorKind.AUTO -> drawAuto(canvas, unit, primary, secondary, accent, ink, fill, isMoving, isRunning, globalTimeMs, alphaInt)
            CartoonActorKind.BUS -> drawBus(canvas, unit, primary, secondary, accent, ink, fill, isMoving, isRunning, globalTimeMs, alphaInt)
            CartoonActorKind.TRUCK -> drawTruck(canvas, unit, primary, secondary, accent, ink, fill, isMoving, isRunning, globalTimeMs, alphaInt)
            CartoonActorKind.BULLOCK_CART -> drawBullockCart(canvas, unit, primary, secondary, accent, ink, fill, walkCycle, isMoving, isRunning, globalTimeMs, alphaInt)
            CartoonActorKind.PERSON -> Unit
        }
        canvas.restore()

        if (isSleeping && !spec.actorKind.isVehicle) {
            drawSleepingZzz(canvas, unit, globalTimeMs, alphaInt)
        }
    }

    private fun drawSleepingZzz(canvas: Canvas, unit: Float, globalTimeMs: Long, alphaInt: Int) {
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
                unit * (0.34f + p * 0.24f),
                -unit * (0.30f + p * 0.34f),
                zPaint,
            )
        }
    }

    private fun isBlinking(globalTimeMs: Long): Boolean = (globalTimeMs % 3400L) in 0L..120L

    private fun drawAnimalEye(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        r: Float,
        ink: Paint,
        fill: Paint,
        expression: CartoonExpression,
        globalTimeMs: Long,
        alphaInt: Int,
        isSleeping: Boolean = false,
    ) {
        if (isSleeping || isBlinking(globalTimeMs)) {
            canvas.drawArc(RectF(cx - r, cy - r * 0.4f, cx + r, cy + r * 0.6f), 15f, 150f, false, ink)
            return
        }
        fill.color = Color.argb(alphaInt, 255, 255, 255)
        canvas.drawCircle(cx, cy, r, fill)
        canvas.drawCircle(cx, cy, r, ink)
        fill.color = Color.argb(alphaInt, 20, 24, 36)
        canvas.drawCircle(cx + r * 0.18f, cy, r * 0.56f, fill)
        fill.color = Color.argb(alphaInt, 255, 255, 255)
        canvas.drawCircle(cx + r * 0.34f, cy - r * 0.22f, r * 0.22f, fill)
        if (expression == CartoonExpression.ANGRY) {
            canvas.drawLine(cx - r * 1.1f, cy - r * 1.1f, cx + r * 0.9f, cy - r * 0.45f, ink)
        }
    }

    private fun drawFoldedQuadrupedLegs(
        canvas: Canvas,
        u: Float,
        coat: Int,
        hoof: Int,
        ink: Paint,
        fill: Paint,
    ) {
        fill.color = coat
        // Tucked rear haunch & folded horizontal shin + hoof
        val rearFold = RectF(-u * 0.42f, u * 0.12f, -u * 0.08f, u * 0.28f)
        canvas.drawRoundRect(rearFold, u * 0.06f, u * 0.06f, fill)
        canvas.drawRoundRect(rearFold, u * 0.06f, u * 0.06f, ink)
        // Tucked front knees & horizontal forelegs
        val frontFold = RectF(u * 0.10f, u * 0.14f, u * 0.42f, u * 0.28f)
        canvas.drawRoundRect(frontFold, u * 0.06f, u * 0.06f, fill)
        canvas.drawRoundRect(frontFold, u * 0.06f, u * 0.06f, ink)
        fill.color = hoof
        canvas.drawRect(-u * 0.14f, u * 0.14f, -u * 0.06f, u * 0.28f, fill)
        canvas.drawRect(u * 0.35f, u * 0.15f, u * 0.43f, u * 0.28f, fill)
    }

    private fun drawHorse(
        canvas: Canvas,
        u: Float,
        coat: Int,
        mane: Int,
        hoof: Int,
        ink: Paint,
        fill: Paint,
        walkCycle: Float,
        breatheScaleY: Float,
        isSitting: Boolean,
        lipSync: LipSyncFrameState,
        expression: CartoonExpression,
        globalTimeMs: Long,
        alphaInt: Int,
        isSleeping: Boolean = false,
    ) {
        val swing = walkCycle * u * 0.16f
        val tailWag = if (isSleeping) 0f else sin(globalTimeMs / 180.0).toFloat() * u * 0.08f

        // Flowing horse tail
        val tail = Path().apply {
            moveTo(-u * 0.44f, -u * 0.04f)
            quadTo(-u * 0.66f, u * 0.06f + tailWag, -u * 0.60f + tailWag * 0.5f, u * 0.32f)
            quadTo(-u * 0.48f, u * 0.22f, -u * 0.40f, u * 0.06f)
            close()
        }
        fill.color = mane
        canvas.drawPath(tail, fill)
        canvas.drawPath(tail, ink)

        // Back & Front 4 legs (folded when sleeping; seated rear tuck + upright forelegs when sitting)
        if (isSleeping) {
            drawFoldedQuadrupedLegs(canvas, u, coat, hoof, ink, fill)
        } else if (isSitting) {
            fill.color = coat
            val rearHaunch = RectF(-u * 0.42f, u * 0.10f, -u * 0.08f, u * 0.30f)
            canvas.drawRoundRect(rearHaunch, u * 0.07f, u * 0.07f, fill)
            canvas.drawRoundRect(rearHaunch, u * 0.07f, u * 0.07f, ink)
            val frontLegL = RectF(u * 0.18f, u * 0.08f, u * 0.29f, u * 0.34f)
            val frontLegR = RectF(u * 0.31f, u * 0.08f, u * 0.42f, u * 0.34f)
            canvas.drawRoundRect(frontLegL, u * 0.04f, u * 0.04f, fill); canvas.drawRoundRect(frontLegL, u * 0.04f, u * 0.04f, ink)
            canvas.drawRoundRect(frontLegR, u * 0.04f, u * 0.04f, fill); canvas.drawRoundRect(frontLegR, u * 0.04f, u * 0.04f, ink)
            fill.color = hoof
            canvas.drawRect(frontLegL.left, frontLegL.bottom - u * 0.055f, frontLegL.right, frontLegL.bottom, fill)
            canvas.drawRect(frontLegR.left, frontLegR.bottom - u * 0.055f, frontLegR.right, frontLegR.bottom, fill)
        } else {
            val legXs = floatArrayOf(-u * 0.34f, -u * 0.20f, u * 0.18f, u * 0.32f)
            val legPhases = floatArrayOf(swing, -swing, -swing, swing)
            for (i in 0..3) {
                val lx = legXs[i] + legPhases[i] * 0.65f
                val legRect = RectF(lx - u * 0.055f, u * 0.12f, lx + u * 0.055f, u * 0.50f)
                fill.color = if (i % 2 == 0) coat else mane
                canvas.drawRoundRect(legRect, u * 0.04f, u * 0.04f, fill)
                canvas.drawRoundRect(legRect, u * 0.04f, u * 0.04f, ink)
                fill.color = hoof
                canvas.drawRect(lx - u * 0.058f, legRect.bottom - u * 0.065f, lx + u * 0.058f, legRect.bottom, fill)
            }
        }

        // Body & Saddle
        canvas.save()
        if (isSitting && !isSleeping) canvas.rotate(-12f, 0f, u * 0.14f)
        canvas.scale(1f, breatheScaleY, 0f, u * 0.14f)
        fill.color = coat
        val body = RectF(-u * 0.44f, -u * 0.16f, u * 0.40f, u * 0.22f)
        canvas.drawRoundRect(body, u * 0.18f, u * 0.18f, fill)
        canvas.drawRoundRect(body, u * 0.18f, u * 0.18f, ink)

        // Decorative Saddle blanket
        fill.color = Color.argb(alphaInt, 220, 38, 38)
        canvas.drawRoundRect(RectF(-u * 0.16f, -u * 0.17f, u * 0.14f, u * 0.02f), u * 0.05f, u * 0.05f, fill)
        canvas.drawRoundRect(RectF(-u * 0.16f, -u * 0.17f, u * 0.14f, u * 0.02f), u * 0.05f, u * 0.05f, ink)

        // Neck & Mane (head lowers peacefully when sleeping)
        if (isSleeping) {
            canvas.translate(0f, u * 0.22f)
            canvas.rotate(14f, u * 0.30f, -u * 0.10f)
        }
        val neck = Path().apply {
            moveTo(u * 0.20f, -u * 0.06f)
            lineTo(u * 0.36f, -u * 0.44f)
            lineTo(u * 0.52f, -u * 0.38f)
            lineTo(u * 0.38f, u * 0.10f)
            close()
        }
        fill.color = coat
        canvas.drawPath(neck, fill)
        canvas.drawPath(neck, ink)

        val manePath = Path().apply {
            moveTo(u * 0.36f, -u * 0.46f)
            lineTo(u * 0.24f, -u * 0.34f)
            lineTo(u * 0.29f, -u * 0.28f)
            lineTo(u * 0.18f, -u * 0.18f)
            lineTo(u * 0.25f, -u * 0.08f)
            lineTo(u * 0.34f, -u * 0.32f)
            close()
        }
        fill.color = mane
        canvas.drawPath(manePath, fill)
        canvas.drawPath(manePath, ink)

        // Horse head & snout
        val head = RectF(u * 0.30f, -u * 0.56f, u * 0.72f, -u * 0.30f)
        fill.color = coat
        canvas.drawRoundRect(head, u * 0.12f, u * 0.12f, fill)
        canvas.drawRoundRect(head, u * 0.12f, u * 0.12f, ink)

        // Ears
        val ear = Path().apply {
            moveTo(u * 0.36f, -u * 0.54f)
            lineTo(u * 0.40f, -u * 0.69f)
            lineTo(u * 0.48f, -u * 0.54f)
            close()
        }
        canvas.drawPath(ear, fill)
        canvas.drawPath(ear, ink)

        // Eye & talking/neighing mouth
        drawAnimalEye(canvas, u * 0.47f, -u * 0.45f, u * 0.052f, ink, fill, expression, globalTimeMs, alphaInt, isSleeping)
        fill.color = Color.argb(alphaInt, 20, 24, 36)
        canvas.drawCircle(u * 0.65f, -u * 0.42f, u * 0.018f, fill)
        if (!isSleeping && lipSync.openness > 0.08f) {
            fill.color = Color.argb(alphaInt, 185, 28, 28)
            val mH = u * (0.025f + lipSync.openness * 0.055f)
            canvas.drawOval(RectF(u * 0.54f, -u * 0.36f, u * 0.69f, -u * 0.36f + mH), fill)
            canvas.drawOval(RectF(u * 0.54f, -u * 0.36f, u * 0.69f, -u * 0.36f + mH), ink)
        } else {
            canvas.drawLine(u * 0.55f, -u * 0.34f, u * 0.68f, -u * 0.34f, ink)
        }
        canvas.restore()
    }

    private fun drawDog(
        canvas: Canvas,
        u: Float,
        fur: Int,
        earColor: Int,
        belly: Int,
        ink: Paint,
        fill: Paint,
        walkCycle: Float,
        breatheScaleY: Float,
        isSitting: Boolean,
        lipSync: LipSyncFrameState,
        expression: CartoonExpression,
        globalTimeMs: Long,
        alphaInt: Int,
        isSleeping: Boolean = false,
    ) {
        val swing = walkCycle * u * 0.13f
        val tailWag = if (isSleeping) 0f else sin(globalTimeMs / 110.0).toFloat() * u * 0.11f

        // Happy wagging tail (or curled down when sleeping)
        val tailPaint = Paint(ink).apply {
            color = fur
            strokeWidth = max(4f, u * 0.08f)
        }
        if (isSleeping) {
            canvas.drawArc(RectF(-u * 0.54f, u * 0.04f, -u * 0.24f, u * 0.26f), 90f, 160f, false, tailPaint)
        } else {
            canvas.drawLine(-u * 0.32f, 0f, -u * 0.52f + tailWag * 0.3f, -u * 0.22f + tailWag, tailPaint)
            canvas.drawLine(-u * 0.32f, 0f, -u * 0.52f + tailWag * 0.3f, -u * 0.22f + tailWag, ink)
        }

        // Legs (sit pose tucks rear haunches & keeps front paws planted; sleep tucks all paws forward flat)
        if (isSleeping) {
            fill.color = fur
            val tuckedPaw = RectF(u * 0.14f, u * 0.16f, u * 0.44f, u * 0.28f)
            canvas.drawRoundRect(tuckedPaw, u * 0.05f, u * 0.05f, fill)
            canvas.drawRoundRect(tuckedPaw, u * 0.05f, u * 0.05f, ink)
        } else if (isSitting) {
            fill.color = fur
            canvas.drawOval(RectF(-u * 0.34f, u * 0.16f, -u * 0.06f, u * 0.44f), fill)
            canvas.drawOval(RectF(-u * 0.34f, u * 0.16f, -u * 0.06f, u * 0.44f), ink)
            val frontLeg = RectF(u * 0.14f, u * 0.10f, u * 0.26f, u * 0.46f)
            canvas.drawRoundRect(frontLeg, u * 0.05f, u * 0.05f, fill)
            canvas.drawRoundRect(frontLeg, u * 0.05f, u * 0.05f, ink)
        } else {
            val legXs = floatArrayOf(-u * 0.26f, -u * 0.14f, u * 0.14f, u * 0.26f)
            val phases = floatArrayOf(swing, -swing, -swing, swing)
            for (i in 0..3) {
                val lx = legXs[i] + phases[i] * 0.55f
                val r = RectF(lx - u * 0.052f, u * 0.14f, lx + u * 0.052f, u * 0.46f)
                fill.color = if (i % 2 == 0) fur else earColor
                canvas.drawRoundRect(r, u * 0.045f, u * 0.045f, fill)
                canvas.drawRoundRect(r, u * 0.045f, u * 0.045f, ink)
            }
        }

        // Body + Collar
        canvas.save()
        canvas.scale(1f, breatheScaleY, 0f, u * 0.16f)
        fill.color = fur
        val body = when {
            isSleeping -> RectF(-u * 0.40f, -u * 0.04f, u * 0.34f, u * 0.26f)
            isSitting -> RectF(-u * 0.32f, -u * 0.16f, u * 0.26f, u * 0.30f)
            else -> RectF(-u * 0.36f, -u * 0.10f, u * 0.32f, u * 0.24f)
        }
        canvas.drawRoundRect(body, u * 0.16f, u * 0.16f, fill)
        canvas.drawRoundRect(body, u * 0.16f, u * 0.16f, ink)

        // Belly patch
        fill.color = belly
        canvas.drawOval(RectF(-u * 0.16f, u * 0.04f, u * 0.18f, u * 0.22f), fill)

        // Red collar with gold tag
        fill.color = Color.argb(alphaInt, 239, 68, 68)
        canvas.drawRoundRect(RectF(u * 0.16f, -u * 0.14f, u * 0.36f, -u * 0.05f), u * 0.04f, u * 0.04f, fill)
        fill.color = Color.argb(alphaInt, 250, 204, 21)
        canvas.drawCircle(u * 0.32f, -u * 0.02f, u * 0.04f, fill)

        // Dog head resting lower on paws when sleeping
        if (isSleeping) {
            canvas.translate(u * 0.04f, u * 0.20f)
        }
        fill.color = fur
        canvas.drawCircle(u * 0.32f, -u * 0.28f, u * 0.22f, fill)
        canvas.drawCircle(u * 0.32f, -u * 0.28f, u * 0.22f, ink)

        val snout = RectF(u * 0.42f, -u * 0.30f, u * 0.62f, -u * 0.14f)
        fill.color = belly
        canvas.drawRoundRect(snout, u * 0.08f, u * 0.08f, fill)
        canvas.drawRoundRect(snout, u * 0.08f, u * 0.08f, ink)

        // Floppy dog ear
        fill.color = earColor
        val ear = RectF(u * 0.10f, -u * 0.38f, u * 0.24f, -u * 0.12f)
        canvas.drawRoundRect(ear, u * 0.07f, u * 0.07f, fill)
        canvas.drawRoundRect(ear, u * 0.07f, u * 0.07f, ink)

        // Nose, Eye & Barking / Talking mouth
        fill.color = Color.argb(alphaInt, 20, 24, 36)
        canvas.drawOval(RectF(u * 0.56f, -u * 0.30f, u * 0.64f, -u * 0.23f), fill)
        drawAnimalEye(canvas, u * 0.38f, -u * 0.33f, u * 0.055f, ink, fill, expression, globalTimeMs, alphaInt, isSleeping)

        if (!isSleeping && lipSync.openness > 0.08f) {
            fill.color = Color.argb(alphaInt, 220, 38, 38)
            val mH = u * (0.04f + lipSync.openness * 0.075f)
            canvas.drawOval(RectF(u * 0.45f, -u * 0.20f, u * 0.60f, -u * 0.20f + mH), fill)
            canvas.drawOval(RectF(u * 0.45f, -u * 0.20f, u * 0.60f, -u * 0.20f + mH), ink)
            fill.color = Color.argb(alphaInt, 251, 113, 133)
            canvas.drawOval(RectF(u * 0.49f, -u * 0.15f, u * 0.56f, -u * 0.12f + mH * 0.7f), fill)
        } else {
            canvas.drawArc(RectF(u * 0.44f, -u * 0.24f, u * 0.58f, -u * 0.16f), 0f, 180f, false, ink)
        }
        canvas.restore()
    }

    private fun drawCat(
        canvas: Canvas,
        u: Float,
        coat: Int,
        chest: Int,
        stripe: Int,
        ink: Paint,
        fill: Paint,
        walkCycle: Float,
        breatheScaleY: Float,
        isSitting: Boolean,
        lipSync: LipSyncFrameState,
        expression: CartoonExpression,
        globalTimeMs: Long,
        alphaInt: Int,
        isSleeping: Boolean = false,
    ) {
        val swing = walkCycle * u * 0.12f
        val tailSway = if (isSleeping) 0f else sin(globalTimeMs / 260.0).toFloat() * u * 0.10f

        // Curled cat tail (wrapped snugly when sleeping)
        val tailPaint = Paint(ink).apply {
            color = coat
            strokeWidth = max(4f, u * 0.075f)
        }
        if (isSleeping) {
            canvas.drawArc(RectF(-u * 0.42f, -u * 0.02f, u * 0.04f, u * 0.26f), 110f, 200f, false, tailPaint)
        } else {
            val tailPath = Path().apply {
                moveTo(-u * 0.28f, u * 0.08f)
                cubicTo(-u * 0.56f, -u * 0.06f, -u * 0.58f + tailSway, -u * 0.36f, -u * 0.38f + tailSway, -u * 0.38f)
            }
            canvas.drawPath(tailPath, tailPaint)
            canvas.drawPath(tailPath, ink)
        }

        // Legs (standing/walking vs upright sit vs sleeping tucked paws)
        if (!isSitting && !isSleeping) {
            val legXs = floatArrayOf(-u * 0.22f, -u * 0.10f, u * 0.12f, u * 0.24f)
            val phases = floatArrayOf(swing, -swing, -swing, swing)
            for (i in 0..3) {
                val lx = legXs[i] + phases[i] * 0.5f
                val r = RectF(lx - u * 0.044f, u * 0.16f, lx + u * 0.044f, u * 0.45f)
                fill.color = coat
                canvas.drawRoundRect(r, u * 0.04f, u * 0.04f, fill)
                canvas.drawRoundRect(r, u * 0.04f, u * 0.04f, ink)
            }
        }

        // Body
        canvas.save()
        canvas.scale(1f, breatheScaleY, 0f, u * 0.20f)
        fill.color = coat
        val body = when {
            isSleeping -> RectF(-u * 0.34f, -u * 0.04f, u * 0.26f, u * 0.26f)
            isSitting -> RectF(-u * 0.26f, -u * 0.10f, u * 0.22f, u * 0.44f)
            else -> RectF(-u * 0.30f, -u * 0.06f, u * 0.28f, u * 0.24f)
        }
        canvas.drawRoundRect(body, u * 0.15f, u * 0.15f, fill)
        canvas.drawRoundRect(body, u * 0.15f, u * 0.15f, ink)

        // Tabby stripes
        fill.color = stripe
        canvas.drawRoundRect(RectF(-u * 0.12f, -u * 0.03f, -u * 0.04f, u * 0.07f), 4f, 4f, fill)
        canvas.drawRoundRect(RectF(u * 0.02f, -u * 0.03f, u * 0.10f, u * 0.07f), 4f, 4f, fill)

        // Cat head & pointy ears (tucked down when sleeping)
        val headX = u * 0.24f
        val headY = if (isSleeping) -u * 0.04f else -u * 0.22f
        val headR = u * 0.21f
        val earL = Path().apply {
            moveTo(headX - headR * 0.72f, headY - headR * 0.45f)
            lineTo(headX - headR * 0.85f, headY - headR * 1.42f)
            lineTo(headX - headR * 0.12f, headY - headR * 0.82f)
            close()
        }
        val earR = Path().apply {
            moveTo(headX + headR * 0.15f, headY - headR * 0.82f)
            lineTo(headX + headR * 0.82f, headY - headR * 1.42f)
            lineTo(headX + headR * 0.78f, headY - headR * 0.42f)
            close()
        }
        fill.color = coat
        canvas.drawPath(earL, fill); canvas.drawPath(earL, ink)
        canvas.drawPath(earR, fill); canvas.drawPath(earR, ink)

        canvas.drawCircle(headX, headY, headR, fill)
        canvas.drawCircle(headX, headY, headR, ink)

        // Cream cheeks + pink nose
        fill.color = chest
        canvas.drawOval(RectF(headX - headR * 0.55f, headY + headR * 0.05f, headX + headR * 0.65f, headY + headR * 0.72f), fill)
        fill.color = Color.argb(alphaInt, 244, 114, 182)
        canvas.drawCircle(headX + headR * 0.22f, headY + headR * 0.14f, headR * 0.14f, fill)

        // Eyes & whiskers
        drawAnimalEye(canvas, headX - headR * 0.26f, headY - headR * 0.12f, headR * 0.26f, ink, fill, expression, globalTimeMs, alphaInt, isSleeping)
        drawAnimalEye(canvas, headX + headR * 0.46f, headY - headR * 0.12f, headR * 0.26f, ink, fill, expression, globalTimeMs, alphaInt, isSleeping)

        val whisker = Paint(ink).apply { strokeWidth = max(1.5f, u * 0.015f) }
        canvas.drawLine(headX - headR * 0.45f, headY + headR * 0.20f, headX - headR * 1.15f, headY + headR * 0.10f, whisker)
        canvas.drawLine(headX - headR * 0.45f, headY + headR * 0.34f, headX - headR * 1.15f, headY + headR * 0.42f, whisker)
        canvas.drawLine(headX + headR * 0.55f, headY + headR * 0.20f, headX + headR * 1.25f, headY + headR * 0.10f, whisker)
        canvas.drawLine(headX + headR * 0.55f, headY + headR * 0.34f, headX + headR * 1.25f, headY + headR * 0.42f, whisker)

        // Meow / Talking mouth
        if (!isSleeping && lipSync.openness > 0.08f) {
            fill.color = Color.argb(alphaInt, 225, 29, 72)
            val mH = headR * (0.20f + lipSync.openness * 0.35f)
            canvas.drawOval(RectF(headX + headR * 0.02f, headY + headR * 0.28f, headX + headR * 0.42f, headY + headR * 0.28f + mH), fill)
            canvas.drawOval(RectF(headX + headR * 0.02f, headY + headR * 0.28f, headX + headR * 0.42f, headY + headR * 0.28f + mH), ink)
        } else {
            canvas.drawArc(RectF(headX + headR * 0.04f, headY + headR * 0.24f, headX + headR * 0.38f, headY + headR * 0.46f), 0f, 180f, false, ink)
        }
        canvas.restore()
    }

    private fun drawCow(
        canvas: Canvas,
        u: Float,
        bodyColor: Int,
        spotColor: Int,
        snoutPink: Int,
        ink: Paint,
        fill: Paint,
        walkCycle: Float,
        breatheScaleY: Float,
        isSitting: Boolean,
        lipSync: LipSyncFrameState,
        expression: CartoonExpression,
        globalTimeMs: Long,
        alphaInt: Int,
        isSleeping: Boolean = false,
    ) {
        val swing = walkCycle * u * 0.14f

        // Tail with tuft
        val sway = if (isSleeping) 0f else sin(globalTimeMs / 240.0).toFloat() * u * 0.06f
        canvas.drawLine(-u * 0.44f, 0f, -u * 0.56f + sway, u * 0.24f, ink)
        fill.color = spotColor
        canvas.drawOval(RectF(-u * 0.61f + sway, u * 0.20f, -u * 0.51f + sway, u * 0.34f), fill)

        // 4 Legs (folded flat when sleeping; tucked haunch + front legs when sitting)
        if (isSleeping) {
            drawFoldedQuadrupedLegs(canvas, u, bodyColor, spotColor, ink, fill)
        } else if (isSitting) {
            fill.color = bodyColor
            val rearHaunch = RectF(-u * 0.42f, u * 0.10f, -u * 0.08f, u * 0.28f)
            canvas.drawRoundRect(rearHaunch, u * 0.07f, u * 0.07f, fill)
            canvas.drawRoundRect(rearHaunch, u * 0.07f, u * 0.07f, ink)
            val frontLegL = RectF(u * 0.16f, u * 0.08f, u * 0.27f, u * 0.33f)
            val frontLegR = RectF(u * 0.30f, u * 0.08f, u * 0.41f, u * 0.33f)
            canvas.drawRoundRect(frontLegL, u * 0.04f, u * 0.04f, fill); canvas.drawRoundRect(frontLegL, u * 0.04f, u * 0.04f, ink)
            canvas.drawRoundRect(frontLegR, u * 0.04f, u * 0.04f, fill); canvas.drawRoundRect(frontLegR, u * 0.04f, u * 0.04f, ink)
            fill.color = spotColor
            canvas.drawRect(frontLegL.left, frontLegL.bottom - u * 0.055f, frontLegL.right, frontLegL.bottom, fill)
            canvas.drawRect(frontLegR.left, frontLegR.bottom - u * 0.055f, frontLegR.right, frontLegR.bottom, fill)
        } else {
            val legXs = floatArrayOf(-u * 0.34f, -u * 0.18f, u * 0.16f, u * 0.32f)
            val phases = floatArrayOf(swing, -swing, -swing, swing)
            for (i in 0..3) {
                val lx = legXs[i] + phases[i] * 0.55f
                val r = RectF(lx - u * 0.056f, u * 0.14f, lx + u * 0.056f, u * 0.48f)
                fill.color = bodyColor
                canvas.drawRoundRect(r, u * 0.04f, u * 0.04f, fill)
                canvas.drawRoundRect(r, u * 0.04f, u * 0.04f, ink)
                fill.color = spotColor
                canvas.drawRect(lx - u * 0.056f, r.bottom - u * 0.06f, lx + u * 0.056f, r.bottom, fill)
            }
        }

        // Plump cow body + spots
        canvas.save()
        if (isSitting && !isSleeping) canvas.rotate(-10f, 0f, u * 0.14f)
        canvas.scale(1f, breatheScaleY, 0f, u * 0.14f)
        fill.color = bodyColor
        val body = RectF(-u * 0.46f, -u * 0.20f, u * 0.40f, u * 0.24f)
        canvas.drawRoundRect(body, u * 0.20f, u * 0.20f, fill)
        canvas.drawRoundRect(body, u * 0.20f, u * 0.20f, ink)

        fill.color = spotColor
        canvas.drawOval(RectF(-u * 0.28f, -u * 0.14f, -u * 0.04f, u * 0.08f), fill)
        canvas.drawOval(RectF(u * 0.06f, -u * 0.04f, u * 0.26f, u * 0.16f), fill)

        // Cow bell
        fill.color = Color.argb(alphaInt, 245, 197, 66)
        canvas.drawCircle(u * 0.36f, u * 0.04f, u * 0.055f, fill)
        canvas.drawCircle(u * 0.36f, u * 0.04f, u * 0.055f, ink)

        // Cow head + horns + pink muzzle (rests lower when sleeping)
        val hx = u * 0.46f
        val hy = if (isSleeping) -u * 0.04f else -u * 0.24f
        fill.color = Color.argb(alphaInt, 245, 222, 179)
        canvas.drawOval(RectF(hx - u * 0.18f, hy - u * 0.30f, hx - u * 0.08f, hy - u * 0.12f), fill)
        canvas.drawOval(RectF(hx - u * 0.18f, hy - u * 0.30f, hx - u * 0.08f, hy - u * 0.12f), ink)
        canvas.drawOval(RectF(hx + u * 0.06f, hy - u * 0.30f, hx + u * 0.16f, hy - u * 0.12f), fill)
        canvas.drawOval(RectF(hx + u * 0.06f, hy - u * 0.30f, hx + u * 0.16f, hy - u * 0.12f), ink)

        fill.color = bodyColor
        val headRect = RectF(hx - u * 0.20f, hy - u * 0.20f, hx + u * 0.22f, hy + u * 0.16f)
        canvas.drawRoundRect(headRect, u * 0.13f, u * 0.13f, fill)
        canvas.drawRoundRect(headRect, u * 0.13f, u * 0.13f, ink)

        fill.color = snoutPink
        val muzzle = RectF(hx - u * 0.16f, hy + u * 0.02f, hx + u * 0.26f, hy + u * 0.22f)
        canvas.drawRoundRect(muzzle, u * 0.10f, u * 0.10f, fill)
        canvas.drawRoundRect(muzzle, u * 0.10f, u * 0.10f, ink)

        drawAnimalEye(canvas, hx - u * 0.05f, hy - u * 0.06f, u * 0.052f, ink, fill, expression, globalTimeMs, alphaInt, isSleeping)
        drawAnimalEye(canvas, hx + u * 0.11f, hy - u * 0.06f, u * 0.052f, ink, fill, expression, globalTimeMs, alphaInt, isSleeping)

        fill.color = spotColor
        canvas.drawCircle(hx - u * 0.02f, hy + u * 0.10f, u * 0.020f, fill)
        canvas.drawCircle(hx + u * 0.14f, hy + u * 0.10f, u * 0.020f, fill)

        if (!isSleeping && lipSync.openness > 0.08f) {
            fill.color = Color.argb(alphaInt, 185, 28, 28)
            val mH = u * (0.03f + lipSync.openness * 0.065f)
            canvas.drawOval(RectF(hx - u * 0.04f, hy + u * 0.15f, hx + u * 0.16f, hy + u * 0.15f + mH), fill)
            canvas.drawOval(RectF(hx - u * 0.04f, hy + u * 0.15f, hx + u * 0.16f, hy + u * 0.15f + mH), ink)
        }
        canvas.restore()
    }

    private fun drawBull(
        canvas: Canvas,
        u: Float,
        bodyColor: Int,
        hornShade: Int,
        collarGold: Int,
        ink: Paint,
        fill: Paint,
        walkCycle: Float,
        breatheScaleY: Float,
        isSitting: Boolean,
        lipSync: LipSyncFrameState,
        expression: CartoonExpression,
        globalTimeMs: Long,
        alphaInt: Int,
        isSleeping: Boolean = false,
    ) {
        val swing = walkCycle * u * 0.15f
        val sway = if (isSleeping) 0f else sin(globalTimeMs / 210.0).toFloat() * u * 0.06f

        // Tail with tuft
        canvas.drawLine(-u * 0.45f, 0f, -u * 0.58f + sway, u * 0.24f, ink)
        fill.color = hornShade
        canvas.drawOval(RectF(-u * 0.63f + sway, u * 0.20f, -u * 0.52f + sway, u * 0.34f), fill)

        // Sturdy 4 legs (folded flat when sleeping; tucked haunch + front legs when sitting)
        val hoofDark = Color.argb(alphaInt, 40, 40, 48)
        if (isSleeping) {
            drawFoldedQuadrupedLegs(canvas, u, bodyColor, hoofDark, ink, fill)
        } else if (isSitting) {
            fill.color = bodyColor
            val rearHaunch = RectF(-u * 0.42f, u * 0.10f, -u * 0.08f, u * 0.28f)
            canvas.drawRoundRect(rearHaunch, u * 0.07f, u * 0.07f, fill)
            canvas.drawRoundRect(rearHaunch, u * 0.07f, u * 0.07f, ink)
            val frontLegL = RectF(u * 0.16f, u * 0.08f, u * 0.28f, u * 0.34f)
            val frontLegR = RectF(u * 0.31f, u * 0.08f, u * 0.43f, u * 0.34f)
            canvas.drawRoundRect(frontLegL, u * 0.04f, u * 0.04f, fill); canvas.drawRoundRect(frontLegL, u * 0.04f, u * 0.04f, ink)
            canvas.drawRoundRect(frontLegR, u * 0.04f, u * 0.04f, fill); canvas.drawRoundRect(frontLegR, u * 0.04f, u * 0.04f, ink)
            fill.color = hoofDark
            canvas.drawRect(frontLegL.left, frontLegL.bottom - u * 0.055f, frontLegL.right, frontLegL.bottom, fill)
            canvas.drawRect(frontLegR.left, frontLegR.bottom - u * 0.055f, frontLegR.right, frontLegR.bottom, fill)
        } else {
            val legXs = floatArrayOf(-u * 0.34f, -u * 0.18f, u * 0.16f, u * 0.32f)
            val phases = floatArrayOf(swing, -swing, -swing, swing)
            for (i in 0..3) {
                val lx = legXs[i] + phases[i] * 0.55f
                val r = RectF(lx - u * 0.060f, u * 0.14f, lx + u * 0.060f, u * 0.48f)
                fill.color = bodyColor
                canvas.drawRoundRect(r, u * 0.04f, u * 0.04f, fill)
                canvas.drawRoundRect(r, u * 0.04f, u * 0.04f, ink)
                fill.color = hoofDark
                canvas.drawRect(lx - u * 0.060f, r.bottom - u * 0.06f, lx + u * 0.060f, r.bottom, fill)
            }
        }

        // Muscular shoulder hump + chest
        canvas.save()
        if (isSitting && !isSleeping) canvas.rotate(-10f, 0f, u * 0.14f)
        canvas.scale(1f, breatheScaleY, 0f, u * 0.14f)
        fill.color = bodyColor
        val hump = Path().apply {
            moveTo(u * 0.02f, -u * 0.18f)
            quadTo(u * 0.24f, -u * 0.38f, u * 0.42f, -u * 0.18f)
            close()
        }
        canvas.drawPath(hump, fill)
        canvas.drawPath(hump, ink)

        val body = RectF(-u * 0.46f, -u * 0.22f, u * 0.42f, u * 0.24f)
        canvas.drawRoundRect(body, u * 0.20f, u * 0.20f, fill)
        canvas.drawRoundRect(body, u * 0.20f, u * 0.20f, ink)

        // Traditional decorated collar & ghungroo bell
        fill.color = Color.argb(alphaInt, 220, 38, 38)
        canvas.drawRoundRect(RectF(u * 0.24f, -u * 0.20f, u * 0.38f, u * 0.18f), u * 0.05f, u * 0.05f, fill)
        fill.color = collarGold
        canvas.drawCircle(u * 0.36f, u * 0.14f, u * 0.058f, fill)
        canvas.drawCircle(u * 0.36f, u * 0.14f, u * 0.058f, ink)

        // Bull head + sweeping curved horns + brass nose ring (head rests low when sleeping)
        val hx = u * 0.48f
        val hy = if (isSleeping) -u * 0.02f else -u * 0.22f
        val hornL = Path().apply {
            moveTo(hx - u * 0.12f, hy - u * 0.14f)
            quadTo(hx - u * 0.28f, hy - u * 0.38f, hx - u * 0.06f, hy - u * 0.42f)
            quadTo(hx - u * 0.16f, hy - u * 0.28f, hx - u * 0.04f, hy - u * 0.16f)
            close()
        }
        val hornR = Path().apply {
            moveTo(hx + u * 0.12f, hy - u * 0.14f)
            quadTo(hx + u * 0.34f, hy - u * 0.38f, hx + u * 0.16f, hy - u * 0.44f)
            quadTo(hx + u * 0.22f, hy - u * 0.28f, hx + u * 0.06f, hy - u * 0.16f)
            close()
        }
        fill.color = hornShade
        canvas.drawPath(hornL, fill); canvas.drawPath(hornL, ink)
        canvas.drawPath(hornR, fill); canvas.drawPath(hornR, ink)

        fill.color = bodyColor
        val headRect = RectF(hx - u * 0.18f, hy - u * 0.18f, hx + u * 0.24f, hy + u * 0.18f)
        canvas.drawRoundRect(headRect, u * 0.12f, u * 0.12f, fill)
        canvas.drawRoundRect(headRect, u * 0.12f, u * 0.12f, ink)

        drawAnimalEye(canvas, hx - u * 0.04f, hy - u * 0.04f, u * 0.050f, ink, fill, expression, globalTimeMs, alphaInt, isSleeping)
        drawAnimalEye(canvas, hx + u * 0.13f, hy - u * 0.04f, u * 0.050f, ink, fill, expression, globalTimeMs, alphaInt, isSleeping)

        // Brass nose ring
        val ringPaint = Paint(ink).apply {
            color = collarGold
            strokeWidth = max(2.4f, u * 0.025f)
        }
        canvas.drawCircle(hx + u * 0.14f, hy + u * 0.16f, u * 0.065f, ringPaint)

        if (!isSleeping && lipSync.openness > 0.08f) {
            fill.color = Color.argb(alphaInt, 185, 28, 28)
            val mH = u * (0.03f + lipSync.openness * 0.06f)
            canvas.drawOval(RectF(hx - u * 0.02f, hy + u * 0.13f, hx + u * 0.16f, hy + u * 0.13f + mH), fill)
        }
        canvas.restore()
    }

    // -------------------------------------------------------------------------
    // 3. ANIMATED CARTOON VEHICLES (SPINNING WHEELS + ENGINE BOUNCE + EXHAUST)
    // -------------------------------------------------------------------------

    private fun drawSpinningWheel(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        r: Float,
        spinDeg: Float,
        ink: Paint,
        fill: Paint,
        alphaInt: Int,
    ) {
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(spinDeg)
        // Tire
        fill.color = Color.argb(alphaInt, 24, 28, 38)
        canvas.drawCircle(0f, 0f, r, fill)
        canvas.drawCircle(0f, 0f, r, ink)
        // Rim
        fill.color = Color.argb(alphaInt, 203, 213, 225)
        canvas.drawCircle(0f, 0f, r * 0.56f, fill)
        canvas.drawCircle(0f, 0f, r * 0.56f, ink)
        // Spokes
        val spokePaint = Paint(ink).apply { strokeWidth = max(1.8f, r * 0.13f) }
        for (k in 0..3) {
            val angle = k * 45.0 * PI / 180.0
            val dx = (cos(angle) * r * 0.52f).toFloat()
            val dy = (sin(angle) * r * 0.52f).toFloat()
            canvas.drawLine(-dx, -dy, dx, dy, spokePaint)
        }
        // Hub cap
        fill.color = Color.argb(alphaInt, 245, 197, 66)
        canvas.drawCircle(0f, 0f, r * 0.18f, fill)
        canvas.restore()
    }

    private fun drawExhaustPuffs(canvas: Canvas, x: Float, y: Float, u: Float, globalTimeMs: Long, alphaInt: Int) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val phase = ((globalTimeMs % 900L) / 900f)
        for (i in 0..2) {
            val p = (phase + i * 0.33f) % 1f
            val px = x - p * u * 0.34f
            val py = y - p * u * 0.12f
            val pr = u * (0.04f + p * 0.06f)
            val pa = ((1f - p) * 0.55f * alphaInt).roundToInt().coerceIn(0, 255)
            fill.color = Color.argb(pa, 226, 232, 240)
            canvas.drawCircle(px, py, pr, fill)
        }
    }

    private fun drawCar(
        canvas: Canvas,
        u: Float,
        bodyColor: Int,
        windowColor: Int,
        trimColor: Int,
        ink: Paint,
        fill: Paint,
        isMoving: Boolean,
        isRunning: Boolean,
        globalTimeMs: Long,
        alphaInt: Int,
    ) {
        val spinSpeed = if (isRunning) 0.72f else if (isMoving) 0.36f else 0f
        val spinDeg = (globalTimeMs * spinSpeed) % 360f
        val bounceY = if (isMoving) sin(globalTimeMs / if (isRunning) 45.0 else 80.0).toFloat() * u * 0.018f else 0f

        if (isMoving) {
            drawExhaustPuffs(canvas, -u * 0.66f, u * 0.28f + bounceY, u, globalTimeMs, alphaInt)
        }

        canvas.save()
        canvas.translate(0f, bounceY)
        // Lower car body
        fill.color = bodyColor
        val lower = RectF(-u * 0.64f, -u * 0.04f, u * 0.66f, u * 0.32f)
        canvas.drawRoundRect(lower, u * 0.14f, u * 0.14f, fill)
        canvas.drawRoundRect(lower, u * 0.14f, u * 0.14f, ink)

        // Upper cabin roof
        val cabin = Path().apply {
            moveTo(-u * 0.42f, -u * 0.03f)
            lineTo(-u * 0.24f, -u * 0.34f)
            lineTo(u * 0.26f, -u * 0.34f)
            lineTo(u * 0.46f, -u * 0.03f)
            close()
        }
        canvas.drawPath(cabin, fill)
        canvas.drawPath(cabin, ink)

        // Windows
        fill.color = windowColor
        val winBack = Path().apply {
            moveTo(-u * 0.34f, -u * 0.06f)
            lineTo(-u * 0.20f, -u * 0.28f)
            lineTo(-u * 0.02f, -u * 0.28f)
            lineTo(-u * 0.02f, -u * 0.06f)
            close()
        }
        val winFront = Path().apply {
            moveTo(u * 0.04f, -u * 0.06f)
            lineTo(u * 0.04f, -u * 0.28f)
            lineTo(u * 0.22f, -u * 0.28f)
            lineTo(u * 0.38f, -u * 0.06f)
            close()
        }
        canvas.drawPath(winBack, fill); canvas.drawPath(winBack, ink)
        canvas.drawPath(winFront, fill); canvas.drawPath(winFront, ink)

        // Headlight & Taillight + Trim bumper
        fill.color = Color.argb(alphaInt, 254, 240, 138)
        canvas.drawOval(RectF(u * 0.56f, u * 0.04f, u * 0.67f, u * 0.16f), fill)
        fill.color = Color.argb(alphaInt, 220, 38, 38)
        canvas.drawRoundRect(RectF(-u * 0.65f, u * 0.05f, -u * 0.58f, u * 0.18f), 4f, 4f, fill)
        fill.color = trimColor
        canvas.drawRoundRect(RectF(-u * 0.66f, u * 0.24f, u * 0.68f, u * 0.32f), 8f, 8f, fill)
        canvas.restore()

        // Spinning wheels
        drawSpinningWheel(canvas, -u * 0.36f, u * 0.33f, u * 0.16f, spinDeg, ink, fill, alphaInt)
        drawSpinningWheel(canvas, u * 0.36f, u * 0.33f, u * 0.16f, spinDeg, ink, fill, alphaInt)
    }

    private fun drawBike(
        canvas: Canvas,
        u: Float,
        frameColor: Int,
        seatColor: Int,
        accentColor: Int,
        ink: Paint,
        fill: Paint,
        isMoving: Boolean,
        isRunning: Boolean,
        globalTimeMs: Long,
        alphaInt: Int,
    ) {
        val spinSpeed = if (isRunning) 0.85f else if (isMoving) 0.42f else 0f
        val spinDeg = (globalTimeMs * spinSpeed) % 360f
        val bounceY = if (isMoving) sin(globalTimeMs / 55.0).toFloat() * u * 0.02f else 0f

        if (isMoving) {
            drawExhaustPuffs(canvas, -u * 0.54f, u * 0.28f + bounceY, u, globalTimeMs, alphaInt)
        }

        // Wheels first
        drawSpinningWheel(canvas, -u * 0.38f, u * 0.30f, u * 0.19f, spinDeg, ink, fill, alphaInt)
        drawSpinningWheel(canvas, u * 0.38f, u * 0.30f, u * 0.19f, spinDeg, ink, fill, alphaInt)

        canvas.save()
        canvas.translate(0f, bounceY)
        // Front fork & frame struts
        val strut = Paint(ink).apply {
            color = seatColor
            strokeWidth = max(4f, u * 0.055f)
        }
        canvas.drawLine(u * 0.38f, u * 0.30f, u * 0.20f, -u * 0.24f, strut)
        canvas.drawLine(-u * 0.38f, u * 0.30f, 0f, u * 0.18f, strut)
        canvas.drawLine(0f, u * 0.18f, u * 0.24f, -u * 0.08f, strut)

        // Engine block
        fill.color = Color.argb(alphaInt, 148, 163, 184)
        canvas.drawRoundRect(RectF(-u * 0.14f, u * 0.04f, u * 0.18f, u * 0.26f), u * 0.05f, u * 0.05f, fill)
        canvas.drawRoundRect(RectF(-u * 0.14f, u * 0.04f, u * 0.18f, u * 0.26f), u * 0.05f, u * 0.05f, ink)

        // Fuel tank & fairing
        fill.color = frameColor
        val tank = Path().apply {
            moveTo(-u * 0.08f, -u * 0.04f)
            quadTo(u * 0.12f, -u * 0.24f, u * 0.32f, -u * 0.12f)
            lineTo(u * 0.24f, u * 0.06f)
            lineTo(-u * 0.12f, u * 0.06f)
            close()
        }
        canvas.drawPath(tank, fill)
        canvas.drawPath(tank, ink)

        // Seat & Handlebar
        fill.color = seatColor
        canvas.drawRoundRect(RectF(-u * 0.42f, -u * 0.08f, -u * 0.02f, u * 0.04f), u * 0.05f, u * 0.05f, fill)
        canvas.drawRoundRect(RectF(-u * 0.42f, -u * 0.08f, -u * 0.02f, u * 0.04f), u * 0.05f, u * 0.05f, ink)

        canvas.drawLine(u * 0.14f, -u * 0.26f, u * 0.30f, -u * 0.28f, strut)
        // Headlight
        fill.color = accentColor
        canvas.drawCircle(u * 0.34f, -u * 0.14f, u * 0.075f, fill)
        canvas.drawCircle(u * 0.34f, -u * 0.14f, u * 0.075f, ink)
        canvas.restore()
    }

    private fun drawBus(
        canvas: Canvas,
        u: Float,
        bodyColor: Int,
        stripeColor: Int,
        windowColor: Int,
        ink: Paint,
        fill: Paint,
        isMoving: Boolean,
        isRunning: Boolean,
        globalTimeMs: Long,
        alphaInt: Int,
    ) {
        val spinSpeed = if (isRunning) 0.62f else if (isMoving) 0.32f else 0f
        val spinDeg = (globalTimeMs * spinSpeed) % 360f
        val bounceY = if (isMoving) sin(globalTimeMs / 90.0).toFloat() * u * 0.014f else 0f

        if (isMoving) {
            drawExhaustPuffs(canvas, -u * 0.72f, u * 0.30f + bounceY, u, globalTimeMs, alphaInt)
        }

        canvas.save()
        canvas.translate(0f, bounceY)
        fill.color = bodyColor
        val body = RectF(-u * 0.70f, -u * 0.36f, u * 0.70f, u * 0.32f)
        canvas.drawRoundRect(body, u * 0.12f, u * 0.12f, fill)
        canvas.drawRoundRect(body, u * 0.12f, u * 0.12f, ink)

        // Colorful mid stripe
        fill.color = stripeColor
        canvas.drawRect(-u * 0.69f, u * 0.04f, u * 0.69f, u * 0.15f, fill)

        // Passenger windows + windshield
        fill.color = windowColor
        for (i in 0..3) {
            val wx = -u * 0.60f + i * u * 0.27f
            val wr = RectF(wx, -u * 0.26f, wx + u * 0.21f, -u * 0.02f)
            canvas.drawRoundRect(wr, u * 0.04f, u * 0.04f, fill)
            canvas.drawRoundRect(wr, u * 0.04f, u * 0.04f, ink)
        }
        val frontWin = RectF(u * 0.48f, -u * 0.26f, u * 0.68f, 0f)
        canvas.drawRoundRect(frontWin, u * 0.04f, u * 0.04f, fill)
        canvas.drawRoundRect(frontWin, u * 0.04f, u * 0.04f, ink)

        // Headlight
        fill.color = Color.argb(alphaInt, 254, 240, 138)
        canvas.drawCircle(u * 0.64f, u * 0.20f, u * 0.055f, fill)
        canvas.restore()

        drawSpinningWheel(canvas, -u * 0.42f, u * 0.34f, u * 0.16f, spinDeg, ink, fill, alphaInt)
        drawSpinningWheel(canvas, u * 0.42f, u * 0.34f, u * 0.16f, spinDeg, ink, fill, alphaInt)
    }

    private fun drawTruck(
        canvas: Canvas,
        u: Float,
        cabColor: Int,
        cargoColor: Int,
        accentColor: Int,
        ink: Paint,
        fill: Paint,
        isMoving: Boolean,
        isRunning: Boolean,
        globalTimeMs: Long,
        alphaInt: Int,
    ) {
        val spinSpeed = if (isRunning) 0.58f else if (isMoving) 0.30f else 0f
        val spinDeg = (globalTimeMs * spinSpeed) % 360f
        val bounceY = if (isMoving) sin(globalTimeMs / 95.0).toFloat() * u * 0.015f else 0f

        if (isMoving) {
            drawExhaustPuffs(canvas, -u * 0.72f, u * 0.30f + bounceY, u, globalTimeMs, alphaInt)
        }

        canvas.save()
        canvas.translate(0f, bounceY)
        // Cargo container box
        fill.color = cargoColor
        val cargo = RectF(-u * 0.72f, -u * 0.38f, u * 0.18f, u * 0.26f)
        canvas.drawRoundRect(cargo, u * 0.06f, u * 0.06f, fill)
        canvas.drawRoundRect(cargo, u * 0.06f, u * 0.06f, ink)

        // Decorative cargo gold stripe
        fill.color = accentColor
        canvas.drawRect(-u * 0.70f, -u * 0.10f, u * 0.16f, u * 0.02f, fill)

        // Truck cabin
        fill.color = cabColor
        val cab = Path().apply {
            moveTo(u * 0.20f, -u * 0.26f)
            lineTo(u * 0.52f, -u * 0.26f)
            lineTo(u * 0.68f, -u * 0.02f)
            lineTo(u * 0.70f, u * 0.28f)
            lineTo(u * 0.20f, u * 0.28f)
            close()
        }
        canvas.drawPath(cab, fill)
        canvas.drawPath(cab, ink)

        // Cab window
        fill.color = Color.argb(alphaInt, 125, 211, 252)
        val cabWin = Path().apply {
            moveTo(u * 0.26f, -u * 0.20f)
            lineTo(u * 0.48f, -u * 0.20f)
            lineTo(u * 0.60f, -u * 0.02f)
            lineTo(u * 0.26f, -u * 0.02f)
            close()
        }
        canvas.drawPath(cabWin, fill)
        canvas.drawPath(cabWin, ink)

        // Chassis bar + headlight
        fill.color = Color.argb(alphaInt, 30, 41, 59)
        canvas.drawRect(-u * 0.70f, u * 0.24f, u * 0.70f, u * 0.33f, fill)
        fill.color = Color.argb(alphaInt, 254, 240, 138)
        canvas.drawCircle(u * 0.64f, u * 0.14f, u * 0.05f, fill)
        canvas.restore()

        drawSpinningWheel(canvas, -u * 0.48f, u * 0.34f, u * 0.16f, spinDeg, ink, fill, alphaInt)
        drawSpinningWheel(canvas, -u * 0.10f, u * 0.34f, u * 0.16f, spinDeg, ink, fill, alphaInt)
        drawSpinningWheel(canvas, u * 0.46f, u * 0.34f, u * 0.16f, spinDeg, ink, fill, alphaInt)
    }

    private fun drawAuto(
        canvas: Canvas,
        u: Float,
        bodyGreen: Int,
        canopyYellow: Int,
        trimDark: Int,
        ink: Paint,
        fill: Paint,
        isMoving: Boolean,
        isRunning: Boolean,
        globalTimeMs: Long,
        alphaInt: Int,
    ) {
        val spinSpeed = if (isRunning) 0.78f else if (isMoving) 0.40f else 0f
        val spinDeg = (globalTimeMs * spinSpeed) % 360f
        val bounceY = if (isMoving) sin(globalTimeMs / 65.0).toFloat() * u * 0.020f else 0f

        if (isMoving) {
            drawExhaustPuffs(canvas, -u * 0.62f, u * 0.30f + bounceY, u, globalTimeMs, alphaInt)
        }

        canvas.save()
        canvas.translate(0f, bounceY)

        // Green lower auto body + curved front mudguard
        fill.color = bodyGreen
        val lower = RectF(-u * 0.58f, -u * 0.02f, u * 0.56f, u * 0.32f)
        canvas.drawRoundRect(lower, u * 0.12f, u * 0.12f, fill)
        canvas.drawRoundRect(lower, u * 0.12f, u * 0.12f, ink)

        // Front nose cowling
        val nose = Path().apply {
            moveTo(u * 0.34f, -u * 0.16f)
            quadTo(u * 0.64f, -u * 0.04f, u * 0.62f, u * 0.30f)
            lineTo(u * 0.34f, u * 0.30f)
            close()
        }
        fill.color = bodyGreen
        canvas.drawPath(nose, fill)
        canvas.drawPath(nose, ink)

        // Yellow classic Indian Auto-rickshaw canopy hood
        val hood = Path().apply {
            moveTo(-u * 0.56f, -u * 0.02f)
            lineTo(-u * 0.46f, -u * 0.40f)
            quadTo(u * 0.08f, -u * 0.48f, u * 0.42f, -u * 0.34f)
            lineTo(u * 0.54f, -u * 0.02f)
            close()
        }
        fill.color = canopyYellow
        canvas.drawPath(hood, fill)
        canvas.drawPath(hood, ink)

        // Open passenger & driver cabin cutouts
        fill.color = Color.argb(alphaInt, 224, 242, 254)
        canvas.drawRoundRect(RectF(-u * 0.42f, -u * 0.30f, -u * 0.02f, -u * 0.02f), u * 0.05f, u * 0.05f, fill)
        canvas.drawRoundRect(RectF(-u * 0.42f, -u * 0.30f, -u * 0.02f, -u * 0.02f), u * 0.05f, u * 0.05f, ink)
        canvas.drawRoundRect(RectF(u * 0.06f, -u * 0.30f, u * 0.40f, -u * 0.02f), u * 0.05f, u * 0.05f, fill)
        canvas.drawRoundRect(RectF(u * 0.06f, -u * 0.30f, u * 0.40f, -u * 0.02f), u * 0.05f, u * 0.05f, ink)

        // Front windshield & bright headlight
        fill.color = Color.argb(alphaInt, 254, 240, 138)
        canvas.drawCircle(u * 0.58f, u * 0.12f, u * 0.068f, fill)
        canvas.drawCircle(u * 0.58f, u * 0.12f, u * 0.068f, ink)

        // Trim bumper bar
        fill.color = trimDark
        canvas.drawRoundRect(RectF(-u * 0.60f, u * 0.24f, u * 0.62f, u * 0.32f), 6f, 6f, fill)
        canvas.restore()

        // 3 wheels feel: sturdy rear wheel + front steering wheel
        drawSpinningWheel(canvas, -u * 0.38f, u * 0.34f, u * 0.15f, spinDeg, ink, fill, alphaInt)
        drawSpinningWheel(canvas, u * 0.42f, u * 0.35f, u * 0.14f, spinDeg, ink, fill, alphaInt)
    }

    private fun drawBullockCart(
        canvas: Canvas,
        u: Float,
        woodColor: Int,
        oxColor: Int,
        yokeTrim: Int,
        ink: Paint,
        fill: Paint,
        walkCycle: Float,
        isMoving: Boolean,
        isRunning: Boolean,
        globalTimeMs: Long,
        alphaInt: Int,
    ) {
        val spinSpeed = if (isRunning) 0.48f else if (isMoving) 0.24f else 0f
        val spinDeg = (globalTimeMs * spinSpeed) % 360f
        val bounceY = if (isMoving) sin(globalTimeMs / 120.0).toFloat() * u * 0.014f else 0f

        // 1. Animated walking/pulling bull hitched in front (+X side)
        canvas.save()
        canvas.translate(u * 0.46f, u * 0.08f)
        canvas.scale(0.62f, 0.62f)
        drawBull(
            canvas = canvas,
            u = u,
            bodyColor = oxColor,
            hornShade = Color.argb(alphaInt, 120, 53, 15),
            collarGold = yokeTrim,
            ink = ink,
            fill = fill,
            walkCycle = if (isMoving) walkCycle else 0f,
            breatheScaleY = 1f,
            isSitting = false,
            lipSync = LipSyncFrameState(),
            expression = CartoonExpression.IDLE,
            globalTimeMs = globalTimeMs,
            alphaInt = alphaInt,
        )
        canvas.restore()

        canvas.save()
        canvas.translate(0f, bounceY)
        // 2. Wooden hitch pole (जुआ / yoke beam) connecting cart to bull's neck
        val polePaint = Paint(ink).apply {
            color = woodColor
            strokeWidth = max(5f, u * 0.06f)
        }
        canvas.drawLine(-u * 0.10f, u * 0.10f, u * 0.56f, -u * 0.04f, polePaint)
        canvas.drawLine(-u * 0.10f, u * 0.10f, u * 0.56f, -u * 0.04f, ink)
        fill.color = yokeTrim
        canvas.drawRoundRect(RectF(u * 0.50f, -u * 0.14f, u * 0.62f, u * 0.04f), 6f, 6f, fill)
        canvas.drawRoundRect(RectF(u * 0.50f, -u * 0.14f, u * 0.62f, u * 0.04f), 6f, 6f, ink)

        // 3. Wooden bullock cart bed & side rails + colorful cloth canopy arch
        fill.color = woodColor
        val cartDeck = RectF(-u * 0.70f, -u * 0.02f, u * 0.02f, u * 0.18f)
        canvas.drawRoundRect(cartDeck, u * 0.05f, u * 0.05f, fill)
        canvas.drawRoundRect(cartDeck, u * 0.05f, u * 0.05f, ink)

        // Slatted wooden side railing
        val rail = RectF(-u * 0.68f, -u * 0.18f, u * 0.00f, -u * 0.01f)
        canvas.drawRoundRect(rail, u * 0.04f, u * 0.04f, fill)
        canvas.drawRoundRect(rail, u * 0.04f, u * 0.04f, ink)
        for (s in 0..3) {
            val sx = -u * 0.60f + s * u * 0.16f
            canvas.drawLine(sx, -u * 0.18f, sx, u * 0.02f, ink)
        }

        // Decorative back awning hood on cart
        fill.color = Color.argb((alphaInt * 0.90f).roundToInt(), 217, 119, 6)
        canvas.drawArc(RectF(-u * 0.72f, -u * 0.42f, -u * 0.22f, -u * 0.06f), 180f, 180f, true, fill)
        canvas.drawArc(RectF(-u * 0.72f, -u * 0.42f, -u * 0.22f, -u * 0.06f), 180f, 180f, true, ink)
        canvas.restore()

        // 4. Large wooden spoked cart wheel
        canvas.save()
        canvas.translate(-u * 0.34f, u * 0.22f)
        canvas.rotate(spinDeg)
        val wr = u * 0.26f
        val wheelRim = Paint(ink).apply {
            color = woodColor
            strokeWidth = max(6f, u * 0.075f)
        }
        canvas.drawCircle(0f, 0f, wr, wheelRim)
        canvas.drawCircle(0f, 0f, wr, ink)
        val spokeP = Paint(ink).apply {
            color = woodColor
            strokeWidth = max(3f, u * 0.036f)
        }
        for (k in 0..5) {
            val a = k * 30.0 * PI / 180.0
            val dx = (cos(a) * wr * 0.92f).toFloat()
            val dy = (sin(a) * wr * 0.92f).toFloat()
            canvas.drawLine(-dx, -dy, dx, dy, spokeP)
        }
        fill.color = yokeTrim
        canvas.drawCircle(0f, 0f, wr * 0.22f, fill)
        canvas.drawCircle(0f, 0f, wr * 0.22f, ink)
        canvas.restore()
    }

    // -------------------------------------------------------------------------
    // 4. ROLE-SPECIFIC PERSON FLOURISHES (POLICE, DOCTOR, WOMAN, VILLAGER)
    // -------------------------------------------------------------------------

    fun drawPersonTorsoFlourish(
        canvas: Canvas,
        unit: Float,
        role: CartoonPersonRole,
        torsoTop: Float,
        torsoBottom: Float,
        torsoHalfW: Float,
        shirtColor: Int,
        ink: Paint,
        alphaInt: Int,
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        when (role) {
            CartoonPersonRole.POLICE -> {
                // Belt + Gold Police Star Badge + Shoulder Epaulettes
                fill.color = Color.argb(alphaInt, 55, 36, 18)
                canvas.drawRect(-torsoHalfW, torsoBottom - unit * 0.09f, torsoHalfW, torsoBottom - unit * 0.01f, fill)
                fill.color = Color.argb(alphaInt, 245, 197, 66)
                canvas.drawRect(-unit * 0.05f, torsoBottom - unit * 0.095f, unit * 0.05f, torsoBottom - unit * 0.005f, fill)
                canvas.drawCircle(torsoHalfW * 0.46f, torsoTop + unit * 0.14f, unit * 0.052f, fill)
                canvas.drawCircle(torsoHalfW * 0.46f, torsoTop + unit * 0.14f, unit * 0.052f, ink)
                // Epaulettes
                fill.color = Color.argb(alphaInt, 180, 120, 40)
                canvas.drawRect(-torsoHalfW, torsoTop, -torsoHalfW * 0.52f, torsoTop + unit * 0.05f, fill)
                canvas.drawRect(torsoHalfW * 0.52f, torsoTop, torsoHalfW, torsoTop + unit * 0.05f, fill)
            }
            CartoonPersonRole.DOCTOR -> {
                // Stethoscope around neck + Red Cross pocket emblem
                val steth = Paint(ink).apply {
                    color = Color.argb(alphaInt, 15, 118, 110)
                    strokeWidth = max(2.8f, unit * 0.028f)
                }
                canvas.drawArc(
                    RectF(-torsoHalfW * 0.55f, torsoTop - unit * 0.06f, torsoHalfW * 0.55f, torsoTop + unit * 0.24f),
                    10f, 160f, false, steth,
                )
                fill.color = Color.argb(alphaInt, 148, 163, 184)
                canvas.drawCircle(-torsoHalfW * 0.42f, torsoTop + unit * 0.22f, unit * 0.048f, fill)
                canvas.drawCircle(-torsoHalfW * 0.42f, torsoTop + unit * 0.22f, unit * 0.048f, ink)
                // Red medical cross
                fill.color = Color.argb(alphaInt, 239, 68, 68)
                val cx = torsoHalfW * 0.48f
                val cy = torsoTop + unit * 0.15f
                canvas.drawRect(cx - unit * 0.045f, cy - unit * 0.016f, cx + unit * 0.045f, cy + unit * 0.016f, fill)
                canvas.drawRect(cx - unit * 0.016f, cy - unit * 0.045f, cx + unit * 0.016f, cy + unit * 0.045f, fill)
            }
            CartoonPersonRole.WOMAN -> {
                // Flared cartoon dress/kurti hem accent
                val skirt = Path().apply {
                    moveTo(-torsoHalfW * 0.92f, torsoBottom - unit * 0.04f)
                    lineTo(torsoHalfW * 0.92f, torsoBottom - unit * 0.04f)
                    lineTo(torsoHalfW * 1.24f, torsoBottom + unit * 0.18f)
                    lineTo(-torsoHalfW * 1.24f, torsoBottom + unit * 0.18f)
                    close()
                }
                fill.color = shirtColor
                canvas.drawPath(skirt, fill)
                canvas.drawPath(skirt, ink)
            }
            CartoonPersonRole.SHOPKEEPER -> {
                // Cream shopkeeper apron + front pocket + pen
                fill.color = Color.argb(alphaInt, 255, 251, 235)
                val apron = RectF(-torsoHalfW * 0.72f, torsoTop + unit * 0.06f, torsoHalfW * 0.72f, torsoBottom + unit * 0.06f)
                canvas.drawRoundRect(apron, unit * 0.05f, unit * 0.05f, fill)
                canvas.drawRoundRect(apron, unit * 0.05f, unit * 0.05f, ink)
                fill.color = Color.argb(alphaInt, 245, 158, 11)
                canvas.drawRect(-torsoHalfW * 0.40f, torsoBottom - unit * 0.12f, torsoHalfW * 0.40f, torsoBottom, fill)
            }
            CartoonPersonRole.DRIVER -> {
                // High-vis yellow/orange vest stripe & steering wheel lapel badge
                fill.color = Color.argb(alphaInt, 250, 204, 21)
                canvas.drawRect(-torsoHalfW * 0.78f, torsoTop + unit * 0.02f, -torsoHalfW * 0.46f, torsoBottom, fill)
                canvas.drawRect(torsoHalfW * 0.46f, torsoTop + unit * 0.02f, torsoHalfW * 0.78f, torsoBottom, fill)
                fill.color = Color.argb(alphaInt, 30, 41, 59)
                canvas.drawCircle(torsoHalfW * 0.34f, torsoTop + unit * 0.14f, unit * 0.045f, fill)
            }
            else -> Unit
        }
    }

    fun drawPersonHeadFlourish(
        canvas: Canvas,
        headCy: Float,
        headRadius: Float,
        role: CartoonPersonRole,
        ink: Paint,
        alphaInt: Int,
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        when (role) {
            CartoonPersonRole.POLICE -> {
                // Classic Police officer peaked cap with gold badge
                val capCrown = Path().apply {
                    moveTo(-headRadius * 1.06f, headCy - headRadius * 0.52f)
                    lineTo(-headRadius * 0.92f, headCy - headRadius * 1.18f)
                    lineTo(headRadius * 0.92f, headCy - headRadius * 1.18f)
                    lineTo(headRadius * 1.06f, headCy - headRadius * 0.52f)
                    close()
                }
                fill.color = Color.argb(alphaInt, 146, 108, 60)
                canvas.drawPath(capCrown, fill)
                canvas.drawPath(capCrown, ink)
                // Dark visor brim
                fill.color = Color.argb(alphaInt, 30, 41, 59)
                canvas.drawRoundRect(
                    RectF(-headRadius * 1.16f, headCy - headRadius * 0.62f, headRadius * 1.16f, headCy - headRadius * 0.44f),
                    headRadius * 0.12f, headRadius * 0.12f, fill,
                )
                // Gold emblem
                fill.color = Color.argb(alphaInt, 245, 197, 66)
                canvas.drawCircle(0f, headCy - headRadius * 0.86f, headRadius * 0.17f, fill)
                canvas.drawCircle(0f, headCy - headRadius * 0.86f, headRadius * 0.17f, ink)
            }
            CartoonPersonRole.VILLAGER -> {
                // Bright festive village turban / pagdi
                fill.color = Color.argb(alphaInt, 245, 158, 11)
                val pagdi = RectF(-headRadius * 1.08f, headCy - headRadius * 1.24f, headRadius * 1.08f, headCy - headRadius * 0.44f)
                canvas.drawRoundRect(pagdi, headRadius * 0.45f, headRadius * 0.45f, fill)
                canvas.drawRoundRect(pagdi, headRadius * 0.45f, headRadius * 0.45f, ink)
                fill.color = Color.argb(alphaInt, 220, 38, 38)
                canvas.drawArc(pagdi, 195f, 150f, false, ink)
            }
            CartoonPersonRole.DRIVER -> {
                // Classic blue/navy driver peaked cap
                fill.color = Color.argb(alphaInt, 30, 64, 175)
                val crown = RectF(-headRadius * 0.96f, headCy - headRadius * 1.14f, headRadius * 0.96f, headCy - headRadius * 0.50f)
                canvas.drawRoundRect(crown, headRadius * 0.30f, headRadius * 0.30f, fill)
                canvas.drawRoundRect(crown, headRadius * 0.30f, headRadius * 0.30f, ink)
                fill.color = Color.argb(alphaInt, 15, 23, 42)
                canvas.drawRoundRect(
                    RectF(-headRadius * 0.85f, headCy - headRadius * 0.60f, headRadius * 1.28f, headCy - headRadius * 0.44f),
                    headRadius * 0.10f, headRadius * 0.10f, fill,
                )
            }
            else -> Unit
        }
    }
}
