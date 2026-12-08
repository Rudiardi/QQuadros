package br.com.qquadros.ui.legend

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
fun LegendsListScreen(
    vm: LegendsViewModel,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit
) {
    val items by vm.legends.collectAsState()
    Scaffold(
        topBar = { QQuadrosTopBar(title = "Legendas", subtitle = "${items.size} itens", onBack = onBack) },
        floatingActionButton = { FloatingActionButton(onClick = onAdd) { Icon(Icons.Default.Add, "Adicionar") } }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (items.isEmpty()) {
                Text("Nenhuma legenda. Toque em + para adicionar.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(items, key = { it.id }) { legend ->
                    Card(onClick = { onEdit(legend.id) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                        ListItem(
                            headlineContent = { Text(legend.title) },
                            supportingContent = { Text(legend.description) },
                            leadingContent = { Text(legend.symbol.ifBlank { "-" }) },
                            trailingContent = {
                                Row {
                                    TextButton(onClick = { onEdit(legend.id) }) { Text("Editar") }
                                    IconButton(onClick = { vm.delete(legend.id) }) { Icon(Icons.Default.Delete, "Excluir") }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
