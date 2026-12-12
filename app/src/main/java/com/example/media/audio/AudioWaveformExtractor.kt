package com.example.media.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Extracts real audio amplitude waveform peaks from WAV files (direct PCM scan)
 * and compressed audio formats (MP3, M4A, AAC, OGG, FLAC) via MediaExtractor + MediaCodec.
 */
object AudioWaveformExtractor {

    const val DEFAULT_BAR_COUNT = 64

    suspend fun extractPeaks(
        context: Context,
        uriString: String,
        barCount: Int = DEFAULT_BAR_COUNT,
    ): List<Float> = withContext(Dispatchers.IO) {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file" && uri.path != null) {
            val file = File(uri.path!!)
            if (file.exists() && file.extension.equals("wav", ignoreCase = true)) {
                val wavPeaks = runCatching { extractFromWavFile(file, barCount) }.getOrNull()
                if (!wavPeaks.isNullOrEmpty()) return@withContext wavPeaks
            }
        }
        val decoded = runCatching { extractViaMediaCodec(context, uri, barCount) }.getOrNull()
        if (!decoded.isNullOrEmpty()) return@withContext decoded
        List(barCount) { 0.18f }
    }

    fun serializePeaks(peaks: List<Float>): String =
        peaks.joinToString(",") { "%.2f".format(it.coerceIn(0.05f, 1f)) }

    fun computePeaksFromPcm16(samples: ShortArray, barCount: Int = DEFAULT_BAR_COUNT): List<Float> {
        if (samples.isEmpty() || barCount <= 0) return List(barCount.coerceAtLeast(1)) { 0.12f }
        val chunkSize = max(1, samples.size / barCount)
        val raw = FloatArray(barCount)
        var maxRms = 0.0001f
        for (b in 0 until barCount) {
            val start = b * chunkSize
            val end = min(samples.size, start + chunkSize)
            if (start >= end) {
                raw[b] = 0.05f
                continue
            }
            var sumSq = 0.0
            val stride = max(1, (end - start) / 256)
            var count = 0
            var i = start
            while (i < end) {
                val norm = samples[i] / 32768.0
                sumSq += norm * norm
                count++
                i += stride
            }
            val rms = if (count > 0) sqrt(sumSq / count).toFloat() else 0f
            raw[b] = rms
            if (rms > maxRms) maxRms = rms
        }
        return raw.map { v ->
            val scaled = (v / maxRms).coerceIn(0f, 1f)
            (0.08f + scaled * 0.92f).coerceIn(0.08f, 1f)
        }
    }

    fun computeFadeEnvelope(
        offsetMs: Long,
        durationMs: Long,
        fadeInMs: Long,
        fadeOutMs: Long,
    ): Float {
        if (durationMs <= 0L) return 1f
        var gain = 1f
        if (fadeInMs > 0L && offsetMs < fadeInMs) {
            gain *= (offsetMs.toFloat() / fadeInMs.toFloat()).coerceIn(0f, 1f)
        }
        if (fadeOutMs > 0L) {
            val remaining = (durationMs - offsetMs).coerceAtLeast(0L)
            if (remaining < fadeOutMs) {
                gain *= (remaining.toFloat() / fadeOutMs.toFloat()).coerceIn(0f, 1f)
            }
        }
        return gain.coerceIn(0f, 1f)
    }

    private fun extractFromWavFile(file: File, barCount: Int): List<Float> {
        val headerSize = 44L
        if (file.length() <= headerSize + 4) return List(barCount) { 0.12f }
        val dataBytes = file.length() - headerSize
        val totalSamples = (dataBytes / 2L).coerceAtLeast(1L)
        val chunkSamples = max(1L, totalSamples / barCount)
        val raw = FloatArray(barCount)
        var maxPeak = 0.0001f

        RandomAccessFile(file, "r").use { raf ->
            val readWindowSamples = min(chunkSamples, 512L).toInt().coerceAtLeast(1)
            val buf = ByteArray(readWindowSamples * 2)
            for (b in 0 until barCount) {
                val byteOffset = headerSize + (b * chunkSamples) * 2L
                if (byteOffset >= file.length() - 2) break
                raf.seek(byteOffset)
                val bytesRead = raf.read(buf)
                if (bytesRead <= 1) continue
                val bb = ByteBuffer.wrap(buf, 0, bytesRead).order(ByteOrder.LITTLE_ENDIAN)
                var sumSq = 0.0
                val sampleCount = bytesRead / 2
                for (s in 0 until sampleCount) {
                    val sample = bb.short / 32768.0
                    sumSq += sample * sample
                }
                val rms = sqrt(sumSq / max(1, sampleCount)).toFloat()
                raw[b] = rms
                if (rms > maxPeak) maxPeak = rms
            }
        }

        return raw.map { v ->
            val scaled = (v / maxPeak).coerceIn(0f, 1f)
            (0.08f + scaled * 0.92f).coerceIn(0.08f, 1f)
        }
    }

    private fun extractViaMediaCodec(
        context: Context,
        uri: Uri,
        barCount: Int,
    ): List<Float> {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            if (uri.scheme == "file" && uri.path != null) {
                extractor.setDataSource(uri.path!!)
            } else {
                extractor.setDataSource(context, uri, null)
            }

            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) return emptyList()

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return emptyList()
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else {
                0L
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val bucketSum = DoubleArray(barCount)
            val bucketCount = IntArray(barCount)
            val info = MediaCodec.BufferInfo()

            // For long files (> 12s), seek to barCount evenly spaced slots for fast decoding
            val useSeekSampling = durationUs > 12_000_000L
            if (useSeekSampling) {
                val stepUs = durationUs / barCount
                for (b in 0 until barCount) {
                    extractor.seekTo(b * stepUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                    codec.flush()
                    var decodedSamples = 0
                    var attempts = 0
                    while (decodedSamples < 1024 && attempts < 14) {
                        attempts++
                        val inIdx = codec.dequeueInputBuffer(4_000L)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                val size = extractor.readSampleData(inBuf, 0)
                                if (size >= 0) {
                                    codec.queueInputBuffer(inIdx, 0, size, extractor.sampleTime, 0)
                                    extractor.advance()
                                } else {
                                    codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                }
                            }
                        }
                        val outIdx = codec.dequeueOutputBuffer(info, 4_000L)
                        if (outIdx >= 0) {
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && info.size > 0) {
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                                var localPeak = 0.0
                                val count = min(shortBuf.remaining(), 2048)
                                for (k in 0 until count) {
                                    val s = abs(shortBuf.get().toDouble()) / 32768.0
                                    localPeak += s
                                }
                                if (count > 0) {
                                    bucketSum[b] += localPeak / count
                                    bucketCount[b] += 1
                                    decodedSamples += count
                                }
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                        }
                    }
                }
            } else {
                var inputDone = false
                var outputDone = false
                var frameGuard = 0
                while (!outputDone && frameGuard < 1_500) {
                    frameGuard++
                    if (!inputDone) {
                        val inIdx = codec.dequeueInputBuffer(5_000L)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                val sampleSize = extractor.readSampleData(inBuf, 0)
                                if (sampleSize < 0) {
                                    codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inputDone = true
                                } else {
                                    codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                    extractor.advance()
                                }
                            }
                        }
                    }
                    val outIdx = codec.dequeueOutputBuffer(info, 5_000L)
                    if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val bucket = if (durationUs > 0L) {
                                ((info.presentationTimeUs.toDouble() / durationUs.toDouble()) * barCount)
                                    .toInt().coerceIn(0, barCount - 1)
                            } else {
                                (frameGuard % barCount)
                            }
                            var sum = 0.0
                            val remaining = shortBuf.remaining()
                            val stride = max(1, remaining / 128)
                            var sampled = 0
                            var pos = 0
                            while (pos < remaining) {
                                sum += abs(shortBuf.get(pos).toDouble()) / 32768.0
                                sampled++
                                pos += stride
                            }
                            if (sampled > 0) {
                                bucketSum[bucket] += sum / sampled
                                bucketCount[bucket] += 1
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            val raw = FloatArray(barCount) { idx ->
                if (bucketCount[idx] > 0) (bucketSum[idx] / bucketCount[idx]).toFloat() else 0f
            }
            val maxVal = raw.maxOrNull()?.coerceAtLeast(0.001f) ?: 1f
            return raw.map { v ->
                val norm = (v / maxVal).coerceIn(0f, 1f)
                (0.08f + norm * 0.92f).coerceIn(0.08f, 1f)
            }
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
