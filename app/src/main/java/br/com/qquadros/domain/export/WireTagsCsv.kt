package br.com.qquadros.domain.export

import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.wiring.WireTags
import java.util.Locale

/**
 * Exportação CSV da lista de anilhas (tags) dos condutores.
 * Formato: separador ';', vírgula decimal pt-BR, BOM UTF-8.
 * Logica pura — sem android.*.
 */
object WireTagsCsv {

    fun export(scene: BoardScene): String {
        val out = StringBuilder()
        fun row(vararg values: String) {
            out.append(values.joinToString(";") { v ->
                "\"" + v.replace("\"", "\"\"").replace("\n", " ") + "\""
            }).append("\r\n")
        }
        row("QQuadros - Lista de Anilhas")
        row()
        row("Codigo", "Cor", "Listra", "Secao (mm2)", "De", "Para", "Comprimento estimado (m)")

        val byId = scene.elements.associateBy { it.id }
        // Renumerar anilhas sequencialmente se estiverem vazias
        val existingTags = scene.wires.map { it.tag }.filter { it.isNotBlank() }.toSet()
        var nextCode = WireTags.nextCode(existingTags)

        scene.wires.forEach { wire ->
            val from = byId[wire.fromId]
            val to = byId[wire.toId]
            val tag = if (wire.tagEnabled && wire.tag.isNotBlank()) wire.tag
                else if (wire.tagEnabled) { val c = nextCode; nextCode = WireTags.nextCode(existingTags + c); c }
                else "-"
            val fromLabel = from?.let {
                it.label.ifBlank { it.loadName.ifBlank { it.kind?.title ?: "-" } }
            } ?: "-"
            val toLabel = to?.let {
                it.label.ifBlank { it.loadName.ifBlank { it.kind?.title ?: "-" } }
            } ?: "-"
            row(
                tag,
                wire.color,
                wire.stripe ?: "-",
                wire.section,
                fromLabel,
                toLabel,
                "" // comprimento calculado em runtime pelo WireGeometry; aqui e placeholder
            )
        }
        return out.toString()
    }
}
