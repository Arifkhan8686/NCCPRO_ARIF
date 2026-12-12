package com.example.ui.workspace.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Details
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tonality
import androidx.compose.material.icons.rounded.WbSunny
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.TimeFormatter
import com.example.data.local.MediaClipEntity
import com.example.data.model.MediaType
import com.example.data.model.VideoAdjustments
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class AdjustParam(
    val label: String,
    val icon: ImageVector,
    val range: ClosedFloatingPointRange<Float>,
    val defaultValue: Float,
) {
    BRIGHTNESS("Brightness", Icons.Rounded.Brightness6, -1f..1f, 0f),
    CONTRAST("Contrast", Icons.Rounded.Contrast, -1f..1f, 0f),
    SATURATION("Saturation", Icons.Rounded.InvertColors, -1f..1f, 0f),
    EXPOSURE("Exposure", Icons.Rounded.Exposure, -1f..1f, 0f),
    TEMPERATURE("Temp", Icons.Rounded.Thermostat, -1f..1f, 0f),
    TINT("Tint", Icons.Rounded.Tonality, -1f..1f, 0f),
    SHARPNESS("Sharpness", Icons.Rounded.Details, 0f..1f, 0f),
    HIGHLIGHTS("Highlights", Icons.Rounded.WbSunny, -1f..1f, 0f),
    SHADOWS("Shadows", Icons.Rounded.Gradient, -1f..1f, 0f),
    BLUR("Blur", Icons.Rounded.BlurOn, 0f..25f, 0f),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorAdjustSheet(
    clip: MediaClipEntity,
    onLivePreview: (VideoAdjustments) -> Unit,
    onDismiss: () -> Unit,
    onApply: (VideoAdjustments) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(clip.id) { mutableStateOf(VideoAdjustments.fromClip(clip)) }
    var activeParam by remember { mutableStateOf(AdjustParam.BRIGHTNESS) }

    fun getValue(param: AdjustParam, adj: VideoAdjustments): Float = when (param) {
        AdjustParam.BRIGHTNESS -> adj.brightness
        AdjustParam.CONTRAST -> adj.contrast
        AdjustParam.SATURATION -> adj.saturation
        AdjustParam.EXPOSURE -> adj.exposure
        AdjustParam.TEMPERATURE -> adj.temperature
        AdjustParam.TINT -> adj.tint
        AdjustParam.SHARPNESS -> adj.sharpness
        AdjustParam.HIGHLIGHTS -> adj.highlights
        AdjustParam.SHADOWS -> adj.shadows
        AdjustParam.BLUR -> adj.blurRadius
    }

    fun updateParam(param: AdjustParam, value: Float) {
        val updated = when (param) {
            AdjustParam.BRIGHTNESS -> draft.copy(brightness = value)
            AdjustParam.CONTRAST -> draft.copy(contrast = value)
            AdjustParam.SATURATION -> draft.copy(saturation = value)
            AdjustParam.EXPOSURE -> draft.copy(exposure = value)
            AdjustParam.TEMPERATURE -> draft.copy(temperature = value)
            AdjustParam.TINT -> draft.copy(tint = value)
            AdjustParam.SHARPNESS -> draft.copy(sharpness = value)
            AdjustParam.HIGHLIGHTS -> draft.copy(highlights = value)
            AdjustParam.SHADOWS -> draft.copy(shadows = value)
            AdjustParam.BLUR -> draft.copy(blurRadius = value)
        }
        draft = updated
        onLivePreview(updated)
    }

    val currentValue = getValue(activeParam, draft)
    val displayValue = if (activeParam == AdjustParam.BLUR) {
        "${currentValue.roundToInt()} px"
    } else {
        val pct = (currentValue * 100f).roundToInt()
        if (pct > 0) "+$pct" else "$pct"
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Color & Light Adjust",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${activeParam.label}: $displayValue",
                        style = MaterialTheme.typography.labelSmall,
                        color = ProGold,
                    )
                }
                OutlinedButton(
                    onClick = {
                        val reset = draft.copy(
                            brightness = 0f,
                            contrast = 0f,
                            saturation = 0f,
                            exposure = 0f,
                            temperature = 0f,
                            tint = 0f,
                            sharpness = 0f,
                            highlights = 0f,
                            shadows = 0f,
                            blurRadius = 0f,
                        )
                        draft = reset
                        onLivePreview(reset)
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("adjust_reset_all_button"),
                ) {
                    Text("Reset All", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
            }

            // Parameter Selector Ribbon
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdjustParam.entries) { param ->
                    val isSelected = activeParam == param
                    val isModified = abs(getValue(param, draft) - param.defaultValue) > 0.01f
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) ElectricBlueContainer else NavyCard,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = when {
                                isSelected -> ElectricBlue
                                isModified -> ProGold.copy(alpha = 0.7f)
                                else -> NavyBorderSubtle
                            },
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { activeParam = param }
                            .testTag("adjust_param_${param.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = param.icon,
                                contentDescription = param.label,
                                tint = when {
                                    isSelected -> ElectricBlueBright
                                    isModified -> ProGold
                                    else -> TextSecondary
                                },
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = param.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) TextPrimary else TextSecondary,
                            )
                        }
                    }
                }
            }

            // Precision Slider
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, NavyBorderSubtle),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(activeParam.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(
                            text = displayValue,
                            style = MaterialTheme.typography.labelLarge,
                            color = ProGold,
                        )
                    }
                    Slider(
                        value = currentValue,
                        onValueChange = { updateParam(activeParam, it) },
                        valueRange = activeParam.range,
                        colors = SliderDefaults.colors(
                            thumbColor = ProGold,
                            activeTrackColor = ElectricBlue,
                            inactiveTrackColor = NavySurface,
                        ),
                        modifier = Modifier.testTag("adjust_active_slider"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { updateParam(activeParam, activeParam.defaultValue) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("Zero ${activeParam.label}", color = TextSecondary)
                }
                Button(
                    onClick = {
                        onApply(draft)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("apply_color_adjust_button"),
                ) {
                    Text("Apply Adjustments", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransformOpacitySheet(
    clip: MediaClipEntity,
    onLivePreview: (VideoAdjustments) -> Unit,
    onDismiss: () -> Unit,
    onApply: (VideoAdjustments) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(clip.id) { mutableStateOf(VideoAdjustments.fromClip(clip)) }

    fun update(next: VideoAdjustments) {
        draft = next
        onLivePreview(next)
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Transform & Opacity", style = MaterialTheme.typography.titleLarge, color = TextPrimary)

            // Rotate +90, Flip Horizontal, Flip Vertical Quick Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val nextAngle = ((draft.rotationDegrees + 90f) % 360f)
                            update(draft.copy(rotationDegrees = nextAngle))
                        }
                        .testTag("transform_rotate_90"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    ) {
                        Icon(Icons.Rounded.Rotate90DegreesCw, contentDescription = null, tint = ElectricBlueBright, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(5.dp))
                        Text("Rotate 90°", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (draft.flipHorizontal) ProGoldContainer else NavyCard,
                    border = BorderStroke(1.dp, if (draft.flipHorizontal) ProGold else NavyBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { update(draft.copy(flipHorizontal = !draft.flipHorizontal)) }
                        .testTag("transform_flip_h"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    ) {
                        Icon(Icons.Rounded.Flip, contentDescription = null, tint = if (draft.flipHorizontal) ProGold else TextSecondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(5.dp))
                        Text("Flip H", style = MaterialTheme.typography.labelMedium, color = if (draft.flipHorizontal) ProGold else TextPrimary)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (draft.flipVertical) ProGoldContainer else NavyCard,
                    border = BorderStroke(1.dp, if (draft.flipVertical) ProGold else NavyBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { update(draft.copy(flipVertical = !draft.flipVertical)) }
                        .testTag("transform_flip_v"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    ) {
                        Icon(Icons.Rounded.Flip, contentDescription = null, tint = if (draft.flipVertical) ProGold else TextSecondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(5.dp))
                        Text("Flip V", style = MaterialTheme.typography.labelMedium, color = if (draft.flipVertical) ProGold else TextPrimary)
                    }
                }
            }

            // Rotation Angle Slider
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, NavyBorderSubtle),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Rotation Angle", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        Text("${draft.rotationDegrees.roundToInt()}°", style = MaterialTheme.typography.labelLarge, color = ProGold)
                    }
                    Slider(
                        value = draft.rotationDegrees.coerceIn(-180f, 360f),
                        onValueChange = { update(draft.copy(rotationDegrees = it)) },
                        valueRange = -180f..360f,
                        colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricBlue),
                    )
                }
            }

            // Opacity Slider
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, NavyBorderSubtle),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Opacity, contentDescription = null, tint = ElectricBlueBright, modifier = Modifier.size(17.dp))
                            Text("Opacity", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        }
                        Text("${(draft.opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = ProGold)
                    }
                    Slider(
                        value = draft.opacity.coerceIn(0.05f, 1f),
                        onValueChange = { update(draft.copy(opacity = it)) },
                        valueRange = 0.05f..1f,
                        colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricBlue),
                        modifier = Modifier.testTag("transform_opacity_slider"),
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        update(draft.copy(rotationDegrees = 0f, flipHorizontal = false, flipVertical = false, opacity = 1f))
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("Reset", color = TextSecondary)
                }
                Button(
                    onClick = {
                        onApply(draft)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                        .testTag("apply_transform_button"),
                ) {
                    Text("Apply Transform", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SpeedControlSheet(
    clip: MediaClipEntity,
    onDismiss: () -> Unit,
    onApply: (VideoAdjustments) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(clip.id) { mutableStateOf(VideoAdjustments.fromClip(clip)) }
    val isVideo = clip.mediaType == MediaType.VIDEO.id
    val presets = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f, 4.0f)
    val resultingMs = if (isVideo) {
        (clip.trimmedSourceSpanMs / draft.speed.coerceIn(0.25f, 4f)).toLong().coerceAtLeast(300L)
    } else clip.durationMs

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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Speed & Reverse Control", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        text = if (isVideo) {
                            "${"%.2f".format(draft.speed)}x · Output duration: ${TimeFormatter.formatTimecodePrecise(resultingMs)}"
                        } else {
                            "Speed & Reverse apply to video clips"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isVideo) ProGold else TextMuted,
                    )
                }
            }

            if (isVideo) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { spd ->
                        val selected = abs(draft.speed - spd) < 0.03f
                        FilterChip(
                            selected = selected,
                            onClick = { draft = draft.copy(speed = spd) },
                            label = { Text("${spd}x") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = NavyCard,
                                labelColor = TextSecondary,
                                selectedContainerColor = ElectricBlueContainer,
                                selectedLabelColor = TextPrimary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = NavyBorder,
                                selectedBorderColor = ElectricBlue,
                            ),
                            modifier = Modifier.testTag("speed_preset_$spd"),
                        )
                    }
                }

                Slider(
                    value = draft.speed.coerceIn(0.25f, 4f),
                    onValueChange = { draft = draft.copy(speed = it) },
                    valueRange = 0.25f..4f,
                    colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricBlue),
                    modifier = Modifier.testTag("speed_slider"),
                )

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
                            Text("Play this video clip backwards from out-point to in-point", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = draft.isReversed,
                            onCheckedChange = { draft = draft.copy(isReversed = it) },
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
                    onApply(draft)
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
