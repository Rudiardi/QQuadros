package br.com.qquadros.domain.assist

import br.com.qquadros.domain.verify.AssemblyRule
import br.com.qquadros.domain.verify.VerificationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewHistoryTest {

    @Test fun snapshot_captures_verification_state() {
        val result = VerificationResult(
            findings = listOf(
                br.com.qquadros.domain.verify.VerificationFinding(
                    AssemblyRule.NO_SURGE_PROTECTION, emptyList(), "Sem DPS"
                )
            ),
            ignoredRules = setOf(AssemblyRule.DEVICE_WITHOUT_WIRES.id)
        )
        val snapshot = ReviewHistory.snapshot("proj1", result, notes = "Revisão inicial", reviewer = "Eng. Silva")
        assertEquals("proj1", snapshot.projectId)
        assertEquals(0, snapshot.errorsCount)
        assertEquals(1, snapshot.warningsCount)
        assertTrue(snapshot.ignoredRules.contains(AssemblyRule.DEVICE_WITHOUT_WIRES.id))
        assertEquals("Eng. Silva", snapshot.reviewer)
    }

    @Test fun summarize_empty_history() {
        assertEquals("Sem revisões registradas.", ReviewHistory.summarize(emptyList()))
    }

    @Test fun summarize_with_improvement_trend() {
        val s1 = ReviewSnapshot(projectId = "p1", errorsCount = 5, warningsCount = 3, infosCount = 1, ignoredRules = emptySet())
        val s2 = ReviewSnapshot(projectId = "p1", errorsCount = 2, warningsCount = 3, infosCount = 1, ignoredRules = emptySet())
        val summary = ReviewHistory.summarize(listOf(s1, s2))
        assertTrue(summary.contains("2 revisões"))
        assertTrue(summary.contains("melhoria"))
    }
}
