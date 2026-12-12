package com.example.ui.workspace.components

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.TimeFormatter
import com.example.data.local.MediaClipEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.media.audio.AudioWaveformExtractor
import com.example.media.audio.RecordedVoiceClip
import com.example.media.audio.SfxCategory
import com.example.media.audio.SoundEffectSynthesizer
import com.example.media.audio.StudioSoundEffect
import com.example.media.audio.VoiceRecorderManager
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusTeal
import com.example.ui.theme.StatusViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/**
 * Central Audio Studio Hub Sheet: Add Music, Voice Recording, Studio Sound Effects, Extract Audio.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioStudioHubSheet(
    canExtractFromVideo: Boolean,
    onDismiss: () -> Unit,
    onAddMusic: () -> Unit,
    onOpenVoiceRecorder: () -> Unit,
    onOpenSoundEffects: () -> Unit,
    onExtractVideoAudio: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Audio Studio",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
            )
            Text(
                text = "Import music, record studio voiceovers, layer synthesized SFX, or extract audio from video.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )

            AudioHubActionCard(
                title = "Add Music",
                subtitle = "Import MP3, M4A, WAV, or AAC tracks with real waveform analysis",
                icon = Icons.Rounded.LibraryMusic,
                accent = StatusViolet,
                enabled = true,
                testTag = "audio_hub_add_music",
                onClick = {
                    onDismiss()
                    onAddMusic()
                },
            )
            AudioHubActionCard(
                title = "Voice Recording",
                subtitle = "Record 44.1 kHz studio voiceover with live waveform & noise suppression",
                icon = Icons.Rounded.Mic,
                accent = StatusCrimson,
                enabled = true,
                testTag = "audio_hub_voice_record",
                onClick = {
                    onDismiss()
                    onOpenVoiceRecorder()
                },
            )
            AudioHubActionCard(
                title = "Sound Effects Library",
                subtitle = "Preview & add studio whooshes, impacts, glitch zaps, shutter & ambience",
                icon = Icons.Rounded.GraphicEq,
                accent = ElectricCyan,
                enabled = true,
                testTag = "audio_hub_sfx",
                onClick = {
                    onDismiss()
                    onOpenSoundEffects()
                },
            )
            AudioHubActionCard(
                title = "Extract Audio from Video",
                subtitle = if (canExtractFromVideo) {
                    "Demux audio from the active video clip onto the AUD track"
                } else {
                    "Import or select a video clip first to extract its audio"
                },
                icon = Icons.Rounded.AudioFile,
                accent = ProGold,
                enabled = canExtractFromVideo,
                testTag = "audio_hub_extract",
                onClick = {
                    onDismiss()
                    onExtractVideoAudio()
                },
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AudioHubActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) NavyCard else NavyDeep,
        border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.45f) else NavyBorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = if (enabled) 0.18f else 0.08f),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (enabled) accent else TextMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) TextPrimary else TextMuted,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) TextSecondary else TextMuted,
                )
            }
        }
    }
}

/**
 * Live Studio Voiceover Recorder Sheet with runtime RECORD_AUDIO permission handling,
 * real-time scrolling RMS waveform visualizer, hardware NoiseSuppressor switch, and WAV save.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceRecorderSheet(
    projectId: Long,
    onDismiss: () -> Unit,
    onSaveRecording: (RecordedVoiceClip) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recorder = remember(context) { VoiceRecorderManager(context.applicationContext) }
    val recState by recorder.state.collectAsStateWithLifecycle()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedMsg by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasMicPermission = granted
            if (granted) {
                permissionDeniedMsg = null
                recorder.startRecording()
            } else {
                permissionDeniedMsg = "Microphone permission is required to record voiceovers."
            }
        },
    )

    DisposableEffect(recorder) {
        onDispose { recorder.release() }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = {
            recorder.cancelRecording()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Voiceover Studio", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    Text("44.1 kHz PCM · Saves directly to Audio Track", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (recState.isRecording) StatusCrimson.copy(alpha = 0.22f) else NavyCard,
                    border = BorderStroke(1.dp, if (recState.isRecording) StatusCrimson else NavyBorder),
                ) {
                    Text(
                        text = if (recState.isRecording) "REC" else "READY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (recState.isRecording) StatusCrimson else TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // Timer readout
            val tenths = (recState.elapsedMs % 1000L) / 100L
            Text(
                text = "${TimeFormatter.formatDuration(recState.elapsedMs)}.$tenths",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = if (recState.isRecording) StatusCrimson else TextPrimary,
            )

            // Live Waveform Visualizer Canvas
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavyDeep,
                border = BorderStroke(1.dp, if (recState.isRecording) StatusCrimson.copy(alpha = 0.5f) else NavyBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    val bars = recState.liveWaveform
                    val totalSlots = 48
                    val step = size.width / totalSlots
                    val midY = size.height / 2f
                    // Center baseline
                    drawLine(
                        color = NavyBorder,
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 1.5f,
                    )
                    for (i in 0 until totalSlots) {
                        val barIdx = i - (totalSlots - bars.size)
                        val amp = if (barIdx in bars.indices) bars[barIdx] else 0.06f
                        val halfH = (size.height * 0.45f * amp).coerceAtLeast(3f)
                        val x = i * step + step / 2f
                        drawLine(
                            color = if (barIdx in bars.indices) StatusCrimson else NavyBorderSubtle,
                            start = Offset(x, midY - halfH),
                            end = Offset(x, midY + halfH),
                            strokeWidth = (step * 0.52f).coerceIn(2.5f, 6f),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }

            // Hardware Noise Suppression Switch
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, NavyBorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Live Hardware Noise Suppression", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(
                            text = if (recState.hardwareNoiseSuppressorAvailable) {
                                "Filters room hiss and background hum while recording"
                            } else {
                                "Hardware DSP unavailable — use Post-Record Noise Reduction"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Switch(
                        checked = recState.hardwareNoiseSuppressorEnabled && recState.hardwareNoiseSuppressorAvailable,
                        enabled = recState.hardwareNoiseSuppressorAvailable,
                        onCheckedChange = recorder::setHardwareNoiseSuppression,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ElectricBlue),
                        modifier = Modifier.testTag("voice_recorder_ns_switch"),
                    )
                }
            }

            (permissionDeniedMsg ?: recState.errorMessage)?.let { err ->
                Text(text = err, style = MaterialTheme.typography.bodySmall, color = StatusCrimson)
            }

            // Primary Record / Stop & Save Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = {
                        recorder.cancelRecording()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("voice_recorder_cancel"),
                ) {
                    Text("Cancel", color = TextSecondary)
                }

                if (!recState.isRecording) {
                    Button(
                        onClick = {
                            if (hasMicPermission) {
                                recorder.startRecording()
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(52.dp)
                            .testTag("voice_recorder_start"),
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Start Recording")
                    }
                } else {
                    Button(
                        onClick = {
                            scope.launch {
                                val saved = recorder.stopAndSave(projectId)
                                if (saved != null) {
                                    onSaveRecording(saved)
                                    onDismiss()
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(52.dp)
                            .testTag("voice_recorder_stop_save"),
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Stop & Add")
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

/**
 * Built-in Studio Sound Effects Library with live synthesized WAV auditioning and one-tap insert.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SoundEffectsSheet(
    onDismiss: () -> Unit,
    onAddSoundEffect: (StudioSoundEffect) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedCategory by remember { mutableStateOf(SfxCategory.ALL) }
    var playingSfxId by remember { mutableStateOf<String?>(null) }
    var previewMediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    val stopPreview = {
        runCatching { previewMediaPlayer?.stop() }
        runCatching { previewMediaPlayer?.release() }
        previewMediaPlayer = null
        playingSfxId = null
    }

    DisposableEffect(Unit) {
        onDispose { stopPreview() }
    }

    val filtered = remember(selectedCategory) {
        if (selectedCategory == SfxCategory.ALL) {
            SoundEffectSynthesizer.catalog
        } else {
            SoundEffectSynthesizer.catalog.filter { it.category == selectedCategory }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = {
            stopPreview()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Studio Sound Effects", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            Text("Tap play to preview real synthesized SFX, then insert directly at the playhead.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SfxCategory.entries.forEach { cat ->
                    val selected = cat == selectedCategory
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = NavyCard,
                            labelColor = TextSecondary,
                            selectedContainerColor = ElectricBlueContainer,
                            selectedLabelColor = TextPrimary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = NavyBorder,
                            selectedBorderColor = ElectricCyan,
                        ),
                        modifier = Modifier.testTag("sfx_cat_${cat.name.lowercase()}"),
                    )
                }
            }

            filtered.forEach { sfx ->
                val isPlaying = playingSfxId == sfx.id
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, if (isPlaying) ElectricCyan else NavyBorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isPlaying) ElectricCyan else ElectricBlueContainer,
                            modifier = Modifier.size(44.dp),
                        ) {
                            IconButton(
                                onClick = {
                                    if (isPlaying) {
                                        stopPreview()
                                    } else {
                                        stopPreview()
                                        playingSfxId = sfx.id
                                        scope.launch {
                                            val file = SoundEffectSynthesizer.getOrCreatePreviewFile(context, sfx)
                                            runCatching {
                                                val mp = MediaPlayer().apply {
                                                    setDataSource(file.absolutePath)
                                                    setOnCompletionListener {
                                                        playingSfxId = null
                                                        runCatching { release() }
                                                        if (previewMediaPlayer == this) previewMediaPlayer = null
                                                    }
                                                    prepare()
                                                    start()
                                                }
                                                previewMediaPlayer = mp
                                            }.onFailure {
                                                playingSfxId = null
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("sfx_preview_${sfx.id}"),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Stop preview" else "Preview ${sfx.name}",
                                    tint = if (isPlaying) NavyVoid else ElectricBlueBright,
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sfx.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${sfx.description} · ${"%.1f".format(sfx.durationMs / 1000f)}s",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Button(
                            onClick = {
                                stopPreview()
                                onAddSoundEffect(sfx)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("sfx_add_${sfx.id}"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add", fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

/**
 * Audio Mixer & DSP Inspector Sheet:
 * Real Waveform Visualizer with Fade In/Out envelope curves, Volume (0%-200% + Mute),
 * Fade In (0-5s), Fade Out (0-5s), and real PCM DSP Noise Reduction (0%-100%).
 * Supports editing both Audio Track items and Main Video Clips.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioClipEditorSheet(
    audioTrackItem: TimelineTrackItemEntity?,
    videoClip: MediaClipEntity?,
    onDismiss: () -> Unit,
    onApplyAudioTrack: (itemId: Long, volume: Float, isMuted: Boolean, fadeInMs: Long, fadeOutMs: Long, noiseReduction: Float) -> Unit,
    onApplyVideoAudio: (clipId: Long, volume: Float, isMuted: Boolean, fadeInMs: Long, fadeOutMs: Long) -> Unit,
    onExtractVideoAudio: ((clipId: Long) -> Unit)? = null,
) {
    val isAudioTrack = audioTrackItem != null
    val title = audioTrackItem?.label ?: videoClip?.displayName ?: "Audio Mix"
    val durationMs = (audioTrackItem?.durationMs ?: videoClip?.durationMs ?: 3_000L).coerceAtLeast(400L)
    val maxFadeMs = (durationMs / 2L).coerceIn(0L, 5_000L)

    var volume by remember(audioTrackItem?.id, videoClip?.id) {
        mutableFloatStateOf(audioTrackItem?.volume ?: videoClip?.volume ?: 1f)
    }
    var isMuted by remember(audioTrackItem?.id, videoClip?.id) {
        mutableStateOf(audioTrackItem?.isMuted ?: videoClip?.isMuted ?: false)
    }
    var fadeInMs by remember(audioTrackItem?.id, videoClip?.id) {
        mutableLongStateOf((audioTrackItem?.fadeInMs ?: videoClip?.fadeInMs ?: 0L).coerceIn(0L, maxFadeMs))
    }
    var fadeOutMs by remember(audioTrackItem?.id, videoClip?.id) {
        mutableLongStateOf((audioTrackItem?.fadeOutMs ?: videoClip?.fadeOutMs ?: 0L).coerceIn(0L, maxFadeMs))
    }
    var noiseReduction by remember(audioTrackItem?.id, videoClip?.id) {
        mutableFloatStateOf(audioTrackItem?.noiseReductionLevel ?: 0f)
    }

    val waveformPeaks = remember(audioTrackItem?.waveformPeaks) {
        audioTrackItem?.parsedWaveform()?.takeIf { it.isNotEmpty() }
            ?: List(AudioWaveformExtractor.DEFAULT_BAR_COUNT) { idx ->
                val v = 0.28f + 0.55f * kotlin.math.abs(kotlin.math.sin(idx * 0.42f))
                v.coerceIn(0.12f, 0.95f)
            }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAudioTrack) "Audio Track Mixer" else "Video Clip Audio",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = "$title · ${TimeFormatter.formatDuration(durationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Mute Pill Toggle
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isMuted) StatusCrimson.copy(alpha = 0.2f) else NavyCard,
                    border = BorderStroke(1.dp, if (isMuted) StatusCrimson else NavyBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { isMuted = !isMuted }
                        .testTag("audio_mixer_mute_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = if (isMuted) "Unmute clip" else "Mute clip",
                            tint = if (isMuted) StatusCrimson else ElectricBlueBright,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (isMuted) "Muted" else "Active",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isMuted) StatusCrimson else TextPrimary,
                        )
                    }
                }
            }

            // Enlarged Waveform Preview with Live Fade In & Fade Out Envelope Overlay
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavyDeep,
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    val count = waveformPeaks.size.coerceAtLeast(1)
                    val step = size.width / count
                    val midY = size.height / 2f
                    val volScale = if (isMuted) 0.15f else (volume / 1.5f).coerceIn(0.15f, 1.15f)
                    val fadeInRatio = (fadeInMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 0.5f)
                    val fadeOutRatio = (fadeOutMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 0.5f)

                    for (i in 0 until count) {
                        val posNorm = i.toFloat() / count.toFloat()
                        val env = AudioWaveformExtractor.computeFadeEnvelope(
                            offsetMs = (posNorm * durationMs).toLong(),
                            durationMs = durationMs,
                            fadeInMs = fadeInMs,
                            fadeOutMs = fadeOutMs,
                        )
                        val amp = (waveformPeaks[i] * volScale * env).coerceIn(0.05f, 1f)
                        val halfH = size.height * 0.44f * amp
                        val x = i * step + step / 2f
                        val barColor = when {
                            isMuted -> TextMuted.copy(alpha = 0.4f)
                            volume > 1.05f -> ProGold
                            else -> StatusViolet
                        }
                        drawLine(
                            color = barColor,
                            start = Offset(x, midY - halfH),
                            end = Offset(x, midY + halfH),
                            strokeWidth = (step * 0.58f).coerceIn(2f, 5.5f),
                            cap = StrokeCap.Round,
                        )
                    }

                    // Gold Envelope Path showing Fade In & Fade Out slopes
                    if (!isMuted && (fadeInMs > 0L || fadeOutMs > 0L)) {
                        val fadeInX = size.width * fadeInRatio
                        val fadeOutX = size.width * (1f - fadeOutRatio)
                        val path = Path().apply {
                            moveTo(0f, size.height)
                            lineTo(fadeInX, 4f)
                            lineTo(fadeOutX, 4f)
                            lineTo(size.width, size.height)
                        }
                        drawPath(
                            path = path,
                            color = ProGold.copy(alpha = 0.85f),
                            style = Stroke(width = 2.5f),
                        )
                    }
                }
            }

            // Volume Control Slider (0% - 200%)
            AudioSliderBlock(
                label = "Volume",
                valueText = if (isMuted) "0% (Muted)" else "${(volume * 100).toInt()}%" + if (volume > 1.05f) " BOOST" else "",
                value = volume,
                valueRange = 0f..2f,
                accent = if (volume > 1.05f) ProGold else ElectricBlueBright,
                enabled = !isMuted,
                testTag = "audio_slider_volume",
                onValueChange = { volume = it },
            )

            // Fade In Slider (0.0s - maxFadeMs)
            AudioSliderBlock(
                label = "Fade In",
                valueText = "${"%.1f".format(fadeInMs / 1000f)}s",
                value = fadeInMs.toFloat(),
                valueRange = 0f..maxFadeMs.toFloat().coerceAtLeast(100f),
                accent = ElectricCyan,
                enabled = !isMuted && maxFadeMs > 0L,
                testTag = "audio_slider_fade_in",
                onValueChange = { fadeInMs = it.toLong() },
            )

            // Fade Out Slider (0.0s - maxFadeMs)
            AudioSliderBlock(
                label = "Fade Out",
                valueText = "${"%.1f".format(fadeOutMs / 1000f)}s",
                value = fadeOutMs.toFloat(),
                valueRange = 0f..maxFadeMs.toFloat().coerceAtLeast(100f),
                accent = ProGold,
                enabled = !isMuted && maxFadeMs > 0L,
                testTag = "audio_slider_fade_out",
                onValueChange = { fadeOutMs = it.toLong() },
            )

            // Noise Reduction DSP Section
            if (isAudioTrack) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NavyCard,
                    border = BorderStroke(
                        1.dp,
                        if (noiseReduction > 0.02f) StatusTeal.copy(alpha = 0.6f) else NavyBorderSubtle,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AudioSliderBlock(
                            label = "Noise Reduction (DSP)",
                            valueText = if (noiseReduction <= 0.02f) "Off" else "${(noiseReduction * 100).toInt()}%",
                            value = noiseReduction,
                            valueRange = 0f..1f,
                            accent = StatusTeal,
                            enabled = true,
                            testTag = "audio_slider_noise_reduction",
                            onValueChange = { noiseReduction = it },
                        )
                        Text(
                            text = "Applies 90Hz rumble filter, adaptive RMS noise gate & high-frequency hiss reduction.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            } else if (videoClip != null && onExtractVideoAudio != null) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onExtractVideoAudio(videoClip.id)
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("audio_mixer_extract_for_nr"),
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Extract Audio to AUD Track for Waveform & Noise Reduction", color = ProGold, fontSize = 12.sp)
                }
            }

            // Reset & Apply buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        volume = 1f
                        isMuted = false
                        fadeInMs = 0L
                        fadeOutMs = 0L
                        noiseReduction = 0f
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("audio_mixer_reset"),
                ) {
                    Text("Reset", color = TextSecondary)
                }

                Button(
                    onClick = {
                        if (audioTrackItem != null) {
                            onApplyAudioTrack(
                                audioTrackItem.id,
                                volume,
                                isMuted,
                                fadeInMs,
                                fadeOutMs,
                                noiseReduction,
                            )
                        } else if (videoClip != null) {
                            onApplyVideoAudio(
                                videoClip.id,
                                volume,
                                isMuted,
                                fadeInMs,
                                fadeOutMs,
                            )
                        }
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .weight(1.5f)
                        .height(50.dp)
                        .testTag("audio_mixer_apply"),
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Apply Audio Mix")
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun AudioSliderBlock(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    enabled: Boolean,
    testTag: String,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) TextPrimary else TextMuted,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) accent else TextMuted,
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = NavyBorder,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
