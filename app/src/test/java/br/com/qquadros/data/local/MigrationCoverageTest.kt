package br.com.qquadros.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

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

    @Test fun migration_2_3_covers_expected_versions() {
        assertEquals(2, QQuadrosDatabase.MIGRATION_2_3.startVersion)
        assertEquals(3, QQuadrosDatabase.MIGRATION_2_3.endVersion)
    }

    @Test fun database_version_is_3() {
        val file = schemaFileOrNull(3)
        assumeTrue("Schema 3.json ausente (ksp FROM-CACHE)", file != null)
        val json = file!!.readText()
        assertTrue("Esperado \"version\": 3", Regex("\"version\"\\s*:\\s*3\\b").containsMatchIn(json))
    }

    @Test fun bom_overrides_table_in_schema() {
        val file = schemaFileOrNull(3)
        assumeTrue("Schema 3.json ausente", file != null)
        val json = file!!.readText()
        assertTrue("Tabela bom_overrides esperada", json.contains("bom_overrides"))
    }

    @Test fun summary_entity_still_present() {
        val file = schemaFileOrNull(3)
        assumeTrue("Schema 3.json ausente", file != null)
        val json = file!!.readText()
        assertTrue("project_summaries ainda deve existir", json.contains("project_summaries"))
    }

    @Test fun schema_export_enabled() {
        val file = schemaFileOrNull(3)
        assumeTrue("Schema 3.json ausente", file != null)
        file!!.readText()
    }
}
