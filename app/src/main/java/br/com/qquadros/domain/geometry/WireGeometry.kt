package br.com.qquadros.domain.geometry

import br.com.qquadros.domain.Units
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardWire
import br.com.qquadros.domain.model.WirePoint
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Estimativa de comprimento de condutores para BOM.
 *
 * - Rota manual (manualRoute=true): soma os terminais + via points exatamente.
 * - Rota com dobra (bendX/bendY): percurso borne→dobra→borne.
 * - Rota A* automática: distância de Manhattan + folga de borne (piso típico).
 *
 * ESTIMATIVA para orçamento; o A* real pode produzir caminhos mais longos.
 */
object WireGeometry {
    private const val TERMINAL_LEAD_PX = 32f

    fun estimateLengthPx(wire: BoardWire, from: BoardElement, to: BoardElement): Float {
        // Rota manual: polilinha exata (terminais + via).
        if (wire.manualRoute && wire.via.isNotEmpty()) {
            val a = BoardGeometry.terminalPointLocal(from, wire.fromContactIndex)
            val b = BoardGeometry.terminalPointLocal(to, wire.toContactIndex)
            val path = listOf(a) + wire.via.map { it.toPair() } + listOf(b)
            return Polyline.length(path) + TERMINAL_LEAD_PX * 2f
        }
        // Via points sem manualRoute: soma o caminho via.
        if (wire.via.isNotEmpty()) {
            val a = BoardGeometry.terminalPointLocal(from, wire.fromContactIndex)
            val b = BoardGeometry.terminalPointLocal(to, wire.toContactIndex)
            val path = listOf(a) + wire.via.map { it.toPair() } + listOf(b)
            return Polyline.length(path) + TERMINAL_LEAD_PX * 2f
        }
        // Dobra manual única.
        val a = BoardGeometry.terminalPointLocal(from, wire.fromContactIndex)
        val b = BoardGeometry.terminalPointLocal(to, wire.toContactIndex)
        val bendX = wire.bendX
        val bendY = wire.bendY
        val bodyLength = if (bendX != null && bendY != null) {
            (hypot((bendX - a.first).toDouble(), (bendY - a.second).toDouble()) +
                hypot((b.first - bendX).toDouble(), (b.second - bendY).toDouble())).toFloat()
        } else {
            abs(b.first - a.first) + abs(b.second - a.second)
        }
        return bodyLength + TERMINAL_LEAD_PX * 2f
    }

    fun estimateLengthMeters(wire: BoardWire, from: BoardElement, to: BoardElement): Float =
        Units.pxToMeters(estimateLengthPx(wire, from, to))

    /** Pontos da polilinha do fio para desenho/anilha. */
    fun wirePath(wire: BoardWire, from: BoardElement, to: BoardElement): List<Pair<Float, Float>> {
        val a = BoardGeometry.terminalPointLocal(from, wire.fromContactIndex)
        val b = BoardGeometry.terminalPointLocal(to, wire.toContactIndex)
        return if (wire.via.isNotEmpty() || wire.manualRoute) {
            listOf(a) + wire.via.map { it.toPair() } + listOf(b)
        } else if (wire.bendX != null && wire.bendY != null) {
            listOf(a, wire.bendX!! to wire.bendY!!, b)
        } else {
            listOf(a, b)
        }
    }
}
