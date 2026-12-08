package br.com.qquadros.ui.templates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.qquadros.data.repo.ProjectRepository
import br.com.qquadros.domain.model.Template
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TemplatesViewModel(
    private val repository: ProjectRepository
) : ViewModel() {

    val templates: StateFlow<List<Template>> =
        repository.observeTemplates()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init { seedBuiltins() }

    private fun seedBuiltins() {
        viewModelScope.launch {
            if (templates.value.none { it.isBuiltin }) {
                BUILTIN_TEMPLATES.forEach { repository.upsertTemplate(it) }
            }
        }
    }

    fun createEmpty(name: String) {
        viewModelScope.launch {
            repository.upsertTemplate(Template(name = name, sceneJson = br.com.qquadros.domain.model.SceneCodec.encode(br.com.qquadros.domain.model.BoardScene())))
        }
    }

    fun delete(id: String) {
        viewModelScope.launch { repository.deleteTemplate(id) }
    }

    companion object {
        val BUILTIN_TEMPLATES = listOf(
            Template(name = "Quadro residencial mono (1N)", description = "Disjuntor geral + DR + DPS + circuitos", category = "Residencial", isBuiltin = true, sceneJson = builtinScene(1)),
            Template(name = "Quadro residencial tri (3N)", description = "Disjuntor geral 3P + DR 4P + DPS 3P + circuitos", category = "Residencial", isBuiltin = true, sceneJson = builtinScene(3)),
            Template(name = "Quadro comercial basico", description = "Geral + DR + DPS + medidor", category = "Comercial", isBuiltin = true, sceneJson = builtinScene(2))
        )

        private fun builtinScene(variant: Int): String {
            val elements = mutableListOf<br.com.qquadros.domain.model.BoardElement>()
            var x = 0f
            elements.add(br.com.qquadros.domain.model.BoardElement(type = br.com.qquadros.domain.model.ElementType.RAIL, x = x, y = 0f, moduleCount = 12))
            x = 0f
            if (variant == 3) {
                elements.add(br.com.qquadros.domain.model.BoardElement(type = br.com.qquadros.domain.model.ElementType.DEVICE, kind = br.com.qquadros.domain.model.DeviceKind.BREAKER_3P, x = x, y = 0f, poles = 3, tripCurve = br.com.qquadros.domain.model.TripCurve.C, ratedCurrent = 63))
                x += 3 * 52f
            } else {
                elements.add(br.com.qquadros.domain.model.BoardElement(type = br.com.qquadros.domain.model.ElementType.DEVICE, kind = br.com.qquadros.domain.model.DeviceKind.BREAKER_1PN, x = x, y = 0f, poles = 2, tripCurve = br.com.qquadros.domain.model.TripCurve.C, ratedCurrent = 40))
                x += 2 * 52f
            }
            elements.add(br.com.qquadros.domain.model.BoardElement(type = br.com.qquadros.domain.model.ElementType.DEVICE, kind = br.com.qquadros.domain.model.DeviceKind.DPS_2P, x = x, y = 0f, poles = 2)); x += 2 * 52f
            elements.add(br.com.qquadros.domain.model.BoardElement(type = br.com.qquadros.domain.model.ElementType.DEVICE, kind = br.com.qquadros.domain.model.DeviceKind.RCD_2P, x = x, y = 0f, poles = 2, ratedCurrent = 40))
            return br.com.qquadros.domain.model.SceneCodec.encode(br.com.qquadros.domain.model.BoardScene(elements = elements))
        }
    }
}
