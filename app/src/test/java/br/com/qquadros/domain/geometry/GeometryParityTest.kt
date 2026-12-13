package br.com.qquadros.domain.geometry

import br.com.qquadros.domain.Units
import br.com.qquadros.domain.model.BoardElement
import org.junit.Assert.assertEquals
import org.junit.Test

class GeometryParityTest {

    @Test fun module_px_is_40() {
        assertEquals(40f, BoardGeometry.MODULE_PX)
    }

    @Test fun device_height_is_184() {
        assertEquals(184f, BoardGeometry.DEVICE_HEIGHT_PX)
    }

    @Test fun busbar_and_grid_constants_match_canvas() {
        assertEquals(10f, BoardGeometry.GRID_STEP_PX)
        assertEquals(26f, BoardGeometry.COMB_BUSBAR_HEIGHT_PX)
        assertEquals(38f, BoardGeometry.NODE_BUSBAR_HEIGHT_PX)
        assertEquals(82f, BoardGeometry.NON_DEVICE_HEIGHT_PX)
    }

    @Test fun boardelement_companion_aliases_geometry_single_source() {
        assertEquals(BoardGeometry.MODULE_PX, BoardElement.MODULE_PX)
        assertEquals(BoardGeometry.DEVICE_HEIGHT_PX, BoardElement.HEIGHT_PX)
    }

    @Test fun din_module_is_17_5mm() {
        assertEquals(17.5f, Units.DIN_MODULE_MM)
    }

    @Test fun forty_pixels_is_one_din_module_in_meters() {
        assertEquals(0.0175f, Units.pxToMeters(40f), 1e-6f)
    }

    @Test fun modules_to_meters_roundtrip() {
        val m = Units.modulesToMeters(4f)
        assertEquals(0.07f, m, 1e-6f)
        assertEquals(4f, Units.metersToModules(m), 1e-4f)
    }
}
