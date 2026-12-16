package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.threed.ThreeDActionPreset
import com.example.threed.ThreeDAdvancedLightingConfig
import com.example.threed.ThreeDAlignTarget
import com.example.threed.ThreeDAnimationCurveType
import com.example.threed.ThreeDAnimationEngineConfig
import com.example.threed.ThreeDAnimationTool
import com.example.threed.ThreeDCameraMode
import com.example.threed.ThreeDCameraRig
import com.example.threed.ThreeDCameraTool
import com.example.threed.ThreeDEditingTool
import com.example.threed.ThreeDEnvironmentPreset
import com.example.threed.ThreeDHdriPreset
import com.example.threed.ThreeDLayerHierarchyMeta
import com.example.threed.ThreeDLayerSpec
import com.example.threed.ThreeDLightingTool
import com.example.threed.ThreeDMaterialSurfaceConfig
import com.example.threed.ThreeDMaterialTool
import com.example.threed.ThreeDMultiCameraConfig
import com.example.threed.ThreeDNlaStrip
import com.example.threed.ThreeDPart2AnimationToolsPanel
import com.example.threed.ThreeDPart2CameraStudioPanel
import com.example.threed.ThreeDPart2EditingTransformPanel
import com.example.threed.ThreeDPart2LightingStudioPanel
import com.example.threed.ThreeDPart2MaterialStudioPanel
import com.example.threed.ThreeDPart2VfxPhysicsPanel
import com.example.threed.ThreeDPart2WorldStudioPanel
import com.example.threed.ThreeDPbrPreset
import com.example.threed.ThreeDPhysicsBodyType
import com.example.threed.ThreeDPosePreset
import com.example.threed.ThreeDProceduralTexturePattern
import com.example.threed.ThreeDRenderer
import com.example.threed.ThreeDSceneConfig
import com.example.threed.ThreeDShaderNodeMode
import com.example.threed.ThreeDSkyTimePreset
import com.example.threed.ThreeDTransform
import com.example.threed.ThreeDTransformSpace
import com.example.threed.ThreeDVfxPhysicsConfig
import com.example.threed.ThreeDVfxPhysicsTool
import com.example.threed.ThreeDWorldConfig
import com.example.threed.ThreeDWorldTool
import com.example.ui.theme.NccProTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThreeDStudioPart2Test {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun allSevenPart2ToolCategoriesMatchExactPromptSpecifications() {
        assertEquals(18, ThreeDAnimationTool.entries.size)
        assertEquals(10, ThreeDCameraTool.entries.size)
        assertEquals(10, ThreeDLightingTool.entries.size)
        assertEquals(12, ThreeDMaterialTool.entries.size)
        assertEquals(10, ThreeDWorldTool.entries.size)
        assertEquals(13, ThreeDVfxPhysicsTool.entries.size)
        assertEquals(15, ThreeDEditingTool.entries.size)
    }

    @Test
    fun part2SceneAndLayerConfigsRoundTripCleanlyThroughJson() {
        val scene = ThreeDSceneConfig(
            animationEngine = ThreeDAnimationEngineConfig(
                curveType = ThreeDAnimationCurveType.OVERSHOOT,
                loopAnimation = false,
                motionPathEnabled = true,
                motionPathArcHeight = 1.15f,
                handGestureIntensity = 0.8f,
                bodySwayIntensity = 0.6f,
                mocapLiveEnabled = true,
                activePose = ThreeDPosePreset.VICTORY_CHEER,
                nlaStrips = listOf(
                    ThreeDNlaStrip(id = "s1", name = "Dance Loop", action = ThreeDActionPreset.DANCE, startMs = 1_000L, durationMs = 2_500L),
                ),
            ),
            multiCamera = ThreeDMultiCameraConfig(
                cameras = listOf(
                    ThreeDCameraRig(id = "cam_main", name = "Main Camera", dofEnabled = true, dofAperture = 0.72f, shakeIntensity = 0.35f),
                    ThreeDCameraRig(id = "cam_2", name = "Close Cam", mode = ThreeDCameraMode.ZOOM, zoomDistance = 3.1f),
                ),
                activeCameraId = "cam_2",
            ),
            advancedLighting = ThreeDAdvancedLightingConfig(
                areaLightEnabled = true,
                areaLightIntensity = 1.2f,
                hdriPreset = ThreeDHdriPreset.CYBER_NEON,
                hdriStrength = 0.9f,
                volumetricEnabled = true,
                volumetricDensity = 0.75f,
                shadowSoftness = 0.8f,
            ),
            worldConfig = ThreeDWorldConfig(
                customSkyEnabled = true,
                skyPreset = ThreeDSkyTimePreset.GOLDEN_HOUR,
                terrainEnabled = true,
                terrainHeight = 0.85f,
                grassDensity = 16,
                treeCount = 6,
                mountainHeight = 1.8f,
                waterEnabled = true,
                waterLevel = 0.14f,
                cloudDensity = 5,
                buildingCount = 4,
                roadEnabled = true,
                envLightStrength = 1.1f,
            ),
            vfxPhysics = ThreeDVfxPhysicsConfig(
                particlesEnabled = true,
                particleDensity = 48,
                fireEnabled = true,
                smokeEnabled = true,
                explosionEnabled = true,
                explosionTriggerMs = 1_500L,
                rainEnabled = true,
                snowEnabled = true,
                waterSimEnabled = true,
                clothSimEnabled = true,
                hairSimEnabled = true,
                physicsEnabled = true,
                gravity = 12.5f,
                collisionDetectionEnabled = true,
                bodyType = ThreeDPhysicsBodyType.SOFT_BODY,
                softBodySquish = 0.48f,
            ),
        )

        val starter = ThreeDLayerSpec.createStarterScene(8_000L).first().copy(
            sceneConfig = scene,
            surfaceMaterial = ThreeDMaterialSurfaceConfig(
                metallic = 0.92f,
                roughness = 0.18f,
                transparency = 0.25f,
                normalMapStrength = 0.65f,
                bumpMapStrength = 0.45f,
                uvScaleX = 2.0f,
                uvScaleY = 1.5f,
                texturePattern = ThreeDProceduralTexturePattern.HEX_GRID,
                paintStrokesCount = 5,
                pbrPreset = ThreeDPbrPreset.BRUSHED_GOLD,
                shaderMode = ThreeDShaderNodeMode.HOLOGRAM_SCAN,
            ),
            hierarchyMeta = ThreeDLayerHierarchyMeta(
                parentLayerId = "root_parent",
                groupId = "Hero Cast",
                snapEnabled = true,
                snapGridStep = 0.5f,
                transformSpace = ThreeDTransformSpace.LOCAL,
            ),
        )

        val encoded = starter.toJsonString()
        val decoded = ThreeDLayerSpec.fromJsonString(encoded)
        assertNotNull(decoded)
        decoded!!

        assertEquals(ThreeDAnimationCurveType.OVERSHOOT, decoded.sceneConfig.animationEngine.curveType)
        assertEquals(1, decoded.sceneConfig.animationEngine.nlaStrips.size)
        assertEquals(2, decoded.sceneConfig.multiCamera.cameras.size)
        assertEquals("cam_2", decoded.sceneConfig.multiCamera.activeCameraId)
        assertTrue(decoded.sceneConfig.advancedLighting.volumetricEnabled)
        assertEquals(ThreeDHdriPreset.CYBER_NEON, decoded.sceneConfig.advancedLighting.hdriPreset)
        assertTrue(decoded.sceneConfig.worldConfig.terrainEnabled)
        assertEquals(6, decoded.sceneConfig.worldConfig.treeCount)
        assertEquals(ThreeDPhysicsBodyType.SOFT_BODY, decoded.sceneConfig.vfxPhysics.bodyType)
        assertEquals(ThreeDProceduralTexturePattern.HEX_GRID, decoded.surfaceMaterial.texturePattern)
        assertEquals(ThreeDShaderNodeMode.HOLOGRAM_SCAN, decoded.surfaceMaterial.shaderMode)
        assertEquals("root_parent", decoded.hierarchyMeta.parentLayerId)
        assertEquals(ThreeDTransformSpace.LOCAL, decoded.hierarchyMeta.transformSpace)
    }

    @Test
    fun rendererDrawsFullPart2WorldVfxPhysicsMaterialsAndPreservesGreenScreen() {
        val worldScene = ThreeDSceneConfig(
            environmentPreset = ThreeDEnvironmentPreset.STUDIO,
            showBackdrop = true,
            animationEngine = ThreeDAnimationEngineConfig(motionPathEnabled = true, mocapLiveEnabled = true),
            multiCamera = ThreeDMultiCameraConfig(
                cameras = listOf(ThreeDCameraRig(dofEnabled = true, dofAperture = 0.6f, shakeIntensity = 0.4f)),
            ),
            advancedLighting = ThreeDAdvancedLightingConfig(volumetricEnabled = true, volumetricDensity = 0.65f),
            worldConfig = ThreeDWorldConfig(
                customSkyEnabled = true,
                skyPreset = ThreeDSkyTimePreset.GOLDEN_HOUR,
                terrainEnabled = true,
                grassDensity = 10,
                treeCount = 4,
                mountainHeight = 1.6f,
                waterEnabled = true,
                cloudDensity = 4,
                buildingCount = 3,
                roadEnabled = true,
            ),
            vfxPhysics = ThreeDVfxPhysicsConfig(
                particlesEnabled = true,
                fireEnabled = true,
                smokeEnabled = true,
                explosionEnabled = true,
                explosionTriggerMs = 1_000L,
                rainEnabled = true,
                snowEnabled = true,
                waterSimEnabled = true,
                clothSimEnabled = true,
                hairSimEnabled = true,
                physicsEnabled = true,
                bodyType = ThreeDPhysicsBodyType.RIGID_BODY,
            ),
        )
        val layers = ThreeDLayerSpec.createStarterScene(8_000L).mapIndexed { idx, l ->
            l.copy(
                sceneConfig = worldScene,
                surfaceMaterial = ThreeDMaterialSurfaceConfig(
                    texturePattern = if (idx == 0) ThreeDProceduralTexturePattern.CHECKER else ThreeDProceduralTexturePattern.PAINTED_STROKES,
                    paintStrokesCount = 4,
                    normalMapStrength = 0.5f,
                    bumpMapStrength = 0.4f,
                    shaderMode = if (idx == 0) ThreeDShaderNodeMode.HOLOGRAM_SCAN else ThreeDShaderNodeMode.PBR_STANDARD,
                ),
            )
        }

        val bmp = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888)
        ThreeDRenderer.drawThreeDScene(
            canvas = Canvas(bmp),
            width = 320f,
            height = 320f,
            layers = layers,
            sceneConfig = worldScene,
            globalTimeMs = 1_600L,
            context = context,
        )
        var nonBlackPixels = 0
        for (y in 0 until 320 step 8) {
            for (x in 0 until 320 step 8) {
                if (bmp.getPixel(x, y) != 0) nonBlackPixels++
            }
        }
        assertTrue("Expected rich rendered pixels for full Part 2 world + VFX scene", nonBlackPixels > 500)

        // Ensure Green Screen chroma key pixel stays pure #00B140 even when World/VFX are toggled on
        val gsScene = worldScene.copy(environmentPreset = ThreeDEnvironmentPreset.GREEN_SCREEN, showStageGrid = false)
        val gsBmp = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
        ThreeDRenderer.drawThreeDScene(
            canvas = Canvas(gsBmp),
            width = 160f,
            height = 160f,
            layers = layers.map { it.copy(sceneConfig = gsScene) },
            sceneConfig = gsScene,
            globalTimeMs = 1_200L,
            context = context,
        )
        assertEquals(0xFF00B140.toInt(), gsBmp.getPixel(4, 4))
    }

    @Test
    fun part2TimelineCameraLightingPanelsAreInteractive() {
        val starter = ThreeDLayerSpec.createStarterScene(8_000L)
        var addedNla = 0
        var addedCameras = 0
        var volumetricEnabled = false

        composeRule.setContent {
            NccProTheme {
                var sceneCfg by remember { mutableStateOf(ThreeDSceneConfig()) }
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ThreeDPart2AnimationToolsPanel(
                        layers = starter,
                        selectedLayer = starter.first(),
                        sceneConfig = sceneCfg,
                        sceneDurationMs = 8_000L,
                        playheadMs = 2_000L,
                        isPlaying = false,
                        isLooping = true,
                        playbackSpeed = 1f,
                        timelineZoom = 1f,
                        canUndo = true,
                        canRedo = false,
                        hasCopiedKeyframe = false,
                        onSplitSelectedClip = {},
                        onDuplicateSelectedClip = {},
                        onDeleteSelectedClip = {},
                        onAddKeyframe = {},
                        onCopyKeyframe = {},
                        onPasteKeyframe = {},
                        onUndo = {},
                        onRedo = {},
                        onSetTimelineZoom = {},
                        onSelectActionPreset = {},
                        onUpdateFacialExpression = { _, _ -> },
                        onUpdateLipSync = {},
                        onUpdateAnimationEngine = { _, fn -> sceneCfg = sceneCfg.copy(animationEngine = fn(sceneCfg.animationEngine)) },
                        onApplyPosePreset = {},
                        onRetargetFromLayer = {},
                        onAddNlaStrip = { addedNla++ },
                        onDeleteNlaStrip = {},
                        onSeekTo = {},
                        onTogglePlay = {},
                        onStop = {},
                        onStepFrame = {},
                        onSetSpeed = {},
                        onToggleLoop = {},
                    )
                    ThreeDPart2CameraStudioPanel(
                        sceneConfig = sceneCfg,
                        layers = starter,
                        playheadMs = 2_000L,
                        onAddCamera = { addedCameras++ },
                        onSelectCamera = {},
                        onDeleteCamera = {},
                        onUpdateActiveCamera = { _, fn -> sceneCfg = sceneCfg.copy(multiCamera = sceneCfg.multiCamera.updateActive(fn)) },
                        onUpdateSceneConfig = { fn -> sceneCfg = fn(sceneCfg) },
                        onResetCamera = {},
                        onJumpToTime = {},
                    )
                    ThreeDPart2LightingStudioPanel(
                        sceneConfig = sceneCfg,
                        onUpdateSceneConfig = { fn -> sceneCfg = fn(sceneCfg) },
                        onUpdateAdvancedLighting = { _, fn ->
                            val next = fn(sceneCfg.advancedLighting)
                            volumetricEnabled = next.volumetricEnabled
                            sceneCfg = sceneCfg.copy(advancedLighting = next)
                        },
                    )
                }
            }
        }

        // Open Graph Editor & Nonlinear Animation
        composeRule.onNodeWithTag("threed_p2_anim_tool_graph_editor").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_p2_graph_editor_canvas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("threed_p2_anim_tool_nonlinear_animation").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_p2_nla_add_btn").performScrollTo().performClick()
        assertEquals(1, addedNla)

        // Add Camera in Camera Studio
        composeRule.onNodeWithTag("threed_p2_cam_add_btn").performScrollTo().performClick()
        assertEquals(1, addedCameras)

        // Enable Volumetric Lighting
        composeRule.onNodeWithTag("threed_p2_light_tool_volumetric_lighting").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_p2_volumetric_toggle").performScrollTo().performClick()
        assertTrue(volumetricEnabled)
    }

    @Test
    fun part2MaterialWorldVfxAndEditingPanelsAreInteractive() {
        val starter = ThreeDLayerSpec.createStarterScene(8_000L)
        var paintedStrokes = 0
        var explosionTriggered = false
        var alignedTarget: ThreeDAlignTarget? = null
        var treesSet = 0

        composeRule.setContent {
            NccProTheme {
                var sceneCfg by remember { mutableStateOf(ThreeDSceneConfig()) }
                var layer by remember { mutableStateOf(starter.first()) }
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ThreeDPart2MaterialStudioPanel(
                        sceneConfig = sceneCfg,
                        selectedLayer = layer,
                        onUpdateMaterialEffects = { fn -> sceneCfg = sceneCfg.copy(materialEffects = fn(sceneCfg.materialEffects)) },
                        onUpdateSelectedLayerMaterialType = { layer = layer.copy(materialOverride = it) },
                        onUpdateSelectedSurfaceMaterial = { _, fn -> layer = layer.copy(surfaceMaterial = fn(layer.surfaceMaterial)) },
                        onApplyPbrPreset = {},
                        onPaintTextureStroke = { paintedStrokes++ },
                        onUpdateSelectedPrimaryColor = { layer = layer.copy(primaryColorArgb = it) },
                    )
                    ThreeDPart2WorldStudioPanel(
                        sceneConfig = sceneCfg,
                        onUpdateWorldConfig = { _, fn ->
                            val next = fn(sceneCfg.worldConfig)
                            treesSet = next.treeCount
                            sceneCfg = sceneCfg.copy(worldConfig = next)
                        },
                        onResetWorldConfig = {},
                        onUpdateSceneConfig = { fn -> sceneCfg = fn(sceneCfg) },
                    )
                    ThreeDPart2VfxPhysicsPanel(
                        sceneConfig = sceneCfg,
                        onUpdateVfxPhysics = { _, fn -> sceneCfg = sceneCfg.copy(vfxPhysics = fn(sceneCfg.vfxPhysics)) },
                        onTriggerExplosion = { explosionTriggered = true },
                    )
                    ThreeDPart2EditingTransformPanel(
                        layers = starter,
                        selectedLayer = layer,
                        onUpdateTransform = { fn -> layer = layer.copy(baseTransform = fn(layer.baseTransform)) },
                        onNudgeTransform = { _, _, _, _, _, _, _ -> },
                        onDuplicateSelected = {},
                        onDeleteSelected = {},
                        onAlignSelected = { alignedTarget = it },
                        onGroupSelected = {},
                        onParentSelected = {},
                        onUpdateHierarchyMeta = { _, fn -> layer = layer.copy(hierarchyMeta = fn(layer.hierarchyMeta)) },
                        onToggleLockSelected = {},
                        onToggleVisibilitySelected = {},
                    )
                }
            }
        }

        // Paint texture stroke
        composeRule.onNodeWithTag("threed_p2_mat_tool_texture_painting").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_p2_paint_stroke_btn").performScrollTo().performClick()
        assertEquals(1, paintedStrokes)

        // Add 3D Trees in World Builder
        composeRule.onNodeWithTag("threed_p2_world_tool_trees").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_p2_trees_10").performScrollTo().performClick()
        assertEquals(10, treesSet)

        // Trigger Explosion FX
        composeRule.onNodeWithTag("threed_p2_vfx_tool_explosion_effects").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_p2_explosion_detonate_btn").performScrollTo().performClick()
        assertTrue(explosionTriggered)

        // Align 3D Object to Floor
        composeRule.onNodeWithTag("threed_p2_edit_tool_align").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_p2_align_floor_ground").performScrollTo().performClick()
        assertEquals(ThreeDAlignTarget.FLOOR_GROUND, alignedTarget)
    }
}
