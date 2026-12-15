package com.example.ui.workspace.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FilterBAndW
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SettingsInputComponent
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AudioVoiceChangerPreset
import com.example.data.model.CameraMotionPreset
import com.example.data.model.CollageLayoutPreset
import com.example.data.model.DarkEditorTool
import com.example.media.export.OutroConfig
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusCrimson
import kotlin.math.roundToInt

// Shared Dark Animation Editor Palette
val DarkEditorRoseAccent = Color(0xFFE94B6A)
val DarkEditorBarBg = Color(0xFF0C0E15)
val DarkEditorPillBg = Color(0xFF171C28)
val DarkEditorCardBg = Color(0xFF121622)
val DarkEditorBorder = Color(0xFF252E42)
val DarkEditorMutedText = Color(0xFF93A0BA)

/**
 * Collapsible Dark Animation Video Editor Bottom Toolbar featuring the `<` / `<<` collapse
 * toggle on the left and all 30 working tools in exact order.
 */
@Composable
fun DarkAnimationCollapsibleToolbar(
    activeTool: DarkEditorTool?,
    isCollapsed: Boolean,
    hasActiveSelection: Boolean,
    onToggleCollapse: () -> Unit,
    onSelectTool: (DarkEditorTool) -> Unit,
    onDeleteKeyframe: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = DarkEditorBarBg,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("dark_animation_bottom_toolbar"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = Color(0xFF1D2333))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Signature `<` / `<<` Collapsible Toggle on Left
                Surface(
                    onClick = onToggleCollapse,
                    shape = RoundedCornerShape(10.dp),
                    color = DarkEditorPillBg,
                    border = BorderStroke(1.dp, DarkEditorBorder),
                    modifier = Modifier
                        .size(width = 38.dp, height = 52.dp)
                        .testTag("dark_toolbar_collapse_btn"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isCollapsed) {
                                Icons.Rounded.KeyboardDoubleArrowRight
                            } else {
                                Icons.Rounded.KeyboardDoubleArrowLeft
                            },
                            contentDescription = if (isCollapsed) "Expand toolbar" else "Collapse toolbar",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                AnimatedContent(
                    targetState = isCollapsed,
                    label = "dark_toolbar_collapse_anim",
                    modifier = Modifier.weight(1f),
                ) { collapsed ->
                    if (collapsed) {
                        // Compact Collapsed Strip: quick Split, Delete, Del KF, Expand All
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dark_toolbar_collapsed_strip"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CompactToolbarChip(
                                label = "Split",
                                icon = Icons.Rounded.ContentCut,
                                tint = ElectricCyan,
                                tag = "dark_collapsed_split",
                                onClick = { onSelectTool(DarkEditorTool.SPLIT) },
                                modifier = Modifier.weight(1f),
                            )
                            CompactToolbarChip(
                                label = "Delete",
                                icon = Icons.Rounded.DeleteOutline,
                                tint = DarkEditorRoseAccent,
                                tag = "dark_collapsed_delete",
                                onClick = { onSelectTool(DarkEditorTool.DELETE) },
                                modifier = Modifier.weight(1f),
                            )
                            CompactToolbarChip(
                                label = "Del KF",
                                icon = Icons.Rounded.Diamond,
                                tint = ProGold,
                                tag = "dark_collapsed_del_kf",
                                onClick = onDeleteKeyframe,
                                modifier = Modifier.weight(1f),
                            )
                            CompactToolbarChip(
                                label = "All Tools",
                                icon = Icons.Rounded.ChevronRight,
                                tint = Color.White,
                                tag = "dark_collapsed_expand_all",
                                onClick = onToggleCollapse,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        // Full 30-Tool Horizontal Strip
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dark_animation_toolbar_list"),
                            contentPadding = PaddingValues(end = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            items(DarkEditorTool.entries, key = { it.id }) { tool ->
                                val selected = activeTool == tool
                                val accent = toolAccentColor(tool)
                                val isDelete = tool == DarkEditorTool.DELETE
                                val tint = when {
                                    selected -> accent
                                    isDelete -> DarkEditorRoseAccent
                                    else -> Color(0xFFD6DEEF)
                                }
                                Surface(
                                    onClick = { onSelectTool(tool) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        selected -> accent.copy(alpha = 0.18f)
                                        isDelete && hasActiveSelection -> DarkEditorRoseAccent.copy(alpha = 0.12f)
                                        else -> Color.Transparent
                                    },
                                    border = if (selected) {
                                        BorderStroke(1.dp, accent.copy(alpha = 0.7f))
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .widthIn(min = 58.dp)
                                        .height(52.dp)
                                        .testTag("dark_editor_tool_${tool.id}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = toolIcon(tool),
                                            contentDescription = tool.label,
                                            tint = tint,
                                            modifier = Modifier.size(19.dp),
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = tool.label,
                                            fontSize = 9.5.sp,
                                            fontWeight = if (selected || isDelete) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected || isDelete) tint else Color(0xFFB5C0D6),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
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
}

@Composable
private fun CompactToolbarChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = DarkEditorPillBg,
        border = BorderStroke(1.dp, DarkEditorBorder),
        modifier = modifier
            .height(46.dp)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun toolIcon(tool: DarkEditorTool): ImageVector = when (tool) {
    DarkEditorTool.SPLIT -> Icons.Rounded.ContentCut
    DarkEditorTool.SPEED -> Icons.Rounded.Speed
    DarkEditorTool.VOLUME -> Icons.AutoMirrored.Rounded.VolumeUp
    DarkEditorTool.ANIMATION -> Icons.Rounded.Animation
    DarkEditorTool.DELETE -> Icons.Rounded.DeleteOutline
    DarkEditorTool.CROP -> Icons.Rounded.Crop
    DarkEditorTool.TRANSITION -> Icons.Rounded.AutoAwesomeMotion
    DarkEditorTool.SMART_CROP -> Icons.Rounded.CropFree
    DarkEditorTool.MIRROR -> Icons.Rounded.Flip
    DarkEditorTool.COLLAGE -> Icons.Rounded.GridView
    DarkEditorTool.FILTER -> Icons.Rounded.ColorLens
    DarkEditorTool.ADJUST -> Icons.Rounded.Tune
    DarkEditorTool.COPY -> Icons.Rounded.ContentCopy
    DarkEditorTool.ROTATE -> Icons.Rounded.Rotate90DegreesCw
    DarkEditorTool.PROPERTY -> Icons.Rounded.SettingsInputComponent
    DarkEditorTool.BEAUTY -> Icons.Rounded.FaceRetouchingNatural
    DarkEditorTool.DENOISE -> Icons.Rounded.GraphicEq
    DarkEditorTool.VOICE_SHIFT -> Icons.Rounded.RecordVoiceOver
    DarkEditorTool.STABILIZE -> Icons.Rounded.Vibration
    DarkEditorTool.VIDEO_EFFECTS -> Icons.Rounded.AutoAwesome
    DarkEditorTool.SMART_CUTOUT -> Icons.Rounded.AutoFixHigh
    DarkEditorTool.BEAT_SYNC -> Icons.Rounded.GraphicEq
    DarkEditorTool.OPACITY -> Icons.Rounded.Opacity
    DarkEditorTool.FREEZE -> Icons.Rounded.AcUnit
    DarkEditorTool.MASK -> Icons.Rounded.FilterBAndW
    DarkEditorTool.CHROMA -> Icons.Rounded.PersonRemove
    DarkEditorTool.OVERLAY -> Icons.Rounded.Layers
    DarkEditorTool.REPLACE -> Icons.Rounded.SwapHoriz
    DarkEditorTool.REVERSE -> Icons.Rounded.FastRewind
    DarkEditorTool.ORDER -> Icons.Rounded.SwapVert
}

private fun toolAccentColor(tool: DarkEditorTool): Color = when (tool) {
    DarkEditorTool.DELETE -> DarkEditorRoseAccent
    DarkEditorTool.ANIMATION, DarkEditorTool.TRANSITION, DarkEditorTool.BEAT_SYNC -> ProGold
    DarkEditorTool.BEAUTY, DarkEditorTool.VIDEO_EFFECTS -> DarkEditorRoseAccent
    DarkEditorTool.CHROMA, DarkEditorTool.SMART_CUTOUT, DarkEditorTool.OVERLAY -> ElectricCyan
    else -> ElectricBlue
}

/**
 * Rose/Red "Done" Action Sheet: Export MP4 (with mandatory 3s branded outro), Save Draft & Exit,
 * or Delete Project (part of the Complete Delete System).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DarkDoneExportSheet(
    projectTitle: String,
    resolutionLabel: String,
    aspectRatioLabel: String,
    fps: Int,
    onDismiss: () -> Unit,
    onExportMp4: () -> Unit,
    onSaveAndExit: () -> Unit,
    onDeleteKeyframeAtPlayhead: () -> Unit,
    onDeleteProject: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var confirmProjectDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkEditorCardBg,
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("dark_done_export_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Finish · $projectTitle",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "NCC PRO · ARIF SKP · $resolutionLabel · $aspectRatioLabel · ${fps}FPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkEditorMutedText,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close finish sheet", tint = DarkEditorMutedText)
                }
            }

            // Mandatory 3s Outro Locked Badge
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DarkEditorPillBg,
                border = BorderStroke(1.dp, ProGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Mandatory ${OutroConfig.MANDATORY_DURATION_SECONDS}s Branded Outro (${OutroConfig.DEFAULT_PRIMARY_TEXT} · ${OutroConfig.DEFAULT_SUBTITLE_TEXT}) automatically appended.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ProGold,
                    )
                }
            }

            Button(
                onClick = { onDismiss(); onExportMp4() },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DarkEditorRoseAccent, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("dark_done_export_mp4_btn"),
            ) {
                Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Export MP4 Video ($resolutionLabel)", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }

            OutlinedButton(
                onClick = { onDismiss(); onSaveAndExit() },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("dark_done_save_exit_btn"),
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save Draft & Return Home", color = ElectricCyan, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = { onDismiss(); onDeleteKeyframeAtPlayhead() },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ProGold.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("dark_done_delete_kf_btn"),
            ) {
                Icon(Icons.Rounded.Diamond, contentDescription = null, tint = ProGold, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text("Delete Keyframe at Playhead", color = ProGold, fontWeight = FontWeight.Bold)
            }

            HorizontalDivider(color = DarkEditorBorder)

            if (!confirmProjectDelete) {
                OutlinedButton(
                    onClick = { confirmProjectDelete = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dark_done_delete_project_btn"),
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = StatusCrimson, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Delete Project", color = StatusCrimson, fontWeight = FontWeight.Bold)
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusCrimson.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusCrimson),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Permanently delete \"$projectTitle\" and all its timeline tracks?",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { confirmProjectDelete = false },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Cancel", color = Color.White)
                            }
                            Button(
                                onClick = {
                                    onDismiss()
                                    onDeleteProject()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson, contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dark_done_confirm_delete_project_btn"),
                            ) {
                                Text("Confirm Delete", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

/**
 * Property & Opacity Inspector Sheet for active clip or overlay layer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DarkClipPropertySheet(
    targetName: String,
    initialScale: Float,
    initialPosX: Float,
    initialPosY: Float,
    initialRotation: Float,
    initialOpacity: Float,
    opacityFocusOnly: Boolean,
    onDismiss: () -> Unit,
    onApply: (scale: Float, posX: Float, posY: Float, rotation: Float, opacity: Float) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var scale by remember { mutableFloatStateOf(initialScale.coerceIn(0.25f, 3f)) }
    var posX by remember { mutableFloatStateOf(initialPosX.coerceIn(0f, 1f)) }
    var posY by remember { mutableFloatStateOf(initialPosY.coerceIn(0f, 1f)) }
    var rotation by remember { mutableFloatStateOf(initialRotation.coerceIn(-180f, 180f)) }
    var opacity by remember { mutableFloatStateOf(initialOpacity.coerceIn(0.05f, 1f)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkEditorCardBg,
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag(if (opacityFocusOnly) "dark_opacity_sheet" else "dark_property_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (opacityFocusOnly) "Opacity · $targetName" else "Layer Property · $targetName",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text("Live preview & Undo checkpointed", style = MaterialTheme.typography.labelSmall, color = DarkEditorMutedText)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = DarkEditorMutedText)
                }
            }

            PropertySliderRow(
                label = "Opacity",
                valueLabel = "${(opacity * 100).roundToInt()}%",
                value = opacity,
                range = 0.05f..1f,
                accent = DarkEditorRoseAccent,
                onChange = { opacity = it },
            )

            if (!opacityFocusOnly) {
                PropertySliderRow(
                    label = "Scale",
                    valueLabel = "${"%.2f".format(scale)}x",
                    value = scale,
                    range = 0.25f..3f,
                    accent = ElectricCyan,
                    onChange = { scale = it },
                )
                PropertySliderRow(
                    label = "Position X",
                    valueLabel = "${(posX * 100).roundToInt()}%",
                    value = posX,
                    range = 0f..1f,
                    accent = ElectricBlue,
                    onChange = { posX = it },
                )
                PropertySliderRow(
                    label = "Position Y",
                    valueLabel = "${(posY * 100).roundToInt()}%",
                    value = posY,
                    range = 0f..1f,
                    accent = ElectricBlue,
                    onChange = { posY = it },
                )
                PropertySliderRow(
                    label = "Rotation",
                    valueLabel = "${rotation.roundToInt()}°",
                    value = rotation,
                    range = -180f..180f,
                    accent = ProGold,
                    onChange = { rotation = it },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        scale = 1f; posX = 0.5f; posY = 0.5f; rotation = 0f; opacity = 1f
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Reset", color = Color.White)
                }
                Button(
                    onClick = {
                        onApply(scale, posX, posY, rotation, opacity)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkEditorRoseAccent, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("dark_property_apply_btn"),
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun PropertySliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Text(valueLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = DarkEditorPillBg,
            ),
        )
    }
}

/**
 * Animation Presets & Keyframe Launcher Sheet (`Animation` tool).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DarkAnimationPresetsSheet(
    onDismiss: () -> Unit,
    onApplyMotionPreset: (CameraMotionPreset) -> Unit,
    onOpenKeyframeStudio: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkEditorCardBg,
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("dark_animation_presets_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Clip & Layer Animation", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = DarkEditorMutedText)
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CameraMotionPreset.entries.forEach { preset ->
                    Surface(
                        onClick = {
                            onApplyMotionPreset(preset)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = DarkEditorPillBg,
                        border = BorderStroke(1.dp, DarkEditorBorder),
                        modifier = Modifier.testTag("dark_anim_preset_${preset.id}"),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                            Text(preset.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(preset.description, fontSize = 9.5.sp, color = DarkEditorMutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Button(
                onClick = { onDismiss(); onOpenKeyframeStudio() },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = Color(0xFF0A0C12)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("dark_anim_open_keyframes_btn"),
            ) {
                Icon(Icons.Rounded.Diamond, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open Custom Keyframe Graph", fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

/**
 * VoiceShift Sheet (`VoiceShift` tool) wired to real AudioVoiceChangerPreset + Denoise.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DarkVoiceShiftSheet(
    onDismiss: () -> Unit,
    onSelectVoicePreset: (AudioVoiceChangerPreset) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkEditorCardBg,
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("dark_voice_shift_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("VoiceShift Studio", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AudioVoiceChangerPreset.entries.forEach { preset ->
                    Surface(
                        onClick = {
                            onSelectVoicePreset(preset)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = DarkEditorPillBg,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("dark_voice_${preset.id}"),
                    ) {
                        Text(
                            text = preset.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

/**
 * Collage Layout Picker Sheet (`Collage` tool).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DarkCollageLayoutSheet(
    onDismiss: () -> Unit,
    onApplyLayout: (CollageLayoutPreset) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkEditorCardBg,
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("dark_collage_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Collage & Split-Screen", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
            CollageLayoutPreset.entries.forEach { preset ->
                Surface(
                    onClick = {
                        onApplyLayout(preset)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = DarkEditorPillBg,
                    border = BorderStroke(1.dp, DarkEditorBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dark_collage_${preset.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Rounded.GridView, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                        Column {
                            Text(preset.label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(preset.description, fontSize = 10.5.sp, color = DarkEditorMutedText)
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

/**
 * Layer & Clip Reorder Sheet (`Order` tool).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DarkLayerOrderSheet(
    canMoveClipLeft: Boolean,
    canMoveClipRight: Boolean,
    hasSelectedOverlay: Boolean,
    onDismiss: () -> Unit,
    onMoveClipLeft: () -> Unit,
    onMoveClipRight: () -> Unit,
    onBringOverlayForward: () -> Unit,
    onSendOverlayBackward: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkEditorCardBg,
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("dark_order_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Clip & Layer Order", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onMoveClipLeft(); onDismiss() },
                    enabled = canMoveClipLeft,
                    modifier = Modifier.weight(1f).testTag("dark_order_clip_left"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Move Earlier", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { onMoveClipRight(); onDismiss() },
                    enabled = canMoveClipRight,
                    modifier = Modifier.weight(1f).testTag("dark_order_clip_right"),
                ) {
                    Text("Move Later", fontSize = 12.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
            if (hasSelectedOverlay) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onBringOverlayForward(); onDismiss() },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF06101B)),
                        modifier = Modifier.weight(1f).testTag("dark_order_bring_forward"),
                    ) {
                        Text("Bring Forward", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { onSendOverlayBackward(); onDismiss() },
                        modifier = Modifier.weight(1f).testTag("dark_order_send_backward"),
                    ) {
                        Text("Send Back", fontSize = 12.sp, color = Color.White)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
