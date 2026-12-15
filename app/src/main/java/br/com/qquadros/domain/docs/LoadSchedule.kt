package br.com.qquadros.domain.docs

import br.com.qquadros.domain.calc.CalculationReport
import br.com.qquadros.domain.calc.CircuitCalculation
import br.com.qquadros.domain.model.BoardScene
import java.util.Locale

/**
 * Quadro de cargas — memorial de cargas com totais, demanda e desequilibrio.
 * Logica pura para testes JVM. Gera CSV com separador ';' e virgula decimal pt-BR.
 */
object LoadSchedule {

    data class LoadLine(
        val circuitNumber: Int,
        val description: String,
        val powerW: Int,
        val phase: String,
        val designCurrentA: Double,
        val sectionMm2: Double,
        val breakerA: Int,
        val voltageDropPercent: Double?
    )

    data class Schedule(
        val lines: List<LoadLine>,
        val totalInstalledPowerW: Double,
        val totalDemandPowerW: Double,
        val phaseImbalancePercent: Double,
        val l1W: Double,
        val l2W: Double,
        val l3W: Double
    )

    fun build(scene: BoardScene, report: CalculationReport): Schedule {
        val lines = report.circuits.map { c ->
            LoadLine(
                circuitNumber = c.number,
                description = c.load.loadName.ifBlank { c.load.loadKind.title },
                powerW = c.powerW,
                phase = c.load.phase.name,
                designCurrentA = c.designCurrentA,
                sectionMm2 = c.finalSectionMm2,
                breakerA = c.protection.ratedCurrent,
                voltageDropPercent = c.voltageDropPercent
            )
        }
        val balance = report.phaseBalance
        return Schedule(
            lines = lines,
            totalInstalledPowerW = lines.sumOf { it.powerW.toDouble() },
            totalDemandPowerW = report.circuits.sumOf { it.powerW.toDouble() * it.load.demandFactor.toDouble() },
            phaseImbalancePercent = balance?.imbalancePercent ?: 0.0,
            l1W = balance?.l1W ?: 0.0,
            l2W = balance?.l2W ?: 0.0,
            l3W = balance?.l3W ?: 0.0
        )
    }

    fun toCsv(schedule: Schedule): String {
        val out = StringBuilder()
        fun row(vararg values: String) {
            out.append(values.joinToString(";") { v ->
                "\"" + v.replace("\"", "\"\"").replace("\n", " ") + "\""
            }).append("\r\n")
        }
        row("QQuadros - Quadro de Cargas")
        row()
        row("Circuito", "Descricao", "Potencia (W)", "Fase", "IB (A)", "Secao (mm2)", "Disjuntor (A)", "Queda (%)")
        schedule.lines.forEach { line ->
            row(
                line.circuitNumber.toString(),
                line.description,
                line.powerW.toString(),
                line.phase,
                fmt(line.designCurrentA),
                fmt(line.sectionMm2),
                line.breakerA.toString(),
                line.voltageDropPercent?.let { fmt(it) } ?: "-"
            )
        }
        row()
        row("Totais")
        row("Potencia instalada (W)", schedule.totalInstalledPowerW.toString())
        row("Potencia demanda (W)", schedule.totalDemandPowerW.toString())
        row("L1 (W)", fmt(schedule.l1W))
        row("L2 (W)", fmt(schedule.l2W))
        row("L3 (W)", fmt(schedule.l3W))
        row("Desequilibrio (%)", fmt(schedule.phaseImbalancePercent))
        return out.toString()
    }

    private fun fmt(value: Double): String = String.format(Locale("pt", "BR"), "%.2f", value)
}
