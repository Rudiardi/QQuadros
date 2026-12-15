package br.com.qquadros.domain.export

import br.com.qquadros.domain.geometry.BoardGeometry
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.Units
import kotlin.math.roundToInt

/**
 * Exportação DXF ASCII R12 em milimetros com eixo Y invertido (origem no canto
 * inferior esquerdo). Logica pura — sem android.*.
 *
 * 1 modulo DIN = 17,5 mm; 1 px = 17,5/40 mm. A coordenada Y do canvas cresce
 * para baixo; no DXF cresce para cima, por isso invertimos com (maxY - y).
 */
object DxfExport {

    fun export(scene: BoardScene): String {
        val sb = StringBuilder()
        val elements = scene.elements.filter { it.type != ElementType.RAIL || it.kind != null }
        val allElements = scene.elements

        // Calcular bounds para inverter Y
        val minX = allElements.minOf { it.x }
        val maxX = allElements.maxOf { it.x + BoardGeometry.widthOf(it) }
        val minY = allElements.minOf { it.y }
        val maxY = allElements.maxOf { it.y + BoardGeometry.heightOf(it) }
        val mmPerPx = Units.DIN_MODULE_MM / BoardGeometry.MODULE_PX

        fun pxToMmX(px: Float): Double = ((px - minX) * mmPerPx).toDouble()
        fun pxToMmY(px: Float): Double = ((maxY - px) * mmPerPx).toDouble()

        sb.appendLine("0")
        sb.appendLine("SECTION")
        sb.appendLine("2")
        sb.appendLine("ENTITIES")

        // Retangulos dos elementos como LWPOLYLINE
        for (e in allElements) {
            val w = BoardGeometry.widthOf(e) * mmPerPx
            val h = BoardGeometry.heightOf(e) * mmPerPx
            val x1 = pxToMmX(e.x)
            val y1 = pxToMmY(e.y)
            val x2 = x1 + w
            val y2 = y1 + h
            sb.appendLine("0")
            sb.appendLine("LWPOLYLINE")
            sb.appendLine("8")
            sb.appendLine("${e.type.name}")
            sb.appendLine("90")
            sb.appendLine("4")
            sb.appendLine("70")
            sb.appendLine("1") // closed
            sb.appendLine("10"); sb.appendLine(fmt(x1))
            sb.appendLine("20"); sb.appendLine(fmt(y1))
            sb.appendLine("10"); sb.appendLine(fmt(x2))
            sb.appendLine("20"); sb.appendLine(fmt(y1))
            sb.appendLine("10"); sb.appendLine(fmt(x2))
            sb.appendLine("20"); sb.appendLine(fmt(y2))
            sb.appendLine("10"); sb.appendLine(fmt(x1))
            sb.appendLine("20"); sb.appendLine(fmt(y2))
        }

        // Condutores como LINE
        val byId = allElements.associateBy { it.id }
        for (wire in scene.wires) {
            val from = byId[wire.fromId] ?: continue
            val to = byId[wire.toId] ?: continue
            val a = BoardGeometry.terminalPointLocal(from, wire.fromContactIndex)
            val b = BoardGeometry.terminalPointLocal(to, wire.toContactIndex)
            sb.appendLine("0")
            sb.appendLine("LINE")
            sb.appendLine("8")
            sb.appendLine("WIRE")
            sb.appendLine("10"); sb.appendLine(fmt(pxToMmX(a.first)))
            sb.appendLine("20"); sb.appendLine(fmt(pxToMmY(a.second)))
            sb.appendLine("11"); sb.appendLine(fmt(pxToMmX(b.first)))
            sb.appendLine("21"); sb.appendLine(fmt(pxToMmY(b.second)))
        }

        sb.appendLine("0")
        sb.appendLine("ENDSEC")
        sb.appendLine("0")
        sb.appendLine("EOF")
        return sb.toString()
    }

    private fun fmt(v: Double): String {
        return String.format(java.util.Locale.US, "%.2f", v)
    }
}
