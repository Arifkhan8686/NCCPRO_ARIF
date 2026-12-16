package com.example.cartoon

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AirlineSeatReclineNormal
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.VoiceOverOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.TimeFormatter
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
import kotlin.math.roundToInt

/**
 * Modular Phase 2 (Character Creator) + Phase 3 (Lip Sync & Mouth Animation) + Vehicle Seating Inspector Editor.
 * Supports multiple independent characters, 5 styles, 7 expressions, hair/face/outfit customization,
 * skin/hair/shirt/pants color pickers, vehicle driver/passenger seating, attachable props, and viseme lip-sync.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CartoonCharacterEditor(
    characters: List<CartoonLayerSpec>,
    selectedCharacter: CartoonLayerSpec?,
    playheadMs: Long,
    audioTrackCount: Int,
    liveLipSyncState: LipSyncFrameState,
    onSelectCharacter: (String) -> Unit,
    onAddCharacter: (CartoonCharacterStyle) -> Unit,
    onDuplicateCharacter: (String) -> Unit,
    onDeleteCharacter: (String) -> Unit,
    onUpdateCharacter: ((CartoonLayerSpec) -> CartoonLayerSpec) -> Unit,
    onBoardVehicle: (actorId: String, vehicleId: String, role: CartoonSeatRole) -> Unit = { _, _, _ -> },
    onExitVehicle: (actorId: String) -> Unit = {},
    onQuickBoardVehicle: (vehicleId: String, role: CartoonSeatRole) -> Unit = { _, _ -> },
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Multi-Character Cast Strip (Add, Select, Duplicate, Delete)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Character Cast (${characters.size})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(
                    text = "Manage multiple characters independently on stage",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
            Button(
                onClick = {
                    val nextStyle = CartoonCharacterStyle.entries[characters.size % CartoonCharacterStyle.entries.size]
                    onAddCharacter(nextStyle)
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                modifier = Modifier.testTag("cartoon_add_character_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        if (characters.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(characters, key = { it.layerId }) { charLayer ->
                    val isSel = selectedCharacter?.layerId == charLayer.layerId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) ElectricBlueContainer else NavySurface,
                        border = BorderStroke(1.dp, if (isSel) ProGold else NavyBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectCharacter(charLayer.layerId) }
                            .testTag("cartoon_cast_item_${charLayer.layerId}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(charLayer.shirtColorArgb)),
                            )
                            Text(
                                text = charLayer.label,
                                fontSize = 12.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) ProGold else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isSel) {
                                IconButton(
                                    onClick = { onDuplicateCharacter(charLayer.layerId) },
                                    modifier = Modifier.testTag("cartoon_char_duplicate_button"),
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = "Duplicate character",
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteCharacter(charLayer.layerId) },
                                    modifier = Modifier.testTag("cartoon_char_delete_button"),
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete character",
                                        tint = StatusCrimson,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val vehiclesInScene = characters.filter { it.actorKind.isVehicle }
        if (selectedCharacter != null && (selectedCharacter.actorKind.isVehicle || (selectedCharacter.actorKind == CartoonActorKind.PERSON && vehiclesInScene.isNotEmpty()))) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavySurface,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cartoon_vehicle_seating_panel"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            tint = ProGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (selectedCharacter.actorKind.isVehicle) {
                                "${selectedCharacter.label} · Driver & Passengers"
                            } else {
                                "Vehicle & Cart Seating (${selectedCharacter.label})"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                    }

                    if (selectedCharacter.actorKind.isVehicle) {
                        CartoonSeatRole.seatRoles.forEach { role ->
                            val occupant = characters.firstOrNull {
                                it.attachedVehicleId == selectedCharacter.layerId && it.seatRole == role
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AirlineSeatReclineNormal,
                                        contentDescription = null,
                                        tint = if (occupant != null) ElectricCyan else TextMuted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "${role.label}: ${occupant?.label ?: "Empty"}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (occupant != null) TextPrimary else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (occupant != null) {
                                    OutlinedButton(
                                        onClick = { onExitVehicle(occupant.layerId) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, StatusCrimson),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("cartoon_seat_exit_${role.id}"),
                                    ) {
                                        Text("Exit", color = StatusCrimson, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = { onQuickBoardVehicle(selectedCharacter.layerId, role) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("cartoon_seat_board_${role.id}"),
                                    ) {
                                        Text("+ Board", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        val currentVehicle = vehiclesInScene.firstOrNull { it.layerId == selectedCharacter.attachedVehicleId }
                        if (currentVehicle != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Riding ${currentVehicle.label} (${selectedCharacter.seatRole.label})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ElectricCyan,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedButton(
                                    onClick = { onExitVehicle(selectedCharacter.layerId) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, StatusCrimson),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("cartoon_actor_exit_vehicle_button"),
                                ) {
                                    Text("Exit Vehicle", color = StatusCrimson, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        vehiclesInScene.forEach { veh ->
                            Text("Board ${veh.label}:", fontSize = 11.sp, color = TextSecondary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                CartoonSeatRole.seatRoles.forEach { role ->
                                    val isInThisSeat = selectedCharacter.attachedVehicleId == veh.layerId && selectedCharacter.seatRole == role
                                    FilterChip(
                                        selected = isInThisSeat,
                                        onClick = { onBoardVehicle(selectedCharacter.layerId, veh.layerId, role) },
                                        label = { Text(role.label, fontSize = 11.sp) },
                                        colors = cartoonChipColors(),
                                        border = cartoonChipBorder(isInThisSeat),
                                        modifier = Modifier.testTag("cartoon_board_${veh.layerId}_${role.id}"),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Character Style Picker (5 Built-In Styles)
        Text("Character Styles", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CartoonCharacterStyle.entries.forEach { style ->
                val active = selectedCharacter?.characterStyle == style
                FilterChip(
                    selected = active,
                    onClick = {
                        if (selectedCharacter != null) {
                            onUpdateCharacter { cur ->
                                cur.copy(
                                    characterStyle = style,
                                    skinColorArgb = style.defaultSkinArgb,
                                    shirtColorArgb = style.defaultShirtArgb,
                                    hairColorArgb = style.defaultHairArgb,
                                    pantsColorArgb = style.defaultPantsArgb,
                                    outfitStyle = CartoonOutfitStyle.DEFAULT_STYLE,
                                )
                            }
                        } else {
                            onAddCharacter(style)
                        }
                    },
                    label = { Text(style.label, maxLines = 1) },
                    colors = cartoonChipColors(),
                    border = cartoonChipBorder(active),
                    modifier = Modifier.testTag("cartoon_style_${style.id}"),
                )
            }
        }

        if (selectedCharacter == null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NavySurface,
                border = BorderStroke(1.dp, NavyBorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Tap any character on stage or press Add above to customize expressions, hair, face, outfits, props, and lip-sync.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(12.dp),
                )
            }
            return
        }

        val localMs = (playheadMs - selectedCharacter.startMs).coerceIn(0L, selectedCharacter.durationMs)
        val activeExpr = selectedCharacter.expressionAt(localMs)

        // 3. Facial Expressions (Happy, Angry, Surprised, Sad, Laughing, Talking, Idle)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Facial Expression", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Text(
                text = "Keyframe @ ${TimeFormatter.formatDuration(localMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CartoonExpression.entries.forEach { expr ->
                val isSelected = activeExpr == expr
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        onUpdateCharacter { cur ->
                            val updated = cur.withExpressionKeyframe(localMs, expr)
                            if (expr == CartoonExpression.TALKING) {
                                updated.copy(talkingEnabled = true)
                            } else {
                                updated
                            }
                        }
                    },
                    label = { Text("${expr.badge} ${expr.label}", fontSize = 12.sp) },
                    colors = cartoonChipColors(),
                    border = cartoonChipBorder(isSelected),
                    modifier = Modifier.testTag("cartoon_expr_${expr.id}"),
                )
            }
        }

        // 4. Phase 3: Lip-Sync & Mouth Animation Panel
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cartoon_lipsync_panel"),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Text("Lip-Sync & Mouth Animation", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (liveLipSyncState.isTalkingActive) ProGoldContainer else NavyCard,
                    ) {
                        Text(
                            text = liveLipSyncState.mouthShape.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (liveLipSyncState.isTalkingActive) ProGold else TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                // Talking / Silent Segmented Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val talking = selectedCharacter.talkingEnabled
                    Button(
                        onClick = {
                            onUpdateCharacter { cur ->
                                cur.copy(
                                    talkingEnabled = true,
                                    baseExpression = CartoonExpression.TALKING,
                                )
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (talking) ElectricBlue else NavyCard,
                            contentColor = if (talking) Color.White else TextSecondary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("cartoon_talking_mode_button"),
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Talking", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            onUpdateCharacter { cur ->
                                val nextExpr = if (cur.baseExpression == CartoonExpression.TALKING) {
                                    CartoonExpression.HAPPY
                                } else {
                                    cur.baseExpression
                                }
                                cur.copy(
                                    talkingEnabled = false,
                                    audioLipSyncEnabled = false,
                                    baseExpression = nextExpr,
                                    mouthShapeOverride = CartoonMouthShape.AUTO,
                                )
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (!talking) ProGold else NavyBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("cartoon_silent_mode_button"),
                    ) {
                        Icon(
                            Icons.Rounded.VoiceOverOff,
                            contentDescription = null,
                            tint = if (!talking) ProGold else TextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Silent",
                            color = if (!talking) ProGold else TextSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }
                }

                // Auto Lip-Sync & Mouth Flap Switches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto Lip-Sync (Audio Synced)", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        Text(
                            text = if (audioTrackCount > 0) {
                                "Synced to $audioTrackCount AUD track(s) at ${TimeFormatter.formatDuration(playheadMs)}"
                            } else {
                                "Follows playback time · add AUD voice track for peak sync"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                    Switch(
                        checked = selectedCharacter.audioLipSyncEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateCharacter { it.copy(audioLipSyncEnabled = enabled, talkingEnabled = enabled || it.talkingEnabled) }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = NavyVoid, checkedTrackColor = ElectricCyan),
                        modifier = Modifier.testTag("cartoon_auto_lipsync_switch"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mouth Flap Animation", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        Text(
                            text = "Multi-shape syllable cycle synced to project clock",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                    Switch(
                        checked = selectedCharacter.mouthFlapEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateCharacter { it.copy(mouthFlapEnabled = enabled) }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = NavyVoid, checkedTrackColor = ProGold),
                        modifier = Modifier.testTag("cartoon_mouth_flap_switch"),
                    )
                }

                // Live Audio / Mouth Openness Meter
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Live Mouth Activity", fontSize = 11.sp, color = TextSecondary)
                        Text("${(liveLipSyncState.openness * 100f).roundToInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ElectricCyan)
                    }
                    LinearProgressIndicator(
                        progress = { liveLipSyncState.openness.coerceIn(0f, 1f) },
                        color = ElectricCyan,
                        trackColor = NavyDeep,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                }

                // Multiple Mouth Shapes / Visemes
                Text("Mouth Shape (Visemes)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CartoonMouthShape.selectableVisemes.forEach { shape ->
                        val active = selectedCharacter.mouthShapeOverride == shape
                        FilterChip(
                            selected = active,
                            onClick = { onUpdateCharacter { it.copy(mouthShapeOverride = shape) } },
                            label = { Text(shape.label, fontSize = 11.sp) },
                            colors = cartoonChipColors(),
                            border = cartoonChipBorder(active),
                            modifier = Modifier.testTag("cartoon_viseme_${shape.id}"),
                        )
                    }
                }
            }
        }

        // 5. Character Size & Independent Position Controls
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Character Size", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    Text("${(selectedCharacter.scale * 100f).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = ProGold)
                }
                Slider(
                    value = selectedCharacter.scale,
                    onValueChange = { s ->
                        if (!selectedCharacter.isLocked) onUpdateCharacter { it.copy(scale = s) }
                    },
                    valueRange = 0.40f..2.20f,
                    colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricBlueBright, inactiveTrackColor = NavyBorder),
                    modifier = Modifier.testTag("cartoon_char_size_slider"),
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pos X: ${(selectedCharacter.posX * 100).roundToInt()}%", fontSize = 11.sp, color = TextSecondary)
                        Slider(
                            value = selectedCharacter.posX,
                            onValueChange = { x ->
                                if (!selectedCharacter.isLocked) onUpdateCharacter { it.copy(posX = x) }
                            },
                            valueRange = 0.08f..0.92f,
                            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan, inactiveTrackColor = NavyBorder),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pos Y: ${(selectedCharacter.posY * 100).roundToInt()}%", fontSize = 11.sp, color = TextSecondary)
                        Slider(
                            value = selectedCharacter.posY,
                            onValueChange = { y ->
                                if (!selectedCharacter.isLocked) onUpdateCharacter { it.copy(posY = y) }
                            },
                            valueRange = 0.12f..0.90f,
                            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan, inactiveTrackColor = NavyBorder),
                        )
                    }
                }
            }
        }

        // 6. Hair Styles, Face Customization & Outfit Customization
        Text("Hair Style", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CartoonHairStyle.entries.forEach { hair ->
                val active = selectedCharacter.hairStyle == hair
                FilterChip(
                    selected = active,
                    onClick = { onUpdateCharacter { it.copy(hairStyle = hair) } },
                    label = { Text(hair.label, fontSize = 12.sp) },
                    colors = cartoonChipColors(),
                    border = cartoonChipBorder(active),
                    modifier = Modifier.testTag("cartoon_hair_${hair.id}"),
                )
            }
        }

        Text("Face Customization", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CartoonFaceStyle.entries.forEach { face ->
                val active = selectedCharacter.faceStyle == face
                FilterChip(
                    selected = active,
                    onClick = { onUpdateCharacter { it.copy(faceStyle = face) } },
                    label = { Text(face.label, fontSize = 12.sp) },
                    colors = cartoonChipColors(),
                    border = cartoonChipBorder(active),
                    modifier = Modifier.testTag("cartoon_face_${face.id}"),
                )
            }
        }

        Text("Outfit Customization", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CartoonOutfitStyle.entries.forEach { outfit ->
                val active = selectedCharacter.outfitStyle == outfit
                FilterChip(
                    selected = active,
                    onClick = { onUpdateCharacter { it.copy(outfitStyle = outfit) } },
                    label = { Text(outfit.label, fontSize = 12.sp) },
                    colors = cartoonChipColors(),
                    border = cartoonChipBorder(active),
                    modifier = Modifier.testTag("cartoon_outfit_${outfit.id}"),
                )
            }
        }

        // 7. Color Pickers (Skin, Hair, Shirt/Outfit, Pants)
        CartoonColorSwatchRow(
            title = "Skin Color",
            swatches = CartoonPalettes.skinSwatches,
            selectedArgb = selectedCharacter.skinColorArgb,
            tagPrefix = "cartoon_skin_color",
            onSelect = { argb -> onUpdateCharacter { it.copy(skinColorArgb = argb) } },
        )
        CartoonColorSwatchRow(
            title = "Hair Color",
            swatches = CartoonPalettes.hairSwatches,
            selectedArgb = selectedCharacter.hairColorArgb,
            tagPrefix = "cartoon_hair_color",
            onSelect = { argb -> onUpdateCharacter { it.copy(hairColorArgb = argb) } },
        )
        CartoonColorSwatchRow(
            title = "Shirt / Outfit Color",
            swatches = CartoonPalettes.shirtSwatches,
            selectedArgb = selectedCharacter.shirtColorArgb,
            tagPrefix = "cartoon_shirt_color",
            onSelect = { argb -> onUpdateCharacter { it.copy(shirtColorArgb = argb) } },
        )
        CartoonColorSwatchRow(
            title = "Pants / Lower Color",
            swatches = CartoonPalettes.pantsSwatches,
            selectedArgb = selectedCharacter.pantsColorArgb,
            tagPrefix = "cartoon_pants_color",
            onSelect = { argb -> onUpdateCharacter { it.copy(pantsColorArgb = argb) } },
        )

        // 8. Attached Character Props (Megaphone, Hat, Glasses, Microphone, Stick, Bag)
        Text("Character Props & Accessories", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CartoonPropType.selectableProps.forEach { prop ->
                val attached = prop in selectedCharacter.attachedProps
                FilterChip(
                    selected = attached,
                    onClick = {
                        onUpdateCharacter { cur ->
                            val next = if (prop in cur.attachedProps) cur.attachedProps - prop else cur.attachedProps + prop
                            cur.copy(attachedProps = next)
                        }
                    },
                    label = { Text(prop.label, fontSize = 12.sp) },
                    colors = cartoonChipColors(),
                    border = cartoonChipBorder(attached),
                    modifier = Modifier.testTag("cartoon_char_prop_${prop.id}"),
                )
            }
        }
    }
}

@Composable
internal fun CartoonColorSwatchRow(
    title: String,
    swatches: List<Long>,
    selectedArgb: Long,
    tagPrefix: String,
    onSelect: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(swatches.size) { index ->
                val argb = swatches[index]
                val isSelected = argb == selectedArgb
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) ProGold else NavyBorder,
                            shape = CircleShape,
                        )
                        .clickable { onSelect(argb) }
                        .testTag("${tagPrefix}_$index"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Selected color",
                            tint = if (argb == 0xFFFFFFFFL || argb == 0xFFFFF59DL || argb == 0xFFFFE0BDL) NavyVoid else Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun cartoonChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = NavySurface,
    labelColor = TextSecondary,
    iconColor = TextSecondary,
    selectedContainerColor = ElectricBlueContainer,
    selectedLabelColor = ProGold,
    selectedLeadingIconColor = ProGold,
)

@Composable
internal fun cartoonChipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = NavyBorder,
    selectedBorderColor = ProGold,
)
