package br.com.qquadros.domain.share

import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneShareTest {

    private fun sampleScene(): BoardScene {
        val b = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 0f, y = 0f, poles = 1)
        return BoardScene(elements = listOf(b))
    }

    @Test fun encode_decode_roundtrip() {
        val scene = sampleScene()
        val encoded = SceneShare.encode(scene, "Teste")
        val decoded = SceneShare.decode(encoded)
        assertNotNull(decoded)
        assertEquals(1, decoded!!.elements.size)
    }

    @Test fun decode_invalid_returns_null() {
        assertNull(SceneShare.decode(""))
        assertNull(SceneShare.decode("not json"))
        assertNull(SceneShare.decode("{\"format\":\"other\"}"))
    }

    @Test fun qr_split_and_reassemble_single_part() {
        val payload = "hello world"
        val parts = SceneShare.splitForQr(payload)
        assertEquals(1, parts.size)
        assertTrue(parts[0].startsWith("QQ1|1|1|"))
        val reassembled = SceneShare.reassembleFromQr(parts)
        assertEquals(payload, reassembled)
    }

    @Test fun qr_split_and_reassemble_multiple_parts() {
        val payload = "x".repeat(2000) // excede 800 chars por QR
        val parts = SceneShare.splitForQr(payload, maxPayloadPerQr = 500)
        assertTrue(parts.size > 1)
        val reassembled = SceneShare.reassembleFromQr(parts)
        assertEquals(payload, reassembled)
    }

    @Test fun qr_incomplete_parts_return_null() {
        val payload = "x".repeat(2000)
        val parts = SceneShare.splitForQr(payload, maxPayloadPerQr = 500)
        val incomplete = parts.dropLast(1) // remove ultima parte
        assertNull(SceneShare.reassembleFromQr(incomplete))
    }

    @Test fun is_qq_part_detects_format() {
        assertTrue(SceneShare.isQqPart("QQ1|1|1|abc"))
        assertTrue(!SceneShare.isQqPart("not a qr"))
    }
}
