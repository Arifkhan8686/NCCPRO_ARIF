package com.example.threed

import androidx.compose.runtime.Composable

/**
 * PHASE 10 & 15: 3D Camera Controller & Gesture Math.
 * Coordinates touch orbit, pinch zoom, pan, roll, camera presets, focus targets, and keyframes.
 */
object Cartoon3DCameraController {

    fun applyTouchOrbitAndZoom(
        current: ThreeDSceneConfig,
        panDx: Float,
        panDy: Float,
        zoomFactor: Float,
    ): ThreeDSceneConfig = current.copy(
        orbitYawDeg = current.orbitYawDeg - panDx * 0.35f,
        orbitPitchDeg = (current.orbitPitchDeg + panDy * 0.25f).coerceIn(-25f, 80f),
        zoomDistance = (current.zoomDistance / zoomFactor.coerceIn(0.85f, 1.15f)).coerceIn(2.0f, 12.0f),
    ).clamped()

    fun applyTwoFingerPan(
        current: ThreeDSceneConfig,
        dx: Float,
        dy: Float,
    ): ThreeDSceneConfig = current.copy(
        panX = (current.panX + dx * 0.008f).coerceIn(-4f, 4f),
        panY = (current.panY - dy * 0.008f).coerceIn(-3f, 3f),
    ).clamped()

    fun resetCamera(current: ThreeDSceneConfig): ThreeDSceneConfig = current.copy(
        orbitYawDeg = -20f,
        orbitPitchDeg = 15f,
        cameraRollDeg = 0f,
        zoomDistance = 5.0f,
        panX = 0f,
        panY = 0f,
        cameraFocusLayerId = null,
    ).clamped()

    fun evaluateAt(config: ThreeDSceneConfig, timeMs: Long): ThreeDCameraKeyframe =
        config.evaluateCameraAt(timeMs)
}

@Composable
fun Cartoon3DCameraPanel(
    sceneConfig: ThreeDSceneConfig,
    layers: List<ThreeDLayerSpec>,
    playheadMs: Long,
    onUpdateConfig: ((ThreeDSceneConfig) -> ThreeDSceneConfig) -> Unit,
    onJumpToTime: (Long) -> Unit,
) {
    ThreeDCameraInspectorPanel(
        sceneConfig = sceneConfig,
        layers = layers,
        playheadMs = playheadMs,
        onUpdateConfig = onUpdateConfig,
        onJumpToTime = onJumpToTime,
    )
}
