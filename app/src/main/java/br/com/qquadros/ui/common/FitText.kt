package br.com.qquadros.ui.common

/**
 * Quebra e ajuste de texto sem gerar linhas de 1 letra e sem rotação vertical.
 *
 * Lógica pura: a medição de largura é injetada via [measureWidth], permitindo
 * testes JVM sem depender de android.graphics.Paint. O resultado é uma lista de
 * linhas horizontais (quebra por palavra) com reticências na última linha visível
 * quando o texto excede [maxLines].
 */
object FitText {
    data class Result(val lines: List<String>, val truncated: Boolean)

    /** Mínimo de caracteres por linha; evita linhas de 1 letra. */
    private const val MIN_LINE_CHARS = 2

    fun fit(
        text: String,
        measureWidth: (String) -> Float,
        maxWidth: Float,
        maxLines: Int = 2
    ): Result {
        if (text.isBlank() || maxWidth <= 0f) return Result(emptyList(), false)
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return Result(emptyList(), false)

        if (words.size == 1) {
            val w = words[0]
            return if (measureWidth(w) <= maxWidth) Result(listOf(w), false)
            else Result(listOf(ellipsize(w, measureWidth, maxWidth)), true)
        }

        val lines = mutableListOf<String>()
        var current = ""
        for ((index, word) in words.withIndex()) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (measureWidth(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) {
                    lines += current
                    current = ""
                }
                if (measureWidth(word) <= maxWidth) {
                    current = word
                } else {
                    lines += ellipsize(word, measureWidth, maxWidth)
                    return finalize(lines, maxLines, measureWidth, maxWidth, truncated = true)
                }
            }
            if (lines.size >= maxLines) {
                current = ""
                if (index < words.lastIndex) return finalize(lines, maxLines, measureWidth, maxWidth, truncated = true)
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) lines += current
        return finalize(lines, maxLines, measureWidth, maxWidth, truncated = false)
    }

    private fun finalize(lines: List<String>, maxLines: Int, measure: (String) -> Float, maxWidth: Float, truncated: Boolean): Result {
        if (lines.isEmpty()) return Result(emptyList(), truncated)
        if (lines.size <= maxLines) {
            val cleaned = lines.map { line ->
                if (line.length < MIN_LINE_CHARS && lines.size > 1) {
                    ellipsize(line, measure, maxWidth)
                } else line
            }.filter { it.isNotEmpty() }
            return Result(if (cleaned.isEmpty()) listOf(lines.last()) else cleaned, truncated)
        }
        val visible = lines.take(maxLines - 1)
        val tail = lines.drop(maxLines - 1).joinToString(" ")
        val last = ellipsize(tail, measure, maxWidth)
        return Result(visible + last, true)
    }

    private fun ellipsize(s: String, measure: (String) -> Float, maxWidth: Float): String {
        if (measure(s) <= maxWidth) return s
        var t = s
        while (t.length > MIN_LINE_CHARS && measure("$t…") > maxWidth) t = t.dropLast(1)
        return if (t.length >= MIN_LINE_CHARS) "$t…" else t
    }
}
