package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.core.ExportResolution
import com.example.data.model.AspectRatioPreset
import com.example.media.export.OutroConfig
import com.example.threed.Cartoon3DExportConfig
import com.example.threed.Cartoon3DExportUiState
import com.example.threed.GltfMeshLoader
import com.example.threed.ThreeDAi3DStudioService
import com.example.threed.ThreeDAi3DTool
import com.example.threed.ThreeDAiUiState
import com.example.threed.ThreeDAssetExportUiState
import com.example.threed.ThreeDColorProfile
import com.example.threed.ThreeDEnvironmentPreset
import com.example.threed.ThreeDExportFormatTool
import com.example.threed.ThreeDGeometryNodeMode
import com.example.threed.ThreeDLayerSpec
import com.example.threed.ThreeDMultiFormatExporter
import com.example.threed.ThreeDPart3AiStudioPanel
import com.example.threed.ThreeDPart3ProToolsPanel
import com.example.threed.ThreeDPart3RenderExportPanel
import com.example.threed.ThreeDProPipelineConfig
import com.example.threed.ThreeDProTool
import com.example.threed.ThreeDRenderBackend
import com.example.threed.ThreeDRenderEngineConfig
import com.example.threed.ThreeDRenderQueueItem
import com.example.threed.ThreeDRenderer
import com.example.threed.ThreeDRenderingTool
import com.example.threed.ThreeDSceneConfig
import com.example.threed.ThreeDSculptBrushType
import com.example.ui.theme.NccProTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
class ThreeDStudioPart3Test {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun part3ToolCatalogCounts_matchAllRequestedCapabilities() {
        assertEquals(10, ThreeDRenderingTool.entries.size)
        assertEquals(10, ThreeDAi3DTool.entries.size)
        assertEquals(10, ThreeDExportFormatTool.entries.size)
        assertEquals(15, ThreeDProTool.entries.size)
    }

    @Test
    fun renderConfigAndProPipeline_roundTripJsonInSceneConfig() {
        val original = ThreeDSceneConfig(
            sceneName = "Part 3 Cinema Scene",
            renderConfig = ThreeDRenderEngineConfig(
                realTimePreviewEnabled = true,
                renderBackend = ThreeDRenderBackend.CPU,
                shadowsRenderingEnabled = false,
                reflectionEnabled = true,
                reflectionStrength = 0.72f,
                ambientOcclusionEnabled = true,
                ambientOcclusionStrength = 0.68f,
                motionBlurEnabled = true,
                motionBlurShutter = 0.60f,
                denoisingEnabled = true,
                denoisingStrength = 0.85f,
                renderSamples = 64,
            ),
            proPipeline = ThreeDProPipelineConfig(
                nodeEditorBypass = false,
                nodeDisplacementStrength = 0.35f,
                geometryNodeMode = ThreeDGeometryNodeMode.SPIRAL_ORBIT,
                geometryNodeInstances = 4,
                geometryNodeRadius = 1.85f,
                compositorEnabled = true,
                compositorBloom = 0.42f,
                compositorVignette = 0.33f,
                compositorChromaticAberration = 0.25f,
                uvUnwrapMode = "Cylindrical",
                activeSculptBrush = ThreeDSculptBrushType.PINCH_SHARP,
                retopologyTargetRatio = 0.65f,
                motionTrackingEnabled = true,
                motionTrackPoints = 10,
                cameraFocalLengthMm = 50f,
                cameraSensorWidthMm = 36f,
                sceneCompositingAlphaBlend = 0.88f,
                colorProfile = ThreeDColorProfile.ACES_FILMIC,
                colorExposureEv = 0.45f,
                colorGamma = 1.15f,
                renderQueue = listOf(
                    ThreeDRenderQueueItem(
                        id = "rq_1",
                        title = "Cinema · Export MP4",
                        format = ThreeDExportFormatTool.EXPORT_MP4,
                        resolutionLabel = "4K",
                        fps = 60,
                        status = "Queued",
                    ),
                ),
            ),
        )

        val restored = ThreeDSceneConfig.fromJson(original.toJson())
        assertEquals(ThreeDRenderBackend.CPU, restored.renderConfig.renderBackend)
        assertEquals(false, restored.renderConfig.shadowsRenderingEnabled)
        assertEquals(true, restored.renderConfig.motionBlurEnabled)
        assertEquals(64, restored.renderConfig.renderSamples)
        assertEquals(ThreeDGeometryNodeMode.SPIRAL_ORBIT, restored.proPipeline.geometryNodeMode)
        assertEquals(4, restored.proPipeline.geometryNodeInstances)
        assertEquals(ThreeDColorProfile.ACES_FILMIC, restored.proPipeline.colorProfile)
        assertEquals(50f, restored.proPipeline.cameraFocalLengthMm, 0.01f)
        assertEquals(1, restored.proPipeline.renderQueue.size)
        assertEquals(ThreeDExportFormatTool.EXPORT_MP4, restored.proPipeline.renderQueue.first().format)
    }

    @Test
    fun mandatoryThreeSecondBrandedOutro_isPermanentlyLockedAcrossResolutionsAndBackends() {
        val disabledAttempt = OutroConfig(
            enabled = false,
            durationSeconds = 0,
            primaryText = "",
            subtitleText = "",
        )
        val gpuConfig = Cartoon3DExportConfig(
            aspectRatio = AspectRatioPreset.RATIO_16_9,
            resolution = ExportResolution.UHD_4K,
            fps = 60,
            outroConfig = disabledAttempt,
            useHardwareEncoder = true,
        )
        val cpuConfig = gpuConfig.copy(useHardwareEncoder = false)

        assertEquals(3, gpuConfig.outroDurationSeconds)
        assertEquals(11_000L, gpuConfig.totalOutputDurationMs(8_000L))
        assertTrue(gpuConfig.enforcedOutro.enabled)
        assertEquals(3, gpuConfig.enforcedOutro.durationSeconds)
        assertEquals("Movies/NCCPRO/3DStudio/", gpuConfig.targetDisplayPath)
        assertTrue(gpuConfig.toExportSettings().useHardwareEncoder)
        assertTrue(!cpuConfig.toExportSettings().useHardwareEncoder)
        assertTrue(Cartoon3DExportConfig.supportedResolutions.containsAll(
            listOf(ExportResolution.HD_720P, ExportResolution.FHD_1080P, ExportResolution.QHD_2K, ExportResolution.UHD_4K)
        ))
        assertTrue(Cartoon3DExportConfig.supportedFrameRates.containsAll(listOf(30, 60)))
        assertTrue(Cartoon3DExportConfig.supportedAspectRatios.containsAll(
            listOf(AspectRatioPreset.RATIO_9_16, AspectRatioPreset.RATIO_16_9, AspectRatioPreset.RATIO_1_1)
        ))
    }

    @Test
    fun multiFormatExporter_generatesValidPngJpgGifObjStlGltfGlbAndFbxFiles(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val starter = ThreeDLayerSpec.createStarterScene(6_000L)
        val sceneCfg = ThreeDSceneConfig(
            sceneName = "NCC Export Test",
            showBackdrop = true,
        )
        val exportCfg = Cartoon3DExportConfig(
            aspectRatio = AspectRatioPreset.RATIO_1_1,
            resolution = ExportResolution.HD_720P,
            fps = 30,
        )

        val formats = listOf(
            ThreeDExportFormatTool.EXPORT_PNG,
            ThreeDExportFormatTool.EXPORT_JPG,
            ThreeDExportFormatTool.EXPORT_GIF,
            ThreeDExportFormatTool.EXPORT_OBJ,
            ThreeDExportFormatTool.EXPORT_STL,
            ThreeDExportFormatTool.EXPORT_GLTF,
            ThreeDExportFormatTool.EXPORT_GLB,
            ThreeDExportFormatTool.EXPORT_FBX,
        )

        for (fmt in formats) {
            val result = ThreeDMultiFormatExporter.exportAsset(
                context = context,
                projectTitle = "NCC_Part3_Test",
                format = fmt,
                layers = starter,
                sceneConfig = sceneCfg,
                sceneDurationMs = 4_000L,
                playheadMs = 1_000L,
                audioItems = emptyList(),
                exportConfig = exportCfg,
                onProgress = { _, _ -> },
            )
            assertTrue("Expected Completed for $fmt but got $result", result is ThreeDAssetExportUiState.Completed)
            val completed = result as ThreeDAssetExportUiState.Completed
            val outFile = File(completed.filePath)
            assertTrue("File should exist for $fmt", outFile.exists() && outFile.length() > 32L)

            when (fmt) {
                ThreeDExportFormatTool.EXPORT_GIF -> {
                    val header = outFile.readBytes().take(6).toByteArray().toString(Charsets.US_ASCII)
                    assertEquals("GIF89a", header)
                    assertTrue(completed.details.contains("3s NCC PRO"))
                }
                ThreeDExportFormatTool.EXPORT_OBJ -> {
                    val txt = outFile.readText()
                    assertTrue(txt.contains("v ") && txt.contains("f "))
                }
                ThreeDExportFormatTool.EXPORT_STL -> {
                    val txt = outFile.readText()
                    assertTrue(txt.startsWith("solid ") && txt.contains("facet normal"))
                }
                ThreeDExportFormatTool.EXPORT_GLTF -> {
                    val txt = outFile.readText()
                    assertTrue(txt.contains("\"version\": \"2.0\"") || txt.contains("\"version\":\"2.0\""))
                }
                ThreeDExportFormatTool.EXPORT_GLB -> {
                    val parsed = GltfMeshLoader.parseGltfOrGlb(outFile.absolutePath, outFile.readBytes())
                    assertNotNull("Exported GLB must parse cleanly in GltfMeshLoader", parsed)
                    assertTrue((parsed?.triangleCount ?: 0) > 0)
                }
                ThreeDExportFormatTool.EXPORT_FBX -> {
                    val txt = outFile.readText()
                    assertTrue(txt.contains("FBXHeaderExtension"))
                }
                else -> Unit
            }
            outFile.delete()
        }
    }

    @Test
    fun ai3DStudioService_synthesizesRealWavAndDeterministicBlueprintsForAllTenTools(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val service = ThreeDAi3DStudioService()

        for (tool in ThreeDAi3DTool.entries) {
            val bp = service.buildDeterministicBlueprint(tool, "Neon gold rocket dance in cyber city")
            assertEquals(tool, bp.tool)
            assertTrue(bp.summary.isNotBlank())
        }

        val voice = service.synthesizeAiVoiceWav(
            context = context,
            projectId = 77L,
            scriptText = "Welcome to NCC PRO 3D Animation Studio by ARIF SKP",
            startMs = 500L,
        )
        assertTrue(voice.file.exists() && voice.file.length() > 1000L)
        assertEquals("RIFF", voice.file.readBytes().take(4).toByteArray().toString(Charsets.US_ASCII))
        assertTrue(voice.visemeCues.isNotEmpty())
        assertTrue(voice.waveformPeaks.size == 48)
        assertTrue(voice.file.delete())
    }

    @Test
    fun renderer_appliesPart3ReflectionsGeometryNodesAndPreservesGreenScreenChroma() {
        val layers = ThreeDLayerSpec.createStarterScene(6_000L)
        val proScene = ThreeDSceneConfig(
            showBackdrop = true,
            renderConfig = ThreeDRenderEngineConfig(
                shadowsRenderingEnabled = true,
                reflectionEnabled = true,
                reflectionStrength = 0.75f,
                ambientOcclusionEnabled = true,
                motionBlurEnabled = true,
                denoisingEnabled = true,
            ),
            proPipeline = ThreeDProPipelineConfig(
                geometryNodeMode = ThreeDGeometryNodeMode.RING_ARRAY,
                geometryNodeInstances = 3,
                compositorEnabled = true,
                compositorBloom = 0.5f,
                compositorVignette = 0.4f,
                motionTrackingEnabled = true,
                colorProfile = ThreeDColorProfile.ACES_FILMIC,
            ),
        )

        val bmp = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888)
        ThreeDRenderer.drawThreeDScene(
            canvas = Canvas(bmp),
            width = 240f,
            height = 240f,
            layers = layers,
            sceneConfig = proScene,
            globalTimeMs = 1_200L,
            drawBackdrop = true,
        )
        assertTrue(ThreeDRenderer.lastRenderedTriangleCount > 100)
        bmp.recycle()

        // Verify Green Screen corner stays pure chroma green (#00B140) even with Part 3 FX enabled
        val greenBmp = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
        ThreeDRenderer.drawThreeDScene(
            canvas = Canvas(greenBmp),
            width = 160f,
            height = 160f,
            layers = layers,
            sceneConfig = proScene.copy(environmentPreset = ThreeDEnvironmentPreset.GREEN_SCREEN),
            globalTimeMs = 1_000L,
            drawBackdrop = true,
        )
        assertEquals(Color.rgb(0, 177, 64), greenBmp.getPixel(4, 4))
        greenBmp.recycle()
    }

    @Test
    fun part3RenderExportPanel_rendersAllControlsAndExportsGlb() {
        var exportedFormat: ThreeDExportFormatTool? = null

        composeRule.setContent {
            NccProTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    ThreeDPart3RenderExportPanel(
                        sceneConfig = ThreeDSceneConfig(),
                        sceneDurationMs = 8_000L,
                        exportConfig = Cartoon3DExportConfig(),
                        videoExportState = Cartoon3DExportUiState.Idle,
                        assetExportState = ThreeDAssetExportUiState.Idle,
                        onUpdateRenderConfig = { _, _ -> },
                        onSelectAspectRatio = {},
                        onSelectResolution = {},
                        onSelectFps = {},
                        onExportFormat = { exportedFormat = it },
                        onCancelVideoExport = {},
                        onEnqueueRenderJob = {},
                        onResetAssetExport = {},
                        onOpenFullExportStudio = {},
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("threed_part3_render_export_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_part3_mandatory_outro_card")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("threed_export_format_${ThreeDExportFormatTool.EXPORT_GLB.id}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("threed_part3_run_export_btn")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertEquals(ThreeDExportFormatTool.EXPORT_GLB, exportedFormat)
    }

    @Test
    fun part3AiStudioPanel_selectsVoiceToolAndTriggersGeneration() {
        var ranAiTool: ThreeDAi3DTool? = null

        composeRule.setContent {
            NccProTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    ThreeDPart3AiStudioPanel(
                        aiState = ThreeDAiUiState.Idle,
                        promptDraft = "Cyber Fox Hero",
                        pickedImageUri = null,
                        onPromptChange = {},
                        onPickReferenceImage = {},
                        onRunAiTool = { tool, _, _ -> ranAiTool = tool },
                        onOpenNccAiHub = {},
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("threed_ai_studio_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_ai_tool_${ThreeDAi3DTool.AI_VOICE_GENERATOR.id}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("threed_ai_generate_scene_btn")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertEquals(ThreeDAi3DTool.AI_VOICE_GENERATOR, ranAiTool)
    }

    @Test
    fun part3ProToolsPanel_switchesToGeometryNodesAndUpdatesPipeline() {
        var proUpdated = false

        composeRule.setContent {
            NccProTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    ThreeDPart3ProToolsPanel(
                        sceneConfig = ThreeDSceneConfig(),
                        selectedLayer = ThreeDLayerSpec.createStarterScene(8_000L).first(),
                        onUpdateProPipeline = { _, _ -> proUpdated = true },
                        onUpdateSceneConfig = {},
                        onApplySculptBrush = { _, _ -> },
                        onApplyRetopology = {},
                        onApplyUvUnwrap = {},
                        onAddPrimitive = {},
                        onAddObject = {},
                        onAddCharacter = { _, _ -> },
                        onApplyActionPreset = {},
                        onEnqueueRenderJob = {},
                        onRunNextRenderJob = {},
                        onRemoveRenderJob = {},
                        onClearRenderQueue = {},
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("threed_part3_pro_tools_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_pro_tool_${ThreeDProTool.GEOMETRY_NODES.id}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("threed_pro_geonode_${ThreeDGeometryNodeMode.RING_ARRAY.id}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertTrue(proUpdated)
    }
}
