package br.com.qquadros.ui.specifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.qquadros.QQuadrosApp
import br.com.qquadros.data.local.BomOverrideEntity
import br.com.qquadros.data.repo.ProjectRepository
import br.com.qquadros.domain.bom.BomBuilder
import br.com.qquadros.domain.bom.BomLine
import br.com.qquadros.domain.bom.BomOptions
import br.com.qquadros.domain.calc.CalculationReport
import br.com.qquadros.domain.calc.ElectricalCalculator
import br.com.qquadros.domain.calc.MaterialLine
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.Specification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SpecificationsViewModel(
    private val repository: ProjectRepository,
    private val projectId: String
) : ViewModel() {

    val circuitReport = MutableStateFlow<CalculationReport?>(null)
    val bomLines = MutableStateFlow<List<BomLine>>(emptyList())
    val boardScene = MutableStateFlow(BoardScene())
    val bomOverrides = MutableStateFlow<Map<String, BomOverrideEntity>>(emptyMap())

    init { refreshCircuitData() }

    fun refreshCircuitData() {
        viewModelScope.launch {
            val project = repository.getProject(projectId) ?: return@launch
            val scene = br.com.qquadros.domain.model.SceneCodec.decodeOrNull(project.sceneJson) ?: return@launch
            boardScene.value = scene
            val report = ElectricalCalculator.calculate(scene)
            circuitReport.value = report
            // BOM v2 via BomBuilder com agrupamento detalhado + margem de cabos.
            bomLines.value = BomBuilder.build(scene, report, BomOptions(cableMarginPercent = 10.0))
            // Carrega overrides do Room.
            val overrides = QQuadrosApp.instance.database.bomOverrideDao().getForProject(projectId)
            bomOverrides.value = overrides.associateBy { it.lineKey }
        }
    }

    /** Aplica override a uma linha de BOM. */
    fun setBomOverride(lineKey: String, quantity: Double?, description: String?, notes: String) {
        viewModelScope.launch {
            val override = BomOverrideEntity(
                id = "${projectId}_${lineKey}",
                projectId = projectId,
                lineKey = lineKey,
                overrideQuantity = quantity,
                overrideDescription = description,
                notes = notes
            )
            QQuadrosApp.instance.database.bomOverrideDao().upsert(override)
            bomOverrides.value = bomOverrides.value + (lineKey to override)
        }
    }

    fun clearBomOverride(lineKey: String) {
        viewModelScope.launch {
            QQuadrosApp.instance.database.bomOverrideDao().deleteById("${projectId}_${lineKey}")
            bomOverrides.value = bomOverrides.value - lineKey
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
