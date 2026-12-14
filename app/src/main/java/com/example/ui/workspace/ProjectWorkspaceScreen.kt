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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Publish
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
import com.example.data.model.CapCutBottomMode
import com.example.data.model.CapCutPrimaryTool
import com.example.data.model.ClipLookOverride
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
import com.example.ui.workspace.components.CapCutBottomModeBar
import com.example.ui.workspace.components.CapCutBottomToolbar
import com.example.ui.workspace.components.CapCutCoverPickerSheet
import com.example.ui.workspace.components.CapCutFadeSheet
import com.example.ui.workspace.components.CapCutMoreToolsHubSheet
import com.example.ui.workspace.components.ClipCropSheet
import com.example.ui.workspace.components.ClipTransitionSheet
import com.example.ui.workspace.components.ClipTrimSheet
import com.example.ui.workspace.components.ColorAdjustSheet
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

    var activePrimaryTool by remember { mutableStateOf<CapCutPrimaryTool?>(CapCutPrimaryTool.EDIT) }
    var activeBottomMode by remember { mutableStateOf(CapCutBottomMode.EDIT) }
    var isFullscreenPreview by remember { mutableStateOf(false) }
    var showResolutionMenu by remember { mutableStateOf(false) }
    var showCoverPickerSheet by remember { mutableStateOf(false) }
    var showAllSecondaryTracks by remember { mutableStateOf(false) }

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
            // 1. TOP DARK CAPCUT HEADER: Close/Back (X) · NCC PRO · Resolution (1080P/4K) · Export
            Surface(
                color = CapCutHeaderBg,
                modifier = Modifier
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
                        onClick = {
                            previewPlayer.pause()
                            onNavigateBack()
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CapCutPillBg)
                            .testTag("workspace_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(id = R.string.workspace_back_cd),
                            tint = Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    // Center-Left NCC PRO Branding + Project Title (Tappable for Project Specs)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = project != null) { showSpecsSheet = true }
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

                    // Resolution Selector Pill (720P / 1080P / 1440P / 4K)
                    project?.let { proj ->
                        val currentRes = EditorResolutionOption.fromStored(proj.targetResolution)
                        Box {
                            Surface(
                                onClick = { showResolutionMenu = true },
                                shape = RoundedCornerShape(9.dp),
                                color = CapCutPillBg,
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
                                onDismissRequest = { showResolutionMenu = false },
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
                                            showResolutionMenu = false
                                            viewModel.updateResolution(option)
                                        },
                                        modifier = Modifier.testTag("resolution_option_${option.id}"),
                                    )
                                }
                            }
                        }

                        // Bright Top-Right Export Button
                        Button(
                            onClick = {
                                previewPlayer.pause()
                                onOpenExport(proj.id)
                            },
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = Color(0xFF06090F),
                            ),
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("workspace_export_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Publish,
                                contentDescription = "Export video",
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Export",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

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
                        viewportHeight = if (isFullscreenPreview) 460.dp else 248.dp,
                        showLegacyTransportBar = false,
                    )

                    // Compact CapCut Playback Row: Left Expand/Fullscreen · Center Play/Pause · Right Undo/Redo
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .testTag("capcut_playback_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Left: Fullscreen / Expand Preview toggle
                        IconButton(
                            onClick = { isFullscreenPreview = !isFullscreenPreview },
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("workspace_fullscreen_toggle"),
                        ) {
                            Icon(
                                imageVector = if (isFullscreenPreview) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDescription = if (isFullscreenPreview) "Exit fullscreen preview" else "Expand fullscreen preview",
                                tint = if (isFullscreenPreview) ElectricCyan else Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        // Center: Bold Play / Pause
                        Surface(
                            onClick = previewPlayer::togglePlayPause,
                            enabled = state.clips.isNotEmpty(),
                            shape = RoundedCornerShape(22.dp),
                            color = if (state.clips.isNotEmpty()) Color(0xFF191F2E) else Color(0xFF121520),
                            border = BorderStroke(
                                1.dp,
                                if (state.clips.isNotEmpty()) Color(0xFF2D374E) else Color(0xFF1B2030),
                            ),
                            modifier = Modifier
                                .size(width = 52.dp, height = 38.dp)
                                .testTag("preview_play_pause_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playbackSnapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(id = R.string.cd_play_pause),
                                    tint = if (state.clips.isNotEmpty()) Color.White else Color(0xFF566078),
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }

                        // Right: Undo & Redo
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            IconButton(
                                onClick = viewModel::undo,
                                enabled = state.timeline.canUndo,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("timeline_undo_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                    contentDescription = "Undo",
                                    tint = if (state.timeline.canUndo) Color.White else Color(0xFF4F586E),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = viewModel::redo,
                                enabled = state.timeline.canRedo,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("timeline_redo_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Redo,
                                    contentDescription = "Redo",
                                    tint = if (state.timeline.canRedo) Color.White else Color(0xFF4F586E),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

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
                        onDelete = viewModel::deleteSelected,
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

                // 4. PRIMARY CAPCUT HORIZONTAL TOOL ROW + SLEEK DARK BOTTOM MODE BAR
                if (!isFullscreenPreview) {
                    CapCutBottomToolbar(
                        activeTool = activePrimaryTool,
                        hasMedia = state.clips.isNotEmpty() || state.trackItems.isNotEmpty(),
                        applyNavBarPadding = false,
                        onSelectTool = { tool ->
                            activePrimaryTool = tool
                            when (tool) {
                                CapCutPrimaryTool.EDIT -> {
                                    activeBottomMode = CapCutBottomMode.EDIT
                                    resolveActiveMainClip()?.let { clipToTrim = it }
                                }
                                CapCutPrimaryTool.AUDIO -> {
                                    activeBottomMode = CapCutBottomMode.AUDIO
                                    showAudioHubSheet = true
                                }
                                CapCutPrimaryTool.TEXT -> {
                                    val selText = state.selectedTrackItem?.takeIf { it.trackType == TrackType.TEXT.id }
                                    textItemToEdit = selText
                                    showAddTextSheet = true
                                }
                                CapCutPrimaryTool.OVERLAY -> {
                                    activeBottomMode = CapCutBottomMode.LAYERS
                                    previewPlayer.pause()
                                    showOverlayStudioSheet = true
                                }
                                CapCutPrimaryTool.EFFECTS -> resolveActiveMainClip()?.let { clipForEffects = it }
                                CapCutPrimaryTool.FILTERS -> resolveActiveMainClip()?.let { clipForFilters = it }
                                CapCutPrimaryTool.ADJUST -> resolveActiveMainClip()?.let { clipToAdjust = it }
                                CapCutPrimaryTool.TRIM -> resolveActiveMainClip()?.let { clipToTrim = it }
                                CapCutPrimaryTool.SPLIT -> viewModel.splitAtPlayhead(playbackSnapshot.positionMs)
                                CapCutPrimaryTool.SPEED -> resolveActiveMainClip()?.let { clipForSpeed = it }
                                CapCutPrimaryTool.VOLUME -> openVolumeMixer()
                                CapCutPrimaryTool.FADE -> showFadeSheet = true
                                CapCutPrimaryTool.BEAUTY -> resolveActiveMainClip()?.let { clipForBeauty = it }
                                CapCutPrimaryTool.REMOVE_BG -> {
                                    previewPlayer.pause()
                                    showRemoveBgSheet = true
                                }
                                CapCutPrimaryTool.KEYFRAME -> {
                                    previewPlayer.pause()
                                    showKeyframeSheet = true
                                }
                                CapCutPrimaryTool.MASK -> {
                                    previewPlayer.pause()
                                    showMaskSheet = true
                                }
                                CapCutPrimaryTool.STICKER -> {
                                    val selSticker = state.selectedTrackItem?.takeIf { it.trackType == TrackType.STICKER.id }
                                    stickerItemToEdit = selSticker
                                    showAddStickerSheet = true
                                }
                                CapCutPrimaryTool.MORE -> {
                                    previewPlayer.pause()
                                    showMoreToolsHub = true
                                }
                            }
                        },
                    )

                    CapCutBottomModeBar(
                        activeMode = activeBottomMode,
                        onSelectMode = { mode ->
                            activeBottomMode = mode
                            when (mode) {
                                CapCutBottomMode.EDIT -> {
                                    activePrimaryTool = CapCutPrimaryTool.EDIT
                                }
                                CapCutBottomMode.AUDIO -> {
                                    activePrimaryTool = CapCutPrimaryTool.AUDIO
                                    showAudioHubSheet = true
                                }
                                CapCutBottomMode.LAYERS -> {
                                    showAllSecondaryTracks = !showAllSecondaryTracks
                                }
                                CapCutBottomMode.AI_STUDIO -> {
                                    previewPlayer.pause()
                                    showAiToolsSheet = true
                                }
                                CapCutBottomMode.STUDIO_3D -> {
                                    previewPlayer.pause()
                                    onOpenThreeDStudio(project.id)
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
                .padding(bottom = 122.dp, start = 14.dp, end = 14.dp),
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
        val activeRatio = AspectRatioPreset.fromId(project.aspectRatio)
        val specsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSpecsSheet = false },
            sheetState = specsSheetState,
            containerColor = NavySurface,
            contentColor = TextPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(stringResource(id = R.string.workspace_project_specs), style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text(stringResource(id = R.string.aspect_ratio_label), style = MaterialTheme.typography.labelMedium, color = TextMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AspectRatioPreset.entries.forEach { preset ->
                        val selected = activeRatio == preset
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.updateSpecs(preset, project.targetFps, project.targetResolution) },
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
                    state.capabilities.supportedResolutions.forEach { res ->
                        val selected = project.targetResolution == res.id
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.updateSpecs(activeRatio, project.targetFps, res.id) },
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
                            onClick = { viewModel.updateSpecs(activeRatio, fps, project.targetResolution) },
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
                            showSpecsSheet = false
                            showRenameDialog = true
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
                        onClick = { viewModel.toggleDraft() },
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
                        showSpecsSheet = false
                        viewModel.duplicateProject(onDuplicated = onOpenProject)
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
