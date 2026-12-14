package com.example.threed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

private val studioSkinToneSwatches = listOf(
    0xFFFFE5CCL,
    0xFFFFD6B0L,
    0xFFF4C29FL,
    0xFFE6AC7EL,
    0xFFC68642L,
    0xFF8D5524L,
    0xFF5C3820L,
    0xFFEA580CL,
    0xFFE2E8F0L,
)

private val studioHairColorSwatches = listOf(
    0xFF1C1917L,
    0xFF3E2723L,
    0xFF6D4C41L,
    0xFFD97706L,
    0xFFF5C542L,
    0xFF1A237EL,
    0xFFEC407AL,
    0xFF00E5FFL,
    0xFFE2E8F0L,
)

private val studioEyeColorSwatches = listOf(
    0xFF1E3A8AL,
    0xFF0F172AL,
    0xFF065F46L,
    0xFF78350FL,
    0xFF0284C7L,
    0xFF7C3AEDL,
    0xFFF59E0BL,
)

/**
 * PART 1 · SECTION 4: 3D Character Studio Panel.
 *
 * Implements all 10 required Character Creation tools:
 * 1. Human Character      6. Hair Creator
 * 2. Cartoon Character    7. Eye Editor
 * 3. Animal Character     8. Clothing Creator
 * 4. Face Creator         9. Shoes Creator
 * 5. Body Editor         10. Character Customizer
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDCharacterStudioPanel(
    selectedLayer: ThreeDLayerSpec?,
    onAddArchetypeCharacter: (ThreeDCharacterArchetype, ThreeDAnimalSpecies) -> Unit,
    onSwitchArchetype: (ThreeDCharacterArchetype, ThreeDAnimalSpecies?) -> Unit,
    onSelectCartoonStyle: (ThreeDCharacterStyle) -> Unit,
    onUpdateCharacterConfig: ((ThreeDCharacterConfig) -> ThreeDCharacterConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTool by remember { mutableStateOf(ThreeDCharacterSubTool.CHARACTER_CUSTOMIZER) }
    val cfg = selectedLayer?.characterConfig ?: ThreeDCharacterConfig()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("threed_character_studio_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("3D Character Studio", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(
                    text = "${cfg.archetype.label} · ${cfg.style.label} · ${cfg.expression.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                )
            }
            OutlinedButton(
                onClick = { onAddArchetypeCharacter(cfg.archetype, cfg.animalSpecies) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ProGold.copy(alpha = 0.7f)),
                modifier = Modifier.testTag("threed_char_quick_add_btn"),
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("+ Add", fontSize = 11.sp, color = ProGold, fontWeight = FontWeight.Bold)
            }
        }

        // All 10 Character Creation Tools Chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ThreeDCharacterSubTool.entries.forEach { tool ->
                StudioFilterChip(
                    label = tool.label,
                    selected = activeTool == tool,
                    testTag = "threed_char_tool_${tool.id}",
                    onClick = { activeTool = tool },
                )
            }
        }

        // Active Character Sub-Tool Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavyCard,
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("threed_char_active_tool_card"),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (activeTool) {
                    ThreeDCharacterSubTool.HUMAN_CHARACTER -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Face, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            Text("Human Character Builder", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                        Text(
                            "Realistic 3D humanoid proportions, sculpted jaw, formal or casual wardrobe.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onAddArchetypeCharacter(ThreeDCharacterArchetype.HUMAN, ThreeDAnimalSpecies.FOX) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("threed_char_add_human_btn"),
                            ) {
                                Text("Add Human 3D", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onSwitchArchetype(ThreeDCharacterArchetype.HUMAN, null) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ProGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("threed_char_switch_human_btn"),
                            ) {
                                Text("Apply to Selected", fontSize = 12.sp, color = ProGold)
                            }
                        }
                    }

                    ThreeDCharacterSubTool.CARTOON_CHARACTER -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Face, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                            Text("Cartoon Character Presets (8 Styles)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDCharacterStyle.entries.forEach { style ->
                                StudioFilterChip(
                                    label = style.label,
                                    selected = cfg.archetype == ThreeDCharacterArchetype.CARTOON && cfg.style == style,
                                    testTag = "threed_char_cartoon_style_${style.id}",
                                    onClick = { onSelectCartoonStyle(style) },
                                )
                            }
                        }
                        Button(
                            onClick = { onAddArchetypeCharacter(ThreeDCharacterArchetype.CARTOON, ThreeDAnimalSpecies.FOX) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_char_add_cartoon_btn"),
                        ) {
                            Text("Add New Cartoon Character", fontWeight = FontWeight.Bold)
                        }
                    }

                    ThreeDCharacterSubTool.ANIMAL_CHARACTER -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Pets, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                            Text("3D Animal Character Creator (5 Species)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                        Text(
                            "Builds real 3D animal ears, snout, nose & animated tail directly onto the 3D character mesh.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDAnimalSpecies.entries.forEach { species ->
                                StudioFilterChip(
                                    label = species.label,
                                    selected = cfg.archetype == ThreeDCharacterArchetype.ANIMAL && cfg.animalSpecies == species,
                                    testTag = "threed_char_animal_${species.id}",
                                    onClick = { onSwitchArchetype(ThreeDCharacterArchetype.ANIMAL, species) },
                                )
                            }
                        }
                        Button(
                            onClick = { onAddArchetypeCharacter(ThreeDCharacterArchetype.ANIMAL, cfg.animalSpecies) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_char_add_animal_btn"),
                        ) {
                            Text("Add New ${cfg.animalSpecies.label}", fontWeight = FontWeight.Bold)
                        }
                    }

                    ThreeDCharacterSubTool.FACE_CREATOR -> {
                        Text("Face Shape", style = MaterialTheme.typography.labelMedium, color = ProGold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDFaceShape.entries.forEach { shape ->
                                StudioFilterChip(
                                    label = shape.label,
                                    selected = cfg.faceShape == shape,
                                    testTag = "threed_face_shape_${shape.id}",
                                    onClick = { onUpdateCharacterConfig { it.copy(faceShape = shape) } },
                                )
                            }
                        }
                        Text("Nose Style", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDNoseStyle.entries.forEach { nose ->
                                StudioFilterChip(
                                    label = nose.label,
                                    selected = cfg.noseStyle == nose,
                                    testTag = "threed_face_nose_${nose.id}",
                                    onClick = { onUpdateCharacterConfig { it.copy(noseStyle = nose) } },
                                )
                            }
                        }
                        Text("Mouth Style", style = MaterialTheme.typography.labelMedium, color = ProGold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDMouthStyle.entries.forEach { mouth ->
                                StudioFilterChip(
                                    label = mouth.label,
                                    selected = cfg.mouthStyle == mouth,
                                    testTag = "threed_face_mouth_${mouth.id}",
                                    onClick = { onUpdateCharacterConfig { it.copy(mouthStyle = mouth) } },
                                )
                            }
                        }
                        Text("Expression Preset", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDFacialExpression.entries.forEach { expr ->
                                StudioFilterChip(
                                    label = expr.label,
                                    selected = cfg.expression == expr,
                                    testTag = "threed_face_expr_${expr.id}",
                                    onClick = { onUpdateCharacterConfig { it.copy(expression = expr) } },
                                )
                            }
                        }
                    }

                    ThreeDCharacterSubTool.BODY_EDITOR -> {
                        Text("3D Body Proportions & Scale", style = MaterialTheme.typography.labelLarge, color = ProGold)
                        val p = cfg.proportions
                        CharSliderRow("Height", p.heightScale, 0.65f..1.40f, "threed_body_height") { v ->
                            onUpdateCharacterConfig { it.copy(proportions = it.proportions.copy(heightScale = v).clamped()) }
                        }
                        CharSliderRow("Head Size", p.headSizeScale, 0.65f..1.75f, "threed_body_head") { v ->
                            onUpdateCharacterConfig { it.copy(proportions = it.proportions.copy(headSizeScale = v).clamped()) }
                        }
                        CharSliderRow("Torso Width", p.torsoWidthScale, 0.40f..1.50f, "threed_body_torso") { v ->
                            onUpdateCharacterConfig { it.copy(proportions = it.proportions.copy(torsoWidthScale = v).clamped()) }
                        }
                        CharSliderRow("Arm Length", p.armLengthScale, 0.60f..1.55f, "threed_body_arms") { v ->
                            onUpdateCharacterConfig { it.copy(proportions = it.proportions.copy(armLengthScale = v).clamped()) }
                        }
                        CharSliderRow("Leg Length", p.legLengthScale, 0.60f..1.55f, "threed_body_legs") { v ->
                            onUpdateCharacterConfig { it.copy(proportions = it.proportions.copy(legLengthScale = v).clamped()) }
                        }
                        CharSliderRow("Overall Scale", p.characterScale, 0.50f..2.00f, "threed_body_scale") { v ->
                            onUpdateCharacterConfig { it.copy(proportions = it.proportions.copy(characterScale = v).clamped()) }
                        }
                    }

                    ThreeDCharacterSubTool.HAIR_CREATOR -> {
                        Text("3D Hair Style", style = MaterialTheme.typography.labelMedium, color = ProGold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDHairStyle.entries.forEach { hair ->
                                StudioFilterChip(
                                    label = hair.label,
                                    selected = cfg.hairStyle == hair,
                                    testTag = "threed_hair_style_${hair.id}",
                                    onClick = { onUpdateCharacterConfig { it.copy(hairStyle = hair) } },
                                )
                            }
                        }
                        Text("Hair Color", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        StudioColorRow(
                            swatches = studioHairColorSwatches,
                            selectedArgb = cfg.hairColorArgb,
                            tagPrefix = "threed_hair_color",
                            onPick = { col -> onUpdateCharacterConfig { it.copy(hairColorArgb = col) } },
                        )
                    }

                    ThreeDCharacterSubTool.EYE_EDITOR -> {
                        Text("Eye Style", style = MaterialTheme.typography.labelMedium, color = ProGold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDEyeStyle.entries.forEach { eye ->
                                StudioFilterChip(
                                    label = eye.label,
                                    selected = cfg.eyeStyle == eye,
                                    testTag = "threed_eye_style_${eye.id}",
                                    onClick = { onUpdateCharacterConfig { it.copy(eyeStyle = eye) } },
                                )
                            }
                        }
                        Text("Eyebrow Style", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDEyebrowStyle.entries.forEach { brow ->
                                StudioFilterChip(
                                    label = brow.label,
                                    selected = cfg.eyebrowStyle == brow,
                                    testTag = "threed_eyebrow_style_${brow.id}",
                                    onClick = { onUpdateCharacterConfig { it.copy(eyebrowStyle = brow) } },
                                )
                            }
                        }
                        Text("Iris Color", style = MaterialTheme.typography.labelMedium, color = ProGold)
                        StudioColorRow(
                            swatches = studioEyeColorSwatches,
                            selectedArgb = cfg.eyeColorArgb,
                            tagPrefix = "threed_eye_color",
                            onPick = { col -> onUpdateCharacterConfig { it.copy(eyeColorArgb = col) } },
                        )
                        CharSliderRow("Eye Gaze X", (cfg.eyeLookX + 1f) * 0.5f, 0f..1f, "threed_eye_look_x") { norm ->
                            onUpdateCharacterConfig { it.copy(eyeLookX = (norm * 2f - 1f).coerceIn(-1f, 1f)) }
                        }
                        CharSliderRow("Eye Gaze Y", (cfg.eyeLookY + 1f) * 0.5f, 0f..1f, "threed_eye_look_y") { norm ->
                            onUpdateCharacterConfig { it.copy(eyeLookY = (norm * 2f - 1f).coerceIn(-1f, 1f)) }
                        }
                    }

                    ThreeDCharacterSubTool.CLOTHING_CREATOR -> {
                        ThreeDClothingAccessoriesPanel(
                            selectedLayer = selectedLayer,
                            onUpdateClothing = { clothTransform ->
                                onUpdateCharacterConfig { it.copy(clothing = clothTransform(it.clothing)) }
                            },
                        )
                    }

                    ThreeDCharacterSubTool.SHOES_CREATOR -> {
                        Text("3D Footwear Style", style = MaterialTheme.typography.labelMedium, color = ProGold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDShoeStyle.entries.forEach { shoe ->
                                StudioFilterChip(
                                    label = shoe.label,
                                    selected = cfg.clothing.shoeStyle == shoe,
                                    testTag = "threed_shoes_style_${shoe.id}",
                                    onClick = {
                                        onUpdateCharacterConfig {
                                            it.copy(clothing = it.clothing.copy(shoeStyle = shoe))
                                        }
                                    },
                                )
                            }
                        }
                        Text("Shoe Color", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        StudioColorRow(
                            swatches = ThreeDPalettes.primarySwatches,
                            selectedArgb = cfg.clothing.shoeColorArgb,
                            tagPrefix = "threed_shoes_color",
                            onPick = { col ->
                                onUpdateCharacterConfig {
                                    it.copy(clothing = it.clothing.copy(shoeColorArgb = col))
                                }
                            },
                        )
                        CharSliderRow("Foot Scale", cfg.proportions.footSizeScale, 0.60f..1.65f, "threed_shoes_foot_scale") { v ->
                            onUpdateCharacterConfig {
                                it.copy(proportions = it.proportions.copy(footSizeScale = v).clamped())
                            }
                        }
                    }

                    ThreeDCharacterSubTool.CHARACTER_CUSTOMIZER -> {
                        Text("Quick Character Customizer", style = MaterialTheme.typography.labelLarge, color = ProGold)
                        Text("Skin / Fur Tone", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        StudioColorRow(
                            swatches = studioSkinToneSwatches,
                            selectedArgb = cfg.skinColorArgb,
                            tagPrefix = "threed_custom_skin",
                            onPick = { col -> onUpdateCharacterConfig { it.copy(skinColorArgb = col) } },
                        )
                        Text("Hair Style & Color", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDHairStyle.entries.forEach { hair ->
                                StudioFilterChip(
                                    label = hair.label,
                                    selected = cfg.hairStyle == hair,
                                    testTag = "threed_custom_hair_${hair.id}",
                                    onClick = { onUpdateCharacterConfig { it.copy(hairStyle = hair) } },
                                )
                            }
                        }
                        StudioColorRow(
                            swatches = studioHairColorSwatches,
                            selectedArgb = cfg.hairColorArgb,
                            tagPrefix = "threed_custom_hair_col",
                            onPick = { col -> onUpdateCharacterConfig { it.copy(hairColorArgb = col) } },
                        )
                        val p = cfg.proportions
                        CharSliderRow("Height", p.heightScale, 0.65f..1.40f, "threed_custom_height") { v ->
                            onUpdateCharacterConfig { it.copy(proportions = it.proportions.copy(heightScale = v).clamped()) }
                        }
                        CharSliderRow("Head Size", p.headSizeScale, 0.65f..1.75f, "threed_custom_head") { v ->
                            onUpdateCharacterConfig { it.copy(proportions = it.proportions.copy(headSizeScale = v).clamped()) }
                        }
                        CharSliderRow("Torso Width", p.torsoWidthScale, 0.40f..1.50f, "threed_custom_torso") { v ->
                            onUpdateCharacterConfig { it.copy(proportions = it.proportions.copy(torsoWidthScale = v).clamped()) }
                        }
                        CharSliderRow("Scale", p.characterScale, 0.50f..2.00f, "threed_custom_scale") { v ->
                            onUpdateCharacterConfig { it.copy(proportions = it.proportions.copy(characterScale = v).clamped()) }
                        }
                        Text("Expressions", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDFacialExpression.entries.forEach { expr ->
                                StudioFilterChip(
                                    label = expr.label,
                                    selected = cfg.expression == expr,
                                    testTag = "threed_custom_expr_${expr.id}",
                                    onClick = { onUpdateCharacterConfig { it.copy(expression = expr) } },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CharSliderRow(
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
            modifier = Modifier.width(82.dp),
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
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.width(44.dp),
        )
    }
}
