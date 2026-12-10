package br.com.qquadros.ui.specifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.qquadros.data.repo.ProjectRepository
import br.com.qquadros.domain.calc.BomCalculator
import br.com.qquadros.domain.calc.CalculationReport
import br.com.qquadros.domain.calc.ElectricalCalculator
import br.com.qquadros.domain.calc.MaterialLine
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.Specification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SpecificationsViewModel(
    private val repository: ProjectRepository,
    private val projectId: String
) : ViewModel() {

    val circuitReport = MutableStateFlow<CalculationReport?>(null)
    val bomLines = MutableStateFlow<List<MaterialLine>>(emptyList())
    val boardScene = MutableStateFlow(BoardScene())

    init { refreshCircuitData() }

    fun refreshCircuitData() {
        viewModelScope.launch {
            val project = repository.getProject(projectId) ?: return@launch
            val scene = br.com.qquadros.domain.model.SceneCodec.decodeOrNull(project.sceneJson) ?: return@launch
            boardScene.value = scene
            val report = ElectricalCalculator.calculate(scene)
            circuitReport.value = report
            bomLines.value = BomCalculator.calculate(scene, report)
        }
    }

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

    suspend fun deriveFromScene(): List<Specification> {
        val project = repository.getProject(projectId) ?: return emptyList()
        val scene = br.com.qquadros.domain.model.SceneCodec.decode(project.sceneJson)
        return scene.elements.groupBy { it.kind ?: it.category }.map { (key, list) ->
            val category = (key as? DeviceCategory) ?: (key as? br.com.qquadros.domain.model.DeviceKind)?.category ?: DeviceCategory.ALL
            val title = (key as? br.com.qquadros.domain.model.DeviceKind)?.title ?: "Componente"
            Specification(
                projectId = projectId,
                name = title,
                quantity = list.size,
                category = category,
                iconName = iconFor(category)
            )
        }
    }

    fun deriveAndSave() {
        viewModelScope.launch {
            deriveFromScene().forEach { repository.upsertSpecification(it) }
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
