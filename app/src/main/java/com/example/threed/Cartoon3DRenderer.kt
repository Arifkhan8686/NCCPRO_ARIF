package com.example.threed

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import com.example.data.local.TimelineTrackItemEntity
import java.io.File

/**
 * PHASE 13 & 15: Real-Time Android-Compatible 3D Renderer Engine for NCC PRO.
 *
 * Uses pure-Kotlin 3D mesh rasterization (Perspective & Orthographic projection, 9-DOF transforms,
 * Z-depth sorting, GLB/glTF 2.0 binary/JSON mesh loading, multi-light Blinn-Phong + Toon/Cartoon
 * shaders, Outline Effect, Soft Shadows, and Ambient Occlusion) — requiring zero extra native JNI
 * dependencies so it runs reliably across all Android ABIs, emulators, and Media3 export surfaces.
 */
object Cartoon3DRenderer {

    fun renderFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        layers: List<ThreeDLayerSpec>,
        sceneConfig: ThreeDSceneConfig,
        globalTimeMs: Long,
        context: Context? = null,
        selectedLayerId: String? = null,
        drawBackdrop: Boolean = true,
        audioItems: List<TimelineTrackItemEntity> = emptyList(),
    ): Cartoon3DRenderTelemetry {
        val fellBack = ThreeDRenderer.drawThreeDScene(
            canvas = canvas,
            width = width,
            height = height,
            layers = layers,
            sceneConfig = sceneConfig,
            globalTimeMs = globalTimeMs,
            context = context,
            selectedLayerId = selectedLayerId,
            drawBackdrop = drawBackdrop,
            audioItems = audioItems,
        )
        val activeCount = layers.count { it.isVisible && it.isActiveAt(globalTimeMs) }
        return Cartoon3DRenderTelemetry(
            triangleCount = ThreeDRenderer.lastRenderedTriangleCount,
            activeObjectCount = activeCount,
            usedFallbackMesh = fellBack,
            shaderSummary = describeActiveShaderPipeline(sceneConfig.materialEffects, sceneConfig.viewportShadingMode),
        )
    }

    fun renderFrameToBitmap(
        width: Int,
        height: Int,
        layers: List<ThreeDLayerSpec>,
        sceneConfig: ThreeDSceneConfig,
        globalTimeMs: Long,
        context: Context? = null,
        drawBackdrop: Boolean = true,
        audioItems: List<TimelineTrackItemEntity> = emptyList(),
    ): Pair<Bitmap, Cartoon3DRenderTelemetry> {
        val safeW = width.coerceIn(64, 2560)
        val safeH = height.coerceIn(64, 2560)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val telemetry = renderFrame(
            canvas = canvas,
            width = safeW.toFloat(),
            height = safeH.toFloat(),
            layers = layers,
            sceneConfig = sceneConfig,
            globalTimeMs = globalTimeMs,
            context = context,
            selectedLayerId = null,
            drawBackdrop = drawBackdrop,
            audioItems = audioItems,
        )
        return bitmap to telemetry
    }

    fun renderStageBackdropPng(
        context: Context,
        projectId: Long,
        sceneConfig: ThreeDSceneConfig,
        width: Int,
        height: Int,
    ): File = ThreeDRenderer.renderStageBackdropPng(
        context = context,
        projectId = projectId,
        lighting = sceneConfig.lightingPreset,
        width = width,
        height = height,
        environment = sceneConfig.environmentPreset,
        customBackgroundUri = sceneConfig.customBackgroundUri,
    )

    fun copyCustomBackgroundToAppStorage(
        context: Context,
        projectId: Long,
        sourceUri: Uri,
    ): String? = ThreeDRenderer.copyCustomBackgroundToAppStorage(context, projectId, sourceUri)

    fun describeActiveShaderPipeline(
        matFx: Cartoon3DMaterialEffectsConfig,
        shadingMode: ThreeDViewportShadingMode = ThreeDViewportShadingMode.MATERIAL_PREVIEW,
    ): String {
        if (shadingMode == ThreeDViewportShadingMode.WIREFRAME) return "Wireframe Mesh"
        if (shadingMode == ThreeDViewportShadingMode.SOLID) return "Solid Clay"
        val parts = buildList {
            add(matFx.materialType.label)
            if (matFx.cartoonShaderEnabled) add("Cartoon")
            if (matFx.toonShadingEnabled) add("Toon-${matFx.toonBands}")
            if (matFx.outlineEffectEnabled) add("Outline")
            if (matFx.ambientOcclusionEnabled) add("AO")
        }
        return parts.joinToString(" · ")
    }
}
