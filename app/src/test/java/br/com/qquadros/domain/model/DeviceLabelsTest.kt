package br.com.qquadros.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceLabelsTest {

    @Test fun breaker_short_label_is_curve_plus_current() {
        val e = BoardElement(kind = DeviceKind.BREAKER_1P, tripCurve = TripCurve.C, ratedCurrent = 50, poles = 1)
        assertEquals("C50A", DeviceLabels.shortLabel(e))
    }

    @Test fun rcd_short_label_has_current_sensitivity_and_type() {
        val e = BoardElement(kind = DeviceKind.RCD_2P, ratedCurrent = 40, sensitivityMa = 30, rcdType = RcdType.A, poles = 2)
        assertEquals("40A·30mA·A", DeviceLabels.shortLabel(e))
    }

    @Test fun rail_short_label_shows_length_in_mm() {
        val e = BoardElement(type = ElementType.RAIL, lengthMm = 200)
        assertEquals("200mm", DeviceLabels.shortLabel(e))
    }

    @Test fun source_short_label_shows_voltage() {
        val e = BoardElement(type = ElementType.SOURCE, sourceVoltage = 220, sourceSupplyType = SupplyType.MONOPHASE)
        assertEquals("220V", DeviceLabels.shortLabel(e))
    }

    @Test fun surge_detail_label_has_class_and_in() {
        val e = BoardElement(kind = DeviceKind.DPS_2P, spdClass = SpdClass.TEST_CLASS_2, inCurrent = 20, poles = 2)
        val detail = DeviceLabels.detailLabel(e)
        assertTrue(detail.contains("2"))
        assertTrue(detail.contains("In"))
    }
}
