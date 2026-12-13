package com.example.threed

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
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
    MATERIALS("materials", "Materials", Icons.Rounded.AutoAwesome),
    MODELS("models", "Models", Icons.Rounded.ViewInAr),
    TRANSFORM("transform", "Transform", Icons.Rounded.Tune),
    ACTIONS("actions", "Actions", Icons.Rounded.Animation),
    CAMERA("camera", "Camera", Icons.Rounded.CameraAlt),
    LIGHTING("lighting", "Lighting", Icons.Rounded.LightMode),
}

/**
 * NCC PRO — Professional 3D Cartoon Animation Studio (Phases 1–15).
 *
 * Modular MVVM Compose screen coordinating:
 * - Real-time Android-compatible 3D Viewport (`Cartoon3DViewport` + `Cartoon3DRenderer`)
 * - 7-Track 3D Timeline (`Cartoon3DTimeline`)
 * - Scene Hierarchy & Object Manager (`Cartoon3DObjectManager`)
 * - 3D Character Creator, Expressions, Clothing & Lip-Sync (`Cartoon3DCharacterEditor`)
 * - 3D Scene Builder (`Cartoon3DSceneEditor`)
 * - 3D Materials & Shader Effects: Matte, Glossy, Metallic, Transparent, Cartoon, Toon, Outline,
 *   Soft Shadows, Ambient Occlusion (`Cartoon3DMaterialEditor`)
 * - 3D Animation Engine (`Cartoon3DAnimationEngine`), Camera (`Cartoon3DCameraController`),
 *   Lighting (`Cartoon3DLighting`)
 * - Real MP4 Export with locked 3s `NCC PRO · ARIF SKP` outro saving to `Movies/NCCPRO/3DStudio/`
 *   (`Cartoon3DExporter` + `Cartoon3DExportSheet`)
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
    var renameTargetLayerId by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    // Surface snackbar messages emitted by ViewModel
    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeStatusMessage()
    }

    // Smooth 60fps real-time 3D preview loop with variable playback speed
    LaunchedEffect(state.isPlaying, state.sceneDurationMs, state.playbackSpeed) {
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

    val sortedLayers = state.sortedLayers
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

    // Rename Object Dialog (Phase 7)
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

    // Phase 14 Direct 3D MP4 Export Bottom Sheet
    if (state.showExportSheet) {
        Cartoon3DExportSheet(
            sceneLabel = state.sceneConfig.environmentPreset.label,
            visibleObjectCount = sortedLayers.count { it.isVisible },
            sceneDurationMs = state.sceneDurationMs,
            shaderSummary = Cartoon3DRenderer.describeActiveShaderPipeline(state.sceneConfig.materialEffects),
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
            // 1. Clean, Non-Overlapping Adaptive 3D Cartoon Studio Header
            Cartoon3DStudioHeader(
                objectCount = sortedLayers.size,
                sceneDurationMs = state.sceneDurationMs,
                aspectRatioLabel = state.aspectRatio.label,
                isPreviewExpanded = state.isPreviewExpanded,
                isSaving = state.isSaving,
                onBack = onNavigateBack,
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
                        layers = sortedLayers,
                        selectedLayer = selectedLayer,
                        sceneConfig = state.sceneConfig,
                        playheadMs = state.playheadMs,
                        audioItems = state.audioTrackItems,
                        liveExprState = liveExprState,
                        liveLipState = liveLipState,
                        isExpanded = state.isPreviewExpanded,
                        onOrbitAndZoom = viewModel::applyCameraOrbitZoom,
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
                        onTogglePlay = viewModel::togglePlay,
                        onStop = viewModel::stopPlayback,
                        onSeek = viewModel::seekTo,
                        onStepFrame = viewModel::stepFrames,
                        onCycleSpeed = viewModel::setPlaybackSpeed,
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

            // 3. Scene Hierarchy + 12 Inspector Tabs + Active Inspector Panel
            if (!state.isPreviewExpanded) {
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
                    modifier = Modifier.fillMaxWidth(),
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
                                onUpdateConfig = viewModel::updateSceneConfig,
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
                                    viewModel.updateSelectedLayer { cur ->
                                        cur.copy(
                                            characterConfig = cur.characterConfig.copy(
                                                expressionIntensity = intensity.coerceIn(0f, 1f),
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
                                    viewModel.updateSelectedLayer { cur ->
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
                                    viewModel.updateSelectedLayer { cur ->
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
                                onAddKeyframe = viewModel::addKeyframeAtPlayhead,
                            )

                            Cartoon3DStudioTab.CAMERA -> Cartoon3DCameraPanel(
                                sceneConfig = state.sceneConfig,
                                layers = sortedLayers,
                                playheadMs = state.playheadMs,
                                onUpdateConfig = viewModel::updateSceneConfig,
                                onJumpToTime = viewModel::seekTo,
                            )

                            Cartoon3DStudioTab.LIGHTING -> Cartoon3DLightingPanel(
                                sceneConfig = state.sceneConfig,
                                onUpdateConfig = viewModel::updateSceneConfig,
                            )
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
    objectCount: Int,
    sceneDurationMs: Long,
    aspectRatioLabel: String,
    isPreviewExpanded: Boolean,
    isSaving: Boolean,
    onBack: () -> Unit,
    onTogglePreview: () -> Unit,
    onTimeline: () -> Unit,
    onExport: () -> Unit,
) {
    val subtitle = "$objectCount Object${if (objectCount == 1) "" else "s"} · ${TimeFormatter.formatDuration(sceneDurationMs)} · $aspectRatioLabel"

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isCompact = maxWidth < 430.dp
        if (isCompact) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("threed_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "3D Cartoon Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = ProGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("threed_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "3D Cartoon Studio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = ProGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
