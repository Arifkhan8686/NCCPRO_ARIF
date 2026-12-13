package com.example.ui.workspace.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.TimeFormatter
import com.example.data.local.MediaClipEntity
import com.example.data.model.MediaType
import com.example.data.model.SpeedCurve
import com.example.data.model.SpeedCurvePreset
import com.example.data.model.VideoAdjustments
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.ln

private enum class SpeedEditMode(val label: String) {
    UNIFORM("Uniform"),
    CURVE("Curve & Segments"),
}

/**
 * Upgraded Speed & Reverse Control sheet supporting both:
 * 1. Uniform clip speed (0.25x - 4.0x)
 * 2. Custom Segment / Curve Speed Control allowing slow-motion (< 1.0x) and fast-motion (> 1.0x)
 *    on specific parts of the selected video clip with draggable curve points, quick slow/fast
 *    region markers, live Output Duration calculation, and Reverse Video Playback toggle.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SpeedControlSheet(
    clip: MediaClipEntity,
    onDismiss: () -> Unit,
    onApply: (VideoAdjustments) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val baseAdjustments = remember(clip.id) { VideoAdjustments.fromClip(clip) }
    val initialCurve = remember(clip.id) { baseAdjustments.resolvedSpeedCurve() }

    var mode by remember(clip.id) {
        mutableStateOf(if (initialCurve.isUniform) SpeedEditMode.UNIFORM else SpeedEditMode.CURVE)
    }
    var curve by remember(clip.id) { mutableStateOf(initialCurve) }
    var selectedPointIndex by remember(clip.id) {
        mutableIntStateOf(if (initialCurve.normalizedPoints.size > 2) 1 else 0)
    }
    var isReversed by remember(clip.id) { mutableStateOf(baseAdjustments.isReversed) }

    val isVideo = clip.mediaType == MediaType.VIDEO.id
    val sourceSpanMs = clip.trimmedSourceSpanMs
    val points = curve.normalizedPoints
    val safeSelectedIdx = selectedPointIndex.coerceIn(0, points.lastIndex)
    val selectedPoint = points[safeSelectedIdx]
    val resultingMs = if (isVideo) curve.computeOutputDurationMs(sourceSpanMs) else clip.durationMs

    val activeSpeedValue = if (mode == SpeedEditMode.UNIFORM) {
        curve.averageSpeed
    } else {
        selectedPoint.speed
    }

    fun applySpeedValue(newSpeed: Float) {
        val clamped = newSpeed.coerceIn(SpeedCurve.MIN_SPEED, SpeedCurve.MAX_SPEED)
        curve = if (mode == SpeedEditMode.UNIFORM) {
            SpeedCurve.uniform(clamped)
        } else {
            curve.withPointUpdated(index = safeSelectedIdx, newSpeed = clamped)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        scrimColor = Color.Transparent,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header with Live Dynamic Output Duration
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Speed & Reverse Control",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = if (isVideo) {
                            val badge = if (curve.isUniform) {
                                "${"%.2f".format(curve.normalizedPoints.first().speed)}x"
                            } else {
                                "Curve (${points.size} pts · avg ${"%.2f".format(curve.averageSpeed)}x)"
                            }
                            "$badge · Output duration: ${TimeFormatter.formatTimecodePrecise(resultingMs)}"
                        } else {
                            "Speed & Reverse apply to video clips"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isVideo) ProGold else TextMuted,
                        modifier = Modifier.testTag("speed_output_duration_label"),
                    )
                }

                if (isVideo) {
                    OutlinedButton(
                        onClick = {
                            curve = SpeedCurve.uniform(1.0f)
                            selectedPointIndex = 0
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NavyBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("speed_reset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset speed",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("1.0x", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }

            if (isVideo) {
                // Mode Toggle: Uniform vs Custom Curve & Segments
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SpeedEditMode.entries.forEach { tab ->
                        val selected = mode == tab
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) ElectricBlueContainer else NavyCard,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) ElectricBlue else NavyBorderSubtle,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    mode = tab
                                    if (tab == SpeedEditMode.CURVE && curve.normalizedPoints.size == 2) {
                                        // Seed a midpoint so the user can immediately ramp a segment
                                        val (seeded, idx) = curve.withPointAdded(0.50f, curve.normalizedPoints.first().speed)
                                        curve = seeded
                                        selectedPointIndex = idx
                                    } else if (tab == SpeedEditMode.UNIFORM) {
                                        curve = SpeedCurve.uniform(curve.averageSpeed)
                                        selectedPointIndex = 0
                                    }
                                }
                                .testTag("speed_mode_${tab.name.lowercase()}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                Icon(
                                    imageVector = if (tab == SpeedEditMode.UNIFORM) Icons.Rounded.Speed else Icons.Rounded.Timeline,
                                    contentDescription = null,
                                    tint = if (selected) ElectricBlueBright else TextSecondary,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) TextPrimary else TextSecondary,
                                )
                            }
                        }
                    }
                }

                // Curve & Segment Editor Panel
                if (mode == SpeedEditMode.CURVE) {
                    // Quick Speed Ramp Presets
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(SpeedCurvePreset.entries) { preset ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = NavyCard,
                                border = BorderStroke(1.dp, NavyBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        curve = SpeedCurve.fromPreset(preset)
                                        selectedPointIndex = if (curve.normalizedPoints.size > 2) 1 else 0
                                    }
                                    .testTag("speed_curve_preset_${preset.id}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        fontSize = 10.sp,
                                        color = ProGold,
                                    )
                                }
                            }
                        }
                    }

                    // Interactive Speed Curve Canvas (Drag points to slow down or speed up specific clip parts)
                    SpeedCurveInteractiveCanvas(
                        curve = curve,
                        selectedPointIndex = safeSelectedIdx,
                        sourceSpanMs = sourceSpanMs,
                        onSelectPoint = { selectedPointIndex = it },
                        onUpdatePoint = { idx, frac, spd ->
                            curve = curve.withPointUpdated(idx, newFraction = frac, newSpeed = spd)
                        },
                    )

                    // Segment Point Action Controls (+ Point, + Slow Zone, + Fast Zone, Remove)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ElectricBlueContainer,
                            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = points.size < SpeedCurve.MAX_POINTS) {
                                    val targetFrac = if (safeSelectedIdx < points.lastIndex) {
                                        (points[safeSelectedIdx].positionFraction + points[safeSelectedIdx + 1].positionFraction) / 2f
                                    } else {
                                        0.5f
                                    }
                                    val (next, idx) = curve.withPointAdded(targetFrac)
                                    curve = next
                                    selectedPointIndex = idx
                                }
                                .testTag("speed_add_point_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = ElectricBlueBright, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.size(2.dp))
                                Text("Point", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NavyCard,
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val (next, idx) = curve.withSegmentRegion(
                                        centerFraction = selectedPoint.positionFraction.coerceIn(0.22f, 0.78f),
                                        segmentSpeed = 0.40f,
                                    )
                                    curve = next
                                    selectedPointIndex = idx
                                }
                                .testTag("speed_mark_slow_zone_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                            ) {
                                Icon(Icons.Rounded.SlowMotionVideo, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.size(3.dp))
                                Text("Slow", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ElectricCyan)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NavyCard,
                            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val (next, idx) = curve.withSegmentRegion(
                                        centerFraction = selectedPoint.positionFraction.coerceIn(0.22f, 0.78f),
                                        segmentSpeed = 2.50f,
                                    )
                                    curve = next
                                    selectedPointIndex = idx
                                }
                                .testTag("speed_mark_fast_zone_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                            ) {
                                Icon(Icons.Rounded.FastForward, contentDescription = null, tint = ProGold, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.size(3.dp))
                                Text("Fast", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ProGold)
                            }
                        }

                        val canRemove = points.size > 2 && safeSelectedIdx in 1 until points.lastIndex
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NavyCard,
                            border = BorderStroke(1.dp, if (canRemove) StatusCrimson.copy(alpha = 0.7f) else NavyBorderSubtle),
                            modifier = Modifier
                                .weight(0.85f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = canRemove) {
                                    val (next, idx) = curve.withPointRemoved(safeSelectedIdx)
                                    curve = next
                                    selectedPointIndex = idx
                                }
                                .testTag("speed_remove_point_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove speed point",
                                    tint = if (canRemove) StatusCrimson else TextMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                // Preset Speed Chips (0.25x .. 4.0x)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SpeedCurve.SPEED_PRESETS.forEach { spd ->
                        val selected = abs(activeSpeedValue - spd) < 0.04f
                        val isSlow = spd < 1.0f
                        val isFast = spd > 1.0f
                        FilterChip(
                            selected = selected,
                            onClick = { applySpeedValue(spd) },
                            label = { Text("${spd}x") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = NavyCard,
                                labelColor = when {
                                    isSlow -> ElectricCyan
                                    isFast -> ProGold
                                    else -> TextSecondary
                                },
                                selectedContainerColor = ElectricBlueContainer,
                                selectedLabelColor = TextPrimary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = NavyBorder,
                                selectedBorderColor = when {
                                    isSlow -> ElectricCyan
                                    isFast -> ProGold
                                    else -> ElectricBlue
                                },
                            ),
                            modifier = Modifier.testTag("speed_preset_$spd"),
                        )
                    }
                }

                // Fine Speed Slider (+ Point Position label when in Curve mode)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val pointTimeMs = (selectedPoint.positionFraction * sourceSpanMs).toLong()
                            Text(
                                text = if (mode == SpeedEditMode.CURVE) {
                                    "Point ${safeSelectedIdx + 1}/${points.size} @ ${TimeFormatter.formatTimecodePrecise(pointTimeMs)}"
                                } else {
                                    "Clip Playback Speed"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                            )
                            Text(
                                text = "${"%.2f".format(activeSpeedValue)}x",
                                style = MaterialTheme.typography.labelLarge,
                                color = when {
                                    activeSpeedValue < 0.96f -> ElectricCyan
                                    activeSpeedValue > 1.04f -> ProGold
                                    else -> ElectricBlueBright
                                },
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Slider(
                            value = activeSpeedValue.coerceIn(SpeedCurve.MIN_SPEED, SpeedCurve.MAX_SPEED),
                            onValueChange = { applySpeedValue(it) },
                            valueRange = SpeedCurve.MIN_SPEED..SpeedCurve.MAX_SPEED,
                            colors = SliderDefaults.colors(
                                thumbColor = ProGold,
                                activeTrackColor = ElectricBlue,
                                inactiveTrackColor = NavySurface,
                            ),
                            modifier = Modifier.testTag("speed_slider"),
                        )

                        // Fine horizontal position slider for interior curve points
                        if (mode == SpeedEditMode.CURVE && safeSelectedIdx in 1 until points.lastIndex) {
                            val minF = (points[safeSelectedIdx - 1].positionFraction + 0.04f).coerceAtMost(0.92f)
                            val maxF = (points[safeSelectedIdx + 1].positionFraction - 0.04f).coerceAtLeast(minF + 0.01f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Segment Position", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("${(selectedPoint.positionFraction * 100f).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ElectricBlueBright)
                            }
                            Slider(
                                value = selectedPoint.positionFraction.coerceIn(minF, maxF),
                                onValueChange = { newPos ->
                                    curve = curve.withPointUpdated(safeSelectedIdx, newFraction = newPos)
                                },
                                valueRange = minF..maxF,
                                colors = SliderDefaults.colors(
                                    thumbColor = ElectricCyan,
                                    activeTrackColor = ElectricCyan,
                                    inactiveTrackColor = NavySurface,
                                ),
                                modifier = Modifier.testTag("speed_point_position_slider"),
                            )
                        }
                    }
                }

                // Reverse Video Playback Toggle (preserved cleanly)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reverse Video Playback", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = "Play this video clip backwards from out-point to in-point",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Switch(
                            checked = isReversed,
                            onCheckedChange = { isReversed = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NavyVoid,
                                checkedTrackColor = ProGold,
                            ),
                            modifier = Modifier.testTag("speed_reverse_switch"),
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val serializedCurve = curve.serialize()
                    val representativeSpeed = if (curve.isUniform) {
                        curve.normalizedPoints.first().speed
                    } else {
                        curve.averageSpeed
                    }
                    onApply(
                        baseAdjustments.copy(
                            speed = representativeSpeed,
                            isReversed = isReversed,
                            speedCurveData = serializedCurve,
                        )
                    )
                    onDismiss()
                },
                enabled = isVideo,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("apply_speed_button"),
            ) {
                Text("Apply Speed & Reverse", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun SpeedCurveInteractiveCanvas(
    curve: SpeedCurve,
    selectedPointIndex: Int,
    sourceSpanMs: Long,
    onSelectPoint: (Int) -> Unit,
    onUpdatePoint: (index: Int, newFraction: Float?, newSpeed: Float?) -> Unit,
) {
    val points = curve.normalizedPoints
    val safeSelected = selectedPointIndex.coerceIn(0, points.lastIndex)

    // Log-scale mapping gives equal visual resolution to slow-mo (0.25x..1.0x) and fast-mo (1.0x..4.0x)
    val logMin = ln(SpeedCurve.MIN_SPEED.toDouble())
    val logMax = ln(SpeedCurve.MAX_SPEED.toDouble())
    fun speedToYFraction(spd: Float): Float {
        val norm = ((ln(spd.coerceIn(SpeedCurve.MIN_SPEED, SpeedCurve.MAX_SPEED).toDouble()) - logMin) / (logMax - logMin)).toFloat()
        return (1f - norm).coerceIn(0.06f, 0.94f)
    }
    fun yFractionToSpeed(yFrac: Float): Float {
        val norm = (1f - yFrac.coerceIn(0.06f, 0.94f)).toDouble()
        val spd = kotlin.math.exp(logMin + norm * (logMax - logMin)).toFloat()
        return spd.coerceIn(SpeedCurve.MIN_SPEED, SpeedCurve.MAX_SPEED)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NavyDeep,
        border = BorderStroke(1.dp, NavyBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("speed_curve_canvas"),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("4.0x FAST", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ProGold)
                Text("Drag points · Tap segment to select", fontSize = 9.sp, color = TextMuted)
                Text("0.25x SLOW", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ElectricCyan)
            }

            var draggingIndex by remember { mutableIntStateOf(-1) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavyVoid)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val padH = 18f
                            val padV = 14f
                            val usableW = (size.width - padH * 2f).coerceAtLeast(1f)
                            val usableH = (size.height - padV * 2f).coerceAtLeast(1f)
                            var bestIdx = 0
                            var bestDist = Float.MAX_VALUE
                            points.forEachIndexed { i, pt ->
                                val px = padH + pt.positionFraction * usableW
                                val py = padV + speedToYFraction(pt.speed) * usableH
                                val d = hypot((offset.x - px).toDouble(), (offset.y - py).toDouble()).toFloat()
                                if (d < bestDist) {
                                    bestDist = d
                                    bestIdx = i
                                }
                            }
                            onSelectPoint(bestIdx)
                        }
                    }
                    .pointerInput(points) {
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                val padH = 18f
                                val padV = 14f
                                val usableW = (size.width - padH * 2f).coerceAtLeast(1f)
                                val usableH = (size.height - padV * 2f).coerceAtLeast(1f)
                                var bestIdx = 0
                                var bestDist = Float.MAX_VALUE
                                points.forEachIndexed { i, pt ->
                                    val px = padH + pt.positionFraction * usableW
                                    val py = padV + speedToYFraction(pt.speed) * usableH
                                    val d = hypot((startOffset.x - px).toDouble(), (startOffset.y - py).toDouble()).toFloat()
                                    if (d < bestDist) {
                                        bestDist = d
                                        bestIdx = i
                                    }
                                }
                                draggingIndex = bestIdx
                                onSelectPoint(bestIdx)
                            },
                            onDragEnd = { draggingIndex = -1 },
                            onDragCancel = { draggingIndex = -1 },
                            onDrag = { change, _ ->
                                change.consume()
                                val idx = draggingIndex
                                if (idx in points.indices) {
                                    val padH = 18f
                                    val padV = 14f
                                    val usableW = (size.width - padH * 2f).coerceAtLeast(1f)
                                    val usableH = (size.height - padV * 2f).coerceAtLeast(1f)
                                    val newFrac = ((change.position.x - padH) / usableW).coerceIn(0f, 1f)
                                    val newYFrac = ((change.position.y - padV) / usableH).coerceIn(0.06f, 0.94f)
                                    val newSpd = yFractionToSpeed(newYFrac)
                                    onUpdatePoint(
                                        idx,
                                        if (idx in 1 until points.lastIndex) newFrac else null,
                                        newSpd,
                                    )
                                }
                            },
                        )
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val padH = 18f
                    val padV = 14f
                    val usableW = (size.width - padH * 2f).coerceAtLeast(1f)
                    val usableH = (size.height - padV * 2f).coerceAtLeast(1f)
                    val baselineY = padV + speedToYFraction(1.0f) * usableH

                    // Subtle fast-zone (top) & slow-zone (bottom) bands
                    drawRect(
                        color = ProGold.copy(alpha = 0.06f),
                        topLeft = Offset(0f, 0f),
                        size = androidx.compose.ui.geometry.Size(size.width, baselineY),
                    )
                    drawRect(
                        color = ElectricCyan.copy(alpha = 0.07f),
                        topLeft = Offset(0f, baselineY),
                        size = androidx.compose.ui.geometry.Size(size.width, size.height - baselineY),
                    )

                    // Vertical timeline quarter guides
                    for (q in 1..3) {
                        val x = padH + (q / 4f) * usableW
                        drawLine(
                            color = NavyBorderSubtle,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1f,
                        )
                    }

                    // Dashed 1.0x reference baseline
                    drawLine(
                        color = TextMuted.copy(alpha = 0.65f),
                        start = Offset(padH, baselineY),
                        end = Offset(size.width - padH, baselineY),
                        strokeWidth = 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                    )

                    // Build curve polyline & fill path
                    val linePath = Path()
                    val fillPath = Path()
                    val screenPts = points.map { pt ->
                        Offset(
                            x = padH + pt.positionFraction * usableW,
                            y = padV + speedToYFraction(pt.speed) * usableH,
                        )
                    }

                    screenPts.forEachIndexed { idx, offset ->
                        if (idx == 0) {
                            linePath.moveTo(offset.x, offset.y)
                            fillPath.moveTo(offset.x, baselineY)
                            fillPath.lineTo(offset.x, offset.y)
                        } else {
                            linePath.lineTo(offset.x, offset.y)
                            fillPath.lineTo(offset.x, offset.y)
                        }
                    }
                    fillPath.lineTo(screenPts.last().x, baselineY)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                ProGold.copy(alpha = 0.25f),
                                ElectricBlue.copy(alpha = 0.20f),
                                ElectricCyan.copy(alpha = 0.28f),
                            ),
                        ),
                    )

                    drawPath(
                        path = linePath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(ElectricCyan, ElectricBlueBright, ProGold),
                        ),
                        style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )

                    // Draw control points
                    screenPts.forEachIndexed { idx, offset ->
                        val isSel = idx == safeSelected
                        val ptSpeed = points[idx].speed
                        val dotColor = when {
                            ptSpeed < 0.96f -> ElectricCyan
                            ptSpeed > 1.04f -> ProGold
                            else -> ElectricBlueBright
                        }
                        if (isSel) {
                            drawCircle(
                                color = dotColor.copy(alpha = 0.28f),
                                radius = 20f,
                                center = offset,
                            )
                        }
                        drawCircle(
                            color = NavyVoid,
                            radius = if (isSel) 11f else 8.5f,
                            center = offset,
                        )
                        drawCircle(
                            color = dotColor,
                            radius = if (isSel) 8f else 6f,
                            center = offset,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("00:00", fontSize = 9.sp, color = TextMuted)
                Text(
                    text = TimeFormatter.formatDuration(sourceSpanMs / 2L),
                    fontSize = 9.sp,
                    color = TextMuted,
                )
                Text(
                    text = TimeFormatter.formatDuration(sourceSpanMs),
                    fontSize = 9.sp,
                    color = TextMuted,
                )
            }
        }
    }
}
