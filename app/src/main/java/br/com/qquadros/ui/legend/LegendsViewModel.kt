package br.com.qquadros.ui.legend

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.qquadros.data.repo.ProjectRepository
import br.com.qquadros.domain.model.Legend
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LegendsViewModel(
    private val repository: ProjectRepository,
    private val projectId: String
) : ViewModel() {

    val legends: StateFlow<List<Legend>> =
        repository.observeLegends(projectId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    suspend fun load(legendId: String): Legend? =
        if (legendId == "new") Legend(projectId = projectId, title = "")
        else repository.getLegend(legendId)

    fun save(legend: Legend) {
        viewModelScope.launch { repository.upsertLegend(legend) }
    }

    fun delete(id: String) {
        viewModelScope.launch { repository.deleteLegend(id) }
    }
}
