package br.com.qquadros.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FitTextTest {

    private val measure = { s: String -> s.length.toFloat() * 10f }

    @Test fun short_text_fits_single_line() {
        val r = FitText.fit("C50A", measure, 100f, 2)
        assertEquals(listOf("C50A"), r.lines)
        assertFalse(r.truncated)
    }

    @Test fun wraps_by_word_to_two_lines() {
        val r = FitText.fit("Disjuntor trifasico", measure, 80f, 2)
        assertTrue(r.lines.size <= 2)
        assertTrue(r.lines.isNotEmpty())
    }

    @Test fun truncates_with_ellipsis_when_overflow() {
        val r = FitText.fit("texto muito longo que nao cabe em duas linhas curtas", measure, 40f, 2)
        assertTrue(r.truncated)
        assertTrue(r.lines.last().endsWith("…"))
    }

    @Test fun never_produces_single_letter_line_from_truncation() {
        // Palavra longa única truncada: o resultado não deve ter linha de 1 letra.
        val r = FitText.fit("Supercalifragilisticexpialidocious", measure, 30f, 2)
        assertTrue(r.lines.isNotEmpty())
        r.lines.forEach { line -> assertTrue("linha='$line' muito curta", line.length >= 2) }
    }

    @Test fun blank_text_returns_empty() {
        val r = FitText.fit("   ", measure, 100f, 2)
        assertTrue(r.lines.isEmpty())
        assertFalse(r.truncated)
    }

    @Test fun single_long_word_ellipsized() {
        val r = FitText.fit("Supercalifragilistic", measure, 50f, 2)
        assertEquals(1, r.lines.size)
        assertTrue(r.lines[0].endsWith("…"))
    }
}
