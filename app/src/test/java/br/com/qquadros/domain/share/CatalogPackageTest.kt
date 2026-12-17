package br.com.qquadros.domain.share

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogPackageTest {

    private val validJson = """
        {
          "format": "qquadros-catalogo",
          "version": 1,
          "licenca": "MIT",
          "fonte": "Catalogo testeopensource",
          "entries": [
            {"name": "Disjuntor X", "brand": "MarcaA", "model": "X-16", "modules": 1, "ratedCurrent": 16}
          ]
        }
    """.trimIndent()

    @Test fun parse_valid_catalog() {
        val result = CatalogPackage.parse(validJson)
        assertNull(result.error)
        assertNotNull(result.catalog)
        assertEquals(1, result.catalog!!.entries.size)
        assertEquals("MarcaA", result.catalog!!.entries[0].brand)
    }

    @Test fun parse_missing_licenca_returns_error() {
        val json = validJson.replace("\"licenca\": \"MIT\"", "\"licenca\": \"\"")
        val result = CatalogPackage.parse(json)
        assertNull(result.catalog)
        assertNotNull(result.error)
        assertTrue(result.error!!.contains("licenca"))
    }

    @Test fun parse_missing_fonte_returns_error() {
        val json = validJson.replace("\"fonte\": \"Catalogo testeopensource\"", "\"fonte\": \"\"")
        val result = CatalogPackage.parse(json)
        assertNull(result.catalog)
        assertTrue(result.error!!.contains("fonte"))
    }

    @Test fun parse_wrong_format_returns_error() {
        val json = validJson.replace("qquadros-catalogo", "other")
        val result = CatalogPackage.parse(json)
        assertTrue(result.error!!.contains("Formato"))
    }

    @Test fun parse_empty_entries_returns_error() {
        val json = validJson.replace(
            Regex("\"entries\"\\s*:\\s*\\[.*?\\]", RegexOption.DOT_MATCHES_ALL),
            "\"entries\": []"
        )
        val result = CatalogPackage.parse(json)
        assertTrue(result.error!!.contains("Nenhuma"))
    }

    @Test fun parse_invalid_json_returns_error() {
        val result = CatalogPackage.parse("not json")
        assertNull(result.catalog)
        assertTrue(result.error!!.contains("JSON"))
    }

    @Test fun encode_roundtrip() {
        val result = CatalogPackage.parse(validJson)
        val encoded = CatalogPackage.encode(result.catalog!!)
        val result2 = CatalogPackage.parse(encoded)
        assertNull(result2.error)
        assertEquals(1, result2.catalog!!.entries.size)
    }
}
