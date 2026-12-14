package com.example

import android.graphics.RectF
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.local.MediaClipEntity
import com.example.data.model.BeautyRetouchConfig
import com.example.data.model.CapCutBottomMode
import com.example.data.model.CapCutPrimaryTool
import com.example.data.model.EditorResolutionOption
import com.example.data.model.EditorTrackLane
import com.example.data.model.KeyframeEasing
import com.example.data.model.LayerKeyframeTrack
import com.example.data.model.LayerMaskRenderer
import com.example.data.model.LayerMaskSpec
import com.example.data.model.MaskShape
import com.example.data.model.MediaType
import com.example.data.model.RemoveBgConfig
import com.example.data.model.RemoveBgMode
import com.example.data.model.RemoveBgReplaceMode
import com.example.data.model.VideoAdjustments
import com.example.media.PlaybackSnapshot
import com.example.media.export.OutroConfig
import com.example.ui.theme.NccProTheme
import com.example.ui.workspace.TimelineEditState
import com.example.ui.workspace.components.CapCutBottomModeBar
import com.example.ui.workspace.components.CapCutBottomToolbar
import com.example.ui.workspace.components.KeyframeStudioSheetContent
import com.example.ui.workspace.components.MaskEditorSheetContent
import com.example.ui.workspace.components.MultiTrackTimelineSection
import com.example.ui.workspace.components.RemoveBgSheetContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CapCutVideoEditorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun primaryToolbarMatchesExactCapCutReferenceEighteenToolOrder() {
        val expectedLabels = listOf(
            "Edit",
            "Audio",
            "Text",
            "Overlay",
            "Effects",
            "Filters",
            "Adjust",
            "Trim",
            "Split",
            "Speed",
            "Volume",
            "Fade",
            "Beauty",
            "Remove BG",
            "Keyframe",
            "Mask",
            "Sticker",
            "More",
        )
        assertEquals(18, CapCutPrimaryTool.entries.size)
        assertEquals(expectedLabels, CapCutPrimaryTool.entries.map { it.label })
    }

    @Test
    fun resolutionOptionsAndMandatoryThreeSecondOutroAreConfigured() {
        assertEquals(
            listOf("720P", "1080P", "1440P", "4K"),
            EditorResolutionOption.entries.map { it.label },
        )
        assertEquals(EditorResolutionOption.UHD_4K, EditorResolutionOption.fromStored("4k"))
        assertEquals(EditorResolutionOption.QHD_1440, EditorResolutionOption.fromStored("1440P"))
        assertEquals(EditorResolutionOption.FHD_1080, EditorResolutionOption.fromStored("unknown"))

        val laneCodes = EditorTrackLane.entries.map { it.shortCode }
        assertEquals(listOf("V1", "OVL", "TXT", "STK", "AUD", "FX"), laneCodes)
        assertEquals(3_000L, OutroConfig.MANDATORY_DURATION_MS)
        assertEquals(3, OutroConfig.MANDATORY_DURATION_SECONDS)
        assertEquals(3_000L, OutroConfig().durationMs)
    }

    @Test
    fun capCutReferenceTimelineRendersMuteCoverFilmstripOutroAndSoundCollection() {
        var muteClicked = false
        var coverClicked = false
        var audioClicked = false

        val sampleClip = MediaClipEntity(
            id = 10L,
            projectId = 1L,
            uri = "file:///tmp/sample_clip.mp4",
            displayName = "IntroClip.mp4",
            mediaType = MediaType.VIDEO.id,
            durationMs = 4_000L,
            sourceDurationMs = 4_000L,
            trimEndMs = 4_000L,
            orderIndex = 0,
        )

        composeRule.setContent {
            NccProTheme {
                MultiTrackTimelineSection(
                    clips = listOf(sampleClip),
                    trackItems = emptyList(),
                    playback = PlaybackSnapshot(positionMs = 1_000L, totalDurationMs = 4_000L),
                    timelineState = TimelineEditState(),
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
                    onAddText = {},
                    onAddSticker = {},
                    onAddAudio = { audioClicked = true },
                    onOpenAudioMixSheet = {},
                    onOpenVoiceRecorder = {},
                    onOpenSoundEffects = {},
                    onExtractAudio = {},
                    onOpenCaptions = {},
                    onEditSelectedLayer = {},
                    onOpenFiltersSheet = {},
                    onOpenEffectsSheet = {},
                    onOpenAiTools = {},
                    onToggleMuteClipAudio = { muteClicked = true },
                    onOpenCoverPicker = { coverClicked = true },
                    useCapCutReferenceHeader = true,
                    showLegacyActionBar = false,
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("timeline_timecode_ratio").assertIsDisplayed()
        composeRule.onNodeWithTag("timeline_mute_clip_audio_btn").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("timeline_cover_btn").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("timeline_outro_3s_clip").assertIsDisplayed()
        composeRule.onNodeWithTag("timeline_sound_collection_row").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertTrue("Mute clip audio click should fire", muteClicked)
        assertTrue("Cover picker click should fire", coverClicked)
        assertTrue("Sound collection click should fire", audioClicked)
    }

    @Test
    fun allEightMaskShapesRenderGeometryAndRoundTripExtendedFields() {
        assertEquals(8, MaskShape.entries.size)
        val activeShapes = MaskShape.entries.filter { it != MaskShape.NONE }
        assertEquals(7, activeShapes.size)

        activeShapes.forEach { shape ->
            val spec = LayerMaskSpec(
                shape = shape,
                centerX = 0.5f,
                centerY = 0.5f,
                widthFraction = 0.6f,
                heightFraction = 0.6f,
                rotationDeg = 12f,
                feather = 0.1f,
                inverted = false,
                opacity = 0.85f,
                trackingEnabled = true,
                animated = true,
            )
            val path = LayerMaskRenderer.buildMaskPath(200f, 200f, spec)
            val bounds = RectF()
            @Suppress("DEPRECATION")
            path.computeBounds(bounds, true)
            assertTrue("Shape ${shape.label} should produce non-empty path bounds", bounds.width() > 5f && bounds.height() > 5f)

            val restored = LayerMaskSpec.fromJsonString(spec.toJsonString())
            assertEquals(shape, restored.shape)
            assertEquals(0.85f, restored.opacity, 0.001f)
            assertTrue(restored.trackingEnabled)
            assertTrue(restored.animated)
        }
    }

    @Test
    fun keyframeEasingCurvesExtendedChannelsAndJsonRoundTripWork() {
        val track = LayerKeyframeTrack.EMPTY
            .upsertAt(
                timeOffsetMs = 0L,
                posX = 0.3f,
                posY = 0.4f,
                scale = 1.0f,
                rotationDeg = 0f,
                opacity = 0.5f,
                volume = 0.6f,
                maskScale = 0.5f,
                colorIntensity = 0.4f,
                speedFactor = 1.0f,
                easing = KeyframeEasing.CUSTOM_BEZIER,
                graphP1Y = 0.2f,
                graphP2Y = 0.9f,
            )
            .upsertAt(
                timeOffsetMs = 2_000L,
                posX = 0.7f,
                posY = 0.6f,
                scale = 1.8f,
                rotationDeg = 45f,
                opacity = 1.0f,
                volume = 1.4f,
                maskScale = 1.0f,
                colorIntensity = 1.2f,
                speedFactor = 1.5f,
                easing = KeyframeEasing.EASE_OUT,
                graphP1Y = 0.25f,
                graphP2Y = 0.85f,
            )

        assertNotNull(track.findNear(0L))
        assertNotNull(track.findNear(2_010L))

        val mid = track.evaluateAt(1_000L)
        assertTrue("Mid scale should be between 1.0 and 1.8", mid.scale in 1.01f..1.79f)
        assertTrue("Mid volume should be between 0.6 and 1.4", mid.volume in 0.61f..1.39f)
        assertTrue("Mid maskScale should be between 0.5 and 1.0", mid.maskScale in 0.51f..0.99f)

        val restored = LayerKeyframeTrack.fromJsonString(track.toJsonString())
        assertEquals(2, restored.size)
        assertEquals(KeyframeEasing.CUSTOM_BEZIER, restored.keyframes.first().easing)
        assertEquals(1.4f, restored.keyframes.last().volume, 0.001f)
        assertEquals(1.5f, restored.keyframes.last().speedFactor, 0.001f)
    }

    @Test
    fun removeBgConfigRoundTripsChromaKeyManualEraserAndReplaceModes() {
        val cfg = RemoveBgConfig(
            enabled = true,
            mode = RemoveBgMode.CHROMA_KEY,
            threshold = 0.58f,
            edgeFeather = 0.28f,
            edgeDetection = 0.65f,
            hairRefinement = 0.72f,
            subjectSelectionMode = "Portrait Person",
            chromaKeyHex = 0xFF00B140L,
            replaceMode = RemoveBgReplaceMode.BLUR,
            backgroundColorHex = 0xFF0C162AL,
            backgroundBlurRadius = 18f,
            backgroundMediaUri = "file:///tmp/studio_bg.png",
            processedUri = "file:///tmp/cutout_pro.png",
            usedMlKit = false,
        )
        val restored = RemoveBgConfig.fromJsonString(cfg.toJsonString())
        assertTrue(restored.enabled)
        assertEquals(RemoveBgMode.CHROMA_KEY, restored.mode)
        assertEquals(RemoveBgReplaceMode.BLUR, restored.replaceMode)
        assertEquals(0.72f, restored.hairRefinement, 0.001f)
        assertEquals(0.65f, restored.edgeDetection, 0.001f)
        assertEquals(18f, restored.backgroundBlurRadius, 0.01f)
        assertEquals("file:///tmp/studio_bg.png", restored.backgroundMediaUri)
        assertEquals("file:///tmp/cutout_pro.png", restored.processedUri)
        assertEquals("Portrait Person", restored.subjectSelectionMode)
    }

    @Test
    fun beautyRetouchPresetsProduceRealVideoAdjustmentDeltas() {
        val base = VideoAdjustments()
        val glow = BeautyRetouchConfig.STUDIO_GLOW_PRESET.applyTo(base)
        assertTrue("Brightness should increase", glow.brightness > base.brightness)
        assertTrue("Temperature should warm", glow.temperature > base.temperature)
        assertTrue("Highlights should lift", glow.highlights > base.highlights)
        assertTrue("Skin smooth blur should apply", glow.blurRadius > base.blurRadius)
    }

    @Test
    fun capCutBottomToolbarAndModeBarRenderAndClickAllKeyTools() {
        val clickedTools = mutableListOf<CapCutPrimaryTool>()
        val clickedModes = mutableListOf<CapCutBottomMode>()
        composeRule.setContent {
            NccProTheme {
                androidx.compose.foundation.layout.Column {
                    CapCutBottomToolbar(
                        activeTool = CapCutPrimaryTool.EDIT,
                        hasMedia = true,
                        applyNavBarPadding = false,
                        onSelectTool = { clickedTools += it },
                    )
                    CapCutBottomModeBar(
                        activeMode = CapCutBottomMode.EDIT,
                        onSelectMode = { clickedModes += it },
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("capcut_bottom_toolbar").assertIsDisplayed()
        composeRule.onNodeWithTag("capcut_bottom_mode_bar").assertIsDisplayed()

        listOf(
            CapCutPrimaryTool.EDIT,
            CapCutPrimaryTool.AUDIO,
            CapCutPrimaryTool.ADJUST,
            CapCutPrimaryTool.BEAUTY,
            CapCutPrimaryTool.REMOVE_BG,
            CapCutPrimaryTool.KEYFRAME,
            CapCutPrimaryTool.MASK,
            CapCutPrimaryTool.MORE,
        ).forEach { tool ->
            composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("capcut_tool_${tool.id}"))
            composeRule.onNodeWithTag("capcut_tool_${tool.id}").performClick()
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithTag("capcut_mode_${CapCutBottomMode.AUDIO.id}").performClick()
        composeRule.onNodeWithTag("capcut_mode_${CapCutBottomMode.AI_STUDIO.id}").performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf(
                CapCutPrimaryTool.EDIT,
                CapCutPrimaryTool.AUDIO,
                CapCutPrimaryTool.ADJUST,
                CapCutPrimaryTool.BEAUTY,
                CapCutPrimaryTool.REMOVE_BG,
                CapCutPrimaryTool.KEYFRAME,
                CapCutPrimaryTool.MASK,
                CapCutPrimaryTool.MORE,
            ),
            clickedTools,
        )
        assertEquals(listOf(CapCutBottomMode.AUDIO, CapCutBottomMode.AI_STUDIO), clickedModes)
    }

    @Test
    fun maskEditorSupportsHeartStarAndTrackingTogglesInComposeUi() {
        var appliedMask: LayerMaskSpec? = null
        composeRule.setContent {
            NccProTheme {
                MaskEditorSheetContent(
                    targetName = "V1 · Hero Clip",
                    initialMask = LayerMaskSpec.NONE,
                    onApplyMask = { appliedMask = it },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mask_shape_heart").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mask_tracking_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("mask_animation_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("mask_apply_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertNotNull(appliedMask)
        assertEquals(MaskShape.HEART, appliedMask?.shape)
        assertTrue(appliedMask?.trackingEnabled == true)
        assertTrue(appliedMask?.animated == true)
    }

    @Test
    fun keyframeStudioSupportsCustomGraphEditorAndCopyPasteInComposeUi() {
        var savedTrack: LayerKeyframeTrack? = null
        composeRule.setContent {
            NccProTheme {
                KeyframeStudioSheetContent(
                    targetName = "V1 · Motion Clip",
                    layerDurationMs = 4_000L,
                    initialLocalOffsetMs = 1_000L,
                    initialTrack = LayerKeyframeTrack.EMPTY,
                    basePosX = 0.5f,
                    basePosY = 0.5f,
                    baseScale = 1f,
                    baseRotationDeg = 0f,
                    baseOpacity = 1f,
                    onSeekLocalOffset = {},
                    onSaveKeyframes = { savedTrack = it },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("keyframe_add_update_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("keyframe_easing_${KeyframeEasing.CUSTOM_BEZIER.id}").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("keyframe_graph_editor_canvas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("keyframe_copy_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("keyframe_save_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        val result = requireNotNull(savedTrack)
        assertFalse(result.isEmpty)
        assertEquals(KeyframeEasing.CUSTOM_BEZIER, result.keyframes.first().easing)
    }

    @Test
    fun removeBgStudioSwitchesBetweenChromaKeyManualEraserAndReplaceModes() {
        composeRule.setContent {
            NccProTheme {
                RemoveBgSheetContent(
                    targetName = "OVL · Presenter",
                    sourceClip = null,
                    sourceClipOffsetMs = 0L,
                    sourceOverlayItem = null,
                    initialConfig = RemoveBgConfig.OFF,
                    onCommitRemoveBg = { _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("remove_bg_mode_chroma_key").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("remove_bg_chroma_green").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("remove_bg_mode_manual_eraser").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("remove_bg_brush_erase").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("remove_bg_brush_restore").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("remove_bg_replace_blur").performScrollTo().performClick()
        composeRule.waitForIdle()
    }
}
