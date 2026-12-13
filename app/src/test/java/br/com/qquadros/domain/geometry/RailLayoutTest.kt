package br.com.qquadros.domain.geometry

import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RailLayoutTest {

    @Test fun modules_to_mm_and_back_roundtrip() {
        assertEquals(210, RailLayout.modulesToMm(12))
        assertEquals(12, RailLayout.mmToModules(210))
        assertEquals(175, RailLayout.modulesToMm(10))
    }

    @Test fun snap_to_nearest_rail_within_threshold() {
        val rail = BoardElement(type = ElementType.RAIL, x = 0f, y = 100f, moduleCount = 12)
        // Device height = 184px; centerY = y + 92. Rail centerY = 100 + 41 = 141.
        // y=50 → device center = 142, |142-141| = 1 ≤ 42 → snap.
        val device = BoardElement(x = 0f, y = 50f, kind = DeviceKind.BREAKER_1P, poles = 1)
        val snapped = RailLayout.snapTopY(device, listOf(rail), threshold = 42f)
        assertNotNull(snapped)
    }

    @Test fun no_snap_when_rail_too_far() {
        val rail = BoardElement(type = ElementType.RAIL, x = 0f, y = 500f)
        val device = BoardElement(x = 0f, y = 0f, kind = DeviceKind.BREAKER_1P)
        assertNull(RailLayout.snapTopY(device, listOf(rail), threshold = 42f))
    }

    @Test fun horizontal_overlap_detected() {
        val a = BoardElement(x = 0f, y = 0f, kind = DeviceKind.BREAKER_1P)
        val b = BoardElement(x = 20f, y = 0f, kind = DeviceKind.BREAKER_1P)
        assertTrue(RailLayout.overlapsHorizontally(a, b))
    }

    @Test fun no_overlap_when_separated() {
        val a = BoardElement(x = 0f, y = 0f, kind = DeviceKind.BREAKER_1P)
        val b = BoardElement(x = 200f, y = 0f, kind = DeviceKind.BREAKER_1P)
        assertTrue(!RailLayout.overlapsHorizontally(a, b))
    }

    @Test fun resolve_non_overlapping_pushes_past_blocker() {
        val blocker = BoardElement(x = 0f, y = 0f, kind = DeviceKind.BREAKER_2P, poles = 2)
        val mover = BoardElement(x = 10f, y = 0f, kind = DeviceKind.BREAKER_1P)
        val resolved = RailLayout.resolveNonOverlappingX(mover, listOf(blocker))
        assertTrue(resolved >= blocker.x + BoardGeometry.widthOf(blocker))
    }
}
