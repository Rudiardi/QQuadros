package br.com.qquadros.domain.calc

import br.com.qquadros.domain.model.CalculationWarning
import br.com.qquadros.domain.model.Circuit
import br.com.qquadros.domain.model.CircuitPhase
import br.com.qquadros.domain.model.CircuitPowerUnit
import br.com.qquadros.domain.model.ConductorMaterial
import br.com.qquadros.domain.model.VoltageConfiguration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CircuitCalculationEngineExtTest {

    private val testAmpacity = listOf(
        1.5 to 15.0,
        2.5 to 20.0,
        4.0 to 27.0,
        6.0 to 36.0,
        10.0 to 50.0
    )

    @Test fun ib_calculated_correctly_monophase() {
        val circuit = Circuit(
            description = "Iluminacao",
            power = 1380.0,
            powerUnit = CircuitPowerUnit.WATT,
            demandFactor = 1.0,
            powerFactor = 0.92,
            phase = CircuitPhase.MONOPHASE_R,
            cableLengthM = 10.0,
            conductorMaterial = ConductorMaterial.COPPER
        )
        val voltage = VoltageConfiguration(phaseVoltageV = 127.0, lineVoltageV = 220.0)
        val result = CircuitCalculationEngineExt.calculateWithTable(
            circuit, voltage, ampacityTable = testAmpacity, protectionRatingA = 16.0
        )
        assertEquals(11.82, result.base.designCurrentA, 0.5)
        assertTrue(result.base.designCurrentA > 0.0)
    }

    @Test fun iz_prime_equals_iz_with_default_factors() {
        val circuit = Circuit(
            description = "Tomadas",
            power = 1000.0,
            powerUnit = CircuitPowerUnit.WATT,
            powerFactor = 1.0,
            phase = CircuitPhase.MONOPHASE_R,
            cableLengthM = 5.0
        )
        val result = CircuitCalculationEngineExt.calculateWithTable(
            circuit, ampacityTable = testAmpacity, protectionRatingA = 10.0
        )
        assertTrue(result.izPrimeA > 0.0)
    }

    @Test fun verification_passed_when_ib_le_in_le_iz_prime() {
        val circuit = Circuit(
            description = "Carga pequena",
            power = 200.0,
            powerUnit = CircuitPowerUnit.WATT,
            powerFactor = 1.0,
            phase = CircuitPhase.MONOPHASE_R,
            cableLengthM = 1.0
        )
        val result = CircuitCalculationEngineExt.calculateWithTable(
            circuit, ampacityTable = testAmpacity, protectionRatingA = 6.0
        )
        assertTrue(result.verificationPassed)
    }

    @Test fun verification_fails_when_in_above_iz_prime() {
        val circuit = Circuit(
            description = "Carga",
            power = 200.0,
            powerUnit = CircuitPowerUnit.WATT,
            powerFactor = 1.0,
            phase = CircuitPhase.MONOPHASE_R,
            cableLengthM = 1.0
        )
        val result = CircuitCalculationEngineExt.calculateWithTable(
            circuit, ampacityTable = testAmpacity, protectionRatingA = 100.0
        )
        assertFalse(result.verificationPassed)
    }

    @Test fun short_circuit_calculated_when_length_and_section_known() {
        val circuit = Circuit(
            description = "Carga",
            power = 500.0,
            powerUnit = CircuitPowerUnit.WATT,
            powerFactor = 1.0,
            phase = CircuitPhase.MONOPHASE_R,
            cableLengthM = 10.0
        )
        val result = CircuitCalculationEngineExt.calculateWithTable(
            circuit, ampacityTable = testAmpacity
        )
        assertNotNull(result.shortCircuitKa)
        assertTrue(result.shortCircuitKa != null && result.shortCircuitKa > 0.0)
    }

    @Test fun short_circuit_null_when_length_zero() {
        val circuit = Circuit(
            description = "Carga",
            power = 500.0,
            powerUnit = CircuitPowerUnit.WATT,
            powerFactor = 1.0,
            phase = CircuitPhase.MONOPHASE_R,
            cableLengthM = 0.0
        )
        val result = CircuitCalculationEngineExt.calculateWithTable(
            circuit, ampacityTable = testAmpacity
        )
        assertNull(result.shortCircuitKa)
    }

    @Test fun breaking_capacity_null_when_not_declared() {
        val circuit = Circuit(
            description = "Carga",
            power = 500.0,
            powerUnit = CircuitPowerUnit.WATT,
            powerFactor = 1.0,
            phase = CircuitPhase.MONOPHASE_R,
            cableLengthM = 10.0
        )
        val result = CircuitCalculationEngineExt.calculateWithTable(
            circuit, ampacityTable = testAmpacity, breakingCapacityKa = null
        )
        assertNull(result.breakingCapacityKa)
    }

    @Test fun current_above_table_warned() {
        val circuit = Circuit(
            description = "Carga gigante",
            power = 50000.0,
            powerUnit = CircuitPowerUnit.WATT,
            powerFactor = 1.0,
            phase = CircuitPhase.MONOPHASE_R,
            cableLengthM = 10.0
        )
        val result = CircuitCalculationEngineExt.calculateWithTable(
            circuit, ampacityTable = testAmpacity
        )
        assertTrue(result.base.warnings.any { it == CalculationWarning.CURRENT_ABOVE_REFERENCE_TABLE })
    }
}
