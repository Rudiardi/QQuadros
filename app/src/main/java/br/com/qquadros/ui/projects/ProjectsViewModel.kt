package br.com.qquadros.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.qquadros.data.repo.ProjectRepository
import br.com.qquadros.domain.model.Project
import br.com.qquadros.domain.model.Template
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProjectsViewModel(
    private val repository: ProjectRepository
) : ViewModel() {

    private val _search = MutableStateFlow("")
    val search: StateFlow<String> = _search.asStateFlow()

    val projects: StateFlow<List<Project>> = combine(repository.observeProjects(), _search) { list, query ->
        if (query.isBlank()) list else list.filter { it.name.contains(query, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearch(value: String) { _search.value = value }

    fun createProject(name: String, onCreated: (Project) -> Unit = {}) {
        viewModelScope.launch {
            val project = repository.createProject(name)
            onCreated(project)
        }
    }

    fun createFromTemplate(name: String, templateId: String, onCreated: (Project) -> Unit = {}) {
        viewModelScope.launch {
            val template = repository.getTemplate(templateId)
            val project = repository.createProject(name, template)
            onCreated(project)
        }
    }

    fun rename(id: String, name: String) {
        viewModelScope.launch { repository.renameProject(id, name) }
    }

    fun duplicate(id: String) {
        viewModelScope.launch { repository.duplicateProject(id) }
    }

    fun delete(id: String) {
        viewModelScope.launch { repository.deleteProject(id) }
    }

    fun togglePin(id: String) {
        viewModelScope.launch { repository.togglePinned(id) }
    }

    fun saveAsTemplate(projectId: String, name: String, category: String) {
        viewModelScope.launch {
            val project = repository.getProject(projectId) ?: return@launch
            val template = Template(
                name = name,
                description = "Template criado do projeto ${project.name}",
                sceneJson = project.sceneJson,
                category = category
            )
            repository.upsertTemplate(template)
        }
    }
}
