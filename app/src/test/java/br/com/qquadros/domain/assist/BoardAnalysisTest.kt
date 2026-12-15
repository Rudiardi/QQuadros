package br.com.qquadros.domain.assist

import br.com.qquadros.domain.calc.CalculationReport
import br.com.qquadros.domain.calc.CircuitCalculation
import br.com.qquadros.domain.calc.ElectricalCalculator
import br.com.qquadros.domain.calc.PhaseBalance
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.BoardWire
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.LoadKind
import br.com.qquadros.domain.verify.AssemblyRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardAnalysisTest {

    private fun scene(): BoardScene {
        val b = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 0f, y = 0f, poles = 1, ratedCurrent = 16)
        val l = BoardElement(type = ElementType.LOAD, x = 80f, y = 0f, loadPowerW = 500, loadKind = LoadKind.OUTLETS, poles = 1)
        val w = BoardWire(fromId = b.id, toId = l.id, fromContactIndex = 1, toContactIndex = 0)
        return BoardScene(elements = listOf(b, l), wires = listOf(w))
    }

    @Test fun analyze_returns_report_and_verification() {
        val result = BoardAnalysis.analyze(scene(), ignoredRules = setOf(
            AssemblyRule.NO_SURGE_PROTECTION.id,
            AssemblyRule.DEVICE_WITHOUT_WIRES.id,
            AssemblyRule.OUTLET_OR_SHOWER_WITHOUT_RCD.id
        ))
        assertNotNull(result.report)
        assertNotNull(result.verification)
        assertTrue(result.summary.contains("Circuitos"))
    }

    @Test fun analyze_summary_includes_power() {
        val result = BoardAnalysis.analyze(scene(), ignoredRules = setOf(
            AssemblyRule.NO_SURGE_PROTECTION.id,
            AssemblyRule.DEVICE_WITHOUT_WIRES.id,
            AssemblyRule.OUTLET_OR_SHOWER_WITHOUT_RCD.id
        ))
        assertTrue(result.summary.contains("500"))
    }
}
