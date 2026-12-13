package br.com.qquadros.domain.geometry

import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import kotlin.math.cos
import kotlin.math.sin

/**
 * Fonte única de geometria do quadro. Sem dependência de android.* — pode ser
 * usada em testes JVM, no canvas, no BOM, no PDF e na vista 3D.
 *
 * Os valores são fiéis ao BoardCanvasView atual: 1 módulo DIN = 40 px e a altura
 * padrão de dispositivo = 184 px. Alturas específicas (barramentos, fontes,
 * elementos não-dispositivo) estão centralizadas aqui para evitar divergência
 * entre quem mede componentes.
 */
object BoardGeometry {
    const val MODULE_PX = 40f
    const val GRID_STEP_PX = 10f

    const val DEVICE_HEIGHT_PX = 184f
    const val HEIGHT_PX = DEVICE_HEIGHT_PX
    const val SOURCE_HEIGHT_PX = 184f
    const val NON_DEVICE_HEIGHT_PX = 82f
    const val COMB_BUSBAR_HEIGHT_PX = 26f
    const val NODE_BUSBAR_HEIGHT_PX = 38f

    /** Razão do afastamento do borne em relação à altura (legado do canvas). */
    const val TERMINAL_MARGIN_RATIO = 8f / 82f
    const val NODE_BUSBAR_TERMINAL_MARGIN = 7f

    fun isRailElement(e: BoardElement): Boolean =
        e.type == ElementType.RAIL || e.kind == DeviceKind.RAIL

    fun isCombBusbar(e: BoardElement): Boolean =
        e.type == ElementType.DEVICE && e.category == DeviceCategory.BUSBARS &&
            e.kind?.name?.startsWith("BUSBAR_COMB") == true

    /** Barramentos N/PE de seis vias em face única; polos > 6 indica cena antiga. */
    fun isNodeBusbar(e: BoardElement): Boolean =
        e.type == ElementType.DEVICE && e.poles <= 6 &&
            (e.kind == DeviceKind.BUSBAR_NEUTRAL || e.kind == DeviceKind.BUSBAR_GROUND)

    fun heightOf(e: BoardElement): Float = when {
        isNodeBusbar(e) -> NODE_BUSBAR_HEIGHT_PX
        isCombBusbar(e) -> COMB_BUSBAR_HEIGHT_PX
        e.type == ElementType.DEVICE || e.type == ElementType.LOAD -> DEVICE_HEIGHT_PX
        e.type == ElementType.SOURCE -> SOURCE_HEIGHT_PX
        else -> NON_DEVICE_HEIGHT_PX
    }

    fun widthOf(e: BoardElement): Float = maxOf(1, e.modules) * MODULE_PX

    fun terminalSlots(e: BoardElement): Int =
        if (isNodeBusbar(e)) 6 else e.poles.coerceIn(1, 8)

    fun terminalMargin(e: BoardElement): Float =
        if (isNodeBusbar(e)) NODE_BUSBAR_TERMINAL_MARGIN else heightOf(e) * TERMINAL_MARGIN_RATIO

    /** Posição do borne no espaço local do elemento (sem aplicar rotação). */
    fun terminalPointLocal(e: BoardElement, contactIndex: Int): Pair<Float, Float> {
        val left = e.x
        val top = e.y
        val w = widthOf(e)
        val h = heightOf(e)
        val nodeBusbar = isNodeBusbar(e)
        val slots = terminalSlots(e)
        val slot = if (nodeBusbar) contactIndex.coerceIn(0, 5) else (contactIndex / 2).coerceIn(0, slots - 1)
        val x = left + (slot + 0.5f) * (w / slots)
        val margin = terminalMargin(e)
        val y = if (nodeBusbar || contactIndex % 2 == 0) top + margin else top + h - margin
        return x to y
    }

    /** Posição do borne considerando a rotação do elemento (fiel ao canvas). */
    fun terminalPoint(e: BoardElement, contactIndex: Int): Pair<Float, Float> {
        val (x, y) = terminalPointLocal(e, contactIndex)
        if (e.rotation == 0f) return x to y
        val cx = e.x + widthOf(e) / 2f
        val cy = e.y + heightOf(e) / 2f
        val rad = Math.toRadians(e.rotation.toDouble())
        val dx = x - cx
        val dy = y - cy
        val rx = (dx * cos(rad) - dy * sin(rad)).toFloat()
        val ry = (dx * sin(rad) + dy * cos(rad)).toFloat()
        return (cx + rx) to (cy + ry)
    }
}
