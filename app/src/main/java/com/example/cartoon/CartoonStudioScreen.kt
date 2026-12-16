package com.example.cartoon

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.core.TimeFormatter
import com.example.data.model.StudioFont
import com.example.data.repository.ProjectRepository
import com.example.media.MediaImportManager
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
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private val CapCutCanvasBg = Color(0xFF090B11)
private val CapCutSurfaceDark = Color(0xFF0E1119)
private val CapCutCardDark = Color(0xFF141822)
private val CapCutBorderDark = Color(0xFF23293A)
private val CapCutRoseAccent = Color(0xFFFF3B5C)

private enum class CartoonInspectorTab(val id: String, val label: String, val icon: ImageVector) {
    CHARACTERS("characters", "Characters", Icons.Rounded.Face),
    SCENE("scene", "Scene", Icons.Rounded.Landscape),
    LAYERS("layers", "Layers", Icons.Rounded.Layers),
    PROPS("props", "Props", Icons.Rounded.Star),
    BUBBLES("bubbles", "Bubbles", Icons.Rounded.ChatBubbleOutline),
    AUDIO("audio", "Audio", Icons.Rounded.GraphicEq),
    ANIMATE("animate", "Animate", Icons.Rounded.Animation),
}

/**
 * NCC PRO Cartoon Studio Screen (Phases 1–10):
 * - Phase 1: Clean, non-overlapping header with Cartoon Studio title, live layer/duration/ratio subtitle,
 *   Timeline button, and Export button with proper insets and adaptive alignment.
 * - Phase 2: Full modular Character Creator ([CartoonCharacterEditor]).
 * - Phase 3: Playback-time-driven Lip-Sync & Mouth Animation with multi-viseme shapes & Talking/Silent toggle.
 * - Phase 4: Professional multi-scene editor ([CartoonSceneEditor]) with 10+ backgrounds & image/video import.
 * - Phase 5: 7-type Layers System ([CartoonLayerManager]) with smooth canvas touch gestures.
 * - Phase 6: Speech & Thought Bubbles editor (6+ styles, text, font, font size, text/bg/border colors, transform & animation).
 * - Phase 7: Professional Animation Engine (Idle, Walk, Slide, Bounce, Jump, Wave, Shake + Position/Scale/Rotation/Opacity keyframes & easing).
 * - Phase 8: Professional Multi-Layer Timeline ([CartoonTimeline]) with 6 tracks, scrubbing, frame step, zoom, keyframe markers & trimming.
 * - Phase 9: Unified real-time Compose Canvas preview engine ([CartoonRenderer.drawCartoonFrame]).
 * - Phase 10: Real Media3 MP4 Export Sheet ([CartoonExportSheet]) saving to `Movies/NCCPRO/CartoonStudio` with mandatory 3s NCC PRO · ARIF SKP outro.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CartoonStudioScreen(
    projectId: Long,
    projectRepository: ProjectRepository,
    mediaImportManager: MediaImportManager,
    onNavigateBack: () -> Unit,
    onOpenWorkspace: (Long) -> Unit,
    onOpenExport: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CartoonEditorViewModel = viewModel(
        key = "cartoon_studio_$projectId",
        factory = CartoonEditorViewModel.Factory(
            projectId = projectId,
            projectRepository = projectRepository,
            mediaImportManager = mediaImportManager,
            appContext = LocalContext.current,
        ),
    ),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val recorderState by viewModel.voiceRecorderState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(CartoonInspectorTab.CHARACTERS) }
    var selectedEasing by remember { mutableStateOf(CartoonKeyframeEasing.EASE_IN_OUT) }
    var canvasPxSize by remember { mutableStateOf(IntSize(1, 1)) }

    val activeScene = uiState.activeScene
    val sceneStyle = activeScene.backgroundStyle
    val customBgUri = activeScene.customMediaUri
    val sceneDurationMs = activeScene.durationMs
    val layers = activeScene.layers
    val selectedLayer = uiState.selectedLayer
    val selectedCharacter = uiState.selectedCharacter
    val aspectRatio = uiState.aspectRatio
    val playheadMs = uiState.playheadMs

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackbar()
    }

    // Smooth 60fps real-time Cartoon preview loop driving playback-time lip-sync, presets & keyframes
    LaunchedEffect(uiState.isPlaying, sceneDurationMs) {
        if (!uiState.isPlaying) return@LaunchedEffect
        var lastFrameMs = withFrameMillis { it }
        while (uiState.isPlaying) {
            val nowMs = withFrameMillis { it }
            val delta = (nowMs - lastFrameMs).coerceIn(1L, 80L)
            lastFrameMs = nowMs
            viewModel.advancePlayhead(delta)
        }
    }

    // Zero-permission Android Photo Picker for custom image/video/gallery backgrounds
    val customBgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.importBackgroundUri(uri)
            }
        },
    )

    // System document picker for importing story voiceover / audio tracks
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.importAudioFile(uri)
            }
        },
    )

    val liveLipSyncState = if (selectedCharacter != null) {
        val localMs = (playheadMs - selectedCharacter.startMs).coerceIn(0L, selectedCharacter.durationMs)
        val expr = selectedCharacter.expressionAt(localMs)
        AudioLipSyncEvaluator.evaluateLipSyncState(
            globalTimeMs = playheadMs,
            audioItems = uiState.audioTrackItems,
            lipSyncEnabled = selectedCharacter.audioLipSyncEnabled,
            talkingEnabled = selectedCharacter.talkingEnabled ||
                expr == CartoonExpression.TALKING ||
                selectedCharacter.animationType == CartoonAnimationType.TALK_MOUTH_FLAP,
            mouthFlapEnabled = selectedCharacter.mouthFlapEnabled,
            mouthShapeOverride = selectedCharacter.mouthShapeOverride,
            assignedAudioTrackId = selectedCharacter.assignedAudioTrackId,
        )
    } else {
        AudioLipSyncEvaluator.evaluateLipSyncState(
            globalTimeMs = playheadMs,
            audioItems = uiState.audioTrackItems,
            lipSyncEnabled = true,
            talkingEnabled = false,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CapCutCanvasBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // PHASE 1: Clean, Non-Overlapping Dark CapCut-Style Cartoon Studio Top Header
            CartoonStudioTopHeader(
                layerCount = layers.size,
                durationMs = sceneDurationMs,
                aspectRatioLabel = aspectRatio.label,
                isSaving = uiState.isSaving,
                onNavigateBack = onNavigateBack,
                onTimelineClick = { viewModel.commitSceneToProject(onOpenWorkspace) },
                onExportClick = { viewModel.openExportSheet() },
            )

            // PHASE 9: Real-Time Unified Compose Canvas Cartoon Preview Stage
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CapCutSurfaceDark,
                border = BorderStroke(1.dp, CapCutBorderDark),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .height(242.dp)
                                .aspectRatio(aspectRatio.ratioFloat.coerceIn(0.56f, 1.78f))
                                .clip(RoundedCornerShape(14.dp))
                                .background(NavyDeep)
                                .border(1.5.dp, ElectricBlue.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                                .onSizeChanged { canvasPxSize = it }
                                .pointerInput(layers, playheadMs, canvasPxSize) {
                                     detectTapGestures { tapOffset ->
                                         val w = canvasPxSize.width.coerceAtLeast(1).toFloat()
                                         val h = canvasPxSize.height.coerceAtLeast(1).toFloat()
                                         val tapNormX = tapOffset.x / w
                                         val tapNormY = tapOffset.y / h
                                         val hit = layers
                                             .filter { it.isVisible }
                                             .sortedByDescending { it.zOrder }
                                             .firstOrNull { layer ->
                                                 val evaluated = CartoonAnimationEngine.evaluateLayerWithHierarchy(
                                                     spec = layer,
                                                     allLayers = layers,
                                                     globalTimeMs = playheadMs,
                                                     canvasWidth = w,
                                                     canvasHeight = h,
                                                 )
                                                 if (!evaluated.isActiveAtTime) return@firstOrNull false
                                                 val dist = hypot(evaluated.posX - tapNormX, evaluated.posY - tapNormY)
                                                 dist <= (0.20f * evaluated.scale.coerceIn(0.6f, 1.8f))
                                             }
                                         if (hit != null) {
                                             viewModel.selectLayer(hit.layerId)
                                         }
                                     }
                                 }
                                .pointerInput(uiState.selectedLayerId, selectedLayer?.isLocked, canvasPxSize) {
                                    detectTransformGestures { _, pan, zoom, rotation ->
                                        val sel = selectedLayer ?: return@detectTransformGestures
                                        if (sel.isLocked || !sel.isVisible) return@detectTransformGestures
                                        val w = canvasPxSize.width.coerceAtLeast(1).toFloat()
                                        val h = canvasPxSize.height.coerceAtLeast(1).toFloat()
                                        viewModel.updateSelectedLayer { cur ->
                                            cur.copy(
                                                posX = (cur.posX + pan.x / w).coerceIn(0.05f, 0.95f),
                                                posY = (cur.posY + pan.y / h).coerceIn(0.05f, 0.95f),
                                                scale = (cur.scale * zoom).coerceIn(0.35f, 2.5f),
                                                rotationDeg = ((cur.rotationDeg + rotation) % 360f).coerceIn(-180f, 180f),
                                            )
                                        }
                                    }
                                }
                                .testTag("cartoon_interactive_canvas"),
                        ) {
                            val hasCustomBg = sceneStyle == CartoonBackgroundStyle.CUSTOM_MEDIA && !customBgUri.isNullOrBlank()
                            if (hasCustomBg) {
                                AsyncImage(
                                    model = Uri.parse(customBgUri),
                                    contentDescription = "Cartoon custom background",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawIntoCanvas { composeCanvas ->
                                    CartoonRenderer.drawCartoonFrame(
                                        canvas = composeCanvas.nativeCanvas,
                                        width = size.width,
                                        height = size.height,
                                        backgroundStyle = activeScene.backgroundStyle,
                                        layers = activeScene.layers,
                                        globalTimeMs = playheadMs,
                                        audioItems = uiState.audioTrackItems,
                                        context = context,
                                        selectedLayerId = uiState.selectedLayerId,
                                        showKeyframePath = true,
                                        drawBackground = !hasCustomBg,
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = NavyVoid.copy(alpha = 0.80f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp),
                            ) {
                                Text(
                                    text = if (selectedLayer != null) {
                                        "${activeScene.name} · ${selectedLayer.label}${if (selectedLayer.isLocked) " 🔒" else ""}"
                                    } else {
                                        "${activeScene.name} · Tap a layer"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ProGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    // Quick Multi-Layer Canvas Controls Bar
                    if (selectedLayer != null) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            item("flip_h") {
                                CanvasActionPill(
                                    label = "Flip H",
                                    icon = Icons.Rounded.Flip,
                                    tint = ElectricCyan,
                                    active = selectedLayer.flipHorizontal,
                                    onClick = {
                                        if (!selectedLayer.isLocked) {
                                            viewModel.updateSelectedLayer { it.copy(flipHorizontal = !it.flipHorizontal) }
                                        }
                                    },
                                    tag = "cartoon_action_flip",
                                )
                            }
                            item("flip_v") {
                                CanvasActionPill(
                                    label = "Flip V",
                                    icon = Icons.Rounded.Flip,
                                    tint = ElectricCyan,
                                    active = selectedLayer.flipVertical,
                                    onClick = {
                                        if (!selectedLayer.isLocked) {
                                            viewModel.updateSelectedLayer { it.copy(flipVertical = !it.flipVertical) }
                                        }
                                    },
                                    tag = "cartoon_action_flip_v",
                                )
                            }
                            item("vis") {
                                CanvasActionPill(
                                    label = if (selectedLayer.isVisible) "Hide" else "Show",
                                    icon = if (selectedLayer.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    tint = if (selectedLayer.isVisible) ElectricBlueBright else TextMuted,
                                    active = !selectedLayer.isVisible,
                                    onClick = { viewModel.toggleLayerVisible(selectedLayer.layerId) },
                                    tag = "cartoon_action_visibility",
                                )
                            }
                            item("fwd") {
                                CanvasActionPill(
                                    label = "Forward",
                                    icon = Icons.Rounded.ArrowUpward,
                                    tint = ProGold,
                                    onClick = { viewModel.moveZOrder(selectedLayer.layerId, +1) },
                                    tag = "cartoon_action_z_forward",
                                )
                            }
                            item("back") {
                                CanvasActionPill(
                                    label = "Backward",
                                    icon = Icons.Rounded.ArrowDownward,
                                    tint = ProGold,
                                    onClick = { viewModel.moveZOrder(selectedLayer.layerId, -1) },
                                    tag = "cartoon_action_z_backward",
                                )
                            }
                            item("dup") {
                                CanvasActionPill(
                                    label = "Duplicate",
                                    icon = Icons.Rounded.ContentCopy,
                                    tint = ElectricBlueBright,
                                    onClick = { viewModel.duplicateLayer(selectedLayer.layerId) },
                                    tag = "cartoon_action_duplicate",
                                )
                            }
                            item("lock") {
                                CanvasActionPill(
                                    label = if (selectedLayer.isLocked) "Unlock" else "Lock",
                                    icon = if (selectedLayer.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    tint = if (selectedLayer.isLocked) StatusCrimson else TextSecondary,
                                    active = selectedLayer.isLocked,
                                    onClick = { viewModel.toggleLayerLock(selectedLayer.layerId) },
                                    tag = "cartoon_action_lock",
                                )
                            }
                            item("kf") {
                                CanvasActionPill(
                                    label = "+ Keyframe",
                                    icon = Icons.Rounded.AutoAwesome,
                                    tint = ElectricCyan,
                                    onClick = { viewModel.recordMotionKeyframeAtPlayhead(selectedEasing) },
                                    tag = "cartoon_action_add_keyframe",
                                )
                            }
                            item("del") {
                                CanvasActionPill(
                                    label = "Delete",
                                    icon = Icons.Rounded.DeleteOutline,
                                    tint = StatusCrimson,
                                    onClick = { viewModel.deleteLayer(selectedLayer.layerId) },
                                    tag = "cartoon_action_delete",
                                )
                            }
                            if (uiState.canUndo) {
                                item("undo") {
                                    CanvasActionPill(
                                        label = "Undo",
                                        icon = Icons.AutoMirrored.Rounded.Undo,
                                        tint = ProGold,
                                        onClick = viewModel::undo,
                                        tag = "cartoon_action_undo",
                                    )
                                }
                            }
                            if (uiState.canRedo) {
                                item("redo") {
                                    CanvasActionPill(
                                        label = "Redo",
                                        icon = Icons.AutoMirrored.Rounded.Redo,
                                        tint = ElectricCyan,
                                        onClick = viewModel::redo,
                                        tag = "cartoon_action_redo",
                                    )
                                }
                            }
                        }
                    } else if (uiState.canUndo || uiState.canRedo) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (uiState.canUndo) {
                                CanvasActionPill(
                                    label = "Undo",
                                    icon = Icons.AutoMirrored.Rounded.Undo,
                                    tint = ProGold,
                                    onClick = viewModel::undo,
                                    tag = "cartoon_action_undo",
                                )
                            }
                            if (uiState.canRedo) {
                                CanvasActionPill(
                                    label = "Redo",
                                    icon = Icons.AutoMirrored.Rounded.Redo,
                                    tint = ElectricCyan,
                                    onClick = viewModel::redo,
                                    tag = "cartoon_action_redo",
                                )
                            }
                        }
                    }

                    // 1-Tap Action (Idle, Walk, Run, Pace/Roam, Sit, Sleep, Talk, Laugh, Cry, Wave), Vehicle Seating & Scale Bar
                    if (selectedLayer != null) {
                        val vehiclesInScene = layers.filter {
                            it.layerType == CartoonLayerType.CHARACTER && it.actorKind.isVehicle
                        }
                        CartoonQuickActionBar(
                            selectedLayer = selectedLayer,
                            onSelectAction = viewModel::applyQuickAction,
                            onSelectExpression = viewModel::applyQuickExpression,
                            onScaleChange = { newScale ->
                                viewModel.updateSelectedLayer { it.copy(scale = newScale.coerceIn(0.35f, 2.5f)) }
                            },
                            vehiclesInScene = vehiclesInScene,
                            onQuickBoardVehicle = viewModel::quickBoardVehicle,
                            onBoardActor = viewModel::boardVehicle,
                            onExitVehicle = viewModel::exitVehicle,
                        )
                    }
                }
            }

            // PHASE 8: Professional Multi-Layer Timeline synchronized live with Canvas Preview
            CartoonTimeline(
                scene = activeScene,
                selectedLayerId = uiState.selectedLayerId,
                audioTrackItems = uiState.audioTrackItems,
                playheadMs = playheadMs,
                isPlaying = uiState.isPlaying,
                timelineZoom = uiState.timelineZoom,
                fps = uiState.exportConfig.fps,
                onTogglePlayPause = viewModel::togglePlayPause,
                onSeekTo = viewModel::seekTo,
                onStepFrame = { delta -> viewModel.stepFrame(delta, uiState.exportConfig.fps) },
                onZoomBy = viewModel::zoomTimelineBy,
                onSelectLayer = viewModel::selectLayer,
                onRecordKeyframe = { viewModel.recordMotionKeyframeAtPlayhead(selectedEasing) },
                onTrimStart = viewModel::trimLayerStart,
                onTrimEnd = viewModel::trimLayerEnd,
                onMoveClip = viewModel::moveLayerTiming,
                onDuplicateClip = viewModel::duplicateLayer,
                onDeleteClip = viewModel::deleteLayer,
                onSplitClip = viewModel::splitSelectedLayerAtPlayhead,
            )

            // Inspector Category Tabs
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cartoon_tabs_row"),
            ) {
                items(CartoonInspectorTab.entries, key = { it.id }) { tab ->
                    val selected = activeTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { activeTab = tab },
                        leadingIcon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(tab.label, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CapCutCardDark,
                            labelColor = TextSecondary,
                            iconColor = TextSecondary,
                            selectedContainerColor = ElectricBlueContainer,
                            selectedLabelColor = ProGold,
                            selectedLeadingIconColor = ProGold,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = CapCutBorderDark,
                            selectedBorderColor = ProGold,
                        ),
                        modifier = Modifier.testTag("cartoon_tab_${tab.id}"),
                    )
                }
            }

            // Active Modular Inspector Panel
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CapCutSurfaceDark,
                border = BorderStroke(1.dp, CapCutBorderDark),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (activeTab) {
                        CartoonInspectorTab.CHARACTERS -> {
                            CartoonReadyMadeLibrarySection(
                                onAddActor = viewModel::addReadyMadeActor,
                            )
                            CartoonCharacterEditor(
                                characters = layers.filter { it.layerType == CartoonLayerType.CHARACTER },
                                selectedCharacter = selectedCharacter,
                                playheadMs = playheadMs,
                                audioTrackCount = uiState.audioTrackItems.size,
                                liveLipSyncState = liveLipSyncState,
                                onSelectCharacter = viewModel::selectLayer,
                                onAddCharacter = { style ->
                                    viewModel.addLayer(
                                        CartoonLayerSpec(
                                            layerId = "char_${System.nanoTime()}",
                                            layerType = CartoonLayerType.CHARACTER,
                                            label = style.label,
                                            startMs = 0L,
                                            durationMs = sceneDurationMs,
                                            posX = (0.28f + (layers.size % 3) * 0.22f).coerceIn(0.2f, 0.8f),
                                            posY = 0.66f,
                                            scale = 1.0f,
                                            characterStyle = style,
                                            skinColorArgb = style.defaultSkinArgb,
                                            shirtColorArgb = style.defaultShirtArgb,
                                            hairColorArgb = style.defaultHairArgb,
                                            pantsColorArgb = style.defaultPantsArgb,
                                            baseExpression = CartoonExpression.HAPPY,
                                            animationType = CartoonAnimationType.IDLE_BREATHING,
                                        )
                                    )
                                },
                                onDuplicateCharacter = viewModel::duplicateLayer,
                                onDeleteCharacter = viewModel::deleteLayer,
                                onUpdateCharacter = viewModel::updateSelectedLayer,
                                onBoardVehicle = viewModel::boardVehicle,
                                onExitVehicle = viewModel::exitVehicle,
                                onQuickBoardVehicle = viewModel::quickBoardVehicle,
                            )
                        }

                        CartoonInspectorTab.SCENE -> {
                            CartoonStoryTemplatesStrip(
                                onApplyTemplate = viewModel::applyStoryTemplate,
                            )
                            CartoonSceneEditor(
                                scenes = uiState.scenes,
                                activeSceneIndex = uiState.activeSceneIndex,
                                selectedBackground = sceneStyle,
                                sceneDurationMs = sceneDurationMs,
                                hasCustomMedia = !customBgUri.isNullOrBlank(),
                                isVideoBackground = activeScene.isVideoBackground,
                                onSwitchScene = viewModel::switchScene,
                                onCreateScene = viewModel::createScene,
                                onRenameScene = viewModel::renameScene,
                                onDuplicateScene = viewModel::duplicateScene,
                                onDeleteScene = viewModel::deleteScene,
                                onSelectBuiltIn = viewModel::selectBuiltInBackground,
                                onImportBackgroundImage = {
                                    customBgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                onImportBackgroundVideo = {
                                    customBgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                },
                                onImportGalleryMedia = {
                                    customBgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                },
                                onSelectDuration = viewModel::selectSceneDuration,
                            )
                        }

                        CartoonInspectorTab.LAYERS -> CartoonLayerManager(
                            layers = layers,
                            selectedLayerId = uiState.selectedLayerId,
                            onSelect = viewModel::selectLayer,
                            onAddLayerOfType = viewModel::addLayerByType,
                            onMoveZ = viewModel::moveZOrder,
                            onToggleVisible = viewModel::toggleLayerVisible,
                            onToggleLock = viewModel::toggleLayerLock,
                            onRenameLayer = viewModel::renameLayer,
                            onDuplicate = viewModel::duplicateLayer,
                            onDelete = viewModel::deleteLayer,
                            onUpdateSelectedLayer = viewModel::updateSelectedLayer,
                        )

                        CartoonInspectorTab.PROPS -> PropsQuickPanel(
                            selectedCharacter = selectedCharacter,
                            selectedPropLayer = selectedLayer?.takeIf { it.layerType == CartoonLayerType.PROP },
                            onToggleAttachProp = { prop ->
                                viewModel.updateSelectedLayer { cur ->
                                    val next = if (prop in cur.attachedProps) cur.attachedProps - prop else cur.attachedProps + prop
                                    cur.copy(attachedProps = next)
                                }
                            },
                            onAddStandaloneProp = viewModel::addStoryPropLayer,
                            onUpdatePropAccent = { argb -> viewModel.updateSelectedLayer { it.copy(propAccentArgb = argb) } },
                            onDeleteSelectedProp = { id -> viewModel.deleteLayer(id) },
                        )

                        CartoonInspectorTab.BUBBLES -> BubblesQuickPanel(
                            selectedBubble = selectedLayer?.takeIf {
                                it.layerType == CartoonLayerType.SPEECH_BUBBLE || it.layerType == CartoonLayerType.TEXT
                            },
                            onAddBubble = viewModel::addBubbleLayer,
                            onUpdateBubble = viewModel::updateSelectedLayer,
                        )

                        CartoonInspectorTab.AUDIO -> CartoonAudioVoiceoverPanel(
                            audioTrackItems = uiState.audioTrackItems,
                            recorderState = recorderState,
                            onStartRecording = viewModel::startVoiceRecording,
                            onStopAndSaveRecording = viewModel::stopAndSaveVoiceover,
                            onCancelRecording = viewModel::cancelVoiceRecording,
                            onImportAudioClick = { audioPicker.launch(arrayOf("audio/*")) },
                            onAddStudioSfx = viewModel::addStudioSfx,
                            onToggleMute = viewModel::toggleMuteAudioTrackItem,
                            onUpdateVolume = viewModel::updateAudioTrackVolume,
                            onDeleteAudio = viewModel::deleteAudioTrackItem,
                            characters = layers.filter { it.layerType == CartoonLayerType.CHARACTER },
                            onAssignAudioToCharacter = viewModel::assignAudioToLayer,
                            onGenerateTextToAudio = viewModel::generateTextToAudio,
                        )

                        CartoonInspectorTab.ANIMATE -> AnimateQuickPanel(
                            selectedLayer = selectedLayer,
                            playheadMs = playheadMs,
                            sceneDurationMs = sceneDurationMs,
                            selectedEasing = selectedEasing,
                            onSelectEasing = { selectedEasing = it },
                            onUpdateLayer = viewModel::updateSelectedLayer,
                            onRecordKeyframe = { viewModel.recordMotionKeyframeAtPlayhead(selectedEasing) },
                            onDeleteKeyframe = viewModel::deleteMotionKeyframeAtPlayhead,
                            onClearKeyframes = viewModel::clearMotionKeyframes,
                            onJumpPrevKeyframe = viewModel::jumpToPreviousKeyframe,
                            onJumpNextKeyframe = viewModel::jumpToNextKeyframe,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // PHASE 10: Cartoon Studio MP4 Export Bottom Sheet
        if (uiState.showExportSheet) {
            CartoonExportSheet(
                scene = activeScene,
                exportConfig = uiState.exportConfig,
                exportState = uiState.exportState,
                onSelectAspectRatio = viewModel::updateExportAspectRatio,
                onSelectResolution = viewModel::updateExportResolution,
                onSelectFps = viewModel::updateExportFps,
                onStartExport = viewModel::startMp4Export,
                onCancelExport = viewModel::cancelExport,
                onOpenFullExportStudio = {
                    viewModel.closeExportSheet()
                    viewModel.commitSceneToProject(onOpenExport)
                },
                onDismiss = viewModel::closeExportSheet,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 60.dp, start = 14.dp, end = 14.dp),
        )
    }
}

/**
 * PHASE 1: Clean, non-overlapping Cartoon Studio Top Header.
 * Displays Back button, "Cartoon Studio", dynamic "X Layers · MM:SS · Ratio" subtitle,
 * "Timeline" button, and "Export" button with zero overlapping badges or squished typography.
 */
@Composable
private fun CartoonStudioTopHeader(
    layerCount: Int,
    durationMs: Long,
    aspectRatioLabel: String,
    isSaving: Boolean,
    onNavigateBack: () -> Unit,
    onTimelineClick: () -> Unit,
    onExportClick: () -> Unit,
) {
    val subtitle = "$layerCount ${if (layerCount == 1) "Layer" else "Layers"} · ${TimeFormatter.formatDuration(durationMs)} · $aspectRatioLabel"

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cartoon_studio_header"),
    ) {
        val compactHeader = maxWidth < 370.dp
        if (compactHeader) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HeaderBackButton(onNavigateBack)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cartoon Studio",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("cartoon_header_subtitle"),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HeaderTimelineButton(
                        enabled = !isSaving,
                        onClick = onTimelineClick,
                        modifier = Modifier.weight(1f),
                    )
                    HeaderExportButton(
                        isSaving = isSaving,
                        onClick = onExportClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeaderBackButton(onNavigateBack)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cartoon Studio",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("cartoon_header_subtitle"),
                    )
                }
                HeaderTimelineButton(enabled = !isSaving, onClick = onTimelineClick)
                HeaderExportButton(isSaving = isSaving, onClick = onExportClick)
            }
        }
    }
}

@Composable
private fun HeaderBackButton(onNavigateBack: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorderSubtle),
    ) {
        IconButton(
            onClick = onNavigateBack,
            modifier = Modifier
                .size(44.dp)
                .testTag("cartoon_back_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = TextPrimary,
            )
        }
    }
}

@Composable
private fun HeaderTimelineButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
        modifier = modifier
            .height(40.dp)
            .testTag("cartoon_sync_timeline_button"),
    ) {
        Icon(Icons.Rounded.Timeline, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Timeline", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun HeaderExportButton(
    isSaving: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = !isSaving,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = CapCutRoseAccent, contentColor = Color.White),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
        modifier = modifier
            .height(40.dp)
            .testTag("cartoon_export_mp4_button"),
    ) {
        if (isSaving) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
        } else {
            Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Export", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun CanvasActionPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    tag: String,
    active: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) ElectricBlueContainer else NavyCard,
        border = BorderStroke(1.dp, if (active) tint else NavyBorderSubtle),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(15.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PropsQuickPanel(
    selectedCharacter: CartoonLayerSpec?,
    selectedPropLayer: CartoonLayerSpec?,
    onToggleAttachProp: (CartoonPropType) -> Unit,
    onAddStandaloneProp: (CartoonPropType) -> Unit,
    onUpdatePropAccent: (Long) -> Unit,
    onDeleteSelectedProp: (String) -> Unit,
) {
    Text("Story Overlays & Screen Graphics", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CartoonPropType.storyOverlayProps.forEach { prop ->
            OutlinedButton(
                onClick = { onAddStandaloneProp(prop) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(prop.defaultAccentArgb).copy(alpha = 0.7f)),
                modifier = Modifier.testTag("cartoon_add_prop_${prop.id}"),
            ) {
                Text("+ ${prop.label}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    Text("Attach Accessories to Character", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    if (selectedCharacter != null) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CartoonPropType.characterWearableProps.forEach { prop ->
                val attached = prop in selectedCharacter.attachedProps
                FilterChip(
                    selected = attached,
                    onClick = { onToggleAttachProp(prop) },
                    label = { Text(prop.label) },
                    colors = cartoonChipColors(),
                    border = cartoonChipBorder(attached),
                    modifier = Modifier.testTag("cartoon_attach_prop_${prop.id}"),
                )
            }
        }
    } else {
        Text("Select a character to attach wearable accessories directly to it.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }

    Text("Add Character Prop Layer", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CartoonPropType.characterWearableProps.forEach { prop ->
            OutlinedButton(
                onClick = { onAddStandaloneProp(prop) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.testTag("cartoon_add_prop_${prop.id}"),
            ) {
                Text("+ ${prop.label}", color = TextPrimary, fontSize = 12.sp)
            }
        }
    }

    if (selectedPropLayer != null) {
        CartoonColorSwatchRow(
            title = "Selected Overlay / Prop Accent Color",
            swatches = CartoonPalettes.shirtSwatches,
            selectedArgb = selectedPropLayer.propAccentArgb,
            tagPrefix = "cartoon_prop_accent",
            onSelect = onUpdatePropAccent,
        )
        OutlinedButton(
            onClick = { onDeleteSelectedProp(selectedPropLayer.layerId) },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, StatusCrimson),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("cartoon_delete_selected_prop_button"),
        ) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = StatusCrimson, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Delete ${selectedPropLayer.label}", color = StatusCrimson, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * PHASE 6: Full Speech & Thought Bubbles Studio Editor.
 * Supports Speech Bubble, Thought Bubble, Comic Dialogue, Rounded Bubble, Rectangular Bubble,
 * Custom Text Bubble, and Comic Title — with full editing of text, font, font size, text color,
 * bubble background, border color, position, rotation, scale, and animation preset.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BubblesQuickPanel(
    selectedBubble: CartoonLayerSpec?,
    onAddBubble: (CartoonBubbleStyle) -> Unit,
    onUpdateBubble: ((CartoonLayerSpec) -> CartoonLayerSpec) -> Unit,
) {
    Text("Add Speech & Thought Bubbles", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CartoonBubbleStyle.entries.forEach { style ->
            OutlinedButton(
                onClick = { onAddBubble(style) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.testTag("cartoon_add_bubble_${style.id}"),
            ) {
                Text("+ ${style.label}", color = TextPrimary, fontSize = 12.sp)
            }
        }
    }

    if (selectedBubble == null) {
        Text(
            text = "Add or tap a speech/thought bubble on stage or timeline to customize its text, font, colors, transform, and animation.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        return
    }

    // Switch bubble style directly on selected bubble
    if (selectedBubble.layerType == CartoonLayerType.SPEECH_BUBBLE) {
        Text("Bubble Style", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CartoonBubbleStyle.entries.forEach { style ->
                val selected = selectedBubble.bubbleStyle == style
                FilterChip(
                    selected = selected,
                    onClick = { onUpdateBubble { it.copy(bubbleStyle = style, label = style.label) } },
                    label = { Text(style.label, fontSize = 11.sp) },
                    colors = cartoonChipColors(),
                    border = cartoonChipBorder(selected),
                    modifier = Modifier.testTag("cartoon_bubble_style_${style.id}"),
                )
            }
        }
    }

    OutlinedTextField(
        value = selectedBubble.bubbleText,
        onValueChange = { txt -> onUpdateBubble { it.copy(bubbleText = txt) } },
        label = { Text("Bubble Dialogue / Custom Text") },
        maxLines = 3,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ProGold,
            unfocusedBorderColor = NavyBorder,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cartoon_bubble_text_input"),
    )

    // Font Family Selector (Bundled StudioFont TTFs)
    Text("Font Family", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StudioFont.entries.forEach { font ->
            val selected = selectedBubble.bubbleFontId == font.id
            FilterChip(
                selected = selected,
                onClick = { onUpdateBubble { it.copy(bubbleFontId = font.id) } },
                label = { Text(font.displayName, fontSize = 11.sp) },
                colors = cartoonChipColors(),
                border = cartoonChipBorder(selected),
                modifier = Modifier.testTag("cartoon_bubble_font_${font.id}"),
            )
        }
    }

    // Font Size Slider
    Text(
        text = "Font Size: ${selectedBubble.bubbleFontSizeSp.roundToInt()} sp",
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
    )
    Slider(
        value = selectedBubble.bubbleFontSizeSp,
        onValueChange = { sp -> onUpdateBubble { it.copy(bubbleFontSizeSp = sp.coerceIn(10f, 48f)) } },
        valueRange = 10f..48f,
        colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricBlueBright, inactiveTrackColor = NavyBorder),
        modifier = Modifier.testTag("cartoon_bubble_font_size_slider"),
    )

    // Text Color, Bubble Fill & Border Color Swatches
    CartoonColorSwatchRow(
        title = "Text Color",
        swatches = CartoonPalettes.bubbleTextSwatches,
        selectedArgb = selectedBubble.bubbleTextArgb,
        tagPrefix = "cartoon_bubble_text_color",
        onSelect = { argb -> onUpdateBubble { it.copy(bubbleTextArgb = argb) } },
    )
    CartoonColorSwatchRow(
        title = "Bubble Background Color",
        swatches = CartoonPalettes.bubbleBgSwatches,
        selectedArgb = selectedBubble.bubbleBgArgb,
        tagPrefix = "cartoon_bubble_bg",
        onSelect = { argb -> onUpdateBubble { it.copy(bubbleBgArgb = argb) } },
    )
    CartoonColorSwatchRow(
        title = "Border Color",
        swatches = CartoonPalettes.bubbleBorderSwatches,
        selectedArgb = selectedBubble.bubbleBorderArgb,
        tagPrefix = "cartoon_bubble_border",
        onSelect = { argb -> onUpdateBubble { it.copy(bubbleBorderArgb = argb) } },
    )

    // Position X/Y, Scale & Rotation Sliders
    Text(
        text = "Position X: ${(selectedBubble.posX * 100).roundToInt()}%  ·  Y: ${(selectedBubble.posY * 100).roundToInt()}%",
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = selectedBubble.posX,
            onValueChange = { x -> onUpdateBubble { it.copy(posX = x.coerceIn(0.08f, 0.92f)) } },
            valueRange = 0.08f..0.92f,
            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricBlueBright, inactiveTrackColor = NavyBorder),
            modifier = Modifier.weight(1f),
        )
        Slider(
            value = selectedBubble.posY,
            onValueChange = { y -> onUpdateBubble { it.copy(posY = y.coerceIn(0.08f, 0.92f)) } },
            valueRange = 0.08f..0.92f,
            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricBlueBright, inactiveTrackColor = NavyBorder),
            modifier = Modifier.weight(1f),
        )
    }

    Text(
        text = "Scale: ${(selectedBubble.scale * 100).roundToInt()}%  ·  Rotation: ${selectedBubble.rotationDeg.roundToInt()}°",
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = selectedBubble.scale,
            onValueChange = { s -> onUpdateBubble { it.copy(scale = s.coerceIn(0.4f, 2.2f)) } },
            valueRange = 0.4f..2.2f,
            colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricBlueBright, inactiveTrackColor = NavyBorder),
            modifier = Modifier.weight(1f),
        )
        Slider(
            value = selectedBubble.rotationDeg,
            onValueChange = { r -> onUpdateBubble { it.copy(rotationDeg = r.coerceIn(-45f, 45f)) } },
            valueRange = -45f..45f,
            colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricBlueBright, inactiveTrackColor = NavyBorder),
            modifier = Modifier.weight(1f),
        )
    }

    // Bubble Animation Preset
    Text("Bubble Animation", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            CartoonAnimationType.POP_IN_SLIDE_OUT,
            CartoonAnimationType.BOUNCE,
            CartoonAnimationType.SLIDE,
            CartoonAnimationType.SHAKE_REACTION,
            CartoonAnimationType.IDLE_BREATHING,
        ).forEach { anim ->
            val selected = selectedBubble.animationType == anim
            FilterChip(
                selected = selected,
                onClick = { onUpdateBubble { it.copy(animationType = anim) } },
                label = { Text(anim.label, fontSize = 11.sp) },
                colors = cartoonChipColors(),
                border = cartoonChipBorder(selected),
                modifier = Modifier.testTag("cartoon_bubble_anim_${anim.id}"),
            )
        }
    }
}

/**
 * PHASE 7: Professional Animation Engine & Keyframe Inspector.
 * Independent presets per layer (Idle, Walk, Slide, Bounce, Jump, Wave, Shake, Talk Flap, Pop-In/Out),
 * Start/End/Duration controls, Opacity, Keyframe Easing, and Position/Scale/Rotation/Opacity keyframe navigation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnimateQuickPanel(
    selectedLayer: CartoonLayerSpec?,
    playheadMs: Long,
    sceneDurationMs: Long,
    selectedEasing: CartoonKeyframeEasing,
    onSelectEasing: (CartoonKeyframeEasing) -> Unit,
    onUpdateLayer: ((CartoonLayerSpec) -> CartoonLayerSpec) -> Unit,
    onRecordKeyframe: () -> Unit,
    onDeleteKeyframe: () -> Unit,
    onClearKeyframes: () -> Unit,
    onJumpPrevKeyframe: () -> Unit,
    onJumpNextKeyframe: () -> Unit,
) {
    if (selectedLayer == null) {
        Text(
            text = "Select a layer on stage or timeline to configure animation presets, timing, opacity, and keyframes.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        return
    }

    Text("Animation Preset · ${selectedLayer.label}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CartoonAnimationType.entries.forEach { anim ->
            val selected = selectedLayer.animationType == anim
            FilterChip(
                selected = selected,
                onClick = { onUpdateLayer { it.copy(animationType = anim) } },
                label = { Text(anim.label, fontSize = 12.sp) },
                colors = cartoonChipColors(),
                border = cartoonChipBorder(selected),
                modifier = Modifier.testTag("cartoon_anim_${anim.id}"),
            )
        }
    }

    // Opacity Control (keyframeable!)
    Text(
        text = "Opacity: ${(selectedLayer.opacity * 100).roundToInt()}%",
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
    )
    Slider(
        value = selectedLayer.opacity,
        onValueChange = { alpha -> onUpdateLayer { it.copy(opacity = alpha.coerceIn(0f, 1f)) } },
        valueRange = 0f..1f,
        colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricCyan, inactiveTrackColor = NavyBorder),
        modifier = Modifier.testTag("cartoon_anim_opacity_slider"),
    )

    // Keyframe Easing Curve Selector
    Text("Keyframe Interpolation Easing", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CartoonKeyframeEasing.entries.forEach { ease ->
            val selected = selectedEasing == ease
            FilterChip(
                selected = selected,
                onClick = { onSelectEasing(ease) },
                label = { Text(ease.label, fontSize = 11.sp) },
                colors = cartoonChipColors(),
                border = cartoonChipBorder(selected),
                modifier = Modifier.testTag("cartoon_easing_${ease.id}"),
            )
        }
    }

    // Keyframe Add / Prev / Next / Delete / Clear Controls
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(
            onClick = onRecordKeyframe,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("cartoon_record_motion_kf_button"),
        ) {
            Text("+ Keyframe (${selectedLayer.motionKeyframes.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        IconButton(
            onClick = onJumpPrevKeyframe,
            enabled = selectedLayer.motionKeyframes.isNotEmpty(),
            modifier = Modifier
                .size(38.dp)
                .testTag("cartoon_kf_prev_button"),
        ) {
            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous keyframe", tint = ElectricCyan)
        }
        IconButton(
            onClick = onJumpNextKeyframe,
            enabled = selectedLayer.motionKeyframes.isNotEmpty(),
            modifier = Modifier
                .size(38.dp)
                .testTag("cartoon_kf_next_button"),
        ) {
            Icon(Icons.Rounded.SkipNext, contentDescription = "Next keyframe", tint = ElectricCyan)
        }
        if (selectedLayer.motionKeyframes.isNotEmpty()) {
            OutlinedButton(
                onClick = onDeleteKeyframe,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ProGold),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.testTag("cartoon_kf_delete_button"),
            ) {
                Text("Del", color = ProGold, fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = onClearKeyframes,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StatusCrimson),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.testTag("cartoon_kf_clear_button"),
            ) {
                Text("Clear", color = StatusCrimson, fontSize = 11.sp)
            }
        }
    }

    // Start Time, End Time & Duration Controls
    Text(
        text = "Start: ${TimeFormatter.formatDuration(selectedLayer.startMs)}  ·  End: ${TimeFormatter.formatDuration(selectedLayer.endMs)}  ·  Duration: ${TimeFormatter.formatDuration(selectedLayer.durationMs)}",
        style = MaterialTheme.typography.labelSmall,
        color = ElectricCyan,
    )
    Slider(
        value = selectedLayer.startMs.toFloat(),
        onValueChange = { start ->
            val clampedStart = start.roundToLong().coerceIn(0L, (sceneDurationMs - 400L).coerceAtLeast(0L))
            onUpdateLayer { cur ->
                val maxDur = (sceneDurationMs - clampedStart).coerceAtLeast(400L)
                cur.copy(startMs = clampedStart, durationMs = cur.durationMs.coerceAtMost(maxDur))
            }
        },
        valueRange = 0f..(sceneDurationMs - 400L).coerceAtLeast(400L).toFloat(),
        colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricBlueBright, inactiveTrackColor = NavyBorder),
        modifier = Modifier.testTag("cartoon_anim_start_slider"),
    )
    val maxDuration = (sceneDurationMs - selectedLayer.startMs).coerceAtLeast(400L)
    Slider(
        value = selectedLayer.durationMs.toFloat().coerceIn(400f, maxDuration.toFloat()),
        onValueChange = { dur ->
            val clampedDur = dur.roundToLong().coerceIn(400L, maxDuration)
            onUpdateLayer { cur -> cur.copy(durationMs = clampedDur) }
        },
        valueRange = 400f..maxDuration.coerceAtLeast(500L).toFloat(),
        colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ProGold, inactiveTrackColor = NavyBorder),
        modifier = Modifier.testTag("cartoon_anim_duration_slider"),
    )
}
