package com.example.threed

import androidx.compose.runtime.Composable

/**
 * PHASE 2–5 & 15: Modular 3D Character Editor facade unifying Character Creator,
 * Facial Expressions, Clothing & Accessories, and Lip-Sync inspector panels.
 */
@Composable
fun Cartoon3DCharacterCreatorSection(
    selectedLayer: ThreeDLayerSpec?,
    onSelectStyle: (ThreeDCharacterStyle) -> Unit,
    onAddNewCharacter: (ThreeDCharacterStyle) -> Unit,
    onUpdateConfig: ((ThreeDCharacterConfig) -> ThreeDCharacterConfig) -> Unit,
) {
    ThreeDCharacterCreatorPanel(
        selectedLayer = selectedLayer,
        onSelectStyle = onSelectStyle,
        onAddNewCharacter = onAddNewCharacter,
        onUpdateConfig = onUpdateConfig,
    )
}

@Composable
fun Cartoon3DExpressionsSection(
    selectedLayer: ThreeDLayerSpec?,
    activeLocalMs: Long,
    onSelectExpression: (ThreeDFacialExpression) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onUpdateEyeLook: (Float, Float) -> Unit = { _, _ -> },
    onAddExpressionKeyframe: () -> Unit,
    onJumpToTime: (Long) -> Unit,
    onDeleteExpressionKeyframe: (Long) -> Unit,
) {
    ThreeDFacialExpressionsPanel(
        selectedLayer = selectedLayer,
        activeLocalMs = activeLocalMs,
        onSelectExpression = onSelectExpression,
        onIntensityChange = onIntensityChange,
        onUpdateEyeLook = onUpdateEyeLook,
        onAddExpressionKeyframe = onAddExpressionKeyframe,
        onJumpToTime = onJumpToTime,
        onDeleteExpressionKeyframe = onDeleteExpressionKeyframe,
    )
}

@Composable
fun Cartoon3DClothingSection(
    selectedLayer: ThreeDLayerSpec?,
    onUpdateClothing: ((ThreeDClothingSpec) -> ThreeDClothingSpec) -> Unit,
) {
    ThreeDClothingAccessoriesPanel(
        selectedLayer = selectedLayer,
        onUpdateClothing = onUpdateClothing,
    )
}

@Composable
fun Cartoon3DLipSyncSection(
    selectedLayer: ThreeDLayerSpec?,
    liveLipState: ThreeDLipSyncFrameState,
    audioTrackCount: Int,
    activeLocalMs: Long,
    onUpdateLipSync: ((ThreeDLipSyncConfig) -> ThreeDLipSyncConfig) -> Unit,
    onJumpToTime: (Long) -> Unit,
) {
    ThreeDLipSyncPanel(
        selectedLayer = selectedLayer,
        liveLipState = liveLipState,
        audioTrackCount = audioTrackCount,
        activeLocalMs = activeLocalMs,
        onUpdateLipSync = onUpdateLipSync,
        onJumpToTime = onJumpToTime,
    )
}
