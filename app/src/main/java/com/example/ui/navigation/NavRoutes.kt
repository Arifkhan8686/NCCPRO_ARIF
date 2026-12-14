package com.example.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

object NavRoutes {
    const val HOME = "home"
    const val TEMPLATES = "templates"
    const val EXPORTS = "exports"
    const val SETTINGS = "settings"
    const val WORKSPACE = "workspace/{projectId}"
    const val AI_STUDIO = "ai_studio/{toolId}"
    const val EXPORT = "export/{projectId}"
    const val CARTOON_STUDIO = "cartoon_studio/{projectId}"
    const val THREED_STUDIO = "threed_studio/{projectId}"
    const val THREED_STUDIO_HUB = "threed_studio_hub"

    fun workspaceRoute(projectId: Long): String = "workspace/$projectId"
    fun aiStudioRoute(toolId: String = "hub"): String = "ai_studio/$toolId"
    fun exportRoute(projectId: Long): String = "export/$projectId"
    fun cartoonStudioRoute(projectId: Long): String = "cartoon_studio/$projectId"
    fun threeDStudioRoute(projectId: Long): String = "threed_studio/$projectId"
}

enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME(
        route = NavRoutes.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_item_home",
    ),
    TEMPLATES(
        route = NavRoutes.TEMPLATES,
        labelRes = R.string.nav_templates,
        selectedIcon = Icons.Rounded.DashboardCustomize,
        unselectedIcon = Icons.Outlined.DashboardCustomize,
        testTag = "nav_item_templates",
    ),
    EXPORTS(
        route = NavRoutes.EXPORTS,
        labelRes = R.string.nav_exports,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_item_exports",
    ),
    SETTINGS(
        route = NavRoutes.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_item_settings",
    ),
}
