package br.com.qquadros.domain.docs

import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.BoardWire
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.LoadKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CircuitNumberingTest {

    private fun breaker(x: Float, rated: Int = 16) = BoardElement(
        type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = x, y = 0f, poles = 1, ratedCurrent = rated
    )

    private fun load(x: Float, power: Int = 100) = BoardElement(
        type = ElementType.LOAD, x = x, y = 100f, loadPowerW = power, loadKind = LoadKind.LIGHTING, poles = 1
    )

    private fun wire(from: BoardElement, to: BoardElement) = BoardWire(
        fromId = from.id, toId = to.id, fromContactIndex = 1, toContactIndex = 0
    )

    @Test fun numbers_circuits_sequentially() {
        val b1 = breaker(x = 0f)
        val l1 = load(x = 80f)
        val b2 = breaker(x = 200f)
        val l2 = load(x = 280f)
        val s = BoardScene(
            elements = listOf(b1, l1, b2, l2),
            wires = listOf(wire(b1, l1), wire(b2, l2))
        )
        val numbered = CircuitNumbering.number(s)
        assertEquals(2, numbered.size)
        assertEquals(1, numbered[0].number)
        assertEquals(2, numbered[1].number)
    }

    @Test fun orders_by_breaker_x_left_to_right() {
        val bRight = breaker(x = 400f)
        val lRight = load(x = 480f)
        val bLeft = breaker(x = 0f)
        val lLeft = load(x = 80f)
        val s = BoardScene(
            elements = listOf(bRight, lRight, bLeft, lLeft),
            wires = listOf(wire(bRight, lRight), wire(bLeft, lLeft))
        )
        val numbered = CircuitNumbering.number(s)
        assertEquals(1, numbered[0].number)
        assertEquals(bLeft.id, numbered[0].protection.id)
        assertEquals(2, numbered[1].number)
        assertEquals(bRight.id, numbered[1].protection.id)
    }

    @Test fun empty_scene_produces_empty_list() {
        assertTrue(CircuitNumbering.number(BoardScene()).isEmpty())
    }
}
