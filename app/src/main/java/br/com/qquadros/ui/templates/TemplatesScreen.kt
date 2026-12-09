package br.com.qquadros.ui.templates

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.qquadros.domain.model.Template
import br.com.qquadros.ui.common.QQuadrosTopBar
import br.com.qquadros.ui.common.TextInputDialog
import br.com.qquadros.ui.common.TextInputDialogData
import br.com.qquadros.ui.common.rememberTextInputDialogState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesScreen(
    vm: TemplatesViewModel,
    onBack: () -> Unit,
    onUse: (Template) -> Unit
) {
    val templates by vm.templates.collectAsState()
    val textDialog = rememberTextInputDialogState()

    Scaffold(
        topBar = { QQuadrosTopBar(title = "Templates", subtitle = "${templates.size} modelos", onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                textDialog.value = TextInputDialogData(
                    title = "Novo template",
                    label = "Nome",
                    onConfirm = { name -> vm.createEmpty(name) }
                )
            }) { Icon(Icons.Default.Add, "Novo template") }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (templates.isEmpty()) {
                Text("Nenhum template disponivel.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(templates, key = { it.id }) { template ->
                    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(template.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Text(template.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(
                                template.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Button(onClick = { onUse(template) }) { Text("Usar") }
                                if (!template.isBuiltin) {
                                    IconButton(onClick = { vm.delete(template.id) }) { Icon(Icons.Default.Delete, "Excluir") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    textDialog.value?.let { data -> TextInputDialog(data = data, onDismiss = { textDialog.value = null }) }
}
