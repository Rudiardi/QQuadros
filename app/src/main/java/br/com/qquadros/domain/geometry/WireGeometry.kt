package br.com.qquadros.domain.geometry

import br.com.qquadros.domain.Units
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardWire
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Estimativa de comprimento de condutores para lista de materiais (BOM).
 *
 * O canvas roteia cabos ortogonalmente via A*. Reproduzir o caminho exato do A*
 * na BOM seria caro e instável (depende de obstáculos no momento do cálculo).
 * Aqui estimamos o comprimento mínimo típico: distância de Manhattan entre os
 * bornes de saída mais a folga (lead) frontal de cada borne.
 *
 * Quando o cabo possui dobra manual (bendX/bendY), somamos o percurso real
 * borne→dobra→borne, que é o comprimento efetivo daquele waypoint.
 *
 * IMPORTANTE: é uma ESTIMATIVA para orçamento de materiais. O roteador A* pode
 * produzir caminhos mais longos para desviar de obstáculos; o valor retornado é
 * o piso típico de um trajeto livre. Não use como medição fiscal ou de execução.
 */
object WireGeometry {
    private const val TERMINAL_LEAD_PX = 32f

    fun estimateLengthPx(wire: BoardWire, from: BoardElement, to: BoardElement): Float {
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
}
