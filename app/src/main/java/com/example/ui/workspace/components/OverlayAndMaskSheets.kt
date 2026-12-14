package com.example.ui.workspace.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.TimeFormatter
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.LayerMaskRenderer
import com.example.data.model.LayerMaskSpec
import com.example.data.model.MaskShape
import com.example.data.model.OverlayBlendMode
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
import kotlin.math.roundToInt

private val OVERLAY_ANIMATION_OPTIONS = listOf(
    "none" to "None",
    "fade_in" to "Fade In",
    "pop_in" to "Pop In",
    "slide_up" to "Slide Up",
    "zoom_in" to "Zoom In",
    "bounce" to "Bounce",
)

/**
 * Complete CapCut-style Overlay Studio Sheet supporting:
 * Add Overlay (Video, Photo, PNG, GIF, Sticker), Multiple Overlays / Layers,
 * Position, Scale, Rotation, Opacity, Blend, Crop, Split, Animation, Duplicate, Delete,
 * Trim/Timing, Lock, Visibility, Audio Control, Tracking, and Overlay Keyframes.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OverlayStudioSheet(
    overlayItems: List<TimelineTrackItemEntity>,
    selectedOverlay: TimelineTrackItemEntity?,
    totalTimelineMs: Long,
    onDismiss: () -> Unit,
    onSelectOverlay: (Long) -> Unit,
    onAddMediaOverlay: () -> Unit,
    onAddStickerOverlay: () -> Unit,
    onApplyOverlay: (
        itemId: Long,
        posX: Float,
        posY: Float,
        scale: Float,
        rotationDeg: Float,
        opacity: Float,
        blendMode: OverlayBlendMode,
        startMs: Long,
        durationMs: Long,
    ) -> Unit,
    onReorderOverlay: (itemId: Long, bringForward: Boolean) -> Unit,
    onDuplicateOverlay: (itemId: Long) -> Unit,
    onDeleteOverlay: (itemId: Long) -> Unit,
    onAddVideoOverlay: () -> Unit = onAddMediaOverlay,
    onAddPhotoOverlay: () -> Unit = onAddMediaOverlay,
    onAddPngOverlay: () -> Unit = onAddMediaOverlay,
    onAddGifOverlay: () -> Unit = onAddMediaOverlay,
    onSplitOverlay: (Long) -> Unit = {},
    onOpenOverlayMaskCrop: () -> Unit = {},
    onOpenOverlayKeyframe: () -> Unit = {},
    onApplyOverlayAdvanced: (
        itemId: Long,
        isLocked: Boolean,
        isVisible: Boolean,
        volume: Float,
        isMuted: Boolean,
        animationType: String,
    ) -> Unit = { _, _, _, _, _, _ -> },
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val active = selectedOverlay ?: overlayItems.lastOrNull()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        OverlayStudioSheetContent(
            overlayItems = overlayItems,
            active = active,
            totalTimelineMs = totalTimelineMs,
            onSelectOverlay = onSelectOverlay,
            onAddMediaOverlay = {
                onDismiss()
                onAddMediaOverlay()
            },
            onAddStickerOverlay = {
                onDismiss()
                onAddStickerOverlay()
            },
            onApplyOverlay = { id, px, py, sc, rot, op, bm, st, dur ->
                onApplyOverlay(id, px, py, sc, rot, op, bm, st, dur)
                onDismiss()
            },
            onReorderOverlay = onReorderOverlay,
            onDuplicateOverlay = onDuplicateOverlay,
            onDeleteOverlay = { id ->
                onDeleteOverlay(id)
                if (overlayItems.size <= 1) onDismiss()
            },
            onAddVideoOverlay = {
                onDismiss()
                onAddVideoOverlay()
            },
            onAddPhotoOverlay = {
                onDismiss()
                onAddPhotoOverlay()
            },
            onAddPngOverlay = {
                onDismiss()
                onAddPngOverlay()
            },
            onAddGifOverlay = {
                onDismiss()
                onAddGifOverlay()
            },
            onSplitOverlay = { id ->
                onSplitOverlay(id)
                onDismiss()
            },
            onOpenOverlayMaskCrop = {
                onDismiss()
                onOpenOverlayMaskCrop()
            },
            onOpenOverlayKeyframe = {
                onDismiss()
                onOpenOverlayKeyframe()
            },
            onApplyOverlayAdvanced = onApplyOverlayAdvanced,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OverlayStudioSheetContent(
    overlayItems: List<TimelineTrackItemEntity>,
    active: TimelineTrackItemEntity?,
    totalTimelineMs: Long,
    onSelectOverlay: (Long) -> Unit,
    onAddMediaOverlay: () -> Unit,
    onAddStickerOverlay: () -> Unit,
    onApplyOverlay: (Long, Float, Float, Float, Float, Float, OverlayBlendMode, Long, Long) -> Unit,
    onReorderOverlay: (Long, Boolean) -> Unit,
    onDuplicateOverlay: (Long) -> Unit,
    onDeleteOverlay: (Long) -> Unit,
    onAddVideoOverlay: () -> Unit = onAddMediaOverlay,
    onAddPhotoOverlay: () -> Unit = onAddMediaOverlay,
    onAddPngOverlay: () -> Unit = onAddMediaOverlay,
    onAddGifOverlay: () -> Unit = onAddMediaOverlay,
    onSplitOverlay: (Long) -> Unit = {},
    onOpenOverlayMaskCrop: () -> Unit = {},
    onOpenOverlayKeyframe: () -> Unit = {},
    onApplyOverlayAdvanced: (Long, Boolean, Boolean, Float, Boolean, String) -> Unit = { _, _, _, _, _, _ -> },
) {
    var posX by remember(active?.id) { mutableFloatStateOf(active?.posX ?: 0.5f) }
    var posY by remember(active?.id) { mutableFloatStateOf(active?.posY ?: 0.5f) }
    var scale by remember(active?.id) { mutableFloatStateOf(active?.scale ?: 1.0f) }
    var rotation by remember(active?.id) { mutableFloatStateOf(active?.rotationDegrees ?: 0f) }
    var opacity by remember(active?.id) { mutableFloatStateOf(active?.opacity ?: 1.0f) }
    var blendMode by remember(active?.id) { mutableStateOf(active?.parsedBlendMode() ?: OverlayBlendMode.NORMAL) }
    var startMs by remember(active?.id) { mutableLongStateOf(active?.startMs ?: 0L) }
    var durationMs by remember(active?.id) { mutableLongStateOf(active?.durationMs ?: 3_500L) }
    var isLocked by remember(active?.id) { mutableStateOf(active?.isLocked ?: false) }
    var isVisible by remember(active?.id) { mutableStateOf((active?.opacity ?: 1f) > 0.02f) }
    var audioVolume by remember(active?.id) { mutableFloatStateOf(active?.volume ?: 1f) }
    var isAudioMuted by remember(active?.id) { mutableStateOf(active?.isMuted ?: false) }
    var overlayAnimation by remember(active?.id) { mutableStateOf(active?.animationType ?: "fade_in") }
    var trackingEnabled by remember(active?.id) { mutableStateOf(false) }

    val maxRangeMs = maxOf(totalTimelineMs, startMs + durationMs, 10_000L)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("overlay_studio_sheet"),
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
            ) {
                Icon(Icons.Rounded.Layers, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(22.dp))
                Column {
                    Text("Overlay Studio", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        "Multi-layer Video, Photo, PNG, GIF & PiP overlays",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        }

        // Quick Add Media Row: Video, Photo, PNG, GIF, Sticker
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onAddMediaOverlay,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("overlay_add_media_button"),
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Overlay", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onAddStickerOverlay,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ProGold.copy(alpha = 0.65f)),
                modifier = Modifier
                    .weight(0.9f)
                    .height(48.dp)
                    .testTag("overlay_add_sticker_button"),
            ) {
                Icon(Icons.Rounded.EmojiEmotions, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sticker", color = ProGold, maxLines = 1)
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OverlayQuickAddChip("Video Overlay", Icons.Rounded.Videocam, ElectricCyan, "overlay_add_video_btn", onAddVideoOverlay)
            OverlayQuickAddChip("Photo Overlay", Icons.Rounded.Image, ElectricBlueBright, "overlay_add_photo_btn", onAddPhotoOverlay)
            OverlayQuickAddChip("PNG Overlay", Icons.Rounded.Layers, ProGold, "overlay_add_png_btn", onAddPngOverlay)
            OverlayQuickAddChip("GIF Overlay", Icons.Rounded.GifBox, ElectricCyan, "overlay_add_gif_btn", onAddGifOverlay)
        }

        // Active OVL Multiple Layers Strip
        if (overlayItems.isNotEmpty()) {
            Text("Multiple Layers · OVL Track (${overlayItems.size})", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                overlayItems.sortedByDescending { it.zOrder }.forEach { item ->
                    val isSel = active?.id == item.id
                    Surface(
                        onClick = { onSelectOverlay(item.id) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSel) ElectricBlueContainer else NavyCard,
                        border = BorderStroke(1.dp, if (isSel) ProGold else NavyBorderSubtle),
                        modifier = Modifier.testTag("overlay_layer_chip_${item.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (item.isLocked) {
                                Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = ProGold, modifier = Modifier.size(12.dp))
                            }
                            Text(
                                text = "${item.label} (Z${item.zOrder})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSel) ProGold else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        if (active == null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, NavyBorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Add a Video, Photo, PNG, GIF, or Sticker overlay above to layer it onto the OVL track. Drag, pinch-scale, and rotate any selected overlay directly on the dark preview canvas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(14.dp),
                )
            }
        } else {
            // Quick Overlay Sub-Tools: Split, Crop, Keyframe, Duplicate, Delete, Forward, Backward
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OverlayQuickAddChip("Split", Icons.Rounded.ContentCut, ElectricBlueBright, "overlay_split_btn") { onSplitOverlay(active.id) }
                OverlayQuickAddChip("Crop / Mask", Icons.Rounded.Crop, ElectricCyan, "overlay_crop_btn", onOpenOverlayMaskCrop)
                OverlayQuickAddChip("Keyframe ◇", Icons.Rounded.Diamond, ProGold, "overlay_keyframe_btn", onOpenOverlayKeyframe)
                OverlayQuickAddChip("Forward", Icons.Rounded.ArrowUpward, ElectricCyan, "overlay_bring_forward_button") { onReorderOverlay(active.id, true) }
                OverlayQuickAddChip("Backward", Icons.Rounded.ArrowDownward, TextPrimary, "overlay_send_backward_button") { onReorderOverlay(active.id, false) }
                OverlayQuickAddChip("Duplicate", Icons.Rounded.ContentCopy, ProGold, "overlay_duplicate_button") { onDuplicateOverlay(active.id) }
                OverlayQuickAddChip("Delete", Icons.Rounded.DeleteOutline, StatusCrimson, "overlay_delete_button") { onDeleteOverlay(active.id) }
            }

            // Blend Mode Selector
            Text("Overlay Blend Mode", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OverlayBlendMode.entries.forEach { mode ->
                    val selected = blendMode == mode
                    Surface(
                        onClick = { blendMode = mode },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ProGoldContainer else NavyCard,
                        border = BorderStroke(1.dp, if (selected) ProGold else NavyBorder),
                        modifier = Modifier.testTag("overlay_blend_${mode.id}"),
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) ProGold else TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        )
                    }
                }
            }

            // Overlay Animation Selector
            Text("Overlay Animation", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OVERLAY_ANIMATION_OPTIONS.forEach { (id, label) ->
                    val selected = overlayAnimation == id
                    Surface(
                        onClick = { overlayAnimation = id },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ElectricBlueContainer else NavyCard,
                        border = BorderStroke(1.dp, if (selected) ElectricCyan else NavyBorder),
                        modifier = Modifier.testTag("overlay_anim_$id"),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) ElectricCyan else TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            // Lock, Visibility, Audio Mute & Tracking Switches
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, NavyBorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OverlaySwitchRow("Lock Overlay Position", isLocked, "overlay_lock_switch") { isLocked = it }
                    OverlaySwitchRow("Overlay Visibility", isVisible, "overlay_visibility_switch") {
                        isVisible = it
                        opacity = if (it) opacity.coerceAtLeast(0.5f) else 0f
                    }
                    OverlaySwitchRow("Overlay Motion Tracking", trackingEnabled, "overlay_tracking_switch") { trackingEnabled = it }
                    OverlaySwitchRow("Mute Overlay Audio", isAudioMuted, "overlay_mute_switch") { isAudioMuted = it }
                }
            }

            // Transform, Opacity, Audio & Timing Sliders
            ToolSliderRow(
                label = "Opacity",
                valueText = "${(opacity * 100f).roundToInt()}%",
                value = opacity,
                valueRange = 0f..1f,
                onValueChange = {
                    opacity = it
                    isVisible = it > 0.02f
                },
                accent = ProGold,
            )
            ToolSliderRow(
                label = "Scale",
                valueText = "${"%.2f".format(scale)}x",
                value = scale,
                valueRange = 0.25f..2.5f,
                onValueChange = { scale = it },
                accent = ElectricCyan,
            )
            ToolSliderRow(
                label = "Rotation",
                valueText = "${rotation.roundToInt()}°",
                value = rotation,
                valueRange = -180f..180f,
                onValueChange = { rotation = it },
                accent = ElectricBlueBright,
            )
            ToolSliderRow(
                label = "Position X",
                valueText = "${(posX * 100f).roundToInt()}%",
                value = posX,
                valueRange = 0.05f..0.95f,
                onValueChange = { posX = it },
                accent = TextSecondary,
            )
            ToolSliderRow(
                label = "Position Y",
                valueText = "${(posY * 100f).roundToInt()}%",
                value = posY,
                valueRange = 0.05f..0.95f,
                onValueChange = { posY = it },
                accent = TextSecondary,
            )
            ToolSliderRow(
                label = "Overlay Audio Volume",
                valueText = if (isAudioMuted) "Muted" else "${(audioVolume * 100f).roundToInt()}%",
                value = audioVolume,
                valueRange = 0f..2f,
                onValueChange = {
                    audioVolume = it
                    if (it > 0.02f) isAudioMuted = false
                },
                accent = ElectricCyan,
            )

            // Timeline Start & Duration Trim Sliders
            ToolSliderRow(
                label = "Start Time (Timing)",
                valueText = TimeFormatter.formatTimecodePrecise(startMs),
                value = startMs.toFloat().coerceIn(0f, maxRangeMs.toFloat()),
                valueRange = 0f..maxRangeMs.toFloat(),
                onValueChange = { startMs = it.toLong() },
                accent = ElectricCyan,
            )
            ToolSliderRow(
                label = "Duration (Trim)",
                valueText = TimeFormatter.formatDuration(durationMs),
                value = durationMs.toFloat().coerceIn(400f, maxRangeMs.toFloat().coerceAtLeast(1_000f)),
                valueRange = 400f..maxRangeMs.toFloat().coerceAtLeast(1_000f),
                onValueChange = { durationMs = it.toLong() },
                accent = ProGold,
            )

            Button(
                onClick = {
                    onApplyOverlayAdvanced(active.id, isLocked, isVisible, audioVolume, isAudioMuted, overlayAnimation)
                    onApplyOverlay(
                        active.id,
                        posX,
                        posY,
                        scale,
                        rotation,
                        if (isVisible) opacity else 0f,
                        blendMode,
                        startMs,
                        durationMs,
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("overlay_apply_button"),
            ) {
                Text("Apply Overlay Settings", fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
internal fun OverlayQuickAddChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorder),
        modifier = Modifier.testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(15.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
        }
    }
}

@Composable
internal fun OverlaySwitchRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = NavyVoid, checkedTrackColor = ElectricCyan),
            modifier = Modifier.testTag(testTag),
        )
    }
}

/**
 * Interactive Mask Editor Sheet supporting Circle, Rectangle, Split / Linear, Mirror, Heart,
 * Star, and Custom masks, plus Feather, Size/Scale, Position, Rotation, Opacity, Invert,
 * Tracking, Animation, Duplicate, Delete, and Reset.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MaskEditorSheet(
    targetName: String,
    initialMask: LayerMaskSpec,
    onDismiss: () -> Unit,
    onApplyMask: (LayerMaskSpec) -> Unit,
    onOpenMaskKeyframe: () -> Unit = {},
    onDuplicateMaskedLayer: () -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        MaskEditorSheetContent(
            targetName = targetName,
            initialMask = initialMask,
            onApplyMask = { spec ->
                onApplyMask(spec)
                onDismiss()
            },
            onOpenMaskKeyframe = {
                onDismiss()
                onOpenMaskKeyframe()
            },
            onDuplicateMaskedLayer = onDuplicateMaskedLayer,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MaskEditorSheetContent(
    targetName: String,
    initialMask: LayerMaskSpec,
    onApplyMask: (LayerMaskSpec) -> Unit,
    onOpenMaskKeyframe: () -> Unit = {},
    onDuplicateMaskedLayer: () -> Unit = {},
) {
    var mask by remember(initialMask) { mutableStateOf(initialMask) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("mask_editor_sheet"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Mask Studio", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(
                    "Target: $targetName · Drag preview to move center",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = { mask = LayerMaskSpec.NONE },
                    shape = RoundedCornerShape(10.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("mask_reset_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset mask", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        Text("Reset", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                }
            }
        }

        // Interactive Drag-to-Position Mask Preview Canvas
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavyDeep,
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .pointerInput(mask.shape) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            if (mask.isActive && size.width > 0 && size.height > 0) {
                                val dx = dragAmount.x / size.width.toFloat()
                                val dy = dragAmount.y / size.height.toFloat()
                                mask = mask.copy(
                                    centerX = (mask.centerX + dx).coerceIn(0.05f, 0.95f),
                                    centerY = (mask.centerY + dy).coerceIn(0.05f, 0.95f),
                                )
                            }
                        }
                    }
                    .testTag("mask_interactive_canvas"),
            ) {
                val tile = 18.dp.toPx()
                val cols = (size.width / tile).toInt() + 1
                val rows = (size.height / tile).toInt() + 1
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val isLight = (r + c) % 2 == 0
                        drawRect(
                            color = if (isLight) Color(0xFF284878) else Color(0xFF1A3154),
                            topLeft = Offset(c * tile, r * tile),
                            size = Size(tile, tile),
                        )
                    }
                }
                if (mask.isActive) {
                    drawIntoCanvas { composeCanvas ->
                        LayerMaskRenderer.drawClipMaskMatte(
                            canvas = composeCanvas.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            mask = mask,
                            matteColor = android.graphics.Color.argb(215, 7, 11, 20),
                        )
                    }
                    val path = LayerMaskRenderer.buildMaskPath(size.width, size.height, mask).asComposePath()
                    drawPath(
                        path = path,
                        color = ProGold,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                        ),
                    )
                    drawCircle(
                        color = ProGold,
                        radius = 6.dp.toPx(),
                        center = Offset(size.width * mask.centerX, size.height * mask.centerY),
                    )
                }
            }
        }

        // All 8 Mask Shapes: None, Circle, Rectangle, Split/Linear, Mirror, Heart, Star, Custom
        Text("Mask Shape", style = MaterialTheme.typography.labelMedium, color = TextMuted)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MaskShape.entries.forEach { shape ->
                val selected = mask.shape == shape
                Surface(
                    onClick = { mask = mask.copy(shape = shape) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) ProGoldContainer else NavyCard,
                    border = BorderStroke(1.dp, if (selected) ProGold else NavyBorder),
                    modifier = Modifier.testTag("mask_shape_${shape.id}"),
                ) {
                    Text(
                        text = shape.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) ProGold else TextSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    )
                }
            }
        }

        if (mask.isActive) {
            // Mask Actions: Duplicate, Animate Keyframe, Delete Mask
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OverlayQuickAddChip("Mask Keyframe ◇", Icons.Rounded.Diamond, ProGold, "mask_keyframe_btn", onOpenMaskKeyframe)
                OverlayQuickAddChip("Duplicate", Icons.Rounded.ContentCopy, ElectricCyan, "mask_duplicate_btn", onDuplicateMaskedLayer)
                OverlayQuickAddChip("Delete Mask", Icons.Rounded.DeleteOutline, StatusCrimson, "mask_delete_btn") {
                    mask = LayerMaskSpec.NONE
                }
            }

            // Invert, Tracking & Animation Toggles
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, NavyBorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Invert Mask", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text("Hide inside the shape and keep outside", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = mask.inverted,
                            onCheckedChange = { mask = mask.copy(inverted = it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NavyVoid,
                                checkedTrackColor = ProGold,
                            ),
                            modifier = Modifier.testTag("mask_invert_switch"),
                        )
                    }
                    OverlaySwitchRow("Mask Tracking", mask.trackingEnabled, "mask_tracking_switch") {
                        mask = mask.copy(trackingEnabled = it)
                    }
                    OverlaySwitchRow("Mask Animation", mask.animated, "mask_animation_switch") {
                        mask = mask.copy(animated = it)
                    }
                }
            }

            ToolSliderRow(
                label = "Position X",
                valueText = "${(mask.centerX * 100f).roundToInt()}%",
                value = mask.centerX,
                valueRange = 0.05f..0.95f,
                onValueChange = { mask = mask.copy(centerX = it) },
                accent = ElectricCyan,
            )
            ToolSliderRow(
                label = "Position Y",
                valueText = "${(mask.centerY * 100f).roundToInt()}%",
                value = mask.centerY,
                valueRange = 0.05f..0.95f,
                onValueChange = { mask = mask.copy(centerY = it) },
                accent = ElectricCyan,
            )
            if (mask.shape != MaskShape.SPLIT_LINEAR) {
                ToolSliderRow(
                    label = if (mask.shape == MaskShape.CIRCLE_OVAL) "Size / Width" else "Width / Scale X",
                    valueText = "${(mask.widthFraction * 100f).roundToInt()}%",
                    value = mask.widthFraction,
                    valueRange = 0.12f..1.0f,
                    onValueChange = { mask = mask.copy(widthFraction = it) },
                    accent = ProGold,
                )
                ToolSliderRow(
                    label = if (mask.shape == MaskShape.CIRCLE_OVAL) "Scale / Height" else "Height / Scale Y",
                    valueText = "${(mask.heightFraction * 100f).roundToInt()}%",
                    value = mask.heightFraction,
                    valueRange = 0.12f..1.0f,
                    onValueChange = { mask = mask.copy(heightFraction = it) },
                    accent = ProGold,
                )
            }
            ToolSliderRow(
                label = "Rotation",
                valueText = "${mask.rotationDeg.roundToInt()}°",
                value = mask.rotationDeg,
                valueRange = -180f..180f,
                onValueChange = { mask = mask.copy(rotationDeg = it) },
                accent = ElectricBlueBright,
            )
            ToolSliderRow(
                label = "Feather / Softness",
                valueText = "${(mask.feather * 100f).roundToInt()}%",
                value = mask.feather,
                valueRange = 0f..0.60f,
                onValueChange = { mask = mask.copy(feather = it) },
                accent = ProGold,
            )
            ToolSliderRow(
                label = "Mask Opacity",
                valueText = "${(mask.opacity * 100f).roundToInt()}%",
                value = mask.opacity,
                valueRange = 0.05f..1.0f,
                onValueChange = { mask = mask.copy(opacity = it) },
                accent = ElectricCyan,
            )
        }

        Button(
            onClick = { onApplyMask(mask.clamped()) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("mask_apply_button"),
        ) {
            Text(
                text = if (mask.isActive) "Apply ${mask.shape.label} Mask" else "Remove Mask",
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
internal fun ToolSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accent: Color,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
            Text(valueText, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = NavyBorder,
            ),
        )
    }
}
