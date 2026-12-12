package com.example.media.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

data class ExtractedAudioResult(
    val uri: String,
    val displayName: String,
    val durationMs: Long,
    val waveformPeaks: List<Float>,
)

/**
 * Extracts the real encoded audio track from a video clip into a standalone M4A file
 * using Android MediaExtractor + MediaMuxer, respecting the clip's trim boundaries.
 */
object AudioExtractor {

    suspend fun extractAudioFromVideo(
        context: Context,
        projectId: Long,
        videoUriString: String,
        baseDisplayName: String,
        trimStartMs: Long,
        trimEndMs: Long,
    ): ExtractedAudioResult? = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        try {
            val uri = Uri.parse(videoUriString)
            if (uri.scheme == "file" && uri.path != null) {
                extractor.setDataSource(uri.path!!)
            } else {
                extractor.setDataSource(context, uri, null)
            }

            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = format
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) return@withContext null

            val audioDir = File(context.filesDir, "projects/project_$projectId/audio").apply {
                if (!exists()) mkdirs()
            }
            val cleanBase = baseDisplayName.substringBeforeLast('.')
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .take(28)
                .ifBlank { "video" }
            val outFile = File(audioDir, "extracted_${System.currentTimeMillis()}_${cleanBase}.m4a")

            extractor.selectTrack(audioTrackIndex)
            val startUs = trimStartMs.coerceAtLeast(0L) * 1_000L
            val endUs = if (trimEndMs > trimStartMs) trimEndMs * 1_000L else Long.MAX_VALUE
            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxerTrackIndex = muxer.addTrack(audioFormat)
            muxer.start()
            muxerStarted = true

            val maxBufSize = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(64 * 1024)
            } else {
                256 * 1024
            }
            val buffer = ByteBuffer.allocate(maxBufSize)
            val bufferInfo = MediaCodec.BufferInfo()
            var firstSampleUs = -1L
            var lastSampleUs = 0L

            while (true) {
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs > endUs) break
                if (sampleTimeUs >= startUs) {
                    if (firstSampleUs < 0L) firstSampleUs = sampleTimeUs
                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = (sampleTimeUs - firstSampleUs).coerceAtLeast(0L)
                    bufferInfo.flags = extractor.sampleFlags
                    muxer.writeSampleData(muxerTrackIndex, buffer, bufferInfo)
                    lastSampleUs = bufferInfo.presentationTimeUs
                }
                extractor.advance()
            }

            muxer.stop()
            muxerStarted = false
            muxer.release()
            muxer = null

            if (!outFile.exists() || outFile.length() < 256L) return@withContext null

            val measuredDurationMs = probeAudioDurationMs(outFile.absolutePath)
                ?: ((lastSampleUs / 1_000L).coerceAtLeast(500L))
            val outUri = Uri.fromFile(outFile).toString()
            val peaks = AudioWaveformExtractor.extractPeaks(context, outUri)

            ExtractedAudioResult(
                uri = outUri,
                displayName = "Audio · ${baseDisplayName.substringBeforeLast('.')}",
                durationMs = measuredDurationMs,
                waveformPeaks = peaks,
            )
        } catch (_: Exception) {
            null
        } finally {
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun probeAudioDurationMs(filePath: String): Long? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(filePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(300L)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}
