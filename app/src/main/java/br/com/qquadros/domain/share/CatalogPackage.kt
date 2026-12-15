package br.com.qquadros.domain.share

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Pacotes de catalogo externo (qquadros-catalogo).
 *
 * Exige `licenca` e `fonte` no JSON. Nao embute catalogos proprietarios sem
 * permissao — o usuario importa explicitamente.
 *
 * Logica pura — sem android.*.
 */
object CatalogPackage {

    @Serializable
    data class CatalogEntry(
        val name: String,
        val brand: String = "",
        val model: String = "",
        val catalogRef: String = "",
        val modules: Int = 1,
        val ratedCurrent: Int = 16,
        val category: String = "CUSTOM",
        val contactPoints: Int = 2
    )

    @Serializable
    data class CatalogFile(
        val format: String = "qquadros-catalogo",
        val version: Int = 1,
        val licenca: String = "",
        val fonte: String = "",
        val entries: List<CatalogEntry> = emptyList()
    )

    data class ParseResult(
        val catalog: CatalogFile?,
        val error: String?
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /**
     * Valida e decodifica um pacote de catalogo. Exige `licenca` e `fonte`.
     * Retorna erro descritivo se campos obrigatórios estiverem ausentes.
     */
    fun parse(raw: String): ParseResult {
        if (raw.isBlank()) return ParseResult(null, "Conteudo vazio")
        val catalog = runCatching { json.decodeFromString(CatalogFile.serializer(), raw) }.getOrNull()
            ?: return ParseResult(null, "JSON invalido")
        if (catalog.format != "qquadros-catalogo")
            return ParseResult(null, "Formato esperado: qquadros-catalogo, recebido: ${catalog.format}")
        if (catalog.licenca.isBlank())
            return ParseResult(null, "Campo obrigatorio 'licenca' ausente")
        if (catalog.fonte.isBlank())
            return ParseResult(null, "Campo obrigatorio 'fonte' ausente")
        if (catalog.entries.isEmpty())
            return ParseResult(null, "Nenhuma entrada no catalogo")
        return ParseResult(catalog, null)
    }

    /** Serializa um catalogo para JSON. */
    fun encode(catalog: CatalogFile): String =
        json.encodeToString(CatalogFile.serializer(), catalog)
}
