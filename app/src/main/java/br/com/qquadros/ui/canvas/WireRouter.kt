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
    private const val BEND_COST = 68f
    private const val CROSSING_COST = 12_000f
    private const val OVERLAP_COST = 18_000f
    private const val CLOSE_PARALLEL_COST = 11_500f
    private const val OBSTACLE_EDGE_MARGIN = 9f
    private const val CLOSE_WIRE_DISTANCE = 6f
    private const val MIN_PARALLEL_SEPARATION = 12f
    private const val CHANNEL_COST_FACTOR = 0.55f
    private const val OUTSIDE_CHANNEL_COST_FACTOR = 1.18f
    private const val CLOSE_OBSTACLE_DISTANCE = 6f
    private const val OBSTACLE_PROXIMITY_COST = 420f
    private const val CROSSING_CLUSTER_DISTANCE = 30f
    private const val CROSSING_CLUSTER_COST = 6_500f

    private data class State(val node: Int, val direction: Int, val distanceSinceBend: Int)
    private data class QueueEntry(val state: State, val cost: Float, val estimate: Float)

    fun route(
        start: PointF,
        end: PointF,
        obstacles: List<RectF>,
        existingRoutes: List<List<PointF>>,
        checkCancelled: () -> Unit = {}
    ): WireRoute {
        checkCancelled()
        // Pré-calcula segmentos e cruzamentos uma vez; a busca relaxada reutiliza ambos.
        val existingSegments = existingRoutes.flatMap { route -> route.zipWithNext() }
        // Prioriza reta ou um único cotovelo quando o trajeto está livre.
        // Isso evita construir a grade A* e procurar cruzamentos nos casos comuns.
        quickRoute(start, end, obstacles, existingRoutes, existingSegments, checkCancelled)?.let { return it }
        val existingCrossings = findCrossings(existingRoutes)
        val first = routeInternal(
            start, end, obstacles, existingRoutes, existingSegments, existingCrossings, checkCancelled, relaxed = false
        )
        val manhattan = abs(end.x - start.x) + abs(end.y - start.y)
        if (!WireRouteQuality.shouldRetryRelaxed(pathLength(first.points), manhattan)) return first
        val relaxed = routeInternal(
            start, end, obstacles, existingRoutes, existingSegments, existingCrossings, checkCancelled, relaxed = true
        )
        return if (pathLength(relaxed.points) < pathLength(first.points)) relaxed else first
    }

    private fun quickRoute(
        start: PointF,
        end: PointF,
        obstacles: List<RectF>,
        existingRoutes: List<List<PointF>>,
        existingSegments: List<Pair<PointF, PointF>>,
        checkCancelled: () -> Unit
    ): WireRoute? {
        val candidates = if (abs(start.x - end.x) < .5f || abs(start.y - end.y) < .5f) {
            listOf(listOf(start, end))
        } else listOf(
            listOf(start, PointF(end.x, start.y), end),
            listOf(start, PointF(start.x, end.y), end)
        )
        val valid = candidates.map(::simplify).filter { path ->
            checkCancelled()
            path.zipWithNext().all { (a, b) ->
                obstacles.none { segmentIntersectsRect(a, b, it) } &&
                    existingSegments.none { (c, d) ->
                        segmentsCross(a, b, c, d) ||
                            (parallelSeparation(a, b, c, d)?.let { it < MIN_PARALLEL_SEPARATION } == true)
                    }
            }
        }
        return valid.minByOrNull(::pathLength)?.let { WireRoute(it) }
    }

    private fun routeInternal(
        start: PointF,
        end: PointF,
        obstacles: List<RectF>,
        existingRoutes: List<List<PointF>>,
        existingSegments: List<Pair<PointF, PointF>>,
        existingCrossings: List<PointF>,
        checkCancelled: () -> Unit,
        relaxed: Boolean
    ): WireRoute {
        // Afastamento externo da carcaça: evita condutores colados à borda do módulo.
        val safeObstacles = obstacles.map { RectF(it).apply { inset(-OBSTACLE_EDGE_MARGIN, -OBSTACLE_EDGE_MARGIN) } }
        // Canais horizontais inferidos pelas folgas entre faixas Y de componentes.
        // Cada linha central vira uma coordenada candidata para o A*.
        val horizontalChannels = detectHorizontalChannels(safeObstacles)
        fun buildCoordinates(sideSlots: Int): Pair<List<Float>, List<Float>> {
            val xs = buildAxisCoordinates(
                start.x, end.x,
                safeObstacles.map { it.left to it.right },
                existingRoutes.flatMap { route -> route.map { it.x } },
                CLEARANCE, PARALLEL_GAP, sideSlots
            )
            val ys = buildAxisCoordinates(
                start.y, end.y,
                safeObstacles.map { it.top to it.bottom },
                existingRoutes.flatMap { route -> route.map { it.y } },
                CLEARANCE, PARALLEL_GAP, sideSlots,
                extraCoordinates = horizontalChannels
            )
            return xs to ys
        }
        var (xs, ys) = buildCoordinates(4)
        // Em cenas densas, reduz as faixas laterais antes de construir os nós.
        if (xs.size.toLong() * ys.size.toLong() > 6_000L) {
            val reduced = buildCoordinates(2)
            xs = reduced.first
            ys = reduced.second
        }

        if (xs.isEmpty() || ys.isEmpty()) return fallback(start, end, safeObstacles)
        val nx = xs.size
        val ny = ys.size
        val nodeCount = nx * ny
        // Limite de segurança para evitar explosão quadrática da grade em quadros densos.
        if (nodeCount > 24_000) return fallback(start, end, safeObstacles)
        val blocked = BooleanArray(nodeCount)
        fun nodeIndex(ix: Int, iy: Int) = iy * nx + ix
        fun point(index: Int) = PointF(xs[index % nx], ys[index / nx])
        val startX = nearestIndex(xs, start.x)
        val startY = nearestIndex(ys, start.y)
        val endX = nearestIndex(xs, end.x)
        val endY = nearestIndex(ys, end.y)
        val startNode = nodeIndex(startX, startY)
        val endNode = nodeIndex(endX, endY)

        for (iy in 0 until ny) {
            if (iy % 8 == 0) checkCancelled()
            for (ix in 0 until nx) {
                val index = nodeIndex(ix, iy)
                if (index == startNode || index == endNode) continue
                val p = point(index)
                blocked[index] = safeObstacles.any { p.x > it.left + .5f && p.x < it.right - .5f &&
                    p.y > it.top + .5f && p.y < it.bottom - .5f }
            }
        }

        fun canMove(from: Int, to: Int): Boolean {
            if (blocked[to]) return false
            return safeObstacles.none { segmentIntersectsRect(point(from), point(to), it) }
        }

        // Se existe um canal diretamente na direção do destino e a descida vertical
        // está livre, prioriza sair do borne em linha reta antes da primeira curva.
        val directChannel = horizontalChannels
            .filter { channel ->
                (channel - start.y) * (end.y - start.y) >= 0f &&
                    abs(channel - start.y) <= abs(end.y - start.y) &&
                    safeObstacles.none { segmentIntersectsRect(start, PointF(start.x, channel), it) }
            }
            .minByOrNull { abs(it - start.y) }
        val preferredInitialDirection = when {
            directChannel == null -> 0
            directChannel < start.y -> 3
            directChannel > start.y -> 4
            else -> 0
        }

        fun edgeCost(a: PointF, b: PointF): Float {
            val length = abs(b.x - a.x) + abs(b.y - a.y)
            val isHorizontal = abs(a.y - b.y) < .5f
            val inChannel = isHorizontal && horizontalChannels.any { abs(it - a.y) < .5f }
            val baseCost = length * if (inChannel) CHANNEL_COST_FACTOR else OUTSIDE_CHANNEL_COST_FACTOR
            var penalty = 0f
            existingSegments.forEach { (c, d) ->
                if (segmentsCross(a, b, c, d)) {
                    val crossing = crossingPoint(a, b, c, d)
                    penalty += if (relaxed) 700f else CROSSING_COST
                    if (crossing != null && existingCrossings.any {
                            kotlin.math.hypot((it.x - crossing.x).toDouble(), (it.y - crossing.y).toDouble()) < CROSSING_CLUSTER_DISTANCE
                        }) penalty += if (relaxed) 800f else CROSSING_CLUSTER_COST
                } else {
                    val separation = parallelSeparation(a, b, c, d)
                    if (separation != null && separation < PARALLEL_GAP) {
                        val overlap = overlapLength(a, b, c, d)
                        penalty += when {
                            separation < CLOSE_WIRE_DISTANCE ->
                                (if (relaxed) 1_800f else OVERLAP_COST) + overlap * 8f
                            separation < MIN_PARALLEL_SEPARATION ->
                                if (relaxed) 8_500f else 24_000f
                            else ->
                                (if (relaxed) 1_200f else CLOSE_PARALLEL_COST) + (PARALLEL_GAP - separation) * 28f
                        }
                    }
                }
            }
            safeObstacles.forEach { obstacle ->
                val clearance = segmentClearance(a, b, obstacle)
                if (clearance != null && clearance < CLOSE_OBSTACLE_DISTANCE) {
                    penalty += (CLOSE_OBSTACLE_DISTANCE - clearance) * OBSTACLE_PROXIMITY_COST
                }
            }
            return baseCost + penalty
        }

        fun heuristic(node: Int): Float {
            val p = point(node)
            return (abs(end.x - p.x) + abs(end.y - p.y)) * CHANNEL_COST_FACTOR
        }

        val queue = PriorityQueue<QueueEntry>(compareBy<QueueEntry> { it.estimate }.thenBy { it.cost }
            .thenBy { it.state.node }.thenBy { it.state.direction }.thenBy { it.state.distanceSinceBend })
        val distances = HashMap<State, Float>()
        val previous = HashMap<State, State>()
        val initial = State(startNode, 0, 8)
        distances[initial] = 0f
        queue.add(QueueEntry(initial, 0f, heuristic(startNode)))
        var goal: State? = null

        var expandedNodes = 0
        while (queue.isNotEmpty()) {
            if (++expandedNodes % 64 == 0) checkCancelled()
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
                if (ix + 1 < nx) add(nodeIndex(ix + 1, iy) to 2)
                if (iy > 0) add(nodeIndex(ix, iy - 1) to 3)
                if (iy + 1 < ny) add(nodeIndex(ix, iy + 1) to 4)
            }
            for ((nextNode, direction) in neighbors) {
                if (!canMove(current.state.node, nextNode)) continue
                val a = point(current.state.node)
                val b = point(nextNode)
                val turned = current.state.direction != 0 &&
                    ((current.state.direction <= 2) != (direction <= 2))
                val reversed = current.state.direction != 0 && when (current.state.direction) {
                    1 -> direction == 2; 2 -> direction == 1; 3 -> direction == 4; 4 -> direction == 3; else -> false
                }
                val bend = if (turned) {
                    if (relaxed) BEND_COST * .35f else WireRouteQuality.antiZigZagPenalty(current.state.distanceSinceBend * 5f, BEND_COST)
                } else 0f
                val uTurn = if (reversed) BEND_COST * 2f else 0f
                val segmentLength = abs(b.x - a.x) + abs(b.y - a.y)
                val distanceSinceBend = if (turned) 0 else (current.state.distanceSinceBend + (segmentLength / 5f).toInt()).coerceAtMost(8)
                val straightLeadPenalty = if (current.state.node == startNode && preferredInitialDirection != 0 && direction != preferredInitialDirection) 5_000f else 0f
                val nextCost = current.cost + edgeCost(a, b) + bend + uTurn + straightLeadPenalty
                val nextState = State(nextNode, direction, distanceSinceBend)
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
        val path = smoothCloseZigZags(simplify(reversed.asReversed()), safeObstacles)
        val behind = (0 until path.lastIndex).filter { i ->
            safeObstacles.any { segmentIntersectsRect(path[i], path[i + 1], it) }
        }.toSet()
        return WireRoute(path, behind)
    }

    private fun pathLength(points: List<PointF>): Float =
        points.zipWithNext().sumOf { (a, b) -> (abs(b.x - a.x) + abs(b.y - a.y)).toDouble() }.toFloat()

    private fun segmentClearance(a: PointF, b: PointF, rect: RectF): Float? {
        if (abs(a.y - b.y) < .5f) {
            val overlaps = max(min(a.x, b.x), rect.left) <= min(max(a.x, b.x), rect.right)
            if (!overlaps) return null
            return when {
                a.y < rect.top -> rect.top - a.y
                a.y > rect.bottom -> a.y - rect.bottom
                else -> 0f
            }
        }
        if (abs(a.x - b.x) < .5f) {
            val overlaps = max(min(a.y, b.y), rect.top) <= min(max(a.y, b.y), rect.bottom)
            if (!overlaps) return null
            return when {
                a.x < rect.left -> rect.left - a.x
                a.x > rect.right -> a.x - rect.right
                else -> 0f
            }
        }
        return 0f
    }

    private fun crossingPoint(a: PointF, b: PointF, c: PointF, d: PointF): PointF? {
        val aHorizontal = abs(a.y - b.y) < .5f
        val cHorizontal = abs(c.y - d.y) < .5f
        if (aHorizontal == cHorizontal) return null
        val h1 = if (aHorizontal) a to b else c to d
        val v1 = if (aHorizontal) c to d else a to b
        val x = v1.first.x
        val y = h1.first.y
        return if (x >= min(h1.first.x, h1.second.x) && x <= max(h1.first.x, h1.second.x) &&
            y >= min(v1.first.y, v1.second.y) && y <= max(v1.first.y, v1.second.y)
        ) PointF(x, y) else null
    }

    private fun findCrossings(routes: List<List<PointF>>): List<PointF> {
        val result = mutableListOf<PointF>()
        for (i in routes.indices) for (j in i + 1 until routes.size) {
            routes[i].zipWithNext().forEach { (a, b) ->
                routes[j].zipWithNext().forEach { (c, d) ->
                    crossingPoint(a, b, c, d)?.let(result::add)
                }
            }
        }
        return result
    }

    /** Remove S-bends curtos quando um único cotovelo cabe sem tocar obstáculos. */
    private fun smoothCloseZigZags(points: List<PointF>, obstacles: List<RectF>): List<PointF> {
        val result = points.map { PointF(it.x, it.y) }.toMutableList()
        var index = 1
        while (index + 2 < result.size) {
            val a = result[index - 1]
            val b = result[index]
            val c = result[index + 1]
            val d = result[index + 2]
            val separation = abs(c.x - b.x) + abs(c.y - b.y)
            val firstHorizontal = abs(a.y - b.y) < .5f
            val lastHorizontal = abs(c.y - d.y) < .5f
            val isS = firstHorizontal == lastHorizontal && separation < 40f
            if (!isS) { index++; continue }
            val candidates = listOf(PointF(a.x, d.y), PointF(d.x, a.y))
                .distinctBy { (it.x * 10).toInt() to (it.y * 10).toInt() }
                .filter { elbow ->
                    val segments = listOf(a to elbow, elbow to d)
                    segments.all { (p, q) -> obstacles.none { segmentIntersectsRect(p, q, it) } }
                }
            val best = candidates.minByOrNull { elbow ->
                abs(elbow.x - a.x) + abs(elbow.y - a.y) + abs(d.x - elbow.x) + abs(d.y - elbow.y)
            }
            if (best != null) {
                result.removeAt(index + 1)
                result.removeAt(index)
                if (abs(best.x - a.x) > .5f && abs(best.y - a.y) > .5f) result.add(index, best)
                index = max(1, index - 1)
            } else index++
        }
        return simplify(result)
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
