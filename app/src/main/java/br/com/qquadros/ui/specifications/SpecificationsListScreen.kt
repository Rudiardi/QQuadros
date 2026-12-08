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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.qquadros.ui.common.QQuadrosTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpecificationsListScreen(
    vm: SpecificationsViewModel,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit
) {
    val items by vm.specifications.collectAsState()
    Scaffold(
        topBar = {
            QQuadrosTopBar(
                title = "Especificacao de materiais",
                subtitle = "${items.size} itens",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { vm.deriveFromScene().forEach { vm.save(it) } }) {
                        Icon(Icons.Default.AutoFixHigh, "Sugerir do quadro")
                    }
                }
            )
        },
        floatingActionButton = { FloatingActionButton(onClick = onAdd) { Icon(Icons.Default.Add, "Adicionar") } }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (items.isEmpty()) {
                Text(
                    "Nenhum item. Toque em + para adicionar ou no icone de sugestao para derivar do quadro.",
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(items, key = { it.id }) { spec ->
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
    }
}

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
