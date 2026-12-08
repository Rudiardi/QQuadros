package br.com.qquadros.ui.specifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.qquadros.data.repo.ProjectRepository
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.Specification
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SpecificationsViewModel(
    private val repository: ProjectRepository,
    private val projectId: String
) : ViewModel() {

    val specifications: StateFlow<List<Specification>> =
        repository.observeSpecifications(projectId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    suspend fun load(specId: String): Specification? =
        if (specId == "new") Specification(projectId = projectId, name = "")
        else repository.getSpecification(specId)

    fun save(spec: Specification) {
        viewModelScope.launch { repository.upsertSpecification(spec) }
    }

    fun delete(id: String) {
        viewModelScope.launch { repository.deleteSpecification(id) }
    }

    fun deriveFromScene(): List<Specification> {
        val project = kotlinx.coroutines.runBlocking { repository.getProject(projectId) } ?: return emptyList()
        val scene = br.com.qquadros.domain.model.SceneCodec.decode(project.sceneJson)
        return scene.elements.groupBy { it.kind ?: return@groupBy }.entries.mapIndexed { idx, (kind, list) ->
            Specification(
                projectId = projectId,
                name = kind?.title ?: "Componente",
                quantity = list.size,
                category = kind?.category ?: DeviceCategory.ALL,
                iconName = iconFor(kind?.category)
            )
        }
    }

    private fun iconFor(category: DeviceCategory?): String = when (category) {
        DeviceCategory.BREAKERS -> "ic_breaker"
        DeviceCategory.RESIDUAL -> "ic_rcd"
        DeviceCategory.SURGE -> "ic_spd"
        DeviceCategory.CONTACTORS -> "ic_contactor"
        DeviceCategory.METERS -> "ic_meter"
        DeviceCategory.INDICATORS -> "ic_indicator"
        DeviceCategory.RAILS -> "ic_rail"
        DeviceCategory.BUSBARS -> "ic_busbar"
        else -> "ic_component"
    }
}
