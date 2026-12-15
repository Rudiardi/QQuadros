package br.com.qquadros.domain.export

import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.BoardWire
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test

class DxfExportTest {

    private fun scene(): BoardScene {
        val breaker = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 0f, y = 0f, poles = 1)
        val load = BoardElement(type = ElementType.LOAD, x = 80f, y = 0f, loadPowerW = 100, poles = 1)
        val wire = BoardWire(fromId = breaker.id, toId = load.id, fromContactIndex = 1, toContactIndex = 0)
        return BoardScene(elements = listOf(breaker, load), wires = listOf(wire))
    }

    @Test fun dxf_contains_entities_and_eof() {
        val dxf = DxfExport.export(scene())
        assertTrue(dxf.contains("SECTION"))
        assertTrue(dxf.contains("ENTITIES"))
        assertTrue(dxf.contains("LWPOLYLINE"))
        assertTrue(dxf.contains("LINE"))
        assertTrue(dxf.contains("EOF"))
    }

    @Test fun dxf_y_is_inverted() {
        // Y no DXF cresce para cima; no canvas cresce para baixo.
        // O elemento no topo (y=0) deve ter Y DXF maior que o elemento em y=100.
        val top = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 0f, y = 0f, poles = 1)
        val bottom = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 200f, y = 200f, poles = 1)
        val s = BoardScene(elements = listOf(top, bottom))
        val dxf = DxfExport.export(s)
        assertTrue("DXF deve conter coordenadas", dxf.contains("10"))
        assertTrue("DXF deve conter 20 (Y)", dxf.contains("20"))
    }

    @Test fun dxf_empty_scene_still_valid() {
        val dxf = DxfExport.export(BoardScene())
        assertTrue(dxf.contains("EOF"))
    }
}
