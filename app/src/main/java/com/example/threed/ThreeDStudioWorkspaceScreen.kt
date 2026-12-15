package com.example.threed

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.ProjectEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.ProjectType
import com.example.data.repository.ProjectRepository
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NccProTheme
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

/**
 * Unified 3D Animation Studio Hub Screen inside NCC PRO.
 *
 * Manages seamless switching between:
 * 1. CapCut/Blender-style 3D Studio Home Dashboard ([ThreeDStudioHomeDashboard])
 * 2. Responsive 3D Workspace ([ThreeDStudioWorkspaceScreen]) with all 11 core sections
 */
@Composable
fun ThreeDStudioHubScreen(
    projectRepository: ProjectRepository,
    initialProjectId: Long? = null,
    startOnDashboard: Boolean = true,
    onExitStudio: () -> Unit,
    onOpenFullExport: (Long) -> Unit,
    onOpenAiStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val recentProjects by projectRepository.recentProjects.collectAsStateWithLifecycle(initialValue = emptyList())
    val allProjects by projectRepository.allProjects.collectAsStateWithLifecycle(initialValue = emptyList())

    var activeProjectId by remember(initialProjectId) { mutableStateOf(initialProjectId) }
    var showHomeDashboard by remember(initialProjectId, startOnDashboard) {
        mutableStateOf(startOnDashboard || initialProjectId == null)
    }
    var activeSection by remember { mutableStateOf(ThreeDStudioSection.MODELING) }
    var pendingTemplate by remember { mutableStateOf<ThreeDProjectTemplate?>(null) }
    var pendingImportUri by remember { mutableStateOf<android.net.Uri?>(null) }

    // SAF picker when launching Import 3D directly from Home Dashboard
    val homeGltfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                pendingImportUri = uri
                val existingId = activeProjectId ?: recentProjects.firstOrNull()?.id
                if (existingId != null) {
                    activeProjectId = existingId
                    activeSection = ThreeDStudioSection.MODELING
                    showHomeDashboard = false
                } else {
                    scope.launch {
                        val createdId = projectRepository.createProject(
                            title = "Imported 3D Mesh",
                            projectType = ProjectType.VIDEO,
                            aspectRatio = AspectRatioPreset.RATIO_9_16,
                            targetFps = 30,
                            targetResolution = "1080p",
                            workflowPreset = "3D Studio",
                        )
                        activeProjectId = createdId
                        activeSection = ThreeDStudioSection.MODELING
                        showHomeDashboard = false
                    }
                }
            }
        },
    )

    val createAndOpenProject: (ThreeDStudioSection, ThreeDProjectTemplate?) -> Unit = { targetSection, template ->
        scope.launch {
            val createdId = projectRepository.createProject(
                title = template?.title ?: "3D Animation Scene",
                projectType = ProjectType.VIDEO,
                aspectRatio = template?.aspectRatio ?: AspectRatioPreset.RATIO_9_16,
                targetFps = template?.defaultFps ?: 30,
                targetResolution = template?.defaultResolution?.shortLabel ?: "1080p",
                workflowPreset = "3D Studio",
            )
            pendingTemplate = template
            activeProjectId = createdId
            activeSection = if (targetSection == ThreeDStudioSection.HOME) ThreeDStudioSection.MODELING else targetSection
            showHomeDashboard = false
        }
    }

    // Back handling: Workspace -> Home Dashboard -> Exit to NCC PRO
    BackHandler(enabled = !showHomeDashboard) {
        if (startOnDashboard) {
            showHomeDashboard = true
        } else {
            onExitStudio()
        }
    }

    // Enforce modern dark CapCut-style palette throughout 3D Animation Studio
    NccProTheme(themeMode = AppThemeMode.DARK_NAVY) {
        if (showHomeDashboard || activeProjectId == null) {
            ThreeDStudioHomeDashboard(
                recentProjects = recentProjects,
                allProjects = allProjects,
                onExitToNccPro = onExitStudio,
                onCreateNewProject = createAndOpenProject,
                onOpenProject = { projId, targetSection ->
                    activeProjectId = projId
                    activeSection = if (targetSection == ThreeDStudioSection.HOME) ThreeDStudioSection.MODELING else targetSection
                    showHomeDashboard = false
                },
                onImportThreeDModel = { homeGltfPicker.launch(arrayOf("*/*")) },
                onOpenAiStudioHub = onOpenAiStudio,
                modifier = modifier,
            )
        } else {
            val currentProjId = activeProjectId ?: return@NccProTheme
            ThreeDStudioWorkspaceScreen(
                projectId = currentProjId,
                projectRepository = projectRepository,
                allProjects = allProjects,
                activeSection = activeSection,
                pendingTemplate = pendingTemplate,
                pendingImportUri = pendingImportUri,
                onConsumePendingTemplate = { pendingTemplate = null },
                onConsumePendingImport = { pendingImportUri = null },
                onSelectSection = { section ->
                    if (section == ThreeDStudioSection.HOME) {
                        showHomeDashboard = true
                    } else {
                        activeSection = section
                    }
                },
                onNavigateToDashboard = {
                    if (startOnDashboard) showHomeDashboard = true else onExitStudio()
                },
                onCreateNewProject = { createAndOpenProject(ThreeDStudioSection.NEW_PROJECT, null) },
                onSwitchProject = { targetId ->
                    activeProjectId = targetId
                },
                onOpenFullExport = { onOpenFullExport(currentProjId) },
                onOpenAiStudioHub = onOpenAiStudio,
                modifier = modifier,
            )
        }
    }
}

/**
 * Responsive CapCut/Blender-Style 3D Animation Workspace.
 *
 * Adapts cleanly to portrait and landscape / tablet widths via [BoxWithConstraints]:
 * - Top Bar: Home/Back, Undo/Redo, Project Name (tap to rename), Save, PRO badge, Settings, Export, Full Screen
 * - 11 Core Section Tabs bar (`Home`, `New Project`, `3D Modeling`, `Character Studio`,
 *   `Animation Timeline`, `Rigging Studio`, `Materials`, `Lighting`, `VFX Studio`, `AI 3D Studio`, `Render & Export`)
 * - Left Tool Rail (quick vertical tool switcher)
 * - Center 3D Viewport with live XYZ Axis Gizmo, Perspective/Ortho, Grid & Bones toggles
 * - Right (Landscape) or Bottom Collapsible (Portrait) Inspector & Scene Hierarchy Panel
 * - Bottom Multi-Track Animation Timeline
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDStudioWorkspaceScreen(
    projectId: Long,
    projectRepository: ProjectRepository,
    allProjects: List<ProjectEntity>,
    activeSection: ThreeDStudioSection,
    pendingTemplate: ThreeDProjectTemplate?,
    pendingImportUri: android.net.Uri?,
    onConsumePendingTemplate: () -> Unit,
    onConsumePendingImport: () -> Unit,
    onSelectSection: (ThreeDStudioSection) -> Unit,
    onNavigateToDashboard: () -> Unit,
    onCreateNewProject: () -> Unit,
    onSwitchProject: (Long) -> Unit,
    onOpenFullExport: () -> Unit,
    onOpenAiStudioHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val viewModel: Cartoon3DViewModel = viewModel(
        key = "threed_workspace_$projectId",
        factory = Cartoon3DViewModel.Factory(
            appContext = context.applicationContext,
            projectId = projectId,
            projectRepository = projectRepository,
        ),
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var isFullScreen by remember { mutableStateOf(false) }
    var showMoreToolsSheet by remember { mutableStateOf(false) }
    var showRenameProjectDialog by remember { mutableStateOf(false) }
    var renameProjectDraft by remember { mutableStateOf("") }
    var renameLayerId by remember { mutableStateOf<String?>(null) }
    var renameLayerDraft by remember { mutableStateOf("") }
    var timelineSubTab by remember { mutableStateOf("actions") }
    var modelingSubTab by remember { mutableStateOf("mesh") }
    var materialsSubTab by remember { mutableStateOf("p2_mat") }
    var lightingSubTab by remember { mutableStateOf("p2_light") }
    var vfxSubTab by remember { mutableStateOf("p2_vfx") }
    var renderExportSubTab by remember { mutableStateOf("render_export") }
    var aiPromptDraft by remember { mutableStateOf("Futuristic electric blue and gold cartoon space rocket") }
    var aiPickedImageUri by remember { mutableStateOf<Uri?>(null) }

    val activeCapCutTool = remember(activeSection, timelineSubTab, lightingSubTab, showMoreToolsSheet) {
        if (showMoreToolsSheet) {
            ThreeDCapCutTool.MORE
        } else {
            when (activeSection) {
                ThreeDStudioSection.CHARACTER -> ThreeDCapCutTool.CHARACTER
                ThreeDStudioSection.MODELING -> ThreeDCapCutTool.OBJECTS
                ThreeDStudioSection.TIMELINE -> when (timelineSubTab) {
                    "camera" -> ThreeDCapCutTool.CAMERA
                    "audio" -> ThreeDCapCutTool.AUDIO
                    else -> ThreeDCapCutTool.ANIMATION
                }
                ThreeDStudioSection.LIGHTING -> if (lightingSubTab == "world") {
                    ThreeDCapCutTool.SCENE
                } else {
                    ThreeDCapCutTool.LIGHTING
                }
                ThreeDStudioSection.MATERIALS -> ThreeDCapCutTool.MATERIALS
                ThreeDStudioSection.VFX -> ThreeDCapCutTool.VFX
                else -> ThreeDCapCutTool.MORE
            }
        }
    }

    // Apply pending template once layers have loaded
    LaunchedEffect(pendingTemplate, state.layers.isNotEmpty()) {
        if (pendingTemplate != null && state.layers.isNotEmpty()) {
            viewModel.applyProjectTemplate(pendingTemplate)
            onConsumePendingTemplate()
        }
    }

    // Apply pending GLB import once project is ready
    LaunchedEffect(pendingImportUri, state.layers.isNotEmpty()) {
        if (pendingImportUri != null && state.layers.isNotEmpty()) {
            viewModel.importGltfModel(pendingImportUri)
            onConsumePendingImport()
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeStatusMessage()
    }

    // 60 FPS real-time playback loop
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

    // SAF Pickers
    val bgImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) viewModel.importBackgroundImage(uri) },
    )
    val gltfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.importGltfModel(uri) },
    )
    val projectJsonPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.importProjectBundleJson(uri) },
    )
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.importAudioFile(uri) },
    )
    val aiRefImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) aiPickedImageUri = uri },
    )

    val selectedLayer = state.selectedLayer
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

    // Rename Project Dialog
    if (showRenameProjectDialog) {
        AlertDialog(
            onDismissRequest = { showRenameProjectDialog = false },
            containerColor = NavySurface,
            title = { Text("Rename 3D Project", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameProjectDraft,
                    onValueChange = { renameProjectDraft = it.take(40) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ProGold,
                        unfocusedBorderColor = NavyBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameScene(renameProjectDraft)
                    showRenameProjectDialog = false
                }) { Text("Save", color = ProGold, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameProjectDialog = false }) { Text("Cancel", color = TextSecondary) }
            },
        )
    }

    // Rename Layer Dialog
    if (renameLayerId != null) {
        Cartoon3DRenameObjectDialog(
            draft = renameLayerDraft,
            onDraftChange = { renameLayerDraft = it },
            onConfirm = {
                val id = renameLayerId
                if (id != null) viewModel.renameLayer(id, renameLayerDraft)
                renameLayerId = null
            },
            onDismiss = { renameLayerId = null },
        )
    }

    // Export Modal Bottom Sheet (triggered from Top Bar Export button)
    if (state.showExportSheet) {
        Cartoon3DExportSheet(
            sceneLabel = state.sceneConfig.sceneName,
            visibleObjectCount = state.viewportVisibleLayers.count { it.isVisible },
            sceneDurationMs = state.sceneDurationMs,
            shaderSummary = state.sceneConfig.materialEffects.summaryLabel(),
            exportConfig = state.exportConfig,
            exportState = state.exportState,
            onSelectAspectRatio = { r -> viewModel.updateProjectSpecs(aspectRatio = r) },
            onSelectResolution = { res -> viewModel.updateProjectSpecs(resolution = res) },
            onSelectFps = { fps -> viewModel.updateProjectSpecs(fps = fps) },
            onStartExport = { viewModel.startDirectExport() },
            onCancelExport = { viewModel.cancelDirectExport() },
            onOpenFullExportStudio = {
                viewModel.dismissExportSheet()
                onOpenFullExport()
            },
            onDismiss = { viewModel.dismissExportSheet() },
        )
    }

    // Reusable Inspector Panel Content for all 11 Core Sections
    val inspectorContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("threed_workspace_inspector_panel"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Scene Hierarchy Bar (always accessible in Inspector)
            Cartoon3DSceneHierarchyBar(
                layers = state.sortedLayers,
                selectedLayerId = state.selectedLayerId,
                onSelectLayer = { viewModel.selectLayer(it) },
                onAddCharacter = { viewModel.addArchetypeCharacter(ThreeDCharacterArchetype.CARTOON) },
                onDuplicateSelected = { selectedLayer?.let { viewModel.duplicateLayer(it) } },
                onToggleVisibility = { viewModel.toggleLayerVisibility(it) },
                onToggleLock = { viewModel.toggleLayerLock(it) },
                onRequestRename = { layer ->
                    renameLayerId = layer.layerId
                    renameLayerDraft = layer.label
                },
                onDeleteLayer = { viewModel.deleteLayer(it) },
            )

            // Active Section Body
            when (activeSection) {
                ThreeDStudioSection.HOME, ThreeDStudioSection.NEW_PROJECT -> {
                    ThreeDStudioProjectSetupPanel(
                        projectTitle = state.sceneConfig.sceneName,
                        autosaveStatus = state.autosaveStatus,
                        sceneConfig = state.sceneConfig,
                        sceneDurationMs = state.sceneDurationMs,
                        exportConfig = state.exportConfig,
                        allProjects = allProjects,
                        onNewProject = onCreateNewProject,
                        onOpenExistingProject = onSwitchProject,
                        onSaveProject = { viewModel.saveProjectNow() },
                        onImportProjectJson = { projectJsonPicker.launch(arrayOf("application/json", "*/*")) },
                        onExportProjectJson = {
                            viewModel.exportProjectBundleJson { file ->
                                runCatching {
                                    val shareUri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file,
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_STREAM, shareUri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share NCC PRO 3D Project"))
                                }
                            }
                        },
                        onApplyTemplate = { viewModel.applyProjectTemplate(it) },
                        onUpdateSceneConfig = { viewModel.updateSceneConfig(transform = it) },
                        onSelectDurationMs = { viewModel.selectSceneDuration(it) },
                        onUpdateProjectSpecs = { r, res, fps -> viewModel.updateProjectSpecs(r, res, fps) },
                        onImportBackgroundImage = {
                            bgImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onImportGltfModel = { gltfPicker.launch(arrayOf("*/*")) },
                    )
                }

                ThreeDStudioSection.MODELING -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip(
                                label = "Primitives & Mesh (20)",
                                selected = modelingSubTab == "mesh",
                                testTag = "threed_modeling_sub_mesh",
                                onClick = { modelingSubTab = "mesh" },
                            )
                            StudioFilterChip(
                                label = "3D Editing & Transform (15)",
                                selected = modelingSubTab == "editing",
                                testTag = "threed_modeling_sub_editing",
                                onClick = { modelingSubTab = "editing" },
                            )
                            StudioFilterChip(
                                label = "Pro Tools (15)",
                                selected = modelingSubTab == "pro",
                                testTag = "threed_modeling_sub_pro",
                                onClick = { modelingSubTab = "pro" },
                            )
                        }
                        when (modelingSubTab) {
                            "mesh" -> {
                                ThreeDModelingPanel(
                                    selectedLayer = selectedLayer,
                                    onAddPrimitive = { viewModel.addMeshPrimitive(it) },
                                    onImportCustomMesh = { gltfPicker.launch(arrayOf("*/*")) },
                                    onApplyMeshOperation = { op, recUndo, fn -> viewModel.applyMeshOperation(op, recUndo, fn) },
                                    onResetMeshModifiers = { viewModel.resetSelectedMeshModifiers() },
                                )
                            }
                            "pro" -> {
                                ThreeDPart3ProToolsPanel(
                                    sceneConfig = state.sceneConfig,
                                    selectedLayer = selectedLayer,
                                    onUpdateProPipeline = { rec, fn -> viewModel.updateProPipeline(rec, fn) },
                                    onUpdateSceneConfig = { fn -> viewModel.updateSceneConfig(transform = fn) },
                                    onApplySculptBrush = { b, s -> viewModel.applySculptBrushToSelected(b, s) },
                                    onApplyRetopology = { r -> viewModel.applyRetopologyToSelected(r) },
                                    onApplyUvUnwrap = { m -> viewModel.applyUvUnwrapToSelected(m) },
                                    onAddPrimitive = { viewModel.addMeshPrimitive(it) },
                                    onAddObject = { viewModel.addThreeDObject(it) },
                                    onAddCharacter = { arch, sp -> viewModel.addArchetypeCharacter(arch, sp) },
                                    onApplyActionPreset = { act -> viewModel.updateSelectedLayer { cur -> cur.copy(action = act) } },
                                    onEnqueueRenderJob = { viewModel.enqueueRenderJob(it) },
                                    onRunNextRenderJob = { viewModel.runNextRenderQueueJob() },
                                    onRemoveRenderJob = { viewModel.removeRenderQueueItem(it) },
                                    onClearRenderQueue = { viewModel.clearRenderQueue() },
                                )
                            }
                            else -> {
                                ThreeDPart2EditingTransformPanel(
                                    layers = state.sortedLayers,
                                    selectedLayer = selectedLayer,
                                    onUpdateTransform = { fn ->
                                        viewModel.updateSelectedLayer(recordUndo = false) { cur ->
                                            if (cur.isLocked) cur else cur.copy(baseTransform = fn(cur.baseTransform).clamped())
                                        }
                                    },
                                    onNudgeTransform = { dx, dy, dz, rx, ry, rz, ds ->
                                        viewModel.nudgeSelectedTransform(dx, dy, dz, rx, ry, rz, ds)
                                    },
                                    onDuplicateSelected = { selectedLayer?.let { viewModel.duplicateLayer(it) } },
                                    onDeleteSelected = { selectedLayer?.let { viewModel.deleteLayer(it.layerId) } },
                                    onAlignSelected = { viewModel.alignSelectedLayer(it) },
                                    onGroupSelected = { viewModel.groupSelectedLayer(it) },
                                    onParentSelected = { viewModel.parentSelectedLayerTo(it) },
                                    onUpdateHierarchyMeta = { rec, fn -> viewModel.updateSelectedHierarchyMeta(rec, fn) },
                                    onToggleLockSelected = { selectedLayer?.let { viewModel.toggleLayerLock(it.layerId) } },
                                    onToggleVisibilitySelected = { selectedLayer?.let { viewModel.toggleLayerVisibility(it.layerId) } },
                                )
                            }
                        }
                    }
                }

                ThreeDStudioSection.CHARACTER -> {
                    ThreeDCharacterStudioPanel(
                        selectedLayer = selectedLayer,
                        onAddArchetypeCharacter = { arch, species -> viewModel.addArchetypeCharacter(arch, species) },
                        onSwitchArchetype = { arch, species -> viewModel.updateSelectedCharacterArchetype(arch, species) },
                        onSelectCartoonStyle = { style ->
                            viewModel.updateSelectedLayer { cur ->
                                cur.copy(
                                    modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                                    characterConfig = cur.characterConfig.withStylePreset(style).copy(
                                        archetype = ThreeDCharacterArchetype.CARTOON,
                                    ),
                                )
                            }
                        },
                        onUpdateCharacterConfig = { fn ->
                            viewModel.updateSelectedLayer(recordUndo = false) { cur ->
                                cur.copy(characterConfig = fn(cur.characterConfig))
                            }
                        },
                    )
                }

                ThreeDStudioSection.TIMELINE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "actions" to "Motion & Anim (18)",
                                "camera" to "Camera Studio (10)",
                                "audio" to "Audio & Lip-Sync",
                            ).forEach { (id, lbl) ->
                                StudioFilterChip(
                                    label = lbl,
                                    selected = timelineSubTab == id,
                                    testTag = "threed_timeline_sub_$id",
                                    onClick = { timelineSubTab = id },
                                )
                            }
                        }
                        when (timelineSubTab) {
                            "actions" -> {
                                ThreeDPart2AnimationToolsPanel(
                                    layers = state.sortedLayers,
                                    selectedLayer = selectedLayer,
                                    sceneConfig = state.sceneConfig,
                                    sceneDurationMs = state.sceneDurationMs,
                                    playheadMs = state.playheadMs,
                                    isPlaying = state.isPlaying,
                                    isLooping = state.isLooping,
                                    playbackSpeed = state.playbackSpeed,
                                    timelineZoom = state.timelineZoom,
                                    canUndo = state.canUndo,
                                    canRedo = state.canRedo,
                                    hasCopiedKeyframe = state.copiedKeyframe != null,
                                    onSplitSelectedClip = { viewModel.splitSelectedLayerAtPlayhead() },
                                    onDuplicateSelectedClip = { selectedLayer?.let { viewModel.duplicateLayer(it) } },
                                    onDeleteSelectedClip = { selectedLayer?.let { viewModel.deleteLayer(it.layerId) } },
                                    onAddKeyframe = { viewModel.addKeyframeAtPlayhead() },
                                    onCopyKeyframe = { viewModel.copyKeyframeAtPlayhead() },
                                    onPasteKeyframe = { viewModel.pasteKeyframeAtPlayhead() },
                                    onUndo = { viewModel.undo() },
                                    onRedo = { viewModel.redo() },
                                    onSetTimelineZoom = { viewModel.setTimelineZoom(it) },
                                    onSelectActionPreset = { act -> viewModel.updateSelectedLayer { cur -> cur.copy(action = act) } },
                                    onUpdateFacialExpression = { expr, inten ->
                                        viewModel.updateSelectedLayer(recordUndo = false) { cur ->
                                            cur.copy(
                                                characterConfig = cur.characterConfig.copy(
                                                    expression = expr,
                                                    expressionIntensity = inten,
                                                ),
                                            )
                                        }
                                    },
                                    onUpdateLipSync = { fn ->
                                        viewModel.updateSelectedLayer(recordUndo = false) { cur ->
                                            cur.copy(characterConfig = cur.characterConfig.copy(lipSync = fn(cur.characterConfig.lipSync)))
                                        }
                                    },
                                    onUpdateAnimationEngine = { rec, fn -> viewModel.updateAnimationEngine(rec, fn) },
                                    onApplyPosePreset = { viewModel.applyPosePreset(it) },
                                    onRetargetFromLayer = { viewModel.retargetAnimationFromLayer(it) },
                                    onAddNlaStrip = { viewModel.addNlaStrip(it) },
                                    onDeleteNlaStrip = { viewModel.deleteNlaStrip(it) },
                                    onSeekTo = { viewModel.seekTo(it) },
                                    onTogglePlay = { viewModel.togglePlay() },
                                    onStop = { viewModel.stopPlayback() },
                                    onStepFrame = { viewModel.stepFrames(it) },
                                    onSetSpeed = { viewModel.setPlaybackSpeed(it) },
                                    onToggleLoop = { viewModel.toggleLoop() },
                                )
                            }
                            "camera" -> {
                                ThreeDPart2CameraStudioPanel(
                                    sceneConfig = state.sceneConfig,
                                    layers = state.sortedLayers,
                                    playheadMs = state.playheadMs,
                                    onAddCamera = { viewModel.addCameraRig() },
                                    onSelectCamera = { viewModel.selectCameraRig(it) },
                                    onDeleteCamera = { viewModel.deleteCameraRig(it) },
                                    onUpdateActiveCamera = { rec, fn -> viewModel.updateActiveCameraRig(rec, fn) },
                                    onUpdateSceneConfig = { viewModel.updateSceneConfig(transform = it) },
                                    onResetCamera = { viewModel.resetCamera() },
                                    onJumpToTime = { viewModel.seekTo(it) },
                                )
                            }
                            else -> {
                                Cartoon3DAudioPanel(
                                    audioItems = state.audioTrackItems,
                                    selectedAudioCategory = state.selectedAudioCategory,
                                    selectedLayer = selectedLayer,
                                    sceneDurationMs = state.sceneDurationMs,
                                    onSelectAudioCategory = { viewModel.setAudioCategory(it) },
                                    onImportAudio = { audioPicker.launch(arrayOf("audio/*")) },
                                    onAddStudioSfx = { viewModel.addStudioSoundEffect(it) },
                                    onUpdateAudioSettings = { id, vol, mute -> viewModel.updateAudioClipSettings(id, vol, mute) },
                                    onUpdateAudioTiming = { id, st, dur -> viewModel.updateAudioClipTiming(id, st, dur) },
                                    onDeleteAudio = { viewModel.deleteAudioClip(it) },
                                    onUpdateLipSync = { fn ->
                                        viewModel.updateSelectedLayer(recordUndo = false) { cur ->
                                            cur.copy(characterConfig = cur.characterConfig.copy(lipSync = fn(cur.characterConfig.lipSync)))
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                ThreeDStudioSection.RIGGING -> {
                    ThreeDRiggingStudioPanel(
                        selectedLayer = selectedLayer,
                        onAddSkeleton = { viewModel.addSkeletonToSelected() },
                        onAddChildBone = { viewModel.addChildBoneToSelected(it) },
                        onAutoRig = { viewModel.autoRigSelectedLayer() },
                        onToggleSkinBinding = { viewModel.toggleSkinBindingSelected() },
                        onUpdateRig = { recUndo, fn -> viewModel.updateSelectedRig(recUndo, fn) },
                        onUpdateFacialRig = { jaw, brow, smile, blink ->
                            viewModel.updateFacialRigWeights(jaw, brow, smile, blink)
                        },
                    )
                }

                ThreeDStudioSection.MATERIALS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip(
                                label = "Material & Texture (12)",
                                selected = materialsSubTab == "p2_mat",
                                testTag = "threed_mat_sub_p2",
                                onClick = { materialsSubTab = "p2_mat" },
                            )
                            StudioFilterChip(
                                label = "Stage Shader FX",
                                selected = materialsSubTab == "classic",
                                testTag = "threed_mat_sub_classic",
                                onClick = { materialsSubTab = "classic" },
                            )
                        }
                        if (materialsSubTab == "p2_mat") {
                            ThreeDPart2MaterialStudioPanel(
                                sceneConfig = state.sceneConfig,
                                selectedLayer = selectedLayer,
                                onUpdateMaterialEffects = { viewModel.updateMaterialEffects(it) },
                                onUpdateSelectedLayerMaterialType = { mat ->
                                    viewModel.updateSelectedLayer { cur -> cur.copy(materialOverride = mat) }
                                },
                                onUpdateSelectedSurfaceMaterial = { rec, fn -> viewModel.updateSelectedSurfaceMaterial(rec, fn) },
                                onApplyPbrPreset = { viewModel.applyPbrPresetToSelected(it) },
                                onPaintTextureStroke = { viewModel.paintTextureStrokeSelected(it) },
                                onUpdateSelectedPrimaryColor = { viewModel.updateSelectedLayerPrimaryColor(it) },
                            )
                        } else {
                            Cartoon3DMaterialEditorPanel(
                                sceneConfig = state.sceneConfig,
                                selectedLayer = selectedLayer,
                                onUpdateMaterialEffects = { viewModel.updateMaterialEffects(it) },
                                onUpdateSelectedLayerMaterial = { mat ->
                                    viewModel.updateSelectedLayer { cur -> cur.copy(materialOverride = mat) }
                                },
                                onUpdateSelectedLayerOpacity = { alpha ->
                                    viewModel.updateSelectedLayer(recordUndo = false) { cur ->
                                        cur.copy(opacity = alpha.coerceIn(0.15f, 1f))
                                    }
                                },
                            )
                        }
                    }
                }

                ThreeDStudioSection.LIGHTING -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip(
                                label = "Lighting Studio (10)",
                                selected = lightingSubTab == "p2_light",
                                testTag = "threed_light_sub_p2",
                                onClick = { lightingSubTab = "p2_light" },
                            )
                            StudioFilterChip(
                                label = "World Builder (10)",
                                selected = lightingSubTab == "world",
                                testTag = "threed_light_sub_world",
                                onClick = { lightingSubTab = "world" },
                            )
                        }
                        if (lightingSubTab == "p2_light") {
                            ThreeDPart2LightingStudioPanel(
                                sceneConfig = state.sceneConfig,
                                onUpdateSceneConfig = { viewModel.updateSceneConfig(transform = it) },
                                onUpdateAdvancedLighting = { rec, fn -> viewModel.updateAdvancedLighting(rec, fn) },
                            )
                        } else {
                            ThreeDPart2WorldStudioPanel(
                                sceneConfig = state.sceneConfig,
                                onUpdateWorldConfig = { rec, fn -> viewModel.updateWorldConfig(rec, fn) },
                                onResetWorldConfig = { viewModel.resetWorldConfig() },
                                onUpdateSceneConfig = { viewModel.updateSceneConfig(transform = it) },
                            )
                        }
                    }
                }

                ThreeDStudioSection.VFX -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip(
                                label = "VFX & Physics (13)",
                                selected = vfxSubTab == "p2_vfx",
                                testTag = "threed_vfx_sub_p2",
                                onClick = { vfxSubTab = "p2_vfx" },
                            )
                            StudioFilterChip(
                                label = "World Builder (10)",
                                selected = vfxSubTab == "world",
                                testTag = "threed_vfx_sub_world",
                                onClick = { vfxSubTab = "world" },
                            )
                            StudioFilterChip(
                                label = "Post FX & Chroma",
                                selected = vfxSubTab == "post",
                                testTag = "threed_vfx_sub_post",
                                onClick = { vfxSubTab = "post" },
                            )
                        }
                        when (vfxSubTab) {
                            "p2_vfx" -> {
                                ThreeDPart2VfxPhysicsPanel(
                                    sceneConfig = state.sceneConfig,
                                    onUpdateVfxPhysics = { rec, fn -> viewModel.updateVfxPhysics(rec, fn) },
                                    onTriggerExplosion = { viewModel.triggerExplosionAtPlayhead() },
                                )
                            }
                            "world" -> {
                                ThreeDPart2WorldStudioPanel(
                                    sceneConfig = state.sceneConfig,
                                    onUpdateWorldConfig = { rec, fn -> viewModel.updateWorldConfig(rec, fn) },
                                    onResetWorldConfig = { viewModel.resetWorldConfig() },
                                    onUpdateSceneConfig = { viewModel.updateSceneConfig(transform = it) },
                                )
                            }
                            else -> {
                                ThreeDVfxStudioSectionPanel(
                                    sceneConfig = state.sceneConfig,
                                    onUpdateMaterialEffects = { viewModel.updateMaterialEffects(it) },
                                    onUpdateSceneConfig = { viewModel.updateSceneConfig(transform = it) },
                                )
                            }
                        }
                    }
                }

                ThreeDStudioSection.AI_3D -> {
                    ThreeDPart3AiStudioPanel(
                        aiState = state.aiUiState,
                        promptDraft = aiPromptDraft,
                        pickedImageUri = aiPickedImageUri,
                        onPromptChange = { aiPromptDraft = it },
                        onPickReferenceImage = {
                            aiRefImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onRunAiTool = { tool, prompt, uri ->
                            viewModel.runAi3DTool(tool, prompt, uri)
                        },
                        onOpenNccAiHub = onOpenAiStudioHub,
                    )
                }

                ThreeDStudioSection.RENDER_EXPORT -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip(
                                label = "Render & Export (20)",
                                selected = renderExportSubTab == "render_export",
                                testTag = "threed_render_sub_main",
                                onClick = { renderExportSubTab = "render_export" },
                            )
                            StudioFilterChip(
                                label = "Pro Studio Tools (15)",
                                selected = renderExportSubTab == "pro_tools",
                                testTag = "threed_render_sub_pro",
                                onClick = { renderExportSubTab = "pro_tools" },
                            )
                        }
                        if (renderExportSubTab == "render_export") {
                            ThreeDPart3RenderExportPanel(
                                sceneConfig = state.sceneConfig,
                                sceneDurationMs = state.sceneDurationMs,
                                exportConfig = state.exportConfig,
                                videoExportState = state.exportState,
                                assetExportState = state.assetExportState,
                                onUpdateRenderConfig = { rec, fn -> viewModel.updateRenderConfig(rec, fn) },
                                onSelectAspectRatio = { r -> viewModel.updateProjectSpecs(aspectRatio = r) },
                                onSelectResolution = { res -> viewModel.updateProjectSpecs(resolution = res) },
                                onSelectFps = { fps -> viewModel.updateProjectSpecs(fps = fps) },
                                onExportFormat = { fmt -> viewModel.exportMultiFormatAsset(fmt) },
                                onCancelVideoExport = { viewModel.cancelDirectExport() },
                                onEnqueueRenderJob = { fmt -> viewModel.enqueueRenderJob(fmt) },
                                onResetAssetExport = { viewModel.resetAssetExportState() },
                                onOpenFullExportStudio = onOpenFullExport,
                            )
                        } else {
                            ThreeDPart3ProToolsPanel(
                                sceneConfig = state.sceneConfig,
                                selectedLayer = selectedLayer,
                                onUpdateProPipeline = { rec, fn -> viewModel.updateProPipeline(rec, fn) },
                                onUpdateSceneConfig = { fn -> viewModel.updateSceneConfig(transform = fn) },
                                onApplySculptBrush = { b, s -> viewModel.applySculptBrushToSelected(b, s) },
                                onApplyRetopology = { r -> viewModel.applyRetopologyToSelected(r) },
                                onApplyUvUnwrap = { m -> viewModel.applyUvUnwrapToSelected(m) },
                                onAddPrimitive = { viewModel.addMeshPrimitive(it) },
                                onAddObject = { viewModel.addThreeDObject(it) },
                                onAddCharacter = { arch, sp -> viewModel.addArchetypeCharacter(arch, sp) },
                                onApplyActionPreset = { act -> viewModel.updateSelectedLayer { cur -> cur.copy(action = act) } },
                                onEnqueueRenderJob = { viewModel.enqueueRenderJob(it) },
                                onRunNextRenderJob = { viewModel.runNextRenderQueueJob() },
                                onRemoveRenderJob = { viewModel.removeRenderQueueItem(it) },
                                onClearRenderQueue = { viewModel.clearRenderQueue() },
                            )
                        }
                    }
                }
            }
        }
    }

    // Dark CapCut "More" Pro Tools Modal Sheet
    if (showMoreToolsSheet) {
        ThreeDCapCutMoreSheet(
            autosaveStatus = state.autosaveStatus,
            onDismiss = { showMoreToolsSheet = false },
            onOpenRigging = { onSelectSection(ThreeDStudioSection.RIGGING) },
            onOpenAiStudio = { onSelectSection(ThreeDStudioSection.AI_3D) },
            onOpenRenderExport = {
                renderExportSubTab = "render_export"
                onSelectSection(ThreeDStudioSection.RENDER_EXPORT)
            },
            onOpenProTools = {
                renderExportSubTab = "pro_tools"
                onSelectSection(ThreeDStudioSection.RENDER_EXPORT)
            },
            onSaveProject = { viewModel.saveProjectNow() },
            onOpenSettings = { onSelectSection(ThreeDStudioSection.NEW_PROJECT) },
            onImportModel = { gltfPicker.launch(arrayOf("*/*")) },
            onOpenDashboard = onNavigateToDashboard,
        )
    }

    val handleCapCutBottomTool: (ThreeDCapCutTool) -> Unit = { tool ->
        when (tool) {
            ThreeDCapCutTool.CHARACTER -> onSelectSection(ThreeDStudioSection.CHARACTER)
            ThreeDCapCutTool.ANIMATION -> {
                timelineSubTab = "actions"
                onSelectSection(ThreeDStudioSection.TIMELINE)
            }
            ThreeDCapCutTool.SCENE -> {
                lightingSubTab = "world"
                onSelectSection(ThreeDStudioSection.LIGHTING)
            }
            ThreeDCapCutTool.OBJECTS -> {
                modelingSubTab = "mesh"
                onSelectSection(ThreeDStudioSection.MODELING)
            }
            ThreeDCapCutTool.CAMERA -> {
                timelineSubTab = "camera"
                onSelectSection(ThreeDStudioSection.TIMELINE)
            }
            ThreeDCapCutTool.LIGHTING -> {
                lightingSubTab = "p2_light"
                onSelectSection(ThreeDStudioSection.LIGHTING)
            }
            ThreeDCapCutTool.MATERIALS -> {
                materialsSubTab = "p2_mat"
                onSelectSection(ThreeDStudioSection.MATERIALS)
            }
            ThreeDCapCutTool.VFX -> {
                vfxSubTab = "p2_vfx"
                onSelectSection(ThreeDStudioSection.VFX)
            }
            ThreeDCapCutTool.KEYFRAME -> {
                viewModel.addKeyframeAtPlayhead()
                timelineSubTab = "actions"
                onSelectSection(ThreeDStudioSection.TIMELINE)
            }
            ThreeDCapCutTool.AUDIO -> {
                timelineSubTab = "audio"
                onSelectSection(ThreeDStudioSection.TIMELINE)
            }
            ThreeDCapCutTool.MORE -> {
                showMoreToolsSheet = true
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ThreeDCapCutCanvasBg)
            .testTag("threed_workspace_screen"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. COMPACT DARK CAPCUT TOP BAR: Back · NCC PRO · 3D Animation Studio · Resolution/FPS · Export
            ThreeDCapCutTopBar(
                projectTitle = state.sceneConfig.sceneName.ifBlank { state.project?.title ?: "3D Scene" },
                autosaveStatus = state.autosaveStatus,
                exportConfig = state.exportConfig,
                onNavigateBack = onNavigateToDashboard,
                onRenameProject = {
                    renameProjectDraft = state.sceneConfig.sceneName
                    showRenameProjectDialog = true
                },
                onSelectResolution = { res -> viewModel.updateProjectSpecs(resolution = res) },
                onSelectFps = { fps -> viewModel.updateProjectSpecs(fps = fps) },
                onSelectAspectRatio = { ratio -> viewModel.updateProjectSpecs(aspectRatio = ratio) },
                onOpenExport = { viewModel.openExportSheet() },
            )

            // 2. RESPONSIVE MAIN 3D WORKSPACE BODY (Portrait vs Landscape / Tablet)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val isWide = maxWidth >= 640.dp

                if (isFullScreen) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        WorkspaceViewportWithGizmoControls(
                            state = state,
                            selectedLayer = selectedLayer,
                            liveExprState = liveExprState,
                            liveLipState = liveLipState,
                            isFullScreen = true,
                            viewModel = viewModel,
                            onToggleFullScreen = { isFullScreen = false },
                            modifier = Modifier.weight(1f),
                        )
                        ThreeDCapCutPlaybackBar(
                            playheadMs = state.playheadMs,
                            sceneDurationMs = state.sceneDurationMs,
                            isPlaying = state.isPlaying,
                            canUndo = state.canUndo,
                            canRedo = state.canRedo,
                            onToggleFullscreen = { isFullScreen = false },
                            onTogglePlay = { viewModel.togglePlay() },
                            onStepFrame = { viewModel.stepFrames(it) },
                            onUndo = { viewModel.undo() },
                            onRedo = { viewModel.redo() },
                            onAddKeyframe = { viewModel.addKeyframeAtPlayhead() },
                        )
                    }
                } else if (isWide) {
                    // LANDSCAPE / TABLET: Left Tool Rail | Center 3D Viewport + Playback + Timeline | Right Inspector
                    Row(modifier = Modifier.fillMaxSize()) {
                        LeftStudioToolRail(
                            activeSection = activeSection,
                            onSelectSection = onSelectSection,
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(start = 6.dp, top = 6.dp, bottom = 6.dp),
                        )
                        Column(
                            modifier = Modifier
                                .weight(1.15f)
                                .fillMaxHeight()
                                .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            WorkspaceViewportWithGizmoControls(
                                state = state,
                                selectedLayer = selectedLayer,
                                liveExprState = liveExprState,
                                liveLipState = liveLipState,
                                isFullScreen = false,
                                viewModel = viewModel,
                                onToggleFullScreen = { isFullScreen = true },
                                modifier = Modifier.weight(1f),
                            )
                            ThreeDCapCutPlaybackBar(
                                playheadMs = state.playheadMs,
                                sceneDurationMs = state.sceneDurationMs,
                                isPlaying = state.isPlaying,
                                canUndo = state.canUndo,
                                canRedo = state.canRedo,
                                onToggleFullscreen = { isFullScreen = true },
                                onTogglePlay = { viewModel.togglePlay() },
                                onStepFrame = { viewModel.stepFrames(it) },
                                onUndo = { viewModel.undo() },
                                onRedo = { viewModel.redo() },
                                onAddKeyframe = { viewModel.addKeyframeAtPlayhead() },
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ThreeDCapCutHeaderBg,
                                border = BorderStroke(1.dp, ThreeDCapCutSubtleBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp),
                            ) {
                                Box(modifier = Modifier.verticalScroll(rememberScrollState()).padding(6.dp)) {
                                    WorkspaceBottomTimeline(state = state, viewModel = viewModel)
                                }
                            }
                        }
                        Surface(
                            color = ThreeDCapCutHeaderBg,
                            border = BorderStroke(1.dp, ThreeDCapCutSubtleBorder),
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(10.dp),
                            ) {
                                inspectorContent()
                            }
                        }
                    }
                } else {
                    // PORTRAIT CAPCUT FLOW: 3D Preview Stage -> Compact Playback/Undo/Redo/Timecode -> Dark Multi-Track Timeline & Active Inspector
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            LeftStudioToolRail(
                                activeSection = activeSection,
                                onSelectSection = onSelectSection,
                                compact = true,
                            )
                            WorkspaceViewportWithGizmoControls(
                                state = state,
                                selectedLayer = selectedLayer,
                                liveExprState = liveExprState,
                                liveLipState = liveLipState,
                                isFullScreen = false,
                                viewModel = viewModel,
                                onToggleFullScreen = { isFullScreen = true },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        // Compact CapCut Playback Row: Fullscreen + Timecode · Play/Pause · Undo/Redo/+KF
                        ThreeDCapCutPlaybackBar(
                            playheadMs = state.playheadMs,
                            sceneDurationMs = state.sceneDurationMs,
                            isPlaying = state.isPlaying,
                            canUndo = state.canUndo,
                            canRedo = state.canRedo,
                            onToggleFullscreen = { isFullScreen = true },
                            onTogglePlay = { viewModel.togglePlay() },
                            onStepFrame = { viewModel.stepFrames(it) },
                            onUndo = { viewModel.undo() },
                            onRedo = { viewModel.redo() },
                            onAddKeyframe = { viewModel.addKeyframeAtPlayhead() },
                        )

                        // Middle Dark Timeline + Active Tool Inspector
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ThreeDCapCutHeaderBg,
                                border = BorderStroke(1.dp, ThreeDCapCutSubtleBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(modifier = Modifier.padding(8.dp)) {
                                    WorkspaceBottomTimeline(state = state, viewModel = viewModel)
                                }
                            }
                            inspectorContent()
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }

            // 3. PINNED DARK CAPCUT 11-TOOL BOTTOM STRIP
            if (!isFullScreen) {
                ThreeDCapCutBottomToolStrip(
                    activeTool = activeCapCutTool,
                    onSelectTool = handleCapCutBottomTool,
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 72.dp, start = 12.dp, end = 12.dp),
        )
    }
}

@Composable
private fun LeftStudioToolRail(
    activeSection: ThreeDStudioSection,
    onSelectSection: (ThreeDStudioSection) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val railSections = remember {
        listOf(
            ThreeDStudioSection.HOME,
            ThreeDStudioSection.MODELING,
            ThreeDStudioSection.CHARACTER,
            ThreeDStudioSection.RIGGING,
            ThreeDStudioSection.TIMELINE,
            ThreeDStudioSection.MATERIALS,
            ThreeDStudioSection.LIGHTING,
        )
    }
    Surface(
        color = ThreeDCapCutHeaderBg,
        border = BorderStroke(1.dp, ThreeDCapCutSubtleBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .width(if (compact) 46.dp else 62.dp)
            .testTag("threed_workspace_left_rail"),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 5.dp, horizontal = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            railSections.forEach { section ->
                val selected = activeSection == section
                Surface(
                    onClick = { onSelectSection(section) },
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) ElectricCyan.copy(alpha = 0.16f) else ThreeDCapCutPillBg,
                    border = BorderStroke(1.dp, if (selected) ElectricCyan else ThreeDCapCutSubtleBorder),
                    modifier = Modifier
                        .size(width = if (compact) 38.dp else 52.dp, height = if (compact) 34.dp else 46.dp)
                        .testTag("threed_rail_${section.id}"),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = section.icon,
                            contentDescription = section.label,
                            tint = if (selected) ElectricCyan else ThreeDCapCutMutedText,
                            modifier = Modifier.size(if (compact) 16.dp else 18.dp),
                        )
                        if (!compact) {
                            Text(
                                text = section.shortLabel,
                                fontSize = 8.sp,
                                color = if (selected) ElectricCyan else ThreeDCapCutMutedText,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceViewportWithGizmoControls(
    state: Cartoon3DStudioUiState,
    selectedLayer: ThreeDLayerSpec?,
    liveExprState: ThreeDExpressionFrameState?,
    liveLipState: ThreeDLipSyncFrameState,
    isFullScreen: Boolean,
    viewModel: Cartoon3DViewModel,
    onToggleFullScreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Cartoon3DViewport(
            layers = state.viewportVisibleLayers,
            selectedLayer = selectedLayer,
            sceneConfig = state.sceneConfig,
            playheadMs = state.playheadMs,
            audioItems = state.audioTrackItems,
            liveExprState = liveExprState,
            liveLipState = liveLipState,
            isExpanded = isFullScreen,
            onOrbitAndZoom = { dx, dy, zoom -> viewModel.applyCameraOrbitZoom(dx, dy, zoom) },
            onTwoFingerPan = { dx, dy -> viewModel.applyCameraPan(dx, dy) },
            onSelectCameraMode = { mode -> viewModel.updateSceneConfig { it.copy(cameraMode = mode) } },
            onSelectShadingMode = { sh -> viewModel.updateSceneConfig { it.copy(viewportShadingMode = sh) } },
            onToggleGrid = { viewModel.updateSceneConfig { it.copy(showStageGrid = !it.showStageGrid) } },
            onToggleFullscreen = onToggleFullScreen,
            onResetCamera = { viewModel.resetCamera() },
            modifier = Modifier.fillMaxWidth(),
        )

        // Quick Viewport Strip: Persp/Ortho, Grid, Bones Overlay, Aspect/FPS telemetry
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("threed_viewport_quick_strip"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val isOrtho = state.sceneConfig.cameraMode == ThreeDCameraMode.ORTHOGRAPHIC
            Surface(
                onClick = {
                    val nextMode = if (isOrtho) ThreeDCameraMode.PERSPECTIVE else ThreeDCameraMode.ORTHOGRAPHIC
                    viewModel.updateSceneConfig { it.copy(cameraMode = nextMode) }
                },
                shape = RoundedCornerShape(8.dp),
                color = if (isOrtho) ProGold.copy(alpha = 0.16f) else ThreeDCapCutPillBg,
                border = BorderStroke(1.dp, if (isOrtho) ProGold else ThreeDCapCutBorder),
                modifier = Modifier.testTag("threed_vp_toggle_persp_ortho"),
            ) {
                Text(
                    text = if (isOrtho) "Ortho" else "Persp",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isOrtho) ProGold else ElectricCyan,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                )
            }
            Surface(
                onClick = { viewModel.updateSceneConfig { it.copy(showStageGrid = !it.showStageGrid) } },
                shape = RoundedCornerShape(8.dp),
                color = if (state.sceneConfig.showStageGrid) ElectricCyan.copy(alpha = 0.14f) else ThreeDCapCutPillBg,
                border = BorderStroke(1.dp, if (state.sceneConfig.showStageGrid) ElectricCyan else ThreeDCapCutBorder),
                modifier = Modifier.testTag("threed_vp_toggle_grid"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.GridOn, contentDescription = "Toggle Grid", tint = ElectricCyan, modifier = Modifier.size(12.dp))
                    Text("Grid", fontSize = 10.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
            val bonesVisible = selectedLayer?.rigSpec?.showBonesOverlay == true
            Surface(
                onClick = {
                    viewModel.updateSelectedRig(false) { r ->
                        val ensured = if (r.hasSkeleton && r.bones.isNotEmpty()) r else r.copy(
                            hasSkeleton = true,
                            bones = ThreeDRigSpec.createHumanoidSkeleton(),
                        )
                        ensured.copy(showBonesOverlay = !ensured.showBonesOverlay)
                    }
                },
                shape = RoundedCornerShape(8.dp),
                color = if (bonesVisible) ProGold.copy(alpha = 0.16f) else ThreeDCapCutPillBg,
                border = BorderStroke(1.dp, if (bonesVisible) ProGold else ThreeDCapCutBorder),
                modifier = Modifier.testTag("threed_vp_toggle_bones"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Hub, contentDescription = "Toggle Skeleton Bones", tint = ProGold, modifier = Modifier.size(12.dp))
                    Text("Bones", fontSize = 10.sp, color = if (bonesVisible) ProGold else TextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "${state.exportConfig.aspectRatio.label} · ${state.exportConfig.resolution.shortLabel} · ${state.exportConfig.fps}fps",
                fontSize = 10.sp,
                color = ThreeDCapCutMutedText,
            )
        }
    }
}

@Composable
private fun WorkspaceBottomTimeline(
    state: Cartoon3DStudioUiState,
    viewModel: Cartoon3DViewModel,
) {
    Cartoon3DTimeline(
        layers = state.sortedLayers,
        selectedLayer = state.selectedLayer,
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
        onTogglePlay = { viewModel.togglePlay() },
        onStop = { viewModel.stopPlayback() },
        onSeek = { viewModel.seekTo(it) },
        onStepFrame = { viewModel.stepFrames(it) },
        onCycleSpeed = { viewModel.setPlaybackSpeed(it) },
        onToggleLoop = { viewModel.toggleLoop() },
        onToggleReverse = { viewModel.toggleReverse() },
        onToggleSnap = { viewModel.toggleTimelineSnap() },
        onToggleTrackVisibility = { viewModel.toggleTrackVisibility(it) },
        onToggleTrackLock = { viewModel.toggleTrackLock(it) },
        onDragClipStart = { id, start -> viewModel.dragClipStart(id, start) },
        onAddKeyframe = { viewModel.addKeyframeAtPlayhead() },
        onSelectLayer = { viewModel.selectLayer(it) },
        onDuplicateSelectedClip = { state.selectedLayer?.let { viewModel.duplicateLayer(it) } },
        onUpdateClipTiming = { st, dur ->
            viewModel.updateSelectedLayer { cur -> cur.copy(startMs = st, durationMs = dur) }
        },
        externalZoom = state.timelineZoom,
        onZoomChange = { viewModel.setTimelineZoom(it) },
        onSplitSelectedClip = { viewModel.splitSelectedLayerAtPlayhead() },
        onDeleteSelectedClip = { state.selectedLayer?.let { viewModel.deleteLayer(it.layerId) } },
        canDeleteSelectedClip = state.layers.size > 1 && state.selectedLayer != null,
    )
}

@Composable
private fun ThreeDVfxStudioSectionPanel(
    sceneConfig: ThreeDSceneConfig,
    onUpdateMaterialEffects: ((Cartoon3DMaterialEffectsConfig) -> Cartoon3DMaterialEffectsConfig) -> Unit,
    onUpdateSceneConfig: ((ThreeDSceneConfig) -> ThreeDSceneConfig) -> Unit,
) {
    val fx = sceneConfig.materialEffects
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("threed_vfx_studio_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("3D VFX & Post-Processing Studio", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Text(
            "Stylized cartoon outline VFX, cel-shaded toon bands, soft shadows, AO & chroma green-screen compositing.",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavyCard,
            border = BorderStroke(1.dp, NavyBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VfxSwitchRow("Ink Outline Glow VFX", fx.outlineEffectEnabled, "threed_vfx_outline") { on ->
                    onUpdateMaterialEffects { it.copy(outlineEffectEnabled = on) }
                }
                VfxSwitchRow("Stylized Toon Cel Shader", fx.toonShadingEnabled, "threed_vfx_toon") { on ->
                    onUpdateMaterialEffects { it.copy(toonShadingEnabled = on) }
                }
                VfxSwitchRow("Soft Contact Shadows", fx.softShadowsEnabled, "threed_vfx_shadows") { on ->
                    onUpdateMaterialEffects { it.copy(softShadowsEnabled = on) }
                }
                VfxSwitchRow("Ambient Occlusion Depth", fx.ambientOcclusionEnabled, "threed_vfx_ao") { on ->
                    onUpdateMaterialEffects { it.copy(ambientOcclusionEnabled = on) }
                }
                VfxSwitchRow("Green Screen Chroma Key", sceneConfig.environmentPreset == ThreeDEnvironmentPreset.GREEN_SCREEN, "threed_vfx_greenscreen") { on ->
                    onUpdateSceneConfig {
                        it.copy(
                            environmentPreset = if (on) ThreeDEnvironmentPreset.GREEN_SCREEN else ThreeDEnvironmentPreset.STUDIO,
                            showStageGrid = !on,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VfxSwitchRow(
    label: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = ProGold, checkedTrackColor = ElectricBlueContainer),
            modifier = Modifier.testTag(tag),
        )
    }
}

@Composable
private fun ThreeDAiStudioSectionPanel(
    promptDraft: String,
    onPromptChange: (String) -> Unit,
    onGenerateFromPrompt: (String) -> Unit,
    onOpenNccAiHub: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("threed_ai_studio_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
            Text("AI 3D Scene Builder", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        }
        Text(
            "Describe a 3D scene (e.g., Fox hero in forest, City cinema car, Village story, Metallic product turntable) to assemble characters, lights & camera immediately.",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
        )
        OutlinedTextField(
            value = promptDraft,
            onValueChange = { onPromptChange(it.take(140)) },
            label = { Text("3D Scene Prompt", color = TextSecondary, fontSize = 11.sp) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ProGold,
                unfocusedBorderColor = NavyBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("threed_ai_prompt_input"),
        )
        Button(
            onClick = { onGenerateFromPrompt(promptDraft) },
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("threed_ai_generate_scene_btn"),
        ) {
            Icon(Icons.Rounded.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Assemble 3D Scene from Prompt", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
            onClick = onOpenNccAiHub,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("threed_ai_open_hub_btn"),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Launch NCC PRO Gemini AI Hub", color = ProGold, fontWeight = FontWeight.Bold)
        }
    }
}
