package br.com.qquadros.domain.geometry

import br.com.qquadros.domain.model.WirePoint
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

object Polyline {

    fun length(points: List<Pair<Float, Float>>): Float {
        if (points.size < 2) return 0f
        return points.zipWithNext().sumOf { (a, b) ->
            hypot((b.first - a.first).toDouble(), (b.second - a.second).toDouble())
        }.toFloat()
    }

    @JvmName("lengthWirePoints")
    fun length(points: List<WirePoint>): Float = length(points.map { it.toPair() })

    fun pointAt(points: List<Pair<Float, Float>>, t: Float): Pair<Float, Float> {
        if (points.isEmpty()) return 0f to 0f
        if (points.size == 1) return points[0]
        val clamped = t.coerceIn(0f, 1f)
        val total = length(points)
        if (total <= 0f) return points.first()
        var target = total * clamped
        for (i in 0 until points.lastIndex) {
            val a = points[i]
            val b = points[i + 1]
            val segLen = hypot((b.first - a.first).toDouble(), (b.second - a.second).toDouble()).toFloat()
            if (segLen <= 0f) continue
            if (target <= segLen) {
                val f = target / segLen
                return (a.first + (b.first - a.first) * f) to (a.second + (b.second - a.second) * f)
            }
            target -= segLen
        }
        return points.last()
    }

    fun segmentHitsBox(
        a: Pair<Float, Float>,
        b: Pair<Float, Float>,
        left: Float, top: Float, right: Float, bottom: Float
    ): Boolean {
        val horizontal = kotlin.math.abs(a.second - b.second) < 0.5f
        val vertical = kotlin.math.abs(a.first - b.first) < 0.5f
        if (horizontal) {
            val y = a.second
            if (y < top || y > bottom) return false
            val xMin = min(a.first, b.first)
            val xMax = max(a.first, b.first)
            return xMax >= left && xMin <= right
        }
        if (vertical) {
            val x = a.first
            if (x < left || x > right) return false
            val yMin = min(a.second, b.second)
            val yMax = max(a.second, b.second)
            return yMax >= top && yMin <= bottom
        }
        val xMin = min(a.first, b.first)
        val xMax = max(a.first, b.first)
        val yMin = min(a.second, b.second)
        val yMax = max(a.second, b.second)
        return xMax >= left && xMin <= right && yMax >= top && yMin <= bottom
    }

    fun simplify(points: List<Pair<Float, Float>>): List<Pair<Float, Float>> {
        if (points.size <= 2) return points
        val result = mutableListOf(points.first())
        for (i in 1 until points.lastIndex) {
            val prev = result.last()
            val curr = points[i]
            val next = points[i + 1]
            val collinear = (kotlin.math.abs(curr.first - prev.first) < 0.5f && kotlin.math.abs(curr.first - next.first) < 0.5f) ||
                (kotlin.math.abs(curr.second - prev.second) < 0.5f && kotlin.math.abs(curr.second - next.second) < 0.5f)
            if (!collinear) result += curr
        }
        result += points.last()
        return result
    }
}
