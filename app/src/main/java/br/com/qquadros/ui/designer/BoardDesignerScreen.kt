package br.com.qquadros.ui.designer

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
    val showActionMenu by vm.showActionMenu.collectAsState()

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

    Box(Modifier.fillMaxSize()) {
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
            modifier = Modifier.fillMaxSize(),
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

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(Icons.Default.Menu, "Voltar", { vm.saveScene(); onBack() })
            Spacer(Modifier.width(6.dp))
            AutoSaveDot(saved)
            Spacer(Modifier.width(6.dp))
            CircleIconButton(Icons.Default.Undo, "Desfazer", { vm.undo() }, size = 36)
            Spacer(Modifier.width(4.dp))
            CircleIconButton(Icons.Default.Redo, "Refazer", { vm.redo() }, size = 36)
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(end = 8.dp, top = 8.dp)
        ) {
            Column(horizontalAlignment = Alignment.End) {
                CircleIconButton(Icons.Default.Tune, "Menu", { vm.toggleActionMenu() }, size = 38)
                DropdownMenu(
                    expanded = showActionMenu,
                    onDismissRequest = { vm.hideActionMenu() }
                ) {
                    DropdownMenuItem(text = { Text("Adicionar componente") }, onClick = { vm.showPalette(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Fiacao") }, onClick = { vm.toggleWireMode(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Materiais / BOM") }, onClick = { onSpecifications(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Legenda") }, onClick = { onLegends(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Exportar / QR") }, onClick = { vm.showExport(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Scanner QR") }, onClick = { onScanner(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Notas") }, onClick = { vm.showNotes(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Fotos") }, onClick = { vm.showPhotos(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Configuracoes do canvas") }, onClick = { vm.showSettings(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Configuracoes do app") }, onClick = { onSettings(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text(if (locked) "Desbloquear projeto" else "Bloquear projeto") }, onClick = { vm.toggleProjectLock(); vm.hideActionMenu() })
                }
            }
        }

        if (showContacts || !wireMode) {
            val sel = selected
            if (sel != null && stats.first >= 0) {
                Box(
                    Modifier.align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 60.dp)
                ) {
                    if (multiSelect) {
                        MultiSelectPanel(
                            count = vm.selectedElementCount(),
                            onDelete = { vm.deleteSelected() },
                            onDeselect = { vm.clearSelection() }
                        )
                    } else {
                        SelectionPanel(
                            element = sel,
                            onEdit = { vm.showProperties.value = true },
                            onDuplicate = { vm.duplicateSelected() },
                            onRotate = { vm.rotateSelected() },
                            onLock = { vm.toggleSelectedLock() },
                            onDelete = { vm.deleteSelected() },
                            onDeselect = { vm.clearSelection() }
                        )
                    }
                }
            }
        }

        if (wireMode) {
            WireControlsBar(
                color = wireColor,
                onColor = { vm.setWireColor(it) },
                section = wireSection,
                onSection = { vm.setWireSection(it) },
                onClose = { vm.toggleWireMode() },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)
            )
        }

        if (!wireMode) {
            Row(
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FloatingActionButton(onClick = { vm.toggleWireMode() }, containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Icon(Icons.Default.Waves, "Fiacao")
                }
                FloatingActionButton(onClick = { vm.showPalette() }) {
                    Icon(Icons.Default.Add, "Adicionar")
                }
            }
        }

        Row(
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${stats.first} comp - ${stats.second} fios", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp))
            if (locked) Text(" - Bloqueado", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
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
                        val file = withContext(Dispatchers.IO) { ExportUtils.exportSceneImage(context, vm.currentScene(), name) }
                        ExportUtils.shareFile(context, file, "image/png", "Compartilhar quadro")
                    }
                    vm.hideExport()
                },
                onShareJson = {
                    scope.launch {
                        val file = withContext(Dispatchers.IO) { ExportUtils.exportSceneJson(vm.currentScene(), name) }
                        ExportUtils.shareFile(context, file, "application/json", "Compartilhar JSON")
                    }
                    vm.hideExport()
                },
                onGenerateQr = {
                    scope.launch {
                        val bmp = withContext(Dispatchers.IO) { ExportUtils.generateQrBitmap(vm.currentSceneJson()) }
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
                    Image(bitmap = qrBitmap!!.asImageBitmap(), contentDescription = "QR", modifier = Modifier.size(280.dp))
                    Text("Cena codificada para backup/compartilhamento", style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = { TextButton(onClick = { vm.hideQr(); qrBitmap = null }) { Text("Fechar") } }
        )
    }

    if (showSettingsSheet) {
        ModalBottomSheet(onDismissRequest = { vm.hideSettings() }) {
            CanvasSettingsSheet(theme = theme, onTheme = { vm.setTheme(it) }, onGrid = { vm.toggleGrid() })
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

private fun BoardDesignerViewModel.selectedElementCount(): Int =
    selectedElement.value?.let { 1 } ?: 0
