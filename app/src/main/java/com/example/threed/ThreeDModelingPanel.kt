package com.example.threed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * PART 1 · SECTION 3: 3D Modeling & Mesh Tools Panel.
 *
 * Implements:
 * - All 7 Primitives: Cube, Sphere, Cylinder, Cone, Torus, Plane, Custom Mesh (.GLB/.GLTF)
 * - All 13 Real-Time Mesh Operations:
 *   Extrude, Inset, Bevel, Loop Cut, Knife Tool, Merge Vertices, Subdivide,
 *   Smooth, Sculpt, Boolean, Mirror, Array, Remesh
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDModelingPanel(
    selectedLayer: ThreeDLayerSpec?,
    onAddPrimitive: (ThreeDMeshPrimitive) -> Unit,
    onImportCustomMesh: () -> Unit,
    onApplyMeshOperation: (ThreeDMeshOperation, Boolean, (ThreeDMeshModifierSpec) -> ThreeDMeshModifierSpec) -> Unit,
    onResetMeshModifiers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeOp by remember { mutableStateOf(ThreeDMeshOperation.EXTRUDE) }
    val mod = selectedLayer?.meshModifier ?: ThreeDMeshModifierSpec()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("threed_modeling_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("3D Modeling & Mesh Studio", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(
                    text = selectedLayer?.let { "Active Mesh: ${it.label} · ${mod.appliedOps.size} modifiers" }
                        ?: "Add or select a 3D mesh to sculpt & modify",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                )
            }
            OutlinedButton(
                onClick = onResetMeshModifiers,
                enabled = selectedLayer != null && mod.hasActiveModifiers,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.testTag("threed_mesh_reset_btn"),
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset", fontSize = 11.sp, color = ProGold)
            }
        }

        // All 7 Primitives + Import Custom Mesh
        Text("Add 3D Primitive (7 Shapes)", style = MaterialTheme.typography.labelMedium, color = ProGold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ThreeDMeshPrimitive.entries.forEach { primitive ->
                Surface(
                    onClick = { onAddPrimitive(primitive) },
                    shape = RoundedCornerShape(10.dp),
                    color = NavyCard,
                    border = BorderStroke(
                        1.dp,
                        if (mod.primitiveOverride == primitive) ProGold else NavyBorder,
                    ),
                    modifier = Modifier.testTag("threed_primitive_${primitive.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                        Text(primitive.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onImportCustomMesh,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ElectricBlue),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("threed_modeling_import_glb_btn"),
        ) {
            Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = ElectricBlueBright, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Import Custom 3D Mesh (.GLB / .GLTF)", fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
        }

        // All 13 Real-Time Mesh Operations Selector
        Text("Mesh Operations (13 Tools)", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ThreeDMeshOperation.entries.forEach { op ->
                val isSelected = activeOp == op
                val isApplied = op.id in mod.appliedOps
                StudioFilterChip(
                    label = if (isApplied) "${op.label} •" else op.label,
                    selected = isSelected,
                    testTag = "threed_mesh_op_${op.id}",
                    onClick = { activeOp = op },
                )
            }
        }

        // Active Operation Live Controls Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavyCard,
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("threed_mesh_op_inspector"),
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                        Column {
                            Text(activeOp.label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text(activeOp.shortHint, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    Button(
                        onClick = {
                            onApplyMeshOperation(activeOp, true) { cur ->
                                when (activeOp) {
                                    ThreeDMeshOperation.EXTRUDE -> cur.copy(extrudeDepth = (cur.extrudeDepth + 0.35f).coerceAtMost(1.5f))
                                    ThreeDMeshOperation.INSET -> cur.copy(insetAmount = (cur.insetAmount + 0.14f).coerceAtMost(0.45f))
                                    ThreeDMeshOperation.BEVEL -> cur.copy(bevelWidth = (cur.bevelWidth + 0.10f).coerceAtMost(0.35f))
                                    ThreeDMeshOperation.LOOP_CUT -> cur.copy(loopCutCount = (cur.loopCutCount + 1).coerceAtMost(4))
                                    ThreeDMeshOperation.KNIFE_TOOL -> cur.copy(knifeCutEnabled = true)
                                    ThreeDMeshOperation.MERGE_VERTICES -> cur.copy(mergeThreshold = (cur.mergeThreshold + 0.06f).coerceAtMost(0.25f))
                                    ThreeDMeshOperation.SUBDIVIDE -> cur.copy(subdivisionLevel = (cur.subdivisionLevel + 1).coerceAtMost(2))
                                    ThreeDMeshOperation.SMOOTH -> cur.copy(smoothIterations = (cur.smoothIterations + 1).coerceAtMost(3))
                                    ThreeDMeshOperation.SCULPT -> cur.copy(sculptStrength = (cur.sculptStrength + 0.20f).coerceAtMost(0.65f))
                                    ThreeDMeshOperation.BOOLEAN -> cur.copy(
                                        booleanMode = if (cur.booleanMode == ThreeDBooleanMode.NONE) ThreeDBooleanMode.UNION else cur.booleanMode,
                                    )
                                    ThreeDMeshOperation.MIRROR -> cur.copy(
                                        mirrorAxis = if (cur.mirrorAxis == ThreeDMirrorAxis.NONE) ThreeDMirrorAxis.X else cur.mirrorAxis,
                                    )
                                    ThreeDMeshOperation.ARRAY -> cur.copy(arrayCount = (cur.arrayCount + 1).coerceAtMost(5))
                                    ThreeDMeshOperation.REMESH -> cur.copy(remeshDensity = (cur.remeshDensity + 1).coerceAtMost(3))
                                }
                            }
                        },
                        enabled = selectedLayer != null,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                        modifier = Modifier.testTag("threed_mesh_apply_active_op_btn"),
                    ) {
                        Text("Apply", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Dedicated interactive controls for whichever of the 13 operations is selected
                when (activeOp) {
                    ThreeDMeshOperation.EXTRUDE -> {
                        ModelingSliderRow(
                            label = "Extrude Depth",
                            value = mod.extrudeDepth,
                            range = 0f..1.5f,
                            valueText = String.format("%.2f m", mod.extrudeDepth),
                            tag = "threed_mesh_slider_extrude",
                        ) { v -> onApplyMeshOperation(ThreeDMeshOperation.EXTRUDE, false) { it.copy(extrudeDepth = v) } }
                    }
                    ThreeDMeshOperation.INSET -> {
                        ModelingSliderRow(
                            label = "Inset Ring",
                            value = mod.insetAmount,
                            range = 0f..0.45f,
                            valueText = "${(mod.insetAmount * 100f).roundToInt()}%",
                            tag = "threed_mesh_slider_inset",
                        ) { v -> onApplyMeshOperation(ThreeDMeshOperation.INSET, false) { it.copy(insetAmount = v) } }
                    }
                    ThreeDMeshOperation.BEVEL -> {
                        ModelingSliderRow(
                            label = "Bevel Width",
                            value = mod.bevelWidth,
                            range = 0f..0.35f,
                            valueText = "${(mod.bevelWidth * 100f).roundToInt()}%",
                            tag = "threed_mesh_slider_bevel",
                        ) { v -> onApplyMeshOperation(ThreeDMeshOperation.BEVEL, false) { it.copy(bevelWidth = v) } }
                    }
                    ThreeDMeshOperation.LOOP_CUT -> {
                        ModelingSliderRow(
                            label = "Loop Cuts",
                            value = mod.loopCutCount.toFloat(),
                            range = 0f..4f,
                            valueText = "${mod.loopCutCount} loops",
                            tag = "threed_mesh_slider_loop_cut",
                        ) { v -> onApplyMeshOperation(ThreeDMeshOperation.LOOP_CUT, false) { it.copy(loopCutCount = v.roundToInt()) } }
                    }
                    ThreeDMeshOperation.KNIFE_TOOL -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Enable Diagonal Knife Slice", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Switch(
                                checked = mod.knifeCutEnabled,
                                onCheckedChange = { on -> onApplyMeshOperation(ThreeDMeshOperation.KNIFE_TOOL, true) { it.copy(knifeCutEnabled = on) } },
                                colors = SwitchDefaults.colors(checkedThumbColor = ProGold, checkedTrackColor = ElectricBlueContainer),
                                modifier = Modifier.testTag("threed_mesh_knife_switch"),
                            )
                        }
                        ModelingSliderRow(
                            label = "Cut Angle",
                            value = mod.knifeAngleDeg,
                            range = -75f..75f,
                            valueText = "${mod.knifeAngleDeg.roundToInt()}°",
                            tag = "threed_mesh_slider_knife_angle",
                        ) { v -> onApplyMeshOperation(ThreeDMeshOperation.KNIFE_TOOL, false) { it.copy(knifeCutEnabled = true, knifeAngleDeg = v) } }
                    }
                    ThreeDMeshOperation.MERGE_VERTICES -> {
                        ModelingSliderRow(
                            label = "Weld Radius",
                            value = mod.mergeThreshold,
                            range = 0f..0.25f,
                            valueText = String.format("%.2f", mod.mergeThreshold),
                            tag = "threed_mesh_slider_merge",
                        ) { v -> onApplyMeshOperation(ThreeDMeshOperation.MERGE_VERTICES, false) { it.copy(mergeThreshold = v) } }
                    }
                    ThreeDMeshOperation.SUBDIVIDE -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (0..2).forEach { lvl ->
                                StudioFilterChip(
                                    label = if (lvl == 0) "Base" else "Level $lvl",
                                    selected = mod.subdivisionLevel == lvl,
                                    testTag = "threed_mesh_subdiv_$lvl",
                                    onClick = { onApplyMeshOperation(ThreeDMeshOperation.SUBDIVIDE, true) { it.copy(subdivisionLevel = lvl) } },
                                )
                            }
                        }
                    }
                    ThreeDMeshOperation.SMOOTH -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (0..3).forEach { iter ->
                                StudioFilterChip(
                                    label = if (iter == 0) "Off" else "${iter}x Smooth",
                                    selected = mod.smoothIterations == iter,
                                    testTag = "threed_mesh_smooth_$iter",
                                    onClick = { onApplyMeshOperation(ThreeDMeshOperation.SMOOTH, true) { it.copy(smoothIterations = iter) } },
                                )
                            }
                        }
                    }
                    ThreeDMeshOperation.SCULPT -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDSculptMode.entries.forEach { sm ->
                                StudioFilterChip(
                                    label = sm.label,
                                    selected = mod.sculptMode == sm,
                                    testTag = "threed_mesh_sculpt_${sm.id}",
                                    onClick = { onApplyMeshOperation(ThreeDMeshOperation.SCULPT, true) { it.copy(sculptMode = sm, sculptStrength = it.sculptStrength.coerceAtLeast(0.22f)) } },
                                )
                            }
                        }
                        ModelingSliderRow(
                            label = "Sculpt Brush",
                            value = mod.sculptStrength,
                            range = 0f..0.65f,
                            valueText = "${(mod.sculptStrength * 100f).roundToInt()}%",
                            tag = "threed_mesh_slider_sculpt",
                        ) { v -> onApplyMeshOperation(ThreeDMeshOperation.SCULPT, false) { it.copy(sculptStrength = v) } }
                    }
                    ThreeDMeshOperation.BOOLEAN -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDBooleanMode.entries.forEach { bm ->
                                StudioFilterChip(
                                    label = bm.label,
                                    selected = mod.booleanMode == bm,
                                    testTag = "threed_mesh_bool_${bm.id}",
                                    onClick = { onApplyMeshOperation(ThreeDMeshOperation.BOOLEAN, true) { it.copy(booleanMode = bm) } },
                                )
                            }
                        }
                    }
                    ThreeDMeshOperation.MIRROR -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDMirrorAxis.entries.forEach { axis ->
                                StudioFilterChip(
                                    label = axis.label,
                                    selected = mod.mirrorAxis == axis,
                                    testTag = "threed_mesh_mirror_${axis.id}",
                                    onClick = { onApplyMeshOperation(ThreeDMeshOperation.MIRROR, true) { it.copy(mirrorAxis = axis) } },
                                )
                            }
                        }
                    }
                    ThreeDMeshOperation.ARRAY -> {
                        ModelingSliderRow(
                            label = "Instance Count",
                            value = mod.arrayCount.toFloat(),
                            range = 1f..5f,
                            valueText = "${mod.arrayCount}x",
                            tag = "threed_mesh_slider_array_count",
                        ) { v -> onApplyMeshOperation(ThreeDMeshOperation.ARRAY, false) { it.copy(arrayCount = v.roundToInt()) } }
                        ModelingSliderRow(
                            label = "Array Spacing",
                            value = mod.arraySpacingX,
                            range = 0.6f..2.6f,
                            valueText = String.format("%.2f m", mod.arraySpacingX),
                            tag = "threed_mesh_slider_array_spacing",
                        ) { v -> onApplyMeshOperation(ThreeDMeshOperation.ARRAY, false) { it.copy(arraySpacingX = v) } }
                    }
                    ThreeDMeshOperation.REMESH -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (0..3).forEach { density ->
                                StudioFilterChip(
                                    label = if (density == 0) "Original" else "Voxel L$density",
                                    selected = mod.remeshDensity == density,
                                    testTag = "threed_mesh_remesh_$density",
                                    onClick = { onApplyMeshOperation(ThreeDMeshOperation.REMESH, true) { it.copy(remeshDensity = density) } },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (mod.appliedOps.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = NavySurface,
                border = BorderStroke(1.dp, NavyBorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Active Modifier Stack: ${mod.appliedOps.joinToString(" → ") { ThreeDMeshOperation.fromId(it).label }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}

@Composable
private fun ModelingSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    tag: String,
    onValueChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = TextSecondary,
            modifier = Modifier.width(86.dp),
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ProGold,
                activeTrackColor = ElectricBlueBright,
                inactiveTrackColor = NavySurface,
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(tag),
        )
        Text(
            text = valueText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.width(52.dp),
        )
    }
}
