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
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextReplacement
import androidx.media3.common.util.UnstableApi
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.cartoon.AudioLipSyncEvaluator
import com.example.cartoon.CartoonActorKind
import com.example.cartoon.CartoonAnimationEngine
import com.example.cartoon.CartoonAnimationType
import com.example.cartoon.CartoonBackgroundStyle
import com.example.cartoon.CartoonEditorViewModel
import com.example.cartoon.CartoonExportConfig
import com.example.cartoon.CartoonExporter
import com.example.cartoon.CartoonLayerSpec
import com.example.cartoon.CartoonLayerType
import com.example.cartoon.CartoonPropType
import com.example.cartoon.CartoonReadyMadeActor
import com.example.cartoon.CartoonRenderer
import com.example.cartoon.CartoonSeatRole
import com.example.cartoon.CartoonStudioScreen
import com.example.cartoon.CartoonVoiceProfile
import com.example.cartoon.CartoonVoiceSynthesizer
import com.example.core.ExportResolution
import com.example.data.local.NccProDatabase
import com.example.data.model.AspectRatioPreset
import com.example.data.model.MediaType
import com.example.data.model.ProjectType
import com.example.data.repository.ProjectRepository
import com.example.media.ImportedMediaAsset
import com.example.media.MediaImportManager
import com.example.media.export.OutroConfig
import com.example.ui.theme.NccProTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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
class CartoonActionsVehiclesVoiceTest {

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
                title = "Actions Vehicles & MultiVoice Test",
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
    fun paceRoamAutoFlipsAndAllEmotionsAndPropsRenderDistinctly() {
        val paceSpec = CartoonReadyMadeActor.MAN.toLayerSpec(
            sceneId = "s1",
            startMs = 0L,
            durationMs = 8_000L,
            posX = 0.50f,
            zOrder = 1,
        ).copy(animationType = CartoonAnimationType.PACE_ROAM)

        // Check sweeping left->right vs right->left across 5.6s cycle
        val evalGoingRight = CartoonAnimationEngine.evaluateLayerAt(paceSpec, 700L)
        val evalGoingLeft = CartoonAnimationEngine.evaluateLayerAt(paceSpec, 2_200L)
        assertFalse("PACE_ROAM going right should not auto-flip", evalGoingRight.autoFlipHorizontal)
        assertTrue("PACE_ROAM returning left should auto-flip", evalGoingLeft.autoFlipHorizontal)
        assertNotEquals(evalGoingRight.posX, evalGoingLeft.posX, 0.05f)

        // Verify SLEEP, LAUGH_HAPPY, CRY_SAD evaluate states & render non-blank pixels
        listOf(
            CartoonAnimationType.SLEEP,
            CartoonAnimationType.LAUGH_HAPPY,
            CartoonAnimationType.CRY_SAD,
        ).forEach { action ->
            val eval = CartoonAnimationEngine.evaluateLayerAt(paceSpec.copy(animationType = action), 1_000L)
            when (action) {
                CartoonAnimationType.SLEEP -> assertTrue(eval.isSleeping)
                CartoonAnimationType.LAUGH_HAPPY -> assertTrue(eval.isLaughing)
                CartoonAnimationType.CRY_SAD -> assertTrue(eval.isCrying)
                else -> Unit
            }
            val bmp = Bitmap.createBitmap(260, 260, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            CartoonRenderer.drawCartoonLayer(canvas, 260f, 260f, paceSpec.copy(animationType = action), 1_000L)
            var opaque = 0
            for (y in 0 until 260 step 4) {
                for (x in 0 until 260 step 4) {
                    if (Color.alpha(bmp.getPixel(x, y)) > 25) opaque++
                }
            }
            bmp.recycle()
            assertTrue("Action ${action.label} must draw solid pixels", opaque > 40)
        }

        // Verify new props: PHONE, LAPTOP, DUKAAN_SHOP, CHAIR, TREE
        listOf(
            CartoonPropType.PHONE,
            CartoonPropType.LAPTOP,
            CartoonPropType.DUKAAN_SHOP,
            CartoonPropType.CHAIR,
            CartoonPropType.TREE,
        ).forEach { prop ->
            val propSpec = CartoonLayerSpec(
                layerId = "prop_${prop.id}",
                layerType = CartoonLayerType.PROP,
                posX = 0.5f,
                posY = 0.5f,
                scale = 1.1f,
                propType = prop,
                propAccentArgb = prop.defaultAccentArgb,
            )
            val bmp = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            CartoonRenderer.drawCartoonLayer(canvas, 240f, 240f, propSpec, 900L)
            var opaque = 0
            for (y in 0 until 240 step 4) {
                for (x in 0 until 240 step 4) {
                    if (Color.alpha(bmp.getPixel(x, y)) > 25) opaque++
                }
            }
            bmp.recycle()
            assertTrue("Prop ${prop.label} should draw solid pixels", opaque > 45)
        }
    }

    @Test
    fun vehicleDriverPassengerSeatingTracksMovingCartAndUnlinksOnDelete() = runBlocking {
        val vm = CartoonEditorViewModel(projectId, repository, importManager, context)
        repeat(20) {
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            if (vm.uiState.value.project != null) return@repeat
            delay(20L)
        }

        // Add Bullock Cart + Driver + Passenger
        vm.addReadyMadeActor(CartoonReadyMadeActor.BULLOCK_CART)
        val cart = vm.uiState.value.layers.first { it.actorKind == CartoonActorKind.BULLOCK_CART }
        vm.addReadyMadeActor(CartoonReadyMadeActor.DRIVER)
        val driver = vm.uiState.value.layers.first { it.label == "Driver" }
        vm.addReadyMadeActor(CartoonReadyMadeActor.WOMAN)
        val woman = vm.uiState.value.layers.first { it.label == "Woman" }

        // Board driver & passenger onto moving Bullock Cart
        vm.boardVehicle(driver.layerId, cart.layerId, CartoonSeatRole.DRIVER)
        vm.boardVehicle(woman.layerId, cart.layerId, CartoonSeatRole.PASSENGER_1)

        val layersAfterBoard = vm.uiState.value.layers
        val seatedDriver = layersAfterBoard.first { it.layerId == driver.layerId }
        val seatedPass = layersAfterBoard.first { it.layerId == woman.layerId }
        assertEquals(cart.layerId, seatedDriver.attachedVehicleId)
        assertEquals(CartoonSeatRole.DRIVER, seatedDriver.seatRole)
        assertEquals(CartoonSeatRole.PASSENGER_1, seatedPass.seatRole)

        // JSON round-trip preserves seating link
        val reparsed = CartoonLayerSpec.fromJsonString(seatedDriver.toJsonString())
        assertEquals(cart.layerId, reparsed?.attachedVehicleId)
        assertEquals(CartoonSeatRole.DRIVER, reparsed?.seatRole)

        // Hierarchical transform moves seated riders alongside the cart across time
        val cartAtT1 = CartoonAnimationEngine.evaluateLayerWithHierarchy(cart, layersAfterBoard, 500L, 640f, 360f)
        val cartAtT2 = CartoonAnimationEngine.evaluateLayerWithHierarchy(cart, layersAfterBoard, 2_500L, 640f, 360f)
        val driverAtT1 = CartoonAnimationEngine.evaluateLayerWithHierarchy(seatedDriver, layersAfterBoard, 500L, 640f, 360f)
        val driverAtT2 = CartoonAnimationEngine.evaluateLayerWithHierarchy(seatedDriver, layersAfterBoard, 2_500L, 640f, 360f)
        assertEquals(cartAtT2.posX - cartAtT1.posX, driverAtT2.posX - driverAtT1.posX, 0.01f)
        assertTrue(driverAtT1.isSeated)

        // Full scene frame renders Bullock Cart + Riders without error
        val bmp = Bitmap.createBitmap(480, 270, Bitmap.Config.ARGB_8888)
        CartoonRenderer.drawCartoonFrame(
            canvas = Canvas(bmp),
            width = 480f,
            height = 270f,
            backgroundStyle = CartoonBackgroundStyle.DUKAAN_SHOP,
            layers = layersAfterBoard,
            globalTimeMs = 1_200L,
            context = context,
        )
        assertNotEquals(0, bmp.getPixel(240, 180))
        bmp.recycle()

        // Exit seat removes vehicle attachment cleanly
        vm.exitVehicle(woman.layerId)
        assertNull(vm.uiState.value.layers.first { it.layerId == woman.layerId }.attachedVehicleId)
        assertEquals(CartoonSeatRole.NONE, vm.uiState.value.layers.first { it.layerId == woman.layerId }.seatRole)

        // Deleting vehicle unlinks remaining driver cleanly and Undo restores both
        vm.deleteLayer(cart.layerId)
        assertFalse(vm.uiState.value.layers.any { it.layerId == cart.layerId })
        assertNull(vm.uiState.value.layers.first { it.layerId == driver.layerId }.attachedVehicleId)

        vm.undo()
        assertTrue(vm.uiState.value.layers.any { it.layerId == cart.layerId })
        assertEquals(cart.layerId, vm.uiState.value.layers.first { it.layerId == driver.layerId }.attachedVehicleId)
    }

    @Test
    fun multiVoiceTextToAudioSynthesizesRealWavsSyncsLipSyncAndExportsWith3sOutro() = runBlocking {
        // 1. Direct synthesis across all 4 voice profiles
        CartoonVoiceProfile.entries.forEach { profile ->
            val result = CartoonVoiceSynthesizer.synthesizeTextToProjectAudio(
                context = context,
                projectId = projectId,
                text = "Namaste! Aaj dukaan par nayi gadi aayi hai.",
                voice = profile,
                pitch = 1.05f,
                speed = 1.0f,
            )
            assertTrue("WAV file should exist for ${profile.id}", result.file.exists() && result.file.length() > 1_000L)
            assertTrue("Duration must be valid", result.durationMs >= 1_400L)
            assertTrue("Peaks must be populated for lip-sync", result.waveformPeaks.any { it > 0.25f })
        }

        // 2. ViewModel generates TTS audio, links speaker for lip-sync, and preserves 3s locked outro on export
        val vm = CartoonEditorViewModel(projectId, repository, importManager, context)
        repeat(20) {
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            if (vm.uiState.value.project != null) return@repeat
            delay(20L)
        }
        vm.addReadyMadeActor(CartoonReadyMadeActor.SHOPKEEPER)
        val shopkeeper = vm.uiState.value.layers.first { it.label == "Shopkeeper" }

        vm.generateTextToAudio(
            text = "Aaiye grahak ji, taaza saman taiyar hai!",
            voice = CartoonVoiceProfile.ELDERLY,
            pitch = 0.92f,
            speed = 1.0f,
            targetCharacterId = shopkeeper.layerId,
        )
        repeat(30) {
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            if (vm.uiState.value.audioTrackItems.isNotEmpty()) return@repeat
            delay(30L)
        }

        val audioItems = vm.uiState.value.audioTrackItems
        assertEquals(1, audioItems.size)
        val ttsItem = audioItems.first()
        assertEquals("voice", ttsItem.audioCategory)
        val updatedShopkeeper = vm.uiState.value.layers.first { it.layerId == shopkeeper.layerId }
        assertEquals(ttsItem.id, updatedShopkeeper.assignedAudioTrackId)
        assertTrue(updatedShopkeeper.talkingEnabled)

        val lipSync = AudioLipSyncEvaluator.evaluateLipSyncState(
            globalTimeMs = 650L,
            audioItems = audioItems,
            lipSyncEnabled = true,
            talkingEnabled = true,
            assignedAudioTrackId = ttsItem.id,
        )
        assertTrue("Generated TTS audio must drive talking lip-sync", lipSync.isTalkingActive)

        // Verify mandatory locked 3-second NCC PRO · ARIF SKP outro
        val bgFile = CartoonRenderer.renderBackgroundBitmapToFile(context, projectId, CartoonBackgroundStyle.DUKAAN_SHOP, 960, 540)
        val bgAsset = ImportedMediaAsset(
            uri = Uri.fromFile(bgFile).toString(),
            displayName = "Cartoon · Dukaan / Shop",
            mediaType = MediaType.PHOTO,
            durationMs = 8_000L,
            width = 960,
            height = 540,
            rotationDegrees = 0,
            fileSizeBytes = bgFile.length(),
            hasAudio = false,
        )
        repository.saveCartoonSceneToTimeline(projectId, bgAsset, false, vm.uiState.value.layers)

        val exporter = CartoonExporter(context, repository)
        val exportConfig = CartoonExportConfig(
            aspectRatio = AspectRatioPreset.RATIO_16_9,
            resolution = ExportResolution.FHD_1080P,
            fps = 30,
            outroConfig = OutroConfig(enabled = false, durationSeconds = 1),
        )
        val composition = exporter.buildVerificationComposition(
            clips = repository.getClipsSnapshot(projectId),
            trackItems = repository.getTrackItemsSnapshot(projectId),
            config = exportConfig,
        )
        assertEquals(3_000_000L, composition.sequences.first().editedMediaItems.last().durationUs)
        assertEquals("NCC PRO", exportConfig.enforcedOutro.resolvedPrimaryText)
        assertEquals("ARIF SKP", exportConfig.enforcedOutro.resolvedSubtitleText)
    }

    @Test
    fun composeUiSupportsBullockCartDriverSeatingAndTextToAudioGeneration() {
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

        // Add Bullock Cart from Vehicles category and 1-tap board Driver + Passenger 1
        composeRule.onNodeWithTag("cartoon_library_categories_row").performScrollTo()
        composeRule.onNodeWithTag("cartoon_library_cat_vehicles").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cartoon_ready_actor_row").performScrollTo()
        composeRule.onNodeWithTag("cartoon_ready_actor_row").performScrollToKey("bullock_cart")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cartoon_ready_actor_bullock_cart").performClick()
        composeRule.waitForIdle()
        assertEquals(CartoonActorKind.BULLOCK_CART, vm.uiState.value.selectedCharacter?.actorKind)

        composeRule.onNodeWithTag("cartoon_quick_seat_bar").performScrollTo()
        composeRule.onNodeWithTag("cartoon_quick_board_driver").performClick()
        composeRule.waitForIdle()
        assertTrue(vm.uiState.value.layers.any { it.seatRole == CartoonSeatRole.DRIVER })

        // Switch to Audio tab & generate Female Text-to-Audio voiceover
        composeRule.onNodeWithTag("cartoon_tabs_row").performScrollTo()
        composeRule.onNodeWithTag("cartoon_tabs_row").performScrollToKey("audio")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cartoon_tab_audio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cartoon_tts_panel").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cartoon_tts_input").performScrollTo().performTextReplacement("Gaadi chali gaon ki or!")
        composeRule.onNodeWithTag("cartoon_tts_voice_female").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_tts_generate_button").performScrollTo().performClick()

        runBlocking {
            repeat(30) {
                Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                if (vm.uiState.value.audioTrackItems.isNotEmpty()) return@repeat
                delay(30L)
            }
        }
        composeRule.waitForIdle()
        assertEquals(1, vm.uiState.value.audioTrackItems.size)
        assertTrue(vm.uiState.value.audioTrackItems.first().label.startsWith("Female:"))
    }

    @Test
    fun allAnimalsRenderNonEmptyAndDistinctIdleSitAndSleepPoses() {
        val animals = listOf(
            CartoonReadyMadeActor.HORSE,
            CartoonReadyMadeActor.DOG,
            CartoonReadyMadeActor.CAT,
            CartoonReadyMadeActor.COW,
            CartoonReadyMadeActor.BULL,
        )

        fun renderAnimalBitmap(actor: CartoonReadyMadeActor, action: CartoonAnimationType): Bitmap {
            val spec = actor.toLayerSpec(
                sceneId = "s1",
                startMs = 0L,
                durationMs = 6_000L,
                posX = 0.50f,
                posY = 0.56f,
                zOrder = 1,
            ).copy(animationType = action)
            val bmp = Bitmap.createBitmap(260, 260, Bitmap.Config.ARGB_8888)
            CartoonRenderer.drawCartoonLayer(Canvas(bmp), 260f, 260f, spec, 1_100L)
            return bmp
        }

        fun countOpaquePixels(bmp: Bitmap): Int {
            var count = 0
            for (y in 0 until bmp.height step 2) {
                for (x in 0 until bmp.width step 2) {
                    if (Color.alpha(bmp.getPixel(x, y)) > 25) count++
                }
            }
            return count
        }

        fun countDifferentPixels(a: Bitmap, b: Bitmap): Int {
            var diff = 0
            for (y in 0 until a.height step 2) {
                for (x in 0 until a.width step 2) {
                    if (a.getPixel(x, y) != b.getPixel(x, y)) diff++
                }
            }
            return diff
        }

        animals.forEach { animal ->
            val idleBmp = renderAnimalBitmap(animal, CartoonAnimationType.IDLE_BREATHING)
            val sitBmp = renderAnimalBitmap(animal, CartoonAnimationType.SIT)
            val sleepBmp = renderAnimalBitmap(animal, CartoonAnimationType.SLEEP)
            try {
                assertTrue("${animal.displayName} IDLE must draw pixels", countOpaquePixels(idleBmp) > 80)
                assertTrue("${animal.displayName} SIT must draw pixels", countOpaquePixels(sitBmp) > 80)
                assertTrue("${animal.displayName} SLEEP must draw pixels", countOpaquePixels(sleepBmp) > 80)

                val idleVsSit = countDifferentPixels(idleBmp, sitBmp)
                val sitVsSleep = countDifferentPixels(sitBmp, sleepBmp)
                val idleVsSleep = countDifferentPixels(idleBmp, sleepBmp)

                assertTrue("${animal.displayName} SIT must differ visually from IDLE (diff=$idleVsSit)", idleVsSit > 40)
                assertTrue("${animal.displayName} SLEEP must differ visually from SIT (diff=$sitVsSleep)", sitVsSleep > 40)
                assertTrue("${animal.displayName} SLEEP must differ visually from IDLE (diff=$idleVsSleep)", idleVsSleep > 40)
            } finally {
                idleBmp.recycle()
                sitBmp.recycle()
                sleepBmp.recycle()
            }
        }
    }

    @Test
    fun seatedRiderTalkPreservesSeatWhileLocomotionStepsOffVehicle() = runBlocking {
        val vm = CartoonEditorViewModel(projectId, repository, importManager, context)
        repeat(20) {
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            if (vm.uiState.value.project != null) return@repeat
            delay(20L)
        }

        vm.addReadyMadeActor(CartoonReadyMadeActor.CAR)
        val car = vm.uiState.value.layers.first { it.actorKind == CartoonActorKind.CAR }
        vm.addReadyMadeActor(CartoonReadyMadeActor.DRIVER)
        val driver = vm.uiState.value.layers.first { it.label == "Driver" }

        vm.boardVehicle(driver.layerId, car.layerId, CartoonSeatRole.DRIVER)
        vm.selectLayer(driver.layerId)

        // Talking keeps the rider seated in the vehicle
        vm.applyQuickAction(CartoonAnimationType.TALK_MOUTH_FLAP)
        val afterTalk = vm.uiState.value.layers.first { it.layerId == driver.layerId }
        assertEquals(car.layerId, afterTalk.attachedVehicleId)
        assertEquals(CartoonSeatRole.DRIVER, afterTalk.seatRole)
        assertEquals(CartoonAnimationType.TALK_MOUTH_FLAP, afterTalk.animationType)

        // Locomotion automatically steps the rider out of the vehicle
        vm.applyQuickAction(CartoonAnimationType.WALK_SLIDE)
        val afterWalk = vm.uiState.value.layers.first { it.layerId == driver.layerId }
        assertNull(afterWalk.attachedVehicleId)
        assertEquals(CartoonSeatRole.NONE, afterWalk.seatRole)
        assertEquals(CartoonAnimationType.WALK_SLIDE, afterWalk.animationType)
    }
}

