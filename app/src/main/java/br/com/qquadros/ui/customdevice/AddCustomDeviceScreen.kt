package br.com.qquadros.ui.customdevice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.input.KeyboardType
import br.com.qquadros.domain.model.ContactPoint
import br.com.qquadros.ui.common.QQuadrosTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCustomDeviceScreen(
    vm: AddCustomDeviceViewModel,
    onBack: () -> Unit
) {
    val name by vm.name.collectAsState()
    val brand by vm.brand.collectAsState()
    val model by vm.model.collectAsState()
    val modules by vm.modules.collectAsState()
    val ratedCurrent by vm.ratedCurrent.collectAsState()
    val description by vm.description.collectAsState()
    val color by vm.color.collectAsState()
    val contacts by vm.contacts.collectAsState()

    Scaffold(
        topBar = {
            QQuadrosTopBar(
                title = "Dispositivo personalizado",
                onBack = onBack,
                actions = {
                    TextButton(onClick = { vm.save(onBack) }) { Text("Salvar") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = name, onValueChange = { vm.name.value = it }, label = { Text("Nome") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = brand, onValueChange = { vm.brand.value = it }, label = { Text("Fabricante") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = model, onValueChange = { vm.model.value = it }, label = { Text("Modelo") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = modules.toString(), onValueChange = { vm.modules.value = it.filter(Char::isDigit).toIntOrNull()?.coerceIn(1, 12) ?: 1 }, label = { Text("Modulos") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = ratedCurrent.toString(), onValueChange = { vm.ratedCurrent.value = it.filter(Char::isDigit).toIntOrNull()?.coerceIn(1, 630) ?: 16 }, label = { Text("Corrente (A)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
            }
            OutlinedTextField(value = color, onValueChange = { vm.color.value = it }, label = { Text("Cor (hex)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = description, onValueChange = { vm.description.value = it }, label = { Text("Descricao") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Text("Pontos de contato - toque para adicionar/remover", style = MaterialTheme.typography.labelLarge)
            Text("Toque na metade superior = entrada (IN), inferior = saida (OUT)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AndroidView(
                factory = { ctx ->
                    ContactPointsEditorView(ctx).also { v ->
                        v.moduleCount = modules
                        v.contacts = contacts.toMutableList()
                        v.onContactsChanged = { vm.setContacts(v.contacts.toList()) }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(160.dp),
                update = { v ->
                    v.moduleCount = modules
                    if (v.contacts.toList() != contacts) v.contacts = contacts.toMutableList()
                }
            )
            Button(onClick = { vm.save(onBack) }, modifier = Modifier.fillMaxWidth()) { Text("Salvar dispositivo") }
        }
    }
}
