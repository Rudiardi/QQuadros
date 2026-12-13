package br.com.qquadros.domain.wiring

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WireTagsTest {

    @Test fun next_code_with_empty_set_starts_at_01() {
        assertEquals("01", WireTags.nextCode(emptySet()))
    }

    @Test fun next_code_increments_max_numeric() {
        assertEquals("04", WireTags.nextCode(setOf("01", "03")))
    }

    @Test fun next_code_skips_non_numeric_tags() {
        assertEquals("06", WireTags.nextCode(setOf("A1", "05", "L2")))
    }

    @Test fun next_code_with_single_existing() {
        assertEquals("06", WireTags.nextCode(setOf("05")))
    }

    @Test fun is_valid_accepts_short_alphanumeric() {
        assertTrue(WireTags.isValid("01"))
        assertTrue(WireTags.isValid("L1"))
        assertTrue(WireTags.isValid("C50A"))
    }

    @Test fun is_valid_rejects_blank_and_long() {
        assertFalse(WireTags.isValid(""))
        assertFalse(WireTags.isValid("   "))
        assertFalse(WireTags.isValid("ABCDEFG")) // 7 chars
    }

    @Test fun is_valid_rejects_spaces() {
        assertFalse(WireTags.isValid("L 1"))
    }
}
