package com.example.threed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * PHASE 10: Professional 3D Camera System Inspector Panel.
 * - Perspective, Orthographic, Front, Side, Top, Free Cam, Orbit, Zoom, Follow.
 * - Orbit (Yaw / Pitch), Camera Roll, Zoom distance, Pan X / Pan Y.
 * - Camera Focus target selector (Free or lock focus onto any 3D object/character).
 * - Camera Position Keyframes (+ Cam KF, jump to keyframe, delete keyframe).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ThreeDCameraInspectorPanel(
    sceneConfig: ThreeDSceneConfig,
    layers: List<ThreeDLayerSpec>,
    playheadMs: Long,
    onUpdateConfig: ((ThreeDSceneConfig) -> ThreeDSceneConfig) -> Unit,
    onJumpToTime: (Long) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Videocam, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
            Text("Professional 3D Camera", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        }
        OutlinedButton(
            onClick = {
                onUpdateConfig { cfg ->
                    cfg.copy(
                        orbitYawDeg = -20f,
                        orbitPitchDeg = 15f,
                        cameraRollDeg = 0f,
                        zoomDistance = 5.0f,
                        panX = 0f,
                        panY = 0f,
                        cameraFocusLayerId = null,
                    )
                }
            },
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, NavyBorder),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier.testTag("threed_cam_reset_btn"),
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Reset", fontSize = 11.sp, color = TextSecondary)
        }
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ThreeDCameraMode.entries.forEach { mode ->
            val sel = sceneConfig.cameraMode == mode
            FilterChip(
                selected = sel,
                onClick = { onUpdateConfig { it.copy(cameraMode = mode) } },
                label = { Text(mode.label, fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = NavySurface,
                    labelColor = TextSecondary,
                    selectedContainerColor = ElectricBlueContainer,
                    selectedLabelColor = ElectricCyan,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = sel,
                    borderColor = NavyBorder,
                    selectedBorderColor = ElectricCyan,
                ),
                modifier = Modifier.testTag("threed_camera_${mode.id}"),
            )
        }
    }

    Text("Orbit, Rotation, Zoom & Pan", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
    ThreeDAxisSliderRow("Orbit Yaw", sceneConfig.orbitYawDeg, -180f..180f, "threed_cam_yaw", suffix = "°") { v ->
        onUpdateConfig { it.copy(orbitYawDeg = v) }
    }
    ThreeDAxisSliderRow("Pitch", sceneConfig.orbitPitchDeg, -25f..80f, "threed_cam_pitch", suffix = "°") { v ->
        onUpdateConfig { it.copy(orbitPitchDeg = v) }
    }
    ThreeDAxisSliderRow("Cam Roll", sceneConfig.cameraRollDeg, -90f..90f, "threed_cam_roll", suffix = "°") { v ->
        onUpdateConfig { it.copy(cameraRollDeg = v) }
    }
    ThreeDAxisSliderRow("Zoom", sceneConfig.zoomDistance, 2.0f..12.0f, "threed_cam_zoom", suffix = "m") { v ->
        onUpdateConfig { it.copy(zoomDistance = v) }
    }
    ThreeDAxisSliderRow("Pan X", sceneConfig.panX, -4.0f..4.0f, "threed_cam_pan_x") { v ->
        onUpdateConfig { it.copy(panX = v) }
    }
    ThreeDAxisSliderRow("Pan Y", sceneConfig.panY, -2.5f..3.5f, "threed_cam_pan_y") { v ->
        onUpdateConfig { it.copy(panY = v) }
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
        Text("Camera Focus Target", style = MaterialTheme.typography.labelMedium, color = ProGold)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StudioFilterChip(
            label = "Free Stage",
            selected = sceneConfig.cameraFocusLayerId == null,
            testTag = "threed_cam_focus_none",
            onClick = { onUpdateConfig { it.copy(cameraFocusLayerId = null) } },
        )
        layers.forEach { item ->
            StudioFilterChip(
                label = item.label,
                selected = sceneConfig.cameraFocusLayerId == item.layerId,
                testTag = "threed_cam_focus_${item.layerId}",
                onClick = { onUpdateConfig { it.copy(cameraFocusLayerId = item.layerId) } },
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Camera Keyframes (${sceneConfig.cameraKeyframes.size})",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
        )
        OutlinedButton(
            onClick = { onUpdateConfig { it.withCameraKeyframe(playheadMs) } },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.8f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.testTag("threed_add_cam_kf_btn"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = ProGold, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("+ Cam KF ${TimeFormatter.formatTimecodePrecise(playheadMs)}", fontSize = 11.sp, color = ProGold)
        }
    }

    if (sceneConfig.cameraKeyframes.isEmpty()) {
        Text(
            text = "Add Camera Keyframes at different timestamps to animate smooth orbit, zoom, roll, and pan moves.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            sceneConfig.cameraKeyframes.sortedBy { it.timeMs }.forEach { kf ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onJumpToTime(kf.timeMs) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = TimeFormatter.formatTimecodePrecise(kf.timeMs),
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricCyan,
                            )
                            Text(
                                text = "Yaw ${kf.yawDeg.toInt()}° · Pitch ${kf.pitchDeg.toInt()}° · Roll ${kf.rollDeg.toInt()}° · Zoom ${"%.1f".format(kf.zoomDistance)}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                        IconButton(
                            onClick = { onUpdateConfig { it.withoutCameraKeyframeNear(kf.timeMs) } },
                            modifier = Modifier.testTag("threed_del_cam_kf_${kf.timeMs}"),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete camera keyframe", tint = StatusCrimson)
                        }
                    }
                }
            }
        }
    }
}

/**
 * PHASE 11: Professional 3D Lighting Inspector Panel.
 * - Stage Lighting Presets (Daylight, Sunset, Spotlight).
 * - Global Brightness, Ambient Lighting, Environment Lighting, Shadows toggle + Shadow Opacity.
 * - Directional Light (toggle, intensity, light color).
 * - Point Light (toggle, intensity, XYZ position, light color).
 * - Spot Light (toggle, intensity, cone angle, light color).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ThreeDLightingInspectorPanel(
    sceneConfig: ThreeDSceneConfig,
    onUpdateConfig: ((ThreeDSceneConfig) -> ThreeDSceneConfig) -> Unit,
) {
    val lightCfg = sceneConfig.lightingConfig
    val lightSwatches = listOf(
        0xFFFFFAF0L,
        0xFFFFF8EEL,
        0xFFF5C542L,
        0xFFFFAE62L,
        0xFF38BDF8L,
        0xFF2979FFL,
        0xFFA855F7L,
        0xFF10B981L,
        0xFFEF4444L,
    )

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.LightMode, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
        Column {
            Text("Professional 3D Lighting", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(
                text = "Directional, Point, Spot, Ambient, Shadows & Environment Lighting",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
        }
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ThreeDLightingPreset.entries.forEach { preset ->
            val sel = sceneConfig.lightingPreset == preset
            FilterChip(
                selected = sel,
                onClick = {
                    onUpdateConfig { cfg ->
                        cfg.copy(
                            lightingPreset = preset,
                            lightingConfig = ThreeDLightingConfig.fromPreset(preset),
                        )
                    }
                },
                label = { Text(preset.label) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = NavySurface,
                    labelColor = TextSecondary,
                    selectedContainerColor = ProGoldContainer,
                    selectedLabelColor = ProGold,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = sel,
                    borderColor = NavyBorder,
                    selectedBorderColor = ProGold,
                ),
                modifier = Modifier.testTag("threed_light_${preset.id}"),
            )
        }
    }

    // Global Brightness, Ambient, Environment & Shadows
    LightSectionCard(title = "Global, Ambient & Shadows") {
        ThreeDAxisSliderRow("Brightness", lightCfg.brightness, 0.4f..1.8f, "threed_light_brightness", suffix = "x") { v ->
            onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(brightness = v)) }
        }
        ThreeDAxisSliderRow("Ambient", lightCfg.ambientIntensity, 0f..1.2f, "threed_light_ambient") { v ->
            onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(ambientIntensity = v)) }
        }
        ThreeDAxisSliderRow("Env Light", lightCfg.environmentLightStrength, 0f..1.2f, "threed_light_env") { v ->
            onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(environmentLightStrength = v)) }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("3D Cast Shadows", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            Switch(
                checked = lightCfg.shadowsEnabled,
                onCheckedChange = { checked ->
                    onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(shadowsEnabled = checked)) }
                },
                colors = SwitchDefaults.colors(checkedThumbColor = NavyVoid, checkedTrackColor = ProGold),
                modifier = Modifier.testTag("threed_light_shadows_switch"),
            )
        }
        if (lightCfg.shadowsEnabled) {
            ThreeDAxisSliderRow("Shadow", lightCfg.shadowOpacity, 0f..1.0f, "threed_light_shadow_opacity") { v ->
                onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(shadowOpacity = v)) }
            }
        }
    }

    // Directional Light
    LightSectionCard(
        title = "Directional Light (Sun / Key)",
        toggleChecked = lightCfg.directionalEnabled,
        toggleTag = "threed_light_dir_switch",
        onToggle = { on -> onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(directionalEnabled = on)) } },
    ) {
        if (lightCfg.directionalEnabled) {
            ThreeDAxisSliderRow("Intensity", lightCfg.directionalIntensity, 0f..2.0f, "threed_light_dir_intensity") { v ->
                onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(directionalIntensity = v)) }
            }
            Text("Light Color", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            StudioColorRow(
                swatches = lightSwatches,
                selectedArgb = lightCfg.directionalColorArgb,
                tagPrefix = "threed_light_dir_color",
                onPick = { c -> onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(directionalColorArgb = c)) } },
            )
        }
    }

    // Point Light
    LightSectionCard(
        title = "Point Light (3D Omni Lamp)",
        toggleChecked = lightCfg.pointLightEnabled,
        toggleTag = "threed_light_point_switch",
        onToggle = { on -> onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(pointLightEnabled = on)) } },
    ) {
        if (lightCfg.pointLightEnabled) {
            ThreeDAxisSliderRow("Intensity", lightCfg.pointLightIntensity, 0f..2.0f, "threed_light_point_intensity") { v ->
                onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(pointLightIntensity = v)) }
            }
            ThreeDAxisSliderRow("Pos X", lightCfg.pointLightPosX, -4.5f..4.5f, "threed_light_point_x") { v ->
                onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(pointLightPosX = v)) }
            }
            ThreeDAxisSliderRow("Pos Y", lightCfg.pointLightPosY, 0.4f..6.0f, "threed_light_point_y") { v ->
                onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(pointLightPosY = v)) }
            }
            ThreeDAxisSliderRow("Pos Z", lightCfg.pointLightPosZ, -4.5f..4.5f, "threed_light_point_z") { v ->
                onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(pointLightPosZ = v)) }
            }
            Text("Point Light Color", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            StudioColorRow(
                swatches = lightSwatches,
                selectedArgb = lightCfg.pointLightColorArgb,
                tagPrefix = "threed_light_point_color",
                onPick = { c -> onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(pointLightColorArgb = c)) } },
            )
        }
    }

    // Spot Light
    LightSectionCard(
        title = "Spot Light (Stage Beam)",
        toggleChecked = lightCfg.spotLightEnabled,
        toggleTag = "threed_light_spot_switch",
        onToggle = { on -> onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(spotLightEnabled = on)) } },
    ) {
        if (lightCfg.spotLightEnabled) {
            ThreeDAxisSliderRow("Intensity", lightCfg.spotLightIntensity, 0f..2.0f, "threed_light_spot_intensity") { v ->
                onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(spotLightIntensity = v)) }
            }
            ThreeDAxisSliderRow("Cone", lightCfg.spotConeAngleDeg, 15f..80f, "threed_light_spot_cone", suffix = "°") { v ->
                onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(spotConeAngleDeg = v)) }
            }
            Text("Spot Light Color", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            StudioColorRow(
                swatches = lightSwatches,
                selectedArgb = lightCfg.spotLightColorArgb,
                tagPrefix = "threed_light_spot_color",
                onPick = { c -> onUpdateConfig { it.copy(lightingConfig = it.lightingConfig.copy(spotLightColorArgb = c)) } },
            )
        }
    }
}

@Composable
private fun LightSectionCard(
    title: String,
    toggleChecked: Boolean? = null,
    toggleTag: String = "",
    onToggle: ((Boolean) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = ProGold)
                if (toggleChecked != null && onToggle != null) {
                    Switch(
                        checked = toggleChecked,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(checkedThumbColor = NavyVoid, checkedTrackColor = ElectricBlue),
                        modifier = Modifier.testTag(toggleTag),
                    )
                }
            }
            content()
        }
    }
}
