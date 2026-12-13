package br.com.qquadros.domain.geometry

import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.ElementType
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Layout de encaixe em trilhos DIN e prevenção de sobreposição indevida.
 *
 * Lógica pura (sem android.*) para testes JVM. O canvas usa estas funções para
 * alinhar dispositivos/barramentos/dispositivos personalizados aos trilhos e
 * para detectar colisões horizontais entre elementos da mesma fileira.
 */
object RailLayout {

    /** Retorna o Y central do trilho mais próximo dentro do limite, ou null. */
    fun nearestRailCenterY(element: BoardElement, rails: List<BoardElement>, threshold: Float): Float? {
        if (element.type == ElementType.RAIL) return null
        val elementCenterY = element.y + BoardGeometry.heightOf(element) / 2f
        return rails
            .map { it.y + BoardGeometry.heightOf(it) / 2f }
            .filter { abs(it - elementCenterY) <= threshold }
            .minByOrNull { abs(it - elementCenterY) }
    }

    /** Y de topo alinhado ao trilho para que o centro do elemento coincida. */
    fun snapTopY(element: BoardElement, rails: List<BoardElement>, threshold: Float): Float? {
        val centerY = nearestRailCenterY(element, rails, threshold) ?: return null
        return centerY - BoardGeometry.heightOf(element) / 2f
    }

    /** Sobreposição horizontal entre dois elementos na mesma fileira (Y). */
    fun overlapsHorizontally(a: BoardElement, b: BoardElement): Boolean {
        val aRight = a.x + BoardGeometry.widthOf(a)
        val bRight = b.x + BoardGeometry.widthOf(b)
        return a.x < bRight && b.x < aRight
    }

    /** Sobreposição completa (horizontal E vertical) entre as caixas envolventes. */
    fun overlaps(a: BoardElement, b: BoardElement): Boolean {
        val aH = BoardGeometry.heightOf(a)
        val bH = BoardGeometry.heightOf(b)
        return overlapsHorizontally(a, b) &&
            a.y < b.y + bH && b.y < a.y + aH
    }

    /**
     * Encontra o primeiro X livre à direita de [element] que não sobreponha
     * nenhum dos [others] na mesma fileira, alinhado à grade modular.
     */
    fun resolveNonOverlappingX(element: BoardElement, others: List<BoardElement>, modulePx: Float = BoardGeometry.MODULE_PX): Float {
        val sameRow = others.filter { it.id != element.id && abs(it.y - element.y) < BoardGeometry.heightOf(element) / 2f }
        if (sameRow.isEmpty()) return element.x
        var candidate = element.x
        val widthPx = BoardGeometry.widthOf(element)
        var attempts = 0
        while (attempts < 64) {
            val test = element.copy(x = candidate)
            val collides = sameRow.any { overlapsHorizontally(test, it) }
            if (!collides) return candidate
            // empurra um módulo à direita do obstáculo mais próximo
            val blocker = sameRow.filter { it.x + BoardGeometry.widthOf(it) > candidate }
                .minByOrNull { it.x }
            candidate = ((blocker!!.x + BoardGeometry.widthOf(blocker) + modulePx) / modulePx).roundToInt() * modulePx
            attempts++
        }
        return candidate
    }

    /** Comprimento em mm de um trilho a partir da contagem de módulos. */
    fun modulesToMm(modules: Int): Int = (modules * 17.5f).roundToInt()

    /** Contagem de módulos a partir do comprimento em mm. */
    fun mmToModules(mm: Int): Int = (mm / 17.5f).roundToInt().coerceIn(1, 57)
}
