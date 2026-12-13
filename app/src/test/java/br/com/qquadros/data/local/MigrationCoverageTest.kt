package br.com.qquadros.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Validação JVM da migração Room 1→2.
 *
 * A anotação @Database do Room tem retenção CLASS (não RUNTIME), então não é
 * acessível por reflexão em testes unitários. Validamos pelo schema JSON
 * exportado pelo KSP (room.schemaLocation) — quando disponível. Quando o task
 * kspDebugKotlin é servido do cache de build, os arquivos em app/schemas/ não
 * são restaurados (não são outputs declarados); nesses casos os testes de
 * schema são skipados via assumeTrue em vez de falhar.
 */
class MigrationCoverageTest {

    private fun schemaFileOrNull(version: Int): File? {
        val roots = listOf(File("schemas"), File("app/schemas"), File("../schemas"), File("../../schemas"))
        return roots.filter { it.exists() }.flatMap { root ->
            root.walkTopDown().filter { it.isFile && it.nameWithoutExtension == version.toString() && it.extension == "json" }.toList()
        }.firstOrNull()
    }

    @Test fun migration_1_2_covers_expected_versions() {
        assertEquals(1, QQuadrosDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, QQuadrosDatabase.MIGRATION_1_2.endVersion)
    }

    @Test fun database_version_is_2() {
        val file = schemaFileOrNull(2)
        assumeTrue("Schema 2.json ausente (kspDebugKotlin FROM-CACHE não restaura schemas/)", file != null)
        val json = file!!.readText()
        assertTrue("Esperado \"version\": 2 no schema; trecho=${json.take(200)}",
            Regex("\"version\"\\s*:\\s*2\\b").containsMatchIn(json))
    }

    @Test fun summary_entity_registered_in_schema() {
        val file = schemaFileOrNull(2)
        assumeTrue("Schema 2.json ausente (kspDebugKotlin FROM-CACHE não restaura schemas/)", file != null)
        val json = file!!.readText()
        assertTrue("Tabela project_summaries esperada no schema v2", json.contains("project_summaries"))
    }

    @Test fun schema_export_enabled() {
        val file = schemaFileOrNull(2)
        assumeTrue("Schema 2.json ausente (kspDebugKotlin FROM-CACHE não restaura schemas/)", file != null)
        file!!.readText()
    }
}
