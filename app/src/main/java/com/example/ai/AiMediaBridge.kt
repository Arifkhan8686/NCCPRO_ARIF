package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.model.MediaType
import com.example.media.ImportedMediaAsset
import com.example.media.audio.AudioNoiseReducer
import com.example.media.audio.AudioWaveformExtractor
import com.example.media.audio.NoiseReductionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class InlineAudioPayload(
    val bytes: ByteArray,
    val mimeType: String,
    val durationMs: Long,
)

object AiMediaBridge {

    private const val MAX_INLINE_AUDIO_BYTES = 12 * 1024 * 1024 // Stay well under Firebase AI 20MB inline limit

    suspend fun loadScaledBitmap(
        context: Context,
        uriString: String,
        mediaType: MediaType,
        frameTimeMs: Long = 0L,
        maxDimension: Int = 1280,
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (mediaType == MediaType.VIDEO) {
            extractVideoFrame(context, uriString, frameTimeMs, maxDimension)
        } else {
            decodeImageUri(context, Uri.parse(uriString), maxDimension)
        }
    }

    suspend fun decodeImageUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1280,
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            if (uri.scheme == "file" && uri.path != null) {
                BitmapFactory.decodeFile(uri.path, bounds)
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
            }
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return@runCatching null

            var sampleSize = 1
            while (max(srcW / sampleSize, srcH / sampleSize) > maxDimension * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = if (uri.scheme == "file" && uri.path != null) {
                BitmapFactory.decodeFile(uri.path, decodeOpts)
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
            } ?: return@runCatching null

            scaleDownIfNeeded(decoded, maxDimension)
        }.getOrNull()
    }

    suspend fun extractVideoFrame(
        context: Context,
        uriString: String,
        timeMs: Long,
        maxDimension: Int = 1280,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val uri = Uri.parse(uriString)
        val retriever = MediaMetadataRetriever()
        try {
            if (uri.scheme == "file" && uri.path != null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }
            val timeUs = timeMs.coerceAtLeast(0L) * 1_000L
            val frame = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return@withContext null
            scaleDownIfNeeded(frame, maxDimension)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun extractSampleVideoFrames(
        context: Context,
        uriString: String,
        trimStartMs: Long,
        trimEndMs: Long,
        count: Int = 3,
        maxDimension: Int = 768,
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        val uri = Uri.parse(uriString)
        val retriever = MediaMetadataRetriever()
        val frames = mutableListOf<Bitmap>()
        try {
            if (uri.scheme == "file" && uri.path != null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }
            val span = (trimEndMs - trimStartMs).coerceAtLeast(500L)
            val positions = if (count <= 1) {
                listOf(trimStartMs + span / 2L)
            } else {
                (0 until count).map { i ->
                    val fraction = (i + 0.5f) / count.toFloat()
                    trimStartMs + (span * fraction).toLong()
                }
            }
            for (ms in positions) {
                val bmp = retriever.getFrameAtTime(ms * 1_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (bmp != null) {
                    frames.add(scaleDownIfNeeded(bmp, maxDimension))
                }
            }
        } catch (_: Exception) {
            // Return whatever frames were extracted
        } finally {
            runCatching { retriever.release() }
        }
        frames
    }

    suspend fun saveBitmapToProjectMedia(
        context: Context,
        projectId: Long,
        bitmap: Bitmap,
        prefix: String,
        displayLabel: String,
        durationMs: Long = 3_500L,
    ): ImportedMediaAsset = withContext(Dispatchers.IO) {
        val mediaDir = File(context.filesDir, "projects/project_$projectId/media").apply {
            if (!exists()) mkdirs()
        }
        val cleanPrefix = prefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "ai_asset" }
        val outFile = File(mediaDir, "${cleanPrefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        ImportedMediaAsset(
            uri = Uri.fromFile(outFile).toString(),
            displayName = displayLabel,
            mediaType = MediaType.PHOTO,
            durationMs = durationMs,
            width = bitmap.width,
            height = bitmap.height,
            rotationDegrees = 0,
            fileSizeBytes = outFile.length(),
            hasAudio = false,
        )
    }

    suspend fun readAudioBytesForGemini(
        context: Context,
        uriString: String,
    ): Result<InlineAudioPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(uriString)
            val bytes = if (uri.scheme == "file" && uri.path != null) {
                val f = File(uri.path!!)
                if (!f.exists()) error("Audio file not found on device.")
                if (f.length() > MAX_INLINE_AUDIO_BYTES) {
                    error("Audio file exceeds 12 MB inline AI limit. Trim the clip or select a shorter audio segment.")
                }
                f.readBytes()
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val data = stream.readBytes()
                    if (data.size > MAX_INLINE_AUDIO_BYTES) {
                        error("Audio file exceeds 12 MB inline AI limit. Trim the clip or select a shorter segment.")
                    }
                    data
                } ?: error("Unable to open selected audio file.")
            }

            if (bytes.isEmpty()) error("Selected audio file is empty.")

            val mime = resolveAudioMimeType(context, uri)
            val durationMs = queryAudioDurationMs(context, uri)
            InlineAudioPayload(
                bytes = bytes,
                mimeType = mime,
                durationMs = durationMs,
            )
        }
    }

    suspend fun applyAiVoiceMasterDsp(
        context: Context,
        projectId: Long,
        sourceUriString: String,
        plan: AiVoiceEnhancementPlan,
    ): NoiseReductionResult? = withContext(Dispatchers.IO) {
        val nrStrength = plan.noiseReductionStrength.coerceIn(0.15f, 1.0f)
        val denoised = AudioNoiseReducer.applyNoiseReduction(
            context = context,
            projectId = projectId,
            sourceUriString = sourceUriString,
            strength = nrStrength,
        ) ?: return@withContext null

        // Apply vocal presence clarity & studio peak normalization on the denoised WAV file
        val wavUri = Uri.parse(denoised.processedUri)
        val wavFile = wavUri.path?.let { File(it) } ?: return@withContext denoised
        if (!wavFile.exists() || wavFile.length() <= 44L) return@withContext denoised

        val raw = wavFile.readBytes()
        val dataOffset = 44
        val sampleCount = (raw.size - dataOffset) / 2
        if (sampleCount <= 0) return@withContext denoised

        val samples = FloatArray(sampleCount)
        var peak = 0.001f
        for (i in 0 until sampleCount) {
            val lo = raw[dataOffset + i * 2].toInt() and 0xFF
            val hi = raw[dataOffset + i * 2 + 1].toInt()
            val s = ((hi shl 8) or lo).toShort().toFloat() / 32768f
            samples[i] = s
            val absS = kotlin.math.abs(s)
            if (absS > peak) peak = absS
        }

        // Gentle vocal presence emphasis (high-shelf brilliance) + soft-knee loudness normalization
        val presence = plan.presenceBoost.coerceIn(0f, 0.45f)
        val normGain = (0.86f / peak).coerceIn(0.85f, 2.4f)
        var prev = 0f
        for (i in 0 until sampleCount) {
            val x = samples[i]
            val highDelta = x - prev
            prev = x
            val shaped = (x + highDelta * presence) * normGain
            // Soft limiter to prevent digital clipping
            val limited = kotlin.math.tanh(shaped.toDouble()).toFloat()
            val pcm16 = (limited * 32767f).roundToInt().coerceIn(-32768, 32767)
            raw[dataOffset + i * 2] = (pcm16 and 0xFF).toByte()
            raw[dataOffset + i * 2 + 1] = ((pcm16 shr 8) and 0xFF).toByte()
        }

        val masteredFile = File(
            wavFile.parentFile,
            "ai_voice_master_${System.currentTimeMillis()}.wav",
        )
        FileOutputStream(masteredFile).use { it.write(raw) }
        val masteredUri = Uri.fromFile(masteredFile).toString()
        val peaks = AudioWaveformExtractor.extractPeaks(context, masteredUri)
        NoiseReductionResult(
            processedUri = masteredUri,
            waveformPeaks = peaks,
        )
    }

    private fun resolveAudioMimeType(context: Context, uri: Uri): String {
        val resolverMime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        if (!resolverMime.isNullOrBlank() && resolverMime.startsWith("audio/")) {
            return resolverMime
        }
        val path = (uri.path ?: uri.toString()).lowercase()
        return when {
            path.endsWith(".wav") -> "audio/wav"
            path.endsWith(".mp3") -> "audio/mpeg"
            path.endsWith(".ogg") -> "audio/ogg"
            path.endsWith(".flac") -> "audio/flac"
            path.endsWith(".aac") -> "audio/aac"
            else -> "audio/mp4"
        }
    }

    private fun queryAudioDurationMs(context: Context, uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            if (uri.scheme == "file" && uri.path != null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(1_000L)
                ?: 10_000L
        } catch (_: Exception) {
            10_000L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = max(w, h)
        if (longest <= maxDimension || w <= 0 || h <= 0) return bitmap
        val ratio = maxDimension.toFloat() / longest.toFloat()
        val targetW = max(1, (w * ratio).roundToInt())
        val targetH = max(1, (h * ratio).roundToInt())
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        if (scaled != bitmap) {
            bitmap.recycle()
        }
        return scaled
    }
}
