package com.example.media.audio

import android.content.Context
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.TrackType
import kotlin.math.abs
import kotlin.math.log10

/**
 * Synchronized multi-track audio playback mixer backed by Media3 ExoPlayer instances.
 * Plays all active TrackType.AUDIO clips in sync with the main timeline playhead,
 * applying live Volume (0%-200% with LoudnessEnhancer boost), Mute, Fade In, and Fade Out envelopes.
 */
@OptIn(UnstableApi::class)
class AudioTrackMixer(private val appContext: Context) {

    private data class TrackChannel(
        val itemId: Long,
        var loadedUri: String,
        val player: ExoPlayer,
        var loudnessEnhancer: LoudnessEnhancer? = null,
        var loudnessSessionId: Int = -1,
        var lastUsedTimestampMs: Long = System.currentTimeMillis(),
        var lastAppliedVolume: Float = -1f,
        var lastAppliedGainMb: Int = -1,
    )

    private val channels = LinkedHashMap<Long, TrackChannel>()
    private var audioItems: List<TimelineTrackItemEntity> = emptyList()
    private var masterMuted: Boolean = false

    fun setTrackItems(items: List<TimelineTrackItemEntity>) {
        val nextAudio = items.filter { it.trackType == TrackType.AUDIO.id }
        audioItems = nextAudio

        val activeIds = nextAudio.map { it.id }.toSet()
        val removed = channels.keys.filter { it !in activeIds }
        removed.forEach { id ->
            channels.remove(id)?.let { releaseChannel(it) }
        }

        // Update URI if noise reduction swapped the underlying audio file
        nextAudio.forEach { item ->
            val existing = channels[item.id]
            if (existing != null && existing.loadedUri != item.content) {
                existing.loadedUri = item.content
                existing.lastAppliedVolume = -1f
                existing.player.setMediaItem(MediaItem.fromUri(Uri.parse(item.content)))
                existing.player.prepare()
            }
        }
    }

    fun setMasterMuted(muted: Boolean) {
        masterMuted = muted
        if (muted) {
            channels.values.forEach {
                it.player.volume = 0f
                it.lastAppliedVolume = 0f
                runCatching { it.loudnessEnhancer?.enabled = false }
            }
        }
    }

    fun syncPlayback(playheadMs: Long, isPlaying: Boolean, forceSeek: Boolean = false) {
        if (audioItems.isEmpty()) return

        val inWindowIds = hashSetOf<Long>()
        for (item in audioItems) {
            val isInWindow = playheadMs >= item.startMs && playheadMs < item.endMs
            if (!isInWindow) {
                channels[item.id]?.let { ch ->
                    if (ch.player.isPlaying || ch.player.playWhenReady) {
                        ch.player.playWhenReady = false
                        ch.player.pause()
                    }
                }
                continue
            }
            inWindowIds.add(item.id)
        }

        for (item in audioItems) {
            if (item.id !in inWindowIds) continue

            val channel = getOrCreateChannel(item, activeWindowIds = inWindowIds) ?: continue
            channel.lastUsedTimestampMs = System.currentTimeMillis()
            val offsetMs = (playheadMs - item.startMs).coerceIn(0L, item.durationMs)

            // Apply real-time volume + Fade In + Fade Out envelope
            applyGainAndEnvelope(channel, item, offsetMs)

            val driftMs = abs(channel.player.currentPosition - offsetMs)
            if (forceSeek || driftMs > 180L) {
                channel.player.seekTo(offsetMs)
            }

            if (isPlaying) {
                if (!channel.player.playWhenReady || channel.player.playbackState == Player.STATE_READY && !channel.player.isPlaying) {
                    channel.player.playWhenReady = true
                    channel.player.play()
                }
            } else {
                if (channel.player.playWhenReady || channel.player.isPlaying) {
                    channel.player.playWhenReady = false
                    channel.player.pause()
                }
            }
        }
    }

    fun pauseAll() {
        channels.values.forEach { ch ->
            ch.player.playWhenReady = false
            ch.player.pause()
        }
    }

    fun release() {
        channels.values.forEach { releaseChannel(it) }
        channels.clear()
    }

    private fun releaseChannel(ch: TrackChannel) {
        runCatching { ch.loudnessEnhancer?.release() }
        ch.loudnessEnhancer = null
        ch.loudnessSessionId = -1
        runCatching { ch.player.release() }
    }

    private fun getOrCreateChannel(
        item: TimelineTrackItemEntity,
        activeWindowIds: Set<Long>,
    ): TrackChannel? {
        channels[item.id]?.let { return it }

        // Enforce strict ExoPlayer pool ceiling (max 4 concurrent channels) with LRU eviction
        if (channels.size >= MAX_CONCURRENT_CHANNELS) {
            val evictCandidate = channels.values
                .filter { it.itemId !in activeWindowIds }
                .minByOrNull { it.lastUsedTimestampMs }
            if (evictCandidate != null) {
                channels.remove(evictCandidate.itemId)?.let { releaseChannel(it) }
            } else {
                // All 4 hardware slots are actively playing at this playhead timestamp
                return null
            }
        }

        val player = ExoPlayer.Builder(appContext).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
            setMediaItem(MediaItem.fromUri(Uri.parse(item.content)))
            prepare()
        }
        val channel = TrackChannel(
            itemId = item.id,
            loadedUri = item.content,
            player = player,
        )
        channels[item.id] = channel
        return channel
    }

    private fun applyGainAndEnvelope(
        channel: TrackChannel,
        item: TimelineTrackItemEntity,
        offsetMs: Long,
    ) {
        if (masterMuted || item.isMuted) {
            if (channel.lastAppliedVolume != 0f) {
                channel.player.volume = 0f
                channel.lastAppliedVolume = 0f
            }
            if (channel.lastAppliedGainMb != 0) {
                runCatching { channel.loudnessEnhancer?.enabled = false }
                channel.lastAppliedGainMb = 0
            }
            return
        }

        val envelope = AudioWaveformExtractor.computeFadeEnvelope(
            offsetMs = offsetMs,
            durationMs = item.durationMs,
            fadeInMs = item.fadeInMs,
            fadeOutMs = item.fadeOutMs,
        )
        val effectiveGain = (item.volume.coerceIn(0f, 2f) * envelope)
        val targetVol = effectiveGain.coerceIn(0f, 1f)
        if (abs(channel.lastAppliedVolume - targetVol) >= 0.005f) {
            channel.player.volume = targetVol
            channel.lastAppliedVolume = targetVol
        }

        // Apply real LoudnessEnhancer boost when user dials volume between 101% and 200%
        if (effectiveGain > 1.02f) {
            val sessionId = channel.player.audioSessionId
            if (sessionId > 0) {
                if (channel.loudnessEnhancer != null && channel.loudnessSessionId != sessionId) {
                    runCatching { channel.loudnessEnhancer?.release() }
                    channel.loudnessEnhancer = null
                    channel.loudnessSessionId = -1
                    channel.lastAppliedGainMb = -1
                }
                val enhancer = channel.loudnessEnhancer ?: runCatching {
                    LoudnessEnhancer(sessionId)
                }.getOrNull()?.also {
                    channel.loudnessEnhancer = it
                    channel.loudnessSessionId = sessionId
                }

                if (enhancer != null) {
                    val gainDb = 20.0 * log10(effectiveGain.toDouble())
                    val gainMb = (gainDb * 100.0).toInt().coerceIn(0, 750)
                    if (abs(channel.lastAppliedGainMb - gainMb) >= 10) {
                        runCatching {
                            enhancer.setTargetGain(gainMb)
                            enhancer.enabled = true
                            channel.lastAppliedGainMb = gainMb
                        }
                    }
                }
            }
        } else if (channel.lastAppliedGainMb != 0) {
            runCatching { channel.loudnessEnhancer?.enabled = false }
            channel.lastAppliedGainMb = 0
        }
    }

    companion object {
        const val MAX_CONCURRENT_CHANNELS = 4
    }
}
