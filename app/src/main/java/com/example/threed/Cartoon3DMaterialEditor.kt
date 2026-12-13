package com.example.threed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * PHASE 12 & 15: 3D Materials & Shader Effects Editor Panel.
 *
 * Controls:
 * - Surface Materials: Matte, Glossy, Metallic, Transparent (+ Transparency & Object Opacity sliders)
 * - Cartoon Shader toggle
 * - Toon Shading toggle + discrete Cel Band selector (2–5 bands)
 * - Outline Effect toggle + Outline Thickness slider + Outline Color swatches
 * - Soft Shadows toggle
 * - Ambient Occlusion toggle + AO Strength slider
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Cartoon3DMaterialEditorPanel(
    sceneConfig: ThreeDSceneConfig,
    selectedLayer: ThreeDLayerSpec?,
    onUpdateMaterialEffects: ((Cartoon3DMaterialEffectsConfig) -> Cartoon3DMaterialEffectsConfig) -> Unit,
    onUpdateSelectedLayerMaterial: (Cartoon3DMaterialType?) -> Unit,
    onUpdateSelectedLayerOpacity: (Float) -> Unit,
) {
    val matFx = sceneConfig.materialEffects

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("3D Materials & Shader Effects", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(
                text = "Matte, Glossy, Metallic, Transparent · Cartoon, Toon, Outline, Soft Shadows & AO",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
        }
    }

    // 1. Scene Default Surface Material
    Text("Scene Material Preset", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Cartoon3DMaterialType.entries.forEach { mat ->
            StudioFilterChip(
                label = mat.label,
                selected = matFx.materialType == mat,
                testTag = "threed_mat_${mat.id}",
                onClick = { onUpdateMaterialEffects { it.copy(materialType = mat) } },
            )
        }
    }

    if (matFx.materialType == Cartoon3DMaterialType.TRANSPARENT ||
        selectedLayer?.materialOverride == Cartoon3DMaterialType.TRANSPARENT
    ) {
        ThreeDAxisSliderRow(
            label = "Glass Alpha",
            value = matFx.transparencyAlpha * 100f,
            range = 18f..95f,
            tag = "threed_mat_transparency_slider",
            suffix = "%",
        ) { pct ->
            onUpdateMaterialEffects { it.copy(transparencyAlpha = (pct / 100f).coerceIn(0.18f, 0.95f)) }
        }
    }

    // 2. Per-Object Material Override & Opacity
    if (selectedLayer != null) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Object Override: ${selectedLayer.label}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = ProGold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioFilterChip(
                        label = "Scene Default",
                        selected = selectedLayer.materialOverride == null,
                        testTag = "threed_obj_mat_default",
                        onClick = { onUpdateSelectedLayerMaterial(null) },
                    )
                    Cartoon3DMaterialType.entries.forEach { mat ->
                        StudioFilterChip(
                            label = mat.label,
                            selected = selectedLayer.materialOverride == mat,
                            testTag = "threed_obj_mat_${mat.id}",
                            onClick = { onUpdateSelectedLayerMaterial(mat) },
                        )
                    }
                }
                ThreeDAxisSliderRow(
                    label = "Opacity",
                    value = selectedLayer.opacity * 100f,
                    range = 16f..100f,
                    tag = "threed_obj_opacity_slider",
                    suffix = "%",
                    enabled = !selectedLayer.isLocked,
                ) { pct ->
                    onUpdateSelectedLayerOpacity((pct / 100f).coerceIn(0.16f, 1.0f))
                }
            }
        }
    }

    // 3. Cartoon Shader & Toon Shading
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Stylized Cartoon & Toon Shader", style = MaterialTheme.typography.labelLarge, color = ProGold)

            EffectToggleRow(
                label = "Cartoon Shader (Stylized Rim & Color Boost)",
                checked = matFx.cartoonShaderEnabled,
                tag = "threed_effect_cartoon_switch",
                onToggle = { on -> onUpdateMaterialEffects { it.copy(cartoonShaderEnabled = on) } },
            )
            EffectToggleRow(
                label = "Toon Shading (Cel-Shaded Light Bands)",
                checked = matFx.toonShadingEnabled,
                tag = "threed_effect_toon_switch",
                onToggle = { on -> onUpdateMaterialEffects { it.copy(toonShadingEnabled = on) } },
            )

            if (matFx.toonShadingEnabled) {
                Text("Toon Cel Bands", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4, 5).forEach { bands ->
                        StudioFilterChip(
                            label = "$bands Bands",
                            selected = matFx.toonBands == bands,
                            testTag = "threed_toon_bands_$bands",
                            onClick = { onUpdateMaterialEffects { it.copy(toonBands = bands) } },
                        )
                    }
                }
            }
        }
    }

    // 4. Outline Effect
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EffectToggleRow(
                label = "3D Ink Outline Effect",
                checked = matFx.outlineEffectEnabled,
                tag = "threed_effect_outline_switch",
                onToggle = { on -> onUpdateMaterialEffects { it.copy(outlineEffectEnabled = on) } },
            )
            if (matFx.outlineEffectEnabled) {
                ThreeDAxisSliderRow(
                    label = "Thickness",
                    value = matFx.outlineThickness,
                    range = 0.5f..4.0f,
                    tag = "threed_outline_thickness_slider",
                    suffix = "x",
                ) { v ->
                    onUpdateMaterialEffects { it.copy(outlineThickness = v) }
                }
                Text("Outline Ink Color", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                StudioColorRow(
                    swatches = Cartoon3DMaterialEffectsConfig.outlineSwatches,
                    selectedArgb = matFx.outlineColorArgb,
                    tagPrefix = "threed_outline_color",
                    onPick = { c -> onUpdateMaterialEffects { it.copy(outlineColorArgb = c) } },
                )
            }
        }
    }

    // 5. Soft Shadows & Ambient Occlusion
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Shadows & Ambient Occlusion", style = MaterialTheme.typography.labelLarge, color = ProGold)
            EffectToggleRow(
                label = "Soft Feathered Shadows",
                checked = matFx.softShadowsEnabled,
                tag = "threed_effect_soft_shadows_switch",
                onToggle = { on -> onUpdateMaterialEffects { it.copy(softShadowsEnabled = on) } },
            )
            EffectToggleRow(
                label = "Ambient Occlusion (Cavity & Ground Depth)",
                checked = matFx.ambientOcclusionEnabled,
                tag = "threed_effect_ao_switch",
                onToggle = { on -> onUpdateMaterialEffects { it.copy(ambientOcclusionEnabled = on) } },
            )
            if (matFx.ambientOcclusionEnabled) {
                ThreeDAxisSliderRow(
                    label = "AO Depth",
                    value = matFx.ambientOcclusionStrength * 100f,
                    range = 0f..100f,
                    tag = "threed_ao_strength_slider",
                    suffix = "%",
                ) { pct ->
                    onUpdateMaterialEffects { it.copy(ambientOcclusionStrength = (pct / 100f).coerceIn(0f, 1f)) }
                }
            }
        }
    }
}

@Composable
private fun EffectToggleRow(
    label: String,
    checked: Boolean,
    tag: String,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NavyVoid,
                checkedTrackColor = ElectricBlue,
            ),
            modifier = Modifier.testTag(tag),
        )
    }
}
