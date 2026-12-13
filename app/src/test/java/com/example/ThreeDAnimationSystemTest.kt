package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.media3.common.util.UnstableApi
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.NccProDatabase
import com.example.data.model.AspectRatioPreset
import com.example.data.model.MediaType
import com.example.data.model.ProjectType
import com.example.data.repository.ProjectRepository
import com.example.media.ImportedMediaAsset
import com.example.media.export.ExportSettings
import com.example.media.export.OutroConfig
import com.example.media.export.VideoRenderer
import com.example.threed.GltfMeshLoader
import com.example.threed.ThreeDActionPreset
import com.example.threed.ThreeDCameraMode
import com.example.threed.ThreeDKeyframe
import com.example.threed.ThreeDLayerSpec
import com.example.threed.ThreeDLightingPreset
import com.example.threed.ThreeDModelPreset
import com.example.threed.ThreeDRenderer
import com.example.threed.ThreeDSceneConfig
import com.example.threed.ThreeDStudioScreen
import com.example.threed.ThreeDTransform
import com.example.ui.theme.NccProTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.nio.ByteBuffer
import java.nio.ByteOrder

@androidx.annotation.OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThreeDAnimationSystemTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: NccProDatabase
    private lateinit var repository: ProjectRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, NccProDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ProjectRepository(
            projectDao = database.projectDao(),
            exportRecordDao = database.exportRecordDao(),
            mediaClipDao = database.mediaClipDao(),
            timelineTrackItemDao = database.timelineTrackItemDao(),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun threeDTransformKeyframesActionsAndJsonRoundTripWorkAccurately() {
        val spec = ThreeDLayerSpec(
            layerId = "hero_3d",
            label = "Cyber Hero 3D",
            startMs = 0L,
            durationMs = 8_000L,
            modelPreset = ThreeDModelPreset.CYBER_BOT,
            action = ThreeDActionPreset.WALK,
            keyframes = listOf(
                ThreeDKeyframe(
                    timeMs = 0L,
                    transform = ThreeDTransform(posX = -1.0f, posY = 0f, posZ = 0f, rotY = 0f, scaleX = 1.0f),
                    action = ThreeDActionPreset.WALK,
                ),
                ThreeDKeyframe(
                    timeMs = 4_000L,
                    transform = ThreeDTransform(posX = 1.0f, posY = 0.5f, posZ = 0.5f, rotY = 90f, scaleX = 1.5f),
                    action = ThreeDActionPreset.DANCE,
                ),
            ),
            sceneConfig = ThreeDSceneConfig(
                cameraMode = ThreeDCameraMode.FOLLOW,
                orbitYawDeg = -30f,
                orbitPitchDeg = 22f,
                zoomDistance = 4.8f,
                lightingPreset = ThreeDLightingPreset.SUNSET,
            ),
        )

        val mid = spec.evaluateTransformAt(2_000L)
        assertEquals(0.0f, mid.posX, 0.05f)
        assertEquals(0.25f, mid.posY, 0.05f)
        assertEquals(45.0f, mid.rotY, 1.0f)
        assertEquals(1.25f, mid.scaleX, 0.05f)

        assertEquals(ThreeDActionPreset.WALK, spec.actionAt(1_000L))
        assertEquals(ThreeDActionPreset.DANCE, spec.actionAt(5_000L))

        val parsed = ThreeDLayerSpec.fromJsonString(spec.toJsonString(), startMs = 0L, durationMs = 8_000L)
        assertNotNull(parsed)
        assertEquals(ThreeDModelPreset.CYBER_BOT, parsed!!.modelPreset)
        assertEquals(ThreeDCameraMode.FOLLOW, parsed.sceneConfig.cameraMode)
        assertEquals(ThreeDLightingPreset.SUNSET, parsed.sceneConfig.lightingPreset)
        assertEquals(2, parsed.keyframes.size)
    }

    @Test
    fun glbBinaryParserDecodesValidMeshAndSafelyFallsBackOnInvalidModel() {
        // Build a minimal valid binary .GLB containing 1 triangle (3 vertices)
        val binBuf = ByteBuffer.allocate(36).order(ByteOrder.LITTLE_ENDIAN).apply {
            putFloat(-1f); putFloat(0f); putFloat(0f)
            putFloat(1f); putFloat(0f); putFloat(0f)
            putFloat(0f); putFloat(2f); putFloat(0f)
        }.array()
        val jsonStr = """
            {
              "asset":{"version":"2.0"},
              "buffers":[{"byteLength":36}],
              "bufferViews":[{"buffer":0,"byteOffset":0,"byteLength":36}],
              "accessors":[{"bufferView":0,"componentType":5126,"count":3,"type":"VEC3"}],
              "meshes":[{"primitives":[{"attributes":{"POSITION":0}}]}]
            }
        """.trimIndent()
        val jsonRaw = jsonStr.toByteArray(Charsets.UTF_8)
        val jsonPad = (4 - (jsonRaw.size % 4)) % 4
        val jsonChunk = jsonRaw + ByteArray(jsonPad) { 0x20 }
        val totalLen = 12 + 8 + jsonChunk.size + 8 + binBuf.size
        val glb = ByteBuffer.allocate(totalLen).order(ByteOrder.LITTLE_ENDIAN).apply {
            putInt(0x46546C67) // glTF
            putInt(2)          // version
            putInt(totalLen)
            putInt(jsonChunk.size)
            putInt(0x4E4F534A) // JSON
            put(jsonChunk)
            putInt(binBuf.size)
            putInt(0x004E4942) // BIN
            put(binBuf)
        }.array()

        val parsed = GltfMeshLoader.parseGltfOrGlb("file:///tmp/tri.glb", glb)
        assertNotNull("Valid .glb should parse cleanly", parsed)
        assertEquals(1, parsed!!.triangleCount)
        assertEquals(3, parsed.vertices.size)

        // Corrupted/missing model must return null safely without throwing
        assertNull(GltfMeshLoader.parseGltfOrGlb("file:///tmp/bad.glb", byteArrayOf(1, 2, 3)))

        // Rendering an unloaded CUSTOM_GLTF layer must safely render fallback geometry (no crash)
        val bmp = Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val fallbackLayer = ThreeDLayerSpec(
            layerId = "missing_glb",
            modelPreset = ThreeDModelPreset.CUSTOM_GLTF,
            customModelUri = "file:///does/not/exist.glb",
        )
        val usedFallback = ThreeDRenderer.drawThreeDScene(
            canvas = canvas,
            width = 320f,
            height = 240f,
            layers = listOf(fallbackLayer),
            sceneConfig = ThreeDSceneConfig(showBackdrop = true),
            globalTimeMs = 1_000L,
            context = context,
        )
        assertTrue("Missing GLB should trigger safe fallback rendering", usedFallback)
        bmp.recycle()
    }

    @Test
    fun threeDRendererDrawsAllPresetsActionsCamerasLightingAndSavesToTimelineExport() = runBlocking {
        val frame = Bitmap.createBitmap(360, 240, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(frame)

        // Render all built-in presets x actions x cameras x lighting
        ThreeDModelPreset.builtInPresets.forEachIndexed { idx, preset ->
            frame.eraseColor(Color.TRANSPARENT)
            val action = ThreeDActionPreset.entries[idx % ThreeDActionPreset.entries.size]
            val cam = ThreeDCameraMode.entries[idx % ThreeDCameraMode.entries.size]
            val light = ThreeDLightingPreset.entries[idx % ThreeDLightingPreset.entries.size]
            val spec = ThreeDLayerSpec(
                layerId = "p_$idx",
                modelPreset = preset,
                action = action,
                sceneConfig = ThreeDSceneConfig(cameraMode = cam, lightingPreset = light, showBackdrop = false),
            )
            val fellBack = ThreeDRenderer.drawThreeDScene(
                canvas = canvas,
                width = 360f,
                height = 240f,
                layers = listOf(spec),
                sceneConfig = spec.sceneConfig,
                globalTimeMs = 1_200L,
            )
            assertFalse("Built-in preset ${preset.label} should not use fallback", fellBack)
        }
        frame.recycle()

        // Save 3D scene to Room timeline and verify Media3 VideoRenderer composition
        val projectId = repository.createProject(
            title = "3D Cinema Intro",
            projectType = ProjectType.VIDEO,
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            targetFps = 30,
            targetResolution = "1080p",
        )
        val stagePng = ThreeDRenderer.renderStageBackdropPng(context, projectId, ThreeDLightingPreset.SPOTLIGHT, 540, 960)
        assertTrue(stagePng.exists() && stagePng.length() > 200L)

        val savedIds = repository.saveThreeDSceneToTimeline(
            projectId = projectId,
            backgroundAsset = ImportedMediaAsset(
                uri = Uri.fromFile(stagePng).toString(),
                displayName = "3D Stage · Spotlight",
                mediaType = MediaType.PHOTO,
                durationMs = 8_000L,
                width = 540,
                height = 960,
                rotationDegrees = 0,
                fileSizeBytes = stagePng.length(),
                hasAudio = false,
            ),
            replaceFirstClipWithBackground = false,
            threeDLayers = ThreeDLayerSpec.createStarterScene(8_000L),
        )
        assertEquals(1, savedIds.size)

        val clips = repository.observeClips(projectId).first()
        val tracks = repository.observeTrackItems(projectId).first()
        assertEquals(1, clips.size)
        assertTrue(tracks.any { it.isThreeDLayer })

        val renderer = VideoRenderer(context)
        val settings = ExportSettings(
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            outroConfig = OutroConfig(enabled = true, durationSeconds = 3),
        )
        val composition = renderer.buildCompositionForVerification(
            orderedClips = clips,
            trackItems = tracks,
            settings = settings,
        )
        assertTrue(composition.sequences.first().editedMediaItems.size >= 2)
        assertTrue(composition.effects.videoEffects.isNotEmpty())
    }

    @Test
    fun threeDStudioScreenRendersViewportAndAllFourStudioTabs() {
        val projectId = runBlocking {
            repository.createProject(
                title = "3D Studio UI",
                projectType = ProjectType.VIDEO,
                aspectRatio = AspectRatioPreset.RATIO_9_16,
                targetFps = 30,
                targetResolution = "1080p",
            )
        }

        composeRule.setContent {
            NccProTheme {
                ThreeDStudioScreen(
                    projectId = projectId,
                    projectRepository = repository,
                    onNavigateBack = {},
                    onOpenWorkspace = {},
                    onOpenExport = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("3D Animation Studio").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_interactive_viewport").assertIsDisplayed()

        // Switch across Models, Transform, Actions, and Camera tabs
        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("models")
        composeRule.onNodeWithTag("threed_tab_models").performClick()
        composeRule.onNodeWithTag("threed_preset_hover_drone").performScrollTo().performClick()

        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("transform")
        composeRule.onNodeWithTag("threed_tab_transform").performClick()
        composeRule.onNodeWithTag("threed_pos_x").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("actions")
        composeRule.onNodeWithTag("threed_tab_actions").performClick()
        composeRule.onNodeWithTag("threed_action_dance").performScrollTo().performClick()

        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("camera")
        composeRule.onNodeWithTag("threed_tab_camera").performClick()
        composeRule.onNodeWithTag("threed_light_sunset").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_camera_follow").performScrollTo().performClick()
    }
}
