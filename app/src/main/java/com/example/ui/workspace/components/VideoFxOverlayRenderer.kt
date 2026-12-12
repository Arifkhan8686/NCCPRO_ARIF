package com.example.ui.workspace.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StudioEffectsCatalog
import com.example.data.model.TransitionType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

data class Stage3dMotion(
    val rotationX: Float = 0f,
    val rotationY: Float = 0f,
    val rotationZ: Float = 0f,
    val scaleBoost: Float = 1f,
    val jitterXFraction: Float = 0f,
)

/**
 * Computes real-time 3D perspective & glitch micro-motion transforms driven by playhead time.
 */
fun computeEffect3dMotion(
    effectId: String,
    effectIntensity: Float,
    playheadMs: Long,
): Stage3dMotion {
    val amt = effectIntensity.coerceIn(0f, 1f)
    if (effectId == "none" || amt <= 0.01f) return Stage3dMotion()
    val tSec = playheadMs / 1000f

    return when (effectId) {
        "3d_orbit" -> Stage3dMotion(
            rotationX = sin(tSec * 1.9f) * 14f * amt,
            rotationY = sin(tSec * 1.3f + 0.8f) * 18f * amt,
            scaleBoost = 1f + 0.06f * amt,
        )
        "3d_cube_swing" -> Stage3dMotion(
            rotationY = sin(tSec * 2.2f) * 28f * amt,
            rotationZ = sin(tSec * 1.1f) * 4f * amt,
            scaleBoost = 0.94f + 0.06f * (1f - amt * 0.5f),
        )
        "glitch_rgb" -> {
            val pulse = sin(tSec * 24f)
            val jitter = if (abs(pulse) > 0.72f) pulse * 0.04f * amt else 0f
            Stage3dMotion(jitterXFraction = jitter, scaleBoost = 1f + abs(jitter) * 0.6f)
        }
        "glitch_signal" -> {
            val jitter = if (((playheadMs / 90L) % 5L) == 0L) 0.03f * amt else 0f
            Stage3dMotion(jitterXFraction = jitter)
        }
        else -> Stage3dMotion()
    }
}

/**
 * Renders live visual overlays for Cinematic Filter Vignettes, Glitch RGB/Signal tears,
 * VHS CRT Scanlines & Tracking Bars, Blur Dream/Focus halos, 3D specular sheen, AI Neon/Portrait glow,
 * and Transition Flash/Glitch overlays directly on the preview stage.
 */
@Composable
fun BoxScope.VideoFxOverlayLayer(
    filterId: String,
    filterIntensity: Float,
    effectId: String,
    effectIntensity: Float,
    playheadMs: Long,
    activeTransition: TransitionType,
    transitionProgress: Float,
) {
    val filter = StudioEffectsCatalog.filterById(filterId)
    val fAmt = if (filter.id == "none") 0f else filterIntensity.coerceIn(0f, 1f)
    val eAmt = if (effectId == "none") 0f else effectIntensity.coerceIn(0f, 1f)
    val tSec = playheadMs / 1000f

    // 1. Filter Vignette (Teal & Orange, Noir, Kodak 2383, Moody Emerald, etc.)
    if (filter.vignetteStrength * fAmt > 0.02f) {
        val vAlpha = (filter.vignetteStrength * fAmt).coerceIn(0f, 0.72f)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = vAlpha)),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = maxOf(size.width, size.height) * 0.72f,
                )
            )
        }
    }

    // 2. Active Video Effects (Glitch, VHS, Blur Focus/Dream, 3D Sheen, AI FX)
    if (eAmt > 0.01f) {
        when (effectId) {
            "glitch_rgb" -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val phase = ((playheadMs / 75L) % 7L).toInt()
                    val sliceY1 = size.height * (0.14f + phase * 0.09f)
                    val sliceY2 = size.height * (0.68f - phase * 0.06f)
                    val sliceH = size.height * (0.045f + 0.04f * eAmt)
                    // Chromatic cyan & crimson split bands
                    drawRect(
                        color = Color(0xFF00E5FF).copy(alpha = 0.24f * eAmt),
                        topLeft = Offset(0f, sliceY1),
                        size = Size(size.width, sliceH),
                    )
                    drawRect(
                        color = Color(0xFFFF2A6D).copy(alpha = 0.26f * eAmt),
                        topLeft = Offset(0f, sliceY2),
                        size = Size(size.width, sliceH * 0.85f),
                    )
                    // Subtle scan lines
                    var y = 0f
                    while (y < size.height) {
                        drawLine(
                            color = Color.Black.copy(alpha = 0.14f * eAmt),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f,
                        )
                        y += 5f
                    }
                }
            }
            "glitch_signal" -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = ((playheadMs / 60L) % 11L).toInt()
                    for (i in 0 until 6) {
                        val y = size.height * (((i * 19 + step * 13) % 92) / 100f)
                        val w = size.width * (0.25f + ((i * 23 + step * 7) % 60) / 100f)
                        val x = if (i % 2 == 0) 0f else size.width - w
                        drawRect(
                            color = if (i % 2 == 0) Color.White.copy(alpha = 0.22f * eAmt)
                            else Color(0xFF00E5FF).copy(alpha = 0.20f * eAmt),
                            topLeft = Offset(x, y),
                            size = Size(w, 4f + i * 1.5f),
                        )
                    }
                }
            }
            "vhs_1994", "vhs_camcorder" -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Warm vintage film tint
                    drawRect(
                        color = Color(0xFFFFB74D).copy(alpha = 0.08f * eAmt),
                    )
                    // CRT Scanlines
                    var y = 0f
                    while (y < size.height) {
                        drawLine(
                            color = Color.Black.copy(alpha = 0.20f * eAmt),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.4f,
                        )
                        y += 4.5f
                    }
                    // Moving VHS tracking noise bar
                    val barNorm = ((tSec * 0.28f) % 1f)
                    val barY = size.height * barNorm
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.18f * eAmt),
                                Color.Transparent,
                            ),
                            startY = barY - 12f,
                            endY = barY + 12f,
                        ),
                        topLeft = Offset(0f, barY - 12f),
                        size = Size(size.width, 24f),
                    )
                }
                Text(
                    text = if (effectId == "vhs_1994") "PLAY ▶  SP" else "● REC  DV",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.78f * eAmt),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                )
            }
            "blur_dream" -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.14f * eAmt),
                                Color(0xFFB388FF).copy(alpha = 0.12f * eAmt),
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.maxDimension * 0.75f,
                        )
                    )
                }
            }
            "blur_focus" -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.78f * eAmt),
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.minDimension * 0.62f,
                        )
                    )
                }
            }
            "3d_cube_swing" -> {
                val sheenX = (0.5f + 0.45f * sin(tSec * 2.2f))
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.12f * eAmt),
                                Color.Transparent,
                            ),
                            startX = size.width * (sheenX - 0.25f),
                            endX = size.width * (sheenX + 0.25f),
                        )
                    )
                }
            }
            "ai_neon_edge" -> {
                val pulse = 0.72f + 0.28f * sin(tSec * 2f * PI.toFloat() * 1.4f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF2979FF).copy(alpha = 0.34f * eAmt * pulse),
                                Color(0xFFF5C542).copy(alpha = 0.24f * eAmt * pulse),
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.maxDimension * 0.66f,
                        )
                    )
                }
            }
            "ai_portrait_glow" -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFE0B2).copy(alpha = 0.20f * eAmt),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.22f * eAmt),
                            ),
                            center = Offset(size.width / 2f, size.height * 0.42f),
                            radius = size.maxDimension * 0.65f,
                        )
                    )
                }
            }
        }
    }

    // 3. Transition Overlays (Flash White & Glitch Cut)
    if (transitionProgress < 1f) {
        when (activeTransition) {
            TransitionType.FLASH_WHITE -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = (1f - transitionProgress) * 0.85f))
                )
            }
            TransitionType.GLITCH_CUT -> {
                val inv = 1f - transitionProgress
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        color = Color(0xFF00E5FF).copy(alpha = inv * 0.42f),
                        topLeft = Offset(0f, size.height * 0.22f),
                        size = Size(size.width, size.height * 0.16f),
                    )
                    drawRect(
                        color = Color(0xFFFF2A6D).copy(alpha = inv * 0.42f),
                        topLeft = Offset(0f, size.height * 0.58f),
                        size = Size(size.width, size.height * 0.14f),
                    )
                }
            }
            else -> Unit
        }
    }
}
