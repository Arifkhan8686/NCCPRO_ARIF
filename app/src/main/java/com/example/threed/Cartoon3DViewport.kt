package com.example.threed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TimelineTrackItemEntity
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.TextSecondary

/**
 * PHASE 3 & 13: Real-Time Android-Compatible 3D Viewport.
 *
 * Features:
 * - Genuine 3D polyhedral mesh rendering with Perspective & Orthographic projection
 * - 1-finger drag to orbit, 2-finger drag to pan, pinch to zoom
 * - Quick viewport toolbar for Front / Back / Side / Top / Perspective-Orthographic views,
 *   Solid / Wireframe / Material Preview shading modes, Grid toggle, Reset Camera, and Fullscreen
 * - Live triangle telemetry & active shader HUD
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Cartoon3DViewport(
    layers: List<ThreeDLayerSpec>,
    selectedLayer: ThreeDLayerSpec?,
    sceneConfig: ThreeDSceneConfig,
    playheadMs: Long,
    audioItems: List<TimelineTrackItemEntity>,
    liveExprState: ThreeDExpressionFrameState?,
    liveLipState: ThreeDLipSyncFrameState,
    isExpanded: Boolean,
    onOrbitAndZoom: (panDx: Float, panDy: Float, zoomFactor: Float) -> Unit,
    onTwoFingerPan: (dx: Float, dy: Float) -> Unit = { _, _ -> },
    onSelectCameraMode: (ThreeDCameraMode) -> Unit = {},
    onSelectShadingMode: (ThreeDViewportShadingMode) -> Unit = {},
    onToggleGrid: () -> Unit = {},
    onToggleFullscreen: () -> Unit = {},
    onResetCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var telemetry by remember { mutableStateOf(Cartoon3DRenderTelemetry()) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(if (isExpanded) 4f / 3.8f else 16f / 10.5f)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, NavyBorderSubtle, RoundedCornerShape(16.dp))
            .pointerInput(sceneConfig.cameraMode) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        val pan = event.calculatePan()
                        val zoom = event.calculateZoom()
                        if (pressedCount >= 2) {
                            if (pan.x != 0f || pan.y != 0f) {
                                onTwoFingerPan(pan.x, pan.y)
                            }
                            if (zoom != 1f) {
                                onOrbitAndZoom(0f, 0f, zoom)
                            }
                            event.changes.forEach { it.consume() }
                        } else if (pressedCount == 1 && (pan.x != 0f || pan.y != 0f)) {
                            onOrbitAndZoom(pan.x, pan.y, 1f)
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .testTag("threed_interactive_viewport"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawIntoCanvas { composeCanvas ->
                val result = Cartoon3DRenderer.renderFrame(
                    canvas = composeCanvas.nativeCanvas,
                    width = size.width,
                    height = size.height,
                    layers = layers,
                    sceneConfig = sceneConfig,
                    globalTimeMs = playheadMs,
                    context = context,
                    selectedLayerId = selectedLayer?.layerId,
                    drawBackdrop = true,
                    audioItems = audioItems,
                )
                if (result != telemetry) {
                    telemetry = result
                }
            }
        }

        // Top-left live 3D engine HUD chips (non-overlapping FlowRow)
        FlowRow(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 8.dp, top = 8.dp, end = 88.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = NavyVoid.copy(alpha = 0.80f),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.55f)),
            ) {
                Text(
                    text = "${sceneConfig.environmentPreset.label.uppercase()} · ${sceneConfig.cameraMode.label} · ${sceneConfig.lightingPreset.label}",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = ElectricCyan,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = NavyVoid.copy(alpha = 0.80f),
                border = BorderStroke(1.dp, ProGold.copy(alpha = 0.45f)),
                modifier = Modifier.testTag("threed_viewport_shader_badge"),
            ) {
                Text(
                    text = "${telemetry.shaderSummary} · ${telemetry.triangleCount} tris",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ProGold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }

            if (selectedLayer?.modelPreset == ThreeDModelPreset.CARTOON_CHARACTER && liveExprState != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NavyVoid.copy(alpha = 0.80f),
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.55f)),
                ) {
                    val lipTag = if (liveLipState.isTalkingActive) " · Talking" else ""
                    Text(
                        text = "${liveExprState.expression.label}$lipTag",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProGold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }

            if (selectedLayer?.isLocked == true) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ProGoldContainer.copy(alpha = 0.9f),
                ) {
                    Text(
                        text = "Locked",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProGold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }

            if (telemetry.usedFallbackMesh) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ProGoldContainer.copy(alpha = 0.92f),
                ) {
                    Text(
                        text = "Safe Fallback 3D Mesh",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProGold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
        }

        // Top-right quick Reset Camera & Fullscreen icon buttons
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = NavyVoid.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.50f)),
            ) {
                IconButton(
                    onClick = onResetCamera,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("threed_viewport_reset_cam"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = "Reset 3D camera view",
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = NavyVoid.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, ProGold.copy(alpha = 0.55f)),
            ) {
                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("threed_vp_fullscreen_toggle"),
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = if (isExpanded) "Exit fullscreen preview" else "Fullscreen preview",
                        tint = ProGold,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }

        // Bottom floating Viewport Quick Toolbar (Views, Shading Modes, Grid, Gesture Hint)
        LazyRow(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp)
                .testTag("threed_vp_toolbar"),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(end = 4.dp),
        ) {
            item(key = "front") {
                ViewportQuickPill(
                    label = "Front",
                    selected = sceneConfig.cameraMode == ThreeDCameraMode.FRONT,
                    tag = "threed_vp_view_front",
                    onClick = { onSelectCameraMode(ThreeDCameraMode.FRONT) },
                )
            }
            item(key = "back") {
                ViewportQuickPill(
                    label = "Back",
                    selected = sceneConfig.cameraMode == ThreeDCameraMode.BACK,
                    tag = "threed_vp_view_back",
                    onClick = { onSelectCameraMode(ThreeDCameraMode.BACK) },
                )
            }
            item(key = "side") {
                ViewportQuickPill(
                    label = "Side",
                    selected = sceneConfig.cameraMode == ThreeDCameraMode.SIDE,
                    tag = "threed_vp_view_side",
                    onClick = { onSelectCameraMode(ThreeDCameraMode.SIDE) },
                )
            }
            item(key = "top") {
                ViewportQuickPill(
                    label = "Top",
                    selected = sceneConfig.cameraMode == ThreeDCameraMode.TOP,
                    tag = "threed_vp_view_top",
                    onClick = { onSelectCameraMode(ThreeDCameraMode.TOP) },
                )
            }
            item(key = "proj") {
                val isOrtho = sceneConfig.cameraMode == ThreeDCameraMode.ORTHOGRAPHIC
                ViewportQuickPill(
                    label = if (isOrtho) "Ortho" else "Persp",
                    selected = isOrtho || sceneConfig.cameraMode == ThreeDCameraMode.PERSPECTIVE,
                    accentColor = ElectricCyan,
                    tag = "threed_vp_proj_toggle",
                    onClick = {
                        onSelectCameraMode(
                            if (isOrtho) ThreeDCameraMode.PERSPECTIVE else ThreeDCameraMode.ORTHOGRAPHIC,
                        )
                    },
                )
            }
            item(key = "material") {
                ViewportQuickPill(
                    label = "Material",
                    selected = sceneConfig.viewportShadingMode == ThreeDViewportShadingMode.MATERIAL_PREVIEW,
                    accentColor = ProGold,
                    tag = "threed_vp_shade_material",
                    onClick = { onSelectShadingMode(ThreeDViewportShadingMode.MATERIAL_PREVIEW) },
                )
            }
            item(key = "solid") {
                ViewportQuickPill(
                    label = "Solid",
                    selected = sceneConfig.viewportShadingMode == ThreeDViewportShadingMode.SOLID,
                    accentColor = ProGold,
                    tag = "threed_vp_shade_solid",
                    onClick = { onSelectShadingMode(ThreeDViewportShadingMode.SOLID) },
                )
            }
            item(key = "wireframe") {
                ViewportQuickPill(
                    label = "Wire",
                    selected = sceneConfig.viewportShadingMode == ThreeDViewportShadingMode.WIREFRAME,
                    accentColor = ElectricCyan,
                    tag = "threed_vp_shade_wireframe",
                    onClick = { onSelectShadingMode(ThreeDViewportShadingMode.WIREFRAME) },
                )
            }
            item(key = "grid") {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (sceneConfig.showStageGrid) ElectricBlueContainer.copy(alpha = 0.88f) else NavyVoid.copy(alpha = 0.78f),
                    border = BorderStroke(
                        1.dp,
                        if (sceneConfig.showStageGrid) ElectricCyan.copy(alpha = 0.7f) else NavyBorderSubtle,
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleGrid)
                        .testTag("threed_vp_grid_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridOn,
                            contentDescription = "Toggle floor grid",
                            tint = if (sceneConfig.showStageGrid) ElectricCyan else TextSecondary,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "Grid",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sceneConfig.showStageGrid) ElectricCyan else TextSecondary,
                        )
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NavyVoid.copy(alpha = 0.72f),
                ) {
                    Text(
                        text = "1F Orbit · 2F Pan · Pinch Zoom",
                        fontSize = 9.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewportQuickPill(
    label: String,
    selected: Boolean,
    tag: String,
    accentColor: Color = ElectricCyan,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) ElectricBlueContainer.copy(alpha = 0.90f) else NavyVoid.copy(alpha = 0.78f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accentColor.copy(alpha = 0.82f) else NavyBorderSubtle,
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accentColor else TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
