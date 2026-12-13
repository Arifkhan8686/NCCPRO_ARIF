package com.example.ui.workspace.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.TimeFormatter
import com.example.data.local.MediaClipEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.CutoutMotionPreset
import com.example.data.model.ReelCutoutAccents
import com.example.data.model.ReelCutoutStyle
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
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Payload returned when user commits a Reel Cutout Effect layer to the OVL timeline track.
 */
data class ReelCutoutCommitRequest(
    val styledCutoutBitmap: Bitmap,
    val style: ReelCutoutStyle,
    val motion: CutoutMotionPreset,
    val accentArgb: Long,
    val startMs: Long,
    val durationMs: Long,
    val posX: Float,
    val posY: Float,
    val scale: Float,
    val editingItemId: Long? = null,
)

/**
 * Reel Cutout Studio Sheet:
 * - Extracts the foreground subject from the active clip frame (at playhead) or any picked photo
 *   using ML Kit Selfie Segmentation with automatic smart fallback so it never crashes.
 * - Previews 5 trending Reels cutout presets (Clean Cutout, Floating Cutout, Neon Rim,
 *   Shadow Pop, Duplicated Subject) with customizable rim accents, keyframe motion, scale/position,
 *   and timeline segment duration on the OVL track.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReelCutoutSheet(
    activeClip: MediaClipEntity?,
    activeClipOffsetMs: Long,
    playheadMs: Long,
    editingOverlayItem: TimelineTrackItemEntity? = null,
    onDismiss: () -> Unit,
    onCommitCutout: (ReelCutoutCommitRequest) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedStyle by remember(editingOverlayItem?.id) {
        mutableStateOf(
            editingOverlayItem?.let { ReelCutoutStyle.fromId(it.cutoutStyleId) }
                ?.takeIf { it != ReelCutoutStyle.NONE }
                ?: ReelCutoutStyle.NEON_RIM
        )
    }
    var selectedMotion by remember(editingOverlayItem?.id) {
        mutableStateOf(
            editingOverlayItem?.let { CutoutMotionPreset.fromId(it.cutoutMotionId) }
                ?: selectedStyle.defaultMotion
        )
    }
    var accentArgb by remember(editingOverlayItem?.id) {
        mutableLongStateOf(editingOverlayItem?.cutoutAccentArgb ?: ReelCutoutAccents.swatches.first().argb)
    }
    var outlineStrength by remember { mutableFloatStateOf(0.70f) }
    var segmentDurationMs by remember(editingOverlayItem?.id) {
        mutableLongStateOf(editingOverlayItem?.durationMs?.coerceIn(1_000L, 10_000L) ?: 3_500L)
    }
    var posX by remember(editingOverlayItem?.id) {
        mutableFloatStateOf(editingOverlayItem?.posX ?: 0.50f)
    }
    var posY by remember(editingOverlayItem?.id) {
        mutableFloatStateOf(editingOverlayItem?.posY ?: 0.52f)
    }
    var scale by remember(editingOverlayItem?.id) {
        mutableFloatStateOf(editingOverlayItem?.scale ?: 1.0f)
    }

    var isSegmenting by remember { mutableStateOf(false) }
    var usedMlKit by remember { mutableStateOf(false) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var isolatedSubjectBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var styledPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    fun runCutoutExtractionFromBitmap(source: Bitmap, sourceLabel: String) {
        scope.launch {
            isSegmenting = true
            statusNote = "Separating subject from $sourceLabel…"
            val extraction = ReelCutoutEngine.extractSubjectCutout(source, preferMlKit = true)
            isolatedSubjectBitmap = extraction.isolatedSubjectBitmap
            usedMlKit = extraction.usedMlKit
            statusNote = if (extraction.usedMlKit) {
                "ML Kit Subject Cutout ready"
            } else {
                "Smart On-Device Cutout ready"
            }
            isSegmenting = false
        }
    }

    fun extractFromActivePlayhead() {
        val clip = activeClip
        if (clip == null) {
            statusNote = "Pick a photo below or import a clip to extract subject"
            return
        }
        scope.launch {
            isSegmenting = true
            statusNote = "Capturing frame at playhead…"
            val bmp = ReelCutoutEngine.loadBitmapFromClip(context, clip, activeClipOffsetMs)
            if (bmp != null) {
                runCutoutExtractionFromBitmap(bmp, clip.displayName)
            } else {
                isSegmenting = false
                statusNote = "Could not capture frame — pick a subject photo instead"
            }
        }
    }

    val subjectPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                scope.launch {
                    isSegmenting = true
                    statusNote = "Loading selected subject photo…"
                    val bmp = ReelCutoutEngine.loadBitmapFromUri(context, uri)
                    if (bmp != null) {
                        runCutoutExtractionFromBitmap(bmp, "selected photo")
                    } else {
                        isSegmenting = false
                        statusNote = "Unable to decode selected image"
                    }
                }
            }
        },
    )

    // Auto-extract subject on sheet open (from existing overlay if editing, else from active playhead clip)
    LaunchedEffect(editingOverlayItem?.id, activeClip?.id) {
        if (editingOverlayItem != null && editingOverlayItem.content.isNotBlank()) {
            isSegmenting = true
            val existing = ReelCutoutEngine.loadBitmapFromUri(context, Uri.parse(editingOverlayItem.content))
            if (existing != null) {
                isolatedSubjectBitmap = existing
                statusNote = "Loaded existing cutout layer"
                isSegmenting = false
            } else {
                extractFromActivePlayhead()
            }
        } else if (activeClip != null) {
            extractFromActivePlayhead()
        }
    }

    // Re-composite styled cutout bitmap live whenever style/accent/strength changes
    LaunchedEffect(isolatedSubjectBitmap, selectedStyle, accentArgb, outlineStrength) {
        val subject = isolatedSubjectBitmap ?: return@LaunchedEffect
        styledPreviewBitmap = withContext(Dispatchers.Default) {
            ReelCutoutEngine.renderStyledCutout(
                isolatedSubject = subject,
                style = selectedStyle,
                accentArgb = accentArgb,
                outlineStrength = outlineStrength,
            )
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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Reel Cutout Studio",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                    }
                    Text(
                        text = statusNote ?: "Isolate subject & layer Reels cutout over OVL track",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (usedMlKit) StatusEmerald else ProGold,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ElectricBlueContainer,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = "OVL · ${selectedStyle.shortBadge}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Live Cutout Preview Viewport (with transparency checkerboard)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavyDeep,
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .testTag("reel_cutout_preview_box"),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    // Subtle dark studio transparency checkerboard
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val tile = 18f
                        val cols = (size.width / tile).toInt() + 1
                        val rows = (size.height / tile).toInt() + 1
                        for (r in 0 until rows) {
                            for (c in 0 until cols) {
                                val isDark = (r + c) % 2 == 0
                                drawRect(
                                    color = if (isDark) Color(0xFF0A1124) else Color(0xFF131D38),
                                    topLeft = Offset(c * tile, r * tile),
                                    size = Size(tile, tile),
                                )
                            }
                        }
                    }

                    val previewBmp = styledPreviewBitmap
                    if (isSegmenting) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                color = ElectricCyan,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = "Extracting subject mask…",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                            )
                        }
                    } else if (previewBmp != null && !previewBmp.isRecycled) {
                        Image(
                            bitmap = previewBmp.asImageBitmap(),
                            contentDescription = "Reel cutout preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ProGold, modifier = Modifier.size(28.dp))
                            Text("Extract from Playhead or Pick Subject Photo", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        }
                    }
                }
            }

            // Source Controls: Extract from Playhead OR Pick Subject Photo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { extractFromActivePlayhead() },
                    enabled = activeClip != null && !isSegmenting,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("cutout_extract_playhead_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ElectricBlueBright, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("From Playhead", fontSize = 12.sp, color = TextPrimary)
                }

                OutlinedButton(
                    onClick = {
                        subjectPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isSegmenting,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("cutout_pick_photo_button"),
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Subject Photo", fontSize = 12.sp, color = ProGold)
                }
            }

            // 5 Cutout Style Presets
            Text("Cutout Effect Style", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(ReelCutoutStyle.selectableStyles) { style ->
                    val isSelected = selectedStyle == style
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) ElectricBlueContainer else NavyCard,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) ElectricCyan else NavyBorderSubtle,
                        ),
                        modifier = Modifier
                            .width(126.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedStyle = style
                                selectedMotion = style.defaultMotion
                            }
                            .testTag("cutout_style_${style.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) TextPrimary else TextSecondary,
                                maxLines = 1,
                            )
                            Text(
                                text = style.shortBadge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) ElectricCyan else ProGold,
                            )
                        }
                    }
                }
            }

            // Accent / Rim Color Swatches & Rim Intensity
            if (selectedStyle != ReelCutoutStyle.CLEAN_CUTOUT) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Rim / Echo Accent", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReelCutoutAccents.swatches.forEach { swatch ->
                                    val isChosen = accentArgb == swatch.argb
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color(swatch.argb))
                                            .border(
                                                width = if (isChosen) 2.5.dp else 1.dp,
                                                color = if (isChosen) Color.White else NavyBorder,
                                                shape = CircleShape,
                                            )
                                            .clickable { accentArgb = swatch.argb }
                                            .testTag("cutout_accent_${swatch.id}"),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Effect Strength", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("${(outlineStrength * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ProGold)
                        }
                        Slider(
                            value = outlineStrength,
                            onValueChange = { outlineStrength = it },
                            valueRange = 0.25f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricCyan),
                        )
                    }
                }
            }

            // Keyframe Motion Presets
            Text("Cutout Keyframe Motion", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CutoutMotionPreset.entries.forEach { motion ->
                    val selected = selectedMotion == motion
                    FilterChip(
                        selected = selected,
                        onClick = { selectedMotion = motion },
                        label = { Text(motion.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = NavyCard,
                            labelColor = TextSecondary,
                            selectedContainerColor = ProGoldContainer,
                            selectedLabelColor = ProGold,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = NavyBorder,
                            selectedBorderColor = ProGold,
                        ),
                        modifier = Modifier.testTag("cutout_motion_${motion.id}"),
                    )
                }
            }

            // Segment Timing, Scale & Placement on OVL Track
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, NavyBorderSubtle),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "OVL Segment @ ${TimeFormatter.formatDuration(editingOverlayItem?.startMs ?: playheadMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                        Text(
                            text = "Duration: ${"%.1f".format(segmentDurationMs / 1000f)}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = ProGold,
                        )
                    }
                    Slider(
                        value = segmentDurationMs.toFloat(),
                        onValueChange = { segmentDurationMs = it.toLong() },
                        valueRange = 1_000f..10_000f,
                        colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ElectricBlue),
                        modifier = Modifier.testTag("cutout_duration_slider"),
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Subject Scale", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text("${(scale * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ElectricBlueBright)
                    }
                    Slider(
                        value = scale,
                        onValueChange = { scale = it },
                        valueRange = 0.45f..1.80f,
                        colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricBlue),
                        modifier = Modifier.testTag("cutout_scale_slider"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("X: ${(posX * 100).toInt()}%", fontSize = 10.sp, color = TextMuted)
                            Slider(
                                value = posX,
                                onValueChange = { posX = it },
                                valueRange = 0.15f..0.85f,
                                colors = SliderDefaults.colors(thumbColor = ElectricBlueBright, activeTrackColor = ElectricBlue),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Y: ${(posY * 100).toInt()}%", fontSize = 10.sp, color = TextMuted)
                            Slider(
                                value = posY,
                                onValueChange = { posY = it },
                                valueRange = 0.18f..0.85f,
                                colors = SliderDefaults.colors(thumbColor = ElectricBlueBright, activeTrackColor = ElectricBlue),
                            )
                        }
                    }
                }
            }

            // Primary Commit Button
            Button(
                onClick = {
                    val bmp = styledPreviewBitmap ?: isolatedSubjectBitmap ?: return@Button
                    onCommitCutout(
                        ReelCutoutCommitRequest(
                            styledCutoutBitmap = bmp,
                            style = selectedStyle,
                            motion = selectedMotion,
                            accentArgb = accentArgb,
                            startMs = editingOverlayItem?.startMs ?: playheadMs,
                            durationMs = segmentDurationMs,
                            posX = posX,
                            posY = posY,
                            scale = scale,
                            editingItemId = editingOverlayItem?.id,
                        )
                    )
                    onDismiss()
                },
                enabled = styledPreviewBitmap != null && !isSegmenting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("apply_reel_cutout_button"),
            ) {
                Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (editingOverlayItem != null) "Update Cutout on OVL Track" else "Add Cutout to OVL Track",
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
