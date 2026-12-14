package com.example.threed

import androidx.compose.runtime.Composable

/**
 * PHASE 6 & 15: Modular 3D Scene Builder Editor panel.
 */
@Composable
fun Cartoon3DSceneEditorPanel(
    sceneConfig: ThreeDSceneConfig,
    sceneDurationMs: Long,
    hasBackgroundVideo: Boolean,
    onUpdateConfig: ((ThreeDSceneConfig) -> ThreeDSceneConfig) -> Unit,
    onImportBackgroundImage: () -> Unit,
    onClearBackgroundImage: () -> Unit,
    onImportGltf: () -> Unit,
    onSelectDuration: (Long) -> Unit,
    onRequestRenameScene: () -> Unit = {},
    onDuplicateScene: () -> Unit = {},
) {
    ThreeDSceneBuilderPanel(
        sceneConfig = sceneConfig,
        sceneDurationMs = sceneDurationMs,
        hasBackgroundVideo = hasBackgroundVideo,
        onUpdateConfig = onUpdateConfig,
        onImportBackgroundImage = onImportBackgroundImage,
        onClearBackgroundImage = onClearBackgroundImage,
        onImportGltf = onImportGltf,
        onSelectDuration = onSelectDuration,
        onRequestRenameScene = onRequestRenameScene,
        onDuplicateScene = onDuplicateScene,
    )
}
