package br.com.qquadros.ui.canvas

import org.junit.Assert.assertEquals
import org.junit.Test

class WireGridCoordinatesTest {
    @Test
    fun sceneWithinNormalGridLimitKeepsTheV0135Coordinates() {
        val coordinates = buildAxisCoordinates(
            start = 0f,
            end = 100f,
            obstacleRanges = listOf(40f to 60f),
            routeCoordinates = listOf(10f, 90f),
            clearance = 18f,
            parallelGap = 30f,
            sideSlots = 4
        )

        assertEquals(
            listOf(-26f, -20f, -14f, -2f, 0f, 10f, 22f, 40f, 60f, 78f, 90f, 100f, 102f, 114f, 120f, 126f),
            coordinates
        )
    }

    @Test
    fun reducedGridKeepsTheSameBaseCoordinatesButUsesTwoSideSlots() {
        val coordinates = buildAxisCoordinates(
            start = 0f,
            end = 100f,
            obstacleRanges = listOf(40f to 60f),
            routeCoordinates = emptyList(),
            clearance = 18f,
            parallelGap = 30f,
            sideSlots = 2
        )

        assertEquals(listOf(-2f, 0f, 10f, 22f, 40f, 60f, 78f, 90f, 100f, 102f), coordinates)
    }
}
