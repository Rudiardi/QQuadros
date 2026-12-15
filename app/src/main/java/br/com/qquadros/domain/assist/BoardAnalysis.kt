package br.com.qquadros.domain.assist

import br.com.qquadros.domain.calc.ElectricalCalculator
import br.com.qquadros.domain.calc.CalculationReport
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.verify.AssemblyVerifier
import br.com.qquadros.domain.verify.VerificationResult

/**
 * Análise de quadro — consolida cálculo elétrico + verificação de montagem.
 * Logica pura para testes JVM.
 */
object BoardAnalysis {

    data class AnalysisResult(
        val report: CalculationReport,
        val verification: VerificationResult,
        val summary: String
    )

    fun analyze(scene: BoardScene, ignoredRules: Set<String> = emptySet()): AnalysisResult {
        val report = ElectricalCalculator.calculate(scene)
        val verification = AssemblyVerifier.verify(scene, report, ignoredRules)
        val circuitCount = report.circuits.size
        val loadCount = report.circuits.mapNotNull { it.load.loadPowerW }.size
        val totalPower = report.circuits.sumOf { it.powerW }
        val errorCount = verification.errors.size
        val warningCount = verification.warnings.size
        val summary = buildString {
            appendLine("Circuitos rastreados: $circuitCount")
            appendLine("Cargas com potência: $loadCount")
            appendLine("Potência total instalada: ${totalPower} W")
            appendLine("Erros de montagem: $errorCount")
            appendLine("Avisos: $warningCount")
            if (report.disconnectedLoads.isNotEmpty()) {
                appendLine("Cargas desconectadas: ${report.disconnectedLoads.size}")
            }
            report.phaseBalance?.let { bal ->
                appendLine("Desequilíbrio de fases: ${String.format("%.1f", bal.imbalancePercent)}%")
            }
        }
        return AnalysisResult(report, verification, summary.trim())
    }
}
