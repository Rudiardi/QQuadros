package br.com.qquadros.ui.canvas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WireRouteQualityTest {
    @Test fun secondBendInsideFortyPixelsGetsProgressivePenalty() {
        val near = WireRouteQuality.antiZigZagPenalty(8f, 42f)
        val farther = WireRouteQuality.antiZigZagPenalty(28f, 42f)
        val clear = WireRouteQuality.antiZigZagPenalty(40f, 42f)
        assertTrue(near > farther)
        assertTrue(farther > clear)
        assertEquals(0f, clear, 0f)
    }

    @Test fun routeLongerThanOnePointFourManhattanRequestsRelaxedSearch() {
        assertTrue(WireRouteQuality.shouldRetryRelaxed(141f, 100f))
        assertFalse(WireRouteQuality.shouldRetryRelaxed(140f, 100f))
        assertFalse(WireRouteQuality.shouldRetryRelaxed(80f, 100f))
    }

    @Test fun cornerRadiusNeverDropsBelowTwelvePixels() {
        assertTrue(WireRouteQuality.cornerRadius(20f, 18f) >= 12f)
        assertTrue(WireRouteQuality.cornerRadius(100f, 80f) >= 12f)
    }
}
