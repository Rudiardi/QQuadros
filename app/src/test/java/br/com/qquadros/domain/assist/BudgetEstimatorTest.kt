package br.com.qquadros.domain.assist

import br.com.qquadros.domain.bom.BomOptions
import br.com.qquadros.domain.calc.ElectricalCalculator
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.BoardWire
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.LoadKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetEstimatorTest {

    @Test fun estimate_with_price_table_calculates_total() {
        val b = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 0f, y = 0f, poles = 1, ratedCurrent = 16, tripCurve = br.com.qquadros.domain.model.TripCurve.C)
        val l = BoardElement(type = ElementType.LOAD, x = 80f, y = 0f, loadPowerW = 500, loadKind = LoadKind.OUTLETS, poles = 1)
        val w = BoardWire(fromId = b.id, toId = l.id, fromContactIndex = 1, toContactIndex = 0)
        val s = BoardScene(elements = listOf(b, l), wires = listOf(w))
        val report = ElectricalCalculator.calculate(s)

        val priceTable = BudgetEstimator.PriceTable(
            entries = listOf(
                BudgetEstimator.PriceEntry("breaker_C_16_1", 15.0, "Disjuntor C16 1P"),
                BudgetEstimator.PriceEntry("cable_#2875C7_null_2,5", 3.5, "Cabo 2,5mm²")
            ),
            source = "Tabela de teste",
            validated = false
        )
        val budget = BudgetEstimator.estimate(s, report, priceTable)
        assertTrue(budget.totalBRL > 0.0)
        assertTrue(budget.lines.any { it.hasPrice })
    }

    @Test fun estimate_without_price_table_shows_zero_total() {
        val s = BoardScene()
        val budget = BudgetEstimator.estimate(s, null, BudgetEstimator.PriceTable())
        assertEquals(0.0, budget.totalBRL, 0.001)
        assertEquals(0, budget.linesWithoutPrice)
    }

    @Test fun estimate_counts_lines_without_price() {
        val b = BoardElement(type = ElementType.DEVICE, kind = DeviceKind.BREAKER_1P, x = 0f, y = 0f, poles = 1, ratedCurrent = 16)
        val s = BoardScene(elements = listOf(b))
        val budget = BudgetEstimator.estimate(s, null, BudgetEstimator.PriceTable())
        assertTrue(budget.linesWithoutPrice > 0)
    }
}
