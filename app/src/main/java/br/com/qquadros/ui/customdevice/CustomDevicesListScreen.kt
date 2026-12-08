package br.com.qquadros.ui.customdevice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.qquadros.QQuadrosApp
import br.com.qquadros.ui.common.QQuadrosTopBar
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomDevicesListScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit
) {
    val app = QQuadrosApp.instance
    val devices by app.repository.observeCustomDevices().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    Scaffold(
        topBar = { QQuadrosTopBar(title = "Dispositivos personalizados", subtitle = "${devices.size} itens", onBack = onBack) },
        floatingActionButton = { FloatingActionButton(onClick = onAdd) { Icon(Icons.Default.Add, "Adicionar") } }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (devices.isEmpty()) {
                Text("Nenhum dispositivo. Toque em + para criar.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(devices, key = { it.id }) { device ->
                    Card(onClick = { onEdit(device.id) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                        ListItem(
                            headlineContent = { Text(device.name) },
                            supportingContent = { Text("${device.modules} modulo(s) - ${device.brand} ${device.model}".trim()) },
                            leadingContent = { Text("[+]") },
                            trailingContent = {
                                IconButton(onClick = { scope.launch { app.repository.deleteCustomDevice(device.id) } }) {
                                    Icon(Icons.Default.Delete, "Excluir")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
