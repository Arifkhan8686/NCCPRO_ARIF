package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.NccProApplication
import com.example.cartoon.cartoonStudioDestination
import com.example.ui.exports.ExportHistoryScreen
import com.example.ui.exports.ExportHistoryViewModel
import com.example.ui.exports.ExportScreen
import com.example.ui.exports.ExportViewModel
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel
import com.example.ui.templates.TemplatesScreen
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.cartoon.CartoonStudioScreen
import com.example.ui.ai.AiStudioViewModel
import com.example.ui.ai.AiToolsHubScreen
import com.example.ui.workspace.ProjectWorkspaceScreen
import com.example.ui.workspace.ProjectWorkspaceViewModel

@Composable
fun NccProAppShell() {
    val app = LocalContext.current.applicationContext as NccProApplication
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showPrimaryNavigation = TopLevelDestination.entries.any { it.route == currentRoute }

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(
            projectRepository = app.projectRepository,
            templateRepository = app.templateRepository,
            preferencesDataStore = app.preferencesDataStore,
        )
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyVoid),
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = NavyVoid,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showPrimaryNavigation && !useNavRail) {
                    NavigationBar(
                        containerColor = NavyDeep,
                        tonalElevation = 0.dp,
                    ) {
                        TopLevelDestination.entries.forEach { destination ->
                            val selected = currentRoute == destination.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(destination.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = stringResource(id = destination.labelRes),
                                    )
                                },
                                label = { Text(stringResource(id = destination.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricBlueBright,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = ElectricBlueContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                                modifier = Modifier.testTag(destination.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showPrimaryNavigation && useNavRail) {
                    NavigationRail(
                        containerColor = NavyDeep,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        TopLevelDestination.entries.forEach { destination ->
                            val selected = currentRoute == destination.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(destination.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = stringResource(id = destination.labelRes),
                                    )
                                },
                                label = { Text(stringResource(id = destination.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricBlueBright,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = ElectricBlueContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                                modifier = Modifier.testTag(destination.testTag),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = NavRoutes.HOME,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(NavRoutes.HOME) {
                        HomeScreen(
                            viewModel = homeViewModel,
                            onNavigateToTemplates = { navigateToTopLevel(NavRoutes.TEMPLATES) },
                            onNavigateToExports = { navigateToTopLevel(NavRoutes.EXPORTS) },
                            onNavigateToSettings = { navigateToTopLevel(NavRoutes.SETTINGS) },
                            onOpenProject = { projectId ->
                                navController.navigate(NavRoutes.workspaceRoute(projectId))
                            },
                            onOpenAiStudio = { toolId ->
                                navController.navigate(NavRoutes.aiStudioRoute(toolId))
                            },
                            onLaunchCartoonStudio = {
                                homeViewModel.createProject(
                                    title = "Cartoon Story",
                                    type = com.example.data.model.ProjectType.VIDEO,
                                    aspectRatio = com.example.data.model.AspectRatioPreset.RATIO_9_16,
                                    fps = 30,
                                    isDraft = false,
                                    workflowPreset = "Cartoon Studio",
                                    onCreated = { newProjectId ->
                                        navController.navigate(NavRoutes.cartoonStudioRoute(newProjectId))
                                    },
                                )
                            },
                            onLaunchThreeDStudio = {
                                homeViewModel.createProject(
                                    title = "3D Animation Scene",
                                    type = com.example.data.model.ProjectType.VIDEO,
                                    aspectRatio = com.example.data.model.AspectRatioPreset.RATIO_9_16,
                                    fps = 30,
                                    isDraft = false,
                                    workflowPreset = "3D Studio",
                                    onCreated = { newProjectId ->
                                        navController.navigate(NavRoutes.threeDStudioRoute(newProjectId))
                                    },
                                )
                            },
                        )
                    }

                    composable(NavRoutes.TEMPLATES) {
                        TemplatesScreen(
                            templateRepository = app.templateRepository,
                            onUseTemplate = { template ->
                                homeViewModel.createProjectFromTemplate(template) { projectId ->
                                    navController.navigate(NavRoutes.workspaceRoute(projectId))
                                }
                            },
                        )
                    }

                    composable(NavRoutes.EXPORTS) {
                        val exportViewModel: ExportHistoryViewModel = viewModel(
                            factory = ExportHistoryViewModel.Factory(
                                projectRepository = app.projectRepository,
                                exportManager = app.exportManager,
                            )
                        )
                        ExportHistoryScreen(viewModel = exportViewModel)
                    }

                    composable(NavRoutes.SETTINGS) {
                        val settingsViewModel: SettingsViewModel = viewModel(
                            factory = SettingsViewModel.Factory(
                                preferencesDataStore = app.preferencesDataStore,
                                appContext = app.applicationContext,
                            )
                        )
                        SettingsScreen(viewModel = settingsViewModel)
                    }

                    composable(
                        route = NavRoutes.AI_STUDIO,
                        arguments = listOf(navArgument("toolId") { type = NavType.StringType }),
                    ) { entry ->
                        val toolId = entry.arguments?.getString("toolId")
                        val aiViewModel: AiStudioViewModel = viewModel(
                            factory = AiStudioViewModel.Factory(
                                appContext = app.applicationContext,
                                geminiService = app.geminiStudioService,
                                projectRepository = app.projectRepository,
                                mediaImportManager = app.mediaImportManager,
                            ),
                        )
                        AiToolsHubScreen(
                            viewModel = aiViewModel,
                            initialToolId = toolId,
                            onNavigateBack = { navController.popBackStack() },
                            onOpenProject = { projectId ->
                                navController.navigate(NavRoutes.workspaceRoute(projectId))
                            },
                        )
                    }

                    composable(
                        route = NavRoutes.WORKSPACE,
                        arguments = listOf(navArgument("projectId") { type = NavType.LongType }),
                    ) { entry ->
                        val projectId = entry.arguments?.getLong("projectId") ?: return@composable
                        val workspaceViewModel: ProjectWorkspaceViewModel = viewModel(
                            key = "workspace_$projectId",
                            factory = ProjectWorkspaceViewModel.Factory(
                                appContext = app.applicationContext,
                                projectId = projectId,
                                projectRepository = app.projectRepository,
                                mediaImportManager = app.mediaImportManager,
                            ),
                        )
                        ProjectWorkspaceScreen(
                            viewModel = workspaceViewModel,
                            onNavigateBack = { navController.popBackStack() },
                            onOpenProject = { newId ->
                                navController.navigate(NavRoutes.workspaceRoute(newId))
                            },
                            onOpenExport = { exportProjectId ->
                                navController.navigate(NavRoutes.exportRoute(exportProjectId))
                            },
                            onOpenCartoonStudio = { cartoonProjectId ->
                                navController.navigate(NavRoutes.cartoonStudioRoute(cartoonProjectId))
                            },
                            onOpenThreeDStudio = { threeDProjectId ->
                                navController.navigate(NavRoutes.threeDStudioRoute(threeDProjectId))
                            },
                        )
                    }

                    cartoonStudioDestination(
                        navController = navController,
                        projectRepository = app.projectRepository,
                        mediaImportManager = app.mediaImportManager,
                    )

                    composable(
                        route = NavRoutes.THREED_STUDIO,
                        arguments = listOf(navArgument("projectId") { type = NavType.LongType }),
                    ) { entry ->
                        val projectId = entry.arguments?.getLong("projectId") ?: return@composable
                        com.example.threed.ThreeDStudioScreen(
                            projectId = projectId,
                            projectRepository = app.projectRepository,
                            onNavigateBack = { navController.popBackStack() },
                            onOpenWorkspace = { targetId ->
                                navController.navigate(NavRoutes.workspaceRoute(targetId)) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenExport = { exportProjectId ->
                                navController.navigate(NavRoutes.exportRoute(exportProjectId))
                            },
                        )
                    }

                    composable(
                        route = NavRoutes.EXPORT,
                        arguments = listOf(navArgument("projectId") { type = NavType.LongType }),
                    ) { entry ->
                        val projectId = entry.arguments?.getLong("projectId") ?: return@composable
                        val exportViewModel: ExportViewModel = viewModel(
                            key = "export_$projectId",
                            factory = ExportViewModel.Factory(
                                appContext = app.applicationContext,
                                projectId = projectId,
                                projectRepository = app.projectRepository,
                                preferencesDataStore = app.preferencesDataStore,
                                exportManager = app.exportManager,
                            ),
                        )
                        ExportScreen(
                            viewModel = exportViewModel,
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToExportHistory = { navigateToTopLevel(NavRoutes.EXPORTS) },
                        )
                    }
                }
            }
        }
    }
}
