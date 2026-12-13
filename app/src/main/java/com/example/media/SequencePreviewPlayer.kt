package com.example.media

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import android.media.audiofx.LoudnessEnhancer
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.local.MediaClipEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.MediaType
import com.example.data.model.TransitionType
import com.example.media.audio.AudioTrackMixer
import com.example.media.audio.AudioWaveformExtractor
import kotlin.math.abs
import kotlin.math.log10
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ClipTimelineWindow(
    val clip: MediaClipEntity,
    val startMs: Long,
    val endMs: Long,
)

data class PlaybackSnapshot(
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val activeClipIndex: Int = -1,
    val activeClip: MediaClipEntity? = null,
    val activeClipOffsetMs: Long = 0L,
    val activeClipProgress: Float = 0f,
    val activeTransition: TransitionType = TransitionType.NONE,
    val activeTransitionProgress: Float = 1f,
    val clipWindows: List<ClipTimelineWindow> = emptyList(),
    val isMuted: Boolean = false,
    val isLooping: Boolean = true,
    val activePlaybackSpeed: Float = 1f,
    val playerError: String? = null,
)

/**
 * Unified Media3 ExoPlayer + Photo Slideshow sequence preview engine.
 * Supports trimmed video clips, real Media3 OpenGL VideoEffects (Brightness, Contrast,
 * Saturation, Exposure, Temperature, Tint, Sharpness, Blur), Speed Control (0.25x-4.0x),
 * Reverse Video playback stepping, frame-by-frame navigation, and clip transitions.
 */
@OptIn(UnstableApi::class)
class SequencePreviewPlayer(context: Context) {

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(context.applicationContext).build()
    private val audioTrackMixer = AudioTrackMixer(context.applicationContext)
    private var videoLoudnessEnhancer: LoudnessEnhancer? = null
    private var videoLoudnessSessionId: Int = -1
    private var lastAppliedVideoVolume: Float = -1f
    private var lastAppliedLoudnessMb: Int = -1

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null

    private var windows: List<ClipTimelineWindow> = emptyList()
    private var loadedClipSignature: String? = null
    private var activeSimulatedElapsedMs: Long = 0L
    private var lastAppliedPlaybackSpeed: Float = 1f
    private var isPlayingInternal: Boolean = false

    private val _snapshot = MutableStateFlow(PlaybackSnapshot())
    val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            val activeClip = _snapshot.value.activeClip
            if (playbackState == Player.STATE_ENDED && isPlayingInternal && activeClip?.isReversed != true) {
                advanceFromActiveClip()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _snapshot.value = _snapshot.value.copy(
                isPlaying = false,
                playerError = error.localizedMessage ?: "Unable to decode video clip",
            )
            isPlayingInternal = false
            stopTicker()
        }
    }

    init {
        exoPlayer.addListener(playerListener)
        exoPlayer.repeatMode = Player.REPEAT_MODE_OFF
    }

    fun setClips(clips: List<MediaClipEntity>) {
        var cursor = 0L
        val newWindows = clips.map { clip ->
            val duration = clip.durationMs.coerceAtLeast(300L)
            val window = ClipTimelineWindow(clip = clip, startMs = cursor, endMs = cursor + duration)
            cursor += duration
            window
        }
        val previousClipsSame = windows.size == newWindows.size &&
            windows.zip(newWindows).all { (a, b) -> a.clip == b.clip }
        if (previousClipsSame) return

        windows = newWindows
        val total = cursor

        if (windows.isEmpty()) {
            pause()
            loadedClipSignature = null
            exoPlayer.clearMediaItems()
            _snapshot.value = _snapshot.value.copy(
                isPlaying = false,
                positionMs = 0L,
                totalDurationMs = 0L,
                activeClipIndex = -1,
                activeClip = null,
                activeClipOffsetMs = 0L,
                activeClipProgress = 0f,
                activeTransition = TransitionType.NONE,
                activeTransitionProgress = 1f,
                clipWindows = emptyList(),
                playerError = null,
            )
            return
        }

        val clampedPos = _snapshot.value.positionMs.coerceIn(0L, (total - 1L).coerceAtLeast(0L))
        seekToSequencePosition(clampedPos, keepPlaying = isPlayingInternal)
    }

    fun setTrackItems(items: List<TimelineTrackItemEntity>) {
        audioTrackMixer.setTrackItems(items)
        audioTrackMixer.syncPlayback(_snapshot.value.positionMs, isPlayingInternal, forceSeek = false)
    }

    fun togglePlayPause() {
        if (windows.isEmpty()) return
        if (isPlayingInternal) pause() else play()
    }

    fun play() {
        if (windows.isEmpty()) return
        val total = windows.last().endMs
        val currentPos = _snapshot.value.positionMs
        val targetPos = if (currentPos >= total - 50L) 0L else currentPos
        isPlayingInternal = true
        seekToSequencePosition(targetPos, keepPlaying = true)
        startTicker()
    }

    fun pause() {
        isPlayingInternal = false
        exoPlayer.pause()
        audioTrackMixer.pauseAll()
        stopTicker()
        _snapshot.value = _snapshot.value.copy(isPlaying = false)
    }

    fun stepFrame(deltaFrames: Int, fps: Int) {
        if (windows.isEmpty()) return
        pause()
        val frameMs = (1000L / fps.coerceIn(15, 120)).coerceAtLeast(16L)
        val target = (_snapshot.value.positionMs + deltaFrames * frameMs)
            .coerceIn(0L, windows.last().endMs)
        seekToSequencePosition(target, keepPlaying = false)
    }

    fun seekToSequencePosition(positionMs: Long, keepPlaying: Boolean = isPlayingInternal) {
        if (windows.isEmpty()) return
        val total = windows.last().endMs
        val clamped = positionMs.coerceIn(0L, total)
        val index = windows.indexOfFirst { clamped < it.endMs }.takeIf { it >= 0 } ?: windows.lastIndex
        val window = windows[index]
        val offsetInClip = (clamped - window.startMs).coerceIn(0L, window.clip.durationMs)

        val (transType, transProgress) = computeTransitionState(index, window.clip, offsetInClip)
        val instantSpeed = if (window.clip.mediaType == MediaType.VIDEO.id) {
            window.clip.parsedSpeedCurve().speedAtTimelineOffset(
                timelineOffsetMs = offsetInClip,
                sourceSpanMs = window.clip.trimmedSourceSpanMs,
                isReversed = window.clip.isReversed,
            )
        } else {
            1f
        }

        _snapshot.value = _snapshot.value.copy(
            positionMs = clamped,
            totalDurationMs = total,
            activeClipIndex = index,
            activeClip = window.clip,
            activeClipOffsetMs = offsetInClip,
            activeClipProgress = (offsetInClip.toFloat() / window.clip.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
            activeTransition = transType,
            activeTransitionProgress = transProgress,
            clipWindows = windows,
            isPlaying = keepPlaying,
            activePlaybackSpeed = instantSpeed,
            playerError = null,
        )

        if (window.clip.mediaType == MediaType.VIDEO.id) {
            loadAndSeekVideoClip(window.clip, offsetInClip, keepPlaying)
            if (window.clip.isReversed) {
                activeSimulatedElapsedMs = offsetInClip
            }
        } else {
            exoPlayer.pause()
            activeSimulatedElapsedMs = offsetInClip
        }

        isPlayingInternal = keepPlaying
        audioTrackMixer.syncPlayback(clamped, keepPlaying, forceSeek = true)
        if (keepPlaying) startTicker() else stopTicker()
    }

    fun seekToClip(index: Int) {
        val window = windows.getOrNull(index) ?: return
        seekToSequencePosition(window.startMs, keepPlaying = isPlayingInternal)
    }

    fun skipToPreviousClip() {
        if (windows.isEmpty()) return
        val currentIdx = _snapshot.value.activeClipIndex.coerceAtLeast(0)
        val currentWindow = windows[currentIdx]
        val offsetInCurrent = _snapshot.value.positionMs - currentWindow.startMs
        val targetIdx = if (offsetInCurrent > 1_200L) currentIdx else (currentIdx - 1).coerceAtLeast(0)
        seekToClip(targetIdx)
    }

    fun skipToNextClip() {
        if (windows.isEmpty()) return
        val currentIdx = _snapshot.value.activeClipIndex.coerceAtLeast(0)
        val targetIdx = (currentIdx + 1).coerceAtMost(windows.lastIndex)
        seekToClip(targetIdx)
    }

    fun toggleMute() {
        val nextMuted = !_snapshot.value.isMuted
        audioTrackMixer.setMasterMuted(nextMuted)
        _snapshot.value = _snapshot.value.copy(isMuted = nextMuted)
        val active = _snapshot.value.activeClip
        if (active != null && active.mediaType == MediaType.VIDEO.id) {
            applyVideoClipAudioEnvelope(active, _snapshot.value.activeClipOffsetMs)
        } else {
            exoPlayer.volume = if (nextMuted) 0f else 1f
        }
    }

    fun toggleLoop() {
        val nextLoop = !_snapshot.value.isLooping
        _snapshot.value = _snapshot.value.copy(isLooping = nextLoop)
    }

    fun release() {
        stopTicker()
        audioTrackMixer.release()
        runCatching { videoLoudnessEnhancer?.release() }
        videoLoudnessEnhancer = null
        videoLoudnessSessionId = -1
        lastAppliedVideoVolume = -1f
        lastAppliedLoudnessMb = -1
        exoPlayer.removeListener(playerListener)
        exoPlayer.release()
        scope.cancel()
    }

    private fun computeTransitionState(
        clipIndex: Int,
        clip: MediaClipEntity,
        offsetInClipMs: Long,
    ): Pair<TransitionType, Float> {
        if (clipIndex <= 0) return TransitionType.NONE to 1f
        val transition = TransitionType.fromId(clip.transitionType)
        if (transition == TransitionType.NONE) return TransitionType.NONE to 1f
        val transDur = clip.transitionDurationMs.coerceIn(150L, clip.durationMs.coerceAtLeast(150L))
        if (offsetInClipMs >= transDur) return TransitionType.NONE to 1f
        return transition to (offsetInClipMs.toFloat() / transDur.toFloat()).coerceIn(0f, 1f)
    }

    private fun buildClipSignature(clip: MediaClipEntity): String = listOf(
        clip.id,
        clip.uri,
        clip.trimStartMs,
        clip.effectiveTrimEndMs,
        clip.brightness,
        clip.contrast,
        clip.saturation,
        clip.exposure,
        clip.temperature,
        clip.tint,
        clip.sharpness,
        clip.highlights,
        clip.shadows,
        clip.blurRadius,
        clip.filterId,
        clip.filterIntensity,
        clip.effectId,
        clip.effectIntensity,
    ).joinToString("_")

    private fun loadAndSeekVideoClip(clip: MediaClipEntity, timelineOffsetMs: Long, shouldPlay: Boolean) {
        val trimStart = clip.trimStartMs.coerceAtLeast(0L)
        val trimEnd = clip.effectiveTrimEndMs.coerceAtLeast(trimStart + 300L)
        val sourceSpan = (trimEnd - trimStart).coerceAtLeast(300L)
        val curve = clip.parsedSpeedCurve()
        val signature = buildClipSignature(clip)

        if (loadedClipSignature != signature) {
            loadedClipSignature = signature
            val builder = MediaItem.Builder().setUri(Uri.parse(clip.uri))
            if (trimStart > 0L || trimEnd < clip.effectiveSourceDurationMs) {
                builder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(trimStart)
                        .setEndPositionMs(trimEnd)
                        .build()
                )
            }
            val effects = VideoEffectBuilder.buildMedia3Effects(clip)
            exoPlayer.setVideoEffects(effects)
            exoPlayer.setMediaItem(builder.build())
            exoPlayer.prepare()
        }

        val sourceSeekPos = curve.sourceOffsetForTimelineOffset(
            timelineOffsetMs = timelineOffsetMs,
            sourceSpanMs = sourceSpan,
            isReversed = clip.isReversed,
        ).coerceIn(0L, sourceSpan)

        val instantSpeed = curve.speedAtSourceFraction(
            (sourceSeekPos.toFloat() / sourceSpan.toFloat()).coerceIn(0f, 1f)
        ).coerceIn(0.25f, 4.0f)

        exoPlayer.playbackParameters = PlaybackParameters(instantSpeed)
        lastAppliedPlaybackSpeed = instantSpeed
        applyVideoClipAudioEnvelope(clip, timelineOffsetMs)
        exoPlayer.seekTo(sourceSeekPos)

        if (clip.isReversed) {
            // Reverse playback is stepped smoothly backwards in the ticker loop
            exoPlayer.playWhenReady = false
            exoPlayer.pause()
        } else {
            exoPlayer.playWhenReady = shouldPlay
            if (shouldPlay) exoPlayer.play() else exoPlayer.pause()
        }
    }

    private fun applyVideoClipAudioEnvelope(clip: MediaClipEntity, offsetInClipMs: Long) {
        if (_snapshot.value.isMuted || clip.isReversed || clip.isMuted) {
            if (lastAppliedVideoVolume != 0f) {
                exoPlayer.volume = 0f
                lastAppliedVideoVolume = 0f
            }
            if (lastAppliedLoudnessMb != 0) {
                runCatching { videoLoudnessEnhancer?.enabled = false }
                lastAppliedLoudnessMb = 0
            }
            return
        }
        val fadeEnv = AudioWaveformExtractor.computeFadeEnvelope(
            offsetMs = offsetInClipMs,
            durationMs = clip.durationMs,
            fadeInMs = clip.fadeInMs,
            fadeOutMs = clip.fadeOutMs,
        )
        val effectiveGain = clip.volume.coerceIn(0f, 2f) * fadeEnv
        val targetVol = effectiveGain.coerceIn(0f, 1f)
        if (abs(lastAppliedVideoVolume - targetVol) >= 0.005f) {
            exoPlayer.volume = targetVol
            lastAppliedVideoVolume = targetVol
        }

        if (effectiveGain > 1.02f) {
            val sessionId = exoPlayer.audioSessionId
            if (sessionId > 0) {
                if (videoLoudnessEnhancer != null && videoLoudnessSessionId != sessionId) {
                    runCatching { videoLoudnessEnhancer?.release() }
                    videoLoudnessEnhancer = null
                    videoLoudnessSessionId = -1
                    lastAppliedLoudnessMb = -1
                }
                val enhancer = videoLoudnessEnhancer ?: runCatching {
                    LoudnessEnhancer(sessionId)
                }.getOrNull()?.also {
                    videoLoudnessEnhancer = it
                    videoLoudnessSessionId = sessionId
                }
                if (enhancer != null) {
                    val gainDb = 20.0 * log10(effectiveGain.toDouble())
                    val gainMb = (gainDb * 100.0).toInt().coerceIn(0, 750)
                    if (abs(lastAppliedLoudnessMb - gainMb) >= 10) {
                        runCatching {
                            enhancer.setTargetGain(gainMb)
                            enhancer.enabled = true
                            lastAppliedLoudnessMb = gainMb
                        }
                    }
                }
            }
        } else if (lastAppliedLoudnessMb != 0) {
            runCatching { videoLoudnessEnhancer?.enabled = false }
            lastAppliedLoudnessMb = 0
        }
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            var lastTickNs = System.nanoTime()
            var reverseSeekAccumMs = 0L
            while (isActive && isPlayingInternal) {
                delay(33L)
                val nowNs = System.nanoTime()
                val deltaMs = ((nowNs - lastTickNs) / 1_000_000L).coerceIn(1L, 120L)
                lastTickNs = nowNs

                val currentIdx = _snapshot.value.activeClipIndex
                val window = windows.getOrNull(currentIdx) ?: continue
                val total = windows.last().endMs
                val clip = window.clip

                if (clip.mediaType == MediaType.VIDEO.id && !clip.isReversed) {
                    val curve = clip.parsedSpeedCurve()
                    val span = clip.trimmedSourceSpanMs.coerceAtLeast(300L)
                    val sourcePos = exoPlayer.currentPosition.coerceIn(0L, span)
                    val timelinePosInClip = curve.timelineOffsetForSourceOffset(sourcePos, span)
                        .coerceIn(0L, clip.durationMs)
                    val instantSpeed = curve.speedAtSourceFraction(
                        (sourcePos.toFloat() / span.toFloat()).coerceIn(0f, 1f)
                    ).coerceIn(0.25f, 4.0f)
                    if (abs(instantSpeed - lastAppliedPlaybackSpeed) >= 0.03f) {
                        exoPlayer.playbackParameters = PlaybackParameters(instantSpeed)
                        lastAppliedPlaybackSpeed = instantSpeed
                    }

                    val globalPos = (window.startMs + timelinePosInClip).coerceAtMost(total)
                    val (transType, transProgress) = computeTransitionState(currentIdx, clip, timelinePosInClip)
                    applyVideoClipAudioEnvelope(clip, timelinePosInClip)
                    audioTrackMixer.syncPlayback(globalPos, isPlaying = true, forceSeek = false)
                    _snapshot.value = _snapshot.value.copy(
                        positionMs = globalPos,
                        totalDurationMs = total,
                        activeClipOffsetMs = timelinePosInClip,
                        activeClipProgress = (timelinePosInClip.toFloat() / clip.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                        activeTransition = transType,
                        activeTransitionProgress = transProgress,
                        activePlaybackSpeed = instantSpeed,
                    )
                    if (timelinePosInClip >= clip.durationMs - 25L && exoPlayer.playbackState == Player.STATE_ENDED) {
                        advanceFromActiveClip()
                    }
                } else {
                    // Photo slide OR Reversed video stepping (supports variable speed curves in reverse too)
                    activeSimulatedElapsedMs += deltaMs
                    if (activeSimulatedElapsedMs >= clip.durationMs) {
                        reverseSeekAccumMs = 0L
                        advanceFromActiveClip()
                    } else {
                        var instantSpeed = 1f
                        if (clip.mediaType == MediaType.VIDEO.id && clip.isReversed) {
                            val curve = clip.parsedSpeedCurve()
                            val span = clip.trimmedSourceSpanMs.coerceAtLeast(300L)
                            instantSpeed = curve.speedAtTimelineOffset(
                                timelineOffsetMs = activeSimulatedElapsedMs,
                                sourceSpanMs = span,
                                isReversed = true,
                            )
                            reverseSeekAccumMs += deltaMs
                            if (reverseSeekAccumMs >= 66L) {
                                reverseSeekAccumMs = 0L
                                val revSourcePos = curve.sourceOffsetForTimelineOffset(
                                    timelineOffsetMs = activeSimulatedElapsedMs,
                                    sourceSpanMs = span,
                                    isReversed = true,
                                ).coerceIn(0L, span)
                                exoPlayer.seekTo(revSourcePos)
                            }
                        }
                        val globalPos = (window.startMs + activeSimulatedElapsedMs).coerceAtMost(total)
                        val (transType, transProgress) = computeTransitionState(currentIdx, clip, activeSimulatedElapsedMs)
                        audioTrackMixer.syncPlayback(globalPos, isPlaying = true, forceSeek = false)
                        _snapshot.value = _snapshot.value.copy(
                            positionMs = globalPos,
                            totalDurationMs = total,
                            activeClipOffsetMs = activeSimulatedElapsedMs,
                            activeClipProgress = (activeSimulatedElapsedMs.toFloat() / clip.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                            activeTransition = transType,
                            activeTransitionProgress = transProgress,
                            activePlaybackSpeed = instantSpeed,
                        )
                    }
                }
            }
        }
    }

    private fun advanceFromActiveClip() {
        if (windows.isEmpty()) return
        val nextIndex = _snapshot.value.activeClipIndex + 1
        if (nextIndex < windows.size) {
            seekToSequencePosition(windows[nextIndex].startMs, keepPlaying = true)
        } else if (_snapshot.value.isLooping) {
            seekToSequencePosition(0L, keepPlaying = true)
        } else {
            val total = windows.last().endMs
            isPlayingInternal = false
            exoPlayer.pause()
            audioTrackMixer.pauseAll()
            stopTicker()
            _snapshot.value = _snapshot.value.copy(
                isPlaying = false,
                positionMs = total,
                activeClipProgress = 1f,
                activeTransition = TransitionType.NONE,
                activeTransitionProgress = 1f,
            )
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }
}
