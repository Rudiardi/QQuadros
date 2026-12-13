package br.com.qquadros.domain.wiring

/**
 * Geração de códigos sequenciais para anilhas de fiação.
 * Lógica pura para testes JVM.
 */
object WireTags {
    private val numericCode = Regex("^(\\d+)$")

    /**
     * Próximo código numérico sequencial baseado nas anilhas existentes.
     * Ex.: existindo {"01", "03"} → "04". Sem existentes → "01".
     */
    fun nextCode(existing: Set<String>): String {
        val max = existing.mapNotNull { code ->
            numericCode.find(code)?.groupValues?.get(1)?.toIntOrNull()
        }.maxOrNull() ?: 0
        return (max + 1).toString().padStart(2, '0')
    }

    /** Valida se um código é alfanumérico curto (1–6 chars, sem espaços). */
    fun isValid(code: String): Boolean =
        code.isNotBlank() && code.length <= 6 && code.none { it.isWhitespace() }
}
