package com.example.ui.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.TimeFormatter
import com.example.data.local.ProjectEntity
import com.example.data.model.ProjectType
import com.example.ui.home.ProjectTab
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyCardElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProjectsHeaderControls(
    selectedTab: ProjectTab,
    recentCount: Int,
    draftCount: Int,
    searchQuery: String,
    onTabSelected: (ProjectTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(id = R.string.section_projects),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Text(
                text = "${recentCount + draftCount} total",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
        }

        // Segmented pill switch: Recent Projects / Draft Projects
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorderSubtle),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ProjectSegmentButton(
                    label = "${stringResource(id = R.string.tab_recent_projects)} ($recentCount)",
                    selected = selectedTab == ProjectTab.RECENT,
                    onClick = { onTabSelected(ProjectTab.RECENT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_recent_projects"),
                )
                ProjectSegmentButton(
                    label = "${stringResource(id = R.string.tab_draft_projects)} ($draftCount)",
                    selected = selectedTab == ProjectTab.DRAFTS,
                    onClick = { onTabSelected(ProjectTab.DRAFTS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_draft_projects"),
                )
            }
        }

        if (recentCount + draftCount > 0) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(id = R.string.search_projects_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = TextMuted,
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(id = R.string.cd_clear_search),
                                tint = TextSecondary,
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricBlue,
                    unfocusedBorderColor = NavyBorderSubtle,
                    focusedContainerColor = NavyCard,
                    unfocusedContainerColor = NavyCard,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("projects_search_input"),
            )
        }
    }
}

@Composable
private fun ProjectSegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) ElectricBlueContainer else NavySurface,
        border = if (selected) BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f)) else null,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ProjectCardItem(
    project: ProjectEntity,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onToggleDraft: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val projectType = ProjectType.fromId(project.projectType)
    val templateThumbRes = resolveTemplateThumbnail(project.thumbnailResName)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .testTag("project_card_${project.id}"),
        shape = RoundedCornerShape(18.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Thumbnail Preview Box
            Box(
                modifier = Modifier
                    .width(86.dp)
                    .height(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(listOf(NavyCardElevated, ElectricBlueContainer))
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (!project.thumbnailUri.isNullOrBlank()) {
                    coil.compose.AsyncImage(
                        model = android.net.Uri.parse(project.thumbnailUri),
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (templateThumbRes != null) {
                    Image(
                        painter = painterResource(id = templateThumbRes),
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = if (projectType == ProjectType.PHOTO) {
                            Icons.Rounded.Photo
                        } else {
                            Icons.Rounded.MovieCreation
                        },
                        contentDescription = null,
                        tint = ElectricBlueBright.copy(alpha = 0.85f),
                        modifier = Modifier.size(28.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(NavyVoid.copy(alpha = 0.78f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = TimeFormatter.formatDuration(project.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                    )
                }
            }

            // Metadata Column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (project.isDraft) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = ProGoldContainer,
                        ) {
                            Text(
                                text = stringResource(id = R.string.workspace_draft_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = ProGold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MetadataPill(text = project.aspectRatio)
                    MetadataPill(text = "${project.targetFps} FPS")
                    MetadataPill(text = project.targetResolution.uppercase())
                }

                Text(
                    text = "${project.workflowPreset} · ${TimeFormatter.formatRelativeTime(project.updatedAtMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Overflow Action Menu
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("project_menu_${project.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(id = R.string.cd_more_options),
                        tint = TextSecondary,
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = NavySurface,
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(id = R.string.project_action_open), color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = ElectricBlueBright) },
                        onClick = {
                            menuExpanded = false
                            onOpen()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(id = R.string.project_action_rename), color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null, tint = TextSecondary) },
                        onClick = {
                            menuExpanded = false
                            onRename()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(id = R.string.project_action_duplicate), color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = TextSecondary) },
                        onClick = {
                            menuExpanded = false
                            onDuplicate()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (project.isDraft) {
                                    stringResource(id = R.string.project_action_mark_active)
                                } else {
                                    stringResource(id = R.string.project_action_move_to_drafts)
                                },
                                color = ProGold,
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Workspaces, contentDescription = null, tint = ProGold) },
                        onClick = {
                            menuExpanded = false
                            onToggleDraft()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(id = R.string.project_action_delete), color = StatusCrimson) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = StatusCrimson) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun MetadataPill(text: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = NavySurface,
        border = BorderStroke(0.5.dp, NavyBorder),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun ProjectsEmptyState(
    selectedTab: ProjectTab,
    onCreateClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorderSubtle),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ElectricBlueContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MovieCreation,
                    contentDescription = null,
                    tint = ElectricBlueBright,
                    modifier = Modifier.size(26.dp),
                )
            }
            Text(
                text = if (selectedTab == ProjectTab.RECENT) {
                    stringResource(id = R.string.empty_recent_title)
                } else {
                    stringResource(id = R.string.empty_drafts_title)
                },
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Text(
                text = if (selectedTab == ProjectTab.RECENT) {
                    stringResource(id = R.string.empty_recent_subtitle)
                } else {
                    stringResource(id = R.string.empty_drafts_subtitle)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onCreateClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricBlue,
                    contentColor = TextPrimary,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_create_project_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(id = R.string.action_create_first_project),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

fun resolveTemplateThumbnail(thumbnailResName: String?): Int? = when (thumbnailResName) {
    "tpl_neon_noir", "tpl_vertical_cinema" -> R.drawable.img_template_cinematic_1797096045791
    "tpl_golden_coast", "tpl_coastal_story" -> R.drawable.img_template_vlog_1797096046179
    "tpl_prism_pulse" -> R.drawable.img_template_glitch_1797096045552
    "tpl_luxury_stage" -> R.drawable.img_template_promo_1797096046395
    else -> null
}
