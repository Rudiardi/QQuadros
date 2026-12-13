package br.com.qquadros.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WireMigrationTest {

    @Test fun v3_wire_migrates_to_v4_with_defaults() {
        val v3 = """{"schemaVersion":3,"elements":[{"id":"e1","type":"DEVICE","kind":"BREAKER_1P","x":0.0,"y":0.0,"poles":1}],"wires":[{"id":"w1","fromId":"e1","toId":"e2","color":"#2875C7","section":"2,5","fromContactIndex":0,"toContactIndex":1}],"theme":"LIGHT","showGrid":true,"voltage":220,"supplyType":"MONOPHASE"}"""
        val scene = SceneCodec.decodeOrNull(v3)!!
        assertEquals(4, scene.schemaVersion)
        val wire = scene.wires.first()
        assertEquals(false, wire.tagEnabled)
        assertEquals(0.5f, wire.tagOffset, 0.001f)
        assertEquals("", wire.tag)
        assertTrue(wire.via.isEmpty())
        assertTrue(!wire.manualRoute)
        assertEquals(null, wire.stripe)
    }

    @Test fun v4_wire_preserves_explicit_via_and_tag() {
        val v4 = """{"schemaVersion":4,"elements":[],"wires":[{"id":"w1","fromId":"e1","toId":"e2","color":"#2E7D32","section":"2,5","fromContactIndex":0,"toContactIndex":1,"via":[{"x":10.0,"y":20.0}],"manualRoute":true,"stripe":"#FFC107","tag":"07","tagEnabled":true,"tagOffset":0.3}],"theme":"LIGHT"}"""
        val scene = SceneCodec.decodeOrNull(v4)!!
        assertEquals(4, scene.schemaVersion)
        val wire = scene.wires.first()
        assertTrue(wire.manualRoute)
        assertEquals(1, wire.via.size)
        assertEquals(10f, wire.via[0].x, 0.001f)
        assertEquals("#FFC107", wire.stripe)
        assertEquals("07", wire.tag)
        assertTrue(wire.tagEnabled)
        assertEquals(0.3f, wire.tagOffset, 0.001f)
    }

    @Test fun v2_scene_migrates_directly_to_v4() {
        val v2 = """{"schemaVersion":2,"elements":[{"id":"r1","type":"RAIL","x":0.0,"y":0.0,"moduleCount":12}],"wires":[],"theme":"LIGHT"}"""
        val scene = SceneCodec.decodeOrNull(v2)!!
        assertEquals(4, scene.schemaVersion)
        assertEquals(210, scene.elements.first().lengthMm)
    }

    @Test fun too_new_scene_still_rejected() {
        val future = """{"schemaVersion":99,"elements":[],"wires":[]}"""
        assertTrue(SceneCodec.decodeResult(future) is DecodeResult.TooNew)
    }
}
