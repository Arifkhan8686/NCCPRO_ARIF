package com.example.media.captions

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class SpeechCaptionSessionState(
    val isAvailable: Boolean = true,
    val isListening: Boolean = false,
    val livePartial: String = "",
    val cues: List<TimedCaptionCue> = emptyList(),
    val statusNote: String? = null,
)

/**
 * On-device live speech-to-caption dictation bridge backed by Android SpeechRecognizer.
 * Converts spoken utterances into timestamped caption cues anchored to the timeline playhead.
 */
class LiveSpeechCaptioner(private val appContext: Context) {

    private var engine: SpeechRecognizer? = null
    private var anchorPlayheadMs: Long = 0L
    private var sessionStartWallMs: Long = 0L
    private var utteranceStartWallMs: Long = 0L

    private val _state = MutableStateFlow(
        SpeechCaptionSessionState(
            isAvailable = SpeechRecognizer.isRecognitionAvailable(appContext),
        )
    )
    val state: StateFlow<SpeechCaptionSessionState> = _state.asStateFlow()

    fun startDictation(playheadMs: Long, languageTag: String = Locale.getDefault().toLanguageTag()) {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _state.value = _state.value.copy(
                isAvailable = false,
                isListening = false,
                statusNote = "On-device speech recognition service is unavailable on this device.",
            )
            return
        }

        if (_state.value.cues.isEmpty()) {
            anchorPlayheadMs = playheadMs.coerceAtLeast(0L)
            sessionStartWallMs = System.currentTimeMillis()
        }
        utteranceStartWallMs = System.currentTimeMillis()

        releaseEngineOnly()
        val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        engine = recognizer
        recognizer.setRecognitionListener(buildListener())

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        _state.value = _state.value.copy(
            isListening = true,
            livePartial = "",
            statusNote = "Listening… speak clearly to generate timed captions",
        )
        runCatching { recognizer.startListening(intent) }.onFailure {
            _state.value = _state.value.copy(
                isListening = false,
                statusNote = "Could not start speech recognizer",
            )
        }
    }

    fun stopDictation() {
        runCatching { engine?.stopListening() }
        _state.value = _state.value.copy(isListening = false, livePartial = "")
    }

    fun clearSession() {
        stopDictation()
        _state.value = _state.value.copy(cues = emptyList(), livePartial = "", statusNote = null)
    }

    fun release() {
        releaseEngineOnly()
    }

    private fun releaseEngineOnly() {
        runCatching { engine?.cancel() }
        runCatching { engine?.destroy() }
        engine = null
    }

    private fun buildListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            utteranceStartWallMs = System.currentTimeMillis()
        }

        override fun onBeginningOfSpeech() {
            utteranceStartWallMs = System.currentTimeMillis()
        }

        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() {
            _state.value = _state.value.copy(isListening = false)
        }

        override fun onError(error: Int) {
            val detail = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Audio capture failed"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech service network timeout"
                SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected — tap Speak to try again"
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timed out"
                else -> "Speech recognition stopped"
            }
            _state.value = _state.value.copy(isListening = false, livePartial = "", statusNote = detail)
        }

        override fun onResults(results: Bundle?) {
            val topMatch = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()

            if (topMatch.isNotEmpty()) {
                val previousEnd = _state.value.cues.lastOrNull()?.endMs
                val wallDelta = (utteranceStartWallMs - sessionStartWallMs).coerceAtLeast(0L)
                val startAt = maxOf(anchorPlayheadMs + wallDelta, previousEnd?.plus(80L) ?: anchorPlayheadMs)
                val newCues = SubtitleParser.segmentTranscriptToCues(
                    transcript = topMatch,
                    anchorStartMs = startAt,
                    wordsPerBlock = 4,
                )
                _state.value = _state.value.copy(
                    isListening = false,
                    livePartial = "",
                    cues = _state.value.cues + newCues,
                    statusNote = "Captured ${newCues.size} caption block${if (newCues.size == 1) "" else "s"}",
                )
            } else {
                _state.value = _state.value.copy(isListening = false, livePartial = "")
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotEmpty()) {
                _state.value = _state.value.copy(livePartial = partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
