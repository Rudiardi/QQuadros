package br.com.qquadros.ui.designer

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DeviceHub
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import br.com.qquadros.R
import androidx.compose.ui.unit.dp
import br.com.qquadros.data.repo.ProjectRepository
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.LoadKind
import br.com.qquadros.domain.model.LoadPhase
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.ProjectNote
import br.com.qquadros.domain.model.ProjectPhoto
import br.com.qquadros.ui.canvas.DeviceVectorRenderer
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private fun categorySymbol(category: DeviceCategory): androidx.compose.ui.graphics.vector.ImageVector =
    when (category.name) {
        "BREAKERS" -> Icons.Default.Power
        "RESIDUAL" -> Icons.Default.Security
        "SURGE" -> Icons.Default.FlashOn
        "CONTACTORS" -> Icons.Default.Settings
        "METERS" -> Icons.Default.Speed
        "INDICATORS" -> Icons.Default.Lightbulb
        "RAILS" -> Icons.Default.ViewWeek
        "BUSBARS" -> Icons.Default.DeviceHub
        "MARKINGS" -> Icons.Default.Label
        "LABELS" -> Icons.Default.TextFields
        "LOADS" -> Icons.Default.Power
        "CUSTOM" -> Icons.Default.Build
        else -> Icons.Default.Apps
    }

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun PaletteSheetContent(
    onPickKind: (DeviceKind) -> Unit,
    onPickElementType: (ElementType) -> Unit,
    onPickLoadKind: (LoadKind) -> Unit = {}
) {
    var category by remember { mutableStateOf(DeviceCategory.ALL) }
    Text("Catálogo de componentes", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        DeviceCategory.entries.forEach { cat ->
            FilterChip(
                selected = category == cat,
                onClick = { category = cat },
                label = { Text(cat.title) },
                leadingIcon = {
                    Icon(
                        imageVector = categorySymbol(cat),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (category == cat) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                modifier = Modifier.padding(end = 5.dp, bottom = 4.dp)
            )
        }
    }
    LazyColumn(Modifier.heightIn(max = 520.dp)) {
        if (category == DeviceCategory.ALL || category == DeviceCategory.BUSBARS) {
            item {
                ListItem(
                    headlineContent = { Text("Rede da concessionária (L / N)") },
                    supportingContent = { Text("Fonte externa • fase e neutro • tensão configurável") },
                    leadingContent = { Icon(Icons.Default.Power, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    trailingContent = { Button(onClick = { onPickElementType(ElementType.SOURCE) }) { Text("Inserir") } }
                )
            }
        }
        if (category == DeviceCategory.LOADS) {
            items(LoadKind.entries) { loadKind ->
                ListItem(
                    headlineContent = { Text(loadKind.title) },
                    supportingContent = { Text("Carga elétrica • 2 módulos") },
                    leadingContent = {
                        Icon(categorySymbol(DeviceCategory.LOADS), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    trailingContent = { Button(onClick = { onPickLoadKind(loadKind) }) { Text("Inserir") } }
                )
            }
        }
        if (category == DeviceCategory.ALL || category == DeviceCategory.LABELS || category == DeviceCategory.RAILS || category == DeviceCategory.MARKINGS) {
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { onPickElementType(ElementType.RAIL) }) {
                        Icon(painter = painterResource(IconMapper.forElementType(ElementType.RAIL)), null, modifier = Modifier.size(18.dp))
                        Text("Trilho DIN")
                    }
                    FilledTonalButton(onClick = { onPickElementType(ElementType.TEXT_LABEL) }) {
                        Icon(painter = painterResource(IconMapper.forElementType(ElementType.TEXT_LABEL)), null, modifier = Modifier.size(18.dp))
                        Text("Rótulo")
                    }
                    FilledTonalButton(onClick = { onPickElementType(ElementType.MARKING) }) {
                        Icon(painter = painterResource(IconMapper.forElementType(ElementType.MARKING)), null, modifier = Modifier.size(18.dp))
                        Text("Marcação")
                    }
                }
            }
        }
        items(DeviceKind.entries.filter { category == DeviceCategory.ALL || it.category == category }) { kind ->
            ListItem(
                headlineContent = { Text(kind.title) },
                supportingContent = { Text("${kind.modules} módulo(s) • ${kind.poles} polo(s)") },
                leadingContent = {
                    Box(
                        modifier = Modifier
                            .size(width = 54.dp, height = 72.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = remember(kind) { DeviceVectorRenderer.previewBitmap(kind).asImageBitmap() },
                            contentDescription = "Miniatura de ${kind.title}",
                            modifier = Modifier.fillMaxWidth().heightIn(max = 66.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                },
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
    editSourceVoltage: String, onEditSourceVoltage: (String) -> Unit,
    editSourceSupplyType: br.com.qquadros.domain.model.SupplyType,
    onEditSourceSupplyType: (br.com.qquadros.domain.model.SupplyType) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
    onPreviewModel: (() -> Unit)? = null
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                element.kind?.let {
                    Icon(painter = painterResource(IconMapper.forDeviceKind(it)), null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(4.dp))
                }
                Text(element.kind?.title ?: element.category.title, style = MaterialTheme.typography.labelLarge)
            }
        },
        text = {
            Column(modifier = Modifier.imePadding().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.OutlinedTextField(value = editLabel, onValueChange = onEditLabel, label = { Text("Identificação / circuito") }, singleLine = true)
                if (element.type == br.com.qquadros.domain.model.ElementType.SOURCE) {
                    Text("Fonte da concessionária", style = MaterialTheme.typography.titleSmall)
                    androidx.compose.material3.OutlinedTextField(
                        value = editSourceVoltage,
                        onValueChange = onEditSourceVoltage,
                        label = { Text("Tensão nominal (V)") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = editSourceSupplyType == br.com.qquadros.domain.model.SupplyType.MONOPHASE,
                            onClick = { onEditSourceSupplyType(br.com.qquadros.domain.model.SupplyType.MONOPHASE) },
                            label = { Text("Monofásica") }
                        )
                        FilterChip(
                            selected = editSourceSupplyType == br.com.qquadros.domain.model.SupplyType.THREE_PHASE,
                            onClick = { onEditSourceSupplyType(br.com.qquadros.domain.model.SupplyType.THREE_PHASE) },
                            label = { Text("Trifásica") }
                        )
                    }
                    Text("Monofásica: L + N • Trifásica: L1 + L2 + L3 + N", style = MaterialTheme.typography.bodySmall)
                }
                if (element.category == br.com.qquadros.domain.model.DeviceCategory.BREAKERS) {
                    androidx.compose.material3.OutlinedTextField(value = editCurrent, onValueChange = onEditCurrent, label = { Text("Corrente nominal (A)") }, singleLine = true)
                    androidx.compose.material3.OutlinedTextField(value = editPoles, onValueChange = onEditPoles, label = { Text("Polos") }, singleLine = true)
                    Text("Curva de disparo")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        br.com.qquadros.domain.model.TripCurve.entries.forEach { c ->
                            FilterChip(selected = editCurve == c, onClick = { onEditCurve(c) }, label = { Text(if (c == br.com.qquadros.domain.model.TripCurve.NONE) "—" else c.name) })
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
                    androidx.compose.material3.OutlinedTextField(value = editUp, onValueChange = onEditUp, label = { Text("Tensão de proteção Up (V)") }, singleLine = true)
                    androidx.compose.material3.OutlinedTextField(value = editIn, onValueChange = onEditIn, label = { Text("Corrente In (kA)") }, singleLine = true)
                    androidx.compose.material3.OutlinedTextField(value = editImax, onValueChange = onEditImax, label = { Text("Corrente Imax (kA)") }, singleLine = true)
                }
                if (element.category == br.com.qquadros.domain.model.DeviceCategory.METERS) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(selected = editVoltageSystem == br.com.qquadros.domain.model.VoltageSystem.MONOPHASE, onClick = { onEditVoltageSystem(br.com.qquadros.domain.model.VoltageSystem.MONOPHASE) }, label = { Text("Monofásico") })
                        FilterChip(selected = editVoltageSystem == br.com.qquadros.domain.model.VoltageSystem.TRIPHASE, onClick = { onEditVoltageSystem(br.com.qquadros.domain.model.VoltageSystem.TRIPHASE) }, label = { Text("Trifásico") })
                    }
                }
                if (element.category == br.com.qquadros.domain.model.DeviceCategory.INDICATORS) {
                    androidx.compose.material3.OutlinedTextField(value = editIndicatorCount, onValueChange = onEditIndicatorCount, label = { Text("Quantidade de indicadores") }, singleLine = true)
                }
                if (element.type == br.com.qquadros.domain.model.ElementType.TEXT_LABEL || element.type == br.com.qquadros.domain.model.ElementType.MARKING) {
                    androidx.compose.material3.OutlinedTextField(value = editModuleCount, onValueChange = onEditModuleCount, label = { Text("Módulos") }, singleLine = true)
                    androidx.compose.material3.OutlinedTextField(value = editTextSize, onValueChange = onEditTextSize, label = { Text("Tamanho do texto") }, singleLine = true)
                    Text("Estilo")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        br.com.qquadros.domain.model.LabelStyle.entries.forEach { s ->
                            FilterChip(selected = editLabelStyle == s, onClick = { onEditLabelStyle(s) }, label = { Text(s.name) })
                        }
                    }
                }
                androidx.compose.material3.OutlinedTextField(value = editColor, onValueChange = onEditColor, label = { Text("Cor (hex)") }, singleLine = true)
                if (onPreviewModel != null && DeviceModelAssets.assetPath(element) != null) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = onPreviewModel,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Visualizar modelo 3D real")
                    }
                }
                Text("1 módulo = 17,5 mm • largura: ${element.modules} módulo(s)", style = MaterialTheme.typography.bodySmall)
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
    onGenerateQr: () -> Unit,
    onScanner: () -> Unit,
    onShareCsv: () -> Unit = {},
    onSharePdf: () -> Unit = {}
) {
    Column(Modifier.padding(16.dp)) {
        Text("Exportar e compartilhar", style = MaterialTheme.typography.titleLarge)
        androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
        Button(onClick = onShareImage, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text("Exportar como imagem") }
        Button(onClick = onShareJson, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text("Compartilhar JSON") }
        Button(onClick = onShareCsv, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text("Exportar circuitos e BOM (CSV)") }
        Button(onClick = onSharePdf, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text("Relatório técnico (PDF)") }
        Button(onClick = onGenerateQr, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Icon(Icons.Default.QrCode, null); Text("Gerar QR do projeto") }
        Button(onClick = onScanner, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text("Escanear QR (importar)") }
    }
}

@Composable
fun CanvasSettingsSheet(
    theme: br.com.qquadros.domain.model.CanvasTheme,
    onTheme: (br.com.qquadros.domain.model.CanvasTheme) -> Unit,
    onGrid: () -> Unit,
    showGrid: Boolean = true,
    voltage: Int = 220,
    supplyType: br.com.qquadros.domain.model.SupplyType = br.com.qquadros.domain.model.SupplyType.MONOPHASE,
    onSupply: (Int, br.com.qquadros.domain.model.SupplyType) -> Unit = { _, _ -> }
) {
    var voltageText by remember(voltage) { mutableStateOf(voltage.toString()) }
    var selectedSupply by remember(supplyType) { mutableStateOf(supplyType) }
    Column(Modifier.imePadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Configurações do canvas", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = showGrid, onClick = onGrid, label = { Text("Grade CAD") })
        }
        Text("Alimentação do quadro", style = MaterialTheme.typography.titleMedium)
        Text("Tensão de referência", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = selectedSupply == br.com.qquadros.domain.model.SupplyType.MONOPHASE && voltageText == "127",
                onClick = { selectedSupply = br.com.qquadros.domain.model.SupplyType.MONOPHASE; voltageText = "127" },
                label = { Text("127 V (110)") }
            )
            FilterChip(
                selected = selectedSupply == br.com.qquadros.domain.model.SupplyType.MONOPHASE && voltageText == "220",
                onClick = { selectedSupply = br.com.qquadros.domain.model.SupplyType.MONOPHASE; voltageText = "220" },
                label = { Text("220 V mono") }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = selectedSupply == br.com.qquadros.domain.model.SupplyType.THREE_PHASE && voltageText == "220",
                onClick = { selectedSupply = br.com.qquadros.domain.model.SupplyType.THREE_PHASE; voltageText = "220" },
                label = { Text("220/127 V") }
            )
            FilterChip(
                selected = selectedSupply == br.com.qquadros.domain.model.SupplyType.THREE_PHASE && voltageText == "380",
                onClick = { selectedSupply = br.com.qquadros.domain.model.SupplyType.THREE_PHASE; voltageText = "380" },
                label = { Text("380/220 V") }
            )
        }
        Text("Ou informe uma tensão personalizada:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            br.com.qquadros.domain.model.SupplyType.entries.forEach { item ->
                FilterChip(selected = selectedSupply == item, onClick = { selectedSupply = item }, label = { Text(item.title) })
            }
        }
        OutlinedTextField(
            value = voltageText,
            onValueChange = { voltageText = it.filter(Char::isDigit).take(4) },
            label = { Text(if (selectedSupply == br.com.qquadros.domain.model.SupplyType.THREE_PHASE) "Tensão fase-fase (V)" else "Tensão nominal (V)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = { onSupply(voltageText.toIntOrNull() ?: voltage, selectedSupply) }, modifier = Modifier.fillMaxWidth()) {
            Text("Salvar alimentação")
        }
        Text("Tema", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            br.com.qquadros.domain.model.CanvasTheme.entries.forEach { t ->
                FilterChip(selected = theme == t, onClick = { onTheme(t) }, label = { Text(t.name) })
            }
        }
    }
}

@Composable
fun NotesSheetContent(projectId: String, repository: ProjectRepository) {
    val notes by repository.observeNotes(projectId).collectAsState(initial = emptyList())
    var text by remember { mutableStateOf("") }
    var color by remember { mutableStateOf("#FFF9C4") }
    val scope = rememberCoroutineScope()
    val colorList = listOf("#FFF9C4", "#C8E6C9", "#BBDEFB", "#FFCCBC", "#F8BBD0", "#D7CCC8")
    Column(Modifier.imePadding().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Notas do projeto", style = MaterialTheme.typography.titleLarge)
        androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
        OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Nova nota") }, modifier = Modifier.fillMaxWidth())
        FlowRow(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            colorList.forEach { hex ->
                FilterChip(selected = color == hex, onClick = { color = hex }, label = { Text("•", color = androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(hex))) })
            }
        }
        Button(onClick = {
            if (text.isNotBlank()) {
                scope.launch { repository.upsertNote(ProjectNote(projectId = projectId, text = text, color = color)) }
                text = ""
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Adicionar nota") }
        androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
        LazyColumn(Modifier.heightIn(max = 400.dp)) {
            items(notes, key = { it.id }) { note ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).background(androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(note.color))))
                        androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
                        Text(note.text, modifier = Modifier.weight(1f))
                        IconButton(onClick = { scope.launch { repository.deleteNote(note.id) } }) { Icon(Icons.Default.Delete, "Excluir") }
                    }
                }
            }
        }
    }
}

@Composable
fun PhotosSheetContent(projectId: String, repository: ProjectRepository) {
    val context = LocalContext.current
    val photos by repository.observePhotos(projectId).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                val dir = File(context.filesDir, "project_photos").apply { mkdirs() }
                val dest = File(dir, "${projectId}_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input -> dest.outputStream().use { output -> input.copyTo(output) } }
                dest
            }
            repository.upsertPhoto(ProjectPhoto(projectId = projectId, path = file.absolutePath))
        }
    }
    Column(Modifier.padding(16.dp)) {
        Text("Fotos do projeto", style = MaterialTheme.typography.titleLarge)
        androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
        Button(onClick = { launcher.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Adicionar foto") }
        androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
        if (photos.isEmpty()) Text("Nenhuma foto.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.heightIn(max = 400.dp)) {
            gridItems(photos, key = { it.id }) { photo ->
                Card(modifier = Modifier.padding(4.dp)) {
                    Column {
                        AsyncImage(model = File(photo.path), contentDescription = photo.caption, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().size(120.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(photo.caption.ifBlank { "Foto" }, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f).padding(4.dp))
                            IconButton(onClick = { scope.launch { repository.deletePhoto(photo.id) } }) { Icon(Icons.Default.Delete, "Excluir") }
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun LoadDataSheet(
    element: BoardElement,
    onDismiss: () -> Unit,
    onSave: (String, Int?, Double?, Float, Float, LoadPhase, Int) -> Unit
) {
    var name by remember(element.id) { mutableStateOf(element.loadName.ifBlank { element.loadKind.title }) }
    var power by remember(element.id) { mutableStateOf(element.loadPowerW?.toString().orEmpty()) }
    var length by remember(element.id) { mutableStateOf(element.cableLengthM?.toString().orEmpty()) }
    var demand by remember(element.id) { mutableStateOf(element.demandFactor.toString()) }
    var cosPhi by remember(element.id) { mutableStateOf(element.cosPhi.toString()) }
    var phase by remember(element.id) { mutableStateOf(element.phase) }
    var phases by remember(element.id) { mutableStateOf(element.loadPhases) }

    Column(
        modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(stringResource(R.string.load_data), style = MaterialTheme.typography.titleLarge)
        Text(element.loadKind.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.load_equipment)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = power, onValueChange = { power = it.filter(Char::isDigit).take(7) }, label = { Text(stringResource(R.string.load_power_w)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = length, onValueChange = { length = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(8) }, label = { Text(stringResource(R.string.load_cable_length)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(value = demand, onValueChange = { demand = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(5) }, label = { Text(stringResource(R.string.load_demand_factor)) }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = cosPhi, onValueChange = { cosPhi = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(5) }, label = { Text(stringResource(R.string.load_power_factor)) }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Text("Configuração de fases", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = phases == 1, onClick = { phases = 1 }, label = { Text("Monofásica") })
            FilterChip(selected = phases == 3, onClick = { phases = 3 }, label = { Text("Trifásica") })
        }
        Text(stringResource(R.string.load_phase), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LoadPhase.entries.forEach { item ->
                FilterChip(selected = phase == item, onClick = { phase = item }, label = { Text(item.name) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            androidx.compose.material3.TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        power.toIntOrNull(),
                        length.replace(',', '.').toDoubleOrNull(),
                        demand.replace(',', '.').toFloatOrNull() ?: 1f,
                        cosPhi.replace(',', '.').toFloatOrNull() ?: 1f,
                        phase,
                        phases
                    )
                },
                modifier = Modifier.weight(1f)
            ) { Text(stringResource(R.string.save_load)) }
        }
    }
}
