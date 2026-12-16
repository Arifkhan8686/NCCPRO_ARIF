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

        val enforcedSettings = settings.copy(outroConfig = settings.outroConfig.enforced())
        val outDims = enforcedSettings.resolveOutputDimensions()
        val exportDir = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }
        val sanitizedTitle = input.projectTitle
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .take(28)
            .ifBlank { "NCC_Pro_Video" }
        val fileName = "${sanitizedTitle}_${enforcedSettings.resolution.shortLabel}_${enforcedSettings.fps}fps_${System.currentTimeMillis()}.${enforcedSettings.format.containerExtension}"
        val outFile = File(exportDir, fileName)
        activeOutputFile = outFile

        // Step 1: Pre-mix secondary audio tracks (Music, Voice, SFX, Extracted) on background IO thread
        val secondaryAudioItems = input.trackItems.filter {
            it.trackType == TrackType.AUDIO.id && !it.isMuted && it.content.isNotBlank()
        }
        val cleanSourceClips = orderedClips.filterNot { it.uri.contains("outro_carrier_") }
        val mainClipsDurationMs = cleanSourceClips.sumOf { it.durationMs.coerceAtLeast(300L) }
        val outroDurationMs = OutroConfig.MANDATORY_DURATION_MS
        val effectiveDurationMs = mainClipsDurationMs.coerceAtLeast(500L) + outroDurationMs

        var mixedStemFile: File? = null
        if (secondaryAudioItems.isNotEmpty()) {
            callback.onStageChanged("Mixing ${secondaryAudioItems.size} audio track(s)…", 0.05f)
            mixedStemFile = withContext(Dispatchers.IO) {
                TimelineAudioMixer.mixSecondaryTracksToWav(
                    context = context,
                    audioItems = secondaryAudioItems,
                    // Pad clean silence through the mandatory 3s outro so audio & video EOS stay perfectly synced
                    totalDurationMs = effectiveDurationMs.coerceAtLeast(500L),
                    isCancelledCheck = { isCancelled },
                )
            }
            tempAudioStemFile = mixedStemFile
            if (isCancelled) {
                cleanupTempFiles(deleteOutput = true)
                return
            }
        }

        // Step 2: Launch primary Media3 Transformer pass with automatic safe MediaCodec fallback on frame-processing errors
        launchRenderPass(
            orderedClips = cleanSourceClips,
            trackItems = input.trackItems,
            mixedStemFile = mixedStemFile,
            mainClipsDurationMs = mainClipsDurationMs,
            effectiveDurationMs = effectiveDurationMs,
            outFile = outFile,
            fileName = fileName,
            passSettings = enforcedSettings,
            isFallbackPass = false,
            callback = callback,
        )
    }

    private suspend fun launchRenderPass(
        orderedClips: List<MediaClipEntity>,
        trackItems: List<TimelineTrackItemEntity>,
        mixedStemFile: File?,
        mainClipsDurationMs: Long,
        effectiveDurationMs: Long,
        outFile: File,
        fileName: String,
        passSettings: ExportSettings,
        isFallbackPass: Boolean,
        callback: RenderProgressCallback,
    ) {
        val enforcedOutro = passSettings.outroConfig.enforced()
        val outDims = passSettings.resolveOutputDimensions()
        val evenW = ExportSettings.alignEven(outDims.width).coerceAtLeast(256)
        val evenH = ExportSettings.alignEven(outDims.height).coerceAtLeast(256)
        val alignedDims = ExportDimensions(width = evenW, height = evenH)

        callback.onStageChanged(
            if (isFallbackPass) {
                "Switching to Safe Compatibility Encoder (${passSettings.resolution.shortLabel} @ ${passSettings.fps} FPS)…"
            } else {
                "Preparing multi-track visual layers & mandatory 3s outro…"
            },
            0.12f,
        )

        val outroCarrierFile: File = withContext(Dispatchers.IO) {
            OutroFramePainter.ensureOutroCarrierPng(
                context = context,
                style = enforcedOutro.backgroundStyle,
                targetWidth = evenW,
                targetHeight = evenH,
            )
        }

        val compositeOverlay = withContext(Dispatchers.IO) {
            TimelineCompositeOverlay.create(
                context = context,
                clips = orderedClips,
                trackItems = trackItems,
                outputWidth = evenW,
                outputHeight = evenH,
                outroStartMs = mainClipsDurationMs,
                outroConfig = enforcedOutro,
            )
        }
        activeOverlay = compositeOverlay
        if (isCancelled) {
            compositeOverlay.release()
            activeOverlay = null
            cleanupTempFiles(deleteOutput = true)
            return
        }

        withContext(Dispatchers.Main) {
            if (isCancelled) {
                compositeOverlay.release()
                activeOverlay = null
                cleanupTempFiles(deleteOutput = true)
                return@withContext
            }

            try {
                if (outFile.exists()) {
                    runCatching { outFile.delete() }
                }

                val composition = buildComposition(
                    orderedClips = orderedClips,
                    mixedAudioStemFile = mixedStemFile,
                    compositeOverlay = compositeOverlay,
                    outroCarrierFile = outroCarrierFile,
                    outDims = alignedDims,
                    settings = passSettings,
                    isSafeFallback = isFallbackPass,
                )

                val encoderFactory = DefaultEncoderFactory.Builder(context)
                    .setRequestedVideoEncoderSettings(
                        VideoEncoderSettings.Builder()
                            .setBitrate(passSettings.videoBitrateBps)
                            .build()
                    )
                    .setEnableFallback(true)
                    .build()

                val listener = object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        stopProgressPolling()
                        activeTransformer = null
                        runCatching { compositeOverlay.release() }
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
                            callback.onError("Export produced an empty file. Please try H.264 or 1080p.", null)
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
                                width = exportResult.width.takeIf { it > 0 } ?: alignedDims.width,
                                height = exportResult.height.takeIf { it > 0 } ?: alignedDims.height,
                                averageVideoBitrateBps = exportResult.averageVideoBitrate.takeIf { it > 0 }
                                    ?: passSettings.videoBitrateBps,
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
                        runCatching { compositeOverlay.release() }
                        activeOverlay = null
                        runCatching { if (outFile.exists()) outFile.delete() }

                        if (isCancelled) {
                            cleanupTempFiles(deleteOutput = true)
                            return
                        }

                        val isRetryableFrameOrCodecError = !isFallbackPass && (
                            exportException.errorCode == ExportException.ERROR_CODE_VIDEO_FRAME_PROCESSING_FAILED ||
                                exportException.errorCode == ExportException.ERROR_CODE_ENCODING_FAILED ||
                                exportException.errorCode == ExportException.ERROR_CODE_ENCODER_INIT_FAILED ||
                                exportException.errorCode == ExportException.ERROR_CODE_MUXING_FAILED
                            )

                        if (isRetryableFrameOrCodecError) {
                            val fallbackSettings = buildSafeFallbackSettings(passSettings)
                            mainHandler.post {
                                if (isCancelled) {
                                    cleanupTempFiles(deleteOutput = true)
                                    return@post
                                }
                                launchFallbackSync(
                                    orderedClips = orderedClips,
                                    trackItems = trackItems,
                                    mixedStemFile = mixedStemFile,
                                    mainClipsDurationMs = mainClipsDurationMs,
                                    effectiveDurationMs = effectiveDurationMs,
                                    outFile = outFile,
                                    fileName = fileName,
                                    fallbackSettings = fallbackSettings,
                                    callback = callback,
                                )
                            }
                            return
                        }

                        cleanupTempFiles(deleteOutput = true)
                        callback.onError(mapExportException(exportException, passSettings), exportException)
                    }
                }

                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(passSettings.format.videoMimeType)
                    .setAudioMimeType(passSettings.format.audioMimeType)
                    .setEncoderFactory(encoderFactory)
                    .addListener(listener)
                    .build()

                activeTransformer = transformer
                callback.onStageChanged(
                    "Encoding ${passSettings.resolution.shortLabel} (${alignedDims.label}) @ ${passSettings.fps} FPS…",
                    0.15f,
                )
                transformer.start(composition, outFile.absolutePath)
                startProgressPolling(transformer, passSettings, callback)
            } catch (oom: OutOfMemoryError) {
                runCatching { compositeOverlay.release() }
                activeOverlay = null
                cleanupTempFiles(deleteOutput = true)
                callback.onError(
                    "Insufficient memory for ${passSettings.resolution.label} export. Try 1080p or 720p and close background apps.",
                    oom,
                )
            } catch (t: Throwable) {
                runCatching { compositeOverlay.release() }
                activeOverlay = null
                cleanupTempFiles(deleteOutput = true)
                callback.onError(
                    t.message?.takeIf { it.isNotBlank() } ?: "Failed to start Media3 video rendering pipeline.",
                    t,
                )
            }
        }
    }

    /**
     * Dispatches the single safe MediaCodec compatibility retry when a device encoder
     * (e.g. MediaTek c2.mtk.avc.encoder on 4K portrait 2160x3840) rejects Pass 1 frame processing.
     */
    private fun launchFallbackSync(
        orderedClips: List<MediaClipEntity>,
        trackItems: List<TimelineTrackItemEntity>,
        mixedStemFile: File?,
        mainClipsDurationMs: Long,
        effectiveDurationMs: Long,
        outFile: File,
        fileName: String,
        fallbackSettings: ExportSettings,
        callback: RenderProgressCallback,
    ) {
        val fallbackDims = fallbackSettings.resolveOutputDimensions()
        val evenW = ExportSettings.alignEven(fallbackDims.width).coerceAtLeast(256)
        val evenH = ExportSettings.alignEven(fallbackDims.height).coerceAtLeast(256)
        val alignedDims = ExportDimensions(evenW, evenH)
        val enforcedOutro = fallbackSettings.outroConfig.enforced()

        callback.onStageChanged(
            "Applying safe MediaCodec fallback (${fallbackSettings.resolution.shortLabel} · ${fallbackSettings.fps} FPS)…",
            0.16f,
        )

        val outroCarrierFile = OutroFramePainter.ensureOutroCarrierPng(
            context = context,
            style = enforcedOutro.backgroundStyle,
            targetWidth = evenW,
            targetHeight = evenH,
        )
        val overlay = TimelineCompositeOverlay.create(
            context = context,
            clips = orderedClips,
            trackItems = trackItems,
            outputWidth = evenW,
            outputHeight = evenH,
            outroStartMs = mainClipsDurationMs,
            outroConfig = enforcedOutro,
        )
        activeOverlay = overlay

        try {
            val composition = buildComposition(
                orderedClips = orderedClips,
                mixedAudioStemFile = mixedStemFile,
                compositeOverlay = overlay,
                outroCarrierFile = outroCarrierFile,
                outDims = alignedDims,
                settings = fallbackSettings,
                isSafeFallback = true,
            )

            val encoderFactory = DefaultEncoderFactory.Builder(context)
                .setRequestedVideoEncoderSettings(
                    VideoEncoderSettings.Builder()
                        .setBitrate(fallbackSettings.videoBitrateBps)
                        .build()
                )
                .setEnableFallback(true)
                .build()

            val listener = object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    stopProgressPolling()
                    activeTransformer = null
                    runCatching { overlay.release() }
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
                        callback.onError("Safe fallback export produced an empty file. Please retry with 720p H.264.", null)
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
                            width = exportResult.width.takeIf { it > 0 } ?: alignedDims.width,
                            height = exportResult.height.takeIf { it > 0 } ?: alignedDims.height,
                            averageVideoBitrateBps = exportResult.averageVideoBitrate.takeIf { it > 0 }
                                ?: fallbackSettings.videoBitrateBps,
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
                    runCatching { overlay.release() }
                    activeOverlay = null
                    cleanupTempFiles(deleteOutput = true)
                    if (isCancelled) return
                    callback.onError(mapExportException(exportException, fallbackSettings), exportException)
                }
            }

            val transformer = Transformer.Builder(context)
                .setVideoMimeType(ExportFormat.MP4_H264_AAC.videoMimeType)
                .setAudioMimeType(ExportFormat.MP4_H264_AAC.audioMimeType)
                .setEncoderFactory(encoderFactory)
                .addListener(listener)
                .build()

            activeTransformer = transformer
            transformer.start(composition, outFile.absolutePath)
            startProgressPolling(transformer, fallbackSettings, callback)
        } catch (t: Throwable) {
            runCatching { overlay.release() }
            activeOverlay = null
            cleanupTempFiles(deleteOutput = true)
            callback.onError(
                t.message?.takeIf { it.isNotBlank() } ?: "Safe fallback export failed to initialize.",
                t,
            )
        }
    }

    internal fun buildSafeFallbackSettings(original: ExportSettings): ExportSettings {
        val safeResolution = when (original.resolution) {
            com.example.core.ExportResolution.UHD_4K,
            com.example.core.ExportResolution.QHD_2K -> com.example.core.ExportResolution.FHD_1080P
            com.example.core.ExportResolution.FHD_1080P ->
                if (original.fps > 30) com.example.core.ExportResolution.FHD_1080P else com.example.core.ExportResolution.HD_720P
            else -> original.resolution
        }
        val safeFps = min(original.fps, 30)
        val safeBitrate = ExportSettings.recommendedVideoBitrateMbps(
            resolution = safeResolution,
            fps = safeFps,
            quality = ExportQualityPreset.BALANCED,
            format = ExportFormat.MP4_H264_AAC,
        ).coerceAtMost(12f)
        return original.copy(
            resolution = safeResolution,
            fps = safeFps,
            format = ExportFormat.MP4_H264_AAC,
            qualityPreset = ExportQualityPreset.BALANCED,
            videoBitrateMbps = safeBitrate,
            audioBitrateKbps = min(original.audioBitrateKbps, 192),
            outroConfig = original.outroConfig.enforced(),
        )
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
        val enforcedSettings = settings.copy(outroConfig = settings.outroConfig.enforced())
        val outDims = enforcedSettings.resolveOutputDimensions()
        val evenW = ExportSettings.alignEven(outDims.width).coerceAtLeast(256)
        val evenH = ExportSettings.alignEven(outDims.height).coerceAtLeast(256)
        val cleanSourceClips = orderedClips.filterNot { it.uri.contains("outro_carrier_") }
        val mainDurationMs = cleanSourceClips.sumOf { it.durationMs.coerceAtLeast(300L) }
        val outroCarrierFile = OutroFramePainter.ensureOutroCarrierPng(
            context = context,
            style = enforcedSettings.outroConfig.backgroundStyle,
            targetWidth = evenW,
            targetHeight = evenH,
        )
        val overlay = TimelineCompositeOverlay.create(
            context = context,
            clips = cleanSourceClips,
            trackItems = trackItems,
            outputWidth = evenW,
            outputHeight = evenH,
            outroStartMs = mainDurationMs,
            outroConfig = enforcedSettings.outroConfig,
        )
        return try {
            buildComposition(
                orderedClips = orderedClips,
                mixedAudioStemFile = mixedAudioStemFile,
                compositeOverlay = overlay,
                outroCarrierFile = outroCarrierFile,
                outDims = ExportDimensions(evenW, evenH),
                settings = enforcedSettings,
                isSafeFallback = false,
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
        isSafeFallback: Boolean = false,
    ): Composition {
        // Anti-duplication guard: filter out any accidental carrier URI and append exactly 1 mandatory 3s outro
        val cleanSourceClips = orderedClips.filterNot { it.uri.contains("outro_carrier_") }
        val hasPrimaryAudio = cleanSourceClips.any {
            it.mediaType != MediaType.PHOTO.id && it.hasAudio && !it.isMuted
        }

        val videoItems = cleanSourceClips.mapIndexed { index, clip ->
            buildEditedClipItem(
                clip = clip,
                clipIndex = index,
                targetFps = settings.fps,
                isSafeFallback = isSafeFallback,
                forceSilentAudioForImages = hasPrimaryAudio,
            )
        }.toMutableList()

        // Always append mandatory 3s (3000ms) NCC PRO / ARIF SKP branded outro at the end of every exported video.
        // When the main sequence contains audio clips, keep removeAudio=false with explicit durationUs=3_000_000L
        // so Media3 SequenceAssetLoader synthesizes 3000ms of clean PCM silence, keeping audio & video EOS
        // strictly locked without A/V drift or track-mismatch errors.
        val mandatoryOutroMs = OutroConfig.MANDATORY_DURATION_MS
        if (outroCarrierFile != null && outroCarrierFile.exists()) {
            val outroMediaItem = MediaItem.Builder()
                .setUri(Uri.fromFile(outroCarrierFile))
                .setImageDurationMs(mandatoryOutroMs)
                .build()
            val outroEditedItem = EditedMediaItem.Builder(outroMediaItem)
                .setFrameRate(settings.fps)
                .setDurationUs(mandatoryOutroMs * 1_000L)
                .setRemoveAudio(!hasPrimaryAudio)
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

        val evenW = ExportSettings.alignEven(outDims.width).coerceAtLeast(256)
        val evenH = ExportSettings.alignEven(outDims.height).coerceAtLeast(256)

        val compositionVideoEffects = mutableListOf<Effect>(
            Presentation.createForWidthAndHeight(
                evenW,
                evenH,
                Presentation.LAYOUT_SCALE_TO_FIT,
            ),
        )
        if (compositeOverlay.hasDynamicContent) {
            compositionVideoEffects.add(OverlayEffect(listOf(compositeOverlay)))
        }

        return Composition.Builder(sequences)
            // Normalize HDR / BT.2020 phone camera videos into uniform SDR OpenGL surface color format
            // before OverlayEffect compositing and MediaCodec (e.g. c2.mtk.avc.encoder) encoding
            .setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL)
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
        isSafeFallback: Boolean = false,
        forceSilentAudioForImages: Boolean = false,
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

        // 3. Color Grading, Cinematic Filters, HDR & Blur (skip heavy GPU blur in safe fallback mode)
        if (!isSafeFallback) {
            videoEffects.addAll(VideoEffectBuilder.buildMedia3Effects(clip))
        }

        // 4. Keyframe Transition Motion, Clip Diamond Keyframes, 3D Effects & Photo Ken Burns
        val transition = if (clipIndex > 0) TransitionType.fromId(clip.transitionType) else TransitionType.NONE
        val clipKeyframes = clip.parsedKeyframes()
        val needsMotion = !isSafeFallback && (
            transition != TransitionType.NONE ||
                !clipKeyframes.isEmpty ||
                clip.effectId == "3d_orbit" ||
                clip.effectId == "3d_cube_swing" ||
                isPhoto
            )
        if (needsMotion) {
            videoEffects.add(
                ClipMotionMatrixEffect(
                    transition = transition,
                    transitionDurationMs = clip.transitionDurationMs.coerceIn(150L, 1_500L),
                    effectId = clip.effectId,
                    effectIntensity = clip.effectIntensity,
                    isPhoto = isPhoto,
                    clipDurationMs = clip.durationMs.coerceAtLeast(500L),
                    keyframes = clipKeyframes,
                    baseRotationDeg = clip.editRotationDegrees,
                )
            )
        }

        // 5. Synchronized Variable Speed Curve / Uniform Speed (Video + Audio locked via Media3 SpeedChangingEffect)
        val speedCurve = clip.parsedSpeedCurve()
        if (!isPhoto && !speedCurve.isIdentity) {
            val speedProvider = speedCurve.toMedia3SpeedProvider(clip.trimmedSourceSpanMs)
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

        val removeAudioForItem = if (isPhoto) {
            !forceSilentAudioForImages
        } else {
            !includeAudio
        }
        val editedBuilder = EditedMediaItem.Builder(mediaItemBuilder.build())
            .setEffects(Effects(audioProcessors, videoEffects))
            .setRemoveAudio(removeAudioForItem)

        if (isPhoto) {
            val photoDurationMs = clip.durationMs.coerceAtLeast(500L)
            editedBuilder.setFrameRate(targetFps)
            editedBuilder.setDurationUs(photoDurationMs * 1_000L)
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
            e.errorCode == ExportException.ERROR_CODE_VIDEO_FRAME_PROCESSING_FAILED ->
                "GPU frame processing could not complete at ${settings.resolution.label} (${settings.format.codecBadge}). Try 1080p Full HD @ 30 FPS with H.264."
            e.errorCode == ExportException.ERROR_CODE_ENCODING_FAILED ||
                e.errorCode == ExportException.ERROR_CODE_ENCODER_INIT_FAILED ->
                "Hardware encoder rejected ${settings.resolution.label} @ ${settings.fps} FPS (${settings.format.codecBadge}). Try 1080p H.264 or a lower bitrate."
            e.errorCode == ExportException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                "One or more source media files are no longer accessible on disk."
            e.errorCode == ExportException.ERROR_CODE_MUXING_FAILED ->
                "MP4 muxing failed while writing output file. Check free storage and retry."
            else -> "Export failed (${e.errorCodeName}): ${raw.ifBlank { "Please retry with 1080p Full HD H.264." }}"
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
    private val keyframes: com.example.data.model.LayerKeyframeTrack = com.example.data.model.LayerKeyframeTrack.EMPTY,
    private val baseRotationDeg: Float = 0f,
) : MatrixTransformation {

    override fun getMatrix(presentationTimeUs: Long): Matrix {
        val matrix = Matrix()
        val timeMs = (presentationTimeUs / 1_000L).coerceAtLeast(0L)

        // 0. User Diamond Keyframes (Position X/Y, Scale, Rotation)
        if (!keyframes.isEmpty) {
            val eval = keyframes.evaluateAt(
                timeOffsetMs = timeMs,
                fallbackPosX = 0.5f,
                fallbackPosY = 0.5f,
                fallbackScale = 1f,
                fallbackRotationDeg = baseRotationDeg,
                fallbackOpacity = 1f,
            )
            if (abs(eval.scale - 1f) > 0.002f) {
                matrix.postScale(eval.scale, eval.scale)
            }
            val deltaRot = eval.rotationDeg - baseRotationDeg
            if (abs(deltaRot) > 0.1f) {
                matrix.postRotate(-deltaRot)
            }
            val ndcTx = (eval.posX - 0.5f) * 2f
            val ndcTy = -(eval.posY - 0.5f) * 2f
            if (abs(ndcTx) > 0.002f || abs(ndcTy) > 0.002f) {
                matrix.postTranslate(ndcTx, ndcTy)
            }
        }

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
    private val appContext: Context,
    private val overlayWidth: Int,
    private val overlayHeight: Int,
    private val clipTimelineWindows: List<ClipTimelineWindow>,
    private val visualTrackItems: List<TimelineTrackItemEntity>,
    private val audioTrackItems: List<TimelineTrackItemEntity>,
    private val preloadedOverlayBitmaps: Map<Long, Bitmap>,
    private val preloadedClipRemoveBgBitmaps: Map<Long, Bitmap>,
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

    // Mandatory 3s outro is always appended so overlay pass is always active
    val hasDynamicContent: Boolean = true

    // CRITICAL FIX for ERROR_CODE_VIDEO_FRAME_PROCESSING_FAILED:
    // emptyBitmap MUST match the exact (overlayWidth, overlayHeight) of bufferA/bufferB so
    // Media3 BitmapOverlay never swaps texture dimensions mid-stream (e.g. 4x4 -> 720x1280).
    private val bitmapLock = Any()
    @Volatile
    private var released: Boolean = false
    private val emptyBitmap: Bitmap = Bitmap.createBitmap(overlayWidth, overlayHeight, Bitmap.Config.ARGB_8888)
    private val bufferA: Bitmap = Bitmap.createBitmap(overlayWidth, overlayHeight, Bitmap.Config.ARGB_8888)
    private val bufferB: Bitmap = Bitmap.createBitmap(overlayWidth, overlayHeight, Bitmap.Config.ARGB_8888)
    private val canvasA = Canvas(bufferA)
    private val canvasB = Canvas(bufferB)
    private var useA = true

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    override fun getBitmap(presentationTimeUs: Long): Bitmap = synchronized(bitmapLock) {
        if (released || emptyBitmap.isRecycled || bufferA.isRecycled || bufferB.isRecycled) {
            return Bitmap.createBitmap(overlayWidth, overlayHeight, Bitmap.Config.ARGB_8888)
        }

        val timeMs = (presentationTimeUs / 1_000L).coerceAtLeast(0L)
        val enforcedOutro = outroConfig.enforced()

        // Always render mandatory 3s (3000ms) NCC PRO / ARIF SKP branded outro frames after the last clip
        if (timeMs >= outroStartMs) {
            val outroElapsed = (timeMs - outroStartMs).coerceIn(0L, OutroConfig.MANDATORY_DURATION_MS)
            val progress = (outroElapsed.toFloat() / OutroConfig.MANDATORY_DURATION_MS.toFloat()).coerceIn(0f, 1f)
            val targetBitmap = if (useA) bufferA else bufferB
            val canvas = if (useA) canvasA else canvasB
            useA = !useA
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            OutroFramePainter.drawFrame(
                canvas = canvas,
                width = overlayWidth,
                height = overlayHeight,
                progress = progress,
                config = enforcedOutro,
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
                activeClipWin.clip.opacity < 0.98f ||
                activeClipWin.clip.hasMask ||
                activeClipWin.clip.hasKeyframes ||
                activeClipWin.clip.hasRemoveBg
            )

        if (activeItems.isEmpty() && !needsClipPass) {
            return emptyBitmap
        }

        val targetBitmap = if (useA) bufferA else bufferB
        val canvas = if (useA) canvasA else canvasB
        useA = !useA

        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        // 1. Clip FX, Remove BG, Mask, Keyframe Opacity & Visual Transition overlays
        if (activeClipWin != null && needsClipPass) {
            drawClipEffectsAndTransitions(canvas, activeClipWin, timeMs)
        }

        // 2. Picture-in-Picture & Reel Cutout Overlays (sorted by zOrder, non-cartoon, non-3D)
        activeItems
            .filter { it.trackType == TrackType.OVERLAY.id && !it.isCartoonLayer && !it.isThreeDLayer }
            .sortedBy { it.zOrder }
            .forEach { item ->
                drawImageOverlay(canvas, item, timeMs)
            }

        // 2b. Cartoon Video Maker Animated Layers (Characters, Props, Speech Bubbles sorted by zOrder with AUD Lip-Sync)
        val activeCartoonSpecs = activeItems
            .filter { it.isCartoonLayer }
            .mapNotNull { it.parsedCartoonSpec() }
            .sortedBy { it.zOrder }
        if (activeCartoonSpecs.isNotEmpty()) {
            com.example.cartoon.CartoonRenderer.drawCartoonFrame(
                canvas = canvas,
                width = overlayWidth.toFloat(),
                height = overlayHeight.toFloat(),
                backgroundStyle = com.example.cartoon.CartoonBackgroundStyle.VILLAGE_HILLS,
                layers = activeCartoonSpecs,
                globalTimeMs = timeMs,
                audioItems = audioTrackItems,
                context = appContext,
                selectedLayerId = null,
                showKeyframePath = false,
                drawBackground = false,
            )
        }

        // 2c. 3D Animation System Layers (3D Models, Keyframes, Camera Orbit/Zoom/Follow & Lighting)
        val activeThreeDSpecs = activeItems
            .filter { it.isThreeDLayer }
            .mapNotNull { it.parsedThreeDSpec() }
            .sortedBy { it.zOrder }
        if (activeThreeDSpecs.isNotEmpty()) {
            val primaryCfg = activeThreeDSpecs.first().sceneConfig
            com.example.threed.ThreeDRenderer.drawThreeDScene(
                canvas = canvas,
                width = overlayWidth.toFloat(),
                height = overlayHeight.toFloat(),
                layers = activeThreeDSpecs,
                sceneConfig = primaryCfg,
                globalTimeMs = timeMs,
                context = appContext,
                selectedLayerId = null,
                drawBackdrop = primaryCfg.showBackdrop,
                audioItems = audioTrackItems,
            )
        }

        // 3. Stickers (non-cartoon)
        activeItems.filter { it.trackType == TrackType.STICKER.id && !it.isCartoonLayer }.forEach { item ->
            drawStickerOverlay(canvas, item, timeMs)
        }

        // 4. Text & Subtitles / Auto Captions (non-cartoon top layer)
        activeItems.filter { it.trackType == TrackType.TEXT.id && !it.isCartoonLayer }.forEach { item ->
            drawTextOverlay(canvas, item, timeMs)
        }

        return targetBitmap
    }

    override fun release() {
        synchronized(bitmapLock) {
            if (released) return
            released = true
            runCatching { super.release() }
            runCatching { if (!emptyBitmap.isRecycled) emptyBitmap.recycle() }
            runCatching { if (!bufferA.isRecycled) bufferA.recycle() }
            runCatching { if (!bufferB.isRecycled) bufferB.recycle() }
            preloadedOverlayBitmaps.values.forEach { bmp ->
                runCatching { if (!bmp.isRecycled) bmp.recycle() }
            }
            preloadedClipRemoveBgBitmaps.values.forEach { bmp ->
                runCatching { if (!bmp.isRecycled) bmp.recycle() }
            }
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

        // Main clip Remove BG subject replacement pass (renders isolated PNG over clean black matte)
        val removeBgBmp = preloadedClipRemoveBgBitmaps[clip.id]
        if (removeBgBmp != null && !removeBgBmp.isRecycled && clip.hasRemoveBg) {
            canvas.drawColor(Color.BLACK)
            val aspect = removeBgBmp.width.toFloat() / removeBgBmp.height.coerceAtLeast(1).toFloat()
            val canvasAspect = w / h.coerceAtLeast(1f)
            val dstW = if (aspect > canvasAspect) w else h * aspect
            val dstH = if (aspect > canvasAspect) w / aspect else h
            val dst = RectF((w - dstW) / 2f, (h - dstH) / 2f, (w + dstW) / 2f, (h + dstH) / 2f)
            canvas.drawBitmap(removeBgBmp, null, dst, bitmapPaint)
        }

        // Clip opacity dim (respecting diamond keyframe opacity animation when present)
        val effectiveOpacity = if (clip.hasKeyframes) {
            clip.parsedKeyframes().evaluateAt(
                timeOffsetMs = localMs,
                fallbackOpacity = clip.opacity,
            ).opacity
        } else {
            clip.opacity
        }
        if (effectiveOpacity < 0.98f) {
            val dimAlpha = ((1f - effectiveOpacity.coerceIn(0f, 1f)) * 255f).roundToInt()
            fillPaint.shader = null
            fillPaint.color = Color.argb(dimAlpha, 0, 0, 0)
            canvas.drawRect(0f, 0f, w, h, fillPaint)
        }

        // Main clip interactive Mask matte pass (Rectangle, Circle/Oval, Split/Linear, Feather, Invert)
        if (clip.hasMask) {
            com.example.data.model.LayerMaskRenderer.drawClipMaskMatte(
                canvas = canvas,
                width = w,
                height = h,
                mask = clip.parsedMask(),
            )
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

    private fun drawImageOverlay(canvas: Canvas, item: TimelineTrackItemEntity, timeMs: Long) {
        val bmp = preloadedOverlayBitmaps[item.id] ?: return
        if (bmp.isRecycled) return

        val localMs = (timeMs - item.startMs).coerceAtLeast(0L)
        val kfEval = item.parsedKeyframes().evaluateAt(
            timeOffsetMs = localMs,
            fallbackPosX = item.posX,
            fallbackPosY = item.posY,
            fallbackScale = item.scale,
            fallbackRotationDeg = item.rotationDegrees,
            fallbackOpacity = item.opacity,
        )

        val isCutout = item.isReelCutout
        val cutoutAnim = if (isCutout) {
            com.example.data.model.CutoutMotionEvaluator.evaluate(
                motion = com.example.data.model.CutoutMotionPreset.fromId(item.cutoutMotionId),
                elapsedMs = localMs,
                durationMs = item.durationMs.coerceAtLeast(300L),
            )
        } else {
            null
        }

        val cx = overlayWidth * (kfEval.posX.coerceIn(0.05f, 0.95f) + (cutoutAnim?.offsetXFraction ?: 0f))
        val cy = overlayHeight * (kfEval.posY.coerceIn(0.05f, 0.95f) + (cutoutAnim?.offsetYFraction ?: 0f))
        val sizeRatio = if (isCutout) 0.72f else 0.50f
        val baseSpan = min(overlayWidth, overlayHeight) * sizeRatio *
            kfEval.scale.coerceIn(0.25f, 2.8f) *
            (cutoutAnim?.scaleMultiplier ?: 1f)
        val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
        val drawW = if (aspect >= 1f) baseSpan else baseSpan * aspect
        val drawH = if (aspect >= 1f) baseSpan / aspect else baseSpan

        val layerPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (kfEval.opacity * (cutoutAnim?.alpha ?: 1f) * 255f).roundToInt().coerceIn(0, 255)
            item.parsedBlendMode().applyToAndroidPaint(this)
        }

        val maskSpec = item.parsedMask()
        canvas.save()
        canvas.translate(cx, cy)
        val totalRotation = kfEval.rotationDeg + (cutoutAnim?.extraRotationDeg ?: 0f)
        if (abs(totalRotation) > 0.1f) {
            canvas.rotate(totalRotation)
        }

        if (maskSpec.isActive) {
            // Isolate into a local offscreen layer, draw bitmap, then punch/apply feathered alpha mask
            val layerBounds = RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)
            val saveCount = canvas.saveLayer(layerBounds, layerPaint)
            val opaquePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(bmp, null, layerBounds, opaquePaint)
            canvas.save()
            canvas.translate(-drawW / 2f, -drawH / 2f)
            com.example.data.model.LayerMaskRenderer.applyAlphaMaskToLayer(
                canvas = canvas,
                width = drawW,
                height = drawH,
                mask = maskSpec,
            )
            canvas.restore()
            canvas.restoreToCount(saveCount)
        } else {
            val dst = RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)
            canvas.drawBitmap(bmp, null, dst, layerPaint)
        }
        canvas.restore()
    }

    private fun drawStickerOverlay(canvas: Canvas, item: TimelineTrackItemEntity, timeMs: Long) {
        val anim = computeOverlayAnimation(item, timeMs)
        val kf = item.parsedKeyframes().evaluateAt(
            timeOffsetMs = (timeMs - item.startMs).coerceAtLeast(0L),
            fallbackPosX = item.posX,
            fallbackPosY = item.posY,
            fallbackScale = item.scale,
            fallbackRotationDeg = item.rotationDegrees,
            fallbackOpacity = item.opacity,
        )
        val catalogItem = StudioStickerCatalog.items.firstOrNull {
            it.id == item.content || it.glyph == item.content
        }
        val glyphText = catalogItem?.glyph ?: item.content.ifBlank { item.label }
        val accentColor = (catalogItem?.accentArgb ?: 0xFFF5C542L).toInt()

        val cx = overlayWidth * kf.posX.coerceIn(0.08f, 0.92f) + anim.offsetX * overlayWidth
        val cy = overlayHeight * kf.posY.coerceIn(0.08f, 0.92f) + anim.offsetY * overlayHeight
        val textSizePx = overlayHeight * 0.042f * kf.scale.coerceIn(0.4f, 2.5f) * anim.scale
        val effAlpha = (anim.alpha * kf.opacity).coerceIn(0f, 1f)

        textPaint.typeface = preloadedTypefaces[StudioFont.SPACE_GROTESK.id] ?: Typeface.DEFAULT_BOLD
        textPaint.textSize = textSizePx
        textPaint.color = accentColor
        textPaint.alpha = (255 * effAlpha).roundToInt().coerceIn(0, 255)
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
        if (abs(kf.rotationDeg) > 0.1f) canvas.rotate(kf.rotationDeg)

        fillPaint.color = Color.argb((215 * effAlpha).roundToInt(), 11, 18, 35)
        canvas.drawRoundRect(rect, padV * 1.4f, padV * 1.4f, fillPaint)

        strokePaint.strokeWidth = max(2f, textSizePx * 0.08f)
        strokePaint.color = Color.argb((220 * effAlpha).roundToInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        canvas.drawRoundRect(rect, padV * 1.4f, padV * 1.4f, strokePaint)

        val baseline = -(textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(glyphText, -textWidth / 2f, baseline, textPaint)
        canvas.restore()
    }

    private fun drawTextOverlay(canvas: Canvas, item: TimelineTrackItemEntity, timeMs: Long) {
        val rawText = item.content.trim()
        if (rawText.isEmpty()) return

        val anim = computeOverlayAnimation(item, timeMs)
        val kf = item.parsedKeyframes().evaluateAt(
            timeOffsetMs = (timeMs - item.startMs).coerceAtLeast(0L),
            fallbackPosX = item.posX,
            fallbackPosY = item.posY,
            fallbackScale = item.scale,
            fallbackRotationDeg = item.rotationDegrees,
            fallbackOpacity = item.opacity,
        )
        val effAlpha = (anim.alpha * kf.opacity).coerceIn(0f, 1f)
        val visibleText = if (TextAnimationType.fromId(item.animationType) == TextAnimationType.TYPEWRITER) {
            val count = (rawText.length * anim.revealFraction).roundToInt().coerceIn(1, rawText.length)
            rawText.take(count)
        } else {
            rawText
        }

        val cx = overlayWidth * kf.posX.coerceIn(0.08f, 0.92f) + anim.offsetX * overlayWidth
        val cy = overlayHeight * kf.posY.coerceIn(0.08f, 0.92f) + anim.offsetY * overlayHeight

        // Scale typography proportionally from preview height (~220dp) to output canvas height
        val scaledTextPx = (item.fontSizeSp.coerceIn(11f, 52f) / 220f) * overlayHeight *
            kf.scale.coerceIn(0.4f, 2.5f) * anim.scale
        val maxTextWidth = (overlayWidth * 0.86f).roundToInt().coerceAtLeast(120)

        textPaint.typeface = preloadedTypefaces[item.fontId] ?: Typeface.DEFAULT_BOLD
        textPaint.textSize = scaledTextPx
        textPaint.style = Paint.Style.FILL
        val baseColor = item.textColorArgb.toInt()
        textPaint.color = Color.argb(
            (Color.alpha(baseColor) * effAlpha).roundToInt().coerceIn(0, 255),
            Color.red(baseColor),
            Color.green(baseColor),
            Color.blue(baseColor),
        )
        if (item.shadowEnabled) {
            textPaint.setShadowLayer(scaledTextPx * 0.16f, 0f, scaledTextPx * 0.08f, Color.argb((190 * effAlpha).roundToInt(), 0, 0, 0))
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
        if (abs(kf.rotationDeg) > 0.1f) {
            canvas.rotate(kf.rotationDeg)
        }

        // Background pill
        if (item.bgAlpha > 0.02f) {
            val bg = item.bgColorArgb.toInt()
            fillPaint.shader = null
            fillPaint.color = Color.argb(
                (item.bgAlpha.coerceIn(0f, 1f) * effAlpha * 255f).roundToInt().coerceIn(0, 255),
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
                    (255 * effAlpha).roundToInt().coerceIn(0, 255),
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
            // Cap internal overlay raster at 1080px long edge with strict even dimensions (% 2 == 0)
            // so 4K (2160x3840) and FHD exports stay crisp and GL texture uploads never overflow GPU memory
            val longEdge = max(outputWidth, outputHeight).coerceAtLeast(1)
            val scale = if (longEdge > 1080) 1080f / longEdge.toFloat() else 1f
            val ovW = ExportSettings.alignEven((outputWidth * scale).roundToInt()).coerceAtLeast(256)
            val ovH = ExportSettings.alignEven((outputHeight * scale).roundToInt()).coerceAtLeast(256)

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

            val audioItems = trackItems.filter { it.trackType == TrackType.AUDIO.id }

            val preloadedBitmaps = mutableMapOf<Long, Bitmap>()
            visualItems.filter { it.trackType == TrackType.OVERLAY.id && !it.isCartoonLayer && !it.isThreeDLayer }.forEach { item ->
                val uriToDecode = item.effectiveOverlayDisplayUri()
                decodeScaledOverlayBitmap(context, uriToDecode, maxDim = 640)?.let { bmp ->
                    preloadedBitmaps[item.id] = bmp
                }
            }

            val preloadedClipRemoveBg = mutableMapOf<Long, Bitmap>()
            clips.filter { it.hasRemoveBg }.forEach { clip ->
                val cfg = clip.parsedRemoveBg()
                if (cfg.enabled && !cfg.previewOriginal && cfg.processedUri.isNotBlank()) {
                    decodeScaledOverlayBitmap(context, cfg.processedUri, maxDim = 960)?.let { bmp ->
                        preloadedClipRemoveBg[clip.id] = bmp
                    }
                }
            }

            val preloadedFonts = mutableMapOf<String, Typeface>()
            StudioFont.entries.forEach { font ->
                runCatching { ResourcesCompat.getFont(context, font.fontRes) }.getOrNull()?.let { tf ->
                    preloadedFonts[font.id] = tf
                }
            }

            return TimelineCompositeOverlay(
                appContext = context.applicationContext,
                overlayWidth = ovW.coerceAtLeast(256),
                overlayHeight = ovH.coerceAtLeast(256),
                clipTimelineWindows = windows,
                visualTrackItems = visualItems,
                audioTrackItems = audioItems,
                preloadedOverlayBitmaps = preloadedBitmaps,
                preloadedClipRemoveBgBitmaps = preloadedClipRemoveBg,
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
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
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
        relativeSubFolder: String = "NCC Pro",
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(sourceFile.exists() && sourceFile.length() > 0L) {
                "Exported video file is no longer available on disk."
            }
            val cleanSubFolder = relativeSubFolder.trim('/').ifBlank { "NCC Pro" }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/$cleanSubFolder")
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
                val destDir = File(moviesDir, cleanSubFolder).apply { if (!exists()) mkdirs() }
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
