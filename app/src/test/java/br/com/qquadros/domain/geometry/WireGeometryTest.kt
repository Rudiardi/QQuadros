package br.com.qquadros.domain.geometry

import br.com.qquadros.domain.Units
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardWire
import br.com.qquadros.domain.model.DeviceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WireGeometryTest {

    private fun breaker(x: Float) = BoardElement(
        type = br.com.qquadros.domain.model.ElementType.DEVICE,
        kind = DeviceKind.BREAKER_1P,
        x = x, y = 0f, poles = 1
    )

    @Test fun straight_wire_estimates_manhattan_plus_leads() {
        val from = breaker(0f)
        val to = breaker(40f)
        val wire = BoardWire(fromId = from.id, toId = to.id, fromContactIndex = 0, toContactIndex = 1)
        // from top terminal ~ (20, 17.95); to bottom terminal ~ (60, 166.05)
        // Manhattan = 40 + 148.10 = 188.10; + leads 64 = 252.10 px
        val px = WireGeometry.estimateLengthPx(wire, from, to)
        assertTrue("px=$px", px in 248f..256f)
    }

    @Test fun estimate_meters_uses_din_module_conversion() {
        val from = breaker(0f)
        val to = breaker(40f)
        val wire = BoardWire(fromId = from.id, toId = to.id, fromContactIndex = 0, toContactIndex = 1)
        val px = WireGeometry.estimateLengthPx(wire, from, to)
        val meters = WireGeometry.estimateLengthMeters(wire, from, to)
        assertEquals(Units.pxToMeters(px), meters, 1e-6f)
        assertTrue("meters=$meters", meters in 0.108f..0.114f)
    }

    @Test fun manual_bend_uses_actual_path_not_manhattan() {
        val from = breaker(0f)
        val to = breaker(40f)
        val straight = BoardWire(fromId = from.id, toId = to.id, fromContactIndex = 0, toContactIndex = 1)
        val bent = straight.copy(bendX = 200f, bendY = 200f)
        val straightPx = WireGeometry.estimateLengthPx(straight, from, to)
        val bentPx = WireGeometry.estimateLengthPx(bent, from, to)
        assertTrue("bent should be longer than manhattan: bent=$bentPx straight=$straightPx", bentPx > straightPx)
    }
}
