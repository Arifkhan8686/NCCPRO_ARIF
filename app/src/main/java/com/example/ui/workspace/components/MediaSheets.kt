package com.example.ui.workspace.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.TimeFormatter
import com.example.data.local.MediaClipEntity
import com.example.data.model.MediaType
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.workspace.SlideshowSettings

private enum class LibraryFilter { ALL, VIDEOS, PHOTOS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaLibrarySheet(
    clips: List<MediaClipEntity>,
    onDismiss: () -> Unit,
    onImportVideos: () -> Unit,
    onImportPhotos: () -> Unit,
    onOpenGalleryBrowser: () -> Unit,
    onSelectClip: (Int) -> Unit,
    onMoveClip: (Int, Int) -> Unit,
    onDuplicateClip: (Long) -> Unit,
    onRemoveClip: (Long) -> Unit,
    onUpdatePhotoDuration: (Long, Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var filter by remember { mutableStateOf(LibraryFilter.ALL) }

    val filteredWithOriginalIndex = remember(clips, filter) {
        clips.mapIndexed { idx, clip -> idx to clip }.filter { (_, clip) ->
            when (filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.VIDEOS -> clip.mediaType == MediaType.VIDEO.id
                LibraryFilter.PHOTOS -> clip.mediaType == MediaType.PHOTO.id
            }
        }
    }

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
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(id = R.string.media_library_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${clips.size} clips · Total ${TimeFormatter.formatDuration(clips.sumOf { it.durationMs })}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
            }

            // Quick Import Row inside Library
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onImportVideos,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("library_import_videos"),
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Videos", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onImportPhotos,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("library_import_photos"),
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Photos", color = ProGold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenGalleryBrowser,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("library_browse_files"),
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Files", color = TextPrimary, maxLines = 1)
                }
            }

            // Filter Chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LibraryFilter.entries.forEach { item ->
                    val selected = filter == item
                    val label = when (item) {
                        LibraryFilter.ALL -> "${stringResource(R.string.media_filter_all)} (${clips.size})"
                        LibraryFilter.VIDEOS -> "${stringResource(R.string.media_filter_videos)} (${clips.count { it.mediaType == MediaType.VIDEO.id }})"
                        LibraryFilter.PHOTOS -> "${stringResource(R.string.media_filter_photos)} (${clips.count { it.mediaType == MediaType.PHOTO.id }})"
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { filter = item },
                        label = { Text(label) },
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
                            selectedBorderColor = ElectricBlue,
                        ),
                    )
                }
            }

            if (filteredWithOriginalIndex.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                ) {
                    Text(
                        text = "No matching media clips yet. Import videos or photos above to populate your project library.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(
                        items = filteredWithOriginalIndex,
                        key = { _, pair -> pair.second.id },
                    ) { _, (originalIndex, clip) ->
                        MediaLibraryClipRow(
                            clip = clip,
                            index = originalIndex,
                            totalCount = clips.size,
                            onSelect = {
                                onSelectClip(originalIndex)
                                onDismiss()
                            },
                            onMoveLeft = { onMoveClip(originalIndex, originalIndex - 1) },
                            onMoveRight = { onMoveClip(originalIndex, originalIndex + 1) },
                            onDuplicate = { onDuplicateClip(clip.id) },
                            onRemove = { onRemoveClip(clip.id) },
                            onCyclePhotoDuration = {
                                val nextSec = when (clip.durationMs) {
                                    2_000L -> 3_000L
                                    3_000L -> 5_000L
                                    5_000L -> 8_000L
                                    else -> 2_000L
                                }
                                onUpdatePhotoDuration(clip.id, nextSec)
                            },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MediaLibraryClipRow(
    clip: MediaClipEntity,
    index: Int,
    totalCount: Int,
    onSelect: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onDuplicate: () -> Unit,
    onRemove: () -> Unit,
    onCyclePhotoDuration: () -> Unit,
) {
    val isPhoto = clip.mediaType == MediaType.PHOTO.id
    val dims = if (clip.width > 0 && clip.height > 0) "${clip.width}x${clip.height}" else "Auto"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 72.dp, height = 54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(NavyVoid),
                ) {
                    AsyncImage(
                        model = Uri.parse(clip.uri),
                        contentDescription = clip.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "#${index + 1} · ${clip.displayName}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${TimeFormatter.formatDuration(clip.durationMs)} · $dims · ${TimeFormatter.formatFileSize(clip.fileSizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                        )
                        if (clip.hasAudio) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Has audio",
                                tint = ElectricBlueBright,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onMoveLeft, enabled = index > 0) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.cd_move_left),
                            tint = if (index > 0) TextPrimary else TextMuted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(onClick = onMoveRight, enabled = index < totalCount - 1) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = stringResource(id = R.string.cd_move_right),
                            tint = if (index < totalCount - 1) TextPrimary else TextMuted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isPhoto) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ProGoldContainer,
                            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onCyclePhotoDuration),
                        ) {
                            Text(
                                text = "${clip.durationMs / 1000L}s Slide",
                                style = MaterialTheme.typography.labelSmall,
                                color = ProGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                    }
                    IconButton(onClick = onDuplicate) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(id = R.string.project_action_duplicate),
                            tint = TextSecondary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(id = R.string.project_action_delete),
                            tint = StatusCrimson,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SlideshowSettingsSheet(
    settings: SlideshowSettings,
    photoCount: Int,
    onDismiss: () -> Unit,
    onToggleKenBurns: (Boolean) -> Unit,
    onToggleCrossfade: (Boolean) -> Unit,
    onSelectSlideDuration: (Long) -> Unit,
    onImportPhotos: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val durationOptions = listOf(2_000L, 3_000L, 4_000L, 5_000L, 8_000L)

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
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(id = R.string.media_slideshow_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = "$photoCount photo slide${if (photoCount == 1) "" else "s"} in sequence",
                        style = MaterialTheme.typography.labelSmall,
                        color = ProGold,
                    )
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onImportPhotos()
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.6f)),
                ) {
                    Text("+ Add Photos", color = ProGold)
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, NavyBorderSubtle),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.media_ken_burns_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = stringResource(id = R.string.media_ken_burns_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Switch(
                            checked = settings.kenBurnsEnabled,
                            onCheckedChange = onToggleKenBurns,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NavyVoid,
                                checkedTrackColor = ProGold,
                            ),
                        )
                    }

                    HorizontalDivider(color = NavyBorderSubtle)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.media_crossfade_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = stringResource(id = R.string.media_crossfade_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Switch(
                            checked = settings.crossfadeEnabled,
                            onCheckedChange = onToggleCrossfade,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NavyVoid,
                                checkedTrackColor = ElectricBlue,
                            ),
                        )
                    }

                    HorizontalDivider(color = NavyBorderSubtle)

                    Text(
                        text = stringResource(id = R.string.media_slide_duration_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        durationOptions.forEach { durationMs ->
                            val selected = settings.defaultSlideDurationMs == durationMs
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectSlideDuration(durationMs) },
                                label = { Text("${durationMs / 1000L}s") },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = NavySurface,
                                    labelColor = TextSecondary,
                                    selectedContainerColor = ElectricBlueContainer,
                                    selectedLabelColor = TextPrimary,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = NavyBorder,
                                    selectedBorderColor = ProGold,
                                ),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
