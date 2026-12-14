package com.example.threed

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ExportResolution
import com.example.data.local.ProjectEntity
import com.example.data.model.AspectRatioPreset
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * PART 1 · SECTION 2: New Project & Scene Setup Tools Panel.
 *
 * Implements all 10 required tools:
 * 1. New 3D Project      6. Project Templates
 * 2. Open Project        7. 3D Scene Setup
 * 3. Save Project        8. Canvas Settings
 * 4. Import Project      9. Resolution Settings (720p/1080p/1440p/4K)
 * 5. Export Project     10. FPS Settings (24/30/60 FPS)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDStudioProjectSetupPanel(
    projectTitle: String,
    autosaveStatus: String,
    sceneConfig: ThreeDSceneConfig,
    sceneDurationMs: Long,
    exportConfig: Cartoon3DExportConfig,
    allProjects: List<ProjectEntity>,
    onNewProject: () -> Unit,
    onOpenExistingProject: (Long) -> Unit,
    onSaveProject: () -> Unit,
    onImportProjectJson: () -> Unit,
    onExportProjectJson: () -> Unit,
    onApplyTemplate: (ThreeDProjectTemplate) -> Unit,
    onUpdateSceneConfig: ((ThreeDSceneConfig) -> ThreeDSceneConfig) -> Unit,
    onSelectDurationMs: (Long) -> Unit,
    onUpdateProjectSpecs: (AspectRatioPreset?, ExportResolution?, Int?) -> Unit,
    onImportBackgroundImage: () -> Unit,
    onImportGltfModel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showOpenProjectDialog by remember { mutableStateOf(false) }

    if (showOpenProjectDialog) {
        AlertDialog(
            onDismissRequest = { showOpenProjectDialog = false },
            containerColor = NavySurface,
            title = { Text("Open 3D Project", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                if (allProjects.isEmpty()) {
                    Text("No saved projects yet.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(allProjects, key = { it.id }) { proj ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = NavyCard,
                                border = BorderStroke(1.dp, NavyBorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showOpenProjectDialog = false
                                        onOpenExistingProject(proj.id)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            proj.title.ifBlank { "Untitled 3D Scene" },
                                            color = TextPrimary,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            "${proj.aspectRatio} · ${proj.targetResolution} · ${proj.targetFps} FPS",
                                            color = TextSecondary,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOpenProjectDialog = false }) {
                    Text("Close", color = ElectricBlueBright)
                }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("threed_project_setup_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Project & 3D Scene Setup", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(
                    "$projectTitle · $autosaveStatus",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = StatusEmerald.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(12.dp))
                    Text(autosaveStatus, fontSize = 10.sp, color = StatusEmerald, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Tools 1–5: Project File Lifecycle (New, Open, Save, Import, Export)
        Text("Project Actions", style = MaterialTheme.typography.labelMedium, color = ProGold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onNewProject,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                modifier = Modifier.testTag("threed_proj_new_btn"),
            ) {
                Icon(Icons.Rounded.AddBox, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("New 3D Project", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { showOpenProjectDialog = true },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.testTag("threed_proj_open_btn"),
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open Project", fontSize = 12.sp, color = TextPrimary)
            }
            OutlinedButton(
                onClick = onSaveProject,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.7f)),
                modifier = Modifier.testTag("threed_proj_save_btn"),
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Project", fontSize = 12.sp, color = StatusEmerald, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onImportProjectJson,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.testTag("threed_proj_import_btn"),
            ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = ElectricBlueBright, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Import Project", fontSize = 12.sp, color = TextPrimary)
            }
            OutlinedButton(
                onClick = onExportProjectJson,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ProGold.copy(alpha = 0.65f)),
                modifier = Modifier.testTag("threed_proj_export_btn"),
            ) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export Project", fontSize = 12.sp, color = ProGold, fontWeight = FontWeight.SemiBold)
            }
        }

        // Tool 6: Project Templates
        Text("Project Templates", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ThreeDProjectTemplate.entries.forEach { tpl ->
                Surface(
                    onClick = { onApplyTemplate(tpl) },
                    shape = RoundedCornerShape(10.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier.testTag("threed_setup_template_${tpl.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, tint = ProGold, modifier = Modifier.size(15.dp))
                        Column {
                            Text(tpl.title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text("${tpl.aspectRatio.label} · ${tpl.defaultResolution.shortLabel} · ${tpl.defaultFps}fps", fontSize = 9.sp, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Tool 8: Canvas Settings (Aspect Ratio)
        Text("Canvas Settings (Aspect Ratio)", style = MaterialTheme.typography.labelMedium, color = ProGold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                AspectRatioPreset.RATIO_9_16,
                AspectRatioPreset.RATIO_16_9,
                AspectRatioPreset.RATIO_1_1,
                AspectRatioPreset.RATIO_4_5,
            ).forEach { ratio ->
                StudioFilterChip(
                    label = ratio.label,
                    selected = exportConfig.aspectRatio == ratio,
                    testTag = "threed_canvas_ratio_${ratio.id.replace(':', '_')}",
                    onClick = { onUpdateProjectSpecs(ratio, null, null) },
                )
            }
        }

        // Tool 9: Resolution Settings (720p / 1080p / 1440p / 4K)
        Text("Resolution Settings", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                ExportResolution.HD_720P to "720p HD",
                ExportResolution.FHD_1080P to "1080p Full HD",
                ExportResolution.QHD_2K to "1440p QHD",
                ExportResolution.UHD_4K to "4K UHD",
            ).forEach { (res, label) ->
                StudioFilterChip(
                    label = label,
                    selected = exportConfig.resolution == res,
                    testTag = "threed_setup_res_${res.id}",
                    onClick = { onUpdateProjectSpecs(null, res, null) },
                )
            }
        }

        // Tool 10: FPS Settings (24 / 30 / 60 FPS)
        Text("FPS Settings", style = MaterialTheme.typography.labelMedium, color = ProGold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(24, 30, 60).forEach { fps ->
                StudioFilterChip(
                    label = "$fps FPS",
                    selected = exportConfig.fps == fps,
                    testTag = "threed_setup_fps_$fps",
                    onClick = { onUpdateProjectSpecs(null, null, fps) },
                )
            }
        }

        // Tool 7: 3D Scene Setup (Environment, Duration, Grid, Backdrop, Asset Imports)
        Text("3D Scene Setup", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ThreeDEnvironmentPreset.entries.forEach { env ->
                StudioFilterChip(
                    label = env.label,
                    selected = sceneConfig.environmentPreset == env,
                    testTag = "threed_setup_env_${env.id}",
                    onClick = { onUpdateSceneConfig { it.copy(environmentPreset = env) } },
                )
            }
        }

        Text("Scene Duration", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(5_000L to "5s", 8_000L to "8s", 12_000L to "12s", 20_000L to "20s", 30_000L to "30s").forEach { (dur, label) ->
                StudioFilterChip(
                    label = label,
                    selected = sceneDurationMs == dur,
                    testTag = "threed_setup_dur_$label",
                    onClick = { onSelectDurationMs(dur) },
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavyCard,
            border = BorderStroke(1.dp, NavyBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                        Text("3D Floor Grid & Axis Guides", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                    Switch(
                        checked = sceneConfig.showStageGrid,
                        onCheckedChange = { enabled -> onUpdateSceneConfig { it.copy(showStageGrid = enabled) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = ProGold, checkedTrackColor = ElectricBlueContainer),
                        modifier = Modifier.testTag("threed_setup_grid_switch"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Opaque 3D Sky Backdrop", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    Switch(
                        checked = sceneConfig.showBackdrop,
                        onCheckedChange = { enabled -> onUpdateSceneConfig { it.copy(showBackdrop = enabled) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = ProGold, checkedTrackColor = ElectricBlueContainer),
                        modifier = Modifier.testTag("threed_setup_backdrop_switch"),
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onImportBackgroundImage,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier
                    .weight(1f)
                    .testTag("threed_setup_import_bg"),
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Custom Backdrop", fontSize = 11.sp, color = TextPrimary)
            }
            OutlinedButton(
                onClick = onImportGltfModel,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ElectricBlue),
                modifier = Modifier
                    .weight(1f)
                    .testTag("threed_setup_import_glb"),
            ) {
                Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Import GLB/GLTF", fontSize = 11.sp, color = ProGold)
            }
        }

        Text(
            text = "NCC PRO · ARIF SKP · Non-destructive 3D project architecture",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
        )
    }
}
