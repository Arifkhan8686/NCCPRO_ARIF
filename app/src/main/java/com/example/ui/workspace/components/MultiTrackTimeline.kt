package com.example.ui.workspace.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FilterBAndW
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.TimeFormatter
import com.example.data.local.MediaClipEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.TrackType
import com.example.data.model.TransitionType
import com.example.media.PlaybackSnapshot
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
import com.example.ui.theme.StatusTeal
import com.example.ui.theme.StatusViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.workspace.TimelineEditState
import com.example.ui.workspace.TimelineSelection
import kotlin.math.roundToInt

private val TRACK_LABEL_WIDTH = 70.dp
private val CAPCUT_TIMELINE_BG = Color(0xFF0A0C12)
private val CAPCUT_LEFT_COL_BG = Color(0xFF0E1118)
private val CAPCUT_SOUND_BAR_BG = Color(0xFF15252B)
private val CAPCUT_SOUND_ACCENT = Color(0xFF1FD1C5)

@Composable
fun MultiTrackTimelineSection(
    clips: List<MediaClipEntity>,
    trackItems: List<TimelineTrackItemEntity>,
    playback: PlaybackSnapshot,
    timelineState: TimelineEditState,
    onSeek: (Long) -> Unit,
    onSelectMainClip: (Long) -> Unit,
    onSelectTrackItem: (Long) -> Unit,
    onMoveMainClip: (Int, Int) -> Unit,
    onTrimMainClip: (Long, Long, Long) -> Unit,
    onMoveTrackItem: (Long, Long, Long) -> Unit,
    onTrimTrackItem: (Long, Long, Long) -> Unit,
    onOpenTransitionSheet: (MediaClipEntity) -> Unit,
    onSplit: () -> Unit,
    onOpenTrimSheet: () -> Unit,
    onOpenCropSheet: () -> Unit,
    onOpenAdjustSheet: () -> Unit,
    onOpenTransformSheet: () -> Unit,
    onOpenSpeedSheet: () -> Unit,
    onToggleReverse: () -> Unit,
    onCaptureFreezeFrame: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleMagnetic: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onPinchZoom: (Float) -> Unit,
    onQuickAddMedia: () -> Unit,
    onAddOverlay: () -> Unit,
    onAddText: () -> Unit,
    onAddSticker: () -> Unit,
    onAddAudio: () -> Unit,
    onOpenAudioMixSheet: () -> Unit,
    onOpenVoiceRecorder: () -> Unit,
    onOpenSoundEffects: () -> Unit,
    onExtractAudio: () -> Unit,
    onOpenCaptions: () -> Unit,
    onEditSelectedLayer: () -> Unit,
    onOpenFiltersSheet: () -> Unit,
    onOpenEffectsSheet: () -> Unit,
    onOpenCutoutSheet: () -> Unit = {},
    onOpenCartoonStudio: () -> Unit = {},
    onOpenThreeDStudio: () -> Unit = {},
    onOpenAiTools: () -> Unit,
    onOpenOverlayStudio: () -> Unit = {},
    onOpenMaskSheet: () -> Unit = {},
    onOpenKeyframeSheet: () -> Unit = {},
    onOpenRemoveBgSheet: () -> Unit = {},
    onToggleQuickKeyframe: () -> Unit = {},
    projectThumbnailUri: String? = null,
    isClipAudioMuted: Boolean = false,
    onToggleMuteClipAudio: () -> Unit = {},
    onOpenCoverPicker: () -> Unit = {},
    showAllSecondaryTracks: Boolean = false,
    onToggleShowAllSecondaryTracks: () -> Unit = {},
    useCapCutReferenceHeader: Boolean = true,
    showLegacyActionBar: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val dpPerSec = timelineState.zoomDpPerSecond
    val pxPerSec = with(density) { dpPerSec.dp.toPx() }
    val pxPerMs = pxPerSec / 1000f

    val totalTimelineMs = maxOf(playback.totalDurationMs + 3_000L, 12_000L) + 4_000L
    val canvasWidthDp = ((totalTimelineMs / 1000f) * dpPerSec).dp.coerceAtLeast(380.dp)
    val playheadOffsetDp = ((playback.positionMs / 1000f) * dpPerSec).dp

    val overlays = remember(trackItems) { trackItems.filter { it.trackType == TrackType.OVERLAY.id } }
    val texts = remember(trackItems) { trackItems.filter { it.trackType == TrackType.TEXT.id } }
    val stickers = remember(trackItems) { trackItems.filter { it.trackType == TrackType.STICKER.id } }
    val audios = remember(trackItems) { trackItems.filter { it.trackType == TrackType.AUDIO.id } }
    val hasActiveFx = remember(clips) { clips.any { it.effectId != "none" || it.filterId != "none" } }
    val showExtraRows = showAllSecondaryTracks || stickers.isNotEmpty() || hasActiveFx
    val playheadHeightDp = if (showExtraRows) 292.dp else 222.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Compact CapCut Timecode & Timeline Utility Strip
        if (useCapCutReferenceHeader) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.testTag("timeline_timecode_ratio"),
                ) {
                    Text(
                        text = TimeFormatter.formatDuration(playback.positionMs),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = "/ ${TimeFormatter.formatDuration(playback.totalDurationMs)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF7D88A1),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Surface(
                        onClick = onToggleQuickKeyframe,
                        enabled = clips.isNotEmpty() || trackItems.isNotEmpty(),
                        shape = RoundedCornerShape(7.dp),
                        color = Color(0xFF151926),
                        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("timeline_quick_keyframe_button"),
                    ) {
                        Text(
                            text = "+◆",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ProGold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        onClick = onToggleMagnetic,
                        shape = RoundedCornerShape(7.dp),
                        color = if (timelineState.magneticSnapEnabled) ProGoldContainer else Color(0xFF151926),
                        border = BorderStroke(
                            1.dp,
                            if (timelineState.magneticSnapEnabled) ProGold.copy(alpha = 0.65f) else Color(0xFF232A3C),
                        ),
                        modifier = Modifier.testTag("timeline_magnetic_toggle"),
                    ) {
                        Text(
                            text = "MAG",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (timelineState.magneticSnapEnabled) ProGold else TextMuted,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        onClick = onToggleShowAllSecondaryTracks,
                        shape = RoundedCornerShape(7.dp),
                        color = if (showExtraRows) ElectricBlueContainer else Color(0xFF151926),
                        border = BorderStroke(
                            1.dp,
                            if (showExtraRows) ElectricCyan.copy(alpha = 0.65f) else Color(0xFF232A3C),
                        ),
                        modifier = Modifier.testTag("timeline_layers_toggle"),
                    ) {
                        Text(
                            text = if (showExtraRows) "FX ✓" else "FX",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (showExtraRows) ElectricCyan else TextSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        )
                    }
                    IconButton(
                        onClick = onZoomOut,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("timeline_zoom_out"),
                    ) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out timeline", tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = onZoomIn,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("timeline_zoom_in"),
                    ) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in timeline", tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        } else {
            // Legacy Timeline Utility Bar
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, NavyBorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onUndo,
                            enabled = timelineState.canUndo,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("timeline_undo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo",
                                tint = if (timelineState.canUndo) TextPrimary else TextMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = onRedo,
                            enabled = timelineState.canRedo,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("timeline_redo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = "Redo",
                                tint = if (timelineState.canRedo) TextPrimary else TextMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (timelineState.magneticSnapEnabled) ProGoldContainer else NavySurface,
                            border = BorderStroke(
                                1.dp,
                                if (timelineState.magneticSnapEnabled) ProGold.copy(alpha = 0.7f) else NavyBorderSubtle,
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onToggleMagnetic)
                                .testTag("timeline_magnetic_toggle"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = "Magnetic timeline",
                                    tint = if (timelineState.magneticSnapEnabled) ProGold else TextMuted,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "MAG",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (timelineState.magneticSnapEnabled) ProGold else TextMuted,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Surface(
                            onClick = onToggleQuickKeyframe,
                            enabled = clips.isNotEmpty() || trackItems.isNotEmpty(),
                            shape = RoundedCornerShape(8.dp),
                            color = ElectricBlueContainer,
                            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.7f)),
                            modifier = Modifier.testTag("timeline_quick_keyframe_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = "+◆",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ProGold,
                                )
                                Text(
                                    text = "KF",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        IconButton(
                            onClick = onZoomOut,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("timeline_zoom_out"),
                        ) {
                            Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out timeline", tint = TextSecondary, modifier = Modifier.size(19.dp))
                        }
                        Text(
                            text = "${((dpPerSec / 56f) * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlueBright,
                        )
                        IconButton(
                            onClick = onZoomIn,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("timeline_zoom_in"),
                        ) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in timeline", tint = TextSecondary, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }

        // CapCut Dark Multi-Track Scrollable Timeline Canvas
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CAPCUT_TIMELINE_BG,
            border = BorderStroke(1.dp, Color(0xFF1A1F2E)),
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom != 1f) {
                            onPinchZoom(zoom)
                        }
                    }
                }
                .testTag("multi_track_timeline_surface"),
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                // Sticky CapCut Left Action Column: Mute clip audio + Cover + Track headers
                Column(
                    modifier = Modifier
                        .width(TRACK_LABEL_WIDTH)
                        .background(CAPCUT_LEFT_COL_BG)
                        .padding(bottom = 8.dp),
                ) {
                    // Ruler corner spacer
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("TRACK", fontSize = 7.sp, color = Color(0xFF66718B), fontWeight = FontWeight.Bold)
                    }

                    // CapCut Left Action Cell aligned with V1 Filmstrip: Mute clip audio + Cover
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .border(0.5.dp, Color(0xFF1A1F2E))
                            .padding(horizontal = 3.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Mute clip audio control
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (isClipAudioMuted) StatusCrimson.copy(alpha = 0.16f) else Color(0xFF151924))
                                .clickable(onClick = onToggleMuteClipAudio)
                                .padding(horizontal = 1.dp, vertical = 2.dp)
                                .testTag("timeline_mute_clip_audio_btn"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (isClipAudioMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Mute clip audio",
                                tint = if (isClipAudioMuted) StatusCrimson else Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Mute\naudio",
                                fontSize = 7.sp,
                                lineHeight = 8.sp,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Medium,
                                color = if (isClipAudioMuted) StatusCrimson else Color(0xFFC0C9DF),
                                maxLines = 2,
                            )
                        }

                        // Cover thumbnail / picker control
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFF171C29))
                                .border(1.dp, Color(0xFF2B354D), RoundedCornerShape(7.dp))
                                .clickable(onClick = onOpenCoverPicker)
                                .testTag("timeline_cover_btn"),
                            contentAlignment = Alignment.Center,
                        ) {
                            val coverUri = projectThumbnailUri ?: clips.firstOrNull()?.uri
                            if (!coverUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = Uri.parse(coverUri),
                                    contentDescription = "Video Cover",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.38f)),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Image,
                                    contentDescription = "Cover",
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Text(
                                text = "Cover",
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 3.dp),
                            )
                        }
                    }

                    // Left Track Icon 1: Overlay
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .border(0.5.dp, Color(0xFF1A1F2E))
                            .clickable(onClick = onAddOverlay)
                            .testTag("timeline_track_icon_overlay"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = "Overlay track",
                                tint = ElectricCyan,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Overlay",
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF9AA5BE),
                            )
                        }
                    }

                    // Left Track Icon 2: Audio
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .border(0.5.dp, Color(0xFF1A1F2E))
                            .clickable(onClick = onAddAudio)
                            .testTag("timeline_track_icon_audio"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = "Audio track",
                                tint = CAPCUT_SOUND_ACCENT,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Audio",
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF9AA5BE),
                            )
                        }
                    }

                    // Left Track Icon 3: Subtitle / Text
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .border(0.5.dp, Color(0xFF1A1F2E))
                            .clickable(onClick = onOpenCaptions)
                            .testTag("timeline_track_icon_subtitle"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.ClosedCaption,
                                contentDescription = "Subtitle track",
                                tint = ProGold,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Subtitle",
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF9AA5BE),
                            )
                        }
                    }

                    if (showExtraRows) {
                        TrackHeaderCell("STK", StatusTeal, 36.dp)
                        TrackHeaderCell("FX", Color(0xFFFF6B9E), 34.dp)
                    }
                }

                // Horizontally Scrollable Ruler + Tracks + Playhead Overlay
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(scrollState)
                        .padding(bottom = 10.dp),
                ) {
                    Column(modifier = Modifier.width(canvasWidthDp)) {
                        // Interactive Timecode Ruler
                        TimelineRuler(
                            totalDurationMs = totalTimelineMs,
                            dpPerSecond = dpPerSec,
                            onSeek = onSeek,
                        )

                        // Track 1: Main Video Filmstrip Track with Clips, 3s Locked Outro & + Button
                        MainVideoTrackRow(
                            clips = clips,
                            dpPerSecond = dpPerSec,
                            pxPerMs = pxPerMs,
                            selection = timelineState.selection,
                            onSelectClip = onSelectMainClip,
                            onMoveClip = onMoveMainClip,
                            onTrimClip = onTrimMainClip,
                            onTransitionClick = onOpenTransitionSheet,
                            onQuickAddMedia = onQuickAddMedia,
                        )

                        // Track 2: Overlay Track (with trim handles & 6.0S duration badges)
                        SecondaryTrackRow(
                            items = overlays,
                            trackType = TrackType.OVERLAY,
                            accentColor = ElectricCyan,
                            rowHeight = 40.dp,
                            dpPerSecond = dpPerSec,
                            pxPerMs = pxPerMs,
                            selection = timelineState.selection,
                            onSelect = onSelectTrackItem,
                            onMove = onMoveTrackItem,
                            onTrim = onTrimTrackItem,
                            onQuickAdd = onAddOverlay,
                        )

                        // Track 3: Audio Waveform / + Add audio Track
                        SecondaryTrackRow(
                            items = audios,
                            trackType = TrackType.AUDIO,
                            accentColor = CAPCUT_SOUND_ACCENT,
                            rowHeight = 44.dp,
                            dpPerSecond = dpPerSec,
                            pxPerMs = pxPerMs,
                            selection = timelineState.selection,
                            onSelect = onSelectTrackItem,
                            onMove = onMoveTrackItem,
                            onTrim = onTrimTrackItem,
                            onQuickAdd = onAddAudio,
                            showWaveform = true,
                        )

                        // Track 4: Subtitle & Text Track (+ Add Subtitle)
                        SecondaryTrackRow(
                            items = texts,
                            trackType = TrackType.TEXT,
                            accentColor = ProGold,
                            rowHeight = 40.dp,
                            dpPerSecond = dpPerSec,
                            pxPerMs = pxPerMs,
                            selection = timelineState.selection,
                            onSelect = onSelectTrackItem,
                            onMove = onMoveTrackItem,
                            onTrim = onTrimTrackItem,
                            onQuickAdd = onOpenCaptions,
                        )

                        if (showExtraRows) {
                            // Track 5: Sticker Track
                            SecondaryTrackRow(
                                items = stickers,
                                trackType = TrackType.STICKER,
                                accentColor = StatusTeal,
                                rowHeight = 36.dp,
                                dpPerSecond = dpPerSec,
                                pxPerMs = pxPerMs,
                                selection = timelineState.selection,
                                onSelect = onSelectTrackItem,
                                onMove = onMoveTrackItem,
                                onTrim = onTrimTrackItem,
                                onQuickAdd = onAddSticker,
                            )

                            // Track 6: Effects & Filters Track
                            EffectsTrackRow(
                                clips = clips,
                                dpPerSecond = dpPerSec,
                                onOpenEffects = onOpenEffectsSheet,
                                onOpenFilters = onOpenFiltersSheet,
                            )
                        }
                    }

                    // Gold Magnetic Snap Guide Line
                    timelineState.snapGuideMs?.let { snapMs ->
                        val snapX = ((snapMs / 1000f) * dpPerSec).dp
                        Box(
                            modifier = Modifier
                                .offset(x = snapX)
                                .width(2.dp)
                                .height(playheadHeightDp)
                                .background(ProGold.copy(alpha = 0.85f))
                        )
                    }

                    // Crisp White Vertical Playhead Scrubber Indicator
                    Box(
                        modifier = Modifier
                            .offset(x = playheadOffsetDp - 1.dp)
                            .width(2.dp)
                            .height(playheadHeightDp)
                            .background(Color.White),
                    )
                    Box(
                        modifier = Modifier
                            .offset(x = playheadOffsetDp - 5.dp, y = 2.dp)
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White),
                    )
                }
            }
        }

        // Pro Contextual Timeline Editing Toolbar (shown only if legacy bar enabled)
        if (showLegacyActionBar) {
        val selectedMainClip = (timelineState.selection as? TimelineSelection.MainClip)?.let { sel ->
            clips.firstOrNull { it.id == sel.clipId }
        }
        val selectedIndex = selectedMainClip?.let { sel -> clips.indexOfFirst { it.id == sel.id } } ?: -1

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            item(key = "act_overlay_studio") {
                TimelineActionChip(
                    label = "Overlay",
                    icon = Icons.Rounded.Layers,
                    tint = ElectricCyan,
                    enabled = true,
                    onClick = onOpenOverlayStudio,
                    testTag = "timeline_action_overlay_studio",
                )
            }
            item(key = "act_mask") {
                TimelineActionChip(
                    label = "Mask",
                    icon = Icons.Rounded.FilterBAndW,
                    tint = ProGold,
                    enabled = clips.isNotEmpty() || overlays.isNotEmpty(),
                    onClick = onOpenMaskSheet,
                    testTag = "timeline_action_mask",
                )
            }
            item(key = "act_keyframes") {
                TimelineActionChip(
                    label = "Keyframes",
                    icon = Icons.Rounded.Diamond,
                    tint = ProGold,
                    enabled = clips.isNotEmpty() || trackItems.isNotEmpty(),
                    onClick = onOpenKeyframeSheet,
                    testTag = "timeline_action_keyframes",
                )
            }
            item(key = "act_remove_bg") {
                TimelineActionChip(
                    label = "Remove BG",
                    icon = Icons.Rounded.PersonRemove,
                    tint = ElectricCyan,
                    enabled = clips.isNotEmpty() || overlays.isNotEmpty(),
                    onClick = onOpenRemoveBgSheet,
                    testTag = "timeline_action_remove_bg",
                )
            }
            item(key = "act_split") {
                TimelineActionChip(
                    label = "Split",
                    icon = Icons.Rounded.ContentCut,
                    tint = ElectricBlueBright,
                    enabled = clips.isNotEmpty() || timelineState.selection != TimelineSelection.None,
                    onClick = onSplit,
                    testTag = "timeline_action_split",
                )
            }
            item(key = "act_trim") {
                TimelineActionChip(
                    label = "Trim",
                    icon = Icons.Rounded.Tune,
                    tint = ProGold,
                    enabled = selectedMainClip != null || clips.isNotEmpty(),
                    onClick = onOpenTrimSheet,
                    testTag = "timeline_action_trim",
                )
            }
            item(key = "act_crop") {
                TimelineActionChip(
                    label = "Crop",
                    icon = Icons.Rounded.Crop,
                    tint = ElectricCyan,
                    enabled = selectedMainClip != null || clips.isNotEmpty(),
                    onClick = onOpenCropSheet,
                    testTag = "timeline_action_crop",
                )
            }
            item(key = "act_adjust") {
                TimelineActionChip(
                    label = "Adjust",
                    icon = Icons.Rounded.Tune,
                    tint = ProGold,
                    enabled = selectedMainClip != null || clips.isNotEmpty(),
                    onClick = onOpenAdjustSheet,
                    testTag = "timeline_action_adjust",
                )
            }
            item(key = "act_filters") {
                TimelineActionChip(
                    label = "Filters",
                    icon = Icons.Rounded.ColorLens,
                    tint = ElectricCyan,
                    enabled = selectedMainClip != null || clips.isNotEmpty(),
                    onClick = onOpenFiltersSheet,
                    testTag = "timeline_action_filters",
                )
            }
            item(key = "act_effects") {
                TimelineActionChip(
                    label = "Effects",
                    icon = Icons.Rounded.AutoAwesome,
                    tint = StatusViolet,
                    enabled = selectedMainClip != null || clips.isNotEmpty(),
                    onClick = onOpenEffectsSheet,
                    testTag = "timeline_action_effects",
                )
            }
            item(key = "act_cutout") {
                TimelineActionChip(
                    label = "Cutout",
                    icon = Icons.Rounded.AutoFixHigh,
                    tint = ElectricCyan,
                    enabled = true,
                    onClick = onOpenCutoutSheet,
                    testTag = "timeline_action_cutout",
                )
            }
            item(key = "act_cartoon") {
                TimelineActionChip(
                    label = "Cartoon",
                    icon = Icons.Rounded.Face,
                    tint = ProGold,
                    enabled = true,
                    onClick = onOpenCartoonStudio,
                    testTag = "timeline_action_cartoon",
                )
            }
            item(key = "act_threed") {
                TimelineActionChip(
                    label = "3D Studio",
                    icon = androidx.compose.material.icons.Icons.Rounded.ViewInAr,
                    tint = ElectricCyan,
                    enabled = true,
                    onClick = onOpenThreeDStudio,
                    testTag = "timeline_action_threed",
                )
            }
            item(key = "act_ai_tools") {
                TimelineActionChip(
                    label = "AI Tools",
                    icon = Icons.Rounded.AutoAwesome,
                    tint = ProGold,
                    enabled = true,
                    onClick = onOpenAiTools,
                    testTag = "timeline_action_ai_tools",
                )
            }
            item(key = "act_transform") {
                TimelineActionChip(
                    label = "Transform",
                    icon = Icons.Rounded.Rotate90DegreesCw,
                    tint = ElectricBlueBright,
                    enabled = selectedMainClip != null || clips.isNotEmpty(),
                    onClick = onOpenTransformSheet,
                    testTag = "timeline_action_transform",
                )
            }
            item(key = "act_speed") {
                TimelineActionChip(
                    label = "Speed",
                    icon = Icons.Rounded.Speed,
                    tint = ElectricCyan,
                    enabled = selectedMainClip != null || clips.isNotEmpty(),
                    onClick = onOpenSpeedSheet,
                    testTag = "timeline_action_speed",
                )
            }
            item(key = "act_reverse") {
                TimelineActionChip(
                    label = "Reverse",
                    icon = Icons.Rounded.FastRewind,
                    tint = ProGold,
                    enabled = selectedMainClip != null || clips.isNotEmpty(),
                    onClick = onToggleReverse,
                    testTag = "timeline_action_reverse",
                )
            }
            item(key = "act_freeze") {
                TimelineActionChip(
                    label = "Freeze",
                    icon = Icons.Rounded.AcUnit,
                    tint = StatusTeal,
                    enabled = clips.isNotEmpty(),
                    onClick = onCaptureFreezeFrame,
                    testTag = "timeline_action_freeze",
                )
            }
            if (selectedIndex > 0) {
                item(key = "act_move_left") {
                    TimelineActionChip(
                        label = "Move Left",
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        tint = TextPrimary,
                        enabled = true,
                        onClick = { onMoveMainClip(selectedIndex, selectedIndex - 1) },
                        testTag = "timeline_action_move_left",
                    )
                }
            }
            if (selectedIndex in 0 until clips.lastIndex) {
                item(key = "act_move_right") {
                    TimelineActionChip(
                        label = "Move Right",
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        tint = TextPrimary,
                        enabled = true,
                        onClick = { onMoveMainClip(selectedIndex, selectedIndex + 1) },
                        testTag = "timeline_action_move_right",
                    )
                }
            }
            if (selectedMainClip != null && selectedIndex > 0) {
                item(key = "act_transition") {
                    TimelineActionChip(
                        label = "Transition",
                        icon = Icons.Rounded.AutoAwesomeMotion,
                        tint = ProGold,
                        enabled = true,
                        onClick = { onOpenTransitionSheet(selectedMainClip) },
                        testTag = "timeline_action_transition",
                    )
                }
            }
            item(key = "act_duplicate") {
                TimelineActionChip(
                    label = "Duplicate",
                    icon = Icons.Rounded.ContentCopy,
                    tint = TextPrimary,
                    enabled = timelineState.selection != TimelineSelection.None,
                    onClick = onDuplicate,
                    testTag = "timeline_action_duplicate",
                )
            }
            item(key = "act_delete") {
                TimelineActionChip(
                    label = "Delete",
                    icon = Icons.Rounded.DeleteOutline,
                    tint = StatusCrimson,
                    enabled = timelineState.selection != TimelineSelection.None,
                    onClick = onDelete,
                    testTag = "timeline_action_delete",
                )
            }
            val selectedLayer = (timelineState.selection as? TimelineSelection.TrackItem)?.let { sel ->
                trackItems.firstOrNull { it.id == sel.itemId }
            }
            if (selectedLayer != null && (
                    selectedLayer.isCartoonLayer ||
                        selectedLayer.isThreeDLayer ||
                        selectedLayer.trackType == TrackType.TEXT.id ||
                        selectedLayer.trackType == TrackType.STICKER.id ||
                        selectedLayer.trackType == TrackType.OVERLAY.id
                    )
            ) {
                item(key = "act_edit_layer_style") {
                    TimelineActionChip(
                        label = when {
                            selectedLayer.isThreeDLayer -> "Edit 3D"
                            selectedLayer.isCartoonLayer -> "Edit Cartoon"
                            selectedLayer.trackType == TrackType.TEXT.id -> "Edit Text"
                            selectedLayer.trackType == TrackType.STICKER.id -> "Edit Sticker"
                            selectedLayer.isReelCutout -> "Edit Cutout"
                            else -> "Edit Overlay"
                        },
                        icon = Icons.Rounded.Edit,
                        tint = if (selectedLayer.trackType == TrackType.OVERLAY.id || selectedLayer.isThreeDLayer) ElectricCyan else ProGold,
                        enabled = true,
                        onClick = onEditSelectedLayer,
                        testTag = "timeline_action_edit_layer",
                    )
                }
            }
            item(key = "act_add_text") {
                TimelineActionChip(
                    label = "+ Text",
                    icon = Icons.Rounded.TextFields,
                    tint = ProGold,
                    enabled = true,
                    onClick = onAddText,
                    testTag = "timeline_action_add_text",
                )
            }
            item(key = "act_captions") {
                TimelineActionChip(
                    label = "Captions",
                    icon = Icons.Rounded.ClosedCaption,
                    tint = ElectricCyan,
                    enabled = true,
                    onClick = onOpenCaptions,
                    testTag = "timeline_action_captions",
                )
            }
            item(key = "act_add_sticker") {
                TimelineActionChip(
                    label = "+ Sticker",
                    icon = Icons.Rounded.EmojiEmotions,
                    tint = StatusTeal,
                    enabled = true,
                    onClick = onAddSticker,
                    testTag = "timeline_action_add_sticker",
                )
            }
            item(key = "act_add_overlay") {
                TimelineActionChip(
                    label = "+ Overlay",
                    icon = Icons.Rounded.Layers,
                    tint = ElectricCyan,
                    enabled = true,
                    onClick = onAddOverlay,
                    testTag = "timeline_action_add_overlay",
                )
            }
            item(key = "act_add_audio") {
                TimelineActionChip(
                    label = "+ Audio",
                    icon = Icons.Rounded.MusicNote,
                    tint = StatusViolet,
                    enabled = true,
                    onClick = onAddAudio,
                    testTag = "timeline_action_add_audio",
                )
            }
            item(key = "act_audio_mix") {
                val hasAudioTarget = clips.isNotEmpty() || audios.isNotEmpty()
                TimelineActionChip(
                    label = "Audio Mix",
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    tint = StatusViolet,
                    enabled = hasAudioTarget,
                    onClick = onOpenAudioMixSheet,
                    testTag = "timeline_action_audio_mix",
                )
            }
            item(key = "act_voice_rec") {
                TimelineActionChip(
                    label = "Voice",
                    icon = Icons.Rounded.Mic,
                    tint = StatusCrimson,
                    enabled = true,
                    onClick = onOpenVoiceRecorder,
                    testTag = "timeline_action_voice",
                )
            }
            item(key = "act_sfx") {
                TimelineActionChip(
                    label = "SFX",
                    icon = Icons.Rounded.GraphicEq,
                    tint = ElectricCyan,
                    enabled = true,
                    onClick = onOpenSoundEffects,
                    testTag = "timeline_action_sfx",
                )
            }
            item(key = "act_extract_audio") {
                TimelineActionChip(
                    label = "Extract Audio",
                    icon = Icons.Rounded.AudioFile,
                    tint = ProGold,
                    enabled = clips.isNotEmpty(),
                    onClick = onExtractAudio,
                    testTag = "timeline_action_extract_audio",
                )
            }
        }
        }
    }
}

@Composable
private fun EffectsTrackRow(
    clips: List<MediaClipEntity>,
    dpPerSecond: Float,
    onOpenEffects: () -> Unit,
    onOpenFilters: () -> Unit,
) {
    val fxAccent = Color(0xFFFF6B9E)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(NavyVoid.copy(alpha = 0.55f))
            .border(0.5.dp, NavyBorderSubtle)
            .testTag("timeline_effects_track_row"),
        contentAlignment = Alignment.CenterStart,
    ) {
        val styledClips = clips.filter { it.effectId != "none" || it.filterId != "none" }
        if (styledClips.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = fxAccent.copy(alpha = 0.14f),
                border = BorderStroke(0.8.dp, fxAccent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .clickable(onClick = onOpenEffects),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = fxAccent, modifier = Modifier.size(12.dp))
                    Text("+ Add FX / Filter", fontSize = 10.sp, color = TextPrimary, maxLines = 1)
                }
            }
        } else {
            var cursorMs = 0L
            clips.forEach { clip ->
                val startDp = ((cursorMs / 1000f) * dpPerSecond).dp
                val widthDp = ((clip.durationMs / 1000f) * dpPerSecond).dp.coerceAtLeast(42.dp)
                val hasFx = clip.effectId != "none"
                val hasFilter = clip.filterId != "none"
                if (hasFx || hasFilter) {
                    val label = buildString {
                        if (hasFx) append("FX: ${clip.effectId.replace("_", " ")}")
                        if (hasFx && hasFilter) append(" · ")
                        if (hasFilter) append(clip.filterId.replace("_", " "))
                    }
                    Surface(
                        onClick = { if (hasFx) onOpenEffects() else onOpenFilters() },
                        shape = RoundedCornerShape(7.dp),
                        color = fxAccent.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, fxAccent.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .offset(x = startDp)
                            .width(widthDp - 2.dp)
                            .height(24.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = label,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                cursorMs += clip.durationMs
            }
        }
    }
}

@Composable
private fun TrackHeaderCell(label: String, color: Color, height: Dp, statusTag: String? = null) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .border(0.5.dp, NavyBorderSubtle),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = color.copy(alpha = 0.16f),
            ) {
                Text(
                    text = label,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
            if (statusTag != null) {
                Text(
                    text = statusTag,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = ProGold,
                )
            }
        }
    }
}

@Composable
private fun TimelineRuler(
    totalDurationMs: Long,
    dpPerSecond: Float,
    onSeek: (Long) -> Unit,
) {
    val density = LocalDensity.current
    val pxPerSec = with(density) { dpPerSecond.dp.toPx() }
    val stepSeconds = when {
        dpPerSecond >= 110f -> 1
        dpPerSecond >= 50f -> 2
        else -> 5
    }
    val totalSeconds = (totalDurationMs / 1000L).toInt().coerceAtLeast(10)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .background(CAPCUT_LEFT_COL_BG)
            .pointerInput(pxPerSec) {
                detectTapGestures { offset ->
                    val ms = ((offset.x / pxPerSec) * 1000f).toLong().coerceAtLeast(0L)
                    onSeek(ms)
                }
            }
            .pointerInput(pxPerSec) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val ms = ((change.position.x / pxPerSec) * 1000f).toLong().coerceAtLeast(0L)
                    onSeek(ms)
                }
            }
            .testTag("timeline_ruler"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (sec in 0..totalSeconds) {
                val x = sec * pxPerSec
                val isMajor = sec % stepSeconds == 0
                drawLine(
                    color = if (isMajor) TextSecondary else NavyBorder,
                    start = Offset(x, if (isMajor) size.height * 0.42f else size.height * 0.68f),
                    end = Offset(x, size.height),
                    strokeWidth = if (isMajor) 2f else 1f,
                )
            }
        }
        for (sec in 0..totalSeconds step stepSeconds) {
            Text(
                text = TimeFormatter.formatDuration(sec * 1000L),
                fontSize = 9.sp,
                color = TextMuted,
                modifier = Modifier.offset(x = (sec * dpPerSecond + 3f).dp, y = 2.dp),
            )
        }
    }
}

@Composable
private fun MainVideoTrackRow(
    clips: List<MediaClipEntity>,
    dpPerSecond: Float,
    pxPerMs: Float,
    selection: TimelineSelection,
    onSelectClip: (Long) -> Unit,
    onMoveClip: (Int, Int) -> Unit,
    onTrimClip: (Long, Long, Long) -> Unit,
    onTransitionClick: (MediaClipEntity) -> Unit,
    onQuickAddMedia: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .background(CAPCUT_TIMELINE_BG)
            .border(0.5.dp, Color(0xFF1A1F2E)),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (clips.isEmpty()) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White,
                    modifier = Modifier
                        .size(width = 36.dp, height = 36.dp)
                        .clickable(onClick = onQuickAddMedia)
                        .testTag("timeline_v1_add_clip"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add clip", tint = Color(0xFF0A0C12), modifier = Modifier.size(22.dp))
                    }
                }
                Text(
                    text = "Tap + to add video or photo clip",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF8C97B0),
                    modifier = Modifier.clickable(onClick = onQuickAddMedia),
                )
            }
        } else {
            var cursorMs = 0L
            clips.forEachIndexed { index, clip ->
                val clipStartDp = ((cursorMs / 1000f) * dpPerSecond).dp
                val clipWidthDp = ((clip.durationMs / 1000f) * dpPerSecond).dp.coerceAtLeast(44.dp)
                val isSelected = selection is TimelineSelection.MainClip && selection.clipId == clip.id
                val hasCrop = clip.cropLeft > 0.01f || clip.cropTop > 0.01f || clip.cropRight < 0.99f || clip.cropBottom < 0.99f
                val filmstripFrames = (clipWidthDp.value / 48f).toInt().coerceIn(1, 10)

                var dragReorderDeltaPx by remember(clip.id) { mutableFloatStateOf(0f) }

                Box(
                    modifier = Modifier
                        .offset(x = clipStartDp)
                        .width(clipWidthDp)
                        .height(58.dp)
                        .padding(horizontal = 1.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF141822))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) Color.White else Color(0xFF2D374E),
                            shape = RoundedCornerShape(8.dp),
                        )
                        .clickable { onSelectClip(clip.id) }
                        .pointerInput(clip.id, index, clips.size) {
                            detectDragGestures(
                                onDragEnd = {
                                    if (dragReorderDeltaPx > 60f && index < clips.lastIndex) {
                                        onMoveClip(index, index + 1)
                                    } else if (dragReorderDeltaPx < -60f && index > 0) {
                                        onMoveClip(index, index - 1)
                                    }
                                    dragReorderDeltaPx = 0f
                                },
                                onDragCancel = { dragReorderDeltaPx = 0f },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragReorderDeltaPx += dragAmount.x
                                },
                            )
                        }
                        .testTag("timeline_clip_${clip.id}"),
                ) {
                    // Multi-frame CapCut Filmstrip Thumbnails
                    Row(modifier = Modifier.fillMaxSize()) {
                        repeat(filmstripFrames) { frameIdx ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .border(0.5.dp, Color.Black.copy(alpha = 0.28f)),
                            ) {
                                AsyncImage(
                                    model = Uri.parse(clip.uri),
                                    contentDescription = if (frameIdx == 0) clip.displayName else null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.24f)),
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = clip.displayName,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (hasCrop) {
                            Text("CROP", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = ElectricCyan)
                        }
                        if (clip.hasSpeedCurve) {
                            Text("CURVE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = ElectricCyan)
                        } else if (kotlin.math.abs(clip.speed - 1f) > 0.04f) {
                            Text("${"%.1f".format(clip.speed)}x", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = ProGold)
                        }
                        if (clip.isReversed) {
                            Text("REV", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = StatusCrimson)
                        }
                        if (clip.isMuted) {
                            Text("MUTE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                        }
                        if (clip.filterId != "none") {
                            Text("FLT", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = ElectricCyan)
                        }
                        if (clip.effectId != "none") {
                            Text("FX", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = StatusViolet)
                        }
                        if (clip.hasMask) {
                            Text("MASK", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = ProGold)
                        }
                        if (clip.hasRemoveBg) {
                            Text("BG", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = ElectricCyan)
                        }
                    }

                    // Golden diamond markers for V1 clip keyframes
                    val clipKfTrack = remember(clip.id, clip.keyframesData) { clip.parsedKeyframes() }
                    if (!clipKfTrack.isEmpty) {
                        val safeClipDur = clip.durationMs.coerceAtLeast(1L).toFloat()
                        clipKfTrack.sortedKeyframes.forEach { kf ->
                            val frac = (kf.timeOffsetMs.toFloat() / safeClipDur).coerceIn(0.03f, 0.96f)
                            Text(
                                text = "◆",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = ProGold,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .offset(x = (clipWidthDp * frac) - 4.dp, y = (-2).dp),
                            )
                        }
                    }

                    Text(
                        text = TimeFormatter.formatDuration(clip.durationMs),
                        fontSize = 9.sp,
                        color = ProGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )

                    // Draggable Left & Right Trim Handles when Selected
                    if (isSelected) {
                        var leftAccumPx by remember(clip.id, clip.trimStartMs) { mutableFloatStateOf(0f) }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(14.dp)
                                .fillMaxHeight()
                                .background(ProGold)
                                .pointerInput(clip.id, clip.trimStartMs, clip.effectiveTrimEndMs, pxPerMs) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            val deltaMs = (leftAccumPx / pxPerMs).toLong()
                                            if (deltaMs != 0L) {
                                                onTrimClip(clip.id, clip.trimStartMs + deltaMs, clip.effectiveTrimEndMs)
                                            }
                                            leftAccumPx = 0f
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            leftAccumPx += dragAmount
                                        },
                                    )
                                }
                                .testTag("trim_handle_left_${clip.id}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(18.dp)
                                    .background(NavyVoid)
                            )
                        }

                        var rightAccumPx by remember(clip.id, clip.effectiveTrimEndMs) { mutableFloatStateOf(0f) }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(14.dp)
                                .fillMaxHeight()
                                .background(ProGold)
                                .pointerInput(clip.id, clip.trimStartMs, clip.effectiveTrimEndMs, pxPerMs) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            val deltaMs = (rightAccumPx / pxPerMs).toLong()
                                            if (deltaMs != 0L) {
                                                onTrimClip(clip.id, clip.trimStartMs, clip.effectiveTrimEndMs + deltaMs)
                                            }
                                            rightAccumPx = 0f
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            rightAccumPx += dragAmount
                                        },
                                    )
                                }
                                .testTag("trim_handle_right_${clip.id}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(18.dp)
                                    .background(NavyVoid)
                            )
                        }
                    }
                }

                // Transition Connector Badge between adjacent clips
                if (index > 0) {
                    val trans = TransitionType.fromId(clip.transitionType)
                    val hasTransition = trans != TransitionType.NONE
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (hasTransition) ProGold else NavySurface,
                        border = BorderStroke(1.dp, if (hasTransition) Color.White else ElectricBlue),
                        modifier = Modifier
                            .offset(x = clipStartDp - 11.dp)
                            .size(22.dp)
                            .clickable { onTransitionClick(clip) }
                            .testTag("transition_badge_${clip.id}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (hasTransition) "✦" else "◇",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (hasTransition) NavyVoid else TextPrimary,
                            )
                        }
                    }
                }

                cursorMs += clip.durationMs
            }

            // Mandatory Locked 3s Branded Outro End-Cap Clip ("+ Add Ending · NCC PRO · ARIF SKP")
            val outroStartDp = ((cursorMs / 1000f) * dpPerSecond).dp + 2.dp
            val outroWidthDp = (3.0f * dpPerSecond).dp.coerceIn(88.dp, 140.dp)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF141824),
                border = BorderStroke(1.dp, ProGold.copy(alpha = 0.65f)),
                modifier = Modifier
                    .offset(x = outroStartDp)
                    .width(outroWidthDp)
                    .height(58.dp)
                    .testTag("timeline_outro_3s_clip"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.Start,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Mandatory 3s outro",
                            tint = ProGold,
                            modifier = Modifier.size(10.dp),
                        )
                        Text(
                            text = "+ Add Ending",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ProGold,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = "NCC PRO · ARIF SKP 3.0S",
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFD2DBEE),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Signature CapCut Crisp White + Add Clip Button right next to the filmstrip
            val endOffsetDp = outroStartDp + outroWidthDp + 8.dp
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.White,
                modifier = Modifier
                    .offset(x = endOffsetDp)
                    .size(width = 34.dp, height = 34.dp)
                    .clickable(onClick = onQuickAddMedia)
                    .testTag("timeline_v1_add_clip"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add clip",
                        tint = Color(0xFF0A0C12),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SecondaryTrackRow(
    items: List<TimelineTrackItemEntity>,
    trackType: TrackType,
    accentColor: Color,
    rowHeight: Dp,
    dpPerSecond: Float,
    pxPerMs: Float,
    selection: TimelineSelection,
    onSelect: (Long) -> Unit,
    onMove: (Long, Long, Long) -> Unit,
    onTrim: (Long, Long, Long) -> Unit,
    onQuickAdd: () -> Unit,
    showWaveform: Boolean = false,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(rowHeight)
            .background(CAPCUT_TIMELINE_BG)
            .border(0.5.dp, Color(0xFF1A1F2E)),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (items.isEmpty()) {
            if (trackType == TrackType.AUDIO) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CAPCUT_SOUND_BAR_BG,
                    border = BorderStroke(1.dp, CAPCUT_SOUND_ACCENT.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .width(230.dp)
                        .height(rowHeight - 8.dp)
                        .clickable(onClick = onQuickAdd)
                        .testTag("timeline_sound_collection_row"),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Subtle CapCut waveform motif inside the Sound collection bar
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val bars = 36
                            val step = size.width / bars
                            for (i in 0 until bars) {
                                val amp = 0.18f + (((i * 29 + 11) % 58) / 100f)
                                val h = size.height * amp
                                drawLine(
                                    color = CAPCUT_SOUND_ACCENT.copy(alpha = 0.24f),
                                    start = Offset(i * step + 3f, (size.height - h) / 2f),
                                    end = Offset(i * step + 3f, (size.height + h) / 2f),
                                    strokeWidth = 2f,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = "Sound collection",
                                tint = CAPCUT_SOUND_ACCENT,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Sound collection",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "+ Add audio",
                                fontSize = 10.sp,
                                color = CAPCUT_SOUND_ACCENT,
                                maxLines = 1,
                            )
                        }
                    }
                }
            } else if (trackType == TrackType.OVERLAY) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = Color(0xFF121A26),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .width(180.dp)
                        .height(rowHeight - 8.dp)
                        .clickable(onClick = onQuickAdd)
                        .testTag("timeline_add_overlay_row"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(13.dp))
                        Text(
                            text = "+ Add Overlay",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ElectricCyan,
                            maxLines = 1,
                        )
                    }
                }
            } else if (trackType == TrackType.TEXT) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = Color(0xFF1A1812),
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .width(180.dp)
                        .height(rowHeight - 8.dp)
                        .clickable(onClick = onQuickAdd)
                        .testTag("timeline_add_subtitle_row"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.ClosedCaption, contentDescription = null, tint = ProGold, modifier = Modifier.size(13.dp))
                        Text(
                            text = "+ Add Subtitle",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ProGold,
                            maxLines = 1,
                        )
                    }
                }
            } else {
                Text(
                    text = "+ Tap to add ${trackType.label} layer",
                    fontSize = 10.sp,
                    color = TextMuted,
                    modifier = Modifier
                        .padding(start = 10.dp)
                        .clickable(onClick = onQuickAdd),
                )
            }
        } else {
            items.forEach { item ->
                val isSelected = selection is TimelineSelection.TrackItem && selection.itemId == item.id
                val baseX = ((item.startMs / 1000f) * dpPerSecond).dp
                val blockWidth = ((item.durationMs / 1000f) * dpPerSecond).dp.coerceAtLeast(48.dp)
                var dragOffsetPx by remember(item.id, item.startMs) { mutableFloatStateOf(0f) }

                Box(
                    modifier = Modifier
                        .offset(x = baseX)
                        .offset { IntOffset(dragOffsetPx.roundToInt(), 0) }
                        .width(blockWidth)
                        .height(rowHeight - 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = if (isSelected) 0.34f else 0.22f))
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) Color.White else accentColor.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(8.dp),
                        )
                        .clickable { onSelect(item.id) }
                        .pointerInput(item.id, item.startMs, item.durationMs, pxPerMs) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    val deltaMs = (dragOffsetPx / pxPerMs).toLong()
                                    dragOffsetPx = 0f
                                    if (deltaMs != 0L) {
                                        onMove(item.id, (item.startMs + deltaMs).coerceAtLeast(0L), item.durationMs)
                                    }
                                },
                                onDragCancel = { dragOffsetPx = 0f },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetPx += dragAmount
                                },
                            )
                        }
                        .testTag("track_item_${item.id}"),
                ) {
                    if (showWaveform) {
                        val realPeaks = remember(item.waveformPeaks) { item.parsedWaveform() }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val barCount = (size.width / 7f).toInt().coerceIn(8, 96)
                            val step = size.width / barCount
                            val volScale = if (item.isMuted) 0.2f else item.volume.coerceIn(0.2f, 1.5f)
                            for (i in 0 until barCount) {
                                val rawAmp = if (realPeaks.isNotEmpty()) {
                                    val pIdx = ((i.toFloat() / barCount) * realPeaks.size)
                                        .toInt().coerceIn(0, realPeaks.lastIndex)
                                    realPeaks[pIdx]
                                } else {
                                    0.25f + (((i * 37 + item.id.toInt() * 13) % 70) / 100f)
                                }
                                val posMs = ((i.toFloat() / barCount) * item.durationMs).toLong()
                                val env = com.example.media.audio.AudioWaveformExtractor.computeFadeEnvelope(
                                    offsetMs = posMs,
                                    durationMs = item.durationMs,
                                    fadeInMs = item.fadeInMs,
                                    fadeOutMs = item.fadeOutMs,
                                )
                                val amp = (rawAmp * volScale * env).coerceIn(0.08f, 0.96f)
                                val barH = size.height * amp
                                drawLine(
                                    color = if (item.isMuted) TextMuted.copy(alpha = 0.35f) else accentColor.copy(alpha = 0.65f),
                                    start = Offset(i * step + 3f, (size.height - barH) / 2f),
                                    end = Offset(i * step + 3f, (size.height + barH) / 2f),
                                    strokeWidth = 2.5f,
                                )
                            }
                            // Visual gold fade slope indicators
                            if (!item.isMuted && item.fadeInMs > 0L) {
                                val fadeInX = (size.width * (item.fadeInMs.toFloat() / item.durationMs.coerceAtLeast(1L))).coerceIn(4f, size.width * 0.5f)
                                drawLine(
                                    color = ProGold.copy(alpha = 0.85f),
                                    start = Offset(0f, size.height),
                                    end = Offset(fadeInX, 2f),
                                    strokeWidth = 2f,
                                )
                            }
                            if (!item.isMuted && item.fadeOutMs > 0L) {
                                val fadeOutX = size.width - (size.width * (item.fadeOutMs.toFloat() / item.durationMs.coerceAtLeast(1L))).coerceIn(4f, size.width * 0.5f)
                                drawLine(
                                    color = ProGold.copy(alpha = 0.85f),
                                    start = Offset(fadeOutX, 2f),
                                    end = Offset(size.width, size.height),
                                    strokeWidth = 2f,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = item.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (showWaveform && item.isMuted) TextMuted else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (trackType == TrackType.TEXT && item.isSubtitle) {
                            Text("SUB", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = ElectricCyan)
                        }
                        if (showWaveform && item.isMuted) {
                            Text("MUTE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = StatusCrimson)
                        } else if (showWaveform && item.noiseReductionLevel > 0.02f) {
                            Text("NR", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = StatusTeal)
                        }
                        if (showWaveform && !item.isMuted && kotlin.math.abs(item.volume - 1f) > 0.05f) {
                            Text("${(item.volume * 100).toInt()}%", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = ProGold)
                        }
                        if (item.hasMask) {
                            Text("MASK", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = ProGold)
                        }
                        if (item.hasRemoveBg) {
                            Text("BG", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = ElectricCyan)
                        }
                        Text(
                            text = "${"%.1f".format(item.durationMs / 1000f)}S",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }

                    // Golden diamond markers for secondary track item keyframes
                    val itemKfTrack = remember(item.id, item.keyframesData) { item.parsedKeyframes() }
                    if (!itemKfTrack.isEmpty) {
                        val safeItemDur = item.durationMs.coerceAtLeast(1L).toFloat()
                        itemKfTrack.sortedKeyframes.forEach { kf ->
                            val frac = (kf.timeOffsetMs.toFloat() / safeItemDur).coerceIn(0.04f, 0.95f)
                            Text(
                                text = "◆",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = ProGold,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .offset(x = (blockWidth * frac) - 4.dp, y = (-1).dp),
                            )
                        }
                    }

                    // Left & Right duration trim handles when selected
                    if (isSelected) {
                        var leftTrimAccumPx by remember(item.id, item.startMs) { mutableFloatStateOf(0f) }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(11.dp)
                                .height(rowHeight - 6.dp)
                                .testTag("track_trim_left_${item.id}")
                                .background(Color.White)
                                .pointerInput(item.id, item.startMs, item.durationMs, pxPerMs) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            val deltaMs = (leftTrimAccumPx / pxPerMs).toLong()
                                            leftTrimAccumPx = 0f
                                            if (deltaMs != 0L) {
                                                val newStart = (item.startMs + deltaMs).coerceAtLeast(0L)
                                                val newDur = (item.durationMs - (newStart - item.startMs)).coerceAtLeast(400L)
                                                onTrim(item.id, newStart, newDur)
                                            }
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            leftTrimAccumPx += dragAmount
                                        },
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(modifier = Modifier.width(2.dp).height(14.dp).background(Color(0xFF0A0C12)))
                        }

                        var trimAccumPx by remember(item.id, item.durationMs) { mutableFloatStateOf(0f) }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(11.dp)
                                .height(rowHeight - 6.dp)
                                .testTag("track_trim_right_${item.id}")
                                .background(Color.White)
                                .pointerInput(item.id, item.startMs, item.durationMs, pxPerMs) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            val deltaMs = (trimAccumPx / pxPerMs).toLong()
                                            trimAccumPx = 0f
                                            if (deltaMs != 0L) {
                                                onTrim(item.id, item.startMs, (item.durationMs + deltaMs).coerceAtLeast(400L))
                                            }
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            trimAccumPx += dragAmount
                                        },
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(modifier = Modifier.width(2.dp).height(14.dp).background(Color(0xFF0A0C12)))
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
    icon: ImageVector,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) NavyCard else NavySurface,
        border = BorderStroke(1.dp, if (enabled) NavyBorder else NavyBorderSubtle),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) tint else TextMuted,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) TextPrimary else TextMuted,
            )
        }
    }
}
