package com.example.cartoon

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.ExportResolution
import com.example.data.local.MediaClipEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.MediaType
import com.example.data.model.TrackType
import com.example.data.repository.ProjectRepository
import com.example.media.ImportedMediaAsset
import com.example.media.MediaImportManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Immutable UI state for NCC PRO Cartoon Studio (Phases 1–10).
 */
data class CartoonEditorUiState(
    val project: ProjectEntity? = null,
    val existingClips: List<MediaClipEntity> = emptyList(),
    val audioTrackItems: List<TimelineTrackItemEntity> = emptyList(),
    val scenes: List<CartoonSceneSpec> = listOf(
        CartoonSceneSpec(
            sceneId = "scene_1",
            name = "Scene 1",
            backgroundStyle = CartoonBackgroundStyle.VILLAGE_HILLS,
            durationMs = 8_000L,
            layers = CartoonLayerSpec.createStarterSceneLayers(8_000L, "scene_1"),
        )
    ),
    val activeSceneIndex: Int = 0,
    val selectedLayerId: String? = null,
    val customBgAsset: ImportedMediaAsset? = null,
    val backgroundDirty: Boolean = true,
    val playheadMs: Long = 0L,
    val isPlaying: Boolean = false,
    val timelineZoom: Float = 1.0f,
    val isSaving: Boolean = false,
    val showExportSheet: Boolean = false,
    val exportConfig: CartoonExportConfig = CartoonExportConfig(),
    val exportState: CartoonExportUiState = CartoonExportUiState.Idle,
    val snackbarMessage: String? = null,
) {
    val activeScene: CartoonSceneSpec
        get() = scenes.getOrElse(activeSceneIndex) { scenes.first() }

    val layers: List<CartoonLayerSpec>
        get() = activeScene.layers

    val sceneDurationMs: Long
        get() = activeScene.durationMs

    val selectedLayer: CartoonLayerSpec?
        get() = layers.firstOrNull { it.layerId == selectedLayerId }

    val selectedCharacter: CartoonLayerSpec?
        get() = selectedLayer?.takeIf { it.layerType == CartoonLayerType.CHARACTER }

    val aspectRatio: AspectRatioPreset
        get() = AspectRatioPreset.fromId(project?.aspectRatio ?: exportConfig.aspectRatio.id)

    fun currentFrameIndex(fps: Int = 30): Int {
        val safeFps = fps.coerceIn(1, 60)
        return ((playheadMs * safeFps) / 1_000L).toInt()
    }
}

/**
 * MVVM ViewModel for Cartoon Studio (Phases 1–10):
 * Centralizes scene/layer state, Phase 6 speech bubbles, Phase 7 animation keyframes,
 * Phase 8 multi-layer timeline transport/zoom/trimming, Phase 9 live preview state,
 * and Phase 10 Media3 MP4 export with mandatory 3s NCC PRO · ARIF SKP outro.
 */
class CartoonEditorViewModel(
    private val projectId: Long,
    private val projectRepository: ProjectRepository,
    private val mediaImportManager: MediaImportManager,
    appContext: Context,
) : ViewModel() {

    private val context = appContext.applicationContext
    private val exporter = CartoonExporter(context, projectRepository)

    private val _uiState = MutableStateFlow(
        CartoonEditorUiState().let { initial ->
            initial.copy(selectedLayerId = initial.activeScene.layers.firstOrNull()?.layerId)
        }
    )
    val uiState: StateFlow<CartoonEditorUiState> = _uiState.asStateFlow()

    init {
        loadProject()
    }

    fun loadProject() {
        viewModelScope.launch {
            val loadedProject = projectRepository.observeProject(projectId).first()
            val clips = projectRepository.getClipsSnapshot(projectId)
            val allTracks = projectRepository.getTrackItemsSnapshot(projectId)
            val audioItems = allTracks.filter { it.trackType == TrackType.AUDIO.id }

            val existingCartoonLayers = allTracks
                .mapNotNull { it.parsedCartoonSpec() }
                .sortedBy { it.zOrder }

            var initialStyle = CartoonBackgroundStyle.VILLAGE_HILLS
            var initialCustomUri: String? = null
            var initialIsVideo = false
            var initialDuration = 8_000L
            var bgDirty = clips.isEmpty()

            if (clips.isNotEmpty()) {
                initialDuration = clips.sumOf { it.durationMs }.coerceIn(5_000L, 60_000L)
                val firstClip = clips.first()
                val matchedBuiltIn = CartoonBackgroundStyle.builtInScenes.firstOrNull {
                    firstClip.displayName.contains(it.label, ignoreCase = true) ||
                        firstClip.uri.contains("scene_${it.id}_", ignoreCase = true)
                }
                if (matchedBuiltIn != null) {
                    initialStyle = matchedBuiltIn
                    bgDirty = false
                } else {
                    initialStyle = CartoonBackgroundStyle.CUSTOM_MEDIA
                    initialCustomUri = firstClip.uri
                    initialIsVideo = firstClip.mediaType == MediaType.VIDEO.id
                    bgDirty = false
                }
            }

            val rebuiltScenes = if (existingCartoonLayers.isNotEmpty()) {
                val grouped = existingCartoonLayers.groupBy { it.sceneId.ifBlank { "scene_1" } }
                grouped.entries.mapIndexed { idx, (sid, sLayers) ->
                    CartoonSceneSpec(
                        sceneId = sid,
                        name = "Scene ${idx + 1}",
                        backgroundStyle = if (idx == 0) initialStyle else CartoonBackgroundStyle.VILLAGE_HILLS,
                        customMediaUri = if (idx == 0) initialCustomUri else null,
                        isVideoBackground = if (idx == 0) initialIsVideo else false,
                        durationMs = initialDuration,
                        layers = sLayers.sortedBy { it.zOrder },
                    )
                }
            } else {
                listOf(
                    CartoonSceneSpec(
                        sceneId = "scene_1",
                        name = "Scene 1",
                        backgroundStyle = initialStyle,
                        customMediaUri = initialCustomUri,
                        isVideoBackground = initialIsVideo,
                        durationMs = initialDuration,
                        layers = CartoonLayerSpec.createStarterSceneLayers(initialDuration, "scene_1"),
                    )
                )
            }

            val projectRatio = AspectRatioPreset.fromId(loadedProject?.aspectRatio ?: AspectRatioPreset.RATIO_9_16.id)
            val safeExportRatio = if (projectRatio in CartoonExportConfig.supportedAspectRatios) {
                projectRatio
            } else {
                AspectRatioPreset.RATIO_9_16
            }

            _uiState.update { cur ->
                cur.copy(
                    project = loadedProject,
                    existingClips = clips,
                    audioTrackItems = audioItems,
                    scenes = rebuiltScenes,
                    activeSceneIndex = 0,
                    selectedLayerId = rebuiltScenes.first().layers.firstOrNull()?.layerId,
                    backgroundDirty = bgDirty,
                    exportConfig = cur.exportConfig.copy(
                        aspectRatio = safeExportRatio,
                        fps = if ((loadedProject?.targetFps ?: 30) >= 60) 60 else 30,
                    ),
                )
            }
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun updateActiveScene(transform: (CartoonSceneSpec) -> CartoonSceneSpec) {
        _uiState.update { state ->
            val updated = state.scenes.mapIndexed { idx, scene ->
                if (idx == state.activeSceneIndex) transform(scene) else scene
            }
            state.copy(scenes = updated)
        }
    }

    private fun updateLayerList(transform: (List<CartoonLayerSpec>) -> List<CartoonLayerSpec>) {
        updateActiveScene { scene -> scene.copy(layers = transform(scene.layers)) }
    }

    // --- Scene Actions (Phase 4) ---

    fun switchScene(index: Int) {
        _uiState.update { state ->
            val clamped = index.coerceIn(0, state.scenes.lastIndex)
            state.copy(
                activeSceneIndex = clamped,
                playheadMs = 0L,
                isPlaying = false,
                selectedLayerId = state.scenes[clamped].layers.firstOrNull()?.layerId,
                backgroundDirty = true,
            )
        }
    }

    fun createScene() {
        _uiState.update { state ->
            val nextNum = state.scenes.size + 1
            val newId = "scene_${System.nanoTime()}"
            val nextBg = CartoonBackgroundStyle.builtInScenes[state.scenes.size % CartoonBackgroundStyle.builtInScenes.size]
            val newScene = CartoonSceneSpec(
                sceneId = newId,
                name = "Scene $nextNum",
                backgroundStyle = nextBg,
                durationMs = 8_000L,
                layers = CartoonLayerSpec.createStarterSceneLayers(8_000L, newId),
            )
            val nextScenes = state.scenes + newScene
            state.copy(
                scenes = nextScenes,
                activeSceneIndex = nextScenes.lastIndex,
                selectedLayerId = newScene.layers.firstOrNull()?.layerId,
                playheadMs = 0L,
                isPlaying = false,
                backgroundDirty = true,
            )
        }
    }

    fun renameScene(index: Int, newName: String) {
        _uiState.update { state ->
            state.copy(
                scenes = state.scenes.mapIndexed { idx, sc ->
                    if (idx == index) sc.copy(name = newName.trim().ifBlank { sc.name }) else sc
                }
            )
        }
    }

    fun duplicateScene(index: Int) {
        _uiState.update { state ->
            val src = state.scenes.getOrNull(index) ?: return@update state
            val newId = "scene_${System.nanoTime()}"
            val dup = src.copy(
                sceneId = newId,
                name = "${src.name} Copy",
                layers = src.layers.map { l ->
                    l.copy(
                        layerId = "dup_${System.nanoTime()}_${l.zOrder}",
                        linkedTrackItemId = null,
                        sceneId = newId,
                    )
                },
            )
            val nextScenes = state.scenes + dup
            state.copy(
                scenes = nextScenes,
                activeSceneIndex = nextScenes.lastIndex,
                selectedLayerId = dup.layers.firstOrNull()?.layerId,
                backgroundDirty = true,
            )
        }
    }

    fun deleteScene(index: Int) {
        _uiState.update { state ->
            if (state.scenes.size <= 1) return@update state
            val remaining = state.scenes.filterIndexed { idx, _ -> idx != index }
            val nextIdx = state.activeSceneIndex.coerceIn(0, remaining.lastIndex)
            state.copy(
                scenes = remaining,
                activeSceneIndex = nextIdx,
                selectedLayerId = remaining[nextIdx].layers.firstOrNull()?.layerId,
                playheadMs = 0L,
                isPlaying = false,
                backgroundDirty = true,
            )
        }
    }

    fun selectBuiltInBackground(style: CartoonBackgroundStyle) {
        _uiState.update { state ->
            val updated = state.scenes.mapIndexed { idx, scene ->
                if (idx == state.activeSceneIndex) {
                    scene.copy(backgroundStyle = style, customMediaUri = null, isVideoBackground = false)
                } else {
                    scene
                }
            }
            state.copy(scenes = updated, backgroundDirty = true)
        }
    }

    fun importBackgroundUri(uri: Uri) {
        viewModelScope.launch {
            val imported = mediaImportManager.importUris(projectId, listOf(uri)).firstOrNull()
            if (imported != null) {
                val isVid = imported.mediaType == MediaType.VIDEO
                _uiState.update { state ->
                    val nextDur = if (isVid && imported.durationMs >= 2_000L) {
                        imported.durationMs.coerceAtMost(60_000L)
                    } else {
                        state.sceneDurationMs
                    }
                    val updated = state.scenes.mapIndexed { idx, scene ->
                        if (idx == state.activeSceneIndex) {
                            scene.copy(
                                backgroundStyle = CartoonBackgroundStyle.CUSTOM_MEDIA,
                                customMediaUri = imported.uri,
                                isVideoBackground = isVid,
                                durationMs = nextDur,
                            )
                        } else {
                            scene
                        }
                    }
                    state.copy(
                        scenes = updated,
                        customBgAsset = imported,
                        backgroundDirty = true,
                        snackbarMessage = "Background loaded: ${imported.displayName}",
                    )
                }
            } else {
                _uiState.update { it.copy(snackbarMessage = "Could not import selected background media") }
            }
        }
    }

    fun selectSceneDuration(durationMs: Long) {
        val clamped = durationMs.coerceIn(3_000L, 60_000L)
        _uiState.update { state ->
            val updated = state.scenes.mapIndexed { idx, scene ->
                if (idx == state.activeSceneIndex) scene.copy(durationMs = clamped) else scene
            }
            state.copy(
                scenes = updated,
                backgroundDirty = true,
                playheadMs = state.playheadMs.coerceAtMost(clamped),
            )
        }
    }

    // --- Layer Actions (Phases 2, 5, 6) ---

    fun selectLayer(layerId: String?) {
        _uiState.update { it.copy(selectedLayerId = layerId) }
    }

    fun updateSelectedLayer(transform: (CartoonLayerSpec) -> CartoonLayerSpec) {
        _uiState.update { state ->
            val targetId = state.selectedLayerId ?: return@update state
            val updatedScenes = state.scenes.mapIndexed { idx, scene ->
                if (idx == state.activeSceneIndex) {
                    scene.copy(layers = scene.layers.map { if (it.layerId == targetId) transform(it) else it })
                } else {
                    scene
                }
            }
            state.copy(scenes = updatedScenes)
        }
    }

    fun addLayer(newSpec: CartoonLayerSpec) {
        _uiState.update { state ->
            val curScene = state.activeScene
            val nextZ = (curScene.layers.maxOfOrNull { it.zOrder } ?: -1) + 1
            val normalized = newSpec.copy(zOrder = nextZ, sceneId = curScene.sceneId)
            val updatedScenes = state.scenes.mapIndexed { idx, scene ->
                if (idx == state.activeSceneIndex) scene.copy(layers = scene.layers + normalized) else scene
            }
            state.copy(scenes = updatedScenes, selectedLayerId = normalized.layerId)
        }
    }

    fun addLayerByType(type: CartoonLayerType) {
        val state = _uiState.value
        val durMax = state.sceneDurationMs
        val start = state.playheadMs.coerceAtMost((durMax - 1_500L).coerceAtLeast(0L))
        val dur = (durMax - start).coerceIn(1_500L, durMax)
        val layers = state.layers
        val spec = when (type) {
            CartoonLayerType.BACKGROUND -> CartoonLayerSpec(
                layerId = "bg_${System.nanoTime()}",
                layerType = CartoonLayerType.BACKGROUND,
                label = "Background Card",
                startMs = 0L,
                durationMs = durMax,
                posX = 0.50f,
                posY = 0.50f,
                scale = 1.0f,
                backgroundStyle = state.activeScene.backgroundStyle,
            )
            CartoonLayerType.CHARACTER -> {
                val style = CartoonCharacterStyle.entries[
                    layers.count { it.layerType == CartoonLayerType.CHARACTER } % CartoonCharacterStyle.entries.size
                ]
                CartoonLayerSpec(
                    layerId = "char_${System.nanoTime()}",
                    layerType = CartoonLayerType.CHARACTER,
                    label = style.label,
                    startMs = 0L,
                    durationMs = durMax,
                    posX = (0.30f + (layers.size % 3) * 0.20f).coerceIn(0.2f, 0.8f),
                    posY = 0.66f,
                    scale = 1.0f,
                    characterStyle = style,
                    skinColorArgb = style.defaultSkinArgb,
                    shirtColorArgb = style.defaultShirtArgb,
                    hairColorArgb = style.defaultHairArgb,
                    pantsColorArgb = style.defaultPantsArgb,
                )
            }
            CartoonLayerType.PROP -> CartoonLayerSpec(
                layerId = "prop_${System.nanoTime()}",
                layerType = CartoonLayerType.PROP,
                label = CartoonPropType.MEGAPHONE.label,
                startMs = start,
                durationMs = dur,
                posX = 0.68f,
                posY = 0.52f,
                scale = 0.95f,
                propType = CartoonPropType.MEGAPHONE,
                propAccentArgb = CartoonPropType.MEGAPHONE.defaultAccentArgb,
            )
            CartoonLayerType.SPEECH_BUBBLE -> createDefaultBubbleSpec(
                style = CartoonBubbleStyle.SPEECH_LEFT,
                startMs = start,
                durationMs = dur,
            )
            CartoonLayerType.TEXT -> CartoonLayerSpec(
                layerId = "text_${System.nanoTime()}",
                layerType = CartoonLayerType.TEXT,
                label = "Title Text",
                startMs = start,
                durationMs = dur,
                posX = 0.50f,
                posY = 0.16f,
                bubbleText = "SCENE TITLE",
                bubbleTextArgb = 0xFFF5C542L,
                bubbleFontSizeSp = 22f,
            )
            CartoonLayerType.AUDIO -> CartoonLayerSpec(
                layerId = "audio_${System.nanoTime()}",
                layerType = CartoonLayerType.AUDIO,
                label = "Voiceover Cue",
                startMs = start,
                durationMs = dur,
                posX = 0.50f,
                posY = 0.86f,
                audioVolume = 1.0f,
            )
            CartoonLayerType.VIDEO -> CartoonLayerSpec(
                layerId = "video_${System.nanoTime()}",
                layerType = CartoonLayerType.VIDEO,
                label = "Video PiP Clip",
                startMs = start,
                durationMs = dur,
                posX = 0.72f,
                posY = 0.28f,
                scale = 0.85f,
            )
        }
        addLayer(spec)
    }

    fun addBubbleLayer(style: CartoonBubbleStyle) {
        val state = _uiState.value
        val durMax = state.sceneDurationMs
        val start = state.playheadMs.coerceAtMost((durMax - 1_500L).coerceAtLeast(0L))
        val dur = (durMax - start).coerceIn(2_000L, durMax)
        addLayer(createDefaultBubbleSpec(style = style, startMs = start, durationMs = dur))
    }

    private fun createDefaultBubbleSpec(
        style: CartoonBubbleStyle,
        startMs: Long,
        durationMs: Long,
    ): CartoonLayerSpec {
        val defaultText = when (style) {
            CartoonBubbleStyle.COMIC_TITLE -> "EPISODE 1"
            CartoonBubbleStyle.SHOUT_BURST -> "WHOA!!"
            CartoonBubbleStyle.THOUGHT_CLOUD -> "Hmm... great idea!"
            CartoonBubbleStyle.ROUNDED_BUBBLE -> "Smooth cartoon dialogue!"
            CartoonBubbleStyle.RECTANGULAR_BUBBLE -> "NARRATOR: Meanwhile..."
            CartoonBubbleStyle.CUSTOM_TEXT_BUBBLE -> "Custom Caption"
            else -> "Let's make a cartoon!"
        }
        val bg = when (style) {
            CartoonBubbleStyle.COMIC_TITLE -> 0xFF0F1A33L
            CartoonBubbleStyle.SHOUT_BURST -> 0xFFFFF0A6L
            CartoonBubbleStyle.RECTANGULAR_BUBBLE -> 0xFFEAF6FFL
            else -> 0xFFFFFFFFL
        }
        val fg = if (style == CartoonBubbleStyle.COMIC_TITLE) 0xFFF5C542L else 0xFF0B1224L
        val border = if (style == CartoonBubbleStyle.COMIC_TITLE) 0xFFF5C542L else 0xFF0E172BL
        return CartoonLayerSpec(
            layerId = "bubble_${System.nanoTime()}",
            layerType = CartoonLayerType.SPEECH_BUBBLE,
            label = style.label,
            startMs = startMs,
            durationMs = durationMs,
            posX = 0.56f,
            posY = 0.24f,
            scale = 1.0f,
            bubbleStyle = style,
            bubbleText = defaultText,
            bubbleBgArgb = bg,
            bubbleTextArgb = fg,
            bubbleBorderArgb = border,
            bubbleFontSizeSp = 18f,
            animationType = CartoonAnimationType.POP_IN_SLIDE_OUT,
        )
    }

    fun moveZOrder(layerId: String, delta: Int) {
        updateLayerList { list ->
            val sorted = list.sortedBy { it.zOrder }.toMutableList()
            val idx = sorted.indexOfFirst { it.layerId == layerId }
            if (idx == -1) return@updateLayerList list
            val newIdx = (idx + delta).coerceIn(0, sorted.lastIndex)
            if (newIdx == idx) return@updateLayerList list
            val moved = sorted.removeAt(idx)
            sorted.add(newIdx, moved)
            sorted.mapIndexed { i, item -> item.copy(zOrder = i) }
        }
    }

    fun duplicateLayer(layerId: String) {
        _uiState.update { state ->
            val src = state.layers.firstOrNull { it.layerId == layerId } ?: return@update state
            val copy = src.copy(
                layerId = "cartoon_${System.nanoTime()}",
                linkedTrackItemId = null,
                label = "${src.label} Copy",
                posX = (src.posX + 0.08f).coerceIn(0.10f, 0.90f),
                posY = (src.posY + 0.05f).coerceIn(0.10f, 0.90f),
                isLocked = false,
                zOrder = (state.layers.maxOfOrNull { it.zOrder } ?: 0) + 1,
                sceneId = state.activeScene.sceneId,
            )
            val updatedScenes = state.scenes.mapIndexed { idx, scene ->
                if (idx == state.activeSceneIndex) scene.copy(layers = scene.layers + copy) else scene
            }
            state.copy(scenes = updatedScenes, selectedLayerId = copy.layerId)
        }
    }

    fun deleteLayer(layerId: String) {
        _uiState.update { state ->
            val remaining = state.layers.filterNot { it.layerId == layerId }
            val updatedScenes = state.scenes.mapIndexed { idx, scene ->
                if (idx == state.activeSceneIndex) scene.copy(layers = remaining) else scene
            }
            val nextSelected = if (state.selectedLayerId == layerId) {
                remaining.lastOrNull()?.layerId
            } else {
                state.selectedLayerId
            }
            state.copy(scenes = updatedScenes, selectedLayerId = nextSelected)
        }
    }

    fun toggleLayerVisible(layerId: String) {
        updateLayerList { list ->
            list.map { if (it.layerId == layerId) it.copy(isVisible = !it.isVisible) else it }
        }
    }

    fun toggleLayerLock(layerId: String) {
        updateLayerList { list ->
            list.map { if (it.layerId == layerId) it.copy(isLocked = !it.isLocked) else it }
        }
    }

    fun renameLayer(layerId: String, newLabel: String) {
        val cleaned = newLabel.trim()
        if (cleaned.isEmpty()) return
        updateLayerList { list ->
            list.map { if (it.layerId == layerId) it.copy(label = cleaned) else it }
        }
    }

    // --- Phase 7: Keyframe & Animation Timing Actions ---

    fun recordMotionKeyframeAtPlayhead(easing: CartoonKeyframeEasing = CartoonKeyframeEasing.EASE_IN_OUT) {
        val state = _uiState.value
        val selected = state.selectedLayer ?: return
        val localMs = (state.playheadMs - selected.startMs).coerceIn(0L, selected.durationMs)
        updateSelectedLayer { cur ->
            cur.withMotionKeyframe(
                timeOffsetMs = localMs,
                px = cur.posX,
                py = cur.posY,
                sc = cur.scale,
                rot = cur.rotationDeg,
                op = cur.opacity,
                ease = easing,
            )
        }
    }

    fun deleteMotionKeyframeAtPlayhead() {
        val state = _uiState.value
        val selected = state.selectedLayer ?: return
        val localMs = (state.playheadMs - selected.startMs).coerceIn(0L, selected.durationMs)
        updateSelectedLayer { cur -> cur.withoutMotionKeyframeNear(localMs) }
    }

    fun clearMotionKeyframes() {
        updateSelectedLayer { cur -> cur.copy(motionKeyframes = emptyList()) }
    }

    fun jumpToPreviousKeyframe() {
        val state = _uiState.value
        val selected = state.selectedLayer ?: return
        val localMs = (state.playheadMs - selected.startMs).coerceIn(0L, selected.durationMs)
        val prev = selected.motionKeyframes
            .sortedBy { it.timeOffsetMs }
            .lastOrNull { it.timeOffsetMs < localMs - 30L }
            ?: selected.motionKeyframes.minByOrNull { it.timeOffsetMs }
            ?: return
        seekTo((selected.startMs + prev.timeOffsetMs).coerceIn(0L, state.sceneDurationMs))
    }

    fun jumpToNextKeyframe() {
        val state = _uiState.value
        val selected = state.selectedLayer ?: return
        val localMs = (state.playheadMs - selected.startMs).coerceIn(0L, selected.durationMs)
        val next = selected.motionKeyframes
            .sortedBy { it.timeOffsetMs }
            .firstOrNull { it.timeOffsetMs > localMs + 30L }
            ?: selected.motionKeyframes.maxByOrNull { it.timeOffsetMs }
            ?: return
        seekTo((selected.startMs + next.timeOffsetMs).coerceIn(0L, state.sceneDurationMs))
    }

    fun updateLayerTiming(layerId: String, newStartMs: Long, newDurationMs: Long) {
        val sceneDur = _uiState.value.sceneDurationMs
        val clampedStart = newStartMs.coerceIn(0L, (sceneDur - 400L).coerceAtLeast(0L))
        val maxDur = (sceneDur - clampedStart).coerceAtLeast(400L)
        val clampedDur = newDurationMs.coerceIn(400L, maxDur)
        updateLayerList { list ->
            list.map { if (it.layerId == layerId) it.copy(startMs = clampedStart, durationMs = clampedDur) else it }
        }
    }

    // --- Phase 8: Timeline Transport, Frame Stepping, Zoom, Trimming & Clip Move ---

    fun seekTo(ms: Long) {
        _uiState.update { state ->
            state.copy(
                isPlaying = false,
                playheadMs = ms.coerceIn(0L, state.sceneDurationMs),
            )
        }
    }

    fun stepFrame(deltaFrames: Int, fps: Int = 30) {
        val stepMs = (1_000L / fps.coerceIn(1, 60)).coerceAtLeast(16L)
        val target = (_uiState.value.playheadMs + deltaFrames * stepMs).coerceIn(0L, _uiState.value.sceneDurationMs)
        seekTo(target)
    }

    fun togglePlayPause() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun setPlaying(playing: Boolean) {
        _uiState.update { it.copy(isPlaying = playing) }
    }

    fun advancePlayhead(deltaMs: Long) {
        _uiState.update { state ->
            if (!state.isPlaying) return@update state
            val next = state.playheadMs + deltaMs.coerceIn(1L, 100L)
            state.copy(playheadMs = if (next >= state.sceneDurationMs) 0L else next)
        }
    }

    fun setTimelineZoom(zoom: Float) {
        _uiState.update { it.copy(timelineZoom = zoom.coerceIn(0.6f, 3.0f)) }
    }

    fun zoomTimelineBy(delta: Float) {
        setTimelineZoom(_uiState.value.timelineZoom + delta)
    }

    fun trimLayerStart(layerId: String, deltaMs: Long) {
        val state = _uiState.value
        val layer = state.layers.firstOrNull { it.layerId == layerId } ?: return
        val newStart = (layer.startMs + deltaMs).coerceIn(0L, (layer.endMs - 400L).coerceAtLeast(0L))
        val newDur = (layer.endMs - newStart).coerceAtLeast(400L)
        updateLayerTiming(layerId, newStart, newDur)
    }

    fun trimLayerEnd(layerId: String, deltaMs: Long) {
        val state = _uiState.value
        val layer = state.layers.firstOrNull { it.layerId == layerId } ?: return
        val maxDur = (state.sceneDurationMs - layer.startMs).coerceAtLeast(400L)
        val newDur = (layer.durationMs + deltaMs).coerceIn(400L, maxDur)
        updateLayerTiming(layerId, layer.startMs, newDur)
    }

    fun moveLayerTiming(layerId: String, deltaMs: Long) {
        val state = _uiState.value
        val layer = state.layers.firstOrNull { it.layerId == layerId } ?: return
        val maxStart = (state.sceneDurationMs - layer.durationMs).coerceAtLeast(0L)
        val newStart = (layer.startMs + deltaMs).coerceIn(0L, maxStart)
        updateLayerTiming(layerId, newStart, layer.durationMs)
    }

    // --- Phase 10: Export Sheet & Real MP4 Pipeline ---

    fun openExportSheet() {
        _uiState.update { it.copy(isPlaying = false, showExportSheet = true) }
    }

    fun closeExportSheet() {
        val currentExport = _uiState.value.exportState
        if (currentExport is CartoonExportUiState.Exporting || currentExport is CartoonExportUiState.Preparing) {
            return
        }
        _uiState.update { it.copy(showExportSheet = false, exportState = CartoonExportUiState.Idle) }
    }

    fun updateExportAspectRatio(ratio: AspectRatioPreset) {
        _uiState.update { state ->
            state.copy(exportConfig = state.exportConfig.copy(aspectRatio = ratio))
        }
    }

    fun updateExportResolution(resolution: ExportResolution) {
        _uiState.update { state ->
            state.copy(exportConfig = state.exportConfig.copy(resolution = resolution))
        }
    }

    fun updateExportFps(fps: Int) {
        _uiState.update { state ->
            state.copy(exportConfig = state.exportConfig.copy(fps = if (fps >= 60) 60 else 30))
        }
    }

    fun startMp4Export() {
        val state = _uiState.value
        if (state.exportState is CartoonExportUiState.Exporting || state.exportState is CartoonExportUiState.Preparing) {
            return
        }
        _uiState.update { it.copy(isPlaying = false, exportState = CartoonExportUiState.Preparing("Initializing Cartoon MP4 export…")) }
        viewModelScope.launch {
            exporter.exportCartoonScene(
                projectId = projectId,
                projectTitle = state.project?.title ?: "Cartoon Studio",
                scene = state.activeScene,
                customBgAsset = state.customBgAsset,
                existingClips = state.existingClips,
                backgroundDirty = state.backgroundDirty,
                config = state.exportConfig,
                onStateChange = { newExportState ->
                    _uiState.update { cur ->
                        cur.copy(
                            exportState = newExportState,
                            backgroundDirty = if (newExportState is CartoonExportUiState.Completed) false else cur.backgroundDirty,
                        )
                    }
                },
            )
        }
    }

    fun cancelExport() {
        exporter.cancel()
        _uiState.update { it.copy(exportState = CartoonExportUiState.Idle) }
    }

    fun commitSceneToProject(afterCommit: (Long) -> Unit) {
        val state = _uiState.value
        if (state.isSaving) return
        _uiState.update { it.copy(isPlaying = false, isSaving = true) }
        viewModelScope.launch {
            try {
                val scene = state.activeScene
                val aspectRatio = state.aspectRatio
                val bgAsset: ImportedMediaAsset? = when {
                    scene.backgroundStyle == CartoonBackgroundStyle.CUSTOM_MEDIA && state.customBgAsset != null -> {
                        val a = state.customBgAsset
                        if (a.mediaType == MediaType.PHOTO) a.copy(durationMs = scene.durationMs) else a
                    }
                    state.backgroundDirty || state.existingClips.isEmpty() -> {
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
                            style = if (scene.backgroundStyle == CartoonBackgroundStyle.CUSTOM_MEDIA) {
                                CartoonBackgroundStyle.VILLAGE_HILLS
                            } else {
                                scene.backgroundStyle
                            },
                            width = w,
                            height = h,
                        )
                        ImportedMediaAsset(
                            uri = Uri.fromFile(file).toString(),
                            displayName = "Cartoon · ${scene.backgroundStyle.label}",
                            mediaType = MediaType.PHOTO,
                            durationMs = scene.durationMs,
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
                    replaceFirstClipWithBackground = state.backgroundDirty && state.existingClips.isNotEmpty(),
                    cartoonLayers = scene.layers,
                )
                _uiState.update { it.copy(backgroundDirty = false, isSaving = false) }
                afterCommit(projectId)
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        snackbarMessage = "Failed to save cartoon scene: ${t.message ?: "error"}",
                    )
                }
            }
        }
    }

    override fun onCleared() {
        exporter.cancel()
        super.onCleared()
    }

    class Factory(
        private val projectId: Long,
        private val projectRepository: ProjectRepository,
        private val mediaImportManager: MediaImportManager,
        private val appContext: Context,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CartoonEditorViewModel(
                projectId = projectId,
                projectRepository = projectRepository,
                mediaImportManager = mediaImportManager,
                appContext = appContext,
            ) as T
        }
    }
}
