package com.example.threed

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.RestartAlt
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.TimeFormatter
import com.example.data.local.MediaClipEntity
import com.example.data.local.ProjectEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.MediaType
import com.example.data.repository.ProjectRepository
import com.example.media.ImportedMediaAsset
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
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToLong

private enum class ThreeDStudioTab(val id: String, val label: String, val icon: ImageVector) {
    MODELS("models", "Models", Icons.Rounded.ViewInAr),
    TRANSFORM("transform", "Transform", Icons.Rounded.Tune),
    ACTIONS("actions", "Actions", Icons.Rounded.Animation),
    CAMERA("camera", "Camera", Icons.Rounded.CameraAlt),
}

/**
 * Interactive 3D Animation Studio screen for NCC PRO.
 * Features built-in 3D characters/objects, .glb/.gltf import with safe fallback rendering,
 * full Position/Rotation/Scale (X, Y, Z) sliders, Idle/Walk/Wave/Jump/Dance actions,
 * keyframe interpolation, Orbit/Zoom/Follow camera, Daylight/Sunset/Spotlight lighting,
 * and direct sync to multi-track timeline + MP4 Export Studio.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDStudioScreen(
    projectId: Long,
    projectRepository: ProjectRepository,
    onNavigateBack: () -> Unit,
    onOpenWorkspace: (Long) -> Unit,
    onOpenExport: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var project by remember { mutableStateOf<ProjectEntity?>(null) }
    var existingClips by remember { mutableStateOf<List<MediaClipEntity>>(emptyList()) }
    var layers by remember { mutableStateOf<List<ThreeDLayerSpec>>(emptyList()) }
    var selectedLayerId by remember { mutableStateOf<String?>(null) }
    var sceneConfig by remember { mutableStateOf(ThreeDSceneConfig()) }
    var sceneDurationMs by remember { mutableLongStateOf(8_000L) }
    var activeTab by remember { mutableStateOf(ThreeDStudioTab.MODELS) }

    var playheadMs by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var usingFallbackMesh by remember { mutableStateOf(false) }

    LaunchedEffect(projectId) {
        val loadedProject = projectRepository.observeProject(projectId).first()
        project = loadedProject
        val clips = projectRepository.getClipsSnapshot(projectId)
        existingClips = clips
        val trackItems = projectRepository.getTrackItemsSnapshot(projectId)
        val existingThreeD = trackItems.mapNotNull { it.parsedThreeDSpec() }.sortedBy { it.zOrder }

        val baseDur = clips.sumOf { it.durationMs }.coerceIn(5_000L, 60_000L)
        if (clips.isNotEmpty()) {
            sceneDurationMs = baseDur
        }

        if (existingThreeD.isNotEmpty()) {
            layers = existingThreeD
            selectedLayerId = existingThreeD.first().layerId
            sceneConfig = existingThreeD.first().sceneConfig
        } else {
            val starter = ThreeDLayerSpec.createStarterScene(sceneDurationMs)
            layers = starter
            selectedLayerId = starter.first().layerId
            sceneConfig = starter.first().sceneConfig.copy(showBackdrop = clips.isEmpty())
        }
    }

    // Smooth 60fps real-time 3D preview loop
    LaunchedEffect(isPlaying, sceneDurationMs) {
        if (!isPlaying) return@LaunchedEffect
        var lastFrame = withFrameMillis { it }
        while (isPlaying) {
            val now = withFrameMillis { it }
            val dt = (now - lastFrame).coerceIn(1L, 80L)
            lastFrame = now
            val next = playheadMs + dt
            playheadMs = if (next >= sceneDurationMs) 0L else next
        }
    }

    fun updateSelectedLayer(transform: (ThreeDLayerSpec) -> ThreeDLayerSpec) {
        val id = selectedLayerId ?: return
        layers = layers.map { if (it.layerId == id) transform(it) else it }
    }

    fun updateSceneConfig(transform: (ThreeDSceneConfig) -> ThreeDSceneConfig) {
        val updated = transform(sceneConfig).clamped()
        sceneConfig = updated
        layers = layers.map { it.copy(sceneConfig = updated) }
    }

    // Zero-permission Android Storage Access Framework document picker for .glb / .gltf files
    val gltfImporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    val displayName = resolveDocumentDisplayName(context, uri)
                    val copied = withContext(Dispatchers.IO) {
                        GltfMeshLoader.copyImportedModelToAppStorage(context, projectId, uri, displayName)
                    }
                    if (copied != null) {
                        val (localUri, savedName) = copied
                        val parsed = withContext(Dispatchers.IO) {
                            GltfMeshLoader.loadOrNull(context, localUri)
                        }
                        val nextZ = (layers.maxOfOrNull { it.zOrder } ?: -1) + 1
                        val newLayer = ThreeDLayerSpec(
                            layerId = "threed_gltf_${System.nanoTime()}",
                            label = savedName.substringBeforeLast('.').ifBlank { "3D Import" },
                            startMs = 0L,
                            durationMs = sceneDurationMs,
                            zOrder = nextZ,
                            modelPreset = ThreeDModelPreset.CUSTOM_GLTF,
                            customModelUri = localUri,
                            customModelName = savedName,
                            primaryColorArgb = ThreeDModelPreset.CUSTOM_GLTF.defaultPrimaryArgb,
                            accentColorArgb = ThreeDModelPreset.CUSTOM_GLTF.defaultAccentArgb,
                            sceneConfig = sceneConfig,
                        )
                        layers = layers + newLayer
                        selectedLayerId = newLayer.layerId
                        val statusMsg = if (parsed != null) {
                            "Loaded 3D mesh '$savedName' (${parsed.triangleCount} tris)"
                        } else {
                            "Imported '$savedName' with safe 3D fallback preview"
                        }
                        snackbarHostState.showSnackbar(statusMsg)
                    } else {
                        snackbarHostState.showSnackbar("Could not read selected .glb/.gltf file")
                    }
                }
            }
        },
    )

    val aspectRatio = AspectRatioPreset.fromId(project?.aspectRatio ?: AspectRatioPreset.RATIO_9_16.id)
    val selectedLayer = layers.firstOrNull { it.layerId == selectedLayerId }
    val activeLocalMs = selectedLayer?.let { (playheadMs - it.startMs).coerceIn(0L, it.durationMs) } ?: 0L
    val currentEvaluatedTransform = selectedLayer?.evaluateTransformAt(activeLocalMs) ?: ThreeDTransform()

    fun commitSceneToProject(afterSave: (Long) -> Unit) {
        if (isSaving) return
        isPlaying = false
        scope.launch {
            isSaving = true
            try {
                val bgAsset = if (existingClips.isEmpty()) {
                    val (w, h) = when (aspectRatio) {
                        AspectRatioPreset.RATIO_9_16 -> 1080 to 1920
                        AspectRatioPreset.RATIO_16_9 -> 1920 to 1080
                        AspectRatioPreset.RATIO_1_1 -> 1080 to 1080
                        AspectRatioPreset.RATIO_4_5 -> 1080 to 1350
                        else -> 1080 to 1920
                    }
                    val stageFile = withContext(Dispatchers.IO) {
                        ThreeDRenderer.renderStageBackdropPng(
                            context = context,
                            projectId = projectId,
                            lighting = sceneConfig.lightingPreset,
                            width = w,
                            height = h,
                        )
                    }
                    ImportedMediaAsset(
                        uri = Uri.fromFile(stageFile).toString(),
                        displayName = "3D Stage · ${sceneConfig.lightingPreset.label}",
                        mediaType = MediaType.PHOTO,
                        durationMs = sceneDurationMs,
                        width = w,
                        height = h,
                        rotationDegrees = 0,
                        fileSizeBytes = stageFile.length(),
                        hasAudio = false,
                    )
                } else {
                    null
                }

                val syncedLayers = layers.map { layer ->
                    layer.copy(
                        durationMs = layer.durationMs.coerceIn(1_000L, sceneDurationMs),
                        sceneConfig = sceneConfig.copy(showBackdrop = if (existingClips.isNotEmpty()) sceneConfig.showBackdrop else false),
                    )
                }
                projectRepository.saveThreeDSceneToTimeline(
                    projectId = projectId,
                    backgroundAsset = bgAsset,
                    replaceFirstClipWithBackground = false,
                    threeDLayers = syncedLayers,
                )
                afterSave(projectId)
            } catch (t: Throwable) {
                snackbarHostState.showSnackbar("Failed to save 3D scene: ${t.message ?: "error"}")
            } finally {
                isSaving = false
            }
        }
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
            // 1. Top Studio Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onNavigateBack,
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
                        text = "3D Animation Studio",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${sceneConfig.cameraMode.label} Cam · ${sceneConfig.lightingPreset.label} Light",
                        style = MaterialTheme.typography.labelSmall,
                        color = ProGold,
                    )
                }

                OutlinedButton(
                    onClick = { commitSceneToProject(onOpenWorkspace) },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ElectricBlue),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("threed_sync_timeline_button"),
                ) {
                    Icon(Icons.Rounded.Timeline, contentDescription = null, tint = ElectricBlueBright, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Timeline", fontSize = 12.sp, color = TextPrimary)
                }

                Button(
                    onClick = { commitSceneToProject(onOpenExport) },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("threed_export_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = NavyVoid, modifier = Modifier.size(15.dp))
                    } else {
                        Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 2. Interactive 3D Viewport (Drag to Orbit, Pinch to Zoom)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = NavyDeep,
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, NavyBorderSubtle, RoundedCornerShape(14.dp))
                            .pointerInput(sceneConfig.cameraMode) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    updateSceneConfig { cfg ->
                                        cfg.copy(
                                            orbitYawDeg = cfg.orbitYawDeg - pan.x * 0.35f,
                                            orbitPitchDeg = (cfg.orbitPitchDeg + pan.y * 0.25f).coerceIn(-25f, 70f),
                                            zoomDistance = (cfg.zoomDistance / zoom.coerceIn(0.85f, 1.15f)).coerceIn(2.6f, 10.5f),
                                        )
                                    }
                                }
                            }
                            .testTag("threed_interactive_viewport"),
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawIntoCanvas { composeCanvas ->
                                val fellBack = ThreeDRenderer.drawThreeDScene(
                                    canvas = composeCanvas.nativeCanvas,
                                    width = size.width,
                                    height = size.height,
                                    layers = layers,
                                    sceneConfig = sceneConfig,
                                    globalTimeMs = playheadMs,
                                    context = context,
                                    selectedLayerId = selectedLayerId,
                                    drawBackdrop = true,
                                )
                                if (fellBack != usingFallbackMesh) {
                                    usingFallbackMesh = fellBack
                                }
                            }
                        }

                        // Top-left live HUD chips
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = NavyVoid.copy(alpha = 0.78f),
                                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.55f)),
                            ) {
                                Text(
                                    text = "${sceneConfig.cameraMode.label.uppercase()} · ${sceneConfig.lightingPreset.label}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            if (usingFallbackMesh) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ProGoldContainer.copy(alpha = 0.92f),
                                ) {
                                    Text(
                                        text = "Safe Fallback 3D Mesh",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ProGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }

                        // Hint pill bottom-right
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NavyVoid.copy(alpha = 0.72f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp),
                        ) {
                            Text(
                                text = "Drag to Orbit · Pinch to Zoom",
                                fontSize = 10.sp,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    // Transport + Timeline Keyframe Scrubber
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = { isPlaying = !isPlaying },
                            modifier = Modifier
                                .size(42.dp)
                                .background(ElectricBlueContainer, CircleShape)
                                .testTag("threed_play_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause 3D preview" else "Play 3D preview",
                                tint = ElectricBlueBright,
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${TimeFormatter.formatTimecodePrecise(playheadMs)} / ${TimeFormatter.formatDuration(sceneDurationMs)}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = "${selectedLayer?.keyframes?.size ?: 0} keyframes",
                                    fontSize = 11.sp,
                                    color = ProGold,
                                )
                            }
                            Slider(
                                value = playheadMs.toFloat().coerceIn(0f, sceneDurationMs.toFloat().coerceAtLeast(1f)),
                                onValueChange = {
                                    isPlaying = false
                                    playheadMs = it.roundToLong()
                                },
                                valueRange = 0f..sceneDurationMs.toFloat().coerceAtLeast(1000f),
                                colors = SliderDefaults.colors(
                                    thumbColor = ProGold,
                                    activeTrackColor = ElectricBlue,
                                    inactiveTrackColor = NavySurface,
                                ),
                                modifier = Modifier.testTag("threed_timeline_scrubber"),
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val sel = selectedLayer ?: return@OutlinedButton
                                updateSelectedLayer {
                                    it.withKeyframe(
                                        localTimeMs = activeLocalMs,
                                        transform = currentEvaluatedTransform,
                                        actionOverride = sel.actionAt(activeLocalMs),
                                    )
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("threed_add_keyframe_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("KF", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ProGold)
                        }
                    }
                }
            }

            // 3. Category Tabs
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("threed_tabs_row"),
            ) {
                items(ThreeDStudioTab.entries, key = { it.id }) { tab ->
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

            // 4. Active Inspector Panel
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
                        ThreeDStudioTab.MODELS -> ModelsInspectorPanel(
                            layers = layers,
                            selectedLayer = selectedLayer,
                            onSelectLayer = { selectedLayerId = it },
                            onDeleteLayer = { id ->
                                val rem = layers.filterNot { it.layerId == id }
                                layers = rem
                                if (selectedLayerId == id) selectedLayerId = rem.firstOrNull()?.layerId
                            },
                            onSelectPresetForCurrent = { preset ->
                                if (selectedLayer == null) {
                                    val created = ThreeDLayerSpec(
                                        layerId = "threed_${System.nanoTime()}",
                                        label = "${preset.label} 3D",
                                        durationMs = sceneDurationMs,
                                        modelPreset = preset,
                                        primaryColorArgb = preset.defaultPrimaryArgb,
                                        accentColorArgb = preset.defaultAccentArgb,
                                        sceneConfig = sceneConfig,
                                    )
                                    layers = layers + created
                                    selectedLayerId = created.layerId
                                } else {
                                    updateSelectedLayer {
                                        it.copy(
                                            label = "${preset.label} 3D",
                                            modelPreset = preset,
                                            primaryColorArgb = preset.defaultPrimaryArgb,
                                            accentColorArgb = preset.defaultAccentArgb,
                                        )
                                    }
                                }
                            },
                            onAddNewPresetLayer = { preset ->
                                val nextZ = (layers.maxOfOrNull { it.zOrder } ?: -1) + 1
                                val offsetX = if (layers.size % 2 == 0) 0.9f else -0.9f
                                val added = ThreeDLayerSpec(
                                    layerId = "threed_${System.nanoTime()}",
                                    label = "${preset.label} #${layers.size + 1}",
                                    startMs = 0L,
                                    durationMs = sceneDurationMs,
                                    zOrder = nextZ,
                                    modelPreset = preset,
                                    primaryColorArgb = preset.defaultPrimaryArgb,
                                    accentColorArgb = preset.defaultAccentArgb,
                                    baseTransform = ThreeDTransform(posX = offsetX),
                                    sceneConfig = sceneConfig,
                                )
                                layers = layers + added
                                selectedLayerId = added.layerId
                            },
                            onImportGltf = {
                                gltfImporter.launch(arrayOf("model/gltf-binary", "model/gltf+json", "application/octet-stream", "*/*"))
                            },
                            onUpdateColors = { primary, accent ->
                                updateSelectedLayer { it.copy(primaryColorArgb = primary, accentColorArgb = accent) }
                            },
                        )

                        ThreeDStudioTab.TRANSFORM -> TransformInspectorPanel(
                            selectedLayer = selectedLayer,
                            transform = currentEvaluatedTransform,
                            onTransformChanged = { updated ->
                                isPlaying = false
                                updateSelectedLayer { cur ->
                                    if (cur.keyframes.isNotEmpty()) {
                                        cur.withKeyframe(activeLocalMs, updated, cur.actionAt(activeLocalMs))
                                    } else {
                                        cur.copy(baseTransform = updated.clamped())
                                    }
                                }
                            },
                            onResetTransform = {
                                updateSelectedLayer { cur ->
                                    cur.copy(baseTransform = ThreeDTransform(), keyframes = emptyList())
                                }
                            },
                        )

                        ThreeDStudioTab.ACTIONS -> ActionsInspectorPanel(
                            selectedLayer = selectedLayer,
                            activeLocalMs = activeLocalMs,
                            onSelectAction = { action ->
                                updateSelectedLayer { cur ->
                                    if (cur.keyframes.isNotEmpty()) {
                                        cur.withKeyframe(activeLocalMs, currentEvaluatedTransform, action)
                                    } else {
                                        cur.copy(action = action)
                                    }
                                }
                            },
                            onJumpToKeyframe = { kfTime ->
                                isPlaying = false
                                playheadMs = (selectedLayer?.startMs ?: 0L) + kfTime
                            },
                            onDeleteKeyframe = { kfTime ->
                                updateSelectedLayer { it.withoutKeyframeAt(kfTime) }
                            },
                            onAddKeyframe = {
                                val sel = selectedLayer ?: return@ActionsInspectorPanel
                                updateSelectedLayer {
                                    it.withKeyframe(activeLocalMs, currentEvaluatedTransform, sel.actionAt(activeLocalMs))
                                }
                            },
                        )

                        ThreeDStudioTab.CAMERA -> CameraLightingInspectorPanel(
                            sceneConfig = sceneConfig,
                            sceneDurationMs = sceneDurationMs,
                            hasBackgroundVideo = existingClips.isNotEmpty(),
                            onUpdateConfig = ::updateSceneConfig,
                            onSelectDuration = { dur ->
                                sceneDurationMs = dur
                                layers = layers.map { it.copy(durationMs = dur) }
                                if (playheadMs > dur) playheadMs = 0L
                            },
                        )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModelsInspectorPanel(
    layers: List<ThreeDLayerSpec>,
    selectedLayer: ThreeDLayerSpec?,
    onSelectLayer: (String) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onSelectPresetForCurrent: (ThreeDModelPreset) -> Unit,
    onAddNewPresetLayer: (ThreeDModelPreset) -> Unit,
    onImportGltf: () -> Unit,
    onUpdateColors: (Long, Long) -> Unit,
) {
    Text("Built-In 3D Models & Characters", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ThreeDModelPreset.builtInPresets.forEach { preset ->
            val selected = selectedLayer?.modelPreset == preset
            FilterChip(
                selected = selected,
                onClick = { onSelectPresetForCurrent(preset) },
                label = { Text(preset.label) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = NavySurface,
                    labelColor = TextSecondary,
                    selectedContainerColor = ElectricBlueContainer,
                    selectedLabelColor = ProGold,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = NavyBorder,
                    selectedBorderColor = ProGold,
                ),
                modifier = Modifier.testTag("threed_preset_${preset.id}"),
            )
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onImportGltf,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.75f)),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("threed_import_gltf_button"),
        ) {
            Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Import .GLB / .GLTF", color = ElectricCyan, fontSize = 12.sp)
        }

        OutlinedButton(
            onClick = { onAddNewPresetLayer(ThreeDModelPreset.HOVER_DRONE) },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.75f)),
            modifier = Modifier
                .height(48.dp)
                .testTag("threed_add_object_button"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("+ Object", color = ProGold, fontSize = 12.sp)
        }
    }

    if (selectedLayer != null) {
        Text("Material Primary & Accent Colors", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ThreeDPalettes.primarySwatches) { argb ->
                val isSel = selectedLayer.primaryColorArgb == argb
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(if (isSel) 2.5.dp else 1.dp, if (isSel) ProGold else NavyBorder, CircleShape)
                        .clickable { onUpdateColors(argb, selectedLayer.accentColorArgb) },
                )
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ThreeDPalettes.accentSwatches) { argb ->
                val isSel = selectedLayer.accentColorArgb == argb
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(if (isSel) 2.5.dp else 1.dp, if (isSel) Color.White else NavyBorder, CircleShape)
                        .clickable { onUpdateColors(selectedLayer.primaryColorArgb, argb) },
                )
            }
        }
    }

    if (layers.isNotEmpty()) {
        Text("Active 3D Stage Objects (${layers.size})", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            layers.forEach { item ->
                val isSel = item.layerId == selectedLayer?.layerId
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSel) ElectricBlueContainer else NavySurface,
                    border = BorderStroke(1.dp, if (isSel) ProGold else NavyBorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectLayer(item.layerId) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text(
                                text = "${item.modelPreset.label} · ${item.action.label} · ${item.keyframes.size} KF",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                        }
                        if (layers.size > 1) {
                            IconButton(onClick = { onDeleteLayer(item.layerId) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete 3D object", tint = StatusCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransformInspectorPanel(
    selectedLayer: ThreeDLayerSpec?,
    transform: ThreeDTransform,
    onTransformChanged: (ThreeDTransform) -> Unit,
    onResetTransform: () -> Unit,
) {
    if (selectedLayer == null) {
        Text("Add or select a 3D model to edit Position, Rotation, and Scale.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("3D Transform (X / Y / Z)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        OutlinedButton(
            onClick = onResetTransform,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, NavyBorder),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.testTag("threed_reset_transform_button"),
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Reset", fontSize = 11.sp, color = TextSecondary)
        }
    }

    Text("Position (X, Y, Z)", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
    AxisSliderRow("Pos X", transform.posX, -3.5f..3.5f, "threed_pos_x") { onTransformChanged(transform.copy(posX = it)) }
    AxisSliderRow("Pos Y", transform.posY, -2.5f..3.0f, "threed_pos_y") { onTransformChanged(transform.copy(posY = it)) }
    AxisSliderRow("Pos Z", transform.posZ, -3.5f..3.5f, "threed_pos_z") { onTransformChanged(transform.copy(posZ = it)) }

    Text("Rotation (X, Y, Z)", style = MaterialTheme.typography.labelMedium, color = ProGold)
    AxisSliderRow("Rot X", transform.rotX, -180f..180f, "threed_rot_x", suffix = "°") { onTransformChanged(transform.copy(rotX = it)) }
    AxisSliderRow("Rot Y", transform.rotY, -180f..180f, "threed_rot_y", suffix = "°") { onTransformChanged(transform.copy(rotY = it)) }
    AxisSliderRow("Rot Z", transform.rotZ, -180f..180f, "threed_rot_z", suffix = "°") { onTransformChanged(transform.copy(rotZ = it)) }

    Text("Scale (X, Y, Z)", style = MaterialTheme.typography.labelMedium, color = ElectricBlueBright)
    AxisSliderRow("Scale X", transform.scaleX, 0.25f..2.5f, "threed_scale_x", suffix = "x") { onTransformChanged(transform.copy(scaleX = it)) }
    AxisSliderRow("Scale Y", transform.scaleY, 0.25f..2.5f, "threed_scale_y", suffix = "x") { onTransformChanged(transform.copy(scaleY = it)) }
    AxisSliderRow("Scale Z", transform.scaleZ, 0.25f..2.5f, "threed_scale_z", suffix = "x") { onTransformChanged(transform.copy(scaleZ = it)) }
}

@Composable
private fun AxisSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    tag: String,
    suffix: String = "",
    onChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, fontSize = 11.sp, color = TextSecondary, modifier = Modifier.width(50.dp))
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ProGold,
                activeTrackColor = ElectricBlue,
                inactiveTrackColor = NavySurface,
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(tag),
        )
        Text(
            text = "${"%.1f".format(value)}$suffix",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            modifier = Modifier.width(46.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionsInspectorPanel(
    selectedLayer: ThreeDLayerSpec?,
    activeLocalMs: Long,
    onSelectAction: (ThreeDActionPreset) -> Unit,
    onJumpToKeyframe: (Long) -> Unit,
    onDeleteKeyframe: (Long) -> Unit,
    onAddKeyframe: () -> Unit,
) {
    if (selectedLayer == null) {
        Text("Select a 3D object to assign preset actions and timeline keyframes.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        return
    }

    val currentAction = selectedLayer.actionAt(activeLocalMs)
    Text("Preset 3D Actions", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ThreeDActionPreset.entries.forEach { act ->
            val sel = currentAction == act
            FilterChip(
                selected = sel,
                onClick = { onSelectAction(act) },
                label = { Text(act.label) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = NavySurface,
                    labelColor = TextSecondary,
                    selectedContainerColor = ElectricBlueContainer,
                    selectedLabelColor = ProGold,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = sel,
                    borderColor = NavyBorder,
                    selectedBorderColor = ProGold,
                ),
                modifier = Modifier.testTag("threed_action_${act.id}"),
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Timeline Keyframes (${selectedLayer.keyframes.size})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        OutlinedButton(
            onClick = onAddKeyframe,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.75f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = ProGold, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add at ${TimeFormatter.formatTimecodePrecise(activeLocalMs)}", fontSize = 11.sp, color = ProGold)
        }
    }

    if (selectedLayer.keyframes.isEmpty()) {
        Text(
            text = "No keyframes yet. Move the scrubber, adjust Transform or Action, and tap + KF to interpolate smoothly.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            selectedLayer.keyframes.sortedBy { it.timeMs }.forEach { kf ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onJumpToKeyframe(kf.timeMs) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${TimeFormatter.formatTimecodePrecise(kf.timeMs)} · ${kf.action.label}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ProGold,
                            )
                            Text(
                                text = "Pos(${"%.1f".format(kf.transform.posX)}, ${"%.1f".format(kf.transform.posY)}, ${"%.1f".format(kf.transform.posZ)}) · RotY ${kf.transform.rotY.toInt()}°",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                        IconButton(onClick = { onDeleteKeyframe(kf.timeMs) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete keyframe", tint = StatusCrimson)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CameraLightingInspectorPanel(
    sceneConfig: ThreeDSceneConfig,
    sceneDurationMs: Long,
    hasBackgroundVideo: Boolean,
    onUpdateConfig: ((ThreeDSceneConfig) -> ThreeDSceneConfig) -> Unit,
    onSelectDuration: (Long) -> Unit,
) {
    Text("Camera Mode", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ThreeDCameraMode.entries.forEach { mode ->
            val sel = sceneConfig.cameraMode == mode
            FilterChip(
                selected = sel,
                onClick = { onUpdateConfig { it.copy(cameraMode = mode) } },
                label = { Text(mode.label) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = NavySurface,
                    labelColor = TextSecondary,
                    selectedContainerColor = ElectricBlueContainer,
                    selectedLabelColor = ElectricCyan,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = sel,
                    borderColor = NavyBorder,
                    selectedBorderColor = ElectricCyan,
                ),
                modifier = Modifier.testTag("threed_camera_${mode.id}"),
            )
        }
    }

    AxisSliderRow("Yaw", sceneConfig.orbitYawDeg, -180f..180f, "threed_cam_yaw", suffix = "°") { v ->
        onUpdateConfig { it.copy(orbitYawDeg = v) }
    }
    AxisSliderRow("Pitch", sceneConfig.orbitPitchDeg, -20f..68f, "threed_cam_pitch", suffix = "°") { v ->
        onUpdateConfig { it.copy(orbitPitchDeg = v) }
    }
    AxisSliderRow("Zoom", sceneConfig.zoomDistance, 2.6f..10.5f, "threed_cam_zoom", suffix = "m") { v ->
        onUpdateConfig { it.copy(zoomDistance = v) }
    }

    Text("Stage Lighting Preset", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ThreeDLightingPreset.entries.forEach { light ->
            val sel = sceneConfig.lightingPreset == light
            FilterChip(
                selected = sel,
                onClick = { onUpdateConfig { it.copy(lightingPreset = light) } },
                label = { Text(light.label) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = NavySurface,
                    labelColor = TextSecondary,
                    selectedContainerColor = ProGoldContainer,
                    selectedLabelColor = ProGold,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = sel,
                    borderColor = NavyBorder,
                    selectedBorderColor = ProGold,
                ),
                modifier = Modifier.testTag("threed_light_${light.id}"),
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Show 3D Stage Floor Grid", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
        Switch(
            checked = sceneConfig.showStageGrid,
            onCheckedChange = { checked -> onUpdateConfig { it.copy(showStageGrid = checked) } },
            colors = SwitchDefaults.colors(checkedThumbColor = NavyVoid, checkedTrackColor = ProGold),
        )
    }

    if (hasBackgroundVideo) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Opaque Sky Backdrop Over Video", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            Switch(
                checked = sceneConfig.showBackdrop,
                onCheckedChange = { checked -> onUpdateConfig { it.copy(showBackdrop = checked) } },
                colors = SwitchDefaults.colors(checkedThumbColor = NavyVoid, checkedTrackColor = ElectricBlue),
            )
        }
    }

    Text("3D Scene Duration", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(5_000L, 8_000L, 12_000L, 15_000L, 20_000L).forEach { dur ->
            val sel = sceneDurationMs == dur
            FilterChip(
                selected = sel,
                onClick = { onSelectDuration(dur) },
                label = { Text("${dur / 1000}s") },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = NavySurface,
                    labelColor = TextSecondary,
                    selectedContainerColor = ElectricBlueContainer,
                    selectedLabelColor = ProGold,
                ),
            )
        }
    }
}

private fun resolveDocumentDisplayName(context: android.content.Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "imported_model.glb"
}
