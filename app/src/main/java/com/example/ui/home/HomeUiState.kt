package com.example.ui.home

import com.example.core.DeviceExportCapabilities
import com.example.data.local.ProjectEntity
import com.example.data.local.StudioPreferences
import com.example.data.model.TemplateItem

enum class ProjectTab {
    RECENT,
    DRAFTS,
}

data class HomeUiState(
    val recentProjects: List<ProjectEntity> = emptyList(),
    val draftProjects: List<ProjectEntity> = emptyList(),
    val trendingTemplates: List<TemplateItem> = emptyList(),
    val selectedTab: ProjectTab = ProjectTab.RECENT,
    val searchQuery: String = "",
    val preferences: StudioPreferences = StudioPreferences(),
    val deviceCapabilities: DeviceExportCapabilities = DeviceExportCapabilities(
        supportedResolutions = emptyList(),
        supportedFrameRates = listOf(30),
        primaryEncoderName = "",
    ),
) {
    val displayedProjects: List<ProjectEntity>
        get() {
            val baseList = when (selectedTab) {
                ProjectTab.RECENT -> recentProjects
                ProjectTab.DRAFTS -> draftProjects
            }
            if (searchQuery.isBlank()) return baseList
            val q = searchQuery.trim().lowercase()
            return baseList.filter { project ->
                project.title.lowercase().contains(q) ||
                    project.workflowPreset.lowercase().contains(q) ||
                    project.aspectRatio.lowercase().contains(q)
            }
        }
}
