package br.com.qquadros.ui.customdevice

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import br.com.qquadros.ui.common.QQuadrosTopBar
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCustomDeviceScreen(
    vm: AddCustomDeviceViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val name by vm.name.collectAsState()
    val brand by vm.brand.collectAsState()
    val model by vm.model.collectAsState()
    val modules by vm.modules.collectAsState()
    val ratedCurrent by vm.ratedCurrent.collectAsState()
    val description by vm.description.collectAsState()
    val color by vm.color.collectAsState()
    val contacts by vm.contacts.collectAsState()
    val photoPath by vm.photoPath.collectAsState()
    var step by remember { mutableStateOf(0) }
    val steps = listOf("Info", "Foto", "Contatos", "Revisão")

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                val dir = File(context.filesDir, "custom_devices").apply { mkdirs() }
                val dest = File(dir, "dev_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input -> dest.outputStream().use { output -> input.copyTo(output) } }
                dest
            }
            vm.photoPath.value = file.absolutePath
        }
    }

    Scaffold(
        topBar = {
            QQuadrosTopBar(
                title = "Dispositivo personalizado",
                subtitle = "Passo ${step + 1}/${steps.size}",
                onBack = { if (step > 0) step-- else onBack() },
                actions = { TextButton(onClick = { vm.save(onBack) }) { Text("Salvar") } }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding()) {
            StepperIndicator(steps = steps, current = step)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (step) {
                    0 -> {
                        OutlinedTextField(value = name, onValueChange = { vm.name.value = it }, label = { Text("Nome") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = brand, onValueChange = { vm.brand.value = it }, label = { Text("Fabricante") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = model, onValueChange = { vm.model.value = it }, label = { Text("Modelo") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = modules.toString(), onValueChange = { vm.modules.value = it.filter(Char::isDigit).toIntOrNull()?.coerceIn(1, 12) ?: 1 }, label = { Text("Módulos") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = ratedCurrent.toString(), onValueChange = { vm.ratedCurrent.value = it.filter(Char::isDigit).toIntOrNull()?.coerceIn(1, 630) ?: 16 }, label = { Text("Corrente (A)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                        }
                        OutlinedTextField(value = color, onValueChange = { vm.color.value = it }, label = { Text("Cor (hex)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = description, onValueChange = { vm.description.value = it }, label = { Text("Descrição") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { step = 1 }, modifier = Modifier.fillMaxWidth()) { Text("Próximo"); Icon(Icons.Default.ChevronRight, null) }
                    }
                    1 -> {
                        Text("Foto do dispositivo", style = MaterialTheme.typography.titleMedium)
                        Button(onClick = { photoLauncher.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                            Icon(if (photoPath == null) Icons.Default.Photo else Icons.Default.CameraAlt, null); Text(if (photoPath == null) "Adicionar foto" else "Trocar foto")
                        }
                        if (photoPath != null) {
                            AsyncImage(model = File(photoPath!!), contentDescription = "Foto", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(200.dp))
                        } else {
                            Box(Modifier.fillMaxWidth().height(200.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                                Text("Sem foto", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { step = 0 }) { Text("Voltar") }
                            Button(onClick = { step = 2 }, modifier = Modifier.weight(1f)) { Text("Próximo"); Icon(Icons.Default.ChevronRight, null) }
                        }
                    }
                    2 -> {
                        Text("Pontos de contato", style = MaterialTheme.typography.titleMedium)
                        Text("Toque na metade superior = entrada (IN), inferior = saída (OUT)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AndroidView(
                            factory = { ctx ->
                                ContactPointsEditorView(ctx).also { v ->
                                    v.moduleCount = modules
                                    v.contacts = contacts.toMutableList()
                                    v.onContactsChanged = { vm.setContacts(v.contacts.toList()) }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(200.dp),
                            update = { v -> v.moduleCount = modules; if (v.contacts.toList() != contacts) v.contacts = contacts.toMutableList() }
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { step = 1 }) { Text("Voltar") }
                            Button(onClick = { step = 3 }, modifier = Modifier.weight(1f)) { Text("Próximo"); Icon(Icons.Default.ChevronRight, null) }
                        }
                    }
                    3 -> {
                        Text("Revisão", style = MaterialTheme.typography.titleMedium)
                        ReviewRow("Nome", name.ifBlank { "—" })
                        ReviewRow("Fabricante", brand.ifBlank { "—" })
                        ReviewRow("Modelo", model.ifBlank { "—" })
                        ReviewRow("Módulos", modules.toString())
                        ReviewRow("Corrente", "$ratedCurrent A")
                        ReviewRow("Cor", color)
                        ReviewRow("Contatos", contacts.size.toString())
                        if (photoPath != null) AsyncImage(model = File(photoPath!!), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(100.dp))
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { step = 2 }) { Text("Voltar") }
                            Button(onClick = { vm.save(onBack) }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Check, null); Text("Salvar dispositivo") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StepperIndicator(steps: List<String>, current: Int) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        steps.forEachIndexed { idx, label ->
            val active = idx == current
            val done = idx < current
            Box(
                Modifier.size(if (active) 28.dp else 24.dp).background(
                    when {
                        done -> MaterialTheme.colorScheme.primary
                        active -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }, CircleShape
                ), contentAlignment = Alignment.Center
            ) {
                Text(
                    if (done) "✓" else (idx + 1).toString(),
                    color = if (done || active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            if (idx < steps.size - 1) {
                Box(Modifier.weight(1f).height(2.dp).background(if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant))
            }
        }
    }
}

@Composable
fun ReviewRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
