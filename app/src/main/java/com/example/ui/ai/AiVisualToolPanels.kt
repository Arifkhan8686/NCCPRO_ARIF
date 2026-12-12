package com.example.ui.ai

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiBackdropPreset
import com.example.ai.AiColorEnhancementPlan
import com.example.ai.AiOperationState
import com.example.ai.AiStudioCatalog
import com.example.data.local.MediaClipEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.StudioEffectsCatalog
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiImageGenPanel(
    state: AiStudioUiState,
    inWorkspace: Boolean,
    defaultAspectRatio: AspectRatioPreset,
    onGenerate: (String, com.example.ai.AiImageStylePreset?, AspectRatioPreset, Boolean) -> Unit,
    onAddToTimeline: (Bitmap, String) -> Unit,
    onAddAsOverlay: ((Bitmap, String) -> Unit)?,
) {
    var prompt by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf(AiStudioCatalog.imageStyles.first()) }
    var selectedRatio by remember { mutableStateOf(defaultAspectRatio) }
    var useProModel by remember { mutableStateOf(false) }

    val quickPrompts = listOf(
        "Cinematic night highway in Tokyo with electric blue rain reflections",
        "Luxury dark navy film studio with dramatic golden rim light",
        "Aerial drone shot over glowing snow peaks at sunset",
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("Describe the image to generate") },
            placeholder = { Text("e.g., Moody cyberpunk rooftop overlooking neon skyline…") },
            minLines = 3,
            maxLines = 4,
            colors = aiTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_image_gen_prompt_input"),
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            quickPrompts.forEach { sample ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { prompt = sample },
                ) {
                    Text(
                        text = sample.take(34) + "…",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Text("Visual Style", style = MaterialTheme.typography.labelMedium, color = TextMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AiStudioCatalog.imageStyles.forEach { style ->
                val selected = selectedStyle.id == style.id
                FilterChip(
                    selected = selected,
                    onClick = { selectedStyle = style },
                    label = { Text(style.label) },
                    colors = aiChipColors(),
                    border = aiChipBorder(selected),
                )
            }
        }

        Text("Frame Ratio", style = MaterialTheme.typography.labelMedium, color = TextMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                AspectRatioPreset.RATIO_9_16,
                AspectRatioPreset.RATIO_16_9,
                AspectRatioPreset.RATIO_1_1,
                AspectRatioPreset.RATIO_4_5,
            ).forEach { ratio ->
                val selected = selectedRatio == ratio
                FilterChip(
                    selected = selected,
                    onClick = { selectedRatio = ratio },
                    label = { Text(ratio.label) },
                    colors = aiChipColors(),
                    border = aiChipBorder(selected),
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavyCard,
            border = BorderStroke(1.dp, NavyBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (useProModel) "Gemini Pro Image (Studio Quality)" else "Nano Banana 2.1 (Fast Studio)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = if (useProModel) "Highest fidelity & sharp typography" else "Optimized for rapid B-roll & visuals",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
                Switch(
                    checked = useProModel,
                    onCheckedChange = { useProModel = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NavyDeep,
                        checkedTrackColor = ProGold,
                    ),
                )
            }
        }

        val isLoading = state.imageGenState is AiOperationState.Loading
        Button(
            onClick = { onGenerate(prompt, selectedStyle, selectedRatio, useProModel) },
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("ai_image_gen_run_button"),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("Generate AI Image", fontWeight = FontWeight.Bold)
        }

        when (val op = state.imageGenState) {
            is AiOperationState.Loading -> AiLoadingShimmerCard(op.statusMessage)
            is AiOperationState.Error -> AiErrorBanner(
                message = op.message,
                onRetry = { onGenerate(prompt, selectedStyle, selectedRatio, useProModel) },
            )
            is AiOperationState.Success -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(NavyDeep),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = op.data.asImageBitmap(),
                        contentDescription = "AI generated image",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            val label = prompt.trim().take(24).ifBlank { "AI Visual" }
                            onAddToTimeline(op.data, "AI · $label")
                        },
                        enabled = !state.isSavingToProject,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyDeep),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ai_image_gen_apply_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(if (inWorkspace) "Add to V1 Track" else "Open in Editor", fontWeight = FontWeight.Bold)
                    }
                    if (inWorkspace && onAddAsOverlay != null) {
                        OutlinedButton(
                            onClick = {
                                val label = prompt.trim().take(20).ifBlank { "AI Overlay" }
                                onAddAsOverlay(op.data, "OV · $label")
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ElectricBlue),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Layers, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Add Overlay", color = TextPrimary)
                        }
                    }
                }
            }
            AiOperationState.Idle -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiBackgroundRemoverPanel(
    state: AiStudioUiState,
    inWorkspace: Boolean,
    hasActiveClip: Boolean,
    onPickFromGallery: () -> Unit,
    onUseActiveClip: () -> Unit,
    onRunRemove: (AiBackdropPreset?, String) -> Unit,
    onInsertResult: (Bitmap, String, Boolean) -> Unit,
    onInsertAsOverlay: ((Bitmap, String) -> Unit)? = null,
) {
    var selectedPreset by remember { mutableStateOf(AiStudioCatalog.backdropPresets.first()) }
    var customBackdrop by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AiSourceFrameCard(
            sourceBitmap = state.sourceBitmap,
            sourceLabel = state.sourceLabel,
            hasActiveClip = hasActiveClip,
            onPickFromGallery = onPickFromGallery,
            onUseActiveClip = onUseActiveClip,
        )

        Text("Replacement Backdrop", style = MaterialTheme.typography.labelMedium, color = TextMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AiStudioCatalog.backdropPresets.forEach { preset ->
                val selected = customBackdrop.isBlank() && selectedPreset.id == preset.id
                FilterChip(
                    selected = selected,
                    onClick = {
                        customBackdrop = ""
                        selectedPreset = preset
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(preset.swatchArgb)),
                        )
                    },
                    label = { Text(preset.label) },
                    colors = aiChipColors(),
                    border = aiChipBorder(selected),
                )
            }
        }

        OutlinedTextField(
            value = customBackdrop,
            onValueChange = { customBackdrop = it },
            label = { Text("Or describe a custom AI background (optional)") },
            placeholder = { Text("e.g., Sunset beach pier with soft golden bokeh") },
            singleLine = true,
            colors = aiTextFieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )

        val isLoading = state.bgRemoveState is AiOperationState.Loading
        Button(
            onClick = { onRunRemove(selectedPreset, customBackdrop) },
            enabled = !isLoading && state.sourceBitmap != null,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("ai_bg_remove_run_button"),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("Remove & Replace Background", fontWeight = FontWeight.Bold)
        }

        when (val op = state.bgRemoveState) {
            is AiOperationState.Loading -> AiLoadingShimmerCard(op.statusMessage)
            is AiOperationState.Error -> AiErrorBanner(
                message = op.message,
                onRetry = { onRunRemove(selectedPreset, customBackdrop) },
            )
            is AiOperationState.Success -> {
                AiBeforeAfterPreview(beforeBitmap = state.sourceBitmap, afterBitmap = op.data)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onInsertResult(op.data, "BG Cut · ${selectedPreset.label}", false) },
                        enabled = !state.isSavingToProject,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyDeep),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ai_bg_remove_apply_button"),
                    ) {
                        Text(if (inWorkspace) "Add to Timeline" else "Open in Editor", fontWeight = FontWeight.Bold)
                    }
                    if (inWorkspace && state.sourceClipId != null) {
                        OutlinedButton(
                            onClick = { onInsertResult(op.data, "BG Cut · ${selectedPreset.label}", true) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ElectricBlue),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text("Replace Clip", color = TextPrimary)
                        }
                    }
                }
                if (inWorkspace && onInsertAsOverlay != null) {
                    OutlinedButton(
                        onClick = { onInsertAsOverlay(op.data, "BG Overlay · ${selectedPreset.label}") },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Insert as Overlay (PiP) Layer", color = ProGold)
                    }
                }
            }
            AiOperationState.Idle -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiObjectRemovalPanel(
    state: AiStudioUiState,
    inWorkspace: Boolean,
    hasActiveClip: Boolean,
    onPickFromGallery: () -> Unit,
    onUseActiveClip: () -> Unit,
    onRunRemoveObject: (String, Pair<Float, Float>?) -> Unit,
    onInsertResult: (Bitmap, String, Boolean) -> Unit,
) {
    var objectText by remember { mutableStateOf("") }
    var targetPoint by remember(state.sourceBitmap) { mutableStateOf<Pair<Float, Float>?>(null) }
    val suggestions = listOf(
        "people in the background",
        "power lines and poles",
        "trash can and clutter",
        "text watermark or logo",
        "microphone stand",
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AiSourceFrameCard(
            sourceBitmap = state.sourceBitmap,
            sourceLabel = state.sourceLabel,
            hasActiveClip = hasActiveClip,
            onPickFromGallery = onPickFromGallery,
            onUseActiveClip = onUseActiveClip,
        )

        // Interactive tap-to-pinpoint reticle on the source frame for razor-sharp object targeting
        val srcBmp = state.sourceBitmap
        if (srcBmp != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, NavyBorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = targetPoint?.let { (x, y) ->
                                "Target pinned at (${(x * 100).toInt()}%, ${(y * 100).toInt()}%)"
                            } ?: "Optional: Tap on the object below to pinpoint it",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (targetPoint != null) ProGold else TextSecondary,
                        )
                        if (targetPoint != null) {
                            Text(
                                text = "Clear Pin",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ElectricBlue,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { targetPoint = null }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio((srcBmp.width.toFloat() / srcBmp.height.coerceAtLeast(1)).coerceIn(0.65f, 1.85f))
                            .clip(RoundedCornerShape(12.dp))
                            .background(NavyDeep)
                            .pointerInput(srcBmp) {
                                detectTapGestures { offset ->
                                    val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    targetPoint = nx to ny
                                }
                            }
                            .testTag("ai_object_pinpoint_canvas"),
                    ) {
                        Image(
                            bitmap = srcBmp.asImageBitmap(),
                            contentDescription = "Tap to pinpoint object to erase",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize(),
                        )
                        targetPoint?.let { (nx, ny) ->
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = nx * size.width
                                val cy = ny * size.height
                                drawCircle(
                                    color = Color(0x55FF4D6D),
                                    radius = 28.dp.toPx(),
                                    center = Offset(cx, cy),
                                )
                                drawCircle(
                                    color = Color(0xFFFF4D6D),
                                    radius = 28.dp.toPx(),
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 2.5.dp.toPx()),
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 4.dp.toPx(),
                                    center = Offset(cx, cy),
                                )
                            }
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = objectText,
            onValueChange = { objectText = it },
            label = { Text("What should AI erase from this frame?") },
            placeholder = { Text("e.g., Remove the person walking on the right side") },
            minLines = 2,
            maxLines = 3,
            colors = aiTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_object_remove_input"),
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            suggestions.forEach { hint ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { objectText = hint },
                ) {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
        }

        val isLoading = state.objectRemoveState is AiOperationState.Loading
        Button(
            onClick = { onRunRemoveObject(objectText, targetPoint) },
            enabled = !isLoading && state.sourceBitmap != null && objectText.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("ai_object_remove_run_button"),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("Erase Object with AI", fontWeight = FontWeight.Bold)
        }

        when (val op = state.objectRemoveState) {
            is AiOperationState.Loading -> AiLoadingShimmerCard(op.statusMessage)
            is AiOperationState.Error -> AiErrorBanner(
                message = op.message,
                onRetry = { onRunRemoveObject(objectText, targetPoint) },
            )
            is AiOperationState.Success -> {
                AiBeforeAfterPreview(beforeBitmap = state.sourceBitmap, afterBitmap = op.data)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onInsertResult(op.data, "AI Cleaned Frame", false) },
                        enabled = !state.isSavingToProject,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyDeep),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ai_object_remove_apply_button"),
                    ) {
                        Text(if (inWorkspace) "Add to Timeline" else "Open in Editor", fontWeight = FontWeight.Bold)
                    }
                    if (inWorkspace && state.sourceClipId != null) {
                        OutlinedButton(
                            onClick = { onInsertResult(op.data, "AI Cleaned Frame", true) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ElectricBlue),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text("Replace Clip", color = TextPrimary)
                        }
                    }
                }
            }
            AiOperationState.Idle -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiImageEnhancerPanel(
    state: AiStudioUiState,
    inWorkspace: Boolean,
    hasActiveClip: Boolean,
    onPickFromGallery: () -> Unit,
    onUseActiveClip: () -> Unit,
    onRunRemaster: (String) -> Unit,
    onInsertResult: (Bitmap, String, Boolean) -> Unit,
) {
    val goals = listOf(
        "Crisp HDR clarity, denoise & balanced daylight",
        "Low-light night recovery & shadow lift",
        "Studio portrait lighting & skin-tone balance",
        "Vivid travel color pop & micro-sharpness",
    )
    var selectedGoal by remember { mutableStateOf(goals.first()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AiSourceFrameCard(
            sourceBitmap = state.sourceBitmap,
            sourceLabel = state.sourceLabel,
            hasActiveClip = hasActiveClip,
            onPickFromGallery = onPickFromGallery,
            onUseActiveClip = onUseActiveClip,
        )

        Text("Enhancement Profile", style = MaterialTheme.typography.labelMedium, color = TextMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            goals.forEach { goal ->
                val selected = selectedGoal == goal
                FilterChip(
                    selected = selected,
                    onClick = { selectedGoal = goal },
                    label = { Text(goal.substringBefore(" &")) },
                    colors = aiChipColors(),
                    border = aiChipBorder(selected),
                )
            }
        }

        val isLoading = state.imageEnhanceBitmapState is AiOperationState.Loading
        Button(
            onClick = { onRunRemaster(selectedGoal) },
            enabled = !isLoading && state.sourceBitmap != null,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("ai_image_enhance_run_button"),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("Remaster Image with AI", fontWeight = FontWeight.Bold)
        }

        when (val op = state.imageEnhanceBitmapState) {
            is AiOperationState.Loading -> AiLoadingShimmerCard(op.statusMessage)
            is AiOperationState.Error -> AiErrorBanner(
                message = op.message,
                onRetry = { onRunRemaster(selectedGoal) },
            )
            is AiOperationState.Success -> {
                AiBeforeAfterPreview(beforeBitmap = state.sourceBitmap, afterBitmap = op.data)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onInsertResult(op.data, "AI Remastered Photo", false) },
                        enabled = !state.isSavingToProject,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyDeep),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ai_image_enhance_apply_button"),
                    ) {
                        Text(if (inWorkspace) "Add to Timeline" else "Open in Editor", fontWeight = FontWeight.Bold)
                    }
                    if (inWorkspace && state.sourceClipId != null) {
                        OutlinedButton(
                            onClick = { onInsertResult(op.data, "AI Remastered Photo", true) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ElectricBlue),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text("Replace Clip", color = TextPrimary)
                        }
                    }
                }
            }
            AiOperationState.Idle -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiVideoEnhancerPanel(
    state: AiStudioUiState,
    activeClip: MediaClipEntity?,
    clipCount: Int,
    onPickVideoOrPhoto: (String) -> Unit,
    onAnalyzeActiveClip: (String) -> Unit,
    onApplyPlanToClip: ((AiColorEnhancementPlan) -> Unit)?,
    onApplyPlanToAllClips: ((AiColorEnhancementPlan) -> Unit)?,
    onCreateEnhancedProject: ((AiColorEnhancementPlan) -> Unit)? = null,
) {
    val profiles = listOf(
        "Cinematic HDR & Balanced Dynamic Range",
        "Low-Light Shadow Recovery & Clarity",
        "Crisp Commercial Daylight & Skin Tones",
        "Deep Moody Film Contrast",
    )
    var selectedProfile by remember { mutableStateOf(profiles.first()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavyCard,
            border = BorderStroke(1.dp, NavyBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = activeClip?.let { "Target Clip: ${it.displayName}" }
                        ?: state.videoEnhanceSourceLabel.takeIf { it.isNotBlank() }?.let { "Target Media: $it" }
                        ?: "Select a Video or Photo to Inspect",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
                Text(
                    text = if (activeClip != null) {
                        "Gemini Vision inspects up to 3 keyframes from your clip and computes real Media3 GPU exposure, contrast, highlights, shadows, temperature, sharpness, and filter calibration."
                    } else {
                        "Pick any video or photo from your gallery to calibrate real GPU color grading and open it straight in the Video Editor."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        Text("Enhancement Target", style = MaterialTheme.typography.labelMedium, color = TextMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            profiles.forEach { profile ->
                val selected = selectedProfile == profile
                FilterChip(
                    selected = selected,
                    onClick = { selectedProfile = profile },
                    label = { Text(profile.substringBefore(" &")) },
                    colors = aiChipColors(),
                    border = aiChipBorder(selected),
                )
            }
        }

        val isLoading = state.videoEnhancePlanState is AiOperationState.Loading
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (activeClip != null) {
                Button(
                    onClick = { onAnalyzeActiveClip(selectedProfile) },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("ai_video_enhance_run_button"),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Analyze & Enhance Clip", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = { onPickVideoOrPhoto(selectedProfile) },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("ai_video_enhance_pick_button"),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Pick Video / Photo to Enhance", fontWeight = FontWeight.Bold)
                }
            }
        }

        when (val op = state.videoEnhancePlanState) {
            is AiOperationState.Loading -> AiLoadingShimmerCard(op.statusMessage)
            is AiOperationState.Error -> AiErrorBanner(
                message = op.message,
                onRetry = {
                    if (activeClip != null) onAnalyzeActiveClip(selectedProfile) else onPickVideoOrPhoto(selectedProfile)
                },
            )
            is AiOperationState.Success -> {
                val plan = op.data
                val filterPreset = StudioEffectsCatalog.filterById(plan.recommendedFilterId)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(20.dp))
                            Text(
                                text = "AI Color & HDR Calibration Ready",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                            )
                        }
                        Text(plan.diagnosis, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(plan.summary, style = MaterialTheme.typography.bodySmall, color = ProGold)

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MetricPill("Exposure", "${"%+.2f".format(plan.adjustments.exposure)}")
                            MetricPill("Contrast", "${"%.2f".format(plan.adjustments.contrast)}x")
                            MetricPill("Saturation", "${"%.2f".format(plan.adjustments.saturation)}x")
                            MetricPill("Sharpness", "${(plan.adjustments.sharpness * 100).toInt()}%")
                            MetricPill("Shadows", "${"%+.2f".format(plan.adjustments.shadows)}")
                            MetricPill("Filter", filterPreset.name)
                        }
                    }
                }

                if (onApplyPlanToClip != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onApplyPlanToClip(plan) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyDeep),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("ai_video_enhance_apply_button"),
                        ) {
                            Text("Apply to Clip", fontWeight = FontWeight.Bold)
                        }
                        if (clipCount > 1 && onApplyPlanToAllClips != null) {
                            OutlinedButton(
                                onClick = { onApplyPlanToAllClips(plan) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ElectricBlue),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Text("Apply All ($clipCount)", color = TextPrimary)
                            }
                        }
                    }
                } else if (onCreateEnhancedProject != null && state.videoEnhanceSourceUri != null) {
                    Button(
                        onClick = { onCreateEnhancedProject(plan) },
                        enabled = !state.isSavingToProject,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyDeep),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("ai_video_enhance_open_project_button"),
                    ) {
                        Text("Open Enhanced Video in Editor", fontWeight = FontWeight.Bold)
                    }
                }
            }
            AiOperationState.Idle -> Unit
        }
    }
}

@Composable
internal fun MetricPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorderSubtle),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(value, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
        }
    }
}

@Composable
internal fun aiTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ElectricBlue,
    unfocusedBorderColor = NavyBorder,
    focusedLabelColor = ElectricBlue,
    unfocusedLabelColor = TextMuted,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = ProGold,
)

@Composable
internal fun aiChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = NavyCard,
    labelColor = TextSecondary,
    selectedContainerColor = ElectricBlueContainer,
    selectedLabelColor = TextPrimary,
)

@Composable
internal fun aiChipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = NavyBorder,
    selectedBorderColor = ElectricBlue,
)
