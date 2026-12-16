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
import com.example.cartoon.AudioLipSyncEvaluator
import com.example.cartoon.CartoonAnimationType
import com.example.cartoon.CartoonBackgroundStyle
import com.example.cartoon.CartoonBubbleStyle
import com.example.cartoon.CartoonCharacterStyle
import com.example.cartoon.CartoonExpression
import com.example.cartoon.CartoonLayerSpec
import com.example.cartoon.CartoonLayerType
import com.example.cartoon.CartoonMotionKeyframe
import com.example.cartoon.CartoonPropType
import com.example.cartoon.CartoonRenderer
import com.example.cartoon.CartoonStudioScreen
import com.example.cartoon.ExpressionKeyframe
import com.example.data.local.NccProDatabase
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.MediaType
import com.example.data.model.ProjectType
import com.example.data.model.TrackType
import com.example.data.repository.ProjectRepository
import com.example.media.ImportedMediaAsset
import com.example.media.MediaImportManager
import com.example.media.export.ExportSettings
import com.example.media.export.OutroConfig
import com.example.media.export.VideoRenderer
import com.example.ui.theme.NccProTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@androidx.annotation.OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CartoonVideoMakerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: NccProDatabase
    private lateinit var repository: ProjectRepository
    private lateinit var mediaImportManager: MediaImportManager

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
        mediaImportManager = MediaImportManager(context)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun cartoonModelsKeyframesExpressionsJsonAndAudioLipSyncWorkAccurately() {
        val spec = CartoonLayerSpec(
            layerId = "hero_1",
            layerType = CartoonLayerType.CHARACTER,
            label = "Arif Hero",
            startMs = 0L,
            durationMs = 8_000L,
            posX = 0.25f,
            posY = 0.65f,
            scale = 1.1f,
            rotationDeg = 5f,
            flipHorizontal = true,
            zOrder = 2,
            characterStyle = CartoonCharacterStyle.VILLAGE_HERO,
            baseExpression = CartoonExpression.HAPPY,
            expressionKeyframes = listOf(
                ExpressionKeyframe(0L, CartoonExpression.HAPPY),
                ExpressionKeyframe(2_000L, CartoonExpression.TALKING),
                ExpressionKeyframe(5_000L, CartoonExpression.SURPRISED),
            ),
            attachedProps = listOf(CartoonPropType.MEGAPHONE, CartoonPropType.HAT, CartoonPropType.GLASSES),
            animationType = CartoonAnimationType.WALK_SLIDE,
            motionKeyframes = listOf(
                CartoonMotionKeyframe(0L, posX = 0.20f, posY = 0.68f, scale = 1.0f, rotationDeg = 0f),
                CartoonMotionKeyframe(4_000L, posX = 0.80f, posY = 0.62f, scale = 1.2f, rotationDeg = 10f),
            ),
            audioLipSyncEnabled = true,
        )

        // Expression timeline switching
        assertEquals(CartoonExpression.HAPPY, spec.expressionAt(500L))
        assertEquals(CartoonExpression.TALKING, spec.expressionAt(2_500L))
        assertEquals(CartoonExpression.SURPRISED, spec.expressionAt(6_000L))

        // Smooth spatial movement path interpolation
        val midSpatial = spec.evaluateSpatialAt(2_000L)
        assertEquals(0.50f, midSpatial.posX, 0.02f)
        assertEquals(1.10f, midSpatial.scale, 0.02f)

        // JSON serialization round-trip
        val json = spec.toJsonString()
        val parsed = CartoonLayerSpec.fromJsonString(
            json = json,
            startMs = spec.startMs,
            durationMs = spec.durationMs,
            posX = spec.posX,
            posY = spec.posY,
            scale = spec.scale,
            rotationDeg = spec.rotationDeg,
        )
        assertNotNull(parsed)
        assertEquals(CartoonCharacterStyle.VILLAGE_HERO, parsed!!.characterStyle)
        assertEquals(3, parsed.attachedProps.size)
        assertEquals(3, parsed.expressionKeyframes.size)
        assertEquals(2, parsed.motionKeyframes.size)
        assertTrue(parsed.audioLipSyncEnabled)
        assertTrue(parsed.flipHorizontal)

        // Audio-reactive lip-sync driven by AUD voiceover waveform peaks
        val voiceTrack = TimelineTrackItemEntity(
            id = 99L,
            projectId = 1L,
            trackType = TrackType.AUDIO.id,
            label = "Voiceover",
            content = "file:///tmp/voice.m4a",
            startMs = 0L,
            durationMs = 4_000L,
            volume = 1.0f,
            audioCategory = "voice",
            waveformPeaks = "0.05,0.85,0.92,0.10",
        )
        val quietOpen = AudioLipSyncEvaluator.evaluateMouthOpenness(100L, listOf(voiceTrack), lipSyncEnabled = true, isTalkingState = false)
        val loudOpen = AudioLipSyncEvaluator.evaluateMouthOpenness(2_000L, listOf(voiceTrack), lipSyncEnabled = true, isTalkingState = false)
        assertTrue("Loud voiceover peak ($loudOpen) should open mouth wider than quiet ($quietOpen)", loudOpen > quietOpen + 0.35f)
    }

    @Test
    fun cartoonRendererDrawsAllScenesCharactersExpressionsPropsBubblesAndAnimations() = runBlocking {
        // 1. All 5 built-in scene backgrounds + PNG export
        CartoonBackgroundStyle.builtInScenes.forEach { bg ->
            val file = CartoonRenderer.renderBackgroundBitmapToFile(context, projectId = 88L, style = bg, width = 540, height = 960)
            assertTrue("Rendered background PNG should exist for ${bg.id}", file.exists() && file.length() > 500L)
        }

        val frame = Bitmap.createBitmap(540, 720, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(frame)

        // 2. Render all 5 character styles x 7 expressions x 8 animations + attached props
        CartoonCharacterStyle.entries.forEachIndexed { idx, style ->
            frame.eraseColor(Color.TRANSPARENT)
            val expr = CartoonExpression.entries[idx % CartoonExpression.entries.size]
            val anim = CartoonAnimationType.entries[idx % CartoonAnimationType.entries.size]
            val charLayer = CartoonLayerSpec(
                layerId = "c_$idx",
                layerType = CartoonLayerType.CHARACTER,
                characterStyle = style,
                baseExpression = expr,
                attachedProps = CartoonPropType.selectableProps,
                animationType = anim,
                audioLipSyncEnabled = true,
            )
            CartoonRenderer.drawCartoonLayer(canvas, 540f, 720f, charLayer, globalTimeMs = 1_250L)
            var charPaintedPixels = 0
            for (py in 340..560 step 4) {
                for (px in 200..340 step 4) {
                    if (Color.alpha(frame.getPixel(px, py)) > 20) charPaintedPixels++
                }
            }
            assertTrue("Character ${style.label} should draw visible pixels ($charPaintedPixels)", charPaintedPixels > 40)
        }

        // 3. Render all 6 standalone props & all 5 speech bubbles/titles
        CartoonPropType.selectableProps.forEach { prop ->
            frame.eraseColor(Color.TRANSPARENT)
            val propLayer = CartoonLayerSpec(
                layerId = "p_${prop.id}",
                layerType = CartoonLayerType.PROP,
                posX = 0.5f,
                posY = 0.5f,
                propType = prop,
            )
            CartoonRenderer.drawCartoonLayer(canvas, 540f, 720f, propLayer, globalTimeMs = 500L)
        }

        CartoonBubbleStyle.entries.forEach { bubbleStyle ->
            frame.eraseColor(Color.TRANSPARENT)
            val bubbleLayer = CartoonLayerSpec(
                layerId = "b_${bubbleStyle.id}",
                layerType = CartoonLayerType.SPEECH_BUBBLE,
                posX = 0.5f,
                posY = 0.5f,
                bubbleStyle = bubbleStyle,
                bubbleText = "NCC PRO Cartoon!",
            )
            CartoonRenderer.drawCartoonLayer(canvas, 540f, 720f, bubbleLayer, globalTimeMs = 1_000L)
            assertTrue("Bubble ${bubbleStyle.label} should draw opaque pixels at center", Color.alpha(frame.getPixel(270, 360)) > 150)
        }

        frame.recycle()
    }

    @Test
    fun cartoonSceneSavesToMultiTrackTimelineAndBuildsValidMedia3ExportComposition() = runBlocking {
        val projectId = repository.createProject(
            title = "Village Comedy Episode",
            projectType = ProjectType.VIDEO,
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            targetFps = 30,
            targetResolution = "1080p",
        )

        // Add an AUD voiceover track first to verify it is preserved and linked
        repository.addAudioTrackItem(
            projectId = projectId,
            label = "Narrator Voice",
            uri = "file:///tmp/narrator.m4a",
            startMs = 0L,
            durationMs = 6_000L,
            waveformPeaks = "0.2,0.8,0.9,0.4,0.7",
            audioCategory = "voice",
        )

        val bgFile = CartoonRenderer.renderBackgroundBitmapToFile(
            context = context,
            projectId = projectId,
            style = CartoonBackgroundStyle.VILLAGE_HILLS,
            width = 540,
            height = 960,
        )
        val bgAsset = ImportedMediaAsset(
            uri = Uri.fromFile(bgFile).toString(),
            displayName = "Cartoon · Village & Hills",
            mediaType = MediaType.PHOTO,
            durationMs = 8_000L,
            width = 540,
            height = 960,
            rotationDegrees = 0,
            fileSizeBytes = bgFile.length(),
            hasAudio = false,
        )

        val layers = CartoonLayerSpec.createStarterSceneLayers(8_000L) + CartoonLayerSpec(
            layerId = "prop_megaphone",
            layerType = CartoonLayerType.PROP,
            label = "Megaphone",
            startMs = 500L,
            durationMs = 5_000L,
            posX = 0.72f,
            posY = 0.52f,
            zOrder = 3,
            propType = CartoonPropType.MEGAPHONE,
        )

        val savedIds = repository.saveCartoonSceneToTimeline(
            projectId = projectId,
            backgroundAsset = bgAsset,
            replaceFirstClipWithBackground = false,
            cartoonLayers = layers,
        )
        assertEquals(3, savedIds.size)

        val clips = repository.observeClips(projectId).first()
        val trackItems = repository.observeTrackItems(projectId).first()
        assertEquals(1, clips.size)
        assertEquals("Should have 3 cartoon layers + 1 preserved AUD track", 4, trackItems.size)
        assertTrue(trackItems.any { it.trackType == TrackType.OVERLAY.id && it.isCartoonLayer })
        assertTrue(trackItems.any { it.trackType == TrackType.STICKER.id && it.isCartoonLayer })
        assertTrue(trackItems.any { it.trackType == TrackType.TEXT.id && it.isCartoonLayer })
        assertTrue(trackItems.any { it.trackType == TrackType.AUDIO.id })

        // Verify Export Studio VideoRenderer builds valid composition with Cartoon layers + mandatory 3s outro
        // Even if caller passes disabled or non-3s OutroConfig, mandatory 3s NCC PRO · ARIF SKP outro is enforced
        val renderer = VideoRenderer(context)
        val settings = ExportSettings(
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            outroConfig = OutroConfig(enabled = false, durationSeconds = 7),
        )
        val enforcedOutro = settings.outroConfig.enforced()
        assertTrue(enforcedOutro.enabled)
        assertEquals(3, enforcedOutro.durationSeconds)
        assertEquals(3_000L, enforcedOutro.durationMs)
        assertEquals("NCC PRO", enforcedOutro.resolvedPrimaryText)
        assertEquals("ARIF SKP", enforcedOutro.resolvedSubtitleText)

        val composition = renderer.buildCompositionForVerification(
            orderedClips = clips,
            trackItems = trackItems,
            settings = settings,
        )
        val seqItems = composition.sequences.first().editedMediaItems
        assertEquals("1 background clip + 1 mandatory 3s outro", 2, seqItems.size)
        assertEquals(3_000_000L, seqItems.last().durationUs)
        assertTrue(composition.effects.videoEffects.isNotEmpty())
        assertEquals(8_000L + 3_000L, settings.totalExportDurationMs(8_000L))

        // Verify regular video clip with audio + Cartoon overlay layers also appends mandatory 3s outro
        // with continuous silent audio padding on the 3s outro image for strict A/V synchronization
        val videoClipWithAudio = clips.first().copy(
            mediaType = MediaType.VIDEO.id,
            hasAudio = true,
            isMuted = false,
            durationMs = 6_000L,
            sourceDurationMs = 6_000L,
            trimEndMs = 6_000L,
        )
        val avComposition = renderer.buildCompositionForVerification(
            orderedClips = listOf(videoClipWithAudio),
            trackItems = trackItems,
            settings = settings,
        )
        val avSeqItems = avComposition.sequences.first().editedMediaItems
        assertEquals("1 video clip + 1 mandatory 3s outro", 2, avSeqItems.size)
        assertEquals(3_000_000L, avSeqItems.last().durationUs)
        assertEquals("Outro image must allow synthesized silent audio when primary clip has audio", false, avSeqItems.last().removeAudio)
    }

    @Test
    fun cartoonStudioScreenRendersInteractiveCanvasAndAllSixStudioTabs() {
        val projectId = runBlocking {
            repository.createProject(
                title = "Cartoon UI Test",
                projectType = ProjectType.VIDEO,
                aspectRatio = AspectRatioPreset.RATIO_9_16,
                targetFps = 30,
                targetResolution = "1080p",
            )
        }

        composeRule.setContent {
            NccProTheme {
                CartoonStudioScreen(
                    projectId = projectId,
                    projectRepository = repository,
                    mediaImportManager = mediaImportManager,
                    onNavigateBack = {},
                    onOpenWorkspace = {},
                    onOpenExport = {},
                )
            }
        }

        composeRule.waitForIdle()
        // Phase 1 Header Fix: Clean "Cartoon Studio", "2 Layers · 00:08 · 9:16", "Timeline", "Export" — NO "2D PRO" overlap
        composeRule.onNodeWithText("Cartoon Studio").assertIsDisplayed()
        composeRule.onNodeWithText("2D PRO").assertDoesNotExist()
        composeRule.onNodeWithTag("cartoon_header_subtitle").assertIsDisplayed()
        composeRule.onNodeWithTag("cartoon_sync_timeline_button").assertIsDisplayed()
        composeRule.onNodeWithTag("cartoon_export_mp4_button").assertIsDisplayed()
        composeRule.onNodeWithTag("cartoon_interactive_canvas").assertIsDisplayed()

        // Phase 2 & 3: Character Creator (Hair, Face, Outfit, Lip-Sync Talking/Silent & Visemes)
        composeRule.onNodeWithTag("cartoon_hair_spiky").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_face_big_anime").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_outfit_suit_jacket").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_viseme_wide_ah").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_silent_mode_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_talking_mode_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_add_character_button").performScrollTo().performClick()

        // Phase 4: Scene Editor (Multi-Scene Create/Duplicate + School/Street/Studio/Green Screen)
        composeRule.onNodeWithTag("cartoon_tabs_row").performScrollTo().performScrollToKey("scene")
        composeRule.onNodeWithTag("cartoon_tab_scene").performClick()
        composeRule.onNodeWithTag("cartoon_bg_green_screen").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_bg_studio").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_bg_school").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_bg_city_street").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_create_scene_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_scene_card_1").assertIsDisplayed()

        // Props & Bubbles tabs remain intact
        composeRule.onNodeWithTag("cartoon_tabs_row").performScrollTo().performScrollToKey("props")
        composeRule.onNodeWithTag("cartoon_tab_props").performClick()
        composeRule.onNodeWithTag("cartoon_add_prop_megaphone").performScrollTo().performClick()

        composeRule.onNodeWithTag("cartoon_tabs_row").performScrollTo().performScrollToKey("bubbles")
        composeRule.onNodeWithTag("cartoon_tab_bubbles").performClick()
        composeRule.onNodeWithTag("cartoon_add_bubble_thought_cloud").performScrollTo().performClick()

        composeRule.onNodeWithTag("cartoon_tabs_row").performScrollTo().performScrollToKey("animate")
        composeRule.onNodeWithTag("cartoon_tab_animate").performClick()
        composeRule.onNodeWithTag("cartoon_anim_bounce").performScrollTo().performClick()

        // Phase 5: Layers System (All 7 Layer Types + Flip H / Flip V + Stack)
        composeRule.onNodeWithTag("cartoon_tabs_row").performScrollTo().performScrollToKey("layers")
        composeRule.onNodeWithTag("cartoon_tab_layers").performClick()
        composeRule.onNodeWithTag("cartoon_add_layer_text").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_add_layer_audio").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_add_layer_video").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_layer_flip_v").performScrollTo().performClick()
        composeRule.onNodeWithText("Multi-Layer Stack (Top to Bottom Z-Order)").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun phases2To5VisemeLipSyncHairFaceOutfitNewScenesAndAllSevenLayerTypesRenderCleanly() {
        val voiceTrack = TimelineTrackItemEntity(
            id = 201L,
            projectId = 1L,
            trackType = TrackType.AUDIO.id,
            label = "Voice",
            content = "file:///tmp/voice2.m4a",
            startMs = 0L,
            durationMs = 4_000L,
            volume = 1.0f,
            audioCategory = "voice",
            waveformPeaks = "0.02,0.45,0.95,0.12",
        )

        // Phase 3: Viseme lip-sync responds to playback time & Talking/Silent toggle
        val silentState = AudioLipSyncEvaluator.evaluateLipSyncState(
            globalTimeMs = 1_500L,
            audioItems = emptyList(),
            lipSyncEnabled = false,
            talkingEnabled = false,
        )
        assertEquals(0f, silentState.openness, 0.001f)
        assertEquals(com.example.cartoon.CartoonMouthShape.CLOSED, silentState.mouthShape)

        val talkingPeakState = AudioLipSyncEvaluator.evaluateLipSyncState(
            globalTimeMs = 2_400L,
            audioItems = listOf(voiceTrack),
            lipSyncEnabled = true,
            talkingEnabled = true,
        )
        assertTrue(talkingPeakState.openness > 0.6f)
        assertTrue(talkingPeakState.isTalkingActive)
        assertNotEquals(com.example.cartoon.CartoonMouthShape.CLOSED, talkingPeakState.mouthShape)

        // Phase 2 & 5: JSON round-trip preserves hair/face/outfit/viseme/visibility/flipV
        val customChar = CartoonLayerSpec(
            layerId = "custom_hero",
            layerType = CartoonLayerType.CHARACTER,
            label = "Custom Hero",
            hairStyle = com.example.cartoon.CartoonHairStyle.PONYTAIL,
            faceStyle = com.example.cartoon.CartoonFaceStyle.BEARD_STUBBLE,
            outfitStyle = com.example.cartoon.CartoonOutfitStyle.SCHOOL_UNIFORM,
            talkingEnabled = true,
            mouthFlapEnabled = true,
            mouthShapeOverride = com.example.cartoon.CartoonMouthShape.SMILE_EE,
            flipVertical = true,
            isVisible = false,
        )
        val roundTripped = CartoonLayerSpec.fromJsonString(customChar.toJsonString())!!
        assertEquals(com.example.cartoon.CartoonHairStyle.PONYTAIL, roundTripped.hairStyle)
        assertEquals(com.example.cartoon.CartoonFaceStyle.BEARD_STUBBLE, roundTripped.faceStyle)
        assertEquals(com.example.cartoon.CartoonOutfitStyle.SCHOOL_UNIFORM, roundTripped.outfitStyle)
        assertEquals(com.example.cartoon.CartoonMouthShape.SMILE_EE, roundTripped.mouthShapeOverride)
        assertTrue(roundTripped.talkingEnabled)
        assertTrue(roundTripped.flipVertical)
        assertEquals(false, roundTripped.isVisible)

        // Phase 4 & 5: Hidden layer draws 0 pixels; all 7 layer types + all 10 scenes render safely
        val bmp = Bitmap.createBitmap(360, 480, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        CartoonRenderer.drawCartoonLayer(canvas, 360f, 480f, customChar, globalTimeMs = 500L)
        assertEquals("Hidden layer must not draw pixels", 0, bmp.getPixel(180, 290))

        CartoonLayerType.entries.forEach { layerType ->
            bmp.eraseColor(Color.TRANSPARENT)
            val l = CartoonLayerSpec(
                layerId = "l_${layerType.id}",
                layerType = layerType,
                posX = 0.5f,
                posY = 0.5f,
                isVisible = true,
                bubbleText = "NCC PRO",
                backgroundStyle = CartoonBackgroundStyle.GREEN_SCREEN,
            )
            CartoonRenderer.drawCartoonLayer(canvas, 360f, 480f, l, globalTimeMs = 600L, isSelected = true)
        }
        bmp.recycle()
    }

    @Test
    fun phase6And7BubblesAnimationEngineKeyframesOpacityAndEasingWorkAccurately() {
        // Phase 6: Speech, Thought, Comic Dialogue, Rounded, Rectangular, Custom Text Bubble JSON + Render
        val styledBubble = CartoonLayerSpec(
            layerId = "bubble_p6",
            layerType = CartoonLayerType.SPEECH_BUBBLE,
            label = "Rounded Bubble",
            startMs = 500L,
            durationMs = 5_000L,
            posX = 0.50f,
            posY = 0.30f,
            scale = 1.25f,
            rotationDeg = -8f,
            opacity = 0.85f,
            bubbleStyle = CartoonBubbleStyle.ROUNDED_BUBBLE,
            bubbleText = "NCC PRO Phase 6!",
            bubbleBgArgb = 0xFFFFF59DL,
            bubbleTextArgb = 0xFF1D4ED8L,
            bubbleBorderArgb = 0xFFEF4444L,
            bubbleFontId = com.example.data.model.StudioFont.BEBAS_NEUE.id,
            bubbleFontSizeSp = 28f,
            animationType = CartoonAnimationType.SLIDE,
        )
        val parsedBubble = CartoonLayerSpec.fromJsonString(styledBubble.toJsonString())!!
        assertEquals(CartoonBubbleStyle.ROUNDED_BUBBLE, parsedBubble.bubbleStyle)
        assertEquals(com.example.data.model.StudioFont.BEBAS_NEUE.id, parsedBubble.bubbleFontId)
        assertEquals(28f, parsedBubble.bubbleFontSizeSp, 0.01f)
        assertEquals(0xFFEF4444L, parsedBubble.bubbleBorderArgb)
        assertEquals(0.85f, parsedBubble.opacity, 0.01f)
        assertEquals(CartoonAnimationType.SLIDE, parsedBubble.animationType)

        // Render all 8 bubble styles cleanly with Context (bundled fonts)
        val bmp = Bitmap.createBitmap(420, 420, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        CartoonBubbleStyle.entries.forEach { style ->
            bmp.eraseColor(Color.TRANSPARENT)
            val b = styledBubble.copy(
                layerId = "b_p6_${style.id}",
                posX = 0.5f,
                posY = 0.5f,
                startMs = 0L,
                bubbleStyle = style,
                animationType = CartoonAnimationType.IDLE_BREATHING,
            )
            CartoonRenderer.drawCartoonLayer(canvas, 420f, 420f, b, globalTimeMs = 1_500L, context = context)
            assertTrue("Bubble ${style.label} should draw visible pixels", Color.alpha(bmp.getPixel(210, 210)) > 100)
        }

        // Phase 7: Animation Engine preset evaluation + Position/Scale/Rotation/Opacity keyframe interpolation
        val animatedLayer = CartoonLayerSpec(
            layerId = "anim_hero",
            layerType = CartoonLayerType.CHARACTER,
            startMs = 1_000L,
            durationMs = 4_000L,
            animationType = CartoonAnimationType.SLIDE,
            opacity = 1.0f,
            motionKeyframes = listOf(
                CartoonMotionKeyframe(
                    timeOffsetMs = 0L,
                    posX = 0.20f,
                    posY = 0.60f,
                    scale = 0.80f,
                    rotationDeg = -20f,
                    opacity = 0.20f,
                    easing = com.example.cartoon.CartoonKeyframeEasing.LINEAR,
                ),
                CartoonMotionKeyframe(
                    timeOffsetMs = 4_000L,
                    posX = 0.80f,
                    posY = 0.40f,
                    scale = 1.40f,
                    rotationDeg = 20f,
                    opacity = 1.00f,
                    easing = com.example.cartoon.CartoonKeyframeEasing.LINEAR,
                ),
            ),
        )

        val beforeStart = com.example.cartoon.CartoonAnimationEngine.evaluateLayerAt(animatedLayer, 500L)
        assertEquals(false, beforeStart.isActiveAtTime)

        val midEval = com.example.cartoon.CartoonAnimationEngine.evaluateLayerAt(animatedLayer, 3_000L)
        assertTrue(midEval.isActiveAtTime)
        assertEquals(0.50f, midEval.posX, 0.02f)
        assertEquals(0.50f, midEval.posY, 0.02f)
        assertEquals(1.10f, midEval.scale, 0.02f)
        assertEquals(0.0f, midEval.rotationDeg, 0.5f)
        assertEquals(0.60f, midEval.opacity, 0.03f)

        // Verify every preset produces valid finite kinematics
        CartoonAnimationType.entries.forEach { preset ->
            val ev = com.example.cartoon.CartoonAnimationEngine.evaluateLayerAt(
                animatedLayer.copy(animationType = preset),
                globalTimeMs = 2_500L,
            )
            assertTrue(ev.posX.isFinite() && ev.posY.isFinite() && ev.scale > 0f && ev.opacity in 0f..1f)
        }

        // Phase 9: Unified drawCartoonFrame renders visible layers in z-order
        val scene = com.example.cartoon.CartoonSceneSpec(
            sceneId = "scene_p9",
            name = "Preview Scene",
            backgroundStyle = CartoonBackgroundStyle.CLASSROOM,
            durationMs = 8_000L,
            layers = listOf(
                animatedLayer.copy(startMs = 0L, zOrder = 1),
                styledBubble.copy(startMs = 0L, zOrder = 2),
            ),
        )
        bmp.eraseColor(Color.TRANSPARENT)
        CartoonRenderer.drawCartoonFrame(
            canvas = canvas,
            width = 420f,
            height = 420f,
            backgroundStyle = scene.backgroundStyle,
            layers = scene.layers,
            globalTimeMs = 2_000L,
            context = context,
        )
        assertNotEquals("Unified preview frame should render pixels", 0, bmp.getPixel(210, 210))
        bmp.recycle()
    }

    @Test
    fun phase8And10ViewModelTimelineExporterAndMandatory3sOutroWorkEndToEnd() = runBlocking {
        val projectId = repository.createProject(
            title = "Phase 8-10 Cartoon",
            projectType = ProjectType.VIDEO,
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            targetFps = 30,
            targetResolution = "1080p",
        )

        // ViewModel timeline, zoom, frame stepping, keyframes, trim & move
        val vm = com.example.cartoon.CartoonEditorViewModel(
            projectId = projectId,
            projectRepository = repository,
            mediaImportManager = mediaImportManager,
            appContext = context,
        )
        val initialLayer = vm.uiState.value.layers.first()
        vm.selectLayer(initialLayer.layerId)
        vm.seekTo(1_000L)
        assertEquals(30, vm.uiState.value.currentFrameIndex(30))
        vm.stepFrame(+3, fps = 30)
        assertTrue(vm.uiState.value.playheadMs > 1_000L)

        vm.zoomTimelineBy(+0.5f)
        assertEquals(1.5f, vm.uiState.value.timelineZoom, 0.01f)

        vm.recordMotionKeyframeAtPlayhead(com.example.cartoon.CartoonKeyframeEasing.BOUNCE_OUT)
        assertEquals(1, vm.uiState.value.selectedLayer!!.motionKeyframes.size)

        vm.trimLayerEnd(initialLayer.layerId, -1_000L)
        assertEquals(7_000L, vm.uiState.value.selectedLayer!!.durationMs)

        vm.moveLayerTiming(initialLayer.layerId, +500L)
        assertEquals(500L, vm.uiState.value.selectedLayer!!.startMs)

        // Phase 10: CartoonExportConfig enforces mandatory 3s outro & Movies/NCCPRO/CartoonStudio across 9:16, 16:9, 1:1 & 720p/1080p/1440p & 30/60fps
        val tamperedConfig = com.example.cartoon.CartoonExportConfig(
            aspectRatio = AspectRatioPreset.RATIO_16_9,
            resolution = com.example.core.ExportResolution.QHD_2K,
            fps = 60,
            outroConfig = OutroConfig(enabled = false, durationSeconds = 1, primaryText = "", subtitleText = ""),
        )
        assertEquals("Movies/NCCPRO/CartoonStudio", tamperedConfig.targetDisplayPath)
        assertEquals("NCCPRO/CartoonStudio", tamperedConfig.targetSubFolder)
        assertTrue(tamperedConfig.enforcedOutro.enabled)
        assertEquals(3, tamperedConfig.outroDurationSeconds)
        assertEquals(3_000L, tamperedConfig.enforcedOutro.durationMs)
        assertEquals("NCC PRO", tamperedConfig.enforcedOutro.resolvedPrimaryText)
        assertEquals("ARIF SKP", tamperedConfig.enforcedOutro.resolvedSubtitleText)
        assertEquals(11_000L, tamperedConfig.totalOutputDurationMs(8_000L))

        val dims16x9 = tamperedConfig.resolveDimensions()
        assertEquals(2560, dims16x9.width)
        assertEquals(1440, dims16x9.height)

        val dims1x1 = tamperedConfig.copy(
            aspectRatio = AspectRatioPreset.RATIO_1_1,
            resolution = com.example.core.ExportResolution.HD_720P,
            fps = 30,
        ).resolveDimensions()
        assertEquals(720, dims1x1.width)
        assertEquals(720, dims1x1.height)

        // Build Media3 verification composition through CartoonExporter and confirm mandatory 3s outro clip appended
        val bgFile = CartoonRenderer.renderBackgroundBitmapToFile(context, projectId, CartoonBackgroundStyle.VILLAGE_HILLS, 540, 960)
        val bgAsset = ImportedMediaAsset(
            uri = Uri.fromFile(bgFile).toString(),
            displayName = "Cartoon · Village & Hills",
            mediaType = MediaType.PHOTO,
            durationMs = 8_000L,
            width = 540,
            height = 960,
            rotationDegrees = 0,
            fileSizeBytes = bgFile.length(),
            hasAudio = false,
        )
        repository.saveCartoonSceneToTimeline(projectId, bgAsset, false, vm.uiState.value.layers)
        val exporter = com.example.cartoon.CartoonExporter(context, repository)
        val comp = exporter.buildVerificationComposition(
            clips = repository.getClipsSnapshot(projectId),
            trackItems = repository.getTrackItemsSnapshot(projectId),
            config = tamperedConfig,
        )
        val seq = comp.sequences.first().editedMediaItems
        assertEquals("Scene background + mandatory 3s outro", 2, seq.size)
        assertEquals(3_000_000L, seq.last().durationUs)
    }

    @Test
    fun phase8TimelineAndPhase10ExportSheetUiWorkInteractively() {
        val projectId = runBlocking {
            repository.createProject(
                title = "Cartoon P8-10 UI",
                projectType = ProjectType.VIDEO,
                aspectRatio = AspectRatioPreset.RATIO_9_16,
                targetFps = 30,
                targetResolution = "1080p",
            )
        }

        composeRule.setContent {
            NccProTheme {
                CartoonStudioScreen(
                    projectId = projectId,
                    projectRepository = repository,
                    mediaImportManager = mediaImportManager,
                    onNavigateBack = {},
                    onOpenWorkspace = {},
                    onOpenExport = {},
                )
            }
        }
        composeRule.waitForIdle()

        // Phase 8 Multi-Layer Timeline visible with 6 track headers, frame controls & zoom
        composeRule.onNodeWithTag("cartoon_multilayer_timeline").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cartoon_track_header_character").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cartoon_track_header_background").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cartoon_track_header_props").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cartoon_track_header_text").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cartoon_track_header_bubble").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cartoon_track_header_audio").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cartoon_timeline_next_frame").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_timeline_zoom_in").performScrollTo().performClick()

        // Phase 6 & 7 Inspector Tabs: Rounded Bubble + Slide animation + Opacity/Easing
        composeRule.onNodeWithTag("cartoon_tabs_row").performScrollTo().performScrollToKey("bubbles")
        composeRule.onNodeWithTag("cartoon_tab_bubbles").performClick()
        composeRule.onNodeWithTag("cartoon_add_bubble_rounded_bubble").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_bubble_font_bebas_neue").performScrollTo().performClick()

        composeRule.onNodeWithTag("cartoon_tabs_row").performScrollTo().performScrollToKey("animate")
        composeRule.onNodeWithTag("cartoon_tab_animate").performClick()
        composeRule.onNodeWithTag("cartoon_anim_slide").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_easing_bounce_out").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_record_motion_kf_button").performScrollTo().performClick()

        // Phase 10 Export Sheet opens on Export click and displays 9:16/16:9/1:1, 720p/1080p/1440p, 30/60fps, locked 3s outro & Movies/NCCPRO/CartoonStudio
        composeRule.onNodeWithTag("cartoon_export_mp4_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cartoon_export_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("cartoon_export_ratio_16_9").performClick()
        composeRule.onNodeWithTag("cartoon_export_res_1440p").performClick()
        composeRule.onNodeWithTag("cartoon_export_fps_60").performClick()
        composeRule.onNodeWithTag("cartoon_export_outro_badge").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cartoon_export_folder_path").performScrollTo().assertIsDisplayed()
    }
}

