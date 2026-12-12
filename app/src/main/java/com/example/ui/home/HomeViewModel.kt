package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.DeviceCapabilities
import com.example.data.local.StudioPreferences
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.AspectRatioPreset
import com.example.data.model.ProjectType
import com.example.data.model.TemplateItem
import com.example.data.repository.ProjectRepository
import com.example.data.repository.TemplateRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val projectRepository: ProjectRepository,
    templateRepository: TemplateRepository,
    preferencesDataStore: UserPreferencesDataStore,
) : ViewModel() {

    private val selectedTabFlow = MutableStateFlow(ProjectTab.RECENT)
    private val searchQueryFlow = MutableStateFlow("")
    private val templates = templateRepository.getTrendingTemplates()
    private val capabilities = DeviceCapabilities.queryExportCapabilities()

    val uiState: StateFlow<HomeUiState> = combine(
        projectRepository.recentProjects,
        projectRepository.draftProjects,
        selectedTabFlow,
        searchQueryFlow,
        preferencesDataStore.preferencesFlow,
    ) { recent, drafts, tab, query, prefs ->
        HomeUiState(
            recentProjects = recent,
            draftProjects = drafts,
            trendingTemplates = templates,
            selectedTab = tab,
            searchQuery = query,
            preferences = prefs,
            deviceCapabilities = capabilities,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState(
            trendingTemplates = templates,
            preferences = StudioPreferences(),
            deviceCapabilities = capabilities,
        ),
    )

    fun selectTab(tab: ProjectTab) {
        selectedTabFlow.value = tab
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun createProject(
        title: String,
        type: ProjectType,
        aspectRatio: AspectRatioPreset,
        fps: Int,
        isDraft: Boolean,
        workflowPreset: String,
        thumbnailResName: String? = null,
        onCreated: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            val defaultResolution = uiState.value.preferences.defaultResolution.id
            val newId = projectRepository.createProject(
                title = title,
                projectType = type,
                aspectRatio = aspectRatio,
                targetFps = fps,
                targetResolution = defaultResolution,
                workflowPreset = workflowPreset,
                thumbnailResName = thumbnailResName,
                isDraft = isDraft,
            )
            onCreated(newId)
        }
    }

    fun createProjectFromTemplate(
        template: TemplateItem,
        onCreated: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            val defaultResolution = uiState.value.preferences.defaultResolution.id
            val newId = projectRepository.createProject(
                title = template.title,
                projectType = ProjectType.VIDEO,
                aspectRatio = template.aspectRatio,
                targetFps = template.targetFps,
                targetResolution = defaultResolution,
                workflowPreset = "Template · ${template.category}",
                thumbnailResName = template.id,
                isDraft = false,
            )
            onCreated(newId)
        }
    }

    fun renameProject(projectId: Long, newTitle: String) {
        viewModelScope.launch {
            projectRepository.renameProject(projectId, newTitle)
        }
    }

    fun duplicateProject(projectId: Long) {
        viewModelScope.launch {
            projectRepository.duplicateProject(projectId)
        }
    }

    fun toggleDraftStatus(projectId: Long, isDraft: Boolean) {
        viewModelScope.launch {
            projectRepository.setDraftStatus(projectId, isDraft)
        }
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            projectRepository.deleteProject(projectId)
        }
    }

    class Factory(
        private val projectRepository: ProjectRepository,
        private val templateRepository: TemplateRepository,
        private val preferencesDataStore: UserPreferencesDataStore,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(projectRepository, templateRepository, preferencesDataStore) as T
        }
    }
}
