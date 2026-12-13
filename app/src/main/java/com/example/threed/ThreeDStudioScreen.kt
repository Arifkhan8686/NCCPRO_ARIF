package com.example.threed

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.data.repository.ProjectRepository

/**
 * Backward-compatible entry point delegating to [Cartoon3DStudioScreen] (Phase 15 modular architecture).
 */
@Composable
fun ThreeDStudioScreen(
    projectId: Long,
    projectRepository: ProjectRepository,
    onNavigateBack: () -> Unit,
    onOpenWorkspace: (Long) -> Unit,
    onOpenExport: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Cartoon3DStudioScreen(
        projectId = projectId,
        projectRepository = projectRepository,
        onNavigateBack = onNavigateBack,
        onOpenWorkspace = onOpenWorkspace,
        onOpenExport = onOpenExport,
        modifier = modifier,
    )
}
