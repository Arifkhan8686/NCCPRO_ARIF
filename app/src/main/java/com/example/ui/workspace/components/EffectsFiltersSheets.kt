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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.MediaClipEntity
import com.example.data.model.ClipLookOverride
import com.example.data.model.FilterCategory
import com.example.data.model.StudioEffectsCatalog
import com.example.data.model.StudioTextPresets
import com.example.data.model.VideoEffectCategory
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.StatusViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Cinematic Filters, HDR Effects & Color Grading LUTs Sheet with live transparent-scrim preview.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FiltersColorGradingSheet(
    clip: MediaClipEntity,
    clipCount: Int,
    onLivePreview: (ClipLookOverride) -> Unit,
    onDismiss: () -> Unit,
    onApplyClip: (filterId: String, intensity: Float) -> Unit,
    onApplyAllClips: (filterId: String, intensity: Float) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember { mutableStateOf(FilterCategory.ALL) }
    var selectedFilterId by remember(clip.id) { mutableStateOf(clip.filterId) }
    var intensity by remember(clip.id) { mutableFloatStateOf(clip.filterIntensity) }

    val emitLive = { fid: String, amt: Float ->
        onLivePreview(
            ClipLookOverride(
                filterId = fid,
                filterIntensity = amt,
                effectId = clip.effectId,
                effectIntensity = clip.effectIntensity,
            )
        )
    }

    val filteredPresets = remember(selectedCategory) {
        if (selectedCategory == FilterCategory.ALL) StudioEffectsCatalog.filters
        else listOf(StudioEffectsCatalog.filters.first()) +
            StudioEffectsCatalog.filters.filter { it.category == selectedCategory }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        scrimColor = Color.Transparent,
        containerColor = NavySurface.copy(alpha = 0.96f),
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Filters & Color Grading", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    Text("Cinematic looks, HDR punch & film LUTs · ${clip.displayName}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Category Filter Chips
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterCategory.entries.forEach { cat ->
                    val sel = cat == selectedCategory
                    FilterChip(
                        selected = sel,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = NavyCard,
                            labelColor = TextSecondary,
                            selectedContainerColor = ElectricBlueContainer,
                            selectedLabelColor = TextPrimary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = sel,
                            borderColor = NavyBorder,
                            selectedBorderColor = ProGold,
                        ),
                        modifier = Modifier.testTag("filter_cat_${cat.name.lowercase()}"),
                    )
                }
            }

            // Filter Cards Flow
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                filteredPresets.forEach { preset ->
                    val selected = preset.id == selectedFilterId
                    val accent = StudioTextPresets.argbToColor(preset.accentArgb)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) accent.copy(alpha = 0.22f) else NavyCard,
                        border = BorderStroke(if (selected) 1.6.dp else 1.dp, if (selected) accent else NavyBorderSubtle),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedFilterId = preset.id
                                emitLive(preset.id, intensity)
                            }
                            .testTag("filter_preset_${preset.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) TextPrimary else TextSecondary,
                            )
                        }
                    }
                }
            }

            if (selectedFilterId != "none") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Filter Intensity", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Text("${(intensity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ProGold)
                    }
                    Slider(
                        value = intensity,
                        onValueChange = {
                            intensity = it
                            emitLive(selectedFilterId, it)
                        },
                        valueRange = 0.1f..1f,
                        colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ProGold, inactiveTrackColor = NavyBorder),
                        modifier = Modifier.testTag("filter_intensity_slider"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (clipCount > 1) {
                    OutlinedButton(
                        onClick = {
                            onApplyAllClips(selectedFilterId, intensity)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("filter_apply_all"),
                    ) {
                        Text("All Clips", color = ProGold, fontWeight = FontWeight.SemiBold)
                    }
                }
                Button(
                    onClick = {
                        onApplyClip(selectedFilterId, intensity)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("filter_apply_clip"),
                ) {
                    Text("Apply Filter", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

/**
 * Video Effects Studio Sheet: Glitch, VHS, Blur Effects, 3D Camera Effects, and AI Visual FX.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VideoEffectsSheet(
    clip: MediaClipEntity,
    clipCount: Int,
    onLivePreview: (ClipLookOverride) -> Unit,
    onDismiss: () -> Unit,
    onApplyClip: (effectId: String, intensity: Float) -> Unit,
    onApplyAllClips: (effectId: String, intensity: Float) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember { mutableStateOf(VideoEffectCategory.ALL) }
    var selectedEffectId by remember(clip.id) { mutableStateOf(clip.effectId) }
    var intensity by remember(clip.id) { mutableFloatStateOf(clip.effectIntensity) }

    val emitLive = { eid: String, amt: Float ->
        onLivePreview(
            ClipLookOverride(
                filterId = clip.filterId,
                filterIntensity = clip.filterIntensity,
                effectId = eid,
                effectIntensity = amt,
            )
        )
    }

    val filteredEffects = remember(selectedCategory) {
        if (selectedCategory == VideoEffectCategory.ALL) StudioEffectsCatalog.effects
        else listOf(StudioEffectsCatalog.effects.first()) +
            StudioEffectsCatalog.effects.filter { it.category == selectedCategory }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        scrimColor = Color.Transparent,
        containerColor = NavySurface.copy(alpha = 0.96f),
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Video Effects Studio", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            Text("Glitch, VHS, Blur, 3D Perspective & Smart AI Visual FX", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                VideoEffectCategory.entries.forEach { cat ->
                    val sel = cat == selectedCategory
                    FilterChip(
                        selected = sel,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = NavyCard,
                            labelColor = TextSecondary,
                            selectedContainerColor = ElectricBlueContainer,
                            selectedLabelColor = TextPrimary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = sel,
                            borderColor = NavyBorder,
                            selectedBorderColor = ElectricCyan,
                        ),
                        modifier = Modifier.testTag("effect_cat_${cat.name.lowercase()}"),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                filteredEffects.forEach { fx ->
                    val selected = fx.id == selectedEffectId
                    val accent = StudioTextPresets.argbToColor(fx.accentArgb)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) accent.copy(alpha = 0.18f) else NavyCard,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else NavyBorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                selectedEffectId = fx.id
                                emitLive(fx.id, intensity)
                            }
                            .testTag("effect_preset_${fx.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = fx.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) TextPrimary else TextPrimary.copy(alpha = 0.9f),
                                )
                                Text(
                                    text = fx.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (fx.category != VideoEffectCategory.ALL) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = accent.copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        text = fx.category.label.uppercase(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedEffectId != "none") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Effect Intensity", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Text("${(intensity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = StatusViolet)
                    }
                    Slider(
                        value = intensity,
                        onValueChange = {
                            intensity = it
                            emitLive(selectedEffectId, it)
                        },
                        valueRange = 0.1f..1f,
                        colors = SliderDefaults.colors(thumbColor = StatusViolet, activeTrackColor = ElectricBlueBright, inactiveTrackColor = NavyBorder),
                        modifier = Modifier.testTag("effect_intensity_slider"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (clipCount > 1) {
                    OutlinedButton(
                        onClick = {
                            onApplyAllClips(selectedEffectId, intensity)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("effect_apply_all"),
                    ) {
                        Text("All Clips", color = ProGold, fontWeight = FontWeight.SemiBold)
                    }
                }
                Button(
                    onClick = {
                        onApplyClip(selectedEffectId, intensity)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("effect_apply_clip"),
                ) {
                    Text("Apply Effect", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
