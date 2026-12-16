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
import com.example.media.audio.AudioWaveformExtractor
import com.example.media.audio.SoundEffectSynthesizer
import com.example.media.audio.StudioSoundEffect
import com.example.media.audio.VoiceRecorderManager
import com.example.media.audio.VoiceRecorderState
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
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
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
    private val voiceRecorderManager = VoiceRecorderManager(context)
    val voiceRecorderState: StateFlow<VoiceRecorderState> = voiceRecorderManager.state

    private data class SceneHistorySnapshot(
        val scenes: List<CartoonSceneSpec>,
        val activeSceneIndex: Int,
        val selectedLayerId: String?,
    )

    private val undoStack = ArrayDeque<SceneHistorySnapshot>()
    private val redoStack = ArrayDeque<SceneHistorySnapshot>()
    private val maxHistoryDepth = 24

    private val _uiState = MutableStateFlow(
        CartoonEditorUiState().let { initial ->
            initial.copy(selectedLayerId = initial.activeScene.layers.firstOrNull()?.layerId)
        }
    )
    val uiState: StateFlow<CartoonEditorUiState> = _uiState.asStateFlow()

    init {
        loadProject()
    }

    private fun pushUndoSnapshot() {
        val cur = _uiState.value
        undoStack.addLast(
            SceneHistorySnapshot(
                scenes = cur.scenes,
                activeSceneIndex = cur.activeSceneIndex,
                selectedLayerId = cur.selectedLayerId,
            )
        )
        while (undoStack.size > maxHistoryDepth) undoStack.removeFirst()
        redoStack.clear()
        _uiState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = false) }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        val cur = _uiState.value
        redoStack.addLast(
            SceneHistorySnapshot(
                scenes = cur.scenes,
                activeSceneIndex = cur.activeSceneIndex,
                selectedLayerId = cur.selectedLayerId,
            )
        )
        _uiState.update {
            it.copy(
                scenes = prev.scenes,
                activeSceneIndex = prev.activeSceneIndex.coerceIn(0, prev.scenes.lastIndex),
                selectedLayerId = prev.selectedLayerId,
                backgroundDirty = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                snackbarMessage = "Undid last change",
            )
        }
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        val cur = _uiState.value
        undoStack.addLast(
            SceneHistorySnapshot(
                scenes = cur.scenes,
                activeSceneIndex = cur.activeSceneIndex,
                selectedLayerId = cur.selectedLayerId,
            )
        )
        _uiState.update {
            it.copy(
                scenes = next.scenes,
                activeSceneIndex = next.activeSceneIndex.coerceIn(0, next.scenes.lastIndex),
                selectedLayerId = next.selectedLayerId,
                backgroundDirty = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                snackbarMessage = "Redid change",
            )
        }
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
                val keepUserEdits = undoStack.isNotEmpty()
                cur.copy(
                    project = loadedProject,
                    existingClips = clips,
                    audioTrackItems = audioItems,
                    scenes = if (keepUserEdits) cur.scenes else rebuiltScenes,
                    activeSceneIndex = if (keepUserEdits) cur.activeSceneIndex else 0,
                    selectedLayerId = if (keepUserEdits) cur.selectedLayerId else rebuiltScenes.first().layers.firstOrNull()?.layerId,
                    backgroundDirty = if (keepUserEdits) true else bgDirty,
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

    fun applyStoryTemplate(template: CartoonStoryTemplate) {
        pushUndoSnapshot()
        _uiState.update { state ->
            val activeId = state.activeScene.sceneId
            val built = template.buildScene(sceneId = activeId)
            val updated = state.scenes.mapIndexed { idx, scene ->
                if (idx == state.activeSceneIndex) built else scene
            }
            state.copy(
                scenes = updated,
                selectedLayerId = built.layers.firstOrNull()?.layerId,
                playheadMs = 0L,
                isPlaying = false,
                backgroundDirty = true,
                snackbarMessage = "Loaded story scene: ${template.title}",
            )
        }
    }

    fun deleteScene(index: Int) {
        if (_uiState.value.scenes.size <= 1) return
        pushUndoSnapshot()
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
                snackbarMessage = "Scene deleted",
            )
        }
    }

    fun selectBuiltInBackground(style: CartoonBackgroundStyle) {
        pushUndoSnapshot()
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
        pushUndoSnapshot()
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

    fun addStoryPropLayer(prop: CartoonPropType) {
        val state = _uiState.value
        val durMax = state.sceneDurationMs
        val start = state.playheadMs.coerceAtMost((durMax - 1_200L).coerceAtLeast(0L))
        val dur = (durMax - start).coerceIn(1_500L, durMax)
        val (coords, anim) = when (prop) {
            CartoonPropType.OFFICE_DESK -> floatArrayOf(0.50f, 0.80f, 1.75f) to CartoonAnimationType.IDLE_BREATHING
            CartoonPropType.COMPUTER_MONITOR -> floatArrayOf(0.72f, 0.60f, 1.05f) to CartoonAnimationType.IDLE_BREATHING
            CartoonPropType.PHONE -> floatArrayOf(0.58f, 0.44f, 0.92f) to CartoonAnimationType.BOUNCE
            CartoonPropType.LAPTOP -> floatArrayOf(0.60f, 0.58f, 1.05f) to CartoonAnimationType.IDLE_BREATHING
            CartoonPropType.DUKAAN_SHOP -> floatArrayOf(0.50f, 0.56f, 1.48f) to CartoonAnimationType.IDLE_BREATHING
            CartoonPropType.CHAIR -> floatArrayOf(0.38f, 0.68f, 1.02f) to CartoonAnimationType.IDLE_BREATHING
            CartoonPropType.TREE -> floatArrayOf(0.80f, 0.54f, 1.38f) to CartoonAnimationType.IDLE_BREATHING
            CartoonPropType.RED_X_MARK -> floatArrayOf(0.74f, 0.26f, 0.90f) to CartoonAnimationType.SHAKE_REACTION
            CartoonPropType.FILE_WINDOW -> floatArrayOf(0.66f, 0.34f, 1.12f) to CartoonAnimationType.POP_IN_SLIDE_OUT
            CartoonPropType.CHECK_MARK -> floatArrayOf(0.74f, 0.26f, 0.88f) to CartoonAnimationType.BOUNCE
            CartoonPropType.ALERT_POPUP -> floatArrayOf(0.66f, 0.30f, 1.04f) to CartoonAnimationType.POP_IN_SLIDE_OUT
            CartoonPropType.ARROW_POINTER -> floatArrayOf(0.54f, 0.38f, 0.92f) to CartoonAnimationType.BOUNCE
            CartoonPropType.CHAT_CARD -> floatArrayOf(0.68f, 0.42f, 1.00f) to CartoonAnimationType.SLIDE
            else -> floatArrayOf(0.68f, 0.52f, 0.95f) to CartoonAnimationType.POP_IN_SLIDE_OUT
        }
        addLayer(
            CartoonLayerSpec(
                layerId = "prop_${prop.id}_${System.nanoTime()}",
                layerType = CartoonLayerType.PROP,
                label = prop.label,
                startMs = start,
                durationMs = dur,
                posX = coords[0],
                posY = coords[1],
                scale = coords[2],
                propType = prop,
                propAccentArgb = prop.defaultAccentArgb,
                animationType = anim,
            )
        )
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
        val exists = _uiState.value.layers.any { it.layerId == layerId }
        if (!exists) return
        pushUndoSnapshot()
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
            state.copy(
                scenes = updatedScenes,
                selectedLayerId = copy.layerId,
                snackbarMessage = "Duplicated ${src.label}",
            )
        }
    }

    fun addReadyMadeActor(actor: CartoonReadyMadeActor) {
        val state = _uiState.value
        val curScene = state.activeScene
        val existingActors = curScene.layers.count { it.layerType == CartoonLayerType.CHARACTER }
        val slots = floatArrayOf(0.28f, 0.70f, 0.50f, 0.18f, 0.82f)
        val targetX = slots[existingActors % slots.size]
        val targetY = (actor.defaultPosY - (existingActors / slots.size) * 0.04f).coerceIn(0.45f, 0.84f)
        val nextZ = (curScene.layers.maxOfOrNull { it.zOrder } ?: -1) + 1
        val newSpec = actor.toLayerSpec(
            sceneId = curScene.sceneId,
            startMs = 0L,
            durationMs = curScene.durationMs,
            posX = targetX,
            posY = targetY,
            zOrder = nextZ,
        )
        addLayer(newSpec)
        _uiState.update { it.copy(snackbarMessage = "Added ${actor.bilingualLabel} to scene") }
    }

    fun splitSelectedLayerAtPlayhead() {
        val cur = _uiState.value
        val target = cur.selectedLayer ?: return
        if (target.isLocked) {
            _uiState.update { it.copy(snackbarMessage = "Unlock ${target.label} before splitting") }
            return
        }
        val minPartMs = 400L
        if (target.durationMs < minPartMs * 2) {
            _uiState.update { it.copy(snackbarMessage = "Clip is too short to split") }
            return
        }
        val splitTimeMs = if (cur.playheadMs in (target.startMs + minPartMs)..(target.endMs - minPartMs)) {
            cur.playheadMs
        } else {
            target.startMs + target.durationMs / 2L
        }
        val leftDuration = (splitTimeMs - target.startMs).coerceAtLeast(minPartMs)
        val rightDuration = (target.endMs - splitTimeMs).coerceAtLeast(minPartMs)

        pushUndoSnapshot()
        _uiState.update { state ->
            val leftPart = target.copy(
                durationMs = leftDuration,
                expressionKeyframes = target.expressionKeyframes.filter { it.timeOffsetMs < leftDuration },
                motionKeyframes = target.motionKeyframes.filter { it.timeOffsetMs <= leftDuration },
            )
            val rightPart = target.copy(
                layerId = "${target.layerId}_part2_${System.nanoTime()}",
                linkedTrackItemId = null,
                label = "${target.label} (2)",
                startMs = splitTimeMs,
                durationMs = rightDuration,
                zOrder = (state.layers.maxOfOrNull { it.zOrder } ?: target.zOrder) + 1,
                expressionKeyframes = target.expressionKeyframes
                    .filter { it.timeOffsetMs >= leftDuration }
                    .map { it.copy(timeOffsetMs = (it.timeOffsetMs - leftDuration).coerceAtLeast(0L)) },
                motionKeyframes = target.motionKeyframes
                    .filter { it.timeOffsetMs >= leftDuration }
                    .map { it.copy(timeOffsetMs = (it.timeOffsetMs - leftDuration).coerceAtLeast(0L)) },
            )
            val nextLayers = state.layers.flatMap { layer ->
                if (layer.layerId == target.layerId) listOf(leftPart, rightPart) else listOf(layer)
            }
            val updatedScenes = state.scenes.mapIndexed { idx, scene ->
                if (idx == state.activeSceneIndex) scene.copy(layers = nextLayers) else scene
            }
            state.copy(
                scenes = updatedScenes,
                selectedLayerId = rightPart.layerId,
                snackbarMessage = "Split ${target.label} into 2 clips",
            )
        }
    }

    fun assignAudioToLayer(layerId: String, audioTrackId: Long?) {
        val target = _uiState.value.layers.firstOrNull { it.layerId == layerId } ?: return
        pushUndoSnapshot()
        _uiState.update { state ->
            val updatedScenes = state.scenes.mapIndexed { idx, scene ->
                if (idx == state.activeSceneIndex) {
                    scene.copy(
                        layers = scene.layers.map { layer ->
                            if (layer.layerId == layerId) {
                                layer.copy(
                                    assignedAudioTrackId = audioTrackId,
                                    audioLipSyncEnabled = if (audioTrackId != null) true else layer.audioLipSyncEnabled,
                                    mouthFlapEnabled = if (audioTrackId != null) true else layer.mouthFlapEnabled,
                                )
                            } else {
                                layer
                            }
                        }
                    )
                } else {
                    scene
                }
            }
            val msg = if (audioTrackId != null) {
                "Linked voiceover to ${target.label} for lip-sync"
            } else {
                "Cleared voiceover link for ${target.label}"
            }
            state.copy(scenes = updatedScenes, snackbarMessage = msg)
        }
    }

    fun applyQuickAction(action: CartoonAnimationType) {
        _uiState.value.selectedLayer ?: return
        pushUndoSnapshot()
        updateSelectedLayer { layer ->
            val shouldStepOffVehicle = layer.attachedVehicleId != null && (
                action == CartoonAnimationType.WALK_SLIDE ||
                    action == CartoonAnimationType.RUN ||
                    action == CartoonAnimationType.PACE_ROAM ||
                    action == CartoonAnimationType.JUMP_FLOAT ||
                    action == CartoonAnimationType.BOUNCE ||
                    action == CartoonAnimationType.SLIDE
                )
            val enableTalk = action == CartoonAnimationType.TALK_MOUTH_FLAP ||
                action == CartoonAnimationType.POINT_EXPLAIN
            val nextExpression = when (action) {
                CartoonAnimationType.LAUGH_HAPPY -> CartoonExpression.LAUGHING
                CartoonAnimationType.CRY_SAD -> CartoonExpression.SAD
                CartoonAnimationType.SLEEP -> CartoonExpression.IDLE
                CartoonAnimationType.TALK_MOUTH_FLAP, CartoonAnimationType.POINT_EXPLAIN -> CartoonExpression.TALKING
                else -> if (layer.baseExpression == CartoonExpression.TALKING ||
                    layer.baseExpression == CartoonExpression.LAUGHING ||
                    layer.baseExpression == CartoonExpression.SAD
                ) {
                    CartoonExpression.HAPPY
                } else {
                    layer.baseExpression
                }
            }
            layer.copy(
                animationType = action,
                talkingEnabled = enableTalk,
                audioLipSyncEnabled = if (enableTalk) true else if (action == CartoonAnimationType.SLEEP) false else layer.audioLipSyncEnabled,
                baseExpression = nextExpression,
                attachedVehicleId = if (shouldStepOffVehicle) null else layer.attachedVehicleId,
                seatRole = if (shouldStepOffVehicle) CartoonSeatRole.NONE else layer.seatRole,
            )
        }
    }

    fun applyQuickExpression(expression: CartoonExpression) {
        val cur = _uiState.value
        val selected = cur.selectedCharacter ?: return
        pushUndoSnapshot()
        val localMs = (cur.playheadMs - selected.startMs).coerceIn(0L, selected.durationMs)
        updateSelectedLayer { layer ->
            layer.withExpressionKeyframe(localMs, expression).copy(
                baseExpression = expression,
                talkingEnabled = expression == CartoonExpression.TALKING || layer.talkingEnabled,
            )
        }
    }

    fun boardVehicle(actorLayerId: String, vehicleLayerId: String, role: CartoonSeatRole) {
        if (role == CartoonSeatRole.NONE) {
            exitVehicle(actorLayerId)
            return
        }
        val state = _uiState.value
        val actor = state.layers.firstOrNull { it.layerId == actorLayerId } ?: return
        val vehicle = state.layers.firstOrNull { it.layerId == vehicleLayerId } ?: return
        if (actor.actorKind != CartoonActorKind.PERSON || !vehicle.actorKind.isVehicle) return

        pushUndoSnapshot()
        _uiState.update { cur ->
            val updatedLayers = cur.layers.map { layer ->
                when {
                    layer.layerId == actorLayerId -> layer.copy(
                        attachedVehicleId = vehicleLayerId,
                        seatRole = role,
                        animationType = CartoonAnimationType.SIT,
                        talkingEnabled = false,
                        zOrder = maxOf(layer.zOrder, vehicle.zOrder + 1),
                    )
                    // Vacate any previous occupant in the same vehicle seat
                    layer.attachedVehicleId == vehicleLayerId && layer.seatRole == role -> layer.copy(
                        attachedVehicleId = null,
                        seatRole = CartoonSeatRole.NONE,
                        animationType = CartoonAnimationType.IDLE_BREATHING,
                    )
                    else -> layer
                }
            }
            val updatedScenes = cur.scenes.mapIndexed { idx, scene ->
                if (idx == cur.activeSceneIndex) scene.copy(layers = updatedLayers) else scene
            }
            cur.copy(
                scenes = updatedScenes,
                snackbarMessage = "${actor.label} boarded ${vehicle.label} (${role.label})",
            )
        }
    }

    fun exitVehicle(actorLayerId: String) {
        val actor = _uiState.value.layers.firstOrNull { it.layerId == actorLayerId } ?: return
        if (actor.attachedVehicleId == null && actor.seatRole == CartoonSeatRole.NONE) return

        pushUndoSnapshot()
        _uiState.update { cur ->
            val vehicle = cur.layers.firstOrNull { it.layerId == actor.attachedVehicleId }
            val safeX = ((vehicle?.posX ?: actor.posX) - 0.14f).coerceIn(0.14f, 0.86f)
            val safeY = (vehicle?.posY ?: 0.68f).coerceIn(0.42f, 0.82f)
            val updatedLayers = cur.layers.map { layer ->
                if (layer.layerId == actorLayerId) {
                    layer.copy(
                        attachedVehicleId = null,
                        seatRole = CartoonSeatRole.NONE,
                        posX = safeX,
                        posY = safeY,
                        animationType = CartoonAnimationType.IDLE_BREATHING,
                    )
                } else {
                    layer
                }
            }
            val updatedScenes = cur.scenes.mapIndexed { idx, scene ->
                if (idx == cur.activeSceneIndex) scene.copy(layers = updatedLayers) else scene
            }
            cur.copy(
                scenes = updatedScenes,
                snackbarMessage = "${actor.label} exited vehicle",
            )
        }
    }

    fun quickBoardVehicle(vehicleLayerId: String, role: CartoonSeatRole) {
        if (role == CartoonSeatRole.NONE) return
        val state = _uiState.value
        val vehicle = state.layers.firstOrNull { it.layerId == vehicleLayerId } ?: return
        if (!vehicle.actorKind.isVehicle) return

        val availablePerson = state.layers.firstOrNull {
            it.layerType == CartoonLayerType.CHARACTER &&
                it.actorKind == CartoonActorKind.PERSON &&
                it.attachedVehicleId == null
        }

        if (availablePerson != null) {
            boardVehicle(availablePerson.layerId, vehicleLayerId, role)
        } else {
            val preset = when (role) {
                CartoonSeatRole.DRIVER -> CartoonReadyMadeActor.DRIVER
                CartoonSeatRole.PASSENGER_1 -> CartoonReadyMadeActor.WOMAN
                CartoonSeatRole.PASSENGER_2 -> CartoonReadyMadeActor.BOY
                CartoonSeatRole.NONE -> CartoonReadyMadeActor.MAN
            }
            pushUndoSnapshot()
            _uiState.update { cur ->
                val curScene = cur.activeScene
                val nextZ = (curScene.layers.maxOfOrNull { it.zOrder } ?: 0) + 1
                val newRider = preset.toLayerSpec(
                    sceneId = curScene.sceneId,
                    startMs = vehicle.startMs,
                    durationMs = vehicle.durationMs,
                    posX = vehicle.posX,
                    posY = vehicle.posY,
                    zOrder = nextZ,
                ).copy(
                    attachedVehicleId = vehicleLayerId,
                    seatRole = role,
                    animationType = CartoonAnimationType.SIT,
                )
                val updatedLayers = curScene.layers.map { layer ->
                    if (layer.attachedVehicleId == vehicleLayerId && layer.seatRole == role) {
                        layer.copy(
                            attachedVehicleId = null,
                            seatRole = CartoonSeatRole.NONE,
                            animationType = CartoonAnimationType.IDLE_BREATHING,
                        )
                    } else {
                        layer
                    }
                } + newRider
                val updatedScenes = cur.scenes.mapIndexed { idx, scene ->
                    if (idx == cur.activeSceneIndex) scene.copy(layers = updatedLayers) else scene
                }
                cur.copy(
                    scenes = updatedScenes,
                    snackbarMessage = "Added ${preset.displayName} as ${role.label} on ${vehicle.label}",
                )
            }
        }
    }

    fun deleteLayer(layerId: String) {
        val target = _uiState.value.layers.firstOrNull { it.layerId == layerId } ?: return
        pushUndoSnapshot()
        _uiState.update { state ->
            val remaining = state.layers
                .filterNot { it.layerId == layerId }
                .map { layer ->
                    if (layer.attachedVehicleId == layerId) {
                        layer.copy(
                            attachedVehicleId = null,
                            seatRole = CartoonSeatRole.NONE,
                            animationType = CartoonAnimationType.IDLE_BREATHING,
                        )
                    } else {
                        layer
                    }
                }
            val updatedScenes = state.scenes.mapIndexed { idx, scene ->
                if (idx == state.activeSceneIndex) scene.copy(layers = remaining) else scene
            }
            val nextSelected = if (state.selectedLayerId == layerId) {
                remaining.lastOrNull()?.layerId
            } else {
                state.selectedLayerId
            }
            state.copy(
                scenes = updatedScenes,
                selectedLayerId = nextSelected,
                snackbarMessage = "Deleted ${target.label}",
            )
        }
    }

    // --- Story Audio & Voiceover Track Actions (Synced with Lip-Sync & MP4 Export) ---

    fun startVoiceRecording() {
        _uiState.update { it.copy(isPlaying = false) }
        voiceRecorderManager.startRecording()
    }

    fun stopAndSaveVoiceover() {
        viewModelScope.launch {
            val recorded = voiceRecorderManager.stopAndSave(projectId, labelPrefix = "Story Voice")
            if (recorded == null) {
                _uiState.update { it.copy(snackbarMessage = "Recording too short — hold to record voiceover") }
                return@launch
            }
            val startMs = _uiState.value.playheadMs.coerceIn(0L, (_uiState.value.sceneDurationMs - 400L).coerceAtLeast(0L))
            projectRepository.addAudioTrackItem(
                projectId = projectId,
                label = recorded.displayName,
                uri = recorded.uri,
                startMs = startMs,
                durationMs = recorded.durationMs,
                waveformPeaks = AudioWaveformExtractor.serializePeaks(recorded.waveformPeaks),
                audioCategory = "voice",
            )
            refreshAudioTracks("Voiceover added to timeline")
        }
    }

    fun cancelVoiceRecording() {
        voiceRecorderManager.cancelRecording()
    }

    fun importAudioFile(uri: Uri) {
        viewModelScope.launch {
            val imported = mediaImportManager.importAudioUri(projectId, uri)
            if (imported == null) {
                _uiState.update { it.copy(snackbarMessage = "Could not import selected audio file") }
                return@launch
            }
            val startMs = _uiState.value.playheadMs.coerceIn(0L, (_uiState.value.sceneDurationMs - 400L).coerceAtLeast(0L))
            projectRepository.addAudioTrackItem(
                projectId = projectId,
                label = imported.displayName,
                uri = imported.uri,
                startMs = startMs,
                durationMs = imported.durationMs,
                waveformPeaks = AudioWaveformExtractor.serializePeaks(imported.waveformPeaks),
                audioCategory = "voice",
            )
            refreshAudioTracks("Audio added: ${imported.displayName}")
        }
    }

    fun addStudioSfx(sfx: StudioSoundEffect) {
        viewModelScope.launch {
            val (uri, peaks) = SoundEffectSynthesizer.renderToProjectAudio(context, projectId, sfx)
            val startMs = _uiState.value.playheadMs.coerceIn(0L, (_uiState.value.sceneDurationMs - 400L).coerceAtLeast(0L))
            projectRepository.addAudioTrackItem(
                projectId = projectId,
                label = sfx.name,
                uri = uri.toString(),
                startMs = startMs,
                durationMs = sfx.durationMs,
                waveformPeaks = AudioWaveformExtractor.serializePeaks(peaks),
                audioCategory = "sfx",
            )
            refreshAudioTracks("SFX added: ${sfx.name}")
        }
    }

    fun generateTextToAudio(
        text: String,
        voice: CartoonVoiceProfile,
        pitch: Float = 1.0f,
        speed: Float = 1.0f,
        targetCharacterId: String? = null,
    ) {
        if (text.isBlank()) {
            _uiState.update { it.copy(snackbarMessage = "Enter dialogue text to generate audio") }
            return
        }
        viewModelScope.launch {
            val generated = CartoonVoiceSynthesizer.synthesizeTextToProjectAudio(
                context = context,
                projectId = projectId,
                text = text,
                voice = voice,
                pitch = pitch,
                speed = speed,
            )
            val cur = _uiState.value
            val startMs = cur.playheadMs.coerceIn(0L, (cur.sceneDurationMs - 400L).coerceAtLeast(0L))
            val newTrackId = projectRepository.addAudioTrackItem(
                projectId = projectId,
                label = generated.displayLabel,
                uri = generated.uri.toString(),
                startMs = startMs,
                durationMs = generated.durationMs,
                waveformPeaks = AudioWaveformExtractor.serializePeaks(generated.waveformPeaks),
                audioCategory = "voice",
            )

            val speakerId = targetCharacterId
                ?: cur.selectedCharacter?.takeIf { !it.actorKind.isVehicle }?.layerId
                ?: cur.layers.firstOrNull { it.layerType == CartoonLayerType.CHARACTER && !it.actorKind.isVehicle }?.layerId

            if (speakerId != null) {
                pushUndoSnapshot()
                _uiState.update { state ->
                    val updatedScenes = state.scenes.mapIndexed { idx, scene ->
                        if (idx == state.activeSceneIndex) {
                            scene.copy(
                                layers = scene.layers.map { layer ->
                                    if (layer.layerId == speakerId) {
                                        layer.copy(
                                            assignedAudioTrackId = newTrackId,
                                            audioLipSyncEnabled = true,
                                            mouthFlapEnabled = true,
                                            talkingEnabled = true,
                                            animationType = if (layer.seatRole == CartoonSeatRole.NONE) {
                                                CartoonAnimationType.TALK_MOUTH_FLAP
                                            } else {
                                                layer.animationType
                                            },
                                            baseExpression = CartoonExpression.TALKING,
                                        )
                                    } else {
                                        layer
                                    }
                                }
                            )
                        } else {
                            scene
                        }
                    }
                    state.copy(scenes = updatedScenes)
                }
            }
            refreshAudioTracks("Generated ${voice.label} voice & synced lip-sync")
        }
    }

    fun toggleMuteAudioTrackItem(itemId: Long) {
        viewModelScope.launch {
            val item = _uiState.value.audioTrackItems.firstOrNull { it.id == itemId } ?: return@launch
            projectRepository.updateAudioTrackSettings(
                projectId = projectId,
                itemId = itemId,
                volume = item.volume,
                isMuted = !item.isMuted,
                fadeInMs = item.fadeInMs,
                fadeOutMs = item.fadeOutMs,
                noiseReductionLevel = item.noiseReductionLevel,
            )
            refreshAudioTracks(if (!item.isMuted) "Muted ${item.label}" else "Unmuted ${item.label}")
        }
    }

    fun updateAudioTrackVolume(itemId: Long, volume: Float) {
        viewModelScope.launch {
            val item = _uiState.value.audioTrackItems.firstOrNull { it.id == itemId } ?: return@launch
            projectRepository.updateAudioTrackSettings(
                projectId = projectId,
                itemId = itemId,
                volume = volume.coerceIn(0f, 2f),
                isMuted = item.isMuted,
                fadeInMs = item.fadeInMs,
                fadeOutMs = item.fadeOutMs,
                noiseReductionLevel = item.noiseReductionLevel,
            )
            refreshAudioTracks(null)
        }
    }

    fun deleteAudioTrackItem(itemId: Long) {
        viewModelScope.launch {
            val item = _uiState.value.audioTrackItems.firstOrNull { it.id == itemId } ?: return@launch
            projectRepository.removeTrackItem(projectId, itemId)
            refreshAudioTracks("Deleted audio: ${item.label}")
        }
    }

    private suspend fun refreshAudioTracks(message: String?) {
        val updatedAudio = projectRepository.getTrackItemsSnapshot(projectId)
            .filter { it.trackType == TrackType.AUDIO.id }
        _uiState.update {
            it.copy(
                audioTrackItems = updatedAudio,
                snackbarMessage = message ?: it.snackbarMessage,
            )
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
        voiceRecorderManager.release()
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
