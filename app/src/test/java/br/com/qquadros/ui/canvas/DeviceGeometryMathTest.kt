package br.com.qquadros.ui.canvas

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.hypot

class DeviceGeometryMathTest {
    @Test fun preDistortedCircleRemainsCircularAfterNonUniformCanvasScale() {
        val radius = 10f
        val points = listOf(
            0f to -radius, radius to 0f, 0f to radius, -radius to 0f
        ).map { DeviceGeometryMath.preDistort(it.first, it.second) }
            .map(DeviceGeometryMath::afterCanvasScale)
        val distances = points.map { hypot(it.first.toDouble(), it.second.toDouble()).toFloat() }
        distances.forEach { assertEquals(radius, it, 0.001f) }
    }
}
