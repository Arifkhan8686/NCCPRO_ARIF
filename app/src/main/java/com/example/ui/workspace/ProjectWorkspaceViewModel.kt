package com.example.ui.workspace

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.DeviceCapabilities
import com.example.core.DeviceExportCapabilities
import com.example.data.local.MediaClipEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.MediaType
import com.example.data.model.TrackType
import com.example.data.model.TransitionType
import com.example.data.repository.ProjectRepository
import com.example.media.MediaImportManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.abs

data class SlideshowSettings(
    val kenBurnsEnabled: Boolean = true,
    val crossfadeEnabled: Boolean = true,
    val defaultSlideDurationMs: Long = MediaImportManager.DEFAULT_PHOTO_DURATION_MS,
)

sealed interface TimelineSelection {
    data object None : TimelineSelection
    data class MainClip(val clipId: Long) : TimelineSelection
    data class TrackItem(val itemId: Long) : TimelineSelection
}

data class TimelineEditState(
    val selection: TimelineSelection = TimelineSelection.None,
    val magneticSnapEnabled: Boolean = true,
    val zoomDpPerSecond: Float = 56f,
    val snapGuideMs: Long? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val trackControls: Map<com.example.data.model.EditorTrackLane, com.example.data.model.TrackLaneControlState> =
        com.example.data.model.EditorTrackLane.entries.associateWith {
            com.example.data.model.TrackLaneControlState(lane = it)
        },
    val copiedClipId: Long? = null,
    val copiedTrackItemId: Long? = null,
    val groupedClipIds: Set<Long> = emptySet(),
    val proxyEditingEnabled: Boolean = false,
    val hdrPreviewEnabled: Boolean = false,
    val opticalFlowEnabled: Boolean = false,
)

private data class TimelineSnapshot(
    val clips: List<MediaClipEntity>,
    val trackItems: List<TimelineTrackItemEntity>,
)

data class ProjectWorkspaceUiState(
    val project: ProjectEntity? = null,
    val clips: List<MediaClipEntity> = emptyList(),
    val trackItems: List<TimelineTrackItemEntity> = emptyList(),
    val timeline: TimelineEditState = TimelineEditState(),
    val capabilities: DeviceExportCapabilities = DeviceCapabilities.queryExportCapabilities(),
    val slideshowSettings: SlideshowSettings = SlideshowSettings(),
    val isImporting: Boolean = false,
    val importFeedback: String? = null,
    val isLoaded: Boolean = false,
) {
    val totalDurationMs: Long
        get() {
            val main = clips.sumOf { it.durationMs }
            val secondary = trackItems.maxOfOrNull { it.endMs } ?: 0L
            return maxOf(main, secondary)
        }

    val videoCount: Int
        get() = clips.count { it.mediaType == MediaType.VIDEO.id }

    val photoCount: Int
        get() = clips.count { it.mediaType == MediaType.PHOTO.id }

    val selectedMainClip: MediaClipEntity?
        get() = (timeline.selection as? TimelineSelection.MainClip)?.let { sel ->
            clips.firstOrNull { it.id == sel.clipId }
        }

    val selectedTrackItem: TimelineTrackItemEntity?
        get() = (timeline.selection as? TimelineSelection.TrackItem)?.let { sel ->
            trackItems.firstOrNull { it.id == sel.itemId }
        }
}

class ProjectWorkspaceViewModel(
    private val appContext: android.content.Context,
    private val projectId: Long,
    private val projectRepository: ProjectRepository,
    private val mediaImportManager: MediaImportManager,
) : ViewModel() {

    private val capabilities = DeviceCapabilities.queryExportCapabilities()
    private val slideshowSettingsFlow = MutableStateFlow(SlideshowSettings())
    private val timelineEditFlow = MutableStateFlow(TimelineEditState())
    private val isImportingFlow = MutableStateFlow(false)
    private val importFeedbackFlow = MutableStateFlow<String?>(null)

    private val undoStack = ArrayDeque<TimelineSnapshot>()
    private val redoStack = ArrayDeque<TimelineSnapshot>()
    private val maxHistorySize = 30

    private val coreDataFlow = combine(
        projectRepository.observeProject(projectId),
        projectRepository.observeClips(projectId),
        projectRepository.observeTrackItems(projectId),
    ) { project, clips, trackItems ->
        Triple(project, clips, trackItems)
    }

    private val uiOverlayFlow = combine(
        timelineEditFlow,
        slideshowSettingsFlow,
        isImportingFlow,
        importFeedbackFlow,
    ) { timeline, slideshow, importing, feedback ->
        Quad(timeline, slideshow, importing, feedback)
    }

    val uiState: StateFlow<ProjectWorkspaceUiState> = combine(
        coreDataFlow,
        uiOverlayFlow,
    ) { (project, clips, trackItems), (timeline, slideshow, importing, feedback) ->
        ProjectWorkspaceUiState(
            project = project,
            clips = clips,
            trackItems = trackItems,
            timeline = timeline,
            capabilities = capabilities,
            slideshowSettings = slideshow,
            isImporting = importing,
            importFeedback = feedback,
            isLoaded = true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ProjectWorkspaceUiState(capabilities = capabilities),
    )

    // --- Selection, Zoom & Magnetic Snap ---

    fun selectMainClip(clipId: Long) {
        val current = timelineEditFlow.value.selection
        val next = if (current is TimelineSelection.MainClip && current.clipId == clipId) {
            TimelineSelection.None
        } else {
            TimelineSelection.MainClip(clipId)
        }
        timelineEditFlow.value = timelineEditFlow.value.copy(selection = next)
    }

    fun selectTrackItem(itemId: Long) {
        val current = timelineEditFlow.value.selection
        val next = if (current is TimelineSelection.TrackItem && current.itemId == itemId) {
            TimelineSelection.None
        } else {
            TimelineSelection.TrackItem(itemId)
        }
        timelineEditFlow.value = timelineEditFlow.value.copy(selection = next)
    }

    fun clearSelection() {
        timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.None)
    }

    fun toggleMagneticSnap() {
        val next = !timelineEditFlow.value.magneticSnapEnabled
        timelineEditFlow.value = timelineEditFlow.value.copy(magneticSnapEnabled = next)
        importFeedbackFlow.value = if (next) "Magnetic Snap enabled" else "Magnetic Snap disabled"
    }

    fun zoomIn() {
        val next = (timelineEditFlow.value.zoomDpPerSecond * 1.28f).coerceIn(24f, 180f)
        timelineEditFlow.value = timelineEditFlow.value.copy(zoomDpPerSecond = next)
    }

    fun zoomOut() {
        val next = (timelineEditFlow.value.zoomDpPerSecond / 1.28f).coerceIn(24f, 180f)
        timelineEditFlow.value = timelineEditFlow.value.copy(zoomDpPerSecond = next)
    }

    fun scaleZoom(zoomFactor: Float) {
        val next = (timelineEditFlow.value.zoomDpPerSecond * zoomFactor).coerceIn(24f, 180f)
        timelineEditFlow.value = timelineEditFlow.value.copy(zoomDpPerSecond = next)
    }

    // --- Undo / Redo ---

    private val historyMutex = Mutex()

    fun undo() {
        viewModelScope.launch {
            historyMutex.withLock {
                if (undoStack.isEmpty()) return@withLock
                val currentSnapshot = TimelineSnapshot(
                    clips = projectRepository.getClipsSnapshot(projectId),
                    trackItems = projectRepository.getTrackItemsSnapshot(projectId),
                )
                redoStack.addLast(currentSnapshot)
                val previous = undoStack.removeLast()
                projectRepository.restoreTimelineSnapshot(projectId, previous.clips, previous.trackItems)
                syncHistoryFlags()
                importFeedbackFlow.value = "Undone"
            }
        }
    }

    fun redo() {
        viewModelScope.launch {
            historyMutex.withLock {
                if (redoStack.isEmpty()) return@withLock
                val currentSnapshot = TimelineSnapshot(
                    clips = projectRepository.getClipsSnapshot(projectId),
                    trackItems = projectRepository.getTrackItemsSnapshot(projectId),
                )
                undoStack.addLast(currentSnapshot)
                val next = redoStack.removeLast()
                projectRepository.restoreTimelineSnapshot(projectId, next.clips, next.trackItems)
                syncHistoryFlags()
                importFeedbackFlow.value = "Redone"
            }
        }
    }

    private suspend fun checkpointForUndo() {
        val snapshot = TimelineSnapshot(
            clips = projectRepository.getClipsSnapshot(projectId),
            trackItems = projectRepository.getTrackItemsSnapshot(projectId),
        )
        undoStack.addLast(snapshot)
        while (undoStack.size > maxHistorySize) {
            undoStack.removeFirst()
        }
        redoStack.clear()
        syncHistoryFlags()
    }

    private fun syncHistoryFlags() {
        timelineEditFlow.value = timelineEditFlow.value.copy(
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
        )
    }

    // --- Media Import ---

    fun importMediaUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            isImportingFlow.value = true
            importFeedbackFlow.value = null
            checkpointForUndo()
            val slideDuration = slideshowSettingsFlow.value.defaultSlideDurationMs
            val imported = mediaImportManager.importUris(
                projectId = projectId,
                uris = uris,
                defaultPhotoDurationMs = slideDuration,
            )
            if (imported.isNotEmpty()) {
                projectRepository.addImportedClips(projectId, imported)
                importFeedbackFlow.value = "Imported ${imported.size} clip${if (imported.size == 1) "" else "s"}"
            } else {
                importFeedbackFlow.value = "Could not read selected media"
            }
            isImportingFlow.value = false
        }
    }

    fun importOverlayMedia(uri: Uri, startMs: Long) {
        viewModelScope.launch {
            isImportingFlow.value = true
            checkpointForUndo()
            val imported = mediaImportManager.importUris(projectId, listOf(uri), 4_000L).firstOrNull()
            if (imported != null) {
                val id = projectRepository.addTrackItem(
                    projectId = projectId,
                    trackType = TrackType.OVERLAY,
                    label = imported.displayName,
                    content = imported.uri,
                    startMs = startMs,
                    durationMs = imported.durationMs.coerceIn(1_500L, 12_000L),
                )
                timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.TrackItem(id))
                importFeedbackFlow.value = "Added Overlay layer"
            }
            isImportingFlow.value = false
        }
    }

    fun importAudioMedia(uri: Uri, startMs: Long) {
        viewModelScope.launch {
            isImportingFlow.value = true
            checkpointForUndo()
            val imported = mediaImportManager.importAudioUri(projectId, uri)
            if (imported != null) {
                val id = projectRepository.addAudioTrackItem(
                    projectId = projectId,
                    label = imported.displayName,
                    uri = imported.uri,
                    startMs = startMs,
                    durationMs = imported.durationMs,
                    waveformPeaks = com.example.media.audio.AudioWaveformExtractor.serializePeaks(imported.waveformPeaks),
                    audioCategory = "music",
                )
                timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.TrackItem(id))
                importFeedbackFlow.value = "Added Music · ${imported.displayName}"
            } else {
                importFeedbackFlow.value = "Could not import selected audio file"
            }
            isImportingFlow.value = false
        }
    }

    fun addRecordedVoiceClip(
        recorded: com.example.media.audio.RecordedVoiceClip,
        startMs: Long,
    ) {
        viewModelScope.launch {
            checkpointForUndo()
            val id = projectRepository.addAudioTrackItem(
                projectId = projectId,
                label = recorded.displayName,
                uri = recorded.uri,
                startMs = startMs,
                durationMs = recorded.durationMs,
                waveformPeaks = com.example.media.audio.AudioWaveformExtractor.serializePeaks(recorded.waveformPeaks),
                audioCategory = "voice",
            )
            timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.TrackItem(id))
            importFeedbackFlow.value = "Voiceover added (${recorded.durationMs / 1000L}.${(recorded.durationMs % 1000L) / 100L}s)"
        }
    }

    fun addSoundEffect(
        sfx: com.example.media.audio.StudioSoundEffect,
        startMs: Long,
    ) {
        viewModelScope.launch {
            isImportingFlow.value = true
            checkpointForUndo()
            val asset = mediaImportManager.synthesizeSoundEffect(projectId, sfx)
            val id = projectRepository.addAudioTrackItem(
                projectId = projectId,
                label = asset.displayName,
                uri = asset.uri,
                startMs = startMs,
                durationMs = asset.durationMs,
                waveformPeaks = com.example.media.audio.AudioWaveformExtractor.serializePeaks(asset.waveformPeaks),
                audioCategory = "sfx",
            )
            timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.TrackItem(id))
            importFeedbackFlow.value = "Added SFX · ${sfx.name}"
            isImportingFlow.value = false
        }
    }

    fun extractAudioFromVideoClip(clipId: Long, muteSourceVideo: Boolean = true) {
        viewModelScope.launch {
            val clips = projectRepository.getClipsSnapshot(projectId)
            val targetIdx = clips.indexOfFirst { it.id == clipId }
            val clip = clips.getOrNull(targetIdx) ?: return@launch
            if (clip.mediaType != MediaType.VIDEO.id) {
                importFeedbackFlow.value = "Select a video clip to extract audio"
                return@launch
            }
            val clipStartMs = clips.take(targetIdx).sumOf { it.durationMs }
            isImportingFlow.value = true
            val extracted = mediaImportManager.extractAudioFromVideoClip(
                projectId = projectId,
                videoUriString = clip.uri,
                baseDisplayName = clip.displayName,
                trimStartMs = clip.trimStartMs,
                trimEndMs = clip.effectiveTrimEndMs,
            )
            if (extracted != null) {
                checkpointForUndo()
                if (muteSourceVideo) {
                    projectRepository.updateVideoClipAudioSettings(
                        projectId = projectId,
                        clipId = clip.id,
                        volume = clip.volume,
                        isMuted = true,
                        fadeInMs = clip.fadeInMs,
                        fadeOutMs = clip.fadeOutMs,
                    )
                }
                val id = projectRepository.addAudioTrackItem(
                    projectId = projectId,
                    label = extracted.displayName,
                    uri = extracted.uri,
                    startMs = clipStartMs,
                    durationMs = extracted.durationMs,
                    waveformPeaks = com.example.media.audio.AudioWaveformExtractor.serializePeaks(extracted.waveformPeaks),
                    audioCategory = "extracted",
                )
                timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.TrackItem(id))
                importFeedbackFlow.value = if (muteSourceVideo) {
                    "Extracted audio to AUD track & muted source clip"
                } else {
                    "Extracted audio to AUD track"
                }
            } else {
                importFeedbackFlow.value = "Selected video clip has no audio track"
            }
            isImportingFlow.value = false
        }
    }

    fun updateAudioTrackSettings(
        itemId: Long,
        volume: Float,
        isMuted: Boolean,
        fadeInMs: Long,
        fadeOutMs: Long,
        noiseReductionLevel: Float,
    ) {
        viewModelScope.launch {
            val existing = projectRepository.getTrackItemsSnapshot(projectId)
                .firstOrNull { it.id == itemId } ?: return@launch
            checkpointForUndo()

            val nrChanged = abs(existing.noiseReductionLevel - noiseReductionLevel) > 0.03f
            var nextUri: String? = null
            var nextWaveform: String? = null

            if (nrChanged) {
                val baseUri = existing.originalContent.ifBlank { existing.content }
                if (noiseReductionLevel <= 0.02f) {
                    nextUri = baseUri
                    val peaks = mediaImportManager.extractWaveformPeaks(baseUri)
                    nextWaveform = com.example.media.audio.AudioWaveformExtractor.serializePeaks(peaks)
                } else {
                    isImportingFlow.value = true
                    val nrResult = mediaImportManager.applyNoiseReductionToAudio(
                        projectId = projectId,
                        sourceUriString = baseUri,
                        strength = noiseReductionLevel,
                    )
                    if (nrResult != null) {
                        nextUri = nrResult.processedUri
                        nextWaveform = com.example.media.audio.AudioWaveformExtractor.serializePeaks(nrResult.waveformPeaks)
                    }
                    isImportingFlow.value = false
                }
            }

            projectRepository.updateAudioTrackSettings(
                projectId = projectId,
                itemId = itemId,
                volume = volume,
                isMuted = isMuted,
                fadeInMs = fadeInMs,
                fadeOutMs = fadeOutMs,
                noiseReductionLevel = noiseReductionLevel,
                newContentUri = nextUri,
                newWaveformPeaks = nextWaveform,
            )
            importFeedbackFlow.value = when {
                isMuted -> "Audio clip muted"
                nrChanged && noiseReductionLevel > 0.02f -> "Audio updated · Noise Reduction ${(noiseReductionLevel * 100).toInt()}%"
                else -> "Audio mix updated (${(volume * 100).toInt()}%)"
            }
        }
    }

    fun updateVideoClipAudioSettings(
        clipId: Long,
        volume: Float,
        isMuted: Boolean,
        fadeInMs: Long,
        fadeOutMs: Long,
    ) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.updateVideoClipAudioSettings(
                projectId = projectId,
                clipId = clipId,
                volume = volume,
                isMuted = isMuted,
                fadeInMs = fadeInMs,
                fadeOutMs = fadeOutMs,
            )
            importFeedbackFlow.value = if (isMuted) {
                "Video clip audio muted"
            } else {
                "Video audio updated (${(volume * 100).toInt()}%)"
            }
        }
    }

    // --- Timeline Editing Operations (Split, Trim, Crop, Transitions, Drag, Duplicate, Delete) ---

    fun splitAtPlayhead(playheadMs: Long) {
        viewModelScope.launch {
            val selection = timelineEditFlow.value.selection
            if (selection is TimelineSelection.TrackItem) {
                checkpointForUndo()
                val ok = projectRepository.splitTrackItemAt(projectId, selection.itemId, playheadMs)
                importFeedbackFlow.value = if (ok) "Layer split at playhead" else "Move playhead inside selected layer to split"
                return@launch
            }

            val clips = projectRepository.getClipsSnapshot(projectId)
            if (clips.isEmpty()) return@launch
            var cursor = 0L
            var targetClip: MediaClipEntity? = null
            var offsetInClip = 0L
            for (clip in clips) {
                val end = cursor + clip.durationMs
                if (playheadMs in cursor..end) {
                    targetClip = clip
                    offsetInClip = playheadMs - cursor
                    break
                }
                cursor = end
            }
            val clipToSplit = targetClip ?: return@launch
            checkpointForUndo()
            val ok = projectRepository.splitClipAtOffset(projectId, clipToSplit.id, offsetInClip)
            importFeedbackFlow.value = if (ok) "Clip split at playhead" else "Move playhead at least 0.3s away from clip edge"
        }
    }

    fun trimMainClip(clipId: Long, newTrimStartMs: Long, newTrimEndMs: Long) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.trimClip(projectId, clipId, newTrimStartMs, newTrimEndMs)
        }
    }

    fun cropMainClip(clipId: Long, left: Float, top: Float, right: Float, bottom: Float) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.updateClipCrop(projectId, clipId, left, top, right, bottom)
            importFeedbackFlow.value = "Crop updated"
        }
    }

    fun setClipTransition(clipId: Long, transitionType: TransitionType, durationMs: Long) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.updateClipTransition(projectId, clipId, transitionType, durationMs)
            importFeedbackFlow.value = "Transition: ${transitionType.label}"
        }
    }

    fun applyTransitionToAllCuts(transitionType: TransitionType, durationMs: Long) {
        viewModelScope.launch {
            checkpointForUndo()
            val cuts = projectRepository.applyTransitionToAllCuts(projectId, transitionType, durationMs)
            importFeedbackFlow.value = if (cuts > 0) {
                "Applied ${transitionType.label} to $cuts cut${if (cuts == 1) "" else "s"}"
            } else {
                "Add at least 2 clips to apply transitions"
            }
        }
    }

    fun updateClipFilter(clipId: Long, filterId: String, intensity: Float) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.updateClipFilter(projectId, clipId, filterId, intensity)
            val preset = com.example.data.model.StudioEffectsCatalog.filterById(filterId)
            importFeedbackFlow.value = if (preset.id == "none") "Filter cleared" else "Filter: ${preset.name}"
        }
    }

    fun applyFilterToAllClips(filterId: String, intensity: Float) {
        viewModelScope.launch {
            checkpointForUndo()
            val count = projectRepository.applyFilterToAllClips(projectId, filterId, intensity)
            val preset = com.example.data.model.StudioEffectsCatalog.filterById(filterId)
            importFeedbackFlow.value = "Applied ${preset.name} to $count clip${if (count == 1) "" else "s"}"
        }
    }

    fun updateClipEffect(clipId: Long, effectId: String, intensity: Float) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.updateClipEffect(projectId, clipId, effectId, intensity)
            val preset = com.example.data.model.StudioEffectsCatalog.effectById(effectId)
            importFeedbackFlow.value = if (preset.id == "none") "Effect cleared" else "Effect: ${preset.name}"
        }
    }

    fun applyEffectToAllClips(effectId: String, intensity: Float) {
        viewModelScope.launch {
            checkpointForUndo()
            val count = projectRepository.applyEffectToAllClips(projectId, effectId, intensity)
            val preset = com.example.data.model.StudioEffectsCatalog.effectById(effectId)
            importFeedbackFlow.value = "Applied ${preset.name} to $count clip${if (count == 1) "" else "s"}"
        }
    }

    fun updateClipAdjustments(
        clipId: Long,
        adjustments: com.example.data.model.VideoAdjustments,
        feedback: String? = null,
    ) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.updateClipAdjustments(projectId, clipId, adjustments)
            if (feedback != null) {
                importFeedbackFlow.value = feedback
            }
        }
    }

    fun rotateClip90(clipId: Long) {
        val clip = uiState.value.clips.firstOrNull { it.id == clipId } ?: return
        val current = com.example.data.model.VideoAdjustments.fromClip(clip)
        val nextAngle = ((current.rotationDegrees + 90f) % 360f)
        updateClipAdjustments(clipId, current.copy(rotationDegrees = nextAngle), "Rotated ${nextAngle.toInt()}°")
    }

    fun toggleFlipHorizontal(clipId: Long) {
        val clip = uiState.value.clips.firstOrNull { it.id == clipId } ?: return
        val current = com.example.data.model.VideoAdjustments.fromClip(clip)
        val next = !current.flipHorizontal
        updateClipAdjustments(clipId, current.copy(flipHorizontal = next), if (next) "Flipped horizontally" else "Horizontal flip reset")
    }

    fun toggleFlipVertical(clipId: Long) {
        val clip = uiState.value.clips.firstOrNull { it.id == clipId } ?: return
        val current = com.example.data.model.VideoAdjustments.fromClip(clip)
        val next = !current.flipVertical
        updateClipAdjustments(clipId, current.copy(flipVertical = next), if (next) "Flipped vertically" else "Vertical flip reset")
    }

    fun toggleReverseClip(clipId: Long) {
        val clip = uiState.value.clips.firstOrNull { it.id == clipId } ?: return
        if (clip.mediaType != MediaType.VIDEO.id) {
            importFeedbackFlow.value = "Reverse applies to video clips"
            return
        }
        val current = com.example.data.model.VideoAdjustments.fromClip(clip)
        val next = !current.isReversed
        updateClipAdjustments(clipId, current.copy(isReversed = next), if (next) "Reverse Video enabled" else "Reverse Video disabled")
    }

    fun createFreezeFrameAtPlayhead(playheadMs: Long) {
        viewModelScope.launch {
            val clips = projectRepository.getClipsSnapshot(projectId)
            if (clips.isEmpty()) return@launch
            var cursor = 0L
            var targetClip: MediaClipEntity? = null
            var offsetInClip = 0L
            for (clip in clips) {
                val end = cursor + clip.durationMs
                if (playheadMs in cursor..end) {
                    targetClip = clip
                    offsetInClip = playheadMs - cursor
                    break
                }
                cursor = end
            }
            val clip = targetClip ?: clips.first()
            if (clip.mediaType != MediaType.VIDEO.id) {
                importFeedbackFlow.value = "Move playhead onto a video clip to capture Freeze Frame"
                return@launch
            }
            isImportingFlow.value = true
            val sourceDeltaMs = clip.parsedSpeedCurve().sourceOffsetForTimelineOffset(
                timelineOffsetMs = offsetInClip,
                sourceSpanMs = clip.trimmedSourceSpanMs,
                isReversed = clip.isReversed,
            )
            val sourceMs = (clip.trimStartMs + sourceDeltaMs).coerceIn(clip.trimStartMs, clip.effectiveTrimEndMs)
            val extracted = mediaImportManager.extractFreezeFrame(
                projectId = projectId,
                sourceUriString = clip.uri,
                sourceTimeMs = sourceMs,
                baseDisplayName = clip.displayName,
                freezeDurationMs = slideshowSettingsFlow.value.defaultSlideDurationMs,
            )
            if (extracted != null) {
                checkpointForUndo()
                val newId = projectRepository.insertFreezeFrame(projectId, clip.id, offsetInClip, extracted)
                if (newId != null) {
                    timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.MainClip(newId))
                }
                importFeedbackFlow.value = "Freeze Frame captured (${extracted.durationMs / 1000L}s)"
            } else {
                importFeedbackFlow.value = "Could not extract video frame at playhead"
            }
            isImportingFlow.value = false
        }
    }

    fun addTextTrackItem(text: String, startMs: Long) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        addStyledTextTrackItem(
            style = com.example.data.model.TextStyleConfig(text = clean),
            startMs = startMs,
            durationMs = 3_000L,
        )
    }

    fun addStyledTextTrackItem(
        style: com.example.data.model.TextStyleConfig,
        startMs: Long,
        durationMs: Long = 3_000L,
    ) {
        if (style.text.trim().isEmpty()) return
        viewModelScope.launch {
            checkpointForUndo()
            val id = projectRepository.addStyledTextTrackItem(
                projectId = projectId,
                style = style,
                startMs = startMs,
                durationMs = durationMs,
            )
            timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.TrackItem(id))
            importFeedbackFlow.value = if (style.isSubtitle) "Subtitle added" else "Styled Text added"
        }
    }

    fun updateTextTrackItemStyle(
        itemId: Long,
        style: com.example.data.model.TextStyleConfig,
    ) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.updateTextTrackItemStyle(projectId, itemId, style)
            importFeedbackFlow.value = "Text style updated"
        }
    }

    fun addStickerTrackItem(
        stickerLabel: String,
        stickerGlyph: String,
        startMs: Long,
        accentArgb: Long = 0xFFF5C542L,
        animationType: String = com.example.data.model.TextAnimationType.POP_BOUNCE.id,
    ) {
        viewModelScope.launch {
            checkpointForUndo()
            val id = projectRepository.addStyledStickerTrackItem(
                projectId = projectId,
                label = stickerLabel,
                glyph = stickerGlyph,
                accentArgb = accentArgb,
                startMs = startMs,
                durationMs = 2_500L,
                animationType = animationType,
            )
            timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.TrackItem(id))
            importFeedbackFlow.value = "Added Sticker · $stickerLabel"
        }
    }

    fun updateStickerTrackItem(
        itemId: Long,
        scale: Float,
        rotationDegrees: Float,
        posX: Float,
        posY: Float,
        animationType: String,
        accentArgb: Long,
    ) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.updateStickerTrackItem(
                projectId = projectId,
                itemId = itemId,
                scale = scale,
                rotationDegrees = rotationDegrees,
                posX = posX,
                posY = posY,
                animationType = animationType,
                accentArgb = accentArgb,
            )
            importFeedbackFlow.value = "Sticker updated"
        }
    }

    fun commitReelCutout(
        request: com.example.ui.workspace.components.ReelCutoutCommitRequest,
    ) {
        viewModelScope.launch {
            isImportingFlow.value = true
            try {
                val pngFile = com.example.media.cutout.ReelCutoutEngine.saveCutoutPng(
                    context = appContext,
                    projectId = projectId,
                    styledCutout = request.styledCutoutBitmap,
                    styleId = request.style.id,
                )
                val pngUri = Uri.fromFile(pngFile).toString()
                val label = "Cutout · ${request.style.label}"
                checkpointForUndo()
                val editId = request.editingItemId
                if (editId != null) {
                    projectRepository.updateReelCutoutTrackItem(
                        projectId = projectId,
                        itemId = editId,
                        label = label,
                        uri = pngUri,
                        durationMs = request.durationMs,
                        posX = request.posX,
                        posY = request.posY,
                        scale = request.scale,
                        cutoutStyleId = request.style.id,
                        cutoutAccentArgb = request.accentArgb,
                        cutoutMotionId = request.motion.id,
                    )
                    timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.TrackItem(editId))
                    importFeedbackFlow.value = "Updated Reel Cutout · ${request.style.label}"
                } else {
                    val newId = projectRepository.addReelCutoutTrackItem(
                        projectId = projectId,
                        label = label,
                        uri = pngUri,
                        startMs = request.startMs,
                        durationMs = request.durationMs,
                        posX = request.posX,
                        posY = request.posY,
                        scale = request.scale,
                        cutoutStyleId = request.style.id,
                        cutoutAccentArgb = request.accentArgb,
                        cutoutMotionId = request.motion.id,
                    )
                    timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.TrackItem(newId))
                    importFeedbackFlow.value = "Added Reel Cutout · ${request.style.label} to OVL track"
                }
            } catch (t: Throwable) {
                importFeedbackFlow.value = "Could not save Reel Cutout: ${t.message ?: "error"}"
            } finally {
                isImportingFlow.value = false
            }
        }
    }

    // --- Essential Editing Tools: Overlay, Mask, Keyframes, Remove BG ---

    fun updateOverlayProperties(
        itemId: Long,
        posX: Float,
        posY: Float,
        scale: Float,
        rotationDegrees: Float,
        opacity: Float,
        blendMode: com.example.data.model.OverlayBlendMode,
        startMs: Long,
        durationMs: Long,
        feedback: String = "Overlay updated",
    ) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.updateOverlayTrackProperties(
                projectId = projectId,
                itemId = itemId,
                posX = posX,
                posY = posY,
                scale = scale,
                rotationDegrees = rotationDegrees,
                opacity = opacity,
                blendMode = blendMode,
                startMs = startMs,
                durationMs = durationMs,
            )
            if (feedback.isNotBlank()) {
                importFeedbackFlow.value = feedback
            }
        }
    }

    fun reorderOverlayLayer(itemId: Long, bringForward: Boolean) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.reorderTrackItemZOrder(projectId, itemId, bringForward)
            importFeedbackFlow.value = if (bringForward) "Brought overlay forward" else "Sent overlay backward"
        }
    }

    fun duplicateTrackItemById(itemId: Long) {
        timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.TrackItem(itemId))
        duplicateSelected()
    }

    fun deleteTrackItemById(itemId: Long) {
        timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.TrackItem(itemId))
        deleteSelected()
    }

    fun applyMaskToTarget(
        clipId: Long?,
        trackItemId: Long?,
        mask: com.example.data.model.LayerMaskSpec,
    ) {
        viewModelScope.launch {
            checkpointForUndo()
            when {
                trackItemId != null -> projectRepository.updateTrackItemMask(projectId, trackItemId, mask)
                clipId != null -> projectRepository.updateClipMask(projectId, clipId, mask)
            }
            importFeedbackFlow.value = if (mask.isActive) {
                "Mask applied · ${mask.shape.label}${if (mask.inverted) " (Inverted)" else ""}"
            } else {
                "Mask removed"
            }
        }
    }

    fun updateKeyframesForTarget(
        clipId: Long?,
        trackItemId: Long?,
        track: com.example.data.model.LayerKeyframeTrack,
        feedback: String? = null,
    ) {
        viewModelScope.launch {
            checkpointForUndo()
            when {
                trackItemId != null -> projectRepository.updateTrackItemKeyframes(projectId, trackItemId, track)
                clipId != null -> projectRepository.updateClipKeyframes(projectId, clipId, track)
            }
            if (!feedback.isNullOrBlank()) {
                importFeedbackFlow.value = feedback
            }
        }
    }

    fun toggleQuickKeyframeAtPlayhead(
        activeClip: com.example.data.local.MediaClipEntity?,
        selectedTrackItem: com.example.data.local.TimelineTrackItemEntity?,
        playheadMs: Long,
        activeClipOffsetMs: Long,
    ) {
        viewModelScope.launch {
            if (selectedTrackItem != null && selectedTrackItem.trackType != TrackType.AUDIO.id) {
                val localOffset = (playheadMs - selectedTrackItem.startMs).coerceIn(0L, selectedTrackItem.durationMs)
                val currentTrack = selectedTrackItem.parsedKeyframes()
                val nextTrack = if (currentTrack.hasKeyframeNear(localOffset)) {
                    currentTrack.deleteNear(localOffset)
                } else {
                    val eval = currentTrack.evaluateAt(
                        timeOffsetMs = localOffset,
                        fallbackPosX = selectedTrackItem.posX,
                        fallbackPosY = selectedTrackItem.posY,
                        fallbackScale = selectedTrackItem.scale,
                        fallbackRotationDeg = selectedTrackItem.rotationDegrees,
                        fallbackOpacity = selectedTrackItem.opacity,
                    )
                    currentTrack.upsertAt(localOffset, eval.posX, eval.posY, eval.scale, eval.rotationDeg, eval.opacity)
                }
                checkpointForUndo()
                projectRepository.updateTrackItemKeyframes(projectId, selectedTrackItem.id, nextTrack)
                importFeedbackFlow.value = if (nextTrack.size > currentTrack.size) {
                    "Added keyframe (${nextTrack.size}) on ${selectedTrackItem.label}"
                } else {
                    "Removed keyframe on ${selectedTrackItem.label}"
                }
            } else if (activeClip != null) {
                val localOffset = activeClipOffsetMs.coerceIn(0L, activeClip.durationMs)
                val currentTrack = activeClip.parsedKeyframes()
                val nextTrack = if (currentTrack.hasKeyframeNear(localOffset)) {
                    currentTrack.deleteNear(localOffset)
                } else {
                    val eval = currentTrack.evaluateAt(
                        timeOffsetMs = localOffset,
                        fallbackPosX = 0.5f,
                        fallbackPosY = 0.5f,
                        fallbackScale = 1f,
                        fallbackRotationDeg = activeClip.editRotationDegrees,
                        fallbackOpacity = activeClip.opacity,
                    )
                    currentTrack.upsertAt(localOffset, eval.posX, eval.posY, eval.scale, eval.rotationDeg, eval.opacity)
                }
                checkpointForUndo()
                projectRepository.updateClipKeyframes(projectId, activeClip.id, nextTrack)
                importFeedbackFlow.value = if (nextTrack.size > currentTrack.size) {
                    "Added keyframe (${nextTrack.size}) on ${activeClip.displayName}"
                } else {
                    "Removed keyframe on ${activeClip.displayName}"
                }
            }
        }
    }

    fun commitRemoveBg(
        clipId: Long?,
        trackItemId: Long?,
        processedBitmap: android.graphics.Bitmap?,
        config: com.example.data.model.RemoveBgConfig,
    ) {
        viewModelScope.launch {
            isImportingFlow.value = true
            try {
                val savedUri = if (config.enabled && processedBitmap != null) {
                    val pngFile = com.example.media.cutout.ReelCutoutEngine.saveCutoutPng(
                        context = appContext,
                        projectId = projectId,
                        styledCutout = processedBitmap,
                        styleId = "removebg",
                    )
                    Uri.fromFile(pngFile).toString()
                } else {
                    config.processedUri
                }
                val finalConfig = config.copy(processedUri = if (config.enabled) savedUri else "")
                checkpointForUndo()
                when {
                    trackItemId != null -> projectRepository.updateTrackItemRemoveBg(projectId, trackItemId, finalConfig)
                    clipId != null -> projectRepository.updateClipRemoveBg(projectId, clipId, finalConfig)
                }
                importFeedbackFlow.value = if (finalConfig.enabled) {
                    "Background removed (${if (finalConfig.usedMlKit) "ML Kit AI" else "Smart Alpha Mask"})"
                } else {
                    "Restored original background"
                }
            } catch (t: Throwable) {
                importFeedbackFlow.value = "Remove BG failed: ${t.message ?: "error"}"
            } finally {
                isImportingFlow.value = false
            }
        }
    }

    fun addCaptionCues(
        cues: List<com.example.media.captions.TimedCaptionCue>,
        preset: com.example.data.model.SubtitleStylePreset,
        sourceLabel: String = "Auto Captions",
    ) {
        if (cues.isEmpty()) return
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.addSubtitleCues(projectId, cues, preset)
            importFeedbackFlow.value = "$sourceLabel: added ${cues.size} timed caption${if (cues.size == 1) "" else "s"}"
        }
    }

    fun applySubtitlePresetToAll(preset: com.example.data.model.SubtitleStylePreset) {
        viewModelScope.launch {
            checkpointForUndo()
            val count = projectRepository.applySubtitlePresetToAll(projectId, preset)
            importFeedbackFlow.value = if (count > 0) {
                "Applied '${preset.name}' to $count subtitle${if (count == 1) "" else "s"}"
            } else {
                "Add subtitles first to apply a global caption style"
            }
        }
    }

    fun importSubtitlesFromUri(
        uri: Uri,
        preset: com.example.data.model.SubtitleStylePreset,
    ) {
        viewModelScope.launch {
            isImportingFlow.value = true
            val cues = mediaImportManager.importSubtitleFile(uri)
            if (cues.isNotEmpty()) {
                checkpointForUndo()
                projectRepository.addSubtitleCues(projectId, cues, preset)
                importFeedbackFlow.value = "Imported ${cues.size} subtitles from file"
            } else {
                importFeedbackFlow.value = "No valid SRT/VTT subtitle cues found"
            }
            isImportingFlow.value = false
        }
    }

    fun exportSubtitlesToSrt() {
        viewModelScope.launch {
            val subs = projectRepository.getTrackItemsSnapshot(projectId)
                .filter { it.trackType == TrackType.TEXT.id && it.isSubtitle }
                .sortedBy { it.startMs }
            if (subs.isEmpty()) {
                importFeedbackFlow.value = "No subtitle cues to export"
                return@launch
            }
            val cues = subs.map {
                com.example.media.captions.TimedCaptionCue(
                    text = it.content,
                    startMs = it.startMs,
                    durationMs = it.durationMs,
                )
            }
            val title = uiState.value.project?.title ?: "NCC_Pro"
            val file = mediaImportManager.exportSubtitleFile(projectId, title, cues)
            importFeedbackFlow.value = if (file != null) {
                "Exported ${file.name} (${cues.size} cues)"
            } else {
                "Failed to write SRT file"
            }
        }
    }

    fun removeTrackItemById(itemId: Long) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.removeTrackItem(projectId, itemId)
            if ((timelineEditFlow.value.selection as? TimelineSelection.TrackItem)?.itemId == itemId) {
                clearSelection()
            }
            importFeedbackFlow.value = "Caption removed"
        }
    }

    fun moveTrackItemWithSnap(itemId: Long, rawStartMs: Long, durationMs: Long, playheadMs: Long) {
        viewModelScope.launch {
            val magnetic = timelineEditFlow.value.magneticSnapEnabled
            var snappedStart = rawStartMs.coerceAtLeast(0L)
            var snapPointHit: Long? = null

            if (magnetic) {
                val snapTargets = buildList {
                    add(0L)
                    add(playheadMs)
                    var cursor = 0L
                    uiState.value.clips.forEach { clip ->
                        add(cursor)
                        cursor += clip.durationMs
                        add(cursor)
                    }
                }
                val thresholdMs = 180L
                val nearest = snapTargets.minByOrNull { abs(it - snappedStart) }
                if (nearest != null && abs(nearest - snappedStart) <= thresholdMs) {
                    snappedStart = nearest
                    snapPointHit = nearest
                }
            }

            checkpointForUndo()
            projectRepository.updateTrackItemTiming(projectId, itemId, snappedStart, durationMs)
            if (snapPointHit != null) {
                timelineEditFlow.value = timelineEditFlow.value.copy(snapGuideMs = snapPointHit)
                delay(450L)
                timelineEditFlow.value = timelineEditFlow.value.copy(snapGuideMs = null)
            }
        }
    }

    fun trimTrackItem(itemId: Long, newStartMs: Long, newDurationMs: Long) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.updateTrackItemTiming(projectId, itemId, newStartMs, newDurationMs)
        }
    }

    fun duplicateSelected() {
        viewModelScope.launch {
            when (val sel = timelineEditFlow.value.selection) {
                is TimelineSelection.MainClip -> {
                    checkpointForUndo()
                    projectRepository.duplicateClip(projectId, sel.clipId)
                    importFeedbackFlow.value = "Duplicated clip"
                }
                is TimelineSelection.TrackItem -> {
                    checkpointForUndo()
                    projectRepository.duplicateTrackItem(projectId, sel.itemId)
                    importFeedbackFlow.value = "Duplicated layer"
                }
                TimelineSelection.None -> {
                    importFeedbackFlow.value = "Tap a clip or track item to duplicate"
                }
            }
        }
    }

    fun deleteSelected() {
        deleteSelectedOrActive(fallbackClipId = null)
    }

    /**
     * Complete Delete System: deletes the currently selected main video clip, overlay clip,
     * audio clip, subtitle/text item, or sticker—with smart fallback to the active clip under
     * the playhead—immediately updating timeline/preview and recording an Undo checkpoint.
     */
    fun deleteSelectedOrActive(fallbackClipId: Long? = null) {
        viewModelScope.launch {
            historyMutex.withLock {
                when (val sel = timelineEditFlow.value.selection) {
                    is TimelineSelection.MainClip -> {
                        checkpointForUndo()
                        projectRepository.removeClip(projectId, sel.clipId)
                        clearSelection()
                        importFeedbackFlow.value = if (timelineEditFlow.value.magneticSnapEnabled) {
                            "Clip deleted · Undo available"
                        } else {
                            "Clip deleted"
                        }
                    }
                    is TimelineSelection.TrackItem -> {
                        val item = uiState.value.trackItems.firstOrNull { it.id == sel.itemId }
                        val label = when (item?.trackType) {
                            TrackType.OVERLAY.id -> "Overlay clip deleted"
                            TrackType.AUDIO.id -> "Audio clip deleted"
                            TrackType.TEXT.id -> "Subtitle deleted"
                            TrackType.STICKER.id -> "Sticker deleted"
                            else -> "Layer deleted"
                        }
                        checkpointForUndo()
                        projectRepository.removeTrackItem(projectId, sel.itemId)
                        clearSelection()
                        importFeedbackFlow.value = "$label · Undo available"
                    }
                    TimelineSelection.None -> {
                        val targetClipId = fallbackClipId
                            ?: uiState.value.clips.firstOrNull()?.id
                            ?: projectRepository.getClipsSnapshot(projectId).firstOrNull()?.id
                        if (targetClipId != null) {
                            checkpointForUndo()
                            projectRepository.removeClip(projectId, targetClipId)
                            clearSelection()
                            importFeedbackFlow.value = "Active clip deleted · Undo available"
                        } else {
                            importFeedbackFlow.value = "Nothing selected to delete"
                        }
                    }
                }
            }
        }
    }

    /**
     * Removes the nearest keyframe at or near the playhead on the selected overlay/text layer
     * or active video clip, checkpointed in Undo history.
     */
    fun deleteKeyframeAtPlayhead(
        activeClipId: Long?,
        selectedTrackItemId: Long?,
        playheadMs: Long,
        activeClipOffsetMs: Long,
    ) {
        viewModelScope.launch {
            historyMutex.withLock {
                val allItems = projectRepository.getTrackItemsSnapshot(projectId)
                val selectedItem = selectedTrackItemId?.let { id -> allItems.firstOrNull { it.id == id } }
                if (selectedItem != null) {
                    val track = selectedItem.parsedKeyframes()
                    if (!track.isEmpty) {
                        val localMs = (playheadMs - selectedItem.startMs).coerceIn(0L, selectedItem.durationMs.coerceAtLeast(1L))
                        val targetKf = track.findNear(localMs, snapThresholdMs = 600L) ?: track.sortedKeyframes.last()
                        val updated = track.deleteExact(targetKf.timeOffsetMs)
                        checkpointForUndo()
                        projectRepository.updateTrackItemKeyframes(projectId, selectedItem.id, updated)
                        importFeedbackFlow.value = "Keyframe deleted · Undo available"
                        return@withLock
                    }
                }
                val allClips = projectRepository.getClipsSnapshot(projectId)
                val clip = activeClipId?.let { id -> allClips.firstOrNull { it.id == id } }
                    ?: allClips.firstOrNull()
                if (clip != null) {
                    val track = clip.parsedKeyframes()
                    if (!track.isEmpty) {
                        val localMs = activeClipOffsetMs.coerceIn(0L, clip.durationMs.coerceAtLeast(1L))
                        val targetKf = track.findNear(localMs, snapThresholdMs = 600L) ?: track.sortedKeyframes.last()
                        val updated = track.deleteExact(targetKf.timeOffsetMs)
                        checkpointForUndo()
                        projectRepository.updateClipKeyframes(projectId, clip.id, updated)
                        importFeedbackFlow.value = "Keyframe deleted · Undo available"
                        return@withLock
                    }
                }
                importFeedbackFlow.value = "No keyframe found on active clip or layer"
            }
        }
    }

    fun deleteCurrentProject(onDeleted: () -> Unit) {
        viewModelScope.launch {
            historyMutex.withLock {
                projectRepository.deleteProject(projectId)
                onDeleted()
            }
        }
    }

    fun removeClip(clipId: Long) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.removeClip(projectId, clipId)
        }
    }

    fun duplicateClip(clipId: Long) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.duplicateClip(projectId, clipId)
        }
    }

    fun moveClip(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.moveClip(projectId, fromIndex, toIndex)
        }
    }

    fun updatePhotoClipDuration(clipId: Long, durationMs: Long) {
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.updateClipDuration(projectId, clipId, durationMs)
        }
    }

    fun setKenBurnsEnabled(enabled: Boolean) {
        slideshowSettingsFlow.value = slideshowSettingsFlow.value.copy(kenBurnsEnabled = enabled)
    }

    fun setCrossfadeEnabled(enabled: Boolean) {
        slideshowSettingsFlow.value = slideshowSettingsFlow.value.copy(crossfadeEnabled = enabled)
    }

    fun applyDefaultSlideDuration(durationMs: Long) {
        slideshowSettingsFlow.value = slideshowSettingsFlow.value.copy(defaultSlideDurationMs = durationMs)
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.applyPhotoSlideshowDuration(projectId, durationMs)
        }
    }

    fun consumeFeedback() {
        importFeedbackFlow.value = null
    }

    fun renameProject(newTitle: String) {
        viewModelScope.launch { projectRepository.renameProject(projectId, newTitle) }
    }

    fun updateSpecs(aspectRatio: AspectRatioPreset, fps: Int, resolution: String) {
        viewModelScope.launch { projectRepository.updateProjectSpecs(projectId, aspectRatio, fps, resolution) }
    }

    fun toggleDraft() {
        val current = uiState.value.project ?: return
        viewModelScope.launch { projectRepository.setDraftStatus(projectId, !current.isDraft) }
    }

    fun duplicateProject(onDuplicated: (Long) -> Unit) {
        viewModelScope.launch {
            val copyId = projectRepository.duplicateProject(projectId)
            if (copyId != null) onDuplicated(copyId)
        }
    }

    // --- Phase 8 AI Tools Timeline Commits (Undo-Checkpointed) ---

    fun applyAiBitmapResult(
        bitmap: android.graphics.Bitmap,
        label: String,
        replaceClipId: Long?,
        asOverlay: Boolean,
        playheadMs: Long,
    ) {
        viewModelScope.launch {
            isImportingFlow.value = true
            try {
                val asset = com.example.ai.AiMediaBridge.saveBitmapToProjectMedia(
                    context = appContext,
                    projectId = projectId,
                    bitmap = bitmap,
                    prefix = "ai_edit",
                    displayLabel = label,
                    durationMs = slideshowSettingsFlow.value.defaultSlideDurationMs,
                )
                checkpointForUndo()
                when {
                    asOverlay -> {
                        val id = projectRepository.addTrackItem(
                            projectId = projectId,
                            trackType = TrackType.OVERLAY,
                            label = label,
                            content = asset.uri,
                            startMs = playheadMs,
                            durationMs = 3_500L,
                        )
                        timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.TrackItem(id))
                        importFeedbackFlow.value = "Added AI image to Overlay track"
                    }
                    replaceClipId != null -> {
                        projectRepository.replaceClipMedia(projectId, replaceClipId, asset)
                        importFeedbackFlow.value = "Replaced clip with AI result"
                    }
                    else -> {
                        projectRepository.addImportedClips(projectId, listOf(asset))
                        importFeedbackFlow.value = "Added '$label' to V1 track"
                    }
                }
            } finally {
                isImportingFlow.value = false
            }
        }
    }

    fun applyAiColorEnhancement(
        clipId: Long?,
        plan: com.example.ai.AiColorEnhancementPlan,
        applyAll: Boolean,
    ) {
        viewModelScope.launch {
            checkpointForUndo()
            if (applyAll) {
                val clips = projectRepository.getClipsSnapshot(projectId)
                clips.forEach { c ->
                    val merged = plan.adjustments.copy(
                        opacity = c.opacity,
                        rotationDegrees = c.editRotationDegrees,
                        flipHorizontal = c.flipHorizontal,
                        flipVertical = c.flipVertical,
                        speed = c.speed,
                        speedCurveData = c.speedCurveData,
                        isReversed = c.isReversed,
                    )
                    projectRepository.updateClipAdjustments(projectId, c.id, merged)
                }
                if (plan.recommendedFilterId != "none") {
                    projectRepository.applyFilterToAllClips(
                        projectId,
                        plan.recommendedFilterId,
                        plan.recommendedFilterIntensity,
                    )
                }
                importFeedbackFlow.value = "AI Enhanced all ${clips.size} clips"
            } else if (clipId != null) {
                projectRepository.updateClipAdjustments(projectId, clipId, plan.adjustments)
                if (plan.recommendedFilterId != "none") {
                    projectRepository.updateClipFilter(
                        projectId,
                        clipId,
                        plan.recommendedFilterId,
                        plan.recommendedFilterIntensity,
                    )
                }
                importFeedbackFlow.value = "AI Video Enhancement applied"
            }
        }
    }

    fun applyAiStoryboard(
        output: com.example.ui.ai.AiStoryboardOutput,
        includeCaptions: Boolean,
    ) {
        viewModelScope.launch {
            isImportingFlow.value = true
            try {
                val existingDuration = uiState.value.clips.sumOf { it.durationMs }
                val pairs = output.scenes.map { item ->
                    val asset = com.example.ai.AiMediaBridge.saveBitmapToProjectMedia(
                        context = appContext,
                        projectId = projectId,
                        bitmap = item.bitmap,
                        prefix = "ai_scene_${item.scene.index + 1}",
                        displayLabel = item.scene.sceneTitle,
                        durationMs = item.scene.durationMs,
                    )
                    asset to item.scene.transitionType
                }
                checkpointForUndo()
                projectRepository.addStoryboardClips(projectId, pairs)
                if (includeCaptions) {
                    var cursorMs = existingDuration
                    val cues = output.scenes.mapNotNull { item ->
                        val start = cursorMs
                        cursorMs += item.scene.durationMs
                        val txt = item.scene.captionText.trim()
                        if (txt.isBlank()) null
                        else com.example.media.captions.TimedCaptionCue(
                            text = txt,
                            startMs = start + 200L,
                            durationMs = (item.scene.durationMs - 400L).coerceAtLeast(1_000L),
                        )
                    }
                    if (cues.isNotEmpty()) {
                        projectRepository.addSubtitleCues(
                            projectId,
                            cues,
                            com.example.data.model.StudioTextPresets.subtitlePresets.first(),
                        )
                    }
                }
                importFeedbackFlow.value = "Added ${output.scenes.size} AI video scenes to timeline"
            } finally {
                isImportingFlow.value = false
            }
        }
    }

    fun applyAiVoiceMaster(
        output: com.example.ui.ai.AiVoiceMasterOutput,
        playheadMs: Long,
    ) {
        viewModelScope.launch {
            checkpointForUndo()
            val peaksSerialized = com.example.media.audio.AudioWaveformExtractor.serializePeaks(
                output.dspResult.waveformPeaks,
            )
            if (output.sourceTrackItemId != null) {
                projectRepository.updateAudioTrackSettings(
                    projectId = projectId,
                    itemId = output.sourceTrackItemId,
                    volume = output.plan.targetVolume,
                    isMuted = false,
                    fadeInMs = output.plan.fadeInMs,
                    fadeOutMs = output.plan.fadeOutMs,
                    noiseReductionLevel = output.plan.noiseReductionStrength,
                    newContentUri = output.dspResult.processedUri,
                    newWaveformPeaks = peaksSerialized,
                )
                importFeedbackFlow.value = "Applied AI Studio Voice Master to '${output.sourceLabel}'"
            } else {
                val id = projectRepository.addAudioTrackItem(
                    projectId = projectId,
                    label = "${output.sourceLabel} · AI Master",
                    uri = output.dspResult.processedUri,
                    startMs = playheadMs,
                    durationMs = output.durationMs,
                    waveformPeaks = peaksSerialized,
                    audioCategory = "voice",
                )
                projectRepository.updateAudioTrackSettings(
                    projectId = projectId,
                    itemId = id,
                    volume = output.plan.targetVolume,
                    isMuted = false,
                    fadeInMs = output.plan.fadeInMs,
                    fadeOutMs = output.plan.fadeOutMs,
                    noiseReductionLevel = output.plan.noiseReductionStrength,
                )
                timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.TrackItem(id))
                importFeedbackFlow.value = "Added AI Mastered Voice to AUD track"
            }
        }
    }

    fun applyAiTranslatedSubtitles(
        result: com.example.ai.AiTranslatedCaptionResult,
        replaceExisting: Boolean,
    ) {
        viewModelScope.launch {
            checkpointForUndo()
            val preset = com.example.data.model.StudioTextPresets.subtitlePresets.first()
            if (replaceExisting) {
                projectRepository.replaceAllSubtitleCues(projectId, result.cues, preset)
                importFeedbackFlow.value = "Replaced subtitles with ${result.language.name} (${result.cues.size} cues)"
            } else {
                val bilingualPreset = preset.copy(posY = 0.72f)
                projectRepository.addSubtitleCues(projectId, result.cues, bilingualPreset)
                importFeedbackFlow.value = "Added ${result.language.name} bilingual subtitles (${result.cues.size} cues)"
            }
        }
    }

    // --- Modern Dark CapCut-Style Pro Controls & Actions ---

    fun toggleTrackLock(lane: com.example.data.model.EditorTrackLane) {
        val current = timelineEditFlow.value.trackControls.toMutableMap()
        val existing = current[lane] ?: com.example.data.model.TrackLaneControlState(lane)
        val next = existing.copy(isLocked = !existing.isLocked)
        current[lane] = next
        timelineEditFlow.value = timelineEditFlow.value.copy(trackControls = current)
        importFeedbackFlow.value = "${lane.label} ${if (next.isLocked) "locked" else "unlocked"}"
    }

    fun toggleTrackHidden(lane: com.example.data.model.EditorTrackLane) {
        val current = timelineEditFlow.value.trackControls.toMutableMap()
        val existing = current[lane] ?: com.example.data.model.TrackLaneControlState(lane)
        val next = existing.copy(isHidden = !existing.isHidden)
        current[lane] = next
        timelineEditFlow.value = timelineEditFlow.value.copy(trackControls = current)
        importFeedbackFlow.value = "${lane.label} ${if (next.isHidden) "hidden" else "visible"}"
    }

    fun toggleTrackMuted(lane: com.example.data.model.EditorTrackLane) {
        val current = timelineEditFlow.value.trackControls.toMutableMap()
        val existing = current[lane] ?: com.example.data.model.TrackLaneControlState(lane)
        val next = existing.copy(isMuted = !existing.isMuted)
        current[lane] = next
        timelineEditFlow.value = timelineEditFlow.value.copy(trackControls = current)
        importFeedbackFlow.value = "${lane.label} ${if (next.isMuted) "muted" else "unmuted"}"
    }

    fun copySelectedToClipboard() {
        when (val sel = timelineEditFlow.value.selection) {
            is TimelineSelection.MainClip -> {
                timelineEditFlow.value = timelineEditFlow.value.copy(copiedClipId = sel.clipId, copiedTrackItemId = null)
                importFeedbackFlow.value = "Clip copied to clipboard"
            }
            is TimelineSelection.TrackItem -> {
                timelineEditFlow.value = timelineEditFlow.value.copy(copiedClipId = null, copiedTrackItemId = sel.itemId)
                importFeedbackFlow.value = "Layer copied to clipboard"
            }
            TimelineSelection.None -> {
                val first = uiState.value.clips.firstOrNull()
                if (first != null) {
                    timelineEditFlow.value = timelineEditFlow.value.copy(copiedClipId = first.id, copiedTrackItemId = null)
                    importFeedbackFlow.value = "Copied ${first.displayName}"
                } else {
                    importFeedbackFlow.value = "Select a clip or layer to copy"
                }
            }
        }
    }

    fun pasteClipboardAtPlayhead(playheadMs: Long) {
        val clipId = timelineEditFlow.value.copiedClipId
        val itemId = timelineEditFlow.value.copiedTrackItemId
        viewModelScope.launch {
            when {
                clipId != null -> {
                    checkpointForUndo()
                    projectRepository.duplicateClip(projectId, clipId)
                    importFeedbackFlow.value = "Pasted clip on V1 track"
                }
                itemId != null -> {
                    checkpointForUndo()
                    val newId = projectRepository.duplicateTrackItem(projectId, itemId)
                    if (newId != null) {
                        val item = projectRepository.getTrackItemsSnapshot(projectId).firstOrNull { it.id == newId }
                        if (item != null) {
                            projectRepository.updateTrackItemTiming(projectId, newId, playheadMs.coerceAtLeast(0L), item.durationMs)
                        }
                        timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.TrackItem(newId))
                    }
                    importFeedbackFlow.value = "Pasted layer at playhead"
                }
                else -> importFeedbackFlow.value = "Clipboard is empty — copy a clip or layer first"
            }
        }
    }

    fun toggleGroupSelectedClip() {
        val activeClipId = (timelineEditFlow.value.selection as? TimelineSelection.MainClip)?.clipId
            ?: uiState.value.clips.firstOrNull()?.id
            ?: return
        val nextSet = timelineEditFlow.value.groupedClipIds.toMutableSet()
        val added = if (nextSet.contains(activeClipId)) {
            nextSet.remove(activeClipId)
            false
        } else {
            nextSet.add(activeClipId)
            true
        }
        timelineEditFlow.value = timelineEditFlow.value.copy(groupedClipIds = nextSet)
        importFeedbackFlow.value = if (added) "Clip grouped (${nextSet.size} in group)" else "Clip ungrouped"
    }

    fun mergeSelectedClipWithNext() {
        val clips = uiState.value.clips
        if (clips.size < 2) {
            importFeedbackFlow.value = "Add at least 2 clips to merge"
            return
        }
        val selId = (timelineEditFlow.value.selection as? TimelineSelection.MainClip)?.clipId
        val idx = clips.indexOfFirst { it.id == selId }.takeIf { it >= 0 && it < clips.lastIndex } ?: 0
        val current = clips[idx]
        val next = clips[idx + 1]
        viewModelScope.launch {
            checkpointForUndo()
            projectRepository.updateClipTransition(projectId, next.id, TransitionType.DISSOLVE, 350L)
            projectRepository.updateClipDuration(projectId, current.id, (current.durationMs + 400L).coerceAtMost(current.effectiveSourceDurationMs.coerceAtLeast(current.durationMs + 400L)))
            importFeedbackFlow.value = "Merged ${current.displayName} + ${next.displayName} with seamless dissolve"
        }
    }

    fun splitOverlayAtPlayhead(itemId: Long, playheadMs: Long) {
        viewModelScope.launch {
            checkpointForUndo()
            val didSplit = projectRepository.splitTrackItemAt(projectId, itemId, playheadMs)
            importFeedbackFlow.value = if (didSplit) {
                "Split overlay layer at playhead"
            } else {
                "Move playhead inside the overlay span to split"
            }
        }
    }

    fun updateOverlayAdvanced(
        itemId: Long,
        isLocked: Boolean,
        isVisible: Boolean,
        volume: Float,
        isMuted: Boolean,
        animationType: String,
    ) {
        viewModelScope.launch {
            checkpointForUndo()
            val clips = projectRepository.getClipsSnapshot(projectId)
            val items = projectRepository.getTrackItemsSnapshot(projectId)
            val updated = items.map { item ->
                if (item.id == itemId) {
                    item.copy(
                        isLocked = isLocked,
                        opacity = if (isVisible) item.opacity.coerceAtLeast(0.15f) else 0.0f,
                        volume = volume.coerceIn(0f, 2f),
                        isMuted = isMuted,
                        animationType = animationType,
                    )
                } else {
                    item
                }
            }
            projectRepository.restoreTimelineSnapshot(projectId, clips, updated)
            importFeedbackFlow.value = "Overlay controls saved"
        }
    }

    fun importOverlayWithKind(uri: Uri, kindLabel: String, startMs: Long) {
        viewModelScope.launch {
            isImportingFlow.value = true
            try {
                checkpointForUndo()
                val asset = mediaImportManager.importUris(projectId, listOf(uri), 4_000L).firstOrNull()
                if (asset != null) {
                    val label = "$kindLabel · ${asset.displayName}"
                    val id = projectRepository.addTrackItem(
                        projectId = projectId,
                        trackType = TrackType.OVERLAY,
                        label = label,
                        content = asset.uri,
                        startMs = startMs.coerceAtLeast(0L),
                        durationMs = asset.durationMs.coerceIn(1_500L, 12_000L),
                    )
                    timelineEditFlow.value = timelineEditFlow.value.copy(selection = TimelineSelection.TrackItem(id))
                    importFeedbackFlow.value = "Added $kindLabel overlay to OVL track"
                } else {
                    importFeedbackFlow.value = "Could not import $kindLabel overlay"
                }
            } finally {
                isImportingFlow.value = false
            }
        }
    }

    fun applyBeautyRetouch(
        clipId: Long,
        beauty: com.example.data.model.BeautyRetouchConfig,
        applyAll: Boolean = false,
    ) {
        viewModelScope.launch {
            checkpointForUndo()
            val targetClips = if (applyAll) uiState.value.clips else uiState.value.clips.filter { it.id == clipId }
            targetClips.forEach { clip ->
                val base = com.example.data.model.VideoAdjustments.fromClip(clip)
                val enhanced = beauty.applyTo(base)
                projectRepository.updateClipAdjustments(projectId, clip.id, enhanced)
            }
            importFeedbackFlow.value = if (applyAll) {
                "Beauty retouch applied to all ${targetClips.size} clips"
            } else {
                "Beauty & portrait retouch applied"
            }
        }
    }

    fun applyFadeSettings(
        clipId: Long?,
        audioItemId: Long?,
        fadeInMs: Long,
        fadeOutMs: Long,
        applyFadeTransition: Boolean,
    ) {
        viewModelScope.launch {
            checkpointForUndo()
            if (audioItemId != null) {
                val item = uiState.value.trackItems.firstOrNull { it.id == audioItemId }
                if (item != null) {
                    projectRepository.updateAudioTrackSettings(
                        projectId = projectId,
                        itemId = item.id,
                        volume = item.volume,
                        isMuted = item.isMuted,
                        fadeInMs = fadeInMs,
                        fadeOutMs = fadeOutMs,
                        noiseReductionLevel = item.noiseReductionLevel,
                        newContentUri = null,
                        newWaveformPeaks = null,
                    )
                }
            }
            if (clipId != null) {
                val clip = uiState.value.clips.firstOrNull { it.id == clipId }
                if (clip != null) {
                    projectRepository.updateVideoClipAudioSettings(
                        projectId = projectId,
                        clipId = clip.id,
                        volume = clip.volume,
                        isMuted = clip.isMuted,
                        fadeInMs = fadeInMs,
                        fadeOutMs = fadeOutMs,
                    )
                    if (applyFadeTransition) {
                        projectRepository.updateClipTransition(
                            projectId = projectId,
                            clipId = clip.id,
                            transitionType = TransitionType.FADE_BLACK,
                            durationMs = fadeInMs.coerceIn(300L, 1_500L),
                        )
                    }
                }
            }
            importFeedbackFlow.value = "Fade In ${fadeInMs / 100f / 10f}s · Fade Out ${fadeOutMs / 100f / 10f}s applied"
        }
    }

    fun applyCameraMotionPreset(
        clipId: Long,
        preset: com.example.data.model.CameraMotionPreset,
    ) {
        val clip = uiState.value.clips.firstOrNull { it.id == clipId } ?: return
        val dur = clip.durationMs.coerceAtLeast(1_000L)
        viewModelScope.launch {
            checkpointForUndo()
            val kfTrack = when (preset) {
                com.example.data.model.CameraMotionPreset.ZOOM_IN ->
                    com.example.data.model.LayerKeyframeTrack.EMPTY
                        .upsertAt(0L, 0.5f, 0.5f, 1.0f, 0f, 1f, easing = com.example.data.model.KeyframeEasing.SMOOTH)
                        .upsertAt(dur, 0.5f, 0.5f, 1.25f, 0f, 1f, easing = com.example.data.model.KeyframeEasing.SMOOTH)
                com.example.data.model.CameraMotionPreset.ZOOM_OUT ->
                    com.example.data.model.LayerKeyframeTrack.EMPTY
                        .upsertAt(0L, 0.5f, 0.5f, 1.28f, 0f, 1f, easing = com.example.data.model.KeyframeEasing.SMOOTH)
                        .upsertAt(dur, 0.5f, 0.5f, 1.0f, 0f, 1f, easing = com.example.data.model.KeyframeEasing.SMOOTH)
                com.example.data.model.CameraMotionPreset.PAN_LEFT ->
                    com.example.data.model.LayerKeyframeTrack.EMPTY
                        .upsertAt(0L, 0.56f, 0.5f, 1.15f, 0f, 1f, easing = com.example.data.model.KeyframeEasing.SMOOTH)
                        .upsertAt(dur, 0.44f, 0.5f, 1.15f, 0f, 1f, easing = com.example.data.model.KeyframeEasing.SMOOTH)
                com.example.data.model.CameraMotionPreset.PAN_RIGHT ->
                    com.example.data.model.LayerKeyframeTrack.EMPTY
                        .upsertAt(0L, 0.44f, 0.5f, 1.15f, 0f, 1f, easing = com.example.data.model.KeyframeEasing.SMOOTH)
                        .upsertAt(dur, 0.56f, 0.5f, 1.15f, 0f, 1f, easing = com.example.data.model.KeyframeEasing.SMOOTH)
                com.example.data.model.CameraMotionPreset.CAMERA_SHAKE ->
                    com.example.data.model.LayerKeyframeTrack.EMPTY
                        .upsertAt(0L, 0.50f, 0.50f, 1.08f, 0f, 1f, easing = com.example.data.model.KeyframeEasing.LINEAR)
                        .upsertAt(dur / 4, 0.48f, 0.52f, 1.10f, -2.5f, 1f, easing = com.example.data.model.KeyframeEasing.LINEAR)
                        .upsertAt(dur / 2, 0.52f, 0.48f, 1.12f, 2.5f, 1f, easing = com.example.data.model.KeyframeEasing.LINEAR)
                        .upsertAt((dur * 3) / 4, 0.49f, 0.51f, 1.09f, -1.8f, 1f, easing = com.example.data.model.KeyframeEasing.LINEAR)
                        .upsertAt(dur, 0.50f, 0.50f, 1.08f, 0f, 1f, easing = com.example.data.model.KeyframeEasing.SMOOTH)
                com.example.data.model.CameraMotionPreset.STABILIZE ->
                    com.example.data.model.LayerKeyframeTrack.EMPTY
                        .upsertAt(0L, 0.50f, 0.50f, 1.08f, 0f, 1f, easing = com.example.data.model.KeyframeEasing.SMOOTH)
                        .upsertAt(dur, 0.50f, 0.50f, 1.08f, 0f, 1f, easing = com.example.data.model.KeyframeEasing.SMOOTH)
                com.example.data.model.CameraMotionPreset.AUTO_REFRAME ->
                    com.example.data.model.LayerKeyframeTrack.EMPTY
                        .upsertAt(0L, 0.50f, 0.48f, 1.14f, 0f, 1f, easing = com.example.data.model.KeyframeEasing.SMOOTH)
                        .upsertAt(dur, 0.50f, 0.50f, 1.14f, 0f, 1f, easing = com.example.data.model.KeyframeEasing.SMOOTH)
                com.example.data.model.CameraMotionPreset.PERSPECTIVE ->
                    com.example.data.model.LayerKeyframeTrack.EMPTY
                        .upsertAt(0L, 0.50f, 0.50f, 1.12f, -4f, 1f, easing = com.example.data.model.KeyframeEasing.EASE_OUT)
                        .upsertAt(dur, 0.50f, 0.50f, 1.18f, 4f, 1f, easing = com.example.data.model.KeyframeEasing.EASE_IN)
            }
            projectRepository.updateClipKeyframes(projectId, clip.id, kfTrack)
            if (preset == com.example.data.model.CameraMotionPreset.STABILIZE) {
                projectRepository.updateClipCrop(projectId, clip.id, 0.04f, 0.04f, 0.96f, 0.96f)
            }
            importFeedbackFlow.value = "${preset.label} applied (${kfTrack.size} keyframes)"
        }
    }

    fun applyAudioProEnhancement(
        itemId: Long?,
        clipId: Long?,
        eqPreset: com.example.data.model.AudioEqPreset,
        voiceChanger: com.example.data.model.AudioVoiceChangerPreset,
        duckingEnabled: Boolean,
        beatSyncEnabled: Boolean,
        noiseReduction: Float,
    ) {
        viewModelScope.launch {
            checkpointForUndo()
            val gainBoost = when (eqPreset) {
                com.example.data.model.AudioEqPreset.VOCAL_BOOST -> 1.18f
                com.example.data.model.AudioEqPreset.BASS_PUNCH -> 1.12f
                com.example.data.model.AudioEqPreset.PODCAST_CLEAR -> 1.22f
                com.example.data.model.AudioEqPreset.CINEMA_WIDE -> 1.15f
                com.example.data.model.AudioEqPreset.FLAT -> 1.0f
            }
            val effectiveVol = if (duckingEnabled) (gainBoost * 0.68f) else gainBoost
            if (itemId != null) {
                val item = uiState.value.trackItems.firstOrNull { it.id == itemId }
                if (item != null) {
                    projectRepository.updateAudioTrackSettings(
                        projectId = projectId,
                        itemId = item.id,
                        volume = effectiveVol.coerceIn(0.1f, 2.0f),
                        isMuted = false,
                        fadeInMs = item.fadeInMs,
                        fadeOutMs = item.fadeOutMs,
                        noiseReductionLevel = noiseReduction.coerceIn(0f, 1f),
                        newContentUri = null,
                        newWaveformPeaks = null,
                    )
                }
            } else if (clipId != null) {
                val clip = uiState.value.clips.firstOrNull { it.id == clipId }
                if (clip != null) {
                    projectRepository.updateVideoClipAudioSettings(
                        projectId = projectId,
                        clipId = clip.id,
                        volume = effectiveVol.coerceIn(0.1f, 2.0f),
                        isMuted = false,
                        fadeInMs = clip.fadeInMs,
                        fadeOutMs = clip.fadeOutMs,
                    )
                }
            }
            val tags = buildList {
                add("EQ: ${eqPreset.label}")
                if (voiceChanger != com.example.data.model.AudioVoiceChangerPreset.ORIGINAL) add(voiceChanger.label)
                if (duckingEnabled) add("Ducking")
                if (beatSyncEnabled) add("Beat Sync")
                if (noiseReduction > 0.05f) add("NR ${(noiseReduction * 100).toInt()}%")
            }
            importFeedbackFlow.value = "Audio Pro applied · ${tags.joinToString(" · ")}"
        }
    }

    fun toggleProxyEditing() {
        val next = !timelineEditFlow.value.proxyEditingEnabled
        timelineEditFlow.value = timelineEditFlow.value.copy(proxyEditingEnabled = next)
        importFeedbackFlow.value = if (next) "Proxy Editing enabled for smooth 4K playback" else "Proxy Editing disabled"
    }

    fun toggleHdrProcessing() {
        val next = !timelineEditFlow.value.hdrPreviewEnabled
        timelineEditFlow.value = timelineEditFlow.value.copy(hdrPreviewEnabled = next)
        importFeedbackFlow.value = if (next) "HDR10 Tone Mapping preview active" else "Standard SDR color pipeline"
    }

    fun toggleOpticalFlow() {
        val next = !timelineEditFlow.value.opticalFlowEnabled
        timelineEditFlow.value = timelineEditFlow.value.copy(opticalFlowEnabled = next)
        importFeedbackFlow.value = if (next) "Optical Flow Frame Interpolation enabled" else "Optical Flow disabled"
    }

    fun createProjectBackupSnapshot() {
        val project = uiState.value.project ?: return
        viewModelScope.launch {
            val backupDir = java.io.File(appContext.filesDir, "ncc_pro_backups").apply { mkdirs() }
            val outFile = java.io.File(backupDir, "ncc_project_${project.id}_backup.json")
            val payload = org.json.JSONObject().apply {
                put("app", "NCC PRO")
                put("developer", "ARIF SKP")
                put("projectId", project.id)
                put("title", project.title)
                put("aspectRatio", project.aspectRatio)
                put("resolution", project.targetResolution)
                put("fps", project.targetFps)
                put("clipCount", uiState.value.clips.size)
                put("trackItemCount", uiState.value.trackItems.size)
                put("savedAtMs", System.currentTimeMillis())
            }.toString(2)
            outFile.writeText(payload)
            importFeedbackFlow.value = "Project backup saved (${outFile.name})"
        }
    }

    fun updateResolution(option: com.example.data.model.EditorResolutionOption) {
        val current = uiState.value.project ?: return
        viewModelScope.launch {
            projectRepository.updateProjectSpecs(
                projectId = projectId,
                aspectRatio = AspectRatioPreset.fromId(current.aspectRatio),
                targetFps = current.targetFps,
                targetResolution = option.id,
            )
            importFeedbackFlow.value = "Export resolution set to ${option.label}"
        }
    }

    fun toggleMuteAllVideoClips(): Boolean {
        val clips = uiState.value.clips
        val currentlyMuted = if (clips.isNotEmpty()) {
            clips.all { it.isMuted }
        } else {
            timelineEditFlow.value.trackControls[com.example.data.model.EditorTrackLane.VIDEO]?.isMuted == true
        }
        val nextMuted = !currentlyMuted
        val controls = timelineEditFlow.value.trackControls.toMutableMap()
        val videoState = controls[com.example.data.model.EditorTrackLane.VIDEO]
            ?: com.example.data.model.TrackLaneControlState(com.example.data.model.EditorTrackLane.VIDEO)
        controls[com.example.data.model.EditorTrackLane.VIDEO] = videoState.copy(isMuted = nextMuted)
        timelineEditFlow.value = timelineEditFlow.value.copy(trackControls = controls)

        if (clips.isNotEmpty()) {
            viewModelScope.launch {
                checkpointForUndo()
                clips.forEach { clip ->
                    projectRepository.updateVideoClipAudioSettings(
                        projectId = projectId,
                        clipId = clip.id,
                        volume = clip.volume,
                        isMuted = nextMuted,
                        fadeInMs = clip.fadeInMs,
                        fadeOutMs = clip.fadeOutMs,
                    )
                }
                importFeedbackFlow.value = if (nextMuted) "Clip audio muted" else "Clip audio unmuted"
            }
        } else {
            importFeedbackFlow.value = if (nextMuted) "Clip audio muted" else "Clip audio unmuted"
        }
        return nextMuted
    }

    fun setProjectCoverFromUri(uri: Uri) {
        viewModelScope.launch {
            isImportingFlow.value = true
            try {
                val imported = mediaImportManager.importUris(projectId, listOf(uri), 3_000L).firstOrNull()
                val coverUri = imported?.uri ?: uri.toString()
                projectRepository.updateProjectThumbnail(projectId, coverUri)
                importFeedbackFlow.value = "Video cover updated"
            } finally {
                isImportingFlow.value = false
            }
        }
    }

    fun setProjectCoverFromClip(clip: MediaClipEntity) {
        viewModelScope.launch {
            projectRepository.updateProjectThumbnail(projectId, clip.uri)
            importFeedbackFlow.value = "Cover set from ${clip.displayName}"
        }
    }

    // --- Dark Animation Editor 30-Tool Actions (All Undo-Checkpointed) ---

    fun zoomToFitAll(totalDurationMs: Long) {
        val safeSec = ((totalDurationMs + 3_000L).coerceAtLeast(4_000L)) / 1000f
        val targetDpPerSec = (290f / safeSec).coerceIn(24f, 120f)
        timelineEditFlow.value = timelineEditFlow.value.copy(zoomDpPerSecond = targetDpPerSec)
        importFeedbackFlow.value = "Timeline zoomed to fit all clips"
    }

    fun applySmartCrop(clipId: Long, aspectRatio: AspectRatioPreset) {
        viewModelScope.launch {
            checkpointForUndo()
            val (l, t, r, b) = when (aspectRatio) {
                AspectRatioPreset.RATIO_9_16 -> listOf(0.14f, 0.02f, 0.86f, 0.98f)
                AspectRatioPreset.RATIO_1_1 -> listOf(0.10f, 0.10f, 0.90f, 0.90f)
                else -> listOf(0.04f, 0.08f, 0.96f, 0.92f)
            }
            projectRepository.updateClipCrop(projectId, clipId, l, t, r, b)
            importFeedbackFlow.value = "Smart Crop applied for ${aspectRatio.label}"
        }
    }

    fun applyCollageLayout(preset: com.example.data.model.CollageLayoutPreset, playheadMs: Long) {
        viewModelScope.launch {
            checkpointForUndo()
            val overlays = uiState.value.trackItems.filter { it.trackType == TrackType.OVERLAY.id }
            val targets = if (overlays.isNotEmpty()) {
                overlays
            } else {
                val baseClip = uiState.value.clips.firstOrNull()
                if (baseClip != null) {
                    val createdId = projectRepository.addTrackItem(
                        projectId = projectId,
                        trackType = TrackType.OVERLAY,
                        label = "Collage · ${baseClip.displayName}",
                        content = baseClip.uri,
                        startMs = playheadMs,
                        durationMs = baseClip.durationMs.coerceIn(2_000L, 6_000L),
                    )
                    projectRepository.getTrackItemsSnapshot(projectId).filter { it.id == createdId }
                } else {
                    emptyList()
                }
            }
            if (targets.isEmpty()) {
                importFeedbackFlow.value = "Import a video or photo to build a Collage"
                return@launch
            }
            val slots: List<Triple<Float, Float, Float>> = when (preset) {
                com.example.data.model.CollageLayoutPreset.SIDE_BY_SIDE -> listOf(
                    Triple(0.74f, 0.50f, 0.52f),
                    Triple(0.26f, 0.50f, 0.52f),
                )
                com.example.data.model.CollageLayoutPreset.TOP_BOTTOM -> listOf(
                    Triple(0.50f, 0.74f, 0.52f),
                    Triple(0.50f, 0.26f, 0.52f),
                )
                com.example.data.model.CollageLayoutPreset.PIP_CORNER -> listOf(
                    Triple(0.76f, 0.24f, 0.42f),
                    Triple(0.24f, 0.76f, 0.42f),
                )
                com.example.data.model.CollageLayoutPreset.GRID_2X2 -> listOf(
                    Triple(0.26f, 0.26f, 0.46f),
                    Triple(0.74f, 0.26f, 0.46f),
                    Triple(0.26f, 0.74f, 0.46f),
                    Triple(0.74f, 0.74f, 0.46f),
                )
            }
            targets.forEachIndexed { idx, item ->
                val (px, py, sc) = slots[idx % slots.size]
                projectRepository.updateOverlayTrackProperties(
                    projectId = projectId,
                    itemId = item.id,
                    posX = px,
                    posY = py,
                    scale = sc,
                    rotationDegrees = 0f,
                    opacity = item.opacity,
                    blendMode = item.parsedBlendMode(),
                    startMs = item.startMs,
                    durationMs = item.durationMs,
                )
            }
            importFeedbackFlow.value = "Collage layout '${preset.label}' applied"
        }
    }

    fun applyBeatSyncKeyframes(clipId: Long, bpm: Int = 120) {
        val clip = uiState.value.clips.firstOrNull { it.id == clipId } ?: return
        viewModelScope.launch {
            checkpointForUndo()
            val beatIntervalMs = (60_000L / bpm.coerceIn(60, 200)).coerceAtLeast(300L)
            var track = com.example.data.model.LayerKeyframeTrack.EMPTY
            var t = 0L
            var step = 0
            while (t <= clip.durationMs && step < 24) {
                val pulseScale = if (step % 2 == 0) 1.0f else 1.09f
                track = track.upsertAt(
                    timeOffsetMs = t,
                    posX = 0.5f,
                    posY = 0.5f,
                    scale = pulseScale,
                    rotationDeg = 0f,
                    opacity = 1f,
                    easing = com.example.data.model.KeyframeEasing.SMOOTH,
                )
                t += beatIntervalMs
                step++
            }
            projectRepository.updateClipKeyframes(projectId, clip.id, track)
            importFeedbackFlow.value = "Beat Sync applied (${track.size} synced pulses at $bpm BPM)"
        }
    }

    fun applyClipOrOverlayProperty(
        clipId: Long?,
        itemId: Long?,
        scale: Float,
        posX: Float,
        posY: Float,
        rotationDeg: Float,
        opacity: Float,
        activeClipOffsetMs: Long,
    ) {
        viewModelScope.launch {
            val item = itemId?.let { id -> uiState.value.trackItems.firstOrNull { it.id == id } }
            if (item != null) {
                checkpointForUndo()
                projectRepository.updateOverlayTrackProperties(
                    projectId = projectId,
                    itemId = item.id,
                    posX = posX.coerceIn(0f, 1f),
                    posY = posY.coerceIn(0f, 1f),
                    scale = scale.coerceIn(0.25f, 3f),
                    rotationDegrees = rotationDeg,
                    opacity = opacity.coerceIn(0.05f, 1f),
                    blendMode = item.parsedBlendMode(),
                    startMs = item.startMs,
                    durationMs = item.durationMs,
                )
                importFeedbackFlow.value = "Layer property updated · ${(opacity * 100).toInt()}% opacity"
                return@launch
            }
            val clip = clipId?.let { id -> uiState.value.clips.firstOrNull { it.id == id } }
                ?: uiState.value.clips.firstOrNull()
                ?: return@launch
            checkpointForUndo()
            val offset = activeClipOffsetMs.coerceIn(0L, clip.durationMs.coerceAtLeast(1L))
            val updatedTrack = clip.parsedKeyframes().upsertAt(
                timeOffsetMs = offset,
                posX = posX.coerceIn(0f, 1f),
                posY = posY.coerceIn(0f, 1f),
                scale = scale.coerceIn(0.25f, 3f),
                rotationDeg = rotationDeg,
                opacity = opacity.coerceIn(0.05f, 1f),
                easing = com.example.data.model.KeyframeEasing.SMOOTH,
            )
            projectRepository.updateClipKeyframes(projectId, clip.id, updatedTrack)
            importFeedbackFlow.value = "Clip property updated · ${(opacity * 100).toInt()}% opacity"
        }
    }

    fun replaceClipWithUri(clipId: Long, uri: Uri) {
        viewModelScope.launch {
            isImportingFlow.value = true
            try {
                val imported = mediaImportManager.importUris(
                    projectId = projectId,
                    uris = listOf(uri),
                    defaultPhotoDurationMs = slideshowSettingsFlow.value.defaultSlideDurationMs,
                ).firstOrNull()
                if (imported != null) {
                    checkpointForUndo()
                    projectRepository.replaceClipMedia(projectId, clipId, imported)
                    importFeedbackFlow.value = "Clip replaced with ${imported.displayName}"
                } else {
                    importFeedbackFlow.value = "Could not load replacement media"
                }
            } finally {
                isImportingFlow.value = false
            }
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    class Factory(
        private val appContext: android.content.Context,
        private val projectId: Long,
        private val projectRepository: ProjectRepository,
        private val mediaImportManager: MediaImportManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProjectWorkspaceViewModel(appContext, projectId, projectRepository, mediaImportManager) as T
        }
    }
}
