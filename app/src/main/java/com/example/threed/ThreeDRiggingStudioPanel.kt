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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * PART 1 · SECTION 5: 3D Rigging Studio Panel.
 *
 * Implements all 10 required Rigging Studio tools:
 * 1. Add Skeleton    6. Auto Rigging
 * 2. Bone Creation   7. Skin Binding
 * 3. Bone Editing    8. Weight Painting
 * 4. IK Controller   9. Joint Control
 * 5. FK Controller  10. Facial Rigging
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDRiggingStudioPanel(
    selectedLayer: ThreeDLayerSpec?,
    onAddSkeleton: () -> Unit,
    onAddChildBone: (String) -> Unit,
    onAutoRig: () -> Unit,
    onToggleSkinBinding: () -> Unit,
    onUpdateRig: (Boolean, (ThreeDRigSpec) -> ThreeDRigSpec) -> Unit,
    onUpdateFacialRig: (jawOpen: Float?, browRaise: Float?, smile: Float?, blink: Float?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTool by remember { mutableStateOf(ThreeDRiggingTool.ADD_SKELETON) }
    var newBoneName by remember { mutableStateOf("Tail / Cape Bone") }
    val rig = selectedLayer?.rigSpec ?: ThreeDRigSpec()
    val activeBone = rig.activeBone

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("threed_rigging_studio_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header + Live Rig Telemetry
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("3D Rigging Studio", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(
                    text = if (rig.hasSkeleton) {
                        "${rig.bones.size} Bones · ${rig.controlMode.label} · ${if (rig.skinBound) "Skin Bound" else "Unbound"}"
                    } else {
                        "No skeleton attached — tap Add Skeleton or Auto Rigging"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (rig.skinBound) StatusEmerald else ElectricCyan,
                )
            }
            Surface(
                onClick = { onUpdateRig(false) { it.copy(showBonesOverlay = !it.showBonesOverlay) } },
                shape = RoundedCornerShape(10.dp),
                color = if (rig.showBonesOverlay) ElectricBlueContainer else NavyCard,
                border = BorderStroke(1.dp, if (rig.showBonesOverlay) ProGold else NavyBorder),
                modifier = Modifier.testTag("threed_rig_toggle_bones_overlay"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, tint = if (rig.showBonesOverlay) ProGold else TextSecondary, modifier = Modifier.size(15.dp))
                    Text("Bones", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (rig.showBonesOverlay) ProGold else TextSecondary)
                }
            }
        }

        // All 10 Rigging Studio Tools selector
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ThreeDRiggingTool.entries.forEach { tool ->
                StudioFilterChip(
                    label = tool.label,
                    selected = activeTool == tool,
                    testTag = "threed_rig_tool_${tool.id}",
                    onClick = { activeTool = tool },
                )
            }
        }

        // Active Rigging Tool Inspector Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavyCard,
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("threed_rig_active_card"),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Hub, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                    Column {
                        Text(activeTool.label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Text(activeTool.description, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }

                when (activeTool) {
                    ThreeDRiggingTool.ADD_SKELETON -> {
                        Button(
                            onClick = onAddSkeleton,
                            enabled = selectedLayer != null,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_rig_add_skeleton_btn"),
                        ) {
                            Icon(Icons.Rounded.Hub, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (rig.hasSkeleton) "Rebuild 12-Bone 3D Skeleton" else "Add 12-Bone 3D Skeleton", fontWeight = FontWeight.Bold)
                        }
                        if (rig.hasSkeleton) {
                            Text(
                                text = "Armature: ${rig.bones.joinToString(", ") { it.name }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                        }
                    }

                    ThreeDRiggingTool.BONE_CREATION -> {
                        Text(
                            text = "Parent Joint: ${activeBone?.name ?: "Root Pelvis"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                        )
                        OutlinedTextField(
                            value = newBoneName,
                            onValueChange = { newBoneName = it.take(28) },
                            singleLine = true,
                            label = { Text("New Bone Name", color = TextSecondary, fontSize = 11.sp) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ProGold,
                                unfocusedBorderColor = NavyBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_rig_new_bone_input"),
                        )
                        Button(
                            onClick = { onAddChildBone(newBoneName) },
                            enabled = selectedLayer != null,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_rig_create_bone_btn"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Child Bone", fontWeight = FontWeight.Bold)
                        }
                    }

                    ThreeDRiggingTool.BONE_EDITING -> {
                        if (!rig.hasSkeleton || rig.bones.isEmpty()) {
                            OutlinedButton(onClick = onAddSkeleton, modifier = Modifier.fillMaxWidth()) {
                                Text("Attach Skeleton First", color = ProGold)
                            }
                        } else {
                            BonePickerRow(
                                bones = rig.bones,
                                activeBoneId = rig.activeBoneId,
                                onSelect = { id -> onUpdateRig(false) { it.copy(activeBoneId = id, showBonesOverlay = true) } },
                            )
                            if (activeBone != null) {
                                RigSliderRow(
                                    label = "Roll / Rot Z",
                                    value = activeBone.rotZ,
                                    range = -90f..90f,
                                    valueText = "${activeBone.rotZ.roundToInt()}°",
                                    tag = "threed_rig_bone_edit_rz",
                                ) { v ->
                                    onUpdateRig(false) { r -> r.updateBone(activeBone.id) { it.copy(rotZ = v) } }
                                }
                                RigSliderRow(
                                    label = "Pitch / Rot X",
                                    value = activeBone.rotX,
                                    range = -90f..90f,
                                    valueText = "${activeBone.rotX.roundToInt()}°",
                                    tag = "threed_rig_bone_edit_rx",
                                ) { v ->
                                    onUpdateRig(false) { r -> r.updateBone(activeBone.id) { it.copy(rotX = v) } }
                                }
                                RigSliderRow(
                                    label = "Bone Tail Y",
                                    value = activeBone.tail.y,
                                    range = 0.05f..2.2f,
                                    valueText = String.format("%.2fm", activeBone.tail.y),
                                    tag = "threed_rig_bone_edit_tail_y",
                                ) { v ->
                                    onUpdateRig(false) { r ->
                                        r.updateBone(activeBone.id) { it.copy(tail = it.tail.copy(y = v)) }
                                    }
                                }
                            }
                        }
                    }

                    ThreeDRiggingTool.IK_CONTROLLER -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDRigControlMode.entries.forEach { mode ->
                                StudioFilterChip(
                                    label = mode.label,
                                    selected = rig.controlMode == mode,
                                    testTag = "threed_rig_mode_${mode.id}",
                                    onClick = {
                                        onUpdateRig(true) {
                                            it.copy(
                                                hasSkeleton = true,
                                                showBonesOverlay = true,
                                                skinBound = true,
                                                bones = if (it.bones.isEmpty()) ThreeDRigSpec.createHumanoidSkeleton() else it.bones,
                                                controlMode = mode,
                                            )
                                        }
                                    },
                                )
                            }
                        }
                        RigSliderRow(
                            label = "Left Hand IK",
                            value = rig.ikLeftHandY,
                            range = -0.6f..0.8f,
                            valueText = String.format("%+.2f", rig.ikLeftHandY),
                            tag = "threed_rig_ik_lh",
                        ) { v ->
                            onUpdateRig(false) {
                                it.copy(
                                    hasSkeleton = true,
                                    showBonesOverlay = true,
                                    skinBound = true,
                                    bones = if (it.bones.isEmpty()) ThreeDRigSpec.createHumanoidSkeleton() else it.bones,
                                    ikLeftHandY = v,
                                )
                            }
                        }
                        RigSliderRow(
                            label = "Right Hand IK",
                            value = rig.ikRightHandY,
                            range = -0.6f..0.8f,
                            valueText = String.format("%+.2f", rig.ikRightHandY),
                            tag = "threed_rig_ik_rh",
                        ) { v ->
                            onUpdateRig(false) {
                                it.copy(
                                    hasSkeleton = true,
                                    showBonesOverlay = true,
                                    skinBound = true,
                                    bones = if (it.bones.isEmpty()) ThreeDRigSpec.createHumanoidSkeleton() else it.bones,
                                    ikRightHandY = v,
                                )
                            }
                        }
                        RigSliderRow(
                            label = "Left Foot IK",
                            value = rig.ikLeftFootY,
                            range = -0.3f..0.6f,
                            valueText = String.format("%+.2f", rig.ikLeftFootY),
                            tag = "threed_rig_ik_lf",
                        ) { v -> onUpdateRig(false) { it.copy(hasSkeleton = true, skinBound = true, ikLeftFootY = v) } }
                        RigSliderRow(
                            label = "Right Foot IK",
                            value = rig.ikRightFootY,
                            range = -0.3f..0.6f,
                            valueText = String.format("%+.2f", rig.ikRightFootY),
                            tag = "threed_rig_ik_rf",
                        ) { v -> onUpdateRig(false) { it.copy(hasSkeleton = true, skinBound = true, ikRightFootY = v) } }
                    }

                    ThreeDRiggingTool.FK_CONTROLLER -> {
                        if (!rig.hasSkeleton || rig.bones.isEmpty()) {
                            OutlinedButton(onClick = onAddSkeleton, modifier = Modifier.fillMaxWidth()) {
                                Text("Attach Skeleton for FK Control", color = ProGold)
                            }
                        } else {
                            BonePickerRow(
                                bones = rig.bones,
                                activeBoneId = rig.activeBoneId,
                                onSelect = { id ->
                                    onUpdateRig(false) {
                                        it.copy(
                                            activeBoneId = id,
                                            controlMode = ThreeDRigControlMode.FK,
                                            showBonesOverlay = true,
                                        )
                                    }
                                },
                            )
                            if (activeBone != null) {
                                RigSliderRow(
                                    label = "FK Rot X",
                                    value = activeBone.rotX,
                                    range = -110f..110f,
                                    valueText = "${activeBone.rotX.roundToInt()}°",
                                    tag = "threed_rig_fk_rx",
                                ) { v ->
                                    onUpdateRig(false) { r ->
                                        r.copy(controlMode = ThreeDRigControlMode.FK, skinBound = true)
                                            .updateBone(activeBone.id) { it.copy(rotX = v) }
                                    }
                                }
                                RigSliderRow(
                                    label = "FK Rot Y",
                                    value = activeBone.rotY,
                                    range = -110f..110f,
                                    valueText = "${activeBone.rotY.roundToInt()}°",
                                    tag = "threed_rig_fk_ry",
                                ) { v ->
                                    onUpdateRig(false) { r ->
                                        r.copy(controlMode = ThreeDRigControlMode.FK, skinBound = true)
                                            .updateBone(activeBone.id) { it.copy(rotY = v) }
                                    }
                                }
                                RigSliderRow(
                                    label = "FK Rot Z",
                                    value = activeBone.rotZ,
                                    range = -110f..110f,
                                    valueText = "${activeBone.rotZ.roundToInt()}°",
                                    tag = "threed_rig_fk_rz",
                                ) { v ->
                                    onUpdateRig(false) { r ->
                                        r.copy(controlMode = ThreeDRigControlMode.FK, skinBound = true)
                                            .updateBone(activeBone.id) { it.copy(rotZ = v) }
                                    }
                                }
                            }
                        }
                    }

                    ThreeDRiggingTool.AUTO_RIGGING -> {
                        Button(
                            onClick = onAutoRig,
                            enabled = selectedLayer != null,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_rig_auto_rig_btn"),
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Run One-Tap Auto Rigging", fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = if (rig.autoRigged) {
                                "Status: Auto-Rigged to character proportions · Ready for IK/FK animation."
                            } else {
                                "Automatically aligns all 12 joints to character height & torso scale and binds skin."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (rig.autoRigged) StatusEmerald else TextSecondary,
                        )
                    }

                    ThreeDRiggingTool.SKIN_BINDING -> {
                        Button(
                            onClick = onToggleSkinBinding,
                            enabled = selectedLayer != null,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (rig.skinBound) StatusEmerald else ElectricBlue,
                                contentColor = if (rig.skinBound) NavyVoid else TextPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_rig_skin_bind_btn"),
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (rig.skinBound) "Skin Bound (Tap to Unbind)" else "Bind 3D Mesh Skin to Armature", fontWeight = FontWeight.Bold)
                        }
                    }

                    ThreeDRiggingTool.WEIGHT_PAINTING -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Live 3D Weight Heatmap", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Switch(
                                checked = rig.showWeightHeatmap,
                                onCheckedChange = { on ->
                                    onUpdateRig(true) {
                                        it.copy(
                                            hasSkeleton = true,
                                            showBonesOverlay = true,
                                            showWeightHeatmap = on,
                                            bones = if (it.bones.isEmpty()) ThreeDRigSpec.createHumanoidSkeleton() else it.bones,
                                        )
                                    }
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = ProGold, checkedTrackColor = ElectricBlueContainer),
                                modifier = Modifier.testTag("threed_rig_heatmap_switch"),
                            )
                        }
                        if (rig.bones.isNotEmpty()) {
                            BonePickerRow(
                                bones = rig.bones,
                                activeBoneId = rig.activeBoneId,
                                onSelect = { id -> onUpdateRig(false) { it.copy(activeBoneId = id, showWeightHeatmap = true) } },
                            )
                        }
                        RigSliderRow(
                            label = "Brush Radius",
                            value = rig.weightBrushRadius,
                            range = 0.1f..1.0f,
                            valueText = "${(rig.weightBrushRadius * 100f).roundToInt()}%",
                            tag = "threed_rig_weight_radius",
                        ) { v -> onUpdateRig(false) { it.copy(weightBrushRadius = v, showWeightHeatmap = true) } }
                        RigSliderRow(
                            label = "Weight Power",
                            value = rig.weightBrushStrength,
                            range = 0.05f..1.0f,
                            valueText = "${(rig.weightBrushStrength * 100f).roundToInt()}%",
                            tag = "threed_rig_weight_strength",
                        ) { v ->
                            onUpdateRig(false) { r ->
                                val id = r.activeBoneId
                                r.copy(weightBrushStrength = v, showWeightHeatmap = true)
                                    .updateBone(id) { it.copy(weight = v) }
                            }
                        }
                    }

                    ThreeDRiggingTool.JOINT_CONTROL -> {
                        val quickJoints = listOf("head" to "Head", "spine" to "Spine", "arm_l" to "L Arm", "arm_r" to "R Arm", "leg_l" to "L Leg", "leg_r" to "R Leg")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            quickJoints.forEach { (id, label) ->
                                StudioFilterChip(
                                    label = label,
                                    selected = rig.activeBoneId == id,
                                    testTag = "threed_rig_joint_$id",
                                    onClick = {
                                        onUpdateRig(false) {
                                            it.copy(
                                                hasSkeleton = true,
                                                showBonesOverlay = true,
                                                skinBound = true,
                                                bones = if (it.bones.isEmpty()) ThreeDRigSpec.createHumanoidSkeleton() else it.bones,
                                                activeBoneId = id,
                                            )
                                        }
                                    },
                                )
                            }
                        }
                        val targetBone = rig.activeBone
                        if (targetBone != null) {
                            RigSliderRow(
                                label = "${targetBone.name} Bend",
                                value = targetBone.rotZ,
                                range = -95f..95f,
                                valueText = "${targetBone.rotZ.roundToInt()}°",
                                tag = "threed_rig_joint_bend",
                            ) { v ->
                                onUpdateRig(false) { r ->
                                    r.copy(skinBound = true).updateBone(targetBone.id) { it.copy(rotZ = v) }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                onUpdateRig(true) { r ->
                                    r.copy(
                                        ikLeftHandY = 0f,
                                        ikRightHandY = 0f,
                                        ikLeftFootY = 0f,
                                        ikRightFootY = 0f,
                                        bones = r.bones.map { it.copy(rotX = 0f, rotY = 0f, rotZ = 0f) },
                                    )
                                }
                            },
                            border = BorderStroke(1.dp, NavyBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_rig_reset_pose_btn"),
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset All Joints to T-Pose", color = ElectricCyan, fontSize = 12.sp)
                        }
                    }

                    ThreeDRiggingTool.FACIAL_RIGGING -> {
                        RigSliderRow(
                            label = "Jaw Open",
                            value = rig.facialJawOpen,
                            range = 0f..1f,
                            valueText = "${(rig.facialJawOpen * 100f).roundToInt()}%",
                            tag = "threed_rig_face_jaw",
                        ) { v -> onUpdateFacialRig(v, null, null, null) }
                        RigSliderRow(
                            label = "Brow Raise",
                            value = rig.facialBrowRaise,
                            range = -1f..1f,
                            valueText = "${(rig.facialBrowRaise * 100f).roundToInt()}%",
                            tag = "threed_rig_face_brow",
                        ) { v -> onUpdateFacialRig(null, v, null, null) }
                        RigSliderRow(
                            label = "Smile Rig",
                            value = rig.facialSmile,
                            range = 0f..1f,
                            valueText = "${(rig.facialSmile * 100f).roundToInt()}%",
                            tag = "threed_rig_face_smile",
                        ) { v -> onUpdateFacialRig(null, null, v, null) }
                        RigSliderRow(
                            label = "Eyelid Blink",
                            value = rig.facialBlink,
                            range = 0f..1f,
                            valueText = "${(rig.facialBlink * 100f).roundToInt()}%",
                            tag = "threed_rig_face_blink",
                        ) { v -> onUpdateFacialRig(null, null, null, v) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BonePickerRow(
    bones: List<ThreeDBoneNode>,
    activeBoneId: String,
    onSelect: (String) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        bones.forEach { bone ->
            StudioFilterChip(
                label = bone.name,
                selected = bone.id == activeBoneId,
                testTag = "threed_rig_bone_${bone.id}",
                onClick = { onSelect(bone.id) },
            )
        }
    }
}

@Composable
private fun RigSliderRow(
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
            modifier = Modifier.width(46.dp),
        )
    }
}
