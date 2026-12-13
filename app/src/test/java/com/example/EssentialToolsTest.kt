package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MediaClipEntity
import com.example.data.local.NccProDatabase
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.LayerKeyframeTrack
import com.example.data.model.LayerMaskRenderer
import com.example.data.model.LayerMaskSpec
import com.example.data.model.MaskShape
import com.example.data.model.MediaType
import com.example.data.model.OverlayBlendMode
import com.example.data.model.ProjectType
import com.example.data.model.RemoveBgConfig
import com.example.data.model.TrackType
import com.example.data.repository.ProjectRepository
import com.example.media.cutout.ReelCutoutEngine
import com.example.media.export.ExportSettings
import com.example.media.export.VideoRenderer
import com.example.ui.theme.NccProTheme
import com.example.ui.workspace.components.KeyframeStudioSheetContent
import com.example.ui.workspace.components.MaskEditorSheetContent
import com.example.ui.workspace.components.OverlayStudioSheetContent
import com.example.ui.workspace.components.RemoveBgSheetContent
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
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EssentialToolsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun keyframesTrackSupportsUpsertDeleteJumpInterpolationAndJsonRoundTrip() {
        var track = LayerKeyframeTrack.EMPTY
            .upsertAt(0L, posX = 0.2f, posY = 0.2f, scale = 1.0f, rotationDeg = 0f, opacity = 0.2f)
            .upsertAt(2_000L, posX = 0.8f, posY = 0.8f, scale = 2.0f, rotationDeg = 90f, opacity = 1.0f)

        assertEquals(2, track.size)
        assertTrue(track.hasKeyframeNear(0L))
        assertTrue(track.hasKeyframeNear(2_000L))
        assertEquals(2_000L, track.nextKeyframeTime(0L))
        assertNull(track.previousKeyframeTime(0L))
        assertEquals(0L, track.previousKeyframeTime(2_000L))

        // Midpoint smoothstep interpolation (at t = 0.5, smoothstep = 0.5)
        val mid = track.evaluateAt(1_000L)
        assertEquals(0.5f, mid.posX, 0.01f)
        assertEquals(0.5f, mid.posY, 0.01f)
        assertEquals(1.5f, mid.scale, 0.01f)
        assertEquals(45f, mid.rotationDeg, 0.5f)
        assertEquals(0.6f, mid.opacity, 0.01f)

        // JSON round-trip
        val restored = LayerKeyframeTrack.fromJsonString(track.toJsonString())
        assertEquals(track.size, restored.size)
        assertEquals(2.0f, restored.evaluateAt(2_000L).scale, 0.001f)

        // Delete near playhead
        track = track.deleteNear(2_020L)
        assertEquals(1, track.size)
        assertFalse(track.hasKeyframeNear(2_000L))
    }

    @Test
    fun maskSpecRoundTripAndCanvasRendererMatteAndInvertWork() {
        val circleMask = LayerMaskSpec(
            shape = MaskShape.CIRCLE_OVAL,
            centerX = 0.5f,
            centerY = 0.5f,
            widthFraction = 0.50f,
            heightFraction = 0.50f,
            rotationDeg = 15f,
            feather = 0.0f,
            inverted = false,
        )
        val restored = LayerMaskSpec.fromJsonString(circleMask.toJsonString())
        assertEquals(MaskShape.CIRCLE_OVAL, restored.shape)
        assertEquals(0.5f, restored.centerX, 0.001f)
        assertEquals(15f, restored.rotationDeg, 0.01f)
        assertFalse(restored.inverted)

        // Normal mask: center stays transparent (clip visible), corner gets opaque black matte
        val normalBmp = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        LayerMaskRenderer.drawClipMaskMatte(Canvas(normalBmp), 100f, 100f, circleMask)
        assertTrue("Center should be unmasked", Color.alpha(normalBmp.getPixel(50, 50)) < 20)
        assertTrue("Corner should be masked", Color.alpha(normalBmp.getPixel(4, 4)) > 200)

        // Inverted mask: center gets masked, corner stays clear
        val invertedBmp = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        LayerMaskRenderer.drawClipMaskMatte(Canvas(invertedBmp), 100f, 100f, circleMask.copy(inverted = true))
        assertTrue("Inverted center should be masked", Color.alpha(invertedBmp.getPixel(50, 50)) > 200)
        assertTrue("Inverted corner should stay clear", Color.alpha(invertedBmp.getPixel(4, 4)) < 20)
    }

    @Test
    fun removeBgEngineProducesTransparentSubjectCutoutWithSafeFallback() = runBlocking {
        // Synthetic studio portrait: solid blue background + bright gold foreground circle in center
        val src = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        val c = Canvas(src)
        c.drawColor(Color.rgb(12, 34, 96))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(245, 197, 66) }
        c.drawCircle(60f, 60f, 34f, paint)

        val result = ReelCutoutEngine.extractSubjectWithControls(
            source = src,
            threshold = 0.48f,
            edgeFeather = 0.25f,
            preferMlKit = false,
        )
        val out = result.isolatedSubjectBitmap
        assertEquals(120, out.width)
        assertEquals(120, out.height)
        assertTrue("Subject center should stay visible", Color.alpha(out.getPixel(60, 60)) > 160)
        assertTrue("Outer background corner should be transparent", Color.alpha(out.getPixel(3, 3)) < 35)

        val cfg = RemoveBgConfig(
            enabled = true,
            threshold = 0.55f,
            edgeFeather = 0.30f,
            processedUri = "file:///tmp/cutout.png",
            usedMlKit = false,
        )
        val parsed = RemoveBgConfig.fromJsonString(cfg.toJsonString())
        assertTrue(parsed.enabled)
        assertEquals(0.55f, parsed.threshold, 0.001f)
        assertEquals("file:///tmp/cutout.png", parsed.processedUri)
    }

    @Test
    fun roomV12RepositoryPersistsAllFourToolsAndExportCompositionBuildsCleanly() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val db = Room.inMemoryDatabaseBuilder(context, NccProDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = ProjectRepository(db.projectDao(), db.exportRecordDao(), db.mediaClipDao(), db.timelineTrackItemDao())

        try {
            val projectId = repo.createProject(
                title = "Essential Tools Test",
                projectType = ProjectType.VIDEO,
                aspectRatio = AspectRatioPreset.fromId("9:16"),
                targetFps = 30,
                targetResolution = "1080p",
            )

            // Create a real temp PNG so VideoRenderer overlay bitmap preloading exercises disk decoding
            val samplePng = File(context.cacheDir, "essential_tools_sample.png")
            val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
            Canvas(bmp).drawColor(Color.CYAN)
            FileOutputStream(samplePng).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uriStr = Uri.fromFile(samplePng).toString()

            val clipId = db.mediaClipDao().insertClip(
                MediaClipEntity(
                    projectId = projectId,
                    uri = uriStr,
                    displayName = "Scene1.png",
                    mediaType = MediaType.PHOTO.id,
                    durationMs = 3_000L,
                    sourceDurationMs = 3_000L,
                    trimEndMs = 3_000L,
                    orderIndex = 0,
                )
            )
            val ovl1 = repo.addTrackItem(projectId, TrackType.OVERLAY, "Ovl1", uriStr, 0L, 2_500L)
            val ovl2 = repo.addTrackItem(projectId, TrackType.OVERLAY, "Ovl2", uriStr, 500L, 2_000L)

            // 1. Overlay properties + Blend Mode + Z-order
            repo.updateOverlayTrackProperties(
                projectId = projectId,
                itemId = ovl1,
                posX = 0.62f,
                posY = 0.38f,
                scale = 1.35f,
                rotationDegrees = 18f,
                opacity = 0.82f,
                blendMode = OverlayBlendMode.SCREEN,
                startMs = 200L,
                durationMs = 2_400L,
            )
            repo.reorderTrackItemZOrder(projectId, ovl1, bringForward = true)

            // 2. Mask on both clip & overlay
            val rectMask = LayerMaskSpec(shape = MaskShape.RECTANGLE, feather = 0.18f, inverted = true)
            repo.updateClipMask(projectId, clipId, rectMask)
            repo.updateTrackItemMask(projectId, ovl1, LayerMaskSpec(shape = MaskShape.SPLIT_LINEAR, rotationDeg = 30f))

            // 3. Keyframes on both clip & overlay
            val kfTrack = LayerKeyframeTrack.EMPTY
                .upsertAt(0L, 0.3f, 0.5f, 1.0f, 0f, 0.5f)
                .upsertAt(2_000L, 0.7f, 0.5f, 1.6f, 25f, 1.0f)
            repo.updateClipKeyframes(projectId, clipId, kfTrack)
            repo.updateTrackItemKeyframes(projectId, ovl1, kfTrack)

            // 4. Remove BG on overlay
            repo.updateTrackItemRemoveBg(
                projectId,
                ovl1,
                RemoveBgConfig(enabled = true, threshold = 0.50f, edgeFeather = 0.22f, processedUri = uriStr),
            )

            val savedClip = repo.getClipsSnapshot(projectId).first()
            val savedOvl1 = repo.getTrackItemsSnapshot(projectId).first { it.id == ovl1 }
            val savedOvl2 = repo.getTrackItemsSnapshot(projectId).first { it.id == ovl2 }

            assertTrue(savedClip.hasMask)
            assertTrue(savedClip.hasKeyframes)
            assertEquals(MaskShape.RECTANGLE, savedClip.parsedMask().shape)
            assertEquals(2, savedClip.parsedKeyframes().size)

            assertEquals(OverlayBlendMode.SCREEN, savedOvl1.parsedBlendMode())
            assertEquals(0.82f, savedOvl1.opacity, 0.01f)
            assertTrue("Ovl1 should have higher zOrder after Bring Forward", savedOvl1.zOrder > savedOvl2.zOrder)
            assertTrue(savedOvl1.hasMask)
            assertTrue(savedOvl1.hasKeyframes)
            assertTrue(savedOvl1.hasRemoveBg)
            assertEquals(uriStr, savedOvl1.effectiveOverlayDisplayUri())

            // Verify Media3 Export Composition builds cleanly with all 4 features active + 3s mandatory outro
            val renderer = VideoRenderer(context)
            val composition = renderer.buildCompositionForVerification(
                orderedClips = listOf(savedClip),
                trackItems = listOf(savedOvl1, savedOvl2),
                settings = ExportSettings(aspectRatio = AspectRatioPreset.fromId("9:16")),
            )
            assertNotNull(composition)
        } finally {
            db.close()
        }
    }

    @Test
    fun allFourEssentialToolSheetsRenderAndRespondToUserClicks() {
        var appliedBlend: OverlayBlendMode? = null
        var appliedMask: LayerMaskSpec? = null
        var savedKeyframes: LayerKeyframeTrack? = null
        var restoreBgCalled = false
        var activeSheet by mutableStateOf(0)

        val overlayEntity = TimelineTrackItemEntity(
            id = 42L,
            projectId = 1L,
            trackType = TrackType.OVERLAY.id,
            label = "Logo.png",
            content = "file:///tmp/logo.png",
            startMs = 0L,
            durationMs = 3_000L,
            opacity = 0.9f,
            blendMode = OverlayBlendMode.NORMAL.id,
        )

        composeRule.setContent {
            NccProTheme {
                when (activeSheet) {
                    0 -> OverlayStudioSheetContent(
                        overlayItems = listOf(overlayEntity),
                        active = overlayEntity,
                        totalTimelineMs = 10_000L,
                        onSelectOverlay = {},
                        onAddMediaOverlay = {},
                        onAddStickerOverlay = {},
                        onApplyOverlay = { _, _, _, _, _, _, blend, _, _ -> appliedBlend = blend },
                        onReorderOverlay = { _, _ -> },
                        onDuplicateOverlay = {},
                        onDeleteOverlay = {},
                    )
                    1 -> MaskEditorSheetContent(
                        targetName = "Clip 1",
                        initialMask = LayerMaskSpec.NONE,
                        onApplyMask = { appliedMask = it },
                    )
                    2 -> KeyframeStudioSheetContent(
                        targetName = "Clip 1",
                        layerDurationMs = 4_000L,
                        initialLocalOffsetMs = 1_000L,
                        initialTrack = LayerKeyframeTrack.EMPTY,
                        basePosX = 0.5f,
                        basePosY = 0.5f,
                        baseScale = 1f,
                        baseRotationDeg = 0f,
                        baseOpacity = 1f,
                        onSeekLocalOffset = {},
                        onSaveKeyframes = { savedKeyframes = it },
                    )
                    else -> RemoveBgSheetContent(
                        targetName = "Clip 1",
                        sourceClip = null,
                        sourceClipOffsetMs = 0L,
                        sourceOverlayItem = null,
                        initialConfig = RemoveBgConfig.OFF,
                        onCommitRemoveBg = { _, cfg -> if (!cfg.enabled) restoreBgCalled = true },
                    )
                }
            }
        }

        // 1. Overlay Studio Sheet
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("overlay_studio_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("overlay_blend_screen").performScrollTo().performClick()
        composeRule.onNodeWithTag("overlay_apply_button").performScrollTo().performClick()
        assertEquals(OverlayBlendMode.SCREEN, appliedBlend)

        // 2. Mask Editor Sheet
        activeSheet = 1
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mask_shape_circle_oval").performScrollTo().performClick()
        composeRule.onNodeWithTag("mask_invert_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("mask_apply_button").performScrollTo().performClick()
        assertEquals(MaskShape.CIRCLE_OVAL, appliedMask?.shape)
        assertTrue(appliedMask?.inverted == true)

        // 3. Keyframe Studio Sheet
        activeSheet = 2
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("keyframe_add_update_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("keyframe_save_button").performScrollTo().performClick()
        assertEquals(1, savedKeyframes?.size)

        // 4. Remove BG Sheet
        activeSheet = 3
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("remove_bg_compare_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("remove_bg_restore_button").performScrollTo().performClick()
        assertTrue(restoreBgCalled)
    }
}
