package br.com.qquadros.domain.calc

import br.com.qquadros.domain.model.Circuit
import br.com.qquadros.domain.model.CircuitCalculationResult
import br.com.qquadros.domain.model.CalculationWarning
import br.com.qquadros.domain.model.ConductorMaterial
import br.com.qquadros.domain.model.VoltageConfiguration
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Resultado estendido do cálculo unificado com Iz′, verificação Ib≤In≤Iz′ e curto-circuito.
 */
data class CircuitCalculationExtended(
    val base: CircuitCalculationResult,
    val izPrimeA: Double,
    val verificationPassed: Boolean,
    val shortCircuitKa: Double?,
    val breakingCapacityKa: Double?
)

/**
 * Extensão do CircuitCalculationEngine que aceita tabelas externas (TableRepository)
 * e adiciona verificações: Iz′ com fatores, Ib ≤ In ≤ Iz′, e curto-circuito simplificado.
 *
 * Fatores de correção (Ca, Cg) default 1.0 — sem agrupamento/temperatura aplicados.
 * shortCircuitKa usa fórmula simplificada IEC 60909: Ik = U / (√3 × R), R = ρ×L/S.
 * breakingCapacityKa é null quando o dispositivo de proteção não tem capacidade declarada
 * (não assume valores desconhecidos).
 */
object CircuitCalculationEngineExt {

    private const val COPPER_RESISTIVITY_70 = 0.0206
    private const val ALUMINUM_RESISTIVITY_70 = 0.0330
    private const val REACTANCE_OHM_PER_M = 0.00008
    private const val SQRT_THREE = 1.7320508075688772
    private const val DEFAULT_MAX_DROP = 4.0

    /**
     * Calcula com tabela de ampacidade externa (pares seção→corrente).
     * @param ampacityTable lista de (seção mm², corrente A) ordenada por seção crescente.
     * @param temperatureFactor Ca (default 1.0 = 30 °C).
     * @param groupingFactor Cg (default 1.0 = sem agrupamento).
     */
    fun calculateWithTable(
        circuit: Circuit,
        voltage: VoltageConfiguration = VoltageConfiguration(),
        maxVoltageDropPercent: Double = DEFAULT_MAX_DROP,
        ampacityTable: List<Pair<Double, Double>>,
        temperatureFactor: Double = 1.0,
        groupingFactor: Double = 1.0,
        protectionRatingA: Double? = null,
        breakingCapacityKa: Double? = null
    ): CircuitCalculationExtended {
        require(circuit.power > 0.0) { "A potência deve ser maior que zero." }
        require(ampacityTable.isNotEmpty()) { "A tabela de ampacidade não pode estar vazia." }

        val isThreePhase = circuit.phase == br.com.qquadros.domain.model.CircuitPhase.THREE_PHASE
        val nominalVoltage = if (isThreePhase) voltage.lineVoltageV else voltage.phaseVoltageV

        // Ib — corrente de projeto
        val effectivePowerW = when (circuit.powerUnit) {
            br.com.qquadros.domain.model.CircuitPowerUnit.WATT -> circuit.power * circuit.demandFactor
            br.com.qquadros.domain.model.CircuitPowerUnit.VOLT_AMPERE -> circuit.power * circuit.demandFactor * circuit.powerFactor
        }
        val apparentPowerVA = effectivePowerW / circuit.powerFactor
        val ib = if (isThreePhase) apparentPowerVA / (SQRT_THREE * nominalVoltage)
            else apparentPowerVA / nominalVoltage

        // Seção por ampacidade: primeira seção cuja Iz ≥ Ib
        val ampacityMatch = ampacityTable.firstOrNull { it.second >= ib }
        val warnings = mutableListOf<CalculationWarning>()
        if (ampacityMatch == null) warnings += CalculationWarning.CURRENT_ABOVE_REFERENCE_TABLE
        val sectionAmpacity = ampacityMatch?.first ?: ampacityTable.last().first
        val izA = ampacityMatch?.second ?: ampacityTable.last().second

        // Iz′ = Iz × Ca × Cg
        val izPrime = izA * temperatureFactor * groupingFactor

        // Seção por queda de tensão
        var sectionDrop: Double? = null
        var dropPercent: Double? = null
        if (circuit.cableLengthM > 0.0) {
            sectionDrop = ampacityTable.firstOrNull { (section, _) ->
                voltageDropPercent(ib, circuit.cableLengthM, section, nominalVoltage,
                    circuit.powerFactor, isThreePhase, circuit.conductorMaterial) <= maxVoltageDropPercent
            }?.first
            val finalSection = max(sectionAmpacity, sectionDrop ?: sectionAmpacity)
            dropPercent = voltageDropPercent(ib, circuit.cableLengthM, finalSection, nominalVoltage,
                circuit.powerFactor, isThreePhase, circuit.conductorMaterial)
            if (dropPercent > maxVoltageDropPercent) warnings += CalculationWarning.VOLTAGE_DROP_ABOVE_LIMIT
        } else {
            warnings += CalculationWarning.VOLTAGE_DROP_NOT_EVALUATED
        }

        val finalSection = max(sectionAmpacity, sectionDrop ?: sectionAmpacity)

        // Verificação Ib ≤ In ≤ Iz′
        val inRating = protectionRatingA ?: ib // sem In explícito, assume Ib como mínimo
        val verificationPassed = ib <= inRating + 1e-6 && inRating <= izPrime + 1e-6

        // Curto-circuito simplificado: Ik = U / (√3 × R), R = ρ × L / S
        val shortCircuitKa = if (circuit.cableLengthM > 0.0 && finalSection > 0.0) {
            val resistivity = if (circuit.conductorMaterial == ConductorMaterial.COPPER) COPPER_RESISTIVITY_70 else ALUMINUM_RESISTIVITY_70
            val resistance = resistivity * circuit.cableLengthM / finalSection
            val ik = if (isThreePhase) nominalVoltage / (SQRT_THREE * resistance)
                else nominalVoltage / (2.0 * resistance)
            ik / 1000.0 // A → kA
        } else null

        val base = CircuitCalculationResult(
            circuitId = circuit.id,
            description = circuit.description,
            designCurrentA = ib,
            effectivePowerW = effectivePowerW,
            suggestedSectionMm2 = finalSection,
            voltageDropPercent = dropPercent,
            warnings = warnings
        )

        return CircuitCalculationExtended(
            base = base,
            izPrimeA = izPrime,
            verificationPassed = verificationPassed,
            shortCircuitKa = shortCircuitKa,
            breakingCapacityKa = breakingCapacityKa
        )
    }

    private fun voltageDropPercent(
        currentA: Double, lengthM: Double, sectionMm2: Double, voltageV: Double,
        powerFactor: Double, threePhase: Boolean, material: ConductorMaterial
    ): Double {
        val resistivity = if (material == ConductorMaterial.COPPER) COPPER_RESISTIVITY_70 else ALUMINUM_RESISTIVITY_70
        val resistanceTerm = resistivity / sectionMm2 * powerFactor
        val reactanceTerm = REACTANCE_OHM_PER_M * sin(kotlin.math.acos(powerFactor))
        val pathFactor = if (threePhase) SQRT_THREE else 2.0
        val deltaV = pathFactor * lengthM * currentA * (resistanceTerm + reactanceTerm)
        return deltaV / voltageV * 100.0
    }
}
