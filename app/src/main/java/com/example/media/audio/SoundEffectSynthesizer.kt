package com.example.media.audio

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class SfxCategory(val label: String) {
    ALL("All"),
    TRANSITION("Transitions"),
    CINEMATIC("Cinematic"),
    UI_FX("UI & FX"),
    AMBIENCE("Ambience"),
}

data class StudioSoundEffect(
    val id: String,
    val name: String,
    val category: SfxCategory,
    val durationMs: Long,
    val description: String,
)

/**
 * Generates real 44.1 kHz 16-bit PCM WAV studio sound effects on-device via DSP synthesis.
 * Supports instant live preview playback and durable export into project audio storage.
 */
object SoundEffectSynthesizer {

    const val SAMPLE_RATE = 44_100

    val catalog: List<StudioSoundEffect> = listOf(
        StudioSoundEffect("whoosh_fast", "Air Whoosh", SfxCategory.TRANSITION, 950L, "Swept filtered air transition"),
        StudioSoundEffect("riser_tension", "Cinematic Riser", SfxCategory.TRANSITION, 2_400L, "Ascending tension synth sweep"),
        StudioSoundEffect("cinematic_boom", "Sub Impact Boom", SfxCategory.CINEMATIC, 1_800L, "Deep sub-bass cinematic hit"),
        StudioSoundEffect("studio_bell", "Crystal Bell Ding", SfxCategory.CINEMATIC, 1_600L, "Metallic harmonic accent chime"),
        StudioSoundEffect("glitch_zap", "Cyber Glitch Zap", SfxCategory.UI_FX, 650L, "FM digital distortion zap"),
        StudioSoundEffect("camera_shutter", "DSLR Shutter", SfxCategory.UI_FX, 420L, "Crisp dual-stage camera snap"),
        StudioSoundEffect("pop_click", "Bubble Pop", SfxCategory.UI_FX, 350L, "Clean resonant UI pop"),
        StudioSoundEffect("vinyl_crackle", "Lo-Fi Vinyl Bed", SfxCategory.AMBIENCE, 4_000L, "Warm nostalgic vinyl crackle"),
    )

    suspend fun getOrCreatePreviewFile(context: Context, sfx: StudioSoundEffect): File =
        withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, "ncc_sfx_previews").apply { if (!exists()) mkdirs() }
            val outFile = File(cacheDir, "${sfx.id}.wav")
            if (!outFile.exists() || outFile.length() < 128L) {
                val samples = synthesizeSamples(sfx.id, sfx.durationMs)
                writeMonoWav16(outFile, samples, SAMPLE_RATE)
            }
            outFile
        }

    suspend fun renderToProjectAudio(
        context: Context,
        projectId: Long,
        sfx: StudioSoundEffect,
    ): Pair<Uri, List<Float>> = withContext(Dispatchers.IO) {
        val audioDir = File(context.filesDir, "projects/project_$projectId/audio").apply {
            if (!exists()) mkdirs()
        }
        val outFile = File(audioDir, "sfx_${sfx.id}_${System.currentTimeMillis()}.wav")
        val samples = synthesizeSamples(sfx.id, sfx.durationMs)
        writeMonoWav16(outFile, samples, SAMPLE_RATE)
        val peaks = AudioWaveformExtractor.computePeaksFromPcm16(samples)
        Uri.fromFile(outFile) to peaks
    }

    fun writeMonoWav16(file: File, samples: ShortArray, sampleRate: Int = SAMPLE_RATE) {
        val numChannels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * numChannels * bitsPerSample / 8
        val dataSize = samples.size * 2
        val chunkSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM subchunk size
            putShort(1) // PCM format
            putShort(numChannels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((numChannels * bitsPerSample / 8).toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        BufferedOutputStream(FileOutputStream(file), 32_768).use { bos ->
            bos.write(header)
            val pcmBuf = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (s in samples) pcmBuf.putShort(s)
            bos.write(pcmBuf.array())
        }
    }

    private fun synthesizeSamples(id: String, durationMs: Long): ShortArray {
        val count = ((durationMs * SAMPLE_RATE) / 1000L).toInt().coerceAtLeast(1024)
        val out = ShortArray(count)
        val rng = Random(id.hashCode())
        var lpState = 0.0
        var hpState = 0.0
        var prevNoise = 0.0
        var phase = 0.0

        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val norm = i.toDouble() / count.toDouble()
            val sample: Double = when (id) {
                "whoosh_fast" -> {
                    val noise = rng.nextDouble(-1.0, 1.0)
                    val env = sin(PI * norm).pow(1.6)
                    val cutoff = 0.03 + 0.32 * sin(PI * norm)
                    lpState += cutoff * (noise - lpState)
                    val sub = sin(2.0 * PI * (60.0 + 180.0 * norm) * t) * 0.25
                    (lpState * 1.45 + sub) * env
                }
                "riser_tension" -> {
                    val freq = 90.0 * (16.0.pow(norm))
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val saw = ((phase / PI) % 2.0) - 1.0
                    val sine = sin(phase)
                    val noise = rng.nextDouble(-1.0, 1.0)
                    lpState += (0.04 + 0.45 * norm) * (noise - lpState)
                    val env = norm.pow(1.4) * (if (norm > 0.94) (1.0 - (norm - 0.94) / 0.06) else 1.0)
                    (sine * 0.45 + saw * 0.22 + lpState * 0.45) * env
                }
                "cinematic_boom" -> {
                    val freq = 38.0 + 115.0 * exp(-t * 9.5)
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val sub = sin(phase)
                    val punch = sin(phase * 2.0) * exp(-t * 14.0) * 0.55
                    val transientNoise = rng.nextDouble(-1.0, 1.0) * exp(-t * 24.0) * 0.45
                    val env = (1.0 - exp(-t * 220.0)) * exp(-t * 2.3)
                    (sub * 0.85 + punch + transientNoise) * env
                }
                "studio_bell" -> {
                    val env = (1.0 - exp(-t * 300.0)) * exp(-t * 3.1)
                    val f0 = 1046.5 // C6
                    val tone = sin(2.0 * PI * f0 * t) * 0.55 +
                        sin(2.0 * PI * f0 * 2.756 * t) * 0.28 * exp(-t * 2.0) +
                        sin(2.0 * PI * f0 * 5.404 * t) * 0.14 * exp(-t * 4.5)
                    tone * env
                }
                "glitch_zap" -> {
                    val mod = sin(2.0 * PI * (45.0 + 180.0 * norm) * t) * 14.0
                    val carrier = 880.0 * exp(-norm * 2.8)
                    val raw = sin(2.0 * PI * carrier * t + mod)
                    val crushed = (raw * 5.0).toInt() / 5.0
                    val burst = if ((i / 650) % 2 == 0) 1.0 else 0.35
                    val env = (1.0 - norm).pow(0.75) * burst
                    crushed * env * 0.85
                }
                "camera_shutter" -> {
                    val click1 = exp(-((t - 0.015) / 0.006).pow(2.0))
                    val click2 = exp(-((t - 0.125) / 0.008).pow(2.0)) * 0.85
                    val noise = rng.nextDouble(-1.0, 1.0)
                    hpState = 0.82 * (hpState + noise - prevNoise)
                    prevNoise = noise
                    val metal = sin(2.0 * PI * 2450.0 * t) * 0.35
                    (hpState * 0.9 + metal) * (click1 + click2)
                }
                "pop_click" -> {
                    val freq = 240.0 + 680.0 * exp(-t * 34.0)
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val env = (1.0 - exp(-t * 450.0)) * exp(-t * 16.0)
                    sin(phase) * env * 0.92
                }
                "vinyl_crackle" -> {
                    val hiss = rng.nextDouble(-1.0, 1.0) * 0.07
                    lpState += 0.15 * (hiss - lpState)
                    val pop = if (rng.nextDouble() < 0.0018) rng.nextDouble(-0.85, 0.85) else 0.0
                    val hum = sin(2.0 * PI * 60.0 * t) * 0.03
                    val edgeFade = minOf(1.0, norm / 0.05, (1.0 - norm) / 0.05)
                    (lpState + pop + hum) * edgeFade
                }
                else -> 0.0
            }
            out[i] = (sample.coerceIn(-0.98, 0.98) * 32767.0).toInt().toShort()
        }
        return out
    }
}
