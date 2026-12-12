package com.example.ui.workspace.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.StatusTeal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MediaSequenceStrip(
    clips: List<MediaClipEntity>,
    activeClipIndex: Int,
    onSelectClip: (Int) -> Unit,
    onQuickImportAll: () -> Unit,
    onOpenMediaLibrary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Sequence Clips (${clips.size})",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ElectricBlueContainer,
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenMediaLibrary)
                    .testTag("open_media_library_chip"),
            ) {
                Text(
                    text = "Manage Library",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricBlueBright,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            itemsIndexed(clips, key = { _, clip -> clip.id }) { index, clip ->
                val isSelected = index == activeClipIndex
                val isPhoto = clip.mediaType == MediaType.PHOTO.id

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NavyCard,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) ProGold else NavyBorderSubtle,
                    ),
                    modifier = Modifier
                        .width(106.dp)
                        .height(84.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectClip(index) }
                        .testTag("sequence_clip_thumb_${clip.id}"),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = Uri.parse(clip.uri),
                            contentDescription = clip.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(NavyVoid.copy(alpha = 0.22f))
                        )

                        // Clip Index & Type Badge
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = if (isPhoto) ProGoldContainer else NavyVoid.copy(alpha = 0.78f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(5.dp),
                        ) {
                            Text(
                                text = "#${index + 1} ${if (isPhoto) "IMG" else "VID"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPhoto) ProGold else TextPrimary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }

                        // Duration Pill
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = NavyVoid.copy(alpha = 0.82f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(5.dp),
                        ) {
                            Text(
                                text = TimeFormatter.formatDuration(clip.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }

            // End-cap Add Clip button
            item(key = "add_clip_cap") {
                Box(
                    modifier = Modifier
                        .width(86.dp)
                        .height(84.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(NavyCard)
                        .border(1.dp, ElectricBlue.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onQuickImportAll)
                        .testTag("strip_add_media_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(id = R.string.cd_add_media),
                            tint = ElectricBlueBright,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = "Add Clip",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlueBright,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Phase2MediaDock(
    photoCount: Int,
    onImportVideos: () -> Unit,
    onImportPhotos: () -> Unit,
    onOpenGalleryBrowser: () -> Unit,
    onOpenMediaLibrary: () -> Unit,
    onOpenSlideshow: () -> Unit,
    onOpenSpecs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Media Import & Preview Tools",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MediaDockButton(
                label = "Videos",
                icon = Icons.Rounded.Videocam,
                tint = ElectricBlueBright,
                onClick = onImportVideos,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dock_import_videos"),
            )
            MediaDockButton(
                label = "Photos",
                icon = Icons.Rounded.PhotoLibrary,
                tint = ProGold,
                onClick = onImportPhotos,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dock_import_photos"),
            )
            MediaDockButton(
                label = "Gallery",
                icon = Icons.Rounded.FolderOpen,
                tint = ElectricCyan,
                onClick = onOpenGalleryBrowser,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dock_gallery_browser"),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MediaDockButton(
                label = "Library",
                icon = Icons.Rounded.VideoLibrary,
                tint = StatusTeal,
                onClick = onOpenMediaLibrary,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dock_media_library"),
            )
            MediaDockButton(
                label = if (photoCount > 0) "Slideshow ($photoCount)" else "Slideshow",
                icon = Icons.Rounded.Slideshow,
                tint = ProGold,
                onClick = onOpenSlideshow,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dock_slideshow"),
            )
            MediaDockButton(
                label = "Specs",
                icon = Icons.Rounded.Tune,
                tint = TextSecondary,
                onClick = onOpenSpecs,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dock_project_specs"),
            )
        }
    }
}

@Composable
private fun MediaDockButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(15.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorderSubtle),
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
