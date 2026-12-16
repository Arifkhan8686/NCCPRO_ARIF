package com.example.cartoon

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Modular vector renderer for Story & Scene Animation backgrounds and on-screen graphic overlays:
 * - Office Desk & Studio Room background (desk lamp, shelf, window, chair backdrop)
 * - Standalone story props: Office Desk, PC Monitor, Red X Mark, File Window,
 *   Check Badge, Alert Box, Arrow Pointer, and Chat Window.
 *
 * Shared identically by real-time Compose Canvas preview and Media3 MP4 export.
 */
object CartoonStoryOverlayRenderer {

    private const val INK_COLOR = 0xFF141824.toInt()

    fun drawOfficeDeskScene(canvas: Canvas, w: Float, h: Float, timeMs: Long) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = INK_COLOR
            strokeWidth = max(2.2f, min(w, h) * 0.0042f)
            strokeJoin = Paint.Join.ROUND
        }
        val tSec = timeMs / 1000f

        // 1. Modern creator studio wall (deep slate-navy gradient)
        paint.shader = LinearGradient(
            0f, 0f, 0f, h * 0.74f,
            intArrayOf(0xFF131B2E.toInt(), 0xFF1E293B.toInt(), 0xFF283548.toInt()),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h * 0.74f, paint)
        paint.shader = null

        // Subtle studio wall vertical acoustic panels
        paint.color = 0x16FFFFFF
        val slatStep = max(24f, w * 0.065f)
        var sx = w * 0.04f
        while (sx < w * 0.42f) {
            canvas.drawRect(sx, h * 0.06f, sx + slatStep * 0.28f, h * 0.72f, paint)
            sx += slatStep
        }

        // 2. Floor + baseboard
        paint.color = 0xFF0F172A.toInt()
        canvas.drawRect(0f, h * 0.72f, w, h, paint)
        paint.color = 0xFF334155.toInt()
        canvas.drawRect(0f, h * 0.715f, w, h * 0.735f, paint)

        // 3. Night/twilight studio window on left with soft cyan ambient glow
        val winRect = RectF(w * 0.07f, h * 0.12f, w * 0.36f, h * 0.42f)
        paint.shader = LinearGradient(
            winRect.left, winRect.top, winRect.left, winRect.bottom,
            intArrayOf(0xFF0C4A6E.toInt(), 0xFF0284C7.toInt(), 0xFF38BDF8.toInt()),
            floatArrayOf(0f, 0.65f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(winRect, 12f, 12f, paint)
        paint.shader = null
        val winFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0xFF475569.toInt()
            strokeWidth = max(6f, min(w, h) * 0.012f)
        }
        canvas.drawRoundRect(winRect, 12f, 12f, winFrame)
        canvas.drawLine(winRect.centerX(), winRect.top, winRect.centerX(), winRect.bottom, winFrame)
        canvas.drawLine(winRect.left, winRect.centerY(), winRect.right, winRect.centerY(), winFrame)
        canvas.drawRoundRect(winRect, 12f, 12f, stroke)

        // 4. Floating studio shelf on upper-right wall with books & small potted plant
        val shelfRect = RectF(w * 0.52f, h * 0.24f, w * 0.92f, h * 0.268f)
        paint.color = 0xFF8D5524.toInt()
        canvas.drawRoundRect(shelfRect, 5f, 5f, paint)
        canvas.drawRoundRect(shelfRect, 5f, 5f, stroke)

        val bookColors = intArrayOf(0xFFEF4444.toInt(), 0xFF3B82F6.toInt(), 0xFFF59E0B.toInt(), 0xFF10B981.toInt())
        bookColors.forEachIndexed { idx, col ->
            val bx = shelfRect.left + w * (0.04f + idx * 0.042f)
            val bh = h * (0.07f + (idx % 2) * 0.018f)
            val book = RectF(bx, shelfRect.top - bh, bx + w * 0.034f, shelfRect.top)
            paint.color = col
            canvas.drawRoundRect(book, 3f, 3f, paint)
            canvas.drawRoundRect(book, 3f, 3f, stroke)
        }
        // Small potted studio plant
        val potX = shelfRect.right - w * 0.09f
        val pot = RectF(potX - w * 0.03f, shelfRect.top - h * 0.045f, potX + w * 0.03f, shelfRect.top)
        paint.color = 0xFFD97757.toInt()
        canvas.drawRoundRect(pot, 5f, 5f, paint)
        canvas.drawRoundRect(pot, 5f, 5f, stroke)
        paint.color = 0xFF22C55E.toInt()
        canvas.drawCircle(potX - w * 0.02f, pot.top - h * 0.012f, min(w, h) * 0.024f, paint)
        canvas.drawCircle(potX + w * 0.02f, pot.top - h * 0.015f, min(w, h) * 0.022f, paint)
        canvas.drawCircle(potX, pot.top - h * 0.028f, min(w, h) * 0.026f, paint)

        // 5. Ambient cyan monitor/desk backlight glow
        val pulse = 0.88f + 0.12f * sin(tSec * 2.2f)
        paint.shader = RadialGradient(
            w * 0.68f, h * 0.56f, min(w, h) * 0.42f * pulse,
            intArrayOf(0x4400E5FF, 0x1A3B82F6, 0x00000000),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(w * 0.68f, h * 0.56f, min(w, h) * 0.42f * pulse, paint)
        paint.shader = null

        // 6. Ergonomic chair backrest silhouette behind desk character position
        val chairRect = RectF(w * 0.21f, h * 0.46f, w * 0.47f, h * 0.78f)
        paint.color = 0xFF1E293B.toInt()
        canvas.drawRoundRect(chairRect, 26f, 26f, paint)
        canvas.drawRoundRect(chairRect, 26f, 26f, stroke)
        paint.color = 0xFF38BDF8.toInt()
        canvas.drawRoundRect(
            RectF(chairRect.left + 10f, chairRect.top + 14f, chairRect.left + 16f, chairRect.bottom - 20f),
            4f, 4f, paint,
        )

        // 7. Warm desk lamp glowing on far left edge
        val lampHeadX = w * 0.13f
        val lampHeadY = h * 0.50f
        paint.shader = RadialGradient(
            lampHeadX + w * 0.04f, lampHeadY + h * 0.08f, min(w, h) * 0.24f,
            intArrayOf(0x4DFFCA28, 0x00FFCA28),
            floatArrayOf(0.15f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(lampHeadX + w * 0.04f, lampHeadY + h * 0.08f, min(w, h) * 0.24f, paint)
        paint.shader = null
    }

    fun drawStoryOverlayProp(
        canvas: Canvas,
        unit: Float,
        propType: CartoonPropType,
        accentColor: Int,
        timeMs: Long,
    ): Boolean {
        val alphaInt = Color.alpha(accentColor).coerceIn(0, 255)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(alphaInt, Color.red(INK_COLOR), Color.green(INK_COLOR), Color.blue(INK_COLOR))
            strokeWidth = max(2.4f, unit * 0.036f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        when (propType) {
            CartoonPropType.OFFICE_DESK -> {
                drawOfficeDeskProp(canvas, unit, accentColor, alphaInt, fill, ink)
                return true
            }
            CartoonPropType.COMPUTER_MONITOR -> {
                drawComputerMonitorProp(canvas, unit, accentColor, alphaInt, timeMs, fill, ink)
                return true
            }
            CartoonPropType.PHONE -> {
                drawPhoneProp(canvas, unit, accentColor, alphaInt, timeMs, fill, ink)
                return true
            }
            CartoonPropType.LAPTOP -> {
                drawLaptopProp(canvas, unit, accentColor, alphaInt, timeMs, fill, ink)
                return true
            }
            CartoonPropType.DUKAAN_SHOP -> {
                drawDukaanKioskProp(canvas, unit, accentColor, alphaInt, fill, ink)
                return true
            }
            CartoonPropType.CHAIR -> {
                drawChairProp(canvas, unit, accentColor, alphaInt, fill, ink)
                return true
            }
            CartoonPropType.TREE -> {
                drawTreeProp(canvas, unit, accentColor, alphaInt, timeMs, fill, ink)
                return true
            }
            CartoonPropType.RED_X_MARK -> {
                drawRedXMarkProp(canvas, unit, accentColor, alphaInt, timeMs, fill, ink)
                return true
            }
            CartoonPropType.FILE_WINDOW -> {
                drawFileWindowProp(canvas, unit, accentColor, alphaInt, timeMs, fill, ink)
                return true
            }
            CartoonPropType.CHECK_MARK -> {
                drawCheckMarkProp(canvas, unit, accentColor, alphaInt, timeMs, fill, ink)
                return true
            }
            CartoonPropType.ALERT_POPUP -> {
                drawAlertPopupProp(canvas, unit, accentColor, alphaInt, timeMs, fill, ink)
                return true
            }
            CartoonPropType.ARROW_POINTER -> {
                drawArrowPointerProp(canvas, unit, accentColor, alphaInt, fill, ink)
                return true
            }
            CartoonPropType.CHAT_CARD -> {
                drawChatCardProp(canvas, unit, accentColor, alphaInt, timeMs, fill, ink)
                return true
            }
            else -> return false
        }
    }

    private fun drawPhoneProp(
        canvas: Canvas,
        unit: Float,
        accentColor: Int,
        alphaInt: Int,
        timeMs: Long,
        fill: Paint,
        ink: Paint,
    ) {
        val phoneW = unit * 0.54f
        val phoneH = unit * 0.96f
        val rect = RectF(-phoneW / 2f, -phoneH / 2f, phoneW / 2f, phoneH / 2f)

        fill.color = Color.argb(alphaInt, 15, 23, 42)
        canvas.drawRoundRect(rect, unit * 0.10f, unit * 0.10f, fill)
        canvas.drawRoundRect(rect, unit * 0.10f, unit * 0.10f, ink)

        val pad = unit * 0.048f
        val screen = RectF(rect.left + pad, rect.top + pad * 1.4f, rect.right - pad, rect.bottom - pad * 1.5f)
        fill.color = Color.argb(alphaInt, 30, 58, 138)
        canvas.drawRoundRect(screen, unit * 0.06f, unit * 0.06f, fill)

        // Glowing notification card + app tiles
        val pulse = 0.72f + 0.28f * sin(timeMs * 0.006f)
        fill.color = Color.argb((alphaInt * pulse).roundToInt().coerceIn(50, 255), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        canvas.drawRoundRect(RectF(screen.left + pad, screen.top + pad, screen.right - pad, screen.top + screen.height() * 0.34f), 6f, 6f, fill)

        val tileColors = intArrayOf(0xFF34D399.toInt(), 0xFFF59E0B.toInt(), 0xFFEC4899.toInt(), 0xFF38BDF8.toInt())
        val tileSize = (screen.width() - pad * 3f) / 2f
        for (i in 0..3) {
            val col = i % 2
            val row = i / 2
            val tx = screen.left + pad + col * (tileSize + pad)
            val ty = screen.top + screen.height() * 0.42f + row * (tileSize + pad * 0.8f)
            fill.color = Color.argb(alphaInt, Color.red(tileColors[i]), Color.green(tileColors[i]), Color.blue(tileColors[i]))
            canvas.drawRoundRect(RectF(tx, ty, tx + tileSize, ty + tileSize * 0.78f), 6f, 6f, fill)
        }
        // Speaker notch
        fill.color = Color.argb(alphaInt, 148, 163, 184)
        canvas.drawRoundRect(RectF(-unit * 0.08f, rect.top + pad * 0.45f, unit * 0.08f, rect.top + pad * 0.85f), 3f, 3f, fill)
    }

    private fun drawLaptopProp(
        canvas: Canvas,
        unit: Float,
        accentColor: Int,
        alphaInt: Int,
        timeMs: Long,
        fill: Paint,
        ink: Paint,
    ) {
        val scrW = unit * 1.06f
        val scrH = unit * 0.64f
        val lid = RectF(-scrW / 2f, -scrH * 0.82f, scrW / 2f, scrH * 0.18f)

        // Screen lid
        fill.color = Color.argb(alphaInt, 30, 41, 59)
        canvas.drawRoundRect(lid, 10f, 10f, fill)
        canvas.drawRoundRect(lid, 10f, 10f, ink)

        val pad = unit * 0.055f
        val inner = RectF(lid.left + pad, lid.top + pad, lid.right - pad, lid.bottom - pad)
        fill.color = Color.argb(alphaInt, 15, 23, 42)
        canvas.drawRoundRect(inner, 6f, 6f, fill)

        val blink = 0.75f + 0.25f * sin(timeMs * 0.005f)
        fill.color = Color.argb((alphaInt * blink).roundToInt().coerceIn(50, 255), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        canvas.drawRoundRect(RectF(inner.left + pad, inner.top + pad, inner.left + inner.width() * 0.62f, inner.top + inner.height() * 0.36f), 4f, 4f, fill)
        fill.color = Color.argb(alphaInt, 56, 189, 248)
        canvas.drawRoundRect(RectF(inner.left + pad, inner.top + inner.height() * 0.48f, inner.right - pad, inner.top + inner.height() * 0.66f), 4f, 4f, fill)

        // Slanted aluminum keyboard base
        val base = Path().apply {
            moveTo(lid.left, lid.bottom)
            lineTo(lid.right, lid.bottom)
            lineTo(lid.right + unit * 0.16f, lid.bottom + unit * 0.24f)
            lineTo(lid.left - unit * 0.16f, lid.bottom + unit * 0.24f)
            close()
        }
        fill.color = Color.argb(alphaInt, 148, 163, 184)
        canvas.drawPath(base, fill)
        canvas.drawPath(base, ink)

        // Trackpad & keys bar
        fill.color = Color.argb(alphaInt, 51, 65, 85)
        canvas.drawRoundRect(RectF(-scrW * 0.42f, lid.bottom + unit * 0.04f, scrW * 0.42f, lid.bottom + unit * 0.12f), 4f, 4f, fill)
        canvas.drawRoundRect(RectF(-unit * 0.14f, lid.bottom + unit * 0.14f, unit * 0.14f, lid.bottom + unit * 0.21f), 4f, 4f, fill)
    }

    private fun drawDukaanKioskProp(
        canvas: Canvas,
        unit: Float,
        accentColor: Int,
        alphaInt: Int,
        fill: Paint,
        ink: Paint,
    ) {
        val w = unit * 1.24f
        val h = unit * 1.06f
        val body = RectF(-w / 2f, -h * 0.34f, w / 2f, h * 0.48f)

        // Shop walls & counter
        fill.color = Color.argb(alphaInt, 254, 243, 199)
        canvas.drawRoundRect(body, 10f, 10f, fill)
        canvas.drawRoundRect(body, 10f, 10f, ink)

        // Counter window opening
        fill.color = Color.argb(alphaInt, 30, 41, 59)
        canvas.drawRoundRect(RectF(body.left + w * 0.12f, body.top + h * 0.16f, body.right - w * 0.12f, body.top + h * 0.46f), 6f, 6f, fill)
        // Candy/fruit jars on shelf
        val cols = intArrayOf(0xFFEF4444.toInt(), 0xFF10B981.toInt(), 0xFFF59E0B.toInt())
        for (i in 0..2) {
            fill.color = Color.argb(alphaInt, Color.red(cols[i]), Color.green(cols[i]), Color.blue(cols[i]))
            val jx = body.left + w * (0.24f + i * 0.24f)
            canvas.drawCircle(jx, body.top + h * 0.34f, unit * 0.075f, fill)
        }

        // Front counter ledge
        fill.color = Color.argb(alphaInt, 180, 83, 9)
        val counter = RectF(body.left - unit * 0.06f, body.top + h * 0.44f, body.right + unit * 0.06f, body.bottom)
        canvas.drawRoundRect(counter, 8f, 8f, fill)
        canvas.drawRoundRect(counter, 8f, 8f, ink)

        // Striped awning roof
        val awningTop = -h * 0.56f
        val awningBot = -h * 0.26f
        val stripes = 5
        val sw = (w + unit * 0.16f) / stripes
        val startX = body.left - unit * 0.08f
        for (i in 0 until stripes) {
            fill.color = if (i % 2 == 0) accentColor else Color.argb(alphaInt, 255, 251, 235)
            canvas.drawRect(startX + i * sw, awningTop, startX + (i + 1) * sw, awningBot, fill)
        }
        canvas.drawRect(startX, awningTop, startX + w + unit * 0.16f, awningBot, ink)
    }

    private fun drawChairProp(
        canvas: Canvas,
        unit: Float,
        accentColor: Int,
        alphaInt: Int,
        fill: Paint,
        ink: Paint,
    ) {
        // Chair legs
        fill.color = Color.argb(alphaInt, 120, 53, 15)
        val legW = unit * 0.10f
        val backLegL = RectF(-unit * 0.34f, -unit * 0.48f, -unit * 0.34f + legW, unit * 0.50f)
        val frontLegR = RectF(unit * 0.24f, unit * 0.08f, unit * 0.24f + legW, unit * 0.50f)
        val backLegR = RectF(-unit * 0.18f, unit * 0.08f, -unit * 0.18f + legW, unit * 0.44f)
        canvas.drawRoundRect(backLegR, 4f, 4f, fill); canvas.drawRoundRect(backLegR, 4f, 4f, ink)
        canvas.drawRoundRect(backLegL, 4f, 4f, fill); canvas.drawRoundRect(backLegL, 4f, 4f, ink)
        canvas.drawRoundRect(frontLegR, 4f, 4f, fill); canvas.drawRoundRect(frontLegR, 4f, 4f, ink)

        // Backrest & cushion seat
        fill.color = accentColor
        val backRest = RectF(-unit * 0.34f, -unit * 0.48f, unit * 0.04f, -unit * 0.08f)
        canvas.drawRoundRect(backRest, 8f, 8f, fill)
        canvas.drawRoundRect(backRest, 8f, 8f, ink)

        val seat = RectF(-unit * 0.36f, unit * 0.02f, unit * 0.38f, unit * 0.16f)
        canvas.drawRoundRect(seat, 8f, 8f, fill)
        canvas.drawRoundRect(seat, 8f, 8f, ink)
    }

    private fun drawTreeProp(
        canvas: Canvas,
        unit: Float,
        accentColor: Int,
        alphaInt: Int,
        timeMs: Long,
        fill: Paint,
        ink: Paint,
    ) {
        val sway = sin(timeMs * 0.0022f) * unit * 0.035f
        // Trunk
        fill.color = Color.argb(alphaInt, 120, 53, 15)
        val trunk = RectF(-unit * 0.11f, -unit * 0.06f, unit * 0.11f, unit * 0.54f)
        canvas.drawRoundRect(trunk, 6f, 6f, fill)
        canvas.drawRoundRect(trunk, 6f, 6f, ink)

        // Lush layered green leaf canopy
        val darkLeaf = Color.argb(alphaInt, 21, 128, 61)
        fill.color = darkLeaf
        canvas.drawCircle(-unit * 0.24f + sway, -unit * 0.12f, unit * 0.28f, fill)
        canvas.drawCircle(unit * 0.24f + sway, -unit * 0.12f, unit * 0.28f, fill)
        canvas.drawCircle(-unit * 0.24f + sway, -unit * 0.12f, unit * 0.28f, ink)
        canvas.drawCircle(unit * 0.24f + sway, -unit * 0.12f, unit * 0.28f, ink)

        fill.color = accentColor
        canvas.drawCircle(sway, -unit * 0.30f, unit * 0.34f, fill)
        canvas.drawCircle(sway, -unit * 0.30f, unit * 0.34f, ink)
    }

    private fun drawOfficeDeskProp(
        canvas: Canvas,
        unit: Float,
        accentColor: Int,
        alphaInt: Int,
        fill: Paint,
        ink: Paint,
    ) {
        val deskHalfW = unit * 0.92f
        val topY = -unit * 0.14f
        val topH = unit * 0.16f

        // Steel legs underneath desk
        fill.color = Color.argb(alphaInt, 30, 41, 59)
        val leftLeg = RectF(-deskHalfW * 0.84f, topY + topH, -deskHalfW * 0.72f, unit * 0.56f)
        val rightLeg = RectF(deskHalfW * 0.72f, topY + topH, deskHalfW * 0.84f, unit * 0.56f)
        canvas.drawRoundRect(leftLeg, 4f, 4f, fill)
        canvas.drawRoundRect(leftLeg, 4f, 4f, ink)
        canvas.drawRoundRect(rightLeg, 4f, 4f, fill)
        canvas.drawRoundRect(rightLeg, 4f, 4f, ink)

        // Modesty panel under desk
        fill.color = Color.argb(alphaInt, 22, 32, 48)
        val panel = RectF(-deskHalfW * 0.72f, topY + topH, deskHalfW * 0.72f, unit * 0.34f)
        canvas.drawRect(panel, fill)
        canvas.drawRect(panel, ink)

        // Wooden desktop surface
        fill.color = accentColor
        val desktop = RectF(-deskHalfW, topY, deskHalfW, topY + topH)
        canvas.drawRoundRect(desktop, 8f, 8f, fill)
        canvas.drawRoundRect(desktop, 8f, 8f, ink)

        // Desk highlight edge
        fill.color = Color.argb((alphaInt * 0.24f).roundToInt(), 255, 255, 255)
        canvas.drawRoundRect(RectF(-deskHalfW + 6f, topY + 2f, deskHalfW - 6f, topY + topH * 0.35f), 4f, 4f, fill)

        // Compact keyboard & mouse on desk
        fill.color = Color.argb(alphaInt, 30, 41, 59)
        val kb = RectF(-unit * 0.34f, topY - unit * 0.055f, unit * 0.06f, topY + 2f)
        canvas.drawRoundRect(kb, 4f, 4f, fill)
        canvas.drawRoundRect(kb, 4f, 4f, ink)
        val mouse = RectF(unit * 0.12f, topY - unit * 0.048f, unit * 0.22f, topY + 2f)
        canvas.drawRoundRect(mouse, 6f, 6f, fill)
        canvas.drawRoundRect(mouse, 6f, 6f, ink)

        // Coffee mug on left side of desk
        fill.color = Color.argb(alphaInt, 248, 250, 252)
        val mug = RectF(-unit * 0.68f, topY - unit * 0.14f, -unit * 0.54f, topY + 2f)
        canvas.drawRoundRect(mug, 4f, 4f, fill)
        canvas.drawRoundRect(mug, 4f, 4f, ink)
    }

    private fun drawComputerMonitorProp(
        canvas: Canvas,
        unit: Float,
        accentColor: Int,
        alphaInt: Int,
        timeMs: Long,
        fill: Paint,
        ink: Paint,
    ) {
        val monW = unit * 1.18f
        val monH = unit * 0.78f
        val screenRect = RectF(-monW / 2f, -monH * 0.68f, monW / 2f, monH * 0.32f)

        // Monitor stand neck & base
        fill.color = Color.argb(alphaInt, 71, 85, 105)
        val neck = RectF(-unit * 0.09f, screenRect.bottom - 4f, unit * 0.09f, screenRect.bottom + unit * 0.24f)
        canvas.drawRect(neck, fill)
        canvas.drawRect(neck, ink)
        val base = RectF(-unit * 0.32f, screenRect.bottom + unit * 0.20f, unit * 0.32f, screenRect.bottom + unit * 0.29f)
        canvas.drawRoundRect(base, 6f, 6f, fill)
        canvas.drawRoundRect(base, 6f, 6f, ink)

        // Outer monitor bezel
        fill.color = Color.argb(alphaInt, 15, 23, 42)
        canvas.drawRoundRect(screenRect, 12f, 12f, fill)
        canvas.drawRoundRect(screenRect, 12f, 12f, ink)

        // Glowing inner screen
        val pad = unit * 0.065f
        val inner = RectF(screenRect.left + pad, screenRect.top + pad, screenRect.right - pad, screenRect.bottom - pad * 1.4f)
        fill.shader = LinearGradient(
            inner.left, inner.top, inner.right, inner.bottom,
            intArrayOf(
                Color.argb(alphaInt, 12, 24, 46),
                Color.argb(alphaInt, 20, 44, 78),
            ),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(inner, 6f, 6f, fill)
        fill.shader = null

        // Animated code / UI lines inside monitor
        val lineH = inner.height() * 0.095f
        val barWidths = floatArrayOf(0.55f, 0.78f, 0.42f, 0.68f)
        val pulse = 0.75f + 0.25f * sin(timeMs * 0.005f)
        barWidths.forEachIndexed { idx, wFrac ->
            val ly = inner.top + inner.height() * (0.18f + idx * 0.20f)
            fill.color = if (idx == 0) {
                accentColor
            } else {
                Color.argb((alphaInt * 0.65f * pulse).roundToInt().coerceIn(40, 255), 148, 163, 184)
            }
            canvas.drawRoundRect(
                RectF(inner.left + inner.width() * 0.08f, ly, inner.left + inner.width() * (0.08f + wFrac), ly + lineH),
                4f, 4f, fill,
            )
        }

        // Power LED dot
        fill.color = Color.argb(alphaInt, 34, 197, 94)
        canvas.drawCircle(screenRect.centerX(), screenRect.bottom - pad * 0.65f, max(2.5f, unit * 0.022f), fill)
    }

    private fun drawRedXMarkProp(
        canvas: Canvas,
        unit: Float,
        accentColor: Int,
        alphaInt: Int,
        timeMs: Long,
        fill: Paint,
        ink: Paint,
    ) {
        val pulse = 0.94f + 0.06f * sin(timeMs * 0.010f)
        val r = unit * 0.48f * pulse

        // Outer crimson halo glow
        fill.shader = RadialGradient(
            0f, 0f, r * 1.45f,
            intArrayOf(
                Color.argb((alphaInt * 0.55f).roundToInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
                Color.argb(0, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
            ),
            floatArrayOf(0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(0f, 0f, r * 1.45f, fill)
        fill.shader = null

        // Main circular error badge
        fill.color = accentColor
        canvas.drawCircle(0f, 0f, r, fill)
        canvas.drawCircle(0f, 0f, r, ink)

        // Crisp white ring + bold X cross
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb((alphaInt * 0.85f).roundToInt(), 255, 255, 255)
            strokeWidth = max(2.5f, unit * 0.032f)
        }
        canvas.drawCircle(0f, 0f, r * 0.84f, ringPaint)

        val xPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(alphaInt, 255, 255, 255)
            strokeWidth = max(5f, unit * 0.135f)
            strokeCap = Paint.Cap.ROUND
        }
        val arm = r * 0.44f
        canvas.drawLine(-arm, -arm, arm, arm, xPaint)
        canvas.drawLine(arm, -arm, -arm, arm, xPaint)
    }

    private fun drawFileWindowProp(
        canvas: Canvas,
        unit: Float,
        accentColor: Int,
        alphaInt: Int,
        timeMs: Long,
        fill: Paint,
        ink: Paint,
    ) {
        val winW = unit * 1.24f
        val winH = unit * 0.86f
        val rect = RectF(-winW / 2f, -winH / 2f, winW / 2f, winH / 2f)

        // Drop shadow
        fill.color = Color.argb((alphaInt * 0.35f).roundToInt(), 0, 0, 0)
        canvas.drawRoundRect(RectF(rect.left + 6f, rect.top + 8f, rect.right + 6f, rect.bottom + 8f), 12f, 12f, fill)

        // Window body
        fill.color = Color.argb(alphaInt, 241, 245, 249)
        canvas.drawRoundRect(rect, 12f, 12f, fill)

        // Top title bar
        val titleH = winH * 0.24f
        val titleRect = RectF(rect.left, rect.top, rect.right, rect.top + titleH)
        fill.color = accentColor
        canvas.drawRoundRect(titleRect, 12f, 12f, fill)
        canvas.drawRect(rect.left, rect.top + titleH * 0.5f, rect.right, rect.top + titleH, fill)

        // Traffic-light window control dots
        val dotR = max(3f, unit * 0.032f)
        val dotY = rect.top + titleH * 0.5f
        val dotCols = intArrayOf(0xFFEF4444.toInt(), 0xFFF59E0B.toInt(), 0xFF22C55E.toInt())
        dotCols.forEachIndexed { idx, col ->
            fill.color = Color.argb(alphaInt, Color.red(col), Color.green(col), Color.blue(col))
            canvas.drawCircle(rect.left + unit * (0.12f + idx * 0.095f), dotY, dotR, fill)
        }

        // Title label
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alphaInt, 255, 255, 255)
            textSize = max(9f, unit * 0.11f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("FILES", rect.left + unit * 0.44f, dotY + titlePaint.textSize * 0.35f, titlePaint)

        // Left mini sidebar
        val sideW = winW * 0.25f
        fill.color = Color.argb(alphaInt, 226, 232, 240)
        canvas.drawRect(rect.left + 2f, rect.top + titleH, rect.left + sideW, rect.bottom - 2f, fill)

        // Folder + file rows on right pane
        val contentLeft = rect.left + sideW + unit * 0.07f
        val rowY0 = rect.top + titleH + unit * 0.10f
        for (i in 0..2) {
            val ry = rowY0 + i * unit * 0.17f
            // Yellow folder / document icon
            fill.color = if (i == 0) Color.argb(alphaInt, 245, 158, 11) else Color.argb(alphaInt, 59, 130, 246)
            val iconRect = RectF(contentLeft, ry, contentLeft + unit * 0.13f, ry + unit * 0.11f)
            canvas.drawRoundRect(iconRect, 3f, 3f, fill)

            // File name bar
            fill.color = Color.argb(alphaInt, 100, 116, 139)
            val barW = unit * (0.52f - i * 0.08f)
            canvas.drawRoundRect(
                RectF(iconRect.right + unit * 0.06f, ry + unit * 0.025f, iconRect.right + unit * 0.06f + barW, ry + unit * 0.085f),
                4f, 4f, fill,
            )
        }

        // Subtle scan progress bar at bottom of window
        val prog = ((timeMs % 2400L) / 2400f).coerceIn(0.15f, 1f)
        fill.color = Color.argb(alphaInt, 203, 213, 225)
        val track = RectF(contentLeft, rect.bottom - unit * 0.11f, rect.right - unit * 0.08f, rect.bottom - unit * 0.055f)
        canvas.drawRoundRect(track, 4f, 4f, fill)
        fill.color = accentColor
        canvas.drawRoundRect(RectF(track.left, track.top, track.left + track.width() * prog, track.bottom), 4f, 4f, fill)

        canvas.drawRoundRect(rect, 12f, 12f, ink)
    }

    private fun drawCheckMarkProp(
        canvas: Canvas,
        unit: Float,
        accentColor: Int,
        alphaInt: Int,
        timeMs: Long,
        fill: Paint,
        ink: Paint,
    ) {
        val pulse = 0.95f + 0.05f * sin(timeMs * 0.008f)
        val r = unit * 0.46f * pulse

        fill.color = accentColor
        canvas.drawCircle(0f, 0f, r, fill)
        canvas.drawCircle(0f, 0f, r, ink)

        val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(alphaInt, 255, 255, 255)
            strokeWidth = max(5f, unit * 0.125f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val path = Path().apply {
            moveTo(-r * 0.42f, r * 0.02f)
            lineTo(-r * 0.10f, r * 0.34f)
            lineTo(r * 0.44f, -r * 0.28f)
        }
        canvas.drawPath(path, checkPaint)
    }

    private fun drawAlertPopupProp(
        canvas: Canvas,
        unit: Float,
        accentColor: Int,
        alphaInt: Int,
        timeMs: Long,
        fill: Paint,
        ink: Paint,
    ) {
        val w = unit * 1.18f
        val h = unit * 0.72f
        val rect = RectF(-w / 2f, -h / 2f, w / 2f, h / 2f)

        fill.color = Color.argb(alphaInt, 18, 24, 38)
        canvas.drawRoundRect(rect, 12f, 12f, fill)

        // Amber header strip
        val hdr = RectF(rect.left, rect.top, rect.right, rect.top + h * 0.28f)
        fill.color = accentColor
        canvas.drawRoundRect(hdr, 12f, 12f, fill)
        canvas.drawRect(rect.left, rect.top + h * 0.14f, rect.right, rect.top + h * 0.28f, fill)

        // Warning triangle on left
        val tri = Path().apply {
            val cx = rect.left + w * 0.22f
            val cy = rect.centerY() + h * 0.10f
            val tr = unit * 0.18f
            moveTo(cx, cy - tr)
            lineTo(cx + tr, cy + tr * 0.78f)
            lineTo(cx - tr, cy + tr * 0.78f)
            close()
        }
        fill.color = accentColor
        canvas.drawPath(tri, fill)
        canvas.drawPath(tri, ink)

        // Alert text bars
        val textLeft = rect.left + w * 0.42f
        fill.color = Color.argb(alphaInt, 248, 250, 252)
        canvas.drawRoundRect(RectF(textLeft, rect.top + h * 0.44f, rect.right - w * 0.10f, rect.top + h * 0.56f), 4f, 4f, fill)
        fill.color = Color.argb((alphaInt * 0.72f).roundToInt(), 148, 163, 184)
        canvas.drawRoundRect(RectF(textLeft, rect.top + h * 0.64f, rect.right - w * 0.24f, rect.top + h * 0.74f), 4f, 4f, fill)

        val borderPaint = Paint(ink).apply {
            color = accentColor
            strokeWidth = max(2.6f, unit * 0.036f)
        }
        canvas.drawRoundRect(rect, 12f, 12f, borderPaint)
    }

    private fun drawArrowPointerProp(
        canvas: Canvas,
        unit: Float,
        accentColor: Int,
        alphaInt: Int,
        fill: Paint,
        ink: Paint,
    ) {
        val arrow = Path().apply {
            moveTo(-unit * 0.52f, -unit * 0.14f)
            lineTo(unit * 0.08f, -unit * 0.14f)
            lineTo(unit * 0.08f, -unit * 0.36f)
            lineTo(unit * 0.56f, 0f)
            lineTo(unit * 0.08f, unit * 0.36f)
            lineTo(unit * 0.08f, unit * 0.14f)
            lineTo(-unit * 0.52f, unit * 0.14f)
            close()
        }
        fill.color = Color.argb(alphaInt, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        canvas.drawPath(arrow, fill)
        canvas.drawPath(arrow, ink)
    }

    private fun drawChatCardProp(
        canvas: Canvas,
        unit: Float,
        accentColor: Int,
        alphaInt: Int,
        timeMs: Long,
        fill: Paint,
        ink: Paint,
    ) {
        val w = unit * 1.18f
        val h = unit * 0.78f
        val rect = RectF(-w / 2f, -h / 2f, w / 2f, h / 2f)

        fill.color = Color.argb(alphaInt, 20, 26, 40)
        canvas.drawRoundRect(rect, 14f, 14f, fill)
        canvas.drawRoundRect(rect, 14f, 14f, ink)

        // Incoming bubble
        fill.color = Color.argb(alphaInt, 51, 65, 85)
        canvas.drawRoundRect(
            RectF(rect.left + w * 0.10f, rect.top + h * 0.14f, rect.left + w * 0.68f, rect.top + h * 0.38f),
            10f, 10f, fill,
        )
        // Outgoing accent bubble
        fill.color = accentColor
        canvas.drawRoundRect(
            RectF(rect.left + w * 0.32f, rect.top + h * 0.48f, rect.right - w * 0.10f, rect.top + h * 0.72f),
            10f, 10f, fill,
        )
        // Animated typing dots
        val activeDot = ((timeMs / 280L) % 3L).toInt()
        for (i in 0..2) {
            fill.color = Color.argb(if (i == activeDot) alphaInt else (alphaInt * 0.45f).roundToInt(), 255, 255, 255)
            canvas.drawCircle(rect.left + w * (0.18f + i * 0.08f), rect.bottom - h * 0.12f, max(2.5f, unit * 0.028f), fill)
        }
    }
}
