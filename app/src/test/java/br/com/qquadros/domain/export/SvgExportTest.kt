package br.com.qquadros.domain.export

import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class SvgExportTest {

    @Test fun svg_contains_xml_and_elements() {
        val b = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 0f, y = 0f, poles = 1)
        val s = BoardScene(elements = listOf(b))
        val svg = SvgExport.export(s)
        assertTrue(svg.startsWith("<?xml"))
        assertTrue(svg.contains("<svg"))
        assertTrue(svg.contains("<rect"))
        assertTrue(svg.contains("</svg>"))
    }

    @Test fun svg_contains_wires_as_polylines() {
        val b = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 0f, y = 0f, poles = 1)
        val l = BoardElement(type = ElementType.LOAD, x = 80f, y = 0f, poles = 1)
        val w = br.com.qquadros.domain.model.BoardWire(fromId = b.id, toId = l.id, fromContactIndex = 1, toContactIndex = 0)
        val s = BoardScene(elements = listOf(b, l), wires = listOf(w))
        val svg = SvgExport.export(s)
        assertTrue(svg.contains("polyline"))
    }

    @Test fun svg_empty_scene_returns_empty_svg() {
        val svg = SvgExport.export(BoardScene())
        assertTrue(svg.contains("<svg"))
        assertFalse(svg.contains("<rect")) // sem elementos
    }

    @Test fun svg_label_escaped() {
        val b = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 0f, y = 0f, poles = 1, label = "<test>&\"")
        val s = BoardScene(elements = listOf(b))
        val svg = SvgExport.export(s)
        assertTrue(svg.contains("&lt;test&gt;&amp;&quot;"))
    }
}
