package com.example.ui.workspace.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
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
import androidx.compose.ui.graphics.asImageBitmap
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
import com.example.data.model.LayerKeyframeTrack
import com.example.data.model.RemoveBgConfig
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
import kotlin.math.roundToInt

/**
 * Diamond Keyframe Studio Sheet (+◆ Keyframes) supporting Position X/Y, Scale, Rotation,
 * and Opacity animation over time with prev/next jump, tappable diamond timeline strip,
 * live keyframe upsert, and delete/clear controls.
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
    ) {
        track = track.upsertAt(
            timeOffsetMs = localOffsetMs,
            posX = posX,
            posY = posY,
            scale = scale,
            rotationDeg = rotationDeg,
            opacity = opacity,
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
                    Text("Keyframe Studio", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        "$targetName · ${track.size} keyframe${if (track.size == 1) "" else "s"} · ${TimeFormatter.formatTimecodePrecise(localOffsetMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
                        .height(48.dp)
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

        // Visual Keyframe Timeline Strip with Tappable Golden Diamonds
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavyDeep,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                val trackW = maxWidth
                // Base horizontal bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(NavyBorder),
                )
                // Current playhead indicator line
                val playFrac = (localOffsetMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .offset(x = (trackW * playFrac) - 1.dp)
                        .width(2.dp)
                        .height(42.dp)
                        .background(ElectricBlueBright),
                )
                // Tappable Diamond Keyframes
                track.sortedKeyframes.forEachIndexed { idx, kf ->
                    val frac = (kf.timeOffsetMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                    val isNear = kotlin.math.abs(kf.timeOffsetMs - localOffsetMs) <= 120L
                    Surface(
                        onClick = {
                            localOffsetMs = kf.timeOffsetMs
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

        // Playhead Scrubber inside the Layer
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

        // Diamond Navigation & Add / Delete Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    if (prevTime != null) {
                        localOffsetMs = prevTime
                        onSeekLocalOffset(prevTime)
                    }
                },
                enabled = prevTime != null,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (prevTime != null) ElectricCyan else NavyBorderSubtle),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("keyframe_prev_button"),
            ) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous keyframe", modifier = Modifier.size(18.dp))
                Text("Prev", fontSize = 12.sp)
            }

            Button(
                onClick = { upsertCurrent() },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isOnKeyframe) ProGold else ElectricBlue,
                    contentColor = if (isOnKeyframe) NavyVoid else Color.White,
                ),
                modifier = Modifier
                    .weight(1.4f)
                    .height(48.dp)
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
                shape = RoundedCornerShape(12.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, if (isOnKeyframe) StatusCrimson else NavyBorderSubtle),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("keyframe_delete_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete keyframe",
                        tint = if (isOnKeyframe) StatusCrimson else TextMuted,
                        modifier = Modifier.size(19.dp),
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
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (nextTime != null) ElectricCyan else NavyBorderSubtle),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("keyframe_next_button"),
            ) {
                Text("Next", fontSize = 12.sp)
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next keyframe", modifier = Modifier.size(18.dp))
            }
        }

        // Animatable Property Sliders (auto-upsert keyframe at current timestamp)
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

/**
 * On-Device Remove BG Sheet using ML Kit Selfie Segmentation with safe smart alpha fallback.
 * Includes Threshold & Edge Feather sliders, checkerboard transparency preview,
 * Original / Cutout comparison toggle, Restore Original, and Apply Remove BG.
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
        )
    }
}

@Composable
internal fun RemoveBgSheetContent(
    targetName: String,
    sourceClip: MediaClipEntity?,
    sourceClipOffsetMs: Long,
    sourceOverlayItem: TimelineTrackItemEntity?,
    initialConfig: RemoveBgConfig,
    onCommitRemoveBg: (Bitmap?, RemoveBgConfig) -> Unit,
) {
    val context = LocalContext.current
    var threshold by remember(initialConfig) { mutableFloatStateOf(initialConfig.threshold) }
    var edgeFeather by remember(initialConfig) { mutableFloatStateOf(initialConfig.edgeFeather) }
    var previewOriginal by remember(initialConfig) { mutableStateOf(initialConfig.previewOriginal) }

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

    LaunchedEffect(sourceBitmap, threshold, edgeFeather) {
        val src = sourceBitmap ?: return@LaunchedEffect
        isProcessing = true
        delay(80L)
        val result = ReelCutoutEngine.extractSubjectWithControls(
            source = src,
            threshold = threshold,
            edgeFeather = edgeFeather,
            preferMlKit = true,
        )
        cutoutBitmap = result.isolatedSubjectBitmap
        usedMlKit = result.usedMlKit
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
                        "Target: $targetName",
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
                    text = if (usedMlKit) "ML Kit AI" else "Smart Alpha",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (usedMlKit) ElectricCyan else ProGold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        // Checkerboard Cutout / Original Preview Stage
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavyDeep,
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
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

                val displayBmp = if (previewOriginal) sourceBitmap else (cutoutBitmap ?: sourceBitmap)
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
                        if (previewOriginal) "Showing original frame" else "Showing transparent cutout",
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

        ToolSliderRow(
            label = "Subject Threshold",
            valueText = "${(threshold * 100f).roundToInt()}%",
            value = threshold,
            valueRange = 0.15f..0.90f,
            onValueChange = { threshold = it },
            accent = ElectricCyan,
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
