package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.media3.common.util.UnstableApi
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.cartoon.AudioLipSyncEvaluator
import com.example.cartoon.CartoonActorCategory
import com.example.cartoon.CartoonActorKind
import com.example.cartoon.CartoonAnimationType
import com.example.cartoon.CartoonBackgroundStyle
import com.example.cartoon.CartoonEditorViewModel
import com.example.cartoon.CartoonExportConfig
import com.example.cartoon.CartoonExporter
import com.example.cartoon.CartoonLayerSpec
import com.example.cartoon.CartoonLayerType
import com.example.cartoon.CartoonReadyMadeActor
import com.example.cartoon.CartoonRenderer
import com.example.cartoon.CartoonStudioScreen
import com.example.core.ExportResolution
import com.example.data.local.NccProDatabase
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.MediaType
import com.example.data.model.ProjectType
import com.example.data.model.TrackType
import com.example.data.repository.ProjectRepository
import com.example.media.ImportedMediaAsset
import com.example.media.MediaImportManager
import com.example.media.audio.SoundEffectSynthesizer
import com.example.media.export.OutroConfig
import com.example.ui.theme.NccProTheme
import kotlinx.coroutines.delay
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@androidx.annotation.OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReadyMadeCartoonStoryStudioTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: NccProDatabase
    private lateinit var repository: ProjectRepository
    private lateinit var importManager: MediaImportManager
    private var projectId: Long = 0L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, NccProDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ProjectRepository(
            projectDao = db.projectDao(),
            exportRecordDao = db.exportRecordDao(),
            mediaClipDao = db.mediaClipDao(),
            timelineTrackItemDao = db.timelineTrackItemDao(),
        )
        importManager = MediaImportManager(context)
        projectId = runBlocking {
            repository.createProject(
                title = "Ready Made Cartoon Story",
                projectType = ProjectType.VIDEO,
                aspectRatio = AspectRatioPreset.RATIO_16_9,
                targetFps = 30,
                targetResolution = "1080p",
            )
        }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun all23ReadyMadeActorsAndNewBackgroundsRenderCrispPixelsAndRoundTripJson() {
        assertEquals(12, CartoonReadyMadeActor.byCategory(CartoonActorCategory.PEOPLE).size)
        assertEquals(5, CartoonReadyMadeActor.byCategory(CartoonActorCategory.ANIMALS).size)
        assertEquals(6, CartoonReadyMadeActor.byCategory(CartoonActorCategory.VEHICLES).size)

        val actionsToVerify = listOf(
            CartoonAnimationType.IDLE_BREATHING,
            CartoonAnimationType.WALK_SLIDE,
            CartoonAnimationType.RUN,
            CartoonAnimationType.PACE_ROAM,
            CartoonAnimationType.SIT,
            CartoonAnimationType.SLEEP,
            CartoonAnimationType.TALK_MOUTH_FLAP,
            CartoonAnimationType.LAUGH_HAPPY,
            CartoonAnimationType.CRY_SAD,
        )

        CartoonReadyMadeActor.entries.forEach { actor ->
            val spec = actor.toLayerSpec(
                sceneId = "scene_1",
                startMs = 0L,
                durationMs = 8_000L,
                posX = 0.50f,
                zOrder = 2,
            ).copy(assignedAudioTrackId = 42L)

            val roundTripped = CartoonLayerSpec.fromJsonString(spec.toJsonString())
            assertNotNull("Failed JSON round-trip for ${actor.id}", roundTripped)
            assertEquals(actor.actorKind, roundTripped!!.actorKind)
            assertEquals(actor.personRole, roundTripped.personRole)
            assertEquals(42L, roundTripped.assignedAudioTrackId)

            actionsToVerify.forEach { action ->
                val bmp = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                canvas.drawColor(Color.TRANSPARENT)
                CartoonRenderer.drawCartoonLayer(
                    canvas = canvas,
                    width = 240f,
                    height = 240f,
                    spec = spec.copy(animationType = action),
                    globalTimeMs = 950L,
                )
                var paintedPixels = 0
                for (y in 0 until 240 step 4) {
                    for (x in 0 until 240 step 4) {
                        if (Color.alpha(bmp.getPixel(x, y)) > 20) paintedPixels++
                    }
                }
                bmp.recycle()
                assertTrue(
                    "Actor ${actor.id} in action ${action.id} rendered too few pixels ($paintedPixels)",
                    paintedPixels > 30,
                )
            }
        }

        // Verify all new illustrated scenes render multi-color vector backgrounds
        listOf(
            CartoonBackgroundStyle.DUKAAN_SHOP,
            CartoonBackgroundStyle.FOREST_JUNGLE,
            CartoonBackgroundStyle.MARKET_BAZAAR,
            CartoonBackgroundStyle.NIGHT_ROOFTOP,
        ).forEach { bg ->
            val bmp = Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            CartoonRenderer.drawSceneBackground(canvas, 320f, 180f, bg, timeMs = 1_500L)
            val uniqueColors = HashSet<Int>()
            for (y in 0 until 180 step 6) {
                for (x in 0 until 320 step 6) {
                    uniqueColors.add(bmp.getPixel(x, y))
                }
            }
            bmp.recycle()
            assertTrue("Background ${bg.id} should have rich illustrated palette", uniqueColors.size > 12)
        }
    }

    @Test
    fun targetedAudioLipSyncAssignmentDrivesOnlyAssignedSpeaker() {
        val voiceA = TimelineTrackItemEntity(
            id = 101L,
            projectId = projectId,
            trackType = TrackType.AUDIO.id,
            label = "Man Voice",
            content = "file:///voice_a.wav",
            startMs = 0L,
            durationMs = 3_000L,
            volume = 1.0f,
            audioCategory = "voice",
            waveformPeaks = "0.85,0.92,0.78,0.88,0.95",
        )
        val voiceB = TimelineTrackItemEntity(
            id = 202L,
            projectId = projectId,
            trackType = TrackType.AUDIO.id,
            label = "Woman Voice",
            content = "file:///voice_b.wav",
            startMs = 4_000L,
            durationMs = 3_000L,
            volume = 1.0f,
            audioCategory = "voice",
            waveformPeaks = "0.90,0.84,0.96,0.88,0.82",
        )
        val allAudio = listOf(voiceA, voiceB)

        // At t = 1200ms: Voice A is speaking, Voice B is silent
        val manAt1200 = AudioLipSyncEvaluator.evaluateLipSyncState(
            globalTimeMs = 1_200L,
            audioItems = allAudio,
            lipSyncEnabled = true,
            talkingEnabled = true,
            assignedAudioTrackId = 101L,
        )
        val womanAt1200 = AudioLipSyncEvaluator.evaluateLipSyncState(
            globalTimeMs = 1_200L,
            audioItems = allAudio,
            lipSyncEnabled = true,
            talkingEnabled = true,
            assignedAudioTrackId = 202L,
        )
        assertTrue("Assigned Man should be talking at 1200ms", manAt1200.isTalkingActive)
        assertFalse("Assigned Woman should stay closed while Man speaks", womanAt1200.isTalkingActive)

        // At t = 5200ms: Voice B is speaking, Voice A is silent
        val manAt5200 = AudioLipSyncEvaluator.evaluateLipSyncState(
            globalTimeMs = 5_200L,
            audioItems = allAudio,
            lipSyncEnabled = true,
            talkingEnabled = true,
            assignedAudioTrackId = 101L,
        )
        val womanAt5200 = AudioLipSyncEvaluator.evaluateLipSyncState(
            globalTimeMs = 5_200L,
            audioItems = allAudio,
            lipSyncEnabled = true,
            talkingEnabled = true,
            assignedAudioTrackId = 202L,
        )
        assertFalse("Assigned Man should stop talking at 5200ms", manAt5200.isTalkingActive)
        assertTrue("Assigned Woman should be talking at 5200ms", womanAt5200.isTalkingActive)
    }

    @Test
    fun viewModelMultiActorSceneSplitDuplicateDeleteAndLocked3sOutroExport() = runBlocking {
        val vm = CartoonEditorViewModel(projectId, repository, importManager, context)
        repeat(20) {
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            if (vm.uiState.value.project != null) return@repeat
            delay(20L)
        }

        // Add multiple people, animals, and vehicles into the same scene
        vm.addReadyMadeActor(CartoonReadyMadeActor.MAN)
        vm.addReadyMadeActor(CartoonReadyMadeActor.WOMAN)
        vm.addReadyMadeActor(CartoonReadyMadeActor.HORSE)
        vm.addReadyMadeActor(CartoonReadyMadeActor.DOG)
        vm.addReadyMadeActor(CartoonReadyMadeActor.CAR)

        val sceneActors = vm.uiState.value.layers.filter { it.layerType == CartoonLayerType.CHARACTER }
        assertTrue(sceneActors.any { it.actorKind == CartoonActorKind.HORSE })
        assertTrue(sceneActors.any { it.actorKind == CartoonActorKind.DOG })
        assertTrue(sceneActors.any { it.actorKind == CartoonActorKind.CAR })

        // Test Quick Action (RUN) and Split at playhead
        val carLayer = sceneActors.first { it.actorKind == CartoonActorKind.CAR }
        vm.selectLayer(carLayer.layerId)
        vm.applyQuickAction(CartoonAnimationType.RUN)
        assertEquals(CartoonAnimationType.RUN, vm.uiState.value.selectedLayer?.animationType)

        val countBeforeSplit = vm.uiState.value.layers.size
        vm.seekTo(4_000L)
        vm.splitSelectedLayerAtPlayhead()
        assertEquals(countBeforeSplit + 1, vm.uiState.value.layers.size)

        // Undo restores pre-split clip count, Redo reapplies split
        vm.undo()
        assertEquals(countBeforeSplit, vm.uiState.value.layers.size)
        vm.redo()
        assertEquals(countBeforeSplit + 1, vm.uiState.value.layers.size)

        // Add SFX audio clip and assign it to the Dog for lip-sync
        vm.addStudioSfx(SoundEffectSynthesizer.catalog.first())
        repeat(20) {
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            if (vm.uiState.value.audioTrackItems.isNotEmpty()) return@repeat
            delay(30L)
        }
        assertTrue("SFX audio track should be added", vm.uiState.value.audioTrackItems.isNotEmpty())
        val audioId = vm.uiState.value.audioTrackItems.first().id
        val dogLayer = vm.uiState.value.layers.first { it.actorKind == CartoonActorKind.DOG }
        vm.assignAudioToLayer(dogLayer.layerId, audioId)
        assertEquals(audioId, vm.uiState.value.layers.first { it.layerId == dogLayer.layerId }.assignedAudioTrackId)

        // Clear audio assignment cleanly
        vm.assignAudioToLayer(dogLayer.layerId, null)
        assertNull(vm.uiState.value.layers.first { it.layerId == dogLayer.layerId }.assignedAudioTrackId)

        // Delete selected layer cleanly
        val idToDelete = vm.uiState.value.selectedLayerId!!
        val countBeforeDelete = vm.uiState.value.layers.size
        vm.deleteLayer(idToDelete)
        assertEquals(countBeforeDelete - 1, vm.uiState.value.layers.size)

        // Save Forest background + multi-actor scene and verify locked 3s NCC PRO · ARIF SKP outro
        val bgFile = CartoonRenderer.renderBackgroundBitmapToFile(
            context = context,
            projectId = projectId,
            style = CartoonBackgroundStyle.FOREST_JUNGLE,
            width = 960,
            height = 540,
        )
        val bgAsset = ImportedMediaAsset(
            uri = Uri.fromFile(bgFile).toString(),
            displayName = "Cartoon · Forest / Jungle",
            mediaType = MediaType.PHOTO,
            durationMs = 8_000L,
            width = 960,
            height = 540,
            rotationDegrees = 0,
            fileSizeBytes = bgFile.length(),
            hasAudio = false,
        )
        repository.saveCartoonSceneToTimeline(projectId, bgAsset, false, vm.uiState.value.layers)

        val exportConfig = CartoonExportConfig(
            aspectRatio = AspectRatioPreset.RATIO_16_9,
            resolution = ExportResolution.FHD_1080P,
            fps = 30,
            outroConfig = OutroConfig(enabled = false, durationSeconds = 1),
        )
        assertEquals(3, exportConfig.outroDurationSeconds)
        assertTrue(exportConfig.enforcedOutro.enabled)
        assertEquals(OutroConfig.MANDATORY_DURATION_MS, exportConfig.enforcedOutro.durationMs)
        assertEquals("NCC PRO", exportConfig.enforcedOutro.resolvedPrimaryText)
        assertEquals("ARIF SKP", exportConfig.enforcedOutro.resolvedSubtitleText)
        assertEquals("Movies/NCCPRO/CartoonStudio", exportConfig.targetDisplayPath)

        val exporter = CartoonExporter(context, repository)
        val composition = exporter.buildVerificationComposition(
            clips = repository.getClipsSnapshot(projectId),
            trackItems = repository.getTrackItemsSnapshot(projectId),
            config = exportConfig,
        )
        val seq = composition.sequences.first().editedMediaItems
        assertEquals("Scene background clip + locked 3s outro", 2, seq.size)
        assertEquals(3_000_000L, seq.last().durationUs)
        assertFalse(composition.effects.videoEffects.isEmpty())
    }

    @Test
    fun readyMadeLibraryQuickActionsAndSplitWorkInComposeUi() {
        val vm = CartoonEditorViewModel(projectId, repository, importManager, context)
        runBlocking {
            repeat(20) {
                Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                if (vm.uiState.value.project != null) return@repeat
                delay(20L)
            }
        }

        composeRule.setContent {
            NccProTheme {
                CartoonStudioScreen(
                    projectId = projectId,
                    projectRepository = repository,
                    mediaImportManager = importManager,
                    onNavigateBack = {},
                    onOpenWorkspace = {},
                    onOpenExport = {},
                    viewModel = vm,
                )
            }
        }
        composeRule.waitForIdle()

        // Switch Ready-Made Library to Animals and 1-tap add Horse
        composeRule.onNodeWithTag("cartoon_library_categories_row").performScrollTo()
        composeRule.onNodeWithTag("cartoon_library_cat_animals").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cartoon_ready_actor_row").performScrollTo()
        composeRule.onNodeWithTag("cartoon_ready_actor_horse").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(CartoonActorKind.HORSE, vm.uiState.value.selectedCharacter?.actorKind)

        // Switch Ready-Made Library to Vehicles and 1-tap add Car
        composeRule.onNodeWithTag("cartoon_library_categories_row").performScrollTo()
        composeRule.onNodeWithTag("cartoon_library_cat_vehicles").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cartoon_ready_actor_row").performScrollTo()
        composeRule.onNodeWithTag("cartoon_ready_actor_car").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(CartoonActorKind.CAR, vm.uiState.value.selectedCharacter?.actorKind)

        // Tap Quick Action RUN on selected Car
        composeRule.onNodeWithTag("cartoon_quick_action_bar").performScrollTo()
        composeRule.onNodeWithTag("cartoon_quick_action_run").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(CartoonAnimationType.RUN, vm.uiState.value.selectedLayer?.animationType)

        // Tap Timeline Split button
        val countBeforeSplit = vm.uiState.value.layers.size
        composeRule.onNodeWithTag("cartoon_timeline_actions_row").performScrollTo()
        composeRule.onNodeWithTag("cartoon_tl_split").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(countBeforeSplit + 1, vm.uiState.value.layers.size)

        // Tap Timeline Delete button
        composeRule.onNodeWithTag("cartoon_timeline_actions_row").performScrollTo()
        composeRule.onNodeWithTag("cartoon_tl_delete").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(countBeforeSplit, vm.uiState.value.layers.size)

        // Quick action bar & canvas are displayed
        composeRule.onNodeWithTag("cartoon_interactive_canvas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cartoon_quick_action_bar").performScrollTo().assertIsDisplayed()
    }
}
