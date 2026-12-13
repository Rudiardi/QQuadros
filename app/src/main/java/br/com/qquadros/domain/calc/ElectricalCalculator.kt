package br.com.qquadros.domain.calc

import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.LoadKind
import br.com.qquadros.domain.model.LoadPhase
import br.com.qquadros.domain.model.SupplyType
import kotlin.math.max
import kotlin.math.sqrt

data class TracedCircuit(val protection: BoardElement, val load: BoardElement, val wireIds: List<String> = emptyList(), val source: BoardElement? = null)
data class TraceResult(val circuits: List<TracedCircuit>, val disconnectedLoads: List<BoardElement>)

/** Rastreamento em grafo. A origem é sempre um terminal de saída (índice ímpar)
 * de um disjuntor/RCBO. Dispositivos de proteção intermediários encerram o caminho. */
object CircuitTracer {
    fun trace(scene: BoardScene): TraceResult {
        val elements = scene.elements.associateBy { it.id }
        val loads = scene.elements.filter { it.type == ElementType.LOAD }
        val protectors = scene.elements.filter {
            it.type == ElementType.DEVICE &&
                (it.category == DeviceCategory.BREAKERS || it.category == DeviceCategory.RESIDUAL)
        }
        val found = mutableListOf<TracedCircuit>()
        fun findSource(protector: BoardElement): BoardElement? {
            val queue = ArrayDeque<String>()
            val visited = mutableSetOf(protector.id)
            scene.wires.forEach { wire ->
                when {
                    wire.fromId == protector.id && wire.fromContactIndex % 2 == 0 -> queue.add(wire.toId)
                    wire.toId == protector.id && wire.toContactIndex % 2 == 0 -> queue.add(wire.fromId)
                }
            }
            while (queue.isNotEmpty()) {
                val id = queue.removeFirst()
                if (!visited.add(id)) continue
                val element = elements[id] ?: continue
                if (element.type == ElementType.SOURCE) return element
                if (element.type == ElementType.DEVICE &&
                    (element.category == DeviceCategory.BREAKERS || element.category == DeviceCategory.RESIDUAL)) continue
                scene.wires.filter { it.fromId == id || it.toId == id }.forEach { wire ->
                    val next = if (wire.fromId == id) wire.toId else wire.fromId
                    if (next !in visited) queue.add(next)
                }
            }
            return null
        }
        val protectedIds = mutableSetOf<String>()
        protectors.forEach { protector ->
            val queue = ArrayDeque<Pair<String, List<String>>>()
            val visited = mutableSetOf(protector.id)
            scene.wires.forEach { wire ->
                when {
                    wire.fromId == protector.id && wire.fromContactIndex % 2 == 1 -> queue.add(wire.toId to listOf(wire.id))
                    wire.toId == protector.id && wire.toContactIndex % 2 == 1 -> queue.add(wire.fromId to listOf(wire.id))
                }
            }
            while (queue.isNotEmpty()) {
                val (id, pathWires) = queue.removeFirst()
                if (!visited.add(id)) continue
                val element = elements[id] ?: continue
                if (element.type == ElementType.LOAD) {
                    found += TracedCircuit(protector, element, pathWires, findSource(protector))
                    protectedIds += element.id
                    continue
                }
                if (element.type == ElementType.SOURCE) continue
                val isOtherProtection = element.type == ElementType.DEVICE &&
                    (element.category == DeviceCategory.BREAKERS || element.category == DeviceCategory.RESIDUAL)
                if (isOtherProtection) continue
                scene.wires.filter { it.fromId == id || it.toId == id }.forEach { wire ->
                    val next = if (wire.fromId == id) wire.toId else wire.fromId
                    if (next !in visited && next != protector.id) queue.add(next to (pathWires + wire.id))
                }
            }
        }
        return TraceResult(found.distinctBy { it.protection.id to it.load.id }, loads.filter { it.id !in protectedIds })
    }
}

data class PhaseBalance(
    val l1W: Double, val l2W: Double, val l3W: Double,
    val imbalancePercent: Double, val warning: Boolean
)
data class CircuitCalculation(
    val number: Int,
    val protection: BoardElement,
    val load: BoardElement,
    val wireIds: List<String>,
    val powerW: Int,
    val designCurrentA: Double,
    val ampacitySectionMm2: Double,
    val ampacityIzA: Double,
    val voltageDropSectionMm2: Double?,
    val voltageDropPercent: Double?,
    val finalSectionMm2: Double,
    val suggestedBreakerA: Int?,
    val isThreePhase: Boolean,
    val referenceLimitExceeded: Boolean = false,
    val voltageDropNotEvaluated: Boolean = false
)
data class CalculationReport(
    val circuits: List<CircuitCalculation>,
    val disconnectedLoads: List<BoardElement>,
    val phaseBalance: PhaseBalance?
)

/**
 * Pré-dimensionamento simplificado. Ampacidades aproximadas para cobre, PVC 70 °C,
 * método B1, 30 °C, sem agrupamento nem fatores adicionais.
 *
 * IMPORTANTE: esta tabela não é uma transcrição integral das tabelas normativas e
 * não representa todas as condições de instalação. O resultado não é uma verificação
 * de conformidade com a ABNT NBR 5410. Fatores de correção, método real, isolação,
 * número de condutores carregados, harmônicas, proteção contra curto-circuito,
 * energia passante, seccionamento automático e demais requisitos não são avaliados.
 */
object ElectricalCalculator {
    data class Ampacity(val sectionMm2: Double, val currentA: Double)
    // Referência indicativa cobre/PVC/B1/30 °C/sem agrupamento. Não usar como tabela normativa.
    val ampacityTable = listOf(
        Ampacity(1.5, 15.5), Ampacity(2.5, 21.0),
        Ampacity(4.0, 28.0), Ampacity(6.0, 36.0), Ampacity(10.0, 50.0),
        Ampacity(16.0, 68.0), Ampacity(25.0, 89.0)
    )
    private val breakerRatings = listOf(6, 10, 16, 20, 25, 32, 40, 50, 63, 70, 80, 100, 125)
    private const val COPPER_RESISTIVITY = 0.0178
    private const val MAX_DROP_PERCENT = 4.0

    fun calculate(scene: BoardScene): CalculationReport {
        val traced = CircuitTracer.trace(scene)
        val circuits = traced.circuits.mapIndexedNotNull { i, c ->
            calculateCircuit(i + 1, c.protection, c.load, scene, c.source)?.copy(wireIds = c.wireIds)
        }
        val hasThreePhaseSource = scene.elements.any {
            it.type == ElementType.SOURCE && it.sourceSupplyType == SupplyType.THREE_PHASE
        }
        val balance = if (scene.supplyType == SupplyType.THREE_PHASE || hasThreePhaseSource) {
            calculatePhaseBalance(scene.elements.filter { it.type == ElementType.LOAD })
        } else null
        return CalculationReport(circuits, traced.disconnectedLoads, balance)
    }

    fun calculateCircuit(number: Int, protection: BoardElement, load: BoardElement, scene: BoardScene, source: BoardElement? = null): CircuitCalculation? {
        val power = load.loadPowerW?.takeIf { it > 0 } ?: return null
        val cosPhi = load.cosPhi.coerceIn(0.1f, 1f).toDouble()
        val demand = load.demandFactor.coerceIn(0f, 1.5f).toDouble()
        val supplyType = source?.sourceSupplyType ?: scene.supplyType
        val threePhase = supplyType == SupplyType.THREE_PHASE && load.loadPhases >= 3
        val nominalVoltage = (source?.sourceVoltage ?: scene.voltage).coerceAtLeast(1).toDouble()
        // Em alimentação trifásica, a tensão armazenada na fonte é fase-fase;
        // cargas monofásicas usam a tensão fase-neutro (Vff/√3).
        val voltage = if (supplyType == SupplyType.THREE_PHASE && !threePhase) nominalVoltage / sqrt(3.0) else nominalVoltage
        val divisor = if (threePhase) sqrt(3.0) * voltage * cosPhi else voltage * cosPhi
        val current = power * demand / divisor

        val referenceExceeded = current > ampacityTable.last().currentA
        val ampacityReference = ampacityTable.firstOrNull { it.currentA >= current } ?: ampacityTable.last()
        // Seção mínima de referência para circuitos fixos em cobre: iluminação 1,5 mm²;
        // demais usos de força/tomadas 2,5 mm². A classificação final depende da aplicação real.
        val minimumSection = if (load.loadKind == LoadKind.LIGHTING) 1.5 else 2.5
        val ampacitySection = max(ampacityReference.sectionMm2, minimumSection)
        val ampacityIz = ampacityTable.firstOrNull { it.sectionMm2 == ampacitySection }?.currentA
            ?: ampacityReference.currentA

        val length = load.cableLengthM
        val drop = if (length != null && length > 0.0) {
            ampacityTable.firstNotNullOfOrNull { section ->
                if (section.sectionMm2 < minimumSection) return@firstNotNullOfOrNull null
                val factor = if (threePhase) sqrt(3.0) else 2.0
                val percent = factor * COPPER_RESISTIVITY * length * current * cosPhi /
                    (section.sectionMm2 * voltage) * 100.0
                if (percent <= MAX_DROP_PERCENT) section to percent else null
            }
        } else null
        val dropNotEvaluated = length == null || length <= 0.0 || drop == null
        val finalSection = max(ampacitySection, drop?.first?.sectionMm2 ?: ampacitySection)
        val finalIz = ampacityTable.firstOrNull { it.sectionMm2 == finalSection }?.currentA ?: ampacityIz
        // Não emitir recomendação quando a corrente ultrapassa o limite da tabela de referência.
        val suggested = if (referenceExceeded) null else breakerRatings.firstOrNull { it + 1e-9 >= current && it <= finalIz }

        return CircuitCalculation(
            number, protection, load, emptyList(), power, current, ampacitySection, ampacityIz,
            drop?.first?.sectionMm2, drop?.second, finalSection, suggested, threePhase,
            referenceLimitExceeded = referenceExceeded,
            voltageDropNotEvaluated = dropNotEvaluated
        )
    }

    fun suggestedBreaker(currentA: Double, sectionMm2: Double): Int? {
        val iz = ampacityTable.firstOrNull { it.sectionMm2 == sectionMm2 }?.currentA ?: return null
        return breakerRatings.firstOrNull { it + 1e-9 >= currentA && it <= iz }
    }

    fun calculatePhaseBalance(loads: List<BoardElement>): PhaseBalance {
        val phases = mutableMapOf(LoadPhase.L1 to 0.0, LoadPhase.L2 to 0.0, LoadPhase.L3 to 0.0)
        loads.forEach { load ->
            val watts = (load.loadPowerW ?: 0).coerceAtLeast(0).toDouble() * load.demandFactor.coerceAtLeast(0f).toDouble()
            if (load.loadPhases >= 3) {
                val share = watts / 3.0
                LoadPhase.entries.filter { it != LoadPhase.AUTO }.forEach { phase ->
                    phases[phase] = phases.getValue(phase) + share
                }
            } else {
                val phase = when (load.phase) {
                    LoadPhase.L1 -> LoadPhase.L1
                    LoadPhase.L2 -> LoadPhase.L2
                    LoadPhase.L3 -> LoadPhase.L3
                    LoadPhase.AUTO -> phases.minByOrNull { it.value }?.key ?: LoadPhase.L1
                }
                phases[phase] = phases.getValue(phase) + watts
            }
        }
        val values = phases.values
        val average = values.average()
        val imbalance = if (average <= 0.0) 0.0 else (values.maxOrNull()!! - values.minOrNull()!!) / average * 100.0
        return PhaseBalance(phases.getValue(LoadPhase.L1), phases.getValue(LoadPhase.L2), phases.getValue(LoadPhase.L3), imbalance, imbalance > 20.0)
    }
}
