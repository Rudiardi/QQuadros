package br.com.qquadros.ui.designer

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Redo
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import br.com.qquadros.domain.calc.CalculationReport
import br.com.qquadros.domain.calc.ElectricalCalculator
import br.com.qquadros.domain.model.CanvasTheme
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.LabelStyle
import br.com.qquadros.domain.model.RcdType
import br.com.qquadros.domain.model.SpdClass
import br.com.qquadros.domain.model.TripCurve
import br.com.qquadros.domain.model.VoltageSystem
import br.com.qquadros.ui.canvas.BoardCanvasView
import br.com.qquadros.ui.canvas.Board3DView
import br.com.qquadros.ui.canvas.CanvasSnapshots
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
    val selCount by vm.selectedCount.collectAsState()
    val wireMode by vm.wireMode.collectAsState()
    val wireColor by vm.wireColor.collectAsState()
    val wireSection by vm.wireSection.collectAsState()
    val selectedWire by vm.selectedWire.collectAsState()
    val wirePathEditMode by vm.wirePathEditMode.collectAsState()
    val pendingKind by vm.pendingKind.collectAsState()
    val pendingElementType by vm.pendingElementType.collectAsState()
    val showPalette by vm.showPalette.collectAsState()
    val showProperties by vm.showProperties.collectAsState()
    val showLoadDataSheet by vm.showLoadDataSheet.collectAsState()
    val showCircuitResults by vm.showCircuitResults.collectAsState()
    val voltage by vm.voltage.collectAsState()
    val supplyType by vm.supplyType.collectAsState()
    var calculationReport by remember { mutableStateOf<CalculationReport?>(null) }
    val selected by vm.selectedElement.collectAsState()
    val stats by vm.stats.collectAsState()
    val multiSelect by vm.multiSelect.collectAsState()
    val theme by vm.canvasTheme.collectAsState()
    val showGrid by vm.showGrid.collectAsState()
    val showExport by vm.showExportSheet.collectAsState()
    val showSettingsSheet by vm.showSettingsSheet.collectAsState()
    val showNotesSheet by vm.showNotesSheet.collectAsState()
    val showPhotosSheet by vm.showPhotosSheet.collectAsState()
    val showQrDialog by vm.showQrDialog.collectAsState()
    val showActionMenu by vm.showActionMenu.collectAsState()
    var showWireFabMenu by remember { mutableStateOf(false) }
    var show3D by remember { mutableStateOf(false) }
    var modelPreview by remember { mutableStateOf<Pair<String, String>?>(null) }
    var inspectionScene by remember { mutableStateOf<BoardScene?>(null) }
    var showReorganizeWiringConfirm by remember { mutableStateOf(false) }

    // Fecha o menu ao entrar no modo de fiação e respeita o botão Voltar do Android.
    LaunchedEffect(wireMode) {
        if (wireMode) showWireFabMenu = false
    }
    BackHandler(enabled = showWireFabMenu) {
        showWireFabMenu = false
    }

    DisposableEffect(vm) {
        onDispose { vm.detachCanvas() }
    }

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
    var editSourceVoltage by remember { mutableStateOf("220") }
    var editSourceSupplyType by remember { mutableStateOf(br.com.qquadros.domain.model.SupplyType.MONOPHASE) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pdfPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pdfPreviewFile by remember { mutableStateOf<java.io.File?>(null) }
    var pdfSaved by remember { mutableStateOf(false) }

    // Cada abertura do editor carrega os valores reais do elemento selecionado.
    // Isso evita que um disjuntor 2P/3P apareça no formulário como 1P.
    LaunchedEffect(selected?.id, showProperties) {
        if (showProperties) selected?.let { element ->
            editLabel = element.label
            editCurrent = element.ratedCurrent.toString()
            editPoles = element.poles.toString()
            editCurve = element.tripCurve
            editRcdType = element.rcdType
            editSensitivity = element.sensitivityMa.toString()
            editColor = element.color
            editSpdClass = element.spdClass
            editUp = element.upVoltage.toString()
            editIn = element.inCurrent.toString()
            editImax = element.imaxCurrent.toString()
            editVoltageSystem = element.voltageSystem
            editTextSize = element.textSize.toInt().toString()
            editLabelStyle = element.labelStyle
            editIndicatorCount = element.indicatorCount.toString()
            editModuleCount = element.moduleCount.toString()
            editSourceVoltage = element.sourceVoltage.toString()
            editSourceSupplyType = element.sourceSupplyType
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                BoardCanvasView(ctx).also { v ->
                    v.wireColor = wireColor; v.wireSection = wireSection; v.theme = theme; v.showGrid = showGrid
                    vm.attachCanvas(v)
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = { v ->
                v.visibility = if (show3D) android.view.View.INVISIBLE else android.view.View.VISIBLE
                if (v.wireMode != wireMode) v.wireMode = wireMode
                if (v.wireColor != wireColor) v.wireColor = wireColor
                if (v.wireSection != wireSection) v.wireSection = wireSection
                if (v.selectedWireId != selectedWire?.id) v.selectedWireId = selectedWire?.id
                if (v.wirePathEditMode != wirePathEditMode) v.wirePathEditMode = wirePathEditMode
                if (v.theme != theme) v.theme = theme
                if (v.showGrid != showGrid) v.showGrid = showGrid
                if (v.multiSelect != multiSelect) v.multiSelect = multiSelect
                if (v.pendingKind != pendingKind) v.pendingKind = pendingKind
                if (v.pendingElementType != pendingElementType) v.pendingElementType = pendingElementType
            }
        )

        if (show3D) {
            AndroidView(
                factory = { ctx ->
                    Board3DView(ctx).apply {
                        scene = (inspectionScene ?: vm.currentScene()).toMutable()
                    }
                },
                modifier = Modifier.fillMaxSize(),
                update = { view ->
                    val current = inspectionScene ?: vm.currentScene()
                    view.scene = current.toMutable()
                }
            )
        }

        TextButton(
            onClick = {
                if (show3D) {
                    show3D = false
                    inspectionScene = null
                } else {
                    inspectionScene = vm.currentScene().toMutable()
                    show3D = true
                }
            },
            modifier = Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.statusBars).padding(top = 6.dp).then(if (context.resources.configuration.screenWidthDp < 400) Modifier.offset(y = 34.dp) else Modifier)
        ) {
            Text(if (show3D) "← Voltar ao 2D" else "3D • Inspecionar")
        }

        Row(
            modifier = Modifier.align(Alignment.TopStart).windowInsetsPadding(WindowInsets.statusBars).padding(start = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(Icons.Default.Menu, "Voltar", { vm.saveScene(); onBack() })
            Spacer(Modifier.width(6.dp))
            AutoSaveDot(saved)
            Spacer(Modifier.width(6.dp))
            CircleIconButton(Icons.Default.Undo, "Desfazer", { vm.undo() }, size = 36)
            Spacer(Modifier.width(4.dp))
            CircleIconButton(Icons.Default.Redo, "Refazer", { vm.redo() }, size = 36)
            Spacer(Modifier.width(4.dp))
            CircleIconButton(Icons.Default.PlayArrow, "Calcular e adequar circuitos", {
                calculationReport = ElectricalCalculator.calculate(vm.currentScene())
                vm.showCircuitResults.value = true
            }, size = 36)
        }

        Box(
            modifier = Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.statusBars).padding(end = 8.dp, top = 8.dp)
        ) {
            Column(horizontalAlignment = Alignment.End) {
                CircleIconButton(Icons.Default.Tune, "Menu", { vm.toggleActionMenu() }, size = 38)
                DropdownMenu(expanded = showActionMenu, onDismissRequest = { vm.hideActionMenu() }) {
                    DropdownMenuItem(text = { Text("Adicionar componente", color = MaterialTheme.colorScheme.onSurface) }, onClick = { vm.showPalette(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Fiação", color = MaterialTheme.colorScheme.onSurface) }, onClick = { vm.toggleWireMode(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text(stringResource(br.com.qquadros.R.string.reorganize_wiring), color = MaterialTheme.colorScheme.onSurface) }, onClick = { showReorganizeWiringConfirm = true; vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Materiais / BOM", color = MaterialTheme.colorScheme.onSurface) }, onClick = { onSpecifications(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Legenda", color = MaterialTheme.colorScheme.onSurface) }, onClick = { onLegends(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Exportar / QR", color = MaterialTheme.colorScheme.onSurface) }, onClick = { vm.showExport(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Scanner QR", color = MaterialTheme.colorScheme.onSurface) }, onClick = { onScanner(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Notas", color = MaterialTheme.colorScheme.onSurface) }, onClick = { vm.showNotes(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Fotos", color = MaterialTheme.colorScheme.onSurface) }, onClick = { vm.showPhotos(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Alimentação, tensão e grade", color = MaterialTheme.colorScheme.onSurface) }, onClick = { vm.showSettings(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Configurações do app", color = MaterialTheme.colorScheme.onSurface) }, onClick = { onSettings(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text(if (locked) "Desbloquear projeto" else "Bloquear projeto", color = MaterialTheme.colorScheme.onSurface) }, onClick = { vm.toggleProjectLock(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Bloquear todos elementos", color = MaterialTheme.colorScheme.onSurface) }, onClick = { vm.lockAllElements(); vm.hideActionMenu() })
                    DropdownMenuItem(text = { Text("Desbloquear todos elementos", color = MaterialTheme.colorScheme.onSurface) }, onClick = { vm.unlockAllElements(); vm.hideActionMenu() })
                }
            }
        }

        if (!show3D && !wireMode && selected != null) {
            Box(Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.statusBars).padding(top = 60.dp)) {
                if (multiSelect) {
                    MultiSelectPanel(
                        count = selCount,
                        onLockAll = { vm.lockAllElements() },
                        onDelete = { vm.deleteSelected() },
                        onDeselect = { vm.clearSelection() }
                    )
                } else {
                    SelectionPanel(
                        element = selected!!,
                        onEdit = {
                            if (selected!!.type == br.com.qquadros.domain.model.ElementType.LOAD) vm.showLoadDataSheet.value = true
                            else vm.showProperties.value = true
                        },
                        onDuplicate = { vm.duplicateSelected() },
                        onRotate = { vm.rotateSelected() },
                        onLock = { vm.toggleSelectedLock() },
                        onDelete = { vm.deleteSelected() },
                        onDeselect = { vm.clearSelection() }
                    )
                }
            }
        }

        if (!show3D && (wireMode || selectedWire != null)) {
            WireControlsBar(
                color = selectedWire?.color ?: wireColor,
                onColor = { if (selectedWire != null) vm.updateSelectedWireColor(it) else vm.setWireColor(it) },
                section = selectedWire?.section ?: wireSection,
                onSection = { if (selectedWire != null) vm.updateSelectedWireSection(it) else vm.setWireSection(it) },
                selected = selectedWire != null,
                pathEditMode = wirePathEditMode,
                onEditPath = { vm.toggleWirePathEdit() },
                onDelete = { vm.deleteSelectedWire() },
                onClose = { if (selectedWire != null) vm.clearSelectedWire() else vm.toggleWireMode() },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)
            )
        }

        if (!wireMode) {
            // Scrim modal: escurece o canvas e fecha o menu ao tocar fora.
            if (showWireFabMenu) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f))
                        .clickable { showWireFabMenu = false }
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showWireFabMenu) {
                    if (selectedWire != null) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                vm.toggleWirePathEdit()
                                showWireFabMenu = false
                            },
                            icon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            text = { Text(if (wirePathEditMode) "Concluir trajeto" else "Editar trajeto") },
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    ExtendedFloatingActionButton(
                        onClick = {
                            showWireFabMenu = false
                            vm.showPalette()
                        },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text("Adicionar componente") },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                    ExtendedFloatingActionButton(
                        onClick = {
                            showWireFabMenu = false
                            vm.toggleWireMode()
                        },
                        icon = { Icon(Icons.Default.Waves, contentDescription = null) },
                        text = { Text("Conectar terminais") },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                FloatingActionButton(
                    onClick = { showWireFabMenu = !showWireFabMenu },
                    containerColor = if (showWireFabMenu) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = if (showWireFabMenu) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Icon(
                        if (showWireFabMenu) Icons.Default.Close else Icons.Default.Waves,
                        contentDescription = if (showWireFabMenu) "Fechar menu de ações" else "Abrir menu de fiação"
                    )
                }
            }
        }

        Row(modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${stats.first} comp - ${stats.second} fios", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp))
            if (locked) Text(" - Bloqueado", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
        }
    }

    if (showReorganizeWiringConfirm) {
        AlertDialog(
            onDismissRequest = { showReorganizeWiringConfirm = false },
            title = { Text(stringResource(br.com.qquadros.R.string.reorganize_wiring)) },
            text = { Text(stringResource(br.com.qquadros.R.string.reorganize_wiring_warning)) },
            confirmButton = {
                TextButton(onClick = {
                    showReorganizeWiringConfirm = false
                    vm.reorganizeWiring()
                }) { Text("Reorganizar") }
            },
            dismissButton = {
                TextButton(onClick = { showReorganizeWiringConfirm = false }) { Text("Cancelar") }
            }
        )
    }

    if (showPalette) {
        ModalBottomSheet(onDismissRequest = { vm.hidePalette() }) {
            PaletteSheetContent(
                onPickKind = { vm.setPendingKind(it); vm.hidePalette() },
                onPickElementType = { vm.setPendingElementType(it); vm.hidePalette() },
                onPickLoadKind = { vm.setPendingLoadKind(it); vm.hidePalette() }
            )
        }
    }

    if (showProperties && selected != null) {
        PropertiesDialog(
            element = selected!!,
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
            editSourceVoltage = editSourceVoltage, onEditSourceVoltage = { editSourceVoltage = it.filter(Char::isDigit).take(4) },
            editSourceSupplyType = editSourceSupplyType, onEditSourceSupplyType = { editSourceSupplyType = it },
            onPreviewModel = {
                val baseElement = selected!!
                val previewElement = baseElement.copy(poles = editPoles.toIntOrNull() ?: baseElement.poles)
                DeviceModelAssets.assetPath(previewElement)?.let { path ->
                    modelPreview = path to (previewElement.kind?.title ?: "Componente")
                }
            },
            onApply = {
                vm.updateSelectedElement { e ->
                    e.label = editLabel
                    e.ratedCurrent = editCurrent.toIntOrNull() ?: e.ratedCurrent
                    e.poles = (editPoles.toIntOrNull() ?: e.poles).coerceIn(1, 4)
                    e.tripCurve = editCurve; e.rcdType = editRcdType
                    e.sensitivityMa = editSensitivity.toIntOrNull() ?: e.sensitivityMa
                    e.color = editColor; e.spdClass = editSpdClass
                    e.upVoltage = editUp.toIntOrNull() ?: e.upVoltage
                    e.inCurrent = editIn.toIntOrNull() ?: e.inCurrent
                    e.imaxCurrent = editImax.toIntOrNull() ?: e.imaxCurrent
                    e.voltageSystem = editVoltageSystem
                    e.textSize = editTextSize.toFloatOrNull() ?: e.textSize
                    e.labelStyle = editLabelStyle
                    e.indicatorCount = editIndicatorCount.toIntOrNull() ?: e.indicatorCount
                    e.moduleCount = editModuleCount.toIntOrNull() ?: e.moduleCount
                    if (e.type == br.com.qquadros.domain.model.ElementType.SOURCE) {
                        e.sourceVoltage = (editSourceVoltage.toIntOrNull() ?: e.sourceVoltage).coerceIn(1, 1000)
                        e.sourceSupplyType = editSourceSupplyType
                        e.poles = if (editSourceSupplyType == br.com.qquadros.domain.model.SupplyType.THREE_PHASE) 4 else 2
                    }
                }
                vm.showProperties.value = false
            },
            onDismiss = { vm.showProperties.value = false }
        )
    }

    modelPreview?.let { preview ->
        DeviceModelPreviewDialog(
            assetPath = preview.first,
            title = preview.second,
            onDismiss = { modelPreview = null }
        )
    }

    if (showExport) {
        ModalBottomSheet(onDismissRequest = { vm.hideExport() }) {
            ExportSheetContent(
                onShareImage = {
                    scope.launch {
                        val scene = vm.currentScene()
                        // BoardCanvasView cria GestureDetector/ScaleGestureDetector:
                        // toda construção e desenho da View deve ocorrer na Main thread.
                        val snapshot = withContext(Dispatchers.Main.immediate) {
                            CanvasSnapshots.renderToBitmap(context, scene)
                        }
                        val file = withContext(Dispatchers.IO) {
                            ExportUtils.exportSceneImage(context, snapshot, name)
                        }
                        snapshot.recycle()
                        ExportUtils.shareFile(context, file, "image/png", "Compartilhar quadro")
                    }
                    vm.hideExport()
                },
                onShareJson = {
                    scope.launch { val file = withContext(Dispatchers.IO) { ExportUtils.exportSceneJson(context, vm.currentScene(), name) }; ExportUtils.shareFile(context, file, "application/json", "Compartilhar JSON") }
                    vm.hideExport()
                },
                onGenerateQr = {
                    scope.launch {
                        val sceneJson = vm.currentSceneJson()
                        val bmp = withContext(Dispatchers.IO) { ExportUtils.generateQrBitmap(sceneJson) }
                        // null = cena grande demais para um QR único; evita crash do zxing.
                        if (bmp != null) { qrBitmap = bmp; vm.showQr() }
                    }
                    vm.hideExport()
                },
                onScanner = { vm.hideExport(); onScanner() },
                onShareCsv = {
                    scope.launch {
                        val scene = vm.currentScene()
                        val report = ElectricalCalculator.calculate(scene)
                        val file = withContext(Dispatchers.IO) { ExportUtils.exportCircuitsCsv(context, scene, report, name) }
                        ExportUtils.shareFile(context, file, "text/csv", "Compartilhar circuitos e BOM")
                    }
                    vm.hideExport()
                },
                onSharePdf = {
                    scope.launch {
                        val scene = vm.currentScene()
                        val report = ElectricalCalculator.calculate(scene)
                        // A View customizada precisa ser criada/desenhada na thread principal.
                        val boardSnapshot = withContext(Dispatchers.Main.immediate) {
                            CanvasSnapshots.renderToBitmap(context, scene)
                        }
                        val file = withContext(Dispatchers.IO) {
                            ExportUtils.exportEngineeringPdf(context, scene, report, name, boardSnapshot)
                        }
                        boardSnapshot.recycle()
                        val preview = withContext(Dispatchers.IO) { ExportUtils.renderPdfPreview(file) }
                        pdfPreviewFile = file
                        pdfPreviewBitmap = preview
                        pdfSaved = false
                    }
                    vm.hideExport()
                }
            )
        }
    }

    if (pdfPreviewBitmap != null && pdfPreviewFile != null) {
        AlertDialog(
            onDismissRequest = { pdfPreviewBitmap?.recycle(); pdfPreviewBitmap = null; pdfPreviewFile = null; pdfSaved = false },
            title = { Text("Pré-visualização do desenho técnico") },
            text = {
                Column(Modifier.fillMaxWidth()) {
                    Text("Confira a primeira página do documento. O PDF completo inclui o desenho, os circuitos e a lista de materiais.")
                    Spacer(Modifier.padding(4.dp))
                    Image(
                        bitmap = pdfPreviewBitmap!!.asImageBitmap(),
                        contentDescription = "Pré-visualização do PDF",
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pdfSaved) Text("PDF salvo na pasta Downloads.", color = MaterialTheme.colorScheme.primary)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val file = pdfPreviewFile ?: return@TextButton
                    ExportUtils.savePdfToDownloads(context, file)
                    pdfSaved = true
                }) { Text(if (pdfSaved) "Salvo" else "Baixar PDF") }
            },
            dismissButton = {
                TextButton(onClick = {
                    pdfPreviewFile?.let { ExportUtils.shareFile(context, it, "application/pdf", "Compartilhar desenho técnico") }
                }) { Text("Compartilhar") }
            }
        )
    }

    if (showQrDialog && qrBitmap != null) {
        AlertDialog(
            onDismissRequest = { vm.hideQr(); qrBitmap = null },
            title = { Text("QR do projeto") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Image(bitmap = qrBitmap!!.asImageBitmap(), contentDescription = "QR", modifier = Modifier.size(280.dp))
                    Text("Aponte a câmera para carregar este projeto", style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = { TextButton(onClick = { vm.hideQr(); qrBitmap = null }) { Text("Fechar") } }
        )
    }

    if (showSettingsSheet) {
        ModalBottomSheet(onDismissRequest = { vm.hideSettings() }) {
            CanvasSettingsSheet(
                theme = theme,
                onTheme = { vm.setTheme(it) },
                onGrid = { vm.toggleGrid() },
                showGrid = showGrid,
                voltage = voltage,
                supplyType = supplyType,
                onSupply = { volts, type -> vm.setSupply(volts, type) }
            )
        }
    }


    if (showLoadDataSheet && selected != null && selected!!.type == br.com.qquadros.domain.model.ElementType.LOAD) {
        ModalBottomSheet(onDismissRequest = { vm.showLoadDataSheet.value = false }) {
            LoadDataSheet(
                element = selected!!,
                onDismiss = { vm.showLoadDataSheet.value = false },
                onSave = { loadName, power, length, demand, cosPhi, phase, phases ->
                    vm.updateLoadData(loadName, power, length, demand, cosPhi, phase, phases)
                }
            )
        }
    }

    if (showCircuitResults && calculationReport != null) {
        ModalBottomSheet(onDismissRequest = { vm.showCircuitResults.value = false }) {
            CircuitResultsSheet(
                report = calculationReport!!,
                scene = vm.currentScene(),
                voltage = voltage,
                onDismiss = { vm.showCircuitResults.value = false },
                onApply = { criterion ->
                    vm.applyAdequacy(calculationReport!!, criterion)
                    vm.showCircuitResults.value = false
                }
            )
        }
    }

    if (showNotesSheet) {
        ModalBottomSheet(onDismissRequest = { vm.hideNotes() }) { NotesSheetContent(projectId = vm.projectIdValue, repository = vm.repositoryValue) }
    }

    if (showPhotosSheet) {
        ModalBottomSheet(onDismissRequest = { vm.hidePhotos() }) { PhotosSheetContent(projectId = vm.projectIdValue, repository = vm.repositoryValue) }
    }
}
