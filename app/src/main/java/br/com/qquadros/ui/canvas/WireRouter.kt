package br.com.qquadros.ui.canvas

import android.graphics.PointF
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

/**
 * Calcula rotas ortogonais no espaço lógico do quadro.
 *
 * A busca avalia rotas em L e rotas com dois desvios. Obstáculos recebem margem
 * de segurança; caminhos já existentes geram penalidade para incentivar lanes
 * paralelas separadas e evitar cruzamentos.
 */
internal object WireRouter {
    private const val CLEARANCE = 14f
    private const val PARALLEL_GAP = 28f
    private const val COLLISION_COST = 1_000_000f
    private const val CROSSING_COST = 80_000f

    fun route(
        start: PointF,
        end: PointF,
        obstacles: List<RectF>,
        existingRoutes: List<List<PointF>>
    ): WireRoute {
        val candidates = mutableListOf<List<PointF>>()
        candidates += simplify(listOf(start, PointF(end.x, start.y), end))
        candidates += simplify(listOf(start, PointF(start.x, end.y), end))

        val xLanes = buildList {
            add((start.x + end.x) / 2f)
            obstacles.forEach { add(it.left - CLEARANCE); add(it.right + CLEARANCE) }
            existingRoutes.flatten().forEach { add(it.x - PARALLEL_GAP); add(it.x + PARALLEL_GAP) }
        }.distinct().sortedBy { abs(it - (start.x + end.x) / 2f) }.take(42)

        val yLanes = buildList {
            add((start.y + end.y) / 2f)
            obstacles.forEach { add(it.top - CLEARANCE); add(it.bottom + CLEARANCE) }
            existingRoutes.flatten().forEach { add(it.y - PARALLEL_GAP); add(it.y + PARALLEL_GAP) }
        }.distinct().sortedBy { abs(it - (start.y + end.y) / 2f) }.take(42)

        for (x in xLanes) {
            candidates += simplify(
                listOf(start, PointF(x, start.y), PointF(x, end.y), end)
            )
        }
        for (y in yLanes) {
            candidates += simplify(
                listOf(start, PointF(start.x, y), PointF(end.x, y), end)
            )
        }
        for (x in xLanes) for (y in yLanes) {
            candidates += simplify(
                listOf(start, PointF(x, start.y), PointF(x, y), PointF(end.x, y), end)
            )
        }

        val best = candidates.minByOrNull { points ->
            score(points, obstacles, existingRoutes)
        } ?: listOf(start, PointF(end.x, start.y), end)

        val behind = (0 until best.lastIndex).filter { segmentIndex ->
            obstacles.any {
                segmentIntersectsRect(best[segmentIndex], best[segmentIndex + 1], it)
            }
        }.toSet()
        return WireRoute(best, behind)
    }

    private fun score(
        points: List<PointF>,
        obstacles: List<RectF>,
        existingRoutes: List<List<PointF>>
    ): Float {
        var total = 0f
        for (index in 0 until points.lastIndex) {
            val a = points[index]
            val b = points[index + 1]
            total += abs(b.x - a.x) + abs(b.y - a.y)
            if (obstacles.any { segmentIntersectsRect(a, b, it) }) total += COLLISION_COST
            existingRoutes.forEach { route ->
                for (otherIndex in 0 until route.lastIndex) {
                    val c = route[otherIndex]
                    val d = route[otherIndex + 1]
                    if (segmentsCross(a, b, c, d)) {
                        total += CROSSING_COST
                    } else {
                        val separation = parallelSeparation(a, b, c, d)
                        if (separation != null && separation < PARALLEL_GAP) {
                            // Não permite que dois trechos paralelos compartilhem
                            // a mesma faixa; cruzamentos ortogonais continuam válidos.
                            total += COLLISION_COST + (PARALLEL_GAP - separation) * 500f
                        }
                    }
                }
            }
        }
        total += (points.size - 2).coerceAtLeast(0) * 12f
        return total
    }

    private fun parallelSeparation(a: PointF, b: PointF, c: PointF, d: PointF): Float? {
        val firstHorizontal = abs(a.y - b.y) < .5f
        val secondHorizontal = abs(c.y - d.y) < .5f
        if (firstHorizontal && secondHorizontal) {
            val overlaps = maxOf(min(a.x, b.x), min(c.x, d.x)) <=
                minOf(maxOf(a.x, b.x), maxOf(c.x, d.x))
            if (overlaps) return abs(a.y - c.y)
        }
        val firstVertical = abs(a.x - b.x) < .5f
        val secondVertical = abs(c.x - d.x) < .5f
        if (firstVertical && secondVertical) {
            val overlaps = maxOf(min(a.y, b.y), min(c.y, d.y)) <=
                minOf(maxOf(a.y, b.y), maxOf(c.y, d.y))
            if (overlaps) return abs(a.x - c.x)
        }
        return null
    }

    private fun segmentsCross(a: PointF, b: PointF, c: PointF, d: PointF): Boolean {
        val abHorizontal = abs(a.y - b.y) < .5f
        val cdHorizontal = abs(c.y - d.y) < .5f
        if (abHorizontal && !cdHorizontal) {
            return c.x in min(a.x, b.x)..maxOf(a.x, b.x) &&
                a.y in min(c.y, d.y)..maxOf(c.y, d.y)
        }
        if (!abHorizontal && cdHorizontal) return segmentsCross(c, d, a, b)
        return false
    }

    private fun segmentIntersectsRect(a: PointF, b: PointF, rect: RectF): Boolean {
        if (abs(a.y - b.y) < .5f) {
            val y = a.y
            return y > rect.top && y < rect.bottom &&
                maxOf(min(a.x, b.x), rect.left) < minOf(maxOf(a.x, b.x), rect.right)
        }
        if (abs(a.x - b.x) < .5f) {
            val x = a.x
            return x > rect.left && x < rect.right &&
                maxOf(min(a.y, b.y), rect.top) < minOf(maxOf(a.y, b.y), rect.bottom)
        }
        return true
    }

    private fun simplify(points: List<PointF>): List<PointF> {
        val result = mutableListOf<PointF>()
        points.forEach { point ->
            if (result.isNotEmpty() &&
                abs(result.last().x - point.x) < .5f &&
                abs(result.last().y - point.y) < .5f
            ) return@forEach
            if (result.size >= 2) {
                val previous = result[result.lastIndex - 1]
                val last = result.last()
                val sameX = abs(previous.x - last.x) < .5f && abs(last.x - point.x) < .5f
                val sameY = abs(previous.y - last.y) < .5f && abs(last.y - point.y) < .5f
                if (sameX || sameY) result.removeAt(result.lastIndex)
            }
            result += PointF(point.x, point.y)
        }
        return result
    }
}

internal data class WireRoute(
    val points: List<PointF>,
    /** Índices dos segmentos que atravessam uma estrutura e devem ser tracejados. */
    val behindSegments: Set<Int> = emptySet()
)
