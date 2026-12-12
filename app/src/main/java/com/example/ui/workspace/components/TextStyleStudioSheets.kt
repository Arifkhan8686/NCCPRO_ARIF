package com.example.ui.workspace.components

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.StickerCategory
import com.example.data.model.StudioFont
import com.example.data.model.StudioStickerCatalog
import com.example.data.model.StudioStickerItem
import com.example.data.model.StudioTextPresets
import com.example.data.model.TextAnimationType
import com.example.data.model.TextStyleConfig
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
import com.example.ui.theme.StatusTeal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Full-featured CapCut-inspired Text & Title Styling Studio Sheet.
 * Supports creating a new styled Text layer OR editing an existing selected Text/Subtitle item.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RichTextEditorSheet(
    editingItem: TimelineTrackItemEntity?,
    onDismiss: () -> Unit,
    onSaveText: (TextStyleConfig) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var style by remember(editingItem?.id) {
        mutableStateOf(
            editingItem?.let { TextStyleConfig.fromTrackItem(it) } ?: TextStyleConfig()
        )
    }
    var activeTab by remember { mutableIntStateOf(0) } // 0=Font, 1=Style, 2=Anim, 3=Pos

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
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (editingItem == null) "Add Styled Text" else "Edit Text Style",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
            )

            // Live WYSIWYG Typography Preview
            TextStylePreviewBox(
                style = style,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyBorder, RoundedCornerShape(14.dp)),
            )

            OutlinedTextField(
                value = style.text,
                onValueChange = { style = style.copy(text = it) },
                label = { Text("Text Content") },
                placeholder = { Text("Type title, hook, or caption…") },
                maxLines = 2,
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
                    .testTag("rich_text_input"),
            )

            // 4 Studio Category Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val tabs = listOf("Font", "Style", "Animation", "Position")
                tabs.forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ElectricBlueContainer else NavyCard,
                        border = BorderStroke(1.dp, if (selected) ElectricBlue else NavyBorderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { activeTab = idx }
                            .testTag("text_tab_${label.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) TextPrimary else TextSecondary,
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    // Professional Fonts Grid + Size
                    Text("Studio Fonts", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StudioFont.entries.forEach { font ->
                            val selected = style.fontId == font.id
                            val family = remember(font.id) { font.toFontFamily() }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) ProGoldContainer else NavyCard,
                                border = BorderStroke(1.dp, if (selected) ProGold else NavyBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { style = style.copy(fontId = font.id) }
                                    .testTag("font_chip_${font.id}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = font.displayName,
                                        fontFamily = family,
                                        fontSize = 15.sp,
                                        color = if (selected) ProGold else TextPrimary,
                                    )
                                    Text(
                                        text = font.styleTag,
                                        fontSize = 10.sp,
                                        color = TextMuted,
                                    )
                                }
                            }
                        }
                    }

                    TextSliderRow(
                        label = "Font Size",
                        valueText = "${style.fontSizeSp.toInt()} pt",
                        value = style.fontSizeSp,
                        range = 12f..42f,
                        accent = ProGold,
                        onChange = { style = style.copy(fontSizeSp = it) },
                    )
                }

                1 -> {
                    // Text Color, Stroke, Shadow & Background
                    Text("Text Color", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    ColorSwatchRow(
                        selectedArgb = style.textColorArgb,
                        onSelect = { style = style.copy(textColorArgb = it) },
                    )

                    TextSliderRow(
                        label = "Stroke Outline",
                        valueText = if (style.strokeWidth < 0.5f) "Off" else "${style.strokeWidth.toInt()} px",
                        value = style.strokeWidth,
                        range = 0f..10f,
                        accent = ElectricCyan,
                        onChange = { style = style.copy(strokeWidth = it) },
                    )
                    if (style.strokeWidth >= 0.5f) {
                        ColorSwatchRow(
                            selectedArgb = style.strokeColorArgb,
                            onSelect = { style = style.copy(strokeColorArgb = it) },
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, NavyBorderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("Drop Shadow", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                Text("Adds crisp depth over bright video scenes", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Switch(
                                checked = style.shadowEnabled,
                                onCheckedChange = { style = style.copy(shadowEnabled = it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ElectricBlue),
                                modifier = Modifier.testTag("text_shadow_switch"),
                            )
                        }
                    }

                    TextSliderRow(
                        label = "Background Opacity",
                        valueText = "${(style.bgAlpha * 100).toInt()}%",
                        value = style.bgAlpha,
                        range = 0f..1f,
                        accent = ElectricBlueBright,
                        onChange = { style = style.copy(bgAlpha = it) },
                    )
                    if (style.bgAlpha > 0.04f) {
                        ColorSwatchRow(
                            selectedArgb = style.bgColorArgb,
                            onSelect = { style = style.copy(bgColorArgb = it) },
                        )
                    }
                }

                2 -> {
                    // Text Animations
                    Text("Motion Animation", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TextAnimationType.entries.forEach { anim ->
                            val selected = style.animationType == anim.id
                            FilterChip(
                                selected = selected,
                                onClick = { style = style.copy(animationType = anim.id) },
                                label = { Text(anim.label) },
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
                                modifier = Modifier.testTag("text_anim_${anim.id}"),
                            )
                        }
                    }
                }

                else -> {
                    // Placement Presets + Fine X/Y & Rotation
                    Text("Quick Placement", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val anchors = listOf(
                            "Top" to 0.16f,
                            "Center" to 0.50f,
                            "Lower 3rd" to 0.72f,
                            "Subtitle" to 0.86f,
                        )
                        anchors.forEach { (label, yVal) ->
                            val sel = kotlin.math.abs(style.posY - yVal) < 0.05f
                            FilterChip(
                                selected = sel,
                                onClick = { style = style.copy(posX = 0.5f, posY = yVal) },
                                label = { Text(label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = NavyCard,
                                    labelColor = TextSecondary,
                                    selectedContainerColor = ProGoldContainer,
                                    selectedLabelColor = ProGold,
                                ),
                            )
                        }
                    }
                    TextSliderRow(
                        label = "Horizontal (X)",
                        valueText = "${(style.posX * 100).toInt()}%",
                        value = style.posX,
                        range = 0.12f..0.88f,
                        accent = ElectricCyan,
                        onChange = { style = style.copy(posX = it) },
                    )
                    TextSliderRow(
                        label = "Vertical (Y)",
                        valueText = "${(style.posY * 100).toInt()}%",
                        value = style.posY,
                        range = 0.12f..0.90f,
                        accent = ProGold,
                        onChange = { style = style.copy(posY = it) },
                    )
                    TextSliderRow(
                        label = "Tilt Rotation",
                        valueText = "${style.rotationDegrees.toInt()}°",
                        value = style.rotationDegrees,
                        range = -45f..45f,
                        accent = ElectricBlueBright,
                        onChange = { style = style.copy(rotationDegrees = it) },
                    )
                }
            }

            Button(
                onClick = {
                    onSaveText(style)
                    onDismiss()
                },
                enabled = style.text.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_rich_text_save"),
            ) {
                Text(
                    text = if (editingItem == null) "Add Styled Text to Timeline" else "Save Text Changes",
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

/**
 * Categorized Studio Sticker Library + Sticker Transform/Animation Inspector Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StickerStudioSheet(
    editingSticker: TimelineTrackItemEntity?,
    onDismiss: () -> Unit,
    onInsertSticker: (StudioStickerItem, TextAnimationType) -> Unit,
    onUpdateSticker: (itemId: Long, scale: Float, rotation: Float, posX: Float, posY: Float, anim: String, accentArgb: Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        if (editingSticker == null) {
            var selectedCat by remember { mutableStateOf(StickerCategory.ALL) }
            var selectedAnim by remember { mutableStateOf(TextAnimationType.POP_BOUNCE) }
            val filtered = remember(selectedCat) {
                if (selectedCat == StickerCategory.ALL) StudioStickerCatalog.items
                else StudioStickerCatalog.items.filter { it.category == selectedCat }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Sticker Studio", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StickerCategory.entries.forEach { cat ->
                        val sel = cat == selectedCat
                        FilterChip(
                            selected = sel,
                            onClick = { selectedCat = cat },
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
                                selectedBorderColor = StatusTeal,
                            ),
                        )
                    }
                }

                Text("Entry Animation", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        TextAnimationType.POP_BOUNCE,
                        TextAnimationType.FADE_IN,
                        TextAnimationType.SLIDE_UP,
                        TextAnimationType.ZOOM_IN,
                        TextAnimationType.GLOW_PULSE,
                    ).forEach { anim ->
                        val sel = anim == selectedAnim
                        FilterChip(
                            selected = sel,
                            onClick = { selectedAnim = anim },
                            label = { Text(anim.label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = NavyCard,
                                labelColor = TextSecondary,
                                selectedContainerColor = ProGoldContainer,
                                selectedLabelColor = ProGold,
                            ),
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    filtered.forEach { sticker ->
                        val accent = StudioTextPresets.argbToColor(sticker.accentArgb)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NavyCard,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onInsertSticker(sticker, selectedAnim)
                                    onDismiss()
                                }
                                .testTag("sticker_item_${sticker.id}"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = sticker.glyph,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = accent,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        } else {
            var scale by remember(editingSticker.id) { mutableFloatStateOf(editingSticker.scale) }
            var rotation by remember(editingSticker.id) { mutableFloatStateOf(editingSticker.rotationDegrees) }
            var posX by remember(editingSticker.id) { mutableFloatStateOf(editingSticker.posX) }
            var posY by remember(editingSticker.id) { mutableFloatStateOf(editingSticker.posY) }
            var anim by remember(editingSticker.id) { mutableStateOf(editingSticker.animationType) }
            var accentArgb by remember(editingSticker.id) { mutableLongStateOf(editingSticker.textColorArgb) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Edit Sticker · ${editingSticker.label}", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                TextSliderRow("Scale", "${"%.1f".format(scale)}x", scale, 0.5f..2.4f, ProGold) { scale = it }
                TextSliderRow("Rotation", "${rotation.toInt()}°", rotation, -180f..180f, ElectricBlueBright) { rotation = it }
                TextSliderRow("Horizontal (X)", "${(posX * 100).toInt()}%", posX, 0.12f..0.88f, ElectricCyan) { posX = it }
                TextSliderRow("Vertical (Y)", "${(posY * 100).toInt()}%", posY, 0.12f..0.88f, StatusTeal) { posY = it }

                Text("Accent Color", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                ColorSwatchRow(selectedArgb = accentArgb, onSelect = { accentArgb = it })

                Text("Animation", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextAnimationType.entries.filter { it != TextAnimationType.TYPEWRITER }.forEach { a ->
                        val sel = anim == a.id
                        FilterChip(
                            selected = sel,
                            onClick = { anim = a.id },
                            label = { Text(a.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = NavyCard,
                                labelColor = TextSecondary,
                                selectedContainerColor = ElectricBlueContainer,
                                selectedLabelColor = TextPrimary,
                            ),
                        )
                    }
                }

                Button(
                    onClick = {
                        onUpdateSticker(editingSticker.id, scale, rotation, posX, posY, anim, accentArgb)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_sticker_changes"),
                ) {
                    Text("Save Sticker", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    selectedArgb: Long,
    onSelect: (Long) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StudioTextPresets.colorSwatches.forEach { (_, argb) ->
            val selected = selectedArgb == argb
            val swatchColor = StudioTextPresets.argbToColor(argb)
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) ElectricBlueBright else NavyBorder,
                        shape = CircleShape,
                    )
                    .clickable { onSelect(argb) },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected color",
                        tint = if (argb == 0xFFFFFFFFL || argb == 0xFFFFF4D6L || argb == 0xFFF5C542L) NavyVoid else Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TextSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = NavyBorder,
            ),
        )
    }
}
