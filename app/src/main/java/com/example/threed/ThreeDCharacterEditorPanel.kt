package com.example.threed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.TimeFormatter
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * PHASE 2: 3D Character Creator Inspector Panel.
 * Supports all 8 3D character styles, multi-character creation, face/eyes/eyebrows/nose/mouth/hair
 * customization, skin & hair colors, and 3D body proportions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ThreeDCharacterCreatorPanel(
    selectedLayer: ThreeDLayerSpec?,
    onSelectStyle: (ThreeDCharacterStyle) -> Unit,
    onAddNewCharacter: (ThreeDCharacterStyle) -> Unit,
    onUpdateConfig: ((ThreeDCharacterConfig) -> ThreeDCharacterConfig) -> Unit,
) {
    val cfg = selectedLayer?.characterConfig ?: ThreeDCharacterConfig()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("3D Character Creator", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(
                text = "8 real 3D character styles · Multi-character scenes",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
        }
        OutlinedButton(
            onClick = { onAddNewCharacter(cfg.style) },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.8f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
                .height(40.dp)
                .testTag("threed_add_character_button"),
        ) {
            Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("+ Character", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ProGold)
        }
    }

    if (selectedLayer != null && selectedLayer.modelPreset != ThreeDModelPreset.CARTOON_CHARACTER) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = ElectricBlueContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Selecting any style below switches this object to a customizable 3D Cartoon Character.",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan,
                modifier = Modifier.padding(10.dp),
            )
        }
    }

    Text("Character Style (8 Presets)", style = MaterialTheme.typography.labelMedium, color = ProGold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThreeDCharacterStyle.entries.forEach { style ->
            val selected = selectedLayer?.modelPreset == ThreeDModelPreset.CARTOON_CHARACTER && cfg.style == style
            StudioFilterChip(
                label = style.label,
                selected = selected,
                testTag = "threed_char_style_${style.id}",
                onClick = { onSelectStyle(style) },
            )
        }
    }

    // Colors: Skin & Hair
    Text("Skin Tone", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    StudioColorRow(
        swatches = ThreeDPalettes.skinSwatches,
        selectedArgb = cfg.skinColorArgb,
        tagPrefix = "threed_skin_color",
        onPick = { color -> onUpdateConfig { it.copy(skinColorArgb = color) } },
    )

    Text("Hair Color", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    StudioColorRow(
        swatches = ThreeDPalettes.hairSwatches,
        selectedArgb = cfg.hairColorArgb,
        tagPrefix = "threed_hair_color",
        onPick = { color -> onUpdateConfig { it.copy(hairColorArgb = color) } },
    )

    // Hair Styles
    Text("3D Hair Style", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThreeDHairStyle.entries.forEach { hair ->
            StudioFilterChip(
                label = hair.label,
                selected = cfg.hairStyle == hair,
                testTag = "threed_hair_${hair.id}",
                onClick = { onUpdateConfig { it.copy(hairStyle = hair) } },
            )
        }
    }

    // Face Customization
    Text("Face Shape", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThreeDFaceShape.entries.forEach { shape ->
            StudioFilterChip(
                label = shape.label,
                selected = cfg.faceShape == shape,
                testTag = "threed_face_${shape.id}",
                onClick = { onUpdateConfig { it.copy(faceShape = shape) } },
            )
        }
    }

    Text("Eyes", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThreeDEyeStyle.entries.forEach { eye ->
            StudioFilterChip(
                label = eye.label,
                selected = cfg.eyeStyle == eye,
                testTag = "threed_eye_${eye.id}",
                onClick = { onUpdateConfig { it.copy(eyeStyle = eye) } },
            )
        }
    }

    Text("Eyebrows", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThreeDEyebrowStyle.entries.forEach { brow ->
            StudioFilterChip(
                label = brow.label,
                selected = cfg.eyebrowStyle == brow,
                testTag = "threed_brow_${brow.id}",
                onClick = { onUpdateConfig { it.copy(eyebrowStyle = brow) } },
            )
        }
    }

    Text("Nose", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThreeDNoseStyle.entries.forEach { nose ->
            StudioFilterChip(
                label = nose.label,
                selected = cfg.noseStyle == nose,
                testTag = "threed_nose_${nose.id}",
                onClick = { onUpdateConfig { it.copy(noseStyle = nose) } },
            )
        }
    }

    Text("Mouth Style", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThreeDMouthStyle.entries.forEach { mouth ->
            StudioFilterChip(
                label = mouth.label,
                selected = cfg.mouthStyle == mouth,
                testTag = "threed_mouth_${mouth.id}",
                onClick = { onUpdateConfig { it.copy(mouthStyle = mouth) } },
            )
        }
    }

    // Body Proportions
    Text("3D Body Proportions", style = MaterialTheme.typography.labelMedium, color = ProGold)
    val prop = cfg.proportions
    ProportionSliderRow(
        label = "Height",
        value = prop.heightScale,
        range = 0.65f..1.40f,
        tag = "threed_prop_height",
        onValueChange = { v -> onUpdateConfig { it.copy(proportions = it.proportions.copy(heightScale = v).clamped()) } },
    )
    ProportionSliderRow(
        label = "Head Size",
        value = prop.headSizeScale,
        range = 0.65f..1.75f,
        tag = "threed_prop_head",
        onValueChange = { v -> onUpdateConfig { it.copy(proportions = it.proportions.copy(headSizeScale = v).clamped()) } },
    )
    ProportionSliderRow(
        label = "Torso Width",
        value = prop.torsoWidthScale,
        range = 0.40f..1.50f,
        tag = "threed_prop_torso",
        onValueChange = { v -> onUpdateConfig { it.copy(proportions = it.proportions.copy(torsoWidthScale = v).clamped()) } },
    )
    ProportionSliderRow(
        label = "Arm Length",
        value = prop.armLengthScale,
        range = 0.60f..1.55f,
        tag = "threed_prop_arm",
        onValueChange = { v -> onUpdateConfig { it.copy(proportions = it.proportions.copy(armLengthScale = v).clamped()) } },
    )
    ProportionSliderRow(
        label = "Leg Length",
        value = prop.legLengthScale,
        range = 0.60f..1.55f,
        tag = "threed_prop_leg",
        onValueChange = { v -> onUpdateConfig { it.copy(proportions = it.proportions.copy(legLengthScale = v).clamped()) } },
    )
    ProportionSliderRow(
        label = "Hand Size",
        value = prop.handSizeScale,
        range = 0.60f..1.65f,
        tag = "threed_prop_hand",
        onValueChange = { v -> onUpdateConfig { it.copy(proportions = it.proportions.copy(handSizeScale = v).clamped()) } },
    )
    ProportionSliderRow(
        label = "Foot Size",
        value = prop.footSizeScale,
        range = 0.60f..1.65f,
        tag = "threed_prop_foot",
        onValueChange = { v -> onUpdateConfig { it.copy(proportions = it.proportions.copy(footSizeScale = v).clamped()) } },
    )
    ProportionSliderRow(
        label = "Scale",
        value = prop.characterScale,
        range = 0.50f..2.00f,
        tag = "threed_prop_scale",
        onValueChange = { v -> onUpdateConfig { it.copy(proportions = it.proportions.copy(characterScale = v).clamped()) } },
    )
}

/**
 * PHASE 3: 3D Facial Expressions Inspector Panel.
 * Supports all 9 real-time animated expressions, adjustable intensity slider (0%–100%),
 * and timeline expression keyframes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ThreeDFacialExpressionsPanel(
    selectedLayer: ThreeDLayerSpec?,
    activeLocalMs: Long,
    onSelectExpression: (ThreeDFacialExpression) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onUpdateEyeLook: (Float, Float) -> Unit = { _, _ -> },
    onAddExpressionKeyframe: () -> Unit,
    onJumpToTime: (Long) -> Unit,
    onDeleteExpressionKeyframe: (Long) -> Unit,
) {
    if (selectedLayer == null) {
        Text("Select a 3D character to customize facial expressions.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        return
    }
    val cfg = selectedLayer.characterConfig
    val (activeExpr, activeIntensity) = cfg.expressionAt(activeLocalMs)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("3D Facial Expressions", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(
                text = "Active: ${activeExpr.label} (${(activeIntensity * 100f).roundToInt()}%) · Natural blink enabled",
                style = MaterialTheme.typography.labelSmall,
                color = ProGold,
            )
        }
        OutlinedButton(
            onClick = onAddExpressionKeyframe,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.8f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
                .height(40.dp)
                .testTag("threed_add_expr_kf_button"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text("Expr KF", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ProGold)
        }
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThreeDFacialExpression.entries.forEach { expr ->
            StudioFilterChip(
                label = expr.label,
                selected = activeExpr == expr,
                testTag = "threed_expr_${expr.id}",
                onClick = { onSelectExpression(expr) },
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Expression Intensity", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
            Text(
                text = "${(cfg.expressionIntensity * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = ProGold,
            )
        }
        Slider(
            value = cfg.expressionIntensity,
            onValueChange = onIntensityChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = ProGold,
                activeTrackColor = ElectricBlue,
                inactiveTrackColor = NavySurface,
            ),
            modifier = Modifier.testTag("threed_expr_intensity_slider"),
        )
    }

    // PHASE 8: Interactive 3D Eye Movement (Gaze Direction)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Eye Movement (3D Gaze)", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                OutlinedButton(
                    onClick = { onUpdateEyeLook(0f, 0f) },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("threed_eye_look_reset"),
                ) {
                    Text("Center", fontSize = 10.sp, color = TextSecondary)
                }
            }
            ThreeDAxisSliderRow(
                label = "Look L/R",
                value = cfg.eyeLookX,
                range = -1f..1f,
                tag = "threed_eye_look_x",
                onChange = { x -> onUpdateEyeLook(x, cfg.eyeLookY) },
            )
            ThreeDAxisSliderRow(
                label = "Look U/D",
                value = cfg.eyeLookY,
                range = -1f..1f,
                tag = "threed_eye_look_y",
                onChange = { y -> onUpdateEyeLook(cfg.eyeLookX, y) },
            )
        }
    }

    if (cfg.expressionKeyframes.isNotEmpty()) {
        Text("Expression Keyframes (${cfg.expressionKeyframes.size})", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            cfg.expressionKeyframes.forEach { kf ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onJumpToTime(kf.timeMs) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "${TimeFormatter.formatTimecodePrecise(kf.timeMs)} · ${kf.expression.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Intensity ${(kf.intensity * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                        }
                        IconButton(onClick = { onDeleteExpressionKeyframe(kf.timeMs) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete expression keyframe", tint = StatusCrimson)
                        }
                    }
                }
            }
        }
    }
}

/**
 * PHASE 5: 3D Lip-Sync Inspector Panel.
 * Supports Automatic Lip-Sync from project AUD tracks, Mouth Flap animation, Talking/Silent toggle,
 * 7 3D mouth shapes (visemes), and timeline-based lip-sync cues synchronized with project playback.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ThreeDLipSyncPanel(
    selectedLayer: ThreeDLayerSpec?,
    liveLipState: ThreeDLipSyncFrameState,
    audioTrackCount: Int,
    activeLocalMs: Long,
    onUpdateLipSync: ((ThreeDLipSyncConfig) -> ThreeDLipSyncConfig) -> Unit,
    onJumpToTime: (Long) -> Unit,
) {
    if (selectedLayer == null) {
        Text("Select a 3D character to configure 3D Lip-Sync.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        return
    }
    val lip = selectedLayer.characterConfig.lipSync

    // Live audio-reactive meter & status card
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, if (liveLipState.isTalkingActive) ProGold.copy(alpha = 0.7f) else NavyBorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (liveLipState.isTalkingActive) "Talking · ${liveLipState.mouthShape.label}" else "Silent · Closed",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (liveLipState.isTalkingActive) ProGold else TextSecondary,
                    )
                }
                Text(
                    text = if (audioTrackCount > 0) "$audioTrackCount AUD Track${if (audioTrackCount > 1) "s" else ""}" else "Synth Speech",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                )
            }
            LinearProgressIndicator(
                progress = { liveLipState.openness.coerceIn(0f, 1f) },
                color = ProGold,
                trackColor = NavyBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        }
    }

    // Talking / Silent quick mode toggle
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = { onUpdateLipSync { it.copy(talkingEnabled = true) } },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.5.dp, if (lip.talkingEnabled) ProGold else NavyBorder),
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .testTag("threed_lipsync_talking_btn"),
        ) {
            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = if (lip.talkingEnabled) ProGold else TextSecondary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Talking", color = if (lip.talkingEnabled) ProGold else TextSecondary, fontWeight = FontWeight.SemiBold)
        }
        OutlinedButton(
            onClick = { onUpdateLipSync { it.copy(talkingEnabled = false) } },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.5.dp, if (!lip.talkingEnabled) ElectricCyan else NavyBorder),
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .testTag("threed_lipsync_silent_btn"),
        ) {
            Icon(Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null, tint = if (!lip.talkingEnabled) ElectricCyan else TextSecondary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Silent", color = if (!lip.talkingEnabled) ElectricCyan else TextSecondary, fontWeight = FontWeight.SemiBold)
        }
    }

    // Switches: Auto Lip-Sync (Audio-based) & Mouth Flap
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Auto Lip-Sync (Project Audio)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text("Syncs 3D jaw & visemes to timeline AUD waveform", style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
        Switch(
            checked = lip.autoLipSyncEnabled,
            onCheckedChange = { enabled -> onUpdateLipSync { it.copy(autoLipSyncEnabled = enabled) } },
            colors = SwitchDefaults.colors(checkedThumbColor = ProGold, checkedTrackColor = ElectricBlueContainer),
            modifier = Modifier.testTag("threed_lipsync_auto_switch"),
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Mouth Flap Animation", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text("Smooth syllable jaw modulation during dialogue", style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
        Switch(
            checked = lip.mouthFlapEnabled,
            onCheckedChange = { enabled -> onUpdateLipSync { it.copy(mouthFlapEnabled = enabled) } },
            colors = SwitchDefaults.colors(checkedThumbColor = ProGold, checkedTrackColor = ElectricBlueContainer),
            modifier = Modifier.testTag("threed_lipsync_flap_switch"),
        )
    }

    // Audio Lip-Sync Alignment Offset (-500ms..+500ms)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Lip-Sync Alignment Offset", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
            Text(
                text = "${if (lip.timingOffsetMs >= 0L) "+" else ""}${lip.timingOffsetMs} ms",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = ProGold,
            )
        }
        Slider(
            value = lip.timingOffsetMs.toFloat().coerceIn(-500f, 500f),
            onValueChange = { v -> onUpdateLipSync { it.copy(timingOffsetMs = v.roundToInt().toLong()) } },
            valueRange = -500f..500f,
            colors = SliderDefaults.colors(
                thumbColor = ProGold,
                activeTrackColor = ElectricCyan,
                inactiveTrackColor = NavySurface,
            ),
            modifier = Modifier.testTag("threed_lipsync_offset_slider"),
        )
    }

    // Mouth Shapes (Visemes)
    Text("3D Mouth Shapes (Visemes)", style = MaterialTheme.typography.labelMedium, color = ProGold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThreeDMouthShape.entries.forEach { shape ->
            StudioFilterChip(
                label = shape.label,
                selected = lip.mouthShapeOverride == shape,
                testTag = "threed_viseme_${shape.id}",
                onClick = { onUpdateLipSync { it.copy(mouthShapeOverride = shape) } },
            )
        }
    }

    // Timeline-based Lip-Sync Cues
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Timeline Lip-Sync Cues (${lip.timelineCues.size})", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
        OutlinedButton(
            onClick = {
                val shapeToKey = if (lip.mouthShapeOverride == ThreeDMouthShape.AUTO) {
                    ThreeDMouthShape.WIDE_AH
                } else {
                    lip.mouthShapeOverride
                }
                val open = if (shapeToKey == ThreeDMouthShape.CLOSED) 0f else 0.78f
                onUpdateLipSync { it.withCue(activeLocalMs, shapeToKey, open) }
            },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.75f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier
                .height(38.dp)
                .testTag("threed_add_lipsync_cue_btn"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text("Cue @ ${TimeFormatter.formatDuration(activeLocalMs)}", fontSize = 11.sp, color = ElectricCyan)
        }
    }

    if (lip.timelineCues.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            lip.timelineCues.forEach { cue ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onJumpToTime(cue.timeMs) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${TimeFormatter.formatTimecodePrecise(cue.timeMs)} · ${cue.mouthShape.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                        )
                        IconButton(onClick = { onUpdateLipSync { it.withoutCueNear(cue.timeMs) } }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete lip-sync cue", tint = StatusCrimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StudioFilterChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 12.sp) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = NavySurface,
            labelColor = TextSecondary,
            selectedContainerColor = ElectricBlueContainer,
            selectedLabelColor = ProGold,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = NavyBorder,
            selectedBorderColor = ProGold,
        ),
        modifier = Modifier.testTag(testTag),
    )
}

@Composable
internal fun StudioColorRow(
    swatches: List<Long>,
    selectedArgb: Long,
    tagPrefix: String,
    onPick: (Long) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(swatches.size) { idx ->
            val argb = swatches[idx]
            val isSel = selectedArgb == argb
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(if (isSel) 2.5.dp else 1.dp, if (isSel) ProGold else NavyBorder, CircleShape)
                    .clickable { onPick(argb) }
                    .testTag("${tagPrefix}_$idx"),
            )
        }
    }
}

@Composable
private fun ProportionSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    tag: String,
    onValueChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = TextSecondary,
            modifier = Modifier.width(74.dp),
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ProGold,
                activeTrackColor = ElectricBlueBright,
                inactiveTrackColor = NavySurface,
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(tag),
        )
        Text(
            text = "${(value * 100f).roundToInt()}%",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            modifier = Modifier.width(42.dp),
        )
    }
}
