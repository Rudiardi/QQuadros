package br.com.qquadros.domain.calc

import br.com.qquadros.domain.model.CalculationResult
import br.com.qquadros.domain.model.CalculationWarning
import br.com.qquadros.domain.model.Circuit
import br.com.qquadros.domain.model.CircuitCalculationResult
import br.com.qquadros.domain.model.CircuitPhase
import br.com.qquadros.domain.model.CircuitPowerUnit
import br.com.qquadros.domain.model.ConductorMaterial
import br.com.qquadros.domain.model.VoltageConfiguration
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Motor determinístico de pré-dimensionamento.
 *
 * Referências metodológicas: ABNT NBR 5410 e IEC 60364-5-52. A tabela abaixo é uma
 * referência didática simplificada inspirada em capacidades típicas para cobre/PVC,
 * método B1, 2 condutores carregados, ambiente de 30 °C, sem agrupamento.
 * Ela NÃO reproduz uma tabela normativa completa e não pode ser usada como verificação
 * de conformidade. Método de instalação, isolação, temperatura, agrupamento, harmônicas,
 * queda admissível do circuito terminal/alimentador e seção mínima devem ser verificados
 * no projeto real.
 *
 * A resistência usa resistividade aproximada do cobre a 70 °C. Reatância linear é
 * aproximada para cabo de baixa tensão. Para alumínio aplica-se fator de resistividade
 * aproximado; a tabela de ampacidade continua conservadora/aproximada.
 */
object CircuitCalculationEngine {
    private const val COPPER_RESISTIVITY_70 = 0.0206 // ohm.mm²/m
    private const val ALUMINUM_RESISTIVITY_70 = 0.0330 // ohm.mm²/m
    private const val REACTANCE_OHM_PER_M = 0.00008
    private const val DEFAULT_MAX_VOLTAGE_DROP_PERCENT = 4.0
    private const val SQRT_THREE = 1.7320508075688772

    data class AmpacityReference(val sectionMm2: Double, val currentA: Double)

    // Valores aproximados de referência, cobre/PVC, condições declaradas no KDoc.
    val copperAmpacityReference = listOf(
        AmpacityReference(1.5, 15.5),
        AmpacityReference(2.5, 21.0),
        AmpacityReference(4.0, 28.0),
        AmpacityReference(6.0, 36.0),
        AmpacityReference(10.0, 50.0),
        AmpacityReference(16.0, 68.0),
        AmpacityReference(25.0, 89.0),
        AmpacityReference(35.0, 110.0),
        AmpacityReference(50.0, 134.0),
        AmpacityReference(70.0, 171.0),
        AmpacityReference(95.0, 207.0)
    )

    fun calculate(
        circuits: List<Circuit>,
        voltage: VoltageConfiguration = VoltageConfiguration(),
        maxVoltageDropPercent: Double = DEFAULT_MAX_VOLTAGE_DROP_PERCENT
    ): CalculationResult {
        require(voltage.phaseVoltageV > 0.0 && voltage.lineVoltageV > 0.0) {
            "As tensões devem ser maiores que zero."
        }
        require(maxVoltageDropPercent > 0.0) { "O limite de queda deve ser maior que zero." }

        val results = circuits.map { calculateCircuit(it, voltage, maxVoltageDropPercent) }
        val phaseCurrents = mutableMapOf(
            CircuitPhase.MONOPHASE_R to 0.0,
            CircuitPhase.MONOPHASE_S to 0.0,
            CircuitPhase.MONOPHASE_T to 0.0
        )
        results.forEachIndexed { index, result ->
            when (circuits[index].phase) {
                CircuitPhase.MONOPHASE_R -> phaseCurrents[CircuitPhase.MONOPHASE_R] =
                    phaseCurrents.getValue(CircuitPhase.MONOPHASE_R) + result.designCurrentA
                CircuitPhase.MONOPHASE_S -> phaseCurrents[CircuitPhase.MONOPHASE_S] =
                    phaseCurrents.getValue(CircuitPhase.MONOPHASE_S) + result.designCurrentA
                CircuitPhase.MONOPHASE_T -> phaseCurrents[CircuitPhase.MONOPHASE_T] =
                    phaseCurrents.getValue(CircuitPhase.MONOPHASE_T) + result.designCurrentA
                CircuitPhase.THREE_PHASE -> {
                    // Carga trifásica equilibrada: mesma corrente em R, S e T.
                    CircuitPhase.entries.filter { it != CircuitPhase.THREE_PHASE }.forEach { phase ->
                        phaseCurrents[phase] = phaseCurrents.getValue(phase) + result.designCurrentA
                    }
                }
            }
        }

        val r = phaseCurrents.getValue(CircuitPhase.MONOPHASE_R)
        val s = phaseCurrents.getValue(CircuitPhase.MONOPHASE_S)
        val t = phaseCurrents.getValue(CircuitPhase.MONOPHASE_T)
        val averageCurrent = (r + s + t) / 3.0
        val imbalance = if (averageCurrent <= 0.0) 0.0 else {
            maxOf(kotlin.math.abs(r - averageCurrent), kotlin.math.abs(s - averageCurrent),
                kotlin.math.abs(t - averageCurrent)) / averageCurrent * 100.0
        }

        return CalculationResult(
            circuits = results,
            totalInstalledPowerW = circuits.sumOf { activePowerW(it, applyDemand = false) },
            totalDemandPowerW = circuits.sumOf { activePowerW(it, applyDemand = true) },
            currentR_A = r,
            currentS_A = s,
            currentT_A = t,
            totalPhaseCurrentA = r + s + t,
            phaseImbalancePercent = imbalance,
            voltageConfiguration = voltage
        )
    }

    fun calculateCircuit(
        circuit: Circuit,
        voltage: VoltageConfiguration = VoltageConfiguration(),
        maxVoltageDropPercent: Double = DEFAULT_MAX_VOLTAGE_DROP_PERCENT
    ): CircuitCalculationResult {
        require(circuit.power > 0.0) { "A potência deve ser maior que zero." }
        require(circuit.demandFactor in 0.0..1.0) { "O fator de demanda deve estar entre 0 e 1." }
        require(circuit.powerFactor in 0.1..1.0) { "O fator de potência deve estar entre 0,1 e 1." }
        require(circuit.cableLengthM >= 0.0) { "O comprimento do cabo não pode ser negativo." }

        val isThreePhase = circuit.phase == CircuitPhase.THREE_PHASE
        val nominalVoltage = if (isThreePhase) voltage.lineVoltageV else voltage.phaseVoltageV
        val effectivePowerW = activePowerW(circuit, applyDemand = true)
        val apparentPowerVA = when (circuit.powerUnit) {
            CircuitPowerUnit.WATT -> effectivePowerW / circuit.powerFactor
            CircuitPowerUnit.VOLT_AMPERE -> circuit.power * circuit.demandFactor
        }

        // Monofásico: I = S/V. Trifásico equilibrado: I = S/(√3 × Vlinha).
        val designCurrent = if (isThreePhase) {
            apparentPowerVA / (SQRT_THREE * nominalVoltage)
        } else {
            apparentPowerVA / nominalVoltage
        }

        val ampacity = ampacityFor(circuit.conductorMaterial)
        val ampacitySection = ampacity.firstOrNull { it.currentA >= designCurrent }
        val warnings = mutableListOf<CalculationWarning>()
        if (ampacitySection == null) warnings += CalculationWarning.CURRENT_ABOVE_REFERENCE_TABLE

        val initialSection = ampacitySection?.sectionMm2 ?: ampacity.last().sectionMm2
        var selectedSection = initialSection
        var dropPercent: Double? = null

        if (circuit.cableLengthM > 0.0) {
            val voltageDropSection = ampacity.firstOrNull { reference ->
                voltageDropPercent(
                    currentA = designCurrent,
                    lengthM = circuit.cableLengthM,
                    sectionMm2 = reference.sectionMm2,
                    voltageV = nominalVoltage,
                    powerFactor = circuit.powerFactor,
                    threePhase = isThreePhase,
                    material = circuit.conductorMaterial
                ) <= maxVoltageDropPercent
            }
            if (voltageDropSection != null) {
                selectedSection = max(initialSection, voltageDropSection.sectionMm2)
            }
            dropPercent = voltageDropPercent(
                designCurrent, circuit.cableLengthM, selectedSection, nominalVoltage,
                circuit.powerFactor, isThreePhase, circuit.conductorMaterial
            )
            if (dropPercent > maxVoltageDropPercent) warnings += CalculationWarning.VOLTAGE_DROP_ABOVE_LIMIT
        } else {
            warnings += CalculationWarning.VOLTAGE_DROP_NOT_EVALUATED
        }

        return CircuitCalculationResult(
            circuitId = circuit.id,
            description = circuit.description,
            designCurrentA = designCurrent,
            effectivePowerW = effectivePowerW,
            suggestedSectionMm2 = selectedSection,
            voltageDropPercent = dropPercent,
            warnings = warnings
        )
    }

    private fun activePowerW(circuit: Circuit, applyDemand: Boolean): Double {
        val active = when (circuit.powerUnit) {
            CircuitPowerUnit.WATT -> circuit.power
            CircuitPowerUnit.VOLT_AMPERE -> circuit.power * circuit.powerFactor
        }
        return active * if (applyDemand) circuit.demandFactor else 1.0
    }

    private fun ampacityFor(material: ConductorMaterial): List<AmpacityReference> =
        if (material == ConductorMaterial.COPPER) copperAmpacityReference
        else copperAmpacityReference.map {
            it.copy(currentA = it.currentA * 0.78) // redução indicativa; validar tabela específica de alumínio
        }

    /**
     * ΔV monofásica = 2 × L × I × (R cosφ + X senφ) / S.
     * ΔV trifásica = √3 × L × I × (R cosφ + X senφ) / S.
     * A tensão de referência é fase-neutro no mono e fase-fase no trifásico.
     */
    private fun voltageDropPercent(
        currentA: Double,
        lengthM: Double,
        sectionMm2: Double,
        voltageV: Double,
        powerFactor: Double,
        threePhase: Boolean,
        material: ConductorMaterial
    ): Double {
        val resistivity = if (material == ConductorMaterial.COPPER) {
            COPPER_RESISTIVITY_70
        } else ALUMINUM_RESISTIVITY_70
        val resistanceTerm = resistivity / sectionMm2 * powerFactor
        val reactanceTerm = REACTANCE_OHM_PER_M * sin( kotlin.math.acos(powerFactor))
        val pathFactor = if (threePhase) SQRT_THREE else 2.0
        val deltaV = pathFactor * lengthM * currentA * (resistanceTerm + reactanceTerm)
        return deltaV / voltageV * 100.0
    }
}
