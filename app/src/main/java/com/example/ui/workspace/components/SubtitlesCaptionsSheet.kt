package com.example.ui.workspace.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.TimeFormatter
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.StudioTextPresets
import com.example.data.model.SubtitleStylePreset
import com.example.data.model.TrackType
import com.example.media.captions.LiveSpeechCaptioner
import com.example.media.captions.SubtitleParser
import com.example.media.captions.TimedCaptionCue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Unified Subtitles & Real Auto Captions Studio Sheet:
 * - Tab 0: Auto Captions (Live SpeechRecognizer Dictation + Script Auto-Chunker + Audio Beat Slot Alignment)
 * - Tab 1: Subtitles Cue List (Global Style Presets, Add Manual Cue, Edit/Delete, Import/Export SRT/VTT)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubtitlesCaptionsSheet(
    playheadMs: Long,
    allTrackItems: List<TimelineTrackItemEntity>,
    onDismiss: () -> Unit,
    onInsertCaptions: (List<TimedCaptionCue>, SubtitleStylePreset, String) -> Unit,
    onApplyPresetToAll: (SubtitleStylePreset) -> Unit,
    onEditCueItem: (TimelineTrackItemEntity) -> Unit,
    onDeleteCueItem: (Long) -> Unit,
    onImportSrtFile: (SubtitleStylePreset) -> Unit,
    onExportSrtFile: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val speechCaptioner = remember(context) { LiveSpeechCaptioner(context.applicationContext) }
    val speechState by speechCaptioner.state.collectAsStateWithLifecycle()

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Auto Captions, 1 = Subtitles List
    var selectedPreset by remember { mutableStateOf(StudioTextPresets.subtitlePresets.first()) }
    var scriptDraft by remember { mutableStateOf("") }
    var manualCueDraft by remember { mutableStateOf("") }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var micDeniedMessage by remember { mutableStateOf<String?>(null) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasMicPermission = granted
            if (granted) {
                micDeniedMessage = null
                speechCaptioner.startDictation(playheadMs)
            } else {
                micDeniedMessage = "Microphone permission is required for live speech-to-captions."
            }
        },
    )

    DisposableEffect(speechCaptioner) {
        onDispose { speechCaptioner.release() }
    }

    val existingSubtitles = remember(allTrackItems) {
        allTrackItems.filter { it.trackType == TrackType.TEXT.id && it.isSubtitle }
            .sortedBy { it.startMs }
    }
    val audioTrackItems = remember(allTrackItems) {
        allTrackItems.filter { it.trackType == TrackType.AUDIO.id }
    }

    ModalBottomSheet(
        onDismissRequest = {
            speechCaptioner.stopDictation()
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Subtitles & Auto Captions", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    Text("${existingSubtitles.size} subtitle cue${if (existingSubtitles.size == 1) "" else "s"} on timeline", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Icon(Icons.Rounded.ClosedCaption, contentDescription = null, tint = ProGold, modifier = Modifier.size(26.dp))
            }

            // Tab Switcher
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Auto Captions", "Subtitle Cues (${existingSubtitles.size})").forEachIndexed { idx, label ->
                    val sel = activeTab == idx
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) ElectricBlueContainer else NavyCard,
                        border = BorderStroke(1.dp, if (sel) ElectricBlue else NavyBorderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { activeTab = idx }
                            .testTag("captions_tab_$idx"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = if (sel) TextPrimary else TextSecondary)
                        }
                    }
                }
            }

            // Shared Caption Style Preset Selector
            Text("Caption Style Preset", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StudioTextPresets.subtitlePresets.forEach { preset ->
                    val sel = preset.id == selectedPreset.id
                    FilterChip(
                        selected = sel,
                        onClick = { selectedPreset = preset },
                        label = { Text(preset.name, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = NavyCard,
                            labelColor = TextSecondary,
                            selectedContainerColor = ProGoldContainer,
                            selectedLabelColor = ProGold,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = sel,
                            borderColor = NavyBorder,
                            selectedBorderColor = ProGold,
                        ),
                        modifier = Modifier.testTag("caption_preset_${preset.id}"),
                    )
                }
            }

            if (activeTab == 0) {
                // Live Speech-to-Captions Card (Real Android SpeechRecognizer)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, if (speechState.isListening) StatusCrimson else ElectricBlue.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Live Speech Auto Captions", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    text = "Dictate captions live at ${TimeFormatter.formatDuration(playheadMs)} via Android SpeechRecognizer.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }

                        if (speechState.livePartial.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = NavyDeep,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "“${speechState.livePartial}”",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        (micDeniedMessage ?: speechState.statusNote)?.let { note ->
                            Text(note, style = MaterialTheme.typography.bodySmall, color = ProGold)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (!speechState.isListening) {
                                Button(
                                    onClick = {
                                        if (hasMicPermission) {
                                            speechCaptioner.startDictation(playheadMs)
                                        } else {
                                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("auto_captions_speak_button"),
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (speechState.cues.isEmpty()) "Speak Captions" else "Speak Next")
                                }
                            } else {
                                Button(
                                    onClick = { speechCaptioner.stopDictation() },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ProGold),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("auto_captions_stop_button"),
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Stop Listening")
                                }
                            }

                            if (speechState.cues.isNotEmpty()) {
                                Button(
                                    onClick = {
                                        onInsertCaptions(speechState.cues, selectedPreset, "Live Speech Captions")
                                        speechCaptioner.clearSession()
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("auto_captions_insert_spoken"),
                                ) {
                                    Text("Add (${speechState.cues.size})")
                                }
                            }
                        }

                        if (speechState.cues.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                speechState.cues.takeLast(4).forEach { cue ->
                                    Text(
                                        text = "${TimeFormatter.formatDuration(cue.startMs)} · ${cue.text}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Script Auto-Caption Generator + Waveform Vocal Alignment
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Auto-Time Script into Captions", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        OutlinedTextField(
                            value = scriptDraft,
                            onValueChange = { scriptDraft = it },
                            placeholder = { Text("Paste voiceover script to auto-split into synced captions…") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricBlue,
                                unfocusedBorderColor = NavyBorder,
                                focusedContainerColor = NavyDeep,
                                unfocusedContainerColor = NavyDeep,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auto_caption_script_input"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val audioSlots = SubtitleParser.detectVocalIntervals(audioTrackItems)
                                    val cues = if (audioSlots.isNotEmpty()) {
                                        val words = scriptDraft.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                                        val perSlot = (words.size / audioSlots.size).coerceAtLeast(2)
                                        audioSlots.mapIndexedNotNull { idx, (start, dur) ->
                                            val from = idx * perSlot
                                            if (from >= words.size) null
                                            else {
                                                val to = if (idx == audioSlots.lastIndex) words.size else minOf(words.size, from + perSlot)
                                                TimedCaptionCue(words.subList(from, to).joinToString(" "), start, dur)
                                            }
                                        }
                                    } else {
                                        SubtitleParser.segmentTranscriptToCues(scriptDraft, playheadMs, wordsPerBlock = 4)
                                    }
                                    if (cues.isNotEmpty()) {
                                        val label = if (audioSlots.isNotEmpty()) "Audio-Aligned Captions" else "Auto-Timed Captions"
                                        onInsertCaptions(cues, selectedPreset, label)
                                        onDismiss()
                                    }
                                },
                                enabled = scriptDraft.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("auto_caption_generate_from_script"),
                            ) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (audioTrackItems.isNotEmpty()) "Sync Script to Audio Waveform"
                                    else "Generate Timed Captions at Playhead"
                                )
                            }
                        }
                    }
                }
            } else {
                // Tab 1: Subtitles Manager + SRT Import / Export + Global Style Apply
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onImportSrtFile(selectedPreset)
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("subtitles_import_srt"),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import SRT/VTT", color = ElectricCyan, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onExportSrtFile,
                        enabled = existingSubtitles.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("subtitles_export_srt"),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export .SRT", color = ProGold, fontSize = 12.sp)
                    }
                }

                // Quick Manual Subtitle Cue Add at Playhead
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = manualCueDraft,
                        onValueChange = { manualCueDraft = it },
                        placeholder = { Text("Add subtitle at ${TimeFormatter.formatDuration(playheadMs)}…") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricBlue,
                            unfocusedBorderColor = NavyBorder,
                            focusedContainerColor = NavyCard,
                            unfocusedContainerColor = NavyCard,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_subtitle_input"),
                    )
                    Button(
                        onClick = {
                            if (manualCueDraft.isNotBlank()) {
                                onInsertCaptions(
                                    listOf(TimedCaptionCue(manualCueDraft.trim(), playheadMs, 2_500L)),
                                    selectedPreset,
                                    "Subtitle",
                                )
                                manualCueDraft = ""
                            }
                        },
                        enabled = manualCueDraft.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("manual_subtitle_add_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add subtitle")
                    }
                }

                if (existingSubtitles.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { onApplyPresetToAll(selectedPreset) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("apply_preset_all_subtitles"),
                    ) {
                        Text("Apply '${selectedPreset.name}' to All ${existingSubtitles.size} Subtitles", color = ProGold)
                    }

                    existingSubtitles.forEach { sub ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NavyCard,
                            border = BorderStroke(1.dp, NavyBorderSubtle),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${TimeFormatter.formatDuration(sub.startMs)} → ${TimeFormatter.formatDuration(sub.endMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricBlueBright,
                                    )
                                    Text(
                                        text = sub.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onDismiss()
                                        onEditCueItem(sub)
                                    },
                                    modifier = Modifier.testTag("edit_subtitle_${sub.id}"),
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit subtitle style", tint = ProGold)
                                }
                                IconButton(
                                    onClick = { onDeleteCueItem(sub.id) },
                                    modifier = Modifier.testTag("delete_subtitle_${sub.id}"),
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete subtitle", tint = StatusCrimson)
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, NavyBorderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No subtitle cues yet. Use Auto Captions, add a manual cue above, or import an .SRT / .VTT file.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
