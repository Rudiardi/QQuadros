package br.com.qquadros.domain.model

import br.com.qquadros.domain.model.SceneCodec.decodeResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneMigrationsTest {

    private val v1Json = """{"elements":[],"wires":[],"theme":"LIGHT","showGrid":true,"voltage":220,"supplyType":"MONOPHASE"}"""

    @Test fun v1_without_schemaVersion_detected_as_version_1() {
        assertEquals(1, SceneMigrations.detectVersion(v1Json))
    }

    @Test fun migrate_v1_adds_current_schema_version() {
        val migrated = SceneMigrations.migrate(v1Json)
        assertNotNull(migrated)
        assertEquals(SceneMigrations.CURRENT, SceneMigrations.detectVersion(migrated!!))
    }

    @Test fun decode_result_ok_for_v1_scene() {
        val result = decodeResult(v1Json)
        assertTrue("expected Ok, got $result", result is DecodeResult.Ok)
        assertEquals(SceneMigrations.CURRENT, (result as DecodeResult.Ok).scene.schemaVersion)
    }

    @Test fun too_new_scene_is_rejected_not_overwritten() {
        val future = """{"schemaVersion":${SceneMigrations.CURRENT + 10},"elements":[],"wires":[]}"""
        assertEquals(SceneMigrations.CURRENT + 10, SceneMigrations.detectVersion(future))
        val result = decodeResult(future)
        assertTrue("expected TooNew, got $result", result is DecodeResult.TooNew)
        assertEquals(SceneMigrations.CURRENT + 10, (result as DecodeResult.TooNew).foundVersion)
    }

    @Test fun corrupt_json_returns_corrupt() {
        assertEquals(null, SceneMigrations.detectVersion("{not valid json"))
        assertTrue(decodeResult("{not valid json") is DecodeResult.Corrupt)
        assertTrue(decodeResult("") is DecodeResult.Corrupt)
    }

    @Test fun current_scene_roundtrips_with_schema_version() {
        val scene = BoardScene()
        val encoded = SceneCodec.encode(scene)
        assertEquals(SceneMigrations.CURRENT, SceneMigrations.detectVersion(encoded))
        val decoded = SceneCodec.decodeOrNull(encoded)
        assertNotNull(decoded)
        assertEquals(SceneMigrations.CURRENT, decoded!!.schemaVersion)
    }
}
