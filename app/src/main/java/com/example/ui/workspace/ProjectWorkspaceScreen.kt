package com.example.ui.workspace

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.NccProApplication
import com.example.R
import com.example.core.TimeFormatter
import com.example.data.local.MediaClipEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.AudioEqPreset
import com.example.data.model.AudioVoiceChangerPreset
import com.example.data.model.CameraMotionPreset
import com.example.data.model.ClipLookOverride
import com.example.data.model.CollageLayoutPreset
import com.example.data.model.DarkEditorTool
import com.example.data.model.EditorResolutionOption
import com.example.data.model.EditorTrackLane
import com.example.data.model.MediaType
import com.example.data.model.StudioTextPresets
import com.example.data.model.SubtitleStylePreset
import com.example.data.model.TrackType
import com.example.data.model.VideoAdjustments
import com.example.media.SequencePreviewPlayer
import com.example.ui.ai.AiStudioViewModel
import com.example.ui.ai.WorkspaceAiToolsSheet
import com.example.ui.components.RenameProjectDialog
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalNccProPalette
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.NccProTheme
import com.example.ui.theme.ProGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.workspace.components.AudioClipEditorSheet
import com.example.ui.workspace.components.AudioStudioHubSheet
import com.example.ui.workspace.components.CapCutBeautySheet
import com.example.ui.workspace.components.CapCutCoverPickerSheet
import com.example.ui.workspace.components.CapCutFadeSheet
import com.example.ui.workspace.components.CapCutMoreToolsHubSheet
import com.example.ui.workspace.components.ClipCropSheet
import com.example.ui.workspace.components.ClipTransitionSheet
import com.example.ui.workspace.components.ClipTrimSheet
import com.example.ui.workspace.components.ColorAdjustSheet
import com.example.ui.workspace.components.DarkAnimationCollapsibleToolbar
import com.example.ui.workspace.components.DarkAnimationPresetsSheet
import com.example.ui.workspace.components.DarkClipPropertySheet
import com.example.ui.workspace.components.DarkCollageLayoutSheet
import com.example.ui.workspace.components.DarkDoneExportSheet
import com.example.ui.workspace.components.DarkEditorBorder
import com.example.ui.workspace.components.DarkEditorPillBg
import com.example.ui.workspace.components.DarkEditorRoseAccent
import com.example.ui.workspace.components.DarkLayerOrderSheet
import com.example.ui.workspace.components.DarkVoiceShiftSheet
import com.example.ui.workspace.components.DarkWorkspacePreviewControls
import com.example.ui.workspace.components.DarkWorkspaceSpecsSheet
import com.example.ui.workspace.components.DarkWorkspaceTopHeader
import com.example.ui.workspace.components.FiltersColorGradingSheet
import com.example.ui.workspace.components.KeyframeStudioSheet
import com.example.ui.workspace.components.MaskEditorSheet
import com.example.ui.workspace.components.MediaLibrarySheet
import com.example.ui.workspace.components.MultiTrackTimelineSection
import com.example.ui.workspace.components.OverlayStudioSheet
import com.example.ui.workspace.components.ReelCutoutSheet
import com.example.ui.workspace.components.RemoveBgSheet
import com.example.ui.workspace.components.RichTextEditorSheet
import com.example.ui.workspace.components.SlideshowSettingsSheet
import com.example.ui.workspace.components.SoundEffectsSheet
import com.example.ui.workspace.components.SpeedControlSheet
import com.example.ui.workspace.components.StickerStudioSheet
import com.example.ui.workspace.components.SubtitlesCaptionsSheet
import com.example.ui.workspace.components.TransformOpacitySheet
import com.example.ui.workspace.components.VideoEffectsSheet
import com.example.ui.workspace.components.VideoPreviewStage
import com.example.ui.workspace.components.VoiceRecorderSheet

private val CapCutCanvasBg = Color(0xFF090B11)
private val CapCutHeaderBg = Color(0xFF0E1119)
private val CapCutPillBg = Color(0xFF171C28)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProjectWorkspaceScreen(
    viewModel: ProjectWorkspaceViewModel,
    onNavigateBack: () -> Unit,
    onOpenProject: (Long) -> Unit,
    onOpenExport: (Long) -> Unit = {},
    onOpenCartoonStudio: (Long) -> Unit = {},
    onOpenThreeDStudio: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // Always enforce modern dark CapCut-style editor palette inside the video editor workspace
    val currentAccent = LocalNccProPalette.current.accentColor
    NccProTheme(
        themeMode = AppThemeMode.DARK_NAVY,
        accentColor = currentAccent,
    ) {
        ProjectWorkspaceDarkCapCutContent(
            viewModel = viewModel,
            onNavigateBack = onNavigateBack,
            onOpenProject = onOpenProject,
            onOpenExport = onOpenExport,
            onOpenCartoonStudio = onOpenCartoonStudio,
            onOpenThreeDStudio = onOpenThreeDStudio,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ProjectWorkspaceDarkCapCutContent(
    viewModel: ProjectWorkspaceViewModel,
    onNavigateBack: () -> Unit,
    onOpenProject: (Long) -> Unit,
    onOpenExport: (Long) -> Unit,
    onOpenCartoonStudio: (Long) -> Unit,
    onOpenThreeDStudio: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val project = state.project

    val previewPlayer = remember(context) { SequencePreviewPlayer(context) }
    val playbackSnapshot by previewPlayer.snapshot.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    var activeDarkTool by remember { mutableStateOf<DarkEditorTool?>(DarkEditorTool.SPLIT) }
    var isToolbarCollapsed by remember { mutableStateOf(false) }
    var isFullCanvasZoom by remember { mutableStateOf(false) }
    var isFullscreenPreview by remember { mutableStateOf(false) }
    var showResolutionMenu by remember { mutableStateOf(false) }
    var showCoverPickerSheet by remember { mutableStateOf(false) }
    var showAllSecondaryTracks by remember { mutableStateOf(true) }
    var showDoneExportSheet by remember { mutableStateOf(false) }
    var showPropertySheet by remember { mutableStateOf(false) }
    var propertyOpacityOnly by remember { mutableStateOf(false) }
    var showAnimationPresetsSheet by remember { mutableStateOf(false) }
    var showVoiceShiftSheet by remember { mutableStateOf(false) }
    var showCollageSheet by remember { mutableStateOf(false) }
    var showOrderSheet by remember { mutableStateOf(false) }
    var clipIdPendingReplace by remember { mutableStateOf<Long?>(null) }

    var showRenameDialog by remember { mutableStateOf(false) }
    var showMediaLibrarySheet by remember { mutableStateOf(false) }
    var showSlideshowSheet by remember { mutableStateOf(false) }
    var showSpecsSheet by remember { mutableStateOf(false) }

    // Clip & timeline sheets
    var clipToTrim by remember { mutableStateOf<MediaClipEntity?>(null) }
    var clipToCrop by remember { mutableStateOf<MediaClipEntity?>(null) }
    var clipForTransition by remember { mutableStateOf<MediaClipEntity?>(null) }
    var showAddTextSheet by remember { mutableStateOf(false) }
    var showAddStickerSheet by remember { mutableStateOf(false) }

    // Video adjustments, speed, beauty & fade sheets
    var clipToAdjust by remember { mutableStateOf<MediaClipEntity?>(null) }
    var clipToTransform by remember { mutableStateOf<MediaClipEntity?>(null) }
    var clipForSpeed by remember { mutableStateOf<MediaClipEntity?>(null) }
    var clipForBeauty by remember { mutableStateOf<MediaClipEntity?>(null) }
    var showFadeSheet by remember { mutableStateOf(false) }
    var liveAdjustmentsOverride by remember { mutableStateOf<VideoAdjustments?>(null) }

    // Audio sheets
    var showAudioHubSheet by remember { mutableStateOf(false) }
    var showVoiceRecorderSheet by remember { mutableStateOf(false) }
    var showSoundEffectsSheet by remember { mutableStateOf(false) }
    var audioTrackItemToMix by remember { mutableStateOf<TimelineTrackItemEntity?>(null) }
    var videoClipToMix by remember { mutableStateOf<MediaClipEntity?>(null) }

    // Text, Stickers & Captions sheets
    var textItemToEdit by remember { mutableStateOf<TimelineTrackItemEntity?>(null) }
    var stickerItemToEdit by remember { mutableStateOf<TimelineTrackItemEntity?>(null) }
    var showSubtitlesSheet by remember { mutableStateOf(false) }
    var pendingSrtImportPreset by remember { mutableStateOf<SubtitleStylePreset>(StudioTextPresets.subtitlePresets.first()) }

    // Filters & Effects sheets
    var clipForFilters by remember { mutableStateOf<MediaClipEntity?>(null) }
    var clipForEffects by remember { mutableStateOf<MediaClipEntity?>(null) }
    var liveLookOverride by remember { mutableStateOf<ClipLookOverride?>(null) }

    // AI, Cutout, Essential 4 Tools & More Hub
    var showAiToolsSheet by remember { mutableStateOf(false) }
    var showCutoutSheet by remember { mutableStateOf(false) }
    var cutoutOverlayToEdit by remember { mutableStateOf<TimelineTrackItemEntity?>(null) }
    var showOverlayStudioSheet by remember { mutableStateOf(false) }
    var showMaskSheet by remember { mutableStateOf(false) }
    var showKeyframeSheet by remember { mutableStateOf(false) }
    var showRemoveBgSheet by remember { mutableStateOf(false) }
    var showMoreToolsHub by remember { mutableStateOf(false) }

    LaunchedEffect(state.clips) {
        previewPlayer.setClips(state.clips)
    }

    LaunchedEffect(state.trackItems) {
        previewPlayer.setTrackItems(state.trackItems)
    }

    LaunchedEffect(state.importFeedback) {
        val message = state.importFeedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeFeedback()
    }

    DisposableEffect(lifecycleOwner, previewPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                previewPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            previewPlayer.release()
        }
    }

    // Zero-Permission Photo Picker & SAF Document Launchers
    val multipleMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25),
        onResult = { uris -> if (uris.isNotEmpty()) viewModel.importMediaUris(uris) },
    )
    val overlayPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) viewModel.importOverlayMedia(uri, playbackSnapshot.positionMs) },
    )
    val videoOverlayPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) viewModel.importOverlayWithKind(uri, "Video", playbackSnapshot.positionMs) },
    )
    val photoOverlayPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) viewModel.importOverlayWithKind(uri, "Photo", playbackSnapshot.positionMs) },
    )
    val pngOverlayPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.importOverlayWithKind(uri, "PNG", playbackSnapshot.positionMs) },
    )
    val gifOverlayPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.importOverlayWithKind(uri, "GIF", playbackSnapshot.positionMs) },
    )
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.importAudioMedia(uri, playbackSnapshot.positionMs) },
    )
    val documentBrowserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = { uris -> if (uris.isNotEmpty()) viewModel.importMediaUris(uris) },
    )
    val subtitleFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.importSubtitlesFromUri(uri, pendingSrtImportPreset)
            }
        },
    )
    val coverPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) viewModel.setProjectCoverFromUri(uri) },
    )
    val replaceClipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            val targetId = clipIdPendingReplace
            clipIdPendingReplace = null
            if (uri != null && targetId != null) {
                viewModel.replaceClipWithUri(targetId, uri)
            }
        },
    )

    val launchVideoPicker = {
        multipleMediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
    }
    val launchPhotoPicker = {
        multipleMediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    val launchAllMediaPicker = {
        multipleMediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
    }
    val launchGalleryBrowser = {
        documentBrowserLauncher.launch(arrayOf("video/*", "image/*"))
    }
    val launchOverlayPicker = {
        overlayPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
    }
    val launchVideoOverlayPicker = {
        videoOverlayPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
    }
    val launchPhotoOverlayPicker = {
        photoOverlayPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    val launchPngOverlayPicker = {
        pngOverlayPicker.launch(arrayOf("image/png"))
    }
    val launchGifOverlayPicker = {
        gifOverlayPicker.launch(arrayOf("image/gif"))
    }
    val launchAudioPicker = {
        audioPicker.launch(arrayOf("audio/*"))
    }

    val trackControls = state.timeline.trackControls
    val activeTrackItems = remember(state.trackItems, playbackSnapshot.positionMs, trackControls) {
        val pos = playbackSnapshot.positionMs
        state.trackItems.filter { item ->
            val lane = when (TrackType.fromId(item.trackType)) {
                TrackType.OVERLAY -> EditorTrackLane.OVERLAY
                TrackType.TEXT -> EditorTrackLane.TEXT
                TrackType.STICKER -> EditorTrackLane.STICKER
                TrackType.AUDIO -> EditorTrackLane.AUDIO
            }
            val hidden = trackControls[lane]?.isHidden == true
            !hidden && pos in item.startMs..item.endMs
        }
    }
    val allAudioTrackItems = remember(state.trackItems, trackControls) {
        val mutedLane = trackControls[EditorTrackLane.AUDIO]?.isMuted == true
        if (mutedLane) emptyList() else state.trackItems.filter { it.trackType == TrackType.AUDIO.id }
    }

    val resolveActiveMainClip: () -> MediaClipEntity? = {
        state.selectedMainClip ?: playbackSnapshot.activeClip ?: state.clips.firstOrNull()
    }

    val openVolumeMixer = {
        val selectedAudio = state.selectedTrackItem?.takeIf { it.trackType == TrackType.AUDIO.id }
        if (selectedAudio != null) {
            audioTrackItemToMix = selectedAudio
            videoClipToMix = null
        } else {
            val activeClip = resolveActiveMainClip()
            if (activeClip != null) {
                videoClipToMix = activeClip
                audioTrackItemToMix = null
            } else {
                val firstAudio = state.trackItems.firstOrNull { it.trackType == TrackType.AUDIO.id }
                if (firstAudio != null) {
                    audioTrackItemToMix = firstAudio
                    videoClipToMix = null
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CapCutCanvasBg)
            .statusBarsPadding()
            .testTag("capcut_workspace_root"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
        ) {
            // 1. TOP DARK ANIMATION HEADER: Close (X) · NCC PRO · Resolution · Export · Rose Done
            DarkWorkspaceTopHeader(
                project = project,
                showResolutionMenu = showResolutionMenu,
                onToggleResolutionMenu = { showResolutionMenu = it },
                onNavigateBack = {
                    previewPlayer.pause()
                    onNavigateBack()
                },
                onOpenSpecs = { showSpecsSheet = true },
                onSelectResolution = viewModel::updateResolution,
                onOpenExport = { id ->
                    previewPlayer.pause()
                    onOpenExport(id)
                },
                onOpenDoneSheet = {
                    previewPlayer.pause()
                    showDoneExportSheet = true
                },
            )

            if (project != null) {
                val activeRatio = AspectRatioPreset.fromId(project.aspectRatio)
                val isClipAudioMuted = if (state.clips.isNotEmpty()) {
                    state.clips.all { it.isMuted }
                } else {
                    trackControls[EditorTrackLane.VIDEO]?.isMuted == true
                }

                // 2. PREVIEW STAGE + COMPACT PLAYBACK ROW + CAPCUT TIMELINE
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VideoPreviewStage(
                        exoPlayer = previewPlayer.exoPlayer,
                        snapshot = playbackSnapshot,
                        activeTrackItems = activeTrackItems,
                        audioTrackItems = allAudioTrackItems,
                        liveAdjustmentsOverride = liveAdjustmentsOverride,
                        liveLookOverride = liveLookOverride,
                        aspectRatio = activeRatio,
                        targetFps = project.targetFps,
                        slideshowSettings = state.slideshowSettings,
                        clipCount = state.clips.size,
                        isImporting = state.isImporting,
                        onTogglePlayPause = previewPlayer::togglePlayPause,
                        onStepFrame = { delta -> previewPlayer.stepFrame(delta, project.targetFps) },
                        onPreviousClip = previewPlayer::skipToPreviousClip,
                        onNextClip = previewPlayer::skipToNextClip,
                        onToggleMute = previewPlayer::toggleMute,
                        onToggleLoop = previewPlayer::toggleLoop,
                        onImportVideos = launchVideoPicker,
                        onImportPhotos = launchPhotoPicker,
                        selectedTrackItemId = state.selectedTrackItem?.id,
                        onOverlayTransformCommit = { itemId, posX, posY, scale, rotationDeg ->
                            val item = state.trackItems.firstOrNull { it.id == itemId }
                            if (item != null && !item.isLocked) {
                                viewModel.updateOverlayProperties(
                                    itemId = itemId,
                                    posX = posX,
                                    posY = posY,
                                    scale = scale,
                                    rotationDegrees = rotationDeg,
                                    opacity = item.opacity,
                                    blendMode = item.parsedBlendMode(),
                                    startMs = item.startMs,
                                    durationMs = item.durationMs,
                                    feedback = "",
                                )
                            }
                        },
                        viewportHeight = when {
                            isFullscreenPreview -> 460.dp
                            isFullCanvasZoom -> 332.dp
                            else -> 244.dp
                        },
                        showLegacyTransportBar = false,
                    )

                    // Quick Canvas Pills (`Zoom all`, `Full`) + Playback Bar (`Edit`, `<`, `Play/Pause`, `>`, `Undo`, `Redo`, `Fullscreen`)
                    DarkWorkspacePreviewControls(
                        hasClips = state.clips.isNotEmpty(),
                        isPlaying = playbackSnapshot.isPlaying,
                        canUndo = state.timeline.canUndo,
                        canRedo = state.timeline.canRedo,
                        isFullCanvasZoom = isFullCanvasZoom,
                        isFullscreenPreview = isFullscreenPreview,
                        onZoomAll = { viewModel.zoomToFitAll(playbackSnapshot.totalDurationMs) },
                        onToggleFullCanvas = { isFullCanvasZoom = !isFullCanvasZoom },
                        onOpenThreeDStudio = {
                            previewPlayer.pause()
                            onOpenThreeDStudio(project.id)
                        },
                        onOpenMoreTools = {
                            previewPlayer.pause()
                            showMoreToolsHub = true
                        },
                        onEditAction = {
                            if (isToolbarCollapsed) {
                                isToolbarCollapsed = false
                            } else {
                                resolveActiveMainClip()?.let { clipToTrim = it }
                            }
                        },
                        onPrevFrame = { previewPlayer.stepFrame(-1, project.targetFps) },
                        onTogglePlayPause = previewPlayer::togglePlayPause,
                        onNextFrame = { previewPlayer.stepFrame(1, project.targetFps) },
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onToggleFullscreen = { isFullscreenPreview = !isFullscreenPreview },
                    )

                    // 3. CAPCUT TIMELINE & CLIP ROW (Mute clip audio + Cover + Filmstrip + 3s Outro + Audio Waveform)
                    if (!isFullscreenPreview) {
                    MultiTrackTimelineSection(
                        clips = state.clips,
                        trackItems = state.trackItems,
                        playback = playbackSnapshot,
                        timelineState = state.timeline,
                        onSeek = { pos -> previewPlayer.seekToSequencePosition(pos) },
                        onSelectMainClip = viewModel::selectMainClip,
                        onSelectTrackItem = viewModel::selectTrackItem,
                        onMoveMainClip = viewModel::moveClip,
                        onTrimMainClip = viewModel::trimMainClip,
                        onMoveTrackItem = { id, start, dur ->
                            viewModel.moveTrackItemWithSnap(id, start, dur, playbackSnapshot.positionMs)
                        },
                        onTrimTrackItem = viewModel::trimTrackItem,
                        onOpenTransitionSheet = { clip -> clipForTransition = clip },
                        onSplit = { viewModel.splitAtPlayhead(playbackSnapshot.positionMs) },
                        onOpenTrimSheet = { resolveActiveMainClip()?.let { clipToTrim = it } },
                        onOpenCropSheet = { resolveActiveMainClip()?.let { clipToCrop = it } },
                        onOpenAdjustSheet = { resolveActiveMainClip()?.let { clipToAdjust = it } },
                        onOpenTransformSheet = { resolveActiveMainClip()?.let { clipToTransform = it } },
                        onOpenSpeedSheet = { resolveActiveMainClip()?.let { clipForSpeed = it } },
                        onToggleReverse = { resolveActiveMainClip()?.let { viewModel.toggleReverseClip(it.id) } },
                        onCaptureFreezeFrame = {
                            previewPlayer.pause()
                            viewModel.createFreezeFrameAtPlayhead(playbackSnapshot.positionMs)
                        },
                        onDuplicate = viewModel::duplicateSelected,
                        onDelete = { viewModel.deleteSelectedOrActive(resolveActiveMainClip()?.id) },
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onToggleMagnetic = viewModel::toggleMagneticSnap,
                        onZoomIn = viewModel::zoomIn,
                        onZoomOut = viewModel::zoomOut,
                        onPinchZoom = viewModel::scaleZoom,
                        onQuickAddMedia = launchAllMediaPicker,
                        onAddOverlay = {
                            previewPlayer.pause()
                            showOverlayStudioSheet = true
                        },
                        onAddText = {
                            textItemToEdit = null
                            showAddTextSheet = true
                        },
                        onAddSticker = {
                            stickerItemToEdit = null
                            showAddStickerSheet = true
                        },
                        onAddAudio = { showAudioHubSheet = true },
                        onOpenAudioMixSheet = openVolumeMixer,
                        onOpenVoiceRecorder = {
                            previewPlayer.pause()
                            showVoiceRecorderSheet = true
                        },
                        onOpenSoundEffects = {
                            previewPlayer.pause()
                            showSoundEffectsSheet = true
                        },
                        onExtractAudio = {
                            resolveActiveMainClip()?.let { viewModel.extractAudioFromVideoClip(it.id) }
                        },
                        onOpenCaptions = {
                            previewPlayer.pause()
                            showSubtitlesSheet = true
                        },
                        onEditSelectedLayer = {
                            val sel = state.selectedTrackItem
                            when {
                                sel == null -> Unit
                                sel.isThreeDLayer -> {
                                    previewPlayer.pause()
                                    onOpenThreeDStudio(project.id)
                                }
                                sel.isCartoonLayer -> {
                                    previewPlayer.pause()
                                    onOpenCartoonStudio(project.id)
                                }
                                sel.trackType == TrackType.TEXT.id -> {
                                    textItemToEdit = sel
                                    showAddTextSheet = true
                                }
                                sel.trackType == TrackType.STICKER.id -> {
                                    stickerItemToEdit = sel
                                    showAddStickerSheet = true
                                }
                                sel.trackType == TrackType.OVERLAY.id && sel.isReelCutout -> {
                                    previewPlayer.pause()
                                    cutoutOverlayToEdit = sel
                                    showCutoutSheet = true
                                }
                                sel.trackType == TrackType.OVERLAY.id -> {
                                    previewPlayer.pause()
                                    showOverlayStudioSheet = true
                                }
                            }
                        },
                        onOpenFiltersSheet = { resolveActiveMainClip()?.let { clipForFilters = it } },
                        onOpenEffectsSheet = { resolveActiveMainClip()?.let { clipForEffects = it } },
                        onOpenCutoutSheet = {
                            previewPlayer.pause()
                            cutoutOverlayToEdit = null
                            showCutoutSheet = true
                        },
                        onOpenCartoonStudio = {
                            previewPlayer.pause()
                            onOpenCartoonStudio(project.id)
                        },
                        onOpenThreeDStudio = {
                            previewPlayer.pause()
                            onOpenThreeDStudio(project.id)
                        },
                        onOpenAiTools = {
                            previewPlayer.pause()
                            showAiToolsSheet = true
                        },
                        onOpenOverlayStudio = {
                            previewPlayer.pause()
                            showOverlayStudioSheet = true
                        },
                        onOpenMaskSheet = {
                            previewPlayer.pause()
                            showMaskSheet = true
                        },
                        onOpenKeyframeSheet = {
                            previewPlayer.pause()
                            showKeyframeSheet = true
                        },
                        onOpenRemoveBgSheet = {
                            previewPlayer.pause()
                            showRemoveBgSheet = true
                        },
                        onToggleQuickKeyframe = {
                            viewModel.toggleQuickKeyframeAtPlayhead(
                                activeClip = resolveActiveMainClip(),
                                selectedTrackItem = state.selectedTrackItem,
                                playheadMs = playbackSnapshot.positionMs,
                                activeClipOffsetMs = playbackSnapshot.activeClipOffsetMs,
                            )
                        },
                        projectThumbnailUri = project.thumbnailUri,
                        isClipAudioMuted = isClipAudioMuted,
                        onToggleMuteClipAudio = {
                            val nowMuted = viewModel.toggleMuteAllVideoClips()
                            if (nowMuted != playbackSnapshot.isMuted) {
                                previewPlayer.toggleMute()
                            }
                        },
                        onOpenCoverPicker = {
                            previewPlayer.pause()
                            showCoverPickerSheet = true
                        },
                        showAllSecondaryTracks = showAllSecondaryTracks,
                        onToggleShowAllSecondaryTracks = { showAllSecondaryTracks = !showAllSecondaryTracks },
                        useCapCutReferenceHeader = true,
                        showLegacyActionBar = false,
                    )
                    }
                }

                // 4. COLLAPSIBLE 30-TOOL DARK ANIMATION EDITOR BOTTOM TOOLBAR
                if (!isFullscreenPreview) {
                    DarkAnimationCollapsibleToolbar(
                        activeTool = activeDarkTool,
                        isCollapsed = isToolbarCollapsed,
                        hasActiveSelection = state.selectedMainClip != null || state.selectedTrackItem != null || state.clips.isNotEmpty(),
                        onToggleCollapse = { isToolbarCollapsed = !isToolbarCollapsed },
                        onDeleteKeyframe = {
                            viewModel.deleteKeyframeAtPlayhead(
                                activeClipId = resolveActiveMainClip()?.id,
                                selectedTrackItemId = state.selectedTrackItem?.id,
                                playheadMs = playbackSnapshot.positionMs,
                                activeClipOffsetMs = playbackSnapshot.activeClipOffsetMs,
                            )
                        },
                        onSelectTool = { tool ->
                            activeDarkTool = tool
                            when (tool) {
                                DarkEditorTool.SPLIT -> viewModel.splitAtPlayhead(playbackSnapshot.positionMs)
                                DarkEditorTool.SPEED -> resolveActiveMainClip()?.let { clipForSpeed = it }
                                DarkEditorTool.VOLUME -> openVolumeMixer()
                                DarkEditorTool.ANIMATION -> {
                                    previewPlayer.pause()
                                    showAnimationPresetsSheet = true
                                }
                                DarkEditorTool.DELETE -> viewModel.deleteSelectedOrActive(resolveActiveMainClip()?.id)
                                DarkEditorTool.CROP -> resolveActiveMainClip()?.let { clipToCrop = it }
                                DarkEditorTool.TRANSITION -> (resolveActiveMainClip() ?: state.clips.lastOrNull())?.let { clipForTransition = it }
                                DarkEditorTool.SMART_CROP -> resolveActiveMainClip()?.let {
                                    viewModel.applySmartCrop(it.id, activeRatio)
                                }
                                DarkEditorTool.MIRROR -> resolveActiveMainClip()?.let { viewModel.toggleFlipHorizontal(it.id) }
                                DarkEditorTool.COLLAGE -> {
                                    previewPlayer.pause()
                                    showCollageSheet = true
                                }
                                DarkEditorTool.FILTER -> resolveActiveMainClip()?.let { clipForFilters = it }
                                DarkEditorTool.ADJUST -> resolveActiveMainClip()?.let { clipToAdjust = it }
                                DarkEditorTool.COPY -> {
                                    if (state.selectedMainClip == null && state.selectedTrackItem == null) {
                                        resolveActiveMainClip()?.let { viewModel.duplicateClip(it.id) }
                                    } else {
                                        viewModel.duplicateSelected()
                                    }
                                }
                                DarkEditorTool.ROTATE -> resolveActiveMainClip()?.let { viewModel.rotateClip90(it.id) }
                                DarkEditorTool.PROPERTY -> {
                                    previewPlayer.pause()
                                    propertyOpacityOnly = false
                                    showPropertySheet = true
                                }
                                DarkEditorTool.BEAUTY -> resolveActiveMainClip()?.let { clipForBeauty = it }
                                DarkEditorTool.DENOISE -> {
                                    val selectedAudio = state.selectedTrackItem?.takeIf { it.trackType == TrackType.AUDIO.id }
                                    viewModel.applyAudioProEnhancement(
                                        itemId = selectedAudio?.id,
                                        clipId = if (selectedAudio == null) resolveActiveMainClip()?.id else null,
                                        eqPreset = AudioEqPreset.PODCAST_CLEAR,
                                        voiceChanger = AudioVoiceChangerPreset.ORIGINAL,
                                        duckingEnabled = false,
                                        beatSyncEnabled = false,
                                        noiseReduction = 0.85f,
                                    )
                                }
                                DarkEditorTool.VOICE_SHIFT -> {
                                    previewPlayer.pause()
                                    showVoiceShiftSheet = true
                                }
                                DarkEditorTool.STABILIZE -> resolveActiveMainClip()?.let {
                                    viewModel.applyCameraMotionPreset(it.id, CameraMotionPreset.STABILIZE)
                                }
                                DarkEditorTool.VIDEO_EFFECTS -> resolveActiveMainClip()?.let { clipForEffects = it }
                                DarkEditorTool.SMART_CUTOUT -> {
                                    previewPlayer.pause()
                                    cutoutOverlayToEdit = null
                                    showCutoutSheet = true
                                }
                                DarkEditorTool.BEAT_SYNC -> resolveActiveMainClip()?.let {
                                    viewModel.applyBeatSyncKeyframes(it.id)
                                }
                                DarkEditorTool.OPACITY -> {
                                    previewPlayer.pause()
                                    propertyOpacityOnly = true
                                    showPropertySheet = true
                                }
                                DarkEditorTool.FREEZE -> {
                                    previewPlayer.pause()
                                    viewModel.createFreezeFrameAtPlayhead(playbackSnapshot.positionMs)
                                }
                                DarkEditorTool.MASK -> {
                                    previewPlayer.pause()
                                    showMaskSheet = true
                                }
                                DarkEditorTool.CHROMA -> {
                                    previewPlayer.pause()
                                    showRemoveBgSheet = true
                                }
                                DarkEditorTool.OVERLAY -> {
                                    previewPlayer.pause()
                                    showOverlayStudioSheet = true
                                }
                                DarkEditorTool.REPLACE -> {
                                    resolveActiveMainClip()?.let { active ->
                                        previewPlayer.pause()
                                        clipIdPendingReplace = active.id
                                        replaceClipPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                        )
                                    }
                                }
                                DarkEditorTool.REVERSE -> resolveActiveMainClip()?.let { viewModel.toggleReverseClip(it.id) }
                                DarkEditorTool.ORDER -> {
                                    previewPlayer.pause()
                                    showOrderSheet = true
                                }
                            }
                        },
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 82.dp, start = 14.dp, end = 14.dp),
        )
    }

    // --- DARK ANIMATION EDITOR SHEETS (DONE/EXPORT, PROPERTY, ANIMATION, VOICESHIFT, COLLAGE, ORDER) ---

    if (showDoneExportSheet && project != null) {
        val currentRes = EditorResolutionOption.fromStored(project.targetResolution)
        DarkDoneExportSheet(
            projectTitle = project.title,
            resolutionLabel = currentRes.label,
            aspectRatioLabel = project.aspectRatio,
            fps = project.targetFps,
            onDismiss = { showDoneExportSheet = false },
            onExportMp4 = {
                previewPlayer.pause()
                onOpenExport(project.id)
            },
            onSaveAndExit = {
                previewPlayer.pause()
                onNavigateBack()
            },
            onDeleteKeyframeAtPlayhead = {
                viewModel.deleteKeyframeAtPlayhead(
                    activeClipId = resolveActiveMainClip()?.id,
                    selectedTrackItemId = state.selectedTrackItem?.id,
                    playheadMs = playbackSnapshot.positionMs,
                    activeClipOffsetMs = playbackSnapshot.activeClipOffsetMs,
                )
            },
            onDeleteProject = {
                previewPlayer.pause()
                viewModel.deleteCurrentProject(onDeleted = onNavigateBack)
            },
        )
    }

    if (showPropertySheet) {
        val selectedItem = state.selectedTrackItem
        val activeClip = resolveActiveMainClip()
        val initialKf = activeClip?.parsedKeyframes()?.evaluateAt(playbackSnapshot.activeClipOffsetMs)
        DarkClipPropertySheet(
            targetName = selectedItem?.label ?: activeClip?.displayName ?: "Active Layer",
            initialScale = selectedItem?.scale ?: initialKf?.scale ?: 1f,
            initialPosX = selectedItem?.posX ?: initialKf?.posX ?: 0.5f,
            initialPosY = selectedItem?.posY ?: initialKf?.posY ?: 0.5f,
            initialRotation = selectedItem?.rotationDegrees ?: initialKf?.rotationDeg ?: 0f,
            initialOpacity = selectedItem?.opacity ?: initialKf?.opacity ?: activeClip?.opacity ?: 1f,
            opacityFocusOnly = propertyOpacityOnly,
            onDismiss = { showPropertySheet = false },
            onApply = { sc, px, py, rot, op ->
                viewModel.applyClipOrOverlayProperty(
                    clipId = if (selectedItem == null) activeClip?.id else null,
                    itemId = selectedItem?.id,
                    scale = sc,
                    posX = px,
                    posY = py,
                    rotationDeg = rot,
                    opacity = op,
                    activeClipOffsetMs = playbackSnapshot.activeClipOffsetMs,
                )
            },
        )
    }

    if (showAnimationPresetsSheet) {
        DarkAnimationPresetsSheet(
            onDismiss = { showAnimationPresetsSheet = false },
            onApplyMotionPreset = { preset ->
                resolveActiveMainClip()?.let { viewModel.applyCameraMotionPreset(it.id, preset) }
            },
            onOpenKeyframeStudio = { showKeyframeSheet = true },
        )
    }

    if (showVoiceShiftSheet) {
        val selectedAudio = state.selectedTrackItem?.takeIf { it.trackType == TrackType.AUDIO.id }
        DarkVoiceShiftSheet(
            onDismiss = { showVoiceShiftSheet = false },
            onSelectVoicePreset = { preset ->
                viewModel.applyAudioProEnhancement(
                    itemId = selectedAudio?.id,
                    clipId = if (selectedAudio == null) resolveActiveMainClip()?.id else null,
                    eqPreset = AudioEqPreset.FLAT,
                    voiceChanger = preset,
                    duckingEnabled = false,
                    beatSyncEnabled = false,
                    noiseReduction = 0.25f,
                )
            },
        )
    }

    if (showCollageSheet) {
        DarkCollageLayoutSheet(
            onDismiss = { showCollageSheet = false },
            onApplyLayout = { preset ->
                viewModel.applyCollageLayout(preset, playbackSnapshot.positionMs)
            },
        )
    }

    if (showOrderSheet) {
        val activeClip = resolveActiveMainClip()
        val clipIndex = state.clips.indexOfFirst { it.id == activeClip?.id }
        val selectedOverlay = state.selectedTrackItem?.takeIf { it.trackType == TrackType.OVERLAY.id }
        DarkLayerOrderSheet(
            canMoveClipLeft = clipIndex > 0,
            canMoveClipRight = clipIndex in 0 until state.clips.lastIndex,
            hasSelectedOverlay = selectedOverlay != null,
            onDismiss = { showOrderSheet = false },
            onMoveClipLeft = {
                if (clipIndex > 0) viewModel.moveClip(clipIndex, clipIndex - 1)
            },
            onMoveClipRight = {
                if (clipIndex in 0 until state.clips.lastIndex) viewModel.moveClip(clipIndex, clipIndex + 1)
            },
            onBringOverlayForward = {
                selectedOverlay?.let { viewModel.reorderOverlayLayer(it.id, bringForward = true) }
            },
            onSendOverlayBackward = {
                selectedOverlay?.let { viewModel.reorderOverlayLayer(it.id, bringForward = false) }
            },
        )
    }

    // --- CAPCUT MODULAR SHEETS & HUBS ---

    // Video Cover Picker Sheet
    if (showCoverPickerSheet && project != null) {
        CapCutCoverPickerSheet(
            currentCoverUri = project.thumbnailUri,
            clips = state.clips,
            onPickCustomPhoto = {
                coverPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onSelectClipAsCover = { clip -> viewModel.setProjectCoverFromClip(clip) },
            onDismiss = { showCoverPickerSheet = false },
        )
    }

    // Beauty & Portrait Sheet
    clipForBeauty?.let { clip ->
        CapCutBeautySheet(
            clip = clip,
            clipCount = state.clips.size,
            onLivePreview = { liveAdjustmentsOverride = it },
            onDismiss = {
                liveAdjustmentsOverride = null
                clipForBeauty = null
            },
            onApply = { beauty, applyAll ->
                liveAdjustmentsOverride = null
                viewModel.applyBeautyRetouch(clip.id, beauty, applyAll)
            },
        )
    }

    // Fade In / Fade Out Sheet
    if (showFadeSheet) {
        val selectedAudio = state.selectedTrackItem?.takeIf { it.trackType == TrackType.AUDIO.id }
        val activeClip = resolveActiveMainClip()
        CapCutFadeSheet(
            targetLabel = selectedAudio?.label ?: activeClip?.displayName ?: "Active Clip",
            initialFadeInMs = selectedAudio?.fadeInMs ?: activeClip?.fadeInMs ?: 0L,
            initialFadeOutMs = selectedAudio?.fadeOutMs ?: activeClip?.fadeOutMs ?: 0L,
            onDismiss = { showFadeSheet = false },
            onApplyFade = { fadeIn, fadeOut, applyTrans ->
                viewModel.applyFadeSettings(
                    clipId = if (selectedAudio == null) activeClip?.id else null,
                    audioItemId = selectedAudio?.id,
                    fadeInMs = fadeIn,
                    fadeOutMs = fadeOut,
                    applyFadeTransition = applyTrans,
                )
            },
        )
    }

    // Categorized "More" Pro Tools Hub
    if (showMoreToolsHub && project != null) {
        val activeClip = resolveActiveMainClip()
        val selectedAudio = state.selectedTrackItem?.takeIf { it.trackType == TrackType.AUDIO.id }
        CapCutMoreToolsHubSheet(
            project = project,
            clips = state.clips,
            activeClip = activeClip,
            selectedAudioItem = selectedAudio,
            timelineState = state.timeline,
            onDismiss = { showMoreToolsHub = false },
            onImportVideos = launchVideoPicker,
            onImportPhotos = launchPhotoPicker,
            onImportAudio = launchAudioPicker,
            onImportPng = launchPngOverlayPicker,
            onImportGif = launchGifOverlayPicker,
            onImportMultiple = launchAllMediaPicker,
            onOpenMediaLibrary = { showMediaLibrarySheet = true },
            onOpenSlideshow = { showSlideshowSheet = true },
            onOpenCrop = { activeClip?.let { clipToCrop = it } },
            onOpenTransform = { activeClip?.let { clipToTransform = it } },
            onOpenAdjust = { activeClip?.let { clipToAdjust = it } },
            onRotate90 = { activeClip?.let { viewModel.rotateClip90(it.id) } },
            onFlipH = { activeClip?.let { viewModel.toggleFlipHorizontal(it.id) } },
            onFlipV = { activeClip?.let { viewModel.toggleFlipVertical(it.id) } },
            onToggleReverse = { activeClip?.let { viewModel.toggleReverseClip(it.id) } },
            onFreezeFrame = { viewModel.createFreezeFrameAtPlayhead(playbackSnapshot.positionMs) },
            onDuplicate = viewModel::duplicateSelected,
            onDelete = viewModel::deleteSelected,
            onMergeNext = viewModel::mergeSelectedClipWithNext,
            onCopyClip = viewModel::copySelectedToClipboard,
            onPasteClip = { viewModel.pasteClipboardAtPlayhead(playbackSnapshot.positionMs) },
            onToggleGroup = viewModel::toggleGroupSelectedClip,
            onApplyCameraMotion = { preset -> activeClip?.let { viewModel.applyCameraMotionPreset(it.id, preset) } },
            onOpenAudioHub = { showAudioHubSheet = true },
            onOpenVoiceRecorder = { showVoiceRecorderSheet = true },
            onOpenSoundEffects = { showSoundEffectsSheet = true },
            onExtractAudio = { activeClip?.let { viewModel.extractAudioFromVideoClip(it.id) } },
            onApplyAudioPro = { eq, vc, duck, beat, nr ->
                viewModel.applyAudioProEnhancement(
                    itemId = selectedAudio?.id,
                    clipId = if (selectedAudio == null) activeClip?.id else null,
                    eqPreset = eq,
                    voiceChanger = vc,
                    duckingEnabled = duck,
                    beatSyncEnabled = beat,
                    noiseReduction = nr,
                )
            },
            onOpenCaptions = { showSubtitlesSheet = true },
            onOpenTransitions = { activeClip?.let { clipForTransition = it } },
            onSelectAspectRatio = { ratio -> viewModel.updateSpecs(ratio, project.targetFps, project.targetResolution) },
            onToggleTrackLock = viewModel::toggleTrackLock,
            onToggleTrackHidden = viewModel::toggleTrackHidden,
            onToggleTrackMuted = viewModel::toggleTrackMuted,
            onToggleMagnetic = viewModel::toggleMagneticSnap,
            onOpenAiStudio = { showAiToolsSheet = true },
            onOpenCutoutStudio = {
                cutoutOverlayToEdit = null
                showCutoutSheet = true
            },
            onOpenCartoonStudio = { onOpenCartoonStudio(project.id) },
            onOpenThreeDStudio = { onOpenThreeDStudio(project.id) },
            onToggleProxy = viewModel::toggleProxyEditing,
            onToggleHdr = viewModel::toggleHdrProcessing,
            onToggleOpticalFlow = viewModel::toggleOpticalFlow,
            onOpenProjectSpecs = { showSpecsSheet = true },
            onRenameProject = { showRenameDialog = true },
            onDuplicateProject = { viewModel.duplicateProject(onDuplicated = onOpenProject) },
            onBackupProject = viewModel::createProjectBackupSnapshot,
            onOpenExport = { onOpenExport(project.id) },
        )
    }

    // Audio Editing Sheets
    if (showAudioHubSheet) {
        AudioStudioHubSheet(
            canExtractFromVideo = resolveActiveMainClip()?.mediaType == MediaType.VIDEO.id,
            onDismiss = { showAudioHubSheet = false },
            onAddMusic = launchAudioPicker,
            onOpenVoiceRecorder = {
                previewPlayer.pause()
                showVoiceRecorderSheet = true
            },
            onOpenSoundEffects = {
                previewPlayer.pause()
                showSoundEffectsSheet = true
            },
            onExtractVideoAudio = {
                resolveActiveMainClip()?.let { viewModel.extractAudioFromVideoClip(it.id) }
            },
        )
    }

    if (showVoiceRecorderSheet && project != null) {
        VoiceRecorderSheet(
            projectId = project.id,
            onDismiss = { showVoiceRecorderSheet = false },
            onSaveRecording = { recorded ->
                viewModel.addRecordedVoiceClip(recorded, playbackSnapshot.positionMs)
            },
        )
    }

    if (showSoundEffectsSheet) {
        SoundEffectsSheet(
            onDismiss = { showSoundEffectsSheet = false },
            onAddSoundEffect = { sfx ->
                viewModel.addSoundEffect(sfx, playbackSnapshot.positionMs)
            },
        )
    }

    if (audioTrackItemToMix != null || videoClipToMix != null) {
        AudioClipEditorSheet(
            audioTrackItem = audioTrackItemToMix,
            videoClip = videoClipToMix,
            onDismiss = {
                audioTrackItemToMix = null
                videoClipToMix = null
            },
            onApplyAudioTrack = { itemId, vol, muted, fadeIn, fadeOut, nr ->
                viewModel.updateAudioTrackSettings(itemId, vol, muted, fadeIn, fadeOut, nr)
            },
            onApplyVideoAudio = { clipId, vol, muted, fadeIn, fadeOut ->
                viewModel.updateVideoClipAudioSettings(clipId, vol, muted, fadeIn, fadeOut)
            },
            onExtractVideoAudio = { clipId ->
                viewModel.extractAudioFromVideoClip(clipId)
            },
        )
    }

    // Color, Transform & Speed Sheets
    clipToAdjust?.let { clip ->
        ColorAdjustSheet(
            clip = clip,
            onLivePreview = { liveAdjustmentsOverride = it },
            onDismiss = {
                liveAdjustmentsOverride = null
                clipToAdjust = null
            },
            onApply = { adj ->
                liveAdjustmentsOverride = null
                viewModel.updateClipAdjustments(clip.id, adj, "Color adjustments applied")
            },
        )
    }

    clipToTransform?.let { clip ->
        TransformOpacitySheet(
            clip = clip,
            onLivePreview = { liveAdjustmentsOverride = it },
            onDismiss = {
                liveAdjustmentsOverride = null
                clipToTransform = null
            },
            onApply = { adj ->
                liveAdjustmentsOverride = null
                viewModel.updateClipAdjustments(clip.id, adj, "Transform & opacity updated")
            },
        )
    }

    clipForSpeed?.let { clip ->
        SpeedControlSheet(
            clip = clip,
            onDismiss = { clipForSpeed = null },
            onApply = { adj ->
                val isCurve = adj.speedCurveData.isNotBlank()
                val msg = when {
                    isCurve && adj.isReversed -> "Speed Curve applied · Reverse ON"
                    isCurve -> "Speed Curve applied (avg ${"%.2f".format(adj.speed)}x)"
                    adj.isReversed -> "Speed ${"%.2f".format(adj.speed)}x · Reverse ON"
                    else -> "Speed set to ${"%.2f".format(adj.speed)}x"
                }
                viewModel.updateClipAdjustments(clip.id, adj, msg)
            },
        )
    }

    if (showCutoutSheet) {
        ReelCutoutSheet(
            activeClip = resolveActiveMainClip(),
            activeClipOffsetMs = playbackSnapshot.activeClipOffsetMs,
            playheadMs = playbackSnapshot.positionMs,
            editingOverlayItem = cutoutOverlayToEdit,
            onDismiss = {
                showCutoutSheet = false
                cutoutOverlayToEdit = null
            },
            onCommitCutout = { request ->
                viewModel.commitReelCutout(request)
                showCutoutSheet = false
                cutoutOverlayToEdit = null
            },
        )
    }

    // Upgraded Overlay, Mask, Keyframes & Remove BG Sheets
    if (showOverlayStudioSheet) {
        val overlayItems = state.trackItems.filter {
            it.trackType == TrackType.OVERLAY.id && !it.isCartoonLayer && !it.isThreeDLayer
        }
        val selectedOverlay = state.selectedTrackItem?.takeIf {
            it.trackType == TrackType.OVERLAY.id && !it.isCartoonLayer && !it.isThreeDLayer
        }
        OverlayStudioSheet(
            overlayItems = overlayItems,
            selectedOverlay = selectedOverlay,
            totalTimelineMs = state.totalDurationMs.coerceAtLeast(10_000L),
            onDismiss = { showOverlayStudioSheet = false },
            onSelectOverlay = viewModel::selectTrackItem,
            onAddMediaOverlay = launchOverlayPicker,
            onAddStickerOverlay = { showAddStickerSheet = true },
            onApplyOverlay = { id, px, py, sc, rot, op, bm, st, dur ->
                viewModel.updateOverlayProperties(
                    itemId = id,
                    posX = px,
                    posY = py,
                    scale = sc,
                    rotationDegrees = rot,
                    opacity = op,
                    blendMode = bm,
                    startMs = st,
                    durationMs = dur,
                )
            },
            onReorderOverlay = viewModel::reorderOverlayLayer,
            onDuplicateOverlay = viewModel::duplicateTrackItemById,
            onDeleteOverlay = viewModel::deleteTrackItemById,
            onAddVideoOverlay = launchVideoOverlayPicker,
            onAddPhotoOverlay = launchPhotoOverlayPicker,
            onAddPngOverlay = launchPngOverlayPicker,
            onAddGifOverlay = launchGifOverlayPicker,
            onSplitOverlay = { id -> viewModel.splitOverlayAtPlayhead(id, playbackSnapshot.positionMs) },
            onOpenOverlayMaskCrop = { showMaskSheet = true },
            onOpenOverlayKeyframe = { showKeyframeSheet = true },
            onApplyOverlayAdvanced = viewModel::updateOverlayAdvanced,
        )
    }

    if (showMaskSheet) {
        val selectedOverlay = state.selectedTrackItem?.takeIf {
            it.trackType == TrackType.OVERLAY.id && !it.isCartoonLayer && !it.isThreeDLayer
        }
        val activeClip = resolveActiveMainClip()
        val targetName = selectedOverlay?.label ?: activeClip?.displayName ?: "Layer"
        val initialMask = selectedOverlay?.parsedMask() ?: activeClip?.parsedMask() ?: com.example.data.model.LayerMaskSpec.NONE
        MaskEditorSheet(
            targetName = targetName,
            initialMask = initialMask,
            onDismiss = { showMaskSheet = false },
            onApplyMask = { spec ->
                viewModel.applyMaskToTarget(
                    clipId = if (selectedOverlay == null) activeClip?.id else null,
                    trackItemId = selectedOverlay?.id,
                    mask = spec,
                )
            },
            onOpenMaskKeyframe = { showKeyframeSheet = true },
            onDuplicateMaskedLayer = {
                if (selectedOverlay != null) {
                    viewModel.duplicateTrackItemById(selectedOverlay.id)
                } else {
                    activeClip?.let { viewModel.duplicateClip(it.id) }
                }
            },
        )
    }

    if (showKeyframeSheet) {
        val selectedLayer = state.selectedTrackItem?.takeIf { it.trackType != TrackType.AUDIO.id }
        val activeClip = resolveActiveMainClip()
        if (selectedLayer != null) {
            KeyframeStudioSheet(
                targetName = selectedLayer.label,
                layerDurationMs = selectedLayer.durationMs,
                initialLocalOffsetMs = (playbackSnapshot.positionMs - selectedLayer.startMs).coerceIn(0L, selectedLayer.durationMs),
                initialTrack = selectedLayer.parsedKeyframes(),
                basePosX = selectedLayer.posX,
                basePosY = selectedLayer.posY,
                baseScale = selectedLayer.scale,
                baseRotationDeg = selectedLayer.rotationDegrees,
                baseOpacity = selectedLayer.opacity,
                onDismiss = { showKeyframeSheet = false },
                onSeekLocalOffset = { offsetMs ->
                    previewPlayer.seekToSequencePosition((selectedLayer.startMs + offsetMs).coerceAtLeast(0L))
                },
                onSaveKeyframes = { updatedTrack ->
                    viewModel.updateKeyframesForTarget(
                        clipId = null,
                        trackItemId = selectedLayer.id,
                        track = updatedTrack,
                        feedback = "Saved ${updatedTrack.size} keyframe${if (updatedTrack.size == 1) "" else "s"} on ${selectedLayer.label}",
                    )
                },
            )
        } else if (activeClip != null) {
            var clipTimelineStartMs = 0L
            for (c in state.clips) {
                if (c.id == activeClip.id) break
                clipTimelineStartMs += c.durationMs
            }
            KeyframeStudioSheet(
                targetName = activeClip.displayName,
                layerDurationMs = activeClip.durationMs,
                initialLocalOffsetMs = playbackSnapshot.activeClipOffsetMs.coerceIn(0L, activeClip.durationMs),
                initialTrack = activeClip.parsedKeyframes(),
                basePosX = 0.5f,
                basePosY = 0.5f,
                baseScale = 1f,
                baseRotationDeg = activeClip.editRotationDegrees,
                baseOpacity = activeClip.opacity,
                onDismiss = { showKeyframeSheet = false },
                onSeekLocalOffset = { offsetMs ->
                    previewPlayer.seekToSequencePosition((clipTimelineStartMs + offsetMs).coerceAtLeast(0L))
                },
                onSaveKeyframes = { updatedTrack ->
                    viewModel.updateKeyframesForTarget(
                        clipId = activeClip.id,
                        trackItemId = null,
                        track = updatedTrack,
                        feedback = "Saved ${updatedTrack.size} keyframe${if (updatedTrack.size == 1) "" else "s"} on ${activeClip.displayName}",
                    )
                },
            )
        } else {
            showKeyframeSheet = false
        }
    }

    if (showRemoveBgSheet) {
        val selectedOverlay = state.selectedTrackItem?.takeIf {
            it.trackType == TrackType.OVERLAY.id && !it.isCartoonLayer && !it.isThreeDLayer
        }
        val activeClip = resolveActiveMainClip()
        val targetName = selectedOverlay?.label ?: activeClip?.displayName ?: "Layer"
        val initialCfg = selectedOverlay?.parsedRemoveBg()
            ?: activeClip?.parsedRemoveBg()
            ?: com.example.data.model.RemoveBgConfig.OFF
        RemoveBgSheet(
            targetName = targetName,
            sourceClip = if (selectedOverlay == null) activeClip else null,
            sourceClipOffsetMs = playbackSnapshot.activeClipOffsetMs,
            sourceOverlayItem = selectedOverlay,
            initialConfig = initialCfg,
            onDismiss = { showRemoveBgSheet = false },
            onCommitRemoveBg = { bitmap, cfg ->
                viewModel.commitRemoveBg(
                    clipId = if (selectedOverlay == null) activeClip?.id else null,
                    trackItemId = selectedOverlay?.id,
                    processedBitmap = bitmap,
                    config = cfg,
                )
            },
            onPickBackgroundImage = launchPhotoPicker,
            onPickBackgroundVideo = launchVideoPicker,
        )
    }

    // Trim, Crop, Filters & Effects Sheets
    clipToTrim?.let { clip ->
        ClipTrimSheet(
            clip = clip,
            onDismiss = { clipToTrim = null },
            onApplyTrim = { start, end -> viewModel.trimMainClip(clip.id, start, end) },
        )
    }

    clipToCrop?.let { clip ->
        ClipCropSheet(
            clip = clip,
            onDismiss = { clipToCrop = null },
            onApplyCrop = { l, t, r, b -> viewModel.cropMainClip(clip.id, l, t, r, b) },
        )
    }

    clipForFilters?.let { clip ->
        FiltersColorGradingSheet(
            clip = clip,
            clipCount = state.clips.size,
            onLivePreview = { liveLookOverride = it },
            onDismiss = {
                liveLookOverride = null
                clipForFilters = null
            },
            onApplyClip = { filterId, intensity ->
                liveLookOverride = null
                viewModel.updateClipFilter(clip.id, filterId, intensity)
            },
            onApplyAllClips = { filterId, intensity ->
                liveLookOverride = null
                viewModel.applyFilterToAllClips(filterId, intensity)
            },
        )
    }

    clipForEffects?.let { clip ->
        VideoEffectsSheet(
            clip = clip,
            clipCount = state.clips.size,
            onLivePreview = { liveLookOverride = it },
            onDismiss = {
                liveLookOverride = null
                clipForEffects = null
            },
            onApplyClip = { effectId, intensity ->
                liveLookOverride = null
                viewModel.updateClipEffect(clip.id, effectId, intensity)
            },
            onApplyAllClips = { effectId, intensity ->
                liveLookOverride = null
                viewModel.applyEffectToAllClips(effectId, intensity)
            },
        )
    }

    // AI Tools Studio Sheet (Firebase AI Logic)
    if (showAiToolsSheet && project != null) {
        val app = context.applicationContext as NccProApplication
        val workspaceAiViewModel: AiStudioViewModel = viewModel(
            key = "workspace_ai_${project.id}",
            factory = AiStudioViewModel.Factory(
                appContext = app.applicationContext,
                geminiService = app.geminiStudioService,
                projectRepository = app.projectRepository,
                mediaImportManager = app.mediaImportManager,
            ),
        )
        val activeMainClip = resolveActiveMainClip()
        WorkspaceAiToolsSheet(
            viewModel = workspaceAiViewModel,
            projectId = project.id,
            defaultAspectRatio = AspectRatioPreset.fromId(project.aspectRatio),
            activeClip = activeMainClip,
            clipCount = state.clips.size,
            allTrackItems = state.trackItems,
            onDismiss = { showAiToolsSheet = false },
            onInsertBitmapToTimeline = { bitmap, label, replace ->
                viewModel.applyAiBitmapResult(
                    bitmap = bitmap,
                    label = label,
                    replaceClipId = if (replace) activeMainClip?.id else null,
                    asOverlay = false,
                    playheadMs = playbackSnapshot.positionMs,
                )
            },
            onInsertBitmapAsOverlay = { bitmap, label ->
                viewModel.applyAiBitmapResult(
                    bitmap = bitmap,
                    label = label,
                    replaceClipId = null,
                    asOverlay = true,
                    playheadMs = playbackSnapshot.positionMs,
                )
            },
            onApplyVideoEnhancePlan = { plan ->
                viewModel.applyAiColorEnhancement(
                    clipId = activeMainClip?.id,
                    plan = plan,
                    applyAll = false,
                )
            },
            onApplyVideoEnhancePlanAll = { plan ->
                viewModel.applyAiColorEnhancement(
                    clipId = activeMainClip?.id,
                    plan = plan,
                    applyAll = true,
                )
            },
            onApplyStoryboard = { output, includeCaptions ->
                viewModel.applyAiStoryboard(output, includeCaptions)
            },
            onInsertCaptions = { cues, preset, sourceLabel ->
                viewModel.addCaptionCues(cues, preset, sourceLabel)
            },
            onApplyVoiceMaster = { out ->
                viewModel.applyAiVoiceMaster(out, playbackSnapshot.positionMs)
            },
            onApplyTranslation = { result, replaceExisting ->
                viewModel.applyAiTranslatedSubtitles(result, replaceExisting)
            },
        )
    }

    clipForTransition?.let { clip ->
        ClipTransitionSheet(
            clip = clip,
            onDismiss = { clipForTransition = null },
            onApplyTransition = { trans, dur -> viewModel.setClipTransition(clip.id, trans, dur) },
            onApplyAllCuts = if (state.clips.size > 2) {
                { trans, dur -> viewModel.applyTransitionToAllCuts(trans, dur) }
            } else null,
        )
    }

    if (showAddTextSheet) {
        RichTextEditorSheet(
            editingItem = textItemToEdit,
            onDismiss = {
                showAddTextSheet = false
                textItemToEdit = null
            },
            onSaveText = { styleConfig ->
                val editing = textItemToEdit
                if (editing != null) {
                    viewModel.updateTextTrackItemStyle(editing.id, styleConfig)
                } else {
                    viewModel.addStyledTextTrackItem(styleConfig, playbackSnapshot.positionMs)
                }
            },
        )
    }

    if (showAddStickerSheet) {
        StickerStudioSheet(
            editingSticker = stickerItemToEdit,
            onDismiss = {
                showAddStickerSheet = false
                stickerItemToEdit = null
            },
            onInsertSticker = { sticker, anim ->
                viewModel.addStickerTrackItem(
                    stickerLabel = sticker.label,
                    stickerGlyph = sticker.glyph,
                    startMs = playbackSnapshot.positionMs,
                    accentArgb = sticker.accentArgb,
                    animationType = anim.id,
                )
            },
            onUpdateSticker = { id, scale, rot, px, py, anim, accent ->
                viewModel.updateStickerTrackItem(id, scale, rot, px, py, anim, accent)
            },
        )
    }

    if (showSubtitlesSheet) {
        SubtitlesCaptionsSheet(
            playheadMs = playbackSnapshot.positionMs,
            allTrackItems = state.trackItems,
            onDismiss = { showSubtitlesSheet = false },
            onInsertCaptions = { cues, preset, sourceLabel ->
                viewModel.addCaptionCues(cues, preset, sourceLabel)
            },
            onApplyPresetToAll = viewModel::applySubtitlePresetToAll,
            onEditCueItem = { cueItem ->
                textItemToEdit = cueItem
                showAddTextSheet = true
            },
            onDeleteCueItem = viewModel::removeTrackItemById,
            onImportSrtFile = { preset ->
                pendingSrtImportPreset = preset
                subtitleFilePicker.launch(arrayOf("application/x-subrip", "text/vtt", "text/plain", "*/*"))
            },
            onExportSrtFile = viewModel::exportSubtitlesToSrt,
        )
    }

    if (showMediaLibrarySheet) {
        MediaLibrarySheet(
            clips = state.clips,
            onDismiss = { showMediaLibrarySheet = false },
            onImportVideos = launchVideoPicker,
            onImportPhotos = launchPhotoPicker,
            onOpenGalleryBrowser = launchGalleryBrowser,
            onSelectClip = { index -> previewPlayer.seekToClip(index) },
            onMoveClip = viewModel::moveClip,
            onDuplicateClip = viewModel::duplicateClip,
            onRemoveClip = viewModel::removeClip,
            onUpdatePhotoDuration = viewModel::updatePhotoClipDuration,
        )
    }

    if (showSlideshowSheet) {
        SlideshowSettingsSheet(
            settings = state.slideshowSettings,
            photoCount = state.photoCount,
            onDismiss = { showSlideshowSheet = false },
            onToggleKenBurns = viewModel::setKenBurnsEnabled,
            onToggleCrossfade = viewModel::setCrossfadeEnabled,
            onSelectSlideDuration = viewModel::applyDefaultSlideDuration,
            onImportPhotos = launchPhotoPicker,
        )
    }

    // Project Specs, Aspect Ratio, Resolution & FPS Sheet
    if (showSpecsSheet && project != null) {
        DarkWorkspaceSpecsSheet(
            project = project,
            capabilities = state.capabilities,
            onDismiss = { showSpecsSheet = false },
            onUpdateSpecs = viewModel::updateSpecs,
            onOpenRename = { showRenameDialog = true },
            onToggleDraft = viewModel::toggleDraft,
            onDuplicateProject = { viewModel.duplicateProject(onDuplicated = onOpenProject) },
        )
    }

    if (showRenameDialog && project != null) {
        RenameProjectDialog(
            currentTitle = project.title,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newTitle ->
                viewModel.renameProject(newTitle)
                showRenameDialog = false
            },
        )
    }
}
