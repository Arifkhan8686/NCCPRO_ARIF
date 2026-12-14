package com.example.ui.workspace.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FilterBAndW
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GroupWork
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.net.Uri
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.data.local.MediaClipEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.AudioEqPreset
import com.example.data.model.AudioVoiceChangerPreset
import com.example.data.model.BeautyRetouchConfig
import com.example.data.model.CameraMotionPreset
import com.example.data.model.CapCutBottomMode
import com.example.data.model.CapCutMoreCategory
import com.example.data.model.CapCutPrimaryTool
import com.example.data.model.EditorTrackLane
import com.example.data.model.TrackLaneControlState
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
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusTeal
import com.example.ui.theme.StatusViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.workspace.TimelineEditState
import kotlin.math.roundToInt

/**
 * Sleek dark CapCut-style primary horizontal tool row matching the reference layout:
 * Edit -> Audio -> Text -> Overlay -> Effects -> Filters -> Adjust ->
 * Trim -> Split -> Speed -> Volume -> Fade -> Beauty -> Remove BG -> Keyframe -> Mask -> Sticker -> More
 */
@Composable
fun CapCutBottomToolbar(
    activeTool: CapCutPrimaryTool?,
    hasMedia: Boolean,
    onSelectTool: (CapCutPrimaryTool) -> Unit,
    applyNavBarPadding: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color(0xFF0D1018),
        modifier = modifier
            .fillMaxWidth()
            .testTag("capcut_bottom_toolbar"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = Color(0xFF1B2131))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (applyNavBarPadding) Modifier.navigationBarsPadding() else Modifier),
            ) {
                items(
                    items = CapCutPrimaryTool.entries,
                    key = { it.id },
                ) { tool ->
                    val isSelected = activeTool == tool
                    val enabled = when (tool) {
                        CapCutPrimaryTool.AUDIO,
                        CapCutPrimaryTool.OVERLAY,
                        CapCutPrimaryTool.TEXT,
                        CapCutPrimaryTool.STICKER,
                        CapCutPrimaryTool.MORE -> true
                        else -> hasMedia
                    }
                    val accent = toolAccentColor(tool)
                    val icon = toolIcon(tool)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .widthIn(min = 56.dp)
                            .height(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) accent.copy(alpha = 0.16f) else Color.Transparent
                            )
                            .clickable(enabled = enabled) { onSelectTool(tool) }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("capcut_tool_${tool.id}"),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tool.label,
                            tint = when {
                                !enabled -> Color(0xFF475066)
                                isSelected -> accent
                                else -> Color(0xFFEDF2FC)
                            },
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tool.label,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                !enabled -> Color(0xFF475066)
                                isSelected -> accent
                                else -> Color(0xFFB5BFD6)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sleek dark CapCut-style bottom navigation / mode strip positioned directly underneath
 * the primary horizontal tool row.
 */
@Composable
fun CapCutBottomModeBar(
    activeMode: CapCutBottomMode,
    onSelectMode: (CapCutBottomMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color(0xFF07090E),
        modifier = modifier
            .fillMaxWidth()
            .testTag("capcut_bottom_mode_bar"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = Color(0xFF171C2A))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CapCutBottomMode.entries.forEach { mode ->
                    val selected = activeMode == mode
                    val icon = when (mode) {
                        CapCutBottomMode.EDIT -> Icons.Rounded.ContentCut
                        CapCutBottomMode.AUDIO -> Icons.Rounded.MusicNote
                        CapCutBottomMode.LAYERS -> Icons.Rounded.Layers
                        CapCutBottomMode.AI_STUDIO -> Icons.Rounded.AutoFixHigh
                        CapCutBottomMode.STUDIO_3D -> Icons.Rounded.ViewInAr
                    }
                    val accent = when (mode) {
                        CapCutBottomMode.EDIT -> Color.White
                        CapCutBottomMode.AUDIO -> StatusTeal
                        CapCutBottomMode.LAYERS -> ElectricCyan
                        CapCutBottomMode.AI_STUDIO -> ProGold
                        CapCutBottomMode.STUDIO_3D -> ElectricBlueBright
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectMode(mode) }
                            .testTag("capcut_mode_${mode.id}"),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = mode.label,
                            tint = if (selected) accent else Color(0xFF7B86A0),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = mode.label,
                            fontSize = 9.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) accent else Color(0xFF7B86A0),
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(2.dp)
                                .clip(RoundedCornerShape(1.dp))
                                .background(if (selected) accent else Color.Transparent),
                        )
                    }
                }
            }
        }
    }
}

private fun toolIcon(tool: CapCutPrimaryTool): ImageVector = when (tool) {
    CapCutPrimaryTool.EDIT -> Icons.Rounded.ContentCut
    CapCutPrimaryTool.AUDIO -> Icons.Rounded.MusicNote
    CapCutPrimaryTool.TEXT -> Icons.Rounded.TextFields
    CapCutPrimaryTool.OVERLAY -> Icons.Rounded.Layers
    CapCutPrimaryTool.EFFECTS -> Icons.Rounded.AutoAwesome
    CapCutPrimaryTool.FILTERS -> Icons.Rounded.ColorLens
    CapCutPrimaryTool.ADJUST -> Icons.Rounded.Tune
    CapCutPrimaryTool.TRIM -> Icons.Rounded.Crop
    CapCutPrimaryTool.SPLIT -> Icons.Rounded.ContentCut
    CapCutPrimaryTool.SPEED -> Icons.Rounded.Speed
    CapCutPrimaryTool.VOLUME -> Icons.AutoMirrored.Rounded.VolumeUp
    CapCutPrimaryTool.FADE -> Icons.Rounded.Gradient
    CapCutPrimaryTool.BEAUTY -> Icons.Rounded.FaceRetouchingNatural
    CapCutPrimaryTool.REMOVE_BG -> Icons.Rounded.PersonRemove
    CapCutPrimaryTool.KEYFRAME -> Icons.Rounded.Diamond
    CapCutPrimaryTool.MASK -> Icons.Rounded.FilterBAndW
    CapCutPrimaryTool.STICKER -> Icons.Rounded.EmojiEmotions
    CapCutPrimaryTool.MORE -> Icons.Rounded.MoreHoriz
}

private fun toolAccentColor(tool: CapCutPrimaryTool): Color = when (tool) {
    CapCutPrimaryTool.EDIT, CapCutPrimaryTool.SPLIT, CapCutPrimaryTool.SPEED, CapCutPrimaryTool.OVERLAY, CapCutPrimaryTool.REMOVE_BG -> ElectricCyan
    CapCutPrimaryTool.AUDIO, CapCutPrimaryTool.STICKER, CapCutPrimaryTool.FADE -> StatusTeal
    CapCutPrimaryTool.TRIM, CapCutPrimaryTool.KEYFRAME, CapCutPrimaryTool.TEXT, CapCutPrimaryTool.BEAUTY -> ProGold
    CapCutPrimaryTool.VOLUME, CapCutPrimaryTool.EFFECTS -> StatusViolet
    CapCutPrimaryTool.FILTERS, CapCutPrimaryTool.ADJUST, CapCutPrimaryTool.MASK, CapCutPrimaryTool.MORE -> ElectricBlueBright
}

/**
 * Dedicated Beauty & Portrait Retouching Sheet wired to real-time live preview & Media3 export.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CapCutBeautySheet(
    clip: MediaClipEntity,
    clipCount: Int,
    onLivePreview: (VideoAdjustments) -> Unit,
    onDismiss: () -> Unit,
    onApply: (BeautyRetouchConfig, Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val baseAdj = remember(clip.id) { VideoAdjustments.fromClip(clip) }
    var beauty by remember(clip.id) { mutableStateOf(BeautyRetouchConfig()) }

    fun updateBeauty(next: BeautyRetouchConfig) {
        beauty = next
        onLivePreview(next.applyTo(baseAdj))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .testTag("capcut_beauty_sheet"),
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
                    Icon(Icons.Rounded.FaceRetouchingNatural, contentDescription = null, tint = ProGold, modifier = Modifier.size(22.dp))
                    Column {
                        Text("Beauty & Portrait", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("Skin smooth, studio glow, eye clarity & portrait lighting", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
                Surface(
                    onClick = { updateBeauty(BeautyRetouchConfig()) },
                    shape = RoundedCornerShape(10.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier.testTag("beauty_reset_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset beauty", tint = TextSecondary, modifier = Modifier.size(15.dp))
                        Text("Reset", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }

            // 1-Tap Beauty Presets
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BeautyPresetChip("Natural", "beauty_preset_natural") { updateBeauty(BeautyRetouchConfig.NATURAL_PRESET) }
                BeautyPresetChip("Studio Glow", "beauty_preset_glow") { updateBeauty(BeautyRetouchConfig.STUDIO_GLOW_PRESET) }
                BeautyPresetChip("Crisp Portrait", "beauty_preset_crisp") { updateBeauty(BeautyRetouchConfig.CRISP_PORTRAIT_PRESET) }
            }

            ToolSliderRow(
                label = "Smooth Skin",
                valueText = "${(beauty.skinSmooth * 100f).roundToInt()}%",
                value = beauty.skinSmooth,
                valueRange = 0f..1f,
                onValueChange = { updateBeauty(beauty.copy(skinSmooth = it)) },
                accent = ProGold,
            )
            ToolSliderRow(
                label = "Brighten & Tone",
                valueText = "${(beauty.brighten * 100f).roundToInt()}%",
                value = beauty.brighten,
                valueRange = 0f..1f,
                onValueChange = { updateBeauty(beauty.copy(brighten = it)) },
                accent = ElectricCyan,
            )
            ToolSliderRow(
                label = "Warm Glow",
                valueText = "${(beauty.warmGlow * 100f).roundToInt()}%",
                value = beauty.warmGlow,
                valueRange = 0f..1f,
                onValueChange = { updateBeauty(beauty.copy(warmGlow = it)) },
                accent = ProGold,
            )
            ToolSliderRow(
                label = "Face Sculpt Contrast",
                valueText = "${(beauty.faceContrast * 100f).roundToInt()}%",
                value = beauty.faceContrast,
                valueRange = 0f..1f,
                onValueChange = { updateBeauty(beauty.copy(faceContrast = it)) },
                accent = ElectricBlueBright,
            )
            ToolSliderRow(
                label = "Eye Clarity & Detail",
                valueText = "${(beauty.eyeClarity * 100f).roundToInt()}%",
                value = beauty.eyeClarity,
                valueRange = 0f..1f,
                onValueChange = { updateBeauty(beauty.copy(eyeClarity = it)) },
                accent = ElectricCyan,
            )
            ToolSliderRow(
                label = "Portrait Highlight",
                valueText = "${(beauty.portraitHighlight * 100f).roundToInt()}%",
                value = beauty.portraitHighlight,
                valueRange = 0f..1f,
                onValueChange = { updateBeauty(beauty.copy(portraitHighlight = it)) },
                accent = ProGold,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (clipCount > 1) {
                    OutlinedButton(
                        onClick = {
                            onApply(beauty, true)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ElectricCyan),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("beauty_apply_all_btn"),
                    ) {
                        Text("Apply All", color = ElectricCyan, fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = {
                        onApply(beauty, false)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                    modifier = Modifier.weight(1.3f).height(50.dp).testTag("beauty_apply_btn"),
                ) {
                    Text("Apply Beauty", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun BeautyPresetChip(label: String, testTag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = ProGoldContainer,
        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.65f)),
        modifier = Modifier.testTag(testTag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = ProGold,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

/**
 * Dedicated Fade In / Fade Out Sheet for both audio envelope & video fade-to-black transitions.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CapCutFadeSheet(
    targetLabel: String,
    initialFadeInMs: Long,
    initialFadeOutMs: Long,
    onDismiss: () -> Unit,
    onApplyFade: (fadeInMs: Long, fadeOutMs: Long, applyVideoFadeTransition: Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fadeInMs by remember(initialFadeInMs) { mutableLongStateOf(initialFadeInMs.coerceIn(0L, 4_000L)) }
    var fadeOutMs by remember(initialFadeOutMs) { mutableLongStateOf(initialFadeOutMs.coerceIn(0L, 4_000L)) }
    var applyVideoFade by remember { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .testTag("capcut_fade_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Gradient, contentDescription = null, tint = StatusTeal, modifier = Modifier.size(22.dp))
                Column {
                    Text("Fade In & Fade Out", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text("Target: $targetLabel", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0L to "Off", 300L to "0.3s", 600L to "0.6s", 1_000L to "1.0s", 2_000L to "2.0s").forEach { (ms, label) ->
                    Surface(
                        onClick = {
                            fadeInMs = ms
                            fadeOutMs = ms
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = if (fadeInMs == ms && fadeOutMs == ms) ElectricBlueContainer else NavyCard,
                        border = BorderStroke(1.dp, if (fadeInMs == ms && fadeOutMs == ms) ElectricCyan else NavyBorder),
                        modifier = Modifier.testTag("fade_preset_${ms}ms"),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (fadeInMs == ms && fadeOutMs == ms) ElectricCyan else TextPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            ToolSliderRow(
                label = "Fade In Duration",
                valueText = "${"%.1f".format(fadeInMs / 1000f)}s",
                value = fadeInMs.toFloat(),
                valueRange = 0f..4_000f,
                onValueChange = { fadeInMs = (it / 100f).roundToInt() * 100L },
                accent = ElectricCyan,
            )
            ToolSliderRow(
                label = "Fade Out Duration",
                valueText = "${"%.1f".format(fadeOutMs / 1000f)}s",
                value = fadeOutMs.toFloat(),
                valueRange = 0f..4_000f,
                onValueChange = { fadeOutMs = (it / 100f).roundToInt() * 100L },
                accent = ProGold,
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, NavyBorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Video Fade-to-Black Transition", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Text("Also apply cinematic fade transition on clip cut", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Switch(
                        checked = applyVideoFade,
                        onCheckedChange = { applyVideoFade = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = NavyVoid, checkedTrackColor = StatusTeal),
                        modifier = Modifier.testTag("fade_video_transition_switch"),
                    )
                }
            }

            Button(
                onClick = {
                    onApplyFade(fadeInMs, fadeOutMs, applyVideoFade)
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("fade_apply_btn"),
            ) {
                Text("Apply Fade", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

/**
 * Complete Categorized "More" Pro Studio Hub exposing all Media, Clip/Camera, Audio Pro,
 * Transitions/Animations, Multi-Track Timeline/Aspect Ratio, AI & Pro Tools, and Project/Export actions.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CapCutMoreToolsHubSheet(
    project: ProjectEntity,
    clips: List<MediaClipEntity>,
    activeClip: MediaClipEntity?,
    selectedAudioItem: TimelineTrackItemEntity?,
    timelineState: TimelineEditState,
    onDismiss: () -> Unit,
    // Media & Import
    onImportVideos: () -> Unit,
    onImportPhotos: () -> Unit,
    onImportAudio: () -> Unit,
    onImportPng: () -> Unit,
    onImportGif: () -> Unit,
    onImportMultiple: () -> Unit,
    onOpenMediaLibrary: () -> Unit,
    onOpenSlideshow: () -> Unit,
    // Clip, Transform & Camera
    onOpenCrop: () -> Unit,
    onOpenTransform: () -> Unit,
    onOpenAdjust: () -> Unit,
    onRotate90: () -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onToggleReverse: () -> Unit,
    onFreezeFrame: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onMergeNext: () -> Unit,
    onCopyClip: () -> Unit,
    onPasteClip: () -> Unit,
    onToggleGroup: () -> Unit,
    onApplyCameraMotion: (CameraMotionPreset) -> Unit,
    // Audio Pro
    onOpenAudioHub: () -> Unit,
    onOpenVoiceRecorder: () -> Unit,
    onOpenSoundEffects: () -> Unit,
    onExtractAudio: () -> Unit,
    onApplyAudioPro: (AudioEqPreset, AudioVoiceChangerPreset, Boolean, Boolean, Float) -> Unit,
    // Captions & Transitions
    onOpenCaptions: () -> Unit,
    onOpenTransitions: () -> Unit,
    // Track Manager & Aspect Ratio
    onSelectAspectRatio: (AspectRatioPreset) -> Unit,
    onToggleTrackLock: (EditorTrackLane) -> Unit,
    onToggleTrackHidden: (EditorTrackLane) -> Unit,
    onToggleTrackMuted: (EditorTrackLane) -> Unit,
    onToggleMagnetic: () -> Unit,
    // AI & Pro Tools
    onOpenAiStudio: () -> Unit,
    onOpenCutoutStudio: () -> Unit,
    onOpenCartoonStudio: () -> Unit,
    onOpenThreeDStudio: () -> Unit,
    onToggleProxy: () -> Unit,
    onToggleHdr: () -> Unit,
    onToggleOpticalFlow: () -> Unit,
    // Project & Export
    onOpenProjectSpecs: () -> Unit,
    onRenameProject: () -> Unit,
    onDuplicateProject: () -> Unit,
    onBackupProject: () -> Unit,
    onOpenExport: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember { mutableStateOf(CapCutMoreCategory.MEDIA_IMPORT) }
    var selectedEq by remember { mutableStateOf(AudioEqPreset.VOCAL_BOOST) }
    var selectedVoiceChanger by remember { mutableStateOf(AudioVoiceChangerPreset.ORIGINAL) }
    var audioDucking by remember { mutableStateOf(false) }
    var beatSync by remember { mutableStateOf(false) }
    var audioNr by remember { mutableFloatStateOf(0.35f) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF10141F),
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .testTag("capcut_more_hub_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("NCC PRO Studio Tools", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text("Complete media, transform, audio, tracks, AI & export tools", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }

            // Category Tabs
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CapCutMoreCategory.entries, key = { it.id }) { cat ->
                    val selected = category == cat
                    Surface(
                        onClick = { category = cat },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ElectricBlueContainer else NavyCard,
                        border = BorderStroke(1.dp, if (selected) ElectricCyan else NavyBorder),
                        modifier = Modifier.testTag("more_cat_${cat.id}"),
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) ElectricCyan else TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            when (category) {
                CapCutMoreCategory.MEDIA_IMPORT -> {
                    Text("Import Media (Zero-Permission Picker)", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MoreActionTile("Import Video", Icons.Rounded.Videocam, ElectricCyan, "more_import_video") { onDismiss(); onImportVideos() }
                        MoreActionTile("Import Photo", Icons.Rounded.Image, ProGold, "more_import_photo") { onDismiss(); onImportPhotos() }
                        MoreActionTile("Import Audio", Icons.Rounded.MusicNote, StatusViolet, "more_import_audio") { onDismiss(); onImportAudio() }
                        MoreActionTile("Import PNG", Icons.Rounded.Layers, ElectricCyan, "more_import_png") { onDismiss(); onImportPng() }
                        MoreActionTile("Import GIF", Icons.Rounded.GifBox, StatusTeal, "more_import_gif") { onDismiss(); onImportGif() }
                        MoreActionTile("Multi-Import", Icons.Rounded.AddPhotoAlternate, ElectricBlueBright, "more_import_multi") { onDismiss(); onImportMultiple() }
                        MoreActionTile("Media Library", Icons.Rounded.PhotoLibrary, ProGold, "more_media_library") { onDismiss(); onOpenMediaLibrary() }
                        MoreActionTile("Slideshow", Icons.Rounded.AutoAwesomeMotion, ElectricCyan, "more_slideshow") { onDismiss(); onOpenSlideshow() }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, NavyBorderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Media Library: ${clips.size} clip${if (clips.size == 1) "" else "s"} in project · Tap Media Library to preview, reorder, duplicate, replace, or adjust photo durations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                CapCutMoreCategory.CLIP_CAMERA -> {
                    Text("Clip Editing & Transform", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MoreActionTile("Crop Video", Icons.Rounded.Crop, ElectricCyan, "more_clip_crop") { onDismiss(); onOpenCrop() }
                        MoreActionTile("Transform", Icons.Rounded.Rotate90DegreesCw, ElectricBlueBright, "more_clip_transform") { onDismiss(); onOpenTransform() }
                        MoreActionTile("Color Adjust", Icons.Rounded.Tune, ProGold, "more_clip_adjust") { onDismiss(); onOpenAdjust() }
                        MoreActionTile("Rotate 90°", Icons.Rounded.Rotate90DegreesCw, TextPrimary, "more_clip_rotate") { onRotate90() }
                        MoreActionTile("Flip H", Icons.Rounded.Flip, ElectricCyan, "more_clip_fliph") { onFlipH() }
                        MoreActionTile("Flip V", Icons.Rounded.Flip, ElectricCyan, "more_clip_flipv") { onFlipV() }
                        MoreActionTile("Reverse", Icons.Rounded.FastRewind, ProGold, "more_clip_reverse") { onToggleReverse() }
                        MoreActionTile("Freeze Frame", Icons.Rounded.AcUnit, StatusTeal, "more_clip_freeze") { onFreezeFrame() }
                        MoreActionTile("Merge Clips", Icons.Rounded.MergeType, ElectricBlueBright, "more_clip_merge") { onMergeNext() }
                        MoreActionTile("Duplicate", Icons.Rounded.ContentCopy, ProGold, "more_clip_dup") { onDuplicate() }
                        MoreActionTile("Copy", Icons.Rounded.ContentCopy, TextPrimary, "more_clip_copy") { onCopyClip() }
                        MoreActionTile("Paste", Icons.Rounded.ContentPaste, ElectricCyan, "more_clip_paste") { onPasteClip() }
                        MoreActionTile("Group", Icons.Rounded.GroupWork, StatusViolet, "more_clip_group") { onToggleGroup() }
                        MoreActionTile("Delete", Icons.Rounded.DeleteOutline, StatusCrimson, "more_clip_delete") { onDelete() }
                    }
                    Text("Camera Movement, Stabilization & Auto Reframe", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CameraMotionPreset.entries.forEach { preset ->
                            Surface(
                                onClick = {
                                    onApplyCameraMotion(preset)
                                    onDismiss()
                                },
                                enabled = activeClip != null,
                                shape = RoundedCornerShape(10.dp),
                                color = NavyCard,
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("more_cam_${preset.id}"),
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }

                CapCutMoreCategory.AUDIO_PRO -> {
                    Text("Audio Tools, Voiceover & SFX", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MoreActionTile("Audio Hub", Icons.Rounded.MusicNote, StatusViolet, "more_audio_hub") { onDismiss(); onOpenAudioHub() }
                        MoreActionTile("Voiceover", Icons.Rounded.Mic, StatusCrimson, "more_audio_voice") { onDismiss(); onOpenVoiceRecorder() }
                        MoreActionTile("Sound FX", Icons.Rounded.GraphicEq, ElectricCyan, "more_audio_sfx") { onDismiss(); onOpenSoundEffects() }
                        MoreActionTile("Extract Audio", Icons.Rounded.AudioFile, ProGold, "more_audio_extract") { onExtractAudio(); onDismiss() }
                        MoreActionTile("Auto Captions", Icons.Rounded.ClosedCaption, ElectricCyan, "more_audio_captions") { onDismiss(); onOpenCaptions() }
                    }
                    Text("Audio Equalizer & Voice Changer", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AudioEqPreset.entries.forEach { eq ->
                            val sel = selectedEq == eq
                            Surface(
                                onClick = { selectedEq = eq },
                                shape = RoundedCornerShape(9.dp),
                                color = if (sel) ProGoldContainer else NavyCard,
                                border = BorderStroke(1.dp, if (sel) ProGold else NavyBorder),
                            ) {
                                Text(eq.label, style = MaterialTheme.typography.labelSmall, color = if (sel) ProGold else TextSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                            }
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AudioVoiceChangerPreset.entries.forEach { vc ->
                            val sel = selectedVoiceChanger == vc
                            Surface(
                                onClick = { selectedVoiceChanger = vc },
                                shape = RoundedCornerShape(9.dp),
                                color = if (sel) ElectricBlueContainer else NavyCard,
                                border = BorderStroke(1.dp, if (sel) ElectricCyan else NavyBorder),
                            ) {
                                Text(vc.label, style = MaterialTheme.typography.labelSmall, color = if (sel) ElectricCyan else TextSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                            }
                        }
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = NavyCard, border = BorderStroke(1.dp, NavyBorderSubtle), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OverlaySwitchRow("Audio Ducking (Auto-Lower Music)", audioDucking, "more_audio_ducking_switch") { audioDucking = it }
                            OverlaySwitchRow("Beat Detection & Beat Sync", beatSync, "more_audio_beat_switch") { beatSync = it }
                        }
                    }
                    ToolSliderRow(
                        label = "Noise Reduction",
                        valueText = "${(audioNr * 100f).roundToInt()}%",
                        value = audioNr,
                        valueRange = 0f..1f,
                        onValueChange = { audioNr = it },
                        accent = ElectricCyan,
                    )
                    Button(
                        onClick = {
                            onApplyAudioPro(selectedEq, selectedVoiceChanger, audioDucking, beatSync, audioNr)
                            onDismiss()
                        },
                        enabled = activeClip != null || selectedAudioItem != null,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("more_audio_pro_apply"),
                    ) {
                        Text("Apply Audio Pro Enhancement", fontWeight = FontWeight.Bold)
                    }
                }

                CapCutMoreCategory.TRANSITIONS -> {
                    Text("Transitions & Motion Animations", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MoreActionTile("Transitions", Icons.Rounded.AutoAwesomeMotion, ProGold, "more_open_transitions") { onDismiss(); onOpenTransitions() }
                        MoreActionTile("Captions/Sub", Icons.Rounded.ClosedCaption, ElectricCyan, "more_open_captions") { onDismiss(); onOpenCaptions() }
                        MoreActionTile("Zoom In Anim", Icons.Rounded.AutoAwesome, ElectricCyan, "more_anim_zoom_in") { onApplyCameraMotion(CameraMotionPreset.ZOOM_IN); onDismiss() }
                        MoreActionTile("Shake Anim", Icons.Rounded.AutoAwesome, ProGold, "more_anim_shake") { onApplyCameraMotion(CameraMotionPreset.CAMERA_SHAKE); onDismiss() }
                        MoreActionTile("Pan Motion", Icons.Rounded.AutoAwesome, ElectricBlueBright, "more_anim_pan") { onApplyCameraMotion(CameraMotionPreset.PAN_RIGHT); onDismiss() }
                    }
                }

                CapCutMoreCategory.TIMELINE_RATIO -> {
                    Text("Aspect Ratio Canvas (9:16 · 16:9 · 1:1 · 4:5 · Custom)", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    val activeRatio = AspectRatioPreset.fromId(project.aspectRatio)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AspectRatioPreset.entries.forEach { preset ->
                            val selected = preset == activeRatio
                            Surface(
                                onClick = { onSelectAspectRatio(preset) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) ProGoldContainer else NavyCard,
                                border = BorderStroke(1.dp, if (selected) ProGold else NavyBorder),
                                modifier = Modifier.testTag("more_ratio_${preset.id}"),
                            ) {
                                Text(
                                    text = "${preset.label} · ${preset.platformHint}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) ProGold else TextPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }

                    Text("Multi-Track Manager (Lock · Hide · Mute)", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        EditorTrackLane.entries.forEach { lane ->
                            val ctrl = timelineState.trackControls[lane] ?: TrackLaneControlState(lane)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = NavyCard,
                                border = BorderStroke(1.dp, NavyBorderSubtle),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("${lane.shortCode} · ${lane.label}", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                    Row {
                                        IconButton(
                                            onClick = { onToggleTrackLock(lane) },
                                            modifier = Modifier.size(38.dp).testTag("track_lock_${lane.id}"),
                                        ) {
                                            Icon(
                                                if (ctrl.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                                contentDescription = "Lock ${lane.label}",
                                                tint = if (ctrl.isLocked) ProGold else TextMuted,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { onToggleTrackHidden(lane) },
                                            modifier = Modifier.size(38.dp).testTag("track_hide_${lane.id}"),
                                        ) {
                                            Icon(
                                                if (ctrl.isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = "Hide ${lane.label}",
                                                tint = if (ctrl.isHidden) StatusCrimson else ElectricCyan,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { onToggleTrackMuted(lane) },
                                            modifier = Modifier.size(38.dp).testTag("track_mute_${lane.id}"),
                                        ) {
                                            Icon(
                                                if (ctrl.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = "Mute ${lane.label}",
                                                tint = if (ctrl.isMuted) StatusCrimson else TextSecondary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(shape = RoundedCornerShape(10.dp), color = NavyCard, border = BorderStroke(1.dp, NavyBorderSubtle), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Link, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                                Text("Magnetic Timeline & Clip Snapping", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            }
                            Switch(
                                checked = timelineState.magneticSnapEnabled,
                                onCheckedChange = { onToggleMagnetic() },
                                colors = SwitchDefaults.colors(checkedThumbColor = NavyVoid, checkedTrackColor = ProGold),
                            )
                        }
                    }
                }

                CapCutMoreCategory.AI_PRO -> {
                    Text("AI Tools & Advanced Studios", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MoreActionTile("AI Studio Hub", Icons.Rounded.AutoAwesome, ProGold, "more_ai_studio") { onDismiss(); onOpenAiStudio() }
                        MoreActionTile("Reel Cutout", Icons.Rounded.AutoFixHigh, ElectricCyan, "more_reel_cutout") { onDismiss(); onOpenCutoutStudio() }
                        MoreActionTile("3D Studio", Icons.Rounded.ViewInAr, ElectricCyan, "more_3d_studio") { onDismiss(); onOpenThreeDStudio() }
                        MoreActionTile("Cartoon Pro", Icons.Rounded.Face, ProGold, "more_cartoon_studio") { onDismiss(); onOpenCartoonStudio() }
                        MoreActionTile("PiP Overlay", Icons.Rounded.PictureInPictureAlt, ElectricBlueBright, "more_pip_overlay") { onDismiss(); onImportVideos() }
                        MoreActionTile("Multi-Cam", Icons.Rounded.Cameraswitch, StatusTeal, "more_multicam") { onDismiss(); onImportMultiple() }
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = NavyCard, border = BorderStroke(1.dp, NavyBorderSubtle), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OverlaySwitchRow("Proxy Editing (Smooth 4K Scrub)", timelineState.proxyEditingEnabled, "more_pro_proxy_switch") { onToggleProxy() }
                            OverlaySwitchRow("HDR10 Processing Pipeline", timelineState.hdrPreviewEnabled, "more_pro_hdr_switch") { onToggleHdr() }
                            OverlaySwitchRow("Optical Flow & Frame Interpolation", timelineState.opticalFlowEnabled, "more_pro_optflow_switch") { onToggleOpticalFlow() }
                        }
                    }
                }

                CapCutMoreCategory.PROJECT_EXPORT -> {
                    Text("Project Management & Export Pipeline", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MoreActionTile("Project Specs", Icons.Rounded.Settings, ElectricCyan, "more_proj_specs") { onDismiss(); onOpenProjectSpecs() }
                        MoreActionTile("Rename", Icons.Rounded.DriveFileRenameOutline, TextPrimary, "more_proj_rename") { onDismiss(); onRenameProject() }
                        MoreActionTile("Duplicate", Icons.Rounded.ContentCopy, ProGold, "more_proj_dup") { onDismiss(); onDuplicateProject() }
                        MoreActionTile("Backup JSON", Icons.Rounded.Backup, StatusEmerald, "more_proj_backup") { onBackupProject(); onDismiss() }
                        MoreActionTile("Export Studio", Icons.Rounded.Publish, ProGold, "more_proj_export") { onDismiss(); onOpenExport() }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ProGoldContainer,
                        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Mandatory 3-second branded outro (NCC PRO · ARIF SKP) is automatically appended to every exported video (720p/1080p/1440p/4K · 24/30/60 FPS).",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun MoreActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorder),
        modifier = Modifier
            .widthIn(min = 96.dp)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * CapCut-style Cover Selector Sheet: choose a frame from any timeline clip or pick
 * a custom cover image via the zero-permission Android Photo Picker.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapCutCoverPickerSheet(
    currentCoverUri: String?,
    clips: List<MediaClipEntity>,
    onPickCustomPhoto: () -> Unit,
    onSelectClipAsCover: (MediaClipEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
                .testTag("capcut_cover_picker_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Video Cover",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text(
                        text = "Select a timeline clip thumbnail or upload a custom cover photo",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            if (clips.isNotEmpty()) {
                Text("Select from Timeline Clips", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(items = clips, key = { it.id }) { clip ->
                        val isCurrent = currentCoverUri == clip.uri
                        Surface(
                            onClick = {
                                onSelectClipAsCover(clip)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = NavyCard,
                            border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) ElectricCyan else NavyBorder),
                            modifier = Modifier
                                .size(width = 88.dp, height = 104.dp)
                                .testTag("cover_clip_option_${clip.id}"),
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                AsyncImage(
                                    model = Uri.parse(clip.uri),
                                    contentDescription = clip.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(104.dp),
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.6f),
                                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                                ) {
                                    Text(
                                        text = clip.displayName,
                                        fontSize = 9.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onDismiss()
                    onPickCustomPhoto()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = NavyVoid),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("cover_upload_custom_btn"),
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Upload Custom Cover Photo", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

