package com.example.threed

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.MediaClipEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.MediaType
import com.example.data.model.TrackType
import com.example.data.repository.ProjectRepository
import com.example.media.ImportedMediaAsset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * PHASE 15: Immutable UI state for the 3D Cartoon Animation Studio.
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
    val playbackSpeed: Float = 1.0f,
    val isPreviewExpanded: Boolean = false,
    val isSaving: Boolean = false,
    val exportConfig: Cartoon3DExportConfig = Cartoon3DExportConfig(),
    val exportState: Cartoon3DExportUiState = Cartoon3DExportUiState.Idle,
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
}

/**
 * PHASE 15: MVVM ViewModel driving the 3D Cartoon Animation Studio (Phases 1–14).
 */
class Cartoon3DViewModel(
    appContext: Context,
    private val projectId: Long,
    private val projectRepository: ProjectRepository,
) : ViewModel() {

    private val context = appContext.applicationContext
    private val exporter = Cartoon3DExporter(context, projectRepository)
    private var exportJob: Job? = null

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
                resolvedSceneConfig = existingThreeD.first().sceneConfig
            } else {
                val starter = ThreeDLayerSpec.createStarterScene(initialDuration)
                resolvedLayers = starter
                resolvedSelectedId = starter.first().layerId
                resolvedSceneConfig = starter.first().sceneConfig.copy(showBackdrop = clips.isEmpty())
            }

            val projectAspect = AspectRatioPreset.fromId(loadedProject?.aspectRatio ?: AspectRatioPreset.RATIO_9_16.id)
            val safeExportAspect = if (projectAspect in Cartoon3DExportConfig.supportedAspectRatios) {
                projectAspect
            } else {
                AspectRatioPreset.RATIO_9_16
            }

            _uiState.update { state ->
                state.copy(
                    project = loadedProject,
                    existingClips = clips,
                    audioTrackItems = audioItems,
                    layers = resolvedLayers,
                    selectedLayerId = resolvedSelectedId,
                    sceneConfig = resolvedSceneConfig,
                    sceneDurationMs = initialDuration,
                    exportConfig = state.exportConfig.copy(
                        aspectRatio = safeExportAspect,
                        fps = if ((loadedProject?.targetFps ?: 30) >= 60) 60 else 30,
                    ),
                )
            }
        }
    }

    // --- Playback & Timeline Transport ---

    fun advancePlayback(deltaMs: Long) {
        _uiState.update { state ->
            if (!state.isPlaying) return@update state
            val next = state.playheadMs + deltaMs.coerceAtLeast(1L)
            val wrapped = if (next >= state.sceneDurationMs) 0L else next
            state.copy(playheadMs = wrapped)
        }
    }

    fun togglePlay() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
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

    fun togglePreviewExpanded() {
        _uiState.update { it.copy(isPreviewExpanded = !it.isPreviewExpanded) }
    }

    // --- Scene, Camera, Lighting & Phase 12 Material Effects ---

    fun updateSceneConfig(transform: (ThreeDSceneConfig) -> ThreeDSceneConfig) {
        _uiState.update { state ->
            val updated = transform(state.sceneConfig).clamped()
            state.copy(
                sceneConfig = updated,
                layers = state.layers.map { it.copy(sceneConfig = updated) },
            )
        }
    }

    fun updateMaterialEffects(transform: (Cartoon3DMaterialEffectsConfig) -> Cartoon3DMaterialEffectsConfig) {
        updateSceneConfig { cfg ->
            cfg.copy(materialEffects = transform(cfg.materialEffects).clamped())
        }
    }

    fun applyCameraOrbitZoom(panDx: Float, panDy: Float, zoomFactor: Float) {
        updateSceneConfig { cfg ->
            Cartoon3DCameraController.applyTouchOrbitAndZoom(cfg, panDx, panDy, zoomFactor)
        }
    }

    fun resetCamera() {
        updateSceneConfig { cfg -> Cartoon3DCameraController.resetCamera(cfg) }
    }

    fun selectSceneDuration(durationMs: Long) {
        val safeDur = durationMs.coerceIn(2_000L, 60_000L)
        _uiState.update { state ->
            val updatedLayers = state.layers.map { layer ->
                val start = layer.startMs.coerceIn(0L, (safeDur - 500L).coerceAtLeast(0L))
                layer.copy(startMs = start, durationMs = (safeDur - start).coerceAtLeast(500L))
            }
            state.copy(
                sceneDurationMs = safeDur,
                layers = updatedLayers,
                playheadMs = if (state.playheadMs > safeDur) 0L else state.playheadMs,
            )
        }
    }

    // --- Layers, Characters, 3D Objects & Hierarchy ---

    fun selectLayer(layerId: String) {
        _uiState.update { it.copy(selectedLayerId = layerId) }
    }

    fun updateSelectedLayer(transform: (ThreeDLayerSpec) -> ThreeDLayerSpec) {
        _uiState.update { state ->
            val targetId = state.selectedLayerId ?: return@update state
            state.copy(
                layers = state.layers.map { if (it.layerId == targetId) transform(it) else it },
            )
        }
    }

    fun addCartoonCharacter(style: ThreeDCharacterStyle) {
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
            )
        }
    }

    fun addThreeDObject(objType: ThreeDObjectType) {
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
            )
        }
    }

    fun addNewModelPresetLayer(preset: ThreeDModelPreset) {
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
            )
        }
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
            )
        }
    }

    fun deleteLayer(layerId: String) {
        _uiState.update { state ->
            if (state.layers.size <= 1) return@update state
            val remaining = state.layers.filterNot { it.layerId == layerId }
            val nextSelected = if (state.selectedLayerId == layerId) {
                remaining.firstOrNull()?.layerId
            } else {
                state.selectedLayerId
            }
            state.copy(layers = remaining, selectedLayerId = nextSelected)
        }
    }

    fun renameLayer(layerId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                layers = state.layers.map { if (it.layerId == layerId) it.copy(label = clean) else it },
            )
        }
    }

    fun toggleLayerVisibility(layerId: String) {
        _uiState.update { state ->
            state.copy(
                layers = state.layers.map { if (it.layerId == layerId) it.copy(isVisible = !it.isVisible) else it },
            )
        }
    }

    fun toggleLayerLock(layerId: String) {
        _uiState.update { state ->
            state.copy(
                layers = state.layers.map { if (it.layerId == layerId) it.copy(isLocked = !it.isLocked) else it },
            )
        }
    }

    fun reorderLayer(layerId: String, delta: Int) {
        _uiState.update { state ->
            val ordered = state.layers.sortedBy { it.zOrder }.toMutableList()
            val idx = ordered.indexOfFirst { it.layerId == layerId }
            if (idx < 0) return@update state
            val target = (idx + delta).coerceIn(0, ordered.lastIndex)
            if (target == idx) return@update state
            val item = ordered.removeAt(idx)
            ordered.add(target, item)
            state.copy(layers = ordered.mapIndexed { newIdx, spec -> spec.copy(zOrder = newIdx) })
        }
    }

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
                    )
                }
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

    // --- Save to Timeline & Phase 14 Direct MP4 Export ---

    fun saveToTimeline(onDone: (Long) -> Unit) {
        val current = _uiState.value
        if (current.isSaving) return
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
                projectTitle = current.project?.title ?: "3D Cartoon Studio",
                layers = current.sortedLayers,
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

    private fun postMessage(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    override fun onCleared() {
        exporter.cancel()
        exportJob?.cancel()
        super.onCleared()
    }

    private fun resolveDocumentDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "custom_model.glb"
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
