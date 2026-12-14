package br.com.qquadros.domain.tables

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TableRepositoryTest {

    private val testOnlyJson = """
        {
          "tableId": "ampacity_test_only",
          "fonte": "TEST_ONLY — synthetic data for unit testing",
          "validated": false,
          "unidade": "A",
          "columns": ["sectionMm2", "currentA"],
          "rows": [
            { "values": [1.5, 15.0] },
            { "values": [2.5, 20.0] },
            { "values": [4.0, 27.0] },
            { "values": [6.0, 36.0] }
          ]
        }
    """.trimIndent()

    private val validatedJson = """
        {
          "tableId": "ampacity_validated",
          "fonte": "TEST_ONLY — validated synthetic",
          "validated": true,
          "unidade": "A",
          "columns": ["sectionMm2", "currentA"],
          "rows": [
            { "values": [2.5, 21.0] }
          ]
        }
    """.trimIndent()

    @Test fun parse_valid_json_returns_loaded_table() {
        val table = TableRepository.parse(testOnlyJson)
        assertNotNull(table)
        assertEquals("ampacity_test_only", table!!.tableId)
        assertEquals("A", table.metadata.unidade)
        assertFalse(table.metadata.validated)
    }

    @Test fun parse_invalid_json_returns_null() {
        assertNull(TableRepository.parse("not json"))
        assertNull(TableRepository.parse(""))
        assertNull(TableRepository.parse("{}"))
    }

    @Test fun parse_rejects_inconsistent_row_sizes() {
        val bad = """
            {
              "tableId": "bad",
              "fonte": "test",
              "validated": false,
              "unidade": "A",
              "columns": ["a", "b"],
              "rows": [{ "values": [1.0] }]
            }
        """.trimIndent()
        assertNull(TableRepository.parse(bad))
    }

    @Test fun ampacity_pairs_extracted_correctly() {
        TableRepository.clear()
        val table = TableRepository.parse(testOnlyJson)!!
        TableRepository.register(table)
        val pairs = TableRepository.ampacityPairs("ampacity_test_only")
        assertNotNull(pairs)
        assertEquals(4, pairs!!.size)
        assertEquals(1.5, pairs[0].first, 1e-9)
        assertEquals(15.0, pairs[0].second, 1e-9)
    }

    @Test fun uses_unvalidated_tables_true_when_any_unvalidated() {
        TableRepository.clear()
        TableRepository.register(TableRepository.parse(testOnlyJson)!!)
        assertTrue(TableRepository.usesUnvalidatedTables)
    }

    @Test fun uses_unvalidated_tables_false_when_all_validated() {
        TableRepository.clear()
        TableRepository.register(TableRepository.parse(validatedJson)!!)
        assertFalse(TableRepository.usesUnvalidatedTables)
    }

    @Test fun load_all_returns_count_of_successful_parses() {
        TableRepository.clear()
        val count = TableRepository.loadAll(mapOf(
            "t1" to testOnlyJson,
            "t2" to validatedJson,
            "t3" to "invalid"
        ))
        assertEquals(2, count)
    }
}
