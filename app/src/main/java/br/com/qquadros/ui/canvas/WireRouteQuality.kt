package br.com.qquadros.ui.canvas

import kotlin.math.max
import kotlin.math.min

/** Regras puras de qualidade do roteamento, compartilhadas com os testes JVM. */
internal object WireRouteQuality {
    fun antiZigZagPenalty(distanceSinceLastBend: Float, bendCost: Float): Float {
        if (distanceSinceLastBend >= 40f) return 0f
        val proximity = ((40f - max(0f, distanceSinceLastBend)) / 40f).coerceIn(0f, 1f)
        return bendCost * (1f + proximity)
    }

    fun shouldRetryRelaxed(pathLength: Float, manhattanDistance: Float): Boolean =
        manhattanDistance > 0.5f && pathLength > manhattanDistance * 1.4f

    fun cornerRadius(inLength: Float, outLength: Float): Float {
        val available = min(inLength, outLength)
        if (available < 28.6f) return 12f
        return min(18f, available * 0.42f).coerceAtLeast(12f)
    }
}

/** Conversão geométrica sem Android, para permitir teste JVM da compensação de escala. */
internal object DeviceGeometryMath {
    const val SCALE_X = 40f / 52f
    const val SCALE_Y = 184f / 82f

    fun preDistort(x: Float, y: Float): Pair<Float, Float> =
        (x / SCALE_X) to (y / SCALE_Y)

    fun afterCanvasScale(point: Pair<Float, Float>): Pair<Float, Float> =
        (point.first * SCALE_X) to (point.second * SCALE_Y)
}
