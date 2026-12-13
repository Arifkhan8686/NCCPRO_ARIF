package com.example.media.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.data.model.StudioFont
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class OutroBackgroundStyle(
    val id: String,
    val label: String,
    val topColor: Int,
    val bottomColor: Int,
    val goldGlowColor: Int,
    val blueGlowColor: Int,
) {
    DEEP_NAVY_CINEMA(
        id = "deep_navy_cinema",
        label = "Deep Navy Cinema",
        topColor = 0xFF050A18.toInt(),
        bottomColor = 0xFF0E1D3B.toInt(),
        goldGlowColor = 0xFFF5C542.toInt(),
        blueGlowColor = 0xFF2979FF.toInt(),
    ),
    MIDNIGHT_ROYAL(
        id = "midnight_royal",
        label = "Midnight Royal",
        topColor = 0xFF070C1F.toInt(),
        bottomColor = 0xFF142A57.toInt(),
        goldGlowColor = 0xFFFFD166.toInt(),
        blueGlowColor = 0xFF38BDF8.toInt(),
    ),
    OBSIDIAN_GOLD(
        id = "obsidian_gold",
        label = "Obsidian Gold",
        topColor = 0xFF060911.toInt(),
        bottomColor = 0xFF151C2F.toInt(),
        goldGlowColor = 0xFFF5C542.toInt(),
        blueGlowColor = 0xFF1E40AF.toInt(),
    ),
    ELECTRIC_HORIZON(
        id = "electric_horizon",
        label = "Electric Horizon",
        topColor = 0xFF040814.toInt(),
        bottomColor = 0xFF0A2249.toInt(),
        goldGlowColor = 0xFFEAB308.toInt(),
        blueGlowColor = 0xFF00E5FF.toInt(),
    );

    companion object {
        fun fromId(id: String): OutroBackgroundStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEEP_NAVY_CINEMA
    }
}

enum class OutroAnimationStyle(
    val id: String,
    val label: String,
) {
    CINEMATIC_REVEAL("cinematic_reveal", "Cinematic Reveal"),
    GOLD_SHIMMER_SLIDE("gold_shimmer_slide", "Gold Shimmer"),
    SPOTLIGHT_ZOOM("spotlight_zoom", "Spotlight Zoom"),
    ELEGANT_FADE("elegant_fade", "Elegant Fade");

    companion object {
        fun fromId(id: String): OutroAnimationStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CINEMATIC_REVEAL
    }
}

data class OutroConfig(
    val enabled: Boolean = DEFAULT_ENABLED,
    val durationSeconds: Int = DEFAULT_DURATION_SECONDS,
    val primaryText: String = DEFAULT_PRIMARY_TEXT,
    val subtitleText: String = DEFAULT_SUBTITLE_TEXT,
    val backgroundStyle: OutroBackgroundStyle = OutroBackgroundStyle.DEEP_NAVY_CINEMA,
    val animationStyle: OutroAnimationStyle = OutroAnimationStyle.CINEMATIC_REVEAL,
) {
    /** Mandatory 3-second outro locked at the end of every exported video. */
    val sanitizedDurationSeconds: Int
        get() = MANDATORY_DURATION_SECONDS

    val durationMs: Long
        get() = MANDATORY_DURATION_MS

    val isMandatoryActive: Boolean
        get() = true

    val resolvedPrimaryText: String
        get() = primaryText.trim().ifEmpty { DEFAULT_PRIMARY_TEXT }

    val resolvedSubtitleText: String
        get() = subtitleText.trim().ifEmpty { DEFAULT_SUBTITLE_TEXT }

    fun enforced(): OutroConfig = copy(
        enabled = true,
        durationSeconds = MANDATORY_DURATION_SECONDS,
    )

    companion object {
        const val DEFAULT_ENABLED: Boolean = true
        const val MANDATORY_DURATION_SECONDS: Int = 3
        const val MANDATORY_DURATION_MS: Long = 3_000L
        const val DEFAULT_DURATION_SECONDS: Int = MANDATORY_DURATION_SECONDS
        const val DEFAULT_PRIMARY_TEXT: String = "NCC PRO"
        const val DEFAULT_SUBTITLE_TEXT: String = "ARIF SKP"
        val ALLOWED_DURATIONS_SECONDS: List<Int> = listOf(MANDATORY_DURATION_SECONDS)

        fun defaultConfig(): OutroConfig = OutroConfig(
            enabled = true,
            durationSeconds = MANDATORY_DURATION_SECONDS,
        )
    }
}

/**
 * Shared deterministic frame painter for the NCC PRO automatic branded outro.
 * Used identically by both the interactive Compose live preview AND the Media3 OpenGL
 * export pipeline so previewed branding matches exported MP4 output pixel-for-pixel.
 */
object OutroFramePainter {

    fun drawFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        progress: Float,
        config: OutroConfig,
        primaryTypeface: Typeface? = null,
        subtitleTypeface: Typeface? = null,
    ) {
        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)
        val p = progress.coerceIn(0f, 1f)
        val bg = config.backgroundStyle

        // Master smooth fade-in (0..0.22) and fade-out (0.78..1.0)
        val fadeIn = (p / 0.22f).coerceIn(0f, 1f)
        val fadeInEased = 1f - (1f - fadeIn) * (1f - fadeIn) * (1f - fadeIn)
        val fadeOut = ((1f - p) / 0.22f).coerceIn(0f, 1f)
        val fadeOutEased = fadeOut * fadeOut * (3f - 2f * fadeOut)
        val masterAlpha = (min(fadeInEased, fadeOutEased)).coerceIn(0f, 1f)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Premium Dark Navy Vertical Gradient Background
        paint.shader = LinearGradient(
            0f,
            0f,
            w * 0.35f,
            h,
            intArrayOf(bg.topColor, bg.bottomColor, bg.topColor),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // 2. Cinematic Electric Blue & Metallic Gold Ambient Lighting Orbs
        val lightSweep = sin(p * PI).toFloat().coerceIn(0f, 1f)
        val orbAlpha = (masterAlpha * (0.62f + 0.38f * lightSweep)).coerceIn(0f, 1f)

        // Electric blue upper-left / drifting studio light
        val blueCx = w * (0.24f + 0.14f * p)
        val blueCy = h * (0.30f + 0.06f * sin(p * PI).toFloat())
        paint.shader = RadialGradient(
            blueCx,
            blueCy,
            max(w, h) * 0.62f,
            intArrayOf(
                withAlpha(bg.blueGlowColor, (125 * orbAlpha).roundToInt()),
                withAlpha(bg.blueGlowColor, (32 * orbAlpha).roundToInt()),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)

        // Metallic gold lower-right / warm studio rim light
        val goldCx = w * (0.76f - 0.14f * p)
        val goldCy = h * (0.70f - 0.05f * sin(p * PI).toFloat())
        paint.shader = RadialGradient(
            goldCx,
            goldCy,
            max(w, h) * 0.58f,
            intArrayOf(
                withAlpha(bg.goldGlowColor, (120 * orbAlpha).roundToInt()),
                withAlpha(bg.goldGlowColor, (28 * orbAlpha).roundToInt()),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Subtle dark cinema edge vignette
        paint.shader = RadialGradient(
            w * 0.5f,
            h * 0.5f,
            max(w, h) * 0.78f,
            intArrayOf(Color.TRANSPARENT, Color.argb(150, 2, 5, 14)),
            floatArrayOf(0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // 3. Animation transforms
        val entryT = (p / 0.34f).coerceIn(0f, 1f)
        val entryEased = 1f - (1f - entryT) * (1f - entryT) * (1f - entryT)
        val subEntryT = ((p - 0.10f) / 0.32f).coerceIn(0f, 1f)
        val subEntryEased = 1f - (1f - subEntryT) * (1f - subEntryT) * (1f - subEntryT)

        val titleScale: Float
        val titleOffsetY: Float
        val subOffsetY: Float
        val letterSpacingExtra: Float
        when (config.animationStyle) {
            OutroAnimationStyle.CINEMATIC_REVEAL -> {
                titleScale = 0.86f + 0.14f * entryEased + 0.03f * p
                titleOffsetY = (1f - entryEased) * h * 0.03f
                subOffsetY = (1f - subEntryEased) * h * 0.035f
                letterSpacingExtra = 0.08f + 0.05f * p
            }
            OutroAnimationStyle.GOLD_SHIMMER_SLIDE -> {
                titleScale = 0.96f + 0.04f * entryEased
                titleOffsetY = (1f - entryEased) * h * 0.08f
                subOffsetY = (1f - subEntryEased) * h * 0.09f
                letterSpacingExtra = 0.10f
            }
            OutroAnimationStyle.SPOTLIGHT_ZOOM -> {
                titleScale = 1.24f - 0.24f * entryEased + 0.04f * p
                titleOffsetY = 0f
                subOffsetY = (1f - subEntryEased) * h * 0.02f
                letterSpacingExtra = 0.06f + 0.04f * entryEased
            }
            OutroAnimationStyle.ELEGANT_FADE -> {
                titleScale = 1f
                titleOffsetY = 0f
                subOffsetY = 0f
                letterSpacingExtra = 0.05f + 0.08f * p
            }
        }

        // 4. Center Emblem Halo & Framing Accent Lines
        val minDim = min(w, h)
        val centerX = w * 0.5f
        val centerY = h * 0.49f

        // Subtle golden-blue central glow behind title
        paint.shader = RadialGradient(
            centerX,
            centerY,
            minDim * 0.48f,
            intArrayOf(
                withAlpha(bg.blueGlowColor, (64 * masterAlpha).roundToInt()),
                withAlpha(bg.goldGlowColor, (26 * masterAlpha).roundToInt()),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(centerX, centerY, minDim * 0.48f, paint)
        paint.shader = null

        // 5. Large Bold Primary Branding Text ("NCC PRO")
        val primaryText = config.resolvedPrimaryText
        val subtitleText = config.resolvedSubtitleText

        val primaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = primaryTypeface ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            letterSpacing = letterSpacingExtra
            // Fit safely inside narrow portrait or wide landscape frames
            var sizePx = minDim * 0.165f
            textSize = sizePx
            val measured = measureText(primaryText)
            val maxAllowedWidth = w * 0.82f
            if (measured > maxAllowedWidth && measured > 1f) {
                sizePx *= (maxAllowedWidth / measured)
                textSize = sizePx
            }
        }

        val primaryAlpha = (255 * masterAlpha * entryEased.coerceAtLeast(0.15f)).roundToInt().coerceIn(0, 255)
        val titleY = centerY - minDim * 0.025f + titleOffsetY

        canvas.save()
        canvas.translate(centerX, titleY)
        canvas.scale(titleScale, titleScale)

        // Metallic White-to-Gold gradient shimmer across primary title
        val shimmerShift = -w * 0.4f + w * 0.8f * p
        primaryPaint.shader = LinearGradient(
            shimmerShift - minDim * 0.35f,
            -primaryPaint.textSize,
            shimmerShift + minDim * 0.35f,
            primaryPaint.textSize * 0.35f,
            intArrayOf(
                withAlpha(0xFFFFFFFF.toInt(), primaryAlpha),
                withAlpha(bg.goldGlowColor, primaryAlpha),
                withAlpha(0xFFEAF2FF.toInt(), primaryAlpha),
            ),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP,
        )
        primaryPaint.setShadowLayer(
            minDim * 0.035f,
            0f,
            minDim * 0.008f,
            withAlpha(bg.blueGlowColor, (165 * masterAlpha).roundToInt()),
        )
        canvas.drawText(primaryText, 0f, 0f, primaryPaint)
        canvas.restore()

        // 6. Expanding Golden-Blue Cinema Divider Bar
        val lineHalfWidth = minDim * 0.24f * entryEased
        val lineY = centerY + minDim * 0.042f
        val barRect = RectF(
            centerX - lineHalfWidth,
            lineY - max(1.5f, minDim * 0.004f),
            centerX + lineHalfWidth,
            lineY + max(1.5f, minDim * 0.004f),
        )
        paint.shader = LinearGradient(
            barRect.left,
            lineY,
            barRect.right,
            lineY,
            intArrayOf(
                Color.TRANSPARENT,
                withAlpha(bg.blueGlowColor, (230 * masterAlpha).roundToInt()),
                withAlpha(bg.goldGlowColor, (255 * masterAlpha).roundToInt()),
                withAlpha(bg.blueGlowColor, (230 * masterAlpha).roundToInt()),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(barRect, 4f, 4f, paint)
        paint.shader = null

        // 7. Subtitle Branding Directly Underneath ("ARIF SKP")
        val subAlpha = (255 * masterAlpha * subEntryEased).roundToInt().coerceIn(0, 255)
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = subtitleTypeface ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.24f
            var subSizePx = minDim * 0.068f
            textSize = subSizePx
            val measured = measureText(subtitleText)
            val maxAllowed = w * 0.78f
            if (measured > maxAllowed && measured > 1f) {
                subSizePx *= (maxAllowed / measured)
                textSize = subSizePx
            }
            color = withAlpha(bg.goldGlowColor, subAlpha)
            setShadowLayer(
                minDim * 0.02f,
                0f,
                minDim * 0.005f,
                withAlpha(0xFF000000.toInt(), (180 * masterAlpha).roundToInt()),
            )
        }
        val subtitleY = lineY + subtitlePaint.textSize * 1.45f + subOffsetY
        canvas.drawText(subtitleText, centerX, subtitleY, subtitlePaint)

        // 8. Final Black Fade Curtain (guarantees crisp fade-in from black & fade-out to black)
        val curtainAlpha = ((1f - masterAlpha) * 255f).roundToInt().coerceIn(0, 255)
        if (curtainAlpha > 2) {
            paint.shader = null
            paint.color = Color.argb(curtainAlpha, 3, 6, 15)
            canvas.drawRect(0f, 0f, w, h, paint)
        }
    }

    /**
     * Generates a cached, aspect-matched, even-dimension solid dark-navy PNG used as the
     * Media3 image carrier for the mandatory 3s outro segment so GPU frame processing and
     * hardware MediaCodec surfaces never rescale from a mismatched tiny square bitmap.
     */
    fun ensureOutroCarrierPng(
        context: Context,
        style: OutroBackgroundStyle,
        targetWidth: Int = 720,
        targetHeight: Int = 1280,
    ): File {
        val longEdge = max(targetWidth, targetHeight).coerceAtLeast(256)
        val scale = if (longEdge > 1080) 1080f / longEdge.toFloat() else 1f
        val evenW = (((targetWidth * scale).roundToInt() / 2) * 2).coerceAtLeast(256)
        val evenH = (((targetHeight * scale).roundToInt() / 2) * 2).coerceAtLeast(256)

        val dir = File(context.cacheDir, "outro_carriers").apply { if (!exists()) mkdirs() }
        val file = File(dir, "outro_carrier_${style.id}_${evenW}x${evenH}.png")
        if (file.exists() && file.length() > 128L) return file
        val bmp = Bitmap.createBitmap(evenW, evenH, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(style.topColor)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
        bmp.recycle()
        return file
    }

    fun loadPrimaryTypeface(context: Context): Typeface? =
        runCatching { ResourcesCompat.getFont(context, StudioFont.SPACE_GROTESK.fontRes) }.getOrNull()

    fun loadSubtitleTypeface(context: Context): Typeface? =
        runCatching { ResourcesCompat.getFont(context, StudioFont.PLUS_JAKARTA.fontRes) }.getOrNull()

    private fun withAlpha(colorInt: Int, alpha: Int): Int {
        val clamped = alpha.coerceIn(0, 255)
        return Color.argb(clamped, Color.red(colorInt), Color.green(colorInt), Color.blue(colorInt))
    }
}
