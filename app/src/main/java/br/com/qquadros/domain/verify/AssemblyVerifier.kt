package br.com.qquadros.domain.verify

import br.com.qquadros.domain.calc.CircuitTracer
import br.com.qquadros.domain.calc.ElectricalCalculator
import br.com.qquadros.domain.calc.CalculationReport
import br.com.qquadros.domain.geometry.BoardGeometry
import br.com.qquadros.domain.geometry.RailLayout
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.LoadKind
import br.com.qquadros.domain.model.SupplyType
import kotlin.math.abs

/** Tipo de regra de verificacao de montagem. */
enum class AssemblyRule(val title: String, val severity: Severity) {
    LOAD_WITHOUT_PROTECTION("Carga sem protecao", Severity.ERROR),
    PROTECTION_BELOW_DESIGN_CURRENT("Protecao abaixo da corrente de projeto", Severity.ERROR),
    PROTECTION_ABOVE_CABLE_CAPACITY("Protecao acima da capacidade do cabo", Severity.ERROR),
    WIRE_SECTION_BELOW_CALCULATED("Secao do cabo abaixo do calculado", Severity.WARNING),
    OUTLET_OR_SHOWER_WITHOUT_RCD("Tomada ou chuveiro sem DR", Severity.ERROR),
    NO_SURGE_PROTECTION("Sem protecao contra surtos (DPS)", Severity.WARNING),
    PHASE_IMBALANCE("Desequilibrio de fases", Severity.WARNING),
    DEVICE_OVERLAP_OR_OFF_RAIL("Dispositivo sobreposto ou fora do trilho", Severity.WARNING),
    DEVICE_WITHOUT_WIRES("Dispositivo sem fios conectados", Severity.INFO),
    NEUTRAL_PE_COLOR_CONVENTION("Cor do condutor nao segue convencao", Severity.WARNING),
    BREAKING_CAPACITY_BELOW_ICC("Capacidade de interrupcao abaixo do ICC", Severity.WARNING);

    val id: String get() = name
}

enum class Severity { ERROR, WARNING, INFO }

data class VerificationFinding(
    val rule: AssemblyRule,
    val elementIds: List<String>,
    val message: String,
    val detail: String = ""
)

data class VerificationResult(
    val findings: List<VerificationFinding>,
    val ignoredRules: Set<String>
) {
    val errors get() = findings.filter { it.rule.severity == Severity.ERROR }
    val warnings get() = findings.filter { it.rule.severity == Severity.WARNING }
    val infos get() = findings.filter { it.rule.severity == Severity.INFO }
    val passed get() = errors.isEmpty()
}

/**
 * Verificador de montagem — logica pura (sem android.*) para testes JVM.
 *
 * Analisa a cena e o relatorio de calculo em busca de problemas de montagem
 * conforme as 11 regras. Suporta [ignoredRules] para o usuario silenciar regras.
 */
object AssemblyVerifier {

    fun verify(
        scene: BoardScene,
        report: CalculationReport? = null,
        ignoredRules: Set<String> = emptySet()
    ): VerificationResult {
        val calcReport = report ?: ElectricalCalculator.calculate(scene)
        val findings = mutableListOf<VerificationFinding>()
        val activeRules = AssemblyRule.entries.filter { it.id !in ignoredRules }

        for (rule in activeRules) {
            when (rule) {
                AssemblyRule.LOAD_WITHOUT_PROTECTION -> checkLoadWithoutProtection(calcReport, findings)
                AssemblyRule.PROTECTION_BELOW_DESIGN_CURRENT -> checkProtectionBelowDesignCurrent(calcReport, findings)
                AssemblyRule.PROTECTION_ABOVE_CABLE_CAPACITY -> checkProtectionAboveCableCapacity(calcReport, findings)
                AssemblyRule.WIRE_SECTION_BELOW_CALCULATED -> checkWireSectionBelowCalculated(scene, calcReport, findings)
                AssemblyRule.OUTLET_OR_SHOWER_WITHOUT_RCD -> checkOutletOrShowerWithoutRCD(scene, calcReport, findings)
                AssemblyRule.NO_SURGE_PROTECTION -> checkNoSurgeProtection(scene, findings)
                AssemblyRule.PHASE_IMBALANCE -> checkPhaseImbalance(calcReport, findings)
                AssemblyRule.DEVICE_OVERLAP_OR_OFF_RAIL -> checkDeviceOverlapOrOffRail(scene, findings)
                AssemblyRule.DEVICE_WITHOUT_WIRES -> checkDeviceWithoutWires(scene, findings)
                AssemblyRule.NEUTRAL_PE_COLOR_CONVENTION -> checkNeutralPeColorConvention(scene, findings)
                AssemblyRule.BREAKING_CAPACITY_BELOW_ICC -> checkBreakingCapacityBelowIcc(scene, calcReport, findings)
            }
        }
        return VerificationResult(findings.toList(), ignoredRules)
    }

    private fun checkLoadWithoutProtection(report: CalculationReport, findings: MutableList<VerificationFinding>) {
        if (report.disconnectedLoads.isNotEmpty()) {
            findings += VerificationFinding(
                AssemblyRule.LOAD_WITHOUT_PROTECTION,
                report.disconnectedLoads.map { it.id },
                "${report.disconnectedLoads.size} carga(s) sem protecao ou desconectada(s)"
            )
        }
    }

    private fun checkProtectionBelowDesignCurrent(report: CalculationReport, findings: MutableList<VerificationFinding>) {
        report.circuits.forEach { c ->
            if (!c.referenceLimitExceeded && c.protection.ratedCurrent.toDouble() + 1e-6 < c.designCurrentA) {
                findings += VerificationFinding(
                    AssemblyRule.PROTECTION_BELOW_DESIGN_CURRENT,
                    listOf(c.protection.id),
                    "Circuito ${c.number}: disjuntor ${c.protection.ratedCurrent}A < IB ${String.format("%.1f", c.designCurrentA)}A"
                )
            }
        }
    }

    private fun checkProtectionAboveCableCapacity(report: CalculationReport, findings: MutableList<VerificationFinding>) {
        report.circuits.forEach { c ->
            if (!c.referenceLimitExceeded && c.protection.ratedCurrent.toDouble() > c.ampacityIzA + 1e-6) {
                findings += VerificationFinding(
                    AssemblyRule.PROTECTION_ABOVE_CABLE_CAPACITY,
                    listOf(c.protection.id),
                    "Circuito ${c.number}: disjuntor ${c.protection.ratedCurrent}A > Iz ${String.format("%.1f", c.ampacityIzA)}A"
                )
            }
        }
    }

    private fun checkWireSectionBelowCalculated(scene: BoardScene, report: CalculationReport, findings: MutableList<VerificationFinding>) {
        report.circuits.forEach { c ->
            c.wireIds.mapNotNull { id -> scene.wires.firstOrNull { it.id == id } }.forEach { wire ->
                val wireSection = wire.section.replace(",", ".").toDoubleOrNull()
                if (wireSection != null && wireSection + 1e-6 < c.finalSectionMm2) {
                    findings += VerificationFinding(
                        AssemblyRule.WIRE_SECTION_BELOW_CALCULATED,
                        listOf(wire.id),
                        "Circuito ${c.number}: cabo ${wire.section} mm2 < calculado ${String.format("%.1f", c.finalSectionMm2)} mm2"
                    )
                }
            }
        }
    }

    private fun checkOutletOrShowerWithoutRCD(scene: BoardScene, report: CalculationReport, findings: MutableList<VerificationFinding>) {
        val protectedLoadIds = report.circuits.map { it.load.id }.toSet()
        val rcdProtectedIds = mutableSetOf<String>()
        val rcds = scene.elements.filter { it.type == ElementType.DEVICE && it.category == DeviceCategory.RESIDUAL }
        rcds.forEach { rcd ->
            val trace = CircuitTracer.trace(scene.copy(elements = scene.elements, wires = scene.wires.filter {
                it.fromId == rcd.id || it.toId == rcd.id
            }))
            rcdProtectedIds += trace.circuits.map { it.load.id }
        }
        // Simplificado: verifica se a carga e protegida por um DR no mesmo circuito.
        scene.elements.filter { it.type == ElementType.LOAD && it.id in protectedLoadIds }
            .filter { it.loadKind == LoadKind.OUTLETS || it.loadKind == LoadKind.SHOWER }
            .forEach { load ->
                val circuit = report.circuits.firstOrNull { it.load.id == load.id }
                val hasRcd = circuit != null && rcdProtectedIds.contains(load.id)
                if (!hasRcd) {
                    val circuitHasRcd = report.circuits.any {
                        it.load.id == load.id && it.protection.category == DeviceCategory.RESIDUAL
                    }
                    if (!circuitHasRcd) {
                        findings += VerificationFinding(
                            AssemblyRule.OUTLET_OR_SHOWER_WITHOUT_RCD,
                            listOf(load.id),
                            "${load.loadName.ifBlank { load.loadKind.title }}: ${load.loadKind.title} exige protecao por DR"
                        )
                    }
                }
            }
    }

    private fun checkNoSurgeProtection(scene: BoardScene, findings: MutableList<VerificationFinding>) {
        val hasSpd = scene.elements.any {
            it.type == ElementType.DEVICE && it.category == DeviceCategory.SURGE
        }
        if (!hasSpd) {
            findings += VerificationFinding(
                AssemblyRule.NO_SURGE_PROTECTION,
                emptyList(),
                "Nenhum DPS (protetor contra surtos) encontrado no quadro"
            )
        }
    }

    private fun checkPhaseImbalance(report: CalculationReport, findings: MutableList<VerificationFinding>) {
        report.phaseBalance?.let { balance ->
            if (balance.warning) {
                findings += VerificationFinding(
                    AssemblyRule.PHASE_IMBALANCE,
                    emptyList(),
                    "Desequilibrio de ${String.format("%.1f", balance.imbalancePercent)}% (limite 20%)"
                )
            }
        }
    }

    private fun checkDeviceOverlapOrOffRail(scene: BoardScene, findings: MutableList<VerificationFinding>) {
        val rails = scene.elements.filter { it.type == ElementType.RAIL }
        val devices = scene.elements.filter {
            it.type != ElementType.RAIL && it.type != ElementType.TEXT_LABEL && it.type != ElementType.MARKING
        }
        // Sobreposicao entre dispositivos na mesma fileira
        for (i in devices.indices) {
            for (j in i + 1 until devices.size) {
                if (RailLayout.overlaps(devices[i], devices[j])) {
                    findings += VerificationFinding(
                        AssemblyRule.DEVICE_OVERLAP_OR_OFF_RAIL,
                        listOf(devices[i].id, devices[j].id),
                        "Sobreposicao entre ${devices[i].label.ifBlank { devices[i].kind?.title ?: "dispositivo" }} e ${devices[j].label.ifBlank { devices[j].kind?.title ?: "dispositivo" }}"
                    )
                }
            }
        }
        // Dispositivo fora de trilho (sem snap em qualquer trilho)
        if (rails.isNotEmpty()) {
            devices.forEach { device ->
                val snapped = RailLayout.snapTopY(device, rails, threshold = Float.MAX_VALUE)
                if (snapped == null) {
                    findings += VerificationFinding(
                        AssemblyRule.DEVICE_OVERLAP_OR_OFF_RAIL,
                        listOf(device.id),
                        "${device.label.ifBlank { device.kind?.title ?: "dispositivo" }} nao esta sobre nenhum trilho DIN"
                    )
                }
            }
        }
    }

    private fun checkDeviceWithoutWires(scene: BoardScene, findings: MutableList<VerificationFinding>) {
        val wiredIds = scene.wires.flatMap { listOf(it.fromId, it.toId) }.toSet()
        scene.elements.filter { it.type == ElementType.DEVICE && it.id !in wiredIds }
            .forEach { element ->
                findings += VerificationFinding(
                    AssemblyRule.DEVICE_WITHOUT_WIRES,
                    listOf(element.id),
                    "${element.label.ifBlank { element.kind?.title ?: "dispositivo" }} nao tem fios conectados"
                )
            }
    }

    private fun checkNeutralPeColorConvention(scene: BoardScene, findings: MutableList<VerificationFinding>) {
        // Azul = neutro; verde-amarelo = PE/terra. Verifica fios conectados a bornes N/PE.
        val neutralBlue = "#2875C7"
        val peGreenYellow = "#2E7D32" // ou listrado verde/amarelo
        scene.wires.forEach { wire ->
            val from = scene.elements.firstOrNull { it.id == wire.fromId } ?: return@forEach
            val to = scene.elements.firstOrNull { it.id == wire.toId } ?: return@forEach
            // Verifica se o fio conecta a um borne de neutro (N) e nao e azul
            val fromNeutral = from.kind?.name?.contains("NEUTRAL") == true || from.terminalLabel(wire.fromContactIndex) == "N"
            val toNeutral = to.kind?.name?.contains("NEUTRAL") == true || to.terminalLabel(wire.toContactIndex) == "N"
            if ((fromNeutral || toNeutral) && wire.color != neutralBlue && !wire.color.equals("#FFFFFF", true)) {
                findings += VerificationFinding(
                    AssemblyRule.NEUTRAL_PE_COLOR_CONVENTION,
                    listOf(wire.id),
                    "Fio conectado ao neutro com cor ${wire.color} (convencao: azul)"
                )
            }
            // Verifica se o fio conecta a PE/terra e nao e verde/amarelo
            val fromPe = from.kind?.name?.contains("GROUND") == true || from.terminalLabel(wire.fromContactIndex) == "PE"
            val toPe = to.kind?.name?.contains("GROUND") == true || to.terminalLabel(wire.toContactIndex) == "PE"
            if ((fromPe || toPe) && wire.color != peGreenYellow && wire.stripe != "#FFC107") {
                findings += VerificationFinding(
                    AssemblyRule.NEUTRAL_PE_COLOR_CONVENTION,
                    listOf(wire.id),
                    "Fio conectado ao terra com cor ${wire.color} (convencao: verde/amarelo)"
                )
            }
        }
    }

    private fun checkBreakingCapacityBelowIcc(scene: BoardScene, report: CalculationReport, findings: MutableList<VerificationFinding>) {
        // Sem ICC calculado por circuito no relatorio atual; verifica apenas se a
        // capacidade de interrupcao do disjuntor e declarada e se o ICC calculado
        // (do CircuitCalculationEngineExt, quando disponivel) a excede.
        // Como o ICC depende de comprimento e secao (que podem nao estar preenchidos),
        // esta regra e INFO quando nao ha dados suficientes.
        report.circuits.forEach { c ->
            val icc = c.voltageDropPercent?.let {
                // Estimativa simplificada: se ha queda, ha comprimento
                val section = c.finalSectionMm2
                val length = c.load.cableLengthM ?: 0.0
                if (length > 0 && section > 0) {
                    val resistivity = 0.0206 // cobre 70C
                    val resistance = resistivity * length / section
                    val voltage = c.load.sourceVoltage.toDouble()
                    val ik = if (c.isThreePhase) voltage / (1.732 * resistance) else voltage / (2.0 * resistance)
                    ik / 1000.0 // kA
                } else null
            }
            if (icc != null && icc > 6.0) { // 6kA = capacidade tipica minima de referenci
                findings += VerificationFinding(
                    AssemblyRule.BREAKING_CAPACITY_BELOW_ICC,
                    listOf(c.protection.id),
                    "Circuito ${c.number}: ICC estimado ${String.format("%.1f", icc)} kA pode exceder 6 kA"
                )
            }
        }
    }
}
