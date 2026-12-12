package com.example.ui.exports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.DeviceCapabilities
import com.example.core.DeviceExportCapabilities
import com.example.core.TimeFormatter
import com.example.data.local.ExportRecordEntity
import com.example.data.repository.ProjectRepository
import com.example.media.export.ExportJobState
import com.example.media.export.ExportManager
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExportHistoryUiState(
    val records: List<ExportRecordEntity> = emptyList(),
    val capabilities: DeviceExportCapabilities = DeviceCapabilities.queryExportCapabilities(),
    val activeJobState: ExportJobState = ExportJobState.Idle,
)

class ExportHistoryViewModel(
    private val projectRepository: ProjectRepository,
    val exportManager: ExportManager? = null,
) : ViewModel() {

    private val capabilities = DeviceCapabilities.queryExportCapabilities()

    val uiState: StateFlow<ExportHistoryUiState> = if (exportManager != null) {
        combine(
            projectRepository.exportHistory,
            exportManager.jobState,
        ) { list, job ->
            ExportHistoryUiState(records = list, capabilities = capabilities, activeJobState = job)
        }
    } else {
        projectRepository.exportHistory.combine(kotlinx.coroutines.flow.flowOf(ExportJobState.Idle)) { list, job ->
            ExportHistoryUiState(records = list, capabilities = capabilities, activeJobState = job)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ExportHistoryUiState(capabilities = capabilities),
    )

    fun deleteRecord(exportId: Long) {
        viewModelScope.launch {
            projectRepository.deleteExportRecord(exportId)
        }
    }

    fun saveToGallery(record: ExportRecordEntity, onFeedback: (String) -> Unit) {
        val manager = exportManager ?: return
        manager.saveCompletedToGallery(record) { result ->
            result.onSuccess {
                onFeedback("Saved \"${record.projectTitle}\" to Gallery (Movies/NCC Pro)")
            }.onFailure { err ->
                onFeedback("Gallery save failed: ${err.message ?: "File unavailable"}")
            }
        }
    }

    fun retryFailedExport(record: ExportRecordEntity) {
        exportManager?.retryFailedRecord(record)
    }

    class Factory(
        private val projectRepository: ProjectRepository,
        private val exportManager: ExportManager? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExportHistoryViewModel(projectRepository, exportManager) as T
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportHistoryScreen(
    viewModel: ExportHistoryViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NavyVoid),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "exports_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(id = R.string.exports_screen_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = stringResource(id = R.string.exports_screen_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }

            // Live Background Export Progress Banner (if running in background)
            val activeJob = state.activeJobState
            if (activeJob is ExportJobState.Running) {
                item(key = "active_background_export") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Exporting ${activeJob.projectTitle}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${activeJob.progressPercent}%",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ProGold,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (activeJob.progressPercent / 100f).coerceIn(0f, 1f) },
                                color = ElectricBlueBright,
                                trackColor = NavySurface,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = activeJob.stageLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedButton(
                                    onClick = { viewModel.exportManager?.cancelExport() },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.6f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    Text("Cancel", color = StatusCrimson, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // Real Device MediaCodec Capability Summary Card (H.264 + HEVC + AAC + Resolutions + FPS)
            item(key = "device_capabilities") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(StatusEmeraldContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HighQuality,
                                    contentDescription = null,
                                    tint = StatusEmerald,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(id = R.string.device_export_capability_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = state.capabilities.primaryEncoderName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (state.capabilities.supportsH264) {
                                CapabilityTag("H.264 AVC", StatusEmerald, StatusEmeraldContainer)
                            }
                            if (state.capabilities.supportsHevc) {
                                CapabilityTag("H.265 HEVC", StatusEmerald, StatusEmeraldContainer)
                            }
                            if (state.capabilities.supportsAacAudio) {
                                CapabilityTag("AAC Audio", ElectricBlueBright, ElectricBlueContainer)
                            }
                            state.capabilities.supportedResolutions.forEach { res ->
                                CapabilityTag(res.shortLabel, ElectricBlueBright, ElectricBlueContainer)
                            }
                            state.capabilities.supportedFrameRates.forEach { fps ->
                                CapabilityTag("$fps FPS", ProGold, ProGoldContainer)
                            }
                        }
                    }
                }
            }

            if (state.records.isEmpty()) {
                item(key = "empty_exports") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, NavyBorderSubtle),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(NavySurface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VideoFile,
                                    contentDescription = null,
                                    tint = ProGold,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Text(
                                text = stringResource(id = R.string.empty_exports_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = stringResource(id = R.string.empty_exports_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                items(state.records, key = { it.id }) { record ->
                    ExportRecordCard(
                        record = record,
                        onOpen = {
                            val intent = viewModel.exportManager?.buildOpenIntent(record)
                            if (intent != null) {
                                runCatching { context.startActivity(intent) }.onFailure {
                                    scope.launch { snackbarHostState.showSnackbar("No video player available.") }
                                }
                            } else {
                                scope.launch { snackbarHostState.showSnackbar("Exported MP4 file not found on disk.") }
                            }
                        },
                        onShare = {
                            val intent = viewModel.exportManager?.buildShareIntent(record)
                            if (intent != null) {
                                runCatching { context.startActivity(intent) }.onFailure {
                                    scope.launch { snackbarHostState.showSnackbar("Unable to open share chooser.") }
                                }
                            } else {
                                scope.launch { snackbarHostState.showSnackbar("Exported MP4 file not found on disk.") }
                            }
                        },
                        onSaveToGallery = {
                            viewModel.saveToGallery(record) { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        },
                        onRetryFailed = {
                            viewModel.retryFailedExport(record)
                            scope.launch { snackbarHostState.showSnackbar("Retrying export for \"${record.projectTitle}\"…") }
                        },
                        onDelete = { viewModel.deleteRecord(record.id) },
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }
}

@Composable
private fun CapabilityTag(text: String, tint: Color, bg: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.42f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun ExportRecordCard(
    record: ExportRecordEntity,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onSaveToGallery: () -> Unit,
    onRetryFailed: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NavyCard,
        border = BorderStroke(
            1.dp,
            if (record.isFailed) StatusCrimson.copy(alpha = 0.55f) else NavyBorderSubtle,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("export_record_${record.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (record.isFailed) StatusCrimson.copy(alpha = 0.16f) else ElectricBlueContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (record.isFailed) Icons.Rounded.ErrorOutline else Icons.Rounded.VideoFile,
                        contentDescription = null,
                        tint = if (record.isFailed) StatusCrimson else ElectricBlueBright,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = record.projectTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (record.isSavedToGallery && !record.isFailed) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = StatusEmeraldContainer,
                            ) {
                                Text(
                                    text = "Gallery",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusEmerald,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = if (record.isFailed) {
                            "${record.resolution} · ${record.fps} FPS · ${record.codecLabel} · FAILED"
                        } else {
                            "${record.resolution} · ${record.fps} FPS · ${record.codecLabel} · ${TimeFormatter.formatFileSize(record.fileSizeBytes)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (record.isFailed) StatusCrimson else ProGold,
                    )
                    Text(
                        text = "${record.outputFileName} · ${TimeFormatter.formatRelativeTime(record.exportedAtMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("export_delete_${record.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(id = R.string.project_action_delete),
                        tint = StatusCrimson,
                    )
                }
            }

            if (record.isFailed && record.errorMessage.isNotBlank()) {
                Text(
                    text = record.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusCrimson,
                )
            }

            // Action bar
            if (record.isFailed) {
                Button(
                    onClick = onRetryFailed,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("export_retry_history_${record.id}"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Retry Failed Export")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpen,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("export_open_${record.id}"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = ElectricBlueBright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Open", color = ElectricBlueBright, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onSaveToGallery,
                        enabled = !record.isSavedToGallery,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (record.isSavedToGallery) StatusEmerald else NavyBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("export_gallery_${record.id}"),
                    ) {
                        Icon(
                            imageVector = if (record.isSavedToGallery) Icons.Rounded.DownloadDone else Icons.Rounded.SaveAlt,
                            contentDescription = null,
                            tint = if (record.isSavedToGallery) StatusEmerald else TextPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (record.isSavedToGallery) "Saved" else "Gallery",
                            color = if (record.isSavedToGallery) StatusEmerald else TextPrimary,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    OutlinedButton(
                        onClick = onShare,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("export_share_${record.id}"),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share", color = ProGold, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
