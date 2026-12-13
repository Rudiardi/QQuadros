package br.com.qquadros.ui.designer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import br.com.qquadros.R
import br.com.qquadros.domain.calc.CalculationReport
import br.com.qquadros.domain.calc.ElectricalCalculator
import br.com.qquadros.domain.model.BoardScene
import java.util.Locale

@Composable
fun CircuitResultsSheet(
    report: CalculationReport,
    scene: BoardScene,
    voltage: Int,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    var criterion by remember { mutableStateOf("BOTH") }
    var confirmApply by remember { mutableStateOf(false) }
    fun selectedSection(circuit: br.com.qquadros.domain.calc.CircuitCalculation): Double =
        when (criterion) {
            "AMPACITY" -> circuit.ampacitySectionMm2
            "DROP" -> circuit.voltageDropSectionMm2 ?: circuit.ampacitySectionMm2
            else -> circuit.finalSectionMm2
        }
    val hasUnresolvedReference = report.circuits.any { it.referenceLimitExceeded }
    val hasChanges = report.circuits.any { circuit ->
        val section = selectedSection(circuit)
        val installedBreaker = circuit.protection.ratedCurrent.toDouble()
        val breakerDiffers = installedBreaker + 1e-6 < circuit.designCurrentA ||
            installedBreaker > circuit.ampacityIzA + 1e-6
        val wireNeedsIncrease = circuit.wireIds.any { wireId ->
            val current = scene.wires.firstOrNull { it.id == wireId }?.section
                ?.replace(",", ".")?.toDoubleOrNull()
            current != null && current + 1e-6 < section
        }
        breakerDiffers || wireNeedsIncrease
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp)) {
        Text(stringResource(R.string.circuit_results), style = MaterialTheme.typography.titleLarge)
        Text("Alimentação: $voltage V", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("PRÉ-DIMENSIONAMENTO — NÃO É CERTIFICAÇÃO NBR 5410", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                Text(
                    "O cálculo atual usa referências simplificadas. Não verifica todos os métodos de instalação e fatores de correção, seção do neutro/PE, curto-circuito, energia passante, capacidade de interrupção, DR, aterramento ou tempos de seccionamento. Não use este resultado isoladamente para executar ou aprovar uma instalação.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = criterion == "AMPACITY", onClick = { criterion = "AMPACITY" }, label = { Text(stringResource(R.string.ampacity)) })
            FilterChip(selected = criterion == "DROP", onClick = { criterion = "DROP" }, label = { Text(stringResource(R.string.voltage_drop)) })
            FilterChip(selected = criterion == "BOTH", onClick = { criterion = "BOTH" }, label = { Text(stringResource(R.string.both_criteria)) })
        }
        Text(
            when (criterion) {
                "AMPACITY" -> "Estimativa pela tabela simplificada de capacidade de condução."
                "DROP" -> "Estimativa de queda de tensão com limite interno de referência de 4%; o limite aplicável depende da instalação."
                else -> "Maior seção estimada entre ampacidade e queda de tensão. Isso não comprova atendimento aos demais critérios normativos."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            modifier = Modifier.weight(1f, fill = false).height(360.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(report.circuits, key = { "${it.protection.id}-${it.load.id}" }) { circuit ->
                val sectionForCriterion = selectedSection(circuit)
                val selectedBreaker = if (circuit.referenceLimitExceeded) null
                    else ElectricalCalculator.suggestedBreaker(circuit.designCurrentA, sectionForCriterion)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Circuito ${circuit.number} • ${circuit.load.loadName.ifBlank { circuit.load.loadKind.title }}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text("Potência: ${circuit.powerW} W   |   IB: ${fmt(circuit.designCurrentA)} A")
                        Text("Proteção instalada: ${circuit.protection.ratedCurrent} A")
                        Text("Ampacidade de referência: ${fmt(circuit.ampacitySectionMm2)} mm² (Iz indicativa ${fmt(circuit.ampacityIzA)} A)")
                        Text("Queda: ${circuit.voltageDropSectionMm2?.let { fmt(it) + " mm²" } ?: "não calculada"} • ${circuit.voltageDropPercent?.let { fmt(it) + "%" } ?: "—"}")
                        Text("Seção estimada: ${fmt(circuit.finalSectionMm2)} mm²", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
                        Text("Disjuntor indicativo: ${selectedBreaker?.let { "$it A" } ?: "sem recomendação"}", style = MaterialTheme.typography.labelMedium)
                        if (circuit.referenceLimitExceeded) {
                            Text("BLOQUEIO: corrente acima do limite da tabela de referência. O aplicativo não pode indicar seção ou proteção para este caso.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        if (circuit.voltageDropNotEvaluated) {
                            Text("Queda de tensão não avaliada ou fora do alcance da tabela; informe comprimento e solicite cálculo completo.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (report.circuits.isEmpty()) {
                item { Text("Nenhum circuito protegido com carga e potência cadastrada foi encontrado.") }
            }
            report.phaseBalance?.let { balance ->
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(Modifier.padding(12.dp)) {
                            Text(stringResource(R.string.phase_balance), style = MaterialTheme.typography.titleMedium)
                            Text("L1 ${fmt(balance.l1W)} W • L2 ${fmt(balance.l2W)} W • L3 ${fmt(balance.l3W)} W")
                            Text("Desequilíbrio de potência estimado: ${fmt(balance.imbalancePercent)}%")
                            if (balance.warning) Text("Atenção: distribuição de potência desequilibrada.", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            if (report.disconnectedLoads.isNotEmpty()) {
                item { Text(stringResource(R.string.disconnected_unprotected), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error) }
                items(report.disconnectedLoads, key = { it.id }) { load ->
                    Text("• ${load.loadName.ifBlank { load.loadKind.title }} — ${load.loadPowerW?.let { "$it W" } ?: "potência não informada"}")
                }
            }
        }
        if (report.circuits.isNotEmpty() && !hasChanges) {
            Text(
                "Nenhuma alteração automática foi identificada pelos critérios simplificados disponíveis. Isso não significa conformidade com a NBR 5410.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Fechar") }
            Button(
                onClick = { confirmApply = true },
                modifier = Modifier.weight(1f),
                enabled = report.circuits.isNotEmpty() && hasChanges && !hasUnresolvedReference
            ) {
                Text(stringResource(R.string.apply_adjustment))
            }
        }
        if (hasUnresolvedReference) {
            Text("A aplicação automática foi bloqueada porque pelo menos um circuito excede a tabela de referência.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
    if (confirmApply) {
        AlertDialog(
            onDismissRequest = { confirmApply = false },
            title = { Text("Aplicar ajustes preliminares?") },
            text = { Text("O aplicativo alterará somente os valores indicativos de seção e corrente nominal rastreados. A operação pode ser desfeita, mas não substitui o dimensionamento completo nem a validação por profissional habilitado.") },
            confirmButton = {
                TextButton(onClick = { confirmApply = false; onApply(criterion) }) { Text("Aplicar") }
            },
            dismissButton = { TextButton(onClick = { confirmApply = false }) { Text("Cancelar") }
            }
        )
    }
}

private fun fmt(value: Double): String = String.format(Locale("pt", "BR"), "%.2f", value)
