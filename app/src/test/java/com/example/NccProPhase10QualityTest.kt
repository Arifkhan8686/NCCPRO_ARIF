package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.media3.common.util.UnstableApi
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiStudioCatalog
import com.example.ai.AiToolId
import com.example.core.DeviceCapabilities
import com.example.core.ExportResolution
import com.example.data.local.ExportRecordEntity
import com.example.data.local.MediaClipEntity
import com.example.data.local.NccProDatabase
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.AspectRatioPreset
import com.example.data.model.MediaType
import com.example.data.model.ProjectType
import com.example.data.model.StudioEffectsCatalog
import com.example.data.model.StudioFont
import com.example.data.model.StudioStickerCatalog
import com.example.data.model.TrackType
import com.example.data.model.TransitionType
import com.example.data.model.VideoAdjustments
import com.example.data.repository.ProjectRepository
import com.example.data.repository.TemplateRepository
import com.example.media.ImportedMediaAsset
import com.example.media.VideoEffectBuilder
import com.example.media.audio.AudioWaveformExtractor
import com.example.media.captions.SubtitleParser
import com.example.media.captions.TimedCaptionCue
import com.example.media.export.ExportSettings
import com.example.media.export.OutroAnimationStyle
import com.example.media.export.OutroBackgroundStyle
import com.example.media.export.OutroConfig
import com.example.media.export.OutroFramePainter
import com.example.media.export.VideoRenderer
import com.example.ui.exports.OutroBrandingStudioCard
import com.example.ui.theme.NccProTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Phase 10 Comprehensive Quality Verification Suite covering all NCC PRO modules (Phases 1–10):
 * - Home Dashboard & Project Management (Room CRUD, Duplicate, Drafts, Snapshot Recovery)
 * - Media Import & Multi-Track Timeline (Video/Photo Clips, Trim, Split, Reorder, Secondary Tracks)
 * - Video Editing, Effects, Filters & Transitions (Media3 GL Effect Builder, ColorMatrix)
 * - Audio Studio (Fade Envelopes, Waveforms, Vocal Interval Detection)
 * - Text, Stickers & Captions (7 Bundled Fonts, Sticker Catalog, SRT Round-Trip)
 * - All 9 AI Tools Catalog & 14 Subtitle Translation Languages
 * - NCC PRO Custom Outro Branding (Defaults, Canvas Rendering, DataStore Persistence, Compose UI)
 * - Export Integration & Anti-Duplication (Media3 Composition Builder, Duration, Size, History)
 * - Performance Optimizations (Cached MediaCodec Capabilities, Pure In-Memory Storage Preflight)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NccProPhase10QualityTest {

    @get:Rule
    val composeTestRule = createComposeRule()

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

    // =========================================================================
    // 1. HOME DASHBOARD, TEMPLATES & PROJECT MANAGEMENT (PHASES 1–2)
    // =========================================================================

    @Test
    fun phase1_projectManagementCrudDuplicateDraftAndSnapshotRecovery() = runBlocking {
        val templates = TemplateRepository().getTrendingTemplates()
        assertTrue("Template catalog should contain presets", templates.size >= 4)

        val projectId = repository.createProject(
            title = "Cinema Reel",
            projectType = ProjectType.VIDEO,
            aspectRatio = AspectRatioPreset.RATIO_16_9,
            targetFps = 60,
            targetResolution = "1080p",
        )
        assertTrue(projectId > 0L)

        // Rename & Draft toggle
        repository.renameProject(projectId, "Cinema Reel Master")
        repository.setDraftStatus(projectId, true)
        val updated = repository.getProjectSnapshot(projectId)
        assertNotNull(updated)
        assertEquals("Cinema Reel Master", updated!!.title)
        assertTrue(updated.isDraft)

        // Import clips + add secondary text track
        repository.addImportedClips(
            projectId = projectId,
            assets = listOf(
                ImportedMediaAsset(
                    uri = "file:///tmp/clip_a.mp4",
                    displayName = "clip_a.mp4",
                    mediaType = MediaType.VIDEO,
                    durationMs = 5_000L,
                    width = 1920,
                    height = 1080,
                    rotationDegrees = 0,
                    fileSizeBytes = 4_200_000L,
                    hasAudio = true,
                ),
                ImportedMediaAsset(
                    uri = "file:///tmp/clip_b.jpg",
                    displayName = "clip_b.jpg",
                    mediaType = MediaType.PHOTO,
                    durationMs = 3_000L,
                    width = 1920,
                    height = 1080,
                    rotationDegrees = 0,
                    fileSizeBytes = 800_000L,
                    hasAudio = false,
                ),
            ),
        )
        repository.addTrackItem(
            projectId = projectId,
            trackType = TrackType.TEXT,
            label = "Title Card",
            content = "OPENING SCENE",
            startMs = 500L,
            durationMs = 2_500L,
        )

        val synced = repository.getProjectSnapshot(projectId)!!
        assertEquals(2, synced.clipCount)
        assertEquals(8_000L, synced.durationMs)

        // Duplicate project performs full deep-copy of clips and tracks
        val copyId = repository.duplicateProject(projectId)
        assertNotNull(copyId)
        val copiedClips = repository.getClipsSnapshot(copyId!!)
        val copiedTracks = repository.getTrackItemsSnapshot(copyId)
        assertEquals(2, copiedClips.size)
        assertEquals(1, copiedTracks.size)
        assertEquals("Cinema Reel Master (Copy)", repository.getProjectSnapshot(copyId)!!.title)

        // Snapshot Recovery (Undo/Redo safety)
        val savedClips = repository.getClipsSnapshot(projectId)
        val savedTracks = repository.getTrackItemsSnapshot(projectId)
        repository.restoreTimelineSnapshot(projectId, emptyList(), emptyList())
        assertEquals(0, repository.getClipsSnapshot(projectId).size)
        repository.restoreTimelineSnapshot(projectId, savedClips, savedTracks)
        assertEquals(2, repository.getClipsSnapshot(projectId).size)
        assertEquals(1, repository.getTrackItemsSnapshot(projectId).size)

        // Delete project
        repository.deleteProject(copyId)
        assertNull(repository.getProjectSnapshot(copyId))
    }

    // =========================================================================
    // 2. MULTI-TRACK TIMELINE & VIDEO EDITING (PHASES 3–4)
    // =========================================================================

    @Test
    fun phase3And4_trimSplitReorderAndMultiTrackOperations() = runBlocking {
        val projectId = repository.createProject(
            title = "Timeline Ops",
            projectType = ProjectType.VIDEO,
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            targetFps = 30,
            targetResolution = "1080p",
        )
        repository.addImportedClips(
            projectId,
            listOf(
                ImportedMediaAsset(
                    uri = "file:///tmp/main.mp4",
                    displayName = "main.mp4",
                    mediaType = MediaType.VIDEO,
                    durationMs = 10_000L,
                    width = 1080,
                    height = 1920,
                    rotationDegrees = 0,
                    fileSizeBytes = 10_000_000L,
                    hasAudio = true,
                ),
            ),
        )
        val initialClip = repository.getClipsSnapshot(projectId).first()

        // Trim to 1s..9s -> 8s clip
        repository.trimClip(projectId, initialClip.id, 1_000L, 9_000L)
        val trimmed = repository.getClipsSnapshot(projectId).first()
        assertEquals(8_000L, trimmed.durationMs)

        // Split at 4s -> two 4s clips
        val splitOk = repository.splitClipAtOffset(projectId, trimmed.id, 4_000L)
        assertTrue(splitOk)
        val afterSplit = repository.getClipsSnapshot(projectId)
        assertEquals(2, afterSplit.size)
        assertEquals(8_000L, afterSplit.sumOf { it.durationMs })

        // Reorder clip 0 -> 1
        val firstIdBefore = afterSplit[0].id
        repository.moveClip(projectId, 0, 1)
        val afterMove = repository.getClipsSnapshot(projectId)
        assertEquals(firstIdBefore, afterMove[1].id)
    }

    // =========================================================================
    // 3. AUDIO STUDIO, TEXT, STICKERS & CAPTIONS (PHASES 5–6)
    // =========================================================================

    @Test
    fun phase5And6_audioEnvelopesFontsStickersAndSrtRoundTrip() {
        // Audio fade envelope math
        assertEquals(0f, AudioWaveformExtractor.computeFadeEnvelope(0L, 5_000L, 1_000L, 1_000L), 0.01f)
        assertEquals(0.5f, AudioWaveformExtractor.computeFadeEnvelope(500L, 5_000L, 1_000L, 1_000L), 0.02f)
        assertEquals(1.0f, AudioWaveformExtractor.computeFadeEnvelope(2_500L, 5_000L, 1_000L, 1_000L), 0.01f)
        assertEquals(0.5f, AudioWaveformExtractor.computeFadeEnvelope(4_500L, 5_000L, 1_000L, 1_000L), 0.02f)

        // Vocal interval detection on synthetic waveform
        val audioItem = TimelineTrackItemEntity(
            projectId = 1L,
            trackType = TrackType.AUDIO.id,
            label = "Voiceover",
            content = "file:///tmp/voice.wav",
            startMs = 0L,
            durationMs = 4_000L,
            waveformPeaks = "0.05,0.08,0.85,0.92,0.88,0.82,0.10,0.05",
        )
        val vocalSlots = SubtitleParser.detectVocalIntervals(listOf(audioItem))
        assertTrue("Should detect loud vocal segment", vocalSlots.isNotEmpty())

        // All 7 bundled fonts resolve cleanly
        assertEquals(7, StudioFont.entries.size)
        StudioFont.entries.forEach { font ->
            assertTrue("Font resource ID should be valid for ${font.id}", font.fontRes != 0)
        }

        // Sticker catalog has items across all categories
        assertTrue(StudioStickerCatalog.items.size >= 16)

        // SRT round-trip parsing preserves text & timestamps
        val cues = listOf(
            TimedCaptionCue("Welcome to NCC PRO", 500L, 2_000L),
            TimedCaptionCue("Crafted by ARIF SKP", 3_000L, 2_500L),
        )
        val srt = SubtitleParser.buildSrtDocument(cues)
        val parsed = SubtitleParser.parseSubtitleText(srt)
        assertEquals(2, parsed.size)
        assertEquals("Welcome to NCC PRO", parsed[0].text)
        assertEquals(500L, parsed[0].startMs)
        assertEquals("Crafted by ARIF SKP", parsed[1].text)
        assertEquals(3_000L, parsed[1].startMs)
    }

    // =========================================================================
    // 4. EFFECTS, FILTERS, TRANSITIONS & AI STUDIO CATALOG (PHASES 7–8)
    // =========================================================================

    @Test
    fun phase7And8_effectsFiltersTransitionsAndAll9AiToolsVerified() {
        // Phase 7: Filters, Effects, Transitions, Media3 GL Effect Builder
        assertTrue(StudioEffectsCatalog.filters.size >= 12)
        assertTrue(StudioEffectsCatalog.effects.size >= 12)
        assertEquals(12, TransitionType.entries.size)

        val graded = VideoAdjustments(brightness = 0.1f, contrast = 0.2f).compositeWithLook(
            filterId = "teal_orange",
            filterIntensity = 0.85f,
            effectId = "ai_auto_enhance",
            effectIntensity = 0.7f,
        )
        assertTrue(graded.hasColorGrading)
        assertEquals(20, graded.toComposeColorMatrix().values.size)

        val clip = MediaClipEntity(
            projectId = 1L,
            uri = "file:///tmp/sample.mp4",
            displayName = "sample.mp4",
            mediaType = MediaType.VIDEO.id,
            durationMs = 5_000L,
            sourceDurationMs = 5_000L,
            trimEndMs = 5_000L,
            filterId = "teal_orange",
            filterIntensity = 0.9f,
            effectId = "vhs_1994",
            effectIntensity = 0.6f,
            contrast = 0.25f,
            saturation = 0.15f,
        )
        val media3Effects = VideoEffectBuilder.buildMedia3Effects(clip)
        assertTrue("Media3 OpenGL effect chain should be constructed for graded clip", media3Effects.isNotEmpty())

        // Phase 8: All 9 AI Tools & 14 Subtitle Translation Languages preserved
        assertEquals(9, AiToolId.entries.size)
        assertTrue(AiToolId.entries.contains(AiToolId.BACKGROUND_REMOVER))
        assertTrue(AiToolId.entries.contains(AiToolId.OBJECT_REMOVAL))
        assertTrue(AiToolId.entries.contains(AiToolId.VIDEO_ENHANCER))
        assertTrue(AiToolId.entries.contains(AiToolId.IMAGE_ENHANCER))
        assertTrue(AiToolId.entries.contains(AiToolId.AUTO_CAPTIONS))
        assertTrue(AiToolId.entries.contains(AiToolId.VOICE_ENHANCEMENT))
        assertTrue(AiToolId.entries.contains(AiToolId.SUBTITLE_TRANSLATION))
        assertTrue(AiToolId.entries.contains(AiToolId.TEXT_TO_VIDEO))
        assertTrue(AiToolId.entries.contains(AiToolId.IMAGE_GENERATION))
        assertEquals(14, AiStudioCatalog.translationLanguages.size)
        assertEquals(6, AiStudioCatalog.backdropPresets.size)
        assertEquals(6, AiStudioCatalog.imageStyles.size)
    }

    // =========================================================================
    // 5. NCC PRO CUSTOM OUTRO BRANDING & DATASTORE PERSISTENCE (PHASE 10 PART 1)
    // =========================================================================

    @Test
    fun phase10Part1_outroDefaultsRenderingAndDataStoreRestoreVerified() = runBlocking {
        // Verify mandatory default branding: NCC PRO / ARIF SKP / 3s
        val defaults = OutroConfig.defaultConfig()
        assertTrue(defaults.enabled)
        assertEquals(3, defaults.durationSeconds)
        assertEquals(3_000L, defaults.durationMs)
        assertEquals("NCC PRO", defaults.primaryText)
        assertEquals("ARIF SKP", defaults.subtitleText)
        assertEquals(listOf(3), OutroConfig.ALLOWED_DURATIONS_SECONDS)
        assertEquals(OutroBackgroundStyle.DEEP_NAVY_CINEMA, defaults.backgroundStyle)
        assertEquals(OutroAnimationStyle.CINEMATIC_REVEAL, defaults.animationStyle)

        // Verify mandatory 3s outro cannot be disabled or resized away from 3000ms
        val attemptedOverride = defaults.copy(enabled = false, durationSeconds = 7)
        assertEquals(3, attemptedOverride.sanitizedDurationSeconds)
        assertEquals(3_000L, attemptedOverride.durationMs)
        assertTrue(attemptedOverride.enforced().enabled)
        assertEquals(3, attemptedOverride.enforced().durationSeconds)

        // Render frames across all 4 backgrounds, 4 animations, and 3 aspect ratios
        val resolutions = listOf(320 to 180, 180 to 320, 240 to 240)
        for ((w, h) in resolutions) {
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            for (bg in OutroBackgroundStyle.entries) {
                for (anim in OutroAnimationStyle.entries) {
                    val cfg = defaults.copy(backgroundStyle = bg, animationStyle = anim)
                    OutroFramePainter.drawFrame(
                        canvas = canvas,
                        width = w,
                        height = h,
                        progress = 0.50f,
                        config = cfg,
                    )
                    // Center pixel & corner pixel must be opaque non-zero studio colors
                    val cornerPixel = bitmap.getPixel(4, 4)
                    assertTrue("Rendered outro frame must be opaque", (cornerPixel ushr 24) == 0xFF)
                }
            }
            bitmap.recycle()
        }

        // Verify aspect-matched even-aligned carrier PNG generation & reuse (4K portrait -> even <=1080)
        val carrier1 = OutroFramePainter.ensureOutroCarrierPng(
            context = context,
            style = OutroBackgroundStyle.DEEP_NAVY_CINEMA,
            targetWidth = 2160,
            targetHeight = 3840,
        )
        val carrier2 = OutroFramePainter.ensureOutroCarrierPng(
            context = context,
            style = OutroBackgroundStyle.DEEP_NAVY_CINEMA,
            targetWidth = 2160,
            targetHeight = 3840,
        )
        assertTrue(carrier1.exists() && carrier1.length() > 0L)
        assertTrue(carrier1.name.startsWith("outro_carrier_"))
        assertEquals(carrier1.absolutePath, carrier2.absolutePath)

        // Verify DataStore persistence keeps mandatory 3s outro locked while saving custom text/styles + Restore Defaults
        val prefsStore = UserPreferencesDataStore(context)
        prefsStore.updateOutroConfig(
            OutroConfig(
                enabled = false,
                durationSeconds = 7,
                primaryText = "CUSTOM STUDIO",
                subtitleText = "PRO EDITION",
                backgroundStyle = OutroBackgroundStyle.OBSIDIAN_GOLD,
                animationStyle = OutroAnimationStyle.SPOTLIGHT_ZOOM,
            )
        )
        val customLoaded = prefsStore.preferencesFlow.first().outroConfig
        assertTrue("Mandatory outro must remain enabled in DataStore", customLoaded.enabled)
        assertEquals("Mandatory outro duration must remain locked at 3s", 3, customLoaded.durationSeconds)
        assertEquals("CUSTOM STUDIO", customLoaded.primaryText)
        assertEquals("PRO EDITION", customLoaded.subtitleText)
        assertEquals(OutroBackgroundStyle.OBSIDIAN_GOLD, customLoaded.backgroundStyle)
        assertEquals(OutroAnimationStyle.SPOTLIGHT_ZOOM, customLoaded.animationStyle)

        prefsStore.restoreOutroDefaults()
        val restored = prefsStore.preferencesFlow.first().outroConfig
        assertTrue(restored.enabled)
        assertEquals(3, restored.durationSeconds)
        assertEquals("NCC PRO", restored.primaryText)
        assertEquals("ARIF SKP", restored.subtitleText)
        assertEquals(OutroBackgroundStyle.DEEP_NAVY_CINEMA, restored.backgroundStyle)
        assertEquals(OutroAnimationStyle.CINEMATIC_REVEAL, restored.animationStyle)
    }

    @Test
    fun phase10Part1_outroStudioCardCollapsedByDefaultHidesCinematicRevealUntilOpened() {
        var currentConfig = OutroConfig.defaultConfig()
        var restoreClicked = false

        composeTestRule.setContent {
            NccProTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutroBrandingStudioCard(
                        config = currentConfig,
                        onToggleEnabled = { currentConfig = currentConfig.enforced() },
                        onDurationSelected = { currentConfig = currentConfig.enforced() },
                        onBackgroundSelected = { currentConfig = currentConfig.copy(backgroundStyle = it) },
                        onAnimationSelected = { currentConfig = currentConfig.copy(animationStyle = it) },
                        onBrandingTextChanged = { p, s -> currentConfig = currentConfig.copy(primaryText = p, subtitleText = s) },
                        onRestoreDefaults = {
                            restoreClicked = true
                            currentConfig = OutroConfig.defaultConfig()
                        },
                        collapsible = true,
                        initiallyExpanded = false,
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        // Header & mandatory +3s Outro badge are visible while collapsed
        composeTestRule.onNodeWithText("NCC PRO Outro Branding").assertIsDisplayed()
        composeTestRule.onNodeWithText("+3s Outro").assertIsDisplayed()

        // Cinematic Reveal and all detailed customization controls MUST be hidden by default
        composeTestRule.onNodeWithText("Cinematic Reveal").assertDoesNotExist()
        composeTestRule.onNodeWithText("Gold Shimmer").assertDoesNotExist()
        composeTestRule.onNodeWithText("Background Lighting").assertDoesNotExist()
        composeTestRule.onNodeWithTag("outro_restore_defaults_button").assertDoesNotExist()

        // Open Outro Settings -> controls become visible and functional
        composeTestRule.onNodeWithTag("outro_settings_toggle_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Cinematic Reveal").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("outro_duration_3").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("outro_restore_defaults_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(restoreClicked)
        assertEquals("NCC PRO", currentConfig.primaryText)
        assertEquals("ARIF SKP", currentConfig.subtitleText)
        assertEquals(3, currentConfig.durationSeconds)
    }

    // =========================================================================
    // 6. EXPORT INTEGRATION, ANTI-DUPLICATION, SAFE FALLBACK & HISTORY (PHASE 10 PART 2)
    // =========================================================================

    @androidx.annotation.OptIn(UnstableApi::class)
    @Test
    fun phase10Part2_exportCompositionAppendsSingleMandatoryOutroAndSafeFallbackWorks() = runBlocking {
        // Create a real local carrier PNG to simulate a photo clip on disk
        val samplePhoto = OutroFramePainter.ensureOutroCarrierPng(
            context = context,
            style = OutroBackgroundStyle.DEEP_NAVY_CINEMA,
            targetWidth = 1280,
            targetHeight = 720,
        )
        val regularPhoto = File(context.cacheDir, "test_scene_01.png").apply {
            samplePhoto.copyTo(this, overwrite = true)
        }

        val renderer = VideoRenderer(context)
        val clips = listOf(
            MediaClipEntity(
                id = 1L,
                projectId = 10L,
                uri = regularPhoto.toURI().toString(),
                displayName = "scene_01.png",
                mediaType = MediaType.PHOTO.id,
                durationMs = 4_000L,
                sourceDurationMs = 4_000L,
                trimEndMs = 4_000L,
            ),
            // Simulate an accidental stale outro carrier clip to prove anti-duplication filters it out
            MediaClipEntity(
                id = 2L,
                projectId = 10L,
                uri = samplePhoto.toURI().toString(),
                displayName = samplePhoto.name,
                mediaType = MediaType.PHOTO.id,
                durationMs = 3_000L,
                sourceDurationMs = 3_000L,
                trimEndMs = 3_000L,
            ),
        )

        val settingsWithOutro = ExportSettings(
            resolution = ExportResolution.FHD_1080P,
            fps = 30,
            aspectRatio = AspectRatioPreset.RATIO_16_9,
            outroConfig = OutroConfig.defaultConfig(),
        )
        val compWithOutro = renderer.buildCompositionForVerification(
            orderedClips = clips,
            trackItems = emptyList(),
            settings = settingsWithOutro,
            mixedAudioStemFile = null,
        )
        // Video sequence must have EXACTLY 2 items: 1 real clip + 1 appended mandatory 3s NCC PRO outro (no duplicate)
        assertEquals(1, compWithOutro.sequences.size)
        assertEquals(2, compWithOutro.sequences[0].editedMediaItems.size)
        assertEquals(7_000L, settingsWithOutro.totalExportDurationMs(4_000L))

        // Even if caller passes enabled = false, mandatory 3s outro is STILL appended once
        val settingsAttemptedDisable = settingsWithOutro.copy(
            outroConfig = OutroConfig.defaultConfig().copy(enabled = false, durationSeconds = 5),
        )
        val compForcedOutro = renderer.buildCompositionForVerification(
            orderedClips = clips,
            trackItems = emptyList(),
            settings = settingsAttemptedDisable,
            mixedAudioStemFile = null,
        )
        assertEquals(2, compForcedOutro.sequences[0].editedMediaItems.size)
        assertEquals(7_000L, settingsAttemptedDisable.totalExportDurationMs(4_000L))

        // Verify Safe Compatibility Fallback (e.g. c2.mtk.avc.encoder 4K portrait failure -> safe 1080p 30fps H.264 + 3s outro)
        val uhd4kPortrait = ExportSettings(
            resolution = ExportResolution.UHD_4K,
            fps = 60,
            format = com.example.media.export.ExportFormat.MP4_HEVC_AAC,
            videoBitrateMbps = 55f,
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            outroConfig = OutroConfig.defaultConfig(),
        )
        val fallback = renderer.buildSafeFallbackSettings(uhd4kPortrait)
        assertEquals(ExportResolution.FHD_1080P, fallback.resolution)
        assertEquals(30, fallback.fps)
        assertEquals(com.example.media.export.ExportFormat.MP4_H264_AAC, fallback.format)
        assertTrue(fallback.videoBitrateMbps <= 12f)
        assertTrue(fallback.outroConfig.enabled)
        assertEquals(3, fallback.outroConfig.durationSeconds)
        val fallbackDims = fallback.resolveOutputDimensions()
        assertEquals(1080, fallbackDims.width)
        assertEquals(1920, fallbackDims.height)

        // Export History Room persistence + gallery update + failed record tracking
        val completedId = repository.insertExportRecord(
            ExportRecordEntity(
                projectId = 10L,
                projectTitle = "Outro Verification",
                outputFileName = "NCC_PRO_Outro_Verification.mp4",
                outputUri = "file:///tmp/out.mp4",
                resolution = "1080p",
                fps = 30,
                bitrateMbps = 12f,
                durationMs = 7_000L,
                fileSizeBytes = 7_200_000L,
                codecLabel = "MP4 · H.264",
                audioBitrateKbps = 192,
                qualityPreset = "High",
                status = "completed",
                aspectRatio = "16:9",
            )
        )
        repository.updateExportGalleryUri(completedId, "content://media/external/video/media/99")
        val savedExport = repository.getExportRecordById(completedId)
        assertNotNull(savedExport)
        assertEquals("content://media/external/video/media/99", savedExport!!.savedToGalleryUri)
        assertTrue(savedExport.isSavedToGallery)
        assertEquals(7_000L, savedExport.durationMs)
    }

    // =========================================================================
    // 7. PERFORMANCE OPTIMIZATION VERIFICATION (PHASE 10 PART 4)
    // =========================================================================

    @Test
    fun phase10Part4_capabilitiesCachingAndPureInMemoryPreflight() {
        DeviceCapabilities.clearCache()
        val first = DeviceCapabilities.queryExportCapabilities()
        val second = DeviceCapabilities.queryExportCapabilities()
        assertSame("DeviceCapabilities should return cached instance to avoid repeated MediaCodecList scans", first, second)

        val lowStorage = ExportSettings.evaluatePreflight(
            availableStorageBytes = 20L * 1024L * 1024L,
            availableMemoryBytes = 512L * 1024L * 1024L,
            isLowMemory = false,
            estimatedOutputBytes = 40L * 1024L * 1024L,
        )
        assertFalse(lowStorage.hasEnoughStorage)
        assertNotNull(lowStorage.warningMessage)

        val lowMem = ExportSettings.evaluatePreflight(
            availableStorageBytes = 2L * 1024L * 1024L * 1024L,
            availableMemoryBytes = 80L * 1024L * 1024L,
            isLowMemory = true,
            estimatedOutputBytes = 10L * 1024L * 1024L,
        )
        assertTrue(lowMem.hasEnoughStorage)
        assertTrue(lowMem.isLowMemory)
        assertNotNull(lowMem.warningMessage)
    }
}
