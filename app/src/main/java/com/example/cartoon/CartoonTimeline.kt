package com.example.cartoon

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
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
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class CartoonTimelineTrackLane(
    val id: String,
    val label: String,
    val accent: Color,
    val icon: ImageVector,
) {
    CHARACTER("character", "Character", Color(0xFF38BDF8), Icons.Rounded.Face),
    BACKGROUND("background", "Background", Color(0xFF34D399), Icons.Rounded.Landscape),
    PROPS("props", "Props", Color(0xFFF5C542), Icons.Rounded.Star),
    TEXT("text", "Text", Color(0xFFA78BFA), Icons.Rounded.TextFields),
    BUBBLE("bubble", "Bubble", Color(0xFFFB7185), Icons.Rounded.ChatBubbleOutline),
    AUDIO("audio", "Audio", Color(0xFF22D3EE), Icons.Rounded.GraphicEq);

    fun matches(layerType: CartoonLayerType): Boolean = when (this) {
        CHARACTER -> layerType == CartoonLayerType.CHARACTER
        BACKGROUND -> layerType == CartoonLayerType.BACKGROUND || layerType == CartoonLayerType.VIDEO
        PROPS -> layerType == CartoonLayerType.PROP
        TEXT -> layerType == CartoonLayerType.TEXT
        BUBBLE -> layerType == CartoonLayerType.SPEECH_BUBBLE
        AUDIO -> layerType == CartoonLayerType.AUDIO
    }
}

/**
 * PHASE 8: Professional Multi-Layer Cartoon Studio Timeline.
 *
 * Features:
 * - 6 dedicated tracks: Character, Background, Props, Text, Bubble, Audio
 * - Play/Pause, Prev/Next Frame stepping, timecode & frame counter, Zoom In/Out
 * - Interactive scrubbing ruler & live vertical playhead indicator across all tracks
 * - Keyframe diamond markers rendered directly on every clip
 * - Immediate layer selection syncing canvas preview & inspector
 * - Selected clip trim (Start/End), move, duplicate, and delete controls
 */
@Composable
fun CartoonTimeline(
    scene: CartoonSceneSpec,
    selectedLayerId: String?,
    audioTrackItems: List<TimelineTrackItemEntity>,
    playheadMs: Long,
    isPlaying: Boolean,
    timelineZoom: Float,
    fps: Int = 30,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onStepFrame: (Int) -> Unit,
    onZoomBy: (Float) -> Unit,
    onSelectLayer: (String) -> Unit,
    onRecordKeyframe: () -> Unit,
    onTrimStart: (String, Long) -> Unit,
    onTrimEnd: (String, Long) -> Unit,
    onMoveClip: (String, Long) -> Unit,
    onDuplicateClip: (String) -> Unit,
    onDeleteClip: (String) -> Unit,
    onSplitClip: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val durationMs = scene.durationMs.coerceAtLeast(1_000L)
    val selectedLayer = scene.layers.firstOrNull { it.layerId == selectedLayerId }
    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    // Scale pixels-per-second cleanly with zoom (0.6x .. 3.0x)
    val dpPerSecond = (56f * timelineZoom.coerceIn(0.6f, 3.0f)).dp
    val totalTrackWidthDp: Dp = (dpPerSecond * (durationMs / 1_000f)).coerceAtLeast(260.dp)
    val totalTrackWidthPx = with(density) { totalTrackWidthDp.toPx() }.coerceAtLeast(1f)
    val playheadFraction = (playheadMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val playheadXpx = playheadFraction * totalTrackWidthPx

    val currentFrame = ((playheadMs * fps.coerceIn(1, 60)) / 1_000L).toInt()
    val totalFrames = ((durationMs * fps.coerceIn(1, 60)) / 1_000L).toInt()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0E1119),
        border = BorderStroke(1.dp, Color(0xFF23293A)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cartoon_multilayer_timeline"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Transport + Frame Position + Zoom + Keyframe Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ElectricBlue)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("cartoon_timeline_play_pause"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause timeline" else "Play timeline",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }

                // Frame stepping controls (-1F / +1F)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onStepFrame(-1) },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("cartoon_timeline_prev_frame"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous frame",
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = { onStepFrame(+1) },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("cartoon_timeline_next_frame"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Next frame",
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // Timecode & Frame Position Readout
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${TimeFormatter.formatDuration(playheadMs)} / ${TimeFormatter.formatDuration(durationMs)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ElectricBlueBright,
                        maxLines = 1,
                    )
                    Text(
                        text = "F$currentFrame / F$totalFrames · ${fps}fps · ${"%.1f".format(timelineZoom)}x",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        modifier = Modifier.testTag("cartoon_timeline_frame_badge"),
                    )
                }

                // Zoom Out / Zoom In
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onZoomBy(-0.25f) },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("cartoon_timeline_zoom_out"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomOut,
                                contentDescription = "Zoom out timeline",
                                tint = TextSecondary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        IconButton(
                            onClick = { onZoomBy(+0.25f) },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("cartoon_timeline_zoom_in"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomIn,
                                contentDescription = "Zoom in timeline",
                                tint = ProGold,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }

                // Quick + Keyframe button
                if (selectedLayer != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ElectricBlueContainer,
                        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onRecordKeyframe)
                            .testTag("cartoon_timeline_add_kf"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Add keyframe",
                                tint = ProGold,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "KF",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = ProGold,
                            )
                        }
                    }
                }
            }

            // Multi-Track Grid: Fixed Track Headers (Left) + Horizontally Scrollable Ruler & Clips (Right)
            Row(modifier = Modifier.fillMaxWidth()) {
                // Left Track Labels Column
                Column(
                    modifier = Modifier.width(82.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Header spacer matching ruler height
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = "TRACKS",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextMuted,
                        )
                    }
                    CartoonTimelineTrackLane.entries.forEach { lane ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = NavyCard,
                            border = BorderStroke(1.dp, NavyBorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .testTag("cartoon_track_header_${lane.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = lane.icon,
                                    contentDescription = lane.label,
                                    tint = lane.accent,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = lane.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Right Scrollable Ruler + 6 Track Lanes + Current-Time Playhead Indicator
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(scrollState),
                ) {
                    Box(modifier = Modifier.width(totalTrackWidthDp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            // Interactive Scrubbing Time Ruler
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(NavyDeep)
                                    .pointerInput(durationMs, totalTrackWidthPx) {
                                        detectTapGestures { offset ->
                                            val frac = (offset.x / totalTrackWidthPx).coerceIn(0f, 1f)
                                            onSeekTo((frac * durationMs).roundToLong())
                                        }
                                    }
                                    .pointerInput(durationMs, totalTrackWidthPx) {
                                        detectHorizontalDragGestures { change, _ ->
                                            change.consume()
                                            val frac = (change.position.x / totalTrackWidthPx).coerceIn(0f, 1f)
                                            onSeekTo((frac * durationMs).roundToLong())
                                        }
                                    }
                                    .testTag("cartoon_timeline_ruler"),
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val secCount = (durationMs / 1_000L).toInt().coerceAtLeast(1)
                                    for (s in 0..secCount) {
                                        val x = (s * 1_000f / durationMs.toFloat()) * size.width
                                        drawLine(
                                            color = Color(0xFF475569),
                                            start = Offset(x, size.height * 0.35f),
                                            end = Offset(x, size.height),
                                            strokeWidth = 2f,
                                        )
                                        val halfX = ((s + 0.5f) * 1_000f / durationMs.toFloat()) * size.width
                                        if (halfX < size.width) {
                                            drawLine(
                                                color = Color(0xFF334155),
                                                start = Offset(halfX, size.height * 0.65f),
                                                end = Offset(halfX, size.height),
                                                strokeWidth = 1.2f,
                                            )
                                        }
                                    }
                                }
                                // Second labels along ruler
                                val stepSec = if (timelineZoom < 0.9f) 2 else 1
                                val totalSec = (durationMs / 1_000L).toInt().coerceAtLeast(1)
                                for (s in 0..totalSec step stepSec) {
                                    val xPx = ((s * 1_000f / durationMs.toFloat()) * totalTrackWidthPx).roundToInt()
                                    Text(
                                        text = "${s}s",
                                        fontSize = 9.sp,
                                        color = TextMuted,
                                        modifier = Modifier
                                            .offset { IntOffset((xPx + 4).coerceAtMost((totalTrackWidthPx - 24f).roundToInt().coerceAtLeast(0)), 2) },
                                    )
                                }
                            }

                            // 6 Track Lanes
                            CartoonTimelineTrackLane.entries.forEach { lane ->
                                val laneLayers = scene.layers
                                    .filter { lane.matches(it.layerType) }
                                    .sortedBy { it.startMs }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(NavyDeep.copy(alpha = 0.85f))
                                        .border(0.75.dp, NavyBorderSubtle.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                        .testTag("cartoon_track_lane_${lane.id}"),
                                ) {
                                    // Background lane displays active scene backdrop bar when no explicit BACKGROUND layer exists
                                    if (lane == CartoonTimelineTrackLane.BACKGROUND && laneLayers.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(2.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(lane.accent.copy(alpha = 0.22f))
                                                .border(1.dp, lane.accent.copy(alpha = 0.5f), RoundedCornerShape(5.dp)),
                                            contentAlignment = Alignment.CenterStart,
                                        ) {
                                            Text(
                                                text = "${scene.name} · ${scene.backgroundStyle.label}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 6.dp),
                                            )
                                        }
                                    }

                                    // Project AUD tracks rendered on Audio lane for lip-sync awareness
                                    if (lane == CartoonTimelineTrackLane.AUDIO) {
                                        audioTrackItems.forEach { aud ->
                                            val startFrac = (aud.startMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                            val durFrac = (aud.durationMs.toFloat() / durationMs.toFloat()).coerceIn(0.05f, 1f - startFrac)
                                            val leftPx = (startFrac * totalTrackWidthPx).roundToInt()
                                            val clipWidthDp = (totalTrackWidthDp * durFrac).coerceAtLeast(36.dp)
                                            Box(
                                                modifier = Modifier
                                                    .offset { IntOffset(leftPx, 0) }
                                                    .width(clipWidthDp)
                                                    .fillMaxHeight()
                                                    .padding(vertical = 2.dp, horizontal = 1.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(StatusEmerald.copy(alpha = 0.28f))
                                                    .border(1.dp, StatusEmerald.copy(alpha = 0.7f), RoundedCornerShape(5.dp)),
                                                contentAlignment = Alignment.CenterStart,
                                            ) {
                                                Text(
                                                    text = "♪ ${aud.label}",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 5.dp),
                                                )
                                            }
                                        }
                                    }

                                    // Cartoon layer clips + Keyframe Diamond Markers
                                    laneLayers.forEach { layer ->
                                        val startFrac = (layer.startMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 0.98f)
                                        val durFrac = (layer.durationMs.toFloat() / durationMs.toFloat()).coerceIn(0.06f, 1f - startFrac)
                                        val leftPx = (startFrac * totalTrackWidthPx).roundToInt()
                                        val clipWidthDp = (totalTrackWidthDp * durFrac).coerceAtLeast(42.dp)
                                        val isSelected = layer.layerId == selectedLayerId

                                        Box(
                                            modifier = Modifier
                                                .offset { IntOffset(leftPx, 0) }
                                                .width(clipWidthDp)
                                                .fillMaxHeight()
                                                .padding(vertical = 2.dp, horizontal = 1.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(
                                                    if (isSelected) lane.accent.copy(alpha = 0.42f)
                                                    else lane.accent.copy(alpha = if (layer.isVisible) 0.22f else 0.08f)
                                                )
                                                .border(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = if (isSelected) ProGold else lane.accent.copy(alpha = 0.65f),
                                                    shape = RoundedCornerShape(5.dp),
                                                )
                                                .clickable { onSelectLayer(layer.layerId) }
                                                .testTag("cartoon_timeline_clip_${layer.layerId}"),
                                        ) {
                                            Text(
                                                text = layer.label,
                                                fontSize = 10.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (layer.isVisible) TextPrimary else TextMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .align(Alignment.CenterStart)
                                                    .padding(horizontal = 6.dp),
                                            )

                                            // Keyframe diamond markers positioned accurately along the clip
                                            if (layer.motionKeyframes.isNotEmpty() || layer.expressionKeyframes.isNotEmpty()) {
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    val clipDur = layer.durationMs.coerceAtLeast(1L).toFloat()
                                                    layer.motionKeyframes.forEach { kf ->
                                                        val kx = ((kf.timeOffsetMs / clipDur).coerceIn(0f, 1f) * size.width)
                                                            .coerceIn(6f, (size.width - 6f).coerceAtLeast(6f))
                                                        val ky = size.height - 6f
                                                        val r = 4.5f
                                                        val diamond = Path().apply {
                                                            moveTo(kx, ky - r)
                                                            lineTo(kx + r, ky)
                                                            lineTo(kx, ky + r)
                                                            lineTo(kx - r, ky)
                                                            close()
                                                        }
                                                        drawPath(diamond, color = Color(0xFFF5C542))
                                                    }
                                                    layer.expressionKeyframes.forEach { ekf ->
                                                        val kx = ((ekf.timeOffsetMs / clipDur).coerceIn(0f, 1f) * size.width)
                                                            .coerceIn(6f, (size.width - 6f).coerceAtLeast(6f))
                                                        val ky = 6f
                                                        drawCircle(color = Color(0xFF38BDF8), radius = 3.5f, center = Offset(kx, ky))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Live Vertical Playhead Indicator Line spanning Ruler + All 6 Tracks
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(playheadXpx.roundToInt() - 1, 0) }
                                .width(2.dp)
                                .height(22.dp + (34.dp * CartoonTimelineTrackLane.entries.size))
                                .background(ProGold)
                                .testTag("cartoon_timeline_playhead_line"),
                        )
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(playheadXpx.roundToInt() - 5, 0) }
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(ProGold),
                        )
                    }
                }
            }

            // Selected Clip Split, Duplicate, Delete & Trimming Controls
            if (selectedLayer != null) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cartoon_timeline_actions_row"),
                ) {
                    item("split") {
                        TimelineActionChip("Split", ProGold, "cartoon_tl_split", Icons.Rounded.ContentCut) {
                            onSplitClip()
                        }
                    }
                    item("dup") {
                        TimelineActionChip("Duplicate", ElectricBlueBright, "cartoon_tl_duplicate", Icons.Rounded.ContentCopy) {
                            onDuplicateClip(selectedLayer.layerId)
                        }
                    }
                    item("del") {
                        TimelineActionChip("Delete", StatusCrimson, "cartoon_tl_delete", Icons.Rounded.DeleteOutline) {
                            onDeleteClip(selectedLayer.layerId)
                        }
                    }
                    item("info") {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NavyCard,
                            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = "${selectedLayer.label} · ${TimeFormatter.formatDuration(selectedLayer.startMs)}–${TimeFormatter.formatDuration(selectedLayer.endMs)}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = ProGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                    }
                    item("trim_start_minus") {
                        TimelineActionChip("In -0.5s", ElectricCyan, "cartoon_tl_trim_in_minus") {
                            onTrimStart(selectedLayer.layerId, -500L)
                        }
                    }
                    item("trim_start_plus") {
                        TimelineActionChip("In +0.5s", ElectricCyan, "cartoon_tl_trim_in_plus") {
                            onTrimStart(selectedLayer.layerId, +500L)
                        }
                    }
                    item("trim_end_minus") {
                        TimelineActionChip("Out -0.5s", ElectricBlueBright, "cartoon_tl_trim_out_minus") {
                            onTrimEnd(selectedLayer.layerId, -500L)
                        }
                    }
                    item("trim_end_plus") {
                        TimelineActionChip("Out +0.5s", ElectricBlueBright, "cartoon_tl_trim_out_plus") {
                            onTrimEnd(selectedLayer.layerId, +500L)
                        }
                    }
                    item("move_left") {
                        TimelineActionChip("Move ←", ProGold, "cartoon_tl_move_left") {
                            onMoveClip(selectedLayer.layerId, -500L)
                        }
                    }
                    item("move_right") {
                        TimelineActionChip("Move →", ProGold, "cartoon_tl_move_right") {
                            onMoveClip(selectedLayer.layerId, +500L)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineActionChip(
    label: String,
    accent: Color,
    tag: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(13.dp))
            }
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
        }
    }
}
