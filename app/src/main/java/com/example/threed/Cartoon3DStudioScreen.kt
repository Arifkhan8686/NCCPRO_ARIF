package com.example.threed

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.TimeFormatter
import com.example.data.repository.ProjectRepository
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.roundToLong

private enum class Cartoon3DStudioTab(val id: String, val label: String, val icon: ImageVector) {
    SCENE("scene", "Scene", Icons.Rounded.Landscape),
    OBJECTS("objects", "Objects", Icons.Rounded.Category),
    CHARACTER("character", "Character", Icons.Rounded.Face),
    EXPRESSIONS("expressions", "Expressions", Icons.Rounded.Mood),
    CLOTHING("clothing", "Clothing", Icons.Rounded.Checkroom),
    LIP_SYNC("lipsync", "Lip-Sync", Icons.Rounded.RecordVoiceOver),
    AUDIO("audio", "Audio", Icons.Rounded.MusicNote),
    MATERIALS("materials", "Materials", Icons.Rounded.AutoAwesome),
    MODELS("models", "Models", Icons.Rounded.ViewInAr),
    TRANSFORM("transform", "Transform", Icons.Rounded.Tune),
    ACTIONS("actions", "Actions", Icons.Rounded.Animation),
    CAMERA("camera", "Camera", Icons.Rounded.CameraAlt),
    LIGHTING("lighting", "Lighting", Icons.Rounded.LightMode),
}

/**
 * NCC PRO — Professional 3D Animation Studio (Complete 12-Phase Redesign).
 *
 * Features:
 * - Premium dark cinematic blue/cyan/gold interface with collapsible editing panels & fullscreen preview
 * - Interactive 3D Viewport (1-finger orbit, 2-finger pan, pinch zoom, Front/Back/Side/Top/Ortho,
 *   Material/Solid/Wireframe shading modes, Grid toggle, Reset Camera)
 * - 7-Track 3D Timeline with draggable clips, snap toggle, loop/reverse playback, track hide/lock & undo/redo
 * - Advanced 3D Character Creator (8 styles + Arm/Leg/Hand/Foot proportions + Eye Gaze + Lip-Sync Offset)
 * - 22 real 3D Objects & Props, 12 3D Environments, 20 Animation Presets, Keyframe Copy/Paste/Duplicate
 * - Audio & Sound Design Studio (Music, Voice, Real Synthesized WAV SFX, Volume/Mute/Trim/Lip-Sync)
 * - Scene Rename, Duplicate Scene, Debounced Autosave
 * - MP4 Export (720p/1080p/1440p/2160p 4K · 24/30/60 FPS · 9:16/16:9/1:1 · locked 3s NCC PRO · ARIF SKP outro)
 */
@Composable
fun Cartoon3DStudioScreen(
    projectId: Long,
    projectRepository: ProjectRepository,
    onNavigateBack: () -> Unit,
    onOpenWorkspace: (Long) -> Unit,
    onOpenExport: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val viewModel: Cartoon3DViewModel = viewModel(
        key = "cartoon3d_$projectId",
        factory = Cartoon3DViewModel.Factory(
            appContext = context.applicationContext,
            projectId = projectId,
            projectRepository = projectRepository,
        ),
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeTab by remember { mutableStateOf(Cartoon3DStudioTab.CHARACTER) }
    var isInspectorCollapsed by remember { mutableStateOf(false) }
    var renameTargetLayerId by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var renameSceneDialogOpen by remember { mutableStateOf(false) }
    var renameSceneDraft by remember { mutableStateOf("") }

    // Surface snackbar messages emitted by ViewModel
    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeStatusMessage()
    }

    // Smooth 60fps real-time 3D preview loop with variable playback speed, loop & reverse
    LaunchedEffect(state.isPlaying, state.sceneDurationMs, state.playbackSpeed, state.isLooping, state.isReversed) {
        if (!state.isPlaying) return@LaunchedEffect
        var lastFrame = withFrameMillis { it }
        while (state.isPlaying) {
            val now = withFrameMillis { it }
            val dt = ((now - lastFrame).coerceIn(1L, 80L) * state.playbackSpeed).roundToLong().coerceAtLeast(1L)
            lastFrame = now
            viewModel.advancePlayback(dt)
        }
    }

    // Zero-permission Android Photo Picker for custom 3D backdrop image
    val bgImageImporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) viewModel.importBackgroundImage(uri) },
    )

    // Zero-permission Android SAF picker for .glb / .gltf 3D models
    val gltfImporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.importGltfModel(uri) },
    )

    // Zero-permission Android SAF picker for Audio files (Music, Voice, SFX)
    val audioImporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.importAudioFile(uri) },
    )

    val sortedLayers = state.sortedLayers
    val viewportLayers = state.viewportVisibleLayers
    val selectedLayer = state.selectedLayer
    val selectedIndex = state.selectedIndex
    val activeLocalMs = state.activeLocalMs
    val currentEvaluatedTransform = state.currentEvaluatedTransform

    val liveLipState = remember(selectedLayer, state.playheadMs, state.audioTrackItems) {
        if (selectedLayer != null) {
            ThreeDLipSyncEngine.evaluateAt(selectedLayer, state.playheadMs, state.audioTrackItems)
        } else {
            ThreeDLipSyncFrameState(0f, 1f, 0f, ThreeDMouthShape.CLOSED, false, 0f, false)
        }
    }
    val liveExprState = remember(selectedLayer, state.playheadMs) {
        selectedLayer?.let { ThreeDExpressionEvaluator.evaluateAt(it, state.playheadMs) }
    }

    // Rename Object Dialog
    if (renameTargetLayerId != null) {
        Cartoon3DRenameObjectDialog(
            draft = renameDraft,
            onDraftChange = { renameDraft = it },
            onConfirm = {
                val targetId = renameTargetLayerId
                if (targetId != null) viewModel.renameLayer(targetId, renameDraft)
                renameTargetLayerId = null
            },
            onDismiss = { renameTargetLayerId = null },
        )
    }

    // Rename Scene Dialog (Phase 10)
    if (renameSceneDialogOpen) {
        AlertDialog(
            onDismissRequest = { renameSceneDialogOpen = false },
            containerColor = NavySurface,
            title = { Text("Rename 3D Scene", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameSceneDraft,
                    onValueChange = { renameSceneDraft = it.take(40) },
                    singleLine = true,
                    placeholder = { Text("Scene name", color = TextMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ProGold,
                        unfocusedBorderColor = NavyBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = ProGold,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("threed_rename_scene_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.renameScene(renameSceneDraft)
                        renameSceneDialogOpen = false
                    },
                    modifier = Modifier.testTag("threed_rename_scene_confirm"),
                ) {
                    Text("Save", color = ProGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameSceneDialogOpen = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }

    // Phase 11 Direct 3D MP4 Export Bottom Sheet
    if (state.showExportSheet) {
        Cartoon3DExportSheet(
            sceneLabel = "${state.sceneConfig.sceneName} · ${state.sceneConfig.environmentPreset.label}",
            visibleObjectCount = viewportLayers.count { it.isVisible },
            sceneDurationMs = state.sceneDurationMs,
            shaderSummary = Cartoon3DRenderer.describeActiveShaderPipeline(
                matFx = state.sceneConfig.materialEffects,
                shadingMode = state.sceneConfig.viewportShadingMode,
            ),
            exportConfig = state.exportConfig,
            exportState = state.exportState,
            onSelectAspectRatio = { ratio -> viewModel.updateExportConfig { it.copy(aspectRatio = ratio) } },
            onSelectResolution = { res -> viewModel.updateExportConfig { it.copy(resolution = res) } },
            onSelectFps = { fps -> viewModel.updateExportConfig { it.copy(fps = fps) } },
            onStartExport = viewModel::startDirectExport,
            onCancelExport = viewModel::cancelDirectExport,
            onOpenFullExportStudio = {
                viewModel.dismissExportSheet()
                viewModel.saveToTimeline(onOpenExport)
            },
            onDismiss = viewModel::dismissExportSheet,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NavyVoid)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Clean, Non-Overlapping Premium 3D Animation Studio Header
            Cartoon3DStudioHeader(
                sceneName = state.sceneConfig.sceneName,
                objectCount = sortedLayers.size,
                sceneDurationMs = state.sceneDurationMs,
                aspectRatioLabel = state.aspectRatio.label,
                autosaveStatus = state.autosaveStatus,
                canUndo = state.canUndo,
                canRedo = state.canRedo,
                isPreviewExpanded = state.isPreviewExpanded,
                isSaving = state.isSaving,
                onBack = onNavigateBack,
                onUndo = viewModel::undo,
                onRedo = viewModel::redo,
                onTogglePreview = viewModel::togglePreviewExpanded,
                onTimeline = { viewModel.saveToTimeline(onOpenWorkspace) },
                onExport = viewModel::openExportSheet,
            )

            // 2. Real-Time 3D Viewport + 7-Track 3D Animation Timeline
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = NavyDeep,
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Cartoon3DViewport(
                        layers = viewportLayers,
                        selectedLayer = selectedLayer,
                        sceneConfig = state.sceneConfig,
                        playheadMs = state.playheadMs,
                        audioItems = state.audioTrackItems,
                        liveExprState = liveExprState,
                        liveLipState = liveLipState,
                        isExpanded = state.isPreviewExpanded,
                        onOrbitAndZoom = viewModel::applyCameraOrbitZoom,
                        onTwoFingerPan = viewModel::applyCameraPan,
                        onSelectCameraMode = { mode ->
                            viewModel.updateSceneConfig { it.copy(cameraMode = mode) }
                        },
                        onSelectShadingMode = { mode ->
                            viewModel.updateSceneConfig { it.copy(viewportShadingMode = mode) }
                        },
                        onToggleGrid = {
                            viewModel.updateSceneConfig { it.copy(showStageGrid = !it.showStageGrid) }
                        },
                        onToggleFullscreen = viewModel::togglePreviewExpanded,
                        onResetCamera = viewModel::resetCamera,
                    )

                    Cartoon3DTimeline(
                        layers = sortedLayers,
                        selectedLayer = selectedLayer,
                        sceneConfig = state.sceneConfig,
                        audioItems = state.audioTrackItems,
                        sceneDurationMs = state.sceneDurationMs,
                        playheadMs = state.playheadMs,
                        isPlaying = state.isPlaying,
                        playbackSpeed = state.playbackSpeed,
                        isLooping = state.isLooping,
                        isReversed = state.isReversed,
                        snapEnabled = state.timelineSnapEnabled,
                        hiddenTracks = state.hiddenTracks,
                        lockedTracks = state.lockedTracks,
                        onTogglePlay = viewModel::togglePlay,
                        onStop = viewModel::stopPlayback,
                        onSeek = viewModel::seekTo,
                        onStepFrame = viewModel::stepFrames,
                        onCycleSpeed = viewModel::setPlaybackSpeed,
                        onToggleLoop = viewModel::toggleLoop,
                        onToggleReverse = viewModel::toggleReverse,
                        onToggleSnap = viewModel::toggleTimelineSnap,
                        onToggleTrackVisibility = viewModel::toggleTrackVisibility,
                        onToggleTrackLock = viewModel::toggleTrackLock,
                        onDragClipStart = viewModel::dragClipStart,
                        onAddKeyframe = viewModel::addKeyframeAtPlayhead,
                        onSelectLayer = viewModel::selectLayer,
                        onDuplicateSelectedClip = { selectedLayer?.let(viewModel::duplicateLayer) },
                        onUpdateClipTiming = { newStart, newDur ->
                            viewModel.updateSelectedLayer { cur ->
                                if (cur.isLocked) cur else cur.copy(startMs = newStart, durationMs = newDur)
                            }
                        },
                    )
                }
            }

            // 3. Collapsible Editing Studio Drawer (Scene Hierarchy + 13 Inspector Tabs + Active Tool Panel)
            AnimatedVisibility(
                visible = !state.isPreviewExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Collapsible Inspector Handle Bar (Phase 1)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, NavyBorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { isInspectorCollapsed = !isInspectorCollapsed }
                            .testTag("threed_inspector_collapse_btn"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = activeTab.icon,
                                    contentDescription = null,
                                    tint = ProGold,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Studio Inspector · ${activeTab.label}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = if (isInspectorCollapsed) "Expand" else "Collapse",
                                    fontSize = 11.sp,
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Icon(
                                    imageVector = if (isInspectorCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                    contentDescription = if (isInspectorCollapsed) "Expand inspector panels" else "Collapse inspector panels",
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !isInspectorCollapsed,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Cartoon3DSceneHierarchyBar(
                                layers = sortedLayers,
                                selectedLayerId = state.selectedLayerId,
                                onSelectLayer = viewModel::selectLayer,
                                onAddCharacter = {
                                    val nextStyle = ThreeDCharacterStyle.entries[sortedLayers.size % ThreeDCharacterStyle.entries.size]
                                    viewModel.addCartoonCharacter(nextStyle)
                                },
                                onDuplicateSelected = { selectedLayer?.let(viewModel::duplicateLayer) },
                                onToggleVisibility = viewModel::toggleLayerVisibility,
                                onToggleLock = viewModel::toggleLayerLock,
                                onRequestRename = { item ->
                                    renameTargetLayerId = item.layerId
                                    renameDraft = item.label
                                },
                                onDeleteLayer = viewModel::deleteLayer,
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("threed_tabs_row"),
                            ) {
                                items(Cartoon3DStudioTab.entries, key = { it.id }) { tab ->
                                    val selected = activeTab == tab
                                    FilterChip(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        leadingIcon = {
                                            Icon(tab.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text(tab.label, fontWeight = FontWeight.SemiBold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = NavyCard,
                                            labelColor = TextSecondary,
                                            iconColor = TextSecondary,
                                            selectedContainerColor = ElectricBlueContainer,
                                            selectedLabelColor = ProGold,
                                            selectedLeadingIconColor = ProGold,
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = NavyBorderSubtle,
                                            selectedBorderColor = ProGold,
                                        ),
                                        modifier = Modifier.testTag("threed_tab_${tab.id}"),
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = NavyCard,
                                border = BorderStroke(1.dp, NavyBorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("threed_inspector_panel"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    when (activeTab) {
                                        Cartoon3DStudioTab.SCENE -> Cartoon3DSceneEditorPanel(
                                            sceneConfig = state.sceneConfig,
                                            sceneDurationMs = state.sceneDurationMs,
                                            hasBackgroundVideo = state.existingClips.isNotEmpty(),
                                            onUpdateConfig = { mut -> viewModel.updateSceneConfig(transform = mut) },
                                            onImportBackgroundImage = {
                                                bgImageImporter.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                                )
                                            },
                                            onClearBackgroundImage = viewModel::clearBackgroundImage,
                                            onImportGltf = {
                                                gltfImporter.launch(arrayOf("model/gltf-binary", "model/gltf+json", "application/octet-stream", "*/*"))
                                            },
                                            onSelectDuration = viewModel::selectSceneDuration,
                                            onRequestRenameScene = {
                                                renameSceneDraft = state.sceneConfig.sceneName
                                                renameSceneDialogOpen = true
                                            },
                                            onDuplicateScene = viewModel::duplicateScene,
                                        )

                                        Cartoon3DStudioTab.OBJECTS -> Cartoon3DObjectManagerPanel(
                                            selectedLayer = selectedLayer,
                                            canDelete = sortedLayers.size > 1,
                                            canMoveUp = selectedIndex in 1..sortedLayers.lastIndex,
                                            canMoveDown = selectedIndex in 0 until sortedLayers.lastIndex,
                                            onAddObject = viewModel::addThreeDObject,
                                            onImportCustomModel = {
                                                gltfImporter.launch(arrayOf("model/gltf-binary", "model/gltf+json", "application/octet-stream", "*/*"))
                                            },
                                            onUpdateText3D = { txt ->
                                                viewModel.updateSelectedLayer { cur -> cur.copy(text3DContent = txt.take(18)) }
                                            },
                                            onUpdateColors = { primary, accent ->
                                                viewModel.updateSelectedLayer { cur ->
                                                    if (cur.isLocked) cur else cur.copy(primaryColorArgb = primary, accentColorArgb = accent)
                                                }
                                            },
                                            onRequestRename = {
                                                selectedLayer?.let {
                                                    renameTargetLayerId = it.layerId
                                                    renameDraft = it.label
                                                }
                                            },
                                            onDuplicate = { selectedLayer?.let(viewModel::duplicateLayer) },
                                            onToggleVisibility = {
                                                selectedLayer?.let { viewModel.toggleLayerVisibility(it.layerId) }
                                            },
                                            onToggleLock = {
                                                selectedLayer?.let { viewModel.toggleLayerLock(it.layerId) }
                                            },
                                            onMoveUp = { selectedLayer?.let { viewModel.reorderLayer(it.layerId, -1) } },
                                            onMoveDown = { selectedLayer?.let { viewModel.reorderLayer(it.layerId, +1) } },
                                            onDelete = { selectedLayer?.let { viewModel.deleteLayer(it.layerId) } },
                                        )

                                        Cartoon3DStudioTab.CHARACTER -> Cartoon3DCharacterCreatorSection(
                                            selectedLayer = selectedLayer,
                                            onSelectStyle = { style ->
                                                if (selectedLayer == null) {
                                                    viewModel.addCartoonCharacter(style)
                                                } else {
                                                    viewModel.updateSelectedLayer { cur ->
                                                        val updatedCfg = cur.characterConfig.withStylePreset(style)
                                                        cur.copy(
                                                            label = style.label,
                                                            modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                                                            primaryColorArgb = updatedCfg.clothing.topColorArgb,
                                                            accentColorArgb = updatedCfg.clothing.accessoryColorArgb,
                                                            characterConfig = updatedCfg,
                                                        )
                                                    }
                                                }
                                            },
                                            onAddNewCharacter = viewModel::addCartoonCharacter,
                                            onUpdateConfig = { mut ->
                                                viewModel.updateSelectedLayer { cur ->
                                                    val nextCfg = mut(cur.characterConfig)
                                                    cur.copy(
                                                        modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                                                        characterConfig = nextCfg,
                                                    )
                                                }
                                            },
                                        )

                                        Cartoon3DStudioTab.EXPRESSIONS -> Cartoon3DExpressionsSection(
                                            selectedLayer = selectedLayer,
                                            activeLocalMs = activeLocalMs,
                                            onSelectExpression = { expr ->
                                                viewModel.updateSelectedLayer { cur ->
                                                    val nextCfg = cur.characterConfig.copy(
                                                        expression = expr,
                                                        lipSync = if (expr == ThreeDFacialExpression.TALKING) {
                                                            cur.characterConfig.lipSync.copy(talkingEnabled = true)
                                                        } else {
                                                            cur.characterConfig.lipSync
                                                        },
                                                    )
                                                    cur.copy(
                                                        modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                                                        characterConfig = nextCfg,
                                                    )
                                                }
                                            },
                                            onIntensityChange = { intensity ->
                                                viewModel.updateSelectedLayer(recordUndo = false) { cur ->
                                                    cur.copy(
                                                        characterConfig = cur.characterConfig.copy(
                                                            expressionIntensity = intensity.coerceIn(0f, 1f),
                                                        ),
                                                    )
                                                }
                                            },
                                            onUpdateEyeLook = { lookX, lookY ->
                                                viewModel.updateSelectedLayer(recordUndo = false) { cur ->
                                                    cur.copy(
                                                        characterConfig = cur.characterConfig.copy(
                                                            eyeLookX = lookX.coerceIn(-1f, 1f),
                                                            eyeLookY = lookY.coerceIn(-1f, 1f),
                                                        ),
                                                    )
                                                }
                                            },
                                            onAddExpressionKeyframe = {
                                                viewModel.updateSelectedLayer { cur ->
                                                    val cfg = cur.characterConfig
                                                    cur.copy(
                                                        characterConfig = cfg.withExpressionKeyframe(
                                                            timeMs = activeLocalMs,
                                                            expr = cfg.expression,
                                                            intensity = cfg.expressionIntensity,
                                                        ),
                                                    )
                                                }
                                            },
                                            onJumpToTime = { t ->
                                                viewModel.seekTo((selectedLayer?.startMs ?: 0L) + t)
                                            },
                                            onDeleteExpressionKeyframe = { t ->
                                                viewModel.updateSelectedLayer { cur ->
                                                    cur.copy(
                                                        characterConfig = cur.characterConfig.copy(
                                                            expressionKeyframes = cur.characterConfig.expressionKeyframes
                                                                .filterNot { abs(it.timeMs - t) <= 120L },
                                                        ),
                                                    )
                                                }
                                            },
                                        )

                                        Cartoon3DStudioTab.CLOTHING -> Cartoon3DClothingSection(
                                            selectedLayer = selectedLayer,
                                            onUpdateClothing = { mut ->
                                                viewModel.updateSelectedLayer { cur ->
                                                    val nextCloth = mut(cur.characterConfig.clothing)
                                                    cur.copy(
                                                        modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                                                        primaryColorArgb = nextCloth.topColorArgb,
                                                        accentColorArgb = nextCloth.accessoryColorArgb,
                                                        characterConfig = cur.characterConfig.copy(clothing = nextCloth),
                                                    )
                                                }
                                            },
                                        )

                                        Cartoon3DStudioTab.LIP_SYNC -> Cartoon3DLipSyncSection(
                                            selectedLayer = selectedLayer,
                                            liveLipState = liveLipState,
                                            audioTrackCount = state.audioTrackItems.size,
                                            activeLocalMs = activeLocalMs,
                                            onUpdateLipSync = { mut ->
                                                viewModel.updateSelectedLayer { cur ->
                                                    val nextLip = mut(cur.characterConfig.lipSync)
                                                    cur.copy(
                                                        modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                                                        characterConfig = cur.characterConfig.copy(lipSync = nextLip),
                                                    )
                                                }
                                            },
                                            onJumpToTime = { t ->
                                                viewModel.seekTo((selectedLayer?.startMs ?: 0L) + t)
                                            },
                                        )

                                        Cartoon3DStudioTab.AUDIO -> Cartoon3DAudioPanel(
                                            audioItems = state.audioTrackItems,
                                            selectedAudioCategory = state.selectedAudioCategory,
                                            selectedLayer = selectedLayer,
                                            sceneDurationMs = state.sceneDurationMs,
                                            onSelectAudioCategory = viewModel::setAudioCategory,
                                            onImportAudio = {
                                                audioImporter.launch(arrayOf("audio/*"))
                                            },
                                            onAddStudioSfx = viewModel::addStudioSoundEffect,
                                            onUpdateAudioSettings = viewModel::updateAudioClipSettings,
                                            onUpdateAudioTiming = viewModel::updateAudioClipTiming,
                                            onDeleteAudio = viewModel::deleteAudioClip,
                                            onUpdateLipSync = { mut ->
                                                viewModel.updateSelectedLayer { cur ->
                                                    val nextLip = mut(cur.characterConfig.lipSync)
                                                    cur.copy(
                                                        modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                                                        characterConfig = cur.characterConfig.copy(lipSync = nextLip),
                                                    )
                                                }
                                            },
                                        )

                                        Cartoon3DStudioTab.MATERIALS -> Cartoon3DMaterialEditorPanel(
                                            sceneConfig = state.sceneConfig,
                                            selectedLayer = selectedLayer,
                                            onUpdateMaterialEffects = viewModel::updateMaterialEffects,
                                            onUpdateSelectedLayerMaterial = { matOverride ->
                                                viewModel.updateSelectedLayer { cur ->
                                                    if (cur.isLocked) cur else cur.copy(materialOverride = matOverride)
                                                }
                                            },
                                            onUpdateSelectedLayerOpacity = { newOpacity ->
                                                viewModel.updateSelectedLayer(recordUndo = false) { cur ->
                                                    if (cur.isLocked) cur else cur.copy(opacity = newOpacity.coerceIn(0.16f, 1.0f))
                                                }
                                            },
                                        )

                                        Cartoon3DStudioTab.MODELS -> Cartoon3DModelsPanel(
                                            layers = sortedLayers,
                                            selectedLayer = selectedLayer,
                                            onSelectLayer = viewModel::selectLayer,
                                            onDeleteLayer = viewModel::deleteLayer,
                                            onSelectPresetForCurrent = viewModel::selectModelPresetForCurrent,
                                            onAddNewPresetLayer = viewModel::addNewModelPresetLayer,
                                            onImportGltf = {
                                                gltfImporter.launch(arrayOf("model/gltf-binary", "model/gltf+json", "application/octet-stream", "*/*"))
                                            },
                                            onUpdateColors = { primary, accent ->
                                                viewModel.updateSelectedLayer { cur ->
                                                    if (cur.isLocked) cur else cur.copy(primaryColorArgb = primary, accentColorArgb = accent)
                                                }
                                            },
                                        )

                                        Cartoon3DStudioTab.TRANSFORM -> Cartoon3DTransformPanel(
                                            selectedLayer = selectedLayer,
                                            transform = currentEvaluatedTransform,
                                            onTransformChanged = { updated ->
                                                if (selectedLayer?.isLocked == true) return@Cartoon3DTransformPanel
                                                viewModel.updateSelectedLayer(recordUndo = false) { cur ->
                                                    if (cur.keyframes.isNotEmpty()) {
                                                        cur.withKeyframe(activeLocalMs, updated, cur.actionAt(activeLocalMs))
                                                    } else {
                                                        cur.copy(baseTransform = updated.clamped())
                                                    }
                                                }
                                            },
                                            onResetTransform = {
                                                if (selectedLayer?.isLocked == true) return@Cartoon3DTransformPanel
                                                viewModel.updateSelectedLayer { cur ->
                                                    cur.copy(baseTransform = ThreeDTransform(), keyframes = emptyList())
                                                }
                                            },
                                        )

                                        Cartoon3DStudioTab.ACTIONS -> Cartoon3DActionsPanel(
                                            selectedLayer = selectedLayer,
                                            activeLocalMs = activeLocalMs,
                                            sceneDurationMs = state.sceneDurationMs,
                                            isLooping = state.isLooping,
                                            isReversed = state.isReversed,
                                            hasCopiedKeyframe = state.copiedKeyframe != null,
                                            onToggleLoop = viewModel::toggleLoop,
                                            onToggleReverse = viewModel::toggleReverse,
                                            onSelectAction = { action ->
                                                if (selectedLayer?.isLocked == true) return@Cartoon3DActionsPanel
                                                viewModel.updateSelectedLayer { cur ->
                                                    if (cur.keyframes.isNotEmpty()) {
                                                        cur.withKeyframe(activeLocalMs, currentEvaluatedTransform, action)
                                                    } else {
                                                        cur.copy(action = action)
                                                    }
                                                }
                                            },
                                            onUpdateTiming = { newStart, newDur ->
                                                if (selectedLayer?.isLocked == true) return@Cartoon3DActionsPanel
                                                viewModel.updateSelectedLayer { it.copy(startMs = newStart, durationMs = newDur) }
                                            },
                                            onJumpToKeyframe = { kfTime ->
                                                viewModel.seekTo((selectedLayer?.startMs ?: 0L) + kfTime)
                                            },
                                            onDeleteKeyframe = { kfTime ->
                                                viewModel.updateSelectedLayer { it.withoutKeyframeAt(kfTime) }
                                            },
                                            onDuplicateKeyframe = viewModel::duplicateKeyframe,
                                            onCopyKeyframe = viewModel::copyKeyframeAtPlayhead,
                                            onPasteKeyframe = viewModel::pasteKeyframeAtPlayhead,
                                            onAddKeyframe = viewModel::addKeyframeAtPlayhead,
                                        )

                                        Cartoon3DStudioTab.CAMERA -> Cartoon3DCameraPanel(
                                            sceneConfig = state.sceneConfig,
                                            layers = sortedLayers,
                                            playheadMs = state.playheadMs,
                                            onUpdateConfig = { mut -> viewModel.updateSceneConfig(transform = mut) },
                                            onJumpToTime = viewModel::seekTo,
                                        )

                                        Cartoon3DStudioTab.LIGHTING -> Cartoon3DLightingPanel(
                                            sceneConfig = state.sceneConfig,
                                            onUpdateConfig = { mut -> viewModel.updateSceneConfig(transform = mut) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(14.dp),
        )
    }
}

@Composable
private fun Cartoon3DStudioHeader(
    sceneName: String,
    objectCount: Int,
    sceneDurationMs: Long,
    aspectRatioLabel: String,
    autosaveStatus: String,
    canUndo: Boolean,
    canRedo: Boolean,
    isPreviewExpanded: Boolean,
    isSaving: Boolean,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onTogglePreview: () -> Unit,
    onTimeline: () -> Unit,
    onExport: () -> Unit,
) {
    val subtitle = "${sceneName.ifBlank { "3D Scene 1" }} · $objectCount Obj · ${TimeFormatter.formatDuration(sceneDurationMs)} · $aspectRatioLabel"

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isCompact = maxWidth < 460.dp
        if (isCompact) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("threed_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "3D Cartoon Studio",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = NavySurface,
                                border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("threed_autosave_badge"),
                            ) {
                                Text(
                                    text = autosaveStatus,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StatusEmerald,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = ProGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("threed_undo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Undo 3D edit",
                            tint = if (canUndo) ElectricCyan else TextMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = canRedo,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("threed_redo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = "Redo 3D edit",
                            tint = if (canRedo) ElectricCyan else TextMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Cartoon3DHeaderActions(
                        isPreviewExpanded = isPreviewExpanded,
                        isSaving = isSaving,
                        fillRow = true,
                        onTogglePreview = onTogglePreview,
                        onTimeline = onTimeline,
                        onExport = onExport,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("threed_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "3D Cartoon Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = NavySurface,
                            border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("threed_autosave_badge"),
                        ) {
                            Text(
                                text = autosaveStatus,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusEmerald,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = ProGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("threed_undo_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo 3D edit",
                        tint = if (canUndo) ElectricCyan else TextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("threed_redo_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo 3D edit",
                        tint = if (canRedo) ElectricCyan else TextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Cartoon3DHeaderActions(
                    isPreviewExpanded = isPreviewExpanded,
                    isSaving = isSaving,
                    fillRow = false,
                    onTogglePreview = onTogglePreview,
                    onTimeline = onTimeline,
                    onExport = onExport,
                )
            }
        }
    }
}

@Composable
private fun RowScope.Cartoon3DHeaderActions(
    isPreviewExpanded: Boolean,
    isSaving: Boolean,
    fillRow: Boolean,
    onTogglePreview: () -> Unit,
    onTimeline: () -> Unit,
    onExport: () -> Unit,
) {
    val modBtn = if (fillRow) Modifier.weight(1f).height(40.dp) else Modifier.height(40.dp)

    OutlinedButton(
        onClick = onTogglePreview,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isPreviewExpanded) ProGold else NavyBorder),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        modifier = modBtn.testTag("threed_preview_toggle_button"),
    ) {
        Icon(
            imageVector = if (isPreviewExpanded) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
            contentDescription = "Toggle Preview Mode",
            tint = if (isPreviewExpanded) ProGold else TextSecondary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = if (isPreviewExpanded) "Edit" else "Preview",
            fontSize = 12.sp,
            color = if (isPreviewExpanded) ProGold else TextPrimary,
            maxLines = 1,
        )
    }

    OutlinedButton(
        onClick = onTimeline,
        enabled = !isSaving,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, ElectricBlue),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        modifier = modBtn.testTag("threed_sync_timeline_button"),
    ) {
        Icon(Icons.Rounded.Timeline, contentDescription = null, tint = ElectricBlueBright, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Timeline", fontSize = 12.sp, color = TextPrimary, maxLines = 1)
    }

    Button(
        onClick = onExport,
        enabled = !isSaving,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = modBtn.testTag("threed_export_button"),
    ) {
        if (isSaving) {
            CircularProgressIndicator(strokeWidth = 2.dp, color = NavyVoid, modifier = Modifier.size(15.dp))
        } else {
            Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Export", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
