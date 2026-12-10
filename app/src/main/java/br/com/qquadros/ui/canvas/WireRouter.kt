package br.com.qquadros.ui.canvas

import android.graphics.PointF
import android.graphics.RectF
import java.util.PriorityQueue
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Roteador ortogonal por grade de visibilidade e busca A*.
 *
 * A grade não é uniforme: suas linhas passam pelos terminais, limites dos obstáculos
 * e faixas paralelas dos cabos existentes. O estado da busca inclui a direção de entrada,
 * permitindo penalizar curvas sem sacrificar a menor distância Manhattan.
 */
internal object WireRouter {
    private const val CLEARANCE = 18f
    private const val PARALLEL_GAP = 30f
    private const val BEND_COST = 42f
    private const val CROSSING_COST = 12_000f
    private const val OVERLAP_COST = 18_000f
    private const val CLOSE_PARALLEL_COST = 11_500f
    private const val OBSTACLE_EDGE_MARGIN = 9f
    private const val CLOSE_WIRE_DISTANCE = 6f
    private const val CHANNEL_COST_FACTOR = 0.55f
    private const val OUTSIDE_CHANNEL_COST_FACTOR = 1.18f

    private data class State(val node: Int, val direction: Int)
    private data class QueueEntry(val state: State, val cost: Float, val estimate: Float)

    fun route(
        start: PointF,
        end: PointF,
        obstacles: List<RectF>,
        existingRoutes: List<List<PointF>>
    ): WireRoute {
        // Afastamento externo da carcaça: evita condutores colados à borda do módulo.
        val safeObstacles = obstacles.map { RectF(it).apply { inset(-OBSTACLE_EDGE_MARGIN, -OBSTACLE_EDGE_MARGIN) } }
        // Canais horizontais inferidos pelas folgas entre faixas Y de componentes.
        // Cada linha central vira uma coordenada candidata para o A*.
        val horizontalChannels = detectHorizontalChannels(safeObstacles)
        val xs = buildList {
            add(start.x); add(end.x)
            safeObstacles.forEach { rect ->
                add(rect.left - CLEARANCE); add(rect.right + CLEARANCE)
                add(rect.left); add(rect.right)
            }
            existingRoutes.forEach { route ->
                route.forEach { point ->
                    add(point.x); add(point.x - PARALLEL_GAP); add(point.x + PARALLEL_GAP)
                }
            }
        }.sorted().distinctBy { (it * 10f).toInt() }
        val ys = buildList {
            add(start.y); add(end.y)
            safeObstacles.forEach { rect ->
                add(rect.top - CLEARANCE); add(rect.bottom + CLEARANCE)
                add(rect.top); add(rect.bottom)
            }
            horizontalChannels.forEach(::add)
            existingRoutes.forEach { route ->
                route.forEach { point ->
                    add(point.y); add(point.y - PARALLEL_GAP); add(point.y + PARALLEL_GAP)
                }
            }
        }.sorted().distinctBy { (it * 10f).toInt() }

        if (xs.isEmpty() || ys.isEmpty()) return fallback(start, end, safeObstacles)
        val nx = xs.size
        val ny = ys.size
        val nodeCount = nx * ny
        val blocked = BooleanArray(nodeCount)
        fun nodeIndex(ix: Int, iy: Int) = iy * nx + ix
        fun point(index: Int) = PointF(xs[index % nx], ys[index / nx])
        val startX = nearestIndex(xs, start.x)
        val startY = nearestIndex(ys, start.y)
        val endX = nearestIndex(xs, end.x)
        val endY = nearestIndex(ys, end.y)
        val startNode = nodeIndex(startX, startY)
        val endNode = nodeIndex(endX, endY)

        for (iy in 0 until ny) for (ix in 0 until nx) {
            val index = nodeIndex(ix, iy)
            if (index == startNode || index == endNode) continue
            val p = point(index)
            blocked[index] = safeObstacles.any { p.x > it.left + .5f && p.x < it.right - .5f &&
                p.y > it.top + .5f && p.y < it.bottom - .5f }
        }

        fun canMove(from: Int, to: Int): Boolean {
            if (blocked[to]) return false
            return safeObstacles.none { segmentIntersectsRect(point(from), point(to), it) }
        }

        fun edgeCost(a: PointF, b: PointF): Float {
            val length = abs(b.x - a.x) + abs(b.y - a.y)
            val isHorizontal = abs(a.y - b.y) < .5f
            val inChannel = isHorizontal && horizontalChannels.any { abs(it - a.y) < .5f }
            val baseCost = length * if (inChannel) CHANNEL_COST_FACTOR else OUTSIDE_CHANNEL_COST_FACTOR
            var penalty = 0f
            existingRoutes.forEach { route ->
                route.zipWithNext().forEach { (c, d) ->
                    if (segmentsCross(a, b, c, d)) {
                        penalty += CROSSING_COST
                    } else {
                        val separation = parallelSeparation(a, b, c, d)
                        if (separation != null && separation < PARALLEL_GAP) {
                            val overlap = overlapLength(a, b, c, d)
                            penalty += if (separation < CLOSE_WIRE_DISTANCE) {
                                OVERLAP_COST + overlap * 8f
                            } else {
                                CLOSE_PARALLEL_COST + (PARALLEL_GAP - separation) * 28f
                            }
                        }
                    }
                }
            }
            return baseCost + penalty
        }

        fun heuristic(node: Int): Float {
            val p = point(node)
            return (abs(end.x - p.x) + abs(end.y - p.y)) * CHANNEL_COST_FACTOR
        }

        val queue = PriorityQueue<QueueEntry>(compareBy<QueueEntry> { it.estimate }.thenBy { it.cost }
            .thenBy { it.state.node }.thenBy { it.state.direction })
        val distances = HashMap<State, Float>()
        val previous = HashMap<State, State>()
        val initial = State(startNode, 0)
        distances[initial] = 0f
        queue.add(QueueEntry(initial, 0f, heuristic(startNode)))
        var goal: State? = null

        while (queue.isNotEmpty()) {
            val current = queue.poll()
            if (current.cost > (distances[current.state] ?: Float.POSITIVE_INFINITY) + .01f) continue
            if (current.state.node == endNode) {
                goal = current.state
                break
            }
            val ix = current.state.node % nx
            val iy = current.state.node / nx
            val neighbors = buildList {
                if (ix > 0) add(nodeIndex(ix - 1, iy) to 1)
                if (ix + 1 < nx) add(nodeIndex(ix + 1, iy) to 1)
                if (iy > 0) add(nodeIndex(ix, iy - 1) to 2)
                if (iy + 1 < ny) add(nodeIndex(ix, iy + 1) to 2)
            }
            for ((nextNode, direction) in neighbors) {
                if (!canMove(current.state.node, nextNode)) continue
                val a = point(current.state.node)
                val b = point(nextNode)
                val bend = if (current.state.direction != 0 && current.state.direction != direction) BEND_COST else 0f
                val nextCost = current.cost + edgeCost(a, b) + bend
                val nextState = State(nextNode, direction)
                if (nextCost + .01f < (distances[nextState] ?: Float.POSITIVE_INFINITY)) {
                    distances[nextState] = nextCost
                    previous[nextState] = current.state
                    queue.add(QueueEntry(nextState, nextCost, nextCost + heuristic(nextNode)))
                }
            }
        }

        val finalState = goal ?: return fallback(start, end, safeObstacles)
        val reversed = mutableListOf<PointF>()
        var cursor: State? = finalState
        while (cursor != null) {
            reversed += point(cursor.node)
            cursor = previous[cursor]
        }
        val path = simplify(reversed.asReversed())
        val behind = (0 until path.lastIndex).filter { i ->
            safeObstacles.any { segmentIntersectsRect(path[i], path[i + 1], it) }
        }.toSet()
        return WireRoute(path, behind)
    }

    /**
     * Agrupa retângulos que pertencem à mesma fileira e encontra o centro das
     * folgas horizontais entre elas. Inclui corredor de saída abaixo da última.
     */
    private fun detectHorizontalChannels(obstacles: List<RectF>): List<Float> {
        if (obstacles.isEmpty()) return emptyList()
        val sorted = obstacles.sortedWith(compareBy<RectF> { it.top }.thenBy { it.left })
        val rows = mutableListOf<RectF>()
        sorted.forEach { rect ->
            val row = rows.lastOrNull()
            if (row != null && rect.top <= row.bottom + 24f) {
                row.union(rect)
            } else {
                rows += RectF(rect)
            }
        }
        val channels = mutableListOf<Float>()
        rows.zipWithNext().forEach { (upper, lower) ->
            val gap = lower.top - upper.bottom
            if (gap >= 24f) channels += (upper.bottom + lower.top) / 2f
        }
        val last = rows.last()
        channels += last.bottom + max(CLEARANCE, 28f)
        return channels.distinct().sorted()
    }

    private fun fallback(start: PointF, end: PointF, obstacles: List<RectF>): WireRoute {
        val candidates = listOf(
            listOf(PointF(start.x, start.y), PointF(end.x, start.y), PointF(end.x, end.y)),
            listOf(PointF(start.x, start.y), PointF(start.x, end.y), PointF(end.x, end.y))
        )
        val best = candidates.minByOrNull { path ->
            path.zipWithNext().sumOf { (a, b) ->
                (abs(b.x - a.x) + abs(b.y - a.y) +
                    if (obstacles.any { segmentIntersectsRect(a, b, it) }) 1_000_000f else 0f).toDouble()
            }
        } ?: candidates.first()
        val clean = simplify(best)
        val behind = (0 until clean.lastIndex).filter { i ->
            obstacles.any { segmentIntersectsRect(clean[i], clean[i + 1], it) }
        }.toSet()
        return WireRoute(clean, behind)
    }

    private fun nearestIndex(values: List<Float>, target: Float): Int =
        values.indices.minByOrNull { abs(values[it] - target) } ?: 0

    private fun overlapLength(a: PointF, b: PointF, c: PointF, d: PointF): Float {
        val horizontal = abs(a.y - b.y) < .5f && abs(c.y - d.y) < .5f
        return if (horizontal) {
            (min(max(a.x, b.x), max(c.x, d.x)) - max(min(a.x, b.x), min(c.x, d.x))).coerceAtLeast(0f)
        } else {
            (min(max(a.y, b.y), max(c.y, d.y)) - max(min(a.y, b.y), min(c.y, d.y))).coerceAtLeast(0f)
        }
    }

    private fun parallelSeparation(a: PointF, b: PointF, c: PointF, d: PointF): Float? {
        val firstHorizontal = abs(a.y - b.y) < .5f
        val secondHorizontal = abs(c.y - d.y) < .5f
        if (firstHorizontal && secondHorizontal) {
            val overlaps = max(min(a.x, b.x), min(c.x, d.x)) <= min(max(a.x, b.x), max(c.x, d.x))
            if (overlaps) return abs(a.y - c.y)
        }
        val firstVertical = abs(a.x - b.x) < .5f
        val secondVertical = abs(c.x - d.x) < .5f
        if (!firstHorizontal && !secondHorizontal && firstVertical && secondVertical) {
            val overlaps = max(min(a.y, b.y), min(c.y, d.y)) <= min(max(a.y, b.y), max(c.y, d.y))
            if (overlaps) return abs(a.x - c.x)
        }
        return null
    }

    private fun segmentsCross(a: PointF, b: PointF, c: PointF, d: PointF): Boolean {
        val abHorizontal = abs(a.y - b.y) < .5f
        val cdHorizontal = abs(c.y - d.y) < .5f
        if (abHorizontal && !cdHorizontal) {
            val x = c.x
            val y = a.y
            return x > min(a.x, b.x) + .5f && x < max(a.x, b.x) - .5f &&
                y > min(c.y, d.y) + .5f && y < max(c.y, d.y) - .5f
        }
        if (!abHorizontal && cdHorizontal) return segmentsCross(c, d, a, b)
        return false
    }

    private fun segmentIntersectsRect(a: PointF, b: PointF, rect: RectF): Boolean {
        if (abs(a.y - b.y) < .5f) {
            val y = a.y
            return y > rect.top + .5f && y < rect.bottom - .5f &&
                max(min(a.x, b.x), rect.left) < min(max(a.x, b.x), rect.right)
        }
        if (abs(a.x - b.x) < .5f) {
            val x = a.x
            return x > rect.left + .5f && x < rect.right - .5f &&
                max(min(a.y, b.y), rect.top) < min(max(a.y, b.y), rect.bottom)
        }
        return true
    }

    private fun simplify(points: List<PointF>): List<PointF> {
        val result = mutableListOf<PointF>()
        points.forEach { p ->
            if (result.isNotEmpty() && abs(result.last().x - p.x) < .5f && abs(result.last().y - p.y) < .5f) return@forEach
            if (result.size >= 2) {
                val a = result[result.lastIndex - 1]
                val b = result.last()
                if ((abs(a.x - b.x) < .5f && abs(b.x - p.x) < .5f) ||
                    (abs(a.y - b.y) < .5f && abs(b.y - p.y) < .5f)
                ) result.removeAt(result.lastIndex)
            }
            result += PointF(p.x, p.y)
        }
        return result
    }
}

internal data class WireRoute(
    val points: List<PointF>,
    /** Índices dos segmentos que atravessam uma estrutura e devem ser tracejados. */
    val behindSegments: Set<Int> = emptySet()
)
