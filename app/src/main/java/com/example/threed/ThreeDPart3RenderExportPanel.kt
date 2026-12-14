package com.example.threed

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.core.ExportResolution
import com.example.data.model.AspectRatioPreset
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File
import kotlin.math.roundToInt

/**
 * PART 3 · SECTIONS 1 & 3:
 * - All 10 Rendering Tools (Real-Time Preview, Render Image, Render Animation, GPU/CPU Rendering,
 *   Shadows Rendering, Reflection, Ambient Occlusion, Motion Blur, Denoising)
 * - All 10 Export Formats (MP4, GIF, PNG, JPG, GLB, GLTF, FBX, OBJ, STL, Transparent Video)
 * - Locked Mandatory 3-Second Branded Outro ("NCC PRO · ARIF SKP") appended to every video & GIF export.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDPart3RenderExportPanel(
    sceneConfig: ThreeDSceneConfig,
    sceneDurationMs: Long,
    exportConfig: Cartoon3DExportConfig,
    videoExportState: Cartoon3DExportUiState,
    assetExportState: ThreeDAssetExportUiState,
    onUpdateRenderConfig: (Boolean, (ThreeDRenderEngineConfig) -> ThreeDRenderEngineConfig) -> Unit,
    onSelectAspectRatio: (AspectRatioPreset) -> Unit,
    onSelectResolution: (ExportResolution) -> Unit,
    onSelectFps: (Int) -> Unit,
    onExportFormat: (ThreeDExportFormatTool) -> Unit,
    onCancelVideoExport: () -> Unit,
    onEnqueueRenderJob: (ThreeDExportFormatTool) -> Unit,
    onResetAssetExport: () -> Unit,
    onOpenFullExportStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val renderCfg = sceneConfig.renderConfig
    var selectedFormat by remember { mutableStateOf(ThreeDExportFormatTool.EXPORT_MP4) }
    var showOutroSettingsInfo by remember { mutableStateOf(false) }

    val totalVideoDurationSec = exportConfig.totalOutputDurationMs(sceneDurationMs) / 1000f
    val dims = exportConfig.resolveDimensions()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("threed_part3_render_export_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // =====================================================================
        // SECTION 1: RENDERING ENGINE (ALL 10 TOOLS)
        // =====================================================================
        Surface(
            color = NavySurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HighQuality,
                            contentDescription = "Rendering Engine",
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "3D Rendering Engine (10 Tools)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Surface(
                        color = ElectricBlue.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = renderCfg.summaryBadge(),
                            color = ElectricCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }

                // Tool Catalog Quick Bar (all 10 Rendering Tools directly triggerable/toggleable)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ThreeDRenderingTool.entries.forEach { tool ->
                        val isActive = when (tool) {
                            ThreeDRenderingTool.REAL_TIME_PREVIEW -> renderCfg.realTimePreviewEnabled
                            ThreeDRenderingTool.GPU_RENDERING -> renderCfg.renderBackend == ThreeDRenderBackend.GPU
                            ThreeDRenderingTool.CPU_RENDERING -> renderCfg.renderBackend == ThreeDRenderBackend.CPU
                            ThreeDRenderingTool.SHADOWS_RENDERING -> renderCfg.shadowsRenderingEnabled
                            ThreeDRenderingTool.REFLECTION -> renderCfg.reflectionEnabled
                            ThreeDRenderingTool.AMBIENT_OCCLUSION -> renderCfg.ambientOcclusionEnabled
                            ThreeDRenderingTool.MOTION_BLUR -> renderCfg.motionBlurEnabled
                            ThreeDRenderingTool.DENOISING -> renderCfg.denoisingEnabled
                            ThreeDRenderingTool.RENDER_IMAGE,
                            ThreeDRenderingTool.RENDER_ANIMATION,
                            -> false
                        }
                        Surface(
                            onClick = {
                                when (tool) {
                                    ThreeDRenderingTool.REAL_TIME_PREVIEW ->
                                        onUpdateRenderConfig(false) { it.copy(realTimePreviewEnabled = !it.realTimePreviewEnabled) }
                                    ThreeDRenderingTool.RENDER_IMAGE ->
                                        onExportFormat(ThreeDExportFormatTool.EXPORT_PNG)
                                    ThreeDRenderingTool.RENDER_ANIMATION ->
                                        onExportFormat(ThreeDExportFormatTool.EXPORT_MP4)
                                    ThreeDRenderingTool.GPU_RENDERING ->
                                        onUpdateRenderConfig(true) { it.copy(renderBackend = ThreeDRenderBackend.GPU) }
                                    ThreeDRenderingTool.CPU_RENDERING ->
                                        onUpdateRenderConfig(true) { it.copy(renderBackend = ThreeDRenderBackend.CPU) }
                                    ThreeDRenderingTool.SHADOWS_RENDERING ->
                                        onUpdateRenderConfig(true) { it.copy(shadowsRenderingEnabled = !it.shadowsRenderingEnabled) }
                                    ThreeDRenderingTool.REFLECTION ->
                                        onUpdateRenderConfig(true) { it.copy(reflectionEnabled = !it.reflectionEnabled) }
                                    ThreeDRenderingTool.AMBIENT_OCCLUSION ->
                                        onUpdateRenderConfig(true) { it.copy(ambientOcclusionEnabled = !it.ambientOcclusionEnabled) }
                                    ThreeDRenderingTool.MOTION_BLUR ->
                                        onUpdateRenderConfig(true) { it.copy(motionBlurEnabled = !it.motionBlurEnabled) }
                                    ThreeDRenderingTool.DENOISING ->
                                        onUpdateRenderConfig(true) { it.copy(denoisingEnabled = !it.denoisingEnabled) }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isActive) ElectricBlue.copy(alpha = 0.28f) else NavyCard,
                            border = BorderStroke(1.dp, if (isActive) ProGold else NavyBorder),
                            modifier = Modifier.testTag("threed_render_tool_${tool.id}"),
                        ) {
                            Text(
                                text = tool.label,
                                color = if (isActive) ProGold else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                // Quick Render Actions (Render Image / Render Animation)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onExportFormat(ThreeDExportFormatTool.EXPORT_PNG) },
                        border = BorderStroke(1.dp, ElectricCyan),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("threed_render_image_btn"),
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = "Render Image", tint = ElectricCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Render Image", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { onExportFormat(ThreeDExportFormatTool.EXPORT_MP4) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("threed_render_animation_btn"),
                    ) {
                        Icon(Icons.Rounded.MovieCreation, contentDescription = "Render Animation", tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Render Animation", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Fine-Tuning Render Sliders
                if (renderCfg.reflectionEnabled) {
                    RenderLabeledSlider(
                        label = "Reflection Strength",
                        valueText = "${(renderCfg.reflectionStrength * 100).roundToInt()}%",
                        value = renderCfg.reflectionStrength,
                        range = 0f..1f,
                        testTag = "threed_render_reflection_slider",
                        onValueChange = { v -> onUpdateRenderConfig(false) { it.copy(reflectionStrength = v) } },
                    )
                }
                if (renderCfg.ambientOcclusionEnabled) {
                    RenderLabeledSlider(
                        label = "Ambient Occlusion",
                        valueText = "${(renderCfg.ambientOcclusionStrength * 100).roundToInt()}%",
                        value = renderCfg.ambientOcclusionStrength,
                        range = 0f..1f,
                        testTag = "threed_render_ao_slider",
                        onValueChange = { v -> onUpdateRenderConfig(false) { it.copy(ambientOcclusionStrength = v) } },
                    )
                }
                if (renderCfg.motionBlurEnabled) {
                    RenderLabeledSlider(
                        label = "Motion Blur Shutter",
                        valueText = "${(renderCfg.motionBlurShutter * 100).roundToInt()}%",
                        value = renderCfg.motionBlurShutter,
                        range = 0f..1f,
                        testTag = "threed_render_motion_blur_slider",
                        onValueChange = { v -> onUpdateRenderConfig(false) { it.copy(motionBlurShutter = v) } },
                    )
                }
                if (renderCfg.denoisingEnabled) {
                    RenderLabeledSlider(
                        label = "Denoising Clarity",
                        valueText = "${(renderCfg.denoisingStrength * 100).roundToInt()}%",
                        value = renderCfg.denoisingStrength,
                        range = 0f..1f,
                        testTag = "threed_render_denoise_slider",
                        onValueChange = { v -> onUpdateRenderConfig(false) { it.copy(denoisingStrength = v) } },
                    )
                }

                // Sample Count Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Render Samples", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(16, 32, 64, 128).forEach { spp ->
                            val picked = renderCfg.renderSamples == spp
                            Surface(
                                onClick = { onUpdateRenderConfig(false) { it.copy(renderSamples = spp) } },
                                shape = RoundedCornerShape(8.dp),
                                color = if (picked) ProGold.copy(alpha = 0.22f) else NavyCard,
                                border = BorderStroke(1.dp, if (picked) ProGold else NavyBorder),
                                modifier = Modifier.testTag("threed_render_samples_$spp"),
                            ) {
                                Text(
                                    text = "${spp}spp",
                                    color = if (picked) ProGold else TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // =====================================================================
        // SECTION 3: MULTI-FORMAT EXPORT STUDIO (ALL 10 FORMATS + 3S OUTRO)
        // =====================================================================
        Surface(
            color = NavySurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = "Export Studio",
                            tint = ProGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Multi-Format Export (10 Formats)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "${dims.width}×${dims.height} · ${exportConfig.fps}FPS",
                        color = ElectricCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                // All 10 Export Format Chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ThreeDExportFormatTool.entries.forEach { fmt ->
                        val picked = selectedFormat == fmt
                        Surface(
                            onClick = { selectedFormat = fmt },
                            shape = RoundedCornerShape(10.dp),
                            color = if (picked) ProGold.copy(alpha = 0.22f) else NavyCard,
                            border = BorderStroke(1.dp, if (picked) ProGold else NavyBorder),
                            modifier = Modifier.testTag("threed_export_format_${fmt.id}"),
                        ) {
                            Text(
                                text = fmt.label,
                                color = if (picked) ProGold else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                // Resolution, FPS & Aspect Ratio selectors
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Resolution · FPS · Aspect Ratio", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Cartoon3DExportConfig.supportedResolutions.forEach { res ->
                            val picked = exportConfig.resolution == res
                            Surface(
                                onClick = { onSelectResolution(res) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (picked) ElectricBlue.copy(alpha = 0.3f) else NavyCard,
                                border = BorderStroke(1.dp, if (picked) ElectricCyan else NavyBorder),
                                modifier = Modifier.testTag("threed_part3_res_${res.id}"),
                            ) {
                                Text(
                                    text = res.shortLabel,
                                    color = if (picked) ElectricCyan else TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                            }
                        }
                        Cartoon3DExportConfig.supportedFrameRates.forEach { fps ->
                            val picked = exportConfig.fps == fps
                            Surface(
                                onClick = { onSelectFps(fps) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (picked) ElectricBlue.copy(alpha = 0.3f) else NavyCard,
                                border = BorderStroke(1.dp, if (picked) ElectricCyan else NavyBorder),
                                modifier = Modifier.testTag("threed_part3_fps_$fps"),
                            ) {
                                Text(
                                    text = "${fps} FPS",
                                    color = if (picked) ElectricCyan else TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                            }
                        }
                        Cartoon3DExportConfig.supportedAspectRatios.forEach { ratio ->
                            val picked = exportConfig.aspectRatio == ratio
                            Surface(
                                onClick = { onSelectAspectRatio(ratio) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (picked) ElectricBlue.copy(alpha = 0.3f) else NavyCard,
                                border = BorderStroke(1.dp, if (picked) ProGold else NavyBorder),
                                modifier = Modifier.testTag("threed_part3_ratio_${ratio.id}"),
                            ) {
                                Text(
                                    text = ratio.label,
                                    color = if (picked) ProGold else TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }

                // MANDATORY 3-SECOND BRANDED OUTRO BANNER (Locked ON, customization collapsed/hidden by default)
                Surface(
                    color = NavyCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("threed_part3_mandatory_outro_card"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Mandatory 3s Outro Locked",
                                    tint = ProGold,
                                    modifier = Modifier.size(16.dp),
                                )
                                Column {
                                    Text(
                                        text = "Mandatory ${exportConfig.outroDurationSeconds}s Branded Outro · NCC PRO · ARIF SKP",
                                        color = ProGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Total output: ${"%.1f".format(totalVideoDurationSec)}s · Save to ${exportConfig.targetDisplayPath}",
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showOutroSettingsInfo = !showOutroSettingsInfo },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("threed_outro_settings_toggle"),
                            ) {
                                Icon(
                                    imageVector = if (showOutroSettingsInfo) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = "Outro Info",
                                    tint = TextMuted,
                                )
                            }
                        }
                        if (showOutroSettingsInfo) {
                            Text(
                                text = "Every MP4, Transparent Video, and animated GIF export automatically appends the locked 3-second NCC PRO · ARIF SKP closing slate with smooth cross-fade.",
                                color = TextMuted,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }

                // Primary Export & Enqueue Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { onExportFormat(selectedFormat) },
                        colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = Color(0xFF071022)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.35f)
                            .testTag("threed_part3_run_export_btn"),
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = "Export Now", modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = selectedFormat.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = { onEnqueueRenderJob(selectedFormat) },
                        border = BorderStroke(1.dp, ElectricCyan),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .testTag("threed_part3_enqueue_job_btn"),
                    ) {
                        Icon(Icons.Rounded.QueuePlayNext, contentDescription = "Add to Render Queue", tint = ElectricCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Queue", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Live MP4 Video Export Progress / Completion / Error
                when (videoExportState) {
                    is Cartoon3DExportUiState.Preparing -> {
                        Surface(color = NavyCard, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(videoExportState.stageLabel, color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ProGold)
                            }
                        }
                    }
                    is Cartoon3DExportUiState.Exporting -> {
                        Surface(color = NavyCard, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(videoExportState.stageLabel, color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${videoExportState.percent}%", color = ProGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                LinearProgressIndicator(
                                    progress = { (videoExportState.percent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = ProGold,
                                )
                                OutlinedButton(
                                    onClick = onCancelVideoExport,
                                    border = BorderStroke(1.dp, StatusCrimson),
                                    modifier = Modifier.testTag("threed_part3_cancel_video_btn"),
                                ) {
                                    Text("Cancel Export", color = StatusCrimson, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    is Cartoon3DExportUiState.Completed -> {
                        Surface(
                            color = StatusEmerald.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_part3_video_export_done"),
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Video Exported", tint = StatusEmerald, modifier = Modifier.size(16.dp))
                                    Text("MP4 Export Complete (with 3s Outro)", color = StatusEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "${videoExportState.fileName} · ${videoExportState.width}×${videoExportState.height} · ${videoExportState.durationMs / 1000f}s",
                                    color = TextPrimary,
                                    fontSize = 11.sp,
                                )
                                Text("Saved to ${videoExportState.savedFolderPath}", color = TextSecondary, fontSize = 10.sp)
                            }
                        }
                    }
                    is Cartoon3DExportUiState.Error -> {
                        Surface(
                            color = StatusCrimson.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Warning, contentDescription = "Export Error", tint = StatusCrimson, modifier = Modifier.size(16.dp))
                                Text(videoExportState.message, color = TextPrimary, fontSize = 11.sp)
                            }
                        }
                    }
                    Cartoon3DExportUiState.Idle -> Unit
                }

                // Live Asset / Mesh / GIF / Image Export Status
                when (assetExportState) {
                    is ThreeDAssetExportUiState.Exporting -> {
                        Surface(color = NavyCard, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(assetExportState.stageLabel, color = ElectricCyan, fontSize = 11.sp)
                                    Text("${assetExportState.percent}%", color = ProGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                LinearProgressIndicator(
                                    progress = { (assetExportState.percent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = ElectricCyan,
                                )
                            }
                        }
                    }
                    is ThreeDAssetExportUiState.Completed -> {
                        Surface(
                            color = ElectricBlue.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_part3_asset_export_done"),
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Asset Exported", tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                        Text("${assetExportState.format.label} Ready", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(onClick = onResetAssetExport, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = TextMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(assetExportState.fileName, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Text(assetExportState.details, color = TextSecondary, fontSize = 10.sp)
                                Text("Location: ${assetExportState.savedDisplayPath} (${assetExportState.fileSizeBytes / 1024} KB)", color = TextMuted, fontSize = 10.sp)
                                Spacer(Modifier.height(2.dp))
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val file = File(assetExportState.filePath)
                                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = assetExportState.format.mimeType
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Share ${assetExportState.fileName}"))
                                        }
                                    },
                                    border = BorderStroke(1.dp, ProGold),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("threed_part3_share_asset_btn"),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share Exported Asset", tint = ProGold, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Share ${assetExportState.format.extension.uppercase()}", color = ProGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    is ThreeDAssetExportUiState.Error -> {
                        Surface(
                            color = StatusCrimson.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, StatusCrimson),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Warning, contentDescription = "Asset Export Error", tint = StatusCrimson, modifier = Modifier.size(16.dp))
                                Text(assetExportState.message, color = TextPrimary, fontSize = 11.sp)
                            }
                        }
                    }
                    ThreeDAssetExportUiState.Idle -> Unit
                }

                OutlinedButton(
                    onClick = onOpenFullExportStudio,
                    border = BorderStroke(1.dp, NavyBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("threed_part3_open_full_export_btn"),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Full Export Studio", tint = TextSecondary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Full NCC PRO Export Studio", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
internal fun RenderLabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    testTag: String,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Text(valueText, color = ProGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ProGold,
                activeTrackColor = ElectricBlue,
                inactiveTrackColor = NavyBorder,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
internal fun StudioToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = TextMuted, fontSize = 10.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ProGold,
                checkedTrackColor = ElectricBlue,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = NavyCard,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
