package com.example.ui.workspace.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.TimeFormatter
import com.example.data.local.MediaClipEntity
import com.example.data.model.MediaType
import com.example.data.model.TransitionType
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClipTrimSheet(
    clip: MediaClipEntity,
    onDismiss: () -> Unit,
    onApplyTrim: (Long, Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isVideo = clip.mediaType == MediaType.VIDEO.id
    val maxMs = if (isVideo) clip.effectiveSourceDurationMs.coerceAtLeast(1_000L) else 15_000L
    var startMs by remember(clip.id) { mutableLongStateOf(clip.trimStartMs.coerceIn(0L, maxMs - 300L)) }
    var endMs by remember(clip.id) { mutableLongStateOf(clip.effectiveTrimEndMs.coerceIn(startMs + 300L, maxMs)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Precision Trim · ${clip.displayName}", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(
                text = "Active length: ${TimeFormatter.formatTimecodePrecise((endMs - startMs).coerceAtLeast(300L))}",
                style = MaterialTheme.typography.labelMedium,
                color = ProGold,
            )

            if (isVideo) {
                Column {
                    Text(
                        text = "Trim Start (In): ${TimeFormatter.formatTimecodePrecise(startMs)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                    )
                    Slider(
                        value = startMs.toFloat(),
                        onValueChange = {
                            startMs = it.toLong().coerceIn(0L, (endMs - 300L).coerceAtLeast(0L))
                        },
                        valueRange = 0f..maxMs.toFloat(),
                        colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricBlue),
                    )
                }
            }

            Column {
                Text(
                    text = if (isVideo) "Trim End (Out): ${TimeFormatter.formatTimecodePrecise(endMs)}"
                    else "Slide Duration: ${TimeFormatter.formatTimecodePrecise(endMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
                Slider(
                    value = endMs.toFloat(),
                    onValueChange = {
                        endMs = it.toLong().coerceIn(startMs + 300L, maxMs)
                    },
                    valueRange = 300f..maxMs.toFloat(),
                    colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricBlue),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        startMs = 0L
                        endMs = clip.effectiveSourceDurationMs.coerceAtLeast(1_000L)
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("Reset", color = TextSecondary)
                }
                Button(
                    onClick = {
                        onApplyTrim(startMs, endMs)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .weight(1.6f)
                        .height(48.dp)
                        .testTag("apply_trim_button"),
                ) {
                    Text("Apply Trim", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ClipCropSheet(
    clip: MediaClipEntity,
    onDismiss: () -> Unit,
    onApplyCrop: (Float, Float, Float, Float) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var left by remember(clip.id) { mutableFloatStateOf(clip.cropLeft) }
    var top by remember(clip.id) { mutableFloatStateOf(clip.cropTop) }
    var right by remember(clip.id) { mutableFloatStateOf(clip.cropRight) }
    var bottom by remember(clip.id) { mutableFloatStateOf(clip.cropBottom) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Crop Framing · ${clip.displayName}", style = MaterialTheme.typography.titleLarge, color = TextPrimary)

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val presets = listOf(
                    "Full" to floatArrayOf(0f, 0f, 1f, 1f),
                    "Center Zoom" to floatArrayOf(0.12f, 0.12f, 0.88f, 0.88f),
                    "Cinema Wide" to floatArrayOf(0f, 0.16f, 1f, 0.84f),
                    "Vertical Punch" to floatArrayOf(0.2f, 0f, 0.8f, 1f),
                    "Tight Close-Up" to floatArrayOf(0.22f, 0.22f, 0.78f, 0.78f),
                )
                presets.forEach { (label, rect) ->
                    FilterChip(
                        selected = kotlin.math.abs(left - rect[0]) < 0.02f &&
                            kotlin.math.abs(top - rect[1]) < 0.02f &&
                            kotlin.math.abs(right - rect[2]) < 0.02f &&
                            kotlin.math.abs(bottom - rect[3]) < 0.02f,
                        onClick = {
                            left = rect[0]
                            top = rect[1]
                            right = rect[2]
                            bottom = rect[3]
                        },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = NavyCard,
                            labelColor = TextSecondary,
                            selectedContainerColor = ElectricBlueContainer,
                            selectedLabelColor = TextPrimary,
                        ),
                    )
                }
            }

            CropSliderRow("Left Edge", left, 0f..0.4f) { left = it }
            CropSliderRow("Right Edge", right, 0.6f..1f) { right = it }
            CropSliderRow("Top Edge", top, 0f..0.4f) { top = it }
            CropSliderRow("Bottom Edge", bottom, 0.6f..1f) { bottom = it }

            Button(
                onClick = {
                    onApplyCrop(left, top, right, bottom)
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("apply_crop_button"),
            ) {
                Text("Apply Crop", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun CropSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "$label ${(value * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.weight(0.36f),
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricBlue),
            modifier = Modifier.weight(0.64f),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ClipTransitionSheet(
    clip: MediaClipEntity,
    onDismiss: () -> Unit,
    onApplyTransition: (TransitionType, Long) -> Unit,
    onApplyAllCuts: ((TransitionType, Long) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selected by remember(clip.id) { mutableStateOf(TransitionType.fromId(clip.transitionType)) }
    var durationMs by remember(clip.id) { mutableLongStateOf(clip.transitionDurationMs.coerceIn(150L, 1_500L)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Pro Transitions (12 Styles)", style = MaterialTheme.typography.titleLarge, color = TextPrimary)

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TransitionType.entries.forEach { type ->
                    val isSelected = selected == type
                    FilterChip(
                        selected = isSelected,
                        onClick = { selected = type },
                        label = { Text(type.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = NavyCard,
                            labelColor = TextSecondary,
                            selectedContainerColor = ProGoldContainer,
                            selectedLabelColor = ProGold,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = NavyBorder,
                            selectedBorderColor = ProGold,
                        ),
                        modifier = Modifier.testTag("transition_option_${type.id}"),
                    )
                }
            }

            if (selected != TransitionType.NONE) {
                Column {
                    Text(
                        text = "Duration: ${"%.2f".format(durationMs / 1000f)}s",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricBlueBright,
                    )
                    Slider(
                        value = durationMs.toFloat(),
                        onValueChange = { durationMs = it.toLong() },
                        valueRange = 150f..1500f,
                        colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricBlue),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (onApplyAllCuts != null) {
                    OutlinedButton(
                        onClick = {
                            onApplyAllCuts(selected, durationMs)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("apply_all_transitions_button"),
                    ) {
                        Text("All Cuts", color = ProGold, fontWeight = FontWeight.SemiBold)
                    }
                }
                Button(
                    onClick = {
                        onApplyTransition(selected, durationMs)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("apply_transition_button"),
                ) {
                    Text("Apply Transition", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTextLayerSheet(
    onDismiss: () -> Unit,
    onAddText: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Add Text to Timeline", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Caption or Title") },
                placeholder = { Text("Enter on-screen text…") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricBlue,
                    unfocusedBorderColor = NavyBorder,
                    focusedContainerColor = NavyCard,
                    unfocusedContainerColor = NavyCard,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_text_layer_input"),
            )
            Button(
                onClick = {
                    onAddText(text)
                    onDismiss()
                },
                enabled = text.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_add_text_layer"),
            ) {
                Text("Insert at Playhead", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddStickerLayerSheet(
    onDismiss: () -> Unit,
    onSelectSticker: (String, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val studioStickers = listOf(
        "REC Badge" to "● REC",
        "Pro Tag" to "★ PRO",
        "Play Mark" to "▶ PLAY",
        "Cinema Cut" to "🎬 CUT",
        "Live Pulse" to "⚡ LIVE",
        "Trending" to "🔥 HOT",
        "FX Spark" to "✨ FX",
        "4K Stamp" to "4K HDR",
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Add Studio Sticker", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                studioStickers.forEach { (label, glyph) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectSticker(label, glyph)
                                onDismiss()
                            },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = glyph,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = ProGold,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
