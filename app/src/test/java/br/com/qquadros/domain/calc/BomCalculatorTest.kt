package br.com.qquadros.domain.calc

import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.BoardWire
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.geometry.WireGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BomCalculatorTest {

    @Test fun drawn_wire_produces_conductor_line_with_estimated_meters() {
        val from = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 0f, y = 0f, poles = 1)
        val to = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 40f, y = 0f, poles = 1)
        val wire = BoardWire(fromId = from.id, toId = to.id, fromContactIndex = 0, toContactIndex = 1)
        val scene = BoardScene(elements = listOf(from, to), wires = listOf(wire))

        val report = ElectricalCalculator.calculate(scene)
        val bom = BomCalculator.calculate(scene, report)

        val conductor = bom.firstOrNull { it.description == "Condutor elétrico" }
        assertTrue("BOM should contain a conductor line; got=${bom.map { it.description }}", conductor != null)
        val expected = WireGeometry.estimateLengthMeters(wire, from, to).toDouble()
        assertEquals(expected, conductor!!.quantity, 1e-6)
    }

    @Test fun components_grouped_by_kind_current_and_poles() {
        val a = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 0f, y = 0f, poles = 1, ratedCurrent = 16)
        val b = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 40f, y = 0f, poles = 1, ratedCurrent = 16)
        val scene = BoardScene(elements = listOf(a, b))
        val bom = BomCalculator.calculate(scene, ElectricalCalculator.calculate(scene))
        val line = bom.first { it.description == "Disjuntor 1P" }
        assertEquals(2.0, line.quantity, 1e-9)
        assertEquals("un", line.unit)
    }
}
