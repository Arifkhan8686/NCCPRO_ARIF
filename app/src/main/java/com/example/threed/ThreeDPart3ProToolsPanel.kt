package com.example.threed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * PART 3 · SECTION 4: Professional Advanced Tools Panel (All 15 Pro Tools).
 *
 * Implements:
 * Node Editor, Geometry Nodes, Compositor, UV Unwrap, Sculpt Brushes, Retopology,
 * Motion Tracking, Camera Calibration, 3D Scene Compositing, Color Management,
 * Asset Browser, Model Library, Character Library, Animation Presets, Render Queue.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDPart3ProToolsPanel(
    sceneConfig: ThreeDSceneConfig,
    selectedLayer: ThreeDLayerSpec?,
    onUpdateProPipeline: (Boolean, (ThreeDProPipelineConfig) -> ThreeDProPipelineConfig) -> Unit,
    onUpdateSceneConfig: ((ThreeDSceneConfig) -> ThreeDSceneConfig) -> Unit,
    onApplySculptBrush: (ThreeDSculptBrushType, Float) -> Unit,
    onApplyRetopology: (Float) -> Unit,
    onApplyUvUnwrap: (String) -> Unit,
    onAddPrimitive: (ThreeDMeshPrimitive) -> Unit,
    onAddObject: (ThreeDObjectType) -> Unit,
    onAddCharacter: (ThreeDCharacterArchetype, ThreeDAnimalSpecies) -> Unit,
    onApplyActionPreset: (ThreeDActionPreset) -> Unit,
    onEnqueueRenderJob: (ThreeDExportFormatTool) -> Unit,
    onRunNextRenderJob: () -> Unit,
    onRemoveRenderJob: (String) -> Unit,
    onClearRenderQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pro = sceneConfig.proPipeline
    var activeTool by remember { mutableStateOf(ThreeDProTool.NODE_EDITOR) }
    var sculptStrength by remember { mutableFloatStateOf(0.55f) }
    var assetSearchQuery by remember { mutableStateOf("") }

    Surface(
        color = NavySurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("threed_part3_pro_tools_panel"),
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
                        imageVector = Icons.Rounded.AccountTree,
                        contentDescription = "Pro Studio Tools",
                        tint = ProGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Pro Studio Tools (15 Tools)",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = activeTool.label,
                    color = ElectricCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            // All 15 Professional Advanced Tool Selector Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ThreeDProTool.entries.forEach { tool ->
                    val selected = activeTool == tool
                    Surface(
                        onClick = { activeTool = tool },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ProGold.copy(alpha = 0.22f) else NavyCard,
                        border = BorderStroke(1.dp, if (selected) ProGold else NavyBorder),
                        modifier = Modifier.testTag("threed_pro_tool_${tool.id}"),
                    ) {
                        Text(
                            text = tool.label,
                            color = if (selected) ProGold else TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // Active Pro Tool Body
            Surface(
                color = NavyCard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = activeTool.label,
                        color = ElectricCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )

                    when (activeTool) {
                        ThreeDProTool.NODE_EDITOR -> {
                            ProNodeGraphCanvas(pro = pro)
                            StudioToggleRow(
                                title = "Bypass Node Graph",
                                subtitle = "Temporarily bypass Geometry & Displacement nodes",
                                checked = pro.nodeEditorBypass,
                                testTag = "threed_pro_node_bypass_switch",
                                onCheckedChange = { v -> onUpdateProPipeline(true) { it.copy(nodeEditorBypass = v) } },
                            )
                            RenderLabeledSlider(
                                label = "Wave Displacement Node",
                                valueText = "${(pro.nodeDisplacementStrength * 100).roundToInt()}%",
                                value = pro.nodeDisplacementStrength,
                                range = 0f..1f,
                                testTag = "threed_pro_node_disp_slider",
                                onValueChange = { v -> onUpdateProPipeline(false) { it.copy(nodeDisplacementStrength = v) } },
                            )
                        }

                        ThreeDProTool.GEOMETRY_NODES -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ThreeDGeometryNodeMode.entries.forEach { mode ->
                                    val picked = pro.geometryNodeMode == mode
                                    Surface(
                                        onClick = { onUpdateProPipeline(true) { it.copy(geometryNodeMode = mode) } },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (picked) ElectricBlue.copy(alpha = 0.3f) else NavySurface,
                                        border = BorderStroke(1.dp, if (picked) ProGold else NavyBorder),
                                        modifier = Modifier.testTag("threed_pro_geonode_${mode.id}"),
                                    ) {
                                        Text(
                                            text = mode.label,
                                            color = if (picked) ProGold else TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                            RenderLabeledSlider(
                                label = "Instance Count",
                                valueText = "${pro.geometryNodeInstances}x",
                                value = pro.geometryNodeInstances.toFloat(),
                                range = 1f..6f,
                                testTag = "threed_pro_geonode_count_slider",
                                onValueChange = { v -> onUpdateProPipeline(false) { it.copy(geometryNodeInstances = v.roundToInt()) } },
                            )
                            RenderLabeledSlider(
                                label = "Scatter / Ring Radius",
                                valueText = "${"%.2f".format(pro.geometryNodeRadius)}m",
                                value = pro.geometryNodeRadius,
                                range = 0.6f..3.0f,
                                testTag = "threed_pro_geonode_radius_slider",
                                onValueChange = { v -> onUpdateProPipeline(false) { it.copy(geometryNodeRadius = v) } },
                            )
                        }

                        ThreeDProTool.COMPOSITOR -> {
                            StudioToggleRow(
                                title = "Enable Post-Render Compositor",
                                subtitle = "Real-time Bloom, Vignette & Chromatic lens fringe",
                                checked = pro.compositorEnabled,
                                testTag = "threed_pro_compositor_switch",
                                onCheckedChange = { v -> onUpdateProPipeline(true) { it.copy(compositorEnabled = v) } },
                            )
                            RenderLabeledSlider(
                                label = "Bloom Glow",
                                valueText = "${(pro.compositorBloom * 100).roundToInt()}%",
                                value = pro.compositorBloom,
                                range = 0f..1f,
                                testTag = "threed_pro_comp_bloom_slider",
                                onValueChange = { v -> onUpdateProPipeline(false) { it.copy(compositorBloom = v, compositorEnabled = true) } },
                            )
                            RenderLabeledSlider(
                                label = "Cinema Vignette",
                                valueText = "${(pro.compositorVignette * 100).roundToInt()}%",
                                value = pro.compositorVignette,
                                range = 0f..1f,
                                testTag = "threed_pro_comp_vignette_slider",
                                onValueChange = { v -> onUpdateProPipeline(false) { it.copy(compositorVignette = v, compositorEnabled = true) } },
                            )
                            RenderLabeledSlider(
                                label = "Chromatic Aberration",
                                valueText = "${(pro.compositorChromaticAberration * 100).roundToInt()}%",
                                value = pro.compositorChromaticAberration,
                                range = 0f..1f,
                                testTag = "threed_pro_comp_chroma_slider",
                                onValueChange = { v -> onUpdateProPipeline(false) { it.copy(compositorChromaticAberration = v, compositorEnabled = true) } },
                            )
                        }

                        ThreeDProTool.UV_UNWRAP -> {
                            Text(
                                text = "Selected: ${selectedLayer?.label ?: "None"} · Active UV: ${pro.uvUnwrapMode}",
                                color = TextSecondary,
                                fontSize = 11.sp,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Smart Box", "Cylindrical", "Spherical", "Planar").forEach { mode ->
                                    val picked = pro.uvUnwrapMode == mode
                                    Surface(
                                        onClick = { onApplyUvUnwrap(mode) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (picked) ElectricBlue.copy(alpha = 0.3f) else NavySurface,
                                        border = BorderStroke(1.dp, if (picked) ElectricCyan else NavyBorder),
                                        modifier = Modifier.testTag("threed_pro_uv_${mode.lowercase().replace(" ", "_")}"),
                                    ) {
                                        Text(
                                            text = mode,
                                            color = if (picked) ElectricCyan else TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }

                        ThreeDProTool.SCULPT_BRUSHES -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ThreeDSculptBrushType.entries.forEach { brush ->
                                    val picked = pro.activeSculptBrush == brush
                                    Surface(
                                        onClick = { onApplySculptBrush(brush, sculptStrength) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (picked) ProGold.copy(alpha = 0.24f) else NavySurface,
                                        border = BorderStroke(1.dp, if (picked) ProGold else NavyBorder),
                                        modifier = Modifier.testTag("threed_pro_sculpt_${brush.id}"),
                                    ) {
                                        Text(
                                            text = brush.label,
                                            color = if (picked) ProGold else TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                            RenderLabeledSlider(
                                label = "Brush Strength",
                                valueText = "${(sculptStrength * 100).roundToInt()}%",
                                value = sculptStrength,
                                range = 0.1f..1.0f,
                                testTag = "threed_pro_sculpt_strength_slider",
                                onValueChange = { sculptStrength = it },
                            )
                            Button(
                                onClick = { onApplySculptBrush(pro.activeSculptBrush, sculptStrength) },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("threed_pro_sculpt_apply_btn"),
                            ) {
                                Text("Stroke ${pro.activeSculptBrush.label} on Selected Mesh", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        ThreeDProTool.RETOPOLOGY -> {
                            RenderLabeledSlider(
                                label = "Target Quad Ratio",
                                valueText = "${(pro.retopologyTargetRatio * 100).roundToInt()}%",
                                value = pro.retopologyTargetRatio,
                                range = 0.20f..1.0f,
                                testTag = "threed_pro_retopo_slider",
                                onValueChange = { v -> onUpdateProPipeline(false) { it.copy(retopologyTargetRatio = v) } },
                            )
                            Button(
                                onClick = { onApplyRetopology(pro.retopologyTargetRatio) },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("threed_pro_retopo_apply_btn"),
                            ) {
                                Text("Run Auto-Retopology on Selected Mesh", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        ThreeDProTool.MOTION_TRACKING -> {
                            StudioToggleRow(
                                title = "Active 2D Feature Trackers",
                                subtitle = "Overlay live cyan/gold feature tracking markers in 3D viewport",
                                checked = pro.motionTrackingEnabled,
                                testTag = "threed_pro_tracking_switch",
                                onCheckedChange = { v -> onUpdateProPipeline(true) { it.copy(motionTrackingEnabled = v) } },
                            )
                            RenderLabeledSlider(
                                label = "Track Point Density",
                                valueText = "${pro.motionTrackPoints} pts",
                                value = pro.motionTrackPoints.toFloat(),
                                range = 4f..16f,
                                testTag = "threed_pro_tracking_pts_slider",
                                onValueChange = { v -> onUpdateProPipeline(false) { it.copy(motionTrackPoints = v.roundToInt()) } },
                            )
                        }

                        ThreeDProTool.CAMERA_CALIBRATION -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(24f to "24mm Wide", 35f to "35mm Std", 50f to "50mm Prime", 85f to "85mm Portrait").forEach { (mm, label) ->
                                    val picked = kotlin.math.abs(pro.cameraFocalLengthMm - mm) < 2f
                                    Surface(
                                        onClick = { onUpdateProPipeline(true) { it.copy(cameraFocalLengthMm = mm) } },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (picked) ElectricBlue.copy(alpha = 0.3f) else NavySurface,
                                        border = BorderStroke(1.dp, if (picked) ProGold else NavyBorder),
                                        modifier = Modifier.testTag("threed_pro_lens_${mm.toInt()}mm"),
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (picked) ProGold else TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                            RenderLabeledSlider(
                                label = "Focal Length",
                                valueText = "${pro.cameraFocalLengthMm.roundToInt()} mm",
                                value = pro.cameraFocalLengthMm,
                                range = 16f..135f,
                                testTag = "threed_pro_focal_slider",
                                onValueChange = { v -> onUpdateProPipeline(false) { it.copy(cameraFocalLengthMm = v) } },
                            )
                            RenderLabeledSlider(
                                label = "Sensor Gate Width",
                                valueText = "${pro.cameraSensorWidthMm.roundToInt()} mm",
                                value = pro.cameraSensorWidthMm,
                                range = 18f..65f,
                                testTag = "threed_pro_sensor_slider",
                                onValueChange = { v -> onUpdateProPipeline(false) { it.copy(cameraSensorWidthMm = v) } },
                            )
                        }

                        ThreeDProTool.SCENE_COMPOSITING_3D -> {
                            RenderLabeledSlider(
                                label = "3D Foreground Alpha Blend",
                                valueText = "${(pro.sceneCompositingAlphaBlend * 100).roundToInt()}%",
                                value = pro.sceneCompositingAlphaBlend,
                                range = 0.2f..1.0f,
                                testTag = "threed_pro_scene_alpha_slider",
                                onValueChange = { v -> onUpdateProPipeline(false) { it.copy(sceneCompositingAlphaBlend = v) } },
                            )
                            StudioToggleRow(
                                title = "Shadow Catcher Ground Plane",
                                subtitle = "Keep stage grid & contact shadows aligned for plate compositing",
                                checked = sceneConfig.showStageGrid,
                                testTag = "threed_pro_shadow_catcher_switch",
                                onCheckedChange = { on -> onUpdateSceneConfig { it.copy(showStageGrid = on) } },
                            )
                            StudioToggleRow(
                                title = "Render Environment Backdrop",
                                subtitle = "Toggle between full 3D environment plate and clean overlay",
                                checked = sceneConfig.showBackdrop,
                                testTag = "threed_pro_backdrop_switch",
                                onCheckedChange = { on -> onUpdateSceneConfig { it.copy(showBackdrop = on) } },
                            )
                        }

                        ThreeDProTool.COLOR_MANAGEMENT -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ThreeDColorProfile.entries.forEach { profile ->
                                    val picked = pro.colorProfile == profile
                                    Surface(
                                        onClick = { onUpdateProPipeline(true) { it.copy(colorProfile = profile) } },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (picked) ProGold.copy(alpha = 0.24f) else NavySurface,
                                        border = BorderStroke(1.dp, if (picked) ProGold else NavyBorder),
                                        modifier = Modifier.testTag("threed_pro_color_${profile.id}"),
                                    ) {
                                        Text(
                                            text = profile.label,
                                            color = if (picked) ProGold else TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                            RenderLabeledSlider(
                                label = "Exposure EV",
                                valueText = "${"%+.2f".format(pro.colorExposureEv)} EV",
                                value = pro.colorExposureEv,
                                range = -2.0f..2.0f,
                                testTag = "threed_pro_exposure_slider",
                                onValueChange = { v -> onUpdateProPipeline(false) { it.copy(colorExposureEv = v) } },
                            )
                            RenderLabeledSlider(
                                label = "Display Gamma",
                                valueText = "${"%.2f".format(pro.colorGamma)}",
                                value = pro.colorGamma,
                                range = 0.5f..2.2f,
                                testTag = "threed_pro_gamma_slider",
                                onValueChange = { v -> onUpdateProPipeline(false) { it.copy(colorGamma = v) } },
                            )
                        }

                        ThreeDProTool.ASSET_BROWSER -> {
                            OutlinedTextField(
                                value = assetSearchQuery,
                                onValueChange = { assetSearchQuery = it },
                                label = { Text("Filter 3D Primitives & Props", color = TextSecondary, fontSize = 11.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ProGold,
                                    unfocusedBorderColor = NavyBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("threed_pro_asset_search"),
                            )
                            val q = assetSearchQuery.trim().lowercase()
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ThreeDMeshPrimitive.entries
                                    .filter { q.isEmpty() || it.label.lowercase().contains(q) }
                                    .forEach { prim ->
                                        Surface(
                                            onClick = { onAddPrimitive(prim) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = NavySurface,
                                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                                        ) {
                                            Text(
                                                text = "+ ${prim.label}",
                                                color = ElectricCyan,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                ThreeDObjectType.entries
                                    .filter { q.isEmpty() || it.label.lowercase().contains(q) || it.id.lowercase().contains(q) }
                                    .take(12)
                                    .forEach { obj ->
                                        Surface(
                                            onClick = { onAddObject(obj) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = NavySurface,
                                            border = BorderStroke(1.dp, NavyBorder),
                                        ) {
                                            Text(
                                                text = "+ ${obj.label}",
                                                color = TextPrimary,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                            }
                        }

                        ThreeDProTool.MODEL_LIBRARY -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ThreeDObjectType.entries.forEach { obj ->
                                    Surface(
                                        onClick = { onAddObject(obj) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = NavySurface,
                                        border = BorderStroke(1.dp, NavyBorder),
                                        modifier = Modifier.testTag("threed_pro_model_${obj.id}"),
                                    ) {
                                        Text(
                                            text = obj.label,
                                            color = TextPrimary,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }

                        ThreeDProTool.CHARACTER_LIBRARY -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    onClick = { onAddCharacter(ThreeDCharacterArchetype.HUMAN, ThreeDAnimalSpecies.FOX) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = ElectricBlue.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, ElectricCyan),
                                    modifier = Modifier.testTag("threed_pro_char_human"),
                                ) {
                                    Text("+ Human Character", color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(9.dp, 6.dp))
                                }
                                Surface(
                                    onClick = { onAddCharacter(ThreeDCharacterArchetype.CARTOON, ThreeDAnimalSpecies.FOX) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = ProGold.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, ProGold),
                                    modifier = Modifier.testTag("threed_pro_char_cartoon"),
                                ) {
                                    Text("+ Cartoon Hero", color = ProGold, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(9.dp, 6.dp))
                                }
                                ThreeDAnimalSpecies.entries.forEach { sp ->
                                    Surface(
                                        onClick = { onAddCharacter(ThreeDCharacterArchetype.ANIMAL, sp) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = NavySurface,
                                        border = BorderStroke(1.dp, NavyBorder),
                                        modifier = Modifier.testTag("threed_pro_char_${sp.id}"),
                                    ) {
                                        Text("+ ${sp.label}", color = TextPrimary, fontSize = 11.sp, modifier = Modifier.padding(9.dp, 6.dp))
                                    }
                                }
                            }
                        }

                        ThreeDProTool.ANIMATION_PRESETS -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ThreeDActionPreset.entries.forEach { act ->
                                    val picked = selectedLayer?.action == act
                                    Surface(
                                        onClick = { onApplyActionPreset(act) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (picked) ElectricBlue.copy(alpha = 0.3f) else NavySurface,
                                        border = BorderStroke(1.dp, if (picked) ProGold else NavyBorder),
                                        modifier = Modifier.testTag("threed_pro_anim_${act.id}"),
                                    ) {
                                        Text(
                                            text = act.label,
                                            color = if (picked) ProGold else TextPrimary,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }

                        ThreeDProTool.RENDER_QUEUE -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    ThreeDExportFormatTool.EXPORT_MP4,
                                    ThreeDExportFormatTool.EXPORT_GIF,
                                    ThreeDExportFormatTool.EXPORT_PNG,
                                    ThreeDExportFormatTool.EXPORT_GLB,
                                    ThreeDExportFormatTool.EXPORT_OBJ,
                                ).forEach { fmt ->
                                    OutlinedButton(
                                        onClick = { onEnqueueRenderJob(fmt) },
                                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                                        modifier = Modifier.testTag("threed_pro_rq_add_${fmt.id}"),
                                    ) {
                                        Icon(Icons.Rounded.QueuePlayNext, contentDescription = "Queue ${fmt.label}", tint = ElectricCyan, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("+ ${fmt.extension.uppercase()}", color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (pro.renderQueue.isEmpty()) {
                                Text("Render Queue is empty. Add MP4, GIF, PNG, GLB, or OBJ jobs above.", color = TextMuted, fontSize = 11.sp)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    pro.renderQueue.forEach { job ->
                                        Surface(
                                            color = NavySurface,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, NavyBorder),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(job.title, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                                    Text("${job.resolutionLabel} · ${job.fps} FPS · ${job.status}", color = ProGold, fontSize = 10.sp)
                                                }
                                                IconButton(onClick = { onRemoveRenderJob(job.id) }, modifier = Modifier.size(28.dp)) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove Job", tint = StatusCrimson, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = onRunNextRenderJob,
                                            colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = Color(0xFF071022)),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("threed_pro_rq_run_btn"),
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Run Queue", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Run Next Job", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                        OutlinedButton(
                                            onClick = onClearRenderQueue,
                                            border = BorderStroke(1.dp, StatusCrimson),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.testTag("threed_pro_rq_clear_btn"),
                                        ) {
                                            Text("Clear", color = StatusCrimson, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProNodeGraphCanvas(pro: ThreeDProPipelineConfig) {
    val activeAlpha = if (pro.nodeEditorBypass) 0.35f else 1.0f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(NavyDeep)
            .border(1.dp, NavyBorder, RoundedCornerShape(10.dp))
            .testTag("threed_pro_node_graph_canvas"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val nodeW = w * 0.19f
            val nodeH = h * 0.44f
            val yTop = h * 0.28f
            val xs = listOf(w * 0.04f, w * 0.28f, w * 0.52f, w * 0.76f)
            val cols = listOf(ElectricCyan, ElectricBlue, ProGold, Color(0xFF10B981))

            // Draw connecting bezier noodles
            for (i in 0 until 3) {
                val p0 = Offset(xs[i] + nodeW, yTop + nodeH * 0.5f)
                val p1 = Offset(xs[i + 1], yTop + nodeH * 0.5f)
                val midX = (p0.x + p1.x) * 0.5f
                val noodle = Path().apply {
                    moveTo(p0.x, p0.y)
                    cubicTo(midX, p0.y - 10f, midX, p1.y + 10f, p1.x, p1.y)
                }
                drawPath(
                    path = noodle,
                    color = cols[i].copy(alpha = 0.85f * activeAlpha),
                    style = Stroke(width = 3.2f),
                )
            }

            // Draw nodes
            xs.forEachIndexed { idx, x ->
                drawRoundRect(
                    color = Color(0xFF111C36),
                    topLeft = Offset(x, yTop),
                    size = Size(nodeW, nodeH),
                    cornerRadius = CornerRadius(10f, 10f),
                )
                drawRoundRect(
                    color = cols[idx].copy(alpha = activeAlpha),
                    topLeft = Offset(x, yTop),
                    size = Size(nodeW, nodeH),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = 2.2f),
                )
                drawCircle(
                    color = cols[idx].copy(alpha = activeAlpha),
                    radius = 5f,
                    center = Offset(x + nodeW, yTop + nodeH * 0.5f),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            listOf("Geometry", "Shader", "Compositor", "Output").forEach { lbl ->
                Text(
                    text = lbl,
                    color = TextSecondary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 5.dp),
                )
            }
        }
    }
}
