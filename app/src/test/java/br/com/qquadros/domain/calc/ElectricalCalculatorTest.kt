package br.com.qquadros.domain.calc

import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.BoardWire
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.LoadPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ElectricalCalculatorTest {
    private fun breaker() = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, poles = 1, ratedCurrent = 25)

    @Test fun example220V4400W() {
        val load = BoardElement(type = ElementType.LOAD, loadPowerW = 4400, cosPhi = 1f, demandFactor = 1f)
        val result = ElectricalCalculator.calculateCircuit(1, breaker(), load, BoardScene(voltage = 220)) ?: error("Circuito não calculado")
        assertEquals(20.0, result.designCurrentA, 0.001)
        assertEquals(2.5, result.ampacitySectionMm2, 0.001)
        assertEquals(20, result.suggestedBreakerA)
    }

    @Test fun voltageDropSelectsLargerSection() {
        val load = BoardElement(type = ElementType.LOAD, loadPowerW = 4400, cableLengthM = 150.0)
        val result = ElectricalCalculator.calculateCircuit(1, breaker(), load, BoardScene(voltage = 220)) ?: error("Circuito não calculado")
        val dropSection = result.voltageDropSectionMm2 ?: error("Seção por queda não calculada")
        val dropPercent = result.voltageDropPercent ?: error("Queda não calculada")
        assertTrue(dropSection > result.ampacitySectionMm2)
        assertTrue(dropPercent <= 4.0)
        assertEquals(dropSection, result.finalSectionMm2, 0.001)
    }

    @Test fun connectedUtilitySourceOverridesBoardReferenceVoltage() {
        val source = BoardElement(
            type = ElementType.SOURCE,
            poles = 2,
            sourceVoltage = 127
        )
        val protection = breaker()
        val load = BoardElement(type = ElementType.LOAD, loadPowerW = 1270, cosPhi = 1f, demandFactor = 1f)
        val scene = BoardScene(
            elements = listOf(source, protection, load),
            wires = listOf(
                BoardWire(fromId = source.id, toId = protection.id, fromContactIndex = 1, toContactIndex = 0),
                BoardWire(fromId = protection.id, toId = load.id, fromContactIndex = 1, toContactIndex = 0)
            )
        )
        val report = ElectricalCalculator.calculate(scene)
        assertEquals(1, report.circuits.size)
        assertEquals(10.0, report.circuits.single().designCurrentA, 0.001)
    }

    @Test fun phaseBalanceHonorsManualAndAutoAssignments() {
        val loads = listOf(
            BoardElement(type = ElementType.LOAD, loadPowerW = 1000, phase = LoadPhase.AUTO),
            BoardElement(type = ElementType.LOAD, loadPowerW = 1000, phase = LoadPhase.AUTO),
            BoardElement(type = ElementType.LOAD, loadPowerW = 1000, phase = LoadPhase.AUTO),
            BoardElement(type = ElementType.LOAD, loadPowerW = 3000, phase = LoadPhase.L1)
        )
        val result = ElectricalCalculator.calculatePhaseBalance(loads)
        assertEquals(4000.0, result.l1W, 0.001)
        assertEquals(1000.0, result.l2W, 0.001)
        assertEquals(1000.0, result.l3W, 0.001)
        assertTrue(result.warning)
    }

    @Test fun tracerFindsLoadsFromOddProtectionOutput() {
        val source = breaker()
        val connected = BoardElement(type = ElementType.LOAD, loadPowerW = 1800)
        val disconnected = BoardElement(type = ElementType.LOAD, loadPowerW = 500)
        val scene = BoardScene(
            elements = listOf(source, connected, disconnected),
            wires = listOf(BoardWire(fromId = source.id, toId = connected.id, fromContactIndex = 1, toContactIndex = 0))
        )
        val result = CircuitTracer.trace(scene)
        assertEquals(1, result.circuits.size)
        assertEquals(connected.id, result.circuits.single().load.id)
        assertEquals(listOf(disconnected.id), result.disconnectedLoads.map { it.id })
    }
    @Test fun neutralBusbarExposesSixSingleFaceTerminals() {
        val busbar = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BUSBAR_NEUTRAL, poles = 6)
        assertEquals(6, busbar.terminalCount)
        assertTrue(busbar.hasTerminal(0))
        assertTrue(busbar.hasTerminal(5))
        assertFalse(busbar.hasTerminal(6))
    }

    @Test fun neutralBusbarActsAsOneCommonNodeForSeveralBranches() {
        val protection = breaker()
        val busbar = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BUSBAR_NEUTRAL, poles = 6)
        val firstLoad = BoardElement(type = ElementType.LOAD, loadPowerW = 1000)
        val secondLoad = BoardElement(type = ElementType.LOAD, loadPowerW = 1500)
        val scene = BoardScene(
            elements = listOf(protection, busbar, firstLoad, secondLoad),
            wires = listOf(
                BoardWire(fromId = protection.id, toId = busbar.id, fromContactIndex = 1, toContactIndex = 0),
                BoardWire(fromId = busbar.id, toId = firstLoad.id, fromContactIndex = 1, toContactIndex = 0),
                BoardWire(fromId = busbar.id, toId = secondLoad.id, fromContactIndex = 5, toContactIndex = 0)
            )
        )
        val result = CircuitTracer.trace(scene)
        assertEquals(setOf(firstLoad.id, secondLoad.id), result.circuits.map { it.load.id }.toSet())
    }

}
