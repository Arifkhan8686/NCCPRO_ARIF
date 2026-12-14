package com.example.threed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.core.TimeFormatter
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * PART 2 · SECTION 2: Camera Studio Panel (All 10 Camera Tools).
 *
 * Implements:
 * Add Camera, Camera Movement, Camera Rotation, Camera Zoom, Camera Focus,
 * Depth of Field, Follow Camera, Tracking Camera, Camera Shake, Multiple Cameras.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDPart2CameraStudioPanel(
    sceneConfig: ThreeDSceneConfig,
    layers: List<ThreeDLayerSpec>,
    playheadMs: Long,
    onAddCamera: () -> Unit,
    onSelectCamera: (String) -> Unit,
    onDeleteCamera: (String) -> Unit,
    onUpdateActiveCamera: (Boolean, (ThreeDCameraRig) -> ThreeDCameraRig) -> Unit,
    onUpdateSceneConfig: ((ThreeDSceneConfig) -> ThreeDSceneConfig) -> Unit,
    onResetCamera: () -> Unit,
    onJumpToTime: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTool by remember { mutableStateOf(ThreeDCameraTool.MULTIPLE_CAMERAS) }
    val multi = sceneConfig.multiCamera
    val cam = multi.activeCamera

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("threed_p2_camera_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header + Quick Add Camera & Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Videocam, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                Text("Camera Studio (10 Tools)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onAddCamera,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, ProGold),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("threed_p2_cam_add_quick_btn"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = ProGold, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Cam", fontSize = 11.sp, color = ProGold)
                }
                OutlinedButton(
                    onClick = onResetCamera,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("threed_p2_cam_reset_btn"),
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset Camera", tint = TextSecondary, modifier = Modifier.size(14.dp))
                }
            }
        }

        // All 10 Camera Tools Selector
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ThreeDCameraTool.entries.forEach { tool ->
                StudioFilterChip(
                    label = tool.label,
                    selected = activeTool == tool,
                    testTag = "threed_p2_cam_tool_${tool.id}",
                    onClick = { activeTool = tool },
                )
            }
        }

        // Active Camera Tool Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${activeTool.label} · ${cam.name}", style = MaterialTheme.typography.labelLarge, color = ProGold)

                when (activeTool) {
                    ThreeDCameraTool.ADD_CAMERA,
                    ThreeDCameraTool.MULTIPLE_CAMERAS,
                    -> {
                        Button(
                            onClick = onAddCamera,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_p2_cam_add_btn"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add New 3D Camera (${multi.cameras.size} active)", fontWeight = FontWeight.Bold)
                        }
                        multi.cameras.forEach { rig ->
                            val isSelected = rig.id == multi.activeCameraId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isSelected) ElectricBlueContainer else NavyCard, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${rig.name} (${rig.mode.label})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) ProGold else TextPrimary,
                                    )
                                    Text(
                                        text = "Yaw ${rig.yawDeg.toInt()}° · Zoom ${"%.1f".format(rig.zoomDistance)}m · DOF ${if (rig.dofEnabled) "ON" else "OFF"}",
                                        fontSize = 10.sp,
                                        color = ElectricCyan,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(
                                        onClick = { onSelectCamera(rig.id) },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (isSelected) ProGold else ElectricCyan),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("threed_p2_cam_select_${rig.id}"),
                                    ) {
                                        Text(if (isSelected) "Active" else "Switch", fontSize = 10.sp, color = if (isSelected) ProGold else ElectricCyan)
                                    }
                                    if (multi.cameras.size > 1) {
                                        IconButton(
                                            onClick = { onDeleteCamera(rig.id) },
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete camera", tint = StatusCrimson, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ThreeDCameraTool.CAMERA_MOVEMENT -> {
                        ThreeDAxisSliderRow("Pan X", cam.panX, -5f..5f, "threed_p2_cam_pan_x") { v ->
                            onUpdateActiveCamera(false) { it.copy(panX = v) }
                        }
                        ThreeDAxisSliderRow("Pan Y", cam.panY, -3f..4f, "threed_p2_cam_pan_y") { v ->
                            onUpdateActiveCamera(false) { it.copy(panY = v) }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDCameraMode.entries.forEach { mode ->
                                StudioFilterChip(
                                    label = mode.label,
                                    selected = sceneConfig.cameraMode == mode,
                                    testTag = "threed_p2_cam_mode_${mode.id}",
                                    onClick = { onUpdateActiveCamera(true) { it.copy(mode = mode, followEnabled = false, trackingEnabled = false) } },
                                )
                            }
                        }
                    }

                    ThreeDCameraTool.CAMERA_ROTATION -> {
                        ThreeDAxisSliderRow("Yaw", cam.yawDeg, -180f..180f, "threed_p2_cam_yaw", suffix = "°") { v ->
                            onUpdateActiveCamera(false) { it.copy(yawDeg = v) }
                        }
                        ThreeDAxisSliderRow("Pitch", cam.pitchDeg, -25f..82f, "threed_p2_cam_pitch", suffix = "°") { v ->
                            onUpdateActiveCamera(false) { it.copy(pitchDeg = v) }
                        }
                        ThreeDAxisSliderRow("Roll", cam.rollDeg, -90f..90f, "threed_p2_cam_roll", suffix = "°") { v ->
                            onUpdateActiveCamera(false) { it.copy(rollDeg = v) }
                        }
                    }

                    ThreeDCameraTool.CAMERA_ZOOM -> {
                        ThreeDAxisSliderRow("Zoom Dist", cam.zoomDistance, 2.0f..14.0f, "threed_p2_cam_zoom", suffix = "m") { v ->
                            onUpdateActiveCamera(false) { it.copy(zoomDistance = v) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip("Close-Up (3m)", cam.zoomDistance <= 3.3f, "threed_p2_zoom_close") {
                                onUpdateActiveCamera(true) { it.copy(zoomDistance = 3.0f) }
                            }
                            StudioFilterChip("Medium (5m)", cam.zoomDistance in 4.6f..5.5f, "threed_p2_zoom_med") {
                                onUpdateActiveCamera(true) { it.copy(zoomDistance = 5.0f) }
                            }
                            StudioFilterChip("Wide (8.5m)", cam.zoomDistance >= 8.0f, "threed_p2_zoom_wide") {
                                onUpdateActiveCamera(true) { it.copy(zoomDistance = 8.5f) }
                            }
                        }
                    }

                    ThreeDCameraTool.CAMERA_FOCUS -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip(
                                label = "Free Stage",
                                selected = cam.focusLayerId == null,
                                testTag = "threed_p2_cam_focus_free",
                                onClick = { onUpdateActiveCamera(true) { it.copy(focusLayerId = null) } },
                            )
                            layers.forEach { layer ->
                                StudioFilterChip(
                                    label = layer.label,
                                    selected = cam.focusLayerId == layer.layerId,
                                    testTag = "threed_p2_cam_focus_${layer.layerId}",
                                    onClick = { onUpdateActiveCamera(true) { it.copy(focusLayerId = layer.layerId) } },
                                )
                            }
                        }
                    }

                    ThreeDCameraTool.DEPTH_OF_FIELD -> {
                        Part2ToggleRow(
                            label = "Cinematic Depth of Field (DOF)",
                            checked = cam.dofEnabled,
                            tag = "threed_p2_cam_dof_toggle",
                        ) { on -> onUpdateActiveCamera(true) { it.copy(dofEnabled = on) } }
                        ThreeDAxisSliderRow("Aperture", cam.dofAperture, 0.05f..1.0f, "threed_p2_cam_dof_aperture") { v ->
                            onUpdateActiveCamera(false) { it.copy(dofEnabled = true, dofAperture = v) }
                        }
                        ThreeDAxisSliderRow("Focus Dist", cam.dofFocusDistance, 1.5f..14.0f, "threed_p2_cam_dof_dist", suffix = "m") { v ->
                            onUpdateActiveCamera(false) { it.copy(dofEnabled = true, dofFocusDistance = v) }
                        }
                    }

                    ThreeDCameraTool.FOLLOW_CAMERA -> {
                        Part2ToggleRow(
                            label = "Auto Follow Active Character",
                            checked = cam.followEnabled,
                            tag = "threed_p2_cam_follow_toggle",
                        ) { on ->
                            onUpdateActiveCamera(true) {
                                it.copy(
                                    followEnabled = on,
                                    trackingEnabled = if (on) false else it.trackingEnabled,
                                    focusLayerId = if (on) (it.focusLayerId ?: layers.firstOrNull()?.layerId) else it.focusLayerId,
                                )
                            }
                        }
                        Text("Smoothly tracks character movement across the 3D world stage.", fontSize = 11.sp, color = TextSecondary)
                    }

                    ThreeDCameraTool.TRACKING_CAMERA -> {
                        Part2ToggleRow(
                            label = "Cinematic Tracking Pan Shot",
                            checked = cam.trackingEnabled,
                            tag = "threed_p2_cam_tracking_toggle",
                        ) { on ->
                            onUpdateActiveCamera(true) {
                                it.copy(
                                    trackingEnabled = on,
                                    followEnabled = if (on) false else it.followEnabled,
                                )
                            }
                        }
                        Text("Locks target subject in frame while performing a smooth tracking pan.", fontSize = 11.sp, color = TextSecondary)
                    }

                    ThreeDCameraTool.CAMERA_SHAKE -> {
                        ThreeDAxisSliderRow("Shake Amp", cam.shakeIntensity, 0f..1.0f, "threed_p2_cam_shake_amp") { v ->
                            onUpdateActiveCamera(false) { it.copy(shakeIntensity = v) }
                        }
                        ThreeDAxisSliderRow("Shake Freq", cam.shakeFrequency, 2f..24f, "threed_p2_cam_shake_freq", suffix = "Hz") { v ->
                            onUpdateActiveCamera(false) { it.copy(shakeFrequency = v) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip("Off", cam.shakeIntensity < 0.05f, "threed_p2_shake_off") {
                                onUpdateActiveCamera(true) { it.copy(shakeIntensity = 0f) }
                            }
                            StudioFilterChip("Handheld", cam.shakeIntensity in 0.15f..0.45f, "threed_p2_shake_handheld") {
                                onUpdateActiveCamera(true) { it.copy(shakeIntensity = 0.28f, shakeFrequency = 6f) }
                            }
                            StudioFilterChip("Impact Quake", cam.shakeIntensity >= 0.65f, "threed_p2_shake_quake") {
                                onUpdateActiveCamera(true) { it.copy(shakeIntensity = 0.85f, shakeFrequency = 18f) }
                            }
                        }
                    }
                }
            }
        }

        // Camera Keyframes quick strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Camera Keyframes (${sceneConfig.cameraKeyframes.size})", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
            OutlinedButton(
                onClick = { onUpdateSceneConfig { it.withCameraKeyframe(playheadMs) } },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, ProGold),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.testTag("threed_p2_cam_add_kf_btn"),
            ) {
                Text("+ Cam KF ${TimeFormatter.formatDuration(playheadMs)}", fontSize = 11.sp, color = ProGold)
            }
        }
        if (sceneConfig.cameraKeyframes.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                sceneConfig.cameraKeyframes.forEach { kf ->
                    StudioFilterChip(
                        label = "◆ ${TimeFormatter.formatDuration(kf.timeMs)}",
                        selected = kotlin.math.abs(kf.timeMs - playheadMs) < 120L,
                        testTag = "threed_p2_cam_kf_${kf.timeMs}",
                        onClick = { onJumpToTime(kf.timeMs) },
                    )
                }
            }
        }
    }
}

/**
 * PART 2 · SECTION 3: Lighting Studio Panel (All 10 Lighting Tools).
 *
 * Implements:
 * Point Light, Sun Light, Spot Light, Area Light, Ambient Lighting,
 * HDRI Lighting, Shadow Control, Light Color, Light Intensity, Volumetric Lighting.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDPart2LightingStudioPanel(
    sceneConfig: ThreeDSceneConfig,
    onUpdateSceneConfig: ((ThreeDSceneConfig) -> ThreeDSceneConfig) -> Unit,
    onUpdateAdvancedLighting: (Boolean, (ThreeDAdvancedLightingConfig) -> ThreeDAdvancedLightingConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTool by remember { mutableStateOf(ThreeDLightingTool.SUN_LIGHT) }
    val light = sceneConfig.lightingConfig
    val adv = sceneConfig.advancedLighting
    val lightSwatches = listOf(
        0xFFFFFAF0L,
        0xFFF5C542L,
        0xFFFF9800L,
        0xFF38BDF8L,
        0xFF2979FFL,
        0xFFA855F7L,
        0xFF10B981L,
        0xFFEF4444L,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("threed_p2_lighting_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.LightMode, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
            Text("3D Lighting Studio (10 Tools)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        }

        // Quick Stage Lighting Presets (preserved)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ThreeDLightingPreset.entries.forEach { preset ->
                StudioFilterChip(
                    label = preset.label,
                    selected = sceneConfig.lightingPreset == preset,
                    testTag = "threed_p2_light_preset_${preset.id}",
                    onClick = {
                        onUpdateSceneConfig { cfg ->
                            cfg.copy(
                                lightingPreset = preset,
                                lightingConfig = ThreeDLightingConfig.fromPreset(preset),
                            )
                        }
                    },
                )
            }
        }

        // All 10 Lighting Tools Selector
        Text("Lighting Tools (All 10)", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ThreeDLightingTool.entries.forEach { tool ->
                StudioFilterChip(
                    label = tool.label,
                    selected = activeTool == tool,
                    testTag = "threed_p2_light_tool_${tool.id}",
                    onClick = { activeTool = tool },
                )
            }
        }

        // Active Lighting Tool Inspector Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(activeTool.label, style = MaterialTheme.typography.labelLarge, color = ProGold)

                when (activeTool) {
                    ThreeDLightingTool.POINT_LIGHT -> {
                        Part2ToggleRow("Enable Point Light (3D Omni Lamp)", light.pointLightEnabled, "threed_p2_pt_toggle") { on ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(pointLightEnabled = on)) }
                        }
                        ThreeDAxisSliderRow("Intensity", light.pointLightIntensity, 0f..2f, "threed_p2_pt_int") { v ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(pointLightIntensity = v)) }
                        }
                        ThreeDAxisSliderRow("Pos X", light.pointLightPosX, -4.5f..4.5f, "threed_p2_pt_x") { v ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(pointLightPosX = v)) }
                        }
                        ThreeDAxisSliderRow("Pos Y", light.pointLightPosY, 0.4f..6.0f, "threed_p2_pt_y") { v ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(pointLightPosY = v)) }
                        }
                        ThreeDAxisSliderRow("Pos Z", light.pointLightPosZ, -4.5f..4.5f, "threed_p2_pt_z") { v ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(pointLightPosZ = v)) }
                        }
                    }

                    ThreeDLightingTool.SUN_LIGHT -> {
                        Part2ToggleRow("Enable Sun Light (Directional Key)", light.directionalEnabled, "threed_p2_sun_toggle") { on ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(directionalEnabled = on)) }
                        }
                        ThreeDAxisSliderRow("Sun Power", light.directionalIntensity, 0f..2f, "threed_p2_sun_int") { v ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(directionalIntensity = v)) }
                        }
                    }

                    ThreeDLightingTool.SPOT_LIGHT -> {
                        Part2ToggleRow("Enable Spot Light (Stage Cone)", light.spotLightEnabled, "threed_p2_spot_toggle") { on ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(spotLightEnabled = on)) }
                        }
                        ThreeDAxisSliderRow("Spot Power", light.spotLightIntensity, 0f..2f, "threed_p2_spot_int") { v ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(spotLightIntensity = v)) }
                        }
                        ThreeDAxisSliderRow("Cone Angle", light.spotConeAngleDeg, 15f..80f, "threed_p2_spot_cone", suffix = "°") { v ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(spotConeAngleDeg = v)) }
                        }
                    }

                    ThreeDLightingTool.AREA_LIGHT -> {
                        Part2ToggleRow("Enable Softbox Area Light", adv.areaLightEnabled, "threed_p2_area_toggle") { on ->
                            onUpdateAdvancedLighting(true) { it.copy(areaLightEnabled = on) }
                        }
                        ThreeDAxisSliderRow("Area Power", adv.areaLightIntensity, 0f..2f, "threed_p2_area_int") { v ->
                            onUpdateAdvancedLighting(false) { it.copy(areaLightEnabled = true, areaLightIntensity = v) }
                        }
                        ThreeDAxisSliderRow("Panel Size", adv.areaLightWidth, 0.6f..6f, "threed_p2_area_width", suffix = "m") { v ->
                            onUpdateAdvancedLighting(false) { it.copy(areaLightEnabled = true, areaLightWidth = v) }
                        }
                    }

                    ThreeDLightingTool.AMBIENT_LIGHTING -> {
                        ThreeDAxisSliderRow("Ambient", light.ambientIntensity, 0f..1.2f, "threed_p2_ambient_int") { v ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(ambientIntensity = v)) }
                        }
                        ThreeDAxisSliderRow("Env Bounce", light.environmentLightStrength, 0f..1.2f, "threed_p2_ambient_env") { v ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(environmentLightStrength = v)) }
                        }
                    }

                    ThreeDLightingTool.HDRI_LIGHTING -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDHdriPreset.entries.forEach { hdri ->
                                StudioFilterChip(
                                    label = hdri.label,
                                    selected = adv.hdriPreset == hdri,
                                    testTag = "threed_p2_hdri_${hdri.id}",
                                    onClick = {
                                        onUpdateAdvancedLighting(true) { it.copy(hdriPreset = hdri) }
                                        onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(directionalColorArgb = hdri.tintArgb)) }
                                    },
                                )
                            }
                        }
                        ThreeDAxisSliderRow("HDRI Str", adv.hdriStrength, 0f..1.5f, "threed_p2_hdri_strength") { v ->
                            onUpdateAdvancedLighting(false) { it.copy(hdriStrength = v) }
                        }
                    }

                    ThreeDLightingTool.SHADOW_CONTROL -> {
                        Part2ToggleRow("Enable Real-Time 3D Cast Shadows", light.shadowsEnabled, "threed_p2_shadow_toggle") { on ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(shadowsEnabled = on)) }
                        }
                        ThreeDAxisSliderRow("Opacity", light.shadowOpacity, 0f..1f, "threed_p2_shadow_opacity") { v ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(shadowOpacity = v)) }
                        }
                        ThreeDAxisSliderRow("Softness", adv.shadowSoftness, 0f..1f, "threed_p2_shadow_softness") { v ->
                            onUpdateAdvancedLighting(false) { it.copy(shadowSoftness = v) }
                        }
                    }

                    ThreeDLightingTool.LIGHT_COLOR -> {
                        Text("Sun / Key Light Tint", fontSize = 11.sp, color = TextSecondary)
                        StudioColorRow(
                            swatches = lightSwatches,
                            selectedArgb = light.directionalColorArgb,
                            tagPrefix = "threed_p2_sun_color",
                        ) { c -> onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(directionalColorArgb = c)) } }
                        Text("Point / Accent Light Tint", fontSize = 11.sp, color = TextSecondary)
                        StudioColorRow(
                            swatches = lightSwatches,
                            selectedArgb = light.pointLightColorArgb,
                            tagPrefix = "threed_p2_pt_color",
                        ) { c -> onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(pointLightColorArgb = c)) } }
                    }

                    ThreeDLightingTool.LIGHT_INTENSITY -> {
                        ThreeDAxisSliderRow("Exposure", light.brightness, 0.4f..1.8f, "threed_p2_light_brightness", suffix = "x") { v ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(brightness = v)) }
                        }
                        ThreeDAxisSliderRow("Sun Int", light.directionalIntensity, 0f..2f, "threed_p2_light_dir_int") { v ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(directionalIntensity = v)) }
                        }
                        ThreeDAxisSliderRow("Ambient", light.ambientIntensity, 0f..1.2f, "threed_p2_light_amb_int") { v ->
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(ambientIntensity = v)) }
                        }
                    }

                    ThreeDLightingTool.VOLUMETRIC_LIGHTING -> {
                        Part2ToggleRow("Enable Volumetric God-Ray Beams", adv.volumetricEnabled, "threed_p2_volumetric_toggle") { on ->
                            onUpdateAdvancedLighting(true) { it.copy(volumetricEnabled = on) }
                        }
                        ThreeDAxisSliderRow("Beam Dens", adv.volumetricDensity, 0f..1f, "threed_p2_volumetric_density") { v ->
                            onUpdateAdvancedLighting(false) { it.copy(volumetricEnabled = true, volumetricDensity = v) }
                        }
                        Text("Volumetric Beam Color", fontSize = 11.sp, color = TextSecondary)
                        StudioColorRow(
                            swatches = lightSwatches,
                            selectedArgb = adv.volumetricColorArgb,
                            tagPrefix = "threed_p2_vol_color",
                        ) { c -> onUpdateAdvancedLighting(true) { it.copy(volumetricEnabled = true, volumetricColorArgb = c) } }
                    }
                }
            }
        }
    }
}
