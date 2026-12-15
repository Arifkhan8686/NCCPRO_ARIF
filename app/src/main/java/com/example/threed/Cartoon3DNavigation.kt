package com.example.threed

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.core.ExportResolution
import com.example.core.TimeFormatter
import com.example.data.model.AspectRatioPreset
import com.example.data.repository.ProjectRepository
import com.example.media.export.ExportMediaStoreHelper
import com.example.media.export.OutroConfig
import com.example.ui.navigation.NavRoutes
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * PHASE 15: Modular Navigation destination registration for 3D Cartoon Animation Studio
 * inside NCC PRO's primary NavGraph.
 */
fun NavGraphBuilder.threeDStudioHubDestination(
    navController: NavController,
    projectRepository: ProjectRepository,
) {
    composable(route = NavRoutes.THREED_STUDIO_HUB) {
        ThreeDStudioHubScreen(
            projectRepository = projectRepository,
            initialProjectId = null,
            startOnDashboard = true,
            onExitStudio = { navController.popBackStack() },
            onOpenFullExport = { exportProjectId ->
                navController.navigate(NavRoutes.exportRoute(exportProjectId))
            },
            onOpenAiStudio = {
                navController.navigate(NavRoutes.aiStudioRoute("hub"))
            },
        )
    }
}

fun NavGraphBuilder.cartoon3DStudioDestination(
    navController: NavController,
    projectRepository: ProjectRepository,
) {
    composable(
        route = NavRoutes.THREED_STUDIO,
        arguments = listOf(navArgument("projectId") { type = NavType.LongType }),
    ) { entry ->
        val projectId = entry.arguments?.getLong("projectId") ?: return@composable
        ThreeDStudioHubScreen(
            projectRepository = projectRepository,
            initialProjectId = projectId,
            startOnDashboard = false,
            onExitStudio = { navController.popBackStack() },
            onOpenFullExport = { exportProjectId ->
                navController.navigate(NavRoutes.exportRoute(exportProjectId))
            },
            onOpenAiStudio = {
                navController.navigate(NavRoutes.aiStudioRoute("hub"))
            },
        )
    }
}

/**
 * PHASE 14 & 15: 3D Cartoon Studio MP4 Export Bottom Sheet.
 *
 * - Supports 9:16, 16:9, 1:1 aspect ratios; 720p, 1080p, 1440p resolutions; 30 & 60 FPS.
 * - Permanently locks the mandatory 3-second (3000 ms) branded outro ("NCC PRO · ARIF SKP")
 *   at the end of every exported MP4 (no outro edit/disable controls exposed).
 * - Saves exported MP4s to `Movies/NCCPRO/3DStudio/` with real progress, success, error & share actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Cartoon3DExportSheet(
    sceneLabel: String,
    visibleObjectCount: Int,
    sceneDurationMs: Long,
    shaderSummary: String,
    exportConfig: Cartoon3DExportConfig,
    exportState: Cartoon3DExportUiState,
    onSelectAspectRatio: (AspectRatioPreset) -> Unit,
    onSelectResolution: (ExportResolution) -> Unit,
    onSelectFps: (Int) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onOpenFullExportStudio: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ThreeDCapCutCardBg,
        contentColor = TextPrimary,
    ) {
        Cartoon3DExportSheetContent(
            sceneLabel = sceneLabel,
            visibleObjectCount = visibleObjectCount,
            sceneDurationMs = sceneDurationMs,
            shaderSummary = shaderSummary,
            exportConfig = exportConfig,
            exportState = exportState,
            onSelectAspectRatio = onSelectAspectRatio,
            onSelectResolution = onSelectResolution,
            onSelectFps = onSelectFps,
            onStartExport = onStartExport,
            onCancelExport = onCancelExport,
            onOpenFullExportStudio = onOpenFullExportStudio,
            onDismiss = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Cartoon3DExportSheetContent(
    sceneLabel: String,
    visibleObjectCount: Int,
    sceneDurationMs: Long,
    shaderSummary: String,
    exportConfig: Cartoon3DExportConfig,
    exportState: Cartoon3DExportUiState,
    onSelectAspectRatio: (AspectRatioPreset) -> Unit,
    onSelectResolution: (ExportResolution) -> Unit,
    onSelectFps: (Int) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onOpenFullExportStudio: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dims = exportConfig.resolveDimensions()
    val totalDurationMs = exportConfig.totalOutputDurationMs(sceneDurationMs)
    val isBusy = exportState is Cartoon3DExportUiState.Preparing || exportState is Cartoon3DExportUiState.Exporting

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .testTag("threed_export_sheet"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Export 3D Cartoon MP4",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
                Text(
                    text = "$sceneLabel · $visibleObjectCount 3D objects · ${dims.label} · ${exportConfig.fps} FPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                Text(
                    text = "Pipeline: $shaderSummary",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                )
            }
            if (!isBusy) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("threed_export_close_button"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close 3D export sheet", tint = TextSecondary)
                }
            }
        }

        // Aspect Ratio Selector: 9:16, 16:9, 1:1
        Text("Aspect Ratio", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Cartoon3DExportConfig.supportedAspectRatios.forEach { ratio ->
                val selected = exportConfig.aspectRatio == ratio
                val ratioTag = ratio.id.replace(':', '_')
                FilterChip(
                    selected = selected,
                    enabled = !isBusy,
                    onClick = { onSelectAspectRatio(ratio) },
                    label = { Text(ratio.label, fontWeight = FontWeight.SemiBold) },
                    colors = threeDExportChipColors(),
                    border = threeDExportChipBorder(selected),
                    modifier = Modifier.testTag("threed_export_ratio_$ratioTag"),
                )
            }
        }

        // Resolution Selector: 720p, 1080p, 1440p, 2160p (4K)
        Text("Resolution", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Cartoon3DExportConfig.supportedResolutions.forEach { res ->
                val selected = exportConfig.resolution == res
                val (label, resTag) = when (res) {
                    ExportResolution.HD_720P -> "720p HD" to "720p"
                    ExportResolution.FHD_1080P -> "1080p Full HD" to "1080p"
                    ExportResolution.QHD_2K -> "1440p QHD" to "1440p"
                    ExportResolution.UHD_4K -> "2160p 4K" to "2160p"
                    else -> res.shortLabel to res.id
                }
                FilterChip(
                    selected = selected,
                    enabled = !isBusy,
                    onClick = { onSelectResolution(res) },
                    label = { Text(label, fontWeight = FontWeight.SemiBold) },
                    colors = threeDExportChipColors(),
                    border = threeDExportChipBorder(selected),
                    modifier = Modifier.testTag("threed_export_res_$resTag"),
                )
            }
        }

        // Frame Rate Selector: 24 FPS / 30 FPS / 60 FPS
        Text("Frame Rate", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Cartoon3DExportConfig.supportedFrameRates.forEach { fps ->
                val selected = exportConfig.fps == fps
                FilterChip(
                    selected = selected,
                    enabled = !isBusy,
                    onClick = { onSelectFps(fps) },
                    label = { Text("$fps FPS", fontWeight = FontWeight.SemiBold) },
                    colors = threeDExportChipColors(),
                    border = threeDExportChipBorder(selected),
                    modifier = Modifier.testTag("threed_export_fps_$fps"),
                )
            }
        }

        // Locked Mandatory 3s Outro + Destination Folder Summary (no outro edit/disable controls exposed)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavyCard,
            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("threed_export_outro_badge"),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = ProGold, modifier = Modifier.size(15.dp))
                    Text(
                        text = "Mandatory ${OutroConfig.MANDATORY_DURATION_SECONDS}s Branded Outro (${OutroConfig.DEFAULT_PRIMARY_TEXT} · ${OutroConfig.DEFAULT_SUBTITLE_TEXT})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ProGold,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                    Text(
                        text = "Saves to ${exportConfig.targetDisplayPath}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.testTag("threed_export_folder_path"),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Movie, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(15.dp))
                    Text(
                        text = "Total MP4 Length: ${TimeFormatter.formatDuration(totalDurationMs)} (${TimeFormatter.formatDuration(sceneDurationMs)} scene + 00:03 outro)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
            }
        }

        // Export Progress / Completion / Error Status Card
        when (exportState) {
            is Cartoon3DExportUiState.Idle -> Unit
            is Cartoon3DExportUiState.Preparing -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.dp, ElectricBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("threed_export_progress_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(exportState.stageLabel, style = MaterialTheme.typography.labelMedium, color = ElectricBlueBright)
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = ProGold,
                            trackColor = NavyBorder,
                        )
                    }
                }
            }
            is Cartoon3DExportUiState.Exporting -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.dp, ElectricBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("threed_export_progress_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(exportState.stageLabel, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Text(
                                text = "${exportState.percent}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ProGold,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (exportState.percent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = ProGold,
                            trackColor = NavyBorder,
                        )
                    }
                }
            }
            is Cartoon3DExportUiState.Completed -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("threed_export_completed_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(18.dp))
                            Text(
                                text = "3D MP4 Saved to ${exportState.savedFolderPath}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = StatusEmerald,
                            )
                        }
                        Text(
                            text = "${exportState.fileName} · ${exportState.width}×${exportState.height} · ${TimeFormatter.formatDuration(exportState.durationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                        )
                        OutlinedButton(
                            onClick = {
                                val shareUri = ExportMediaStoreHelper.resolveShareableUri(
                                    context = context,
                                    outputUriString = exportState.outputUri,
                                    galleryUriString = exportState.galleryUri,
                                )
                                if (shareUri != null) {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "video/mp4"
                                        putExtra(Intent.EXTRA_STREAM, shareUri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share 3D Cartoon MP4"))
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, StatusEmerald),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share MP4", color = StatusEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            is Cartoon3DExportUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusCrimson.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusCrimson),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("threed_export_error_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StatusCrimson, modifier = Modifier.size(18.dp))
                        Text(
                            text = exportState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                        )
                    }
                }
            }
        }

        // Primary Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isBusy) {
                OutlinedButton(
                    onClick = onCancelExport,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StatusCrimson),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("threed_export_cancel_button"),
                ) {
                    Text("Cancel Export", color = StatusCrimson, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onStartExport,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("threed_export_start_button"),
                ) {
                    Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export 3D MP4", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenFullExportStudio,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("threed_open_export_studio_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export Studio", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun threeDExportChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = NavyCard,
    labelColor = TextSecondary,
    selectedContainerColor = ElectricBlueContainer,
    selectedLabelColor = ProGold,
)

@Composable
private fun threeDExportChipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = NavyBorder,
    selectedBorderColor = ProGold,
)
