package com.example.threed

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import com.example.media.ImportedMediaAsset
import com.example.media.MediaImportManager
import com.example.media.audio.AudioWaveformExtractor
import com.example.media.audio.StudioSoundEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

private data class ThreeDHistorySnapshot(
    val layers: List<ThreeDLayerSpec>,
    val selectedLayerId: String?,
    val sceneConfig: ThreeDSceneConfig,
    val sceneDurationMs: Long,
)

/**
 * Immutable UI state for the Professional 3D Animation Studio.
 */
data class Cartoon3DStudioUiState(
    val project: ProjectEntity? = null,
    val existingClips: List<MediaClipEntity> = emptyList(),
    val audioTrackItems: List<TimelineTrackItemEntity> = emptyList(),
    val layers: List<ThreeDLayerSpec> = emptyList(),
    val selectedLayerId: String? = null,
    val sceneConfig: ThreeDSceneConfig = ThreeDSceneConfig(),
    val sceneDurationMs: Long = 8_000L,
    val playheadMs: Long = 0L,
    val isPlaying: Boolean = false,
    val isLooping: Boolean = true,
    val isReversed: Boolean = false,
    val timelineSnapEnabled: Boolean = true,
    val timelineZoom: Float = 1.0f,
    val playbackSpeed: Float = 1.0f,
    val hiddenTracks: Set<String> = emptySet(),
    val lockedTracks: Set<String> = emptySet(),
    val copiedKeyframe: ThreeDKeyframe? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val autosaveStatus: String = "Autosaved",
    val selectedAudioCategory: String = "music",
    val isPreviewExpanded: Boolean = false,
    val isSaving: Boolean = false,
    val exportConfig: Cartoon3DExportConfig = Cartoon3DExportConfig(),
    val exportState: Cartoon3DExportUiState = Cartoon3DExportUiState.Idle,
    val aiUiState: ThreeDAiUiState = ThreeDAiUiState.Idle,
    val assetExportState: ThreeDAssetExportUiState = ThreeDAssetExportUiState.Idle,
    val showExportSheet: Boolean = false,
    val statusMessage: String? = null,
) {
    val sortedLayers: List<ThreeDLayerSpec>
        get() = layers.sortedBy { it.zOrder }

    val selectedLayer: ThreeDLayerSpec?
        get() = sortedLayers.firstOrNull { it.layerId == selectedLayerId }

    val selectedIndex: Int
        get() = sortedLayers.indexOfFirst { it.layerId == selectedLayerId }

    val aspectRatio: AspectRatioPreset
        get() = AspectRatioPreset.fromId(project?.aspectRatio ?: exportConfig.aspectRatio.id)

    val activeLocalMs: Long
        get() = selectedLayer?.let { Cartoon3DAnimationEngine.localTimeForLayer(it, playheadMs) } ?: 0L

    val currentEvaluatedTransform: ThreeDTransform
        get() = selectedLayer?.let { Cartoon3DAnimationEngine.evaluateTransform(it, playheadMs) } ?: ThreeDTransform()

    val viewportVisibleLayers: List<ThreeDLayerSpec>
        get() = sortedLayers.filter { layer ->
            val isCharacter = layer.modelPreset == ThreeDModelPreset.CARTOON_CHARACTER ||
                layer.modelPreset == ThreeDModelPreset.CYBER_BOT ||
                layer.modelPreset == ThreeDModelPreset.STYLIZED_AVATAR
            val trackHidden = if (isCharacter) "char" in hiddenTracks else "object" in hiddenTracks
            !trackHidden
        }
}

/**
 * MVVM ViewModel driving the upgraded 3D Animation Studio (Phases 1–12).
 */
class Cartoon3DViewModel(
    appContext: Context,
    private val projectId: Long,
    private val projectRepository: ProjectRepository,
) : ViewModel() {

    private val context = appContext.applicationContext
    private val exporter = Cartoon3DExporter(context, projectRepository)
    private val mediaImportManager = MediaImportManager(context)
    private val ai3DService = ThreeDAi3DStudioService()
    private var exportJob: Job? = null
    private var assetExportJob: Job? = null
    private var ai3DJob: Job? = null
    private var autosaveJob: Job? = null

    private val undoStack = ArrayDeque<ThreeDHistorySnapshot>()
    private val redoStack = ArrayDeque<ThreeDHistorySnapshot>()

    private val _uiState = MutableStateFlow(Cartoon3DStudioUiState())
    val uiState: StateFlow<Cartoon3DStudioUiState> = _uiState.asStateFlow()

    init {
        loadProject()
    }

    fun loadProject() {
        viewModelScope.launch {
            val loadedProject = projectRepository.observeProject(projectId).first()
            val clips = projectRepository.getClipsSnapshot(projectId)
            val trackItems = projectRepository.getTrackItemsSnapshot(projectId)
            val audioItems = trackItems.filter { it.trackType == TrackType.AUDIO.id }
            val existingThreeD = trackItems.mapNotNull { it.parsedThreeDSpec() }.sortedBy { it.zOrder }

            val initialDuration = if (clips.isNotEmpty()) {
                clips.sumOf { it.durationMs }.coerceIn(5_000L, 60_000L)
            } else {
                8_000L
            }

            val resolvedLayers: List<ThreeDLayerSpec>
            val resolvedSelectedId: String?
            val resolvedSceneConfig: ThreeDSceneConfig

            if (existingThreeD.isNotEmpty()) {
                resolvedLayers = existingThreeD
                resolvedSelectedId = existingThreeD.first().layerId
                val baseCfg = existingThreeD.first().sceneConfig
                val projectTitle = loadedProject?.title?.takeIf { it.isNotBlank() }
                resolvedSceneConfig = if (baseCfg.sceneName == "3D Scene 1" && projectTitle != null) {
                    baseCfg.copy(sceneName = projectTitle)
                } else {
                    baseCfg
                }
            } else {
                val starter = ThreeDLayerSpec.createStarterScene(initialDuration)
                resolvedLayers = starter
                resolvedSelectedId = starter.first().layerId
                resolvedSceneConfig = starter.first().sceneConfig.copy(
                    sceneName = loadedProject?.title?.takeIf { it.isNotBlank() } ?: "3D Scene 1",
                    showBackdrop = clips.isEmpty(),
                )
            }

            val projectAspect = AspectRatioPreset.fromId(loadedProject?.aspectRatio ?: AspectRatioPreset.RATIO_9_16.id)
            val safeExportAspect = if (projectAspect in Cartoon3DExportConfig.supportedAspectRatios) {
                projectAspect
            } else {
                AspectRatioPreset.RATIO_9_16
            }
            val resolvedFps = when (loadedProject?.targetFps ?: 30) {
                in 55..120 -> 60
                in 20..26 -> 24
                else -> 30
            }

            undoStack.clear()
            redoStack.clear()

            _uiState.update { state ->
                state.copy(
                    project = loadedProject,
                    existingClips = clips,
                    audioTrackItems = audioItems,
                    layers = resolvedLayers,
                    selectedLayerId = resolvedSelectedId,
                    sceneConfig = resolvedSceneConfig,
                    sceneDurationMs = initialDuration,
                    canUndo = false,
                    canRedo = false,
                    autosaveStatus = "Autosaved",
                    exportConfig = state.exportConfig.copy(
                        aspectRatio = safeExportAspect,
                        fps = resolvedFps,
                    ),
                )
            }
        }
    }

    // --- Undo / Redo & Debounced Autosave ---

    private fun recordUndoSnapshot() {
        val cur = _uiState.value
        if (cur.layers.isEmpty()) return
        undoStack.addLast(
            ThreeDHistorySnapshot(
                layers = cur.layers,
                selectedLayerId = cur.selectedLayerId,
                sceneConfig = cur.sceneConfig,
                sceneDurationMs = cur.sceneDurationMs,
            )
        )
        while (undoStack.size > MAX_UNDO_HISTORY) {
            undoStack.removeFirst()
        }
        redoStack.clear()
    }

    fun undo() {
        val snapshot = undoStack.removeLastOrNull() ?: return
        val cur = _uiState.value
        redoStack.addLast(
            ThreeDHistorySnapshot(
                layers = cur.layers,
                selectedLayerId = cur.selectedLayerId,
                sceneConfig = cur.sceneConfig,
                sceneDurationMs = cur.sceneDurationMs,
            )
        )
        _uiState.update { state ->
            state.copy(
                layers = snapshot.layers,
                selectedLayerId = snapshot.selectedLayerId,
                sceneConfig = snapshot.sceneConfig,
                sceneDurationMs = snapshot.sceneDurationMs,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutosave()
    }

    fun redo() {
        val snapshot = redoStack.removeLastOrNull() ?: return
        val cur = _uiState.value
        undoStack.addLast(
            ThreeDHistorySnapshot(
                layers = cur.layers,
                selectedLayerId = cur.selectedLayerId,
                sceneConfig = cur.sceneConfig,
                sceneDurationMs = cur.sceneDurationMs,
            )
        )
        _uiState.update { state ->
            state.copy(
                layers = snapshot.layers,
                selectedLayerId = snapshot.selectedLayerId,
                sceneConfig = snapshot.sceneConfig,
                sceneDurationMs = snapshot.sceneDurationMs,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutosave()
    }

    private fun scheduleAutosave() {
        _uiState.update { it.copy(autosaveStatus = "Saving…") }
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(1_800L)
            val snap = _uiState.value
            if (snap.project != null && snap.layers.isNotEmpty()) {
                runCatching {
                    val synced = snap.sortedLayers.mapIndexed { idx, layer ->
                        val clampedStart = layer.startMs.coerceIn(0L, (snap.sceneDurationMs - 500L).coerceAtLeast(0L))
                        val maxDur = (snap.sceneDurationMs - clampedStart).coerceAtLeast(500L)
                        layer.copy(
                            zOrder = idx,
                            startMs = clampedStart,
                            durationMs = layer.durationMs.coerceIn(500L, maxDur),
                            sceneConfig = snap.sceneConfig,
                        )
                    }
                    projectRepository.saveThreeDSceneToTimeline(
                        projectId = projectId,
                        backgroundAsset = null,
                        replaceFirstClipWithBackground = false,
                        threeDLayers = synced,
                    )
                }
            }
            _uiState.update { it.copy(autosaveStatus = "Autosaved") }
        }
    }

    // --- Playback & Timeline Transport ---

    fun advancePlayback(deltaMs: Long) {
        _uiState.update { state ->
            if (!state.isPlaying) return@update state
            val step = deltaMs.coerceAtLeast(1L)
            if (state.isReversed) {
                val next = state.playheadMs - step
                if (next <= 0L) {
                    if (state.isLooping) {
                        state.copy(playheadMs = state.sceneDurationMs)
                    } else {
                        state.copy(playheadMs = 0L, isPlaying = false)
                    }
                } else {
                    state.copy(playheadMs = next)
                }
            } else {
                val next = state.playheadMs + step
                if (next >= state.sceneDurationMs) {
                    if (state.isLooping) {
                        state.copy(playheadMs = 0L)
                    } else {
                        state.copy(playheadMs = state.sceneDurationMs, isPlaying = false)
                    }
                } else {
                    state.copy(playheadMs = next)
                }
            }
        }
    }

    fun togglePlay() {
        _uiState.update { state ->
            val starting = !state.isPlaying
            val resetPlayhead = when {
                starting && !state.isReversed && state.playheadMs >= state.sceneDurationMs -> 0L
                starting && state.isReversed && state.playheadMs <= 0L -> state.sceneDurationMs
                else -> state.playheadMs
            }
            state.copy(isPlaying = starting, playheadMs = resetPlayhead)
        }
    }

    fun stopPlayback() {
        _uiState.update { it.copy(isPlaying = false, playheadMs = 0L) }
    }

    fun seekTo(targetMs: Long) {
        _uiState.update { state ->
            state.copy(
                isPlaying = false,
                playheadMs = targetMs.coerceIn(0L, state.sceneDurationMs),
            )
        }
    }

    fun stepFrames(deltaFrames: Int) {
        _uiState.update { state ->
            state.copy(
                isPlaying = false,
                playheadMs = Cartoon3DAnimationEngine.stepPlayheadFrames(
                    currentPlayheadMs = state.playheadMs,
                    deltaFrames = deltaFrames,
                    sceneDurationMs = state.sceneDurationMs,
                ),
            )
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        _uiState.update { it.copy(playbackSpeed = speed.coerceIn(0.25f, 2.0f)) }
    }

    fun toggleLoop() {
        _uiState.update { it.copy(isLooping = !it.isLooping) }
    }

    fun toggleReverse() {
        _uiState.update { it.copy(isReversed = !it.isReversed) }
    }

    fun toggleTimelineSnap() {
        _uiState.update { it.copy(timelineSnapEnabled = !it.timelineSnapEnabled) }
    }

    fun toggleTrackVisibility(trackKey: String) {
        _uiState.update { state ->
            val next = if (trackKey in state.hiddenTracks) {
                state.hiddenTracks - trackKey
            } else {
                state.hiddenTracks + trackKey
            }
            state.copy(hiddenTracks = next)
        }
    }

    fun toggleTrackLock(trackKey: String) {
        _uiState.update { state ->
            val next = if (trackKey in state.lockedTracks) {
                state.lockedTracks - trackKey
            } else {
                state.lockedTracks + trackKey
            }
            state.copy(lockedTracks = next)
        }
    }

    fun dragClipStart(layerId: String, rawStartMs: Long) {
        val state = _uiState.value
        val target = state.layers.firstOrNull { it.layerId == layerId } ?: return
        val isChar = target.modelPreset == ThreeDModelPreset.CARTOON_CHARACTER ||
            target.modelPreset == ThreeDModelPreset.CYBER_BOT ||
            target.modelPreset == ThreeDModelPreset.STYLIZED_AVATAR
        val trackKey = if (isChar) "char" else "object"
        if (target.isLocked || trackKey in state.lockedTracks) return

        val snapped = if (state.timelineSnapEnabled) {
            ((rawStartMs + 125L) / 250L) * 250L
        } else {
            rawStartMs
        }
        val maxStart = (state.sceneDurationMs - target.durationMs).coerceAtLeast(0L)
        val clampedStart = snapped.coerceIn(0L, maxStart)
        if (clampedStart == target.startMs) return

        _uiState.update { cur ->
            cur.copy(
                layers = cur.layers.map { if (it.layerId == layerId) it.copy(startMs = clampedStart) else it },
            )
        }
        scheduleAutosave()
    }

    fun togglePreviewExpanded() {
        _uiState.update { it.copy(isPreviewExpanded = !it.isPreviewExpanded) }
    }

    // --- Scene, Camera, Lighting & Phase 12 Material Effects ---

    fun updateSceneConfig(
        recordUndo: Boolean = true,
        transform: (ThreeDSceneConfig) -> ThreeDSceneConfig,
    ) {
        if (recordUndo) recordUndoSnapshot()
        _uiState.update { state ->
            val updated = transform(state.sceneConfig).clamped()
            state.copy(
                sceneConfig = updated,
                layers = state.layers.map { it.copy(sceneConfig = updated) },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutosave()
    }

    fun updateMaterialEffects(transform: (Cartoon3DMaterialEffectsConfig) -> Cartoon3DMaterialEffectsConfig) {
        updateSceneConfig { cfg ->
            cfg.copy(materialEffects = transform(cfg.materialEffects).clamped())
        }
    }

    fun applyCameraOrbitZoom(panDx: Float, panDy: Float, zoomFactor: Float) {
        updateSceneConfig(recordUndo = false) { cfg ->
            Cartoon3DCameraController.applyTouchOrbitAndZoom(cfg, panDx, panDy, zoomFactor)
        }
    }

    fun applyCameraPan(dx: Float, dy: Float) {
        updateSceneConfig(recordUndo = false) { cfg ->
            Cartoon3DCameraController.applyTwoFingerPan(cfg, dx, dy)
        }
    }

    fun resetCamera() {
        updateSceneConfig { cfg -> Cartoon3DCameraController.resetCamera(cfg) }
    }

    fun selectSceneDuration(durationMs: Long) {
        val safeDur = durationMs.coerceIn(2_000L, 60_000L)
        recordUndoSnapshot()
        _uiState.update { state ->
            val updatedLayers = state.layers.map { layer ->
                val start = layer.startMs.coerceIn(0L, (safeDur - 500L).coerceAtLeast(0L))
                layer.copy(startMs = start, durationMs = (safeDur - start).coerceAtLeast(500L))
            }
            state.copy(
                sceneDurationMs = safeDur,
                layers = updatedLayers,
                playheadMs = if (state.playheadMs > safeDur) 0L else state.playheadMs,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutosave()
    }

    fun renameScene(newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        updateSceneConfig { it.copy(sceneName = clean) }
        viewModelScope.launch {
            runCatching { projectRepository.renameProject(projectId, clean) }
            _uiState.update { cur ->
                cur.copy(project = cur.project?.copy(title = clean))
            }
            postMessage("Scene renamed to '$clean'")
        }
    }

    fun duplicateScene() {
        val snap = _uiState.value
        viewModelScope.launch {
            runCatching {
                val synced = snap.sortedLayers.mapIndexed { idx, layer ->
                    layer.copy(zOrder = idx, sceneConfig = snap.sceneConfig)
                }
                projectRepository.saveThreeDSceneToTimeline(
                    projectId = projectId,
                    backgroundAsset = null,
                    replaceFirstClipWithBackground = false,
                    threeDLayers = synced,
                )
                val newId = projectRepository.duplicateProject(projectId)
                if (newId != null) {
                    postMessage("Duplicated scene '${snap.sceneConfig.sceneName}' into Projects")
                } else {
                    postMessage("Could not duplicate scene")
                }
            }.onFailure {
                postMessage("Could not duplicate scene")
            }
        }
    }

    // --- Layers, Characters, 3D Objects & Hierarchy ---

    fun selectLayer(layerId: String) {
        _uiState.update { it.copy(selectedLayerId = layerId) }
    }

    fun updateSelectedLayer(
        recordUndo: Boolean = true,
        transform: (ThreeDLayerSpec) -> ThreeDLayerSpec,
    ) {
        val targetId = _uiState.value.selectedLayerId ?: return
        if (recordUndo) recordUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                layers = state.layers.map { if (it.layerId == targetId) transform(it) else it },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutosave()
    }

    fun addCartoonCharacter(style: ThreeDCharacterStyle) {
        recordUndoSnapshot()
        _uiState.update { state ->
            val nextZ = (state.layers.maxOfOrNull { it.zOrder } ?: -1) + 1
            val slot = state.layers.size
            val offsetX = when (slot % 3) {
                0 -> 0f
                1 -> 0.95f
                else -> -0.95f
            }
            val offsetZ = if (slot >= 3) -0.55f else 0f
            val cfg = ThreeDCharacterConfig.fromStyle(style)
            val created = ThreeDLayerSpec(
                layerId = "threed_char_${System.nanoTime()}",
                label = "${style.label} #${slot + 1}",
                startMs = 0L,
                durationMs = state.sceneDurationMs,
                zOrder = nextZ,
                isVisible = true,
                modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                primaryColorArgb = cfg.clothing.topColorArgb,
                accentColorArgb = cfg.clothing.accessoryColorArgb,
                baseTransform = ThreeDTransform(posX = offsetX, posZ = offsetZ),
                action = ThreeDActionPreset.IDLE,
                sceneConfig = state.sceneConfig,
                characterConfig = cfg,
            )
            state.copy(
                layers = state.layers + created,
                selectedLayerId = created.layerId,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutosave()
    }

    fun addThreeDObject(objType: ThreeDObjectType) {
        recordUndoSnapshot()
        _uiState.update { state ->
            val nextZ = (state.layers.maxOfOrNull { it.zOrder } ?: -1) + 1
            val slot = state.layers.size
            val offsetX = when (slot % 3) {
                0 -> 0f
                1 -> 1.15f
                else -> -1.15f
            }
            val offsetZ = if (slot >= 3) -0.6f else 0.1f
            val created = ThreeDLayerSpec(
                layerId = "threed_obj_${System.nanoTime()}",
                label = "${objType.label} #${slot + 1}",
                startMs = 0L,
                durationMs = state.sceneDurationMs,
                zOrder = nextZ,
                isVisible = true,
                isLocked = false,
                modelPreset = ThreeDModelPreset.OBJECT_3D,
                objectType = objType,
                text3DContent = "NCC PRO",
                primaryColorArgb = objType.defaultPrimaryArgb,
                accentColorArgb = objType.defaultAccentArgb,
                baseTransform = ThreeDTransform(posX = offsetX, posZ = offsetZ),
                action = ThreeDActionPreset.IDLE,
                sceneConfig = state.sceneConfig,
            )
            state.copy(
                layers = state.layers + created,
                selectedLayerId = created.layerId,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutosave()
    }

    fun addNewModelPresetLayer(preset: ThreeDModelPreset) {
        recordUndoSnapshot()
        _uiState.update { state ->
            val nextZ = (state.layers.maxOfOrNull { it.zOrder } ?: -1) + 1
            val offsetX = if (state.layers.size % 2 == 1) 1.0f else -1.0f
            val newLayer = ThreeDLayerSpec(
                layerId = "threed_${System.nanoTime()}",
                label = "${preset.label} #${state.layers.size + 1}",
                startMs = 0L,
                durationMs = state.sceneDurationMs,
                zOrder = nextZ,
                isVisible = true,
                modelPreset = preset,
                primaryColorArgb = preset.defaultPrimaryArgb,
                accentColorArgb = preset.defaultAccentArgb,
                baseTransform = ThreeDTransform(posX = offsetX, posY = 0f, posZ = 0f),
                action = ThreeDActionPreset.IDLE,
                sceneConfig = state.sceneConfig,
            )
            state.copy(
                layers = state.layers + newLayer,
                selectedLayerId = newLayer.layerId,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutosave()
    }

    fun selectModelPresetForCurrent(preset: ThreeDModelPreset) {
        val sel = _uiState.value.selectedLayer
        if (sel == null) {
            addNewModelPresetLayer(preset)
        } else {
            updateSelectedLayer { cur ->
                if (cur.isLocked) cur else cur.copy(
                    label = preset.label,
                    modelPreset = preset,
                    primaryColorArgb = preset.defaultPrimaryArgb,
                    accentColorArgb = preset.defaultAccentArgb,
                )
            }
        }
    }

    fun duplicateLayer(source: ThreeDLayerSpec) {
        recordUndoSnapshot()
        _uiState.update { state ->
            val nextZ = (state.layers.maxOfOrNull { it.zOrder } ?: -1) + 1
            val shiftedX = (source.baseTransform.posX + 0.85f).let { if (it > 2.4f) -0.85f else it }
            val copySpec = source.copy(
                layerId = "threed_dup_${System.nanoTime()}",
                linkedTrackItemId = null,
                label = "${source.label} Copy",
                zOrder = nextZ,
                isLocked = false,
                baseTransform = source.baseTransform.copy(posX = shiftedX).clamped(),
                keyframes = source.keyframes.map { kf ->
                    kf.copy(transform = kf.transform.copy(posX = (kf.transform.posX + 0.85f).coerceIn(-3.5f, 3.5f)))
                },
            )
            state.copy(
                layers = state.layers + copySpec,
                selectedLayerId = copySpec.layerId,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutosave()
    }

    fun deleteLayer(layerId: String) {
        if (_uiState.value.layers.size <= 1) return
        recordUndoSnapshot()
        _uiState.update { state ->
            if (state.layers.size <= 1) return@update state
            val remaining = state.layers.filterNot { it.layerId == layerId }
            val nextSelected = if (state.selectedLayerId == layerId) {
                remaining.firstOrNull()?.layerId
            } else {
                state.selectedLayerId
            }
            state.copy(
                layers = remaining,
                selectedLayerId = nextSelected,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutosave()
    }

    fun renameLayer(layerId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        recordUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                layers = state.layers.map { if (it.layerId == layerId) it.copy(label = clean) else it },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutosave()
    }

    fun toggleLayerVisibility(layerId: String) {
        recordUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                layers = state.layers.map { if (it.layerId == layerId) it.copy(isVisible = !it.isVisible) else it },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutosave()
    }

    fun toggleLayerLock(layerId: String) {
        recordUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                layers = state.layers.map { if (it.layerId == layerId) it.copy(isLocked = !it.isLocked) else it },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutosave()
    }

    fun reorderLayer(layerId: String, delta: Int) {
        recordUndoSnapshot()
        _uiState.update { state ->
            val ordered = state.layers.sortedBy { it.zOrder }.toMutableList()
            val idx = ordered.indexOfFirst { it.layerId == layerId }
            if (idx < 0) return@update state
            val target = (idx + delta).coerceIn(0, ordered.lastIndex)
            if (target == idx) return@update state
            val item = ordered.removeAt(idx)
            ordered.add(target, item)
            state.copy(
                layers = ordered.mapIndexed { newIdx, spec -> spec.copy(zOrder = newIdx) },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutosave()
    }

    // --- Keyframe Editing (Add, Copy, Paste, Duplicate) ---

    fun addKeyframeAtPlayhead() {
        val state = _uiState.value
        val sel = state.selectedLayer ?: return
        if (sel.isLocked) return
        val localMs = state.activeLocalMs
        val evalTransform = state.currentEvaluatedTransform
        updateSelectedLayer {
            it.withKeyframe(
                localTimeMs = localMs,
                transform = evalTransform,
                actionOverride = sel.actionAt(localMs),
            )
        }
    }

    fun copyKeyframeAtPlayhead() {
        val state = _uiState.value
        val sel = state.selectedLayer ?: return
        val localMs = state.activeLocalMs
        val existing = sel.keyframes.minByOrNull { abs(it.timeMs - localMs) }
            ?.takeIf { abs(it.timeMs - localMs) <= 150L }
        val captured = existing ?: ThreeDKeyframe(
            timeMs = localMs,
            transform = state.currentEvaluatedTransform,
            action = sel.actionAt(localMs),
        )
        _uiState.update { it.copy(copiedKeyframe = captured) }
        postMessage("Copied keyframe (${captured.action.label})")
    }

    fun pasteKeyframeAtPlayhead() {
        val state = _uiState.value
        val sel = state.selectedLayer ?: return
        val clip = state.copiedKeyframe ?: return
        if (sel.isLocked) return
        val localMs = state.activeLocalMs
        updateSelectedLayer {
            it.withKeyframe(
                localTimeMs = localMs,
                transform = clip.transform,
                actionOverride = clip.action,
            )
        }
        postMessage("Pasted keyframe at ${localMs}ms")
    }

    fun duplicateKeyframe(kf: ThreeDKeyframe) {
        val sel = _uiState.value.selectedLayer ?: return
        if (sel.isLocked) return
        val targetMs = (kf.timeMs + 500L).coerceAtMost(sel.durationMs.coerceAtLeast(500L))
        updateSelectedLayer {
            it.withKeyframe(
                localTimeMs = targetMs,
                transform = kf.transform,
                actionOverride = kf.action,
            )
        }
        postMessage("Duplicated keyframe to ${targetMs}ms")
    }

    // --- Phase 9: Audio & Sound Design ---

    fun setAudioCategory(category: String) {
        _uiState.update { it.copy(selectedAudioCategory = category) }
    }

    fun importAudioFile(uri: Uri) {
        val category = _uiState.value.selectedAudioCategory
        val insertStart = _uiState.value.playheadMs.coerceAtLeast(0L)
        viewModelScope.launch {
            val imported = mediaImportManager.importAudioUri(projectId, uri)
            if (imported != null) {
                val peaksStr = AudioWaveformExtractor.serializePeaks(imported.waveformPeaks)
                projectRepository.addAudioTrackItem(
                    projectId = projectId,
                    label = imported.displayName,
                    uri = imported.uri,
                    startMs = insertStart,
                    durationMs = imported.durationMs,
                    waveformPeaks = peaksStr,
                    audioCategory = category,
                )
                refreshAudioTracks()
                postMessage("Added audio '${imported.displayName}' to 3D timeline")
            } else {
                postMessage("Could not import selected audio file")
            }
        }
    }

    fun addStudioSoundEffect(sfx: StudioSoundEffect) {
        val insertStart = _uiState.value.playheadMs.coerceAtLeast(0L)
        viewModelScope.launch {
            runCatching {
                val synthesized = mediaImportManager.synthesizeSoundEffect(projectId, sfx)
                val peaksStr = AudioWaveformExtractor.serializePeaks(synthesized.waveformPeaks)
                projectRepository.addAudioTrackItem(
                    projectId = projectId,
                    label = synthesized.displayName,
                    uri = synthesized.uri,
                    startMs = insertStart,
                    durationMs = synthesized.durationMs,
                    waveformPeaks = peaksStr,
                    audioCategory = "sfx",
                )
                refreshAudioTracks()
                postMessage("Added SFX '${sfx.name}' at ${insertStart / 1000f}s")
            }.onFailure {
                postMessage("Unable to generate sound effect '${sfx.name}'")
            }
        }
    }

    fun updateAudioClipSettings(itemId: Long, volume: Float, isMuted: Boolean) {
        val clampedVol = volume.coerceIn(0f, 2f)
        val existing = _uiState.value.audioTrackItems.firstOrNull { it.id == itemId } ?: return
        _uiState.update { state ->
            state.copy(
                audioTrackItems = state.audioTrackItems.map {
                    if (it.id == itemId) it.copy(volume = clampedVol, isMuted = isMuted) else it
                },
            )
        }
        viewModelScope.launch {
            projectRepository.updateAudioTrackSettings(
                projectId = projectId,
                itemId = itemId,
                volume = clampedVol,
                isMuted = isMuted,
                fadeInMs = existing.fadeInMs,
                fadeOutMs = existing.fadeOutMs,
                noiseReductionLevel = existing.noiseReductionLevel,
            )
        }
    }

    fun updateAudioClipTiming(itemId: Long, startMs: Long, durationMs: Long) {
        val safeStart = startMs.coerceAtLeast(0L)
        val safeDur = durationMs.coerceAtLeast(400L)
        _uiState.update { state ->
            state.copy(
                audioTrackItems = state.audioTrackItems.map {
                    if (it.id == itemId) it.copy(startMs = safeStart, durationMs = safeDur) else it
                },
            )
        }
        viewModelScope.launch {
            projectRepository.updateTrackItemTiming(
                projectId = projectId,
                itemId = itemId,
                startMs = safeStart,
                durationMs = safeDur,
            )
        }
    }

    fun deleteAudioClip(itemId: Long) {
        _uiState.update { state ->
            state.copy(audioTrackItems = state.audioTrackItems.filterNot { it.id == itemId })
        }
        viewModelScope.launch {
            projectRepository.removeTrackItem(projectId, itemId)
            postMessage("Removed audio clip from 3D timeline")
        }
    }

    private suspend fun refreshAudioTracks() {
        val items = projectRepository.getTrackItemsSnapshot(projectId)
            .filter { it.trackType == TrackType.AUDIO.id }
        _uiState.update { it.copy(audioTrackItems = items) }
    }

    // --- Imports (Background Image & .GLB/.GLTF 3D Models) ---

    fun importBackgroundImage(uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                Cartoon3DRenderer.copyCustomBackgroundToAppStorage(context, projectId, uri)
            }
            if (savedPath != null) {
                updateSceneConfig { it.copy(customBackgroundUri = savedPath) }
                postMessage("Custom 3D background image applied")
            } else {
                postMessage("Could not read selected background image")
            }
        }
    }

    fun clearBackgroundImage() {
        updateSceneConfig { it.copy(customBackgroundUri = "") }
    }

    fun importGltfModel(uri: Uri) {
        viewModelScope.launch {
            val displayName = resolveDocumentDisplayName(context, uri)
            val copied = withContext(Dispatchers.IO) {
                GltfMeshLoader.copyImportedModelToAppStorage(context, projectId, uri, displayName)
            }
            if (copied != null) {
                val (localUri, savedName) = copied
                val parsed = withContext(Dispatchers.IO) {
                    GltfMeshLoader.loadOrNull(context, localUri)
                }
                recordUndoSnapshot()
                _uiState.update { state ->
                    val nextZ = (state.layers.maxOfOrNull { it.zOrder } ?: -1) + 1
                    val newLayer = ThreeDLayerSpec(
                        layerId = "threed_gltf_${System.nanoTime()}",
                        label = savedName.substringBeforeLast('.').ifBlank { "3D Import" },
                        startMs = 0L,
                        durationMs = state.sceneDurationMs,
                        zOrder = nextZ,
                        isVisible = true,
                        modelPreset = ThreeDModelPreset.CUSTOM_GLTF,
                        customModelUri = localUri,
                        customModelName = savedName,
                        primaryColorArgb = ThreeDModelPreset.CUSTOM_GLTF.defaultPrimaryArgb,
                        accentColorArgb = ThreeDModelPreset.CUSTOM_GLTF.defaultAccentArgb,
                        sceneConfig = state.sceneConfig,
                    )
                    state.copy(
                        layers = state.layers + newLayer,
                        selectedLayerId = newLayer.layerId,
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = redoStack.isNotEmpty(),
                    )
                }
                scheduleAutosave()
                val msg = if (parsed != null) {
                    "Loaded 3D mesh '$savedName' (${parsed.triangleCount} tris)"
                } else {
                    "Imported '$savedName' with safe 3D fallback preview"
                }
                postMessage(msg)
            } else {
                postMessage("Could not read selected .glb/.gltf file")
            }
        }
    }

    // --- Save to Timeline & Phase 11 Direct MP4 Export ---

    fun saveToTimeline(onDone: (Long) -> Unit) {
        val current = _uiState.value
        if (current.isSaving) return
        autosaveJob?.cancel()
        _uiState.update { it.copy(isPlaying = false, isSaving = true) }

        viewModelScope.launch {
            try {
                val isGeneratedStageClip = current.existingClips.firstOrNull()?.displayName?.startsWith("3D Stage ·") == true
                val bgAsset = if (current.existingClips.isEmpty() || isGeneratedStageClip) {
                    val (w, h) = when (current.aspectRatio) {
                        AspectRatioPreset.RATIO_9_16 -> 1080 to 1920
                        AspectRatioPreset.RATIO_16_9 -> 1920 to 1080
                        AspectRatioPreset.RATIO_1_1 -> 1080 to 1080
                        AspectRatioPreset.RATIO_4_5 -> 1080 to 1350
                        else -> 1080 to 1920
                    }
                    val stageFile = withContext(Dispatchers.IO) {
                        Cartoon3DRenderer.renderStageBackdropPng(
                            context = context,
                            projectId = projectId,
                            sceneConfig = current.sceneConfig,
                            width = w,
                            height = h,
                        )
                    }
                    ImportedMediaAsset(
                        uri = Uri.fromFile(stageFile).toString(),
                        displayName = "3D Stage · ${current.sceneConfig.environmentPreset.label}",
                        mediaType = MediaType.PHOTO,
                        durationMs = current.sceneDurationMs,
                        width = w,
                        height = h,
                        rotationDegrees = 0,
                        fileSizeBytes = stageFile.length(),
                        hasAudio = false,
                    )
                } else {
                    null
                }

                val syncedLayers = current.sortedLayers.mapIndexed { idx, layer ->
                    val clampedStart = layer.startMs.coerceIn(0L, (current.sceneDurationMs - 500L).coerceAtLeast(0L))
                    val maxDur = (current.sceneDurationMs - clampedStart).coerceAtLeast(500L)
                    layer.copy(
                        zOrder = idx,
                        startMs = clampedStart,
                        durationMs = layer.durationMs.coerceIn(500L, maxDur),
                        sceneConfig = current.sceneConfig.copy(
                            showBackdrop = if (current.existingClips.isNotEmpty() && !isGeneratedStageClip) {
                                current.sceneConfig.showBackdrop
                            } else {
                                false
                            },
                        ),
                    )
                }

                projectRepository.saveThreeDSceneToTimeline(
                    projectId = projectId,
                    backgroundAsset = bgAsset,
                    replaceFirstClipWithBackground = isGeneratedStageClip && current.existingClips.isNotEmpty(),
                    threeDLayers = syncedLayers,
                )
                _uiState.update { it.copy(autosaveStatus = "Autosaved") }
                onDone(projectId)
            } catch (t: Throwable) {
                postMessage("Failed to save 3D scene: ${t.message ?: "error"}")
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun openExportSheet() {
        _uiState.update { state ->
            state.copy(
                isPlaying = false,
                showExportSheet = true,
                exportState = if (state.exportState is Cartoon3DExportUiState.Error) {
                    Cartoon3DExportUiState.Idle
                } else {
                    state.exportState
                },
            )
        }
    }

    fun dismissExportSheet() {
        val busy = _uiState.value.exportState.let {
            it is Cartoon3DExportUiState.Preparing || it is Cartoon3DExportUiState.Exporting
        }
        if (!busy) {
            _uiState.update { it.copy(showExportSheet = false) }
        }
    }

    fun updateExportConfig(transform: (Cartoon3DExportConfig) -> Cartoon3DExportConfig) {
        _uiState.update { state ->
            state.copy(exportConfig = transform(state.exportConfig))
        }
    }

    fun startDirectExport() {
        val current = _uiState.value
        val busy = current.exportState is Cartoon3DExportUiState.Preparing ||
            current.exportState is Cartoon3DExportUiState.Exporting
        if (busy) return

        _uiState.update { it.copy(isPlaying = false) }
        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            exporter.exportThreeDScene(
                projectId = projectId,
                projectTitle = current.sceneConfig.sceneName.ifBlank { current.project?.title ?: "3D Cartoon Studio" },
                layers = current.viewportVisibleLayers,
                sceneConfig = current.sceneConfig,
                sceneDurationMs = current.sceneDurationMs,
                existingClips = current.existingClips,
                config = current.exportConfig,
                onStateChange = { nextExportState ->
                    _uiState.update { it.copy(exportState = nextExportState) }
                },
            )
        }
    }

    fun cancelDirectExport() {
        exporter.cancel()
        exportJob?.cancel()
        exportJob = null
        _uiState.update { it.copy(exportState = Cartoon3DExportUiState.Idle) }
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    // -------------------------------------------------------------------------
    // PART 1: NEW PROJECT, SCENE SETUP, TEMPLATES, IMPORT / EXPORT PROJECT
    // -------------------------------------------------------------------------

    fun saveProjectNow() {
        saveToTimeline(onDone = {
            _uiState.update { it.copy(autosaveStatus = "Saved", statusMessage = "3D project saved to NCC PRO") }
        })
    }

    fun updateProjectSpecs(
        aspectRatio: AspectRatioPreset? = null,
        resolution: ExportResolution? = null,
        fps: Int? = null,
    ) {
        val current = _uiState.value
        val nextRatio = aspectRatio ?: current.exportConfig.aspectRatio
        val nextRes = resolution ?: current.exportConfig.resolution
        val nextFps = fps ?: current.exportConfig.fps
        _uiState.update { st ->
            st.copy(
                project = st.project?.copy(
                    aspectRatio = nextRatio.id,
                    targetFps = nextFps,
                    targetResolution = nextRes.shortLabel,
                ),
                exportConfig = st.exportConfig.copy(
                    aspectRatio = nextRatio,
                    resolution = nextRes,
                    fps = nextFps,
                ),
                statusMessage = "Canvas updated: ${nextRatio.label} · ${nextRes.shortLabel} · $nextFps FPS",
            )
        }
        viewModelScope.launch {
            runCatching {
                projectRepository.updateProjectSpecs(
                    projectId = projectId,
                    aspectRatio = nextRatio,
                    targetFps = nextFps,
                    targetResolution = nextRes.shortLabel,
                )
            }
        }
    }

    fun applyProjectTemplate(template: ThreeDProjectTemplate) {
        recordUndoSnapshot()
        val dur = _uiState.value.sceneDurationMs.coerceIn(6_000L, 60_000L)
        val baseScene = ThreeDSceneConfig(
            sceneName = template.title,
            environmentPreset = template.environment,
            showBackdrop = true,
            showStageGrid = !template.environment.isGreenScreen,
            lightingPreset = when (template) {
                ThreeDProjectTemplate.CITY_CINEMA -> ThreeDLightingPreset.NIGHT
                ThreeDProjectTemplate.VILLAGE_STORY -> ThreeDLightingPreset.DAYLIGHT
                else -> ThreeDLightingPreset.SPOTLIGHT
            },
        )
        val templateLayers = when (template) {
            ThreeDProjectTemplate.HERO_STAGE -> {
                val starter = ThreeDLayerSpec.createStarterScene(dur).first()
                val rig = ThreeDRigSpec(
                    hasSkeleton = true,
                    showBonesOverlay = false,
                    autoRigged = true,
                    skinBound = true,
                    bones = ThreeDRigSpec.createHumanoidSkeleton(),
                )
                listOf(starter.copy(sceneConfig = baseScene, rigSpec = rig))
            }
            ThreeDProjectTemplate.VILLAGE_STORY -> {
                val c1 = ThreeDLayerSpec(
                    layerId = "tpl_v1_${System.nanoTime()}",
                    label = "Village Hero",
                    startMs = 0L,
                    durationMs = dur,
                    zOrder = 0,
                    modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                    baseTransform = ThreeDTransform(posX = -0.85f, rotY = 18f),
                    action = ThreeDActionPreset.TALK,
                    characterConfig = ThreeDCharacterConfig.fromStyle(ThreeDCharacterStyle.VILLAGE_CHARACTER),
                    sceneConfig = baseScene,
                )
                val c2 = ThreeDLayerSpec(
                    layerId = "tpl_v2_${System.nanoTime() + 1}",
                    label = "Chibi Friend",
                    startMs = 0L,
                    durationMs = dur,
                    zOrder = 1,
                    modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                    baseTransform = ThreeDTransform(posX = 0.85f, rotY = -18f),
                    action = ThreeDActionPreset.WAVE,
                    characterConfig = ThreeDCharacterConfig.fromStyle(ThreeDCharacterStyle.CHIBI_CHARACTER),
                    sceneConfig = baseScene,
                )
                listOf(c1, c2)
            }
            ThreeDProjectTemplate.PRODUCT_TURNTABLE -> {
                val torus = ThreeDLayerSpec(
                    layerId = "tpl_torus_${System.nanoTime()}",
                    label = "Metallic Torus",
                    startMs = 0L,
                    durationMs = dur,
                    zOrder = 0,
                    modelPreset = ThreeDModelPreset.OBJECT_3D,
                    objectType = ThreeDObjectType.SPHERE,
                    primaryColorArgb = 0xFF2979FFL,
                    accentColorArgb = 0xFFF5C542L,
                    action = ThreeDActionPreset.TURN,
                    materialOverride = Cartoon3DMaterialType.METALLIC,
                    meshModifier = ThreeDMeshModifierSpec(primitiveOverride = ThreeDMeshPrimitive.TORUS),
                    sceneConfig = baseScene,
                )
                val cone = ThreeDLayerSpec(
                    layerId = "tpl_cone_${System.nanoTime() + 1}",
                    label = "Gold Crystal Cone",
                    startMs = 0L,
                    durationMs = dur,
                    zOrder = 1,
                    modelPreset = ThreeDModelPreset.OBJECT_3D,
                    objectType = ThreeDObjectType.CUBE,
                    primaryColorArgb = 0xFFF5C542L,
                    accentColorArgb = 0xFF00E5FFL,
                    baseTransform = ThreeDTransform(posX = 1.2f, scaleX = 0.7f, scaleY = 0.7f, scaleZ = 0.7f),
                    action = ThreeDActionPreset.IDLE,
                    meshModifier = ThreeDMeshModifierSpec(primitiveOverride = ThreeDMeshPrimitive.CONE),
                    sceneConfig = baseScene,
                )
                listOf(torus, cone)
            }
            ThreeDProjectTemplate.ANIMAL_ADVENTURE -> {
                val foxCfg = ThreeDCharacterConfig.fromStyle(ThreeDCharacterStyle.CHIBI_CHARACTER).copy(
                    archetype = ThreeDCharacterArchetype.ANIMAL,
                    animalSpecies = ThreeDAnimalSpecies.FOX,
                    skinColorArgb = ThreeDAnimalSpecies.FOX.defaultFurArgb,
                )
                val bunnyCfg = ThreeDCharacterConfig.fromStyle(ThreeDCharacterStyle.CHIBI_CHARACTER).copy(
                    archetype = ThreeDCharacterArchetype.ANIMAL,
                    animalSpecies = ThreeDAnimalSpecies.BUNNY,
                    skinColorArgb = ThreeDAnimalSpecies.BUNNY.defaultFurArgb,
                )
                listOf(
                    ThreeDLayerSpec(
                        layerId = "tpl_fox_${System.nanoTime()}",
                        label = "3D Fox",
                        startMs = 0L,
                        durationMs = dur,
                        zOrder = 0,
                        modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                        baseTransform = ThreeDTransform(posX = -0.7f, rotY = 16f),
                        action = ThreeDActionPreset.JUMP,
                        characterConfig = foxCfg,
                        sceneConfig = baseScene,
                    ),
                    ThreeDLayerSpec(
                        layerId = "tpl_bunny_${System.nanoTime() + 1}",
                        label = "3D Bunny",
                        startMs = 0L,
                        durationMs = dur,
                        zOrder = 1,
                        modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                        baseTransform = ThreeDTransform(posX = 0.75f, rotY = -16f),
                        action = ThreeDActionPreset.HAPPY,
                        characterConfig = bunnyCfg,
                        sceneConfig = baseScene,
                    ),
                )
            }
            ThreeDProjectTemplate.CITY_CINEMA -> {
                val humanCfg = ThreeDCharacterConfig.fromStyle(ThreeDCharacterStyle.PROFESSIONAL_HUMAN).copy(
                    archetype = ThreeDCharacterArchetype.HUMAN,
                )
                listOf(
                    ThreeDLayerSpec(
                        layerId = "tpl_human_${System.nanoTime()}",
                        label = "Human Director",
                        startMs = 0L,
                        durationMs = dur,
                        zOrder = 0,
                        modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                        baseTransform = ThreeDTransform(posX = -0.6f, rotY = 14f),
                        action = ThreeDActionPreset.WALK,
                        characterConfig = humanCfg,
                        sceneConfig = baseScene,
                    ),
                    ThreeDLayerSpec(
                        layerId = "tpl_title_${System.nanoTime() + 1}",
                        label = "NCC PRO 3D Title",
                        startMs = 0L,
                        durationMs = dur,
                        zOrder = 1,
                        modelPreset = ThreeDModelPreset.OBJECT_3D,
                        objectType = ThreeDObjectType.TEXT_3D,
                        text3DContent = "NCC PRO",
                        baseTransform = ThreeDTransform(posX = 0f, posY = 1.85f, posZ = -0.6f, scaleX = 0.85f, scaleY = 0.85f, scaleZ = 0.85f),
                        action = ThreeDActionPreset.IDLE,
                        sceneConfig = baseScene,
                    ),
                )
            }
            ThreeDProjectTemplate.GREEN_SCREEN_VFX -> {
                val starter = ThreeDLayerSpec.createStarterScene(dur).first()
                listOf(starter.copy(sceneConfig = baseScene))
            }
        }

        _uiState.update { st ->
            st.copy(
                layers = templateLayers,
                selectedLayerId = templateLayers.firstOrNull()?.layerId,
                sceneConfig = baseScene,
                exportConfig = st.exportConfig.copy(
                    aspectRatio = template.aspectRatio,
                    resolution = template.defaultResolution,
                    fps = template.defaultFps,
                ),
                statusMessage = "Applied template: ${template.title}",
            )
        }
        updateProjectSpecs(template.aspectRatio, template.defaultResolution, template.defaultFps)
        scheduleAutosave()
    }

    fun exportProjectBundleJson(onExported: (File) -> Unit = {}) {
        val current = _uiState.value
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.filesDir, "threed_projects").apply { mkdirs() }
                    val safeTitle = current.sceneConfig.sceneName
                        .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                        .ifBlank { "ncc_3d_scene" }
                    val outFile = File(dir, "${safeTitle}_${System.currentTimeMillis()}.ncc3d.json")
                    val root = JSONObject().apply {
                        put("format", "NCC_PRO_3D_PROJECT_V1")
                        put("creator", "ARIF SKP")
                        put("sceneDurationMs", current.sceneDurationMs)
                        put("aspectRatio", current.exportConfig.aspectRatio.id)
                        put("resolution", current.exportConfig.resolution.id)
                        put("fps", current.exportConfig.fps)
                        put("sceneConfig", current.sceneConfig.toJson())
                        put(
                            "layers",
                            JSONArray().apply {
                                current.sortedLayers.forEach { layer ->
                                    put(
                                        JSONObject().apply {
                                            put("startMs", layer.startMs)
                                            put("durationMs", layer.durationMs)
                                            put("zOrder", layer.zOrder)
                                            put("payload", layer.toJsonString())
                                        }
                                    )
                                }
                            }
                        )
                    }
                    outFile.writeText(root.toString(2))
                    outFile
                }.getOrNull()
            }
            if (file != null) {
                postMessage("Project exported: ${file.name}")
                onExported(file)
            } else {
                postMessage("Could not export 3D project JSON")
            }
        }
    }

    fun importProjectBundleJson(uri: Uri) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: return@runCatching null
                    val root = JSONObject(text)
                    val sceneCfg = ThreeDSceneConfig.fromJson(root.optJSONObject("sceneConfig"))
                    val dur = root.optLong("sceneDurationMs", 8_000L).coerceIn(4_000L, 60_000L)
                    val layersArr = root.optJSONArray("layers") ?: return@runCatching null
                    val restored = buildList {
                        for (i in 0 until layersArr.length()) {
                            val item = layersArr.optJSONObject(i) ?: continue
                            val spec = ThreeDLayerSpec.fromJsonString(
                                json = item.optString("payload", ""),
                                startMs = item.optLong("startMs", 0L),
                                durationMs = item.optLong("durationMs", dur),
                                zOrderOverride = item.optInt("zOrder", i),
                            )
                            if (spec != null) add(spec.copy(sceneConfig = sceneCfg))
                        }
                    }
                    if (restored.isEmpty()) null else Triple(sceneCfg, dur, restored)
                }.getOrNull()
            }
            if (parsed != null) {
                recordUndoSnapshot()
                _uiState.update { st ->
                    st.copy(
                        sceneConfig = parsed.first,
                        sceneDurationMs = parsed.second,
                        layers = parsed.third,
                        selectedLayerId = parsed.third.first().layerId,
                        statusMessage = "Imported 3D project: ${parsed.first.sceneName}",
                    )
                }
                scheduleAutosave()
            } else {
                postMessage("Invalid .ncc3d.json project file")
            }
        }
    }

    // -------------------------------------------------------------------------
    // PART 1 SECTION 3: 3D MODELING & MESH OPERATIONS (7 PRIMITIVES + 13 OPS)
    // -------------------------------------------------------------------------

    fun addMeshPrimitive(primitive: ThreeDMeshPrimitive) {
        recordUndoSnapshot()
        val current = _uiState.value
        val offsetX = ((current.layers.size % 5) - 2) * 0.65f
        val mappedObjType = when (primitive) {
            ThreeDMeshPrimitive.CUBE -> ThreeDObjectType.CUBE
            ThreeDMeshPrimitive.SPHERE -> ThreeDObjectType.SPHERE
            ThreeDMeshPrimitive.CYLINDER -> ThreeDObjectType.CYLINDER
            ThreeDMeshPrimitive.PLANE -> ThreeDObjectType.PLANE
            ThreeDMeshPrimitive.CUSTOM_MESH -> ThreeDObjectType.CUSTOM_MODEL
            ThreeDMeshPrimitive.CONE, ThreeDMeshPrimitive.TORUS -> ThreeDObjectType.CUBE
        }
        val newLayer = ThreeDLayerSpec(
            layerId = "mesh_${primitive.id}_${System.nanoTime()}",
            label = "${primitive.label} ${current.layers.size + 1}",
            startMs = 0L,
            durationMs = current.sceneDurationMs,
            zOrder = (current.layers.maxOfOrNull { it.zOrder } ?: -1) + 1,
            isVisible = true,
            modelPreset = ThreeDModelPreset.OBJECT_3D,
            objectType = mappedObjType,
            primaryColorArgb = primitive.defaultPrimaryArgb,
            accentColorArgb = primitive.defaultAccentArgb,
            baseTransform = ThreeDTransform(posX = offsetX, posY = 0f, posZ = 0f),
            action = ThreeDActionPreset.IDLE,
            sceneConfig = current.sceneConfig,
            meshModifier = ThreeDMeshModifierSpec(primitiveOverride = primitive),
        )
        _uiState.update { st ->
            st.copy(
                layers = st.layers + newLayer,
                selectedLayerId = newLayer.layerId,
                statusMessage = "Added 3D ${primitive.label}",
            )
        }
        scheduleAutosave()
    }

    fun applyMeshOperation(
        op: ThreeDMeshOperation,
        recordUndo: Boolean = true,
        transform: (ThreeDMeshModifierSpec) -> ThreeDMeshModifierSpec,
    ) {
        updateSelectedLayer(recordUndo = recordUndo) { cur ->
            if (cur.isLocked) {
                cur
            } else {
                val updatedMod = transform(cur.meshModifier).recordOp(op).clamped()
                cur.copy(meshModifier = updatedMod)
            }
        }
        if (recordUndo) {
            postMessage("Applied ${op.label}")
        }
    }

    fun resetSelectedMeshModifiers() {
        updateSelectedLayer(recordUndo = true) { cur ->
            if (cur.isLocked) cur else cur.copy(
                meshModifier = ThreeDMeshModifierSpec(primitiveOverride = cur.meshModifier.primitiveOverride),
            )
        }
        postMessage("Reset mesh modifiers")
    }

    // -------------------------------------------------------------------------
    // PART 1 SECTION 4: CHARACTER CREATION (HUMAN / CARTOON / ANIMAL)
    // -------------------------------------------------------------------------

    fun addArchetypeCharacter(
        archetype: ThreeDCharacterArchetype,
        animalSpecies: ThreeDAnimalSpecies = ThreeDAnimalSpecies.FOX,
    ) {
        recordUndoSnapshot()
        val current = _uiState.value
        val offsetX = ((current.layers.size % 5) - 2) * 0.72f
        val baseStyle = when (archetype) {
            ThreeDCharacterArchetype.HUMAN -> ThreeDCharacterStyle.PROFESSIONAL_HUMAN
            ThreeDCharacterArchetype.CARTOON -> ThreeDCharacterStyle.MODERN_HOODIE
            ThreeDCharacterArchetype.ANIMAL -> ThreeDCharacterStyle.CHIBI_CHARACTER
        }
        val cfg = ThreeDCharacterConfig.fromStyle(baseStyle).copy(
            archetype = archetype,
            animalSpecies = animalSpecies,
            skinColorArgb = if (archetype == ThreeDCharacterArchetype.ANIMAL) animalSpecies.defaultFurArgb else baseStyle.defaultSkinArgb,
            hairStyle = if (archetype == ThreeDCharacterArchetype.ANIMAL) ThreeDHairStyle.BALD else baseStyle.let { ThreeDCharacterConfig.fromStyle(it).hairStyle },
            proportions = when (archetype) {
                ThreeDCharacterArchetype.HUMAN -> ThreeDBodyProportions(heightScale = 1.12f, headSizeScale = 0.88f, torsoWidthScale = 0.96f)
                ThreeDCharacterArchetype.CARTOON -> ThreeDBodyProportions(heightScale = 1.0f, headSizeScale = 1.12f, torsoWidthScale = 1.0f)
                ThreeDCharacterArchetype.ANIMAL -> ThreeDBodyProportions(heightScale = 0.92f, headSizeScale = 1.20f, torsoWidthScale = 0.95f)
            },
        )
        val label = when (archetype) {
            ThreeDCharacterArchetype.HUMAN -> "Human Character ${current.layers.size + 1}"
            ThreeDCharacterArchetype.CARTOON -> "Cartoon Hero ${current.layers.size + 1}"
            ThreeDCharacterArchetype.ANIMAL -> "${animalSpecies.label} ${current.layers.size + 1}"
        }
        val newLayer = ThreeDLayerSpec(
            layerId = "char_${archetype.id}_${System.nanoTime()}",
            label = label,
            startMs = 0L,
            durationMs = current.sceneDurationMs,
            zOrder = (current.layers.maxOfOrNull { it.zOrder } ?: -1) + 1,
            isVisible = true,
            modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
            primaryColorArgb = cfg.clothing.topColorArgb,
            accentColorArgb = cfg.clothing.accessoryColorArgb,
            baseTransform = ThreeDTransform(posX = offsetX),
            action = ThreeDActionPreset.IDLE,
            sceneConfig = current.sceneConfig,
            characterConfig = cfg,
        )
        _uiState.update { st ->
            st.copy(
                layers = st.layers + newLayer,
                selectedLayerId = newLayer.layerId,
                statusMessage = "Created $label",
            )
        }
        scheduleAutosave()
    }

    fun updateSelectedCharacterArchetype(
        archetype: ThreeDCharacterArchetype,
        animalSpecies: ThreeDAnimalSpecies? = null,
    ) {
        updateSelectedLayer { cur ->
            val species = animalSpecies ?: cur.characterConfig.animalSpecies
            val nextStyle = when (archetype) {
                ThreeDCharacterArchetype.HUMAN -> ThreeDCharacterStyle.PROFESSIONAL_HUMAN
                ThreeDCharacterArchetype.CARTOON -> if (cur.characterConfig.style == ThreeDCharacterStyle.PROFESSIONAL_HUMAN) {
                    ThreeDCharacterStyle.MODERN_HOODIE
                } else {
                    cur.characterConfig.style
                }
                ThreeDCharacterArchetype.ANIMAL -> ThreeDCharacterStyle.CHIBI_CHARACTER
            }
            val updated = cur.characterConfig.withStylePreset(nextStyle).copy(
                archetype = archetype,
                animalSpecies = species,
                skinColorArgb = if (archetype == ThreeDCharacterArchetype.ANIMAL) species.defaultFurArgb else cur.characterConfig.skinColorArgb,
                hairStyle = if (archetype == ThreeDCharacterArchetype.ANIMAL) ThreeDHairStyle.BALD else cur.characterConfig.hairStyle,
            )
            cur.copy(
                modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                label = if (archetype == ThreeDCharacterArchetype.ANIMAL) species.label else archetype.label,
                characterConfig = updated,
            )
        }
        postMessage("Switched to ${archetype.label}")
    }

    // -------------------------------------------------------------------------
    // PART 1 SECTION 5: RIGGING STUDIO (SKELETON, BONES, IK/FK, AUTO-RIG, WEIGHTS, FACIAL)
    // -------------------------------------------------------------------------

    fun addSkeletonToSelected() {
        updateSelectedLayer { cur ->
            val props = cur.characterConfig.proportions
            val bones = ThreeDRigSpec.createHumanoidSkeleton(
                heightScale = props.heightScale,
                torsoWidth = props.torsoWidthScale,
            )
            cur.copy(
                rigSpec = cur.rigSpec.copy(
                    hasSkeleton = true,
                    showBonesOverlay = true,
                    bones = bones,
                    activeBoneId = "spine",
                ),
            )
        }
        postMessage("3D Skeleton armature added (12 bones)")
    }

    fun addChildBoneToSelected(customName: String) {
        updateSelectedLayer { cur ->
            val currentRig = if (cur.rigSpec.hasSkeleton && cur.rigSpec.bones.isNotEmpty()) {
                cur.rigSpec
            } else {
                cur.rigSpec.copy(
                    hasSkeleton = true,
                    showBonesOverlay = true,
                    bones = ThreeDRigSpec.createHumanoidSkeleton(),
                )
            }
            val parent = currentRig.activeBone ?: currentRig.bones.first()
            val newId = "bone_${currentRig.bones.size + 1}_${System.nanoTime() % 1000}"
            val name = customName.trim().ifBlank { "Custom Bone ${currentRig.bones.size + 1}" }
            val newBone = ThreeDBoneNode(
                id = newId,
                name = name,
                parentId = parent.id,
                head = parent.tail,
                tail = parent.tail + Vec3(0.22f, 0.24f, 0.08f),
                weight = 0.75f,
            )
            cur.copy(
                rigSpec = currentRig.copy(
                    hasSkeleton = true,
                    showBonesOverlay = true,
                    bones = currentRig.bones + newBone,
                    activeBoneId = newId,
                ),
            )
        }
        postMessage("Added bone to armature")
    }

    fun autoRigSelectedLayer() {
        updateSelectedLayer { cur ->
            val props = cur.characterConfig.proportions
            val fittedBones = ThreeDRigSpec.createHumanoidSkeleton(
                heightScale = props.heightScale * props.characterScale,
                torsoWidth = props.torsoWidthScale * props.characterScale,
            )
            cur.copy(
                rigSpec = cur.rigSpec.copy(
                    hasSkeleton = true,
                    showBonesOverlay = true,
                    autoRigged = true,
                    skinBound = true,
                    controlMode = ThreeDRigControlMode.HYBRID,
                    bones = fittedBones,
                    activeBoneId = "spine",
                ),
            )
        }
        postMessage("Auto-Rigging complete · 12 bones bound to mesh")
    }

    fun toggleSkinBindingSelected() {
        updateSelectedLayer { cur ->
            val rig = if (cur.rigSpec.hasSkeleton) cur.rigSpec else cur.rigSpec.copy(
                hasSkeleton = true,
                showBonesOverlay = true,
                bones = ThreeDRigSpec.createHumanoidSkeleton(),
            )
            cur.copy(rigSpec = rig.copy(skinBound = !rig.skinBound))
        }
        val bound = _uiState.value.selectedLayer?.rigSpec?.skinBound == true
        postMessage(if (bound) "Skin bound to 3D skeleton" else "Skin unbound")
    }

    fun updateSelectedRig(
        recordUndo: Boolean = false,
        transform: (ThreeDRigSpec) -> ThreeDRigSpec,
    ) {
        updateSelectedLayer(recordUndo = recordUndo) { cur ->
            if (cur.isLocked) cur else cur.copy(rigSpec = transform(cur.rigSpec))
        }
    }

    fun updateFacialRigWeights(
        jawOpen: Float? = null,
        browRaise: Float? = null,
        smile: Float? = null,
        blink: Float? = null,
    ) {
        updateSelectedLayer(recordUndo = false) { cur ->
            if (cur.isLocked) return@updateSelectedLayer cur
            val nextRig = cur.rigSpec.copy(
                hasSkeleton = true,
                facialJawOpen = (jawOpen ?: cur.rigSpec.facialJawOpen).coerceIn(0f, 1f),
                facialBrowRaise = (browRaise ?: cur.rigSpec.facialBrowRaise).coerceIn(-1f, 1f),
                facialSmile = (smile ?: cur.rigSpec.facialSmile).coerceIn(0f, 1f),
                facialBlink = (blink ?: cur.rigSpec.facialBlink).coerceIn(0f, 1f),
            )
            val resolvedExpr = when {
                nextRig.facialBlink > 0.78f -> ThreeDFacialExpression.SLEEPING
                nextRig.facialJawOpen > 0.65f && nextRig.facialBrowRaise > 0.25f -> ThreeDFacialExpression.SURPRISED
                nextRig.facialBrowRaise < -0.45f -> ThreeDFacialExpression.ANGRY
                nextRig.facialSmile > 0.65f -> ThreeDFacialExpression.LAUGHING
                nextRig.facialJawOpen > 0.35f -> ThreeDFacialExpression.TALKING
                else -> ThreeDFacialExpression.HAPPY
            }
            cur.copy(
                rigSpec = nextRig,
                characterConfig = cur.characterConfig.copy(
                    expression = resolvedExpr,
                    expressionIntensity = maxOf(nextRig.facialSmile, nextRig.facialJawOpen, kotlin.math.abs(nextRig.facialBrowRaise)).coerceIn(0.35f, 1f),
                    lipSync = cur.characterConfig.lipSync.copy(
                        talkingEnabled = nextRig.facialJawOpen > 0.25f,
                        mouthShapeOverride = if (nextRig.facialJawOpen > 0.55f) ThreeDMouthShape.WIDE_AH else ThreeDMouthShape.AUTO,
                    ),
                ),
            )
        }
    }

    // -------------------------------------------------------------------------
    // PART 2: TIMELINE SPLIT/ZOOM, ANIMATION ENGINE, MULTI-CAM, LIGHTING, MATERIALS, WORLD, VFX & 3D EDITING
    // -------------------------------------------------------------------------

    fun setTimelineZoom(zoom: Float) {
        _uiState.update { it.copy(timelineZoom = zoom.coerceIn(0.5f, 4.0f)) }
    }

    fun splitSelectedLayerAtPlayhead() {
        val state = _uiState.value
        val target = state.selectedLayer ?: return
        if (target.isLocked) {
            postMessage("Unlock '${target.label}' before splitting")
            return
        }
        val splitMs = state.playheadMs
        val minSeg = 400L
        if (splitMs <= target.startMs + minSeg || splitMs >= target.endMs - minSeg) {
            postMessage("Move playhead inside '${target.label}' to split clip")
            return
        }
        recordUndoSnapshot()
        val firstDur = (splitMs - target.startMs).coerceAtLeast(minSeg)
        val secondDur = (target.endMs - splitMs).coerceAtLeast(minSeg)
        val nextZ = (state.layers.maxOfOrNull { it.zOrder } ?: -1) + 1
        val firstKfs = target.keyframes.filter { it.timeMs <= firstDur }
        val secondKfs = target.keyframes
            .filter { it.timeMs > firstDur }
            .map { it.copy(timeMs = (it.timeMs - firstDur).coerceAtLeast(0L)) }
        val firstHalf = target.copy(
            durationMs = firstDur,
            keyframes = firstKfs,
        )
        val secondHalf = target.copy(
            layerId = "threed_split_${System.nanoTime()}",
            linkedTrackItemId = null,
            label = "${target.label} (Part 2)",
            startMs = splitMs,
            durationMs = secondDur,
            zOrder = nextZ,
            keyframes = secondKfs,
        )
        _uiState.update { cur ->
            cur.copy(
                layers = cur.layers.map { if (it.layerId == target.layerId) firstHalf else it } + secondHalf,
                selectedLayerId = secondHalf.layerId,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusMessage = "Split '${target.label}' at ${"%.1f".format(splitMs / 1000f)}s",
            )
        }
        scheduleAutosave()
    }

    fun updateAnimationEngine(
        recordUndo: Boolean = false,
        transform: (ThreeDAnimationEngineConfig) -> ThreeDAnimationEngineConfig,
    ) {
        updateSceneConfig(recordUndo = recordUndo) { cfg ->
            val next = transform(cfg.animationEngine).clamped()
            cfg.copy(animationEngine = next)
        }
        val loop = _uiState.value.sceneConfig.animationEngine.loopAnimation
        if (_uiState.value.isLooping != loop) {
            _uiState.update { it.copy(isLooping = loop) }
        }
    }

    fun applyPosePreset(pose: ThreeDPosePreset) {
        val sel = _uiState.value.selectedLayer ?: return
        if (sel.isLocked) {
            postMessage("Unlock '${sel.label}' to apply pose")
            return
        }
        updateSelectedLayer(recordUndo = true) { cur ->
            val ensuredRig = if (cur.rigSpec.hasSkeleton && cur.rigSpec.bones.isNotEmpty()) {
                cur.rigSpec
            } else {
                cur.rigSpec.copy(
                    hasSkeleton = true,
                    bones = ThreeDRigSpec.createHumanoidSkeleton(),
                )
            }
            val posedBones = ensuredRig.bones.map { b ->
                if (b.id == "spine") b.copy(rotZ = pose.spineBendZ) else b
            }
            cur.copy(
                action = pose.action,
                rigSpec = ensuredRig.copy(
                    bones = posedBones,
                    ikLeftHandY = pose.ikLeftHandY,
                    ikRightHandY = pose.ikRightHandY,
                ),
            )
        }
        updateAnimationEngine(recordUndo = false) { it.copy(activePose = pose) }
        postMessage("Applied Pose '${pose.label}' to ${sel.label}")
    }

    fun retargetAnimationFromLayer(sourceLayerId: String) {
        val state = _uiState.value
        val source = state.layers.firstOrNull { it.layerId == sourceLayerId } ?: return
        val target = state.selectedLayer ?: return
        if (source.layerId == target.layerId) {
            postMessage("Choose a different source layer to retarget from")
            return
        }
        if (target.isLocked) {
            postMessage("Unlock '${target.label}' before retargeting")
            return
        }
        updateSelectedLayer(recordUndo = true) { cur ->
            val targetRig = if (cur.rigSpec.hasSkeleton && cur.rigSpec.bones.isNotEmpty()) {
                cur.rigSpec
            } else {
                cur.rigSpec.copy(hasSkeleton = true, bones = ThreeDRigSpec.createHumanoidSkeleton())
            }
            val sourceBoneMap = source.rigSpec.bones.associateBy { it.id }
            val retargetedBones = targetRig.bones.map { b ->
                val sb = sourceBoneMap[b.id]
                if (sb != null) b.copy(rotX = sb.rotX, rotY = sb.rotY, rotZ = sb.rotZ) else b
            }
            cur.copy(
                action = source.action,
                keyframes = source.keyframes,
                rigSpec = targetRig.copy(
                    bones = retargetedBones,
                    ikLeftHandY = source.rigSpec.ikLeftHandY,
                    ikRightHandY = source.rigSpec.ikRightHandY,
                    ikLeftFootY = source.rigSpec.ikLeftFootY,
                    ikRightFootY = source.rigSpec.ikRightFootY,
                ),
            )
        }
        postMessage("Retargeted motion from '${source.label}' to '${target.label}'")
    }

    fun addNlaStrip(action: ThreeDActionPreset) {
        val playhead = _uiState.value.playheadMs
        val maxDur = _uiState.value.sceneDurationMs
        val dur = (maxDur - playhead).coerceIn(1_200L, 3_000L)
        val newStrip = ThreeDNlaStrip(
            id = "nla_${System.nanoTime()}",
            name = "${action.label} Strip",
            action = action,
            startMs = playhead.coerceIn(0L, (maxDur - 500L).coerceAtLeast(0L)),
            durationMs = dur,
            blendWeight = 1.0f,
            loopCount = 1,
        )
        updateAnimationEngine(recordUndo = true) { eng ->
            eng.copy(nlaStrips = eng.nlaStrips + newStrip)
        }
        updateSelectedLayer(recordUndo = false) { it.copy(action = action) }
        postMessage("Added NLA strip '${newStrip.name}'")
    }

    fun deleteNlaStrip(stripId: String) {
        updateAnimationEngine(recordUndo = true) { eng ->
            eng.copy(nlaStrips = eng.nlaStrips.filterNot { it.id == stripId })
        }
        postMessage("Removed NLA strip")
    }

    // --- Part 2 Section 2: Multi-Camera Rig Actions ---

    fun addCameraRig() {
        val currentCount = _uiState.value.sceneConfig.multiCamera.cameras.size
        val presets = listOf(
            Triple(ThreeDCameraMode.ZOOM, 18f, 3.2f),
            Triple(ThreeDCameraMode.CINEMATIC, -32f, 7.6f),
            Triple(ThreeDCameraMode.SIDE, 72f, 4.8f),
            Triple(ThreeDCameraMode.TOP, 0f, 6.2f),
        )
        val (mode, yaw, zoom) = presets[currentCount % presets.size]
        val newCam = ThreeDCameraRig(
            id = "cam_${System.nanoTime()}",
            name = "Camera ${currentCount + 1}",
            mode = mode,
            yawDeg = yaw,
            pitchDeg = if (mode == ThreeDCameraMode.TOP) 62f else 14f,
            zoomDistance = zoom,
            focusLayerId = _uiState.value.selectedLayerId,
        ).clamped()
        updateSceneConfig(recordUndo = true) { cfg ->
            val nextMulti = cfg.multiCamera.copy(
                cameras = cfg.multiCamera.cameras + newCam,
                activeCameraId = newCam.id,
            )
            applyCameraRigToScene(cfg.copy(multiCamera = nextMulti), newCam)
        }
        postMessage("Added '${newCam.name}' (${newCam.mode.label})")
    }

    fun selectCameraRig(cameraId: String) {
        updateSceneConfig(recordUndo = false) { cfg ->
            val target = cfg.multiCamera.cameras.firstOrNull { it.id == cameraId } ?: return@updateSceneConfig cfg
            val nextMulti = cfg.multiCamera.copy(activeCameraId = target.id)
            applyCameraRigToScene(cfg.copy(multiCamera = nextMulti), target)
        }
    }

    fun deleteCameraRig(cameraId: String) {
        val cams = _uiState.value.sceneConfig.multiCamera.cameras
        if (cams.size <= 1) {
            postMessage("At least 1 active camera is required")
            return
        }
        updateSceneConfig(recordUndo = true) { cfg ->
            val remaining = cfg.multiCamera.cameras.filterNot { it.id == cameraId }
            val nextActive = remaining.first()
            val nextMulti = cfg.multiCamera.copy(cameras = remaining, activeCameraId = nextActive.id)
            applyCameraRigToScene(cfg.copy(multiCamera = nextMulti), nextActive)
        }
        postMessage("Deleted camera rig")
    }

    fun updateActiveCameraRig(
        recordUndo: Boolean = false,
        transform: (ThreeDCameraRig) -> ThreeDCameraRig,
    ) {
        updateSceneConfig(recordUndo = recordUndo) { cfg ->
            val nextMulti = cfg.multiCamera.updateActive(transform)
            applyCameraRigToScene(cfg.copy(multiCamera = nextMulti), nextMulti.activeCamera)
        }
    }

    private fun applyCameraRigToScene(cfg: ThreeDSceneConfig, rig: ThreeDCameraRig): ThreeDSceneConfig {
        val resolvedMode = when {
            rig.followEnabled -> ThreeDCameraMode.FOLLOW
            rig.trackingEnabled -> ThreeDCameraMode.CINEMATIC
            else -> rig.mode
        }
        return cfg.copy(
            cameraMode = resolvedMode,
            orbitYawDeg = rig.yawDeg,
            orbitPitchDeg = rig.pitchDeg,
            cameraRollDeg = rig.rollDeg,
            zoomDistance = rig.zoomDistance,
            panX = rig.panX,
            panY = rig.panY,
            cameraFocusLayerId = rig.focusLayerId,
        )
    }

    // --- Part 2 Section 3: Advanced Lighting ---

    fun updateAdvancedLighting(
        recordUndo: Boolean = false,
        transform: (ThreeDAdvancedLightingConfig) -> ThreeDAdvancedLightingConfig,
    ) {
        updateSceneConfig(recordUndo = recordUndo) { cfg ->
            val nextAdv = transform(cfg.advancedLighting).clamped()
            cfg.copy(advancedLighting = nextAdv)
        }
    }

    // --- Part 2 Section 4: Surface Material & Procedural Textures ---

    fun updateSelectedSurfaceMaterial(
        recordUndo: Boolean = false,
        transform: (ThreeDMaterialSurfaceConfig) -> ThreeDMaterialSurfaceConfig,
    ) {
        updateSelectedLayer(recordUndo = recordUndo) { cur ->
            if (cur.isLocked) cur else {
                val nextMat = transform(cur.surfaceMaterial).clamped()
                cur.copy(
                    surfaceMaterial = nextMat,
                    opacity = (1f - nextMat.transparency).coerceIn(0.15f, 1f),
                )
            }
        }
    }

    fun applyPbrPresetToSelected(preset: ThreeDPbrPreset) {
        updateSelectedLayer(recordUndo = true) { cur ->
            if (cur.isLocked) cur else cur.copy(
                primaryColorArgb = preset.baseColorArgb,
                opacity = (1f - preset.transparency).coerceIn(0.15f, 1f),
                surfaceMaterial = cur.surfaceMaterial.copy(
                    metallic = preset.metallic,
                    roughness = preset.roughness,
                    transparency = preset.transparency,
                    pbrPreset = preset,
                ).clamped(),
            )
        }
        postMessage("Applied PBR preset '${preset.label}'")
    }

    fun paintTextureStrokeSelected(brushColorArgb: Long) {
        updateSelectedLayer(recordUndo = true) { cur ->
            if (cur.isLocked) cur else cur.copy(
                surfaceMaterial = cur.surfaceMaterial.copy(
                    texturePattern = ThreeDProceduralTexturePattern.PAINTED_STROKES,
                    paintBrushColorArgb = brushColorArgb,
                    paintStrokesCount = (cur.surfaceMaterial.paintStrokesCount + 1).coerceAtMost(32),
                ).clamped(),
            )
        }
        postMessage("Painted texture stroke onto 3D surface")
    }

    fun updateSelectedLayerPrimaryColor(argb: Long) {
        updateSelectedLayer(recordUndo = true) { cur ->
            if (cur.isLocked) cur else cur.copy(primaryColorArgb = argb)
        }
    }

    // --- Part 2 Section 5: Environment & World Builder ---

    fun updateWorldConfig(
        recordUndo: Boolean = false,
        transform: (ThreeDWorldConfig) -> ThreeDWorldConfig,
    ) {
        updateSceneConfig(recordUndo = recordUndo) { cfg ->
            cfg.copy(worldConfig = transform(cfg.worldConfig).clamped())
        }
    }

    fun resetWorldConfig() {
        updateSceneConfig(recordUndo = true) { cfg ->
            cfg.copy(worldConfig = ThreeDWorldConfig())
        }
        postMessage("World elements cleared")
    }

    // --- Part 2 Section 6: VFX & Physics Simulation ---

    fun updateVfxPhysics(
        recordUndo: Boolean = false,
        transform: (ThreeDVfxPhysicsConfig) -> ThreeDVfxPhysicsConfig,
    ) {
        updateSceneConfig(recordUndo = recordUndo) { cfg ->
            cfg.copy(vfxPhysics = transform(cfg.vfxPhysics).clamped())
        }
    }

    fun triggerExplosionAtPlayhead() {
        val nowMs = _uiState.value.playheadMs
        updateVfxPhysics(recordUndo = true) { vfx ->
            vfx.copy(
                explosionEnabled = true,
                explosionTriggerMs = nowMs,
            )
        }
        if (!_uiState.value.isPlaying) {
            togglePlay()
        }
        postMessage("Explosion triggered at ${"%.1f".format(nowMs / 1000f)}s")
    }

    // --- Part 2 Section 7: 3D Editing & Transform Tools ---

    fun updateSelectedHierarchyMeta(
        recordUndo: Boolean = false,
        transform: (ThreeDLayerHierarchyMeta) -> ThreeDLayerHierarchyMeta,
    ) {
        updateSelectedLayer(recordUndo = recordUndo) { cur ->
            cur.copy(hierarchyMeta = transform(cur.hierarchyMeta).clamped())
        }
    }

    fun nudgeSelectedTransform(
        dx: Float = 0f,
        dy: Float = 0f,
        dz: Float = 0f,
        dRotX: Float = 0f,
        dRotY: Float = 0f,
        dRotZ: Float = 0f,
        dScale: Float = 0f,
    ) {
        val sel = _uiState.value.selectedLayer ?: return
        if (sel.isLocked) {
            postMessage("'${sel.label}' is locked")
            return
        }
        val meta = sel.hierarchyMeta
        val (worldDx, worldDz) = if (meta.transformSpace == ThreeDTransformSpace.LOCAL && (dx != 0f || dz != 0f)) {
            val rad = Math.toRadians(sel.baseTransform.rotY.toDouble())
            val cosR = kotlin.math.cos(rad).toFloat()
            val sinR = kotlin.math.sin(rad).toFloat()
            (dx * cosR + dz * sinR) to (-dx * sinR + dz * cosR)
        } else {
            dx to dz
        }
        fun maybeSnap(value: Float): Float {
            if (!meta.snapEnabled) return value
            val step = meta.snapGridStep.coerceAtLeast(0.05f)
            return kotlin.math.round(value / step) * step
        }
        updateSelectedLayer(recordUndo = false) { cur ->
            val t = cur.baseTransform
            cur.copy(
                baseTransform = t.copy(
                    posX = maybeSnap(t.posX + worldDx),
                    posY = maybeSnap(t.posY + dy),
                    posZ = maybeSnap(t.posZ + worldDz),
                    rotX = t.rotX + dRotX,
                    rotY = t.rotY + dRotY,
                    rotZ = t.rotZ + dRotZ,
                    scaleX = (t.scaleX + dScale).coerceIn(0.25f, 2.5f),
                    scaleY = (t.scaleY + dScale).coerceIn(0.25f, 2.5f),
                    scaleZ = (t.scaleZ + dScale).coerceIn(0.25f, 2.5f),
                ).clamped(),
            )
        }
    }

    fun alignSelectedLayer(target: ThreeDAlignTarget) {
        val sel = _uiState.value.selectedLayer ?: return
        if (sel.isLocked) {
            postMessage("Unlock '${sel.label}' to align")
            return
        }
        updateSelectedLayer(recordUndo = true) { cur ->
            val t = cur.baseTransform
            val next = when (target) {
                ThreeDAlignTarget.CENTER_ORIGIN -> t.copy(posX = 0f, posY = 0f, posZ = 0f)
                ThreeDAlignTarget.FLOOR_GROUND -> t.copy(posY = 0f)
                ThreeDAlignTarget.LEFT_STAGE -> t.copy(posX = -1.35f)
                ThreeDAlignTarget.RIGHT_STAGE -> t.copy(posX = 1.35f)
                ThreeDAlignTarget.FRONT_STAGE -> t.copy(posZ = 1.15f)
            }
            cur.copy(baseTransform = next.clamped())
        }
        postMessage("Aligned '${sel.label}' → ${target.label}")
    }

    fun groupSelectedLayer(groupName: String?) {
        val clean = groupName?.trim()?.takeIf { it.isNotBlank() }
        updateSelectedHierarchyMeta(recordUndo = true) { it.copy(groupId = clean) }
        postMessage(if (clean != null) "Assigned to group '$clean'" else "Removed from group")
    }

    fun parentSelectedLayerTo(parentId: String?) {
        val sel = _uiState.value.selectedLayer ?: return
        if (parentId == sel.layerId) return
        updateSelectedHierarchyMeta(recordUndo = true) { it.copy(parentLayerId = parentId) }
        val parentName = _uiState.value.layers.firstOrNull { it.layerId == parentId }?.label
        postMessage(if (parentName != null) "Parented '${sel.label}' to '$parentName'" else "Unparented '${sel.label}'")
    }

    // -------------------------------------------------------------------------
    // PART 3: RENDERING ENGINE, AI 3D STUDIO, MULTI-FORMAT EXPORT & PRO TOOLS
    // -------------------------------------------------------------------------

    fun updateRenderConfig(
        recordUndo: Boolean = false,
        transform: (ThreeDRenderEngineConfig) -> ThreeDRenderEngineConfig,
    ) {
        updateSceneConfig(recordUndo = recordUndo) { cfg ->
            val nextRender = transform(cfg.renderConfig).clamped()
            cfg.copy(
                renderConfig = nextRender,
                lightingConfig = cfg.lightingConfig.copy(shadowsEnabled = nextRender.shadowsRenderingEnabled),
                materialEffects = cfg.materialEffects.copy(
                    ambientOcclusionEnabled = nextRender.ambientOcclusionEnabled,
                    ambientOcclusionStrength = nextRender.ambientOcclusionStrength,
                ),
            )
        }
        val nextBackend = _uiState.value.sceneConfig.renderConfig.renderBackend
        _uiState.update { st ->
            st.copy(
                exportConfig = st.exportConfig.copy(
                    useHardwareEncoder = nextBackend == ThreeDRenderBackend.GPU,
                ),
            )
        }
    }

    fun updateProPipeline(
        recordUndo: Boolean = false,
        transform: (ThreeDProPipelineConfig) -> ThreeDProPipelineConfig,
    ) {
        updateSceneConfig(recordUndo = recordUndo) { cfg ->
            cfg.copy(proPipeline = transform(cfg.proPipeline).clamped())
        }
    }

    fun applySculptBrushToSelected(brush: ThreeDSculptBrushType, strength: Float) {
        val clampedStr = strength.coerceIn(0.1f, 1.0f)
        updateProPipeline(recordUndo = false) { it.copy(activeSculptBrush = brush) }
        updateSelectedLayer(recordUndo = true) { cur ->
            if (cur.isLocked) cur else {
                val mod = cur.meshModifier.copy(
                    sculptMode = brush.sculptMode,
                    sculptStrength = if (brush == ThreeDSculptBrushType.SMOOTH_POLISH) cur.meshModifier.sculptStrength else clampedStr,
                    smoothIterations = if (brush == ThreeDSculptBrushType.SMOOTH_POLISH) (clampedStr * 4f).toInt().coerceIn(1, 4) else cur.meshModifier.smoothIterations,
                ).recordOp(ThreeDMeshOperation.SCULPT).clamped()
                cur.copy(meshModifier = mod)
            }
        }
        postMessage("Applied ${brush.label} (${(clampedStr * 100).toInt()}%)")
    }

    fun applyRetopologyToSelected(targetRatio: Float) {
        val clamped = targetRatio.coerceIn(0.20f, 1.0f)
        val density = when {
            clamped <= 0.35f -> 1
            clamped <= 0.70f -> 2
            else -> 3
        }
        updateProPipeline(recordUndo = false) { it.copy(retopologyTargetRatio = clamped) }
        updateSelectedLayer(recordUndo = true) { cur ->
            if (cur.isLocked) cur else {
                cur.copy(
                    meshModifier = cur.meshModifier.copy(
                        remeshDensity = density,
                        subdivisionLevel = if (clamped > 0.75f) 1 else 0,
                    ).recordOp(ThreeDMeshOperation.REMESH).clamped(),
                )
            }
        }
        postMessage("Retopology applied (${(clamped * 100).toInt()}% density)")
    }

    fun applyUvUnwrapToSelected(mode: String) {
        val clean = mode.ifBlank { "Smart Box" }
        val (uvX, uvY) = when (clean) {
            "Cylindrical" -> 2.0f to 1.0f
            "Spherical" -> 2.5f to 2.5f
            "Planar" -> 1.0f to 1.0f
            else -> 1.5f to 1.5f
        }
        updateProPipeline(recordUndo = false) { it.copy(uvUnwrapMode = clean) }
        updateSelectedLayer(recordUndo = true) { cur ->
            if (cur.isLocked) cur else {
                cur.copy(
                    surfaceMaterial = cur.surfaceMaterial.copy(
                        uvScaleX = uvX,
                        uvScaleY = uvY,
                        texturePattern = if (cur.surfaceMaterial.texturePattern == ThreeDProceduralTexturePattern.SOLID) {
                            ThreeDProceduralTexturePattern.CHECKER
                        } else {
                            cur.surfaceMaterial.texturePattern
                        },
                    ).clamped(),
                )
            }
        }
        postMessage("UV Unwrap '$clean' applied to selected mesh")
    }

    fun clearAi3DState() {
        _uiState.update { it.copy(aiUiState = ThreeDAiUiState.Idle) }
    }

    fun runAi3DTool(
        tool: ThreeDAi3DTool,
        prompt: String,
        imageUri: Uri? = null,
    ) {
        ai3DJob?.cancel()
        _uiState.update { it.copy(aiUiState = ThreeDAiUiState.Running(tool, "Running ${tool.label}…")) }
        ai3DJob = viewModelScope.launch {
            runCatching {
                val snapshot = _uiState.value
                val sceneDesc = "${snapshot.layers.size} layers, env=${snapshot.sceneConfig.environmentPreset.label}, lighting=${snapshot.sceneConfig.lightingPreset.label}"
                val bp = ai3DService.generateBlueprint(
                    context = context,
                    tool = tool,
                    prompt = prompt,
                    sceneSummary = sceneDesc,
                    imageUri = imageUri,
                )

                recordUndoSnapshot()
                var details = bp.directorAdvice

                when (tool) {
                    ThreeDAi3DTool.TEXT_TO_3D_MODEL,
                    ThreeDAi3DTool.IMAGE_TO_3D_MODEL,
                    -> {
                        val cur = _uiState.value
                        val offsetX = ((cur.layers.size % 5) - 2) * 0.65f
                        val newLayer = ThreeDLayerSpec(
                            layerId = "ai_obj_${System.nanoTime()}",
                            label = bp.title,
                            startMs = 0L,
                            durationMs = cur.sceneDurationMs,
                            zOrder = (cur.layers.maxOfOrNull { it.zOrder } ?: -1) + 1,
                            isVisible = true,
                            modelPreset = ThreeDModelPreset.OBJECT_3D,
                            objectType = bp.objectType,
                            text3DContent = if (bp.objectType == ThreeDObjectType.TEXT_3D) bp.title.uppercase().take(12) else "NCC PRO",
                            primaryColorArgb = bp.primaryColorArgb,
                            accentColorArgb = bp.accentColorArgb,
                            baseTransform = ThreeDTransform(posX = offsetX, posY = 0f, posZ = 0f),
                            action = ThreeDActionPreset.IDLE,
                            sceneConfig = cur.sceneConfig,
                            meshModifier = ThreeDMeshModifierSpec(primitiveOverride = bp.primitive),
                            surfaceMaterial = ThreeDMaterialSurfaceConfig(
                                pbrPreset = bp.pbrPreset,
                                metallic = bp.pbrPreset.metallic,
                                roughness = bp.pbrPreset.roughness,
                            ),
                        )
                        _uiState.update { st ->
                            st.copy(layers = st.layers + newLayer, selectedLayerId = newLayer.layerId)
                        }
                    }

                    ThreeDAi3DTool.AI_CHARACTER_GENERATOR -> {
                        val cur = _uiState.value
                        val offsetX = ((cur.layers.size % 5) - 2) * 0.7f
                        val baseStyle = when (bp.archetype) {
                            ThreeDCharacterArchetype.HUMAN -> ThreeDCharacterStyle.PROFESSIONAL_HUMAN
                            ThreeDCharacterArchetype.CARTOON -> ThreeDCharacterStyle.MODERN_HOODIE
                            ThreeDCharacterArchetype.ANIMAL -> ThreeDCharacterStyle.CHIBI_CHARACTER
                        }
                        val charCfg = ThreeDCharacterConfig.fromStyle(baseStyle).copy(
                            archetype = bp.archetype,
                            animalSpecies = bp.animalSpecies,
                            expression = bp.expression,
                            skinColorArgb = if (bp.archetype == ThreeDCharacterArchetype.ANIMAL) bp.animalSpecies.defaultFurArgb else baseStyle.defaultSkinArgb,
                            clothing = ThreeDCharacterConfig.fromStyle(baseStyle).clothing.copy(
                                topColorArgb = bp.primaryColorArgb,
                                accessoryColorArgb = bp.accentColorArgb,
                            ),
                        )
                        val newLayer = ThreeDLayerSpec(
                            layerId = "ai_char_${System.nanoTime()}",
                            label = bp.title,
                            startMs = 0L,
                            durationMs = cur.sceneDurationMs,
                            zOrder = (cur.layers.maxOfOrNull { it.zOrder } ?: -1) + 1,
                            isVisible = true,
                            modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                            primaryColorArgb = bp.primaryColorArgb,
                            accentColorArgb = bp.accentColorArgb,
                            baseTransform = ThreeDTransform(posX = offsetX),
                            action = bp.action,
                            sceneConfig = cur.sceneConfig,
                            characterConfig = charCfg,
                        )
                        _uiState.update { st ->
                            st.copy(layers = st.layers + newLayer, selectedLayerId = newLayer.layerId)
                        }
                    }

                    ThreeDAi3DTool.AI_AUTO_RIGGING -> {
                        updateSelectedLayer(recordUndo = false) { cur ->
                            cur.copy(
                                rigSpec = ThreeDRigSpec(
                                    hasSkeleton = true,
                                    autoRigged = true,
                                    skinBound = true,
                                    showBonesOverlay = true,
                                    controlMode = ThreeDRigControlMode.HYBRID,
                                    bones = ThreeDRigSpec.createHumanoidSkeleton(),
                                ),
                            )
                        }
                    }

                    ThreeDAi3DTool.AI_MOTION_GENERATOR -> {
                        val dur = _uiState.value.sceneDurationMs.coerceAtLeast(3_000L)
                        updateSelectedLayer(recordUndo = false) { cur ->
                            val k0 = ThreeDKeyframe(0L, cur.baseTransform.copy(posX = -0.75f, rotY = 18f), bp.action)
                            val k1 = ThreeDKeyframe(dur / 2L, cur.baseTransform.copy(posX = 0f, posY = 0.12f, rotY = 0f), bp.action)
                            val k2 = ThreeDKeyframe(dur - 400L, cur.baseTransform.copy(posX = 0.72f, rotY = -18f), ThreeDActionPreset.WAVE)
                            cur.copy(
                                action = bp.action,
                                keyframes = listOf(k0, k1, k2),
                            )
                        }
                        if (!_uiState.value.isPlaying) togglePlay()
                    }

                    ThreeDAi3DTool.AI_BACKGROUND_GENERATOR -> {
                        updateSceneConfig(recordUndo = false) { cfg ->
                            cfg.copy(
                                environmentPreset = bp.environment,
                                lightingPreset = bp.lighting,
                                lightingConfig = ThreeDLightingConfig.fromPreset(bp.lighting),
                                showBackdrop = true,
                                worldConfig = cfg.worldConfig.copy(
                                    customSkyEnabled = !bp.environment.isGreenScreen,
                                    cloudDensity = if (bp.environment.isGreenScreen) 0 else 4,
                                    treeCount = if (bp.environment == ThreeDEnvironmentPreset.FOREST || bp.environment == ThreeDEnvironmentPreset.GARDEN) 6 else 2,
                                    buildingCount = if (bp.environment == ThreeDEnvironmentPreset.CITY || bp.environment == ThreeDEnvironmentPreset.STREET) 5 else 1,
                                    mountainHeight = if (bp.environment == ThreeDEnvironmentPreset.MOUNTAIN) 0.8f else 0.35f,
                                ).clamped(),
                            )
                        }
                    }

                    ThreeDAi3DTool.AI_TEXTURE_GENERATOR -> {
                        updateSelectedLayer(recordUndo = false) { cur ->
                            cur.copy(
                                primaryColorArgb = bp.primaryColorArgb,
                                accentColorArgb = bp.accentColorArgb,
                                surfaceMaterial = cur.surfaceMaterial.copy(
                                    texturePattern = bp.texturePattern,
                                    pbrPreset = bp.pbrPreset,
                                    metallic = bp.pbrPreset.metallic,
                                    roughness = bp.pbrPreset.roughness,
                                    bumpMapStrength = 0.45f,
                                    normalMapStrength = 0.55f,
                                    paintBrushColorArgb = bp.accentColorArgb,
                                ).clamped(),
                            )
                        }
                    }

                    ThreeDAi3DTool.AI_LIP_SYNC -> {
                        val cur = _uiState.value
                        val cues = ai3DService.generateLipSyncCuesFromText(
                            scriptText = bp.dialogueScript,
                            startMs = cur.playheadMs,
                            totalDurationMs = cur.sceneDurationMs,
                        )
                        updateSelectedLayer(recordUndo = false) { layer ->
                            layer.copy(
                                action = ThreeDActionPreset.TALK,
                                characterConfig = layer.characterConfig.copy(
                                    expression = ThreeDFacialExpression.TALKING,
                                    lipSync = layer.characterConfig.lipSync.copy(
                                        autoLipSyncEnabled = true,
                                        mouthFlapEnabled = true,
                                        talkingEnabled = true,
                                        timelineCues = cues,
                                    ),
                                ),
                            )
                        }
                        details = "Synced ${cues.size} timed viseme cues for \"${bp.dialogueScript.take(48)}\"."
                    }

                    ThreeDAi3DTool.AI_VOICE_GENERATOR -> {
                        val startAt = _uiState.value.playheadMs.coerceAtLeast(0L)
                        val synth = ai3DService.synthesizeAiVoiceWav(
                            context = context,
                            projectId = projectId,
                            scriptText = bp.dialogueScript,
                            startMs = startAt,
                        )
                        val peaksStr = AudioWaveformExtractor.serializePeaks(synth.waveformPeaks)
                        projectRepository.addAudioTrackItem(
                            projectId = projectId,
                            label = synth.displayName,
                            uri = synth.uriString,
                            startMs = startAt,
                            durationMs = synth.durationMs,
                            waveformPeaks = peaksStr,
                            audioCategory = "voice",
                        )
                        refreshAudioTracks()
                        updateSelectedLayer(recordUndo = false) { layer ->
                            layer.copy(
                                action = ThreeDActionPreset.TALK,
                                characterConfig = layer.characterConfig.copy(
                                    expression = ThreeDFacialExpression.TALKING,
                                    lipSync = layer.characterConfig.lipSync.copy(
                                        autoLipSyncEnabled = true,
                                        mouthFlapEnabled = true,
                                        talkingEnabled = true,
                                        timelineCues = synth.visemeCues,
                                    ),
                                ),
                            )
                        }
                        details = "Added WAV voice clip (${synth.durationMs / 1000f}s) to Audio track + ${synth.visemeCues.size} lip-sync cues."
                    }

                    ThreeDAi3DTool.AI_ANIMATION_ASSISTANT -> {
                        updateSceneConfig(recordUndo = false) { cfg ->
                            cfg.copy(
                                lightingPreset = bp.lighting,
                                lightingConfig = ThreeDLightingConfig.fromPreset(bp.lighting).copy(shadowsEnabled = true),
                                renderConfig = cfg.renderConfig.copy(
                                    shadowsRenderingEnabled = true,
                                    reflectionEnabled = true,
                                    ambientOcclusionEnabled = true,
                                    denoisingEnabled = true,
                                ),
                                proPipeline = cfg.proPipeline.copy(
                                    compositorEnabled = true,
                                    compositorBloom = 0.30f,
                                    compositorVignette = 0.25f,
                                    colorProfile = ThreeDColorProfile.ACES_FILMIC,
                                ),
                            )
                        }
                        updateSelectedLayer(recordUndo = false) { it.copy(action = bp.action) }
                    }
                }

                scheduleAutosave()
                _uiState.update { st ->
                    st.copy(
                        aiUiState = ThreeDAiUiState.Success(
                            tool = tool,
                            headline = bp.summary,
                            details = details,
                            usedCloudGemini = bp.usedCloudGemini,
                        ),
                        statusMessage = bp.summary,
                    )
                }
            }.onFailure { err ->
                _uiState.update { st ->
                    st.copy(
                        aiUiState = ThreeDAiUiState.Error(
                            tool = tool,
                            message = err.message ?: "Unable to run ${tool.label}",
                        ),
                    )
                }
            }
        }
    }

    fun resetAssetExportState() {
        _uiState.update { it.copy(assetExportState = ThreeDAssetExportUiState.Idle) }
    }

    fun exportMultiFormatAsset(format: ThreeDExportFormatTool) {
        when (format) {
            ThreeDExportFormatTool.EXPORT_MP4 -> {
                startDirectExport()
                return
            }
            ThreeDExportFormatTool.EXPORT_TRANSPARENT_VIDEO -> {
                val cur = _uiState.value
                val busy = cur.exportState is Cartoon3DExportUiState.Preparing ||
                    cur.exportState is Cartoon3DExportUiState.Exporting
                if (busy) return
                _uiState.update { it.copy(isPlaying = false) }
                exportJob?.cancel()
                val matteScene = cur.sceneConfig.copy(
                    environmentPreset = ThreeDEnvironmentPreset.GREEN_SCREEN,
                    showStageGrid = false,
                    showBackdrop = true,
                )
                exportJob = viewModelScope.launch {
                    exporter.exportThreeDScene(
                        projectId = projectId,
                        projectTitle = "${cur.sceneConfig.sceneName.ifBlank { "3D_Scene" }}_AlphaMatte",
                        layers = cur.viewportVisibleLayers,
                        sceneConfig = matteScene,
                        sceneDurationMs = cur.sceneDurationMs,
                        existingClips = cur.existingClips,
                        config = cur.exportConfig,
                        onStateChange = { nextState ->
                            _uiState.update { it.copy(exportState = nextState) }
                        },
                    )
                }
                return
            }
            else -> {
                val cur = _uiState.value
                assetExportJob?.cancel()
                _uiState.update {
                    it.copy(assetExportState = ThreeDAssetExportUiState.Exporting(format, 5, "Preparing ${format.label}…"))
                }
                assetExportJob = viewModelScope.launch {
                    val result = ThreeDMultiFormatExporter.exportAsset(
                        context = context,
                        projectTitle = cur.sceneConfig.sceneName.ifBlank { cur.project?.title ?: "NCC_3D_Scene" },
                        format = format,
                        layers = cur.viewportVisibleLayers,
                        sceneConfig = cur.sceneConfig,
                        sceneDurationMs = cur.sceneDurationMs,
                        playheadMs = cur.playheadMs,
                        audioItems = cur.audioTrackItems,
                        exportConfig = cur.exportConfig,
                        onProgress = { pct, stage ->
                            _uiState.update {
                                it.copy(assetExportState = ThreeDAssetExportUiState.Exporting(format, pct, stage))
                            }
                        },
                    )
                    _uiState.update { st ->
                        val msg = when (result) {
                            is ThreeDAssetExportUiState.Completed -> "Exported ${result.fileName}"
                            is ThreeDAssetExportUiState.Error -> result.message
                            else -> st.statusMessage
                        }
                        st.copy(assetExportState = result, statusMessage = msg)
                    }
                }
            }
        }
    }

    fun enqueueRenderJob(format: ThreeDExportFormatTool) {
        val cur = _uiState.value
        val item = ThreeDRenderQueueItem(
            id = "rq_${System.nanoTime()}",
            title = "${cur.sceneConfig.sceneName.take(18)} · ${format.label}",
            format = format,
            resolutionLabel = cur.exportConfig.resolution.shortLabel,
            fps = cur.exportConfig.fps,
            status = "Queued",
        )
        updateProPipeline(recordUndo = false) { pipe ->
            pipe.copy(renderQueue = (pipe.renderQueue + item).takeLast(12))
        }
        postMessage("Queued ${format.label} (${cur.exportConfig.resolution.shortLabel} @ ${cur.exportConfig.fps} FPS)")
    }

    fun removeRenderQueueItem(id: String) {
        updateProPipeline(recordUndo = false) { pipe ->
            pipe.copy(renderQueue = pipe.renderQueue.filterNot { it.id == id })
        }
    }

    fun clearRenderQueue() {
        updateProPipeline(recordUndo = false) { pipe ->
            pipe.copy(renderQueue = emptyList())
        }
        postMessage("Render queue cleared")
    }

    fun runNextRenderQueueJob() {
        val next = _uiState.value.sceneConfig.proPipeline.renderQueue.firstOrNull { it.status == "Queued" }
        if (next == null) {
            postMessage("No queued render jobs")
            return
        }
        updateProPipeline(recordUndo = false) { pipe ->
            pipe.copy(
                renderQueue = pipe.renderQueue.map {
                    if (it.id == next.id) it.copy(status = "Running") else it
                },
            )
        }
        exportMultiFormatAsset(next.format)
        updateProPipeline(recordUndo = false) { pipe ->
            pipe.copy(
                renderQueue = pipe.renderQueue.map {
                    if (it.id == next.id) it.copy(status = "Dispatched") else it
                },
            )
        }
    }

    private fun postMessage(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    override fun onCleared() {
        exporter.cancel()
        exportJob?.cancel()
        assetExportJob?.cancel()
        ai3DJob?.cancel()
        autosaveJob?.cancel()
        super.onCleared()
    }

    private fun resolveDocumentDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "custom_model.glb"
    }

    companion object {
        private const val MAX_UNDO_HISTORY = 30
    }

    class Factory(
        private val appContext: Context,
        private val projectId: Long,
        private val projectRepository: ProjectRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return Cartoon3DViewModel(
                appContext = appContext,
                projectId = projectId,
                projectRepository = projectRepository,
            ) as T
        }
    }
}
