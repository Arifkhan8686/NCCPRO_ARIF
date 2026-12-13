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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timeline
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.TimeFormatter
import com.example.data.local.MediaClipEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.MediaType
import com.example.data.model.TrackType
import com.example.data.repository.ProjectRepository
import com.example.media.ImportedMediaAsset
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
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private enum class CartoonInspectorTab(val id: String, val label: String, val icon: ImageVector) {
    SCENE("scene", "Scene", Icons.Rounded.Landscape),
    CHARACTERS("characters", "Characters", Icons.Rounded.Face),
    PROPS("props", "Props", Icons.Rounded.Star),
    BUBBLES("bubbles", "Bubbles", Icons.Rounded.ChatBubbleOutline),
    ANIMATE("animate", "Animate", Icons.Rounded.Animation),
    LAYERS("layers", "Layers", Icons.Rounded.Layers),
}

/**
 * End-to-End Cartoon Video Maker Studio Screen.
 * Supports:
 * - 5 built-in character styles + customizable skin/shirt/hair colors + 7 timeline expressions
 * - 6 attachable & standalone props (Megaphone, Hat, Glasses, Stick, Mic, Bag)
 * - 5 built-in illustrated backgrounds + custom image/video background import
 * - Interactive multi-layer Canvas (drag, pinch-zoom, rotate, flip, z-order, duplicate, lock, delete)
 * - 5 speech bubble / thought cloud / comic title overlays
 * - 8 animation presets, spatial keyframe movement paths, and AUD audio-reactive lip-sync
 * - One-tap Sync to Timeline (V1/OVL/STK/TXT) and direct MP4 rendering via Export Studio.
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
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var project by remember { mutableStateOf<ProjectEntity?>(null) }
    var existingClips by remember { mutableStateOf<List<MediaClipEntity>>(emptyList()) }
    var audioTrackItems by remember { mutableStateOf<List<TimelineTrackItemEntity>>(emptyList()) }

    var sceneStyle by remember { mutableStateOf(CartoonBackgroundStyle.VILLAGE_HILLS) }
    var customBgUri by remember { mutableStateOf<String?>(null) }
    var customBgAsset by remember { mutableStateOf<ImportedMediaAsset?>(null) }
    var backgroundDirty by remember { mutableStateOf(true) }
    var sceneDurationMs by remember { mutableLongStateOf(8_000L) }

    var layers by remember { mutableStateOf<List<CartoonLayerSpec>>(emptyList()) }
    var selectedLayerId by remember { mutableStateOf<String?>(null) }
    var activeTab by remember { mutableStateOf(CartoonInspectorTab.CHARACTERS) }

    var playheadMs by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var canvasPxSize by remember { mutableStateOf(IntSize(1, 1)) }

    // Load project state, existing cartoon layers, and AUD audio tracks for lip-sync
    LaunchedEffect(projectId) {
        val loadedProject = projectRepository.observeProject(projectId).first()
        project = loadedProject
        val clips = projectRepository.getClipsSnapshot(projectId)
        existingClips = clips
        val allTracks = projectRepository.getTrackItemsSnapshot(projectId)
        audioTrackItems = allTracks.filter { it.trackType == TrackType.AUDIO.id }

        val existingCartoonLayers = allTracks
            .mapNotNull { it.parsedCartoonSpec() }
            .sortedBy { it.zOrder }

        val totalClipDur = clips.sumOf { it.durationMs }.coerceIn(5_000L, 60_000L)
        if (clips.isNotEmpty()) {
            sceneDurationMs = totalClipDur
            val firstClip = clips.first()
            val matchedBuiltIn = CartoonBackgroundStyle.builtInScenes.firstOrNull {
                firstClip.displayName.contains(it.label, ignoreCase = true) ||
                    firstClip.uri.contains("scene_${it.id}_", ignoreCase = true)
            }
            if (matchedBuiltIn != null) {
                sceneStyle = matchedBuiltIn
                backgroundDirty = false
            } else {
                sceneStyle = CartoonBackgroundStyle.CUSTOM_MEDIA
                customBgUri = firstClip.uri
                backgroundDirty = false
            }
        }

        if (existingCartoonLayers.isNotEmpty()) {
            layers = existingCartoonLayers
            selectedLayerId = existingCartoonLayers.first().layerId
        } else {
            val starter = CartoonLayerSpec.createStarterSceneLayers(sceneDurationMs)
            layers = starter
            selectedLayerId = starter.first().layerId
            backgroundDirty = clips.isEmpty()
        }
    }

    // Smooth 60fps real-time Cartoon preview playback loop
    LaunchedEffect(isPlaying, sceneDurationMs) {
        if (!isPlaying) return@LaunchedEffect
        var lastFrameMs = withFrameMillis { it }
        while (isPlaying) {
            val nowMs = withFrameMillis { it }
            val delta = (nowMs - lastFrameMs).coerceIn(1L, 80L)
            lastFrameMs = nowMs
            val next = playheadMs + delta
            playheadMs = if (next >= sceneDurationMs) 0L else next
        }
    }

    // Zero-permission Android Photo Picker for custom image/video cartoon backgrounds
    val customBgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    val imported = mediaImportManager.importUris(projectId, listOf(uri)).firstOrNull()
                    if (imported != null) {
                        customBgAsset = imported
                        customBgUri = imported.uri
                        sceneStyle = CartoonBackgroundStyle.CUSTOM_MEDIA
                        if (imported.mediaType == MediaType.VIDEO && imported.durationMs >= 2_000L) {
                            sceneDurationMs = imported.durationMs.coerceAtMost(60_000L)
                        }
                        backgroundDirty = true
                        snackbarHostState.showSnackbar("Custom background loaded: ${imported.displayName}")
                    } else {
                        snackbarHostState.showSnackbar("Could not import selected background media")
                    }
                }
            }
        },
    )

    val aspectRatio = AspectRatioPreset.fromId(project?.aspectRatio ?: AspectRatioPreset.RATIO_9_16.id)
    val selectedLayer = layers.firstOrNull { it.layerId == selectedLayerId }

    fun updateSelectedLayer(transform: (CartoonLayerSpec) -> CartoonLayerSpec) {
        val targetId = selectedLayerId ?: return
        layers = layers.map { if (it.layerId == targetId) transform(it) else it }
    }

    fun addLayer(newSpec: CartoonLayerSpec) {
        val nextZ = (layers.maxOfOrNull { it.zOrder } ?: -1) + 1
        val item = newSpec.copy(zOrder = nextZ)
        layers = layers + item
        selectedLayerId = item.layerId
    }

    fun moveZOrder(layerId: String, delta: Int) {
        val sorted = layers.sortedBy { it.zOrder }.toMutableList()
        val idx = sorted.indexOfFirst { it.layerId == layerId }
        if (idx == -1) return
        val newIdx = (idx + delta).coerceIn(0, sorted.lastIndex)
        if (newIdx == idx) return
        val moved = sorted.removeAt(idx)
        sorted.add(newIdx, moved)
        layers = sorted.mapIndexed { i, item -> item.copy(zOrder = i) }
    }

    fun duplicateLayer(layerId: String) {
        val src = layers.firstOrNull { it.layerId == layerId } ?: return
        val copy = src.copy(
            layerId = "cartoon_${System.nanoTime()}",
            linkedTrackItemId = null,
            label = "${src.label} Copy",
            posX = (src.posX + 0.08f).coerceIn(0.10f, 0.90f),
            posY = (src.posY + 0.05f).coerceIn(0.10f, 0.90f),
            isLocked = false,
            zOrder = (layers.maxOfOrNull { it.zOrder } ?: 0) + 1,
        )
        layers = layers + copy
        selectedLayerId = copy.layerId
    }

    fun deleteLayer(layerId: String) {
        val remaining = layers.filterNot { it.layerId == layerId }
        layers = remaining
        if (selectedLayerId == layerId) {
            selectedLayerId = remaining.lastOrNull()?.layerId
        }
    }

    fun commitSceneToProject(afterCommit: (Long) -> Unit) {
        if (isSaving) return
        isPlaying = false
        scope.launch {
            isSaving = true
            try {
                val bgAsset: ImportedMediaAsset? = when {
                    sceneStyle == CartoonBackgroundStyle.CUSTOM_MEDIA && customBgAsset != null -> {
                        val a = customBgAsset!!
                        if (a.mediaType == MediaType.PHOTO) a.copy(durationMs = sceneDurationMs) else a
                    }
                    backgroundDirty || existingClips.isEmpty() -> {
                        val (w, h) = when (aspectRatio) {
                            AspectRatioPreset.RATIO_9_16 -> 1080 to 1920
                            AspectRatioPreset.RATIO_16_9 -> 1920 to 1080
                            AspectRatioPreset.RATIO_1_1 -> 1080 to 1080
                            AspectRatioPreset.RATIO_4_5 -> 1080 to 1350
                            else -> 1080 to 1920
                        }
                        val file = CartoonRenderer.renderBackgroundBitmapToFile(
                            context = context,
                            projectId = projectId,
                            style = if (sceneStyle == CartoonBackgroundStyle.CUSTOM_MEDIA) {
                                CartoonBackgroundStyle.VILLAGE_HILLS
                            } else sceneStyle,
                            width = w,
                            height = h,
                        )
                        ImportedMediaAsset(
                            uri = Uri.fromFile(file).toString(),
                            displayName = "Cartoon · ${sceneStyle.label}",
                            mediaType = MediaType.PHOTO,
                            durationMs = sceneDurationMs,
                            width = w,
                            height = h,
                            rotationDegrees = 0,
                            fileSizeBytes = file.length(),
                            hasAudio = false,
                        )
                    }
                    else -> null
                }

                projectRepository.saveCartoonSceneToTimeline(
                    projectId = projectId,
                    backgroundAsset = bgAsset,
                    replaceFirstClipWithBackground = backgroundDirty && existingClips.isNotEmpty(),
                    cartoonLayers = layers,
                )
                backgroundDirty = false
                afterCommit(projectId)
            } catch (t: Throwable) {
                snackbarHostState.showSnackbar("Failed to save cartoon scene: ${t.message ?: "error"}")
            } finally {
                isSaving = false
            }
        }
    }

    val liveAudioMouthEnergy = AudioLipSyncEvaluator.evaluateMouthOpenness(
        globalTimeMs = playheadMs,
        audioItems = audioTrackItems,
        lipSyncEnabled = true,
        isTalkingState = false,
    )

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
                .widthIn(max = 860.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Top Cartoon Studio Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("cartoon_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary,
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Cartoon Studio",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ProGoldContainer,
                        ) {
                            Text(
                                text = "2D PRO",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ProGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = "${layers.size} layers · ${TimeFormatter.formatDuration(sceneDurationMs)} · ${aspectRatio.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }

                OutlinedButton(
                    onClick = { commitSceneToProject(onOpenWorkspace) },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("cartoon_sync_timeline_button"),
                ) {
                    Icon(Icons.Rounded.Timeline, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Timeline", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { commitSceneToProject(onOpenExport) },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("cartoon_export_mp4_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(color = NavyVoid, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 2. Interactive Multi-Layer Cartoon Canvas Stage
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = NavySurface,
                border = BorderStroke(1.dp, NavyBorder),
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
                                .pointerInput(layers, playheadMs) {
                                    detectTapGestures { tapOffset ->
                                        val w = canvasPxSize.width.coerceAtLeast(1).toFloat()
                                        val h = canvasPxSize.height.coerceAtLeast(1).toFloat()
                                        val tapNormX = tapOffset.x / w
                                        val tapNormY = tapOffset.y / h
                                        val hit = layers
                                            .sortedByDescending { it.zOrder }
                                            .firstOrNull { layer ->
                                                if (playheadMs !in layer.startMs..layer.endMs) return@firstOrNull false
                                                val sp = layer.evaluateSpatialAt((playheadMs - layer.startMs).coerceAtLeast(0L))
                                                val dist = hypot(sp.posX - tapNormX, sp.posY - tapNormY)
                                                dist <= (0.20f * sp.scale.coerceIn(0.6f, 1.8f))
                                            }
                                        if (hit != null) {
                                            selectedLayerId = hit.layerId
                                        }
                                    }
                                }
                                .pointerInput(selectedLayerId, selectedLayer?.isLocked, canvasPxSize) {
                                    detectTransformGestures { _, pan, zoom, rotation ->
                                        val sel = selectedLayer ?: return@detectTransformGestures
                                        if (sel.isLocked) return@detectTransformGestures
                                        val w = canvasPxSize.width.coerceAtLeast(1).toFloat()
                                        val h = canvasPxSize.height.coerceAtLeast(1).toFloat()
                                        updateSelectedLayer { cur ->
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
                            // Custom media background if selected
                            if (sceneStyle == CartoonBackgroundStyle.CUSTOM_MEDIA && !customBgUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = Uri.parse(customBgUri),
                                    contentDescription = "Cartoon custom background",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            // Procedural 2D Scene + Sorted Animated Cartoon Layers
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawIntoCanvas { composeCanvas ->
                                    val native = composeCanvas.nativeCanvas
                                    if (sceneStyle != CartoonBackgroundStyle.CUSTOM_MEDIA || customBgUri.isNullOrBlank()) {
                                        CartoonRenderer.drawSceneBackground(
                                            canvas = native,
                                            width = size.width,
                                            height = size.height,
                                            style = sceneStyle,
                                            timeMs = playheadMs,
                                        )
                                    }
                                    layers.sortedBy { it.zOrder }.forEach { layer ->
                                        CartoonRenderer.drawCartoonLayer(
                                            canvas = native,
                                            width = size.width,
                                            height = size.height,
                                            spec = layer,
                                            globalTimeMs = playheadMs,
                                            audioItems = audioTrackItems,
                                            isSelected = layer.layerId == selectedLayerId,
                                            showKeyframePath = layer.layerId == selectedLayerId,
                                        )
                                    }
                                }
                            }

                            // Top-left live HUD pill
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = NavyVoid.copy(alpha = 0.78f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp),
                            ) {
                                Text(
                                    text = if (selectedLayer != null) {
                                        "${selectedLayer.label}${if (selectedLayer.isLocked) " 🔒" else ""}"
                                    } else {
                                        "Tap a layer to edit"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ProGold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    // Live Scrubber & Audio Lip-Sync Status Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(ElectricBlue)
                                .clickable { isPlaying = !isPlaying }
                                .testTag("cartoon_play_pause_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause cartoon preview" else "Play cartoon preview",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Text(
                            text = TimeFormatter.formatDuration(playheadMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElectricBlueBright,
                        )

                        Slider(
                            value = playheadMs.toFloat().coerceIn(0f, sceneDurationMs.toFloat()),
                            onValueChange = {
                                isPlaying = false
                                playheadMs = it.roundToLong()
                            },
                            valueRange = 0f..sceneDurationMs.coerceAtLeast(1_000L).toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = ProGold,
                                activeTrackColor = ElectricBlueBright,
                                inactiveTrackColor = NavyBorder,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cartoon_timeline_scrubber"),
                        )

                        Text(
                            text = TimeFormatter.formatDuration(sceneDurationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }

                    // Quick Multi-Layer Canvas Controls Bar
                    if (selectedLayer != null) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            item("flip") {
                                CanvasActionPill(
                                    label = "Flip H",
                                    icon = Icons.Rounded.Flip,
                                    tint = ElectricCyan,
                                    active = selectedLayer.flipHorizontal,
                                    onClick = {
                                        if (!selectedLayer.isLocked) {
                                            updateSelectedLayer { it.copy(flipHorizontal = !it.flipHorizontal) }
                                        }
                                    },
                                    tag = "cartoon_action_flip",
                                )
                            }
                            item("fwd") {
                                CanvasActionPill(
                                    label = "Forward",
                                    icon = Icons.Rounded.ArrowUpward,
                                    tint = ProGold,
                                    onClick = { moveZOrder(selectedLayer.layerId, +1) },
                                    tag = "cartoon_action_z_forward",
                                )
                            }
                            item("back") {
                                CanvasActionPill(
                                    label = "Backward",
                                    icon = Icons.Rounded.ArrowDownward,
                                    tint = ProGold,
                                    onClick = { moveZOrder(selectedLayer.layerId, -1) },
                                    tag = "cartoon_action_z_backward",
                                )
                            }
                            item("dup") {
                                CanvasActionPill(
                                    label = "Duplicate",
                                    icon = Icons.Rounded.ContentCopy,
                                    tint = ElectricBlueBright,
                                    onClick = { duplicateLayer(selectedLayer.layerId) },
                                    tag = "cartoon_action_duplicate",
                                )
                            }
                            item("lock") {
                                CanvasActionPill(
                                    label = if (selectedLayer.isLocked) "Unlock" else "Lock",
                                    icon = if (selectedLayer.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    tint = if (selectedLayer.isLocked) StatusCrimson else TextSecondary,
                                    active = selectedLayer.isLocked,
                                    onClick = { updateSelectedLayer { it.copy(isLocked = !it.isLocked) } },
                                    tag = "cartoon_action_lock",
                                )
                            }
                            item("kf") {
                                CanvasActionPill(
                                    label = "+ Keyframe",
                                    icon = Icons.Rounded.AutoAwesome,
                                    tint = ElectricCyan,
                                    onClick = {
                                        val localT = (playheadMs - selectedLayer.startMs).coerceIn(0L, selectedLayer.durationMs)
                                        updateSelectedLayer {
                                            it.withMotionKeyframe(localT, it.posX, it.posY, it.scale, it.rotationDeg)
                                        }
                                    },
                                    tag = "cartoon_action_add_keyframe",
                                )
                            }
                            item("del") {
                                CanvasActionPill(
                                    label = "Delete",
                                    icon = Icons.Rounded.DeleteOutline,
                                    tint = StatusCrimson,
                                    onClick = { deleteLayer(selectedLayer.layerId) },
                                    tag = "cartoon_action_delete",
                                )
                            }
                        }
                    }
                }
            }

            // 3. Inspector Category Tabs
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
                        modifier = Modifier.testTag("cartoon_tab_${tab.id}"),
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
                        CartoonInspectorTab.SCENE -> SceneInspectorPanel(
                            selectedScene = sceneStyle,
                            sceneDurationMs = sceneDurationMs,
                            hasCustomMedia = !customBgUri.isNullOrBlank(),
                            onSelectBuiltIn = { style ->
                                sceneStyle = style
                                backgroundDirty = true
                            },
                            onImportCustomMedia = {
                                customBgPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            onSelectDuration = { dur ->
                                sceneDurationMs = dur
                                backgroundDirty = true
                                if (playheadMs > dur) playheadMs = 0L
                            },
                        )

                        CartoonInspectorTab.CHARACTERS -> CharactersInspectorPanel(
                            selectedCharacter = selectedLayer?.takeIf { it.layerType == CartoonLayerType.CHARACTER },
                            playheadMs = playheadMs,
                            sceneDurationMs = sceneDurationMs,
                            onAddCharacter = { style ->
                                addLayer(
                                    CartoonLayerSpec(
                                        layerId = "char_${System.nanoTime()}",
                                        layerType = CartoonLayerType.CHARACTER,
                                        label = style.label,
                                        startMs = 0L,
                                        durationMs = sceneDurationMs,
                                        posX = (0.30f + (layers.size % 3) * 0.20f).coerceIn(0.2f, 0.8f),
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
                            onUpdateCharacter = { transform -> updateSelectedLayer(transform) },
                        )

                        CartoonInspectorTab.PROPS -> PropsInspectorPanel(
                            selectedCharacter = selectedLayer?.takeIf { it.layerType == CartoonLayerType.CHARACTER },
                            selectedPropLayer = selectedLayer?.takeIf { it.layerType == CartoonLayerType.PROP },
                            sceneDurationMs = sceneDurationMs,
                            playheadMs = playheadMs,
                            onToggleAttachProp = { prop ->
                                updateSelectedLayer { cur ->
                                    val next = if (prop in cur.attachedProps) {
                                        cur.attachedProps - prop
                                    } else {
                                        cur.attachedProps + prop
                                    }
                                    cur.copy(attachedProps = next)
                                }
                            },
                            onAddStandaloneProp = { prop ->
                                addLayer(
                                    CartoonLayerSpec(
                                        layerId = "prop_${System.nanoTime()}",
                                        layerType = CartoonLayerType.PROP,
                                        label = prop.label,
                                        startMs = playheadMs.coerceAtMost((sceneDurationMs - 1_500L).coerceAtLeast(0L)),
                                        durationMs = (sceneDurationMs - playheadMs).coerceIn(1_500L, sceneDurationMs),
                                        posX = 0.68f,
                                        posY = 0.52f,
                                        scale = 0.95f,
                                        propType = prop,
                                        propAccentArgb = prop.defaultAccentArgb,
                                        animationType = CartoonAnimationType.BOUNCE,
                                    )
                                )
                            },
                            onUpdatePropAccent = { argb ->
                                updateSelectedLayer { it.copy(propAccentArgb = argb) }
                            },
                        )

                        CartoonInspectorTab.BUBBLES -> BubblesInspectorPanel(
                            selectedBubble = selectedLayer?.takeIf { it.layerType == CartoonLayerType.SPEECH_BUBBLE },
                            sceneDurationMs = sceneDurationMs,
                            playheadMs = playheadMs,
                            onAddBubble = { style ->
                                val defaultText = when (style) {
                                    CartoonBubbleStyle.COMIC_TITLE -> "EPISODE 1"
                                    CartoonBubbleStyle.SHOUT_BURST -> "WHOA!!"
                                    CartoonBubbleStyle.THOUGHT_CLOUD -> "Hmm... great idea!"
                                    else -> "Let's make a cartoon!"
                                }
                                addLayer(
                                    CartoonLayerSpec(
                                        layerId = "bubble_${System.nanoTime()}",
                                        layerType = CartoonLayerType.SPEECH_BUBBLE,
                                        label = style.label,
                                        startMs = playheadMs.coerceAtMost((sceneDurationMs - 1_500L).coerceAtLeast(0L)),
                                        durationMs = (sceneDurationMs - playheadMs).coerceIn(2_000L, sceneDurationMs),
                                        posX = 0.56f,
                                        posY = 0.24f,
                                        scale = 1.0f,
                                        bubbleStyle = style,
                                        bubbleText = defaultText,
                                        bubbleBgArgb = if (style == CartoonBubbleStyle.COMIC_TITLE) 0xFF0F1A33L else 0xFFFFFFFFL,
                                        bubbleTextArgb = if (style == CartoonBubbleStyle.COMIC_TITLE) 0xFFF5C542L else 0xFF0B1224L,
                                        animationType = CartoonAnimationType.POP_IN_SLIDE_OUT,
                                    )
                                )
                            },
                            onUpdateBubble = { transform -> updateSelectedLayer(transform) },
                        )

                        CartoonInspectorTab.ANIMATE -> AnimateInspectorPanel(
                            selectedLayer = selectedLayer,
                            playheadMs = playheadMs,
                            sceneDurationMs = sceneDurationMs,
                            audioTrackCount = audioTrackItems.size,
                            liveAudioEnergy = liveAudioMouthEnergy,
                            onUpdateLayer = { transform -> updateSelectedLayer(transform) },
                        )

                        CartoonInspectorTab.LAYERS -> LayersInspectorPanel(
                            layers = layers,
                            selectedLayerId = selectedLayerId,
                            onSelect = { selectedLayerId = it },
                            onMoveZ = ::moveZOrder,
                            onToggleLock = { id ->
                                layers = layers.map { if (it.layerId == id) it.copy(isLocked = !it.isLocked) else it }
                            },
                            onDuplicate = ::duplicateLayer,
                            onDelete = ::deleteLayer,
                        )
                    }
                }
            }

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
private fun SceneInspectorPanel(
    selectedScene: CartoonBackgroundStyle,
    sceneDurationMs: Long,
    hasCustomMedia: Boolean,
    onSelectBuiltIn: (CartoonBackgroundStyle) -> Unit,
    onImportCustomMedia: () -> Unit,
    onSelectDuration: (Long) -> Unit,
) {
    Text("Cartoon Scene Backgrounds", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CartoonBackgroundStyle.builtInScenes.forEach { bg ->
            val selected = selectedScene == bg
            FilterChip(
                selected = selected,
                onClick = { onSelectBuiltIn(bg) },
                label = { Text(bg.label) },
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
                modifier = Modifier.testTag("cartoon_bg_${bg.id}"),
            )
        }
    }

    OutlinedButton(
        onClick = onImportCustomMedia,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.75f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("cartoon_import_custom_bg_button"),
    ) {
        Icon(Icons.Rounded.Image, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (hasCustomMedia && selectedScene == CartoonBackgroundStyle.CUSTOM_MEDIA) {
                "Replace Custom Image / Video Background"
            } else {
                "Import Custom Image / Video Background"
            },
            color = ElectricCyan,
        )
    }

    Text("Scene Duration", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(5_000L, 8_000L, 12_000L, 15_000L, 20_000L, 30_000L).forEach { dur ->
            val selected = sceneDurationMs == dur
            FilterChip(
                selected = selected,
                onClick = { onSelectDuration(dur) },
                label = { Text("${dur / 1000L}s") },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = NavySurface,
                    labelColor = TextSecondary,
                    selectedContainerColor = ProGoldContainer,
                    selectedLabelColor = ProGold,
                ),
                modifier = Modifier.testTag("cartoon_duration_${dur / 1000L}s"),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CharactersInspectorPanel(
    selectedCharacter: CartoonLayerSpec?,
    playheadMs: Long,
    sceneDurationMs: Long,
    onAddCharacter: (CartoonCharacterStyle) -> Unit,
    onUpdateCharacter: ((CartoonLayerSpec) -> CartoonLayerSpec) -> Unit,
) {
    Text("Add Cartoon Character", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(CartoonCharacterStyle.entries, key = { it.id }) { style ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NavySurface,
                border = BorderStroke(
                    1.dp,
                    if (selectedCharacter?.characterStyle == style) ProGold else NavyBorder,
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onAddCharacter(style) }
                    .testTag("cartoon_add_char_${style.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                    Text(style.label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    Text(style.subtitle, fontSize = 10.sp, color = TextMuted)
                }
            }
        }
    }

    if (selectedCharacter == null) {
        Text(
            text = "Tap a character on the canvas or add one above to customize outfit colors & expressions.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        return
    }

    Text("Style & Outfit Preset", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CartoonCharacterStyle.entries.forEach { style ->
            val sel = selectedCharacter.characterStyle == style
            FilterChip(
                selected = sel,
                onClick = {
                    onUpdateCharacter {
                        it.copy(
                            characterStyle = style,
                            label = style.label,
                            shirtColorArgb = style.defaultShirtArgb,
                            pantsColorArgb = style.defaultPantsArgb,
                        )
                    }
                },
                label = { Text(style.label, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = NavySurface,
                    labelColor = TextSecondary,
                    selectedContainerColor = ElectricBlueContainer,
                    selectedLabelColor = TextPrimary,
                ),
            )
        }
    }

    // Customizable Skin, Shirt & Hair Colors
    ColorSwatchRow(
        title = "Skin Tone",
        swatches = CartoonPalettes.skinSwatches,
        selectedArgb = selectedCharacter.skinColorArgb,
        onSelect = { c -> onUpdateCharacter { it.copy(skinColorArgb = c) } },
    )
    ColorSwatchRow(
        title = "Shirt / Outfit",
        swatches = CartoonPalettes.shirtSwatches,
        selectedArgb = selectedCharacter.shirtColorArgb,
        onSelect = { c -> onUpdateCharacter { it.copy(shirtColorArgb = c) } },
    )
    ColorSwatchRow(
        title = "Hair Color",
        swatches = CartoonPalettes.hairSwatches,
        selectedArgb = selectedCharacter.hairColorArgb,
        onSelect = { c -> onUpdateCharacter { it.copy(hairColorArgb = c) } },
    )

    // Facial Expressions & Timeline Expression Keyframes
    val localMs = (playheadMs - selectedCharacter.startMs).coerceIn(0L, selectedCharacter.durationMs)
    val currentExpr = selectedCharacter.expressionAt(localMs)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Facial Expression @ ${TimeFormatter.formatDuration(playheadMs)}", style = MaterialTheme.typography.labelMedium, color = ProGold)
        if (selectedCharacter.expressionKeyframes.isNotEmpty()) {
            Text(
                text = "${selectedCharacter.expressionKeyframes.size} keyframes",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan,
            )
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CartoonExpression.entries.forEach { expr ->
            val sel = currentExpr == expr
            FilterChip(
                selected = sel,
                onClick = {
                    onUpdateCharacter { cur ->
                        cur.withExpressionKeyframe(localMs, expr)
                    }
                },
                label = { Text("${expr.badge} ${expr.label}", fontSize = 11.sp) },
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
                modifier = Modifier.testTag("cartoon_expr_${expr.id}"),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PropsInspectorPanel(
    selectedCharacter: CartoonLayerSpec?,
    selectedPropLayer: CartoonLayerSpec?,
    sceneDurationMs: Long,
    playheadMs: Long,
    onToggleAttachProp: (CartoonPropType) -> Unit,
    onAddStandaloneProp: (CartoonPropType) -> Unit,
    onUpdatePropAccent: (Long) -> Unit,
) {
    if (selectedCharacter != null) {
        Text(
            text = "Attach Accessories to '${selectedCharacter.label}'",
            style = MaterialTheme.typography.titleSmall,
            color = ProGold,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CartoonPropType.selectableProps.forEach { prop ->
                val attached = prop in selectedCharacter.attachedProps
                FilterChip(
                    selected = attached,
                    onClick = { onToggleAttachProp(prop) },
                    leadingIcon = if (attached) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    label = { Text(prop.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = NavySurface,
                        labelColor = TextSecondary,
                        selectedContainerColor = ElectricBlueContainer,
                        selectedLabelColor = ElectricCyan,
                    ),
                    modifier = Modifier.testTag("cartoon_attach_prop_${prop.id}"),
                )
            }
        }
    }

    Text(
        text = "Add Standalone Prop Layer (STK Track)",
        style = MaterialTheme.typography.titleSmall,
        color = TextPrimary,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CartoonPropType.selectableProps.forEach { prop ->
            OutlinedButton(
                onClick = { onAddStandaloneProp(prop) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NavyBorder),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("cartoon_add_prop_${prop.id}"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = ProGold, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(prop.label, color = TextPrimary, fontSize = 12.sp)
            }
        }
    }

    if (selectedPropLayer != null) {
        ColorSwatchRow(
            title = "Selected Prop Color",
            swatches = CartoonPalettes.shirtSwatches,
            selectedArgb = selectedPropLayer.propAccentArgb,
            onSelect = onUpdatePropAccent,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BubblesInspectorPanel(
    selectedBubble: CartoonLayerSpec?,
    sceneDurationMs: Long,
    playheadMs: Long,
    onAddBubble: (CartoonBubbleStyle) -> Unit,
    onUpdateBubble: ((CartoonLayerSpec) -> CartoonLayerSpec) -> Unit,
) {
    Text("Add Speech Bubble / Comic Title (TXT Track)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CartoonBubbleStyle.entries.forEach { style ->
            OutlinedButton(
                onClick = { onAddBubble(style) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.65f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("cartoon_add_bubble_${style.id}"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(style.label, color = TextPrimary, fontSize = 11.sp)
            }
        }
    }

    if (selectedBubble != null) {
        OutlinedTextField(
            value = selectedBubble.bubbleText,
            onValueChange = { txt -> onUpdateBubble { it.copy(bubbleText = txt) } },
            label = { Text("Dialogue / Comic Title Text") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ProGold,
                unfocusedBorderColor = NavyBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedLabelColor = ProGold,
                unfocusedLabelColor = TextSecondary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cartoon_bubble_text_input"),
        )

        ColorSwatchRow(
            title = "Bubble Fill",
            swatches = CartoonPalettes.bubbleBgSwatches,
            selectedArgb = selectedBubble.bubbleBgArgb,
            onSelect = { bg ->
                val textColor = if (bg == 0xFF0F1A33L) 0xFFF5C542L else 0xFF0B1224L
                onUpdateBubble { it.copy(bubbleBgArgb = bg, bubbleTextArgb = textColor) }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnimateInspectorPanel(
    selectedLayer: CartoonLayerSpec?,
    playheadMs: Long,
    sceneDurationMs: Long,
    audioTrackCount: Int,
    liveAudioEnergy: Float,
    onUpdateLayer: ((CartoonLayerSpec) -> CartoonLayerSpec) -> Unit,
) {
    if (selectedLayer == null) {
        Text("Select any cartoon layer on the canvas to animate it.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        return
    }

    Text("Animation Preset", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CartoonAnimationType.entries.forEach { anim ->
            val sel = selectedLayer.animationType == anim
            FilterChip(
                selected = sel,
                onClick = { onUpdateLayer { it.copy(animationType = anim) } },
                label = { Text(anim.label, fontSize = 11.sp) },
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
                modifier = Modifier.testTag("cartoon_anim_${anim.id}"),
            )
        }
    }

    // Audio-Reactive Lip-Sync Switch for Characters
    if (selectedLayer.layerType == CartoonLayerType.CHARACTER) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, if (selectedLayer.audioLipSyncEnabled) StatusEmerald else NavyBorder),
            modifier = Modifier.fillMaxWidth(),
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
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Audio Lip-Sync (AUD Track)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Text(
                            text = if (audioTrackCount > 0) {
                                "$audioTrackCount AUD track(s) linked · Mouth ${(liveAudioEnergy * 100).roundToInt()}%"
                            } else {
                                "Auto-links voiceover / audio added in Timeline AUD track"
                            },
                            fontSize = 10.sp,
                            color = TextSecondary,
                        )
                    }
                }
                Switch(
                    checked = selectedLayer.audioLipSyncEnabled,
                    onCheckedChange = { enabled -> onUpdateLayer { it.copy(audioLipSyncEnabled = enabled) } },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NavyVoid,
                        checkedTrackColor = StatusEmerald,
                    ),
                    modifier = Modifier.testTag("cartoon_lipsync_switch"),
                )
            }
        }
    }

    // Start Time & Duration Controls
    Text(
        text = "Timeline Timing: ${TimeFormatter.formatDuration(selectedLayer.startMs)} → ${TimeFormatter.formatDuration(selectedLayer.endMs)}",
        style = MaterialTheme.typography.labelMedium,
        color = ProGold,
    )
    Slider(
        value = selectedLayer.startMs.toFloat().coerceIn(0f, (sceneDurationMs - 500L).coerceAtLeast(100L).toFloat()),
        onValueChange = { newStart ->
            val s = newStart.roundToLong()
            val maxDur = (sceneDurationMs - s).coerceAtLeast(500L)
            onUpdateLayer { it.copy(startMs = s, durationMs = it.durationMs.coerceAtMost(maxDur)) }
        },
        valueRange = 0f..(sceneDurationMs - 500L).coerceAtLeast(100L).toFloat(),
        colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricBlue),
    )
    Text("Layer Duration: ${TimeFormatter.formatDuration(selectedLayer.durationMs)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    Slider(
        value = selectedLayer.durationMs.toFloat().coerceIn(500f, sceneDurationMs.toFloat()),
        onValueChange = { newDur ->
            onUpdateLayer { it.copy(durationMs = newDur.roundToLong().coerceIn(500L, sceneDurationMs)) }
        },
        valueRange = 500f..sceneDurationMs.coerceAtLeast(1_000L).toFloat(),
        colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ProGold),
    )

    // Keyframe Movement Path Controls
    val localMs = (playheadMs - selectedLayer.startMs).coerceIn(0L, selectedLayer.durationMs)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = {
                onUpdateLayer {
                    it.withMotionKeyframe(localMs, it.posX, it.posY, it.scale, it.rotationDeg)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("cartoon_stamp_path_keyframe_button"),
        ) {
            Text("+ Path Keyframe @ ${TimeFormatter.formatDuration(playheadMs)}", fontSize = 11.sp)
        }
        if (selectedLayer.motionKeyframes.isNotEmpty()) {
            OutlinedButton(
                onClick = { onUpdateLayer { it.copy(motionKeyframes = emptyList()) } },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.7f)),
            ) {
                Text("Clear (${selectedLayer.motionKeyframes.size})", color = StatusCrimson, fontSize = 11.sp)
            }
        }
    }

    // Fine Scale & Rotation Sliders
    Text("Scale: ${"%.2f".format(selectedLayer.scale)}x · Rotation: ${selectedLayer.rotationDeg.roundToInt()}°", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    Slider(
        value = selectedLayer.scale,
        onValueChange = { sc -> onUpdateLayer { it.copy(scale = sc) } },
        valueRange = 0.35f..2.2f,
        colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricBlueBright),
    )
    Slider(
        value = selectedLayer.rotationDeg,
        onValueChange = { rot -> onUpdateLayer { it.copy(rotationDeg = rot) } },
        valueRange = -180f..180f,
        colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = StatusViolet),
    )
}

@Composable
private fun LayersInspectorPanel(
    layers: List<CartoonLayerSpec>,
    selectedLayerId: String?,
    onSelect: (String) -> Unit,
    onMoveZ: (String, Int) -> Unit,
    onToggleLock: (String) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    Text("Multi-Layer Stack (Top to Bottom Z-Order)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    if (layers.isEmpty()) {
        Text("No cartoon layers yet. Add a character, prop, or speech bubble.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        return
    }
    layers.sortedByDescending { it.zOrder }.forEach { layer ->
        val selected = layer.layerId == selectedLayerId
        val trackTag = when (layer.layerType) {
            CartoonLayerType.CHARACTER -> "OVL"
            CartoonLayerType.PROP -> "STK"
            CartoonLayerType.SPEECH_BUBBLE -> "TXT"
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (selected) ElectricBlueContainer else NavySurface,
            border = BorderStroke(1.dp, if (selected) ProGold else NavyBorderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onSelect(layer.layerId) }
                .testTag("cartoon_layer_row_${layer.layerId}"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(shape = RoundedCornerShape(5.dp), color = ProGoldContainer) {
                    Text(
                        text = trackTag,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ProGold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = layer.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${layer.animationType.label} · ${TimeFormatter.formatDuration(layer.startMs)}-${TimeFormatter.formatDuration(layer.endMs)}",
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                }
                IconButton(onClick = { onMoveZ(layer.layerId, +1) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Bring forward", tint = TextPrimary, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = { onMoveZ(layer.layerId, -1) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Send backward", tint = TextPrimary, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = { onToggleLock(layer.layerId) }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = if (layer.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = "Lock layer",
                        tint = if (layer.isLocked) StatusCrimson else TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                IconButton(onClick = { onDuplicate(layer.layerId) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate layer", tint = ElectricCyan, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = { onDelete(layer.layerId) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete layer", tint = StatusCrimson, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    title: String,
    swatches: List<Long>,
    selectedArgb: Long,
    onSelect: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.forEach { argb ->
                val sel = argb == selectedArgb
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (sel) 2.5.dp else 1.dp,
                            color = if (sel) ProGold else NavyBorder,
                            shape = CircleShape,
                        )
                        .clickable { onSelect(argb) },
                )
            }
        }
    }
}
