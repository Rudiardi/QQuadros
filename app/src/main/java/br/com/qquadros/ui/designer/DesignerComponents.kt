package br.com.qquadros.ui.designer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun PaletteSheetContent(
    onPickKind: (DeviceKind) -> Unit,
    onPickElementType: (ElementType) -> Unit
) {
    var category by remember { mutableStateOf(DeviceCategory.ALL) }
    Text("Catalogo de componentes", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        DeviceCategory.entries.forEach { cat ->
            FilterChip(
                selected = category == cat,
                onClick = { category = cat },
                label = { Text(cat.title) },
                modifier = Modifier.padding(end = 5.dp, bottom = 4.dp)
            )
        }
    }
    LazyColumn(Modifier.heightIn(max = 520.dp)) {
        if (category == DeviceCategory.ALL || category == DeviceCategory.LABELS) {
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onPickElementType(ElementType.RAIL) }) { Text("Trilho DIN") }
                    Button(onClick = { onPickElementType(ElementType.TEXT_LABEL) }) { Text("Rotulo de texto") }
                    Button(onClick = { onPickElementType(ElementType.MARKING) }) { Text("Marcacao") }
                }
            }
        }
        items(DeviceKind.entries.filter { category == DeviceCategory.ALL || it.category == category }) { kind ->
            ListItem(
                headlineContent = { Text(kind.title) },
                supportingContent = { Text("${kind.modules} modulo(s) - ${kind.poles} polo(s)") },
                leadingContent = { Text("|") },
                trailingContent = { Button(onClick = { onPickKind(kind) }) { Text("Inserir") } }
            )
        }
    }
    androidx.compose.foundation.layout.Spacer(Modifier.padding(20.dp))
}

@Composable
fun PropertiesDialog(
    element: br.com.qquadros.domain.model.BoardElement,
    editLabel: String, onEditLabel: (String) -> Unit,
    editCurrent: String, onEditCurrent: (String) -> Unit,
    editPoles: String, onEditPoles: (String) -> Unit,
    editCurve: br.com.qquadros.domain.model.TripCurve, onEditCurve: (br.com.qquadros.domain.model.TripCurve) -> Unit,
    editRcdType: br.com.qquadros.domain.model.RcdType, onEditRcdType: (br.com.qquadros.domain.model.RcdType) -> Unit,
    editSensitivity: String, onEditSensitivity: (String) -> Unit,
    editColor: String, onEditColor: (String) -> Unit,
    editSpdClass: br.com.qquadros.domain.model.SpdClass, onEditSpdClass: (br.com.qquadros.domain.model.SpdClass) -> Unit,
    editUp: String, onEditUp: (String) -> Unit,
    editIn: String, onEditIn: (String) -> Unit,
    editImax: String, onEditImax: (String) -> Unit,
    editVoltageSystem: br.com.qquadros.domain.model.VoltageSystem, onEditVoltageSystem: (br.com.qquadros.domain.model.VoltageSystem) -> Unit,
    editTextSize: String, onEditTextSize: (String) -> Unit,
    editLabelStyle: br.com.qquadros.domain.model.LabelStyle, onEditLabelStyle: (br.com.qquadros.domain.model.LabelStyle) -> Unit,
    editIndicatorCount: String, onEditIndicatorCount: (String) -> Unit,
    editModuleCount: String, onEditModuleCount: (String) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Propriedades do componente") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(element.kind?.title ?: element.category.title, style = MaterialTheme.typography.labelLarge)
                androidx.compose.material3.OutlinedTextField(value = editLabel, onValueChange = onEditLabel, label = { Text("Identificacao / circuito") }, singleLine = true)
                if (element.category == br.com.qquadros.domain.model.DeviceCategory.BREAKERS) {
                    androidx.compose.material3.OutlinedTextField(value = editCurrent, onValueChange = onEditCurrent, label = { Text("Corrente nominal (A)") }, singleLine = true)
                    androidx.compose.material3.OutlinedTextField(value = editPoles, onValueChange = onEditPoles, label = { Text("Polos") }, singleLine = true)
                    Text("Curva de disparo")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        br.com.qquadros.domain.model.TripCurve.entries.forEach { c ->
                            FilterChip(selected = editCurve == c, onClick = { onEditCurve(c) }, label = { Text(if (c == br.com.qquadros.domain.model.TripCurve.NONE) "-" else c.name) })
                        }
                    }
                }
                if (element.category == br.com.qquadros.domain.model.DeviceCategory.RESIDUAL) {
                    androidx.compose.material3.OutlinedTextField(value = editCurrent, onValueChange = onEditCurrent, label = { Text("Corrente nominal (A)") }, singleLine = true)
                    androidx.compose.material3.OutlinedTextField(value = editSensitivity, onValueChange = onEditSensitivity, label = { Text("Sensibilidade (mA)") }, singleLine = true)
                    Text("Tipo")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        br.com.qquadros.domain.model.RcdType.entries.forEach { t ->
                            FilterChip(selected = editRcdType == t, onClick = { onEditRcdType(t) }, label = { Text(t.name) })
                        }
                    }
                }
                if (element.category == br.com.qquadros.domain.model.DeviceCategory.SURGE) {
                    Text("Classe DPS")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        br.com.qquadros.domain.model.SpdClass.entries.forEach { c ->
                            FilterChip(selected = editSpdClass == c, onClick = { onEditSpdClass(c) }, label = { Text(c.name.removePrefix("TEST_CLASS_").replace("_", "")) })
                        }
                    }
                    androidx.compose.material3.OutlinedTextField(value = editUp, onValueChange = onEditUp, label = { Text("Tensao de protecao Up (V)") }, singleLine = true)
                    androidx.compose.material3.OutlinedTextField(value = editIn, onValueChange = onEditIn, label = { Text("Corrente In (kA)") }, singleLine = true)
                    androidx.compose.material3.OutlinedTextField(value = editImax, onValueChange = onEditImax, label = { Text("Corrente Imax (kA)") }, singleLine = true)
                }
                if (element.category == br.com.qquadros.domain.model.DeviceCategory.METERS) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(selected = editVoltageSystem == br.com.qquadros.domain.model.VoltageSystem.MONOPHASE, onClick = { onEditVoltageSystem(br.com.qquadros.domain.model.VoltageSystem.MONOPHASE) }, label = { Text("Monofasico") })
                        FilterChip(selected = editVoltageSystem == br.com.qquadros.domain.model.VoltageSystem.TRIPHASE, onClick = { onEditVoltageSystem(br.com.qquadros.domain.model.VoltageSystem.TRIPHASE) }, label = { Text("Trifasico") })
                    }
                }
                if (element.category == br.com.qquadros.domain.model.DeviceCategory.INDICATORS) {
                    androidx.compose.material3.OutlinedTextField(value = editIndicatorCount, onValueChange = onEditIndicatorCount, label = { Text("Quantidade de indicadores") }, singleLine = true)
                }
                if (element.type == br.com.qquadros.domain.model.ElementType.TEXT_LABEL || element.type == br.com.qquadros.domain.model.ElementType.MARKING) {
                    androidx.compose.material3.OutlinedTextField(value = editModuleCount, onValueChange = onEditModuleCount, label = { Text("Modulos") }, singleLine = true)
                    androidx.compose.material3.OutlinedTextField(value = editTextSize, onValueChange = onEditTextSize, label = { Text("Tamanho do texto") }, singleLine = true)
                    Text("Estilo")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        br.com.qquadros.domain.model.LabelStyle.entries.forEach { s ->
                            FilterChip(selected = editLabelStyle == s, onClick = { onEditLabelStyle(s) }, label = { Text(s.name) })
                        }
                    }
                }
                androidx.compose.material3.OutlinedTextField(value = editColor, onValueChange = onEditColor, label = { Text("Cor (hex)") }, singleLine = true)
                Text("1 modulo = 17,5 mm - largura: ${element.modules} modulo(s)", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = onApply) { Text("Aplicar") } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun ExportSheetContent(
    onShareImage: () -> Unit,
    onShareJson: () -> Unit,
    onScanner: () -> Unit
) {
    Column(Modifier.padding(16.dp)) {
        Text("Exportar e compartilhar", style = MaterialTheme.typography.titleLarge)
        androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
        Button(onClick = onShareImage, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text("Exportar como imagem") }
        Button(onClick = onShareJson, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text("Compartilhar JSON") }
        Button(onClick = onScanner, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text("Escanear QR (backup)") }
    }
}

@Composable
fun CanvasSettingsSheet(
    theme: br.com.qquadros.domain.model.CanvasTheme,
    onTheme: (br.com.qquadros.domain.model.CanvasTheme) -> Unit,
    onGrid: () -> Unit
) {
    Column(Modifier.padding(16.dp)) {
        Text("Configuracoes do canvas", style = MaterialTheme.typography.titleLarge)
        androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
        Text("Tema")
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            br.com.qquadros.domain.model.CanvasTheme.entries.forEach { t ->
                FilterChip(selected = theme == t, onClick = { onTheme(t) }, label = { Text(t.name) })
            }
        }
    }
}

@Composable
fun NotesSheetContent(projectId: String) {
    Column(Modifier.padding(16.dp)) {
        Text("Notas do projeto", style = MaterialTheme.typography.titleLarge)
        androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
        androidx.compose.material3.Text(
            "Adicione notas textuais ao projeto. Persistencia via Room ProjectNoteEntity.",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
