package com.example.threed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * PART 2 · SECTION 6: VFX & Physics Simulation Studio Panel (All 13 Tools).
 *
 * Implements:
 * Particle System, Fire Simulation, Smoke Simulation, Explosion Effects, Rain Effects,
 * Snow Effects, Water Simulation, Cloth Simulation, Hair Simulation, Physics Simulation,
 * Collision Detection, Rigid Body, Soft Body.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDPart2VfxPhysicsPanel(
    sceneConfig: ThreeDSceneConfig,
    onUpdateVfxPhysics: (Boolean, (ThreeDVfxPhysicsConfig) -> ThreeDVfxPhysicsConfig) -> Unit,
    onTriggerExplosion: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTool by remember { mutableStateOf(ThreeDVfxPhysicsTool.PARTICLE_SYSTEM) }
    val vfx = sceneConfig.vfxPhysics

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("threed_p2_vfx_physics_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                Text("VFX & Physics Studio (13 Tools)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            }
            OutlinedButton(
                onClick = { onUpdateVfxPhysics(true) { ThreeDVfxPhysicsConfig() } },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, NavyBorder),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.testTag("threed_p2_vfx_reset_btn"),
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Reset", fontSize = 11.sp, color = TextSecondary)
            }
        }

        // All 13 VFX & Physics Tools Selector
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ThreeDVfxPhysicsTool.entries.forEach { tool ->
                StudioFilterChip(
                    label = tool.label,
                    selected = activeTool == tool,
                    testTag = "threed_p2_vfx_tool_${tool.id}",
                    onClick = { activeTool = tool },
                )
            }
        }

        // Active VFX / Physics Inspector Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(activeTool.label, style = MaterialTheme.typography.labelLarge, color = ProGold)

                when (activeTool) {
                    ThreeDVfxPhysicsTool.PARTICLE_SYSTEM -> {
                        Part2ToggleRow("Enable 3D Energy Particle System", vfx.particlesEnabled, "threed_p2_particles_toggle") { on ->
                            onUpdateVfxPhysics(true) { it.copy(particlesEnabled = on) }
                        }
                        ThreeDAxisSliderRow("Density", vfx.particleDensity.toFloat(), 6f..72f, "threed_p2_particles_density") { v ->
                            onUpdateVfxPhysics(false) { it.copy(particlesEnabled = true, particleDensity = v.roundToInt()) }
                        }
                    }

                    ThreeDVfxPhysicsTool.FIRE_SIMULATION -> {
                        Part2ToggleRow("Enable Volumetric Fire Flames", vfx.fireEnabled, "threed_p2_fire_toggle") { on ->
                            onUpdateVfxPhysics(true) { it.copy(fireEnabled = on) }
                        }
                        ThreeDAxisSliderRow("Flame Power", vfx.fireIntensity, 0.1f..1.5f, "threed_p2_fire_intensity") { v ->
                            onUpdateVfxPhysics(false) { it.copy(fireEnabled = true, fireIntensity = v) }
                        }
                    }

                    ThreeDVfxPhysicsTool.SMOKE_SIMULATION -> {
                        Part2ToggleRow("Enable Rising 3D Smoke Plumes", vfx.smokeEnabled, "threed_p2_smoke_toggle") { on ->
                            onUpdateVfxPhysics(true) { it.copy(smokeEnabled = on) }
                        }
                        ThreeDAxisSliderRow("Smoke Alpha", vfx.smokeOpacity, 0.1f..1.0f, "threed_p2_smoke_opacity") { v ->
                            onUpdateVfxPhysics(false) { it.copy(smokeEnabled = true, smokeOpacity = v) }
                        }
                    }

                    ThreeDVfxPhysicsTool.EXPLOSION_EFFECTS -> {
                        Part2ToggleRow("Enable Shockwave Explosion FX", vfx.explosionEnabled, "threed_p2_explosion_toggle") { on ->
                            onUpdateVfxPhysics(true) { it.copy(explosionEnabled = on) }
                        }
                        Button(
                            onClick = onTriggerExplosion,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson, contentColor = TextPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_p2_explosion_detonate_btn"),
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Detonate Explosion at Playhead", fontWeight = FontWeight.Bold)
                        }
                    }

                    ThreeDVfxPhysicsTool.RAIN_EFFECTS -> {
                        Part2ToggleRow("Enable Dynamic Rain Streaks", vfx.rainEnabled, "threed_p2_rain_toggle") { on ->
                            onUpdateVfxPhysics(true) { it.copy(rainEnabled = on) }
                        }
                        ThreeDAxisSliderRow("Rain Storm", vfx.rainIntensity, 0.1f..1.5f, "threed_p2_rain_intensity") { v ->
                            onUpdateVfxPhysics(false) { it.copy(rainEnabled = true, rainIntensity = v) }
                        }
                    }

                    ThreeDVfxPhysicsTool.SNOW_EFFECTS -> {
                        Part2ToggleRow("Enable Drifting Snowfall FX", vfx.snowEnabled, "threed_p2_snow_toggle") { on ->
                            onUpdateVfxPhysics(true) { it.copy(snowEnabled = on) }
                        }
                        ThreeDAxisSliderRow("Snowfall", vfx.snowIntensity, 0.1f..1.5f, "threed_p2_snow_intensity") { v ->
                            onUpdateVfxPhysics(false) { it.copy(snowEnabled = true, snowIntensity = v) }
                        }
                    }

                    ThreeDVfxPhysicsTool.WATER_SIMULATION -> {
                        Part2ToggleRow("Enable Fluid Ripple & Splash Simulation", vfx.waterSimEnabled, "threed_p2_water_sim_toggle") { on ->
                            onUpdateVfxPhysics(true) { it.copy(waterSimEnabled = on) }
                        }
                        Text("Simulates concentric water surface waves and splash ripples in real time.", fontSize = 11.sp, color = TextMuted)
                    }

                    ThreeDVfxPhysicsTool.CLOTH_SIMULATION -> {
                        Part2ToggleRow("Enable Wind Cloth Dynamics", vfx.clothSimEnabled, "threed_p2_cloth_toggle") { on ->
                            onUpdateVfxPhysics(true) { it.copy(clothSimEnabled = on) }
                        }
                        ThreeDAxisSliderRow("Wind Force", vfx.clothWindStrength, 0f..1.5f, "threed_p2_cloth_wind") { v ->
                            onUpdateVfxPhysics(false) { it.copy(clothSimEnabled = true, clothWindStrength = v) }
                        }
                    }

                    ThreeDVfxPhysicsTool.HAIR_SIMULATION -> {
                        Part2ToggleRow("Enable Secondary Hair Bounce", vfx.hairSimEnabled, "threed_p2_hair_toggle") { on ->
                            onUpdateVfxPhysics(true) { it.copy(hairSimEnabled = on) }
                        }
                        ThreeDAxisSliderRow("Hair Bounce", vfx.hairBounce, 0f..1.5f, "threed_p2_hair_bounce") { v ->
                            onUpdateVfxPhysics(false) { it.copy(hairSimEnabled = true, hairBounce = v) }
                        }
                    }

                    ThreeDVfxPhysicsTool.PHYSICS_SIMULATION -> {
                        Part2ToggleRow("Enable 3D Gravity & Physics Solver", vfx.physicsEnabled, "threed_p2_physics_toggle") { on ->
                            onUpdateVfxPhysics(true) {
                                it.copy(
                                    physicsEnabled = on,
                                    bodyType = if (on && it.bodyType == ThreeDPhysicsBodyType.NONE) ThreeDPhysicsBodyType.RIGID_BODY else it.bodyType,
                                )
                            }
                        }
                        ThreeDAxisSliderRow("Gravity", vfx.gravity, 0f..25f, "threed_p2_physics_gravity", suffix = "m/s²") { v ->
                            onUpdateVfxPhysics(false) { it.copy(physicsEnabled = true, gravity = v) }
                        }
                    }

                    ThreeDVfxPhysicsTool.COLLISION_DETECTION -> {
                        Part2ToggleRow("Enable Floor & Stage Collision Detection", vfx.collisionDetectionEnabled, "threed_p2_collision_toggle") { on ->
                            onUpdateVfxPhysics(true) { it.copy(collisionDetectionEnabled = on) }
                        }
                        ThreeDAxisSliderRow("Restitution", vfx.floorBounce, 0f..0.95f, "threed_p2_collision_bounce") { v ->
                            onUpdateVfxPhysics(false) { it.copy(collisionDetectionEnabled = true, floorBounce = v) }
                        }
                    }

                    ThreeDVfxPhysicsTool.RIGID_BODY -> {
                        Part2ToggleRow("Assign Rigid Body Dynamics", vfx.bodyType == ThreeDPhysicsBodyType.RIGID_BODY && vfx.physicsEnabled, "threed_p2_rigid_toggle") { on ->
                            onUpdateVfxPhysics(true) {
                                it.copy(
                                    physicsEnabled = on,
                                    bodyType = if (on) ThreeDPhysicsBodyType.RIGID_BODY else ThreeDPhysicsBodyType.NONE,
                                )
                            }
                        }
                        Text("Simulates solid gravity fall, rotational inertia tumble, and floor rebound.", fontSize = 11.sp, color = TextMuted)
                    }

                    ThreeDVfxPhysicsTool.SOFT_BODY -> {
                        Part2ToggleRow("Assign Soft Body Elastic Deformation", vfx.bodyType == ThreeDPhysicsBodyType.SOFT_BODY && vfx.physicsEnabled, "threed_p2_soft_toggle") { on ->
                            onUpdateVfxPhysics(true) {
                                it.copy(
                                    physicsEnabled = on,
                                    bodyType = if (on) ThreeDPhysicsBodyType.SOFT_BODY else ThreeDPhysicsBodyType.NONE,
                                )
                            }
                        }
                        ThreeDAxisSliderRow("Squishiness", vfx.softBodySquish, 0f..0.75f, "threed_p2_soft_squish") { v ->
                            onUpdateVfxPhysics(false) {
                                it.copy(
                                    physicsEnabled = true,
                                    bodyType = ThreeDPhysicsBodyType.SOFT_BODY,
                                    softBodySquish = v,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * PART 2 · SECTION 7: 3D Editing & Transform Studio Panel (All 15 Tools).
 *
 * Implements:
 * Move, Rotate, Scale, Duplicate, Delete, Snap, Align, Group, Parent, Unparent,
 * Transform, Local Axis, World Axis, Object Lock, Object Visibility.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDPart2EditingTransformPanel(
    layers: List<ThreeDLayerSpec>,
    selectedLayer: ThreeDLayerSpec?,
    onUpdateTransform: ((ThreeDTransform) -> ThreeDTransform) -> Unit,
    onNudgeTransform: (dx: Float, dy: Float, dz: Float, dRotX: Float, dRotY: Float, dRotZ: Float, dScale: Float) -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onAlignSelected: (ThreeDAlignTarget) -> Unit,
    onGroupSelected: (String?) -> Unit,
    onParentSelected: (String?) -> Unit,
    onUpdateHierarchyMeta: (Boolean, (ThreeDLayerHierarchyMeta) -> ThreeDLayerHierarchyMeta) -> Unit,
    onToggleLockSelected: () -> Unit,
    onToggleVisibilitySelected: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTool by remember { mutableStateOf(ThreeDEditingTool.MOVE) }
    val transform = selectedLayer?.baseTransform ?: ThreeDTransform()
    val meta = selectedLayer?.hierarchyMeta ?: ThreeDLayerHierarchyMeta()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("threed_p2_editing_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.OpenWith, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                Text("3D Editing & Transform (15 Tools)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            }
            Text(
                text = meta.transformSpace.label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = ProGold,
            )
        }

        // All 15 3D Editing & Transform Tools Selector
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ThreeDEditingTool.entries.forEach { tool ->
                StudioFilterChip(
                    label = tool.label,
                    selected = activeTool == tool,
                    testTag = "threed_p2_edit_tool_${tool.id}",
                    onClick = {
                        activeTool = tool
                        when (tool) {
                            ThreeDEditingTool.LOCAL_AXIS -> onUpdateHierarchyMeta(true) { it.copy(transformSpace = ThreeDTransformSpace.LOCAL) }
                            ThreeDEditingTool.WORLD_AXIS -> onUpdateHierarchyMeta(true) { it.copy(transformSpace = ThreeDTransformSpace.WORLD) }
                            ThreeDEditingTool.UNPARENT -> onParentSelected(null)
                            else -> Unit
                        }
                    },
                )
            }
        }

        // Active Editing Tool Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val targetName = selectedLayer?.label ?: "No Selection"
                Text("${activeTool.label} · $targetName", style = MaterialTheme.typography.labelLarge, color = ProGold)

                when (activeTool) {
                    ThreeDEditingTool.MOVE -> {
                        ThreeDAxisSliderRow("Pos X", transform.posX, -3.5f..3.5f, "threed_p2_move_x", suffix = "m") { v ->
                            onUpdateTransform { it.copy(posX = v) }
                        }
                        ThreeDAxisSliderRow("Pos Y", transform.posY, -1.5f..3.5f, "threed_p2_move_y", suffix = "m") { v ->
                            onUpdateTransform { it.copy(posY = v) }
                        }
                        ThreeDAxisSliderRow("Pos Z", transform.posZ, -3.5f..3.5f, "threed_p2_move_z", suffix = "m") { v ->
                            onUpdateTransform { it.copy(posZ = v) }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val step = if (meta.snapEnabled) meta.snapGridStep else 0.25f
                            OutlinedButton(onClick = { onNudgeTransform(-step, 0f, 0f, 0f, 0f, 0f, 0f) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                                Text("-X", fontSize = 11.sp, color = ElectricCyan)
                            }
                            OutlinedButton(onClick = { onNudgeTransform(step, 0f, 0f, 0f, 0f, 0f, 0f) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                                Text("+X", fontSize = 11.sp, color = ElectricCyan)
                            }
                            OutlinedButton(onClick = { onNudgeTransform(0f, step, 0f, 0f, 0f, 0f, 0f) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                                Text("+Y", fontSize = 11.sp, color = ProGold)
                            }
                            OutlinedButton(onClick = { onNudgeTransform(0f, 0f, step, 0f, 0f, 0f, 0f) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                                Text("+Z", fontSize = 11.sp, color = TextPrimary)
                            }
                        }
                    }

                    ThreeDEditingTool.ROTATE -> {
                        ThreeDAxisSliderRow("Rot X", transform.rotX, -180f..180f, "threed_p2_rot_x", suffix = "°") { v ->
                            onUpdateTransform { it.copy(rotX = v) }
                        }
                        ThreeDAxisSliderRow("Rot Y", transform.rotY, -180f..180f, "threed_p2_rot_y", suffix = "°") { v ->
                            onUpdateTransform { it.copy(rotY = v) }
                        }
                        ThreeDAxisSliderRow("Rot Z", transform.rotZ, -180f..180f, "threed_p2_rot_z", suffix = "°") { v ->
                            onUpdateTransform { it.copy(rotZ = v) }
                        }
                    }

                    ThreeDEditingTool.SCALE -> {
                        val avgScale = (transform.scaleX + transform.scaleY + transform.scaleZ) / 3f
                        ThreeDAxisSliderRow("Uniform", avgScale, 0.25f..2.5f, "threed_p2_scale_uniform", suffix = "x") { v ->
                            onUpdateTransform { it.copy(scaleX = v, scaleY = v, scaleZ = v) }
                        }
                        ThreeDAxisSliderRow("Scale X", transform.scaleX, 0.25f..3.0f, "threed_p2_scale_x", suffix = "x") { v ->
                            onUpdateTransform { it.copy(scaleX = v) }
                        }
                        ThreeDAxisSliderRow("Scale Y", transform.scaleY, 0.25f..3.0f, "threed_p2_scale_y", suffix = "x") { v ->
                            onUpdateTransform { it.copy(scaleY = v) }
                        }
                        ThreeDAxisSliderRow("Scale Z", transform.scaleZ, 0.25f..3.0f, "threed_p2_scale_z", suffix = "x") { v ->
                            onUpdateTransform { it.copy(scaleZ = v) }
                        }
                    }

                    ThreeDEditingTool.DUPLICATE -> {
                        Button(
                            onClick = onDuplicateSelected,
                            enabled = selectedLayer != null,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_p2_edit_duplicate_btn"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Duplicate '$targetName'", fontWeight = FontWeight.Bold)
                        }
                    }

                    ThreeDEditingTool.DELETE -> {
                        Button(
                            onClick = onDeleteSelected,
                            enabled = layers.size > 1 && selectedLayer != null,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson, contentColor = TextPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_p2_edit_delete_btn"),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete '$targetName'", fontWeight = FontWeight.Bold)
                        }
                    }

                    ThreeDEditingTool.SNAP -> {
                        Part2ToggleRow("Enable 3D Grid Snapping", meta.snapEnabled, "threed_p2_snap_toggle") { on ->
                            onUpdateHierarchyMeta(true) { it.copy(snapEnabled = on) }
                        }
                        ThreeDAxisSliderRow("Grid Step", meta.snapGridStep, 0.05f..1.0f, "threed_p2_snap_step", suffix = "m") { v ->
                            onUpdateHierarchyMeta(false) { it.copy(snapEnabled = true, snapGridStep = v) }
                        }
                    }

                    ThreeDEditingTool.ALIGN -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDAlignTarget.entries.forEach { target ->
                                OutlinedButton(
                                    onClick = { onAlignSelected(target) },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, ElectricCyan),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("threed_p2_align_${target.id}"),
                                ) {
                                    Text(target.label, fontSize = 11.sp, color = ElectricCyan)
                                }
                            }
                        }
                    }

                    ThreeDEditingTool.GROUP -> {
                        Text("Current Group: ${meta.groupId ?: "Ungrouped"}", fontSize = 11.sp, color = ElectricCyan)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Hero Cast", "Stage Props", "Vehicles", "VFX Rig").forEach { grp ->
                                StudioFilterChip(
                                    label = grp,
                                    selected = meta.groupId == grp,
                                    testTag = "threed_p2_group_${grp.lowercase().replace(" ", "_")}",
                                    onClick = { onGroupSelected(grp) },
                                )
                            }
                            StudioFilterChip(
                                label = "Ungroup",
                                selected = meta.groupId == null,
                                testTag = "threed_p2_group_none",
                                onClick = { onGroupSelected(null) },
                            )
                        }
                    }

                    ThreeDEditingTool.PARENT -> {
                        val others = layers.filter { it.layerId != selectedLayer?.layerId }
                        val currentParentName = layers.firstOrNull { it.layerId == meta.parentLayerId }?.label ?: "World Root"
                        Text("Current Parent: $currentParentName", fontSize = 11.sp, color = ElectricCyan)
                        if (others.isEmpty()) {
                            Text("Add another 3D object or character to establish parent-child transform inheritance.", fontSize = 11.sp, color = TextMuted)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                others.forEach { cand ->
                                    StudioFilterChip(
                                        label = "Parent → ${cand.label}",
                                        selected = meta.parentLayerId == cand.layerId,
                                        testTag = "threed_p2_parent_${cand.layerId}",
                                        onClick = { onParentSelected(cand.layerId) },
                                    )
                                }
                            }
                        }
                    }

                    ThreeDEditingTool.UNPARENT -> {
                        val hasParent = meta.parentLayerId != null
                        Button(
                            onClick = { onParentSelected(null) },
                            enabled = hasParent,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_p2_unparent_btn"),
                        ) {
                            Text(if (hasParent) "Unparent '$targetName' to World Root" else "'$targetName' is already at World Root", fontWeight = FontWeight.Bold)
                        }
                    }

                    ThreeDEditingTool.TRANSFORM -> {
                        Text(
                            text = "Pos (${"%.2f".format(transform.posX)}, ${"%.2f".format(transform.posY)}, ${"%.2f".format(transform.posZ)}) · " +
                                "Rot (${transform.rotX.toInt()}°, ${transform.rotY.toInt()}°, ${transform.rotZ.toInt()}°) · " +
                                "Scale (${"%.2f".format(transform.scaleX)}, ${"%.2f".format(transform.scaleY)}, ${"%.2f".format(transform.scaleZ)})",
                            fontSize = 11.sp,
                            color = ElectricCyan,
                        )
                        OutlinedButton(
                            onClick = { onUpdateTransform { ThreeDTransform() } },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ProGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_p2_transform_reset_btn"),
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset All XYZ Transforms", color = ProGold, fontWeight = FontWeight.Bold)
                        }
                    }

                    ThreeDEditingTool.LOCAL_AXIS -> {
                        Part2ToggleRow("Use Local Object Axis Coordinates", meta.transformSpace == ThreeDTransformSpace.LOCAL, "threed_p2_local_axis_toggle") { on ->
                            onUpdateHierarchyMeta(true) {
                                it.copy(transformSpace = if (on) ThreeDTransformSpace.LOCAL else ThreeDTransformSpace.WORLD)
                            }
                        }
                        Text("Move nudges translate along the object's own rotated Y facing direction.", fontSize = 11.sp, color = TextSecondary)
                    }

                    ThreeDEditingTool.WORLD_AXIS -> {
                        Part2ToggleRow("Use Global World Axis Coordinates", meta.transformSpace == ThreeDTransformSpace.WORLD, "threed_p2_world_axis_toggle") { on ->
                            onUpdateHierarchyMeta(true) {
                                it.copy(transformSpace = if (on) ThreeDTransformSpace.WORLD else ThreeDTransformSpace.LOCAL)
                            }
                        }
                        Text("Move nudges align strictly to the 3D stage's global X / Y / Z axes.", fontSize = 11.sp, color = TextSecondary)
                    }

                    ThreeDEditingTool.OBJECT_LOCK -> {
                        Part2ToggleRow("Lock '$targetName' Against Edits", selectedLayer?.isLocked == true, "threed_p2_obj_lock_toggle") {
                            onToggleLockSelected()
                        }
                    }

                    ThreeDEditingTool.OBJECT_VISIBILITY -> {
                        Part2ToggleRow("Show '$targetName' in 3D Viewport", selectedLayer?.isVisible == true, "threed_p2_obj_vis_toggle") {
                            onToggleVisibilitySelected()
                        }
                    }
                }
            }
        }
    }
}
