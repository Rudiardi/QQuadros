package br.com.qquadros.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RailLengthMigrationTest {

    @Test fun v2_rail_without_length_gets_it_from_module_count() {
        val v2 = """{"schemaVersion":2,"elements":[{"id":"r1","type":"RAIL","x":0.0,"y":0.0,"moduleCount":12}],"wires":[],"theme":"LIGHT","showGrid":true,"voltage":220,"supplyType":"MONOPHASE"}"""
        val result = SceneCodec.decodeResult(v2)
        assertTrue("expected Ok, got $result", result is DecodeResult.Ok)
        val scene = (result as DecodeResult.Ok).scene
        assertEquals(3, scene.schemaVersion)
        val rail = scene.elements.first()
        assertEquals(ElementType.RAIL, rail.type)
        // 12 módulos × 17,5 mm = 210 mm
        assertEquals(210, rail.lengthMm)
    }

    @Test fun v3_rail_preserves_explicit_length() {
        val v3 = """{"schemaVersion":3,"elements":[{"id":"r1","type":"RAIL","x":0.0,"y":0.0,"moduleCount":12,"lengthMm":300}],"wires":[]}"""
        val scene = SceneCodec.decodeOrNull(v3)!!
        assertEquals(300, scene.elements.first().lengthMm)
    }

    @Test fun v1_rail_also_migrated_to_v3_with_length() {
        val v1 = """{"elements":[{"id":"r1","type":"RAIL","x":0.0,"y":0.0,"moduleCount":8}],"wires":[]}"""
        val scene = SceneCodec.decodeOrNull(v1)!!
        assertEquals(3, scene.schemaVersion)
        assertEquals(140, scene.elements.first().lengthMm) // 8 × 17,5 = 140
    }

    @Test fun too_new_scene_still_rejected() {
        val future = """{"schemaVersion":99,"elements":[],"wires":[]}"""
        assertTrue(SceneCodec.decodeResult(future) is DecodeResult.TooNew)
    }
}
