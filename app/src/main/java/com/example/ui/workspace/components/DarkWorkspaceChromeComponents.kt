package com.example.ui.workspace.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.DeviceExportCapabilities
import com.example.data.local.ProjectEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.EditorResolutionOption
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ProGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val HeaderSurfaceBg = Color(0xFF0E1119)
private val HeaderPillBg = Color(0xFF171C28)

/**
 * Top Dark Animation Editor Header: Close (X), NCC PRO · ARIF SKP title,
 * Resolution Selector Pill (720P/1080P/1440P/4K), Direct MP4 Export icon, and Rose/Red Done button.
 */
@Composable
fun DarkWorkspaceTopHeader(
    project: ProjectEntity?,
    showResolutionMenu: Boolean,
    onToggleResolutionMenu: (Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenSpecs: () -> Unit,
    onSelectResolution: (EditorResolutionOption) -> Unit,
    onOpenExport: (Long) -> Unit,
    onOpenDoneSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = HeaderSurfaceBg,
        modifier = modifier
            .fillMaxWidth()
            .testTag("capcut_top_header"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(HeaderPillBg)
                    .testTag("workspace_back_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(id = R.string.workspace_back_cd),
                    tint = Color.White,
                    modifier = Modifier.size(21.dp),
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = project != null, onClick = onOpenSpecs)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("workspace_header_specs_trigger"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = "NCC PRO",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.testTag("workspace_brand_title"),
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = ProGold.copy(alpha = 0.16f),
                        border = BorderStroke(0.8.dp, ProGold.copy(alpha = 0.65f)),
                    ) {
                        Text(
                            text = "ARIF SKP",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = ProGold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
                project?.let {
                    Text(
                        text = "${it.title} · ${it.aspectRatio} · ${it.targetFps}FPS",
                        fontSize = 10.sp,
                        color = Color(0xFF93A0BA),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            project?.let { proj ->
                val currentRes = EditorResolutionOption.fromStored(proj.targetResolution)
                Box {
                    Surface(
                        onClick = { onToggleResolutionMenu(true) },
                        shape = RoundedCornerShape(9.dp),
                        color = HeaderPillBg,
                        border = BorderStroke(1.dp, Color(0xFF283147)),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("workspace_resolution_selector"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = currentRes.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Select resolution",
                                tint = Color(0xFFB4BED4),
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showResolutionMenu,
                        onDismissRequest = { onToggleResolutionMenu(false) },
                        containerColor = NavySurface,
                    ) {
                        EditorResolutionOption.entries.forEach { option ->
                            val isCurrent = option == currentRes
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = option.label,
                                            fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = if (isCurrent) ElectricCyan else Color.White,
                                            fontSize = 13.sp,
                                        )
                                        Text(
                                            text = option.subtitle,
                                            fontSize = 10.sp,
                                            color = TextSecondary,
                                        )
                                    }
                                },
                                onClick = {
                                    onToggleResolutionMenu(false)
                                    onSelectResolution(option)
                                },
                                modifier = Modifier.testTag("resolution_option_${option.id}"),
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { onOpenExport(proj.id) },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(HeaderPillBg)
                        .testTag("workspace_export_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Publish,
                        contentDescription = "Export MP4 video",
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Button(
                    onClick = onOpenDoneSheet,
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkEditorRoseAccent,
                        contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("workspace_done_button"),
                ) {
                    Text(
                        text = "Done",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Preview Quick Pills (`Zoom all`, `Full`, `3D Studio`, `More`) +
 * Playback Transport Bar (`Edit`, `<`, `Play/Pause`, `>`, `Undo`, `Redo`, `Fullscreen`).
 */
@Composable
fun DarkWorkspacePreviewControls(
    hasClips: Boolean,
    isPlaying: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    isFullCanvasZoom: Boolean,
    isFullscreenPreview: Boolean,
    onZoomAll: () -> Unit,
    onToggleFullCanvas: () -> Unit,
    onOpenThreeDStudio: () -> Unit,
    onOpenMoreTools: () -> Unit,
    onEditAction: () -> Unit,
    onPrevFrame: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextFrame: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onZoomAll,
                    shape = RoundedCornerShape(8.dp),
                    color = DarkEditorPillBg,
                    border = BorderStroke(1.dp, DarkEditorBorder),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("preview_zoom_all_pill"),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Zoom all",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }
                Surface(
                    onClick = onToggleFullCanvas,
                    shape = RoundedCornerShape(8.dp),
                    color = if (isFullCanvasZoom) DarkEditorRoseAccent.copy(alpha = 0.22f) else DarkEditorPillBg,
                    border = BorderStroke(
                        1.dp,
                        if (isFullCanvasZoom) DarkEditorRoseAccent else DarkEditorBorder,
                    ),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("preview_full_pill"),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Full",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isFullCanvasZoom) DarkEditorRoseAccent else Color.White,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onOpenThreeDStudio,
                    shape = RoundedCornerShape(8.dp),
                    color = DarkEditorPillBg,
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("workspace_3d_studio_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ViewInAr,
                            contentDescription = "3D Studio",
                            tint = ProGold,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "3D Studio",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ProGold,
                        )
                    }
                }
                Surface(
                    onClick = onOpenMoreTools,
                    shape = RoundedCornerShape(8.dp),
                    color = DarkEditorPillBg,
                    border = BorderStroke(1.dp, DarkEditorBorder),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("workspace_more_tools_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "More tools",
                            tint = ElectricCyan,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "More",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
                .testTag("capcut_playback_row"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onEditAction,
                shape = RoundedCornerShape(9.dp),
                color = DarkEditorPillBg,
                border = BorderStroke(1.dp, DarkEditorBorder),
                modifier = Modifier
                    .height(36.dp)
                    .testTag("playback_edit_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit clip",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Edit",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = onPrevFrame,
                    enabled = hasClips,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("playback_prev_frame_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "Previous frame",
                        tint = if (hasClips) Color.White else Color(0xFF4F586E),
                        modifier = Modifier.size(21.dp),
                    )
                }

                Surface(
                    onClick = onTogglePlayPause,
                    enabled = hasClips,
                    shape = RoundedCornerShape(20.dp),
                    color = if (hasClips) Color(0xFF191F2E) else Color(0xFF121520),
                    border = BorderStroke(
                        1.dp,
                        if (hasClips) Color(0xFF2D374E) else Color(0xFF1B2030),
                    ),
                    modifier = Modifier
                        .size(width = 48.dp, height = 36.dp)
                        .testTag("preview_play_pause_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(id = R.string.cd_play_pause),
                            tint = if (hasClips) Color.White else Color(0xFF566078),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onNextFrame,
                    enabled = hasClips,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("playback_next_frame_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Next frame",
                        tint = if (hasClips) Color.White else Color(0xFF4F586E),
                        modifier = Modifier.size(21.dp),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("timeline_undo_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        tint = if (canUndo) Color.White else Color(0xFF4F586E),
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("timeline_redo_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo",
                        tint = if (canRedo) Color.White else Color(0xFF4F586E),
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("workspace_fullscreen_toggle"),
                ) {
                    Icon(
                        imageVector = if (isFullscreenPreview) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = if (isFullscreenPreview) "Exit fullscreen preview" else "Expand fullscreen preview",
                        tint = if (isFullscreenPreview) ElectricCyan else Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

/**
 * Modular Project Specs Bottom Sheet (extracted to keep ProjectWorkspaceScreen compact).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DarkWorkspaceSpecsSheet(
    project: ProjectEntity,
    capabilities: DeviceExportCapabilities,
    onDismiss: () -> Unit,
    onUpdateSpecs: (AspectRatioPreset, Int, String) -> Unit,
    onOpenRename: () -> Unit,
    onToggleDraft: () -> Unit,
    onDuplicateProject: () -> Unit,
) {
    val activeRatio = AspectRatioPreset.fromId(project.aspectRatio)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = NavySurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Project Settings & Canvas",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
            Text(stringResource(id = R.string.aspect_ratio_label), style = MaterialTheme.typography.labelMedium, color = TextMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AspectRatioPreset.entries.forEach { preset ->
                    val selected = activeRatio == preset
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateSpecs(preset, project.targetFps, project.targetResolution) },
                        label = { Text(preset.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = NavyCard,
                            labelColor = TextSecondary,
                            selectedContainerColor = ElectricBlueContainer,
                            selectedLabelColor = TextPrimary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = NavyBorder,
                            selectedBorderColor = ElectricBlue,
                        ),
                    )
                }
            }
            Text(stringResource(id = R.string.settings_default_resolution), style = MaterialTheme.typography.labelMedium, color = TextMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                capabilities.supportedResolutions.forEach { res ->
                    val selected = project.targetResolution == res.id
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateSpecs(activeRatio, project.targetFps, res.id) },
                        label = { Text(res.shortLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = NavyCard,
                            labelColor = TextSecondary,
                            selectedContainerColor = ElectricBlueContainer,
                            selectedLabelColor = TextPrimary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = NavyBorder,
                            selectedBorderColor = ProGold,
                        ),
                    )
                }
            }
            Text("Frame Rate (FPS)", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(24, 30, 60).forEach { fps ->
                    val selected = project.targetFps == fps
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateSpecs(activeRatio, fps, project.targetResolution) },
                        label = { Text("$fps FPS") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = NavyCard,
                            labelColor = TextSecondary,
                            selectedContainerColor = ElectricBlueContainer,
                            selectedLabelColor = TextPrimary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = NavyBorder,
                            selectedBorderColor = ElectricCyan,
                        ),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenRename()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("workspace_rename_button"),
                ) {
                    Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(id = R.string.project_action_rename), color = TextPrimary)
                }
                OutlinedButton(
                    onClick = onToggleDraft,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("workspace_toggle_draft_button"),
                ) {
                    Icon(Icons.Rounded.Workspaces, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(if (project.isDraft) "Mark Active" else "Save Draft", color = ProGold)
                }
            }
            Button(
                onClick = {
                    onDismiss()
                    onDuplicateProject()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("workspace_duplicate_button"),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text(stringResource(id = R.string.workspace_duplicate_project))
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
