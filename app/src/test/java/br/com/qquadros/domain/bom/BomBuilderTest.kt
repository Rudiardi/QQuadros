package br.com.qquadros.domain.bom

import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.BoardWire
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.TripCurve
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BomBuilderTest {

    private fun scene(vararg elements: BoardElement) = BoardScene(elements = elements.toList())

    @Test fun breakers_grouped_by_curve_current_and_poles() {
        val s = scene(
            BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, tripCurve = TripCurve.C, ratedCurrent = 16, poles = 1),
            BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, tripCurve = TripCurve.C, ratedCurrent = 16, poles = 1),
            BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_2P, tripCurve = TripCurve.D, ratedCurrent = 20, poles = 2)
        )
        val bom = BomBuilder.build(s)
        val breakers = bom.filter { it.category == "Disjuntores" }
        assertEquals(2, breakers.size)
        val c16 = breakers.first { it.description.contains("C16A") }
        assertEquals(2.0, c16.quantity, 1e-9)
        val d20 = breakers.first { it.description.contains("D20A") }
        assertEquals(1.0, d20.quantity, 1e-9)
    }

    @Test fun rcds_grouped_by_sensitivity_and_type() {
        val s = scene(
            BoardElement(type = ElementType.DEVICE, kind = DeviceKind.RCD_2P, ratedCurrent = 40, sensitivityMa = 30, rcdType = br.com.qquadros.domain.model.RcdType.A, poles = 2),
            BoardElement(type = ElementType.DEVICE, kind = DeviceKind.RCD_2P, ratedCurrent = 40, sensitivityMa = 30, rcdType = br.com.qquadros.domain.model.RcdType.A, poles = 2),
            BoardElement(type = ElementType.DEVICE, kind = DeviceKind.RCD_4P, ratedCurrent = 63, sensitivityMa = 100, rcdType = br.com.qquadros.domain.model.RcdType.AC, poles = 4)
        )
        val bom = BomBuilder.build(s)
        val rcds = bom.filter { it.category == "Dispositivos residuais" }
        assertEquals(2, rcds.size)
        val dr30 = rcds.first { it.detail.contains("30") }
        assertEquals(2.0, dr30.quantity, 1e-9)
    }

    @Test fun rails_grouped_by_length_mm() {
        val s = scene(
            BoardElement(type = ElementType.RAIL, lengthMm = 200),
            BoardElement(type = ElementType.RAIL, lengthMm = 200),
            BoardElement(type = ElementType.RAIL, lengthMm = 300)
        )
        val bom = BomBuilder.build(s)
        val rails = bom.filter { it.category == "Trilhos DIN" }
        assertEquals(2, rails.size)
        val r200 = rails.first { it.description.contains("200") }
        assertEquals(2.0, r200.quantity, 1e-9)
    }

    @Test fun cables_include_margin() {
        val from = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 0f, y = 0f, poles = 1)
        val to = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 40f, y = 0f, poles = 1)
        val wire = BoardWire(fromId = from.id, toId = to.id, fromContactIndex = 0, toContactIndex = 1, section = "2,5")
        val s = BoardScene(elements = listOf(from, to), wires = listOf(wire))
        val bom = BomBuilder.build(s, options = BomOptions(cableMarginPercent = 10.0))
        val cables = bom.filter { it.category == "Condutores" }
        assertTrue("esperado ao menos 1 cabo; bom=${bom.map { it.category }}", cables.isNotEmpty())
        val cable = cables.first()
        assertTrue("quantity=${cable.quantity} deve ser > 0", cable.quantity > 0)
        assertTrue("unit deve ser m", cable.unit == "m")
    }

    @Test fun empty_scene_produces_empty_bom() {
        assertTrue(BomBuilder.build(BoardScene()).isEmpty())
    }
}
