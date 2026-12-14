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
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.MediaType
import com.example.data.model.ProjectType
import com.example.data.model.TrackType
import com.example.data.repository.ProjectRepository
import com.example.core.ExportResolution
import com.example.media.ImportedMediaAsset
import com.example.media.export.ExportSettings
import com.example.media.export.OutroConfig
import com.example.media.export.VideoRenderer
import com.example.threed.Cartoon3DCameraController
import com.example.threed.Cartoon3DExportConfig
import com.example.threed.Cartoon3DExporter
import com.example.threed.Cartoon3DMaterialEffectsConfig
import com.example.threed.Cartoon3DMaterialType
import com.example.threed.Cartoon3DRenderer
import com.example.threed.Cartoon3DStudioScreen
import com.example.threed.Cartoon3DViewModel
import com.example.threed.GltfMeshLoader
import com.example.threed.ThreeDAccessoryType
import com.example.threed.ThreeDActionPreset
import com.example.threed.ThreeDBodyProportions
import com.example.threed.ThreeDCameraKeyframe
import com.example.threed.ThreeDCameraMode
import com.example.threed.ThreeDCharacterConfig
import com.example.threed.ThreeDCharacterStyle
import com.example.threed.ThreeDClothingPants
import com.example.threed.ThreeDClothingSpec
import com.example.threed.ThreeDClothingTop
import com.example.threed.ThreeDEnvironmentPreset
import com.example.threed.ThreeDExpressionEvaluator
import com.example.threed.ThreeDEyeStyle
import com.example.threed.ThreeDEyebrowStyle
import com.example.threed.ThreeDFaceShape
import com.example.threed.ThreeDFacialExpression
import com.example.threed.ThreeDHairStyle
import com.example.threed.ThreeDKeyframe
import com.example.threed.ThreeDLayerSpec
import com.example.threed.ThreeDLightingConfig
import com.example.threed.ThreeDLightingPreset
import com.example.threed.ThreeDLipSyncConfig
import com.example.threed.ThreeDLipSyncEngine
import com.example.threed.ThreeDMaterialFinish
import com.example.threed.ThreeDModelPreset
import com.example.threed.ThreeDMouthShape
import com.example.threed.ThreeDMouthStyle
import com.example.threed.ThreeDNoseStyle
import com.example.threed.ThreeDObjectType
import com.example.threed.ThreeDRenderer
import com.example.media.audio.SoundEffectSynthesizer
import com.example.threed.ThreeDSceneConfig
import com.example.threed.ThreeDShoeStyle
import com.example.threed.ThreeDStudioScreen
import com.example.threed.ThreeDTransform
import com.example.threed.ThreeDViewportShadingMode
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
    fun phase2To5CharacterConfigExpressionsClothingAndLipSyncRoundTripAndRender() {
        val richCfg = ThreeDCharacterConfig.fromStyle(ThreeDCharacterStyle.ANIME_CHARACTER).copy(
            faceShape = ThreeDFaceShape.HEART_ANIME,
            eyeStyle = ThreeDEyeStyle.ANIME_SPARKLE,
            eyebrowStyle = ThreeDEyebrowStyle.EXPRESSIVE_BOLD,
            noseStyle = ThreeDNoseStyle.SCULPTED,
            mouthStyle = ThreeDMouthStyle.WIDE_COMEDY,
            hairStyle = ThreeDHairStyle.SPIKY_ANIME,
            proportions = ThreeDBodyProportions(
                heightScale = 1.15f,
                headSizeScale = 1.25f,
                torsoWidthScale = 0.95f,
                characterScale = 1.10f,
            ),
            expression = ThreeDFacialExpression.HAPPY,
            expressionIntensity = 0.92f,
            clothing = ThreeDClothingSpec(
                topStyle = ThreeDClothingTop.JACKET,
                pantsStyle = ThreeDClothingPants.JOGGERS,
                shoeStyle = ThreeDShoeStyle.BOOTS,
                topColorArgb = 0xFFEF4444L,
                pantsColorArgb = 0xFF1E293BL,
                shoeColorArgb = 0xFFF5C542L,
                accessoryColorArgb = 0xFF00E5FFL,
                clothingMaterial = ThreeDMaterialFinish.SATIN,
                accessoryMaterial = ThreeDMaterialFinish.METALLIC,
                accessories = ThreeDAccessoryType.entries.toList(),
            ),
            lipSync = ThreeDLipSyncConfig(
                autoLipSyncEnabled = true,
                mouthFlapEnabled = true,
                talkingEnabled = true,
                mouthShapeOverride = ThreeDMouthShape.AUTO,
            ).withCue(1_500L, ThreeDMouthShape.WIDE_AH, 0.90f),
        ).withExpressionKeyframe(0L, ThreeDFacialExpression.HAPPY, 0.8f)
            .withExpressionKeyframe(2_000L, ThreeDFacialExpression.CRYING, 0.95f)
            .withExpressionKeyframe(4_000L, ThreeDFacialExpression.SLEEPING, 1.0f)

        val layer = ThreeDLayerSpec(
            layerId = "cartoon_hero_full",
            label = "Anime Hero",
            startMs = 0L,
            durationMs = 8_000L,
            isVisible = true,
            modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
            characterConfig = richCfg,
        )

        // Verify JSON persistence round-trip preserves Phases 2–5 completely
        val parsed = ThreeDLayerSpec.fromJsonString(layer.toJsonString(), startMs = 0L, durationMs = 8_000L)
        assertNotNull(parsed)
        val pCfg = parsed!!.characterConfig
        assertEquals(ThreeDCharacterStyle.ANIME_CHARACTER, pCfg.style)
        assertEquals(ThreeDFaceShape.HEART_ANIME, pCfg.faceShape)
        assertEquals(ThreeDHairStyle.SPIKY_ANIME, pCfg.hairStyle)
        assertEquals(ThreeDClothingTop.JACKET, pCfg.clothing.topStyle)
        assertEquals(ThreeDClothingPants.JOGGERS, pCfg.clothing.pantsStyle)
        assertEquals(ThreeDShoeStyle.BOOTS, pCfg.clothing.shoeStyle)
        assertEquals(ThreeDMaterialFinish.SATIN, pCfg.clothing.clothingMaterial)
        assertEquals(ThreeDMaterialFinish.METALLIC, pCfg.clothing.accessoryMaterial)
        assertEquals(6, pCfg.clothing.accessories.size)
        assertEquals(3, pCfg.expressionKeyframes.size)
        assertEquals(1, pCfg.lipSync.timelineCues.size)

        // Verify Phase 3 expression evaluation across all 9 expressions + keyframes
        val cryState = ThreeDExpressionEvaluator.evaluateAt(parsed, 2_500L)
        assertEquals(ThreeDFacialExpression.CRYING, cryState.expression)
        assertTrue(cryState.showTears)

        val sleepState = ThreeDExpressionEvaluator.evaluateAt(parsed, 4_500L)
        assertEquals(ThreeDFacialExpression.SLEEPING, sleepState.expression)
        assertTrue(sleepState.showSleepZzz)
        assertTrue(sleepState.blinkClosure > 0.85f)

        // Verify Phase 5 Lip-Sync with Timeline Cue AND real AUD waveform peaks
        val cueLip = ThreeDLipSyncEngine.evaluateAt(parsed, 1_650L)
        assertEquals(ThreeDMouthShape.WIDE_AH, cueLip.mouthShape)
        assertTrue(cueLip.isTalkingActive)
        assertTrue(cueLip.showUpperTeeth)

        val audItem = TimelineTrackItemEntity(
            projectId = 1L,
            trackType = TrackType.AUDIO.id,
            label = "Dialogue VO",
            content = "file:///tmp/dialogue.wav",
            startMs = 0L,
            durationMs = 8_000L,
            volume = 1.0f,
            waveformPeaks = "0.02,0.02,0.88,0.92,0.01,0.01",
        )
        val silentFrame = ThreeDLipSyncEngine.evaluateAt(
            parsed.copy(characterConfig = parsed.characterConfig.copy(lipSync = ThreeDLipSyncConfig(autoLipSyncEnabled = true, talkingEnabled = false))),
            globalTimeMs = 100L,
            audioItems = listOf(audItem),
        )
        assertFalse("Low audio energy frame should close mouth", silentFrame.isTalkingActive)

        val loudFrame = ThreeDLipSyncEngine.evaluateAt(
            parsed.copy(characterConfig = parsed.characterConfig.copy(lipSync = ThreeDLipSyncConfig(autoLipSyncEnabled = true, talkingEnabled = false))),
            globalTimeMs = 4_000L,
            audioItems = listOf(audItem),
        )
        assertTrue("High audio energy frame should open mouth", loudFrame.isTalkingActive)
        assertTrue(loudFrame.openness > 0.5f)

        // Verify all 8 Character Styles & all 9 Expressions render cleanly onto a multi-character 3D scene
        val bmp = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        ThreeDCharacterStyle.entries.forEachIndexed { idx, style ->
            val expr = ThreeDFacialExpression.entries[idx % ThreeDFacialExpression.entries.size]
            val c1 = ThreeDLayerSpec(
                layerId = "s_$idx",
                modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                baseTransform = ThreeDTransform(posX = -0.6f),
                characterConfig = ThreeDCharacterConfig.fromStyle(style).copy(
                    expression = expr,
                    clothing = ThreeDCharacterConfig.fromStyle(style).clothing.copy(
                        accessories = listOf(ThreeDAccessoryType.entries[idx % ThreeDAccessoryType.entries.size]),
                    ),
                ),
            )
            val c2 = c1.copy(layerId = "s2_$idx", baseTransform = ThreeDTransform(posX = 0.6f))
            val fellBack = ThreeDRenderer.drawThreeDScene(
                canvas = canvas,
                width = 400f,
                height = 300f,
                layers = listOf(c1, c2),
                sceneConfig = ThreeDSceneConfig(showBackdrop = true),
                globalTimeMs = 1_200L + idx * 250L,
                audioItems = listOf(audItem),
            )
            assertFalse("3D character style ${style.label} should render natively", fellBack)
        }
        bmp.recycle()
    }

    @Test
    fun glbBinaryParserDecodesValidMeshAndSafelyFallsBackOnInvalidModel() {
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
            putInt(0x46546C67)
            putInt(2)
            putInt(totalLen)
            putInt(jsonChunk.size)
            putInt(0x4E4F534A)
            put(jsonChunk)
            putInt(binBuf.size)
            putInt(0x004E4942)
            put(binBuf)
        }.array()

        val parsed = GltfMeshLoader.parseGltfOrGlb("file:///tmp/tri.glb", glb)
        assertNotNull("Valid .glb should parse cleanly", parsed)
        assertEquals(1, parsed!!.triangleCount)
        assertEquals(3, parsed.vertices.size)

        assertNull(GltfMeshLoader.parseGltfOrGlb("file:///tmp/bad.glb", byteArrayOf(1, 2, 3)))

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
    fun threeDStudioScreenRendersViewportHierarchyAndAllStudioTabs() {
        val projectId = runBlocking {
            repository.createProject(
                title = "3D Cartoon Studio UI",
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
        composeRule.onNodeWithText("3D Cartoon Studio").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_interactive_viewport").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_scene_hierarchy").performScrollTo().assertIsDisplayed()

        // Phase 2: Add a second character via Scene Hierarchy & switch character style
        composeRule.onNodeWithTag("threed_hierarchy_add_char").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("character")
        composeRule.onNodeWithTag("threed_tab_character").performClick()
        composeRule.onNodeWithTag("threed_char_style_chibi_character").performScrollTo().performClick()

        // Phase 3: Facial Expressions + Expression Keyframe
        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("expressions")
        composeRule.onNodeWithTag("threed_tab_expressions").performClick()
        composeRule.onNodeWithTag("threed_expr_laughing").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_add_expr_kf_button").performScrollTo().performClick()

        // Phase 4: Clothing, Shoes, Accessories & Materials
        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("clothing")
        composeRule.onNodeWithTag("threed_tab_clothing").performClick()
        composeRule.onNodeWithTag("threed_top_jacket").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_acc_megaphone").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_cloth_mat_metallic").performScrollTo().performClick()

        // Phase 5: 3D Lip-Sync
        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("lipsync")
        composeRule.onNodeWithTag("threed_tab_lipsync").performClick()
        composeRule.onNodeWithTag("threed_viseme_wide_ah").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_add_lipsync_cue_btn").performScrollTo().performClick()

        // Existing Models, Transform, Actions, and Camera tabs remain fully functional
        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("models")
        composeRule.onNodeWithTag("threed_tab_models").performClick()
        composeRule.onNodeWithTag("threed_preset_hover_drone").performScrollTo().performClick()

        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("transform")
        composeRule.onNodeWithTag("threed_tab_transform").performClick()
        composeRule.onNodeWithTag("threed_pos_x").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("actions")
        composeRule.onNodeWithTag("threed_tab_actions").performClick()
        composeRule.onNodeWithTag("threed_action_dance").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_action_fly").performScrollTo().performClick()

        // Phase 6: 3D Scene Builder
        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("scene")
        composeRule.onNodeWithTag("threed_tab_scene").performClick()
        composeRule.onNodeWithTag("threed_env_village").performScrollTo().performClick()

        // Phase 7: 3D Object Editor (Vehicle, Extruded 3D Text, Duplicate, Lock)
        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("objects")
        composeRule.onNodeWithTag("threed_tab_objects").performClick()
        composeRule.onNodeWithTag("threed_obj_vehicle").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_obj_text_3d").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_text3d_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("threed_obj_dup_btn").performScrollTo().performClick()

        // Phase 10: Professional 3D Camera (Orthographic, Follow, Camera Keyframe)
        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("camera")
        composeRule.onNodeWithTag("threed_tab_camera").performClick()
        composeRule.onNodeWithTag("threed_camera_orthographic").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_camera_follow").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_add_cam_kf_btn").performScrollTo().performClick()

        // Phase 11: Professional 3D Lighting (Preset + Point Light toggle)
        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("lighting")
        composeRule.onNodeWithTag("threed_tab_lighting").performClick()
        composeRule.onNodeWithTag("threed_light_sunset").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_light_point_switch").performScrollTo().performClick()

        // Phase 9: 7-Track Timeline Transport & Multi-Track Lanes
        composeRule.onNodeWithTag("threed_next_frame_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_speed_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_stop_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_multitrack_timeline").performScrollTo().assertIsDisplayed()

        // Phase 1: Preview expand toggle
        composeRule.onNodeWithTag("threed_preview_toggle_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_interactive_viewport").assertIsDisplayed()
    }

    @Test
    fun phase6To11EnvironmentsObjectsAnimationsCameraAndLightingWorkEndToEnd() {
        val bmp = Bitmap.createBitmap(360, 240, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Phase 6: All 12 real 3D environments render cleanly, including pure Green Screen
        assertEquals(12, ThreeDEnvironmentPreset.entries.size)
        ThreeDEnvironmentPreset.entries.forEach { env ->
            bmp.eraseColor(Color.BLACK)
            val cfg = ThreeDSceneConfig(
                environmentPreset = env,
                showBackdrop = true,
                showStageGrid = !env.isGreenScreen,
            )
            val hero = ThreeDLayerSpec(
                layerId = "env_hero_${env.id}",
                modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                sceneConfig = cfg,
            )
            val fellBack = ThreeDRenderer.drawThreeDScene(
                canvas = canvas,
                width = 360f,
                height = 240f,
                layers = listOf(hero),
                sceneConfig = cfg,
                globalTimeMs = 1_000L,
            )
            assertFalse("Environment ${env.label} should render natively", fellBack)
            if (env == ThreeDEnvironmentPreset.GREEN_SCREEN) {
                val cornerPixel = bmp.getPixel(4, 4)
                assertEquals(0xFF00B140.toInt(), cornerPixel)
            }
        }

        // Phase 6 & 4: All 22 real 3D object types + all 20 animation presets + active window timing
        assertEquals(22, ThreeDObjectType.entries.size)
        assertEquals(20, ThreeDActionPreset.entries.size)
        ThreeDObjectType.entries.forEachIndexed { idx, objType ->
            val act = ThreeDActionPreset.entries[idx % ThreeDActionPreset.entries.size]
            val objLayer = ThreeDLayerSpec(
                layerId = "obj_${objType.id}",
                label = "Custom ${objType.label}",
                startMs = 500L,
                durationMs = 4_000L,
                isLocked = idx % 2 == 0,
                modelPreset = ThreeDModelPreset.OBJECT_3D,
                objectType = objType,
                text3DContent = "NCC PRO 3D",
                action = act,
            )
            assertFalse(objLayer.isActiveAt(200L))
            assertTrue(objLayer.isActiveAt(1_500L))
            assertFalse(objLayer.isActiveAt(5_000L))

            val fellBack = ThreeDRenderer.drawThreeDScene(
                canvas = canvas,
                width = 360f,
                height = 240f,
                layers = listOf(objLayer),
                sceneConfig = ThreeDSceneConfig(showBackdrop = true),
                globalTimeMs = 1_500L,
            )
            assertFalse("Object ${objType.label} with action ${act.label} should render natively", fellBack)
        }

        // Phase 7: All 11 Camera Modes, 5 Lighting Presets, Camera Keyframe Interpolation & JSON Round-Trip
        assertEquals(11, ThreeDCameraMode.entries.size)
        assertEquals(5, ThreeDLightingPreset.entries.size)
        val sceneCfg = ThreeDSceneConfig(
            environmentPreset = ThreeDEnvironmentPreset.CITY,
            cameraMode = ThreeDCameraMode.ORTHOGRAPHIC,
            orbitYawDeg = -25f,
            orbitPitchDeg = 20f,
            cameraRollDeg = 12f,
            zoomDistance = 6.0f,
            panX = 0.5f,
            panY = -0.3f,
            cameraFocusLayerId = "focus_hero",
            cameraKeyframes = listOf(
                ThreeDCameraKeyframe(0L, yawDeg = 0f, pitchDeg = 10f, rollDeg = 0f, zoomDistance = 4.0f, panX = 0f, panY = 0f),
                ThreeDCameraKeyframe(4_000L, yawDeg = 90f, pitchDeg = 30f, rollDeg = 20f, zoomDistance = 8.0f, panX = 2.0f, panY = 1.0f),
            ),
            lightingPreset = ThreeDLightingPreset.SPOTLIGHT,
            lightingConfig = ThreeDLightingConfig(
                directionalEnabled = true,
                directionalIntensity = 1.1f,
                directionalColorArgb = 0xFFFFF8EEL,
                pointLightEnabled = true,
                pointLightIntensity = 1.2f,
                pointLightColorArgb = 0xFF38BDF8L,
                pointLightPosX = 1.5f,
                pointLightPosY = 2.8f,
                pointLightPosZ = 1.2f,
                spotLightEnabled = true,
                spotLightIntensity = 0.9f,
                spotLightColorArgb = 0xFFF5C542L,
                spotConeAngleDeg = 42f,
                ambientIntensity = 0.35f,
                environmentLightStrength = 0.6f,
                brightness = 1.15f,
                shadowsEnabled = true,
                shadowOpacity = 0.65f,
            ),
            showBackdrop = true,
        )

        val midCam = sceneCfg.evaluateCameraAt(2_000L)
        assertEquals(45f, midCam.yawDeg, 1.0f)
        assertEquals(20f, midCam.pitchDeg, 1.0f)
        assertEquals(10f, midCam.rollDeg, 1.0f)
        assertEquals(6.0f, midCam.zoomDistance, 0.1f)
        assertEquals(1.0f, midCam.panX, 0.1f)

        val fullLayer = ThreeDLayerSpec(
            layerId = "focus_hero",
            label = "City Hero",
            startMs = 0L,
            durationMs = 8_000L,
            isLocked = true,
            modelPreset = ThreeDModelPreset.OBJECT_3D,
            objectType = ThreeDObjectType.TEXT_3D,
            text3DContent = "ARIF",
            action = ThreeDActionPreset.TALK,
            sceneConfig = sceneCfg,
        )
        val roundTripped = ThreeDLayerSpec.fromJsonString(fullLayer.toJsonString(), startMs = 0L, durationMs = 8_000L)
        assertNotNull(roundTripped)
        assertEquals(ThreeDEnvironmentPreset.CITY, roundTripped!!.sceneConfig.environmentPreset)
        assertEquals(ThreeDCameraMode.ORTHOGRAPHIC, roundTripped.sceneConfig.cameraMode)
        assertEquals(2, roundTripped.sceneConfig.cameraKeyframes.size)
        assertEquals("focus_hero", roundTripped.sceneConfig.cameraFocusLayerId)
        assertTrue(roundTripped.isLocked)
        assertEquals(ThreeDObjectType.TEXT_3D, roundTripped.objectType)
        assertEquals("ARIF", roundTripped.text3DContent)
        assertEquals(ThreeDActionPreset.TALK, roundTripped.action)
        assertTrue(roundTripped.sceneConfig.lightingConfig.pointLightEnabled)
        assertEquals(42f, roundTripped.sceneConfig.lightingConfig.spotConeAngleDeg, 0.5f)
        assertEquals(1.15f, roundTripped.sceneConfig.lightingConfig.brightness, 0.05f)

        // Render all 9 camera modes with multi-light shading enabled
        ThreeDCameraMode.entries.forEach { camMode ->
            val testCfg = roundTripped.sceneConfig.copy(cameraMode = camMode)
            val fellBack = ThreeDRenderer.drawThreeDScene(
                canvas = canvas,
                width = 360f,
                height = 240f,
                layers = listOf(roundTripped),
                sceneConfig = testCfg,
                globalTimeMs = 2_000L,
            )
            assertFalse("Camera mode ${camMode.label} should render natively", fellBack)
        }
        bmp.recycle()
    }

    @Test
    fun phase12MaterialsShadersAndRealTimeTelemetryRenderAndRoundTripCleanly() {
        assertEquals(4, Cartoon3DMaterialType.entries.size)
        val fullFx = Cartoon3DMaterialEffectsConfig(
            materialType = Cartoon3DMaterialType.METALLIC,
            transparencyAlpha = 0.42f,
            cartoonShaderEnabled = true,
            outlineEffectEnabled = true,
            outlineThickness = 2.4f,
            outlineColorArgb = 0xFFF5C542L,
            toonShadingEnabled = true,
            toonBands = 4,
            softShadowsEnabled = true,
            ambientOcclusionEnabled = true,
            ambientOcclusionStrength = 0.78f,
        )
        val layer = ThreeDLayerSpec(
            layerId = "mat_hero",
            label = "Metallic Toon Hero",
            startMs = 0L,
            durationMs = 8_000L,
            modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
            materialOverride = Cartoon3DMaterialType.TRANSPARENT,
            opacity = 0.72f,
            sceneConfig = ThreeDSceneConfig(
                environmentPreset = ThreeDEnvironmentPreset.STUDIO,
                materialEffects = fullFx,
                showBackdrop = true,
            ),
        )

        val roundTripped = ThreeDLayerSpec.fromJsonString(layer.toJsonString(), startMs = 0L, durationMs = 8_000L)
        assertNotNull(roundTripped)
        assertEquals(Cartoon3DMaterialType.TRANSPARENT, roundTripped!!.materialOverride)
        assertEquals(0.72f, roundTripped.opacity, 0.02f)
        val rtFx = roundTripped.sceneConfig.materialEffects
        assertEquals(Cartoon3DMaterialType.METALLIC, rtFx.materialType)
        assertTrue(rtFx.cartoonShaderEnabled)
        assertTrue(rtFx.outlineEffectEnabled)
        assertEquals(2.4f, rtFx.outlineThickness, 0.05f)
        assertTrue(rtFx.toonShadingEnabled)
        assertEquals(4, rtFx.toonBands)
        assertTrue(rtFx.softShadowsEnabled)
        assertTrue(rtFx.ambientOcclusionEnabled)
        assertEquals(0.78f, rtFx.ambientOcclusionStrength, 0.02f)

        // Render all 4 materials through Cartoon3DRenderer and verify real 3D triangle telemetry
        Cartoon3DMaterialType.entries.forEach { mat ->
            val testCfg = roundTripped.sceneConfig.copy(
                materialEffects = rtFx.copy(materialType = mat),
            )
            val testLayer = roundTripped.copy(materialOverride = mat, sceneConfig = testCfg)
            val (bmp, telemetry) = Cartoon3DRenderer.renderFrameToBitmap(
                width = 360,
                height = 240,
                layers = listOf(testLayer),
                sceneConfig = testCfg,
                globalTimeMs = 1_500L,
            )
            assertFalse("Material ${mat.label} should render real 3D geometry", telemetry.usedFallbackMesh)
            assertTrue("Expected real 3D triangles for ${mat.label}", telemetry.triangleCount > 20)
            assertEquals(1, telemetry.activeObjectCount)
            assertTrue(telemetry.shaderSummary.contains(mat.label))
            bmp.recycle()
        }
    }

    @Test
    fun phase14ExportConfigLocksMandatory3sOutroAndBuildsMedia3Composition() = runBlocking {
        // Attempt to pass disabled/altered outro — must still enforce 3s NCC PRO · ARIF SKP outro
        val cfg = Cartoon3DExportConfig(
            aspectRatio = AspectRatioPreset.RATIO_16_9,
            resolution = ExportResolution.QHD_2K,
            fps = 60,
            outroConfig = OutroConfig(enabled = false, durationSeconds = 1),
        )
        assertEquals(3, cfg.outroDurationSeconds)
        assertTrue(cfg.enforcedOutro.enabled)
        assertEquals(OutroConfig.MANDATORY_DURATION_SECONDS, cfg.enforcedOutro.durationSeconds)
        assertEquals(OutroConfig.DEFAULT_PRIMARY_TEXT, cfg.enforcedOutro.primaryText)
        assertEquals(OutroConfig.DEFAULT_SUBTITLE_TEXT, cfg.enforcedOutro.subtitleText)
        assertEquals("NCCPRO/3DStudio", cfg.targetSubFolder)
        assertEquals("Movies/NCCPRO/3DStudio/", cfg.targetDisplayPath)
        assertEquals(11_000L, cfg.totalOutputDurationMs(8_000L))

        val settings = cfg.toExportSettings()
        assertEquals(ExportResolution.QHD_2K, settings.resolution)
        assertEquals(60, settings.fps)
        assertEquals(AspectRatioPreset.RATIO_16_9, settings.aspectRatio)
        assertTrue(settings.outroConfig.enabled)
        assertEquals(3, settings.outroConfig.durationSeconds)
        val dims = cfg.resolveDimensions()
        assertEquals(2560, dims.width)
        assertEquals(1440, dims.height)

        // Verify all 4 resolutions (720p, 1080p, 1440p, 2160p 4K), 3 aspect ratios (9:16, 16:9, 1:1) & 3 FPS (24, 30, 60)
        assertEquals(4, Cartoon3DExportConfig.supportedResolutions.size)
        assertTrue(ExportResolution.UHD_4K in Cartoon3DExportConfig.supportedResolutions)
        assertEquals(3, Cartoon3DExportConfig.supportedAspectRatios.size)
        assertEquals(listOf(24, 30, 60), Cartoon3DExportConfig.supportedFrameRates)

        val uhd24Cfg = Cartoon3DExportConfig(
            aspectRatio = AspectRatioPreset.RATIO_16_9,
            resolution = ExportResolution.UHD_4K,
            fps = 24,
        )
        assertEquals(3840, uhd24Cfg.resolveDimensions().width)
        assertEquals(2160, uhd24Cfg.resolveDimensions().height)
        assertEquals(24, uhd24Cfg.toExportSettings().fps)

        // Build real Media3 Composition via Cartoon3DExporter and confirm mandatory 3s outro clip is appended
        val projectId = repository.createProject(
            title = "3D Outro Verification",
            projectType = ProjectType.VIDEO,
            aspectRatio = AspectRatioPreset.RATIO_16_9,
            targetFps = 60,
            targetResolution = "1440p",
        )
        val stagePng = Cartoon3DRenderer.renderStageBackdropPng(
            context = context,
            projectId = projectId,
            sceneConfig = ThreeDSceneConfig(environmentPreset = ThreeDEnvironmentPreset.MOUNTAIN),
            width = 640,
            height = 360,
        )
        repository.saveThreeDSceneToTimeline(
            projectId = projectId,
            backgroundAsset = ImportedMediaAsset(
                uri = Uri.fromFile(stagePng).toString(),
                displayName = "3D Stage · Mountain",
                mediaType = MediaType.PHOTO,
                durationMs = 8_000L,
                width = 640,
                height = 360,
                rotationDegrees = 0,
                fileSizeBytes = stagePng.length(),
                hasAudio = false,
            ),
            replaceFirstClipWithBackground = false,
            threeDLayers = ThreeDLayerSpec.createStarterScene(8_000L),
        )

        val exporter = Cartoon3DExporter(context, repository)
        val composition = exporter.buildVerificationComposition(
            clips = repository.getClipsSnapshot(projectId),
            trackItems = repository.getTrackItemsSnapshot(projectId),
            config = cfg,
        )
        assertTrue(
            "Composition must append mandatory 3s branded outro clip after 3D scene clip",
            composition.sequences.first().editedMediaItems.size >= 2,
        )
        assertTrue(composition.effects.videoEffects.isNotEmpty())
    }

    @Test
    fun phase12To15MaterialsTabExportSheetAndViewModelWorkEndToEnd() {
        val projectId = runBlocking {
            repository.createProject(
                title = "3D Phase 12-15 UI",
                projectType = ProjectType.VIDEO,
                aspectRatio = AspectRatioPreset.RATIO_9_16,
                targetFps = 30,
                targetResolution = "1080p",
            )
        }

        // Verify ViewModel material effects & camera reset helpers directly
        val vm = Cartoon3DViewModel(context, projectId, repository)
        vm.updateMaterialEffects {
            it.copy(
                materialType = Cartoon3DMaterialType.GLOSSY,
                toonBands = 5,
                softShadowsEnabled = false,
            )
        }
        assertEquals(Cartoon3DMaterialType.GLOSSY, vm.uiState.value.sceneConfig.materialEffects.materialType)
        assertEquals(5, vm.uiState.value.sceneConfig.materialEffects.toonBands)
        assertFalse(vm.uiState.value.sceneConfig.materialEffects.softShadowsEnabled)

        vm.applyCameraOrbitZoom(40f, 20f, 1.1f)
        val resetCfg = Cartoon3DCameraController.resetCamera(vm.uiState.value.sceneConfig)
        assertEquals(-20f, resetCfg.orbitYawDeg, 0.01f)

        composeRule.setContent {
            NccProTheme {
                Cartoon3DStudioScreen(
                    projectId = projectId,
                    projectRepository = repository,
                    onNavigateBack = {},
                    onOpenWorkspace = {},
                    onOpenExport = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("threed_viewport_shader_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_viewport_reset_cam").performClick()

        // Phase 12: Materials & Effects tab
        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("materials")
        composeRule.onNodeWithTag("threed_tab_materials").performClick()
        composeRule.onNodeWithTag("threed_mat_metallic").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_mat_transparent").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_effect_toon_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_effect_outline_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_effect_ao_switch").performScrollTo().performClick()

        // Phase 14: Open direct 3D MP4 Export Sheet & select 16:9, 1440p, 60 FPS
        composeRule.onNodeWithTag("threed_export_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("threed_export_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_export_ratio_16_9").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_export_res_1440p").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_export_res_2160p").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_export_fps_24").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_export_fps_60").performScrollTo().performClick()
        composeRule.onNodeWithTag("threed_export_outro_badge").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("threed_export_folder_path").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("threed_export_start_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun complete3DStudioRedesignPhases1To12WorkEndToEnd() = runBlocking {
        // 1. Proportions (Arm, Leg, Hand, Foot), Eye Gaze (X/Y), Lip-Sync Offset & Shading Modes JSON round-trip
        val upgradedChar = ThreeDCharacterConfig.fromStyle(ThreeDCharacterStyle.ANIME_CHARACTER).copy(
            proportions = ThreeDBodyProportions(
                heightScale = 1.1f,
                headSizeScale = 1.2f,
                torsoWidthScale = 1.05f,
                armLengthScale = 1.35f,
                legLengthScale = 1.25f,
                handSizeScale = 1.40f,
                footSizeScale = 1.30f,
                characterScale = 1.15f,
            ),
            eyeLookX = 0.75f,
            eyeLookY = -0.45f,
            lipSync = ThreeDLipSyncConfig(
                autoLipSyncEnabled = true,
                talkingEnabled = true,
                timingOffsetMs = -250L,
            ),
        )
        val sceneCfg = ThreeDSceneConfig(
            sceneName = "Hero Chase Scene",
            environmentPreset = ThreeDEnvironmentPreset.CITY,
            cameraMode = ThreeDCameraMode.CINEMATIC,
            lightingPreset = ThreeDLightingPreset.NIGHT,
            viewportShadingMode = ThreeDViewportShadingMode.WIREFRAME,
            showBackdrop = true,
        )
        val spec = ThreeDLayerSpec(
            layerId = "redesign_hero",
            label = "Hero 3D",
            modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
            action = ThreeDActionPreset.SIT,
            characterConfig = upgradedChar,
            sceneConfig = sceneCfg,
        )
        val parsed = ThreeDLayerSpec.fromJsonString(spec.toJsonString(), startMs = 0L, durationMs = 8_000L)
        assertNotNull(parsed)
        assertEquals(1.35f, parsed!!.characterConfig.proportions.armLengthScale, 0.01f)
        assertEquals(1.25f, parsed.characterConfig.proportions.legLengthScale, 0.01f)
        assertEquals(1.40f, parsed.characterConfig.proportions.handSizeScale, 0.01f)
        assertEquals(1.30f, parsed.characterConfig.proportions.footSizeScale, 0.01f)
        assertEquals(0.75f, parsed.characterConfig.eyeLookX, 0.01f)
        assertEquals(-0.45f, parsed.characterConfig.eyeLookY, 0.01f)
        assertEquals(-250L, parsed.characterConfig.lipSync.timingOffsetMs)
        assertEquals("Hero Chase Scene", parsed.sceneConfig.sceneName)
        assertEquals(ThreeDViewportShadingMode.WIREFRAME, parsed.sceneConfig.viewportShadingMode)
        assertEquals(ThreeDCameraMode.CINEMATIC, parsed.sceneConfig.cameraMode)
        assertEquals(ThreeDLightingPreset.NIGHT, parsed.sceneConfig.lightingPreset)

        // 2. Render all 3 shading modes (Material, Solid, Wireframe) + Back/Cinematic camera + Studio/Night lighting
        ThreeDViewportShadingMode.entries.forEach { shading ->
            val testCfg = parsed.sceneConfig.copy(viewportShadingMode = shading)
            val (bmp, telemetry) = Cartoon3DRenderer.renderFrameToBitmap(
                width = 320,
                height = 220,
                layers = listOf(parsed.copy(sceneConfig = testCfg)),
                sceneConfig = testCfg,
                globalTimeMs = 1_400L,
            )
            assertFalse(telemetry.usedFallbackMesh)
            assertTrue(telemetry.triangleCount > 20)
            bmp.recycle()
        }

        // 3. ViewModel: Undo/Redo, Loop/Reverse, Copy/Paste/Duplicate Keyframe, Clip Drag + Snap, Two-Finger Pan, Track Hide/Lock, Audio SFX
        val projectId = repository.createProject(
            title = "Redesign E2E",
            projectType = ProjectType.VIDEO,
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            targetFps = 24,
            targetResolution = "2160p",
        )
        val vm = Cartoon3DViewModel(context, projectId, repository)
        vm.addThreeDObject(ThreeDObjectType.CAR)
        vm.addThreeDObject(ThreeDObjectType.CHAIR)
        val afterAddCount = vm.uiState.value.layers.size
        assertTrue(vm.uiState.value.canUndo)

        vm.undo()
        assertEquals(afterAddCount - 1, vm.uiState.value.layers.size)
        assertTrue(vm.uiState.value.canRedo)

        vm.redo()
        assertEquals(afterAddCount, vm.uiState.value.layers.size)

        // Loop & Reverse playback
        vm.seekTo(2_000L)
        vm.toggleReverse()
        assertTrue(vm.uiState.value.isReversed)
        vm.togglePlay()
        vm.advancePlayback(500L)
        assertEquals(1_500L, vm.uiState.value.playheadMs)
        vm.toggleLoop() // disable loop
        vm.advancePlayback(2_000L)
        assertEquals(0L, vm.uiState.value.playheadMs)
        assertFalse(vm.uiState.value.isPlaying)

        // Copy / Paste / Duplicate Keyframe
        vm.seekTo(1_000L)
        vm.addKeyframeAtPlayhead()
        vm.copyKeyframeAtPlayhead()
        assertNotNull(vm.uiState.value.copiedKeyframe)
        vm.seekTo(3_000L)
        vm.pasteKeyframeAtPlayhead()
        val kfsAfterPaste = vm.uiState.value.selectedLayer!!.keyframes
        assertTrue(kfsAfterPaste.size >= 2)
        vm.duplicateKeyframe(kfsAfterPaste.first())
        assertTrue(vm.uiState.value.selectedLayer!!.keyframes.size >= 3)

        // Clip Drag with 250ms Snap + Track Lock/Visibility
        val targetLayer = vm.uiState.value.selectedLayer!!
        vm.updateSelectedLayer { it.copy(durationMs = 4_000L) }
        vm.dragClipStart(targetLayer.layerId, 1_120L) // snaps to 1_000L
        assertEquals(1_000L, vm.uiState.value.selectedLayer!!.startMs)

        vm.toggleTrackLock("object")
        vm.dragClipStart(targetLayer.layerId, 2_000L) // blocked by locked object track
        assertEquals(1_000L, vm.uiState.value.selectedLayer!!.startMs)
        vm.toggleTrackLock("object")

        vm.toggleTrackVisibility("object")
        assertTrue(vm.uiState.value.viewportVisibleLayers.none { it.layerId == targetLayer.layerId })
        vm.toggleTrackVisibility("object")

        // Two-Finger Pan
        val panBefore = vm.uiState.value.sceneConfig.panX
        vm.applyCameraPan(100f, -50f)
        assertTrue(vm.uiState.value.sceneConfig.panX > panBefore)

        // Compose UI verification: Viewport quick toolbar, Collapsible Inspector, Undo/Redo, Audio Tab + Real SFX
        composeRule.setContent {
            NccProTheme {
                Cartoon3DStudioScreen(
                    projectId = projectId,
                    projectRepository = repository,
                    onNavigateBack = {},
                    onOpenWorkspace = {},
                    onOpenExport = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("threed_autosave_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_undo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_redo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_vp_view_back").performClick()
        composeRule.onNodeWithTag("threed_vp_toolbar").performScrollToKey("wireframe")
        composeRule.onNodeWithTag("threed_vp_shade_wireframe").performClick()
        composeRule.onNodeWithTag("threed_vp_toolbar").performScrollToKey("solid")
        composeRule.onNodeWithTag("threed_vp_shade_solid").performClick()
        composeRule.onNodeWithTag("threed_vp_toolbar").performScrollToKey("material")
        composeRule.onNodeWithTag("threed_vp_shade_material").performClick()

        // Collapsible Inspector toggle
        composeRule.onNodeWithTag("threed_inspector_collapse_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("threed_inspector_collapse_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Audio & Sound Design Tab
        composeRule.onNodeWithTag("threed_tabs_row").performScrollTo().performScrollToKey("audio")
        composeRule.onNodeWithTag("threed_tab_audio").performClick()
        composeRule.onNodeWithTag("threed_audio_import_btn").performScrollTo().assertIsDisplayed()
        val firstSfx = SoundEffectSynthesizer.catalog.first()
        composeRule.onNodeWithTag("threed_audio_sfx_${firstSfx.id}").performScrollTo().performClick()
        composeRule.waitForIdle()
    }
}
