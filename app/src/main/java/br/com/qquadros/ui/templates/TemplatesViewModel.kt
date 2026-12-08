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

    init {
        seedBuiltins()
    }

    private fun seedBuiltins() {
        viewModelScope.launch {
            val existing = templates.value
            if (existing.none { it.isBuiltin }) {
                BUILTIN_TEMPLATES.forEach { repository.upsertTemplate(it) }
            }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch { repository.deleteTemplate(id) }
    }

    companion object {
        val BUILTIN_TEMPLATES = listOf(
            Template(
                name = "Quadro residencial mono (1N)",
                description = "Disjuntor geral + DR + DPS + 6 circuitos",
                category = "Residencial",
                isBuiltin = true,
                sceneJson = builtinScene(1)
            ),
            Template(
                name = "Quadro residencial tri (3N)",
                description = "Disjuntor geral 3P + DR 4P + DPS 3P + 8 circuitos",
                category = "Residencial",
                isBuiltin = true,
                sceneJson = builtinScene(3)
            ),
            Template(
                name = "Quadro comercial basico",
                description = "Geral + DR + DPS + contatores + medidor",
                category = "Comercial",
                isBuiltin = true,
                sceneJson = builtinScene(2)
            )
        )

        private fun builtinScene(variant: Int): String {
            val elements = mutableListOf<br.com.qquadros.domain.model.BoardElement>()
            var x = 0f; val y0 = 0f
            elements.add(br.com.qquadros.domain.model.BoardElement(
                type = br.com.qquadros.domain.model.ElementType.RAIL, x = x, y = y0, moduleCount = 12
            ))
            x = 0f
            if (variant == 3) {
                elements.add(br.com.qquadros.domain.model.BoardElement(
                    type = br.com.qquadros.domain.model.ElementType.DEVICE, kind = br.com.qquadros.domain.model.DeviceKind.BREAKER_3P,
                    x = x, y = y0, poles = 3, tripCurve = br.com.qquadros.domain.model.TripCurve.C, ratedCurrent = 63
                )); x += 3 * 52f
            } else {
                elements.add(br.com.qquadros.domain.model.BoardElement(
                    type = br.com.qquadros.domain.model.ElementType.DEVICE, kind = br.com.qquadros.domain.model.DeviceKind.BREAKER_1PN,
                    x = x, y = y0, poles = 2, tripCurve = br.com.qquadros.domain.model.TripCurve.C, ratedCurrent = 40
                )); x += 2 * 52f
            }
            elements.add(br.com.qquadros.domain.model.BoardElement(
                type = br.com.qquadros.domain.model.ElementType.DEVICE, kind = br.com.qquadros.domain.model.DeviceKind.DPS_2P,
                x = x, y = y0, poles = 2
            )); x += 2 * 52f
            elements.add(br.com.qquadros.domain.model.BoardElement(
                type = br.com.qquadros.domain.model.ElementType.DEVICE, kind = br.com.qquadros.domain.model.DeviceKind.RCD_2P,
                x = x, y = y0, poles = 2, ratedCurrent = 40
            )); x += 2 * 52f
            val scene = br.com.qquadros.domain.model.BoardScene(elements = elements)
            return br.com.qquadros.domain.model.SceneCodec.encode(scene)
        }
    }
}
