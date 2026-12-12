package com.example.media.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class NoiseReductionResult(
    val processedUri: String,
    val waveformPeaks: List<Float>,
)

/**
 * Real on-device PCM DSP Noise Reduction processor.
 * Decodes WAV or compressed audio into 16-bit PCM, applies:
 * 1) High-pass rumble filter (~85-130Hz) to remove wind/AC hum
 * 2) Adaptive noise-floor RMS gate with smooth attack/release envelope
 * 3) Subtle high-frequency hiss low-pass damping at higher strengths
 * Writes a cleaned mono 16-bit WAV into project audio storage.
 */
object AudioNoiseReducer {

    suspend fun applyNoiseReduction(
        context: Context,
        projectId: Long,
        sourceUriString: String,
        strength: Float, // 0f..1f
    ): NoiseReductionResult? = withContext(Dispatchers.IO) {
        val clamped = strength.coerceIn(0f, 1f)
        if (clamped <= 0.02f) return@withContext null

        val decoded = decodeToMonoPcm(context, Uri.parse(sourceUriString)) ?: return@withContext null
        val (pcm, sampleRate) = decoded
        if (pcm.size < 256) return@withContext null

        val processed = processPcmNoiseReduction(pcm, sampleRate, clamped)
        val audioDir = File(context.filesDir, "projects/project_$projectId/audio").apply {
            if (!exists()) mkdirs()
        }
        val outFile = File(audioDir, "nr_${(clamped * 100).toInt()}_${System.currentTimeMillis()}.wav")
        SoundEffectSynthesizer.writeMonoWav16(outFile, processed, sampleRate)

        val peaks = AudioWaveformExtractor.computePeaksFromPcm16(processed)
        NoiseReductionResult(
            processedUri = Uri.fromFile(outFile).toString(),
            waveformPeaks = peaks,
        )
    }

    private fun processPcmNoiseReduction(
        input: ShortArray,
        sampleRate: Int,
        strength: Float,
    ): ShortArray {
        val output = ShortArray(input.size)

        // Step 1: High-pass rumble filter (cutoff 85Hz .. 145Hz)
        val hpCutoffHz = 85.0 + 60.0 * strength
        val rc = 1.0 / (2.0 * PI * hpCutoffHz)
        val dt = 1.0 / sampleRate.coerceAtLeast(8000)
        val hpAlpha = rc / (rc + dt)

        val hpFiltered = FloatArray(input.size)
        var prevIn = 0.0
        var prevOut = 0.0
        for (i in input.indices) {
            val x = input[i] / 32768.0
            val y = hpAlpha * (prevOut + x - prevIn)
            prevIn = x
            prevOut = y
            hpFiltered[i] = y.toFloat()
        }

        // Step 2: Estimate background noise floor from the quietest 15% of 20ms frames
        val frameSize = max(128, (sampleRate * 0.02).toInt())
        val frameCount = max(1, hpFiltered.size / frameSize)
        val frameRms = FloatArray(frameCount)
        for (f in 0 until frameCount) {
            val start = f * frameSize
            val end = min(hpFiltered.size, start + frameSize)
            var sumSq = 0.0
            for (k in start until end) {
                val v = hpFiltered[k].toDouble()
                sumSq += v * v
            }
            frameRms[f] = sqrt(sumSq / max(1, end - start)).toFloat()
        }
        val sortedRms = frameRms.sorted()
        val floorIdx = (sortedRms.size * 0.18f).toInt().coerceIn(0, sortedRms.lastIndex)
        val estimatedFloor = sortedRms[floorIdx].coerceIn(0.002f, 0.14f)
        val gateThreshold = estimatedFloor * (1.25f + strength * 2.4f)
        val minGain = (1f - strength * 0.90f).coerceIn(0.06f, 1f)

        // Step 3: Smooth envelope noise gate + gentle high-frequency hiss smoother
        val attackCoeff = 0.015f
        val releaseCoeff = 0.0018f
        val hissSmooth = (1f - strength * 0.36f).coerceIn(0.55f, 1f)
        var envGain = 1f
        var lpPrev = 0f

        for (i in hpFiltered.indices) {
            val fIdx = (i / frameSize).coerceIn(0, frameCount - 1)
            val rms = frameRms[fIdx]
            val targetGain = if (rms >= gateThreshold) {
                1f
            } else {
                val ratio = (rms / gateThreshold.coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
                minGain + (1f - minGain) * (ratio * ratio)
            }
            envGain += if (targetGain > envGain) {
                (targetGain - envGain) * attackCoeff
            } else {
                (targetGain - envGain) * releaseCoeff
            }

            val gated = hpFiltered[i] * envGain
            // Subtle high-frequency hiss softening
            val smoothed = lpPrev + hissSmooth * (gated - lpPrev)
            lpPrev = smoothed
            output[i] = (smoothed.coerceIn(-0.98f, 0.98f) * 32767f).toInt().toShort()
        }
        return output
    }

    private fun decodeToMonoPcm(context: Context, uri: Uri): Pair<ShortArray, Int>? {
        // Fast path for WAV files
        if (uri.scheme == "file" && uri.path != null) {
            val file = File(uri.path!!)
            if (file.exists() && file.extension.equals("wav", ignoreCase = true) && file.length() > 44L) {
                return readWavToMonoPcm(file)
            }
        }

        // General MediaExtractor + MediaCodec decode (capped to 45s to keep mobile memory snappy)
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            if (uri.scheme == "file" && uri.path != null) {
                extractor.setDataSource(uri.path!!)
            } else {
                extractor.setDataSource(context, uri, null)
            }

            var trackIdx = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val tf = extractor.getTrackFormat(i)
                if (tf.getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")) {
                    trackIdx = i
                    format = tf
                    break
                }
            }
            if (trackIdx < 0 || format == null) return null

            extractor.selectTrack(trackIdx)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else {
                SoundEffectSynthesizer.SAMPLE_RATE
            }
            var channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else {
                1
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val pcmStream = ByteArrayOutputStream(256 * 1024)
            val maxSamples = sampleRate * 45 // Cap offline DSP decode at 45s for fast responsiveness
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var writtenSamples = 0

            while (!outputDone && writtenSamples < maxSamples) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val size = extractor.readSampleData(inBuf, 0)
                            if (size < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, size, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 5_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val shorts = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val count = shorts.remaining()
                            val monoBuf = ByteBuffer.allocate((count / max(1, channelCount)) * 2 + 4)
                                .order(ByteOrder.LITTLE_ENDIAN)
                            var idx = 0
                            while (idx + channelCount <= count && writtenSamples < maxSamples) {
                                var acc = 0
                                for (c in 0 until channelCount) {
                                    acc += shorts.get(idx + c).toInt()
                                }
                                monoBuf.putShort((acc / max(1, channelCount)).toShort())
                                writtenSamples++
                                idx += channelCount
                            }
                            pcmStream.write(monoBuf.array(), 0, monoBuf.position())
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            val bytes = pcmStream.toByteArray()
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val result = ShortArray(bytes.size / 2) { bb.short }
            return result to sampleRate
        } catch (_: Exception) {
            return null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun readWavToMonoPcm(file: File): Pair<ShortArray, Int>? {
        return runCatching {
            FileInputStream(file).use { fis ->
                val header = ByteArray(44)
                if (fis.read(header) != 44) return null
                val hdrBuf = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
                val channels = hdrBuf.getShort(22).toInt().coerceAtLeast(1)
                val sampleRate = hdrBuf.getInt(24).coerceAtLeast(8000)
                val pcmBytes = fis.readBytes()
                val bb = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
                val totalShorts = pcmBytes.size / 2
                val monoCount = totalShorts / channels
                val mono = ShortArray(monoCount)
                for (i in 0 until monoCount) {
                    var sum = 0
                    for (c in 0 until channels) {
                        sum += bb.short.toInt()
                    }
                    mono[i] = (sum / channels).toShort()
                }
                mono to sampleRate
            }
        }.getOrNull()
    }
}
