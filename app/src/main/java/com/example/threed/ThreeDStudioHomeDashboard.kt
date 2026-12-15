package com.example.threed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ProjectEntity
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
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * CapCut/Blender-Style Dark 3D Animation Studio Home Dashboard for NCC PRO.
 *
 * Includes:
 * - Cinematic Hero Banner ("3D Animation Studio · Create · Animate · Export") + ARIF SKP / PRO branding
 * - Quick Action Cards: New Project, My Projects, Templates, Import 3D
 * - Horizontal Studio Tools carousel jumping directly into any 3D Workspace section
 * - Recent Project section backed by Room/ProjectRepository
 * - Bottom Studio Navigation: Home, Timeline, +, Export, More
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreeDStudioHomeDashboard(
    recentProjects: List<ProjectEntity>,
    allProjects: List<ProjectEntity>,
    onExitToNccPro: () -> Unit,
    onCreateNewProject: (initialSection: ThreeDStudioSection, template: ThreeDProjectTemplate?) -> Unit,
    onOpenProject: (projectId: Long, initialSection: ThreeDStudioSection) -> Unit,
    onImportThreeDModel: () -> Unit,
    onOpenAiStudioHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showProjectsDialog by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }

    val studioTools = remember {
        ThreeDStudioSection.entries.filter { it != ThreeDStudioSection.HOME }
    }

    val openLatestOrNew: (ThreeDStudioSection) -> Unit = { targetSection ->
        val latest = recentProjects.firstOrNull() ?: allProjects.firstOrNull()
        if (latest != null) {
            onOpenProject(latest.id, targetSection)
        } else {
            onCreateNewProject(targetSection, null)
        }
    }

    // My Projects Browser Dialog
    if (showProjectsDialog) {
        AlertDialog(
            onDismissRequest = { showProjectsDialog = false },
            containerColor = NavySurface,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("My 3D Projects", color = TextPrimary, fontWeight = FontWeight.Bold)
                    Text("${allProjects.size} total", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                }
            },
            text = {
                if (allProjects.isEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "No saved NCC PRO projects yet. Start your first 3D scene to model, rig, and animate.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .testTag("threed_home_my_projects_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(allProjects, key = { it.id }) { proj ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NavyCard,
                                border = BorderStroke(1.dp, NavyBorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showProjectsDialog = false
                                        onOpenProject(proj.id, ThreeDStudioSection.MODELING)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ElectricBlueContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.ViewInAr,
                                            contentDescription = null,
                                            tint = ElectricCyan,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = proj.title.ifBlank { "Untitled 3D Scene" },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${proj.aspectRatio} · ${proj.targetResolution} · ${proj.targetFps} FPS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                        )
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Open project",
                                        tint = ProGold,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showProjectsDialog = false
                        onCreateNewProject(ThreeDStudioSection.NEW_PROJECT, null)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                ) {
                    Text("New 3D Scene")
                }
            },
            dismissButton = {
                TextButton(onClick = { showProjectsDialog = false }) {
                    Text("Close", color = TextSecondary)
                }
            },
        )
    }

    // Templates Picker Modal Bottom Sheet
    if (showTemplatesSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showTemplatesSheet = false },
            sheetState = sheetState,
            containerColor = NavySurface,
            contentColor = TextPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("threed_home_templates_sheet"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("3D Studio Templates", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Ready-to-animate 3D scenes, characters & cameras",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                    IconButton(onClick = { showTemplatesSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close templates", tint = TextSecondary)
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(ThreeDProjectTemplate.entries, key = { it.id }) { tpl ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NavyCard,
                            border = BorderStroke(1.dp, NavyBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showTemplatesSheet = false
                                    onCreateNewProject(ThreeDStudioSection.MODELING, tpl)
                                }
                                .testTag("threed_home_template_${tpl.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.linearGradient(listOf(ElectricBlueContainer, NavyDeep)),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, tint = ProGold)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tpl.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(tpl.subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "${tpl.environment.label} · ${tpl.aspectRatio.label} · ${tpl.defaultResolution.shortLabel} · ${tpl.defaultFps} FPS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan,
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Use template",
                                    tint = ElectricBlueBright,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    // "More" Drawer Sheet (All 11 Studio Modules + ARIF SKP Branding)
    if (showMoreSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            sheetState = sheetState,
            containerColor = NavySurface,
            contentColor = TextPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("threed_home_more_sheet"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("NCC PRO · 3D Studio Modules", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Developed by ARIF SKP · All 11 Core Modules", style = MaterialTheme.typography.labelSmall, color = ProGold)
                    }
                    IconButton(onClick = { showMoreSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close more menu", tint = TextSecondary)
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(studioTools, key = { it.id }) { section ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NavyCard,
                            border = BorderStroke(1.dp, NavyBorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showMoreSheet = false
                                    openLatestOrNew(section)
                                }
                                .testTag("threed_more_section_${section.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(section.icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(section.label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    Text(section.subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        showMoreSheet = false
                        onOpenAiStudioHub()
                    },
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open NCC PRO AI Tools Hub", color = ProGold, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(ThreeDCapCutCanvasBg)
            .testTag("threed_home_dashboard"),
        containerColor = ThreeDCapCutCanvasBg,
        bottomBar = {
            ThreeDStudioBottomNavBar(
                onHome = { /* already on Home Dashboard */ },
                onTimeline = { openLatestOrNew(ThreeDStudioSection.TIMELINE) },
                onQuickCreate = { onCreateNewProject(ThreeDStudioSection.MODELING, null) },
                onExport = { openLatestOrNew(ThreeDStudioSection.RENDER_EXPORT) },
                onMore = { showMoreSheet = true },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .statusBarsPadding()
                    .testTag("threed_home_dashboard_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Top Brand Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            onClick = onExitToNccPro,
                            shape = RoundedCornerShape(12.dp),
                            color = NavyCard,
                            border = BorderStroke(1.dp, NavyBorderSubtle),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("threed_home_back_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to NCC PRO Home",
                                    tint = TextPrimary,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "NCC PRO",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = TextPrimary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ProGoldContainer,
                                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.65f)),
                                ) {
                                    Text(
                                        text = "3D PRO",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ProGold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = "ARIF SKP · Professional 3D Animation Suite",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                            )
                        }
                        Surface(
                            onClick = { openLatestOrNew(ThreeDStudioSection.MODELING) },
                            shape = RoundedCornerShape(12.dp),
                            color = ElectricBlueContainer,
                            border = BorderStroke(1.dp, ElectricBlue),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("threed_home_open_studio_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                Text("Workspace", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                            }
                        }
                    }
                }

                // Hero Banner ("3D Animation Studio · Create · Animate · Export")
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(196.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onCreateNewProject(ThreeDStudioSection.MODELING, null) }
                            .testTag("threed_home_hero_banner"),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_threed_studio_hero_1797242151018),
                            contentDescription = "3D Animation Studio Hero Banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            NavyVoid.copy(alpha = 0.25f),
                                            NavyVoid.copy(alpha = 0.65f),
                                            NavyVoid.copy(alpha = 0.94f),
                                        ),
                                    ),
                                ),
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NavyVoid.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                        ) {
                            Text(
                                text = "ARIF SKP ENGINE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = ProGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "3D Animation Studio",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = TextPrimary,
                            )
                            Text(
                                text = "Create · Animate · Export",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = ElectricCyan,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onCreateNewProject(ThreeDStudioSection.MODELING, null) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("threed_home_hero_start_btn"),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Start 3D Project", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { showTemplatesSheet = true },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.75f)),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Text("Templates", color = ProGold, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Quick Action Cards (2x2 Grid: New Project, My Projects, Templates, Import 3D)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Quick Actions",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HomeQuickActionCard(
                                title = "New Project",
                                subtitle = "Scene, resolution & FPS",
                                icon = Icons.Rounded.AddBox,
                                accentColor = ElectricBlueBright,
                                testTag = "threed_quick_new_project",
                                onClick = { onCreateNewProject(ThreeDStudioSection.NEW_PROJECT, null) },
                                modifier = Modifier.weight(1f),
                            )
                            HomeQuickActionCard(
                                title = "My Projects",
                                subtitle = "${allProjects.size} saved scenes",
                                icon = Icons.Rounded.FolderOpen,
                                accentColor = ElectricCyan,
                                testTag = "threed_quick_my_projects",
                                onClick = { showProjectsDialog = true },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HomeQuickActionCard(
                                title = "Templates",
                                subtitle = "${ThreeDProjectTemplate.entries.size} 3D presets",
                                icon = Icons.Rounded.DashboardCustomize,
                                accentColor = ProGold,
                                testTag = "threed_quick_templates",
                                onClick = { showTemplatesSheet = true },
                                modifier = Modifier.weight(1f),
                            )
                            HomeQuickActionCard(
                                title = "Import 3D",
                                subtitle = ".GLB / .GLTF mesh",
                                icon = Icons.Rounded.FileUpload,
                                accentColor = StatusEmerald,
                                testTag = "threed_quick_import_3d",
                                onClick = onImportThreeDModel,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Horizontal Studio Tools
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Studio Tools",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                            )
                            Text(
                                text = "${studioTools.size} Modules",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                            )
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("threed_home_studio_tools_row"),
                        ) {
                            items(studioTools, key = { it.id }) { section ->
                                StudioToolCard(
                                    section = section,
                                    onClick = { openLatestOrNew(section) },
                                )
                            }
                        }
                    }
                }

                // Recent Project Section
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Recent Project",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        if (allProjects.isNotEmpty()) {
                            TextButton(onClick = { showProjectsDialog = true }) {
                                Text("See All", color = ElectricBlueBright, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                if (recentProjects.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = NavyCard,
                            border = BorderStroke(1.dp, NavyBorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_home_recent_empty"),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(34.dp))
                                Text("Ready to Animate in 3D", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    "Create a new 3D project to build meshes, customize characters, rig skeletons, and export MP4.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                                Button(
                                    onClick = { onCreateNewProject(ThreeDStudioSection.MODELING, null) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = NavyVoid),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text("Create First 3D Scene", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(recentProjects.take(5), key = { it.id }) { project ->
                        RecentThreeDProjectCard(
                            project = project,
                            onOpen = { onOpenProject(project.id, ThreeDStudioSection.MODELING) },
                            onOpenTimeline = { onOpenProject(project.id, ThreeDStudioSection.TIMELINE) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeQuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.38f)),
        modifier = modifier
            .height(92.dp)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                }
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StudioToolCard(
    section: ThreeDStudioSection,
    onClick: () -> Unit,
) {
    val accent = when (section) {
        ThreeDStudioSection.MODELING -> ElectricBlueBright
        ThreeDStudioSection.CHARACTER -> ElectricCyan
        ThreeDStudioSection.RIGGING -> ProGold
        ThreeDStudioSection.TIMELINE -> StatusEmerald
        ThreeDStudioSection.RENDER_EXPORT -> ProGold
        else -> ElectricBlueBright
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorder),
        modifier = Modifier
            .width(138.dp)
            .height(106.dp)
            .testTag("threed_home_tool_${section.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(section.icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(
                    text = section.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = section.subtitle,
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 2,
                    lineHeight = 13.sp,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun RecentThreeDProjectCard(
    project: ProjectEntity,
    onOpen: () -> Unit,
    onOpenTimeline: () -> Unit,
) {
    val dateLabel = remember(project.updatedAtMs) {
        SimpleDateFormat("MMM d · HH:mm", Locale.US).format(Date(project.updatedAtMs))
    }
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(16.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("threed_recent_project_${project.id}"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(listOf(ElectricBlueContainer, NavyDeep)),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = project.title.ifBlank { "3D Animation Scene" },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${project.aspectRatio} · ${project.targetResolution} · ${project.targetFps} FPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                )
                Text(
                    text = "Updated $dateLabel",
                    fontSize = 10.sp,
                    color = TextMuted,
                )
            }
            IconButton(
                onClick = onOpenTimeline,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Rounded.PlayCircleOutline, contentDescription = "Open project timeline", tint = ProGold)
            }
        }
    }
}

@Composable
private fun ThreeDStudioBottomNavBar(
    onHome: () -> Unit,
    onTimeline: () -> Unit,
    onQuickCreate: () -> Unit,
    onExport: () -> Unit,
    onMore: () -> Unit,
) {
    Surface(
        color = NavyDeep,
        border = BorderStroke(1.dp, NavyBorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("threed_home_bottom_nav"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomNavActionItem(
                label = "Home",
                icon = Icons.Rounded.Home,
                selected = true,
                testTag = "threed_bottom_nav_home",
                onClick = onHome,
            )
            BottomNavActionItem(
                label = "Timeline",
                icon = Icons.Rounded.MovieCreation,
                selected = false,
                testTag = "threed_bottom_nav_timeline",
                onClick = onTimeline,
            )
            // Center glowing "+" CTA
            Surface(
                onClick = onQuickCreate,
                shape = CircleShape,
                color = ElectricBlue,
                border = BorderStroke(1.5.dp, ProGold),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("threed_bottom_nav_create"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create New 3D Project",
                        tint = TextPrimary,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            BottomNavActionItem(
                label = "Export",
                icon = Icons.Rounded.Publish,
                selected = false,
                testTag = "threed_bottom_nav_export",
                onClick = onExport,
            )
            BottomNavActionItem(
                label = "More",
                icon = Icons.Rounded.Apps,
                selected = false,
                testTag = "threed_bottom_nav_more",
                onClick = onMore,
            )
        }
    }
}

@Composable
private fun BottomNavActionItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .widthIn(min = 48.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) ElectricCyan else TextSecondary,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) ElectricCyan else TextSecondary,
        )
    }
}
