package br.com.qquadros.ui.designer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.qquadros.data.prefs.AppPreferences
import br.com.qquadros.data.repo.ProjectRepository
import br.com.qquadros.domain.calc.CalculationReport
import br.com.qquadros.domain.calc.ElectricalCalculator
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.CanvasTheme
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.ProjectLockState
import br.com.qquadros.domain.model.LoadKind
import br.com.qquadros.domain.model.SupplyType
import br.com.qquadros.ui.canvas.BoardCanvasView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BoardDesignerViewModel(
    private val repository: ProjectRepository,
    private val preferences: AppPreferences,
    private val projectId: String
) : ViewModel() {

    private var canvasView: BoardCanvasView? = null
    private var pendingDetachSave: kotlinx.coroutines.Job? = null

    val projectName = MutableStateFlow("")
    val isLocked = MutableStateFlow(false)
    val saved = MutableStateFlow(true)
    val selectedCount = MutableStateFlow(0)

    val wireMode = MutableStateFlow(false)
    val wireColor = MutableStateFlow("#2875C7")
    val wireSection = MutableStateFlow("2,5")
    val selectedWire = MutableStateFlow<br.com.qquadros.domain.model.BoardWire?>(null)
    val wirePathEditMode = MutableStateFlow(false)
    val pendingKind = MutableStateFlow<DeviceKind?>(null)
    val pendingElementType = MutableStateFlow<ElementType?>(null)
    val pendingLoadKind = MutableStateFlow(LoadKind.OTHER)
    val showLoadDataSheet = MutableStateFlow(false)
    val showCircuitResults = MutableStateFlow(false)
    val voltage = MutableStateFlow(220)
    val supplyType = MutableStateFlow(SupplyType.MONOPHASE)
    val showPalette = MutableStateFlow(false)
    val showProperties = MutableStateFlow(false)
    val selectedElement = MutableStateFlow<BoardElement?>(null)
    val multiSelect = MutableStateFlow(false)
    val showContacts = MutableStateFlow(false)
    val canvasTheme = MutableStateFlow(CanvasTheme.LIGHT)
    val showGrid = MutableStateFlow(true)
    val snapToGrid = MutableStateFlow(true)
    val snapToRail = MutableStateFlow(true)
    val showExportSheet = MutableStateFlow(false)
    val showSettingsSheet = MutableStateFlow(false)
    val showNotesSheet = MutableStateFlow(false)
    val showPhotosSheet = MutableStateFlow(false)
    val showQrDialog = MutableStateFlow(false)
    val showActionMenu = MutableStateFlow(false)

    /** Sinaliza que o JSON armazenado do projeto está corrompido (não pôde ser decodificado). */
    val sceneLoadError = MutableStateFlow(false)
    /** JSON bruto do projeto corrompido, preservado para recuperação manual. */
    private var corruptedSceneJson: String? = null

    private val _elementCount = MutableStateFlow(0)
    private val _wireCount = MutableStateFlow(0)
    val stats: StateFlow<Pair<Int, Int>> = combine(_elementCount, _wireCount) { a, b -> a to b }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0 to 0)

    init {
        loadProject()
        viewModelScope.launch {
            preferences.settings.collect { s ->
                wireColor.value = s.defaultWireColor
                wireSection.value = s.defaultWireSection
                showGrid.value = s.showGrid
                snapToGrid.value = s.snapToGrid
                snapToRail.value = s.snapToRail
                canvasView?.showGrid = s.showGrid
                canvasView?.snapToGrid = s.snapToGrid
                canvasView?.snapToRail = s.snapToRail
            }
        }
    }

    private fun decodeScene(raw: String): BoardScene? {
        val scene = br.com.qquadros.domain.model.SceneCodec.decodeOrNull(raw)
        if (scene == null) {
            sceneLoadError.value = true
            corruptedSceneJson = raw
        } else {
            sceneLoadError.value = false
            corruptedSceneJson = null
        }
        return scene
    }

    private fun loadProject() {
        viewModelScope.launch {
            val project = repository.getProject(projectId) ?: return@launch
            projectName.value = project.name
            isLocked.value = project.isLocked
            val scene = withContext(Dispatchers.Default) { decodeScene(project.sceneJson) } ?: return@launch
            canvasTheme.value = scene.theme
            voltage.value = scene.voltage
            supplyType.value = scene.supplyType
            canvasView?.loadElements(scene.elements, scene.wires, scene.voltage, scene.supplyType)
            updateStats()
        }
    }

    fun attachCanvas(view: BoardCanvasView) {
        canvasView = view
        view.onSceneChanged = { markDirty() }
        view.supplyVoltage = voltage.value
        view.supplyType = supplyType.value
        view.showGrid = showGrid.value
        view.snapToGrid = snapToGrid.value
        view.snapToRail = snapToRail.value
        view.onPendingConsumed = { element ->
            pendingKind.value = null
            pendingElementType.value = null
            selectedElement.value = element
            if (element.type == ElementType.LOAD) showLoadDataSheet.value = true
        }
        view.onWireLongPress = { wire ->
            val changingSelection = selectedWire.value?.id != wire.id
            selectedWire.value = wire.copy()
            wireColor.value = wire.color
            wireSection.value = wire.section
            if (changingSelection) wirePathEditMode.value = false
            view.selectedWireId = wire.id
        }
        view.onSelectionChanged = { list ->
            selectedElement.value = list.lastOrNull()
            selectedCount.value = list.size
            showProperties.value = false
        }
        viewModelScope.launch {
            pendingDetachSave?.join()
            val project = repository.getProject(projectId)
            project?.let {
                val scene = withContext(Dispatchers.Default) { decodeScene(it.sceneJson) }
                if (scene != null) {
                    voltage.value = scene.voltage
                    supplyType.value = scene.supplyType
                    view.loadElements(scene.elements, scene.wires, scene.voltage, scene.supplyType)
                    updateStats()
                }
            }
        }
    }

    fun detachCanvas() {
        val view = canvasView ?: return
        val scene = currentScene()
        view.onSceneChanged = null
        view.onPendingConsumed = null
        canvasView = null
        // Se a cena original estava corrompida e o canvas está vazio, não sobrescreve
        // o JSON original com uma cena vazia — preserva o conteúdo para recuperação.
        if (corruptedSceneJson != null && scene.elements.isEmpty() && scene.wires.isEmpty()) {
            sceneLoadError.value = true
            return
        }
        pendingDetachSave = viewModelScope.launch {
            repository.saveScene(projectId, scene)
            saved.value = true
        }
    }
    fun markDirty() { saved.value = false; updateStats(); scheduleAutoSave() }

    private var autoSaveJob: kotlinx.coroutines.Job? = null
    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch { delay(800); saveScene() }
    }

    fun saveScene() {
        val view = canvasView ?: return
        val scene = currentScene()
        // Proteção contra perda de dados: com a cena original corrompida e o canvas
        // vazio, bloqueia o auto-save para não gravar conteúdo vazio por cima do projeto.
        if (corruptedSceneJson != null && scene.elements.isEmpty() && scene.wires.isEmpty()) {
            saved.value = false
            sceneLoadError.value = true
            return
        }
        viewModelScope.launch { repository.saveScene(projectId, scene); saved.value = true }
    }

    fun currentScene(): BoardScene {
        val view = canvasView ?: return BoardScene()
        return BoardScene(elements = view.elements.toList(), wires = view.wires.toList(), theme = canvasTheme.value, showGrid = showGrid.value, voltage = view.supplyVoltage, supplyType = view.supplyType)
    }

    fun currentSceneJson(): String = br.com.qquadros.domain.model.SceneCodec.encode(currentScene())

    fun importSceneFromJson(json: String) {
        // Cena inválida não limpa o canvas atual.
        val scene = decodeScene(json) ?: return
        canvasView?.let { v -> v.loadElements(scene.elements, scene.wires, scene.voltage, scene.supplyType); canvasTheme.value = scene.theme; voltage.value = scene.voltage; supplyType.value = scene.supplyType; v.theme = scene.theme; markDirty() }
    }

    private fun updateStats() {
        _elementCount.value = canvasView?.elements?.size ?: 0
        _wireCount.value = canvasView?.wires?.size ?: 0
    }

    fun toggleWireMode() {
        wireMode.value = !wireMode.value
        pendingKind.value = null; pendingElementType.value = null
        canvasView?.wireMode = wireMode.value
        canvasView?.wireColor = wireColor.value
        canvasView?.wireSection = wireSection.value
    }
    fun setWireColor(color: String) { wireColor.value = color; canvasView?.wireColor = color }
    fun setWireSection(section: String) { wireSection.value = section; canvasView?.wireSection = section }
    fun updateSelectedWireColor(color: String) {
        val selected = selectedWire.value ?: return
        val view = canvasView ?: return
        val index = view.wires.indexOfFirst { it.id == selected.id }
        if (index >= 0) {
            view.beginEdit()
            val updated = view.wires[index].copy(color = color)
            view.wires[index] = updated
            selectedWire.value = updated
            view.invalidate()
            view.endEdit()
            markDirty()
        }
    }
    fun updateSelectedWireSection(section: String) {
        val selected = selectedWire.value ?: return
        val view = canvasView ?: return
        val index = view.wires.indexOfFirst { it.id == selected.id }
        if (index >= 0) {
            view.beginEdit()
            val updated = view.wires[index].copy(section = section)
            view.wires[index] = updated
            selectedWire.value = updated
            view.invalidate()
            view.endEdit()
            markDirty()
        }
    }
    fun reorganizeWiring() {
        val view = canvasView ?: return
        view.reorganizeWiring()
        selectedWire.value = null
        wirePathEditMode.value = false
        view.selectedWireId = null
        view.wirePathEditMode = false
        markDirty()
    }

    fun deleteSelectedWire() {
        val id = selectedWire.value?.id ?: return
        val view = canvasView ?: return
        view.beginEdit()
        view.wires.removeAll { it.id == id }
        selectedWire.value = null
        wirePathEditMode.value = false
        view.selectedWireId = null
        view.invalidate()
        view.endEdit()
        markDirty()
    }
    fun toggleWirePathEdit() { wirePathEditMode.value = !wirePathEditMode.value; canvasView?.wirePathEditMode = wirePathEditMode.value; canvasView?.selectedWireId = selectedWire.value?.id; canvasView?.invalidate() }
    fun clearSelectedWire() { selectedWire.value = null; wirePathEditMode.value = false; canvasView?.selectedWireId = null; canvasView?.wirePathEditMode = false; canvasView?.invalidate() }
    fun onPendingConsumed() {
        pendingKind.value = null
        pendingElementType.value = null
    }

    fun setPendingKind(kind: DeviceKind?) {
        pendingKind.value = kind
        pendingElementType.value = null
        canvasView?.pendingKind = kind
        canvasView?.pendingElementType = null
        wireMode.value = false
        canvasView?.wireMode = false
    }
    fun setPendingLoadKind(kind: LoadKind) {
        pendingLoadKind.value = kind
        setPendingElementType(ElementType.LOAD)
        canvasView?.pendingLoadKind = kind
    }

    fun setPendingElementType(type: ElementType?) {
        pendingElementType.value = type
        pendingKind.value = null
        canvasView?.pendingElementType = type
        canvasView?.pendingKind = null
    }
    fun toggleMultiSelect() { multiSelect.value = !multiSelect.value; canvasView?.multiSelect = multiSelect.value }
    fun toggleContacts() { showContacts.value = !showContacts.value; canvasView?.showContacts = showContacts.value }
    fun setTheme(theme: CanvasTheme) { canvasTheme.value = theme; canvasView?.theme = theme; markDirty() }
    fun toggleGrid() { showGrid.value = !showGrid.value; canvasView?.showGrid = showGrid.value }
    fun undo() {
        canvasView?.undo()
        canvasView?.let { voltage.value = it.supplyVoltage; supplyType.value = it.supplyType }
        updateStats()
    }
    fun redo() {
        canvasView?.redo()
        canvasView?.let { voltage.value = it.supplyVoltage; supplyType.value = it.supplyType }
        updateStats()
    }
    fun deleteSelected() { canvasView?.deleteSelected(); updateStats() }
    fun duplicateSelected() { canvasView?.duplicateSelected(); updateStats() }
    fun rotateSelected() { canvasView?.rotateSelected(); markDirty() }
    fun selectAll() { canvasView?.selectAll() }
    fun clearSelection() { canvasView?.clearSelection() }
    fun fitView() { canvasView?.fitView() }

    fun updateLoadData(name: String, powerW: Int?, lengthM: Double?, demand: Float, cosPhiValue: Float, phaseValue: br.com.qquadros.domain.model.LoadPhase, phases: Int) {
        updateSelectedElement { element ->
            element.loadName = name
            element.label = name
            element.loadPowerW = powerW
            element.cableLengthM = lengthM
            element.demandFactor = demand
            element.cosPhi = cosPhiValue
            element.phase = phaseValue
            element.loadPhases = if (phases >= 3) 3 else 1
            // Carga monofásica: fase + neutro (2 bornes).
            // Carga trifásica: L1 + L2 + L3 + neutro (4 bornes).
            element.poles = if (phases >= 3) 2 else 1
        }
        showLoadDataSheet.value = false
    }

    fun setSupply(volts: Int, type: SupplyType) {
        val view = canvasView ?: return
        view.beginEdit()
        voltage.value = volts.coerceIn(1, 1000)
        supplyType.value = type
        view.supplyVoltage = voltage.value
        view.supplyType = type
        view.invalidate()
        view.endEdit()
        markDirty()
    }

    fun applyAdequacy(report: CalculationReport, criterion: String = "BOTH") {
        val view = canvasView ?: return
        view.beginEdit()
        report.circuits.forEach { circuit ->
            val section = when (criterion) {
                "AMPACITY" -> circuit.ampacitySectionMm2
                "DROP" -> circuit.voltageDropSectionMm2 ?: circuit.ampacitySectionMm2
                else -> circuit.finalSectionMm2
            }
            val existingBreaker = circuit.protection.ratedCurrent.toDouble()
            val breakerOutsideRange = existingBreaker + 1e-6 < circuit.designCurrentA ||
                existingBreaker > circuit.ampacityIzA + 1e-6
            if (breakerOutsideRange) {
                ElectricalCalculator.suggestedBreaker(circuit.designCurrentA, section)
                    ?.let { circuit.protection.ratedCurrent = it }
            }

            // Quando a proteção diretamente ligada à carga é um DR, coordena
            // também o disjuntor imediatamente a montante. A corrente do DR é
            // apenas referência de capacidade: nunca elevamos o disjuntor acima
            // da ampacidade calculada do circuito.
            if (circuit.protection.category == br.com.qquadros.domain.model.DeviceCategory.RESIDUAL) {
                val queue = ArrayDeque<String>()
                val visited = mutableSetOf(circuit.protection.id)
                view.wires.forEach { wire ->
                    when {
                        wire.fromId == circuit.protection.id && wire.fromContactIndex % 2 == 0 ->
                            queue.add(wire.toId)
                        wire.toId == circuit.protection.id && wire.toContactIndex % 2 == 0 ->
                            queue.add(wire.fromId)
                    }
                }
                var upstreamBreaker: BoardElement? = null
                while (queue.isNotEmpty() && upstreamBreaker == null) {
                    val id = queue.removeFirst()
                    if (!visited.add(id)) continue
                    val element = view.elements.firstOrNull { it.id == id } ?: continue
                    if (element.type == ElementType.DEVICE &&
                        element.category == br.com.qquadros.domain.model.DeviceCategory.BREAKERS) {
                        upstreamBreaker = element
                        break
                    }
                    if (element.type == ElementType.DEVICE &&
                        element.category == br.com.qquadros.domain.model.DeviceCategory.RESIDUAL) continue
                    view.wires.filter { it.fromId == id || it.toId == id }.forEach { wire ->
                        val next = if (wire.fromId == id) wire.toId else wire.fromId
                        if (next !in visited) queue.add(next)
                    }
                }
                upstreamBreaker?.let { breaker ->
                    val coordinatedRating = circuit.protection.ratedCurrent
                    if (coordinatedRating > breaker.ratedCurrent &&
                        coordinatedRating <= circuit.ampacityIzA + 1e-6) {
                        breaker.ratedCurrent = coordinatedRating
                    }
                }
            }

            view.wires.filter { it.id in circuit.wireIds }.forEach { wire ->
                val existingSection = wire.section.replace(",", ".").toDoubleOrNull()
                if (existingSection == null || existingSection + 1e-6 < section) {
                    wire.section = section.toString().replace('.', ',')
                }
            }
        }
        view.invalidate()
        view.endEdit()
        markDirty()
    }

    fun updateSelectedElement(block: (BoardElement) -> Unit) {
        selectedElement.value?.let { el ->
            val view = canvasView ?: return
            view.beginEdit()
            val previousPoles = el.poles
            block(el)
            if (el.poles != previousPoles) {
                val validContacts = el.poles.coerceIn(1, 8) * 2
                view.wires.removeAll { wire ->
                    (wire.fromId == el.id && wire.fromContactIndex >= validContacts) ||
                        (wire.toId == el.id && wire.toContactIndex >= validContacts)
                }
            }
            view.invalidate()
            view.endEdit()
            markDirty()
        }
    }

    fun toggleSelectedLock() {
        val view = canvasView ?: return
        view.beginEdit()
        selectedElement.value?.let { el -> el.locked = !el.locked }
        view.invalidate()
        view.endEdit()
        markDirty()
    }

    fun lockAllElements() {
        val view = canvasView ?: return
        view.beginEdit()
        view.elements.forEach { it.locked = true }
        view.invalidate()
        view.endEdit()
        markDirty()
    }

    fun unlockAllElements() {
        val view = canvasView ?: return
        view.beginEdit()
        view.elements.forEach { it.locked = false }
        view.invalidate()
        view.endEdit()
        markDirty()
    }

    fun toggleProjectLock() {
        viewModelScope.launch {
            val newState = if (isLocked.value) ProjectLockState.UNLOCKED else ProjectLockState.LOCKED
            repository.setLockState(projectId, newState)
            isLocked.value = newState == ProjectLockState.LOCKED
        }
    }

    fun showExport() { showExportSheet.value = true }
    fun hideExport() { showExportSheet.value = false }
    fun showSettings() { showSettingsSheet.value = true }
    fun hideSettings() { showSettingsSheet.value = false }
    fun showNotes() { showNotesSheet.value = true }
    fun hideNotes() { showNotesSheet.value = false }
    fun showPhotos() { showPhotosSheet.value = true }
    fun hidePhotos() { showPhotosSheet.value = false }
    fun showQr() { showQrDialog.value = true }
    fun hideQr() { showQrDialog.value = false }
    fun showPalette() { showPalette.value = true }
    fun hidePalette() { showPalette.value = false }
    fun toggleActionMenu() { showActionMenu.value = !showActionMenu.value }
    fun hideActionMenu() { showActionMenu.value = false }

    val projectIdValue: String get() = projectId
    val repositoryValue: ProjectRepository get() = repository
}
