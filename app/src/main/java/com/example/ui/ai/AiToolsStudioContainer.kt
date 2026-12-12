package com.example.ui.ai

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AiColorEnhancementPlan
import com.example.ai.AiToolCategory
import com.example.ai.AiToolId
import com.example.ai.AiTranslatedCaptionResult
import com.example.data.local.MediaClipEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.StudioTextPresets
import com.example.data.model.SubtitleStylePreset
import com.example.data.model.TrackType
import com.example.media.captions.TimedCaptionCue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Full-screen AI Tools Studio reachable directly from the Home dashboard.
 */
@Composable
fun AiToolsHubScreen(
    viewModel: AiStudioViewModel,
    initialToolId: String?,
    onNavigateBack: () -> Unit,
    onOpenProject: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(initialToolId) {
        if (!initialToolId.isNullOrBlank() && initialToolId != "hub") {
            viewModel.selectTool(AiToolId.fromId(initialToolId))
        } else {
            viewModel.selectTool(null)
        }
    }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeFeedback()
    }

    BackHandler(enabled = state.activeTool != null) {
        viewModel.selectTool(null)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NavyVoid)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ProGold.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.width * 0.65f,
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.08f),
                    radius = size.width * 0.65f,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ElectricBlue.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.25f),
                        radius = size.width * 0.6f,
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.25f),
                    radius = size.width * 0.6f,
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 800.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (state.activeTool == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, NavyBorderSubtle),
                    ) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("ai_hub_back_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NCC PRO AI Studio",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        Text(
                            text = "9 Real Gemini-Powered Video, Photo & Audio Tools",
                            style = MaterialTheme.typography.bodySmall,
                            color = ProGold,
                        )
                    }
                }
            }

            AiStudioBodyContent(
                viewModel = viewModel,
                state = state,
                inWorkspace = false,
                projectId = 0L,
                defaultAspectRatio = AspectRatioPreset.RATIO_9_16,
                activeClip = null,
                clipCount = 0,
                allTrackItems = emptyList(),
                onInsertBitmapToTimeline = { bmp, label, _ ->
                    viewModel.createProjectWithBitmap(
                        bitmap = bmp,
                        projectTitle = label,
                        assetLabel = label,
                        workflowPreset = "AI Studio",
                        aspectRatio = AspectRatioPreset.RATIO_9_16,
                        onProjectReady = onOpenProject,
                    )
                },
                onInsertBitmapAsOverlay = null,
                onApplyVideoEnhancePlan = null,
                onApplyVideoEnhancePlanAll = null,
                onCreateEnhancedProject = { plan ->
                    viewModel.createProjectWithEnhancedMedia(plan, onOpenProject)
                },
                onApplyStoryboard = { output, ratio, includeCaptions ->
                    viewModel.createProjectWithStoryboard(output, ratio, includeCaptions, onOpenProject)
                },
                onInsertCaptions = { output, preset ->
                    viewModel.createProjectWithVoiceAndCaptions(
                        title = "AI Captions · ${output.sourceLabel.substringBeforeLast('.').take(20)}",
                        cues = output.cues,
                        preset = preset,
                        sourceVideoUri = output.sourceVideoUri,
                        onProjectReady = onOpenProject,
                    )
                },
                onApplyVoiceMaster = { out ->
                    viewModel.createProjectWithVoiceAndCaptions(
                        title = "${out.sourceLabel.substringBeforeLast('.').take(20)} · AI Voice",
                        cues = emptyList(),
                        preset = StudioTextPresets.subtitlePresets.first(),
                        audioOutput = out,
                        sourceVideoUri = out.sourceVideoUri,
                        onProjectReady = onOpenProject,
                    )
                },
                onApplyTranslation = { result, _ ->
                    viewModel.createProjectWithVoiceAndCaptions(
                        title = "Translated (${result.language.name})",
                        cues = result.cues,
                        preset = StudioTextPresets.subtitlePresets.first(),
                        onProjectReady = onOpenProject,
                    )
                },
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(14.dp),
        )
    }
}

/**
 * In-editor AI Studio ModalBottomSheet wired directly into the active project's timeline.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceAiToolsSheet(
    viewModel: AiStudioViewModel,
    projectId: Long,
    defaultAspectRatio: AspectRatioPreset,
    activeClip: MediaClipEntity?,
    clipCount: Int,
    allTrackItems: List<TimelineTrackItemEntity>,
    onDismiss: () -> Unit,
    onInsertBitmapToTimeline: (Bitmap, String, Boolean) -> Unit,
    onInsertBitmapAsOverlay: (Bitmap, String) -> Unit,
    onApplyVideoEnhancePlan: (AiColorEnhancementPlan) -> Unit,
    onApplyVideoEnhancePlanAll: (AiColorEnhancementPlan) -> Unit,
    onApplyStoryboard: (AiStoryboardOutput, Boolean) -> Unit,
    onInsertCaptions: (List<TimedCaptionCue>, SubtitleStylePreset, String) -> Unit,
    onApplyVoiceMaster: (AiVoiceMasterOutput) -> Unit,
    onApplyTranslation: (AiTranslatedCaptionResult, Boolean) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(activeClip?.id) {
        if (activeClip != null && state.sourceBitmap == null) {
            viewModel.loadSourceFromClip(activeClip)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (state.activeTool == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ProGold, modifier = Modifier.size(22.dp))
                    Column {
                        Text(
                            text = "AI Tools Studio",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        Text(
                            text = "Apply real Gemini AI directly to your timeline & clips",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            AiStudioBodyContent(
                viewModel = viewModel,
                state = state,
                inWorkspace = true,
                projectId = projectId,
                defaultAspectRatio = defaultAspectRatio,
                activeClip = activeClip,
                clipCount = clipCount,
                allTrackItems = allTrackItems,
                onInsertBitmapToTimeline = { bmp, label, replace ->
                    onInsertBitmapToTimeline(bmp, label, replace)
                    onDismiss()
                },
                onInsertBitmapAsOverlay = { bmp, label ->
                    onInsertBitmapAsOverlay(bmp, label)
                    onDismiss()
                },
                onApplyVideoEnhancePlan = { plan ->
                    onApplyVideoEnhancePlan(plan)
                    onDismiss()
                },
                onApplyVideoEnhancePlanAll = { plan ->
                    onApplyVideoEnhancePlanAll(plan)
                    onDismiss()
                },
                onCreateEnhancedProject = null,
                onApplyStoryboard = { output, _, includeCaptions ->
                    onApplyStoryboard(output, includeCaptions)
                    onDismiss()
                },
                onInsertCaptions = { output, preset ->
                    onInsertCaptions(output.cues, preset, "Gemini AI Captions")
                    onDismiss()
                },
                onApplyVoiceMaster = { out ->
                    onApplyVoiceMaster(out)
                    onDismiss()
                },
                onApplyTranslation = { res, replace ->
                    onApplyTranslation(res, replace)
                    onDismiss()
                },
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiStudioBodyContent(
    viewModel: AiStudioViewModel,
    state: AiStudioUiState,
    inWorkspace: Boolean,
    projectId: Long,
    defaultAspectRatio: AspectRatioPreset,
    activeClip: MediaClipEntity?,
    clipCount: Int,
    allTrackItems: List<TimelineTrackItemEntity>,
    onInsertBitmapToTimeline: (Bitmap, String, Boolean) -> Unit,
    onInsertBitmapAsOverlay: ((Bitmap, String) -> Unit)?,
    onApplyVideoEnhancePlan: ((AiColorEnhancementPlan) -> Unit)?,
    onApplyVideoEnhancePlanAll: ((AiColorEnhancementPlan) -> Unit)?,
    onCreateEnhancedProject: ((AiColorEnhancementPlan) -> Unit)?,
    onApplyStoryboard: (AiStoryboardOutput, AspectRatioPreset, Boolean) -> Unit,
    onInsertCaptions: (AiCaptionsOutput, SubtitleStylePreset) -> Unit,
    onApplyVoiceMaster: (AiVoiceMasterOutput) -> Unit,
    onApplyTranslation: (AiTranslatedCaptionResult, Boolean) -> Unit,
) {
    var selectedCategory by remember { mutableStateOf(AiToolCategory.ALL) }
    var pendingVideoEnhanceProfile by remember { mutableStateOf("Cinematic HDR & Balanced Dynamic Range") }
    var pendingCaptionLang by remember { mutableStateOf("Auto-detect") }
    var pendingVoiceGoal by remember { mutableStateOf("Studio Podcast Clarity & Warmth") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) viewModel.loadSourceFromUri(uri) },
    )
    val videoEnhancePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) viewModel.runVideoEnhancerOnUri(uri, pendingVideoEnhanceProfile)
        },
    )
    val captionVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) viewModel.runAutoCaptionsFromPickedVideo(uri, pendingCaptionLang)
        },
    )
    val captionAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.runAutoCaptionsFromAudioUri(
                    audioUriString = uri.toString(),
                    sourceLabel = uri.lastPathSegment?.substringAfterLast('/') ?: "Audio File",
                    languageHint = pendingCaptionLang,
                )
            }
        },
    )
    val voiceVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) viewModel.runVoiceEnhancementFromPickedVideo(uri, pendingVoiceGoal)
        },
    )
    val voiceAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.runVoiceEnhancement(
                    projectId = projectId,
                    audioUriString = uri.toString(),
                    sourceTrackItemId = null,
                    sourceLabel = uri.lastPathSegment?.substringAfterLast('/') ?: "Voice File",
                    goal = pendingVoiceGoal,
                )
            }
        },
    )
    val srtImportPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) viewModel.importSrtForTranslation(uri)
        },
    )

    val audioTracks = remember(allTrackItems) {
        allTrackItems.filter { it.trackType == TrackType.AUDIO.id }
    }
    val subtitleTracks = remember(allTrackItems) {
        allTrackItems.filter { it.trackType == TrackType.TEXT.id && it.isSubtitle }
    }

    val activeTool = state.activeTool
    if (activeTool == null) {
        // 9-Tool Studio Hub Grid
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AiToolCategory.entries.forEach { cat ->
                val selected = selectedCategory == cat
                FilterChip(
                    selected = selected,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.label) },
                    colors = aiChipColors(),
                    border = aiChipBorder(selected),
                )
            }
        }

        val visibleTools = remember(selectedCategory) {
            if (selectedCategory == AiToolCategory.ALL) AiToolId.entries
            else AiToolId.entries.filter { it.category == selectedCategory }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            visibleTools.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { tool ->
                        AiToolGridCard(
                            tool = tool,
                            onClick = { viewModel.selectTool(tool) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    } else {
        AiToolDetailHeader(
            tool = activeTool,
            onBack = { viewModel.selectTool(null) },
        )

        when (activeTool) {
            AiToolId.IMAGE_GENERATION -> AiImageGenPanel(
                state = state,
                inWorkspace = inWorkspace,
                defaultAspectRatio = defaultAspectRatio,
                onGenerate = viewModel::runImageGeneration,
                onAddToTimeline = { bmp, label -> onInsertBitmapToTimeline(bmp, label, false) },
                onAddAsOverlay = onInsertBitmapAsOverlay,
            )

            AiToolId.BACKGROUND_REMOVER -> AiBackgroundRemoverPanel(
                state = state,
                inWorkspace = inWorkspace,
                hasActiveClip = activeClip != null,
                onPickFromGallery = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                },
                onUseActiveClip = { activeClip?.let { viewModel.loadSourceFromClip(it) } },
                onRunRemove = viewModel::runBackgroundRemover,
                onInsertResult = onInsertBitmapToTimeline,
                onInsertAsOverlay = onInsertBitmapAsOverlay,
            )

            AiToolId.OBJECT_REMOVAL -> AiObjectRemovalPanel(
                state = state,
                inWorkspace = inWorkspace,
                hasActiveClip = activeClip != null,
                onPickFromGallery = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                },
                onUseActiveClip = { activeClip?.let { viewModel.loadSourceFromClip(it) } },
                onRunRemoveObject = viewModel::runObjectRemoval,
                onInsertResult = onInsertBitmapToTimeline,
            )

            AiToolId.IMAGE_ENHANCER -> AiImageEnhancerPanel(
                state = state,
                inWorkspace = inWorkspace,
                hasActiveClip = activeClip != null,
                onPickFromGallery = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                },
                onUseActiveClip = { activeClip?.let { viewModel.loadSourceFromClip(it) } },
                onRunRemaster = viewModel::runImageRemaster,
                onInsertResult = onInsertBitmapToTimeline,
            )

            AiToolId.VIDEO_ENHANCER -> AiVideoEnhancerPanel(
                state = state,
                activeClip = activeClip,
                clipCount = clipCount,
                onPickVideoOrPhoto = { profile ->
                    pendingVideoEnhanceProfile = profile
                    videoEnhancePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                },
                onAnalyzeActiveClip = { goal -> activeClip?.let { viewModel.runVideoEnhancerOnClip(it, goal) } },
                onApplyPlanToClip = onApplyVideoEnhancePlan,
                onApplyPlanToAllClips = onApplyVideoEnhancePlanAll,
                onCreateEnhancedProject = onCreateEnhancedProject,
            )

            AiToolId.TEXT_TO_VIDEO -> AiTextToVideoPanel(
                state = state,
                inWorkspace = inWorkspace,
                defaultAspectRatio = defaultAspectRatio,
                onRunTextToVideo = viewModel::runTextToVideo,
                onApplyStoryboard = onApplyStoryboard,
            )

            AiToolId.AUTO_CAPTIONS -> AiAutoCaptionsPanel(
                state = state,
                inWorkspace = inWorkspace,
                activeVideoClip = activeClip,
                audioTrackItems = audioTracks,
                onTranscribeActiveVideo = { lang ->
                    activeClip?.let { viewModel.runAutoCaptionsFromVideoClip(projectId, it, lang) }
                },
                onTranscribeAudioTrackItem = { track, lang ->
                    viewModel.runAutoCaptionsFromAudioUri(track.content, track.label, lang)
                },
                onPickVideoFile = { lang ->
                    pendingCaptionLang = lang
                    captionVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                onPickAudioFile = { lang ->
                    pendingCaptionLang = lang
                    captionAudioPicker.launch(arrayOf("audio/*"))
                },
                onInsertCaptions = onInsertCaptions,
            )

            AiToolId.VOICE_ENHANCEMENT -> AiVoiceEnhancementPanel(
                state = state,
                inWorkspace = inWorkspace,
                activeVideoClip = activeClip,
                audioTrackItems = audioTracks,
                onEnhanceAudioTrackItem = { track, goal ->
                    viewModel.runVoiceEnhancement(
                        projectId = projectId,
                        audioUriString = track.originalContent.ifBlank { track.content },
                        sourceTrackItemId = track.id,
                        sourceLabel = track.label,
                        goal = goal,
                    )
                },
                onEnhanceActiveVideoVoice = { goal ->
                    activeClip?.let { viewModel.runVoiceEnhancementFromVideoClip(projectId, it, goal) }
                },
                onPickVideoForVoice = { goal ->
                    pendingVoiceGoal = goal
                    voiceVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                onPickVoiceFile = { goal ->
                    pendingVoiceGoal = goal
                    voiceAudioPicker.launch(arrayOf("audio/*"))
                },
                onApplyVoiceMaster = onApplyVoiceMaster,
            )

            AiToolId.SUBTITLE_TRANSLATION -> AiSubtitleTranslationPanel(
                state = state,
                inWorkspace = inWorkspace,
                projectSubtitleItems = subtitleTracks,
                onImportSrtFile = {
                    srtImportPicker.launch(arrayOf("application/x-subrip", "text/vtt", "text/plain", "*/*"))
                },
                onExportTranslatedSrt = viewModel::exportTranslatedSrt,
                onTranslate = viewModel::runSubtitleTranslation,
                onApplyTranslation = onApplyTranslation,
            )
        }
    }
}

@Composable
private fun AiToolGridCard(
    tool: AiToolId,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isGold = tool.category == AiToolCategory.GENERATIVE
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NavyCard,
        border = BorderStroke(
            1.dp,
            if (isGold) ProGold.copy(alpha = 0.42f) else NavyBorder,
        ),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("ai_tool_card_${tool.id}"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isGold) ProGoldContainer else ElectricBlueContainer,
                ) {
                    Icon(
                        imageVector = aiToolIcon(tool),
                        contentDescription = tool.title,
                        tint = if (isGold) ProGold else ElectricBlue,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                ) {
                    Text(
                        text = tool.badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isGold) ProGold else TextMuted,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = tool.shortTitle,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = tool.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
