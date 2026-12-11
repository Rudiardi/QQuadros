package br.com.qquadros.domain.calc

import br.com.qquadros.domain.model.Circuit
import br.com.qquadros.domain.model.CircuitPhase
import br.com.qquadros.domain.model.CircuitPowerUnit
import br.com.qquadros.domain.model.VoltageConfiguration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CircuitCalculationEngineTest {
    @Test fun singlePhaseCurrentAppliesDemandFactor() {
        val circuit = Circuit(
            description = "Tomadas",
            power = 2200.0,
            demandFactor = 0.5,
            powerFactor = 1.0,
            phase = CircuitPhase.MONOPHASE_R
        )
        val result = CircuitCalculationEngine.calculateCircuit(circuit, VoltageConfiguration(220.0, 380.0))
        assertEquals(5.0, result.designCurrentA, 0.001)
        assertEquals(1100.0, result.effectivePowerW, 0.001)
    }

    @Test fun threePhaseUsesLineVoltageAndRootThree() {
        val circuit = Circuit(
            description = "Motor",
            power = 6600.0,
            powerFactor = 1.0,
            phase = CircuitPhase.THREE_PHASE
        )
        val result = CircuitCalculationEngine.calculateCircuit(circuit, VoltageConfiguration(220.0, 380.0))
        assertEquals(10.025, result.designCurrentA, 0.01)
    }

    @Test fun longerCableIncreasesDropAndMayIncreaseSection() {
        val short = Circuit(
            description = "Carga curta", power = 3000.0, powerFactor = 1.0,
            cableLengthM = 10.0
        )
        val long = short.copy(id = "long", cableLengthM = 100.0)
        val shortResult = CircuitCalculationEngine.calculateCircuit(short, VoltageConfiguration(220.0, 220.0))
        val longResult = CircuitCalculationEngine.calculateCircuit(long, VoltageConfiguration(220.0, 220.0))
        assertTrue((longResult.voltageDropPercent ?: 0.0) > (shortResult.voltageDropPercent ?: 0.0))
        assertTrue((longResult.suggestedSectionMm2 ?: 0.0) >= (shortResult.suggestedSectionMm2 ?: 0.0))
    }

    @Test fun apparentPowerUsesPowerFactorToGetActivePower() {
        val circuit = Circuit(
            description = "Carga em VA", power = 2200.0,
            powerUnit = CircuitPowerUnit.VOLT_AMPERE,
            powerFactor = 0.8,
            phase = CircuitPhase.MONOPHASE_R
        )
        val result = CircuitCalculationEngine.calculateCircuit(circuit, VoltageConfiguration(220.0, 380.0))
        assertEquals(10.0, result.designCurrentA, 0.001)
        assertEquals(1760.0, result.effectivePowerW, 0.001)
    }

    @Test fun boardSummarySumsSingleAndThreePhaseCurrents() {
        val circuits = listOf(
            Circuit(description = "R", power = 2200.0, powerFactor = 1.0, phase = CircuitPhase.MONOPHASE_R),
            Circuit(description = "S", power = 1100.0, powerFactor = 1.0, phase = CircuitPhase.MONOPHASE_S),
            Circuit(description = "Tri", power = 6600.0, powerFactor = 1.0, phase = CircuitPhase.THREE_PHASE)
        )
        val result = CircuitCalculationEngine.calculate(circuits, VoltageConfiguration(220.0, 380.0))
        assertEquals(20.025, result.currentR_A, 0.02)
        assertEquals(15.025, result.currentS_A, 0.02)
        assertEquals(10.025, result.currentT_A, 0.02)
        assertTrue(result.phaseImbalancePercent > 0.0)
    }
}
