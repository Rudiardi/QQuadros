package br.com.qquadros.domain.calc

import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.ElementType
import kotlin.math.sqrt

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

        val wireMeters = mutableMapOf<Pair<String, String>, Double>()
        val elementsById = scene.elements.associateBy { it.id }
        scene.wires.forEach { wire ->
            val from = elementsById[wire.fromId] ?: return@forEach
            val to = elementsById[wire.toId] ?: return@forEach
            val a = terminalPoint(from, wire.fromContactIndex)
            val b = terminalPoint(to, wire.toContactIndex)
            val lengthPx = if (wire.bendX != null && wire.bendY != null) {
                distance(a.first, a.second, wire.bendX!!.toDouble(), wire.bendY!!.toDouble()) +
                    distance(wire.bendX!!.toDouble(), wire.bendY!!.toDouble(), b.first, b.second)
            } else distance(a.first, a.second, b.first, b.second)
            val meters = lengthPx / BoardElement.MODULE_PX * 0.0175
            val key = wire.color to wire.section
            wireMeters[key] = (wireMeters[key] ?: 0.0) + meters
        }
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

    private fun terminalPoint(element: BoardElement, contact: Int): Pair<Double, Double> {
        val poles = element.poles.coerceIn(1, 8)
        val pole = (contact / 2).coerceIn(0, poles - 1)
        val x = element.x + (pole + 0.5) * (element.modules * BoardElement.MODULE_PX / poles)
        val y = element.y + if (contact % 2 == 0) 8.0 else 74.0
        return x.toDouble() to y.toDouble()
    }

    private fun distance(x1: Double, y1: Double, x2: Double, y2: Double): Double {
        val dx = x2 - x1
        val dy = y2 - y1
        return sqrt(dx * dx + dy * dy)
    }
}
