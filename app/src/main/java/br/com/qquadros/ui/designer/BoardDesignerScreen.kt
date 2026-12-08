package br.com.qquadros.ui.designer

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import br.com.qquadros.domain.model.CanvasTheme
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.LabelStyle
import br.com.qquadros.domain.model.RcdType
import br.com.qquadros.domain.model.SpdClass
import br.com.qquadros.domain.model.TripCurve
import br.com.qquadros.domain.model.VoltageSystem
import br.com.qquadros.ui.canvas.BoardCanvasView
import br.com.qquadros.ui.common.QQuadrosTopBar
import br.com.qquadros.util.ExportUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoardDesignerScreen(
    vm: BoardDesignerViewModel,
    onBack: () -> Unit,
    onSpecifications: () -> Unit,
    onLegends: () -> Unit,
    onScanner: () -> Unit,
    onSettings: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved by vm.saved.collectAsState()
    val name by vm.projectName.collectAsState()
    val locked by vm.isLocked.collectAsState()
    val wireMode by vm.wireMode.collectAsState()
    val wireColor by vm.wireColor.collectAsState()
    val wireSection by vm.wireSection.collectAsState()
    val pendingKind by vm.pendingKind.collectAsState()
    val showPalette by vm.showPalette.collectAsState()
    val showProperties by vm.showProperties.collectAsState()
    val selected by vm.selectedElement.collectAsState()
    val stats by vm.stats.collectAsState()
    val multiSelect by vm.multiSelect.collectAsState()
    val showContacts by vm.showContacts.collectAsState()
    val theme by vm.canvasTheme.collectAsState()
    val showGrid by vm.showGrid.collectAsState()
    val showExport by vm.showExportSheet.collectAsState()
    val showSettingsSheet by vm.showSettingsSheet.collectAsState()
    val showNotesSheet by vm.showNotesSheet.collectAsState()
    val showPhotosSheet by vm.showPhotosSheet.collectAsState()
    val showQrDialog by vm.showQrDialog.collectAsState()

    var editLabel by remember { mutableStateOf("") }
    var editCurrent by remember { mutableStateOf("16") }
    var editPoles by remember { mutableStateOf("1") }
    var editCurve by remember { mutableStateOf(TripCurve.C) }
    var editRcdType by remember { mutableStateOf(RcdType.AC) }
    var editSensitivity by remember { mutableStateOf("30") }
    var editColor by remember { mutableStateOf("#F3F5F8") }
    var editSpdClass by remember { mutableStateOf(SpdClass.TEST_CLASS_2) }
    var editUp by remember { mutableStateOf("1500") }
    var editIn by remember { mutableStateOf("20") }
    var editImax by remember { mutableStateOf("40") }
    var editVoltageSystem by remember { mutableStateOf(VoltageSystem.MONOPHASE) }
    var editTextSize by remember { mutableStateOf("14") }
    var editLabelStyle by remember { mutableStateOf(LabelStyle.SOLID) }
    var editIndicatorCount by remember { mutableStateOf("1") }
    var editModuleCount by remember { mutableStateOf("1") }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }

    Scaffold(
        topBar = {
            QQuadrosTopBar(
                title = if (name.isBlank()) "Novo quadro" else name,
                subtitle = if (saved) "Salvo" else "Salvando...",
                onBack = { vm.saveScene(); onBack() },
                actions = {
                    IconButton(onClick = { vm.toggleLock() }) { Icon(if (locked) Icons.Default.Lock else Icons.Default.LockOpen, "Bloquear") }
                    TextButton(onClick = { vm.saveScene() }) { Text("Salvar") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = { vm.showPalette() },
                    label = { Text(if (pendingKind == null) "Adicionar" else pendingKind!!.title) },
                    leadingIcon = { Icon(Icons.Default.Add, null) }
                )
                Spacer(Modifier.width(6.dp))
                FilterChip(selected = wireMode, onClick = { vm.toggleWireMode() }, label = { Text("Fiacao") }, leadingIcon = { Icon(Icons.Default.Waves, null) })
                TextButton(onClick = { vm.undo() }) { Icon(Icons.Default.Undo, null); Text("Desfazer") }
                TextButton(onClick = { vm.redo() }) { Icon(Icons.Default.Redo, null); Text("Refazer") }
                TextButton(onClick = { vm.duplicateSelected() }) { Icon(Icons.Default.ContentCopy, null); Text("Duplicar") }
                TextButton(onClick = { vm.rotateSelected() }) { Icon(Icons.Default.RotateRight, null); Text("Girar") }
                IconButton(onClick = { vm.selectAll() }) { Icon(Icons.Default.SelectAll, "Selecionar tudo") }
                IconButton(onClick = { vm.deleteSelected() }) { Icon(Icons.Default.Delete, "Excluir") }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(selected = multiSelect, onClick = { vm.toggleMultiSelect() }, label = { Text("Multi") })
                FilterChip(selected = showContacts, onClick = { vm.toggleContacts() }, label = { Text("Contatos") })
                FilterChip(selected = showGrid, onClick = { vm.toggleGrid() }, label = { Text("Grade") }, leadingIcon = { Icon(Icons.Default.GridOn, null) })
                TextButton(onClick = { vm.fitView() }) { Icon(Icons.Default.CropFree, null); Text("Ajustar") }
                TextButton(onClick = { vm.showExport() }) { Icon(Icons.Default.Share, null); Text("Exportar") }
                TextButton(onClick = onSpecifications) { Text("Materiais") }
                TextButton(onClick = onLegends) { Text("Legenda") }
                TextButton(onClick = { vm.showSettings() }) { Icon(Icons.Default.Tune, null) }
                TextButton(onClick = { vm.showNotes() }) { Icon(Icons.Default.NoteAdd, null); Text("Notas") }
                TextButton(onClick = { vm.showPhotos() }) { Icon(Icons.Default.PhotoLibrary, null); Text("Fotos") }
            }
            if (wireMode) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Cor", style = MaterialTheme.typography.labelSmall)
                    listOf("#2875C7", "#8B5A2B", "#20252B", "#68717C", "#1976D2", "#D32F2F", "#2E7D32", "#E0A000", "#000000").forEach { hex ->
                        FilterChip(selected = wireColor == hex, onClick = { vm.setWireColor(hex) }, label = { Text("-", color = Color(android.graphics.Color.parseColor(hex))) }, modifier = Modifier.padding(horizontal = 2.dp))
                    }
                    Text("Secao", style = MaterialTheme.typography.labelSmall)
                    listOf("0,75", "1,0", "1,5", "2,5", "4", "6", "10", "16", "25", "35", "50").forEach { s ->
                        FilterChip(selected = wireSection == s, onClick = { vm.setWireSection(s) }, label = { Text(s) }, modifier = Modifier.padding(horizontal = 2.dp))
                    }
                }
            }
            AndroidView(
                factory = { ctx ->
                    BoardCanvasView(ctx).also { v ->
                        v.wireColor = wireColor
                        v.wireSection = wireSection
                        v.theme = theme
                        v.showGrid = showGrid
                        vm.attachCanvas(v)
                    }
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                update = { v ->
                    v.wireMode = wireMode
                    v.wireColor = wireColor
                    v.wireSection = wireSection
                    v.theme = theme
                    v.showGrid = showGrid
                    v.multiSelect = multiSelect
                    v.pendingKind = pendingKind
                }
            )
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${stats.first} componentes - ${stats.second} fios", style = MaterialTheme.typography.labelMedium)
                Text(if (locked) "Bloqueado" else "Editavel", style = MaterialTheme.typography.labelSmall, color = if (locked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (showPalette) {
            ModalBottomSheet(onDismissRequest = { vm.hidePalette() }) {
                PaletteSheetContent(
                    onPickKind = { vm.setPendingKind(it); vm.hidePalette() },
                    onPickElementType = { vm.setPendingElementType(it); vm.hidePalette() }
                )
            }
        }

        if (showProperties && selected != null) {
            val el = selected!!
            PropertiesDialog(
                element = el,
                editLabel = editLabel, onEditLabel = { editLabel = it },
                editCurrent = editCurrent, onEditCurrent = { editCurrent = it.filter(Char::isDigit).take(4) },
                editPoles = editPoles, onEditPoles = { editPoles = it.filter(Char::isDigit).take(1) },
                editCurve = editCurve, onEditCurve = { editCurve = it },
                editRcdType = editRcdType, onEditRcdType = { editRcdType = it },
                editSensitivity = editSensitivity, onEditSensitivity = { editSensitivity = it.filter(Char::isDigit).take(4) },
                editColor = editColor, onEditColor = { editColor = it },
                editSpdClass = editSpdClass, onEditSpdClass = { editSpdClass = it },
                editUp = editUp, onEditUp = { editUp = it.filter(Char::isDigit).take(5) },
                editIn = editIn, onEditIn = { editIn = it.filter(Char::isDigit).take(4) },
                editImax = editImax, onEditImax = { editImax = it.filter(Char::isDigit).take(4) },
                editVoltageSystem = editVoltageSystem, onEditVoltageSystem = { editVoltageSystem = it },
                editTextSize = editTextSize, onEditTextSize = { editTextSize = it.filter(Char::isDigit).take(2) },
                editLabelStyle = editLabelStyle, onEditLabelStyle = { editLabelStyle = it },
                editIndicatorCount = editIndicatorCount, onEditIndicatorCount = { editIndicatorCount = it.filter(Char::isDigit).take(1) },
                editModuleCount = editModuleCount, onEditModuleCount = { editModuleCount = it.filter(Char::isDigit).take(2) },
                onApply = {
                    vm.updateSelectedElement { e ->
                        e.label = editLabel
                        e.ratedCurrent = editCurrent.toIntOrNull() ?: e.ratedCurrent
                        e.poles = (editPoles.toIntOrNull() ?: e.poles).coerceIn(1, 4)
                        e.tripCurve = editCurve
                        e.rcdType = editRcdType
                        e.sensitivityMa = editSensitivity.toIntOrNull() ?: e.sensitivityMa
                        e.color = editColor
                        e.spdClass = editSpdClass
                        e.upVoltage = editUp.toIntOrNull() ?: e.upVoltage
                        e.inCurrent = editIn.toIntOrNull() ?: e.inCurrent
                        e.imaxCurrent = editImax.toIntOrNull() ?: e.imaxCurrent
                        e.voltageSystem = editVoltageSystem
                        e.textSize = editTextSize.toFloatOrNull() ?: e.textSize
                        e.labelStyle = editLabelStyle
                        e.indicatorCount = editIndicatorCount.toIntOrNull() ?: e.indicatorCount
                        e.moduleCount = editModuleCount.toIntOrNull() ?: e.moduleCount
                    }
                    vm.showProperties.value = false
                },
                onDismiss = { vm.showProperties.value = false }
            )
        }

        if (showExport) {
            ModalBottomSheet(onDismissRequest = { vm.hideExport() }) {
                ExportSheetContent(
                    onShareImage = {
                        scope.launch {
                            val file = withContext(Dispatchers.IO) {
                                ExportUtils.exportSceneImage(context, vm.currentScene(), name)
                            }
                            ExportUtils.shareFile(context, file, "image/png", "Compartilhar quadro")
                        }
                        vm.hideExport()
                    },
                    onShareJson = {
                        scope.launch {
                            val file = withContext(Dispatchers.IO) {
                                ExportUtils.exportSceneJson(vm.currentScene(), name)
                            }
                            ExportUtils.shareFile(context, file, "application/json", "Compartilhar JSON")
                        }
                        vm.hideExport()
                    },
                    onGenerateQr = {
                        scope.launch {
                            val bmp = withContext(Dispatchers.IO) {
                                ExportUtils.generateQrBitmap(vm.currentSceneJson())
                            }
                            qrBitmap = bmp
                            vm.showQr()
                        }
                        vm.hideExport()
                    },
                    onScanner = { vm.hideExport(); onScanner() }
                )
            }
        }

        if (showQrDialog && qrBitmap != null) {
            AlertDialog(
                onDismissRequest = { vm.hideQr(); qrBitmap = null },
                title = { Text("QR do projeto") },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Image(bitmap = qrBitmap!!.asImageBitmap(), contentDescription = "QR do projeto", modifier = Modifier.size(280.dp))
                        Text("Cena codificada em QR para backup/compartilhamento", style = MaterialTheme.typography.labelSmall)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        scope.launch {
                            val file = withContext(Dispatchers.IO) {
                                ExportUtils.exportSceneImage(context, vm.currentScene(), name)
                            }
                            ExportUtils.shareFile(context, file, "image/png", "QR do projeto")
                        }
                        vm.hideQr(); qrBitmap = null
                    }) { Text("Compartilhar") }
                },
                dismissButton = { TextButton(onClick = { vm.hideQr(); qrBitmap = null }) { Text("Fechar") } }
            )
        }

        if (showSettingsSheet) {
            ModalBottomSheet(onDismissRequest = { vm.hideSettings() }) {
                CanvasSettingsSheet(
                    theme = theme,
                    onTheme = { vm.setTheme(it) },
                    onGrid = { vm.toggleGrid() }
                )
            }
        }

        if (showNotesSheet) {
            ModalBottomSheet(onDismissRequest = { vm.hideNotes() }) {
                NotesSheetContent(projectId = vm.projectIdValue, repository = vm.repositoryValue)
            }
        }

        if (showPhotosSheet) {
            ModalBottomSheet(onDismissRequest = { vm.hidePhotos() }) {
                PhotosSheetContent(projectId = vm.projectIdValue, repository = vm.repositoryValue)
            }
        }
    }
}
