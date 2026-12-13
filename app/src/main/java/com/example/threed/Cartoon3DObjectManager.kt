package com.example.threed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * PHASE 7 & 15: Modular 3D Object Manager.
 * Provides Scene Hierarchy bar, Object Editor panel, Models Inspector, and Rename dialog.
 */
@Composable
fun Cartoon3DSceneHierarchyBar(
    layers: List<ThreeDLayerSpec>,
    selectedLayerId: String?,
    onSelectLayer: (String) -> Unit,
    onAddCharacter: () -> Unit,
    onDuplicateSelected: () -> Unit,
    onToggleVisibility: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onRequestRename: (ThreeDLayerSpec) -> Unit,
    onDeleteLayer: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("threed_scene_hierarchy"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.AccountTree, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Scene Hierarchy (${layers.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onDuplicateSelected,
                        enabled = selectedLayerId != null,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NavyBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("threed_hierarchy_duplicate"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate selected 3D object", tint = TextSecondary, modifier = Modifier.size(14.dp))
                    }
                    OutlinedButton(
                        onClick = onAddCharacter,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.75f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("threed_hierarchy_add_char"),
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = ProGold, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add 3D", fontSize = 11.sp, color = ProGold, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(layers, key = { it.layerId }) { item ->
                    val isSel = item.layerId == selectedLayerId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSel) ElectricBlueContainer else NavySurface,
                        border = BorderStroke(1.dp, if (isSel) ProGold else NavyBorderSubtle),
                        modifier = Modifier
                            .clickable { onSelectLayer(item.layerId) }
                            .testTag("threed_hierarchy_item_${item.layerId}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Column {
                                Text(
                                    text = item.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (item.isVisible) TextPrimary else TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val subtitle = when (item.modelPreset) {
                                    ThreeDModelPreset.CARTOON_CHARACTER -> "${item.characterConfig.expression.label} · ${item.action.label}"
                                    ThreeDModelPreset.OBJECT_3D -> "${item.objectType.label} · ${item.action.label}"
                                    else -> "${item.modelPreset.label} · ${item.action.label}"
                                }
                                Text(
                                    text = subtitle,
                                    fontSize = 10.sp,
                                    color = if (isSel) ProGold else TextMuted,
                                )
                            }
                            IconButton(
                                onClick = { onRequestRename(item) },
                                modifier = Modifier
                                    .size(30.dp)
                                    .testTag("threed_hierarchy_rename_${item.layerId}"),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Rename object", tint = TextSecondary, modifier = Modifier.size(14.dp))
                            }
                            IconButton(
                                onClick = { onToggleLock(item.layerId) },
                                modifier = Modifier
                                    .size(30.dp)
                                    .testTag("threed_hierarchy_lock_${item.layerId}"),
                            ) {
                                Icon(
                                    imageVector = if (item.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = if (item.isLocked) "Unlock object" else "Lock object",
                                    tint = if (item.isLocked) ProGold else TextMuted,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            IconButton(
                                onClick = { onToggleVisibility(item.layerId) },
                                modifier = Modifier
                                    .size(30.dp)
                                    .testTag("threed_hierarchy_vis_${item.layerId}"),
                            ) {
                                Icon(
                                    imageVector = if (item.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (item.isVisible) "Hide object" else "Show object",
                                    tint = if (item.isVisible) ElectricCyan else TextMuted,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            if (layers.size > 1) {
                                IconButton(
                                    onClick = { onDeleteLayer(item.layerId) },
                                    modifier = Modifier
                                        .size(30.dp)
                                        .testTag("threed_hierarchy_del_${item.layerId}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete 3D object",
                                        tint = StatusCrimson,
                                        modifier = Modifier.size(15.dp),
                                    )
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
fun Cartoon3DObjectManagerPanel(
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
    ThreeDObjectEditorPanel(
        selectedLayer = selectedLayer,
        canDelete = canDelete,
        canMoveUp = canMoveUp,
        canMoveDown = canMoveDown,
        onAddObject = onAddObject,
        onImportCustomModel = onImportCustomModel,
        onUpdateText3D = onUpdateText3D,
        onUpdateColors = onUpdateColors,
        onRequestRename = onRequestRename,
        onDuplicate = onDuplicate,
        onToggleVisibility = onToggleVisibility,
        onToggleLock = onToggleLock,
        onMoveUp = onMoveUp,
        onMoveDown = onMoveDown,
        onDelete = onDelete,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Cartoon3DModelsPanel(
    layers: List<ThreeDLayerSpec>,
    selectedLayer: ThreeDLayerSpec?,
    onSelectLayer: (String) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onSelectPresetForCurrent: (ThreeDModelPreset) -> Unit,
    onAddNewPresetLayer: (ThreeDModelPreset) -> Unit,
    onImportGltf: () -> Unit,
    onUpdateColors: (Long, Long) -> Unit,
) {
    Text("Built-In 3D Models & Props", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ThreeDModelPreset.builtInPresets.forEach { preset ->
            val selected = selectedLayer?.modelPreset == preset
            FilterChip(
                selected = selected,
                onClick = { onSelectPresetForCurrent(preset) },
                label = { Text(preset.label) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = NavySurface,
                    labelColor = TextSecondary,
                    selectedContainerColor = ElectricBlueContainer,
                    selectedLabelColor = ProGold,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = NavyBorder,
                    selectedBorderColor = ProGold,
                ),
                modifier = Modifier.testTag("threed_preset_${preset.id}"),
            )
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onImportGltf,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.75f)),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("threed_import_gltf_button"),
        ) {
            Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Import .GLB / .GLTF", color = ElectricCyan, fontSize = 12.sp)
        }

        OutlinedButton(
            onClick = { onAddNewPresetLayer(ThreeDModelPreset.HOVER_DRONE) },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.75f)),
            modifier = Modifier
                .height(48.dp)
                .testTag("threed_add_object_button"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("+ Object", color = ProGold, fontSize = 12.sp)
        }
    }

    if (selectedLayer != null) {
        Text("Material Primary & Accent Colors", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ThreeDPalettes.primarySwatches) { argb ->
                val isSel = selectedLayer.primaryColorArgb == argb
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(if (isSel) 2.5.dp else 1.dp, if (isSel) ProGold else NavyBorder, CircleShape)
                        .clickable { onUpdateColors(argb, selectedLayer.accentColorArgb) },
                )
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ThreeDPalettes.accentSwatches) { argb ->
                val isSel = selectedLayer.accentColorArgb == argb
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(if (isSel) 2.5.dp else 1.dp, if (isSel) Color.White else NavyBorder, CircleShape)
                        .clickable { onUpdateColors(selectedLayer.primaryColorArgb, argb) },
                )
            }
        }
    }

    if (layers.isNotEmpty()) {
        Text("Active 3D Stage Objects (${layers.size})", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            layers.forEach { item ->
                val isSel = item.layerId == selectedLayer?.layerId
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSel) ElectricBlueContainer else NavySurface,
                    border = BorderStroke(1.dp, if (isSel) ProGold else NavyBorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectLayer(item.layerId) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text(
                                text = "${item.modelPreset.label} · ${item.action.label} · ${item.keyframes.size} KF",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                        }
                        if (layers.size > 1) {
                            IconButton(onClick = { onDeleteLayer(item.layerId) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete 3D object", tint = StatusCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Cartoon3DRenameObjectDialog(
    draft: String,
    onDraftChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Rename 3D Object", fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ProGold,
                    unfocusedBorderColor = NavyBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = ProGold,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("threed_rename_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                modifier = Modifier.testTag("threed_rename_confirm"),
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}
