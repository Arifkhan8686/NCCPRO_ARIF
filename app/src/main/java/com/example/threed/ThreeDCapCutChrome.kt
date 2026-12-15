package com.example.threed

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.core.ExportResolution
import com.example.core.TimeFormatter
import com.example.data.model.AspectRatioPreset
import com.example.media.export.OutroConfig
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusEmerald

// Shared dark CapCut-style surface tokens matching ProjectWorkspaceScreen
internal val ThreeDCapCutCanvasBg = Color(0xFF090B11)
internal val ThreeDCapCutHeaderBg = Color(0xFF0E1119)
internal val ThreeDCapCutBarBg = Color(0xFF0D1018)
internal val ThreeDCapCutPillBg = Color(0xFF171C28)
internal val ThreeDCapCutCardBg = Color(0xFF121622)
internal val ThreeDCapCutBorder = Color(0xFF252E42)
internal val ThreeDCapCutSubtleBorder = Color(0xFF1C2233)
internal val ThreeDCapCutMutedText = Color(0xFF93A0BA)

/**
 * Exact 11-tool dark CapCut-style bottom strip for NCC PRO 3D Animation Studio.
 */
enum class ThreeDCapCutTool(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val accent: Color,
) {
    CHARACTER("character", "Character", Icons.Rounded.Person, ElectricCyan),
    ANIMATION("animation", "Animation", Icons.Rounded.MovieCreation, ElectricBlue),
    SCENE("scene", "Scene", Icons.Rounded.Landscape, StatusEmerald),
    OBJECTS("objects", "Objects", Icons.Rounded.Category, ElectricCyan),
    CAMERA("camera", "Camera", Icons.Rounded.Videocam, Color(0xFF7B8BFF)),
    LIGHTING("lighting", "Lighting", Icons.Rounded.LightMode, ProGold),
    MATERIALS("materials", "Materials", Icons.Rounded.Palette, Color(0xFFFF8A65)),
    VFX("vfx", "VFX", Icons.Rounded.AutoFixHigh, Color(0xFFCE93D8)),
    KEYFRAME("keyframe", "Keyframe", Icons.Rounded.Diamond, ProGold),
    AUDIO("audio", "Audio", Icons.Rounded.MusicNote, ElectricCyan),
    MORE("more", "More", Icons.Rounded.MoreHoriz, Color(0xFFB4BED4)),
}

/**
 * Compact Dark CapCut-Style Top Bar for 3D Animation Studio:
 * Back · NCC PRO · 3D Animation Studio · Resolution/FPS/Aspect Selector · Bright Export CTA
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDCapCutTopBar(
    projectTitle: String,
    autosaveStatus: String,
    exportConfig: Cartoon3DExportConfig,
    onNavigateBack: () -> Unit,
    onRenameProject: () -> Unit,
    onSelectResolution: (ExportResolution) -> Unit,
    onSelectFps: (Int) -> Unit,
    onSelectAspectRatio: (AspectRatioPreset) -> Unit,
    onOpenExport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSpecsMenu by remember { mutableStateOf(false) }
    val resShort = when (exportConfig.resolution) {
        ExportResolution.HD_720P -> "720P"
        ExportResolution.FHD_1080P -> "1080P"
        ExportResolution.QHD_2K -> "1440P"
        ExportResolution.UHD_4K -> "4K"
        else -> exportConfig.resolution.shortLabel.uppercase()
    }

    Surface(
        color = ThreeDCapCutHeaderBg,
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .testTag("threed_workspace_top_bar"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Back / Exit to 3D Home / NCC PRO
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ThreeDCapCutPillBg)
                        .testTag("threed_ws_home_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back from 3D Animation Studio",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }

                // Brand Title ("NCC PRO · 3D Animation Studio") + tappable scene title
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onRenameProject() }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("threed_ws_project_name"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = "NCC PRO · 3D Animation Studio",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("threed_capcut_brand_title"),
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = ProGold.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, ProGold.copy(alpha = 0.65f)),
                        ) {
                            Text(
                                text = "ARIF SKP",
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ProGold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Text(
                        text = "$projectTitle · ${exportConfig.aspectRatio.label} · $autosaveStatus",
                        fontSize = 10.sp,
                        color = ThreeDCapCutMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Resolution / FPS / Aspect Selector Pill
                Box {
                    Surface(
                        onClick = { showSpecsMenu = true },
                        shape = RoundedCornerShape(9.dp),
                        color = ThreeDCapCutPillBg,
                        border = BorderStroke(1.dp, ThreeDCapCutBorder),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("threed_ws_resolution_fps_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "$resShort · ${exportConfig.fps}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Select 3D resolution and frame rate",
                                tint = ThreeDCapCutMutedText,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showSpecsMenu,
                        onDismissRequest = { showSpecsMenu = false },
                        containerColor = ThreeDCapCutCardBg,
                        modifier = Modifier
                            .widthIn(min = 250.dp, max = 300.dp)
                            .testTag("threed_specs_dropdown_menu"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "3D Output Resolution",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ElectricCyan,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(
                                    ExportResolution.HD_720P to ("720p" to "720p"),
                                    ExportResolution.FHD_1080P to ("1080p" to "1080p"),
                                    ExportResolution.QHD_2K to ("1440p" to "1440p"),
                                    ExportResolution.UHD_4K to ("4K" to "4k"),
                                ).forEach { (res, pair) ->
                                    val (label, tagId) = pair
                                    val selected = exportConfig.resolution == res
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectResolution(res) },
                                        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                        colors = threeDCapCutChipColors(),
                                        border = threeDCapCutChipBorder(selected),
                                        modifier = Modifier.testTag("threed_spec_res_$tagId"),
                                    )
                                }
                            }

                            Text(
                                text = "Frame Rate",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ElectricCyan,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(30, 60).forEach { fps ->
                                    val selected = exportConfig.fps == fps
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectFps(fps) },
                                        label = { Text("$fps FPS", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                        colors = threeDCapCutChipColors(),
                                        border = threeDCapCutChipBorder(selected),
                                        modifier = Modifier.testTag("threed_spec_fps_$fps"),
                                    )
                                }
                            }

                            Text(
                                text = "Aspect Ratio",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ElectricCyan,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Cartoon3DExportConfig.supportedAspectRatios.forEach { ratio ->
                                    val selected = exportConfig.aspectRatio == ratio
                                    val ratioTag = ratio.id.replace(':', '_')
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectAspectRatio(ratio) },
                                        label = { Text(ratio.label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                        colors = threeDCapCutChipColors(),
                                        border = threeDCapCutChipBorder(selected),
                                        modifier = Modifier.testTag("threed_spec_ratio_$ratioTag"),
                                    )
                                }
                            }

                            HorizontalDivider(color = ThreeDCapCutBorder)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = ProGold,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "MP4 -> ${Cartoon3DExportConfig.STUDIO_3D_EXPORT_DISPLAY_PATH} · +3s Outro",
                                    fontSize = 9.5.sp,
                                    color = ProGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Bright CapCut Export Button
                Button(
                    onClick = onOpenExport,
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = Color(0xFF06101B),
                    ),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("threed_ws_export_btn"),
                ) {
                    Text(
                        text = "Export",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                }
            }
            HorizontalDivider(thickness = 0.8.dp, color = ThreeDCapCutSubtleBorder)
        }
    }
}

/**
 * Compact Dark CapCut-Style Playback / Undo / Redo / Timecode Bar placed directly under
 * the 3D viewport stage.
 */
@Composable
fun ThreeDCapCutPlaybackBar(
    playheadMs: Long,
    sceneDurationMs: Long,
    isPlaying: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onToggleFullscreen: () -> Unit,
    onTogglePlay: () -> Unit,
    onStepFrame: (Int) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onAddKeyframe: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ThreeDCapCutHeaderBg,
        modifier = modifier
            .fillMaxWidth()
            .testTag("threed_capcut_playback_row"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Left: Fullscreen + Timecode (00:00 / 00:08)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = onToggleFullscreen,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(ThreeDCapCutPillBg)
                            .testTag("threed_ws_fullscreen_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = "Fullscreen 3D preview",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ThreeDCapCutPillBg,
                        border = BorderStroke(0.8.dp, ThreeDCapCutBorder),
                    ) {
                        Text(
                            text = "${TimeFormatter.formatDuration(playheadMs)} / ${TimeFormatter.formatDuration(sceneDurationMs)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                .testTag("threed_capcut_timecode"),
                        )
                    }
                }

                // Center: Frame Step + Play/Pause
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = { onStepFrame(-1) },
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("threed_capcut_prev_frame_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous frame",
                            tint = ThreeDCapCutMutedText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Surface(
                        onClick = onTogglePlay,
                        shape = CircleShape,
                        color = if (isPlaying) ElectricCyan else Color.White,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("threed_capcut_play_pause_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause 3D preview" else "Play 3D preview",
                                tint = Color(0xFF090B11),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = { onStepFrame(1) },
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("threed_capcut_next_frame_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next frame",
                            tint = ThreeDCapCutMutedText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Right: Undo, Redo, +◆ Keyframe
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("threed_ws_undo_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Undo 3D action",
                            tint = if (canUndo) Color.White else Color(0xFF475068),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = canRedo,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("threed_ws_redo_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = "Redo 3D action",
                            tint = if (canRedo) Color.White else Color(0xFF475068),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Surface(
                        onClick = onAddKeyframe,
                        shape = RoundedCornerShape(8.dp),
                        color = ProGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("threed_capcut_quick_kf_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Diamond,
                                contentDescription = "Add 3D keyframe",
                                tint = ProGold,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "KF",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ProGold,
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 0.8.dp, color = ThreeDCapCutSubtleBorder)
        }
    }
}

/**
 * Dark CapCut-Style Pinned Bottom Tool Strip containing the exact 11 3D tools:
 * Character, Animation, Scene, Objects, Camera, Lighting, Materials, VFX, Keyframe, Audio, More.
 */
@Composable
fun ThreeDCapCutBottomToolStrip(
    activeTool: ThreeDCapCutTool,
    onSelectTool: (ThreeDCapCutTool) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ThreeDCapCutBarBg,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("threed_capcut_bottom_toolbar"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = ThreeDCapCutSubtleBorder)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .testTag("threed_capcut_bottom_toolbar_list"),
                contentPadding = PaddingValues(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(ThreeDCapCutTool.entries, key = { it.id }) { tool ->
                    val selected = tool == activeTool
                    val highlight = if (selected) tool.accent else Color(0xFFD5DDF0)
                    Surface(
                        onClick = { onSelectTool(tool) },
                        shape = RoundedCornerShape(11.dp),
                        color = if (selected) tool.accent.copy(alpha = 0.16f) else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, tool.accent.copy(alpha = 0.7f)) else null,
                        modifier = Modifier
                            .widthIn(min = 58.dp)
                            .height(52.dp)
                            .testTag("threed_capcut_tool_${tool.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = tool.label,
                                tint = highlight,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = tool.label,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) highlight else Color(0xFFB4BED4),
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

/**
 * Dark CapCut "More" Hub Sheet for 3D Animation Studio:
 * Quick access to Rigging, AI 3D Studio, Render & 10-Format Export, Pro Studio Tools,
 * Save Project, Project Specs, Import GLB/glTF, and 3D Studio Home Dashboard.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ThreeDCapCutMoreSheet(
    autosaveStatus: String,
    onDismiss: () -> Unit,
    onOpenRigging: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onOpenRenderExport: () -> Unit,
    onOpenProTools: () -> Unit,
    onSaveProject: () -> Unit,
    onOpenSettings: () -> Unit,
    onImportModel: () -> Unit,
    onOpenDashboard: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ThreeDCapCutCardBg,
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("threed_capcut_more_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "3D Studio Pro Tools",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text(
                        text = "NCC PRO · ARIF SKP · $autosaveStatus",
                        style = MaterialTheme.typography.labelSmall,
                        color = ProGold,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("threed_capcut_more_close"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close more tools", tint = ThreeDCapCutMutedText)
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 2,
            ) {
                MoreToolActionCard(
                    title = "Rigging & Bones",
                    subtitle = "Skeleton, IK/FK & Weights",
                    icon = Icons.Rounded.AccessibilityNew,
                    accent = ElectricCyan,
                    tag = "threed_more_rigging",
                    onClick = { onDismiss(); onOpenRigging() },
                    modifier = Modifier.weight(1f),
                )
                MoreToolActionCard(
                    title = "AI 3D Studio",
                    subtitle = "10 AI Generators & Voice",
                    icon = Icons.Rounded.AutoAwesome,
                    accent = ProGold,
                    tag = "threed_more_ai_studio",
                    onClick = { onDismiss(); onOpenAiStudio() },
                    modifier = Modifier.weight(1f),
                )
                MoreToolActionCard(
                    title = "Render & Export",
                    subtitle = "10 Formats & GPU/CPU",
                    icon = Icons.Rounded.Publish,
                    accent = ElectricBlue,
                    tag = "threed_more_render_export",
                    onClick = { onDismiss(); onOpenRenderExport() },
                    modifier = Modifier.weight(1f),
                )
                MoreToolActionCard(
                    title = "Pro Nodes & Sculpt",
                    subtitle = "Shader, Geo Nodes & UV",
                    icon = Icons.Rounded.Tune,
                    accent = Color(0xFFCE93D8),
                    tag = "threed_more_pro_tools",
                    onClick = { onDismiss(); onOpenProTools() },
                    modifier = Modifier.weight(1f),
                )
                MoreToolActionCard(
                    title = "Import 3D Model",
                    subtitle = "Load .GLB / .GLTF Mesh",
                    icon = Icons.Rounded.FileUpload,
                    accent = StatusEmerald,
                    tag = "threed_more_import_3d",
                    onClick = { onDismiss(); onImportModel() },
                    modifier = Modifier.weight(1f),
                )
                MoreToolActionCard(
                    title = "Save Project",
                    subtitle = "Sync to NCC PRO Library",
                    icon = Icons.Rounded.Save,
                    accent = ElectricCyan,
                    tag = "threed_more_save",
                    onClick = { onDismiss(); onSaveProject() },
                    modifier = Modifier.weight(1f),
                )
                MoreToolActionCard(
                    title = "Canvas & Settings",
                    subtitle = "Specs, Backup & Theme",
                    icon = Icons.Rounded.Settings,
                    accent = ThreeDCapCutMutedText,
                    tag = "threed_more_settings",
                    onClick = { onDismiss(); onOpenSettings() },
                    modifier = Modifier.weight(1f),
                )
                MoreToolActionCard(
                    title = "3D Home Dashboard",
                    subtitle = "Templates & Projects",
                    icon = Icons.Rounded.Home,
                    accent = ProGold,
                    tag = "threed_more_home",
                    onClick = { onDismiss(); onOpenDashboard() },
                    modifier = Modifier.weight(1f),
                )
            }

            // Mandatory 3s Outro + Folder Reminder Banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ThreeDCapCutPillBg,
                border = BorderStroke(1.dp, ProGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = ProGold,
                        modifier = Modifier.size(16.dp),
                    )
                    Column {
                        Text(
                            text = "Mandatory ${OutroConfig.MANDATORY_DURATION_SECONDS}s Branded Outro (${OutroConfig.DEFAULT_PRIMARY_TEXT} · ${OutroConfig.DEFAULT_SUBTITLE_TEXT})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ProGold,
                        )
                        Text(
                            text = "MP4 exports save to ${Cartoon3DExportConfig.STUDIO_3D_EXPORT_DISPLAY_PATH}",
                            fontSize = 10.sp,
                            color = ThreeDCapCutMutedText,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun MoreToolActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = ThreeDCapCutPillBg,
        border = BorderStroke(1.dp, ThreeDCapCutBorder),
        modifier = modifier
            .height(68.dp)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = ThreeDCapCutMutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun threeDCapCutChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = ThreeDCapCutPillBg,
    labelColor = Color(0xFFD5DDF0),
    selectedContainerColor = ElectricCyan.copy(alpha = 0.18f),
    selectedLabelColor = ElectricCyan,
)

@Composable
private fun threeDCapCutChipBorder(selected: Boolean): BorderStroke = BorderStroke(
    width = 1.dp,
    color = if (selected) ElectricCyan else ThreeDCapCutBorder,
)
