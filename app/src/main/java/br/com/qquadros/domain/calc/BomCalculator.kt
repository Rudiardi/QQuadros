package br.com.qquadros.domain.calc

import br.com.qquadros.domain.geometry.WireGeometry
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.ElementType

/** Resultado de um item da lista de materiais. */
data class MaterialLine(val description: String, val quantity: Double, val unit: String, val detail: String = "")

/** Consolida componentes e condutores desenhados no canvas em itens de BOM. */
object BomCalculator {
    fun calculate(scene: BoardScene, report: CalculationReport = ElectricalCalculator.calculate(scene)): List<MaterialLine> {
        val result = mutableListOf<MaterialLine>()
        scene.elements.filter { it.type != ElementType.LOAD }.groupBy {
            Triple(it.kind?.title ?: it.type.name, it.ratedCurrent, it.poles)
        }.forEach { (key, elements) ->
            result += MaterialLine(key.first, elements.size.toDouble(), "un", "${key.second} A • ${key.third}P")
        }
        scene.elements.filter { it.type == ElementType.LOAD }.groupBy {
            it.loadName.ifBlank { it.loadKind.title }
        }.forEach { (name, loads) ->
            result += MaterialLine(name, loads.size.toDouble(), "un", "Equipamento alimentado")
        }

        val elementsById = scene.elements.associateBy { it.id }
        // Condutores desenhados: estimativa de comprimento pela fonte única de geometria.
        val wireMeters = mutableMapOf<Pair<String, String>, Double>()
        scene.wires.forEach { wire ->
            val from = elementsById[wire.fromId] ?: return@forEach
            val to = elementsById[wire.toId] ?: return@forEach
            val meters = WireGeometry.estimateLengthMeters(wire, from, to).toDouble()
            val key = wire.color to wire.section
            wireMeters[key] = (wireMeters[key] ?: 0.0) + meters
        }
        // Condutores informados manualmente no cadastro da carga.
        val calculationsByLoad = report.circuits.associateBy { it.load.id }
        scene.elements.filter { it.type == ElementType.LOAD }.forEach { load ->
            val length = load.cableLengthM ?: 0.0
            if (length > 0.0) {
                val section = calculationsByLoad[load.id]?.finalSectionMm2?.toString()?.replace('.', ',') ?: "2,5"
                val key = "#2875C7" to section
                wireMeters[key] = (wireMeters[key] ?: 0.0) + length
            }
        }
        wireMeters.forEach { (key, meters) ->
            result += MaterialLine("Condutor elétrico", meters, "m", "Cor ${key.first} • ${key.second} mm²")
        }
        return result
    }
}
