package com.example.threed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ProGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * PHASE 4: 3D Clothing, Accessories & Materials Inspector Panel.
 * Supports customizable tops (T-Shirt, Shirt, Hoodie, Jacket), pants (Jeans, Formal, Shorts, Joggers),
 * shoes (Sneakers, Boots, Formal, Sandals), combinable 3D accessories (Hat, Glasses, Microphone,
 * Megaphone, Stick, Bag), material finishes (Matte, Fabric, Satin, Glossy, Metallic), and color pickers.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ThreeDClothingAccessoriesPanel(
    selectedLayer: ThreeDLayerSpec?,
    onUpdateClothing: ((ThreeDClothingSpec) -> ThreeDClothingSpec) -> Unit,
) {
    if (selectedLayer == null) {
        Text(
            text = "Select a 3D character to customize clothing, shoes, and 3D accessories.",
            color = TextSecondary,
            style = MaterialTheme.typography.bodySmall,
        )
        return
    }
    val cloth = selectedLayer.characterConfig.clothing

    Text("3D Clothing & Accessories", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    Text(
        text = "Customize outfit layers, shoes, combinable 3D props, materials & colors",
        style = MaterialTheme.typography.labelSmall,
        color = TextMuted,
    )

    // Top Style + Color
    Text("Top Outfit", style = MaterialTheme.typography.labelMedium, color = ProGold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThreeDClothingTop.entries.forEach { top ->
            StudioFilterChip(
                label = top.label,
                selected = cloth.topStyle == top,
                testTag = "threed_top_${top.id}",
                onClick = { onUpdateClothing { it.copy(topStyle = top) } },
            )
        }
    }
    StudioColorRow(
        swatches = ThreeDPalettes.primarySwatches,
        selectedArgb = cloth.topColorArgb,
        tagPrefix = "threed_top_color",
        onPick = { color -> onUpdateClothing { it.copy(topColorArgb = color) } },
    )

    // Pants Style + Color
    Text("Pants / Bottom", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThreeDClothingPants.entries.forEach { pants ->
            StudioFilterChip(
                label = pants.label,
                selected = cloth.pantsStyle == pants,
                testTag = "threed_pants_${pants.id}",
                onClick = { onUpdateClothing { it.copy(pantsStyle = pants) } },
            )
        }
    }
    StudioColorRow(
        swatches = ThreeDPalettes.primarySwatches,
        selectedArgb = cloth.pantsColorArgb,
        tagPrefix = "threed_pants_color",
        onPick = { color -> onUpdateClothing { it.copy(pantsColorArgb = color) } },
    )

    // Shoes Style + Color
    Text("3D Shoes", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThreeDShoeStyle.entries.forEach { shoe ->
            StudioFilterChip(
                label = shoe.label,
                selected = cloth.shoeStyle == shoe,
                testTag = "threed_shoe_${shoe.id}",
                onClick = { onUpdateClothing { it.copy(shoeStyle = shoe) } },
            )
        }
    }
    StudioColorRow(
        swatches = ThreeDPalettes.accentSwatches,
        selectedArgb = cloth.shoeColorArgb,
        tagPrefix = "threed_shoe_color",
        onPick = { color -> onUpdateClothing { it.copy(shoeColorArgb = color) } },
    )

    // Combinable 3D Accessories (Hat, Glasses, Microphone, Megaphone, Stick, Bag)
    Text("3D Accessories (Combinable)", style = MaterialTheme.typography.labelMedium, color = ProGold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThreeDAccessoryType.entries.forEach { acc ->
            val enabled = acc in cloth.accessories
            StudioFilterChip(
                label = acc.label,
                selected = enabled,
                testTag = "threed_acc_${acc.id}",
                onClick = {
                    onUpdateClothing { cur ->
                        val updated = if (acc in cur.accessories) {
                            cur.accessories - acc
                        } else {
                            (cur.accessories + acc).distinct()
                        }
                        cur.copy(accessories = updated)
                    }
                },
            )
        }
    }
    Text("Accessory Color", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    StudioColorRow(
        swatches = ThreeDPalettes.accentSwatches,
        selectedArgb = cloth.accessoryColorArgb,
        tagPrefix = "threed_acc_color",
        onPick = { color -> onUpdateClothing { it.copy(accessoryColorArgb = color) } },
    )

    // 3D Material Finish Controls (Clothing + Accessories)
    Text("Clothing Material Finish", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThreeDMaterialFinish.entries.forEach { mat ->
            StudioFilterChip(
                label = mat.label,
                selected = cloth.clothingMaterial == mat,
                testTag = "threed_cloth_mat_${mat.id}",
                onClick = { onUpdateClothing { it.copy(clothingMaterial = mat) } },
            )
        }
    }

    Text("Accessory Material Finish", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThreeDMaterialFinish.entries.forEach { mat ->
            StudioFilterChip(
                label = mat.label,
                selected = cloth.accessoryMaterial == mat,
                testTag = "threed_acc_mat_${mat.id}",
                onClick = { onUpdateClothing { it.copy(accessoryMaterial = mat) } },
            )
        }
    }
}
