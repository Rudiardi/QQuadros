package br.com.qquadros.domain.docs

import br.com.qquadros.domain.calc.CalculationReport
import br.com.qquadros.domain.calc.CircuitCalculation
import br.com.qquadros.domain.calc.ElectricalCalculator
import br.com.qquadros.domain.calc.PhaseBalance
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.BoardWire
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.LoadKind
import br.com.qquadros.domain.model.LoadPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadScheduleTest {

    @Test fun build_schedule_from_report() {
        val breaker = BoardElement(
            type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 0f, y = 0f,
            poles = 1, ratedCurrent = 16
        )
        val load = BoardElement(
            type = ElementType.LOAD, x = 80f, y = 100f, loadPowerW = 1000,
            loadKind = LoadKind.LIGHTING, poles = 1, loadName = "Iluminacao",
            phase = LoadPhase.L1
        )
        val wire = BoardWire(fromId = breaker.id, toId = load.id, fromContactIndex = 1, toContactIndex = 0)
        val scene = BoardScene(elements = listOf(breaker, load), wires = listOf(wire))
        val report = ElectricalCalculator.calculate(scene)
        val schedule = LoadSchedule.build(scene, report)
        assertEquals(1, schedule.lines.size)
        assertEquals(1, schedule.lines[0].circuitNumber)
        assertEquals("Iluminacao", schedule.lines[0].description)
        assertEquals(1000, schedule.lines[0].powerW)
        assertTrue(schedule.totalInstalledPowerW > 0)
    }

    @Test fun csv_contains_headers_and_data() {
        val breaker = BoardElement(
            type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 0f, y = 0f, poles = 1, ratedCurrent = 16
        )
        val load = BoardElement(
            type = ElementType.LOAD, x = 80f, y = 100f, loadPowerW = 500,
            loadKind = LoadKind.OUTLETS, poles = 1, loadName = "Tomadas"
        )
        val wire = BoardWire(fromId = breaker.id, toId = load.id, fromContactIndex = 1, toContactIndex = 0)
        val scene = BoardScene(elements = listOf(breaker, load), wires = listOf(wire))
        val report = ElectricalCalculator.calculate(scene)
        val schedule = LoadSchedule.build(scene, report)
        val csv = LoadSchedule.toCsv(schedule)
        assertTrue(csv.contains("Circuito"))
        assertTrue(csv.contains("Tomadas"))
        assertTrue(csv.contains("Totais"))
    }

    @Test fun empty_report_produces_empty_lines() {
        val scene = BoardScene()
        val report = ElectricalCalculator.calculate(scene)
        val schedule = LoadSchedule.build(scene, report)
        assertTrue(schedule.lines.isEmpty())
    }
}
