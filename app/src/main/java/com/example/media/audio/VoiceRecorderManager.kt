package com.example.media.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.NoiseSuppressor
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

data class VoiceRecorderState(
    val isRecording: Boolean = false,
    val elapsedMs: Long = 0L,
    val currentLevel: Float = 0f,
    val liveWaveform: List<Float> = emptyList(),
    val hardwareNoiseSuppressorAvailable: Boolean = NoiseSuppressor.isAvailable(),
    val hardwareNoiseSuppressorEnabled: Boolean = true,
    val errorMessage: String? = null,
)

data class RecordedVoiceClip(
    val uri: String,
    val displayName: String,
    val durationMs: Long,
    val waveformPeaks: List<Float>,
)

/**
 * Real on-device Voiceover Recorder using Android AudioRecord (44.1 kHz 16-bit mono PCM)
 * with optional hardware NoiseSuppressor, live RMS waveform monitoring, and direct WAV output.
 */
class VoiceRecorderManager(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var recordingJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private val capturedPcm = ByteArrayOutputStream(256 * 1024)
    private var recordingStartMs: Long = 0L

    private val _state = MutableStateFlow(VoiceRecorderState())
    val state: StateFlow<VoiceRecorderState> = _state.asStateFlow()

    fun setHardwareNoiseSuppression(enabled: Boolean) {
        _state.value = _state.value.copy(hardwareNoiseSuppressorEnabled = enabled)
        runCatching { noiseSuppressor?.enabled = enabled }
    }

    @SuppressLint("MissingPermission")
    fun startRecording() {
        if (_state.value.isRecording) return
        val sampleRate = SoundEffectSynthesizer.SAMPLE_RATE
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuf <= 0) {
            _state.value = _state.value.copy(errorMessage = "Microphone audio format unsupported on this device")
            return
        }

        val bufferSize = (minBuf * 2).coerceAtLeast(4096)
        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
            )
        }.getOrNull()

        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder?.release()
            _state.value = _state.value.copy(errorMessage = "Could not initialize microphone recorder")
            return
        }

        audioRecord = recorder
        if (NoiseSuppressor.isAvailable()) {
            noiseSuppressor = runCatching {
                NoiseSuppressor.create(recorder.audioSessionId)?.apply {
                    enabled = _state.value.hardwareNoiseSuppressorEnabled
                }
            }.getOrNull()
        }

        synchronized(capturedPcm) { capturedPcm.reset() }
        recordingStartMs = System.currentTimeMillis()
        _state.value = _state.value.copy(
            isRecording = true,
            elapsedMs = 0L,
            currentLevel = 0f,
            liveWaveform = emptyList(),
            errorMessage = null,
        )

        recorder.startRecording()
        recordingJob = scope.launch {
            val readShortBuf = ShortArray(2048)
            val byteBuf = ByteBuffer.allocate(readShortBuf.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            while (isActive && _state.value.isRecording) {
                val readCount = recorder.read(readShortBuf, 0, readShortBuf.size)
                if (readCount > 0) {
                    byteBuf.clear()
                    var sumSq = 0.0
                    for (i in 0 until readCount) {
                        val s = readShortBuf[i]
                        byteBuf.putShort(s)
                        val norm = s / 32768.0
                        sumSq += norm * norm
                    }
                    synchronized(capturedPcm) {
                        capturedPcm.write(byteBuf.array(), 0, readCount * 2)
                    }
                    val rms = sqrt(sumSq / readCount).toFloat()
                    val boosted = (rms * 3.8f).coerceIn(0.05f, 1f)
                    val elapsed = (System.currentTimeMillis() - recordingStartMs).coerceAtLeast(0L)
                    val updatedBars = (_state.value.liveWaveform + boosted).takeLast(48)
                    _state.value = _state.value.copy(
                        elapsedMs = elapsed,
                        currentLevel = boosted,
                        liveWaveform = updatedBars,
                    )
                }
            }
        }
    }

    suspend fun stopAndSave(projectId: Long, labelPrefix: String = "Voiceover"): RecordedVoiceClip? =
        withContext(Dispatchers.IO) {
            stopInternal()
            val bytes = synchronized(capturedPcm) {
                val copy = capturedPcm.toByteArray()
                capturedPcm.reset()
                copy
            }
            if (bytes.size < 4000) return@withContext null

            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val samples = ShortArray(bytes.size / 2) { bb.short }
            val durationMs = ((samples.size.toLong() * 1000L) / SoundEffectSynthesizer.SAMPLE_RATE)
                .coerceAtLeast(500L)

            val audioDir = File(appContext.filesDir, "projects/project_$projectId/audio").apply {
                if (!exists()) mkdirs()
            }
            val timestamp = System.currentTimeMillis()
            val outFile = File(audioDir, "voice_${timestamp}.wav")
            SoundEffectSynthesizer.writeMonoWav16(outFile, samples, SoundEffectSynthesizer.SAMPLE_RATE)
            val peaks = AudioWaveformExtractor.computePeaksFromPcm16(samples)

            RecordedVoiceClip(
                uri = Uri.fromFile(outFile).toString(),
                displayName = "$labelPrefix ${(timestamp / 1000L) % 1000}",
                durationMs = durationMs,
                waveformPeaks = peaks,
            )
        }

    fun cancelRecording() {
        stopInternal()
        synchronized(capturedPcm) { capturedPcm.reset() }
        _state.value = _state.value.copy(
            isRecording = false,
            elapsedMs = 0L,
            currentLevel = 0f,
            liveWaveform = emptyList(),
        )
    }

    fun release() {
        cancelRecording()
        scope.cancel()
    }

    private fun stopInternal() {
        _state.value = _state.value.copy(isRecording = false)
        recordingJob?.cancel()
        recordingJob = null
        runCatching { noiseSuppressor?.release() }
        noiseSuppressor = null
        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
    }
}
