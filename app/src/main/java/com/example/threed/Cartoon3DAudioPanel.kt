package com.example.threed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.TimeFormatter
import com.example.data.local.TimelineTrackItemEntity
import com.example.media.audio.SoundEffectSynthesizer
import com.example.media.audio.StudioSoundEffect
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * PHASE 9: 3D Studio Audio & Sound Design Panel.
 * - Import real audio files (Background Music, Character Voice, Sound Effects) via SAF.
 * - Synthesize real 44.1 kHz PCM WAV studio sound effects directly onto the project AUD track.
 * - Adjust volume (0%–200%), mute, start offset, duration trim, and delete audio clips.
 * - Align 3D character auto lip-sync timing offset with project audio tracks.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Cartoon3DAudioPanel(
    audioItems: List<TimelineTrackItemEntity>,
    selectedAudioCategory: String,
    selectedLayer: ThreeDLayerSpec?,
    sceneDurationMs: Long,
    onSelectAudioCategory: (String) -> Unit,
    onImportAudio: () -> Unit,
    onAddStudioSfx: (StudioSoundEffect) -> Unit,
    onUpdateAudioSettings: (itemId: Long, volume: Float, isMuted: Boolean) -> Unit,
    onUpdateAudioTiming: (itemId: Long, startMs: Long, durationMs: Long) -> Unit,
    onDeleteAudio: (itemId: Long) -> Unit,
    onUpdateLipSync: ((ThreeDLipSyncConfig) -> ThreeDLipSyncConfig) -> Unit,
) {
    val safeSceneDur = sceneDurationMs.coerceAtLeast(1_000L)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
            Column {
                Text("Audio & Sound Design", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(
                    text = "${audioItems.size} Audio Track${if (audioItems.size == 1) "" else "s"} · Music, Voice & SFX",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }
        OutlinedButton(
            onClick = onImportAudio,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.85f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
                .height(40.dp)
                .testTag("threed_audio_import_btn"),
        ) {
            Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = ProGold, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Import Audio", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ProGold)
        }
    }

    // Audio Category Selector
    Text("Audio Track Category", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            "music" to "Background Music",
            "voice" to "Character Voice",
            "sfx" to "Sound Effects",
        ).forEach { (id, label) ->
            StudioFilterChip(
                label = label,
                selected = selectedAudioCategory == id,
                testTag = "threed_audio_cat_$id",
                onClick = { onSelectAudioCategory(id) },
            )
        }
    }

    // Built-in DSP-synthesized Studio SFX Rack
    Text("Built-in Studio Sound Effects (Real WAV)", style = MaterialTheme.typography.labelMedium, color = ProGold)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(SoundEffectSynthesizer.catalog, key = { it.id }) { sfx ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = NavySurface,
                border = BorderStroke(1.dp, NavyBorderSubtle),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column {
                        Text(sfx.name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Text(
                            text = "${sfx.category.label} · ${"%.1f".format(sfx.durationMs / 1000f)}s",
                            fontSize = 9.sp,
                            color = TextMuted,
                        )
                    }
                    OutlinedButton(
                        onClick = { onAddStudioSfx(sfx) },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("threed_audio_sfx_${sfx.id}"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add ${sfx.name}", tint = ElectricCyan, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("Add", fontSize = 10.sp, color = ElectricCyan)
                    }
                }
            }
        }
    }

    // Active Project Audio Clips
    Text("Active Project Audio Tracks", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    if (audioItems.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "No audio tracks yet. Import music or character voice, or add a Studio SFX above to sync with your 3D timeline.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                modifier = Modifier.padding(12.dp),
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            audioItems.forEach { item ->
                val categoryLabel = when (item.audioCategory.lowercase()) {
                    "voice" -> "Voice"
                    "sfx" -> "SFX"
                    else -> "Music"
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, if (item.isMuted) NavyBorderSubtle else ProGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("threed_audio_item_${item.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = if (item.audioCategory == "voice") Icons.Rounded.RecordVoiceOver else Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = if (item.isMuted) TextMuted else ElectricCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.label.ifBlank { "Audio Track" },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (item.isMuted) TextMuted else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "$categoryLabel · ${TimeFormatter.formatDuration(item.startMs)}–${TimeFormatter.formatDuration(item.endMs)} · ${(item.volume * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onUpdateAudioSettings(item.id, item.volume, !item.isMuted) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("threed_audio_mute_${item.id}"),
                                ) {
                                    Icon(
                                        imageVector = if (item.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = if (item.isMuted) "Unmute audio" else "Mute audio",
                                        tint = if (item.isMuted) StatusCrimson else ProGold,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteAudio(item.id) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("threed_audio_del_${item.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete audio clip",
                                        tint = StatusCrimson,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        // Volume Slider (0%–200%)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Volume", fontSize = 11.sp, color = TextSecondary, modifier = Modifier.width(52.dp))
                            Slider(
                                value = item.volume.coerceIn(0f, 2f),
                                onValueChange = { v -> onUpdateAudioSettings(item.id, v, item.isMuted) },
                                valueRange = 0f..2f,
                                colors = SliderDefaults.colors(
                                    thumbColor = ProGold,
                                    activeTrackColor = ElectricBlue,
                                    inactiveTrackColor = NavyBorder,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("threed_audio_vol_${item.id}"),
                            )
                            Text(
                                text = "${(item.volume * 100f).roundToInt()}%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ProGold,
                                modifier = Modifier.width(40.dp),
                            )
                        }

                        // Start & Duration Trim Sliders
                        val maxStartSec = (safeSceneDur / 1000f).coerceAtLeast(1f)
                        ThreeDAxisSliderRow(
                            label = "Start",
                            value = (item.startMs / 1000f).coerceIn(0f, maxStartSec),
                            range = 0f..maxStartSec,
                            tag = "threed_audio_start_${item.id}",
                            suffix = "s",
                        ) { sec ->
                            val newStart = (sec * 1000f).roundToLong().coerceAtLeast(0L)
                            onUpdateAudioTiming(item.id, newStart, item.durationMs)
                        }

                        val maxDurSec = maxOf(safeSceneDur, item.durationMs, 2_000L) / 1000f
                        ThreeDAxisSliderRow(
                            label = "Length",
                            value = (item.durationMs / 1000f).coerceIn(0.4f, maxDurSec),
                            range = 0.4f..maxDurSec,
                            tag = "threed_audio_dur_${item.id}",
                            suffix = "s",
                        ) { sec ->
                            val newDur = (sec * 1000f).roundToLong().coerceAtLeast(400L)
                            onUpdateAudioTiming(item.id, item.startMs, newDur)
                        }
                    }
                }
            }
        }
    }

    // Lip-Sync Alignment Quick Card for active 3D character
    if (selectedLayer != null && selectedLayer.modelPreset == ThreeDModelPreset.CARTOON_CHARACTER) {
        val lip = selectedLayer.characterConfig.lipSync
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ElectricBlueContainer.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Lip-Sync Alignment · ${selectedLayer.label}", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                        Text("Aligns 3D jaw & visemes to voice/audio track", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    Switch(
                        checked = lip.autoLipSyncEnabled,
                        onCheckedChange = { enabled -> onUpdateLipSync { it.copy(autoLipSyncEnabled = enabled) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = ProGold, checkedTrackColor = ElectricBlueContainer),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Sync Offset", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text(
                        text = "${if (lip.timingOffsetMs >= 0L) "+" else ""}${lip.timingOffsetMs} ms",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ProGold,
                    )
                }
                Slider(
                    value = lip.timingOffsetMs.toFloat().coerceIn(-500f, 500f),
                    onValueChange = { v -> onUpdateLipSync { it.copy(timingOffsetMs = v.roundToInt().toLong()) } },
                    valueRange = -500f..500f,
                    colors = SliderDefaults.colors(
                        thumbColor = ProGold,
                        activeTrackColor = ElectricCyan,
                        inactiveTrackColor = NavySurface,
                    ),
                    modifier = Modifier.testTag("threed_audio_lipsync_offset"),
                )
            }
        }
    }
}
