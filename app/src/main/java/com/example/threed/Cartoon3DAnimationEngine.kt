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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.TimeFormatter
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToLong

/**
 * PHASE 8 & 15: 3D Animation Engine.
 * Evaluates 12 procedural motion presets, smooth keyframe interpolation, frame stepping, and clip timing.
 */
object Cartoon3DAnimationEngine {

    const val FRAME_DURATION_MS_30FPS: Long = 33L

    fun localTimeForLayer(layer: ThreeDLayerSpec, globalTimeMs: Long): Long =
        (globalTimeMs - layer.startMs).coerceIn(0L, layer.durationMs.coerceAtLeast(1L))

    fun evaluateTransform(layer: ThreeDLayerSpec, globalTimeMs: Long): ThreeDTransform =
        layer.evaluateTransformAt(localTimeForLayer(layer, globalTimeMs))

    fun evaluateAction(layer: ThreeDLayerSpec, globalTimeMs: Long): ThreeDActionPreset =
        layer.actionAt(localTimeForLayer(layer, globalTimeMs))

    fun stepPlayheadFrames(
        currentPlayheadMs: Long,
        deltaFrames: Int,
        sceneDurationMs: Long,
    ): Long = (currentPlayheadMs + deltaFrames * FRAME_DURATION_MS_30FPS)
        .coerceIn(0L, sceneDurationMs.coerceAtLeast(1_000L))
}

@Composable
fun Cartoon3DTransformPanel(
    selectedLayer: ThreeDLayerSpec?,
    transform: ThreeDTransform,
    onTransformChanged: (ThreeDTransform) -> Unit,
    onResetTransform: () -> Unit,
) {
    if (selectedLayer == null) {
        Text("Add or select a 3D model to edit Position, Rotation, and Scale.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        return
    }

    val editable = !selectedLayer.isLocked
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("3D Transform (X / Y / Z)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            if (!editable) {
                Text("Unlock this object in Scene Hierarchy or Objects to edit transform.", style = MaterialTheme.typography.labelSmall, color = ProGold)
            }
        }
        OutlinedButton(
            onClick = onResetTransform,
            enabled = editable,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, NavyBorder),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.testTag("threed_reset_transform_button"),
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Reset", fontSize = 11.sp, color = TextSecondary)
        }
    }

    Text("Position (X, Y, Z)", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
    ThreeDAxisSliderRow("Pos X", transform.posX, -3.5f..3.5f, "threed_pos_x", enabled = editable) { onTransformChanged(transform.copy(posX = it)) }
    ThreeDAxisSliderRow("Pos Y", transform.posY, -2.5f..3.0f, "threed_pos_y", enabled = editable) { onTransformChanged(transform.copy(posY = it)) }
    ThreeDAxisSliderRow("Pos Z", transform.posZ, -3.5f..3.5f, "threed_pos_z", enabled = editable) { onTransformChanged(transform.copy(posZ = it)) }

    Text("Rotation (X, Y, Z)", style = MaterialTheme.typography.labelMedium, color = ProGold)
    ThreeDAxisSliderRow("Rot X", transform.rotX, -180f..180f, "threed_rot_x", suffix = "°", enabled = editable) { onTransformChanged(transform.copy(rotX = it)) }
    ThreeDAxisSliderRow("Rot Y", transform.rotY, -180f..180f, "threed_rot_y", suffix = "°", enabled = editable) { onTransformChanged(transform.copy(rotY = it)) }
    ThreeDAxisSliderRow("Rot Z", transform.rotZ, -180f..180f, "threed_rot_z", suffix = "°", enabled = editable) { onTransformChanged(transform.copy(rotZ = it)) }

    Text("Scale (X, Y, Z)", style = MaterialTheme.typography.labelMedium, color = ElectricBlueBright)
    ThreeDAxisSliderRow("Scale X", transform.scaleX, 0.25f..2.5f, "threed_scale_x", suffix = "x", enabled = editable) { onTransformChanged(transform.copy(scaleX = it)) }
    ThreeDAxisSliderRow("Scale Y", transform.scaleY, 0.25f..2.5f, "threed_scale_y", suffix = "x", enabled = editable) { onTransformChanged(transform.copy(scaleY = it)) }
    ThreeDAxisSliderRow("Scale Z", transform.scaleZ, 0.25f..2.5f, "threed_scale_z", suffix = "x", enabled = editable) { onTransformChanged(transform.copy(scaleZ = it)) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Cartoon3DActionsPanel(
    selectedLayer: ThreeDLayerSpec?,
    activeLocalMs: Long,
    sceneDurationMs: Long,
    isLooping: Boolean = true,
    isReversed: Boolean = false,
    hasCopiedKeyframe: Boolean = false,
    onToggleLoop: () -> Unit = {},
    onToggleReverse: () -> Unit = {},
    onSelectAction: (ThreeDActionPreset) -> Unit,
    onUpdateTiming: (startMs: Long, durationMs: Long) -> Unit,
    onJumpToKeyframe: (Long) -> Unit,
    onDeleteKeyframe: (Long) -> Unit,
    onDuplicateKeyframe: (ThreeDKeyframe) -> Unit = {},
    onCopyKeyframe: () -> Unit = {},
    onPasteKeyframe: () -> Unit = {},
    onAddKeyframe: () -> Unit,
) {
    if (selectedLayer == null) {
        Text("Select a 3D object to assign animation presets, timing, and keyframes.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        return
    }

    val currentAction = selectedLayer.actionAt(activeLocalMs)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("3D Animation Engine (20 Presets)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StudioFilterChip(
                label = if (isLooping) "Loop ON" else "Loop OFF",
                selected = isLooping,
                testTag = "threed_anim_loop_btn",
                onClick = onToggleLoop,
            )
            StudioFilterChip(
                label = if (isReversed) "Rev ON" else "Reverse",
                selected = isReversed,
                testTag = "threed_anim_reverse_btn",
                onClick = onToggleReverse,
            )
        }
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ThreeDActionPreset.entries.forEach { act ->
            val sel = currentAction == act
            FilterChip(
                selected = sel,
                onClick = { onSelectAction(act) },
                label = { Text(act.label) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = NavySurface,
                    labelColor = TextSecondary,
                    selectedContainerColor = ElectricBlueContainer,
                    selectedLabelColor = ProGold,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = sel,
                    borderColor = NavyBorder,
                    selectedBorderColor = ProGold,
                ),
                modifier = Modifier.testTag("threed_action_${act.id}"),
            )
        }
    }

    val safeDur = sceneDurationMs.coerceAtLeast(1_000L)
    val maxStart = (selectedLayer.endMs - 500L).coerceAtLeast(0L)
    val startFrame = (selectedLayer.startMs / Cartoon3DAnimationEngine.FRAME_DURATION_MS_30FPS).toInt()
    val endFrame = (selectedLayer.endMs / Cartoon3DAnimationEngine.FRAME_DURATION_MS_30FPS).toInt()
    Text(
        text = "Frames: F${startFrame.toString().padStart(3, '0')}–F${endFrame.toString().padStart(3, '0')} · ${TimeFormatter.formatDuration(selectedLayer.startMs)}–${TimeFormatter.formatDuration(selectedLayer.endMs)} (${TimeFormatter.formatDuration(selectedLayer.durationMs)})",
        style = MaterialTheme.typography.labelMedium,
        color = ElectricCyan,
    )
    ThreeDAxisSliderRow(
        label = "Start F",
        value = selectedLayer.startMs / 1000f,
        range = 0f..(maxStart.coerceAtLeast(100L) / 1000f),
        tag = "threed_action_start_slider",
        suffix = "s",
        enabled = !selectedLayer.isLocked,
    ) { sec ->
        val ns = (sec * 1000f).roundToLong().coerceIn(0L, maxStart)
        val nd = (selectedLayer.endMs - ns).coerceAtLeast(500L)
        onUpdateTiming(ns, nd)
    }
    ThreeDAxisSliderRow(
        label = "End Dur",
        value = selectedLayer.durationMs / 1000f,
        range = 0.5f..((safeDur - selectedLayer.startMs).coerceAtLeast(600L) / 1000f),
        tag = "threed_action_dur_slider",
        suffix = "s",
        enabled = !selectedLayer.isLocked,
    ) { sec ->
        val nd = (sec * 1000f).roundToLong().coerceIn(500L, (safeDur - selectedLayer.startMs).coerceAtLeast(500L))
        onUpdateTiming(selectedLayer.startMs, nd)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Timeline Keyframes (${selectedLayer.keyframes.size})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        OutlinedButton(
            onClick = onAddKeyframe,
            enabled = !selectedLayer.isLocked,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.75f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = ProGold, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add at ${TimeFormatter.formatTimecodePrecise(activeLocalMs)}", fontSize = 11.sp, color = ProGold)
        }
    }

    // Keyframe Copy / Paste Clipboard Row
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = onCopyKeyframe,
            enabled = !selectedLayer.isLocked,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("threed_kf_copy_btn"),
        ) {
            Text("Copy KF @ Playhead", fontSize = 11.sp, color = ElectricCyan)
        }
        OutlinedButton(
            onClick = onPasteKeyframe,
            enabled = !selectedLayer.isLocked && hasCopiedKeyframe,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (hasCopiedKeyframe) ProGold.copy(alpha = 0.8f) else NavyBorder),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("threed_kf_paste_btn"),
        ) {
            Text(
                text = if (hasCopiedKeyframe) "Paste KF Here" else "Paste KF (Empty)",
                fontSize = 11.sp,
                color = if (hasCopiedKeyframe) ProGold else TextMuted,
            )
        }
    }

    if (selectedLayer.keyframes.isEmpty()) {
        Text(
            text = "No keyframes yet. Scrub timeline, adjust Transform or Action, and tap + KF to interpolate smoothly.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            selectedLayer.keyframes.sortedBy { it.timeMs }.forEach { kf ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onJumpToKeyframe(kf.timeMs) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${TimeFormatter.formatTimecodePrecise(kf.timeMs)} · ${kf.action.label}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ProGold,
                            )
                            Text(
                                text = "Pos(${"%.1f".format(kf.transform.posX)}, ${"%.1f".format(kf.transform.posY)}, ${"%.1f".format(kf.transform.posZ)}) · RotY ${kf.transform.rotY.toInt()}°",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { onDuplicateKeyframe(kf) },
                                enabled = !selectedLayer.isLocked,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("threed_kf_dup_${kf.timeMs}"),
                            ) {
                                Text("Dup", fontSize = 10.sp, color = ElectricCyan)
                            }
                            IconButton(onClick = { onDeleteKeyframe(kf.timeMs) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete keyframe", tint = StatusCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}
