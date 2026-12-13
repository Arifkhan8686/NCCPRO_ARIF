package com.example.cartoon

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.TimeFormatter
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Modular Phase 4 Professional Scene Editor.
 * Supports:
 * - Multi-scene creation, editing/renaming, duplication, deletion, and switching
 * - 10 built-in illustrated backgrounds (Village, City, Classroom, School, Home, Street, Studio, Green Screen, Sunny Park, Night Sky)
 * - Custom Background import for images, videos, and gallery media via zero-permission Photo Picker
 * - Scene duration controls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CartoonSceneEditor(
    scenes: List<CartoonSceneSpec>,
    activeSceneIndex: Int,
    selectedBackground: CartoonBackgroundStyle,
    sceneDurationMs: Long,
    hasCustomMedia: Boolean,
    isVideoBackground: Boolean,
    onSwitchScene: (Int) -> Unit,
    onCreateScene: () -> Unit,
    onRenameScene: (Int, String) -> Unit,
    onDuplicateScene: (Int) -> Unit,
    onDeleteScene: (Int) -> Unit,
    onSelectBuiltIn: (CartoonBackgroundStyle) -> Unit,
    onImportBackgroundImage: () -> Unit,
    onImportBackgroundVideo: () -> Unit,
    onImportGalleryMedia: () -> Unit,
    onSelectDuration: (Long) -> Unit,
) {
    var renamingSceneIndex by remember { mutableStateOf<Int?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Multi-Scene Switcher & Management Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Scenes (${scenes.size})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(
                    text = "Create, switch, edit, duplicate, or delete story scenes",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
            Button(
                onClick = onCreateScene,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                modifier = Modifier.testTag("cartoon_create_scene_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Scene", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cartoon_scenes_strip"),
        ) {
            itemsIndexed(scenes, key = { _, s -> s.sceneId }) { idx, scene ->
                val isActive = idx == activeSceneIndex
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isActive) ElectricBlueContainer else NavySurface,
                    border = BorderStroke(1.dp, if (isActive) ProGold else NavyBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSwitchScene(idx) }
                        .testTag("cartoon_scene_card_$idx"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(scene.backgroundStyle.previewAccentArgb)),
                        )
                        Column {
                            Text(
                                text = scene.name,
                                fontSize = 12.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (isActive) ProGold else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${scene.backgroundStyle.label} · ${TimeFormatter.formatDuration(scene.durationMs)}",
                                fontSize = 10.sp,
                                color = TextSecondary,
                            )
                        }
                        if (isActive) {
                            IconButton(
                                onClick = {
                                    renamingSceneIndex = idx
                                    renameDraft = scene.name
                                },
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("cartoon_scene_rename_button"),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Rename scene", tint = ProGold, modifier = Modifier.size(14.dp))
                            }
                            IconButton(
                                onClick = { onDuplicateScene(idx) },
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("cartoon_scene_duplicate_button"),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate scene", tint = ElectricCyan, modifier = Modifier.size(14.dp))
                            }
                            if (scenes.size > 1) {
                                IconButton(
                                    onClick = { onDeleteScene(idx) },
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("cartoon_scene_delete_button"),
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete scene", tint = StatusCrimson, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Built-In Illustrated Scene Backgrounds
        Text("Cartoon Scene Backgrounds", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CartoonBackgroundStyle.entries.forEach { bg ->
                val selected = selectedBackground == bg
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (bg == CartoonBackgroundStyle.CUSTOM_MEDIA) {
                            onImportGalleryMedia()
                        } else {
                            onSelectBuiltIn(bg)
                        }
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(bg.previewAccentArgb)),
                        )
                    },
                    label = { Text(bg.label) },
                    colors = cartoonChipColors(),
                    border = cartoonChipBorder(selected),
                    modifier = Modifier.testTag("cartoon_bg_${bg.id}"),
                )
            }
        }

        // 3. Import Background Image, Background Video, and Gallery Media
        Text("Custom Media Backgrounds", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onImportBackgroundImage,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("cartoon_import_bg_image_button"),
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Image", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }

            OutlinedButton(
                onClick = onImportBackgroundVideo,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ProGold.copy(alpha = 0.75f)),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("cartoon_import_bg_video_button"),
            ) {
                Icon(Icons.Rounded.Videocam, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Video", color = ProGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }

        OutlinedButton(
            onClick = onImportGalleryMedia,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .testTag("cartoon_import_custom_bg_button"),
        ) {
            Icon(Icons.Rounded.PermMedia, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (hasCustomMedia && selectedBackground == CartoonBackgroundStyle.CUSTOM_MEDIA) {
                    if (isVideoBackground) "Replace Custom Video Background" else "Replace Custom Image Background"
                } else {
                    "Browse Gallery Media (Photo or Video)"
                },
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // 4. Scene Duration Selector
        Text("Scene Duration", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        val durations = listOf(5_000L, 8_000L, 12_000L, 15_000L, 20_000L, 30_000L)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            durations.forEach { dur ->
                val selected = sceneDurationMs == dur
                FilterChip(
                    selected = selected,
                    onClick = { onSelectDuration(dur) },
                    label = { Text("${dur / 1000L}s") },
                    colors = cartoonChipColors(),
                    border = cartoonChipBorder(selected),
                    modifier = Modifier.testTag("cartoon_duration_${dur / 1000L}s"),
                )
            }
        }
    }

    if (renamingSceneIndex != null) {
        val targetIdx = renamingSceneIndex!!
        AlertDialog(
            onDismissRequest = { renamingSceneIndex = null },
            containerColor = NavyCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Rename Scene", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    label = { Text("Scene name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ProGold,
                        unfocusedBorderColor = NavyBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cartoon_scene_rename_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = renameDraft.trim()
                        if (trimmed.isNotEmpty()) onRenameScene(targetIdx, trimmed)
                        renamingSceneIndex = null
                    },
                    modifier = Modifier.testTag("cartoon_scene_rename_confirm"),
                ) {
                    Text("Save", color = ProGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingSceneIndex = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }
}
