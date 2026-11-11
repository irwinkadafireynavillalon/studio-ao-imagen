package com.studioao.imagen.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studioao.imagen.data.repository.ProjectRepository
import com.studioao.imagen.domain.model.CanvasProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProjectsUiState(
    val projects: List<CanvasProject> = emptyList(),
    val searchQuery: String = "",
    val filteredProjects: List<CanvasProject> = emptyList()
)

class ProjectsViewModel(
    private val projectRepository: ProjectRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectsUiState())
    val uiState: StateFlow<ProjectsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            projectRepository.getAllProjects().collect { list ->
                _uiState.value = _uiState.value.copy(
                    projects = list,
                    filteredProjects = filterList(list, _uiState.value.searchQuery)
                )
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.value = _uiState.value.copy(
            searchQuery = query,
            filteredProjects = filterList(_uiState.value.projects, query)
        )
    }

    private fun filterList(list: List<CanvasProject>, query: String): List<CanvasProject> {
        if (query.isBlank()) return list
        return list.filter { it.name.contains(query, ignoreCase = true) }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            projectRepository.deleteProject(projectId)
        }
    }
}
