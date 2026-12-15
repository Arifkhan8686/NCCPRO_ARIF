package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.ProjectEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.ProjectType
import com.example.data.model.StudioToolType
import com.example.ui.components.CreateProjectSheet
import com.example.ui.components.DeleteProjectDialog
import com.example.ui.components.NccProLogo
import com.example.ui.components.RenameProjectDialog
import com.example.ui.components.StudioToolSheet
import com.example.ui.home.components.HeroCreateSection
import com.example.ui.home.components.ProjectCardItem
import com.example.ui.home.components.ProjectsEmptyState
import com.example.ui.home.components.ProjectsHeaderControls
import com.example.ui.home.components.QuickToolsGrid
import com.example.ui.home.components.TrendingTemplatesRow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.TextPrimary

private data class CreateSheetConfig(
    val initialType: ProjectType,
    val initialRatio: AspectRatioPreset,
    val workflowPreset: String,
    val initialTitle: String = "",
)

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToTemplates: () -> Unit,
    onNavigateToExports: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onOpenProject: (Long) -> Unit,
    onOpenAiStudio: (String) -> Unit,
    onLaunchCartoonStudio: () -> Unit = {},
    onLaunchThreeDStudio: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var createSheetConfig by remember { mutableStateOf<CreateSheetConfig?>(null) }
    var activeToolSheet by remember { mutableStateOf<StudioToolType?>(null) }
    var projectToRename by remember { mutableStateOf<ProjectEntity?>(null) }
    var projectToDelete by remember { mutableStateOf<ProjectEntity?>(null) }

    val maxResolutionBadge = state.deviceCapabilities.supportedResolutions
        .lastOrNull()?.shortLabel ?: "1080P"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NavyVoid)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ElectricBlue.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.04f),
                        radius = size.width * 0.72f,
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.04f),
                    radius = size.width * 0.72f,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ProGold.copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.18f),
                        radius = size.width * 0.55f,
                    ),
                    center = Offset(size.width * 0.92f, size.height * 0.18f),
                    radius = size.width * 0.55f,
                )
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // Top Studio Brand Header
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 16.dp, top = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NccProLogo(showTagline = true)

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeaderIconButton(
                            icon = Icons.Rounded.History,
                            contentDescription = stringResource(id = R.string.cd_exports),
                            onClick = onNavigateToExports,
                            testTag = "top_exports_button",
                        )
                        HeaderIconButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = stringResource(id = R.string.cd_settings),
                            onClick = onNavigateToSettings,
                            testTag = "top_settings_button",
                        )
                    }
                }
            }

            // Hero New Project + New Video / Photo Editing
            item(key = "hero_create") {
                HeroCreateSection(
                    maxResolutionBadge = maxResolutionBadge,
                    onNewProjectClick = {
                        createSheetConfig = CreateSheetConfig(
                            initialType = ProjectType.VIDEO,
                            initialRatio = state.preferences.defaultAspectRatio,
                            workflowPreset = "Standard Edit",
                        )
                    },
                    onNewVideoClick = {
                        createSheetConfig = CreateSheetConfig(
                            initialType = ProjectType.VIDEO,
                            initialRatio = AspectRatioPreset.RATIO_16_9,
                            workflowPreset = "Video Studio",
                        )
                    },
                    onPhotoEditingClick = {
                        createSheetConfig = CreateSheetConfig(
                            initialType = ProjectType.PHOTO,
                            initialRatio = AspectRatioPreset.RATIO_4_5,
                            workflowPreset = "Photo Grade",
                        )
                    },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            // Quick Studio Tools Grid (Templates, Auto Captions, AI Tools, BG Remover, Video Effects, Exports)
            item(key = "quick_tools") {
                QuickToolsGrid(
                    onToolClick = { tool ->
                        when (tool) {
                            StudioToolType.TEMPLATES -> onNavigateToTemplates()
                            StudioToolType.EXPORT_HISTORY -> onNavigateToExports()
                            StudioToolType.AI_TOOLS -> onOpenAiStudio("hub")
                            StudioToolType.BACKGROUND_REMOVER -> onOpenAiStudio(com.example.ai.AiToolId.BACKGROUND_REMOVER.id)
                            StudioToolType.AUTO_CAPTIONS -> onOpenAiStudio(com.example.ai.AiToolId.AUTO_CAPTIONS.id)
                            else -> activeToolSheet = tool
                        }
                    },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            // Featured Cartoon Video Maker Studio Launch Card
            item(key = "cartoon_maker_banner") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clickable(onClick = onLaunchCartoonStudio)
                        .testTag("home_cartoon_maker_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        ElectricBlue.copy(alpha = 0.22f),
                                        ProGold.copy(alpha = 0.12f),
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(ProGold.copy(alpha = 0.18f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Face,
                                contentDescription = "Cartoon Video Maker",
                                tint = ProGold,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "2D Cartoon Story Studio",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = "People · Animals · Vehicles · Lip-Sync · Illustrated Scenes",
                                style = MaterialTheme.typography.labelSmall,
                                color = ProGold,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open Cartoon Studio",
                            tint = ProGold,
                        )
                    }
                }
            }

            // Featured Widescreen Story & Scene Studio Launch Card (Replaces Wireframe Viewport)
            item(key = "threed_studio_banner") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clickable(onClick = onLaunchThreeDStudio)
                        .testTag("home_threed_studio_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        ElectricBlue.copy(alpha = 0.24f),
                                        com.example.ui.theme.ElectricCyan.copy(alpha = 0.12f),
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(ElectricBlue.copy(alpha = 0.22f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Rounded.AutoAwesome,
                                contentDescription = "Story Animation Studio",
                                tint = com.example.ui.theme.ElectricCyan,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Story & Scene Animation Studio",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = "16:9 Cartoon Stories · Village, Forest & Market · Voiceover · MP4",
                                style = MaterialTheme.typography.labelSmall,
                                color = com.example.ui.theme.ElectricCyan,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open Story Animation Studio",
                            tint = ProGold,
                        )
                    }
                }
            }

            // Trending Templates Horizontal Strip
            item(key = "trending_templates") {
                TrendingTemplatesRow(
                    templates = state.trendingTemplates,
                    onSeeAllClick = onNavigateToTemplates,
                    onTemplateClick = { template ->
                        viewModel.createProjectFromTemplate(template, onCreated = onOpenProject)
                    },
                )
            }

            // Recent Projects & Draft Projects Header + Tabs + Search
            item(key = "projects_header") {
                ProjectsHeaderControls(
                    selectedTab = state.selectedTab,
                    recentCount = state.recentProjects.size,
                    draftCount = state.draftProjects.size,
                    searchQuery = state.searchQuery,
                    onTabSelected = viewModel::selectTab,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            // Project List or Empty State
            if (state.displayedProjects.isEmpty()) {
                item(key = "projects_empty") {
                    ProjectsEmptyState(
                        selectedTab = state.selectedTab,
                        onCreateClick = {
                            createSheetConfig = CreateSheetConfig(
                                initialType = ProjectType.VIDEO,
                                initialRatio = state.preferences.defaultAspectRatio,
                                workflowPreset = "Standard Edit",
                            )
                        },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            } else {
                items(
                    items = state.displayedProjects,
                    key = { project -> project.id },
                ) { project ->
                    ProjectCardItem(
                        project = project,
                        onOpen = { onOpenProject(project.id) },
                        onRename = { projectToRename = project },
                        onDuplicate = { viewModel.duplicateProject(project.id) },
                        onToggleDraft = {
                            viewModel.toggleDraftStatus(project.id, !project.isDraft)
                        },
                        onDelete = { projectToDelete = project },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // Create Project Bottom Sheet
    createSheetConfig?.let { config ->
        CreateProjectSheet(
            initialTitle = config.initialTitle,
            initialType = config.initialType,
            initialAspectRatio = config.initialRatio,
            initialFps = state.preferences.defaultFps,
            supportedFrameRates = state.deviceCapabilities.supportedFrameRates,
            workflowPreset = config.workflowPreset,
            onDismiss = { createSheetConfig = null },
            onCreate = { title, type, ratio, fps, isDraft, preset ->
                createSheetConfig = null
                viewModel.createProject(
                    title = title,
                    type = type,
                    aspectRatio = ratio,
                    fps = fps,
                    isDraft = isDraft,
                    workflowPreset = preset,
                    onCreated = onOpenProject,
                )
            },
        )
    }

    // Tool Quick-Start Sheet
    activeToolSheet?.let { tool ->
        StudioToolSheet(
            tool = tool,
            onDismiss = { activeToolSheet = null },
            onLaunchProjectWithTool = { selectedTool ->
                activeToolSheet = null
                createSheetConfig = CreateSheetConfig(
                    initialType = selectedTool.defaultProjectType,
                    initialRatio = selectedTool.defaultAspectRatio,
                    workflowPreset = selectedTool.workflowTag,
                    initialTitle = "${selectedTool.shortTitle} Sequence",
                )
            },
        )
    }

    // Rename Project Dialog
    projectToRename?.let { project ->
        RenameProjectDialog(
            currentTitle = project.title,
            onDismiss = { projectToRename = null },
            onConfirm = { newTitle ->
                viewModel.renameProject(project.id, newTitle)
                projectToRename = null
            },
        )
    }

    // Delete Project Confirmation Dialog
    projectToDelete?.let { project ->
        DeleteProjectDialog(
            projectTitle = project.title,
            onDismiss = { projectToDelete = null },
            onConfirm = {
                viewModel.deleteProject(project.id)
                projectToDelete = null
            },
        )
    }
}

@Composable
private fun HeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorderSubtle),
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .testTag(testTag),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = TextPrimary,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}
