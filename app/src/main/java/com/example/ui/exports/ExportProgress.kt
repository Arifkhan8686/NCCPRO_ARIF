package com.example.ui.exports

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.TimeFormatter
import com.example.data.local.ExportRecordEntity
import com.example.media.export.ExportJobState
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
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Real-time Export Progress, Paused, Completed, Cancelled, and Failed UI panel.
 * Displays authentic Media3 Transformer progress, Pause/Resume & Cancel controls,
 * and post-export Save to Gallery, Open Video, Share, and Retry Failed Export actions.
 */
@Composable
fun ExportProgressPanel(
    jobState: ExportJobState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onSaveToGallery: (ExportRecordEntity) -> Unit,
    onOpenVideo: (ExportRecordEntity) -> Unit,
    onShareVideo: (ExportRecordEntity) -> Unit,
    onOpenExportHistory: () -> Unit,
    onDismissResult: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (jobState) {
        is ExportJobState.Idle -> Unit
        is ExportJobState.Running -> RunningExportCard(
            state = jobState,
            onPause = onPause,
            onCancel = onCancel,
            modifier = modifier,
        )
        is ExportJobState.Paused -> PausedExportCard(
            state = jobState,
            onResume = onResume,
            onCancel = onCancel,
            modifier = modifier,
        )
        is ExportJobState.Completed -> CompletedExportCard(
            state = jobState,
            onSaveToGallery = { onSaveToGallery(jobState.record) },
            onOpenVideo = { onOpenVideo(jobState.record) },
            onShareVideo = { onShareVideo(jobState.record) },
            onOpenExportHistory = onOpenExportHistory,
            onDone = onDismissResult,
            modifier = modifier,
        )
        is ExportJobState.Cancelled -> CancelledExportCard(
            state = jobState,
            onRestart = onRetry,
            onDismiss = onDismissResult,
            modifier = modifier,
        )
        is ExportJobState.Failed -> FailedExportCard(
            state = jobState,
            onRetry = onRetry,
            onDismiss = onDismissResult,
            modifier = modifier,
        )
    }
}

@Composable
private fun RunningExportCard(
    state: ExportJobState.Running,
    onPause: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (state.progressPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 220),
        label = "export_progress_anim",
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("export_running_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(132.dp)) {
                if (state.isIndeterminate) {
                    CircularProgressIndicator(
                        color = ElectricBlueBright,
                        trackColor = NavySurface,
                        strokeWidth = 9.dp,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier.size(132.dp),
                    )
                } else {
                    CircularProgressIndicator(
                        progress = { animatedProgress },
                        color = ElectricBlueBright,
                        trackColor = NavySurface,
                        strokeWidth = 9.dp,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier.size(132.dp),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${state.progressPercent}%",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        modifier = Modifier.testTag("export_progress_percent_text"),
                    )
                    Text(
                        text = TimeFormatter.formatDuration(state.elapsedMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = ProGold,
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = state.projectTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = state.stageLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricBlueBright,
                    textAlign = TextAlign.Center,
                )
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = ProGold,
                trackColor = NavySurface,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .testTag("export_progress_bar"),
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NavySurface,
                border = BorderStroke(1.dp, NavyBorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${state.settings.resolution.label} · ${state.settings.fps} FPS",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${state.settings.format.codecBadge} · ${"%.1f".format(state.settings.videoBitrateMbps)} Mbps",
                        style = MaterialTheme.typography.labelSmall,
                        color = ProGold,
                    )
                }
            }

            Text(
                text = "Background export active — you can switch apps safely while NCC Pro finishes rendering.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                textAlign = TextAlign.Center,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onPause,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_pause_button"),
                ) {
                    Icon(Icons.Rounded.Pause, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pause", color = ProGold)
                }
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_cancel_button"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = StatusCrimson, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cancel", color = StatusCrimson)
                }
            }
        }
    }
}

@Composable
private fun PausedExportCard(
    state: ExportJobState.Paused,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("export_paused_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ProGoldContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Pause, contentDescription = null, tint = ProGold, modifier = Modifier.size(30.dp))
            }
            Text(
                text = "Export Paused (${state.pausedAtPercent}%)",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Text(
                text = state.note,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onResume,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_resume_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Resume Export")
                }
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Discard", color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun CompletedExportCard(
    state: ExportJobState.Completed,
    onSaveToGallery: () -> Unit,
    onOpenVideo: () -> Unit,
    onShareVideo: () -> Unit,
    onOpenExportHistory: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("export_completed_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(StatusEmeraldContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = StatusEmerald,
                    modifier = Modifier.size(34.dp),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Export Complete",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
                Text(
                    text = state.record.outputFileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavySurface,
                border = BorderStroke(1.dp, NavyBorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    SpecColumn("Resolution", "${state.width}×${state.height}")
                    SpecColumn("Format", "${state.record.fps} FPS · ${state.record.codecLabel.removePrefix("MP4 · ")}")
                    SpecColumn("File Size", TimeFormatter.formatFileSize(state.record.fileSizeBytes))
                }
            }

            state.galleryFeedback?.let { feedback ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (state.record.isSavedToGallery) StatusEmeraldContainer else NavySurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.record.isSavedToGallery) StatusEmerald else TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onOpenVideo,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_open_video_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Video")
                }
                Button(
                    onClick = onShareVideo,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_share_video_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share", fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = onSaveToGallery,
                enabled = !state.isSavingToGallery && !state.record.isSavedToGallery,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (state.record.isSavedToGallery) StatusEmerald else NavyBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("export_save_gallery_button"),
            ) {
                if (state.isSavingToGallery) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = ElectricBlueBright, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Saving to Gallery…", color = TextPrimary)
                } else if (state.record.isSavedToGallery) {
                    Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Saved to Gallery", color = StatusEmerald)
                } else {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save to Gallery", color = TextPrimary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenExportHistory,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Export History", color = TextSecondary)
                }
                OutlinedButton(
                    onClick = onDone,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Export Again", color = ElectricBlueBright)
                }
            }
        }
    }
}

@Composable
private fun CancelledExportCard(
    state: ExportJobState.Cancelled,
    onRestart: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("export_cancelled_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Export Cancelled",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Text(
                text = "Temporary render files were cleaned up and your \"${state.projectTitle}\" timeline remains safely intact.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onRestart,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Restart Export")
                }
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Adjust Settings", color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun FailedExportCard(
    state: ExportJobState.Failed,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("export_failed_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(StatusCrimson.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StatusCrimson, modifier = Modifier.size(30.dp))
            }
            Text(
                text = "Export Failed",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Text(
                text = state.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = StatusCrimson,
                textAlign = TextAlign.Center,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_retry_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Retry Export")
                }
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Edit Settings", color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun SpecColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
        )
    }
}
