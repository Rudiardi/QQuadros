package br.com.qquadros.domain.tables

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Repositório puro de tabelas NBR 5410 em JSON.
 *
 * Carrega tabelas de assets/nbr5410/ com metadados (fonte, validated, unidade).
 * Sinaliza [usesUnvalidatedTables] quando uma tabela carregada não está validada,
 * permitindo que a UI alerte o usuário de que os resultados são preliminares.
 *
 * NÃO inventa dados normativos: as tabelas são referências didáticas simplificadas
 * inspiradas em NBR 5410/IEC 60364-5-52, marcadas como validated=false até que
 * sejam verificadas contra a norma vigente por profissional habilitado.
 */
object TableRepository {

    @Serializable
    data class NbrTableRow(val values: List<Double>)

    @Serializable
    data class NbrTable(
        val tableId: String,
        val fonte: String,
        val validated: Boolean,
        val unidade: String,
        val columns: List<String>,
        val rows: List<NbrTableRow>
    )

    data class LoadedTable(
        val tableId: String,
        val metadata: TableMetadata,
        val columns: List<String>,
        val rows: List<List<Double>>
    )

    data class TableMetadata(
        val fonte: String,
        val validated: Boolean,
        val unidade: String
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** Tabelas carregadas em memória; populado por [loadAll]. */
    private val loadedTables = mutableMapOf<String, LoadedTable>()

    /**
     * True se qualquer tabela carregada tem validated=false.
     * A UI deve exibir alerta de pré-dimensionamento quando true.
     */
    val usesUnvalidatedTables: Boolean
        get() = loadedTables.values.any { !it.metadata.validated }

    /**
     * Decodifica uma tabela JSON. Retorna null se o JSON for inválido ou
     * não tiver a estrutura mínima (columns não vazias, rows consistentes).
     */
    fun parse(raw: String): LoadedTable? {
        if (raw.isBlank()) return null
        val table = runCatching { json.decodeFromString(NbrTable.serializer(), raw) }.getOrNull() ?: return null
        if (table.columns.isEmpty()) return null
        if (table.rows.any { it.values.size != table.columns.size }) return null
        return LoadedTable(
            tableId = table.tableId,
            metadata = TableMetadata(table.fonte, table.validated, table.unidade),
            columns = table.columns,
            rows = table.rows.map { it.values }
        )
    }

    /**
     * Registra uma tabela carregada (de assets ou de teste).
     * Sobrescreve se o tableId já existe.
     */
    fun register(table: LoadedTable) {
        loadedTables[table.tableId] = table
    }

    /** Carrega múltiplas tabelas brutas; retorna quantas foram validadas com sucesso. */
    fun loadAll(raws: Map<String, String>): Int {
        var count = 0
        raws.forEach { (id, raw) ->
            parse(raw)?.let { table ->
                register(table)
                count++
            }
        }
        return count
    }

    /** Retorna a tabela de ampacidade como pares (seção mm², corrente A). */
    fun ampacityPairs(tableId: String): List<Pair<Double, Double>>? {
        val table = loadedTables[tableId] ?: return null
        val sectionIdx = table.columns.indexOfFirst { it.equals("sectionMm2", true) || it.equals("secao", true) }
        val currentIdx = table.columns.indexOfFirst { it.equals("currentA", true) || it.equals("corrente", true) }
        if (sectionIdx < 0 || currentIdx < 0) return null
        return table.rows.mapNotNull { row ->
            val s = row.getOrNull(sectionIdx)
            val c = row.getOrNull(currentIdx)
            if (s != null && c != null) s to c else null
        }
    }

    fun get(tableId: String): LoadedTable? = loadedTables[tableId]
    fun clear() = loadedTables.clear()
}
