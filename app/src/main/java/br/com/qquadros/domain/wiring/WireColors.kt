package br.com.qquadros.domain.wiring

/**
 * Paleta expandida de cores de condutores com suporte a listras.
 * Inclui branco com contraste (borda escura) e verde/amarelo listrado.
 */
object WireColors {

    data class Entry(val hex: String, val label: String, val stripe: String? = null)

    val palette = listOf(
        Entry("#2875C7", "Azul"),
        Entry("#1976D2", "Azul royal"),
        Entry("#D32F2F", "Vermelho"),
        Entry("#2E7D32", "Verde"),
        Entry("#FFC107", "Amarelo"),
        Entry("#E0A000", "Laranja"),
        Entry("#8B5A2B", "Marrom"),
        Entry("#20252B", "Preto"),
        Entry("#68717C", "Cinza"),
        Entry("#FFFFFF", "Branco"),
        Entry("#2E7D32", "Verde/Amarelo", stripe = "#FFC107"),
    )

    /** Cor de contraste para o texto/contorno da anilha sobre a cor do fio. */
    fun contrastColor(hex: String): String {
        val rgb = runCatching {
            val v = hex.removePrefix("#").toLong(16)
            Triple(((v shr 16) and 255).toInt(), ((v shr 8) and 255).toInt(), (v and 255).toInt())
        }.getOrNull() ?: return "#000000"
        val luminance = (0.299 * rgb.first + 0.587 * rgb.second + 0.114 * rgb.third) / 255.0
        return if (luminance > 0.55) "#20252B" else "#FFFFFF"
    }
}
