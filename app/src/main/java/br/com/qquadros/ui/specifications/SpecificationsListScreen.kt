package br.com.qquadros.ui.specifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.qquadros.ui.common.QQuadrosTopBar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpecificationsListScreen(
    vm: SpecificationsViewModel,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit
) {
    val specs by vm.specifications.collectAsState()
    val report by vm.circuitReport.collectAsState()
    val bom by vm.bomLines.collectAsState()
    val scene by vm.boardScene.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    Scaffold(
        topBar = {
            QQuadrosTopBar(
                title = "Especificação de materiais",
                subtitle = "${specs.size} itens • ${report?.circuits?.size ?: 0} circuitos",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { vm.refreshCircuitData(); vm.deriveAndSave() }) {
                        Icon(Icons.Default.AutoFixHigh, "Atualizar do quadro")
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab == 0) FloatingActionButton(onClick = onAdd) { Icon(Icons.Default.Add, "Adicionar") }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                listOf("Especificações", "Circuitos", "BOM do quadro").forEachIndexed { index, title ->
                    Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(title) })
                }
            }
            when (selectedTab) {
                0 -> {
                    if (specs.isEmpty()) {
                        Text(
                            "Nenhum item. Toque em + para adicionar ou atualize a lista a partir do quadro.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(specs, key = { it.id }) { spec ->
                            Card(onClick = { onEdit(spec.id) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                                ListItem(
                                    headlineContent = { Text(spec.name) },
                                    supportingContent = { Text("${spec.quantity} ${spec.unit} - ${spec.brand} ${spec.model}".trim()) },
                                    leadingContent = { Text(symbolFor(spec.iconName)) },
                                    trailingContent = {
                                        Row {
                                            TextButton(onClick = { onEdit(spec.id) }) { Text("Editar") }
                                            IconButton(onClick = { vm.delete(spec.id) }) { Icon(Icons.Default.Delete, "Excluir") }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Text("Alimentação: ${scene.supplyType.title} • ${scene.voltage} V", style = MaterialTheme.typography.labelLarge)
                        }
                        items(report?.circuits.orEmpty(), key = { "${it.protection.id}-${it.load.id}" }) { circuit ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Circuito ${circuit.number} — ${circuit.load.loadName.ifBlank { circuit.load.loadKind.title }}", style = MaterialTheme.typography.titleMedium)
                                    Text("${circuit.powerW} W • Fase ${circuit.load.phase.name} • IB ${fmt(circuit.designCurrentA)} A")
                                    Text("Disjuntor: ${circuit.protection.ratedCurrent} A • Seção: ${fmt(circuit.finalSectionMm2)} mm² • ΔV: ${circuit.voltageDropPercent?.let { fmt(it) + "%" } ?: "não informado"}")
                                }
                            }
                        }
                        if (report?.circuits.isNullOrEmpty()) item { Text("Nenhum circuito rastreado com carga e potência cadastrada.") }
                        if (!report?.disconnectedLoads.isNullOrEmpty()) {
                            item { Text("Desconectadas / sem proteção", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium) }
                            items(report!!.disconnectedLoads, key = { it.id }) { load ->
                                Text("• ${load.loadName.ifBlank { load.loadKind.title }}")
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item { Text("Quantidades estimadas a partir dos elementos e fios do canvas.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        items(bom, key = { "${it.description}-${it.detail}" }) { line ->
                            Card(Modifier.fillMaxWidth()) {
                                ListItem(
                                    headlineContent = { Text(line.description) },
                                    supportingContent = { Text(line.detail) },
                                    trailingContent = { Text("${fmt(line.quantity)} ${line.unit}", color = MaterialTheme.colorScheme.primary) }
                                )
                            }
                        }
                        if (bom.isEmpty()) item { Text("Ainda não há materiais para consolidar.") }
                    }
                }
            }
        }
    }
}

private fun fmt(value: Double): String = String.format(Locale("pt", "BR"), "%.2f", value)

private fun symbolFor(iconName: String): String = when (iconName) {
    "ic_breaker" -> "|-|"
    "ic_rcd" -> "|=|"
    "ic_spd" -> "|>|"
    "ic_contactor" -> "|o|"
    "ic_meter" -> "|#|"
    "ic_indicator" -> "(*)"
    "ic_rail" -> "==="
    "ic_busbar" -> "|||"
    else -> "[]"
}
