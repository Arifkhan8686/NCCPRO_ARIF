package com.example.ui.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MovieCreation
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiImageStylePreset
import com.example.ai.AiOperationState
import com.example.ai.AiStudioCatalog
import com.example.ai.AiTranslatedCaptionResult
import com.example.ai.AiTranslationLanguage
import com.example.core.TimeFormatter
import com.example.data.local.MediaClipEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.MediaType
import com.example.data.model.StudioTextPresets
import com.example.data.model.SubtitleStylePreset
import com.example.media.captions.TimedCaptionCue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiTextToVideoPanel(
    state: AiStudioUiState,
    inWorkspace: Boolean,
    defaultAspectRatio: AspectRatioPreset,
    onRunTextToVideo: (String, AiImageStylePreset, AspectRatioPreset, Int) -> Unit,
    onApplyStoryboard: (AiStoryboardOutput, AspectRatioPreset, Boolean) -> Unit,
) {
    var concept by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf(AiStudioCatalog.imageStyles.first()) }
    var selectedRatio by remember { mutableStateOf(defaultAspectRatio) }
    var sceneCount by remember { mutableIntStateOf(3) }
    var includeCaptions by remember { mutableStateOf(true) }

    val samples = listOf(
        "A solo traveler arriving in Tokyo at dusk, walking through neon alleys to a rooftop view",
        "Luxury electric sports car unveiling inside a dark navy studio with golden light beams",
        "Morning espresso pour in a cozy mountain cabin as sunrise illuminates snowy peaks",
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = concept,
            onValueChange = { concept = it },
            label = { Text("Describe your video story or concept") },
            placeholder = { Text("Gemini writes a 3-scene storyboard, renders cinematic frames, transitions & captions…") },
            minLines = 3,
            maxLines = 4,
            colors = aiTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_text_to_video_input"),
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            samples.forEach { sample ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { concept = sample },
                ) {
                    Text(
                        text = sample.take(38) + "…",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Text("Visual Direction", style = MaterialTheme.typography.labelMedium, color = TextMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AiStudioCatalog.imageStyles.forEach { style ->
                val selected = selectedStyle.id == style.id
                FilterChip(
                    selected = selected,
                    onClick = { selectedStyle = style },
                    label = { Text(style.label) },
                    colors = aiChipColors(),
                    border = aiChipBorder(selected),
                )
            }
        }

        Text("Aspect Ratio", style = MaterialTheme.typography.labelMedium, color = TextMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(AspectRatioPreset.RATIO_9_16, AspectRatioPreset.RATIO_16_9, AspectRatioPreset.RATIO_1_1).forEach { r ->
                val selected = selectedRatio == r
                FilterChip(
                    selected = selected,
                    onClick = { selectedRatio = r },
                    label = { Text(r.label) },
                    colors = aiChipColors(),
                    border = aiChipBorder(selected),
                )
            }
        }

        Text("Storyboard Length", style = MaterialTheme.typography.labelMedium, color = TextMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(3 to "3 Scenes (~10s)", 4 to "4 Scenes (~14s)").forEach { (count, label) ->
                val selected = sceneCount == count
                FilterChip(
                    selected = selected,
                    onClick = { sceneCount = count },
                    label = { Text(label) },
                    colors = aiChipColors(),
                    border = aiChipBorder(selected),
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { includeCaptions = !includeCaptions },
        ) {
            Checkbox(
                checked = includeCaptions,
                onCheckedChange = { includeCaptions = it },
                colors = CheckboxDefaults.colors(checkedColor = ProGold, checkmarkColor = NavyDeep),
            )
            Text(
                text = "Auto-add timed story captions on TXT track",
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
            )
        }

        val isLoading = state.textToVideoState is AiOperationState.Loading
        Button(
            onClick = { onRunTextToVideo(concept, selectedStyle, selectedRatio, sceneCount) },
            enabled = !isLoading && concept.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("ai_text_to_video_run_button"),
        ) {
            Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("Generate $sceneCount-Scene AI Video", fontWeight = FontWeight.Bold)
        }

        when (val op = state.textToVideoState) {
            is AiOperationState.Loading -> AiLoadingShimmerCard(op.statusMessage)
            is AiOperationState.Error -> AiErrorBanner(
                message = op.message,
                onRetry = { onRunTextToVideo(concept, selectedStyle, selectedRatio, sceneCount) },
            )
            is AiOperationState.Success -> {
                val output = op.data
                Text(
                    text = "Generated Storyboard: ${output.title}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = ProGold,
                )
                output.scenes.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, NavyBorderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(
                                bitmap = item.bitmap.asImageBitmap(),
                                contentDescription = item.scene.sceneTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 88.dp, height = 64.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = "Scene ${item.scene.index + 1}: ${item.scene.sceneTitle}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (item.scene.captionText.isNotBlank()) {
                                    Text(
                                        text = "\"${item.scene.captionText}\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "${item.scene.durationMs / 1000f}s · ${item.scene.transitionType.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ProGold,
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { onApplyStoryboard(output, selectedRatio, includeCaptions) },
                    enabled = !state.isSavingToProject,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("ai_text_to_video_apply_button"),
                ) {
                    Text(
                        text = if (inWorkspace) "Insert All Scenes to Timeline" else "Build & Open in Video Editor",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            AiOperationState.Idle -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAutoCaptionsPanel(
    state: AiStudioUiState,
    inWorkspace: Boolean,
    activeVideoClip: MediaClipEntity?,
    audioTrackItems: List<TimelineTrackItemEntity>,
    onTranscribeActiveVideo: (String) -> Unit,
    onTranscribeAudioTrackItem: (TimelineTrackItemEntity, String) -> Unit,
    onPickVideoFile: ((String) -> Unit)? = null,
    onPickAudioFile: (String) -> Unit,
    onInsertCaptions: (AiCaptionsOutput, SubtitleStylePreset) -> Unit,
) {
    var languageHint by remember { mutableStateOf("Auto-detect") }
    var selectedPreset by remember { mutableStateOf(StudioTextPresets.subtitlePresets.first()) }
    val languages = listOf("Auto-detect", "English", "Hindi", "Urdu", "Spanish", "Arabic", "French")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Spoken Language Hint", style = MaterialTheme.typography.labelMedium, color = TextMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            languages.forEach { lang ->
                val selected = languageHint == lang
                FilterChip(
                    selected = selected,
                    onClick = { languageHint = lang },
                    label = { Text(lang) },
                    colors = aiChipColors(),
                    border = aiChipBorder(selected),
                )
            }
        }

        Text("Caption Style Preset", style = MaterialTheme.typography.labelMedium, color = TextMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StudioTextPresets.subtitlePresets.forEach { preset ->
                val selected = selectedPreset.id == preset.id
                FilterChip(
                    selected = selected,
                    onClick = { selectedPreset = preset },
                    label = { Text(preset.name) },
                    colors = aiChipColors(),
                    border = aiChipBorder(selected),
                )
            }
        }

        val isLoading = state.autoCaptionsState is AiOperationState.Loading

        if (activeVideoClip != null && activeVideoClip.mediaType == MediaType.VIDEO.id) {
            Button(
                onClick = { onTranscribeActiveVideo(languageHint) },
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("ai_captions_from_video_button"),
            ) {
                Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("Transcribe Active Video Clip", fontWeight = FontWeight.Bold)
            }
        } else if (!inWorkspace && onPickVideoFile != null) {
            Button(
                onClick = { onPickVideoFile(languageHint) },
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("ai_captions_pick_video_button"),
            ) {
                Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("Pick Video File to Auto-Caption", fontWeight = FontWeight.Bold)
            }
        }

        if (audioTrackItems.isNotEmpty()) {
            Text("Or transcribe an AUD timeline track", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            audioTrackItems.take(4).forEach { track ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isLoading) { onTranscribeAudioTrackItem(track, languageHint) },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = ProGold, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.label, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1)
                            Text(TimeFormatter.formatDuration(track.durationMs), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Text("Transcribe", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { onPickAudioFile(languageHint) },
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("ai_captions_pick_audio_button"),
        ) {
            Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("Pick Audio File from Device", color = TextPrimary)
        }

        when (val op = state.autoCaptionsState) {
            is AiOperationState.Loading -> AiLoadingShimmerCard(op.statusMessage)
            is AiOperationState.Error -> AiErrorBanner(message = op.message)
            is AiOperationState.Success -> {
                val output = op.data
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Transcribed ${output.cues.size} Cues · ${output.detectedLanguage}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = StatusEmerald,
                        )
                        output.cues.take(8).forEach { cue ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NavySurface)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = TimeFormatter.formatDuration(cue.startMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ProGold,
                                )
                                Text(
                                    text = cue.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        if (output.cues.size > 8) {
                            Text(
                                text = "+ ${output.cues.size - 8} more timed cues",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                        }
                    }
                }

                Button(
                    onClick = { onInsertCaptions(output, selectedPreset) },
                    enabled = !state.isSavingToProject,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("ai_captions_apply_button"),
                ) {
                    Text(
                        text = if (inWorkspace) "Insert ${output.cues.size} Subtitles to TXT Track"
                        else if (output.sourceVideoUri != null) "Open Video & ${output.cues.size} Captions in Editor"
                        else "Create Project with ${output.cues.size} Captions",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            AiOperationState.Idle -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiVoiceEnhancementPanel(
    state: AiStudioUiState,
    inWorkspace: Boolean,
    activeVideoClip: MediaClipEntity?,
    audioTrackItems: List<TimelineTrackItemEntity>,
    onEnhanceAudioTrackItem: (TimelineTrackItemEntity, String) -> Unit,
    onEnhanceActiveVideoVoice: (String) -> Unit,
    onPickVideoForVoice: ((String) -> Unit)? = null,
    onPickVoiceFile: (String) -> Unit,
    onApplyVoiceMaster: (AiVoiceMasterOutput) -> Unit,
) {
    val context = LocalContext.current
    val goals = listOf(
        "Studio Podcast Clarity & Warmth",
        "Aggressive Wind, Hiss & Room Noise Removal",
        "Crisp Broadcast Voiceover Presence",
    )
    var selectedGoal by remember { mutableStateOf(goals.first()) }
    val isLoading = state.voiceEnhanceState is AiOperationState.Loading

    // Live Before/After audio preview player (auto-cleaned on dispose)
    var activePreviewMode by remember { mutableStateOf<String?>(null) }
    val mediaPlayerHolder = remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopAudioPreview() {
        runCatching {
            mediaPlayerHolder.value?.stop()
            mediaPlayerHolder.value?.release()
        }
        mediaPlayerHolder.value = null
        activePreviewMode = null
    }

    fun playAudioPreview(uriString: String, mode: String) {
        if (activePreviewMode == mode) {
            stopAudioPreview()
            return
        }
        stopAudioPreview()
        runCatching {
            val mp = MediaPlayer().apply {
                val uri = Uri.parse(uriString)
                if (uri.scheme == "file" && uri.path != null) {
                    setDataSource(uri.path)
                } else {
                    setDataSource(context, uri)
                }
                setOnCompletionListener {
                    stopAudioPreview()
                }
                prepare()
                start()
            }
            mediaPlayerHolder.value = mp
            activePreviewMode = mode
        }.onFailure {
            stopAudioPreview()
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopAudioPreview() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Mastering Profile", style = MaterialTheme.typography.labelMedium, color = TextMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            goals.forEach { goal ->
                val selected = selectedGoal == goal
                FilterChip(
                    selected = selected,
                    onClick = { selectedGoal = goal },
                    label = { Text(goal.substringBefore(" &")) },
                    colors = aiChipColors(),
                    border = aiChipBorder(selected),
                )
            }
        }

        if (audioTrackItems.isNotEmpty()) {
            Text("Enhance an Audio / Voiceover Track", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            audioTrackItems.take(4).forEach { track ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isLoading) { onEnhanceAudioTrackItem(track, selectedGoal) },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = ProGold, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.label, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1)
                            Text("AUD · ${TimeFormatter.formatDuration(track.durationMs)}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Text("AI Master", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                    }
                }
            }
        }

        if (activeVideoClip != null && activeVideoClip.mediaType == MediaType.VIDEO.id) {
            Button(
                onClick = { onEnhanceActiveVideoVoice(selectedGoal) },
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("ai_voice_enhance_video_button"),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("Extract & AI Master Video Voice", fontWeight = FontWeight.Bold)
            }
        } else if (!inWorkspace && onPickVideoForVoice != null) {
            Button(
                onClick = { onPickVideoForVoice(selectedGoal) },
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("ai_voice_pick_video_button"),
            ) {
                Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("Pick Video to Enhance Voice", fontWeight = FontWeight.Bold)
            }
        }

        OutlinedButton(
            onClick = { onPickVoiceFile(selectedGoal) },
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("ai_voice_pick_file_button"),
        ) {
            Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("Pick Voice Recording from Device", color = TextPrimary)
        }

        when (val op = state.voiceEnhanceState) {
            is AiOperationState.Loading -> AiLoadingShimmerCard(op.statusMessage)
            is AiOperationState.Error -> AiErrorBanner(message = op.message)
            is AiOperationState.Success -> {
                val out = op.data
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Studio Voice Master Ready",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                            )
                        }
                        Text(out.plan.diagnosis, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(out.plan.summary, style = MaterialTheme.typography.bodySmall, color = ProGold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MetricPill("Noise Gate", "${(out.plan.noiseReductionStrength * 100).toInt()}%")
                            MetricPill("Gain", "${(out.plan.targetVolume * 100).toInt()}%")
                            MetricPill("Presence", "+${(out.plan.presenceBoost * 100).toInt()}%")
                            MetricPill("Fade", "${out.plan.fadeInMs}ms / ${out.plan.fadeOutMs}ms")
                        }
                        // Live Before/After Audio A/B Audition Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { playAudioPreview(out.originalAudioUri, "orig") },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (activePreviewMode == "orig") ElectricBlue else NavyBorder,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("ai_voice_preview_original"),
                            ) {
                                Icon(
                                    imageVector = if (activePreviewMode == "orig") Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play Original Voice",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(
                                    text = if (activePreviewMode == "orig") "Stop" else "Original",
                                    color = TextPrimary,
                                )
                            }
                            OutlinedButton(
                                onClick = { playAudioPreview(out.dspResult.processedUri, "ai") },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (activePreviewMode == "ai") ProGold else StatusEmerald.copy(alpha = 0.7f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("ai_voice_preview_master"),
                            ) {
                                Icon(
                                    imageVector = if (activePreviewMode == "ai") Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play AI Mastered Voice",
                                    tint = ProGold,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(
                                    text = if (activePreviewMode == "ai") "Stop" else "AI Master",
                                    color = ProGold,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        stopAudioPreview()
                        onApplyVoiceMaster(out)
                    },
                    enabled = !state.isSavingToProject,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("ai_voice_apply_button"),
                ) {
                    Text(
                        text = if (inWorkspace) {
                            if (out.sourceTrackItemId != null) "Apply AI Master to Track" else "Add AI Mastered Voice to AUD"
                        } else {
                            "Open Mastered Voice in Editor"
                        },
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            AiOperationState.Idle -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiSubtitleTranslationPanel(
    state: AiStudioUiState,
    inWorkspace: Boolean,
    projectSubtitleItems: List<TimelineTrackItemEntity>,
    onImportSrtFile: () -> Unit,
    onExportTranslatedSrt: (AiTranslatedCaptionResult) -> Unit,
    onTranslate: (List<TimedCaptionCue>, AiTranslationLanguage) -> Unit,
    onApplyTranslation: (AiTranslatedCaptionResult, Boolean) -> Unit,
) {
    var selectedLang by remember { mutableStateOf(AiStudioCatalog.translationLanguages.first()) }
    var manualText by remember { mutableStateOf("") }

    val projectCues = remember(projectSubtitleItems) {
        projectSubtitleItems.sortedBy { it.startMs }.map {
            TimedCaptionCue(text = it.content, startMs = it.startMs, durationMs = it.durationMs)
        }
    }

    val effectiveCues = remember(projectCues, state.importedTranslationCues, manualText) {
        when {
            projectCues.isNotEmpty() && manualText.isBlank() && state.importedTranslationCues.isEmpty() -> projectCues
            state.importedTranslationCues.isNotEmpty() && manualText.isBlank() -> state.importedTranslationCues
            else -> {
                val lines = manualText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                lines.mapIndexed { idx, line ->
                    TimedCaptionCue(text = line, startMs = idx * 2_400L, durationMs = 2_200L)
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavyCard,
            border = BorderStroke(1.dp, NavyBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = when {
                        state.importedTranslationCues.isNotEmpty() -> "${state.importedTranslationCues.size} Imported SRT/VTT Cues Ready"
                        projectCues.isNotEmpty() -> "${projectCues.size} Project Subtitle Cues Ready"
                        else -> "Enter Subtitle Lines or Import .SRT / .VTT"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (effectiveCues.isNotEmpty()) ProGold else TextPrimary,
                )
                Text(
                    text = "Exact timeline start & end timestamps are preserved 1-to-1 across all 14 languages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                OutlinedButton(
                    onClick = onImportSrtFile,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.65f)),
                    modifier = Modifier.height(40.dp),
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Import .SRT / .VTT File", color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (projectCues.isEmpty() && state.importedTranslationCues.isEmpty()) {
            OutlinedTextField(
                value = manualText,
                onValueChange = { manualText = it },
                label = { Text("Subtitle lines to translate") },
                placeholder = { Text("Welcome to NCC PRO studio\nLet's grade this cinematic footage\nExport in crystal clear resolution") },
                minLines = 3,
                maxLines = 5,
                colors = aiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_translate_manual_input"),
            )
        }

        Text("Target Language (14 Languages)", style = MaterialTheme.typography.labelMedium, color = TextMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AiStudioCatalog.translationLanguages.forEach { lang ->
                val selected = selectedLang.code == lang.code
                FilterChip(
                    selected = selected,
                    onClick = { selectedLang = lang },
                    label = { Text("${lang.name} · ${lang.nativeLabel}") },
                    colors = aiChipColors(),
                    border = aiChipBorder(selected),
                )
            }
        }

        val isLoading = state.subtitleTranslateState is AiOperationState.Loading
        Button(
            onClick = { onTranslate(effectiveCues, selectedLang) },
            enabled = !isLoading && effectiveCues.isNotEmpty(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("ai_translate_run_button"),
        ) {
            Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("Translate ${effectiveCues.size} Cues to ${selectedLang.name}", fontWeight = FontWeight.Bold)
        }

        when (val op = state.subtitleTranslateState) {
            is AiOperationState.Loading -> AiLoadingShimmerCard(op.statusMessage)
            is AiOperationState.Error -> AiErrorBanner(
                message = op.message,
                onRetry = { onTranslate(effectiveCues, selectedLang) },
            )
            is AiOperationState.Success -> {
                val res = op.data
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${res.language.name} (${res.language.nativeLabel}) · ${res.cues.size} cues",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = StatusEmerald,
                        )
                        res.cues.take(8).forEachIndexed { idx, cue ->
                            val orig = effectiveCues.getOrNull(idx)?.text.orEmpty()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NavySurface)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                if (orig.isNotBlank()) {
                                    Text(orig, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                Text(cue.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                        OutlinedButton(
                            onClick = { onExportTranslatedSrt(res) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp),
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Save Translated .SRT File", color = ProGold)
                        }
                    }
                }

                if (inWorkspace && projectCues.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onApplyTranslation(res, true) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyDeep),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("ai_translate_replace_button"),
                        ) {
                            Text("Replace Subtitles", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onApplyTranslation(res, false) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ElectricBlue),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text("Add Bilingual", color = TextPrimary)
                        }
                    }
                } else {
                    Button(
                        onClick = { onApplyTranslation(res, false) },
                        enabled = !state.isSavingToProject,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyDeep),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("ai_translate_apply_button"),
                    ) {
                        Text(
                            text = if (inWorkspace) "Insert Translated Subtitles" else "Create Project with Subtitles",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            AiOperationState.Idle -> Unit
        }
    }
}
