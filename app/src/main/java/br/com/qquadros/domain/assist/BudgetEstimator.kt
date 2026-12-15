package br.com.qquadros.domain.assist

import br.com.qquadros.domain.bom.BomBuilder
import br.com.qquadros.domain.bom.BomLine
import br.com.qquadros.domain.bom.BomOptions
import br.com.qquadros.domain.calc.CalculationReport
import br.com.qquadros.domain.model.BoardScene
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Orçamento configurável a partir da BOM — sem inventar preços.
 * O usuário fornece uma tabela de preços (PriceTable) e o orçamento é calculado
 * deterministicamente. Logica pura para testes JVM.
 */
object BudgetEstimator {

    @Serializable
    data class PriceEntry(
        val lineKey: String,
        val unitPriceBRL: Double,
        val label: String = ""
    )

    @Serializable
    data class PriceTable(
        val entries: List<PriceEntry> = emptyList(),
        val source: String = "",
        val validated: Boolean = false
    ) {
        fun priceFor(lineKey: String): Double? =
            entries.firstOrNull { it.lineKey == lineKey }?.unitPriceBRL
    }

    data class BudgetLine(
        val description: String,
        val quantity: Double,
        val unit: String,
        val unitPriceBRL: Double?,
        val totalBRL: Double,
        val hasPrice: Boolean
    )

    data class Budget(
        val lines: List<BudgetLine>,
        val totalBRL: Double,
        val linesWithoutPrice: Int
    )

    fun estimate(
        scene: BoardScene,
        report: CalculationReport? = null,
        priceTable: PriceTable = PriceTable(),
        options: BomOptions = BomOptions()
    ): Budget {
        val bom = BomBuilder.build(scene, report, options)
        val lines = bom.map { line ->
            val price = priceTable.priceFor(line.lineKey)
            val total = if (price != null) price * line.quantity else 0.0
            BudgetLine(
                description = line.description,
                quantity = line.quantity,
                unit = line.unit,
                unitPriceBRL = price,
                totalBRL = total,
                hasPrice = price != null
            )
        }
        val total = lines.sumOf { it.totalBRL }
        val withoutPrice = lines.count { !it.hasPrice }
        return Budget(lines, total, withoutPrice)
    }
}
