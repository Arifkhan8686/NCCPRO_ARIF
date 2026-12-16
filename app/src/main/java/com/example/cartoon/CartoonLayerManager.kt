package com.example.cartoon

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.TimeFormatter
import com.example.ui.theme.ElectricBlueBright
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
import kotlin.math.roundToInt

/**
 * Modular Phase 5 Layers System Manager.
 * Supports all 7 layer types (Background, Character, Props, Speech Bubble, Text, Audio, Video),
 * plus Add, Delete, Duplicate, Rename, Hide/Show, Lock/Unlock, Reorder, Move, Scale, Rotate,
 * Flip Horizontal, and Flip Vertical controls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CartoonLayerManager(
    layers: List<CartoonLayerSpec>,
    selectedLayerId: String?,
    onSelect: (String) -> Unit,
    onAddLayerOfType: (CartoonLayerType) -> Unit,
    onMoveZ: (String, Int) -> Unit,
    onToggleVisible: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onRenameLayer: (String, String) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onUpdateSelectedLayer: ((CartoonLayerSpec) -> CartoonLayerSpec) -> Unit,
) {
    var renamingLayer by remember { mutableStateOf<CartoonLayerSpec?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    val selectedLayer = layers.firstOrNull { it.layerId == selectedLayerId }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Add Layer Palette (All 7 Layer Types)
        Text("Add Layer", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CartoonLayerType.entries.forEach { type ->
                OutlinedButton(
                    onClick = { onAddLayerOfType(type) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("cartoon_add_layer_${type.id}"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = ProGold, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(layerTypeIcon(type), contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(type.displayLabel, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // 2. Ordered Multi-Layer Stack (Top to Bottom Z-Order)
        Text("Multi-Layer Stack (Top to Bottom Z-Order)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        if (layers.isEmpty()) {
            Text(
                text = "No layers yet. Add a Background, Character, Prop, Speech Bubble, Text, Audio, or Video layer above.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        } else {
            val ordered = layers.sortedByDescending { it.zOrder }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ordered.forEach { layer ->
                    val isSel = layer.layerId == selectedLayerId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) ElectricBlueContainer else NavySurface,
                        border = BorderStroke(1.dp, if (isSel) ProGold else NavyBorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(layer.layerId) }
                            .testTag("cartoon_layer_row_${layer.layerId}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = layerTypeIcon(layer.layerType),
                                    contentDescription = layer.layerType.displayLabel,
                                    tint = if (layer.isVisible) ElectricCyan else TextMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = layer.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (layer.isVisible) TextPrimary else TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val seatNote = if (!layer.attachedVehicleId.isNullOrBlank() && layer.seatRole != CartoonSeatRole.NONE) {
                                        " · ${layer.seatRole.label}"
                                    } else {
                                        ""
                                    }
                                    Text(
                                        text = "${layer.layerType.displayLabel}$seatNote · Z${layer.zOrder} · ${TimeFormatter.formatDuration(layer.startMs)}–${TimeFormatter.formatDuration(layer.endMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            // Row of Layer Controls: Hide/Show, Lock/Unlock, Rename, Reorder, Duplicate, Delete (full 48.dp touch targets)
                            androidx.compose.foundation.lazy.LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                item("vis") {
                                    IconButton(
                                        onClick = { onToggleVisible(layer.layerId) },
                                        modifier = Modifier.testTag("cartoon_layer_vis_${layer.layerId}"),
                                    ) {
                                        Icon(
                                            imageVector = if (layer.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                            contentDescription = if (layer.isVisible) "Hide layer" else "Show layer",
                                            tint = if (layer.isVisible) ElectricCyan else TextMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                item("lock") {
                                    IconButton(
                                        onClick = { onToggleLock(layer.layerId) },
                                        modifier = Modifier.testTag("cartoon_layer_lock_${layer.layerId}"),
                                    ) {
                                        Icon(
                                            imageVector = if (layer.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                            contentDescription = if (layer.isLocked) "Unlock layer" else "Lock layer",
                                            tint = if (layer.isLocked) StatusCrimson else TextSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                item("rename") {
                                    IconButton(
                                        onClick = {
                                            renamingLayer = layer
                                            renameDraft = layer.label
                                        },
                                        modifier = Modifier.testTag("cartoon_layer_rename_${layer.layerId}"),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = "Rename layer",
                                            tint = ProGold,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                }
                                item("up") {
                                    IconButton(
                                        onClick = { onMoveZ(layer.layerId, +1) },
                                        modifier = Modifier.testTag("cartoon_layer_up_${layer.layerId}"),
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move layer up", tint = TextPrimary, modifier = Modifier.size(18.dp))
                                    }
                                }
                                item("down") {
                                    IconButton(
                                        onClick = { onMoveZ(layer.layerId, -1) },
                                        modifier = Modifier.testTag("cartoon_layer_down_${layer.layerId}"),
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move layer down", tint = TextPrimary, modifier = Modifier.size(18.dp))
                                    }
                                }
                                item("dup") {
                                    IconButton(
                                        onClick = { onDuplicate(layer.layerId) },
                                        modifier = Modifier.testTag("cartoon_layer_dup_${layer.layerId}"),
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate layer", tint = ElectricBlueBright, modifier = Modifier.size(17.dp))
                                    }
                                }
                                item("del") {
                                    IconButton(
                                        onClick = { onDelete(layer.layerId) },
                                        modifier = Modifier.testTag("cartoon_layer_del_${layer.layerId}"),
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete layer", tint = StatusCrimson, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Selected Layer Transform, Flip H / Flip V & Type-Specific Editor
        if (selectedLayer != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavySurface,
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Transform · ${selectedLayer.label}",
                        style = MaterialTheme.typography.titleSmall,
                        color = ProGold,
                    )

                    // Flip H & Flip V toggles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedLayer.flipHorizontal,
                            onClick = {
                                if (!selectedLayer.isLocked) {
                                    onUpdateSelectedLayer { it.copy(flipHorizontal = !it.flipHorizontal) }
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("Flip Horizontal", fontSize = 11.sp) },
                            colors = cartoonChipColors(),
                            border = cartoonChipBorder(selectedLayer.flipHorizontal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cartoon_layer_flip_h"),
                        )
                        FilterChip(
                            selected = selectedLayer.flipVertical,
                            onClick = {
                                if (!selectedLayer.isLocked) {
                                    onUpdateSelectedLayer { it.copy(flipVertical = !it.flipVertical) }
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("Flip Vertical", fontSize = 11.sp) },
                            colors = cartoonChipColors(),
                            border = cartoonChipBorder(selectedLayer.flipVertical),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cartoon_layer_flip_v"),
                        )
                    }

                    // Move X / Y, Scale, Rotate Sliders
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Move X: ${(selectedLayer.posX * 100).roundToInt()}%", fontSize = 11.sp, color = TextSecondary)
                            Slider(
                                value = selectedLayer.posX,
                                onValueChange = { v -> if (!selectedLayer.isLocked) onUpdateSelectedLayer { it.copy(posX = v) } },
                                valueRange = 0.05f..0.95f,
                                colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan, inactiveTrackColor = NavyBorder),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Move Y: ${(selectedLayer.posY * 100).roundToInt()}%", fontSize = 11.sp, color = TextSecondary)
                            Slider(
                                value = selectedLayer.posY,
                                onValueChange = { v -> if (!selectedLayer.isLocked) onUpdateSelectedLayer { it.copy(posY = v) } },
                                valueRange = 0.05f..0.95f,
                                colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan, inactiveTrackColor = NavyBorder),
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Scale: ${(selectedLayer.scale * 100).roundToInt()}%", fontSize = 11.sp, color = TextSecondary)
                            Slider(
                                value = selectedLayer.scale,
                                onValueChange = { v -> if (!selectedLayer.isLocked) onUpdateSelectedLayer { it.copy(scale = v) } },
                                valueRange = 0.35f..2.5f,
                                colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricBlueBright, inactiveTrackColor = NavyBorder),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Rotate: ${selectedLayer.rotationDeg.roundToInt()}°", fontSize = 11.sp, color = TextSecondary)
                            Slider(
                                value = selectedLayer.rotationDeg,
                                onValueChange = { v -> if (!selectedLayer.isLocked) onUpdateSelectedLayer { it.copy(rotationDeg = v) } },
                                valueRange = -180f..180f,
                                colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricBlueBright, inactiveTrackColor = NavyBorder),
                            )
                        }
                    }

                    // Inline Text editor for TEXT or SPEECH_BUBBLE layers
                    if (selectedLayer.layerType == CartoonLayerType.TEXT || selectedLayer.layerType == CartoonLayerType.SPEECH_BUBBLE) {
                        OutlinedTextField(
                            value = selectedLayer.bubbleText,
                            onValueChange = { txt -> onUpdateSelectedLayer { it.copy(bubbleText = txt) } },
                            label = { Text(if (selectedLayer.layerType == CartoonLayerType.TEXT) "Text Content" else "Speech Text") },
                            singleLine = false,
                            maxLines = 2,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ProGold,
                                unfocusedBorderColor = NavyBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    // Inline Volume slider for AUDIO layers
                    if (selectedLayer.layerType == CartoonLayerType.AUDIO) {
                        Text("Audio Gain: ${(selectedLayer.audioVolume * 100).roundToInt()}%", fontSize = 11.sp, color = TextSecondary)
                        Slider(
                            value = selectedLayer.audioVolume,
                            onValueChange = { vol -> onUpdateSelectedLayer { it.copy(audioVolume = vol) } },
                            valueRange = 0f..2f,
                            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan, inactiveTrackColor = NavyBorder),
                        )
                    }
                }
            }
        }
    }

    if (renamingLayer != null) {
        val target = renamingLayer!!
        AlertDialog(
            onDismissRequest = { renamingLayer = null },
            containerColor = NavyCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Rename Layer", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    label = { Text("Layer name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ProGold,
                        unfocusedBorderColor = NavyBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cartoon_layer_rename_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = renameDraft.trim()
                        if (trimmed.isNotEmpty()) onRenameLayer(target.layerId, trimmed)
                        renamingLayer = null
                    },
                    modifier = Modifier.testTag("cartoon_layer_rename_confirm"),
                ) {
                    Text("Save", color = ProGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingLayer = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }
}

private fun layerTypeIcon(type: CartoonLayerType): ImageVector = when (type) {
    CartoonLayerType.BACKGROUND -> Icons.Rounded.Landscape
    CartoonLayerType.CHARACTER -> Icons.Rounded.Face
    CartoonLayerType.PROP -> Icons.Rounded.Star
    CartoonLayerType.SPEECH_BUBBLE -> Icons.Rounded.ChatBubbleOutline
    CartoonLayerType.TEXT -> Icons.Rounded.Title
    CartoonLayerType.AUDIO -> Icons.Rounded.Audiotrack
    CartoonLayerType.VIDEO -> Icons.Rounded.Videocam
}
