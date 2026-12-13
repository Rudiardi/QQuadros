package br.com.qquadros.ui.specifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.Specification
import br.com.qquadros.ui.common.QQuadrosTopBar

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SpecificationEditorScreen(
    vm: SpecificationsViewModel,
    specId: String,
    onBack: () -> Unit,
    onPickIcon: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("un") }
    var reference by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(DeviceCategory.ALL) }
    var iconName by remember { mutableStateOf("ic_component") }
    var loadedId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(specId) {
        val spec = vm.load(specId)
        if (spec != null) {
            name = spec.name; code = spec.code; brand = spec.brand; model = spec.model
            quantity = spec.quantity.toString(); unit = spec.unit; reference = spec.reference
            notes = spec.notes; category = spec.category; iconName = spec.iconName
            loadedId = spec.id
        }
    }

    Scaffold(
        topBar = {
            QQuadrosTopBar(
                title = if (specId == "new") "Novo item" else "Editar item",
                onBack = onBack,
                actions = {
                    TextButton(onClick = {
                        val spec = Specification(
                            id = loadedId ?: java.util.UUID.randomUUID().toString(),
                            projectId = "",
                            name = name,
                            code = code,
                            brand = brand,
                            model = model,
                            quantity = quantity.toIntOrNull() ?: 1,
                            unit = unit,
                            reference = reference,
                            notes = notes,
                            category = category,
                            iconName = iconName
                        )
                        vm.save(spec)
                        onBack()
                    }) { Text("Salvar") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxWidth().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome / descricao") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Codigo") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Fabricante") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Modelo") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = quantity, onValueChange = { quantity = it.filter(Char::isDigit).take(5) }, label = { Text("Quantidade") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unidade") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = reference, onValueChange = { reference = it }, label = { Text("Referencia / catalogo") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Observacoes") }, modifier = Modifier.fillMaxWidth())
            Text("Categoria")
            FlowRow(Modifier.fillMaxWidth()) {
                DeviceCategory.entries.forEach { c ->
                    FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.title) }, modifier = Modifier.padding(end = 4.dp))
                }
            }
            Button(onClick = onPickIcon, modifier = Modifier.fillMaxWidth()) { Text("Escolher icone ($iconName)") }
        }
    }
}
