package com.example.threed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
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
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.TextSecondary

/**
 * PHASE 13 & 15: Real-Time Android-Compatible 3D Viewport.
 *
 * Renders genuine 3D polyhedral meshes (characters, environments, extruded 3D text, props,
 * and imported .GLB/.GLTF models) with real perspective/orthographic camera projection,
 * multi-light + Cartoon/Toon/Outline/AO shaders, touch orbit & pinch-zoom controls,
 * live triangle telemetry HUD, and exact timeline playhead synchronization.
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
    onResetCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var telemetry by remember { mutableStateOf(Cartoon3DRenderTelemetry()) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(if (isExpanded) 4f / 3.8f else 16f / 10f)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, NavyBorderSubtle, RoundedCornerShape(14.dp))
            .pointerInput(sceneConfig.cameraMode) {
                detectTransformGestures { _, pan, zoom, _ ->
                    onOrbitAndZoom(pan.x, pan.y, zoom)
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
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = NavyVoid.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.55f)),
            ) {
                Text(
                    text = "${sceneConfig.environmentPreset.label.uppercase()} · ${sceneConfig.cameraMode.label} · ${sceneConfig.lightingPreset.label}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = ElectricCyan,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = NavyVoid.copy(alpha = 0.78f),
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
                    color = NavyVoid.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.55f)),
                ) {
                    val lipTag = if (liveLipState.isTalkingActive) " · Talking" else ""
                    Text(
                        text = "${liveExprState.expression.label}$lipTag",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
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
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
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
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }

        // Top-right quick camera recenter button
        Surface(
            shape = CircleShape,
            color = NavyVoid.copy(alpha = 0.75f),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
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

        // Bottom-right gesture hint pill
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = NavyVoid.copy(alpha = 0.72f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp),
        ) {
            Text(
                text = "Drag to Orbit · Pinch to Zoom",
                fontSize = 10.sp,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}
