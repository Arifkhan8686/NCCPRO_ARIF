package com.example.media.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Crop
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.data.local.MediaClipEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.MediaType
import com.example.data.model.StudioEffectsCatalog
import com.example.data.model.StudioFont
import com.example.data.model.StudioStickerCatalog
import com.example.data.model.TextAnimationType
import com.example.data.model.TrackType
import com.example.data.model.TransitionType
import com.example.media.VideoEffectBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

data class RenderInputSnapshot(
    val projectId: Long,
    val projectTitle: String,
    val clips: List<MediaClipEntity>,
    val trackItems: List<TimelineTrackItemEntity>,
    val totalDurationMs: Long,
)

data class RenderCompletionInfo(
    val outputFile: File,
    val outputFileName: String,
    val outputUriString: String,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val averageVideoBitrateBps: Int,
)

interface RenderProgressCallback {
    fun onStageChanged(stageLabel: String, progressFraction: Float)
    fun onProgress(percent: Int, stageLabel: String)
    fun onCompleted(info: RenderCompletionInfo)
    fun onError(message: String, cause: Throwable?)
}

/**
 * Production Media3 Transformer multi-track rendering engine for NCC Pro.
 *
 * Composes:
 * - Sequential Video & Photo clips with trim, crop, rotation, flip, speed, color grading, filters, and blur
 * - Real-time OpenGL keyframe motion & transitions (MatrixTransformation + OverlayEffect)
 * - Multi-track Text layers, Auto Captions/Subtitles (bundled TTF fonts + animations), Stickers, and PiP Overlays
 * - Multi-track Audio mixing (main clip volume/fade + sample-accurate PCM mix of Music, Voice, SFX tracks) -> AAC
 * - Device-verified H.264/HEVC MP4 hardware/platform encoding with real progress polling and clean cancellation
 */
@OptIn(UnstableApi::class)
class VideoRenderer(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeTransformer: Transformer? = null
    private var progressRunnable: Runnable? = null
    private var activeOverlay: TimelineCompositeOverlay? = null
    private var tempAudioStemFile: File? = null
    private var activeOutputFile: File? = null

    @Volatile
    private var isCancelled: Boolean = false

    suspend fun startRender(
        input: RenderInputSnapshot,
        settings: ExportSettings,
        callback: RenderProgressCallback,
    ) {
        isCancelled = false
        val orderedClips = input.clips.sortedBy { it.orderIndex }
        if (orderedClips.isEmpty()) {
            callback.onError("Cannot export an empty timeline. Import at least one video or photo clip first.", null)
            return
        }

        val outDims = settings.resolveOutputDimensions()
        val exportDir = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }
        val sanitizedTitle = input.projectTitle
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .take(28)
            .ifBlank { "NCC_Pro_Video" }
        val fileName = "${sanitizedTitle}_${settings.resolution.shortLabel}_${settings.fps}fps_${System.currentTimeMillis()}.${settings.format.containerExtension}"
        val outFile = File(exportDir, fileName)
        activeOutputFile = outFile

        // Step 1: Pre-mix secondary audio tracks (Music, Voice, SFX, Extracted) on background IO thread
        val secondaryAudioItems = input.trackItems.filter {
            it.trackType == TrackType.AUDIO.id && !it.isMuted && it.content.isNotBlank()
        }
        val mainClipsDurationMs = orderedClips.sumOf { it.durationMs.coerceAtLeast(300L) }
        val outroConfig = settings.outroConfig
        val outroDurationMs = outroConfig.durationMs
        val effectiveDurationMs = max(mainClipsDurationMs, input.totalDurationMs.coerceAtLeast(500L)) + outroDurationMs

        var mixedStemFile: File? = null
        if (secondaryAudioItems.isNotEmpty()) {
            callback.onStageChanged("Mixing ${secondaryAudioItems.size} audio track(s)…", 0.05f)
            mixedStemFile = withContext(Dispatchers.IO) {
                TimelineAudioMixer.mixSecondaryTracksToWav(
                    context = context,
                    audioItems = secondaryAudioItems,
                    totalDurationMs = mainClipsDurationMs.coerceAtLeast(500L),
                    isCancelledCheck = { isCancelled },
                )
            }
            tempAudioStemFile = mixedStemFile
            if (isCancelled) {
                cleanupTempFiles(deleteOutput = true)
                return
            }
        }

        // Step 2: Prepare Outro carrier (when enabled) & preload overlay bitmaps/fonts on IO thread
        callback.onStageChanged("Preparing multi-track visual layers & effects…", 0.12f)
        val outroCarrierFile: File? = if (outroConfig.enabled && outroDurationMs > 0L) {
            withContext(Dispatchers.IO) {
                OutroFramePainter.ensureOutroCarrierPng(context, outroConfig.backgroundStyle)
            }
        } else {
            null
        }
        val compositeOverlay = withContext(Dispatchers.IO) {
            TimelineCompositeOverlay.create(
                context = context,
                clips = orderedClips,
                trackItems = input.trackItems,
                outputWidth = outDims.width,
                outputHeight = outDims.height,
                outroStartMs = mainClipsDurationMs,
                outroConfig = outroConfig,
            )
        }
        activeOverlay = compositeOverlay
        if (isCancelled) {
            compositeOverlay.release()
            cleanupTempFiles(deleteOutput = true)
            return
        }

        // Step 3: Build Media3 Composition & launch hardware/platform Transformer on Main Looper
        withContext(Dispatchers.Main) {
            if (isCancelled) {
                compositeOverlay.release()
                cleanupTempFiles(deleteOutput = true)
                return@withContext
            }

            try {
                val composition = buildComposition(
                    orderedClips = orderedClips,
                    mixedAudioStemFile = mixedStemFile,
                    compositeOverlay = compositeOverlay,
                    outroCarrierFile = outroCarrierFile,
                    outDims = outDims,
                    settings = settings,
                )

                val encoderFactory = DefaultEncoderFactory.Builder(context)
                    .setRequestedVideoEncoderSettings(
                        VideoEncoderSettings.Builder()
                            .setBitrate(settings.videoBitrateBps)
                            .build()
                    )
                    .setEnableFallback(true)
                    .build()

                val listener = object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        stopProgressPolling()
                        activeTransformer = null
                        compositeOverlay.release()
                        activeOverlay = null
                        cleanupTempFiles(deleteOutput = false)

                        if (isCancelled) {
                            runCatching { outFile.delete() }
                            return
                        }

                        val actualBytes = outFile.takeIf { it.exists() }?.length()
                            ?: exportResult.fileSizeBytes.coerceAtLeast(0L)
                        val actualDurationMs = if (exportResult.durationMs != C.TIME_UNSET && exportResult.durationMs > 0L) {
                            exportResult.durationMs
                        } else {
                            effectiveDurationMs
                        }
                        if (!outFile.exists() || actualBytes < 1024L) {
                            callback.onError("Export produced an empty file. Please try H.264 or a lower resolution.", null)
                            return
                        }

                        callback.onProgress(100, "Finalizing MP4 container…")
                        callback.onCompleted(
                            RenderCompletionInfo(
                                outputFile = outFile,
                                outputFileName = fileName,
                                outputUriString = Uri.fromFile(outFile).toString(),
                                fileSizeBytes = actualBytes,
                                durationMs = actualDurationMs,
                                width = exportResult.width.takeIf { it > 0 } ?: outDims.width,
                                height = exportResult.height.takeIf { it > 0 } ?: outDims.height,
                                averageVideoBitrateBps = exportResult.averageVideoBitrate.takeIf { it > 0 }
                                    ?: settings.videoBitrateBps,
                            )
                        )
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) {
                        stopProgressPolling()
                        activeTransformer = null
                        compositeOverlay.release()
                        activeOverlay = null
                        cleanupTempFiles(deleteOutput = true)
                        if (isCancelled) return
                        callback.onError(mapExportException(exportException, settings), exportException)
                    }
                }

                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(settings.format.videoMimeType)
                    .setAudioMimeType(settings.format.audioMimeType)
                    .setEncoderFactory(encoderFactory)
                    .addListener(listener)
                    .build()

                activeTransformer = transformer
                callback.onStageChanged("Encoding ${settings.resolution.shortLabel} @ ${settings.fps} FPS…", 0.15f)
                transformer.start(composition, outFile.absolutePath)
                startProgressPolling(transformer, settings, callback)
            } catch (oom: OutOfMemoryError) {
                compositeOverlay.release()
                activeOverlay = null
                cleanupTempFiles(deleteOutput = true)
                callback.onError(
                    "Insufficient memory for ${settings.resolution.label} export. Try 1080p or 720p and close background apps.",
                    oom,
                )
            } catch (t: Throwable) {
                compositeOverlay.release()
                activeOverlay = null
                cleanupTempFiles(deleteOutput = true)
                callback.onError(
                    t.message?.takeIf { it.isNotBlank() } ?: "Failed to start Media3 video rendering pipeline.",
                    t,
                )
            }
        }
    }

    fun cancelRender() {
        isCancelled = true
        mainHandler.post {
            stopProgressPolling()
            runCatching { activeTransformer?.cancel() }
            activeTransformer = null
            runCatching { activeOverlay?.release() }
            activeOverlay = null
            cleanupTempFiles(deleteOutput = true)
        }
    }

    internal fun buildCompositionForVerification(
        orderedClips: List<MediaClipEntity>,
        trackItems: List<TimelineTrackItemEntity>,
        settings: ExportSettings,
        mixedAudioStemFile: File? = null,
    ): Composition {
        val outDims = settings.resolveOutputDimensions()
        val cleanSourceClips = orderedClips.filterNot { it.uri.contains("outro_carrier_") }
        val mainDurationMs = cleanSourceClips.sumOf { it.durationMs.coerceAtLeast(300L) }
        val outroCarrierFile = if (settings.outroConfig.enabled && settings.outroConfig.durationMs > 0L) {
            OutroFramePainter.ensureOutroCarrierPng(context, settings.outroConfig.backgroundStyle)
        } else {
            null
        }
        val overlay = TimelineCompositeOverlay.create(
            context = context,
            clips = cleanSourceClips,
            trackItems = trackItems,
            outputWidth = outDims.width,
            outputHeight = outDims.height,
            outroStartMs = mainDurationMs,
            outroConfig = settings.outroConfig,
        )
        return try {
            buildComposition(
                orderedClips = orderedClips,
                mixedAudioStemFile = mixedAudioStemFile,
                compositeOverlay = overlay,
                outroCarrierFile = outroCarrierFile,
                outDims = outDims,
                settings = settings,
            )
        } finally {
            overlay.release()
        }
    }

    private fun buildComposition(
        orderedClips: List<MediaClipEntity>,
        mixedAudioStemFile: File?,
        compositeOverlay: TimelineCompositeOverlay,
        outroCarrierFile: File?,
        outDims: ExportDimensions,
        settings: ExportSettings,
    ): Composition {
        // Anti-duplication guard: filter out any accidental carrier URI and append at most 1 outro segment
        val cleanSourceClips = orderedClips.filterNot { it.uri.contains("outro_carrier_") }

        val videoItems = cleanSourceClips.mapIndexed { index, clip ->
            buildEditedClipItem(
                clip = clip,
                clipIndex = index,
                targetFps = settings.fps,
            )
        }.toMutableList()

        // Append automatic NCC PRO branded outro when enabled (matches resolution, FPS, and format)
        val outroDurationMs = settings.outroConfig.durationMs
        if (settings.outroConfig.enabled && outroDurationMs > 0L && outroCarrierFile != null && outroCarrierFile.exists()) {
            val outroMediaItem = MediaItem.Builder()
                .setUri(Uri.fromFile(outroCarrierFile))
                .setImageDurationMs(outroDurationMs)
                .build()
            val outroEditedItem = EditedMediaItem.Builder(outroMediaItem)
                .setFrameRate(settings.fps)
                .setRemoveAudio(true)
                .build()
            videoItems.add(outroEditedItem)
        }

        val primarySequence = EditedMediaItemSequence.Builder(videoItems).build()
        val sequences = mutableListOf<EditedMediaItemSequence>(primarySequence)

        if (mixedAudioStemFile != null && mixedAudioStemFile.exists() && mixedAudioStemFile.length() > 44L) {
            val stemMediaItem = MediaItem.fromUri(Uri.fromFile(mixedAudioStemFile))
            val stemEdited = EditedMediaItem.Builder(stemMediaItem)
                .setRemoveVideo(true)
                .build()
            val audioSequence = EditedMediaItemSequence.Builder(listOf(stemEdited))
                .build()
            sequences.add(audioSequence)
        }

        val compositionVideoEffects = mutableListOf<Effect>(
            Presentation.createForWidthAndHeight(
                outDims.width,
                outDims.height,
                Presentation.LAYOUT_SCALE_TO_FIT,
            ),
            FrameDropEffect.createDefaultFrameDropEffect(settings.fps.toFloat()),
        )
        if (compositeOverlay.hasDynamicContent) {
            compositionVideoEffects.add(OverlayEffect(listOf(compositeOverlay)))
        }

        return Composition.Builder(sequences)
            .setEffects(
                Effects(
                    emptyList(),
                    compositionVideoEffects,
                )
            )
            .build()
    }

    private fun buildEditedClipItem(
        clip: MediaClipEntity,
        clipIndex: Int,
        targetFps: Int,
    ): EditedMediaItem {
        val isPhoto = clip.mediaType == MediaType.PHOTO.id
        val videoEffects = mutableListOf<Effect>()
        val audioProcessors = mutableListOf<AudioProcessor>()

        // 1. Crop (normalized [0..1] -> OpenGL NDC [-1..1], Y inverted)
        val hasCrop = clip.cropLeft > 0.005f || clip.cropTop > 0.005f ||
            clip.cropRight < 0.995f || clip.cropBottom < 0.995f
        if (hasCrop) {
            val leftNdc = (clip.cropLeft.coerceIn(0f, 0.85f) * 2f) - 1f
            val rightNdc = (clip.cropRight.coerceIn(leftNdc.let { (it + 1f) / 2f + 0.1f }, 1f) * 2f) - 1f
            val topNdc = 1f - (clip.cropTop.coerceIn(0f, 0.85f) * 2f)
            val bottomNdc = 1f - (clip.cropBottom.coerceIn(0.15f, 1f) * 2f)
            if (rightNdc > leftNdc + 0.05f && topNdc > bottomNdc + 0.05f) {
                videoEffects.add(Crop(leftNdc, rightNdc, bottomNdc, topNdc))
            }
        }

        // 2. Rotation & Flip
        val hasTransform = abs(clip.editRotationDegrees) > 0.1f || clip.flipHorizontal || clip.flipVertical
        if (hasTransform) {
            videoEffects.add(
                ScaleAndRotateTransformation.Builder()
                    .setRotationDegrees(-clip.editRotationDegrees)
                    .setScale(
                        if (clip.flipHorizontal) -1f else 1f,
                        if (clip.flipVertical) -1f else 1f,
                    )
                    .build()
            )
        }

        // 3. Color Grading, Cinematic Filters, HDR & Blur (shared GPU effect builder)
        videoEffects.addAll(VideoEffectBuilder.buildMedia3Effects(clip))

        // 4. Keyframe Transition Motion, 3D Effects & Photo Ken Burns
        val transition = if (clipIndex > 0) TransitionType.fromId(clip.transitionType) else TransitionType.NONE
        val needsMotion = transition != TransitionType.NONE ||
            clip.effectId == "3d_orbit" ||
            clip.effectId == "3d_cube_swing" ||
            isPhoto
        if (needsMotion) {
            videoEffects.add(
                ClipMotionMatrixEffect(
                    transition = transition,
                    transitionDurationMs = clip.transitionDurationMs.coerceIn(150L, 1_500L),
                    effectId = clip.effectId,
                    effectIntensity = clip.effectIntensity,
                    isPhoto = isPhoto,
                    clipDurationMs = clip.durationMs.coerceAtLeast(500L),
                )
            )
        }

        // 5. Synchronized Speed Control (Video + Audio locked together via Media3 SpeedChangingEffect)
        val clampedSpeed = clip.speed.coerceIn(0.25f, 4.0f)
        if (!isPhoto && abs(clampedSpeed - 1f) > 0.02f) {
            val speedProvider = object : SpeedProvider {
                override fun getSpeed(timeUs: Long): Float = clampedSpeed
                override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = C.TIME_UNSET
            }
            val speedPair = Effects.createExperimentalSpeedChangingEffect(speedProvider)
            audioProcessors.add(speedPair.first)
            videoEffects.add(speedPair.second)
        }

        // 6. Per-clip Audio Gain & Fade-In/Fade-Out DSP
        val includeAudio = !isPhoto && clip.hasAudio && !clip.isMuted
        if (includeAudio && (abs(clip.volume - 1f) > 0.01f || clip.fadeInMs > 0L || clip.fadeOutMs > 0L)) {
            audioProcessors.add(
                VolumeAndFadeAudioProcessor(
                    gain = clip.volume.coerceIn(0f, 2f),
                    fadeInMs = clip.fadeInMs,
                    fadeOutMs = clip.fadeOutMs,
                    clipDurationMs = clip.durationMs.coerceAtLeast(300L),
                )
            )
        }

        val mediaItemBuilder = MediaItem.Builder().setUri(clip.uri)
        if (isPhoto) {
            mediaItemBuilder.setImageDurationMs(clip.durationMs.coerceAtLeast(500L))
        } else {
            val trimStart = clip.trimStartMs.coerceAtLeast(0L)
            val trimEnd = clip.effectiveTrimEndMs
            if (trimStart > 0L || (clip.sourceDurationMs > 0L && trimEnd < clip.sourceDurationMs - 40L)) {
                mediaItemBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(trimStart)
                        .setEndPositionMs(trimEnd)
                        .build()
                )
            }
        }

        val editedBuilder = EditedMediaItem.Builder(mediaItemBuilder.build())
            .setEffects(Effects(audioProcessors, videoEffects))
            .setRemoveAudio(!includeAudio)

        if (isPhoto) {
            editedBuilder.setFrameRate(targetFps)
        }

        return editedBuilder.build()
    }

    private fun startProgressPolling(
        transformer: Transformer,
        settings: ExportSettings,
        callback: RenderProgressCallback,
    ) {
        stopProgressPolling()
        val holder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                if (isCancelled || activeTransformer !== transformer) return
                val state = transformer.getProgress(holder)
                when (state) {
                    Transformer.PROGRESS_STATE_AVAILABLE -> {
                        val rawPct = holder.progress.coerceIn(0, 99)
                        // Map Transformer 0..99 into overall 15..99% cleanly
                        val mappedPct = (15 + (rawPct * 0.84f).roundToInt()).coerceIn(15, 99)
                        val stage = when {
                            rawPct < 30 -> "Rendering video frames (${settings.resolution.shortLabel})…"
                            rawPct < 75 -> "Compositing effects, overlays & audio (${settings.fps} FPS)…"
                            else -> "Encoding ${settings.format.codecBadge} & muxing MP4…"
                        }
                        callback.onProgress(mappedPct, stage)
                    }
                    Transformer.PROGRESS_STATE_WAITING_FOR_AVAILABILITY -> {
                        callback.onStageChanged("Initializing ${settings.format.codecBadge} encoder…", 0.15f)
                    }
                    Transformer.PROGRESS_STATE_NOT_STARTED -> return
                    else -> Unit
                }
                mainHandler.postDelayed(this, 200L)
            }
        }
        progressRunnable = runnable
        mainHandler.post(runnable)
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    private fun cleanupTempFiles(deleteOutput: Boolean) {
        tempAudioStemFile?.let { file ->
            runCatching { if (file.exists()) file.delete() }
        }
        tempAudioStemFile = null
        if (deleteOutput) {
            activeOutputFile?.let { file ->
                runCatching { if (file.exists()) file.delete() }
            }
        }
        activeOutputFile = null
    }

    private fun mapExportException(e: ExportException, settings: ExportSettings): String {
        val raw = e.message.orEmpty()
        return when {
            raw.contains("ENOSPC", ignoreCase = true) || raw.contains("No space", ignoreCase = true) ->
                "Export stopped: Device ran out of storage space."
            raw.contains("OutOfMemory", ignoreCase = true) ->
                "Export stopped: Insufficient memory for ${settings.resolution.label}. Try 1080p or 720p."
            e.errorCode == ExportException.ERROR_CODE_ENCODING_FAILED ||
                e.errorCode == ExportException.ERROR_CODE_ENCODER_INIT_FAILED ->
                "Hardware encoder rejected ${settings.resolution.label} @ ${settings.fps} FPS (${settings.format.codecBadge}). Try H.264 or a lower bitrate."
            e.errorCode == ExportException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                "One or more source media files are no longer accessible on disk."
            e.errorCode == ExportException.ERROR_CODE_MUXING_FAILED ->
                "MP4 muxing failed while writing output file. Check free storage and retry."
            else -> "Export failed (${e.errorCodeName}): ${raw.ifBlank { "Please retry with standard settings." }}"
        }
    }
}

/**
 * Custom OpenGL MatrixTransformation applying real-time keyframe transitions,
 * 3D perspective motion effects, and Ken Burns photo zoom directly inside Media3's GPU pipeline.
 */
@OptIn(UnstableApi::class)
private class ClipMotionMatrixEffect(
    private val transition: TransitionType,
    private val transitionDurationMs: Long,
    private val effectId: String,
    private val effectIntensity: Float,
    private val isPhoto: Boolean,
    private val clipDurationMs: Long,
) : MatrixTransformation {

    override fun getMatrix(presentationTimeUs: Long): Matrix {
        val matrix = Matrix()
        val timeMs = (presentationTimeUs / 1_000L).coerceAtLeast(0L)

        // 1. Entry transition keyframe animation
        if (transition != TransitionType.NONE && timeMs < transitionDurationMs) {
            val t = (timeMs.toFloat() / transitionDurationMs.toFloat()).coerceIn(0f, 1f)
            // Cubic ease-out
            val eased = 1f - (1f - t) * (1f - t) * (1f - t)
            val inv = 1f - eased
            when (transition) {
                TransitionType.ZOOM_IN -> {
                    val s = 1.30f - 0.30f * eased
                    matrix.postScale(s, s)
                }
                TransitionType.ZOOM_OUT -> {
                    val s = 0.72f + 0.28f * eased
                    matrix.postScale(s, s)
                }
                TransitionType.SLIDE_LEFT -> {
                    matrix.postTranslate(2f * inv, 0f)
                }
                TransitionType.SLIDE_RIGHT -> {
                    matrix.postTranslate(-2f * inv, 0f)
                }
                TransitionType.SLIDE_UP -> {
                    matrix.postTranslate(0f, -2f * inv)
                }
                TransitionType.SPIN_BLUR -> {
                    val s = 0.80f + 0.20f * eased
                    matrix.postScale(s, s)
                    matrix.postRotate(-45f * inv)
                }
                TransitionType.FLIP_3D -> {
                    val sx = (0.15f + 0.85f * eased).coerceIn(0.15f, 1f)
                    matrix.postScale(sx, 1f)
                }
                TransitionType.GLITCH_CUT -> {
                    val jitter = if ((timeMs / 35L) % 2L == 0L) 0.12f else -0.12f
                    matrix.postTranslate(jitter * inv, 0f)
                }
                else -> Unit
            }
        }

        // 2. 3D motion effects
        when (effectId) {
            "3d_orbit" -> {
                val phase = (timeMs / 1000.0) * 1.4
                val amp = 0.05f * effectIntensity.coerceIn(0.1f, 1f)
                matrix.postScale(1f + amp, 1f + amp)
                matrix.postRotate((sin(phase) * 3.5 * effectIntensity).toFloat())
                matrix.postTranslate((cos(phase) * 0.04 * effectIntensity).toFloat(), 0f)
            }
            "3d_cube_swing" -> {
                val phase = (timeMs / 1000.0) * 1.8
                val swing = (sin(phase) * 0.08 * effectIntensity).toFloat()
                matrix.postScale(1.06f, 1.06f)
                matrix.postSkew(swing * 0.6f, 0f)
                matrix.postRotate((sin(phase) * 4.5 * effectIntensity).toFloat())
            }
        }

        // 3. Gentle Ken Burns slow zoom on static photo clips
        if (isPhoto && clipDurationMs > 0L) {
            val progress = (timeMs.toFloat() / clipDurationMs.toFloat()).coerceIn(0f, 1f)
            val kbScale = 1.0f + 0.08f * progress
            matrix.postScale(kbScale, kbScale)
        }

        return matrix
    }
}

/**
 * Sample-accurate 16-bit PCM audio processor applying per-clip volume gain and smooth
 * fade-in / fade-out envelopes during Media3 Transformer export.
 */
@OptIn(UnstableApi::class)
private class VolumeAndFadeAudioProcessor(
    private val gain: Float,
    private val fadeInMs: Long,
    private val fadeOutMs: Long,
    private val clipDurationMs: Long,
) : BaseAudioProcessor() {

    private var processedFrames: Long = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        return inputAudioFormat
    }

    override fun onFlush() {
        processedFrames = 0L
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8_000)
        val totalFrames = ((clipDurationMs * sampleRate) / 1_000L).coerceAtLeast(1L)
        val fadeInFrames = ((fadeInMs * sampleRate) / 1_000L).coerceAtLeast(0L)
        val fadeOutFrames = ((fadeOutMs * sampleRate) / 1_000L).coerceAtLeast(0L)
        val fadeOutStartFrame = (totalFrames - fadeOutFrames).coerceAtLeast(0L)

        val output = replaceOutputBuffer(remaining)
        val frameBytes = channels * 2
        val frameCount = remaining / frameBytes

        for (f in 0 until frameCount) {
            val frameIdx = processedFrames + f
            var env = gain
            if (fadeInFrames > 0L && frameIdx < fadeInFrames) {
                env *= (frameIdx.toFloat() / fadeInFrames.toFloat()).coerceIn(0f, 1f)
            }
            if (fadeOutFrames > 0L && frameIdx > fadeOutStartFrame) {
                val rem = (totalFrames - frameIdx).coerceAtLeast(0L)
                env *= (rem.toFloat() / fadeOutFrames.toFloat()).coerceIn(0f, 1f)
            }
            for (c in 0 until channels) {
                val sample = inputBuffer.short.toInt()
                val scaled = (sample * env).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                output.putShort(scaled.toShort())
            }
        }
        processedFrames += frameCount
        output.flip()
    }
}

/**
 * Multi-track PCM Audio Mixer that decodes all secondary Audio track items (Music, Voiceover,
 * SFX, Extracted Audio), aligns each to its exact timeline `startMs`, applies volume and
 * fade-in/fade-out envelopes, and mixes them with soft-clipping into a synchronized 48kHz stereo WAV stem.
 */
object TimelineAudioMixer {

    private const val TARGET_SAMPLE_RATE = 48_000
    private const val TARGET_CHANNELS = 2

    fun mixSecondaryTracksToWav(
        context: Context,
        audioItems: List<TimelineTrackItemEntity>,
        totalDurationMs: Long,
        isCancelledCheck: () -> Boolean,
    ): File? {
        if (audioItems.isEmpty() || totalDurationMs <= 0L) return null

        // Adaptive sample rate & ShortArray accumulation keeps peak RAM safe even for 30+ minute large exports
        val sampleRate = when {
            totalDurationMs > 600_000L -> 16_000
            totalDurationMs > 240_000L -> 24_000
            else -> TARGET_SAMPLE_RATE
        }
        val totalFrames = ((totalDurationMs * sampleRate) / 1_000L).toInt().coerceAtLeast(sampleRate / 2)
        val mixBuffer = FloatArray(totalFrames * TARGET_CHANNELS)
        var mixedAny = false

        for (item in audioItems) {
            if (isCancelledCheck()) return null
            if (item.isMuted || item.volume <= 0.001f) continue

            val decoded = decodeAudioToStereoFloat(
                context = context,
                uriString = item.content,
                targetSampleRate = sampleRate,
                maxDurationMs = item.durationMs.coerceAtLeast(300L),
                isCancelledCheck = isCancelledCheck,
            ) ?: continue

            val startFrame = ((item.startMs.coerceAtLeast(0L) * sampleRate) / 1_000L).toInt()
            val itemFrames = decoded.size / TARGET_CHANNELS
            val fadeInFrames = ((item.fadeInMs * sampleRate) / 1_000L).toInt().coerceAtLeast(0)
            val fadeOutFrames = ((item.fadeOutMs * sampleRate) / 1_000L).toInt().coerceAtLeast(0)
            val fadeOutStart = (itemFrames - fadeOutFrames).coerceAtLeast(0)

            for (f in 0 until itemFrames) {
                val destFrame = startFrame + f
                if (destFrame < 0 || destFrame >= totalFrames) continue

                var env = item.volume.coerceIn(0f, 2f)
                if (fadeInFrames > 0 && f < fadeInFrames) {
                    env *= (f.toFloat() / fadeInFrames.toFloat()).coerceIn(0f, 1f)
                }
                if (fadeOutFrames > 0 && f > fadeOutStart) {
                    env *= ((itemFrames - f).coerceAtLeast(0).toFloat() / fadeOutFrames.toFloat()).coerceIn(0f, 1f)
                }

                val srcIdx = f * TARGET_CHANNELS
                val dstIdx = destFrame * TARGET_CHANNELS
                mixBuffer[dstIdx] += decoded[srcIdx] * env
                mixBuffer[dstIdx + 1] += decoded[srcIdx + 1] * env
            }
            mixedAny = true
        }

        if (!mixedAny || isCancelledCheck()) return null

        val stemDir = File(context.cacheDir, "export_stems").apply { if (!exists()) mkdirs() }
        val outFile = File(stemDir, "mix_stem_${System.currentTimeMillis()}.wav")
        writeStereoWav(outFile, mixBuffer, sampleRate)
        return outFile
    }

    private fun decodeAudioToStereoFloat(
        context: Context,
        uriString: String,
        targetSampleRate: Int,
        maxDurationMs: Long,
        isCancelledCheck: () -> Boolean,
    ): FloatArray? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file" && uri.path != null) {
                extractor.setDataSource(uri.path!!)
            } else {
                extractor.setDataSource(context, uri, null)
            }

            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) return null

            extractor.selectTrack(audioTrackIndex)
            val mime = audioFormat.getString(MediaFormat.KEY_MIME) ?: return null
            var srcSampleRate = audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var srcChannels = audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(audioFormat, null, null, 0)
            codec.start()

            val pcmOut = ByteArrayOutputStream()
            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val maxUs = (maxDurationMs + 100L) * 1_000L

            while (!outputDone && !isCancelledCheck()) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx) ?: continue
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        val sampleTimeUs = extractor.sampleTime
                        if (sampleSize < 0 || sampleTimeUs > maxUs) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, sampleTimeUs, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            val chunk = ByteArray(bufferInfo.size)
                            outBuf.position(bufferInfo.offset)
                            outBuf.get(chunk)
                            pcmOut.write(chunk)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFmt = codec.outputFormat
                        if (newFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            srcSampleRate = newFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            srcChannels = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                }
            }

            val rawBytes = pcmOut.toByteArray()
            if (rawBytes.size < 4) return null

            val shortBuf = ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            val totalShorts = shortBuf.remaining()
            val srcFrames = totalShorts / srcChannels.coerceAtLeast(1)
            if (srcFrames <= 0) return null

            val dstFrames = ((srcFrames.toLong() * targetSampleRate) / srcSampleRate.coerceAtLeast(8_000))
                .toInt()
                .coerceAtLeast(1)
                .coerceAtMost(((maxDurationMs * targetSampleRate) / 1_000L).toInt().coerceAtLeast(1))

            val stereo = FloatArray(dstFrames * TARGET_CHANNELS)
            val ratio = srcSampleRate.toDouble() / targetSampleRate.toDouble()
            for (df in 0 until dstFrames) {
                val sfPos = df * ratio
                val sf0 = sfPos.toInt().coerceIn(0, srcFrames - 1)
                val sf1 = (sf0 + 1).coerceIn(0, srcFrames - 1)
                val frac = (sfPos - sf0).toFloat()

                val l0 = shortBuf.get(sf0 * srcChannels) / 32768f
                val l1 = shortBuf.get(sf1 * srcChannels) / 32768f
                val r0 = if (srcChannels >= 2) shortBuf.get(sf0 * srcChannels + 1) / 32768f else l0
                val r1 = if (srcChannels >= 2) shortBuf.get(sf1 * srcChannels + 1) / 32768f else l1

                stereo[df * 2] = l0 + (l1 - l0) * frac
                stereo[df * 2 + 1] = r0 + (r1 - r0) * frac
            }
            stereo
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun writeStereoWav(file: File, stereoFloat: FloatArray, sampleRate: Int) {
        val dataBytes = stereoFloat.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(TARGET_CHANNELS.toShort())
            putInt(sampleRate)
            putInt(sampleRate * TARGET_CHANNELS * 2)
            putShort((TARGET_CHANNELS * 2).toShort())
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }
        FileOutputStream(file).use { fos ->
            fos.write(header.array())
            val chunkShorts = 8192
            val byteBuf = ByteBuffer.allocate(chunkShorts * 2).order(ByteOrder.LITTLE_ENDIAN)
            var idx = 0
            while (idx < stereoFloat.size) {
                byteBuf.clear()
                val count = min(chunkShorts, stereoFloat.size - idx)
                for (i in 0 until count) {
                    val sample = stereoFloat[idx + i]
                    // Smooth tanh limiter prevents clipping when multiple tracks overlap
                    val limited = if (abs(sample) > 0.92f) tanh(sample.toDouble()).toFloat() else sample
                    val s16 = (limited * 32767f).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    byteBuf.putShort(s16.toShort())
                }
                fos.write(byteBuf.array(), 0, count * 2)
                idx += count
            }
        }
    }
}

/**
 * GPU-composited Media3 [BitmapOverlay] rendering synchronized:
 * - Picture-in-Picture Overlays (TrackType.OVERLAY)
 * - Styled Text & Auto Captions/Subtitles with bundled TTF fonts & keyframe animations (TrackType.TEXT)
 * - Studio Stickers with animations (TrackType.STICKER)
 * - Transition fade/flash/wipe/light-leak passes & creative VHS/Glitch/Vignette/Neon VFX overlays
 *
 * Uses double-buffered reusable bitmaps so GPU texture uploads happen cleanly with zero per-frame allocations.
 */
@OptIn(UnstableApi::class)
private class TimelineCompositeOverlay private constructor(
    private val overlayWidth: Int,
    private val overlayHeight: Int,
    private val clipTimelineWindows: List<ClipTimelineWindow>,
    private val visualTrackItems: List<TimelineTrackItemEntity>,
    private val preloadedOverlayBitmaps: Map<Long, Bitmap>,
    private val preloadedTypefaces: Map<String, Typeface>,
    private val outroStartMs: Long,
    private val outroConfig: OutroConfig,
) : BitmapOverlay() {

    private data class ClipTimelineWindow(
        val clip: MediaClipEntity,
        val startMs: Long,
        val endMs: Long,
        val index: Int,
    )

    val hasDynamicContent: Boolean = outroConfig.enabled ||
        visualTrackItems.isNotEmpty() ||
        clipTimelineWindows.any { win ->
            (win.index > 0 && TransitionType.fromId(win.clip.transitionType) != TransitionType.NONE) ||
                win.clip.effectId != "none" ||
                StudioEffectsCatalog.filterById(win.clip.filterId).vignetteStrength > 0.01f ||
                win.clip.opacity < 0.98f
        }

    private val emptyBitmap: Bitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
    private val bufferA: Bitmap = Bitmap.createBitmap(overlayWidth, overlayHeight, Bitmap.Config.ARGB_8888)
    private val bufferB: Bitmap = Bitmap.createBitmap(overlayWidth, overlayHeight, Bitmap.Config.ARGB_8888)
    private val canvasA = Canvas(bufferA)
    private val canvasB = Canvas(bufferB)
    private var useA = true

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        if (!hasDynamicContent) return emptyBitmap

        val timeMs = (presentationTimeUs / 1_000L).coerceAtLeast(0L)

        // Render animated NCC PRO / ARIF SKP branded outro frames cleanly after the last clip
        if (outroConfig.enabled && outroConfig.durationMs > 0L && timeMs >= outroStartMs) {
            val outroElapsed = (timeMs - outroStartMs).coerceIn(0L, outroConfig.durationMs)
            val progress = (outroElapsed.toFloat() / outroConfig.durationMs.toFloat()).coerceIn(0f, 1f)
            val targetBitmap = if (useA) bufferA else bufferB
            val canvas = if (useA) canvasA else canvasB
            useA = !useA
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            OutroFramePainter.drawFrame(
                canvas = canvas,
                width = overlayWidth,
                height = overlayHeight,
                progress = progress,
                config = outroConfig,
                primaryTypeface = preloadedTypefaces[StudioFont.SPACE_GROTESK.id],
                subtitleTypeface = preloadedTypefaces[StudioFont.PLUS_JAKARTA.id],
            )
            return targetBitmap
        }

        val activeClipWin = clipTimelineWindows.firstOrNull { timeMs in it.startMs..it.endMs }
        val activeItems = visualTrackItems.filter { timeMs in it.startMs..it.endMs }

        val needsClipPass = activeClipWin != null && (
            (activeClipWin.index > 0 &&
                TransitionType.fromId(activeClipWin.clip.transitionType) != TransitionType.NONE &&
                (timeMs - activeClipWin.startMs) < activeClipWin.clip.transitionDurationMs) ||
                activeClipWin.clip.effectId != "none" ||
                StudioEffectsCatalog.filterById(activeClipWin.clip.filterId).vignetteStrength > 0.01f ||
                activeClipWin.clip.opacity < 0.98f
            )

        if (activeItems.isEmpty() && !needsClipPass) {
            return emptyBitmap
        }

        val targetBitmap = if (useA) bufferA else bufferB
        val canvas = if (useA) canvasA else canvasB
        useA = !useA

        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        // 1. Clip FX, Opacity & Visual Transition overlays
        if (activeClipWin != null && needsClipPass) {
            drawClipEffectsAndTransitions(canvas, activeClipWin, timeMs)
        }

        // 2. Picture-in-Picture Overlays (bottom layer above main video)
        activeItems.filter { it.trackType == TrackType.OVERLAY.id }.forEach { item ->
            drawImageOverlay(canvas, item)
        }

        // 3. Stickers
        activeItems.filter { it.trackType == TrackType.STICKER.id }.forEach { item ->
            drawStickerOverlay(canvas, item, timeMs)
        }

        // 4. Text & Subtitles / Auto Captions (top layer)
        activeItems.filter { it.trackType == TrackType.TEXT.id }.forEach { item ->
            drawTextOverlay(canvas, item, timeMs)
        }

        return targetBitmap
    }

    override fun release() {
        super.release()
        runCatching { if (!emptyBitmap.isRecycled) emptyBitmap.recycle() }
        runCatching { if (!bufferA.isRecycled) bufferA.recycle() }
        runCatching { if (!bufferB.isRecycled) bufferB.recycle() }
        preloadedOverlayBitmaps.values.forEach { bmp ->
            runCatching { if (!bmp.isRecycled) bmp.recycle() }
        }
    }

    private fun drawClipEffectsAndTransitions(
        canvas: Canvas,
        win: ClipTimelineWindow,
        timeMs: Long,
    ) {
        val w = overlayWidth.toFloat()
        val h = overlayHeight.toFloat()
        val clip = win.clip
        val localMs = (timeMs - win.startMs).coerceAtLeast(0L)

        // Clip opacity dim
        if (clip.opacity < 0.98f) {
            val dimAlpha = ((1f - clip.opacity.coerceIn(0f, 1f)) * 255f).roundToInt()
            fillPaint.shader = null
            fillPaint.color = Color.argb(dimAlpha, 0, 0, 0)
            canvas.drawRect(0f, 0f, w, h, fillPaint)
        }

        // Filter vignette
        val filterVignette = StudioEffectsCatalog.filterById(clip.filterId).vignetteStrength *
            clip.filterIntensity.coerceIn(0f, 1f)
        val effectVignette = if (clip.effectId == "blur_focus") 0.65f * clip.effectIntensity else 0f
        val totalVignette = max(filterVignette, effectVignette).coerceIn(0f, 0.85f)
        if (totalVignette > 0.02f) {
            fillPaint.shader = RadialGradient(
                w * 0.5f,
                h * 0.5f,
                max(w, h) * 0.72f,
                intArrayOf(Color.TRANSPARENT, Color.argb((totalVignette * 210f).roundToInt(), 0, 0, 0)),
                floatArrayOf(0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, fillPaint)
            fillPaint.shader = null
        }

        // Creative VFX overlays (VHS, Glitch, AI Neon, Portrait Glow)
        val intensity = clip.effectIntensity.coerceIn(0.1f, 1f)
        when (clip.effectId) {
            "vhs_1994", "vhs_camcorder" -> {
                fillPaint.color = Color.argb((42 * intensity).roundToInt(), 0, 0, 0)
                val step = max(4f, h / 110f)
                var y = ((timeMs / 25L) % step.toInt().coerceAtLeast(2)).toFloat()
                while (y < h) {
                    canvas.drawRect(0f, y, w, y + step * 0.42f, fillPaint)
                    y += step
                }
                // Camcorder OSD badge
                textPaint.typeface = preloadedTypefaces[StudioFont.JETBRAINS_MONO.id] ?: Typeface.MONOSPACE
                textPaint.textSize = h * 0.032f
                textPaint.color = Color.argb((215 * intensity).roundToInt(), 245, 255, 240)
                val label = if (clip.effectId == "vhs_1994") "▶ PLAY  SP" else "● REC  DV"
                canvas.drawText(label, w * 0.05f, h * 0.08f, textPaint)
            }
            "glitch_rgb", "glitch_signal" -> {
                val seed = (timeMs / 70L).toInt()
                val bandCount = 4
                for (b in 0 until bandCount) {
                    val yFrac = (((seed * 37 + b * 29) % 85) + 5) / 100f
                    val bandH = h * (0.015f + ((seed + b) % 3) * 0.012f)
                    fillPaint.color = if (b % 2 == 0) {
                        Color.argb((75 * intensity).roundToInt(), 0, 229, 255)
                    } else {
                        Color.argb((75 * intensity).roundToInt(), 255, 77, 109)
                    }
                    canvas.drawRect(0f, h * yFrac, w, h * yFrac + bandH, fillPaint)
                }
            }
            "ai_neon_edge" -> {
                strokePaint.strokeWidth = max(6f, min(w, h) * 0.016f)
                strokePaint.color = Color.argb((150 * intensity).roundToInt(), 41, 121, 255)
                canvas.drawRect(strokePaint.strokeWidth * 0.5f, strokePaint.strokeWidth * 0.5f, w - strokePaint.strokeWidth * 0.5f, h - strokePaint.strokeWidth * 0.5f, strokePaint)
                strokePaint.strokeWidth = max(3f, min(w, h) * 0.007f)
                strokePaint.color = Color.argb((170 * intensity).roundToInt(), 245, 197, 66)
                canvas.drawRect(w * 0.025f, h * 0.025f, w * 0.975f, h * 0.975f, strokePaint)
            }
            "ai_portrait_glow" -> {
                fillPaint.shader = RadialGradient(
                    w * 0.5f,
                    h * 0.42f,
                    max(w, h) * 0.65f,
                    intArrayOf(Color.argb((68 * intensity).roundToInt(), 255, 200, 115), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(0f, 0f, w, h, fillPaint)
                fillPaint.shader = null
            }
        }

        // Visual Transitions (Fade, Flash, Wipe, Light Leak)
        if (win.index > 0 && localMs < clip.transitionDurationMs) {
            val trans = TransitionType.fromId(clip.transitionType)
            val p = (localMs.toFloat() / clip.transitionDurationMs.coerceAtLeast(100L).toFloat()).coerceIn(0f, 1f)
            val inv = 1f - p
            when (trans) {
                TransitionType.FADE_BLACK, TransitionType.DISSOLVE -> {
                    fillPaint.color = Color.argb((inv * 235f).roundToInt(), 0, 0, 0)
                    canvas.drawRect(0f, 0f, w, h, fillPaint)
                }
                TransitionType.FLASH_WHITE -> {
                    val flash = sin(p * PI).toFloat().coerceIn(0f, 1f)
                    fillPaint.color = Color.argb((flash * 245f).roundToInt(), 255, 255, 255)
                    canvas.drawRect(0f, 0f, w, h, fillPaint)
                }
                TransitionType.GLITCH_CUT -> {
                    val burst = sin(p * PI).toFloat().coerceIn(0f, 1f)
                    fillPaint.color = Color.argb((burst * 140f).roundToInt(), 0, 229, 255)
                    canvas.drawRect(0f, h * 0.28f, w, h * 0.36f, fillPaint)
                    fillPaint.color = Color.argb((burst * 140f).roundToInt(), 255, 77, 109)
                    canvas.drawRect(0f, h * 0.62f, w, h * 0.70f, fillPaint)
                }
                else -> Unit
            }
        }
    }

    private fun drawImageOverlay(canvas: Canvas, item: TimelineTrackItemEntity) {
        val bmp = preloadedOverlayBitmaps[item.id] ?: return
        if (bmp.isRecycled) return

        val cx = overlayWidth * item.posX.coerceIn(0.05f, 0.95f)
        val cy = overlayHeight * item.posY.coerceIn(0.05f, 0.95f)
        val baseSpan = min(overlayWidth, overlayHeight) * 0.38f * item.scale.coerceIn(0.25f, 2.8f)
        val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
        val drawW = if (aspect >= 1f) baseSpan else baseSpan * aspect
        val drawH = if (aspect >= 1f) baseSpan / aspect else baseSpan

        canvas.save()
        canvas.translate(cx, cy)
        if (abs(item.rotationDegrees) > 0.1f) {
            canvas.rotate(item.rotationDegrees)
        }
        val dst = RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)
        canvas.drawBitmap(bmp, null, dst, bitmapPaint)
        canvas.restore()
    }

    private fun drawStickerOverlay(canvas: Canvas, item: TimelineTrackItemEntity, timeMs: Long) {
        val anim = computeOverlayAnimation(item, timeMs)
        val catalogItem = StudioStickerCatalog.items.firstOrNull {
            it.id == item.content || it.glyph == item.content
        }
        val glyphText = catalogItem?.glyph ?: item.content.ifBlank { item.label }
        val accentColor = (catalogItem?.accentArgb ?: 0xFFF5C542L).toInt()

        val cx = overlayWidth * item.posX.coerceIn(0.08f, 0.92f) + anim.offsetX * overlayWidth
        val cy = overlayHeight * item.posY.coerceIn(0.08f, 0.92f) + anim.offsetY * overlayHeight
        val textSizePx = overlayHeight * 0.042f * item.scale.coerceIn(0.4f, 2.5f) * anim.scale

        textPaint.typeface = preloadedTypefaces[StudioFont.SPACE_GROTESK.id] ?: Typeface.DEFAULT_BOLD
        textPaint.textSize = textSizePx
        textPaint.color = accentColor
        textPaint.alpha = (255 * anim.alpha).roundToInt().coerceIn(0, 255)
        textPaint.clearShadowLayer()

        val textWidth = textPaint.measureText(glyphText)
        val padH = textSizePx * 0.55f
        val padV = textSizePx * 0.32f
        val rect = RectF(
            -textWidth / 2f - padH,
            -textSizePx / 2f - padV,
            textWidth / 2f + padH,
            textSizePx / 2f + padV,
        )

        canvas.save()
        canvas.translate(cx, cy)
        if (abs(item.rotationDegrees) > 0.1f) canvas.rotate(item.rotationDegrees)

        fillPaint.color = Color.argb((215 * anim.alpha).roundToInt(), 11, 18, 35)
        canvas.drawRoundRect(rect, padV * 1.4f, padV * 1.4f, fillPaint)

        strokePaint.strokeWidth = max(2f, textSizePx * 0.08f)
        strokePaint.color = Color.argb((220 * anim.alpha).roundToInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        canvas.drawRoundRect(rect, padV * 1.4f, padV * 1.4f, strokePaint)

        val baseline = -(textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(glyphText, -textWidth / 2f, baseline, textPaint)
        canvas.restore()
    }

    private fun drawTextOverlay(canvas: Canvas, item: TimelineTrackItemEntity, timeMs: Long) {
        val rawText = item.content.trim()
        if (rawText.isEmpty()) return

        val anim = computeOverlayAnimation(item, timeMs)
        val visibleText = if (TextAnimationType.fromId(item.animationType) == TextAnimationType.TYPEWRITER) {
            val count = (rawText.length * anim.revealFraction).roundToInt().coerceIn(1, rawText.length)
            rawText.take(count)
        } else {
            rawText
        }

        val cx = overlayWidth * item.posX.coerceIn(0.08f, 0.92f) + anim.offsetX * overlayWidth
        val cy = overlayHeight * item.posY.coerceIn(0.08f, 0.92f) + anim.offsetY * overlayHeight

        // Scale typography proportionally from preview height (~220dp) to output canvas height
        val scaledTextPx = (item.fontSizeSp.coerceIn(11f, 52f) / 220f) * overlayHeight *
            item.scale.coerceIn(0.4f, 2.5f) * anim.scale
        val maxTextWidth = (overlayWidth * 0.86f).roundToInt().coerceAtLeast(120)

        textPaint.typeface = preloadedTypefaces[item.fontId] ?: Typeface.DEFAULT_BOLD
        textPaint.textSize = scaledTextPx
        textPaint.style = Paint.Style.FILL
        val baseColor = item.textColorArgb.toInt()
        textPaint.color = Color.argb(
            (Color.alpha(baseColor) * anim.alpha).roundToInt().coerceIn(0, 255),
            Color.red(baseColor),
            Color.green(baseColor),
            Color.blue(baseColor),
        )
        if (item.shadowEnabled) {
            textPaint.setShadowLayer(scaledTextPx * 0.16f, 0f, scaledTextPx * 0.08f, Color.argb((190 * anim.alpha).roundToInt(), 0, 0, 0))
        } else {
            textPaint.clearShadowLayer()
        }

        val layout = StaticLayout.Builder.obtain(visibleText, 0, visibleText.length, textPaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.12f)
            .setIncludePad(false)
            .build()

        var maxLineWidth = 0f
        for (i in 0 until layout.lineCount) {
            maxLineWidth = max(maxLineWidth, layout.getLineWidth(i))
        }
        val boxW = maxLineWidth.coerceAtLeast(scaledTextPx)
        val boxH = layout.height.toFloat()
        val padH = scaledTextPx * 0.45f
        val padV = scaledTextPx * 0.28f

        canvas.save()
        canvas.translate(cx, cy)
        if (abs(item.rotationDegrees) > 0.1f) {
            canvas.rotate(item.rotationDegrees)
        }

        // Background pill
        if (item.bgAlpha > 0.02f) {
            val bg = item.bgColorArgb.toInt()
            fillPaint.shader = null
            fillPaint.color = Color.argb(
                (item.bgAlpha.coerceIn(0f, 1f) * anim.alpha * 255f).roundToInt().coerceIn(0, 255),
                Color.red(bg),
                Color.green(bg),
                Color.blue(bg),
            )
            val bgRect = RectF(
                -boxW / 2f - padH,
                -boxH / 2f - padV,
                boxW / 2f + padH,
                boxH / 2f + padV,
            )
            canvas.drawRoundRect(bgRect, scaledTextPx * 0.34f, scaledTextPx * 0.34f, fillPaint)
        }

        canvas.translate(-maxTextWidth / 2f, -boxH / 2f)

        // Stroke pass first if enabled
        if (item.strokeWidth > 0.2f) {
            val strokeTextPaint = TextPaint(textPaint).apply {
                style = Paint.Style.STROKE
                strokeJoin = Paint.Join.ROUND
                strokeWidth = (item.strokeWidth / 220f) * overlayHeight * 1.4f
                val sc = item.strokeColorArgb.toInt()
                color = Color.argb(
                    (255 * anim.alpha).roundToInt().coerceIn(0, 255),
                    Color.red(sc),
                    Color.green(sc),
                    Color.blue(sc),
                )
                clearShadowLayer()
            }
            val strokeLayout = StaticLayout.Builder.obtain(visibleText, 0, visibleText.length, strokeTextPaint, maxTextWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0f, 1.12f)
                .setIncludePad(false)
                .build()
            strokeLayout.draw(canvas)
        }

        layout.draw(canvas)
        canvas.restore()
    }

    private data class AnimTransform(
        val alpha: Float = 1f,
        val scale: Float = 1f,
        val offsetX: Float = 0f,
        val offsetY: Float = 0f,
        val revealFraction: Float = 1f,
    )

    private fun computeOverlayAnimation(item: TimelineTrackItemEntity, timeMs: Long): AnimTransform {
        val elapsed = (timeMs - item.startMs).coerceAtLeast(0L)
        val remaining = (item.endMs - timeMs).coerceAtLeast(0L)
        val animDur = min(420L, item.durationMs / 2L).coerceAtLeast(120L)
        val t = (elapsed.toFloat() / animDur.toFloat()).coerceIn(0f, 1f)
        val eased = 1f - (1f - t) * (1f - t) * (1f - t)
        val fadeOut = if (remaining < 180L) (remaining / 180f).coerceIn(0f, 1f) else 1f

        return when (TextAnimationType.fromId(item.animationType)) {
            TextAnimationType.NONE -> AnimTransform()
            TextAnimationType.FADE_IN -> AnimTransform(alpha = eased * fadeOut)
            TextAnimationType.POP_BOUNCE -> {
                val overshoot = if (t < 0.7f) (t / 0.7f) * 1.14f else 1.14f - ((t - 0.7f) / 0.3f) * 0.14f
                AnimTransform(alpha = min(1f, t * 2f) * fadeOut, scale = overshoot.coerceAtLeast(0.2f))
            }
            TextAnimationType.SLIDE_UP -> AnimTransform(alpha = eased * fadeOut, offsetY = (1f - eased) * 0.08f)
            TextAnimationType.SLIDE_LEFT -> AnimTransform(alpha = eased * fadeOut, offsetX = (1f - eased) * 0.10f)
            TextAnimationType.TYPEWRITER -> {
                val revealWindow = min(1_100L, (item.durationMs * 0.7f).toLong()).coerceAtLeast(250L)
                val frac = (elapsed.toFloat() / revealWindow.toFloat()).coerceIn(0.05f, 1f)
                AnimTransform(alpha = fadeOut, revealFraction = frac)
            }
            TextAnimationType.ZOOM_IN -> AnimTransform(alpha = eased * fadeOut, scale = 0.65f + 0.35f * eased)
            TextAnimationType.GLOW_PULSE -> {
                val pulse = 1f + (sin((elapsed / 1000.0) * 6.0) * 0.05).toFloat()
                AnimTransform(alpha = fadeOut, scale = pulse)
            }
        }
    }

    companion object {
        fun create(
            context: Context,
            clips: List<MediaClipEntity>,
            trackItems: List<TimelineTrackItemEntity>,
            outputWidth: Int,
            outputHeight: Int,
            outroStartMs: Long = 0L,
            outroConfig: OutroConfig = OutroConfig.defaultConfig(),
        ): TimelineCompositeOverlay {
            // Cap internal overlay raster at 1280px long edge so 4K export stays crisp & memory-safe
            val longEdge = max(outputWidth, outputHeight).coerceAtLeast(1)
            val scale = if (longEdge > 1280) 1280f / longEdge.toFloat() else 1f
            val ovW = ((outputWidth * scale).roundToInt() / 2) * 2
            val ovH = ((outputHeight * scale).roundToInt() / 2) * 2

            var cursor = 0L
            val windows = clips.mapIndexed { idx, clip ->
                val dur = clip.durationMs.coerceAtLeast(300L)
                val w = ClipTimelineWindow(clip = clip, startMs = cursor, endMs = cursor + dur, index = idx)
                cursor += dur
                w
            }

            val visualItems = trackItems.filter {
                it.trackType == TrackType.TEXT.id ||
                    it.trackType == TrackType.STICKER.id ||
                    it.trackType == TrackType.OVERLAY.id
            }

            val preloadedBitmaps = mutableMapOf<Long, Bitmap>()
            visualItems.filter { it.trackType == TrackType.OVERLAY.id }.forEach { item ->
                decodeScaledOverlayBitmap(context, item.content, maxDim = 640)?.let { bmp ->
                    preloadedBitmaps[item.id] = bmp
                }
            }

            val preloadedFonts = mutableMapOf<String, Typeface>()
            StudioFont.entries.forEach { font ->
                runCatching { ResourcesCompat.getFont(context, font.fontRes) }.getOrNull()?.let { tf ->
                    preloadedFonts[font.id] = tf
                }
            }

            return TimelineCompositeOverlay(
                overlayWidth = ovW.coerceAtLeast(256),
                overlayHeight = ovH.coerceAtLeast(256),
                clipTimelineWindows = windows,
                visualTrackItems = visualItems,
                preloadedOverlayBitmaps = preloadedBitmaps,
                preloadedTypefaces = preloadedFonts,
                outroStartMs = if (outroStartMs > 0L) outroStartMs else cursor,
                outroConfig = outroConfig,
            )
        }

        private fun decodeScaledOverlayBitmap(context: Context, uriStr: String, maxDim: Int): Bitmap? {
            return runCatching {
                val uri = Uri.parse(uriStr)
                val openStream = {
                    if (uri.scheme == "file" && uri.path != null) {
                        FileInputStream(uri.path!!)
                    } else {
                        context.contentResolver.openInputStream(uri)
                    }
                }
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                openStream()?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
                val rawW = boundsOpts.outWidth
                val rawH = boundsOpts.outHeight
                if (rawW <= 0 || rawH <= 0) return null

                var sample = 1
                while (rawW / sample > maxDim || rawH / sample > maxDim) sample *= 2
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                openStream()?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            }.getOrNull()
        }
    }
}

/**
 * Play-policy compliant Gallery saver & FileProvider intent helper (zero storage permissions on API 29+).
 */
object ExportMediaStoreHelper {

    suspend fun saveVideoToGallery(
        context: Context,
        sourceFile: File,
        displayName: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(sourceFile.exists() && sourceFile.length() > 0L) {
                "Exported video file is no longer available on disk."
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/NCC Pro")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val itemUri = resolver.insert(collection, values)
                    ?: error("Could not create MediaStore gallery entry.")
                try {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        FileInputStream(sourceFile).use { input ->
                            input.copyTo(out, bufferSize = 64 * 1024)
                        }
                    } ?: error("Failed to write video bytes to Gallery.")
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)
                    itemUri.toString()
                } catch (t: Throwable) {
                    runCatching { resolver.delete(itemUri, null, null) }
                    throw t
                }
            } else {
                val moviesDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
                    ?: File(context.filesDir, "exports")
                val destDir = File(moviesDir, "NCC Pro").apply { if (!exists()) mkdirs() }
                val destFile = File(destDir, displayName)
                sourceFile.copyTo(destFile, overwrite = true)
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(destFile.absolutePath),
                    arrayOf("video/mp4"),
                    null,
                )
                Uri.fromFile(destFile).toString()
            }
        }
    }

    fun resolveShareableUri(context: Context, outputUriString: String, galleryUriString: String = ""): Uri? {
        if (galleryUriString.startsWith("content://")) {
            return Uri.parse(galleryUriString)
        }
        val parsed = Uri.parse(outputUriString)
        if (parsed.scheme == "content") return parsed
        val path = parsed.path ?: return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    }

    fun buildOpenVideoIntent(context: Context, outputUriString: String, galleryUriString: String = ""): Intent? {
        val uri = resolveShareableUri(context, outputUriString, galleryUriString) ?: return null
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "video/mp4")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildShareVideoIntent(
        context: Context,
        outputUriString: String,
        galleryUriString: String = "",
        title: String,
    ): Intent? {
        val uri = resolveShareableUri(context, outputUriString, galleryUriString) ?: return null
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, "Exported with NCC Pro")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Share $title").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
