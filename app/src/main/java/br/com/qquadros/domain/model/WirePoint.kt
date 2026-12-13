package br.com.qquadros.domain.model

import kotlinx.serialization.Serializable

/** Ponto de uma polilinha de fiação (via point ou vértice de rota manual). */
@Serializable
data class WirePoint(val x: Float, val y: Float) {
    fun toPair(): Pair<Float, Float> = x to y
    companion object {
        fun from(pair: Pair<Float, Float>) = WirePoint(pair.first, pair.second)
    }
}
