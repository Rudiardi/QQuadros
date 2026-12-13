package br.com.qquadros.domain.wiring

import br.com.qquadros.domain.model.WirePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WireFlowTest {

    @Test fun idle_is_step_zero() {
        assertEquals(0, WireFlow.stepNumber(WireFlow.start()))
    }

    @Test fun pick_start_advances_to_step_1() {
        val s = WireFlow.pickStart("e1", 0)
        assertEquals(1, WireFlow.stepNumber(s))
        assertTrue(s is WireFlowStep.StartPicked)
    }

    @Test fun configure_advances_to_step_2() {
        val s1 = WireFlow.pickStart("e1", 0) as WireFlowStep.StartPicked
        val s2 = WireFlow.configure(s1, "#2875C7", null, "2,5")
        assertEquals(2, WireFlow.stepNumber(s2))
        assertTrue(s2 is WireFlowStep.Configured)
    }

    @Test fun begin_routing_advances_to_step_3() {
        val s1 = WireFlow.pickStart("e1", 0) as WireFlowStep.StartPicked
        val s2 = WireFlow.configure(s1, "#2E7D32", "#FFC107", "2,5") as WireFlowStep.Configured
        val s3 = WireFlow.beginRouting(s2)
        assertEquals(3, WireFlow.stepNumber(s3))
        assertTrue(s3 is WireFlowStep.Routing)
        val r = s3 as WireFlowStep.Routing
        assertEquals("#2E7D32", r.color)
        assertEquals("#FFC107", r.stripe)
        assertTrue(r.via.isEmpty())
    }

    @Test fun add_via_accumulates_points() {
        val s1 = WireFlow.pickStart("e1", 0) as WireFlowStep.StartPicked
        val s2 = WireFlow.configure(s1, "#2875C7", null, "2,5") as WireFlowStep.Configured
        val s3 = WireFlow.beginRouting(s2) as WireFlowStep.Routing
        val s4 = WireFlow.addVia(s3, WirePoint(10f, 20f))
        val s5 = WireFlow.addVia(s4 as WireFlowStep.Routing, WirePoint(30f, 40f))
        assertEquals(2, (s5 as WireFlowStep.Routing).via.size)
    }

    @Test fun finish_routing_advances_to_step_4_tagging() {
        val s1 = WireFlow.pickStart("e1", 0) as WireFlowStep.StartPicked
        val s2 = WireFlow.configure(s1, "#2875C7", null, "2,5") as WireFlowStep.Configured
        val s3 = WireFlow.beginRouting(s2) as WireFlowStep.Routing
        val s4 = WireFlow.finishRouting(s3, "e2", 1)
        assertEquals(4, WireFlow.stepNumber(s4))
        assertTrue(s4 is WireFlowStep.Tagging)
    }

    @Test fun back_from_tagging_returns_to_routing() {
        val s1 = WireFlow.pickStart("e1", 0) as WireFlowStep.StartPicked
        val s2 = WireFlow.configure(s1, "#2875C7", null, "2,5") as WireFlowStep.Configured
        val s3 = WireFlow.beginRouting(s2) as WireFlowStep.Routing
        val s4 = WireFlow.finishRouting(s3, "e2", 1) as WireFlowStep.Tagging
        val back = WireFlow.back(s4)
        assertEquals(3, WireFlow.stepNumber(back))
        assertTrue(back is WireFlowStep.Routing)
    }

    @Test fun back_from_start_picked_returns_to_idle() {
        val s1 = WireFlow.pickStart("e1", 0)
        assertEquals(0, WireFlow.stepNumber(WireFlow.back(s1)))
    }

    @Test fun back_from_idle_stays_idle() {
        assertEquals(0, WireFlow.stepNumber(WireFlow.back(WireFlow.start())))
    }

    @Test fun set_tag_clamps_offset() {
        val s1 = WireFlow.pickStart("e1", 0) as WireFlowStep.StartPicked
        val s2 = WireFlow.configure(s1, "#2875C7", null, "2,5") as WireFlowStep.Configured
        val s3 = WireFlow.beginRouting(s2) as WireFlowStep.Routing
        val s4 = WireFlow.finishRouting(s3, "e2", 1) as WireFlowStep.Tagging
        val tagged = WireFlow.setTag(s4, "07", enabled = true, offset = 1.5f) as WireFlowStep.Tagging
        assertEquals("07", tagged.tag)
        assertTrue(tagged.tagEnabled)
        assertEquals(1f, tagged.tagOffset, 0.001f) // clamped to [0,1]
    }
}
