package com.example.ui.workspace.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.StudioFont
import com.example.data.model.StudioTextPresets
import com.example.data.model.TextAnimationType
import com.example.data.model.TextStyleConfig
import com.example.ui.theme.NavyVoid
import kotlin.math.PI
import kotlin.math.sin

private data class LayerMotionFrame(
    val alpha: Float = 1f,
    val scale: Float = 1f,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
    val revealFraction: Float = 1f,
)

private fun computeMotionFrame(
    animation: TextAnimationType,
    elapsedMs: Long,
    durationMs: Long,
): LayerMotionFrame {
    val safeDur = durationMs.coerceAtLeast(350L)
    val inDur = minOf(420L, safeDur / 3L).coerceAtLeast(120L)
    val outDur = minOf(220L, safeDur / 5L).coerceAtLeast(80L)
    val pIn = (elapsedMs.toFloat() / inDur.toFloat()).coerceIn(0f, 1f)
    val remaining = (safeDur - elapsedMs).coerceAtLeast(0L)
    val pOut = (remaining.toFloat() / outDur.toFloat()).coerceIn(0f, 1f)
    val easeOut = 1f - (1f - pIn) * (1f - pIn) * (1f - pIn)

    return when (animation) {
        TextAnimationType.NONE -> LayerMotionFrame()
        TextAnimationType.FADE_IN -> LayerMotionFrame(
            alpha = minOf(pIn, pOut),
        )
        TextAnimationType.POP_BOUNCE -> {
            val bounceScale = if (pIn < 0.7f) {
                0.35f + (pIn / 0.7f) * 0.80f
            } else {
                1.15f - ((pIn - 0.7f) / 0.3f) * 0.15f
            }
            LayerMotionFrame(alpha = minOf(pIn * 2f, 1f) * pOut, scale = bounceScale)
        }
        TextAnimationType.SLIDE_UP -> LayerMotionFrame(
            alpha = minOf(pIn * 1.4f, 1f) * pOut,
            offsetYFraction = (1f - easeOut) * 0.35f,
        )
        TextAnimationType.SLIDE_LEFT -> LayerMotionFrame(
            alpha = minOf(pIn * 1.4f, 1f) * pOut,
            offsetXFraction = (1f - easeOut) * 0.45f,
        )
        TextAnimationType.TYPEWRITER -> {
            val typeDur = (safeDur * 0.65f).coerceAtLeast(350f)
            val reveal = (elapsedMs.toFloat() / typeDur).coerceIn(0.05f, 1f)
            LayerMotionFrame(alpha = pOut, revealFraction = reveal)
        }
        TextAnimationType.ZOOM_IN -> LayerMotionFrame(
            alpha = minOf(pIn * 1.5f, 1f) * pOut,
            scale = 0.55f + 0.45f * easeOut,
        )
        TextAnimationType.GLOW_PULSE -> {
            val pulse = 1f + 0.06f * sin((elapsedMs / 1000f) * 2f * PI.toFloat() * 1.6f)
            LayerMotionFrame(alpha = minOf(pIn * 1.5f, 1f) * pOut, scale = pulse)
        }
    }
}

@Composable
fun BoxScope.StyledAnimatedTextLayer(
    item: TimelineTrackItemEntity,
    playheadMs: Long,
) {
    val elapsed = (playheadMs - item.startMs).coerceAtLeast(0L)
    val animation = TextAnimationType.fromId(item.animationType)
    val motion = computeMotionFrame(animation, elapsed, item.durationMs)
    val fontFamily = remember(item.fontId) { StudioFont.fromId(item.fontId).toFontFamily() }

    val displayedText = if (animation == TextAnimationType.TYPEWRITER) {
        val count = (item.content.length * motion.revealFraction).toInt().coerceIn(1, item.content.length.coerceAtLeast(1))
        item.content.take(count)
    } else {
        item.content
    }

    val biasX = ((item.posX * 2f) - 1f).coerceIn(-0.88f, 0.88f)
    val biasY = ((item.posY * 2f) - 1f).coerceIn(-0.88f, 0.88f)

    Box(
        modifier = Modifier
            .align(BiasAlignment(biasX, biasY))
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .graphicsLayer {
                alpha = motion.alpha.coerceIn(0f, 1f)
                scaleX = motion.scale
                scaleY = motion.scale
                rotationZ = item.rotationDegrees
                translationX = motion.offsetXFraction * size.width
                translationY = motion.offsetYFraction * size.height
            },
        contentAlignment = Alignment.Center,
    ) {
        StyledTextCore(
            text = displayedText,
            fontFamily = fontFamily,
            fontSizeSp = (item.fontSizeSp * 0.72f).coerceIn(10f, 32f),
            textColor = StudioTextPresets.argbToColor(item.textColorArgb),
            strokeColor = StudioTextPresets.argbToColor(item.strokeColorArgb),
            strokeWidth = item.strokeWidth,
            shadowEnabled = item.shadowEnabled,
            bgColor = StudioTextPresets.argbToColor(item.bgColorArgb),
            bgAlpha = item.bgAlpha,
        )
    }
}

@Composable
fun BoxScope.StyledAnimatedStickerLayer(
    item: TimelineTrackItemEntity,
    playheadMs: Long,
) {
    val elapsed = (playheadMs - item.startMs).coerceAtLeast(0L)
    val animation = TextAnimationType.fromId(item.animationType)
    val motion = computeMotionFrame(animation, elapsed, item.durationMs)
    val accent = StudioTextPresets.argbToColor(item.textColorArgb)
    val biasX = ((item.posX * 2f) - 1f).coerceIn(-0.88f, 0.88f)
    val biasY = ((item.posY * 2f) - 1f).coerceIn(-0.88f, 0.88f)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = NavyVoid.copy(alpha = 0.82f),
        border = BorderStroke(1.2.dp, accent),
        modifier = Modifier
            .align(BiasAlignment(biasX, biasY))
            .padding(6.dp)
            .graphicsLayer {
                alpha = motion.alpha.coerceIn(0f, 1f)
                scaleX = (item.scale * motion.scale).coerceIn(0.3f, 2.8f)
                scaleY = (item.scale * motion.scale).coerceIn(0.3f, 2.8f)
                rotationZ = item.rotationDegrees
                translationX = motion.offsetXFraction * size.width
                translationY = motion.offsetYFraction * size.height
            },
    ) {
        Text(
            text = item.content,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
        )
    }
}

@Composable
fun StyledTextCore(
    text: String,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    fontSizeSp: Float,
    textColor: Color,
    strokeColor: Color,
    strokeWidth: Float,
    shadowEnabled: Boolean,
    bgColor: Color,
    bgAlpha: Float,
    modifier: Modifier = Modifier,
) {
    val boxModifier = if (bgAlpha > 0.02f) {
        modifier
            .background(bgColor.copy(alpha = bgAlpha.coerceIn(0f, 1f)), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    } else {
        modifier.padding(horizontal = 6.dp, vertical = 2.dp)
    }

    val shadow = if (shadowEnabled) {
        Shadow(
            color = Color.Black.copy(alpha = 0.85f),
            offset = Offset(2f, 3f),
            blurRadius = 7f,
        )
    } else null

    Box(modifier = boxModifier, contentAlignment = Alignment.Center) {
        if (strokeWidth > 0.4f) {
            Text(
                text = text,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = fontFamily,
                    fontSize = fontSizeSp.sp,
                    fontWeight = FontWeight.Bold,
                    color = strokeColor,
                    drawStyle = Stroke(
                        width = strokeWidth * 2f,
                        join = StrokeJoin.Round,
                    ),
                    shadow = shadow,
                ),
            )
        }
        Text(
            text = text,
            textAlign = TextAlign.Center,
            style = TextStyle(
                fontFamily = fontFamily,
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                shadow = if (strokeWidth <= 0.4f) shadow else null,
            ),
        )
    }
}

@Composable
fun TextStylePreviewBox(
    style: TextStyleConfig,
    modifier: Modifier = Modifier,
) {
    val fontFamily = remember(style.fontId) { StudioFont.fromId(style.fontId).toFontFamily() }
    Box(
        modifier = modifier
            .background(Color(0xFF0A1020), RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        StyledTextCore(
            text = style.text.ifBlank { "NCC PRO STUDIO" },
            fontFamily = fontFamily,
            fontSizeSp = style.fontSizeSp.coerceIn(13f, 34f),
            textColor = StudioTextPresets.argbToColor(style.textColorArgb),
            strokeColor = StudioTextPresets.argbToColor(style.strokeColorArgb),
            strokeWidth = style.strokeWidth,
            shadowEnabled = style.shadowEnabled,
            bgColor = StudioTextPresets.argbToColor(style.bgColorArgb),
            bgAlpha = style.bgAlpha,
        )
    }
}
