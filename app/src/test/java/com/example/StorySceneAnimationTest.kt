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
import androidx.media3.common.util.UnstableApi
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.cartoon.CartoonAnimationType
import com.example.cartoon.CartoonBackgroundStyle
import com.example.cartoon.CartoonEditorViewModel
import com.example.cartoon.CartoonExportConfig
import com.example.cartoon.CartoonExporter
import com.example.cartoon.CartoonLayerSpec
import com.example.cartoon.CartoonLayerType
import com.example.cartoon.CartoonPropType
import com.example.cartoon.CartoonRenderer
import com.example.cartoon.CartoonStoryTemplate
import com.example.cartoon.CartoonStudioScreen
import com.example.core.ExportResolution
import com.example.data.local.NccProDatabase
import com.example.data.model.AspectRatioPreset
import com.example.data.model.MediaType
import com.example.data.model.ProjectType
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
import org.junit.Assert.assertNotEquals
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
class StorySceneAnimationTest {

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
    fun deskMonitorStoryTemplateAndOverlayPropsRenderCrispNonBlankFrames() = runBlocking {
        val storyScene = CartoonStoryTemplate.DESK_ERROR_STORY.buildScene("story_desk_1")
        assertEquals(CartoonBackgroundStyle.OFFICE_DESK, storyScene.backgroundStyle)
        assertTrue(storyScene.layers.any { it.layerType == CartoonLayerType.CHARACTER && it.animationType == CartoonAnimationType.DESK_TYPING })
        assertTrue(storyScene.layers.any { it.propType == CartoonPropType.OFFICE_DESK })
        assertTrue(storyScene.layers.any { it.propType == CartoonPropType.COMPUTER_MONITOR })
        assertTrue(storyScene.layers.any { it.propType == CartoonPropType.FILE_WINDOW })
        assertTrue(storyScene.layers.any { it.propType == CartoonPropType.RED_X_MARK })

        // Render full composed desk + character + monitor + File Window + Red X frame at t=3.5s
        val bmp = Bitmap.createBitmap(540, 720, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        CartoonRenderer.drawCartoonFrame(
            canvas = canvas,
            width = 540f,
            height = 720f,
            backgroundStyle = storyScene.backgroundStyle,
            layers = storyScene.layers,
            globalTimeMs = 3_500L,
            context = context,
        )
        assertNotEquals("Composed story frame should draw pixels", 0, bmp.getPixel(270, 360))

        // Verify every new story overlay prop draws opaque pixels when centered
        CartoonPropType.storyOverlayProps.forEach { overlayProp ->
            bmp.eraseColor(Color.TRANSPARENT)
            val layer = CartoonLayerSpec(
                layerId = "overlay_${overlayProp.id}",
                layerType = CartoonLayerType.PROP,
                posX = 0.5f,
                posY = 0.5f,
                scale = 1.1f,
                propType = overlayProp,
                propAccentArgb = overlayProp.defaultAccentArgb,
            )
            CartoonRenderer.drawCartoonLayer(canvas, 540f, 720f, layer, globalTimeMs = 1_000L)
            assertTrue(
                "Overlay prop ${overlayProp.label} should draw visible pixels",
                Color.alpha(bmp.getPixel(270, 360)) > 100 || Color.alpha(bmp.getPixel(270, 330)) > 100,
            )
        }

        // Verify OFFICE_DESK background exports valid PNG
        val bgFile = CartoonRenderer.renderBackgroundBitmapToFile(
            context = context,
            projectId = 77L,
            style = CartoonBackgroundStyle.OFFICE_DESK,
            width = 540,
            height = 960,
        )
        assertTrue("Desk & PC background PNG should be written", bgFile.exists() && bgFile.length() > 1_000L)
        bmp.recycle()
    }

    @Test
    fun storyViewModelTemplateDeleteUndoAudioTrackAndLocked3sOutroExportWork() = runBlocking {
        val projectId = repository.createProject(
            title = "Desk Error Story",
            projectType = ProjectType.VIDEO,
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            targetFps = 30,
            targetResolution = "1080p",
        )

        val vm = CartoonEditorViewModel(
            projectId = projectId,
            projectRepository = repository,
            mediaImportManager = mediaImportManager,
            appContext = context,
        )

        // Apply Desk & PC Error story template
        vm.applyStoryTemplate(CartoonStoryTemplate.DESK_ERROR_STORY)
        val templateLayers = vm.uiState.value.layers
        assertEquals(6, templateLayers.size)
        assertEquals(CartoonBackgroundStyle.OFFICE_DESK, vm.uiState.value.activeScene.backgroundStyle)

        // Add an extra Check Badge overlay, then Delete it, then Undo to restore it
        vm.addStoryPropLayer(CartoonPropType.CHECK_MARK)
        assertEquals(7, vm.uiState.value.layers.size)
        val addedId = vm.uiState.value.selectedLayerId!!
        vm.deleteLayer(addedId)
        assertEquals(6, vm.uiState.value.layers.size)
        assertTrue(vm.uiState.value.canUndo)

        vm.undo()
        assertEquals(7, vm.uiState.value.layers.size)
        assertTrue(vm.uiState.value.canRedo)

        vm.redo()
        assertEquals(6, vm.uiState.value.layers.size)

        // Add synthesized SFX audio clip, toggle mute, and verify deletion removes it cleanly
        vm.addStudioSfx(SoundEffectSynthesizer.catalog.first())
        repeat(20) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            if (vm.uiState.value.audioTrackItems.isNotEmpty()) return@repeat
            delay(40L)
        }
        assertEquals(1, vm.uiState.value.audioTrackItems.size)
        val audioId = vm.uiState.value.audioTrackItems.first().id
        vm.toggleMuteAudioTrackItem(audioId)
        repeat(15) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            if (vm.uiState.value.audioTrackItems.firstOrNull()?.isMuted == true) return@repeat
            delay(30L)
        }
        assertTrue(vm.uiState.value.audioTrackItems.first().isMuted)
        vm.deleteAudioTrackItem(audioId)
        repeat(15) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            if (vm.uiState.value.audioTrackItems.isEmpty()) return@repeat
            delay(30L)
        }
        assertTrue(vm.uiState.value.audioTrackItems.isEmpty())

        // Save story scene + verify CartoonExporter MP4 composition enforces locked 3s NCC PRO · ARIF SKP outro
        val bgFile = CartoonRenderer.renderBackgroundBitmapToFile(
            context = context,
            projectId = projectId,
            style = CartoonBackgroundStyle.OFFICE_DESK,
            width = 540,
            height = 960,
        )
        val bgAsset = ImportedMediaAsset(
            uri = Uri.fromFile(bgFile).toString(),
            displayName = "Cartoon · Desk & PC",
            mediaType = MediaType.PHOTO,
            durationMs = 10_000L,
            width = 540,
            height = 960,
            rotationDegrees = 0,
            fileSizeBytes = bgFile.length(),
            hasAudio = false,
        )
        repository.saveCartoonSceneToTimeline(projectId, bgAsset, false, vm.uiState.value.layers)

        val exportCfg = CartoonExportConfig(
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            resolution = ExportResolution.FHD_1080P,
            fps = 30,
            outroConfig = OutroConfig(enabled = false, durationSeconds = 9),
        )
        assertTrue(exportCfg.enforcedOutro.enabled)
        assertEquals(3, exportCfg.outroDurationSeconds)
        assertEquals("NCC PRO", exportCfg.enforcedOutro.resolvedPrimaryText)
        assertEquals("ARIF SKP", exportCfg.enforcedOutro.resolvedSubtitleText)
        assertTrue(exportCfg.targetDisplayPath.startsWith("Movies/NCCPRO"))

        val exporter = CartoonExporter(context, repository)
        val composition = exporter.buildVerificationComposition(
            clips = repository.getClipsSnapshot(projectId),
            trackItems = repository.getTrackItemsSnapshot(projectId),
            config = exportCfg,
        )
        val seq = composition.sequences.first().editedMediaItems
        assertEquals("Background scene clip + locked 3s outro", 2, seq.size)
        assertEquals(3_000_000L, seq.last().durationUs)
        assertFalse(composition.effects.videoEffects.isEmpty())
    }

    @Test
    fun darkCapCutStoryStudioUiTemplatesOverlaysAudioAndDeleteWorkInteractively() {
        val projectId = runBlocking {
            repository.createProject(
                title = "Story UI Test",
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

        // Open Scene tab -> apply Desk & PC Error 1-tap Story Template
        composeRule.onNodeWithTag("cartoon_tabs_row").performScrollTo().performScrollToKey("scene")
        composeRule.onNodeWithTag("cartoon_tab_scene").performClick()
        composeRule.onNodeWithTag("cartoon_story_template_desk_error_story").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_bg_office_desk").performScrollTo().assertIsDisplayed()

        // Open Props tab -> add Red X Mark & File Window overlays, then delete selected prop
        composeRule.onNodeWithTag("cartoon_tabs_row").performScrollTo().performScrollToKey("props")
        composeRule.onNodeWithTag("cartoon_tab_props").performClick()
        composeRule.onNodeWithTag("cartoon_add_prop_file_window").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_add_prop_red_x_mark").performScrollTo().performClick()
        composeRule.onNodeWithTag("cartoon_delete_selected_prop_button").performScrollTo().performClick()

        // Open Audio tab -> verify Record Voice, Import Audio, and quick Story SFX controls
        composeRule.onNodeWithTag("cartoon_tabs_row").performScrollTo().performScrollToKey("audio")
        composeRule.onNodeWithTag("cartoon_tab_audio").performClick()
        composeRule.onNodeWithTag("cartoon_record_voice_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cartoon_import_audio_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cartoon_add_sfx_pop_click").performScrollTo().assertIsDisplayed()
    }
}
