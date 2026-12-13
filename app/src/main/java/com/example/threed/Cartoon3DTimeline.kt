package com.example.threed

import androidx.compose.runtime.Composable
import com.example.data.local.TimelineTrackItemEntity

/**
 * PHASE 9 & 15: Modular 7-Track 3D Animation Timeline panel.
 */
@Composable
fun Cartoon3DTimeline(
    layers: List<ThreeDLayerSpec>,
    selectedLayer: ThreeDLayerSpec?,
    sceneConfig: ThreeDSceneConfig,
    audioItems: List<TimelineTrackItemEntity>,
    sceneDurationMs: Long,
    playheadMs: Long,
    isPlaying: Boolean,
    playbackSpeed: Float,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onSeek: (Long) -> Unit,
    onStepFrame: (Int) -> Unit,
    onCycleSpeed: (Float) -> Unit,
    onAddKeyframe: () -> Unit,
    onSelectLayer: (String) -> Unit,
    onDuplicateSelectedClip: () -> Unit,
    onUpdateClipTiming: (startMs: Long, durationMs: Long) -> Unit,
) {
    ThreeDTimelinePanel(
        layers = layers,
        selectedLayer = selectedLayer,
        sceneConfig = sceneConfig,
        audioItems = audioItems,
        sceneDurationMs = sceneDurationMs,
        playheadMs = playheadMs,
        isPlaying = isPlaying,
        playbackSpeed = playbackSpeed,
        onTogglePlay = onTogglePlay,
        onStop = onStop,
        onSeek = onSeek,
        onStepFrame = onStepFrame,
        onCycleSpeed = onCycleSpeed,
        onAddKeyframe = onAddKeyframe,
        onSelectLayer = onSelectLayer,
        onDuplicateSelectedClip = onDuplicateSelectedClip,
        onUpdateClipTiming = onUpdateClipTiming,
    )
}
