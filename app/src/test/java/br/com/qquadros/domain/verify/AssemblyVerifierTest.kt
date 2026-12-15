package br.com.qquadros.domain.verify

import br.com.qquadros.domain.calc.ElectricalCalculator
import br.com.qquadros.domain.geometry.RailLayout
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.BoardWire
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.LoadKind
import br.com.qquadros.domain.model.TripCurve
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssemblyVerifierTest {

    private fun breaker(x: Float = 0f, rated: Int = 16) = BoardElement(
        type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = x, y = 0f,
        poles = 1, ratedCurrent = rated, tripCurve = TripCurve.C
    )

    private fun load(x: Float = 80f, power: Int = 100, kind: LoadKind = LoadKind.OUTLETS) = BoardElement(
        type = ElementType.LOAD, x = x, y = 0f, loadPowerW = power, loadKind = kind,
        poles = 1, loadName = "Carga teste"
    )

    private fun wire(from: BoardElement, to: BoardElement) = BoardWire(
        fromId = from.id, toId = to.id, fromContactIndex = 1, toContactIndex = 0
    )

    private fun scene(vararg elements: BoardElement, wires: List<BoardWire> = emptyList()) =
        BoardScene(elements = elements.toList(), wires = wires)

    @Test fun load_without_protection_detected() {
        val b = breaker()
        val l = load()
        val s = scene(b, l)
        val result = AssemblyVerifier.verify(s)
        assertTrue(result.findings.any { it.rule == AssemblyRule.LOAD_WITHOUT_PROTECTION })
    }

    @Test fun load_with_protection_no_finding() {
        val b = breaker()
        val l = load()
        val s = scene(b, l, wires = listOf(wire(b, l)))
        val result = AssemblyVerifier.verify(s, ignoredRules = setOf(
            AssemblyRule.NO_SURGE_PROTECTION.id,
            AssemblyRule.DEVICE_WITHOUT_WIRES.id,
            AssemblyRule.OUTLET_OR_SHOWER_WITHOUT_RCD.id
        ))
        assertFalse(result.findings.any { it.rule == AssemblyRule.LOAD_WITHOUT_PROTECTION })
    }

    @Test fun no_surge_protection_detected() {
        val s = scene(breaker(), load())
        val result = AssemblyVerifier.verify(s, ignoredRules = setOf(
            AssemblyRule.DEVICE_WITHOUT_WIRES.id,
            AssemblyRule.OUTLET_OR_SHOWER_WITHOUT_RCD.id
        ))
        assertTrue(result.findings.any { it.rule == AssemblyRule.NO_SURGE_PROTECTION })
    }

    @Test fun surge_present_no_finding() {
        val spd = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.DPS_1P, x = 200f, y = 0f)
        val s = scene(breaker(), load(), spd)
        val result = AssemblyVerifier.verify(s, ignoredRules = setOf(
            AssemblyRule.DEVICE_WITHOUT_WIRES.id,
            AssemblyRule.OUTLET_OR_SHOWER_WITHOUT_RCD.id
        ))
        assertFalse(result.findings.any { it.rule == AssemblyRule.NO_SURGE_PROTECTION })
    }

    @Test fun device_without_wires_detected() {
        val b = breaker()
        val s = scene(b, load())
        val result = AssemblyVerifier.verify(s, ignoredRules = setOf(
            AssemblyRule.NO_SURGE_PROTECTION.id,
            AssemblyRule.OUTLET_OR_SHOWER_WITHOUT_RCD.id,
            AssemblyRule.LOAD_WITHOUT_PROTECTION.id
        ))
        assertTrue(result.findings.any { it.rule == AssemblyRule.DEVICE_WITHOUT_WIRES })
    }

    @Test fun ignored_rules_suppressed() {
        val s = scene(breaker())
        val result = AssemblyVerifier.verify(s, ignoredRules = setOf(
            AssemblyRule.NO_SURGE_PROTECTION.id,
            AssemblyRule.DEVICE_WITHOUT_WIRES.id,
            AssemblyRule.LOAD_WITHOUT_PROTECTION.id,
            AssemblyRule.OUTLET_OR_SHOWER_WITHOUT_RCD.id,
            AssemblyRule.DEVICE_OVERLAP_OR_OFF_RAIL.id
        ))
        assertFalse(result.findings.any { it.rule == AssemblyRule.NO_SURGE_PROTECTION })
        assertFalse(result.findings.any { it.rule == AssemblyRule.DEVICE_WITHOUT_WIRES })
    }

    @Test fun device_overlap_detected() {
        val b1 = breaker(x = 0f)
        val b2 = breaker(x = 10f)
        val s = scene(b1, b2)
        val result = AssemblyVerifier.verify(s, ignoredRules = setOf(
            AssemblyRule.NO_SURGE_PROTECTION.id,
            AssemblyRule.DEVICE_WITHOUT_WIRES.id,
            AssemblyRule.OUTLET_OR_SHOWER_WITHOUT_RCD.id,
            AssemblyRule.LOAD_WITHOUT_PROTECTION.id
        ))
        assertTrue(result.findings.any { it.rule == AssemblyRule.DEVICE_OVERLAP_OR_OFF_RAIL })
    }

    @Test fun devices_not_overlapping_no_finding() {
        val b1 = breaker(x = 0f)
        val b2 = breaker(x = 200f)
        val s = scene(b1, b2)
        val result = AssemblyVerifier.verify(s, ignoredRules = setOf(
            AssemblyRule.NO_SURGE_PROTECTION.id,
            AssemblyRule.DEVICE_WITHOUT_WIRES.id,
            AssemblyRule.OUTLET_OR_SHOWER_WITHOUT_RCD.id,
            AssemblyRule.LOAD_WITHOUT_PROTECTION.id
        ))
        assertFalse(result.findings.any { it.rule == AssemblyRule.DEVICE_OVERLAP_OR_OFF_RAIL })
    }

    @Test fun result_errors_and_warnings_separated() {
        val s = scene(breaker())
        val result = AssemblyVerifier.verify(s, ignoredRules = setOf(
            AssemblyRule.LOAD_WITHOUT_PROTECTION.id,
            AssemblyRule.OUTLET_OR_SHOWER_WITHOUT_RCD.id,
            AssemblyRule.DEVICE_OVERLAP_OR_OFF_RAIL.id
        ))
        assertTrue(result.warnings.any { it.rule == AssemblyRule.NO_SURGE_PROTECTION })
        assertTrue(result.infos.any { it.rule == AssemblyRule.DEVICE_WITHOUT_WIRES })
    }

    @Test fun passed_true_when_no_errors() {
        // Usa OUTLETS: secao minima 2,5 mm2 -> Iz = 21A > disjuntor 16A -> sem erro.
        // LIGHTING usaria 1,5 mm2 -> Iz = 15,5A < 16A -> PROTECTION_ABOVE_CABLE_CAPACITY.
        val b = breaker(rated = 16)
        val l = load(power = 100, kind = LoadKind.OUTLETS)
        val s = scene(b, l, wires = listOf(wire(b, l)))
        val result = AssemblyVerifier.verify(s, ignoredRules = setOf(
            AssemblyRule.NO_SURGE_PROTECTION.id,
            AssemblyRule.DEVICE_WITHOUT_WIRES.id,
            AssemblyRule.OUTLET_OR_SHOWER_WITHOUT_RCD.id
        ))
        assertTrue("Errors: ${result.errors.map { it.rule.name }}", result.passed)
    }
}
