package br.com.qquadros.domain.geometry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PolylineTest {

    @Test fun horizontal_length_is_delta_x() {
        assertEquals(10f, Polyline.length(listOf(0f to 0f, 10f to 0f)), 0.001f)
    }

    @Test fun l_shape_length_is_manhattan() {
        assertEquals(20f, Polyline.length(listOf(0f to 0f, 10f to 0f, 10f to 10f)), 0.001f)
    }

    @Test fun empty_and_single_point_have_zero_length() {
        assertEquals(0f, Polyline.length(emptyList<Pair<Float, Float>>()), 0f)
        assertEquals(0f, Polyline.length(listOf(5f to 5f)), 0f)
    }

    @Test fun point_at_start() {
        val p = Polyline.pointAt(listOf(0f to 0f, 10f to 0f), 0f)
        assertEquals(0f, p.first, 0.001f)
        assertEquals(0f, p.second, 0.001f)
    }

    @Test fun point_at_midpoint_of_single_segment() {
        val p = Polyline.pointAt(listOf(0f to 0f, 10f to 0f), 0.5f)
        assertEquals(5f, p.first, 0.001f)
        assertEquals(0f, p.second, 0.001f)
    }

    @Test fun point_at_half_of_l_shape() {
        // total=20; t=0.5 → target=10; segment 0 has len 10 → f=1 → (10,0)
        val p = Polyline.pointAt(listOf(0f to 0f, 10f to 0f, 10f to 10f), 0.5f)
        assertEquals(10f, p.first, 0.001f)
        assertEquals(0f, p.second, 0.001f)
    }

    @Test fun point_at_end() {
        val p = Polyline.pointAt(listOf(0f to 0f, 10f to 0f), 1f)
        assertEquals(10f, p.first, 0.001f)
    }

    @Test fun horizontal_segment_hits_overlapping_box() {
        assertTrue(Polyline.segmentHitsBox(0f to 5f, 20f to 5f, 5f, 0f, 15f, 10f))
    }

    @Test fun horizontal_segment_misses_box_above() {
        assertFalse(Polyline.segmentHitsBox(0f to 20f, 20f to 20f, 5f, 0f, 15f, 10f))
    }

    @Test fun vertical_segment_hits_box() {
        assertTrue(Polyline.segmentHitsBox(10f to 0f, 10f to 20f, 5f, 5f, 15f, 15f))
    }

    @Test fun simplify_removes_collinear() {
        val simplified = Polyline.simplify(listOf(0f to 0f, 5f to 0f, 10f to 0f, 10f to 10f))
        // (5,0) é colinear com (0,0)→(10,0) → removido
        assertEquals(3, simplified.size)
        assertEquals(0f to 0f, simplified[0])
        assertEquals(10f to 0f, simplified[1])
        assertEquals(10f to 10f, simplified[2])
    }
}
