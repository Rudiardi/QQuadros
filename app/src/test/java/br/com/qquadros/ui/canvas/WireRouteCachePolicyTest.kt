package br.com.qquadros.ui.canvas

import br.com.qquadros.domain.model.BoardWire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WireRouteCachePolicyTest {
    @Test
    fun movingElementInvalidatesOnlyItsWiresAndPanZoomInvalidatesNothing() {
        val wires = listOf(
            BoardWire(id = "ab", fromId = "A", toId = "B"),
            BoardWire(id = "cd", fromId = "C", toId = "D"),
            BoardWire(id = "xa", fromId = "X", toId = "A")
        )

        assertEquals(setOf("ab", "xa"), wireIdsConnectedTo(wires, setOf("A")))
        // Pan/zoom não altera elementos nem solicita invalidação seletiva.
        assertTrue(wireIdsConnectedTo(wires, emptySet()).isEmpty())
    }

    @Test
    fun incrementalMergeReplacesOnlyDirtyEntries() {
        val existing = linkedMapOf("a" to "rota antiga A", "b" to "rota preservada B")
        val recalculated = mapOf("a" to "rota nova A")

        val merged = mergeDirtyEntries(
            existing = existing,
            recalculated = recalculated,
            dirtyIds = setOf("a"),
            validIds = setOf("a", "b")
        )

        assertEquals("rota nova A", merged["a"])
        assertEquals("rota preservada B", merged["b"])
        assertEquals(setOf("a", "b"), merged.keys)
    }
}
