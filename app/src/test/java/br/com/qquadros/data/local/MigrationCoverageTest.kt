package br.com.qquadros.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Validação JVM da migração Room 1→2.
 *
 * A anotação @Database do Room tem retenção CLASS (não RUNTIME), então não é
 * acessível por reflexão em testes unitários. Em vez disso validamos pelo
 * schema JSON exportado pelo KSP (room.schemaLocation) — que é a fonte real de
 * verdade do esquema gerado — e pelos metadados do objeto MIGRATION_1_2.
 */
class MigrationCoverageTest {

    private fun schemaFile(version: Int): File {
        val roots = listOf(File("schemas"), File("app/schemas"), File("../schemas"), File("../../schemas"))
        val match = roots.filter { it.exists() }.flatMap { root ->
            root.walkTopDown().filter { it.isFile && it.nameWithoutExtension == version.toString() && it.extension == "json" }.toList()
        }.firstOrNull()
        assertNotNull(
            "Schema $version.json não encontrado em ${roots.map { it.absolutePath }}. Verifique room.schemaLocation e exportSchema=true.",
            match
        )
        return match!!
    }

    @Test fun migration_1_2_covers_expected_versions() {
        assertEquals(1, QQuadrosDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, QQuadrosDatabase.MIGRATION_1_2.endVersion)
    }

    @Test fun database_version_is_2() {
        val json = schemaFile(2).readText()
        assertTrue(
            "Esperado \"version\": 2 no schema; trecho=${json.take(200)}",
            Regex("\"version\"\\s*:\\s*2\\b").containsMatchIn(json)
        )
    }

    @Test fun summary_entity_registered_in_schema() {
        val json = schemaFile(2).readText()
        assertTrue("Tabela project_summaries esperada no schema v2", json.contains("project_summaries"))
    }

    @Test fun schema_export_enabled() {
        // A existência do arquivo de schema confirma exportSchema efetivamente ligado.
        schemaFile(2)
    }
}
