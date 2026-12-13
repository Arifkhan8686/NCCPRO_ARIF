package com.example.threed

import androidx.compose.runtime.Composable

/**
 * PHASE 11 & 15: 3D Lighting Controller.
 * Manages Directional, Point, Spot, Ambient, Environment Lighting, Brightness, and Shadows.
 */
object Cartoon3DLightingController {

    fun applyPreset(
        current: ThreeDSceneConfig,
        preset: ThreeDLightingPreset,
    ): ThreeDSceneConfig = current.copy(
        lightingPreset = preset,
        lightingConfig = ThreeDLightingConfig.fromPreset(preset),
    ).clamped()

    fun activeLightsBadge(config: ThreeDLightingConfig): String {
        val parts = buildList {
            if (config.directionalEnabled) add("Dir")
            if (config.pointLightEnabled) add("Pt")
            if (config.spotLightEnabled) add("Spot")
        }
        return if (parts.isEmpty()) "Ambient" else parts.joinToString("+")
    }
}

@Composable
fun Cartoon3DLightingPanel(
    sceneConfig: ThreeDSceneConfig,
    onUpdateConfig: ((ThreeDSceneConfig) -> ThreeDSceneConfig) -> Unit,
) {
    ThreeDLightingInspectorPanel(
        sceneConfig = sceneConfig,
        onUpdateConfig = onUpdateConfig,
    )
}
