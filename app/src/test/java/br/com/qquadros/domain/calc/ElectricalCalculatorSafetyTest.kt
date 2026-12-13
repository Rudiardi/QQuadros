package br.com.qquadros.domain.calc

import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.LoadKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ElectricalCalculatorSafetyTest {
    private fun breaker() = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, poles = 1, ratedCurrent = 25)

    @Test fun fixedLightingCircuitDoesNotSelectSectionBelowOnePointFiveSquareMillimeters() {
        val load = BoardElement(type = ElementType.LOAD, loadPowerW = 500, loadKind = LoadKind.LIGHTING)
        val result = ElectricalCalculator.calculateCircuit(1, breaker(), load, BoardScene(voltage = 220))!!
        assertTrue(result.ampacitySectionMm2 >= 1.5)
        assertTrue(result.finalSectionMm2 >= 1.5)
    }

    @Test fun fixedPowerCircuitDoesNotSelectSectionBelowTwoPointFiveSquareMillimeters() {
        val load = BoardElement(type = ElementType.LOAD, loadPowerW = 500, loadKind = LoadKind.OUTLETS)
        val result = ElectricalCalculator.calculateCircuit(1, breaker(), load, BoardScene(voltage = 220))!!
        assertTrue(result.ampacitySectionMm2 >= 2.5)
        assertTrue(result.finalSectionMm2 >= 2.5)
    }

    @Test fun currentAboveReferenceTableDoesNotProduceBreakerRecommendation() {
        val load = BoardElement(type = ElementType.LOAD, loadPowerW = 30000, loadKind = LoadKind.OTHER)
        val result = ElectricalCalculator.calculateCircuit(1, breaker(), load, BoardScene(voltage = 220))!!
        assertTrue(result.referenceLimitExceeded)
        assertNull(result.suggestedBreakerA)
    }

    @Test fun missingCableLengthIsExplicitlyReportedAsUnevaluatedVoltageDrop() {
        val load = BoardElement(type = ElementType.LOAD, loadPowerW = 2200, cableLengthM = null)
        val result = ElectricalCalculator.calculateCircuit(1, breaker(), load, BoardScene(voltage = 220))!!
        assertTrue(result.voltageDropNotEvaluated)
        assertNull(result.voltageDropPercent)
    }

    @Test fun ordinaryReferenceCurrentIsNotMarkedAsExceedingTable() {
        val load = BoardElement(type = ElementType.LOAD, loadPowerW = 2200)
        val result = ElectricalCalculator.calculateCircuit(1, breaker(), load, BoardScene(voltage = 220))!!
        assertFalse(result.referenceLimitExceeded)
        assertEquals(2.5, result.ampacitySectionMm2, 0.001)
    }
}
