package br.com.qquadros.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class CalculationWarning {
    INVALID_INPUT,
    CURRENT_ABOVE_REFERENCE_TABLE,
    VOLTAGE_DROP_ABOVE_LIMIT,
    VOLTAGE_DROP_NOT_EVALUATED
}

@Serializable
data class CircuitCalculationResult(
    val circuitId: String,
    val description: String,
    val designCurrentA: Double,
    val effectivePowerW: Double,
    val suggestedSectionMm2: Double?,
    val voltageDropPercent: Double?,
    val warnings: List<CalculationWarning> = emptyList()
)

/** Resultado imutável adequado para persistência, exportação e futura composição de PDF. */
@Serializable
data class CalculationResult(
    val circuits: List<CircuitCalculationResult>,
    val totalInstalledPowerW: Double,
    val totalDemandPowerW: Double,
    val currentR_A: Double,
    val currentS_A: Double,
    val currentT_A: Double,
    val totalPhaseCurrentA: Double,
    val phaseImbalancePercent: Double,
    val voltageConfiguration: VoltageConfiguration
)
