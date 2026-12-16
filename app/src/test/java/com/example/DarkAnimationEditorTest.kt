package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MediaClipEntity
import com.example.data.local.NccProDatabase
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.DarkEditorTool
import com.example.data.model.EditorResolutionOption
import com.example.data.model.KeyframeEasing
import com.example.data.model.LayerKeyframeTrack
import com.example.data.model.MediaType
import com.example.data.model.ProjectType
import com.example.data.model.TrackType
import com.example.data.repository.ProjectRepository
import com.example.media.MediaImportManager
import com.example.media.PlaybackSnapshot
import com.example.media.export.ExportSettings
import com.example.media.export.OutroConfig
import com.example.ui.theme.NccProTheme
import com.example.ui.workspace.ProjectWorkspaceViewModel
import com.example.ui.workspace.TimelineEditState
import com.example.ui.workspace.TimelineSelection
import com.example.ui.workspace.components.DarkAnimationCollapsibleToolbar
import com.example.ui.workspace.components.MultiTrackTimelineSection
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DarkAnimationEditorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun bottomToolbarHasAllThirtyToolsInExactOrder() {
        val expectedOrder = listOf(
            "Split",
            "Speed",
            "Volume",
            "Animation",
            "Delete",
            "Crop",
            "Transition",
            "Smart Crop",
            "Mirror",
            "Collage",
            "Filter",
            "Adjust",
            "Copy",
            "Rotate",
            "Property",
            "Beauty",
            "Denoise",
            "VoiceShift",
            "Stabilize",
            "Video Effects",
            "Smart Cutout",
            "Beat Sync",
            "Opacity",
            "Freeze",
            "Mask",
            "Chroma",
            "Overlay",
            "Replace",
            "Reverse",
            "Order",
        )
        assertEquals(30, DarkEditorTool.entries.size)
        assertEquals(expectedOrder, DarkEditorTool.entries.map { it.label })
    }

    @Test
    fun collapsibleToolbarTogglesCollapseAndTriggersToolsAcrossAllThirtyItems() {
        var collapsed by mutableStateOf(false)
        val clickedTools = mutableListOf<DarkEditorTool>()
        var deleteKeyframeClicked = false

        composeRule.setContent {
            NccProTheme {
                DarkAnimationCollapsibleToolbar(
                    activeTool = DarkEditorTool.SPLIT,
                    isCollapsed = collapsed,
                    hasActiveSelection = true,
                    onToggleCollapse = { collapsed = !collapsed },
                    onSelectTool = { clickedTools += it },
                    onDeleteKeyframe = { deleteKeyframeClicked = true },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dark_animation_bottom_toolbar").assertIsDisplayed()
        composeRule.onNodeWithTag("dark_toolbar_collapse_btn").assertIsDisplayed()

        listOf(
            DarkEditorTool.SPLIT,
            DarkEditorTool.DELETE,
            DarkEditorTool.SMART_CROP,
            DarkEditorTool.VOICE_SHIFT,
            DarkEditorTool.BEAT_SYNC,
            DarkEditorTool.CHROMA,
            DarkEditorTool.ORDER,
        ).forEach { tool ->
            composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("dark_editor_tool_${tool.id}"))
            composeRule.onNodeWithTag("dark_editor_tool_${tool.id}").performClick()
            composeRule.waitForIdle()
        }

        // Collapse via `<` / `<<` button and verify collapsed quick strip
        composeRule.onNodeWithTag("dark_toolbar_collapse_btn").performClick()
        composeRule.waitForIdle()
        assertTrue("Collapse toggle should switch collapsed state to true", collapsed)
        composeRule.onNodeWithTag("dark_toolbar_collapsed_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("dark_collapsed_del_kf").performClick()
        composeRule.waitForIdle()
        assertTrue("Delete keyframe quick chip should trigger", deleteKeyframeClicked)

        assertEquals(
            listOf(
                DarkEditorTool.SPLIT,
                DarkEditorTool.DELETE,
                DarkEditorTool.SMART_CROP,
                DarkEditorTool.VOICE_SHIFT,
                DarkEditorTool.BEAT_SYNC,
                DarkEditorTool.CHROMA,
                DarkEditorTool.ORDER,
            ),
            clickedTools,
        )
    }

    @Test
    fun multiTrackTimelineDisplaysMuteCoverTrackIconsSixSecondOverlayTrimHandlesAndLockedOutro() {
        var subtitleClicked = false
        val mainClip = MediaClipEntity(
            id = 1L,
            projectId = 1L,
            uri = "file:///tmp/main.mp4",
            displayName = "Scene_01.mp4",
            mediaType = MediaType.VIDEO.id,
            durationMs = 8_000L,
            sourceDurationMs = 8_000L,
            trimEndMs = 8_000L,
            orderIndex = 0,
        )
        val overlayItem = TimelineTrackItemEntity(
            id = 42L,
            projectId = 1L,
            trackType = TrackType.OVERLAY.id,
            label = "Character Overlay",
            content = "file:///tmp/char.png",
            startMs = 500L,
            durationMs = 6_000L,
        )

        composeRule.setContent {
            NccProTheme {
                MultiTrackTimelineSection(
                    clips = listOf(mainClip),
                    trackItems = listOf(overlayItem),
                    playback = PlaybackSnapshot(positionMs = 1_500L, totalDurationMs = 8_000L),
                    timelineState = TimelineEditState(
                        selection = TimelineSelection.TrackItem(42L),
                        zoomDpPerSecond = 28f,
                    ),
                    onSeek = {},
                    onSelectMainClip = {},
                    onSelectTrackItem = {},
                    onMoveMainClip = { _, _ -> },
                    onTrimMainClip = { _, _, _ -> },
                    onMoveTrackItem = { _, _, _ -> },
                    onTrimTrackItem = { _, _, _ -> },
                    onOpenTransitionSheet = {},
                    onSplit = {},
                    onOpenTrimSheet = {},
                    onOpenCropSheet = {},
                    onOpenAdjustSheet = {},
                    onOpenTransformSheet = {},
                    onOpenSpeedSheet = {},
                    onToggleReverse = {},
                    onCaptureFreezeFrame = {},
                    onDuplicate = {},
                    onDelete = {},
                    onUndo = {},
                    onRedo = {},
                    onToggleMagnetic = {},
                    onZoomIn = {},
                    onZoomOut = {},
                    onPinchZoom = {},
                    onQuickAddMedia = {},
                    onAddOverlay = {},
                    onAddText = { subtitleClicked = true },
                    onAddSticker = {},
                    onAddAudio = {},
                    onOpenAudioMixSheet = {},
                    onOpenVoiceRecorder = {},
                    onOpenSoundEffects = {},
                    onExtractAudio = {},
                    onOpenCaptions = { subtitleClicked = true },
                    onEditSelectedLayer = {},
                    onOpenFiltersSheet = {},
                    onOpenEffectsSheet = {},
                    onOpenAiTools = {},
                    useCapCutReferenceHeader = true,
                    showLegacyActionBar = false,
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("timeline_mute_clip_audio_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("timeline_cover_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("timeline_track_icon_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("timeline_track_icon_audio").assertIsDisplayed()
        composeRule.onNodeWithTag("timeline_track_icon_subtitle").assertIsDisplayed()
        composeRule.onNodeWithTag("timeline_outro_3s_clip").assertIsDisplayed()
        composeRule.onNodeWithText("6.0S", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("track_trim_left_42", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("track_trim_right_42", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("timeline_add_subtitle_row").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertTrue("Clicking + Add Subtitle should invoke callback", subtitleClicked)
    }

    @Test
    fun completeDeleteSystemDeletesClipOverlayAudioSubtitleKeyframeAndProjectWithUndo() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val db = Room.inMemoryDatabaseBuilder(context, NccProDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = ProjectRepository(db.projectDao(), db.exportRecordDao(), db.mediaClipDao(), db.timelineTrackItemDao())
        val importManager = MediaImportManager(context)

        val vmStore = ViewModelStore()
        try {
            val projectId = repo.createProject(
                title = "Dark Delete System Test",
                projectType = ProjectType.VIDEO,
                aspectRatio = AspectRatioPreset.RATIO_16_9,
                targetFps = 30,
                targetResolution = EditorResolutionOption.FHD_1080.id,
            )

            val clipId = db.mediaClipDao().insertClip(
                MediaClipEntity(
                    projectId = projectId,
                    uri = "file:///tmp/hero.mp4",
                    displayName = "Hero.mp4",
                    mediaType = MediaType.VIDEO.id,
                    durationMs = 5_000L,
                    sourceDurationMs = 5_000L,
                    trimEndMs = 5_000L,
                    orderIndex = 0,
                ),
            )
            // Seed a keyframe on the main clip
            val kfTrack = LayerKeyframeTrack.EMPTY.upsertAt(
                timeOffsetMs = 1_000L,
                posX = 0.5f,
                posY = 0.5f,
                scale = 1.25f,
                rotationDeg = 0f,
                opacity = 1f,
                easing = KeyframeEasing.SMOOTH,
            )
            repo.updateClipKeyframes(projectId, clipId, kfTrack)

            repo.addTrackItem(projectId, TrackType.OVERLAY, "CharOverlay", "file:///tmp/ovl.png", 0L, 6_000L)
            repo.addAudioTrackItem(projectId, "BGM Track", "file:///tmp/bgm.mp3", 0L, 5_000L, "", "music")
            repo.addTrackItem(projectId, TrackType.TEXT, "Subtitle 1", "Hello NCC PRO", 200L, 3_000L)

            val vm = ViewModelProvider(
                vmStore,
                ProjectWorkspaceViewModel.Factory(context, projectId, repo, importManager),
            )[ProjectWorkspaceViewModel::class.java]
            suspend fun waitUntilCondition(label: String, check: suspend () -> Boolean) {
                val deadline = System.currentTimeMillis() + 5_000L
                while (System.currentTimeMillis() < deadline) {
                    ShadowLooper.idleMainLooper()
                    if (check()) return
                    delay(20)
                }
                ShadowLooper.idleMainLooper()
                assertTrue(label, check())
            }

            // 1. Delete Keyframe at Playhead -> verify removed -> Undo -> verify restored
            vm.deleteKeyframeAtPlayhead(
                activeClipId = clipId,
                selectedTrackItemId = null,
                playheadMs = 1_000L,
                activeClipOffsetMs = 1_000L,
            )
            waitUntilCondition("Keyframe should be deleted") {
                repo.getClipsSnapshot(projectId).firstOrNull()?.parsedKeyframes()?.isEmpty == true
            }
            vm.undo()
            waitUntilCondition("Undo should restore deleted keyframe and track items") {
                repo.getClipsSnapshot(projectId).firstOrNull()?.parsedKeyframes()?.isEmpty == false &&
                    repo.getTrackItemsSnapshot(projectId).size == 3
            }

            // 2. Delete Overlay Clip -> verify removed -> Undo -> verify restored
            val currentOverlayId = repo.getTrackItemsSnapshot(projectId).first { it.trackType == TrackType.OVERLAY.id }.id
            vm.selectTrackItem(currentOverlayId)
            vm.deleteSelectedOrActive()
            waitUntilCondition("Overlay should be removed") {
                repo.getTrackItemsSnapshot(projectId).none { it.trackType == TrackType.OVERLAY.id }
            }
            vm.undo()
            waitUntilCondition("Undo should restore overlay") {
                repo.getTrackItemsSnapshot(projectId).any { it.trackType == TrackType.OVERLAY.id }
            }

            // 3. Delete Audio Clip -> verify removed -> Undo -> verify restored
            val currentAudioId = repo.getTrackItemsSnapshot(projectId).first { it.trackType == TrackType.AUDIO.id }.id
            vm.selectTrackItem(currentAudioId)
            vm.deleteSelectedOrActive()
            waitUntilCondition("Audio track item should be removed") {
                repo.getTrackItemsSnapshot(projectId).none { it.trackType == TrackType.AUDIO.id }
            }
            vm.undo()
            waitUntilCondition("Undo should restore audio clip") {
                repo.getTrackItemsSnapshot(projectId).any { it.trackType == TrackType.AUDIO.id }
            }

            // 4. Delete Subtitle -> verify removed -> Undo -> verify restored
            val currentSubId = repo.getTrackItemsSnapshot(projectId).first { it.trackType == TrackType.TEXT.id }.id
            vm.selectTrackItem(currentSubId)
            vm.deleteSelectedOrActive()
            waitUntilCondition("Subtitle should be removed") {
                repo.getTrackItemsSnapshot(projectId).none { it.trackType == TrackType.TEXT.id }
            }
            vm.undo()
            waitUntilCondition("Undo should restore subtitle") {
                repo.getTrackItemsSnapshot(projectId).any { it.trackType == TrackType.TEXT.id }
            }

            // 5. Delete Main Video Clip -> verify removed -> Undo -> verify restored
            val currentClipId = repo.getClipsSnapshot(projectId).first().id
            vm.selectMainClip(currentClipId)
            vm.deleteSelectedOrActive()
            waitUntilCondition("Main clip should be removed") {
                repo.getClipsSnapshot(projectId).isEmpty()
            }
            vm.undo()
            waitUntilCondition("Undo should restore main clip") {
                repo.getClipsSnapshot(projectId).size == 1
            }

            // 6. Delete Project -> verify removed from Room DB
            var projectDeletedCallback = false
            vm.deleteCurrentProject { projectDeletedCallback = true }
            waitUntilCondition("Project should be deleted from DB") {
                projectDeletedCallback && db.projectDao().getProjectById(projectId) == null
            }
        } finally {
            vmStore.clear()
            ShadowLooper.idleMainLooper()
            db.close()
        }
    }

    @Test
    fun mandatoryThreeSecondBrandedOutroIsLockedForEveryExport() {
        val settings = ExportSettings()
        assertEquals(3, OutroConfig.MANDATORY_DURATION_SECONDS)
        assertEquals(3_000L, OutroConfig.MANDATORY_DURATION_MS)
        assertEquals("NCC PRO", OutroConfig.DEFAULT_PRIMARY_TEXT)
        assertEquals("ARIF SKP", OutroConfig.DEFAULT_SUBTITLE_TEXT)
        assertEquals(3_000L, settings.outroConfig.durationMs)
        assertEquals("NCC PRO", settings.outroConfig.primaryText)
        assertEquals("ARIF SKP", settings.outroConfig.subtitleText)
        assertNotNull(settings.resolution)
    }
}
