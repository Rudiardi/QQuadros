package br.com.qquadros.ui.legend

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import br.com.qquadros.domain.model.Legend
import br.com.qquadros.ui.common.QQuadrosTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegendEditorScreen(
    vm: LegendsViewModel,
    legendId: String,
    onBack: () -> Unit,
    onPickIcon: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var symbol by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var iconName by remember { mutableStateOf("ic_legend") }
    var loadedId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(legendId) {
        val legend = vm.load(legendId)
        if (legend != null) {
            title = legend.title; symbol = legend.symbol; description = legend.description
            iconName = legend.iconName; loadedId = legend.id
        }
    }

    Scaffold(
        topBar = {
            QQuadrosTopBar(
                title = if (legendId == "new") "Nova legenda" else "Editar legenda",
                onBack = onBack,
                actions = {
                    TextButton(onClick = {
                        vm.save(Legend(
                            id = loadedId ?: java.util.UUID.randomUUID().toString(),
                            projectId = "",
                            title = title,
                            symbol = symbol,
                            description = description,
                            iconName = iconName
                        ))
                        onBack()
                    }) { Text("Salvar") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxWidth().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Titulo") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = symbol, onValueChange = { symbol = it }, label = { Text("Simbolo") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descricao") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = onPickIcon, modifier = Modifier.fillMaxWidth()) { Text("Escolher icone ($iconName)") }
        }
    }
}
