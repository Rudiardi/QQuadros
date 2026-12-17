package br.com.qquadros.domain.export

import br.com.qquadros.domain.geometry.BoardGeometry
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.Units

/**
 * Exportação SVG vetorial da cena do quadro. Logica pura — sem android.*.
 * Coordenadas em milimetros; viewBox calculada automaticamente.
 */
object SvgExport {

    fun export(scene: BoardScene): String {
        val elements = scene.elements
        if (elements.isEmpty()) {
            return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<svg xmlns=\"http://www.w3.org/2000/svg\"/>"
        }
        val mmPerPx = Units.DIN_MODULE_MM / BoardGeometry.MODULE_PX
        val minX = elements.minOf { it.x }
        val maxX = elements.maxOf { it.x + BoardGeometry.widthOf(it) }
        val minY = elements.minOf { it.y }
        val maxY = elements.maxOf { it.y + BoardGeometry.heightOf(it) }
        val wMm = (maxX - minX) * mmPerPx
        val hMm = (maxY - minY) * mmPerPx
        val sb = StringBuilder()
        sb.appendLine("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
        sb.appendLine("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"${fmt(wMm)}mm\" height=\"${fmt(hMm)}mm\" viewBox=\"0 0 ${fmt(wMm)} ${fmt(hMm)}\">")

        // Fundo
        sb.appendLine("  <rect width=\"100%\" height=\"100%\" fill=\"white\"/>")

        // Grade (linhas a cada modulo)
        val stepMm = Units.DIN_MODULE_MM
        sb.appendLine("  <g stroke=\"#E2E7EF\" stroke-width=\"0.2\">")
        var xMm = 0.0
        while (xMm <= wMm) {
            sb.appendLine("    <line x1=\"${fmt(xMm)}\" y1=\"0\" x2=\"${fmt(xMm)}\" y2=\"${fmt(hMm)}\"/>")
            xMm += stepMm
        }
        var yMm = 0.0
        while (yMm <= hMm) {
            sb.appendLine("    <line x1=\"0\" y1=\"${fmt(yMm)}\" x2=\"${fmt(wMm)}\" y2=\"${fmt(yMm)}\"/>")
            yMm += stepMm
        }
        sb.appendLine("  </g>")

        // Elementos como retangulos
        val byId = elements.associateBy { it.id }
        for (e in elements) {
            val x = (e.x - minX) * mmPerPx
            val y = (e.y - minY) * mmPerPx
            val w = BoardGeometry.widthOf(e) * mmPerPx
            val h = BoardGeometry.heightOf(e) * mmPerPx
            val fill = runCatching { "#" + e.color.removePrefix("#").take(6) }.getOrDefault("#F3F5F8")
            val stroke = if (e.type == ElementType.RAIL) "#8795A6" else "#34465C"
            sb.appendLine("  <rect x=\"${fmt(x)}\" y=\"${fmt(y)}\" width=\"${fmt(w)}\" height=\"${fmt(h)}\" fill=\"$fill\" stroke=\"$stroke\" stroke-width=\"0.3\" rx=\"2\"/>")
            // Rotulo
            if (e.label.isNotBlank()) {
                sb.appendLine("  <text x=\"${fmt(x + w / 2)}\" y=\"${fmt(y + h / 2)}\" text-anchor=\"middle\" font-size=\"2\" fill=\"#182A40\">${escapeXml(e.label.take(20))}</text>")
            }
        }

        // Condutores
        for (wire in scene.wires) {
            val from = byId[wire.fromId] ?: continue
            val to = byId[wire.toId] ?: continue
            val a = BoardGeometry.terminalPointLocal(from, wire.fromContactIndex)
            val b = BoardGeometry.terminalPointLocal(to, wire.toContactIndex)
            val x1 = (a.first - minX) * mmPerPx
            val y1 = (a.second - minY) * mmPerPx
            val midX = (x1 + (b.first - minX) * mmPerPx) / 2
            sb.appendLine("  <polyline points=\"${fmt(x1)},${fmt(y1)} ${fmt(midX)},${fmt(y1)} ${fmt(midX)},${fmt((b.second - minY) * mmPerPx)} ${fmt((b.first - minX) * mmPerPx)},${fmt((b.second - minY) * mmPerPx)}\" fill=\"none\" stroke=\"${wire.color}\" stroke-width=\"0.4\"/>")
        }

        sb.appendLine("</svg>")
        return sb.toString()
    }

    private fun fmt(v: Number): String = String.format(java.util.Locale.US, "%.2f", v.toDouble())
    private fun escapeXml(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}
