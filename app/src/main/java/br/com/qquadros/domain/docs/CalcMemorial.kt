package br.com.qquadros.domain.docs

import br.com.qquadros.domain.calc.CalculationReport
import br.com.qquadros.domain.calc.ElectricalCalculator
import br.com.qquadros.domain.tables.TableRepository
import br.com.qquadros.domain.model.BoardScene
import java.util.Locale

/**
 * Memorial de calculo — documento tecnico com formulas, fontes/status das tabelas
 * e aviso de conferencia por profissional habilitado.
 *
 * Logica pura para testes JVM. O texto e gerado em portugues.
 */
object CalcMemorial {

    data class MemorialSection(
        val title: String,
        val content: String
    )

    data class Memorial(
        val sections: List<MemorialSection>,
        val tableSources: List<TableRepository.TableMetadata>,
        val usesUnvalidatedTables: Boolean,
        val disclaimer: String
    )

    fun build(scene: BoardScene, report: CalculationReport): Memorial {
        val sections = mutableListOf<MemorialSection>()

        sections += MemorialSection(
            "1. Dados de entrada",
            buildString {
                appendLine("Alimentacao: ${scene.supplyType.title}")
                appendLine("Tensao: ${scene.voltage} V")
                appendLine("Componentes: ${scene.elements.size}")
                appendLine("Condutores: ${scene.wires.size}")
            }
        )

        sections += MemorialSection(
            "2. Metodologia",
            buildString {
                appendLine("Corrente de projeto (Ib):")
                appendLine("  Monofasico: Ib = P / (V x cos)")
                appendLine("  Trifasico:  Ib = S / (raiz(3) x Vff x cos)")
                appendLine()
                appendLine("Queda de tensao:")
                appendLine("  Mono: dV = 2 x L x I x (R cos + X sen) / S")
                appendLine("  Tri:  dV = raiz(3) x L x I x (R cos + X sen) / S")
                appendLine()
                appendLine("Resistividade do cobre a 70C: 0,0206 ohm.mm2/m")
                appendLine("Reatancia linear aproximada: 0,00008 ohm/m")
                appendLine("Limite de queda de tensao de referencia: 4%")
            }
        )

        sections += MemorialSection(
            "3. Resultados por circuito",
            buildString {
                report.circuits.forEach { c ->
                    appendLine("Circuito ${c.number} - ${c.load.loadName.ifBlank { c.load.loadKind.title }}:")
                    appendLine("  P = ${c.powerW} W")
                    appendLine("  Ib = ${fmt(c.designCurrentA)} A")
                    appendLine("  Secao por ampacidade = ${fmt(c.ampacitySectionMm2)} mm2 (Iz = ${fmt(c.ampacityIzA)} A)")
                    appendLine("  Secao por queda = ${c.voltageDropSectionMm2?.let { fmt(it) + " mm2" } ?: "nao avaliada"}")
                    appendLine("  Secao final = ${fmt(c.finalSectionMm2)} mm2")
                    appendLine("  Disjuntor sugerido = ${c.suggestedBreakerA?.let { "$it A" } ?: "sem recomendacao"}")
                    if (c.referenceLimitExceeded) appendLine("  AVISO: corrente acima do limite da tabela de referencia")
                    if (c.voltageDropNotEvaluated) appendLine("  AVISO: queda de tensao nao avaliada")
                    appendLine()
                }
                if (report.circuits.isEmpty()) {
                    appendLine("Nenhum circuito rastreado com carga e potencia cadastrada.")
                }
            }
        )

        report.phaseBalance?.let { balance ->
            sections += MemorialSection(
                "4. Equilibrio de fases",
                buildString {
                    appendLine("L1 = ${fmt(balance.l1W)} W")
                    appendLine("L2 = ${fmt(balance.l2W)} W")
                    appendLine("L3 = ${fmt(balance.l3W)} W")
                    appendLine("Desequilibrio = ${fmt(balance.imbalancePercent)}%")
                    if (balance.warning) appendLine("ATENCAO: desequilibrio acima de 20%")
                }
            )
        }

        val tableSources = mutableListOf<TableRepository.TableMetadata>()
        TableRepository.get("ampacity_copper_pvc")?.let { tableSources += it.metadata }

        sections += MemorialSection(
            "5. Fontes das tabelas",
            buildString {
                if (tableSources.isEmpty()) {
                    appendLine("Tabelas: embutidas no codigo (referencia didatica simplificada).")
                } else {
                    tableSources.forEach { meta ->
                        appendLine("- ${meta.fonte}")
                        appendLine("  Validada: ${if (meta.validated) "sim" else "NAO"}")
                        appendLine("  Unidade: ${meta.unidade}")
                    }
                }
            }
        )

        val disclaimer = buildString {
            appendLine("AVISO LEGAL")
            appendLine("Este memorial e um pre-dimensionamento gerado automaticamente por software.")
            appendLine("Nao substitui o projeto executivo nem a verificacao de conformidade com a")
            appendLine("ABNT NBR 5410. Os resultados devem ser conferidos por profissional habilitado")
            appendLine("(CREA/CONFEA) antes da execucao da instalacao eletrica.")
            if (tableSources.any { !it.validated }) {
                appendLine()
                appendLine("As tabelas utilizadas NAO estao validadas contra a norma vigente.")
                appendLine("Os valores sao referencias didaticas simplificadas.")
            }
        }

        return Memorial(sections, tableSources, tableSources.any { !it.validated }, disclaimer)
    }

    private fun fmt(value: Double): String = String.format(Locale("pt", "BR"), "%.2f", value)
}
