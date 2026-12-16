package com.example.cartoon

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.core.TimeFormatter
import com.example.data.local.TimelineTrackItemEntity
import com.example.media.audio.SoundEffectSynthesizer
import com.example.media.audio.StudioSoundEffect
import com.example.media.audio.VoiceRecorderState
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

private val StoryDarkCard = Color(0xFF141822)
private val StoryDarkSurface = Color(0xFF0E1119)
private val StoryRoseAccent = Color(0xFFFF3B5C)

/**
 * One-tap Story & Scene Animation Templates strip (Desk & PC Error, File Explainer, Alert Reaction).
 */
@Composable
fun CartoonStoryTemplatesStrip(
    onApplyTemplate: (CartoonStoryTemplate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = ProGold,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "Story Scene Templates (1-Tap Multi-Layer)",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cartoon_story_templates_row"),
        ) {
            items(CartoonStoryTemplate.entries, key = { it.id }) { template ->
                val accent = Color(template.accentArgb)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StoryDarkCard,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .width(178.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onApplyTemplate(template) }
                        .testTag("cartoon_story_template_${template.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                            )
                            Text(
                                text = template.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = template.subtitle,
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dark CapCut-style Audio, Voiceover & Story SFX panel wired directly to ProjectRepository,
 * AudioLipSyncEvaluator, and Media3 MP4 export.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CartoonAudioVoiceoverPanel(
    audioTrackItems: List<TimelineTrackItemEntity>,
    recorderState: VoiceRecorderState,
    onStartRecording: () -> Unit,
    onStopAndSaveRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onImportAudioClick: () -> Unit,
    onAddStudioSfx: (StudioSoundEffect) -> Unit,
    onToggleMute: (Long) -> Unit,
    onUpdateVolume: (Long, Float) -> Unit,
    onDeleteAudio: (Long) -> Unit,
    characters: List<CartoonLayerSpec> = emptyList(),
    onAssignAudioToCharacter: (String, Long?) -> Unit = { _, _ -> },
    onGenerateTextToAudio: (text: String, voice: CartoonVoiceProfile, pitch: Float, speed: Float, targetCharacterId: String?) -> Unit = { _, _, _, _, _ -> },
) {
    val context = LocalContext.current
    var micPermissionNotice by remember { mutableStateOf<String?>(null) }
    var ttsText by remember { mutableStateOf("Namaste! Chalo aaj ek nayi kahani banate hain.") }
    var selectedVoice by remember { mutableStateOf(CartoonVoiceProfile.MALE) }
    var voicePitch by remember { mutableFloatStateOf(1.0f) }
    var voiceSpeed by remember { mutableFloatStateOf(1.0f) }
    var targetSpeakerId by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            micPermissionNotice = null
            onStartRecording()
        } else {
            micPermissionNotice = "Microphone permission is required to record voiceover."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cartoon_audio_voiceover_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Voiceover & Story Audio (Synced with Lip-Sync & MP4 Export)",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
        )

        // Multi-Voice Text-to-Audio Generator (Male, Female, Kid / Child, Deep / Elderly)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = StoryDarkSurface,
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.50f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cartoon_tts_panel"),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = ProGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Text to Audio (Multi-Voice & Lip-Sync)",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                    )
                }

                OutlinedTextField(
                    value = ttsText,
                    onValueChange = { ttsText = it },
                    label = { Text("Character Dialogue") },
                    placeholder = { Text("Type dialogue to convert into voice audio...") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = NavyBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cartoon_tts_input"),
                )

                Text("Select Voice Profile", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CartoonVoiceProfile.entries.forEach { profile ->
                        val active = selectedVoice == profile
                        FilterChip(
                            selected = active,
                            onClick = { selectedVoice = profile },
                            label = { Text(profile.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = StoryDarkCard,
                                labelColor = TextSecondary,
                                selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                                selectedLabelColor = ProGold,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = NavyBorder,
                                selectedBorderColor = ProGold,
                            ),
                            modifier = Modifier.testTag("cartoon_tts_voice_${profile.id}"),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pitch: ${((voicePitch * 100).roundToInt())}%",
                            fontSize = 11.sp,
                            color = TextSecondary,
                        )
                        Slider(
                            value = voicePitch,
                            onValueChange = { voicePitch = it.coerceIn(0.65f, 1.55f) },
                            valueRange = 0.65f..1.55f,
                            colors = SliderDefaults.colors(
                                thumbColor = ProGold,
                                activeTrackColor = ElectricCyan,
                                inactiveTrackColor = NavyBorder,
                            ),
                            modifier = Modifier.testTag("cartoon_tts_pitch_slider"),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Speed: ${String.format(java.util.Locale.US, "%.1fx", voiceSpeed)}",
                            fontSize = 11.sp,
                            color = TextSecondary,
                        )
                        Slider(
                            value = voiceSpeed,
                            onValueChange = { voiceSpeed = it.coerceIn(0.60f, 1.80f) },
                            valueRange = 0.60f..1.80f,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricCyan,
                                activeTrackColor = ElectricBlueBright,
                                inactiveTrackColor = NavyBorder,
                            ),
                            modifier = Modifier.testTag("cartoon_tts_speed_slider"),
                        )
                    }
                }

                val speakingActors = characters.filter { !it.actorKind.isVehicle }
                if (speakingActors.isNotEmpty()) {
                    Text("Sync to Character", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item("auto_speaker") {
                            val selected = targetSpeakerId == null
                            FilterChip(
                                selected = selected,
                                onClick = { targetSpeakerId = null },
                                label = { Text("Auto Selected", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = StoryDarkCard,
                                    labelColor = TextSecondary,
                                    selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = ElectricCyan,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = NavyBorder,
                                    selectedBorderColor = ElectricCyan,
                                ),
                            )
                        }
                        items(speakingActors, key = { it.layerId }) { actor ->
                            val selected = targetSpeakerId == actor.layerId
                            FilterChip(
                                selected = selected,
                                onClick = { targetSpeakerId = actor.layerId },
                                label = { Text(actor.label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = StoryDarkCard,
                                    labelColor = TextSecondary,
                                    selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = ProGold,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = NavyBorder,
                                    selectedBorderColor = ProGold,
                                ),
                                modifier = Modifier.testTag("cartoon_tts_speaker_${actor.layerId}"),
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        onGenerateTextToAudio(
                            ttsText,
                            selectedVoice,
                            voicePitch,
                            voiceSpeed,
                            targetSpeakerId,
                        )
                    },
                    enabled = ttsText.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlueBright,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cartoon_tts_generate_button"),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generate Voice & Sync Lip-Sync", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Primary Record Voiceover + Import Audio Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!recorderState.isRecording) {
                Button(
                    onClick = {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            micPermissionNotice = null
                            onStartRecording()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StoryRoseAccent, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("cartoon_record_voice_button"),
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Record Voice", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            } else {
                Button(
                    onClick = onStopAndSaveRecording,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald, contentColor = Color(0xFF06101C)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("cartoon_stop_voice_button"),
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Save (${TimeFormatter.formatDuration(recorderState.elapsedMs)})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                OutlinedButton(
                    onClick = onCancelRecording,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StatusCrimson),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cartoon_cancel_voice_button"),
                ) {
                    Text("Cancel", color = StatusCrimson, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (!recorderState.isRecording) {
                OutlinedButton(
                    onClick = onImportAudioClick,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.75f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("cartoon_import_audio_button"),
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import Audio", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }

        // Live waveform readout while recording
        if (recorderState.isRecording) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StoryDarkSurface,
                border = BorderStroke(1.dp, StoryRoseAccent.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(StoryRoseAccent),
                    )
                    Text(
                        text = "Recording live voiceover · ${TimeFormatter.formatDuration(recorderState.elapsedMs)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                    )
                }
            }
        }

        val errMsg = micPermissionNotice ?: recorderState.errorMessage
        if (errMsg != null) {
            Text(text = errMsg, fontSize = 11.sp, color = StatusCrimson)
        }

        // Quick Story SFX Triggers (Pop, Glitch Alert, Bell, Whoosh, Boom)
        Text("Quick Story Sound Effects", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SoundEffectSynthesizer.catalog.forEach { sfx ->
                OutlinedButton(
                    onClick = { onAddStudioSfx(sfx) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("cartoon_add_sfx_${sfx.id}"),
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = ProGold, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(sfx.name, color = TextPrimary, fontSize = 11.sp, maxLines = 1)
                }
            }
        }

        // Active Audio & Voiceover Clips List with Mute, Volume & Working Delete
        Text(
            text = "Timeline Audio Clips (${audioTrackItems.size})",
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
        )
        if (audioTrackItems.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StoryDarkSurface,
                border = BorderStroke(1.dp, NavyBorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "No voiceover or SFX clips yet. Record a voiceover, import audio, or tap a sound effect above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    modifier = Modifier.padding(12.dp),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                audioTrackItems.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StoryDarkSurface,
                        border = BorderStroke(1.dp, if (item.isMuted) NavyBorderSubtle else ElectricCyan.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cartoon_audio_row_${item.id}"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (item.audioCategory == "voice") StoryRoseAccent.copy(alpha = 0.22f) else ProGold.copy(alpha = 0.2f),
                                ) {
                                    Text(
                                        text = if (item.audioCategory == "voice") "VOICE" else "SFX",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (item.audioCategory == "voice") StoryRoseAccent else ProGold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (item.isMuted) TextMuted else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${TimeFormatter.formatDuration(item.startMs)} · ${TimeFormatter.formatDuration(item.durationMs)} · ${(item.volume * 100).roundToInt()}%",
                                        fontSize = 10.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleMute(item.id) },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("cartoon_audio_mute_${item.id}"),
                                ) {
                                    Icon(
                                        imageVector = if (item.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = if (item.isMuted) "Unmute audio" else "Mute audio",
                                        tint = if (item.isMuted) StatusCrimson else ElectricCyan,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteAudio(item.id) },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("cartoon_audio_delete_${item.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete audio clip",
                                        tint = StatusCrimson,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Slider(
                                value = item.volume.coerceIn(0f, 2f),
                                onValueChange = { vol -> onUpdateVolume(item.id, vol) },
                                valueRange = 0f..2f,
                                colors = SliderDefaults.colors(
                                    thumbColor = ProGold,
                                    activeTrackColor = ElectricBlueBright,
                                    inactiveTrackColor = NavyBorder,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(28.dp),
                            )
                            val speakingActors = characters.filter { !it.actorKind.isVehicle }
                            if (speakingActors.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "Lip-Sync:",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextSecondary,
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        items(speakingActors, key = { "${item.id}_${it.layerId}" }) { actor ->
                                            val isAssigned = actor.assignedAudioTrackId == item.id
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isAssigned) ElectricCyan.copy(alpha = 0.22f) else StoryDarkCard,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isAssigned) ElectricCyan else NavyBorderSubtle,
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        onAssignAudioToCharacter(
                                                            actor.layerId,
                                                            if (isAssigned) null else item.id,
                                                        )
                                                    }
                                                    .testTag("cartoon_audio_assign_${item.id}_${actor.layerId}"),
                                            ) {
                                                Text(
                                                    text = if (isAssigned) "✓ ${actor.label}" else actor.label,
                                                    fontSize = 10.sp,
                                                    fontWeight = if (isAssigned) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isAssigned) ElectricCyan else TextSecondary,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
