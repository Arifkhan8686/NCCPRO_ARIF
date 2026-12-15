package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import com.example.core.ExportResolution
import com.example.data.model.AspectRatioPreset
import com.example.media.export.OutroConfig
import com.example.threed.Cartoon3DExportConfig
import com.example.threed.ThreeDCapCutBottomToolStrip
import com.example.threed.ThreeDCapCutPlaybackBar
import com.example.threed.ThreeDCapCutTool
import com.example.threed.ThreeDCapCutTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.NccProTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThreeDCapCutLayoutTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun bottomTools_matchExact11RequestedToolsInOrder() {
        val expectedLabels = listOf(
            "Character",
            "Animation",
            "Scene",
            "Objects",
            "Camera",
            "Lighting",
            "Materials",
            "VFX",
            "Keyframe",
            "Audio",
            "More",
        )
        assertEquals(11, ThreeDCapCutTool.entries.size)
        assertEquals(expectedLabels, ThreeDCapCutTool.entries.map { it.label })
    }

    @Test
    fun topBar_rendersBrandingResolutionFpsAspectSelectorAndExport() {
        var backClicked = false
        var exportClicked = false
        var selectedRes = ExportResolution.FHD_1080P
        var selectedFps = 30
        var selectedRatio = AspectRatioPreset.RATIO_9_16

        composeRule.setContent {
            NccProTheme(themeMode = AppThemeMode.DARK_NAVY) {
                var cfg by remember { mutableStateOf(Cartoon3DExportConfig()) }
                ThreeDCapCutTopBar(
                    projectTitle = "Neon Mech Shot",
                    autosaveStatus = "Saved",
                    exportConfig = cfg,
                    onNavigateBack = { backClicked = true },
                    onRenameProject = {},
                    onSelectResolution = {
                        selectedRes = it
                        cfg = cfg.copy(resolution = it)
                    },
                    onSelectFps = {
                        selectedFps = it
                        cfg = cfg.copy(fps = it)
                    },
                    onSelectAspectRatio = {
                        selectedRatio = it
                        cfg = cfg.copy(aspectRatio = it)
                    },
                    onOpenExport = { exportClicked = true },
                )
            }
        }

        composeRule.onNodeWithTag("threed_workspace_top_bar").assertIsDisplayed()
        composeRule.onNodeWithText("NCC PRO · 3D Animation Studio").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_ws_resolution_fps_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("threed_spec_res_4k").performClick()
        composeRule.onNodeWithTag("threed_spec_fps_60").performClick()
        composeRule.onNodeWithTag("threed_spec_ratio_16_9").performClick()
        composeRule.waitForIdle()

        assertEquals(ExportResolution.UHD_4K, selectedRes)
        assertEquals(60, selectedFps)
        assertEquals(AspectRatioPreset.RATIO_16_9, selectedRatio)

        composeRule.onNodeWithTag("threed_ws_export_btn").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("threed_ws_home_btn").assertIsDisplayed().performClick()
        assertTrue(exportClicked)
        assertTrue(backClicked)
    }

    @Test
    fun playbackBarAndBottomToolStrip_triggerAllControlsCleanly() {
        var playToggled = false
        var undoClicked = false
        var redoClicked = false
        var keyframeClicked = false
        var fullscreenClicked = false
        var lastTool: ThreeDCapCutTool? = null

        composeRule.setContent {
            NccProTheme(themeMode = AppThemeMode.DARK_NAVY) {
                var activeTool by remember { mutableStateOf(ThreeDCapCutTool.CHARACTER) }
                androidx.compose.foundation.layout.Column {
                    ThreeDCapCutPlaybackBar(
                        playheadMs = 2_000L,
                        sceneDurationMs = 8_000L,
                        isPlaying = false,
                        canUndo = true,
                        canRedo = true,
                        onToggleFullscreen = { fullscreenClicked = true },
                        onTogglePlay = { playToggled = true },
                        onStepFrame = {},
                        onUndo = { undoClicked = true },
                        onRedo = { redoClicked = true },
                        onAddKeyframe = { keyframeClicked = true },
                    )
                    ThreeDCapCutBottomToolStrip(
                        activeTool = activeTool,
                        onSelectTool = {
                            activeTool = it
                            lastTool = it
                        },
                    )
                }
            }
        }

        composeRule.onNodeWithTag("threed_capcut_playback_row").assertIsDisplayed()
        composeRule.onNodeWithText("00:02 / 00:08").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_capcut_play_pause_btn").performClick()
        composeRule.onNodeWithTag("threed_ws_undo_btn").performClick()
        composeRule.onNodeWithTag("threed_ws_redo_btn").performClick()
        composeRule.onNodeWithTag("threed_capcut_quick_kf_btn").performClick()
        composeRule.onNodeWithTag("threed_ws_fullscreen_btn").performClick()

        assertTrue(playToggled)
        assertTrue(undoClicked)
        assertTrue(redoClicked)
        assertTrue(keyframeClicked)
        assertTrue(fullscreenClicked)

        composeRule.onNodeWithTag("threed_capcut_bottom_toolbar").assertIsDisplayed()
        composeRule.onNodeWithTag("threed_capcut_tool_character").performClick()
        assertEquals(ThreeDCapCutTool.CHARACTER, lastTool)
        composeRule.onNodeWithTag("threed_capcut_bottom_toolbar_list").performScrollToKey("scene")
        composeRule.onNodeWithTag("threed_capcut_tool_scene").performClick()
        assertEquals(ThreeDCapCutTool.SCENE, lastTool)
        composeRule.onNodeWithTag("threed_capcut_bottom_toolbar_list").performScrollToKey("vfx")
        composeRule.onNodeWithTag("threed_capcut_tool_vfx").performClick()
        assertEquals(ThreeDCapCutTool.VFX, lastTool)
        composeRule.onNodeWithTag("threed_capcut_bottom_toolbar_list").performScrollToKey("more")
        composeRule.onNodeWithTag("threed_capcut_tool_more").performClick()
        assertEquals(ThreeDCapCutTool.MORE, lastTool)
    }

    @Test
    fun exportConfig_enforces3DStudioFolderSupportedSpecsAndLocked3sOutro() {
        val config = Cartoon3DExportConfig(
            aspectRatio = AspectRatioPreset.RATIO_16_9,
            resolution = ExportResolution.UHD_4K,
            fps = 60,
        )
        assertEquals("Movies/NCCPRO/3DStudio/", config.targetDisplayPath)
        assertEquals(
            listOf(
                ExportResolution.HD_720P,
                ExportResolution.FHD_1080P,
                ExportResolution.QHD_2K,
                ExportResolution.UHD_4K,
            ),
            Cartoon3DExportConfig.supportedResolutions,
        )
        assertTrue(Cartoon3DExportConfig.supportedFrameRates.containsAll(listOf(30, 60)))
        assertEquals(
            listOf(
                AspectRatioPreset.RATIO_9_16,
                AspectRatioPreset.RATIO_16_9,
                AspectRatioPreset.RATIO_1_1,
            ),
            Cartoon3DExportConfig.supportedAspectRatios,
        )
        val settings = config.toExportSettings()
        assertEquals(3_000L, OutroConfig.MANDATORY_DURATION_MS)
        assertEquals(3_000L, settings.outroConfig.durationMs)
        assertEquals("NCC PRO", settings.outroConfig.primaryText)
        assertEquals("ARIF SKP", settings.outroConfig.subtitleText)
        assertEquals(11_000L, config.totalOutputDurationMs(8_000L))
    }
}
