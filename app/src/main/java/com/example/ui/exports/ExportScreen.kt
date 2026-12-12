package com.example.ui.exports

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.example.core.DeviceCapabilities
import com.example.core.DeviceExportCapabilities
import com.example.core.ExportResolution
import com.example.core.TimeFormatter
import com.example.data.local.MediaClipEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.AspectRatioPreset
import com.example.data.model.TrackType
import com.example.data.repository.ProjectRepository
import com.example.media.export.ExportFormat
import com.example.media.export.ExportJobState
import com.example.media.export.ExportManager
import com.example.media.export.ExportQualityPreset
import com.example.media.export.ExportSettings
import com.example.media.export.OutroAnimationStyle
import com.example.media.export.OutroBackgroundStyle
import com.example.media.export.OutroConfig
import com.example.media.export.StoragePreflightResult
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

data class ExportScreenUiState(
    val project: ProjectEntity? = null,
    val clips: List<MediaClipEntity> = emptyList(),
    val trackItems: List<TimelineTrackItemEntity> = emptyList(),
    val capabilities: DeviceExportCapabilities = DeviceCapabilities.queryExportCapabilities(),
    val settings: ExportSettings = ExportSettings(),
    val preflight: StoragePreflightResult? = null,
    val jobState: ExportJobState = ExportJobState.Idle,
) {
    val totalDurationMs: Long
        get() = maxOf(clips.sumOf { it.durationMs.coerceAtLeast(300L) }, project?.durationMs ?: 0L)

    val totalExportDurationMs: Long
        get() = settings.totalExportDurationMs(totalDurationMs)

    val estimatedSizeBytes: Long
        get() = settings.estimateFileSizeBytes(totalDurationMs)

    val supportedFormats: List<ExportFormat>
        get() = buildList {
            if (capabilities.supportsH264 || !capabilities.supportsHevc) add(ExportFormat.MP4_H264_AAC)
            if (capabilities.supportsHevc) add(ExportFormat.MP4_HEVC_AAC)
        }

    val supportedResolutionsForFormat: List<ExportResolution>
        get() = capabilities.supportedResolutionsFor(settings.format.videoMimeType)

    val supportedFpsForSelection: List<Int>
        get() = capabilities.supportedFrameRatesFor(settings.format.videoMimeType, settings.resolution)

    val audioTrackCount: Int
        get() = trackItems.count { it.trackType == TrackType.AUDIO.id && !it.isMuted }

    val textTrackCount: Int
        get() = trackItems.count { it.trackType == TrackType.TEXT.id }

    val stickerTrackCount: Int
        get() = trackItems.count { it.trackType == TrackType.STICKER.id }

    val overlayTrackCount: Int
        get() = trackItems.count { it.trackType == TrackType.OVERLAY.id }
}

class ExportViewModel(
    private val appContext: Context,
    private val projectId: Long,
    private val projectRepository: ProjectRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
    val exportManager: ExportManager,
) : ViewModel() {

    private val capabilities = DeviceCapabilities.queryExportCapabilities()
    private val _settings = MutableStateFlow(ExportSettings().clampToDeviceCapabilities(capabilities))
    private val _deviceResources = MutableStateFlow(Triple(Long.MAX_VALUE, 512L * 1024L * 1024L, false))

    init {
        viewModelScope.launch {
            val resources = withContext(Dispatchers.IO) {
                ExportSettings.probeDeviceResources(appContext)
            }
            _deviceResources.value = resources
        }
        viewModelScope.launch {
            val prefs = preferencesDataStore.preferencesFlow.first()
            val project = projectRepository.getProjectSnapshot(projectId)
            val aspectRatio = AspectRatioPreset.fromId(project?.aspectRatio ?: prefs.defaultAspectRatio.id)
            val prefRes = ExportResolution.fromId(project?.targetResolution ?: prefs.defaultResolution.id)
            val prefFps = project?.targetFps ?: prefs.defaultFps
            val initial = ExportSettings.createDefault(
                aspectRatio = aspectRatio,
                preferredResolution = prefRes,
                preferredFps = prefFps,
                hardwareEnabled = prefs.hardwareAccelerationEnabled,
                capabilities = capabilities,
                outroConfig = prefs.outroConfig,
            )
            _settings.value = initial
        }
    }

    private val projectStreams = combine(
        projectRepository.observeProject(projectId),
        projectRepository.observeClips(projectId),
        projectRepository.observeTrackItems(projectId),
    ) { project, clips, tracks ->
        Triple(project, clips, tracks)
    }

    val uiState: StateFlow<ExportScreenUiState> = combine(
        projectStreams,
        _settings,
        _deviceResources,
        exportManager.jobState,
    ) { (project, clips, tracks), settings, resources, jobState ->
        val duration = maxOf(clips.sumOf { it.durationMs.coerceAtLeast(300L) }, project?.durationMs ?: 0L)
        val estimated = settings.estimateFileSizeBytes(duration)
        val preflight = ExportSettings.evaluatePreflight(
            availableStorageBytes = resources.first,
            availableMemoryBytes = resources.second,
            isLowMemory = resources.third,
            estimatedOutputBytes = estimated,
        )
        ExportScreenUiState(
            project = project,
            clips = clips,
            trackItems = tracks,
            capabilities = capabilities,
            settings = settings,
            preflight = preflight,
            jobState = jobState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ExportScreenUiState(
            capabilities = capabilities,
            settings = _settings.value,
            jobState = exportManager.jobState.value,
        ),
    )

    fun selectResolution(resolution: ExportResolution) {
        updateSettings { current ->
            val clamped = current.copy(resolution = resolution).clampToDeviceCapabilities(capabilities)
            val nextBitrate = if (clamped.qualityPreset == ExportQualityPreset.CUSTOM) {
                clamped.videoBitrateMbps.coerceIn(clamped.resolution.minBitrateMbps, clamped.resolution.maxBitrateMbps)
            } else {
                ExportSettings.recommendedVideoBitrateMbps(
                    resolution = clamped.resolution,
                    fps = clamped.fps,
                    quality = clamped.qualityPreset,
                    format = clamped.format,
                )
            }
            clamped.copy(videoBitrateMbps = nextBitrate)
        }
    }

    fun selectFps(fps: Int) {
        updateSettings { current ->
            val clamped = current.copy(fps = fps).clampToDeviceCapabilities(capabilities)
            val nextBitrate = if (clamped.qualityPreset == ExportQualityPreset.CUSTOM) {
                clamped.videoBitrateMbps
            } else {
                ExportSettings.recommendedVideoBitrateMbps(
                    resolution = clamped.resolution,
                    fps = clamped.fps,
                    quality = clamped.qualityPreset,
                    format = clamped.format,
                )
            }
            clamped.copy(videoBitrateMbps = nextBitrate)
        }
    }

    fun selectFormat(format: ExportFormat) {
        updateSettings { current ->
            val clamped = current.copy(format = format).clampToDeviceCapabilities(capabilities)
            val nextBitrate = if (clamped.qualityPreset == ExportQualityPreset.CUSTOM) {
                clamped.videoBitrateMbps
            } else {
                ExportSettings.recommendedVideoBitrateMbps(
                    resolution = clamped.resolution,
                    fps = clamped.fps,
                    quality = clamped.qualityPreset,
                    format = clamped.format,
                )
            }
            clamped.copy(videoBitrateMbps = nextBitrate)
        }
    }

    fun selectQualityPreset(preset: ExportQualityPreset) {
        updateSettings { current ->
            if (preset == ExportQualityPreset.CUSTOM) {
                current.copy(qualityPreset = preset)
            } else {
                current.copy(
                    qualityPreset = preset,
                    videoBitrateMbps = ExportSettings.recommendedVideoBitrateMbps(
                        resolution = current.resolution,
                        fps = current.fps,
                        quality = preset,
                        format = current.format,
                    ),
                    audioBitrateKbps = preset.defaultAudioKbps,
                )
            }
        }
    }

    fun setVideoBitrateMbps(mbps: Float) {
        val rounded = (mbps * 2f).roundToInt() / 2f
        updateSettings { current ->
            current.copy(
                videoBitrateMbps = rounded.coerceIn(current.resolution.minBitrateMbps, current.resolution.maxBitrateMbps),
                qualityPreset = ExportQualityPreset.CUSTOM,
            )
        }
    }

    fun setAudioBitrateKbps(kbps: Int) {
        updateSettings { current ->
            current.copy(audioBitrateKbps = kbps.coerceIn(96, 320))
        }
    }

    fun setHardwareEncoding(enabled: Boolean) {
        updateSettings { current ->
            current.copy(useHardwareEncoder = enabled && capabilities.hardwareAccelerationAvailable)
        }
    }

    fun setAutoSaveToGallery(enabled: Boolean) {
        updateSettings { current -> current.copy(autoSaveToGallery = enabled) }
    }

    fun setOutroEnabled(enabled: Boolean) {
        updateOutro { it.copy(enabled = enabled) }
    }

    fun setOutroDurationSeconds(seconds: Int) {
        val safe = if (seconds in OutroConfig.ALLOWED_DURATIONS_SECONDS) seconds else OutroConfig.DEFAULT_DURATION_SECONDS
        updateOutro { it.copy(durationSeconds = safe) }
    }

    fun setOutroBackgroundStyle(style: OutroBackgroundStyle) {
        updateOutro { it.copy(backgroundStyle = style) }
    }

    fun setOutroAnimationStyle(style: OutroAnimationStyle) {
        updateOutro { it.copy(animationStyle = style) }
    }

    fun setOutroBrandingText(primary: String, subtitle: String) {
        updateOutro { it.copy(primaryText = primary.take(28), subtitleText = subtitle.take(32)) }
    }

    fun restoreOutroDefaults() {
        val defaults = OutroConfig.defaultConfig()
        updateSettings { it.copy(outroConfig = defaults) }
        viewModelScope.launch { preferencesDataStore.restoreOutroDefaults() }
    }

    private fun updateOutro(transform: (OutroConfig) -> OutroConfig) {
        var nextOutro: OutroConfig? = null
        updateSettings { current ->
            val updated = transform(current.outroConfig)
            nextOutro = updated
            current.copy(outroConfig = updated)
        }
        nextOutro?.let { config ->
            viewModelScope.launch { preferencesDataStore.updateOutroConfig(config) }
        }
    }

    fun startExport() {
        val current = uiState.value
        val settings = current.settings.clampToDeviceCapabilities(capabilities)
        exportManager.startExport(projectId = projectId, requestedSettings = settings)
    }

    private fun updateSettings(transform: (ExportSettings) -> ExportSettings) {
        _settings.update { transform(it) }
    }

    class Factory(
        private val appContext: Context,
        private val projectId: Long,
        private val projectRepository: ProjectRepository,
        private val preferencesDataStore: UserPreferencesDataStore,
        private val exportManager: ExportManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExportViewModel(
                appContext = appContext,
                projectId = projectId,
                projectRepository = projectRepository,
                preferencesDataStore = preferencesDataStore,
                exportManager = exportManager,
            ) as T
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportScreen(
    viewModel: ExportViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToExportHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {
            // Proceed with export whether notifications were granted or declined
            viewModel.startExport()
        },
    )

    val launchExportWithNotificationCheck: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.startExport()
        }
    }

    val isJobActiveOrFinished = state.jobState !is ExportJobState.Idle
    val dims = state.settings.resolveOutputDimensions()

    LaunchedEffect(state.project?.id) {
        // Clear stale completed/cancelled result from another project if not currently running
        val loadedProjectId = state.project?.id ?: return@LaunchedEffect
        val current = viewModel.exportManager.jobState.value
        if (current is ExportJobState.Completed && current.record.projectId != loadedProjectId) {
            viewModel.exportManager.resetState()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NavyVoid)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
        ) {
            // Top Studio Export Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("export_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to editor",
                            tint = TextPrimary,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Export Studio",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                    Text(
                        text = state.project?.title ?: "Loading sequence…",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ProGoldContainer,
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = dims.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ProGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Live Export Progress / Result Panel when active
                if (isJobActiveOrFinished) {
                    item(key = "export_progress_panel") {
                        ExportProgressPanel(
                            jobState = state.jobState,
                            onPause = { viewModel.exportManager.pauseExport() },
                            onResume = { viewModel.exportManager.resumeExport() },
                            onCancel = { viewModel.exportManager.cancelExport() },
                            onRetry = { viewModel.startExport() },
                            onSaveToGallery = { record ->
                                viewModel.exportManager.saveCompletedToGallery(record)
                            },
                            onOpenVideo = { record ->
                                val intent = viewModel.exportManager.buildOpenIntent(record)
                                if (intent != null) {
                                    runCatching { context.startActivity(intent) }.onFailure {
                                        scope.launch { snackbarHostState.showSnackbar("No video player app found to open MP4.") }
                                    }
                                } else {
                                    scope.launch { snackbarHostState.showSnackbar("Video file is no longer available.") }
                                }
                            },
                            onShareVideo = { record ->
                                val intent = viewModel.exportManager.buildShareIntent(record)
                                if (intent != null) {
                                    runCatching { context.startActivity(intent) }.onFailure {
                                        scope.launch { snackbarHostState.showSnackbar("Unable to launch share sheet.") }
                                    }
                                }
                            },
                            onOpenExportHistory = onNavigateToExportHistory,
                            onDismissResult = { viewModel.exportManager.resetState() },
                        )
                    }
                }

                // Project & Multi-Track Render Summary Card
                item(key = "project_summary") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, NavyBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NavySurface),
                                contentAlignment = Alignment.Center,
                            ) {
                                val thumb = state.clips.firstOrNull()?.uri ?: state.project?.thumbnailUri
                                if (!thumb.isNullOrBlank()) {
                                    AsyncImage(
                                        model = thumb,
                                        contentDescription = "Sequence preview thumbnail",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.MovieCreation,
                                        contentDescription = null,
                                        tint = ElectricBlueBright,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "${state.clips.size} Clip(s) · ${TimeFormatter.formatDuration(state.totalExportDurationMs)} · ${state.settings.aspectRatio.label}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    CompositionBadge("${state.clips.size} Video/Photo", ElectricBlueBright, ElectricBlueContainer)
                                    if (state.audioTrackCount > 0) {
                                        CompositionBadge("${state.audioTrackCount} Audio", StatusEmerald, StatusEmeraldContainer)
                                    }
                                    if (state.textTrackCount > 0) {
                                        CompositionBadge("${state.textTrackCount} Text/Sub", ProGold, ProGoldContainer)
                                    }
                                    if (state.stickerTrackCount > 0) {
                                        CompositionBadge("${state.stickerTrackCount} Sticker", ProGold, ProGoldContainer)
                                    }
                                    if (state.overlayTrackCount > 0) {
                                        CompositionBadge("${state.overlayTrackCount} Overlay", ElectricBlueBright, ElectricBlueContainer)
                                    }
                                    if (state.settings.outroConfig.enabled) {
                                        CompositionBadge(
                                            "+${state.settings.outroConfig.sanitizedDurationSeconds}s Outro",
                                            ProGold,
                                            ProGoldContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Controls Section (shown when not actively running)
                if (!isJobActiveOrFinished) {
                    // 1. Resolution & Frame Rate Card
                    item(key = "resolution_and_fps") {
                        ExportSectionCard(
                            title = "Resolution & Frame Rate",
                            subtitle = "Verified against device MediaCodec hardware capabilities",
                            icon = Icons.Rounded.HighQuality,
                        ) {
                            Text(
                                text = "Output Resolution",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                state.supportedResolutionsForFormat.forEach { res ->
                                    val selected = state.settings.resolution == res
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.selectResolution(res) },
                                        label = {
                                            Text(
                                                text = res.label,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            )
                                        },
                                        colors = exportChipColors(),
                                        border = exportChipBorder(selected, ProGold),
                                        modifier = Modifier.testTag("export_res_${res.id}"),
                                    )
                                }
                            }

                            HorizontalDivider(color = NavyBorderSubtle)

                            Text(
                                text = "Frame Rate (FPS)",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                state.supportedFpsForSelection.forEach { fps ->
                                    val selected = state.settings.fps == fps
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.selectFps(fps) },
                                        label = { Text("$fps FPS") },
                                        colors = exportChipColors(),
                                        border = exportChipBorder(selected, ElectricBlueBright),
                                        modifier = Modifier.testTag("export_fps_$fps"),
                                    )
                                }
                            }
                        }
                    }

                    // 2. Format, Quality & Bitrate Card
                    item(key = "format_and_bitrate") {
                        ExportSectionCard(
                            title = "Format, Quality & Bitrate",
                            subtitle = "MP4 progressive stream with synchronized AAC audio",
                            icon = Icons.Rounded.GraphicEq,
                        ) {
                            Text(
                                text = "Container & Video Codec",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                state.supportedFormats.forEach { fmt ->
                                    val selected = state.settings.format == fmt
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.selectFormat(fmt) },
                                        label = { Text(fmt.label) },
                                        colors = exportChipColors(),
                                        border = exportChipBorder(selected, ElectricBlueBright),
                                        modifier = Modifier.testTag("export_format_${fmt.id}"),
                                    )
                                }
                            }

                            HorizontalDivider(color = NavyBorderSubtle)

                            Text(
                                text = "Video Quality Preset",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ExportQualityPreset.entries.forEach { preset ->
                                    val selected = state.settings.qualityPreset == preset
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.selectQualityPreset(preset) },
                                        label = { Text(preset.label) },
                                        colors = exportChipColors(),
                                        border = exportChipBorder(selected, ProGold),
                                        modifier = Modifier.testTag("export_quality_${preset.id}"),
                                    )
                                }
                            }

                            HorizontalDivider(color = NavyBorderSubtle)

                            // Video Bitrate Slider
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Video Bitrate",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary,
                                )
                                Text(
                                    text = "${"%.1f".format(state.settings.videoBitrateMbps)} Mbps",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ProGold,
                                )
                            }
                            Slider(
                                value = state.settings.videoBitrateMbps.coerceIn(
                                    state.settings.resolution.minBitrateMbps,
                                    state.settings.resolution.maxBitrateMbps,
                                ),
                                onValueChange = viewModel::setVideoBitrateMbps,
                                valueRange = state.settings.resolution.minBitrateMbps..state.settings.resolution.maxBitrateMbps,
                                colors = SliderDefaults.colors(
                                    thumbColor = ProGold,
                                    activeTrackColor = ElectricBlueBright,
                                    inactiveTrackColor = NavySurface,
                                ),
                                modifier = Modifier.testTag("export_video_bitrate_slider"),
                            )

                            // Audio Bitrate Selector
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "AAC Audio Bitrate",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary,
                                )
                                Text(
                                    text = "${state.settings.audioBitrateKbps} kbps",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ElectricBlueBright,
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ExportSettings.AUDIO_BITRATE_OPTIONS_KBPS.forEach { kbps ->
                                    val selected = state.settings.audioBitrateKbps == kbps
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.setAudioBitrateKbps(kbps) },
                                        label = { Text("${kbps}k") },
                                        colors = exportChipColors(),
                                        border = exportChipBorder(selected, ElectricBlueBright),
                                        modifier = Modifier.testTag("export_audio_bitrate_$kbps"),
                                    )
                                }
                            }
                        }
                    }

                    // 3. NCC PRO Custom Outro Branding Card
                    item(key = "outro_branding_studio") {
                        OutroBrandingStudioCard(
                            config = state.settings.outroConfig,
                            onToggleEnabled = viewModel::setOutroEnabled,
                            onDurationSelected = viewModel::setOutroDurationSeconds,
                            onBackgroundSelected = viewModel::setOutroBackgroundStyle,
                            onAnimationSelected = viewModel::setOutroAnimationStyle,
                            onBrandingTextChanged = viewModel::setOutroBrandingText,
                            onRestoreDefaults = viewModel::restoreOutroDefaults,
                        )
                    }

                    // 4. Hardware Encoding & Output Delivery Card
                    item(key = "hardware_and_storage") {
                        ExportSectionCard(
                            title = "Hardware Encoder & Storage",
                            subtitle = state.capabilities.profileForMime(state.settings.format.videoMimeType)?.encoderName
                                ?: state.capabilities.primaryEncoderName,
                            icon = Icons.Rounded.Memory,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Hardware Encoding",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = if (state.capabilities.hardwareAccelerationAvailable) {
                                            "GPU-accelerated MediaCodec pipeline active"
                                        } else {
                                            "Using platform software MediaCodec encoder"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                    )
                                }
                                Switch(
                                    checked = state.settings.useHardwareEncoder,
                                    enabled = state.capabilities.hardwareAccelerationAvailable,
                                    onCheckedChange = viewModel::setHardwareEncoding,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = NavyVoid,
                                        checkedTrackColor = StatusEmerald,
                                    ),
                                    modifier = Modifier.testTag("export_hw_switch"),
                                )
                            }

                            HorizontalDivider(color = NavyBorderSubtle)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Auto-Save to Gallery",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = "Publish finished MP4 to Movies/NCC Pro automatically",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                    )
                                }
                                Switch(
                                    checked = state.settings.autoSaveToGallery,
                                    onCheckedChange = viewModel::setAutoSaveToGallery,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = NavyVoid,
                                        checkedTrackColor = ProGold,
                                    ),
                                    modifier = Modifier.testTag("export_autosave_gallery_switch"),
                                )
                            }

                            HorizontalDivider(color = NavyBorderSubtle)

                            // Estimated File Size & Free Storage Meter
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Storage,
                                        contentDescription = null,
                                        tint = ProGold,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Column {
                                        Text(
                                            text = "Estimated File Size",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextSecondary,
                                        )
                                        state.preflight?.let { pf ->
                                            Text(
                                                text = "Free storage: ${TimeFormatter.formatFileSize(pf.availableStorageBytes)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (pf.hasEnoughStorage) TextMuted else StatusCrimson,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "~${TimeFormatter.formatFileSize(state.estimatedSizeBytes)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ProGold,
                                    modifier = Modifier.testTag("export_estimated_size_text"),
                                )
                            }

                            state.preflight?.warningMessage?.let { warn ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = StatusCrimson.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusCrimson, modifier = Modifier.size(18.dp))
                                        Text(text = warn, style = MaterialTheme.typography.bodySmall, color = StatusCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sticky Primary Export Button Bar (hidden while actively rendering/completed)
            if (!isJobActiveOrFinished) {
                Surface(
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val canExport = state.clips.isNotEmpty() && (state.preflight?.hasEnoughStorage ?: true)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Button(
                            onClick = launchExportWithNotificationCheck,
                            enabled = canExport,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ProGold,
                                contentColor = NavyVoid,
                                disabledContainerColor = NavySurface,
                                disabledContentColor = TextMuted,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("export_start_button"),
                        ) {
                            Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (state.clips.isEmpty()) {
                                    "Import Media to Export"
                                } else {
                                    "Export ${state.settings.resolution.shortLabel} · ${state.settings.fps} FPS (~${TimeFormatter.formatFileSize(state.estimatedSizeBytes)})"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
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
private fun ExportSectionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorderSubtle),
        modifier = Modifier.fillMaxWidth(),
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
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ElectricBlueContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = ElectricBlueBright, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun CompositionBadge(label: String, textColor: Color, bgColor: Color) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = bgColor,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun exportChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = NavySurface,
    labelColor = TextSecondary,
    selectedContainerColor = ElectricBlueContainer,
    selectedLabelColor = TextPrimary,
)

@Composable
private fun exportChipBorder(selected: Boolean, accent: Color) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = NavyBorder,
    selectedBorderColor = accent,
)
