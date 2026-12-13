package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MediaClipEntity
import com.example.data.local.NccProDatabase
import com.example.data.model.AspectRatioPreset
import com.example.data.model.CutoutMotionEvaluator
import com.example.data.model.CutoutMotionPreset
import com.example.data.model.MediaType
import com.example.data.model.ProjectType
import com.example.data.model.ReelCutoutAccents
import com.example.data.model.ReelCutoutStyle
import com.example.data.model.SpeedCurve
import com.example.data.model.SpeedCurvePreset
import com.example.data.model.VideoAdjustments
import com.example.data.repository.ProjectRepository
import com.example.media.ImportedMediaAsset
import com.example.media.cutout.ReelCutoutEngine
import com.example.media.export.ExportSettings
import com.example.media.export.OutroConfig
import com.example.media.export.VideoRenderer
import com.example.ui.theme.NccProTheme
import com.example.ui.workspace.components.SpeedControlSheet
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class SpeedCurveAndReelCutoutTest {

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
    fun speedCurveIntegralMathAndMedia3SpeedProviderAreAccurate() {
        val sourceSpanMs = 10_000L

        // Uniform 2x -> 5,000 ms output
        val uniform2x = SpeedCurve.uniform(2.0f)
        assertTrue(uniform2x.isUniform)
        assertEquals(5_000L, uniform2x.computeOutputDurationMs(sourceSpanMs))

        // Uniform 0.5x -> 20,000 ms output
        val uniformHalf = SpeedCurve.uniform(0.5f)
        assertEquals(20_000L, uniformHalf.computeOutputDurationMs(sourceSpanMs))

        // Hero Slow-Mo ramp (fast intro -> 0.35x hero middle -> fast outro)
        val hero = SpeedCurve.fromPreset(SpeedCurvePreset.HERO_SLOWMO)
        assertFalse(hero.isUniform)
        assertFalse(hero.isIdentity)
        val heroOutMs = hero.computeOutputDurationMs(sourceSpanMs)
        assertTrue("Hero Slow-Mo should lengthen duration beyond 10s, got $heroOutMs", heroOutMs > sourceSpanMs)

        // Inverse mapping round-trip across the entire clip
        for (pct in listOf(0.0f, 0.25f, 0.5f, 0.75f, 1.0f)) {
            val tl = (heroOutMs * pct).toLong()
            val src = hero.sourceOffsetForTimelineOffset(tl, sourceSpanMs, isReversed = false)
            val roundTripTl = hero.timelineOffsetForSourceOffset(src, sourceSpanMs)
            assertTrue(
                "Round-trip timeline offset mismatch at pct=$pct: tl=$tl vs $roundTripTl",
                abs(tl - roundTripTl) <= 40L,
            )
        }

        // Reverse mapping flips start/end accurately
        val revStart = hero.sourceOffsetForTimelineOffset(0L, sourceSpanMs, isReversed = true)
        val revEnd = hero.sourceOffsetForTimelineOffset(heroOutMs, sourceSpanMs, isReversed = true)
        assertEquals(sourceSpanMs, revStart)
        assertEquals(0L, revEnd)

        // Serialization round-trip
        val serialized = hero.serialize()
        val parsed = SpeedCurve.parse(serialized, fallbackUniformSpeed = 1f)
        assertEquals(hero.points.size, parsed.points.size)
        assertEquals(heroOutMs, parsed.computeOutputDurationMs(sourceSpanMs))

        // Media3 SpeedProvider emits multiple distinct speed segments
        val provider = hero.toMedia3SpeedProvider(sourceSpanMs)
        val startSpeed = provider.getSpeed(0L)
        val midSpeed = provider.getSpeed(5_000_000L)
        val nextChange = provider.getNextSpeedChangeTimeUs(0L)
        assertTrue("Start speed ($startSpeed) should be faster than middle slow-mo ($midSpeed)", startSpeed > midSpeed + 0.5f)
        assertTrue("Variable SpeedProvider should expose speed change timestamp", nextChange != C.TIME_UNSET && nextChange > 0L)
    }

    @Test
    fun speedCurveSegmentMarkingCreatesSlowAndFastRegions() {
        val base = SpeedCurve.uniform(1.0f)
        val (withSlow, _) = base.withSegmentRegion(centerFraction = 0.40f, halfWidth = 0.14f, segmentSpeed = 0.4f)
        assertTrue(withSlow.speedAtSourceFraction(0.40f) <= 0.45f)
        assertTrue(withSlow.speedAtSourceFraction(0.05f) >= 0.95f)

        val (withFast, _) = withSlow.withSegmentRegion(centerFraction = 0.80f, halfWidth = 0.12f, segmentSpeed = 2.5f)
        assertTrue(withFast.speedAtSourceFraction(0.80f) >= 2.2f)
        assertTrue(withFast.speedAtSourceFraction(0.40f) <= 0.45f)
    }

    @Test
    fun reelCutoutEngineExtractsSubjectRendersAllFiveStylesAndPersistsPng() = runBlocking {
        // Create synthetic portrait frame: solid studio teal backdrop + bright warm center subject
        val source = Bitmap.createBitmap(240, 320, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(source)
        canvas.drawColor(Color.rgb(18, 42, 68))
        val subjectPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(245, 190, 140) }
        canvas.drawCircle(120f, 95f, 38f, subjectPaint)
        subjectPaint.color = Color.rgb(235, 95, 70)
        canvas.drawRoundRect(68f, 132f, 172f, 290f, 26f, 26f, subjectPaint)

        // Use deterministic fallback segmentation (works offline & in Robolectric JVM)
        val extraction = ReelCutoutEngine.extractSubjectCutout(source, preferMlKit = false)
        assertFalse(extraction.usedMlKit)
        assertEquals(240, extraction.isolatedSubjectBitmap.width)
        assertEquals(320, extraction.isolatedSubjectBitmap.height)
        // Corners should be transparent, center subject should be opaque
        assertEquals(0, Color.alpha(extraction.isolatedSubjectBitmap.getPixel(4, 4)))
        assertTrue(Color.alpha(extraction.isolatedSubjectBitmap.getPixel(120, 180)) > 180)

        val cyanAccent = ReelCutoutAccents.swatches.first().argb
        // Render every style preset and verify valid RGBA PNG persistence
        ReelCutoutStyle.selectableStyles.forEach { style ->
            val styled = ReelCutoutEngine.renderStyledCutout(
                isolatedSubject = extraction.isolatedSubjectBitmap,
                style = style,
                accentArgb = cyanAccent,
                outlineStrength = 0.8f,
            )
            assertTrue("Styled width should include padding for ${style.label}", styled.width > extraction.isolatedSubjectBitmap.width)
            assertEquals(0, Color.alpha(styled.getPixel(2, 2)))
            assertTrue(Color.alpha(styled.getPixel(styled.width / 2, styled.height / 2)) > 150)

            val savedFile = ReelCutoutEngine.saveCutoutPng(context, projectId = 77L, styledCutout = styled, styleId = style.id)
            assertTrue("Saved PNG should exist for ${style.id}", savedFile.exists() && savedFile.length() > 100L)
            styled.recycle()
        }

        // Verify all 5 keyframe motion presets return finite transforms
        CutoutMotionPreset.entries.forEach { preset ->
            val t0 = CutoutMotionEvaluator.evaluate(preset, elapsedMs = 0L, durationMs = 3_000L)
            val tMid = CutoutMotionEvaluator.evaluate(preset, elapsedMs = 1_500L, durationMs = 3_000L)
            assertTrue(t0.scaleMultiplier in 0.2f..2.0f)
            assertTrue(tMid.alpha in 0f..1f)
        }

        extraction.isolatedSubjectBitmap.recycle()
        source.recycle()
    }

    @Test
    fun repositoryAndVideoRendererPersistAndBuildSpeedCurveAndReelCutoutExport() = runBlocking {
        val projectId = repository.createProject(
            title = "Reel Cutout & Ramp",
            projectType = ProjectType.VIDEO,
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            targetFps = 30,
            targetResolution = "1080p",
        )

        // Create a real temp cutout PNG on disk
        val cutoutBmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        Canvas(cutoutBmp).drawCircle(48f, 48f, 34f, Paint().apply { color = Color.CYAN })
        val cutoutFile = ReelCutoutEngine.saveCutoutPng(context, projectId, cutoutBmp, ReelCutoutStyle.NEON_RIM.id)
        val cutoutUri = Uri.fromFile(cutoutFile).toString()
        cutoutBmp.recycle()

        // Add a 10s video clip and apply Hero Slow-Mo speed curve
        repository.addImportedClips(
            projectId = projectId,
            assets = listOf(
                ImportedMediaAsset(
                    uri = cutoutUri,
                    displayName = "ActionClip.mp4",
                    mediaType = MediaType.VIDEO,
                    durationMs = 10_000L,
                    width = 1080,
                    height = 1920,
                    rotationDegrees = 0,
                    fileSizeBytes = 2_400_000L,
                    hasAudio = true,
                )
            ),
        )
        val clip = repository.observeClips(projectId).first().first()
        val heroCurve = SpeedCurve.fromPreset(SpeedCurvePreset.HERO_SLOWMO)
        repository.updateClipAdjustments(
            projectId = projectId,
            clipId = clip.id,
            adjustments = VideoAdjustments(
                speed = heroCurve.averageSpeed,
                speedCurveData = heroCurve.serialize(),
                isReversed = false,
            ),
        )
        val updatedClip = repository.observeClips(projectId).first().first()
        assertTrue(updatedClip.hasSpeedCurve)
        assertEquals(heroCurve.computeOutputDurationMs(10_000L), updatedClip.durationMs)

        // Add Reel Cutout layer on OVL track
        val cutoutItemId = repository.addReelCutoutTrackItem(
            projectId = projectId,
            label = "Cutout · Neon Rim",
            uri = cutoutUri,
            startMs = 500L,
            durationMs = 3_000L,
            posX = 0.5f,
            posY = 0.48f,
            scale = 1.15f,
            cutoutStyleId = ReelCutoutStyle.NEON_RIM.id,
            cutoutAccentArgb = ReelCutoutAccents.swatches.first().argb,
            cutoutMotionId = CutoutMotionPreset.FLOAT_PULSE.id,
        )
        val trackItems = repository.observeTrackItems(projectId).first()
        val cutoutItem = trackItems.firstOrNull { it.id == cutoutItemId }
        assertNotNull(cutoutItem)
        assertTrue(cutoutItem!!.isReelCutout)

        // Verify VideoRenderer builds Media3 Composition cleanly with SpeedCurve + Reel Cutout OVL + mandatory 3s outro
        val renderer = VideoRenderer(context)
        val settings = ExportSettings(
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            outroConfig = OutroConfig(enabled = true, durationSeconds = 3),
        )
        val composition = renderer.buildCompositionForVerification(
            orderedClips = listOf(updatedClip),
            trackItems = trackItems,
            settings = settings,
        )
        assertTrue("Video sequence should include clip + mandatory outro", composition.sequences.first().editedMediaItems.size >= 2)
        assertTrue("Visual overlay pipeline should be active for Reel Cutout + Outro", composition.effects.videoEffects.isNotEmpty())
        assertEquals(updatedClip.durationMs + 3_000L, updatedClip.durationMs + settings.outroConfig.enforced().durationMs)
    }

    @Test
    fun speedControlSheetSupportsPresetsCurveSegmentsAndReverseToggle() {
        val sampleClip = MediaClipEntity(
            id = 1L,
            projectId = 1L,
            uri = "file:///tmp/demo.mp4",
            displayName = "SkateRamp.mp4",
            mediaType = MediaType.VIDEO.id,
            durationMs = 8_000L,
            sourceDurationMs = 8_000L,
            trimStartMs = 0L,
            trimEndMs = 8_000L,
            width = 1080,
            height = 1920,
            fileSizeBytes = 1_000_000L,
            hasAudio = true,
            orderIndex = 0,
            addedAtMs = 0L,
        )

        var appliedAdjustments: VideoAdjustments? = null

        composeRule.setContent {
            NccProTheme {
                SpeedControlSheet(
                    clip = sampleClip,
                    onDismiss = {},
                    onApply = { appliedAdjustments = it },
                )
            }
        }

        // Verify title, preset speed chips, and switch to Curve & Segments mode
        composeRule.onNodeWithText("Speed & Reverse Control").assertIsDisplayed()
        composeRule.onNodeWithTag("speed_mode_curve").performClick()
        composeRule.onNodeWithTag("speed_curve_canvas").assertIsDisplayed()

        // Apply Hero Slow-Mo curve preset and toggle Reverse Video Playback
        composeRule.onNodeWithTag("speed_curve_preset_hero_slowmo").performScrollTo().performClick()
        composeRule.onNodeWithTag("speed_reverse_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("apply_speed_button").performScrollTo().performClick()

        val result = appliedAdjustments
        assertNotNull(result)
        assertTrue("Applied adjustments should contain serialized speed curve", result!!.speedCurveData.isNotBlank())
        assertTrue("Reverse toggle should be preserved", result.isReversed)
    }
}
