package com.example.threed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ProGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * PART 2 · SECTION 4: Material & Texture Studio Panel (All 12 Material Tools).
 *
 * Implements:
 * Material Editor, Texture Editor, Color Picker, Metallic, Roughness, Transparency,
 * Normal Map, Bump Map, UV Mapping, Texture Painting, PBR Materials, Shader Editor.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDPart2MaterialStudioPanel(
    sceneConfig: ThreeDSceneConfig,
    selectedLayer: ThreeDLayerSpec?,
    onUpdateMaterialEffects: ((Cartoon3DMaterialEffectsConfig) -> Cartoon3DMaterialEffectsConfig) -> Unit,
    onUpdateSelectedLayerMaterialType: (Cartoon3DMaterialType?) -> Unit,
    onUpdateSelectedSurfaceMaterial: (Boolean, (ThreeDMaterialSurfaceConfig) -> ThreeDMaterialSurfaceConfig) -> Unit,
    onApplyPbrPreset: (ThreeDPbrPreset) -> Unit,
    onPaintTextureStroke: (Long) -> Unit,
    onUpdateSelectedPrimaryColor: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTool by remember { mutableStateOf(ThreeDMaterialTool.MATERIAL_EDITOR) }
    val surf = selectedLayer?.surfaceMaterial ?: ThreeDMaterialSurfaceConfig()
    val fx = sceneConfig.materialEffects

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("threed_p2_material_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                Text("Material & Texture Studio (12 Tools)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            }
            Text(
                text = surf.shaderMode.label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = ElectricCyan,
            )
        }

        // All 12 Material & Texture Tools Selector
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ThreeDMaterialTool.entries.forEach { tool ->
                StudioFilterChip(
                    label = tool.label,
                    selected = activeTool == tool,
                    testTag = "threed_p2_mat_tool_${tool.id}",
                    onClick = { activeTool = tool },
                )
            }
        }

        // Active Material Tool Inspector Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${activeTool.label} · ${selectedLayer?.label ?: "Scene"}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ProGold,
                )

                when (activeTool) {
                    ThreeDMaterialTool.MATERIAL_EDITOR -> {
                        Text("Base Material Type (Scene & Selected Layer)", fontSize = 11.sp, color = ElectricCyan)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Cartoon3DMaterialType.entries.forEach { matType ->
                                val isSel = (selectedLayer?.materialOverride ?: fx.materialType) == matType
                                StudioFilterChip(
                                    label = matType.label,
                                    selected = isSel,
                                    testTag = "threed_p2_mat_type_${matType.id}",
                                    onClick = {
                                        onUpdateMaterialEffects { it.copy(materialType = matType) }
                                        onUpdateSelectedLayerMaterialType(matType)
                                    },
                                )
                            }
                        }
                        ThreeDAxisSliderRow("Metallic", surf.metallic, 0f..1f, "threed_p2_mat_ed_met") { v ->
                            onUpdateSelectedSurfaceMaterial(false) { it.copy(metallic = v) }
                        }
                        ThreeDAxisSliderRow("Roughness", surf.roughness, 0.05f..1f, "threed_p2_mat_ed_rgh") { v ->
                            onUpdateSelectedSurfaceMaterial(false) { it.copy(roughness = v) }
                        }
                    }

                    ThreeDMaterialTool.TEXTURE_EDITOR -> {
                        Text("Procedural Surface Texture Pattern", fontSize = 11.sp, color = ElectricCyan)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDProceduralTexturePattern.entries.forEach { pattern ->
                                StudioFilterChip(
                                    label = pattern.label,
                                    selected = surf.texturePattern == pattern,
                                    testTag = "threed_p2_tex_pat_${pattern.id}",
                                    onClick = { onUpdateSelectedSurfaceMaterial(true) { it.copy(texturePattern = pattern) } },
                                )
                            }
                        }
                    }

                    ThreeDMaterialTool.COLOR_PICKER -> {
                        Text("Primary 3D Surface Albedo Color", fontSize = 11.sp, color = TextSecondary)
                        StudioColorRow(
                            swatches = ThreeDPalettes.primarySwatches,
                            selectedArgb = selectedLayer?.primaryColorArgb ?: 0xFF2979FFL,
                            tagPrefix = "threed_p2_mat_primary_color",
                            onPick = onUpdateSelectedPrimaryColor,
                        )
                        Text("Accent & Trim Swatches", fontSize = 11.sp, color = TextSecondary)
                        StudioColorRow(
                            swatches = ThreeDPalettes.accentSwatches,
                            selectedArgb = selectedLayer?.primaryColorArgb ?: 0xFFF5C542L,
                            tagPrefix = "threed_p2_mat_accent_color",
                            onPick = onUpdateSelectedPrimaryColor,
                        )
                    }

                    ThreeDMaterialTool.METALLIC -> {
                        ThreeDAxisSliderRow("Metallic", surf.metallic, 0f..1f, "threed_p2_metallic_slider") { v ->
                            onUpdateSelectedSurfaceMaterial(false) { it.copy(metallic = v) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip("Dielectric (0%)", surf.metallic < 0.1f, "threed_p2_met_0") {
                                onUpdateSelectedSurfaceMaterial(true) { it.copy(metallic = 0.02f) }
                            }
                            StudioFilterChip("Satin (50%)", surf.metallic in 0.4f..0.6f, "threed_p2_met_50") {
                                onUpdateSelectedSurfaceMaterial(true) { it.copy(metallic = 0.50f) }
                            }
                            StudioFilterChip("Pure Metal (95%)", surf.metallic > 0.85f, "threed_p2_met_95") {
                                onUpdateSelectedSurfaceMaterial(true) { it.copy(metallic = 0.95f) }
                            }
                        }
                    }

                    ThreeDMaterialTool.ROUGHNESS -> {
                        ThreeDAxisSliderRow("Roughness", surf.roughness, 0.05f..1f, "threed_p2_roughness_slider") { v ->
                            onUpdateSelectedSurfaceMaterial(false) { it.copy(roughness = v) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip("Mirror (0.08)", surf.roughness <= 0.15f, "threed_p2_rgh_mirror") {
                                onUpdateSelectedSurfaceMaterial(true) { it.copy(roughness = 0.08f) }
                            }
                            StudioFilterChip("Gloss (0.30)", surf.roughness in 0.22f..0.40f, "threed_p2_rgh_gloss") {
                                onUpdateSelectedSurfaceMaterial(true) { it.copy(roughness = 0.30f) }
                            }
                            StudioFilterChip("Matte (0.90)", surf.roughness >= 0.80f, "threed_p2_rgh_matte") {
                                onUpdateSelectedSurfaceMaterial(true) { it.copy(roughness = 0.90f) }
                            }
                        }
                    }

                    ThreeDMaterialTool.TRANSPARENCY -> {
                        ThreeDAxisSliderRow("Glass Transp", surf.transparency, 0f..0.85f, "threed_p2_transparency_slider") { v ->
                            onUpdateSelectedSurfaceMaterial(false) { it.copy(transparency = v) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip("Opaque", surf.transparency < 0.05f, "threed_p2_trn_opaque") {
                                onUpdateSelectedSurfaceMaterial(true) { it.copy(transparency = 0f) }
                            }
                            StudioFilterChip("Frosted (50%)", surf.transparency in 0.4f..0.6f, "threed_p2_trn_frost") {
                                onUpdateSelectedSurfaceMaterial(true) { it.copy(transparency = 0.50f) }
                            }
                            StudioFilterChip("Crystal (75%)", surf.transparency >= 0.70f, "threed_p2_trn_glass") {
                                onUpdateSelectedSurfaceMaterial(true) { it.copy(transparency = 0.75f) }
                            }
                        }
                    }

                    ThreeDMaterialTool.NORMAL_MAP -> {
                        ThreeDAxisSliderRow("Normal Str", surf.normalMapStrength, 0f..1f, "threed_p2_normal_map_slider") { v ->
                            onUpdateSelectedSurfaceMaterial(false) { it.copy(normalMapStrength = v) }
                        }
                        Text("Perturbs per-triangle surface normals for micro-faceted depth relief.", fontSize = 11.sp, color = TextMuted)
                    }

                    ThreeDMaterialTool.BUMP_MAP -> {
                        ThreeDAxisSliderRow("Bump Height", surf.bumpMapStrength, 0f..1f, "threed_p2_bump_map_slider") { v ->
                            onUpdateSelectedSurfaceMaterial(false) { it.copy(bumpMapStrength = v) }
                        }
                        Text("Adds tactile procedural height shading across sculpted 3D faces.", fontSize = 11.sp, color = TextMuted)
                    }

                    ThreeDMaterialTool.UV_MAPPING -> {
                        ThreeDAxisSliderRow("UV Scale X", surf.uvScaleX, 0.25f..4f, "threed_p2_uv_sx", suffix = "x") { v ->
                            onUpdateSelectedSurfaceMaterial(false) { it.copy(uvScaleX = v) }
                        }
                        ThreeDAxisSliderRow("UV Scale Y", surf.uvScaleY, 0.25f..4f, "threed_p2_uv_sy", suffix = "x") { v ->
                            onUpdateSelectedSurfaceMaterial(false) { it.copy(uvScaleY = v) }
                        }
                        ThreeDAxisSliderRow("UV Offset X", surf.uvOffsetX, -1f..1f, "threed_p2_uv_ox") { v ->
                            onUpdateSelectedSurfaceMaterial(false) { it.copy(uvOffsetX = v) }
                        }
                        ThreeDAxisSliderRow("UV Offset Y", surf.uvOffsetY, -1f..1f, "threed_p2_uv_oy") { v ->
                            onUpdateSelectedSurfaceMaterial(false) { it.copy(uvOffsetY = v) }
                        }
                    }

                    ThreeDMaterialTool.TEXTURE_PAINTING -> {
                        Text("Brush Color · ${surf.paintStrokesCount} painted strokes", fontSize = 11.sp, color = ElectricCyan)
                        StudioColorRow(
                            swatches = ThreeDPalettes.accentSwatches,
                            selectedArgb = surf.paintBrushColorArgb,
                            tagPrefix = "threed_p2_paint_color",
                        ) { c -> onUpdateSelectedSurfaceMaterial(false) { it.copy(paintBrushColorArgb = c) } }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onPaintTextureStroke(surf.paintBrushColorArgb) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                                modifier = Modifier.testTag("threed_p2_paint_stroke_btn"),
                            ) {
                                Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Paint Stroke", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    onUpdateSelectedSurfaceMaterial(true) {
                                        it.copy(paintStrokesCount = 0, texturePattern = ThreeDProceduralTexturePattern.SOLID)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, NavyBorder),
                                modifier = Modifier.testTag("threed_p2_paint_clear_btn"),
                            ) {
                                Text("Clear Paint", fontSize = 11.sp, color = TextSecondary)
                            }
                        }
                    }

                    ThreeDMaterialTool.PBR_MATERIALS -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDPbrPreset.entries.forEach { preset ->
                                StudioFilterChip(
                                    label = preset.label,
                                    selected = surf.pbrPreset == preset,
                                    testTag = "threed_p2_pbr_${preset.id}",
                                    onClick = { onApplyPbrPreset(preset) },
                                )
                            }
                        }
                    }

                    ThreeDMaterialTool.SHADER_EDITOR -> {
                        Text("Active Shader Graph Node", fontSize = 11.sp, color = ElectricCyan)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDShaderNodeMode.entries.forEach { mode ->
                                StudioFilterChip(
                                    label = mode.label,
                                    selected = surf.shaderMode == mode,
                                    testTag = "threed_p2_shader_${mode.id}",
                                    onClick = { onUpdateSelectedSurfaceMaterial(true) { it.copy(shaderMode = mode) } },
                                )
                            }
                        }
                        Part2ToggleRow("Cartoon Ink Outline Shader", fx.outlineEffectEnabled, "threed_p2_shd_outline") { on ->
                            onUpdateMaterialEffects { it.copy(outlineEffectEnabled = on) }
                        }
                        Part2ToggleRow("Cel Toon Banding", fx.toonShadingEnabled, "threed_p2_shd_toon") { on ->
                            onUpdateMaterialEffects { it.copy(toonShadingEnabled = on) }
                        }
                        Part2ToggleRow("Ambient Occlusion", fx.ambientOcclusionEnabled, "threed_p2_shd_ao") { on ->
                            onUpdateMaterialEffects { it.copy(ambientOcclusionEnabled = on) }
                        }
                    }
                }
            }
        }
    }
}

/**
 * PART 2 · SECTION 5: Environment & World Builder Panel (All 10 World Tools).
 *
 * Implements:
 * Sky Creator, Terrain Creator, Grass, Trees, Mountains,
 * Water, Clouds, Buildings, Roads, Environment Lighting.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDPart2WorldStudioPanel(
    sceneConfig: ThreeDSceneConfig,
    onUpdateWorldConfig: (Boolean, (ThreeDWorldConfig) -> ThreeDWorldConfig) -> Unit,
    onResetWorldConfig: () -> Unit,
    onUpdateSceneConfig: ((ThreeDSceneConfig) -> ThreeDSceneConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTool by remember { mutableStateOf(ThreeDWorldTool.SKY_CREATOR) }
    val world = sceneConfig.worldConfig

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("threed_p2_world_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Landscape, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                Text("Environment & World Builder (10 Tools)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            }
            OutlinedButton(
                onClick = onResetWorldConfig,
                enabled = world.hasWorldElements,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, NavyBorder),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.testTag("threed_p2_world_reset_btn"),
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = ProGold, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Clear", fontSize = 11.sp, color = ProGold)
            }
        }

        // All 10 Environment & World Tools Selector
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ThreeDWorldTool.entries.forEach { tool ->
                StudioFilterChip(
                    label = tool.label,
                    selected = activeTool == tool,
                    testTag = "threed_p2_world_tool_${tool.id}",
                    onClick = { activeTool = tool },
                )
            }
        }

        // Active World Tool Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(activeTool.label, style = MaterialTheme.typography.labelLarge, color = ProGold)

                when (activeTool) {
                    ThreeDWorldTool.SKY_CREATOR -> {
                        Part2ToggleRow("Enable Custom Procedural Sky Dome", world.customSkyEnabled, "threed_p2_sky_toggle") { on ->
                            onUpdateWorldConfig(true) { it.copy(customSkyEnabled = on) }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDSkyTimePreset.entries.forEach { preset ->
                                StudioFilterChip(
                                    label = preset.label,
                                    selected = world.skyPreset == preset && world.customSkyEnabled,
                                    testTag = "threed_p2_sky_${preset.id}",
                                    onClick = { onUpdateWorldConfig(true) { it.copy(customSkyEnabled = true, skyPreset = preset) } },
                                )
                            }
                        }
                    }

                    ThreeDWorldTool.TERRAIN_CREATOR -> {
                        Part2ToggleRow("Generate 3D Undulating Terrain Mesh", world.terrainEnabled, "threed_p2_terrain_toggle") { on ->
                            onUpdateWorldConfig(true) { it.copy(terrainEnabled = on) }
                        }
                        ThreeDAxisSliderRow("Hill Height", world.terrainHeight, 0f..1.5f, "threed_p2_terrain_height", suffix = "m") { v ->
                            onUpdateWorldConfig(false) { it.copy(terrainEnabled = true, terrainHeight = v) }
                        }
                    }

                    ThreeDWorldTool.GRASS -> {
                        ThreeDAxisSliderRow("Grass Tufts", world.grassDensity.toFloat(), 0f..24f, "threed_p2_grass_slider") { v ->
                            onUpdateWorldConfig(false) { it.copy(grassDensity = v.roundToInt()) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip("None", world.grassDensity == 0, "threed_p2_grass_0") {
                                onUpdateWorldConfig(true) { it.copy(grassDensity = 0) }
                            }
                            StudioFilterChip("Meadow (12)", world.grassDensity in 8..16, "threed_p2_grass_12") {
                                onUpdateWorldConfig(true) { it.copy(grassDensity = 12) }
                            }
                            StudioFilterChip("Lush Field (24)", world.grassDensity >= 20, "threed_p2_grass_24") {
                                onUpdateWorldConfig(true) { it.copy(grassDensity = 24) }
                            }
                        }
                    }

                    ThreeDWorldTool.TREES -> {
                        ThreeDAxisSliderRow("3D Trees", world.treeCount.toFloat(), 0f..12f, "threed_p2_trees_slider") { v ->
                            onUpdateWorldConfig(false) { it.copy(treeCount = v.roundToInt()) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip("0 Trees", world.treeCount == 0, "threed_p2_trees_0") {
                                onUpdateWorldConfig(true) { it.copy(treeCount = 0) }
                            }
                            StudioFilterChip("Grove (4)", world.treeCount in 3..6, "threed_p2_trees_4") {
                                onUpdateWorldConfig(true) { it.copy(treeCount = 4) }
                            }
                            StudioFilterChip("Forest (10)", world.treeCount >= 8, "threed_p2_trees_10") {
                                onUpdateWorldConfig(true) { it.copy(treeCount = 10) }
                            }
                        }
                    }

                    ThreeDWorldTool.MOUNTAINS -> {
                        ThreeDAxisSliderRow("Peak Height", world.mountainHeight, 0f..2.5f, "threed_p2_mountains_slider", suffix = "m") { v ->
                            onUpdateWorldConfig(false) { it.copy(mountainHeight = v) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip("Flat", world.mountainHeight < 0.1f, "threed_p2_mnt_0") {
                                onUpdateWorldConfig(true) { it.copy(mountainHeight = 0f) }
                            }
                            StudioFilterChip("Foothills", world.mountainHeight in 0.7f..1.4f, "threed_p2_mnt_mid") {
                                onUpdateWorldConfig(true) { it.copy(mountainHeight = 1.15f) }
                            }
                            StudioFilterChip("Alpine Range", world.mountainHeight >= 1.8f, "threed_p2_mnt_high") {
                                onUpdateWorldConfig(true) { it.copy(mountainHeight = 2.2f) }
                            }
                        }
                    }

                    ThreeDWorldTool.WATER -> {
                        Part2ToggleRow("Enable Shimmering 3D Water Plane", world.waterEnabled, "threed_p2_water_toggle") { on ->
                            onUpdateWorldConfig(true) { it.copy(waterEnabled = on) }
                        }
                        ThreeDAxisSliderRow("Water Level", world.waterLevel, 0f..0.8f, "threed_p2_water_level", suffix = "m") { v ->
                            onUpdateWorldConfig(false) { it.copy(waterEnabled = true, waterLevel = v) }
                        }
                    }

                    ThreeDWorldTool.CLOUDS -> {
                        ThreeDAxisSliderRow("Cloud Count", world.cloudDensity.toFloat(), 0f..10f, "threed_p2_clouds_slider") { v ->
                            onUpdateWorldConfig(false) { it.copy(cloudDensity = v.roundToInt()) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip("Clear", world.cloudDensity == 0, "threed_p2_cld_0") {
                                onUpdateWorldConfig(true) { it.copy(cloudDensity = 0) }
                            }
                            StudioFilterChip("Partly Cloudy", world.cloudDensity in 3..6, "threed_p2_cld_4") {
                                onUpdateWorldConfig(true) { it.copy(cloudDensity = 4) }
                            }
                            StudioFilterChip("Sky Deck (9)", world.cloudDensity >= 8, "threed_p2_cld_9") {
                                onUpdateWorldConfig(true) { it.copy(cloudDensity = 9) }
                            }
                        }
                    }

                    ThreeDWorldTool.BUILDINGS -> {
                        ThreeDAxisSliderRow("Buildings", world.buildingCount.toFloat(), 0f..10f, "threed_p2_buildings_slider") { v ->
                            onUpdateWorldConfig(false) { it.copy(buildingCount = v.roundToInt()) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip("None", world.buildingCount == 0, "threed_p2_bld_0") {
                                onUpdateWorldConfig(true) { it.copy(buildingCount = 0) }
                            }
                            StudioFilterChip("Village (3)", world.buildingCount in 2..4, "threed_p2_bld_3") {
                                onUpdateWorldConfig(true) { it.copy(buildingCount = 3) }
                            }
                            StudioFilterChip("City Skyline (8)", world.buildingCount >= 7, "threed_p2_bld_8") {
                                onUpdateWorldConfig(true) { it.copy(buildingCount = 8) }
                            }
                        }
                    }

                    ThreeDWorldTool.ROADS -> {
                        Part2ToggleRow("Enable 3D Asphalt Highway & Lane Stripes", world.roadEnabled, "threed_p2_roads_toggle") { on ->
                            onUpdateWorldConfig(true) { it.copy(roadEnabled = on) }
                        }
                    }

                    ThreeDWorldTool.ENVIRONMENT_LIGHTING -> {
                        ThreeDAxisSliderRow("Env Glow", world.envLightStrength, 0.1f..2.0f, "threed_p2_world_env_light") { v ->
                            onUpdateWorldConfig(false) { it.copy(envLightStrength = v) }
                            onUpdateSceneConfig { it.copy(lightingConfig = it.lightingConfig.copy(environmentLightStrength = (v * 0.6f).coerceIn(0f, 1.2f))) }
                        }
                        Text("Stage Backdrop Environment (12 Presets)", fontSize = 11.sp, color = ElectricCyan)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            ThreeDEnvironmentPreset.entries.forEach { env ->
                                StudioFilterChip(
                                    label = env.label,
                                    selected = sceneConfig.environmentPreset == env,
                                    testTag = "threed_p2_world_env_${env.id}",
                                    onClick = { onUpdateSceneConfig { it.copy(environmentPreset = env) } },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
