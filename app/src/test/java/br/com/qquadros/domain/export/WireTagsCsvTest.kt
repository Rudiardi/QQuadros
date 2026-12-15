package br.com.qquadros.domain.export

import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.BoardWire
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import org.junit.Assert.assertTrue
import org.junit.Test

class WireTagsCsvTest {

    @Test fun csv_contains_headers_and_wire_data() {
        val b = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 0f, y = 0f, poles = 1)
        val l = BoardElement(type = ElementType.LOAD, x = 80f, y = 0f, poles = 1, loadName = "Tomadas")
        val w = BoardWire(
            fromId = b.id, toId = l.id, fromContactIndex = 1, toContactIndex = 0,
            color = "#2875C7", section = "2,5", tag = "01", tagEnabled = true
        )
        val s = BoardScene(elements = listOf(b, l), wires = listOf(w))
        val csv = WireTagsCsv.export(s)
        assertTrue(csv.contains("Codigo"))
        assertTrue(csv.contains("Cor"))
        assertTrue(csv.contains("01"))
        assertTrue(csv.contains("#2875C7"))
        assertTrue(csv.contains("Tomadas"))
    }

    @Test fun csv_empty_wires_produces_headers_only() {
        val s = BoardScene()
        val csv = WireTagsCsv.export(s)
        assertTrue(csv.contains("Codigo"))
        assertTrue(csv.contains("QQuadros - Lista de Anilhas"))
    }
}
