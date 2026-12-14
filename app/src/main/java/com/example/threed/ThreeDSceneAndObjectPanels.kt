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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * PHASE 6: 3D Scene Builder Panel.
 * - 12 built-in real 3D environments (Studio, Village, City, School, Classroom, Home, Bedroom,
 *   Street, Garden, Mountain, Forest, Green Screen).
 * - Zero-permission custom background image import (PickVisualMedia) + Clear option.
 * - Storage Access Framework .GLB/.GLTF 3D model importer.
 * - Floor grid toggle, opaque sky backdrop toggle, and Scene Duration presets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ThreeDSceneBuilderPanel(
    sceneConfig: ThreeDSceneConfig,
    sceneDurationMs: Long,
    hasBackgroundVideo: Boolean,
    onUpdateConfig: ((ThreeDSceneConfig) -> ThreeDSceneConfig) -> Unit,
    onImportBackgroundImage: () -> Unit,
    onClearBackgroundImage: () -> Unit,
    onImportGltf: () -> Unit,
    onSelectDuration: (Long) -> Unit,
    onRequestRenameScene: () -> Unit = {},
    onDuplicateScene: () -> Unit = {},
) {
    // PHASE 10: Scene Management Card (Rename & Duplicate Scene)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Active 3D Scene", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = sceneConfig.sceneName.ifBlank { "3D Scene 1" },
                        style = MaterialTheme.typography.titleSmall,
                        color = ProGold,
                        maxLines = 1,
                        modifier = Modifier.testTag("threed_scene_name_label"),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ObjectActionChip(
                        label = "Rename",
                        icon = Icons.Rounded.Edit,
                        tint = ElectricCyan,
                        tag = "threed_scene_rename_btn",
                        onClick = onRequestRenameScene,
                    )
                    ObjectActionChip(
                        label = "Duplicate",
                        icon = Icons.Rounded.ContentCopy,
                        tint = ProGold,
                        tag = "threed_scene_duplicate_btn",
                        onClick = onDuplicateScene,
                    )
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Rounded.Landscape, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("3D Scene Builder", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(
                text = "12 built-in real 3D environments · Custom BG & .GLB/.GLTF",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ThreeDEnvironmentPreset.entries.forEach { env ->
            StudioFilterChip(
                label = env.label,
                selected = sceneConfig.environmentPreset == env,
                testTag = "threed_env_${env.id}",
                onClick = {
                    onUpdateConfig { cfg ->
                        cfg.copy(
                            environmentPreset = env,
                            showStageGrid = if (env.isGreenScreen) false else cfg.showStageGrid,
                        )
                    }
                },
            )
        }
    }

    Text("Import Custom Assets", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = onImportBackgroundImage,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.8f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("threed_import_bg_button"),
        ) {
            Icon(Icons.Rounded.Image, contentDescription = null, tint = ProGold, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Custom BG Image", color = ProGold, fontSize = 12.sp, maxLines = 1)
        }

        OutlinedButton(
            onClick = onImportGltf,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.8f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("threed_scene_import_gltf_button"),
        ) {
            Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Import .GLB/.GLTF", color = ElectricCyan, fontSize = 12.sp, maxLines = 1)
        }
    }

    if (sceneConfig.customBackgroundUri.isNotBlank()) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = ElectricBlueContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Custom Backdrop Active",
                        style = MaterialTheme.typography.labelLarge,
                        color = ProGold,
                    )
                    Text(
                        text = sceneConfig.customBackgroundUri.substringAfterLast('/'),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                    )
                }
                IconButton(
                    onClick = onClearBackgroundImage,
                    modifier = Modifier.testTag("threed_clear_bg_button"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear custom background", tint = StatusCrimson)
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Show 3D Stage Floor Grid", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
        Switch(
            checked = sceneConfig.showStageGrid,
            onCheckedChange = { checked -> onUpdateConfig { it.copy(showStageGrid = checked) } },
            colors = SwitchDefaults.colors(checkedThumbColor = NavyVoid, checkedTrackColor = ProGold),
            modifier = Modifier.testTag("threed_scene_grid_switch"),
        )
    }

    if (hasBackgroundVideo) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Opaque Sky Backdrop Over Video", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            Switch(
                checked = sceneConfig.showBackdrop,
                onCheckedChange = { checked -> onUpdateConfig { it.copy(showBackdrop = checked) } },
                colors = SwitchDefaults.colors(checkedThumbColor = NavyVoid, checkedTrackColor = ElectricBlue),
                modifier = Modifier.testTag("threed_scene_backdrop_switch"),
            )
        }
    }

    Text("3D Scene Duration", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(5_000L, 8_000L, 12_000L, 15_000L, 20_000L, 30_000L).forEach { dur ->
            StudioFilterChip(
                label = "${dur / 1000}s",
                selected = sceneDurationMs == dur,
                testTag = "threed_scene_dur_${dur / 1000}s",
                onClick = { onSelectDuration(dur) },
            )
        }
    }
}

/**
 * PHASE 7: 3D Object Editor Panel.
 * - Add any of 11 true 3D objects: Cube, Sphere, Cylinder, Plane, 3D Text, Custom 3D Model,
 *   Furniture, Vehicle, Tree, Building, and Cartoon Prop.
 * - Live extruded 3D Text editor.
 * - Object management: Rename, Duplicate, Hide/Show, Lock/Unlock, Reorder Up/Down, Delete.
 * - Primary & Accent 3D material color pickers.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ThreeDObjectEditorPanel(
    selectedLayer: ThreeDLayerSpec?,
    canDelete: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onAddObject: (ThreeDObjectType) -> Unit,
    onImportCustomModel: () -> Unit,
    onUpdateText3D: (String) -> Unit,
    onUpdateColors: (Long, Long) -> Unit,
    onRequestRename: () -> Unit,
    onDuplicate: () -> Unit,
    onToggleVisibility: () -> Unit,
    onToggleLock: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
) {
    Text("3D Objects & Props Library (22 Real Models)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    Text(
        text = "Chair, Table, House, Tree, Car, Bike, Phone, Laptop, Ball, Door, Window, Road, Primitives & .GLB/.GLTF",
        style = MaterialTheme.typography.labelSmall,
        color = TextMuted,
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ThreeDObjectType.entries.forEach { objType ->
            val isSelectedType = selectedLayer?.modelPreset == ThreeDModelPreset.OBJECT_3D &&
                selectedLayer.objectType == objType
            StudioFilterChip(
                label = "+ ${objType.label}",
                selected = isSelectedType,
                testTag = "threed_obj_${objType.id}",
                onClick = {
                    if (objType == ThreeDObjectType.CUSTOM_MODEL) {
                        onImportCustomModel()
                    } else {
                        onAddObject(objType)
                    }
                },
            )
        }
    }

    if (selectedLayer != null) {
        if (selectedLayer.modelPreset == ThreeDModelPreset.OBJECT_3D &&
            selectedLayer.objectType == ThreeDObjectType.TEXT_3D
        ) {
            Text("3D Extruded Text Content", style = MaterialTheme.typography.labelMedium, color = ProGold)
            OutlinedTextField(
                value = selectedLayer.text3DContent,
                onValueChange = onUpdateText3D,
                singleLine = true,
                placeholder = { Text("NCC PRO", color = TextMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ProGold,
                    unfocusedBorderColor = NavyBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = ProGold,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("threed_text3d_input"),
            )
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedLayer.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                        )
                        val typeDesc = if (selectedLayer.modelPreset == ThreeDModelPreset.OBJECT_3D) {
                            selectedLayer.objectType.label
                        } else {
                            selectedLayer.modelPreset.label
                        }
                        Text(
                            text = "$typeDesc · Z-Order #${selectedLayer.zOrder + 1}" +
                                if (selectedLayer.isLocked) " · Locked" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedLayer.isLocked) ProGold else TextMuted,
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ObjectActionChip(
                        label = "Rename",
                        icon = Icons.Rounded.Edit,
                        tint = ElectricCyan,
                        tag = "threed_obj_rename_btn",
                        onClick = onRequestRename,
                    )
                    ObjectActionChip(
                        label = "Duplicate",
                        icon = Icons.Rounded.ContentCopy,
                        tint = ProGold,
                        tag = "threed_obj_dup_btn",
                        onClick = onDuplicate,
                    )
                    ObjectActionChip(
                        label = if (selectedLayer.isVisible) "Hide" else "Show",
                        icon = if (selectedLayer.isVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        tint = if (selectedLayer.isVisible) TextSecondary else ElectricCyan,
                        tag = "threed_obj_vis_btn",
                        onClick = onToggleVisibility,
                    )
                    ObjectActionChip(
                        label = if (selectedLayer.isLocked) "Unlock" else "Lock",
                        icon = if (selectedLayer.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        tint = if (selectedLayer.isLocked) ProGold else TextSecondary,
                        tag = "threed_obj_lock_btn",
                        onClick = onToggleLock,
                    )
                    ObjectActionChip(
                        label = "Order +",
                        icon = Icons.Rounded.ArrowUpward,
                        tint = ElectricBlueBright,
                        enabled = canMoveUp,
                        tag = "threed_obj_up_btn",
                        onClick = onMoveUp,
                    )
                    ObjectActionChip(
                        label = "Order -",
                        icon = Icons.Rounded.ArrowDownward,
                        tint = ElectricBlueBright,
                        enabled = canMoveDown,
                        tag = "threed_obj_down_btn",
                        onClick = onMoveDown,
                    )
                    if (canDelete) {
                        ObjectActionChip(
                            label = "Delete",
                            icon = Icons.Rounded.DeleteOutline,
                            tint = StatusCrimson,
                            tag = "threed_obj_del_btn",
                            onClick = onDelete,
                        )
                    }
                }
            }
        }

        Text("Object Primary Color", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        StudioColorRow(
            swatches = ThreeDPalettes.primarySwatches,
            selectedArgb = selectedLayer.primaryColorArgb,
            tagPrefix = "threed_obj_primary_color",
            onPick = { argb -> onUpdateColors(argb, selectedLayer.accentColorArgb) },
        )

        Text("Object Accent Color", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        StudioColorRow(
            swatches = ThreeDPalettes.accentSwatches,
            selectedArgb = selectedLayer.accentColorArgb,
            tagPrefix = "threed_obj_accent_color",
            onPick = { argb -> onUpdateColors(selectedLayer.primaryColorArgb, argb) },
        )
    }
}

@Composable
private fun ObjectActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    tag: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (enabled) tint.copy(alpha = 0.6f) else NavyBorderSubtle),
        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
        modifier = Modifier
            .height(36.dp)
            .testTag(tag),
    ) {
        Icon(icon, contentDescription = label, tint = if (enabled) tint else TextMuted, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, fontSize = 11.sp, color = if (enabled) TextPrimary else TextMuted)
    }
}

/**
 * Shared compact axis/parameter slider row used across Transform, Camera, and Lighting panels.
 */
@Composable
internal fun ThreeDAxisSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    tag: String,
    suffix: String = "",
    enabled: Boolean = true,
    onChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = if (enabled) TextSecondary else TextMuted,
            modifier = Modifier.width(64.dp),
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = ProGold,
                activeTrackColor = ElectricBlue,
                inactiveTrackColor = NavySurface,
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(tag),
        )
        Text(
            text = "${"%.1f".format(value)}$suffix",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) TextPrimary else TextMuted,
            modifier = Modifier.width(46.dp),
        )
    }
}
