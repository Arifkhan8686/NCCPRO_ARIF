package com.example.threed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.TimeFormatter
import com.example.data.local.TimelineTrackItemEntity
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private val PLAYBACK_SPEEDS = listOf(0.25f, 0.5f, 1.0f, 1.5f, 2.0f)

/**
 * PHASE 9: Professional Multi-Track 3D Timeline.
 * - Transport: Play, Pause, Stop, Frame-by-Frame (-1F / +1F at 30fps), Playback Speed (0.25x–2x).
 * - Precision Scrubber, Zoom In / Zoom Out, + Keyframe, Jump Prev/Next Keyframe.
 * - 7 dedicated tracks synchronized with live playback time:
 *   1. Character  2. Object  3. Camera  4. Animation  5. Audio  6. Expression  7. Lighting
 * - Clip trimming (Start / End) and Clip Duplication for the selected 3D layer.
 */
@Composable
internal fun ThreeDTimelinePanel(
    layers: List<ThreeDLayerSpec>,
    selectedLayer: ThreeDLayerSpec?,
    sceneConfig: ThreeDSceneConfig,
    audioItems: List<TimelineTrackItemEntity>,
    sceneDurationMs: Long,
    playheadMs: Long,
    isPlaying: Boolean,
    playbackSpeed: Float,
    isLooping: Boolean = true,
    isReversed: Boolean = false,
    snapEnabled: Boolean = true,
    hiddenTracks: Set<String> = emptySet(),
    lockedTracks: Set<String> = emptySet(),
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onSeek: (Long) -> Unit,
    onStepFrame: (Int) -> Unit,
    onCycleSpeed: (Float) -> Unit,
    onToggleLoop: () -> Unit = {},
    onToggleReverse: () -> Unit = {},
    onToggleSnap: () -> Unit = {},
    onToggleTrackVisibility: (String) -> Unit = {},
    onToggleTrackLock: (String) -> Unit = {},
    onDragClipStart: (layerId: String, newStartMs: Long) -> Unit = { _, _ -> },
    onAddKeyframe: () -> Unit,
    onSelectLayer: (String) -> Unit,
    onDuplicateSelectedClip: () -> Unit,
    onUpdateClipTiming: (startMs: Long, durationMs: Long) -> Unit,
    externalZoom: Float? = null,
    onZoomChange: ((Float) -> Unit)? = null,
    onSplitSelectedClip: (() -> Unit)? = null,
    onDeleteSelectedClip: (() -> Unit)? = null,
    canDeleteSelectedClip: Boolean = false,
) {
    var localTimelineZoom by remember { mutableFloatStateOf(1.0f) }
    val timelineZoom = externalZoom ?: localTimelineZoom
    val setZoom: (Float) -> Unit = { z ->
        val clamped = z.coerceIn(0.5f, 4.0f)
        localTimelineZoom = clamped
        onZoomChange?.invoke(clamped)
    }
    var tracksExpanded by remember { mutableStateOf(true) }

    val safeDuration = sceneDurationMs.coerceAtLeast(1_000L)
    val frameIndex = (playheadMs / 33L).toInt()
    val speedLabel = if (playbackSpeed == 1.0f) "1x" else "${playbackSpeed}x"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 1. Transport Bar (Play/Pause, Stop, -1F, +1F, Speed, Zoom)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier
                    .size(44.dp)
                    .background(ElectricBlueContainer, CircleShape)
                    .testTag("threed_play_pause_button"),
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause 3D preview" else "Play 3D preview",
                    tint = ElectricBlueBright,
                )
            }

            IconButton(
                onClick = onStop,
                modifier = Modifier
                    .size(38.dp)
                    .background(NavySurface, CircleShape)
                    .testTag("threed_stop_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = "Stop and rewind to start",
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }

            IconButton(
                onClick = { onStepFrame(-1) },
                modifier = Modifier
                    .size(36.dp)
                    .background(NavySurface, CircleShape)
                    .testTag("threed_prev_frame_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous frame",
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp),
                )
            }

            IconButton(
                onClick = { onStepFrame(1) },
                modifier = Modifier
                    .size(36.dp)
                    .background(NavySurface, CircleShape)
                    .testTag("threed_next_frame_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next frame",
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp),
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Loop Toggle
            IconButton(
                onClick = onToggleLoop,
                modifier = Modifier
                    .size(32.dp)
                    .background(if (isLooping) ElectricBlueContainer else NavySurface, CircleShape)
                    .testTag("threed_loop_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Repeat,
                    contentDescription = if (isLooping) "Disable loop playback" else "Enable loop playback",
                    tint = if (isLooping) ProGold else TextMuted,
                    modifier = Modifier.size(16.dp),
                )
            }

            // Reverse Toggle
            IconButton(
                onClick = onToggleReverse,
                modifier = Modifier
                    .size(32.dp)
                    .background(if (isReversed) ElectricBlueContainer else NavySurface, CircleShape)
                    .testTag("threed_reverse_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FastRewind,
                    contentDescription = if (isReversed) "Forward playback" else "Reverse playback",
                    tint = if (isReversed) ElectricCyan else TextMuted,
                    modifier = Modifier.size(16.dp),
                )
            }

            // Timeline Snap Toggle
            IconButton(
                onClick = onToggleSnap,
                modifier = Modifier
                    .size(32.dp)
                    .background(if (snapEnabled) ElectricBlueContainer else NavySurface, CircleShape)
                    .testTag("threed_snap_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GridOn,
                    contentDescription = if (snapEnabled) "Disable timeline snap" else "Enable timeline snap",
                    tint = if (snapEnabled) ElectricCyan else TextMuted,
                    modifier = Modifier.size(15.dp),
                )
            }

            // Speed Cycle Button
            OutlinedButton(
                onClick = {
                    val idx = PLAYBACK_SPEEDS.indexOfFirst { kotlin.math.abs(it - playbackSpeed) < 0.05f }
                    val next = PLAYBACK_SPEEDS[((if (idx < 0) 2 else idx) + 1) % PLAYBACK_SPEEDS.size]
                    onCycleSpeed(next)
                },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                modifier = Modifier
                    .height(32.dp)
                    .testTag("threed_speed_button"),
            ) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text(speedLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ElectricCyan)
            }

            // Zoom Out / In
            IconButton(
                onClick = { setZoom(timelineZoom - 0.5f) },
                modifier = Modifier
                    .size(30.dp)
                    .testTag("threed_timeline_zoom_out"),
            ) {
                Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out timeline", tint = TextSecondary, modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = { setZoom(timelineZoom + 0.5f) },
                modifier = Modifier
                    .size(30.dp)
                    .testTag("threed_timeline_zoom_in"),
            ) {
                Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in timeline", tint = TextSecondary, modifier = Modifier.size(16.dp))
            }
        }

        // 2. Precision Scrubber + Timecode/Frame + Add KF
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${TimeFormatter.formatTimecodePrecise(playheadMs)} / ${TimeFormatter.formatDuration(safeDuration)} · F${frameIndex.toString().padStart(3, '0')}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${selectedLayer?.keyframes?.size ?: 0} KF · ${"%.1f".format(timelineZoom)}x",
                        fontSize = 11.sp,
                        color = ProGold,
                    )
                }
                Slider(
                    value = playheadMs.toFloat().coerceIn(0f, safeDuration.toFloat()),
                    onValueChange = { onSeek(it.roundToLong()) },
                    valueRange = 0f..safeDuration.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = ProGold,
                        activeTrackColor = ElectricBlue,
                        inactiveTrackColor = NavySurface,
                    ),
                    modifier = Modifier.testTag("threed_timeline_scrubber"),
                )
            }

            OutlinedButton(
                onClick = onAddKeyframe,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ProGold.copy(alpha = 0.75f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .height(42.dp)
                    .testTag("threed_add_keyframe_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("KF", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ProGold)
            }
        }

        // 3. Multi-Track Header + Locked 3s Outro Indicator + Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { tracksExpanded = !tracksExpanded },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "7-Track 3D Timeline (Char · Obj · Cam · Anim · Aud · Text/FX · Light)",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = ElectricCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = ProGold.copy(alpha = 0.14f),
                border = BorderStroke(0.8.dp, ProGold.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("threed_timeline_outro_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = ProGold,
                        modifier = Modifier.size(10.dp),
                    )
                    Text(
                        text = "+3s Outro",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProGold,
                    )
                }
            }
            Icon(
                imageVector = if (tracksExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (tracksExpanded) "Collapse timeline tracks" else "Expand timeline tracks",
                tint = TextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }

        // 4. Visual 7-Track Timeline Lanes
        if (tracksExpanded) {
            val trackWidthDp: Dp = (260f * timelineZoom).dp
            val playheadFraction = (playheadMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

            val charLayers = layers.filter {
                it.modelPreset == ThreeDModelPreset.CARTOON_CHARACTER ||
                    it.modelPreset == ThreeDModelPreset.CYBER_BOT ||
                    it.modelPreset == ThreeDModelPreset.STYLIZED_AVATAR
            }
            val objLayers = layers.filterNot { layer -> charLayers.any { it.layerId == layer.layerId } }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ThreeDCapCutCanvasBg,
                border = BorderStroke(1.dp, ThreeDCapCutBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("threed_multitrack_timeline"),
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    // Fixed Left Track Labels + Per-Track Visibility & Lock Toggles
                    val trackMeta = listOf(
                        "char" to "Char",
                        "object" to "Obj",
                        "camera" to "Cam",
                        "anim" to "Anim",
                        "audio" to "Aud",
                        "expr" to "Text/FX",
                        "light" to "Light",
                    )
                    Column(
                        modifier = Modifier
                            .width(86.dp)
                            .background(ThreeDCapCutCardBg)
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        trackMeta.forEach { (key, name) ->
                            val isHidden = key in hiddenTracks
                            val isLocked = key in lockedTracks
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp)
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = name,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isHidden) TextMuted else TextSecondary,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle $name track visibility",
                                    tint = if (isHidden) TextMuted else ElectricCyan,
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clickable { onToggleTrackVisibility(key) }
                                        .testTag("threed_track_vis_$key"),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = "Toggle $name track lock",
                                    tint = if (isLocked) ProGold else TextMuted,
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clickable { onToggleTrackLock(key) }
                                        .testTag("threed_track_lock_$key"),
                                )
                            }
                        }
                    }

                    // Scrollable Right Track Lanes + Playhead Overlay
                    val scrollState = rememberScrollState()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(scrollState)
                            .padding(vertical = 4.dp),
                    ) {
                        Column(
                            modifier = Modifier.width(trackWidthDp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            // Track 1: Character Clips (Draggable horizontally)
                            ClipTrackLane(
                                clips = charLayers,
                                selectedLayerId = selectedLayer?.layerId,
                                totalDurationMs = safeDuration,
                                laneWidth = trackWidthDp,
                                fillColor = ElectricBlue,
                                isTrackHidden = "char" in hiddenTracks,
                                isTrackLocked = "char" in lockedTracks,
                                onSelect = onSelectLayer,
                                onDragClipStart = onDragClipStart,
                            )
                            // Track 2: Object Clips (Draggable horizontally)
                            ClipTrackLane(
                                clips = objLayers,
                                selectedLayerId = selectedLayer?.layerId,
                                totalDurationMs = safeDuration,
                                laneWidth = trackWidthDp,
                                fillColor = Color(0xFF10B981),
                                isTrackHidden = "object" in hiddenTracks,
                                isTrackLocked = "object" in lockedTracks,
                                onSelect = onSelectLayer,
                                onDragClipStart = onDragClipStart,
                            )
                            // Track 3: Camera Track + Camera Keyframes
                            MarkerTrackLane(
                                label = sceneConfig.cameraMode.label,
                                markerTimesMs = sceneConfig.cameraKeyframes.map { it.timeMs },
                                totalDurationMs = safeDuration,
                                laneWidth = trackWidthDp,
                                barColor = Color(0xFF0EA5E9),
                                diamondColor = ProGold,
                                onJumpToTime = onSeek,
                            )
                            // Track 4: Animation Track + Transform/Action Keyframes
                            MarkerTrackLane(
                                label = selectedLayer?.actionAt(
                                    ((playheadMs - (selectedLayer.startMs)).coerceAtLeast(0L)),
                                )?.label ?: "Idle",
                                markerTimesMs = selectedLayer?.keyframes?.map { (selectedLayer.startMs + it.timeMs) } ?: emptyList(),
                                totalDurationMs = safeDuration,
                                laneWidth = trackWidthDp,
                                barColor = Color(0xFF8B5CF6),
                                diamondColor = ProGold,
                                onJumpToTime = onSeek,
                            )
                            // Track 5: Audio Track
                            AudioTrackLane(
                                audioItems = audioItems,
                                totalDurationMs = safeDuration,
                                laneWidth = trackWidthDp,
                            )
                            // Track 6: Expression Track + Expression Keyframes
                            MarkerTrackLane(
                                label = selectedLayer?.characterConfig?.expression?.label ?: "Neutral",
                                markerTimesMs = selectedLayer?.characterConfig?.expressionKeyframes?.map {
                                    (selectedLayer.startMs + it.timeMs)
                                } ?: emptyList(),
                                totalDurationMs = safeDuration,
                                laneWidth = trackWidthDp,
                                barColor = Color(0xFFEC4899),
                                diamondColor = ElectricCyan,
                                onJumpToTime = onSeek,
                            )
                            // Track 7: Lighting Track
                            val activeLights = buildList {
                                if (sceneConfig.lightingConfig.directionalEnabled) add("Dir")
                                if (sceneConfig.lightingConfig.pointLightEnabled) add("Pt")
                                if (sceneConfig.lightingConfig.spotLightEnabled) add("Spot")
                            }.joinToString("+").ifBlank { "Amb" }
                            MarkerTrackLane(
                                label = "${sceneConfig.lightingPreset.label} ($activeLights)",
                                markerTimesMs = emptyList(),
                                totalDurationMs = safeDuration,
                                laneWidth = trackWidthDp,
                                barColor = Color(0xFFD97706),
                                diamondColor = ProGold,
                                onJumpToTime = onSeek,
                            )
                        }

                        // Golden live Playhead Line across all 7 tracks
                        val playheadX = trackWidthDp * playheadFraction
                        Box(
                            modifier = Modifier
                                .offset(x = playheadX)
                                .width(2.dp)
                                .height((22 * 7 + 3 * 6).dp)
                                .background(ProGold),
                        )
                    }
                }
            }

            // 5. Selected Clip Trim (Start / End), Duplicate, and Keyframe Navigation
            if (selectedLayer != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Clip: ${selectedLayer.label} (${TimeFormatter.formatDuration(selectedLayer.startMs)}–${TimeFormatter.formatDuration(selectedLayer.endMs)})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ProGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val sorted = selectedLayer.keyframes.map { selectedLayer.startMs + it.timeMs }.sorted()
                                        val prev = sorted.lastOrNull { it < playheadMs - 40L }
                                        if (prev != null) onSeek(prev)
                                    },
                                    enabled = selectedLayer.keyframes.isNotEmpty(),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, NavyBorder),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .height(28.dp)
                                        .testTag("threed_prev_kf_button"),
                                ) {
                                    Text("< KF", fontSize = 10.sp, color = TextPrimary)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val sorted = selectedLayer.keyframes.map { selectedLayer.startMs + it.timeMs }.sorted()
                                        val next = sorted.firstOrNull { it > playheadMs + 40L }
                                        if (next != null) onSeek(next)
                                    },
                                    enabled = selectedLayer.keyframes.isNotEmpty(),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, NavyBorder),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .height(28.dp)
                                        .testTag("threed_next_kf_button"),
                                ) {
                                    Text("KF >", fontSize = 10.sp, color = TextPrimary)
                                }
                                if (onSplitSelectedClip != null) {
                                    OutlinedButton(
                                        onClick = onSplitSelectedClip,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        modifier = Modifier
                                            .height(28.dp)
                                            .testTag("threed_timeline_split_clip"),
                                    ) {
                                        Text("Split", fontSize = 10.sp, color = ElectricCyan)
                                    }
                                }
                                OutlinedButton(
                                    onClick = onDuplicateSelectedClip,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.7f)),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .height(28.dp)
                                        .testTag("threed_timeline_dup_clip"),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate clip", tint = ProGold, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Dup", fontSize = 10.sp, color = ProGold)
                                }
                                if (onDeleteSelectedClip != null) {
                                    OutlinedButton(
                                        onClick = onDeleteSelectedClip,
                                        enabled = canDeleteSelectedClip,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.7f)),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        modifier = Modifier
                                            .height(28.dp)
                                            .testTag("threed_timeline_delete_clip"),
                                    ) {
                                        Text("Del", fontSize = 10.sp, color = Color(0xFFEF4444))
                                    }
                                }
                            }
                        }

                        val maxStart = (selectedLayer.endMs - 500L).coerceAtLeast(0L)
                        ThreeDAxisSliderRow(
                            label = "Start",
                            value = selectedLayer.startMs / 1000f,
                            range = 0f..(maxStart.coerceAtLeast(100L) / 1000f),
                            tag = "threed_trim_start",
                            suffix = "s",
                        ) { newStartSec ->
                            val newStart = (newStartSec * 1000f).roundToLong().coerceIn(0L, maxStart)
                            val newDur = (selectedLayer.endMs - newStart).coerceAtLeast(500L)
                            onUpdateClipTiming(newStart, newDur)
                        }

                        val minEnd = (selectedLayer.startMs + 500L).coerceAtMost(safeDuration)
                        ThreeDAxisSliderRow(
                            label = "End",
                            value = selectedLayer.endMs.coerceAtMost(safeDuration) / 1000f,
                            range = (minEnd / 1000f)..(safeDuration / 1000f).coerceAtLeast(minEnd / 1000f + 0.1f),
                            tag = "threed_trim_end",
                            suffix = "s",
                        ) { newEndSec ->
                            val newEnd = (newEndSec * 1000f).roundToLong().coerceIn(minEnd, safeDuration)
                            val newDur = (newEnd - selectedLayer.startMs).coerceAtLeast(500L)
                            onUpdateClipTiming(selectedLayer.startMs, newDur)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipTrackLane(
    clips: List<ThreeDLayerSpec>,
    selectedLayerId: String?,
    totalDurationMs: Long,
    laneWidth: Dp,
    fillColor: Color,
    isTrackHidden: Boolean = false,
    isTrackLocked: Boolean = false,
    onSelect: (String) -> Unit,
    onDragClipStart: (layerId: String, newStartMs: Long) -> Unit = { _, _ -> },
) {
    val density = LocalDensity.current
    val laneWidthPx = with(density) { laneWidth.toPx() }.coerceAtLeast(1f)
    val laneAlpha = if (isTrackHidden) 0.30f else 1f
    Box(
        modifier = Modifier
            .width(laneWidth)
            .height(22.dp)
            .background(NavySurface.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
    ) {
        if (clips.isEmpty()) {
            Text(
                text = "—",
                fontSize = 10.sp,
                color = TextMuted,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp),
            )
        } else {
            clips.forEach { clip ->
                val startFrac = (clip.startMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 0.96f)
                val durFrac = (clip.durationMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0.06f, 1f - startFrac)
                val isSel = clip.layerId == selectedLayerId
                var accumulatedDragPx by remember(clip.layerId, clip.startMs) { mutableFloatStateOf(0f) }
                Box(
                    modifier = Modifier
                        .offset(x = laneWidth * startFrac)
                        .width((laneWidth * durFrac).coerceAtLeast(28.dp))
                        .fillMaxHeight()
                        .padding(vertical = 1.dp, horizontal = 1.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(fillColor.copy(alpha = (if (isSel) 0.85f else 0.42f) * laneAlpha))
                        .border(
                            width = if (isSel) 1.dp else 0.5.dp,
                            color = (if (isSel) ProGold else fillColor).copy(alpha = laneAlpha),
                            shape = RoundedCornerShape(4.dp),
                        )
                        .clickable { onSelect(clip.layerId) }
                        .pointerInput(clip.layerId, clip.startMs, isTrackLocked, clip.isLocked, laneWidthPx, totalDurationMs) {
                            if (!isTrackLocked && !clip.isLocked) {
                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        onSelect(clip.layerId)
                                        accumulatedDragPx = 0f
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        accumulatedDragPx += dragAmount
                                        val deltaMs = ((accumulatedDragPx / laneWidthPx) * totalDurationMs).roundToLong()
                                        val candidateStart = (clip.startMs + deltaMs).coerceAtLeast(0L)
                                        onDragClipStart(clip.layerId, candidateStart)
                                    },
                                )
                            }
                        }
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = if (clip.isLocked || isTrackLocked) "🔒 ${clip.label}" else clip.label,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = laneAlpha),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun MarkerTrackLane(
    label: String,
    markerTimesMs: List<Long>,
    totalDurationMs: Long,
    laneWidth: Dp,
    barColor: Color,
    diamondColor: Color,
    onJumpToTime: (Long) -> Unit,
) {
    Box(
        modifier = Modifier
            .width(laneWidth)
            .height(22.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(barColor.copy(alpha = 0.22f))
            .border(0.5.dp, barColor.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            color = TextPrimary.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(horizontal = 6.dp),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            markerTimesMs.forEach { tMs ->
                val x = ((tMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)) * size.width
                val cy = size.height * 0.5f
                val r = 5.dp.toPx()
                val path = Path().apply {
                    moveTo(x, cy - r)
                    lineTo(x + r, cy)
                    lineTo(x, cy + r)
                    lineTo(x - r, cy)
                    close()
                }
                drawPath(path, color = diamondColor)
                drawCircle(color = Color.White, radius = 1.5.dp.toPx(), center = Offset(x, cy))
            }
        }
        markerTimesMs.forEach { tMs ->
            val frac = (tMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 0.96f)
            Box(
                modifier = Modifier
                    .offset(x = (laneWidth * frac) - 8.dp)
                    .width(16.dp)
                    .fillMaxHeight()
                    .clickable { onJumpToTime(tMs) },
            )
        }
    }
}

@Composable
private fun AudioTrackLane(
    audioItems: List<TimelineTrackItemEntity>,
    totalDurationMs: Long,
    laneWidth: Dp,
) {
    Box(
        modifier = Modifier
            .width(laneWidth)
            .height(22.dp)
            .background(NavySurface.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
    ) {
        if (audioItems.isEmpty()) {
            Text(
                text = "No project audio (auto lip-sync ready)",
                fontSize = 9.sp,
                color = TextMuted,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(horizontal = 6.dp),
            )
        } else {
            audioItems.forEach { aud ->
                val startFrac = (aud.startMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 0.95f)
                val durFrac = (aud.durationMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0.08f, 1f - startFrac)
                val peaks = remember(aud.waveformPeaks) {
                    aud.waveformPeaks.split(',').mapNotNull { it.trim().toFloatOrNull()?.coerceIn(0.12f, 1f) }
                }
                Box(
                    modifier = Modifier
                        .offset(x = laneWidth * startFrac)
                        .width((laneWidth * durFrac).coerceAtLeast(32.dp))
                        .fillMaxHeight()
                        .padding(vertical = 1.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(ProGoldContainer.copy(alpha = 0.85f))
                        .border(0.5.dp, ProGold, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 2.dp)) {
                        val barCount = if (peaks.isNotEmpty()) peaks.size.coerceAtMost(32) else 18
                        val stepW = size.width / barCount.coerceAtLeast(1)
                        val cy = size.height * 0.5f
                        for (i in 0 until barCount) {
                            val amp = if (peaks.isNotEmpty()) {
                                peaks[(i * peaks.size / barCount).coerceIn(0, peaks.lastIndex)]
                            } else {
                                0.35f + 0.55f * kotlin.math.abs(kotlin.math.sin(i * 0.95f + aud.id))
                            }
                            val halfH = (size.height * 0.44f * amp).coerceAtLeast(2f)
                            val x = i * stepW + stepW * 0.5f
                            drawLine(
                                color = ProGold.copy(alpha = 0.55f),
                                start = Offset(x, cy - halfH),
                                end = Offset(x, cy + halfH),
                                strokeWidth = (stepW * 0.48f).coerceIn(1.5f, 3.5f),
                            )
                        }
                    }
                    Text(
                        text = aud.label.ifBlank { "Audio" },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }
}
