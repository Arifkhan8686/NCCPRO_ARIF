package com.example.ui.workspace.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.TimeFormatter
import com.example.data.local.MediaClipEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.KeyframeEasing
import com.example.data.model.LayerKeyframeTrack
import com.example.data.model.RemoveBgConfig
import com.example.data.model.RemoveBgMode
import com.example.data.model.RemoveBgReplaceMode
import com.example.data.model.TransformKeyframe
import com.example.media.cutout.ReelCutoutEngine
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Complete Diamond Keyframe Studio Sheet (◇) supporting:
 * Add / Delete Keyframe, Position, Scale, Rotation, Opacity, Volume, Mask, Color, Speed,
 * Zoom / Motion / Smooth presets, Ease In, Ease Out, Custom Easing, Interactive Custom Graph Editor,
 * Keyframe Copy & Paste, and live Keyframe Preview playback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyframeStudioSheet(
    targetName: String,
    layerDurationMs: Long,
    initialLocalOffsetMs: Long,
    initialTrack: LayerKeyframeTrack,
    basePosX: Float,
    basePosY: Float,
    baseScale: Float,
    baseRotationDeg: Float,
    baseOpacity: Float,
    onDismiss: () -> Unit,
    onSeekLocalOffset: (Long) -> Unit,
    onSaveKeyframes: (LayerKeyframeTrack) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        KeyframeStudioSheetContent(
            targetName = targetName,
            layerDurationMs = layerDurationMs,
            initialLocalOffsetMs = initialLocalOffsetMs,
            initialTrack = initialTrack,
            basePosX = basePosX,
            basePosY = basePosY,
            baseScale = baseScale,
            baseRotationDeg = baseRotationDeg,
            baseOpacity = baseOpacity,
            onSeekLocalOffset = onSeekLocalOffset,
            onSaveKeyframes = { updated ->
                onSaveKeyframes(updated)
                onDismiss()
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun KeyframeStudioSheetContent(
    targetName: String,
    layerDurationMs: Long,
    initialLocalOffsetMs: Long,
    initialTrack: LayerKeyframeTrack,
    basePosX: Float,
    basePosY: Float,
    baseScale: Float,
    baseRotationDeg: Float,
    baseOpacity: Float,
    onSeekLocalOffset: (Long) -> Unit,
    onSaveKeyframes: (LayerKeyframeTrack) -> Unit,
) {
    val safeDuration = layerDurationMs.coerceAtLeast(500L)
    var track by remember(initialTrack) { mutableStateOf(initialTrack) }
    var localOffsetMs by remember(initialLocalOffsetMs) {
        mutableLongStateOf(initialLocalOffsetMs.coerceIn(0L, safeDuration))
    }
    var selectedChannelTab by remember { mutableIntStateOf(0) } // 0 = Transform, 1 = Volume/Mask/Color/Speed
    var selectedEasing by remember { mutableStateOf(KeyframeEasing.SMOOTH) }
    var graphP1Y by remember { mutableFloatStateOf(0.20f) }
    var graphP2Y by remember { mutableFloatStateOf(0.85f) }
    var copiedKeyframe by remember { mutableStateOf<TransformKeyframe?>(null) }
    var isPreviewPlaying by remember { mutableStateOf(false) }

    LaunchedEffect(isPreviewPlaying) {
        if (!isPreviewPlaying) return@LaunchedEffect
        while (isPreviewPlaying) {
            delay(45L)
            val next = (localOffsetMs + 75L)
            localOffsetMs = if (next >= safeDuration) 0L else next
            onSeekLocalOffset(localOffsetMs)
        }
    }

    val evaluated = remember(track, localOffsetMs, basePosX, basePosY, baseScale, baseRotationDeg, baseOpacity) {
        track.evaluateAt(
            timeOffsetMs = localOffsetMs,
            fallbackPosX = basePosX,
            fallbackPosY = basePosY,
            fallbackScale = baseScale,
            fallbackRotationDeg = baseRotationDeg,
            fallbackOpacity = baseOpacity,
        )
    }

    val isOnKeyframe = track.hasKeyframeNear(localOffsetMs)
    val prevTime = track.previousKeyframeTime(localOffsetMs)
    val nextTime = track.nextKeyframeTime(localOffsetMs)

    fun upsertCurrent(
        posX: Float = evaluated.posX,
        posY: Float = evaluated.posY,
        scale: Float = evaluated.scale,
        rotationDeg: Float = evaluated.rotationDeg,
        opacity: Float = evaluated.opacity,
        volume: Float = evaluated.volume,
        maskScale: Float = evaluated.maskScale,
        colorIntensity: Float = evaluated.colorIntensity,
        speedFactor: Float = evaluated.speedFactor,
        easing: KeyframeEasing = selectedEasing,
        p1y: Float = graphP1Y,
        p2y: Float = graphP2Y,
    ) {
        track = track.upsertAt(
            timeOffsetMs = localOffsetMs,
            posX = posX,
            posY = posY,
            scale = scale,
            rotationDeg = rotationDeg,
            opacity = opacity,
            volume = volume,
            maskScale = maskScale,
            colorIntensity = colorIntensity,
            speedFactor = speedFactor,
            easing = easing,
            graphP1Y = p1y,
            graphP2Y = p2y,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("keyframe_studio_sheet"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.Diamond, contentDescription = null, tint = ProGold, modifier = Modifier.size(22.dp))
                Column {
                    Text("Keyframe Studio ◇", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        "$targetName · ${track.size} KF · ${TimeFormatter.formatTimecodePrecise(localOffsetMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = { isPreviewPlaying = !isPreviewPlaying },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isPreviewPlaying) ProGoldContainer else NavyCard,
                    border = BorderStroke(1.dp, if (isPreviewPlaying) ProGold else NavyBorder),
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("keyframe_preview_toggle"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Preview keyframes",
                            tint = if (isPreviewPlaying) ProGold else ElectricCyan,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (!track.isEmpty) {
                    Surface(
                        onClick = { track = LayerKeyframeTrack.EMPTY },
                        shape = RoundedCornerShape(10.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("keyframe_clear_all_button"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Clear", style = MaterialTheme.typography.labelMedium, color = StatusCrimson)
                        }
                    }
                }
            }
        }

        // Visual Keyframe Timeline Strip with Tappable Golden Diamonds
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavyDeep,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                val trackW = maxWidth
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(NavyBorder),
                )
                val playFrac = (localOffsetMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .offset(x = (trackW * playFrac) - 1.dp)
                        .width(2.dp)
                        .height(40.dp)
                        .background(ElectricBlueBright),
                )
                track.sortedKeyframes.forEachIndexed { idx, kf ->
                    val frac = (kf.timeOffsetMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                    val isNear = abs(kf.timeOffsetMs - localOffsetMs) <= 120L
                    Surface(
                        onClick = {
                            localOffsetMs = kf.timeOffsetMs
                            selectedEasing = kf.easing
                            graphP1Y = kf.graphP1Y
                            graphP2Y = kf.graphP2Y
                            onSeekLocalOffset(kf.timeOffsetMs)
                        },
                        shape = RoundedCornerShape(6.dp),
                        color = if (isNear) ProGold else ElectricBlueContainer,
                        border = BorderStroke(1.dp, if (isNear) Color.White else ProGold),
                        modifier = Modifier
                            .offset(x = (trackW * frac) - 12.dp)
                            .size(24.dp)
                            .testTag("keyframe_diamond_$idx"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "◆",
                                fontSize = 12.sp,
                                color = if (isNear) NavyVoid else ProGold,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // Playhead Scrubber
        ToolSliderRow(
            label = "Layer Time",
            valueText = "${TimeFormatter.formatTimecodePrecise(localOffsetMs)} / ${TimeFormatter.formatTimecodePrecise(safeDuration)}",
            value = localOffsetMs.toFloat(),
            valueRange = 0f..safeDuration.toFloat(),
            onValueChange = {
                val next = it.toLong().coerceIn(0L, safeDuration)
                localOffsetMs = next
                onSeekLocalOffset(next)
            },
            accent = ElectricBlueBright,
        )

        // Diamond Navigation, Add/Update, Delete, Copy, Paste
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedButton(
                onClick = {
                    if (prevTime != null) {
                        localOffsetMs = prevTime
                        onSeekLocalOffset(prevTime)
                    }
                },
                enabled = prevTime != null,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (prevTime != null) ElectricCyan else NavyBorderSubtle),
                modifier = Modifier
                    .weight(0.9f)
                    .height(46.dp)
                    .testTag("keyframe_prev_button"),
            ) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous keyframe", modifier = Modifier.size(16.dp))
                Text("Prev", fontSize = 11.sp)
            }

            Button(
                onClick = { upsertCurrent() },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isOnKeyframe) ProGold else ElectricBlue,
                    contentColor = if (isOnKeyframe) NavyVoid else Color.White,
                ),
                modifier = Modifier
                    .weight(1.3f)
                    .height(46.dp)
                    .testTag("keyframe_add_update_button"),
            ) {
                Text(
                    text = if (isOnKeyframe) "◆ Update" else "+◆ Add",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }

            Surface(
                onClick = {
                    if (isOnKeyframe) {
                        track = track.deleteNear(localOffsetMs)
                    }
                },
                enabled = isOnKeyframe,
                shape = RoundedCornerShape(10.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, if (isOnKeyframe) StatusCrimson else NavyBorderSubtle),
                modifier = Modifier
                    .size(46.dp)
                    .testTag("keyframe_delete_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete keyframe",
                        tint = if (isOnKeyframe) StatusCrimson else TextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    if (nextTime != null) {
                        localOffsetMs = nextTime
                        onSeekLocalOffset(nextTime)
                    }
                },
                enabled = nextTime != null,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (nextTime != null) ElectricCyan else NavyBorderSubtle),
                modifier = Modifier
                    .weight(0.9f)
                    .height(46.dp)
                    .testTag("keyframe_next_button"),
            ) {
                Text("Next", fontSize = 11.sp)
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next keyframe", modifier = Modifier.size(16.dp))
            }
        }

        // Copy / Paste & Quick Animation Presets
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OverlayQuickAddChip("Copy KF", Icons.Rounded.ContentCopy, ElectricCyan, "keyframe_copy_btn") {
                copiedKeyframe = track.findNear(localOffsetMs) ?: TransformKeyframe(
                    timeOffsetMs = localOffsetMs,
                    posX = evaluated.posX,
                    posY = evaluated.posY,
                    scale = evaluated.scale,
                    rotationDeg = evaluated.rotationDeg,
                    opacity = evaluated.opacity,
                    volume = evaluated.volume,
                    maskScale = evaluated.maskScale,
                    colorIntensity = evaluated.colorIntensity,
                    speedFactor = evaluated.speedFactor,
                    easing = selectedEasing,
                    graphP1Y = graphP1Y,
                    graphP2Y = graphP2Y,
                )
            }
            OverlayQuickAddChip("Paste KF", Icons.Rounded.ContentPaste, if (copiedKeyframe != null) ProGold else TextMuted, "keyframe_paste_btn") {
                copiedKeyframe?.let { c ->
                    upsertCurrent(
                        posX = c.posX,
                        posY = c.posY,
                        scale = c.scale,
                        rotationDeg = c.rotationDeg,
                        opacity = c.opacity,
                        volume = c.volume,
                        maskScale = c.maskScale,
                        colorIntensity = c.colorIntensity,
                        speedFactor = c.speedFactor,
                        easing = c.easing,
                        p1y = c.graphP1Y,
                        p2y = c.graphP2Y,
                    )
                }
            }
            KeyframePresetChip("Zoom Anim", "kf_preset_zoom") {
                track = LayerKeyframeTrack.EMPTY
                    .upsertAt(0L, 0.5f, 0.5f, 1.0f, 0f, 1f, easing = KeyframeEasing.SMOOTH)
                    .upsertAt(safeDuration, 0.5f, 0.5f, 1.32f, 0f, 1f, easing = KeyframeEasing.SMOOTH)
            }
            KeyframePresetChip("Motion Pan", "kf_preset_motion") {
                track = LayerKeyframeTrack.EMPTY
                    .upsertAt(0L, 0.42f, 0.5f, 1.15f, 0f, 1f, easing = KeyframeEasing.EASE_OUT)
                    .upsertAt(safeDuration, 0.58f, 0.5f, 1.15f, 0f, 1f, easing = KeyframeEasing.EASE_IN)
            }
            KeyframePresetChip("Opacity Fade", "kf_preset_fade") {
                track = LayerKeyframeTrack.EMPTY
                    .upsertAt(0L, 0.5f, 0.5f, 1.0f, 0f, 0.05f, easing = KeyframeEasing.SMOOTH)
                    .upsertAt((safeDuration * 0.25f).toLong(), 0.5f, 0.5f, 1.0f, 0f, 1.0f, easing = KeyframeEasing.SMOOTH)
                    .upsertAt(safeDuration, 0.5f, 0.5f, 1.0f, 0f, 0.05f, easing = KeyframeEasing.SMOOTH)
            }
        }

        // Easing & Custom Graph Editor
        Text("Easing Curve & Graph Editor", style = MaterialTheme.typography.labelMedium, color = TextMuted)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            KeyframeEasing.entries.forEach { ease ->
                val selected = selectedEasing == ease
                Surface(
                    onClick = {
                        selectedEasing = ease
                        upsertCurrent(easing = ease)
                    },
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) ProGoldContainer else NavyCard,
                    border = BorderStroke(1.dp, if (selected) ProGold else NavyBorder),
                    modifier = Modifier.testTag("keyframe_easing_${ease.id}"),
                ) {
                    Text(
                        text = ease.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) ProGold else TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }
        }

        // Visual Easing Curve Graph Preview Canvas
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavyDeep,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .testTag("keyframe_graph_editor_canvas"),
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                // Subtle grid
                drawLine(Color(0xFF25324D), Offset(0f, size.height), Offset(size.width, size.height), 1f)
                drawLine(Color(0xFF25324D), Offset(0f, 0f), Offset(0f, size.height), 1f)
                drawLine(Color(0xFF1A253B), Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), 1f)

                val curvePath = Path()
                val steps = 36
                for (i in 0..steps) {
                    val t = i / steps.toFloat()
                    val yVal = selectedEasing.evaluate(t, graphP1Y, graphP2Y)
                    val px = t * size.width
                    val py = size.height * (1f - yVal)
                    if (i == 0) curvePath.moveTo(px, py) else curvePath.lineTo(px, py)
                }
                drawPath(curvePath, color = ElectricCyan, style = Stroke(width = 3.dp.toPx()))
                drawCircle(ProGold, radius = 4.dp.toPx(), center = Offset(size.width * 0.30f, size.height * (1f - graphP1Y)))
                drawCircle(ProGold, radius = 4.dp.toPx(), center = Offset(size.width * 0.70f, size.height * (1f - graphP2Y)))
            }
        }

        if (selectedEasing == KeyframeEasing.CUSTOM_BEZIER) {
            ToolSliderRow(
                label = "Graph Handle In (P1)",
                valueText = "${(graphP1Y * 100f).roundToInt()}%",
                value = graphP1Y,
                valueRange = 0f..1f,
                onValueChange = {
                    graphP1Y = it
                    upsertCurrent(p1y = it)
                },
                accent = ProGold,
            )
            ToolSliderRow(
                label = "Graph Handle Out (P2)",
                valueText = "${(graphP2Y * 100f).roundToInt()}%",
                value = graphP2Y,
                valueRange = 0f..1f,
                onValueChange = {
                    graphP2Y = it
                    upsertCurrent(p2y = it)
                },
                accent = ElectricCyan,
            )
        }

        // Channel Tabs: Transform vs Pro Channels (Volume, Mask, Color, Speed)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = { selectedChannelTab = 0 },
                shape = RoundedCornerShape(10.dp),
                color = if (selectedChannelTab == 0) ElectricBlueContainer else NavyCard,
                border = BorderStroke(1.dp, if (selectedChannelTab == 0) ElectricCyan else NavyBorder),
                modifier = Modifier.weight(1f).testTag("keyframe_tab_transform"),
            ) {
                Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text("Position · Scale · Opacity", style = MaterialTheme.typography.labelSmall, color = if (selectedChannelTab == 0) ElectricCyan else TextSecondary)
                }
            }
            Surface(
                onClick = { selectedChannelTab = 1 },
                shape = RoundedCornerShape(10.dp),
                color = if (selectedChannelTab == 1) ProGoldContainer else NavyCard,
                border = BorderStroke(1.dp, if (selectedChannelTab == 1) ProGold else NavyBorder),
                modifier = Modifier.weight(1f).testTag("keyframe_tab_pro"),
            ) {
                Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text("Volume · Mask · Color · Speed", style = MaterialTheme.typography.labelSmall, color = if (selectedChannelTab == 1) ProGold else TextSecondary)
                }
            }
        }

        if (selectedChannelTab == 0) {
            ToolSliderRow(
                label = "Position X",
                valueText = "${(evaluated.posX * 100f).roundToInt()}%",
                value = evaluated.posX,
                valueRange = 0.05f..0.95f,
                onValueChange = { upsertCurrent(posX = it) },
                accent = ElectricCyan,
            )
            ToolSliderRow(
                label = "Position Y",
                valueText = "${(evaluated.posY * 100f).roundToInt()}%",
                value = evaluated.posY,
                valueRange = 0.05f..0.95f,
                onValueChange = { upsertCurrent(posY = it) },
                accent = ElectricCyan,
            )
            ToolSliderRow(
                label = "Scale",
                valueText = "${"%.2f".format(evaluated.scale)}x",
                value = evaluated.scale,
                valueRange = 0.25f..2.6f,
                onValueChange = { upsertCurrent(scale = it) },
                accent = ProGold,
            )
            ToolSliderRow(
                label = "Rotation",
                valueText = "${evaluated.rotationDeg.roundToInt()}°",
                value = evaluated.rotationDeg,
                valueRange = -360f..360f,
                onValueChange = { upsertCurrent(rotationDeg = it) },
                accent = ElectricBlueBright,
            )
            ToolSliderRow(
                label = "Opacity",
                valueText = "${(evaluated.opacity * 100f).roundToInt()}%",
                value = evaluated.opacity,
                valueRange = 0f..1f,
                onValueChange = { upsertCurrent(opacity = it) },
                accent = ProGold,
            )
        } else {
            ToolSliderRow(
                label = "Volume Keyframe",
                valueText = "${(evaluated.volume * 100f).roundToInt()}%",
                value = evaluated.volume,
                valueRange = 0f..2f,
                onValueChange = { upsertCurrent(volume = it) },
                accent = ElectricCyan,
            )
            ToolSliderRow(
                label = "Mask Keyframe Scale",
                valueText = "${(evaluated.maskScale * 100f).roundToInt()}%",
                value = evaluated.maskScale,
                valueRange = 0.2f..2f,
                onValueChange = { upsertCurrent(maskScale = it) },
                accent = ProGold,
            )
            ToolSliderRow(
                label = "Color Keyframe Intensity",
                valueText = "${(evaluated.colorIntensity * 100f).roundToInt()}%",
                value = evaluated.colorIntensity,
                valueRange = 0f..1.5f,
                onValueChange = { upsertCurrent(colorIntensity = it) },
                accent = ElectricBlueBright,
            )
            ToolSliderRow(
                label = "Speed Keyframe",
                valueText = "${"%.2f".format(evaluated.speedFactor)}x",
                value = evaluated.speedFactor,
                valueRange = 0.25f..4f,
                onValueChange = { upsertCurrent(speedFactor = it) },
                accent = ProGold,
            )
        }

        Button(
            onClick = { onSaveKeyframes(track) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("keyframe_save_button"),
        ) {
            Text(
                text = if (track.isEmpty) "Save (No Keyframes)" else "Save ${track.size} Keyframe${if (track.size == 1) "" else "s"}",
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun KeyframePresetChip(label: String, testTag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorder),
        modifier = Modifier.testTag(testTag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ProGold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        )
    }
}

private val CHROMA_KEY_SWATCHES = listOf(
    0xFF00B140L to "Green",
    0xFF0055FFL to "Blue",
    0xFF00C2FFL to "Cyan",
    0xFF0A0C12L to "Black",
    0xFFFFFFFFL to "White",
    0xFFFF00AAL to "Magenta",
)

private val REPLACE_BG_SWATCHES = listOf(
    0xFF0A0C12L to "Dark",
    0xFF0E2347L to "Navy",
    0xFF00B140L to "Green",
    0xFFF5C542L to "Gold",
    0xFFFFFFFFL to "White",
)

private val SUBJECT_MODES = listOf(
    "Auto Subject",
    "Portrait / Person",
    "Product / Object",
    "Custom Cutout",
)

/**
 * Complete CapCut-style Remove BG Sheet supporting:
 * Auto Remove BG, AI Background Removal, Manual Eraser / Customized Cutout,
 * Green Screen, Chroma Key + Color Picker, Edge Detection, Edge Refinement, Hair Refinement,
 * Edge Feather, Background Restore, Subject Selection, and Background Replace
 * (Transparent, Background Blur, Studio Color, Background Image, Background Video).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoveBgSheet(
    targetName: String,
    sourceClip: MediaClipEntity?,
    sourceClipOffsetMs: Long,
    sourceOverlayItem: TimelineTrackItemEntity?,
    initialConfig: RemoveBgConfig,
    onDismiss: () -> Unit,
    onCommitRemoveBg: (processedBitmap: Bitmap?, config: RemoveBgConfig) -> Unit,
    onPickBackgroundImage: () -> Unit = {},
    onPickBackgroundVideo: () -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        RemoveBgSheetContent(
            targetName = targetName,
            sourceClip = sourceClip,
            sourceClipOffsetMs = sourceClipOffsetMs,
            sourceOverlayItem = sourceOverlayItem,
            initialConfig = initialConfig,
            onCommitRemoveBg = { bmp, cfg ->
                onCommitRemoveBg(bmp, cfg)
                onDismiss()
            },
            onPickBackgroundImage = onPickBackgroundImage,
            onPickBackgroundVideo = onPickBackgroundVideo,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RemoveBgSheetContent(
    targetName: String,
    sourceClip: MediaClipEntity?,
    sourceClipOffsetMs: Long,
    sourceOverlayItem: TimelineTrackItemEntity?,
    initialConfig: RemoveBgConfig,
    onCommitRemoveBg: (Bitmap?, RemoveBgConfig) -> Unit,
    onPickBackgroundImage: () -> Unit = {},
    onPickBackgroundVideo: () -> Unit = {},
) {
    val context = LocalContext.current
    var mode by remember(initialConfig) { mutableStateOf(initialConfig.mode) }
    var threshold by remember(initialConfig) { mutableFloatStateOf(initialConfig.threshold) }
    var edgeDetection by remember(initialConfig) { mutableFloatStateOf(initialConfig.edgeDetection) }
    var hairRefinement by remember(initialConfig) { mutableFloatStateOf(initialConfig.hairRefinement) }
    var edgeFeather by remember(initialConfig) { mutableFloatStateOf(initialConfig.edgeFeather) }
    var chromaKeyHex by remember(initialConfig) { mutableLongStateOf(initialConfig.chromaKeyHex) }
    var replaceMode by remember(initialConfig) { mutableStateOf(initialConfig.replaceMode) }
    var bgBlurRadius by remember(initialConfig) { mutableFloatStateOf(initialConfig.backgroundBlurRadius) }
    var bgColorHex by remember(initialConfig) { mutableLongStateOf(initialConfig.backgroundColorHex) }
    var subjectSelection by remember(initialConfig) { mutableStateOf(initialConfig.subjectSelectionMode) }
    var previewOriginal by remember(initialConfig) { mutableStateOf(initialConfig.previewOriginal) }
    var manualBrushErase by remember { mutableStateOf(true) }
    var manualBrushSize by remember { mutableFloatStateOf(26f) }
    var manualStrokeRevision by remember { mutableIntStateOf(0) }

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cutoutBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var usedMlKit by remember { mutableStateOf(initialConfig.usedMlKit) }
    var isProcessing by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(sourceClip?.id, sourceOverlayItem?.id, sourceClipOffsetMs) {
        isProcessing = true
        loadError = null
        val loaded = when {
            sourceOverlayItem != null -> ReelCutoutEngine.loadBitmapFromUri(context, Uri.parse(sourceOverlayItem.content))
            sourceClip != null -> ReelCutoutEngine.loadBitmapFromClip(context, sourceClip, sourceClipOffsetMs)
            else -> null
        }
        sourceBitmap = loaded
        if (loaded == null) {
            isProcessing = false
            loadError = "Add a photo, video, or overlay layer first to run Remove BG."
        }
    }

    LaunchedEffect(sourceBitmap, mode, threshold, edgeFeather, edgeDetection, hairRefinement, chromaKeyHex, replaceMode, bgColorHex) {
        val src = sourceBitmap ?: return@LaunchedEffect
        isProcessing = true
        delay(60L)
        val effectiveFeather = ((edgeFeather + hairRefinement * 0.35f) / 1.35f).coerceIn(0f, 1f)
        val baseCutout = when (mode) {
            RemoveBgMode.GREEN_SCREEN -> applyChromaKeyRemoval(src, 0xFF00B140L, threshold, effectiveFeather)
            RemoveBgMode.CHROMA_KEY -> applyChromaKeyRemoval(src, chromaKeyHex, threshold, effectiveFeather)
            RemoveBgMode.AUTO_AI, RemoveBgMode.MANUAL_ERASER -> {
                val res = ReelCutoutEngine.extractSubjectWithControls(
                    source = src,
                    threshold = ((threshold + (edgeDetection - 0.5f) * 0.2f).coerceIn(0.15f, 0.90f)),
                    edgeFeather = effectiveFeather,
                    preferMlKit = true,
                )
                usedMlKit = res.usedMlKit
                res.isolatedSubjectBitmap
            }
        }
        cutoutBitmap = when (replaceMode) {
            RemoveBgReplaceMode.SOLID_COLOR -> compositeSolidBackground(baseCutout, bgColorHex.toInt())
            else -> baseCutout
        }
        isProcessing = false
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("remove_bg_sheet"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(22.dp))
                Column {
                    Text("Remove Background", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        "Target: $targetName · ${mode.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (usedMlKit) ElectricBlueContainer else ProGoldContainer,
            ) {
                Text(
                    text = if (mode == RemoveBgMode.CHROMA_KEY || mode == RemoveBgMode.GREEN_SCREEN) "Chroma Key" else if (usedMlKit) "AI Cutout" else "Smart Alpha",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (usedMlKit) ElectricCyan else ProGold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        // Mode Selector: Auto AI, Manual Eraser, Green Screen, Chroma Key
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            RemoveBgMode.entries.forEach { m ->
                val selected = mode == m
                Surface(
                    onClick = { mode = m },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) ElectricBlueContainer else NavyCard,
                    border = BorderStroke(1.dp, if (selected) ElectricCyan else NavyBorder),
                    modifier = Modifier.testTag("remove_bg_mode_${m.id}"),
                ) {
                    Text(
                        text = m.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) ElectricCyan else TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }
        }

        // Checkerboard Cutout / Original / Manual Brush Preview Stage
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavyDeep,
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(mode, manualBrushErase, manualBrushSize, cutoutBitmap) {
                        if (mode != RemoveBgMode.MANUAL_ERASER) return@pointerInput
                        detectDragGestures { change, _ ->
                            change.consume()
                            val current = cutoutBitmap ?: return@detectDragGestures
                            val mutable = if (current.isMutable) current else current.copy(Bitmap.Config.ARGB_8888, true)
                            val c = AndroidCanvas(mutable)
                            val bx = (change.position.x / size.width.coerceAtLeast(1)) * mutable.width
                            val by = (change.position.y / size.height.coerceAtLeast(1)) * mutable.height
                            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                if (manualBrushErase) {
                                    xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                                } else {
                                    color = AndroidColor.WHITE
                                    alpha = 180
                                }
                            }
                            c.drawCircle(bx, by, manualBrushSize, paint)
                            cutoutBitmap = mutable
                            manualStrokeRevision++
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val tile = 14.dp.toPx()
                    val cols = (size.width / tile).toInt() + 1
                    val rows = (size.height / tile).toInt() + 1
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            val light = (r + c) % 2 == 0
                            drawRect(
                                color = if (light) Color(0xFF2B3548) else Color(0xFF1A2231),
                                topLeft = Offset(c * tile, r * tile),
                                size = Size(tile, tile),
                            )
                        }
                    }
                }

                // Read manualStrokeRevision so brush edits trigger immediate redraw
                val displayBmp = remember(previewOriginal, sourceBitmap, cutoutBitmap, manualStrokeRevision) {
                    if (previewOriginal) sourceBitmap else (cutoutBitmap ?: sourceBitmap)
                }
                if (displayBmp != null) {
                    Image(
                        bitmap = displayBmp.asImageBitmap(),
                        contentDescription = if (previewOriginal) "Original preview" else "Background removed preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .testTag("remove_bg_preview_image"),
                    )
                } else if (loadError != null) {
                    Text(
                        text = loadError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(16.dp),
                    )
                }

                if (isProcessing) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NavyVoid.copy(alpha = 0.85f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                color = ElectricCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                            Text("Segmenting subject…", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        }
                    }
                }
            }
        }

        // Manual Eraser Controls
        if (mode == RemoveBgMode.MANUAL_ERASER) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = { manualBrushErase = true },
                    shape = RoundedCornerShape(10.dp),
                    color = if (manualBrushErase) ProGoldContainer else NavyCard,
                    border = BorderStroke(1.dp, if (manualBrushErase) ProGold else NavyBorder),
                    modifier = Modifier.weight(1f).testTag("remove_bg_brush_erase"),
                ) {
                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text("Eraser Brush", style = MaterialTheme.typography.labelSmall, color = if (manualBrushErase) ProGold else TextSecondary)
                    }
                }
                Surface(
                    onClick = { manualBrushErase = false },
                    shape = RoundedCornerShape(10.dp),
                    color = if (!manualBrushErase) ElectricBlueContainer else NavyCard,
                    border = BorderStroke(1.dp, if (!manualBrushErase) ElectricCyan else NavyBorder),
                    modifier = Modifier.weight(1f).testTag("remove_bg_brush_restore"),
                ) {
                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text("Restore Brush", style = MaterialTheme.typography.labelSmall, color = if (!manualBrushErase) ElectricCyan else TextSecondary)
                    }
                }
            }
            ToolSliderRow(
                label = "Brush Size",
                valueText = "${manualBrushSize.roundToInt()}px",
                value = manualBrushSize,
                valueRange = 8f..64f,
                onValueChange = { manualBrushSize = it },
                accent = ProGold,
            )
        }

        // Chroma Key Color Picker Swatches
        if (mode == RemoveBgMode.CHROMA_KEY || mode == RemoveBgMode.GREEN_SCREEN) {
            Text("Chroma Key Color Picker", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CHROMA_KEY_SWATCHES.forEach { (hex, label) ->
                    val picked = chromaKeyHex == hex
                    Surface(
                        onClick = { chromaKeyHex = hex },
                        shape = CircleShape,
                        color = Color(hex),
                        border = BorderStroke(if (picked) 2.5.dp else 1.dp, if (picked) ProGold else NavyBorder),
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("remove_bg_chroma_${label.lowercase()}"),
                    ) {}
                }
            }
        }

        // Subject Selection & Background Replace Options
        Text("Subject Selection", style = MaterialTheme.typography.labelMedium, color = TextMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SUBJECT_MODES.forEach { subj ->
                val selected = subjectSelection == subj
                Surface(
                    onClick = { subjectSelection = subj },
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) ProGoldContainer else NavyCard,
                    border = BorderStroke(1.dp, if (selected) ProGold else NavyBorder),
                ) {
                    Text(
                        text = subj,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) ProGold else TextSecondary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Text("Background Replace", style = MaterialTheme.typography.labelMedium, color = TextMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RemoveBgReplaceMode.entries.forEach { rm ->
                val selected = replaceMode == rm
                Surface(
                    onClick = {
                        replaceMode = rm
                        if (rm == RemoveBgReplaceMode.IMAGE_REPLACE) onPickBackgroundImage()
                        if (rm == RemoveBgReplaceMode.VIDEO_REPLACE) onPickBackgroundVideo()
                    },
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) ElectricBlueContainer else NavyCard,
                    border = BorderStroke(1.dp, if (selected) ElectricCyan else NavyBorder),
                    modifier = Modifier.testTag("remove_bg_replace_${rm.id}"),
                ) {
                    Text(
                        text = rm.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) ElectricCyan else TextSecondary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                    )
                }
            }
        }

        if (replaceMode == RemoveBgReplaceMode.BLUR) {
            ToolSliderRow(
                label = "Background Blur",
                valueText = "${bgBlurRadius.roundToInt()}dp",
                value = bgBlurRadius,
                valueRange = 0f..25f,
                onValueChange = { bgBlurRadius = it },
                accent = ElectricCyan,
            )
        }

        if (replaceMode == RemoveBgReplaceMode.SOLID_COLOR) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                REPLACE_BG_SWATCHES.forEach { (hex, _) ->
                    val picked = bgColorHex == hex
                    Surface(
                        onClick = { bgColorHex = hex },
                        shape = CircleShape,
                        color = Color(hex),
                        border = BorderStroke(if (picked) 2.5.dp else 1.dp, if (picked) ProGold else NavyBorder),
                        modifier = Modifier.size(32.dp),
                    ) {}
                }
            }
        }

        // Compare Original / Cutout Toggle
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavyCard,
            border = BorderStroke(1.dp, NavyBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Compare Original", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    Text(
                        if (previewOriginal) "Showing original frame" else "Showing ${replaceMode.label.lowercase()} cutout",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (previewOriginal) ProGold else StatusEmerald,
                    )
                }
                Switch(
                    checked = previewOriginal,
                    onCheckedChange = { previewOriginal = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NavyVoid,
                        checkedTrackColor = ProGold,
                    ),
                    modifier = Modifier.testTag("remove_bg_compare_switch"),
                )
            }
        }

        // Edge Detection, Hair Refinement, Threshold & Edge Feather Sliders
        ToolSliderRow(
            label = "Subject Threshold",
            valueText = "${(threshold * 100f).roundToInt()}%",
            value = threshold,
            valueRange = 0.15f..0.90f,
            onValueChange = { threshold = it },
            accent = ElectricCyan,
        )
        ToolSliderRow(
            label = "Edge Detection & Refinement",
            valueText = "${(edgeDetection * 100f).roundToInt()}%",
            value = edgeDetection,
            valueRange = 0f..1.0f,
            onValueChange = { edgeDetection = it },
            accent = ElectricBlueBright,
        )
        ToolSliderRow(
            label = "Hair Refinement",
            valueText = "${(hairRefinement * 100f).roundToInt()}%",
            value = hairRefinement,
            valueRange = 0f..1.0f,
            onValueChange = { hairRefinement = it },
            accent = ProGold,
        )
        ToolSliderRow(
            label = "Edge Feather",
            valueText = "${(edgeFeather * 100f).roundToInt()}%",
            value = edgeFeather,
            valueRange = 0f..1.0f,
            onValueChange = { edgeFeather = it },
            accent = ProGold,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = {
                    onCommitRemoveBg(null, RemoveBgConfig.OFF)
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("remove_bg_restore_button"),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Restore", color = TextPrimary)
            }

            Button(
                onClick = {
                    onCommitRemoveBg(
                        cutoutBitmap,
                        RemoveBgConfig(
                            enabled = true,
                            threshold = threshold,
                            edgeFeather = edgeFeather,
                            previewOriginal = false,
                            processedUri = initialConfig.processedUri,
                            usedMlKit = usedMlKit,
                            mode = mode,
                            chromaKeyHex = chromaKeyHex,
                            edgeDetection = edgeDetection,
                            hairRefinement = hairRefinement,
                            replaceMode = replaceMode,
                            backgroundBlurRadius = bgBlurRadius,
                            backgroundColorHex = bgColorHex,
                            subjectSelectionMode = subjectSelection,
                        ).clamped(),
                    )
                },
                enabled = cutoutBitmap != null && !isProcessing,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                modifier = Modifier
                    .weight(1.4f)
                    .height(50.dp)
                    .testTag("remove_bg_apply_button"),
            ) {
                Text("Apply Remove BG", fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

private fun applyChromaKeyRemoval(
    source: Bitmap,
    keyArgb: Long,
    threshold: Float,
    feather: Float,
): Bitmap {
    val w = source.width
    val h = source.height
    val out = source.copy(Bitmap.Config.ARGB_8888, true)
    val pixels = IntArray(w * h)
    out.getPixels(pixels, 0, w, 0, 0, w, h)
    val kr = AndroidColor.red(keyArgb.toInt())
    val kg = AndroidColor.green(keyArgb.toInt())
    val kb = AndroidColor.blue(keyArgb.toInt())
    val maxDist = 442f * threshold.coerceIn(0.12f, 0.88f)
    val softBand = (maxDist * (0.18f + feather * 0.45f)).coerceAtLeast(10f)

    for (i in pixels.indices) {
        val px = pixels[i]
        val dr = AndroidColor.red(px) - kr
        val dg = AndroidColor.green(px) - kg
        val db = AndroidColor.blue(px) - kb
        val dist = sqrt((dr * dr + dg * dg + db * db).toFloat())
        if (dist < maxDist) {
            pixels[i] = px and 0x00FFFFFF
        } else if (dist < maxDist + softBand) {
            val alphaFrac = ((dist - maxDist) / softBand).coerceIn(0f, 1f)
            val newA = (AndroidColor.alpha(px) * alphaFrac).toInt().coerceIn(0, 255)
            pixels[i] = (newA shl 24) or (px and 0x00FFFFFF)
        }
    }
    out.setPixels(pixels, 0, w, 0, 0, w, h)
    return out
}

private fun compositeSolidBackground(foreground: Bitmap, bgColor: Int): Bitmap {
    val out = Bitmap.createBitmap(foreground.width, foreground.height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(out)
    canvas.drawColor(bgColor)
    canvas.drawBitmap(foreground, 0f, 0f, null)
    return out
}
