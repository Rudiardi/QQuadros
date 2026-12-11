package br.com.qquadros.ui.canvas

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardWire
import br.com.qquadros.domain.model.CanvasTheme
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.LabelStyle
import br.com.qquadros.domain.model.LoadKind
import br.com.qquadros.domain.model.SupplyType
import br.com.qquadros.domain.model.TripCurve
import br.com.qquadros.domain.model.WireBendStyle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext

class BoardCanvasView(context: Context) : View(context) {

    val elements = mutableListOf<BoardElement>()
    val wires = mutableListOf<BoardWire>()

    var pendingKind: DeviceKind? = null
        set(value) { field = value; invalidate() }
    var pendingElementType: ElementType? = null
        set(value) { field = value; invalidate() }
    var pendingLoadKind: LoadKind = LoadKind.OTHER
    var wireMode = false
        set(value) {
            if (field == value) return
            field = value
            wireStart = null
            wireStartContactIndex = 0
            selectedIds.clear()
            invalidate()
        }
    var showGrid = true
        set(value) { field = value; invalidate() }
    var snapToGrid = true
    var snapToRail = true
    var supplyVoltage: Int = 220
    var supplyType: SupplyType = SupplyType.MONOPHASE
    var theme: CanvasTheme = CanvasTheme.LIGHT
        set(value) { field = value; invalidate() }
    var customBgColor: Int = Color.WHITE
        set(value) { field = value; invalidate() }
    var wireColor: String = "#2875C7"
    var wireSection: String = "2,5"
    var multiSelect = false
    var showContacts = false
        set(value) { field = value; invalidate() }

    var onSceneChanged: (() -> Unit)? = null
    var onPendingConsumed: ((BoardElement) -> Unit)? = null
    var onSelectionChanged: ((List<BoardElement>) -> Unit)? = null
    var onWireLongPress: ((BoardWire) -> Unit)? = null
    var selectedWireId: String? = null
    var wirePathEditMode: Boolean = false
    private var wireDownId: String? = null
    private var wireLongPressHandled = false
    private var wireLongPressRunnable: Runnable? = null

    val selectedIds = mutableSetOf<String>()
    private var moving: BoardElement? = null
    private var movingGroup: List<BoardElement> = emptyList()
    private var dragStarted = false
    private var downElement: BoardElement? = null
    private var longPressRunnable: Runnable? = null
    private var mobileElementId: String? = null
    private var snapRailId: String? = null
    private var mobileCheckPressed = false
    private var touchMoved = false
    private val touchSlop = 6f
    private val mobileOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 2.5f; color = 0xFF1682D4.toInt()
    }
    private val mobileBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL; color = 0xFF1682D4.toInt()
    }
    private val mobileCheckPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 2.8f; strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND; color = Color.WHITE
    }
    private val snapRailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3f; color = 0xAA1682D4.toInt()
    }
    private var lastX = 0f
    private var lastY = 0f
    private var scale = 1f
    private var fitPending = true
    private var offsetX = 0f
    private var offsetY = 0f
    private var pinch = false
    private var wireStart: String? = null
    private var wireStartContactIndex: Int = 0
    private var wirePreviewEndX = 0f
    private var wirePreviewEndY = 0f
    private var marqueeStart: Pair<Float, Float>? = null
    private var marqueeEnd: Pair<Float, Float>? = null
    private var panning = false
    private var lastScreenX = 0f
    private var lastScreenY = 0f

    private val history = ArrayDeque<String>()
    private val redoStack = ArrayDeque<String>()
    private var editSnapshot: String? = null
    private var dirtySinceSnapshot = true
    private val sceneRestoreScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var sceneRestoreJob: Job? = null
    private var isRestoringHistory = false
    private var lastScaleFocusX = 0f
    private var lastScaleFocusY = 0f
    // Rotas são publicadas como snapshot; onDraw nunca executa A*.
    @Volatile private var sceneRouteVersion = 0L
    @Volatile private var routesSnapshot: Map<String, WireRoute> = emptyMap()
    private val dirtyWireIds = mutableSetOf<String>()
    private var routeDispatcher: CoroutineDispatcher? = null
    private var routeScope: CoroutineScope? = null
    private var routeJob: Job? = null
    @Volatile private var routeNeedsRecalculation = false
    // Rotas de pré-visualização existem apenas durante o gesto; nunca entram na cena/Undo.
    @Volatile private var dragPreviewRoutes: Map<String, WireRoute> = emptyMap()
    @Volatile private var dragPreviewWireIds: Set<String> = emptySet()
    private var dragPreviewJob: Job? = null
    @Volatile private var dragPreviewVersion = 0L
    private var lastDragPreviewX = Float.NaN
    private var lastDragPreviewY = Float.NaN

    private fun ensureRouteExecutor() {
        if (routeScope?.coroutineContext?.get(Job)?.isActive == true) return
        routeDispatcher = Dispatchers.Default
        routeScope = CoroutineScope(SupervisorJob() + routeDispatcher!!)
    }

    private fun requestRouteRecalculation(full: Boolean) {
        val elementSnapshot = elements.map { it.copy() }
        val wireSnapshot = wires.map { it.copy() }
        val dirtyIds = if (full) emptySet() else dirtyWireIds.toSet()
        if (!full && dirtyIds.isEmpty()) return
        if (full) dirtyWireIds.clear() else dirtyWireIds.removeAll(dirtyIds)

        val baseRoutes = routesSnapshot
        val generation = sceneRouteVersion
        routeNeedsRecalculation = true
        routeJob?.cancel()
        dragPreviewJob?.cancel()
        dragPreviewRoutes = emptyMap()
        dragPreviewWireIds = emptySet()

        if (wireSnapshot.isEmpty()) {
            routesSnapshot = emptyMap()
            routeNeedsRecalculation = false
            postInvalidateOnAnimation()
            return
        }

        ensureRouteExecutor()
        val scope = routeScope ?: return
        routeJob = scope.launch {
            val workerContext = coroutineContext
            val byId = elementSnapshot.associateBy { it.id }
            val recalculated = calculateWireRoutes(
                byId = byId,
                onlyWireIds = if (full) null else dirtyIds,
                sourceElements = elementSnapshot,
                sourceWires = wireSnapshot,
                baseRoutes = baseRoutes,
                checkCancelled = { workerContext.ensureActive() }
            )
            if (!isActive) return@launch
            val published = if (full) recalculated else mergeDirtyEntries(
                existing = baseRoutes,
                recalculated = recalculated,
                dirtyIds = dirtyIds,
                validIds = wireSnapshot.mapTo(mutableSetOf()) { it.id }
            )
            if (generation != sceneRouteVersion) return@launch
            routesSnapshot = published
            routeNeedsRecalculation = false
            postInvalidateOnAnimation()
        }
    }

    fun invalidateWireRouteCache() {
        sceneRouteVersion++
        dirtyWireIds.clear()
        dirtySinceSnapshot = true
        requestRouteRecalculation(full = true)
    }

    /** Invalida somente os cabos ligados aos elementos que mudaram de posição. */
    fun invalidateWireRoutesFor(elementIds: Set<String>) {
        val affectedWireIds = wireIdsConnectedTo(wires, elementIds)
        if (affectedWireIds.isEmpty()) return
        dirtyWireIds.addAll(affectedWireIds)
        dirtySinceSnapshot = true
        sceneRouteVersion++
        requestRouteRecalculation(full = false)
    }

    /** Calcula em background uma rota provisória para os cabos que podem colidir com o grupo arrastado. */
    private fun requestDragPreview(force: Boolean = false) {
        val primary = moving ?: return
        if (!dragStarted || movingGroup.isEmpty() || wires.isEmpty()) return
        if (!force && !lastDragPreviewX.isNaN() &&
            kotlin.math.hypot((primary.x - lastDragPreviewX).toDouble(), (primary.y - lastDragPreviewY).toDouble()) < 12.0
        ) return
        lastDragPreviewX = primary.x
        lastDragPreviewY = primary.y

        val movedIds = movingGroup.mapTo(mutableSetOf()) { it.id }
        val currentRoutes = routesSnapshot
        val affected = wires.asSequence().filter { wire ->
            wire.fromId in movedIds || wire.toId in movedIds ||
                currentRoutes[wire.id]?.points?.zipWithNext()?.any { (a, b) ->
                    val segment = RectF(
                        min(a.x, b.x) - 18f, min(a.y, b.y) - 18f,
                        max(a.x, b.x) + 18f, max(a.y, b.y) + 18f
                    )
                    movingGroup.any { element ->
                        val obstacle = bounds(element)
                        segment.left < obstacle.right &&
                            segment.right > obstacle.left &&
                            segment.top < obstacle.bottom &&
                            segment.bottom > obstacle.top
                    }
                } == true
        }.mapTo(linkedSetOf()) { it.id }
        if (affected.isEmpty()) return

        val version = ++dragPreviewVersion
        dragPreviewWireIds = affected
        dragPreviewRoutes = emptyMap()
        val elementSnapshot = elements.map { it.copy() }
        val wireSnapshot = wires.map { it.copy() }
        val baseRoutes = currentRoutes
        dragPreviewJob?.cancel()
        ensureRouteExecutor()
        val scope = routeScope ?: return
        dragPreviewJob = scope.launch {
            val workerContext = coroutineContext
            val byId = elementSnapshot.associateBy { it.id }
            val calculated = calculateWireRoutes(
                byId = byId,
                onlyWireIds = affected,
                sourceElements = elementSnapshot,
                sourceWires = wireSnapshot,
                baseRoutes = baseRoutes,
                checkCancelled = { workerContext.ensureActive() }
            )
            if (!isActive || version != dragPreviewVersion) return@launch
            dragPreviewRoutes = calculated.filterKeys { it in affected }
            postInvalidateOnAnimation()
        }
    }

    /** Descarta a prévia sem tocar nas ligações; a rota definitiva é recalculada ao confirmar. */
    private fun clearDragPreview() {
        dragPreviewVersion++
        dragPreviewJob?.cancel()
        dragPreviewJob = null
        dragPreviewRoutes = emptyMap()
        dragPreviewWireIds = emptySet()
        lastDragPreviewX = Float.NaN
        lastDragPreviewY = Float.NaN
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (routeNeedsRecalculation) requestRouteRecalculation(full = true)
    }

    override fun onDetachedFromWindow() {
        if (routeJob?.isActive == true) routeNeedsRecalculation = true
        clearDragPreview()
        routeJob?.cancel()
        routeJob = null
        routeScope?.cancel()
        routeScope = null
        routeDispatcher = null
        super.onDetachedFromWindow()
    }

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
            lastScaleFocusX = detector.focusX
            lastScaleFocusY = detector.focusY
            return true
        }

        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val focusX = detector.focusX
            val focusY = detector.focusY
            val factor = detector.scaleFactor
            // Acompanha a translação dos dois dedos e mantém o ponto focal sob o centro da pinça.
            offsetX += focusX - lastScaleFocusX
            offsetY += focusY - lastScaleFocusY
            offsetX = focusX - (focusX - offsetX) * factor
            offsetY = focusY - (focusY - offsetY) * factor
            scale = (scale * factor).coerceIn(0.25f, 5f)
            lastScaleFocusX = focusX
            lastScaleFocusY = focusY
            invalidate()
            return true
        }
    })

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 1f }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.4f }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; isFakeBoldText = true }
    private val railPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 8f; style = Paint.Style.STROKE }
    private val wirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 5f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    // Mantém a ligação salva visível enquanto o roteador em background trabalha.
    private val pendingWirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
    }
    private val dragOriginalWirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val dragPreviewWirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        color = 0xFF29B6F6.toInt()
    }
    private val selectedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f }
    private val contactPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val contactStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = Color.WHITE }
    private val terminalLabelBackground = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val terminalLabelText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 8f
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD)
    }
    private val marqueePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = 0xFF1682D4.toInt() }
    private val marqueeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0x221682D4 }
    private val alignmentGuidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f
        color = 0xFFE34B87.toInt()
        pathEffect = android.graphics.DashPathEffect(floatArrayOf(7f, 5f), 0f)
    }
    private val previewWirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 4f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = 0x882875C7.toInt() }
    private val behindWirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 5f; strokeCap = Paint.Cap.ROUND
        color = 0x88787586.toInt(); pathEffect = android.graphics.DashPathEffect(floatArrayOf(9f, 7f), 0f)
    }
    private val contactGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3f; color = 0xFF27A7FF.toInt()
    }
    private val contactPulsePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL; color = 0x3327A7FF
    }
    private val ferrulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFFFFD21F.toInt() }
    private val ferruleEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.4f; color = 0xFF9A6A00.toInt() }
    private val ferruleBandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFFB47A00.toInt() }
    private val ferruleCablePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val wireHandleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.2f; color = 0xFF8D6500.toInt() }
    private val wireHandlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFFFFC107.toInt() }

    /** Agrupa alterações de uma sessão de edição em uma única entrada de desfazer. */
    fun beginEdit() {
        if (editSnapshot == null) editSnapshot = snapshot()
    }

    fun endEdit() {
        val before = editSnapshot ?: return
        editSnapshot = null
        if (before != snapshot()) {
            history.addLast(before)
            while (history.size > 80) history.removeFirst()
            redoStack.clear()
            changed()
        }
    }

    fun undo() {
        if (isRestoringHistory || history.isEmpty()) return
        redoStack.addLast(snapshot())
        restore(history.removeLast())
    }

    fun redo() {
        if (isRestoringHistory || redoStack.isEmpty()) return
        history.addLast(snapshot())
        restore(redoStack.removeLast())
    }

    /** Recalcula toda a fiação em uma única operação de Undo, descartando waypoints manuais. */
    fun reorganizeWiring() {
        if (wires.isEmpty()) return
        beginEdit()
        wires.forEach { wire -> wire.bendX = null; wire.bendY = null }
        // endEdit propaga uma única invalidação global; o roteamento ocorre no worker.
        endEdit()
    }

    fun deleteSelected() {
        if (selectedIds.isEmpty()) return
        val deletableIds = elements.filter { it.id in selectedIds && !it.locked }.map { it.id }.toSet()
        if (deletableIds.isEmpty()) return
        pushHistory()
        elements.removeAll { it.id in deletableIds }
        wires.removeAll { w -> w.fromId in deletableIds || w.toId in deletableIds }
        selectedIds.removeAll(deletableIds)
        onSelectionChanged?.invoke(selectedElements())
        changed()
    }

    fun duplicateSelected() {
        if (selectedIds.isEmpty()) return
        val originals = elements.filter { it.id in selectedIds && !it.locked }
        if (originals.isEmpty()) return
        pushHistory()
        val copies = originals.map {
            it.copy(id = java.util.UUID.randomUUID().toString(), x = it.x + MODULE_PX, y = it.y + MODULE_PX)
        }
        elements.addAll(copies)
        selectedIds.clear()
        selectedIds.addAll(copies.map { it.id })
        changed()
    }

    fun rotateSelected(angle: Float = 90f) {
        val movable = elements.filter { it.id in selectedIds && !it.locked }
        if (movable.isEmpty()) return
        pushHistory()
        movable.forEach { it.rotation = (it.rotation + angle) % 360f }
        changed()
    }

    fun selectAll() {
        selectedIds.clear()
        selectedIds.addAll(elements.map { it.id })
        onSelectionChanged?.invoke(elements)
        invalidate()
    }

    fun clearSelection() {
        selectedIds.clear()
        onSelectionChanged?.invoke(emptyList())
        invalidate()
    }

    fun selectedElements(): List<BoardElement> = elements.filter { it.id in selectedIds }

    /** Enquadra o conteúdo inteiro e o centraliza na área visível do canvas. */
    fun fitView() {
        fitPending = true
        applyFitView()
    }

    private fun applyFitView() {
        if (width <= 0 || height <= 0) {
            fitPending = true
            return
        }
        fitPending = false
        if (elements.isEmpty()) {
            scale = 1f
            offsetX = width / 2f
            offsetY = height / 2f
            invalidate()
            return
        }

        val content = RectF(bounds(elements.first()))
        elements.drop(1).forEach { content.union(bounds(it)) }
        val horizontalPadding = min(72f, width * .12f).coerceAtLeast(24f)
        val verticalPadding = min(96f, height * .14f).coerceAtLeast(24f)
        val availableWidth = (width - horizontalPadding * 2f).coerceAtLeast(1f)
        val availableHeight = (height - verticalPadding * 2f).coerceAtLeast(1f)
        val contentWidth = content.width().coerceAtLeast(1f)
        val contentHeight = content.height().coerceAtLeast(1f)
        scale = min(availableWidth / contentWidth, availableHeight / contentHeight).coerceIn(.25f, 2.5f)
        offsetX = (width - contentWidth * scale) / 2f - content.left * scale
        offsetY = (height - contentHeight * scale) / 2f - content.top * scale
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (fitPending) applyFitView()
    }

    fun loadElements(items: List<BoardElement>, wireList: List<BoardWire>, voltage: Int = supplyVoltage, supply: SupplyType = supplyType) {
        elements.clear(); elements.addAll(items.map { it.copy() })
        wires.clear(); wires.addAll(wireList.map { it.copy() })
        invalidateWireRouteCache()
        supplyVoltage = voltage
        supplyType = supply
        history.clear(); redoStack.clear()
        // A cena recém-carregada ainda precisa ser capturada antes da primeira edição.
        dirtySinceSnapshot = true
        fitView()
    }

    private fun snapshot(): String = br.com.qquadros.domain.model.SceneCodec.encode(
        br.com.qquadros.domain.model.BoardScene(elements = elements, wires = wires, theme = theme, showGrid = showGrid, voltage = supplyVoltage, supplyType = supplyType)
    )
    private fun pushHistory() {
        if (dirtySinceSnapshot) {
            history.addLast(snapshot())
            while (history.size > 80) history.removeFirst()
        }
        dirtySinceSnapshot = false
        redoStack.clear()
    }

    /** Decodifica o histórico em background e aplica a cena na thread da View. */
    private fun restore(raw: String) {
        isRestoringHistory = true
        sceneRestoreJob = sceneRestoreScope.launch {
            val scene = br.com.qquadros.domain.model.SceneCodec.decode(raw)
            post {
                elements.clear(); elements.addAll(scene.elements)
                wires.clear(); wires.addAll(scene.wires)
                supplyVoltage = scene.voltage
                supplyType = scene.supplyType
                dirtySinceSnapshot = true
                isRestoringHistory = false
                invalidateWireRouteCache()
                invalidate()
                onSceneChanged?.invoke()
            }
        }
    }

    private fun changed() {
        dirtySinceSnapshot = true
        invalidateWireRouteCache()
        invalidate()
        onSceneChanged?.invoke()
    }

    private fun wx(x: Float) = (x - offsetX) / scale
    private fun wy(y: Float) = (y - offsetY) / scale
    private fun isRailElement(e: BoardElement): Boolean = e.type == ElementType.RAIL || e.kind == DeviceKind.RAIL

    private fun isCombBusbar(e: BoardElement): Boolean =
        e.type == ElementType.DEVICE && e.category == DeviceCategory.BUSBARS &&
            e.kind?.name?.startsWith("BUSBAR_COMB") == true

    // Somente os novos modelos de seis vias usam a face única; polos > 6
    // identifica cenas antigas e mantém seus 16 pontos de conexão originais.
    private fun isNodeBusbar(e: BoardElement): Boolean =
        e.type == ElementType.DEVICE && e.poles <= 6 &&
            (e.kind == DeviceKind.BUSBAR_NEUTRAL || e.kind == DeviceKind.BUSBAR_GROUND)

    private fun rawBounds(e: BoardElement): RectF {
        val h = when {
            isNodeBusbar(e) -> NODE_BUSBAR_HEIGHT_PX
            isCombBusbar(e) -> COMB_BUSBAR_HEIGHT_PX
            e.type == ElementType.DEVICE || e.type == ElementType.LOAD -> DEVICE_HEIGHT_PX
            e.type == ElementType.SOURCE -> SOURCE_HEIGHT_PX
            else -> NON_DEVICE_HEIGHT_PX
        }
        return RectF(e.x, e.y, e.x + max(1, e.modules) * MODULE_PX, e.y + h)
    }

    private fun bounds(e: BoardElement): RectF {
        val base = rawBounds(e)
        val radians = Math.toRadians((e.rotation % 180f).toDouble())
        val w = (base.width() * kotlin.math.abs(kotlin.math.cos(radians)) + base.height() * kotlin.math.abs(kotlin.math.sin(radians))).toFloat()
        val h = (base.width() * kotlin.math.abs(kotlin.math.sin(radians)) + base.height() * kotlin.math.abs(kotlin.math.cos(radians))).toFloat()
        return RectF(base.centerX() - w / 2f, base.centerY() - h / 2f, base.centerX() + w / 2f, base.centerY() + h / 2f)
    }

    private fun bgColor(): Int = when (theme) {
        CanvasTheme.LIGHT -> Color.WHITE
        CanvasTheme.DARK -> 0xFF172333.toInt()
        CanvasTheme.BLUEPRINT -> 0xFF0D2740.toInt()
        CanvasTheme.CUSTOM -> customBgColor
    }

    private fun gridColor(): Int = when (theme) {
        CanvasTheme.LIGHT -> 0xFFE2E7EF.toInt()
        CanvasTheme.DARK -> 0xFF334458.toInt()
        CanvasTheme.BLUEPRINT -> 0xFF1B3D5C.toInt()
        CanvasTheme.CUSTOM -> 0x33888888
    }

    private fun textColor(): Int = when (theme) {
        CanvasTheme.LIGHT -> 0xFF182A40.toInt()
        else -> Color.WHITE
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        c.drawColor(bgColor())
        c.save()
        c.translate(offsetX, offsetY)
        c.scale(scale, scale)
        if (showGrid) {
            gridPaint.color = gridColor()
            // Calcula os primeiros pontos com floor (e não truncamento para zero):
            // isso mantém a grade contínua também quando o canvas é deslocado para
            // coordenadas negativas ou ampliado/reduzido.
            val step = GRID_STEP_PX
            val visibleLeft = -offsetX / scale
            val visibleTop = -offsetY / scale
            val visibleRight = (width - offsetX) / scale
            val visibleBottom = (height - offsetY) / scale
            val startX = kotlin.math.floor(visibleLeft / step).toInt() * step
            val startY = kotlin.math.floor(visibleTop / step).toInt() * step
            var x = startX
            while (x <= visibleRight + step) {
                val major = abs(x - (x / MODULE_PX).roundToInt() * MODULE_PX) < .1f
                gridPaint.color = if (major) gridColor() else (gridColor() and 0x00FFFFFF) or 0x33000000
                gridPaint.strokeWidth = if (major) 1.15f else .65f
                c.drawLine(x.toFloat(), visibleTop, x.toFloat(), visibleBottom, gridPaint)
                x += step
            }
            var y = startY
            while (y <= visibleBottom + step) {
                val major = abs(y - (y / MODULE_PX).roundToInt() * MODULE_PX) < .1f
                gridPaint.color = if (major) gridColor() else (gridColor() and 0x00FFFFFF) or 0x33000000
                gridPaint.strokeWidth = if (major) 1.15f else .65f
                c.drawLine(visibleLeft, y.toFloat(), visibleRight, y.toFloat(), gridPaint)
                y += step
            }
        }
        val byId = elements.associateBy { it.id }
        // Camada 0: trilhos DIN. Eles ficam sempre atrás de todo o restante.
        elements.filter(::isRailElement).forEach { drawElement(c, it) }
        snapRailId?.let { railId ->
            elements.firstOrNull { it.id == railId && isRailElement(it) }?.let { rail ->
                val railRect = RectF(rawBounds(rail)).apply { inset(-5f, -5f) }
                c.drawRoundRect(railRect, 8f, 8f, snapRailPaint)
            }
        }
        val routedWires = routesSnapshot
        // Camada 2: componentes, barramentos, etiquetas e demais elementos.
        elements.filter { !isRailElement(it) }.forEach { e -> drawElement(c, e) }
        // Camada 3: condutores por cima dos componentes. O roteador evita as carcaças;
        // colisões inevitáveis são identificadas e desenhadas translúcidas/tracejadas.
        wires.forEach { w ->
            wirePaint.color = runCatching { Color.parseColor(w.color) }.getOrDefault(0xFF2875C7.toInt())
            wirePaint.strokeWidth = wireStrokeWidth(w.section)
            val route = routedWires[w.id]
            val previewRoute = dragPreviewRoutes[w.id]
            if (w.id in dragPreviewWireIds) {
                // O caminho confirmado continua como referência discreta até soltar o componente.
                route?.let {
                    dragOriginalWirePaint.color = (wirePaint.color and 0x00FFFFFF) or (72 shl 24)
                    dragOriginalWirePaint.strokeWidth = wirePaint.strokeWidth
                    drawWireRoute(c, it, dragOriginalWirePaint)
                }
                if (previewRoute != null) {
                    dragPreviewWirePaint.strokeWidth = wirePaint.strokeWidth + 1.2f
                    drawWireRoute(c, previewRoute, dragPreviewWirePaint)
                } else if (route == null) {
                    // Sem solução provisória ainda: a ligação permanece visível, sem sumir.
                    pendingWirePaint.color = 0x99FF9800.toInt()
                    pendingWirePaint.strokeWidth = wirePaint.strokeWidth
                    val from = byId[w.fromId]
                    val to = byId[w.toId]
                    if (from != null && to != null) {
                        val a = terminalPoint(from, w.fromContactIndex)
                        val b = terminalPoint(to, w.toContactIndex)
                        drawWireRoute(c, WireRoute(listOf(
                            android.graphics.PointF(a.first, a.second),
                            android.graphics.PointF(b.first, b.second)
                        )), pendingWirePaint)
                    }
                }
            } else if (route != null) {
                drawWireRoute(c, route, wirePaint)
            } else {
                // Não esconder uma ligação salva só porque a rota A* ainda está sendo calculada.
                // O caminho provisório é tracejado e será substituído pela rota final.
                val from = byId[w.fromId] ?: return@forEach
                val to = byId[w.toId] ?: return@forEach
                val start = terminalPoint(from, w.fromContactIndex)
                val startExit = terminalExitPoint(from, w.fromContactIndex)
                val endExit = terminalExitPoint(to, w.toContactIndex)
                val end = terminalPoint(to, w.toContactIndex)
                val points = if (w.bendX != null && w.bendY != null) {
                    listOf(
                        android.graphics.PointF(start.first, start.second),
                        android.graphics.PointF(startExit.first, startExit.second),
                        android.graphics.PointF(w.bendX!!, startExit.second),
                        android.graphics.PointF(w.bendX!!, w.bendY!!),
                        android.graphics.PointF(endExit.first, w.bendY!!),
                        android.graphics.PointF(endExit.first, endExit.second),
                        android.graphics.PointF(end.first, end.second)
                    )
                } else {
                    val channelX = (startExit.first + endExit.first) / 2f
                    listOf(
                        android.graphics.PointF(start.first, start.second),
                        android.graphics.PointF(startExit.first, startExit.second),
                        android.graphics.PointF(channelX, startExit.second),
                        android.graphics.PointF(channelX, endExit.second),
                        android.graphics.PointF(endExit.first, endExit.second),
                        android.graphics.PointF(end.first, end.second)
                    )
                }
                pendingWirePaint.color = (wirePaint.color and 0x00FFFFFF) or (190 shl 24)
                pendingWirePaint.strokeWidth = wirePaint.strokeWidth
                drawWireRoute(c, WireRoute(points), pendingWirePaint)
            }
        }
        if (showContacts || wireMode) elements.filter { !isRailElement(it) }.forEach { e -> drawContacts(c, e) }
        wires.forEach { wire ->
            val from = byId[wire.fromId]; val to = byId[wire.toId]
            if (from != null && to != null) {
                val a = terminalPoint(from, wire.fromContactIndex); val b = terminalPoint(to, wire.toContactIndex)
                val aExit = terminalExitPoint(from, wire.fromContactIndex)
                val bExit = terminalExitPoint(to, wire.toContactIndex)
                val cableColor = runCatching { Color.parseColor(wire.color) }.getOrDefault(0xFF2875C7.toInt())
                val cableWidth = wireStrokeWidth(wire.section)
                drawCableFerrule(c, a, aExit, cableColor, cableWidth)
                drawCableFerrule(c, b, bExit, cableColor, cableWidth)
                if (wire.id == selectedWireId && wirePathEditMode) {
                    val route = routedWires[wire.id]
                    val handle = if (wire.bendX != null && wire.bendY != null) {
                        android.graphics.PointF(wire.bendX!!, wire.bendY!!)
                    } else {
                        route?.points?.getOrNull((route.points.size / 2).coerceAtMost(route.points.lastIndex))
                            ?: android.graphics.PointF((a.first + b.first) / 2f, (a.second + b.second) / 2f)
                    }
                    c.drawCircle(handle.x, handle.y, 13f, wireHandleStrokePaint)
                    c.drawCircle(handle.x, handle.y, 9f, wireHandlePaint)
                }
            }
        }
        if (wireMode && wireStart != null) {
            val start = byId[wireStart]
            if (start != null) {
                val origin = terminalPoint(start, wireStartContactIndex)
                val exit = terminalExitPoint(start, wireStartContactIndex)
                // Preview ortogonal leve: não executa A* nem monta obstáculos por frame.
                // O roteamento completo continua sendo feito ao confirmar o cabo.
                val channelY = (exit.second + wirePreviewEndY) / 2f
                val preview = WireRoute(
                    listOf(
                        android.graphics.PointF(origin.first, origin.second),
                        android.graphics.PointF(exit.first, exit.second),
                        android.graphics.PointF(exit.first, channelY),
                        android.graphics.PointF(wirePreviewEndX, channelY),
                        android.graphics.PointF(wirePreviewEndX, wirePreviewEndY)
                    )
                )
                previewWirePaint.strokeWidth = wireStrokeWidth(wireSection)
                drawWireRoute(c, preview, previewWirePaint)
            }
        }
        if (dragStarted && moving != null) drawAlignmentGuides(c, moving!!)
        marqueeStart?.let { start ->
            marqueeEnd?.let { end ->
                val left = min(start.first, end.first); val top = min(start.second, end.second)
                val right = max(start.first, end.first); val bottom = max(start.second, end.second)
                c.drawRect(left, top, right, bottom, marqueeFillPaint)
                c.drawRect(left, top, right, bottom, marqueePaint)
            }
        }
        c.restore()
    }

    /**
     * Guias inteligentes inspiradas nas Smart Guides do PowerPoint:
     * alinham bordas e centros horizontal/verticalmente enquanto o item é movido.
     */
    private fun drawAlignmentGuides(canvas: Canvas, movingElement: BoardElement) {
        val movingBounds = bounds(movingElement)
        val others = elements.asSequence()
            .filter { it.id != movingElement.id && !isRailElement(it) }
            .map(::bounds)
            .toList()
        if (others.isEmpty()) return
        val tolerance = 9f / scale.coerceAtLeast(.25f)
        val xTargets = listOf(movingBounds.left, movingBounds.centerX(), movingBounds.right)
        val yTargets = listOf(movingBounds.top, movingBounds.centerY(), movingBounds.bottom)
        val xMatches = mutableListOf<Float>()
        val yMatches = mutableListOf<Float>()
        others.forEach { other ->
            listOf(other.left, other.centerX(), other.right).forEach { target ->
                xTargets.forEach { candidate -> if (abs(candidate - target) <= tolerance) xMatches += (candidate + target) / 2f }
            }
            listOf(other.top, other.centerY(), other.bottom).forEach { target ->
                yTargets.forEach { candidate -> if (abs(candidate - target) <= tolerance) yMatches += (candidate + target) / 2f }
            }
        }
        val left = -offsetX / scale
        val top = -offsetY / scale
        val right = (width - offsetX) / scale
        val bottom = (height - offsetY) / scale
        xMatches.distinctBy { (it * 2f).roundToInt() }.take(4).forEach { x ->
            canvas.drawLine(x, top, x, bottom, alignmentGuidePaint)
        }
        yMatches.distinctBy { (it * 2f).roundToInt() }.take(4).forEach { y ->
            canvas.drawLine(left, y, right, y, alignmentGuidePaint)
        }
    }

    private fun drawElement(c: Canvas, e: BoardElement) {
        val r = rawBounds(e)
        c.save()
        val isMobile = e.id == mobileElementId
        if (isMobile) {
            val jiggle = if (dragStarted) 0f else sin(System.currentTimeMillis() / 75.0).toFloat() * 1.15f
            c.rotate(e.rotation + jiggle, r.centerX(), r.centerY())
            c.scale(1.035f, 1.035f, r.centerX(), r.centerY())
        } else {
            c.rotate(e.rotation, r.centerX(), r.centerY())
        }
        DeviceVectorRenderer.draw(c, e, r, theme, textColor())
        if (e.id in selectedIds || isMobile) {
            selectedPaint.color = if (isMobile) 0xFF1682D4.toInt() else 0xFF1682D4.toInt()
            selectedPaint.strokeWidth = if (isMobile) 3.5f else 4f
            val rr = RectF(r).apply { inset(if (isMobile) -7f else -5f, if (isMobile) -7f else -5f) }
            c.drawRoundRect(rr, 8f, 8f, if (isMobile) mobileOutlinePaint else selectedPaint)
        }
        if (isMobile) {
            val bx = r.right - 3f
            val by = r.top + 3f
            c.drawCircle(bx, by, 13f, mobileBadgePaint)
            val check = Path().apply {
                moveTo(bx - 5f, by); lineTo(bx - 1.5f, by + 4f); lineTo(bx + 6f, by - 4.5f)
            }
            c.drawPath(check, mobileCheckPaint)
            if (!dragStarted) postInvalidateOnAnimation()
        }
        if (e.locked) {
            contactPaint.color = 0xFFD32F2F.toInt()
            c.drawCircle(r.right - 10f, r.top + 10f, 6f, contactPaint)
        }
        c.restore()
    }

    private fun drawContacts(c: Canvas, e: BoardElement) {
        val r = rawBounds(e)
        val nodeBusbar = isNodeBusbar(e)
        val count = if (nodeBusbar) 6 else e.poles.coerceIn(1, 8)
        c.save()
        c.rotate(e.rotation, r.centerX(), r.centerY())
        for (i in 0 until count) {
            val cx = r.left + (i + .5f) * (r.width() / count)
            val terminalMargin = if (nodeBusbar) 7f else r.height() * (8f / 82f)
            val topY = r.top + terminalMargin
            val bottomY = r.bottom - terminalMargin
            val contactYs = if (nodeBusbar) listOf(topY) else listOf(topY, bottomY)
            if (wireMode) {
                val pulse = (0.72f + 0.28f * sin(System.currentTimeMillis() / 180.0).toFloat())
                contactGlowPaint.alpha = (150 + 105 * pulse).toInt().coerceIn(0, 255)
                contactPulsePaint.alpha = (35 + 35 * pulse).toInt().coerceIn(0, 90)
                contactYs.forEach { cy ->
                    c.drawCircle(cx, cy, 7.5f, contactPulsePaint)
                    c.drawCircle(cx, cy, 6.5f, contactGlowPaint)
                    contactPaint.color = 0xFFFFB300.toInt()
                    c.drawCircle(cx, cy, 5.5f, contactPaint)
                    c.drawCircle(cx, cy, 5.5f, contactStrokePaint)
                }
                postInvalidateOnAnimation()
            } else {
                contactPaint.color = if (e.id in selectedIds) 0xFF1682D4.toInt() else 0xFFFF8A00.toInt()
                contactYs.forEach { cy ->
                    c.drawCircle(cx, cy, 6f, contactPaint)
                    c.drawCircle(cx, cy, 6f, contactStrokePaint)
                }
            }
            if (wireMode || showContacts) {
                if (nodeBusbar) {
                    drawTerminalLabel(c, cx, topY - 10f, e.terminalLabel(i), true)
                } else {
                    drawTerminalLabel(c, cx, topY - 9f, e.terminalLabel(i * 2), true)
                    drawTerminalLabel(c, cx, bottomY + 9f, e.terminalLabel(i * 2 + 1), false)
                }
            }
        }
        c.restore()
    }

    private fun terminalPoint(element: BoardElement, contactIndex: Int): Pair<Float, Float> {
        val r = rawBounds(element)
        val nodeBusbar = isNodeBusbar(element)
        val slots = if (nodeBusbar) 6 else element.poles.coerceIn(1, 8)
        val slot = if (nodeBusbar) contactIndex.coerceIn(0, 5) else (contactIndex / 2).coerceIn(0, slots - 1)
        val x = r.left + (slot + .5f) * (r.width() / slots)
        val terminalMargin = if (nodeBusbar) 7f else r.height() * (8f / 82f)
        val y = if (nodeBusbar || contactIndex % 2 == 0) r.top + terminalMargin else r.bottom - terminalMargin
        val radians = Math.toRadians(element.rotation.toDouble())
        val dx = x - r.centerX()
        val dy = y - r.centerY()
        return Pair(
            r.centerX() + (dx * kotlin.math.cos(radians) - dy * kotlin.math.sin(radians)).toFloat(),
            r.centerY() + (dx * kotlin.math.sin(radians) + dy * kotlin.math.cos(radians)).toFloat()
        )
    }

    /** Retorna o borne fisicamente mais próximo do toque, sem depender da ordem dos elementos. */
    /** Ponto de saída normal à face frontal: superior para cima, inferior para baixo. */
    private fun terminalExitPoint(element: BoardElement, contactIndex: Int): Pair<Float, Float> {
        val point = terminalPoint(element, contactIndex)
        val localY = if (isNodeBusbar(element) || contactIndex % 2 == 0) -1f else 1f
        val radians = Math.toRadians(element.rotation.toDouble())
        val normalX = (localY * -kotlin.math.sin(radians)).toFloat()
        val normalY = (localY * kotlin.math.cos(radians)).toFloat()
        // bounds() é a caixa envolvente já considerando a rotação do componente.
        // Projetamos essa caixa na direção normal do borne para calcular a distância
        // exata até a borda externa, tanto nas faces superior/inferior quanto nas laterais.
        val componentBounds = bounds(element)
        val centerX = componentBounds.centerX()
        val centerY = componentBounds.centerY()
        val halfProjection =
            kotlin.math.abs(normalX) * componentBounds.width() / 2f +
            kotlin.math.abs(normalY) * componentBounds.height() / 2f
        val terminalProjection =
            (point.first - centerX) * normalX +
            (point.second - centerY) * normalY
        val distanceToEdge = (halfProjection - terminalProjection).coerceAtLeast(0f)
        val visibleLead = 32f
        val exitDistance = distanceToEdge + visibleLead
        return Pair(
            point.first + normalX * exitDistance,
            point.second + normalY * exitDistance
        )
    }

    private fun routeBetweenTerminals(
        start: android.graphics.PointF,
        startExit: android.graphics.PointF,
        endExit: android.graphics.PointF,
        end: android.graphics.PointF,
        obstacles: List<RectF>,
        existingRoutes: List<List<android.graphics.PointF>>,
        checkCancelled: () -> Unit = {}
    ): WireRoute {
        // Os leads também passam pelo roteador para evitar que raspem em outras carcaças.
        val startLead = WireRouter.route(start, startExit, obstacles, existingRoutes, checkCancelled)
        val endLead = WireRouter.route(endExit, end, obstacles, existingRoutes + listOf(startLead.points), checkCancelled)
        val middle = WireRouter.route(
            startLead.points.lastOrNull() ?: startExit,
            endLead.points.firstOrNull() ?: endExit,
            obstacles,
            existingRoutes + listOf(startLead.points, endLead.points),
            checkCancelled
        )
        val joined = startLead.points + middle.points.drop(1) + endLead.points.drop(1)
        val middleOffset = startLead.points.lastIndex
        val endOffset = middleOffset + middle.points.lastIndex
        val behind = startLead.behindSegments +
            middle.behindSegments.map { it + middleOffset } +
            endLead.behindSegments.map { it + endOffset }
        return WireRoute(joined, behind.toSet())
    }

    /**
     * Roteia primeiro os cabos mais longos, que normalmente têm menos alternativas.
     * Os caminhos já calculados viram restrições de congestionamento para os seguintes.
     * A ordem é estável para que a mesma cena sempre produza o mesmo desenho.
     */
    private fun calculateWireRoutes(
        byId: Map<String, BoardElement>,
        onlyWireIds: Set<String>? = null,
        sourceElements: List<BoardElement> = elements,
        sourceWires: List<BoardWire> = wires,
        baseRoutes: Map<String, WireRoute> = routesSnapshot,
        checkCancelled: () -> Unit = {}
    ): Map<String, WireRoute> {
        // Rotas não afetadas continuam como obstáculos para manter a separação visual.
        val result = linkedMapOf<String, WireRoute>()
        if (onlyWireIds != null) {
            val validIds = sourceWires.mapTo(mutableSetOf()) { it.id }
            baseRoutes.filterKeys { it !in onlyWireIds && it in validIds }
                .forEach { (id, route) -> result[id] = route }
        }
        val ordered = sourceWires.asSequence()
            .filter { onlyWireIds == null || it.id in onlyWireIds }
            .mapNotNull { wire ->
            val from = byId[wire.fromId] ?: return@mapNotNull null
            val to = byId[wire.toId] ?: return@mapNotNull null
            val a = terminalExitPoint(from, wire.fromContactIndex)
            val b = terminalExitPoint(to, wire.toContactIndex)
            val distance = kotlin.math.hypot((b.first - a.first).toDouble(), (b.second - a.second).toDouble())
            Triple(wire, from, distance)
        }.sortedWith(compareByDescending<Triple<BoardWire, BoardElement, Double>> { it.third }.thenBy { it.first.id })

        ordered.forEach { (wire, from, _) ->
            checkCancelled()
            val to = byId[wire.toId] ?: return@forEach
            if (!from.hasTerminal(wire.fromContactIndex) || !to.hasTerminal(wire.toContactIndex)) return@forEach
            val start = terminalPoint(from, wire.fromContactIndex)
            val end = terminalPoint(to, wire.toContactIndex)
            val startExit = terminalExitPoint(from, wire.fromContactIndex)
            val endExit = terminalExitPoint(to, wire.toContactIndex)
            val obstacles = sourceElements.filter {
                it.id != from.id && it.id != to.id && !isRailElement(it)
            }.map { RectF(bounds(it)).apply { inset(-10f, -10f) } }
            val route = if (wire.bendX != null && wire.bendY != null) {
                // Waypoint manual obrigatório, mas os dois lados são roteados por A*.
                val waypoint = android.graphics.PointF(wire.bendX!!, wire.bendY!!)
                obstacles.firstOrNull { it.contains(waypoint.x, waypoint.y) }?.let { obstacle ->
                    val candidates = listOf(
                        android.graphics.PointF(obstacle.left - 20f, waypoint.y),
                        android.graphics.PointF(obstacle.right + 20f, waypoint.y),
                        android.graphics.PointF(waypoint.x, obstacle.top - 20f),
                        android.graphics.PointF(waypoint.x, obstacle.bottom + 20f)
                    )
                    candidates.minByOrNull { p -> kotlin.math.hypot((p.x - waypoint.x).toDouble(), (p.y - waypoint.y).toDouble()) }
                        ?.let { waypoint.set(it.x, it.y) }
                }
                val occupied = result.values.map { it.points.drop(1).dropLast(1) }
                val startPoint = android.graphics.PointF(start.first, start.second)
                val startExitPoint = android.graphics.PointF(startExit.first, startExit.second)
                val endExitPoint = android.graphics.PointF(endExit.first, endExit.second)
                val endPoint = android.graphics.PointF(end.first, end.second)
                val startLead = WireRouter.route(startPoint, startExitPoint, obstacles, occupied, checkCancelled)
                val endLead = WireRouter.route(endExitPoint, endPoint, obstacles, occupied + listOf(startLead.points), checkCancelled)
                val firstLeg = WireRouter.route(startLead.points.last(), waypoint, obstacles, occupied + listOf(startLead.points, endLead.points), checkCancelled)
                val secondLeg = WireRouter.route(waypoint, endLead.points.first(), obstacles, occupied + listOf(startLead.points, endLead.points, firstLeg.points), checkCancelled)
                val joined = startLead.points + firstLeg.points.drop(1) + secondLeg.points.drop(1) + endLead.points.drop(1)
                val firstOffset = startLead.points.lastIndex
                val secondOffset = firstOffset + firstLeg.points.lastIndex
                val endOffset = secondOffset + secondLeg.points.lastIndex
                val behind = startLead.behindSegments +
                    firstLeg.behindSegments.map { it + firstOffset } +
                    secondLeg.behindSegments.map { it + secondOffset } +
                    endLead.behindSegments.map { it + endOffset }
                WireRoute(joined, behind.toSet())
            } else routeBetweenTerminals(
                android.graphics.PointF(start.first, start.second),
                android.graphics.PointF(startExit.first, startExit.second),
                android.graphics.PointF(endExit.first, endExit.second),
                android.graphics.PointF(end.first, end.second),
                obstacles,
                result.values.map { it.points.drop(1).dropLast(1) },
                checkCancelled
            )
            result[wire.id] = route
        }
        return if (onlyWireIds == null) result else result.filterKeys { it in onlyWireIds }
    }

    private fun drawTerminalLabel(canvas: Canvas, x: Float, y: Float, value: String, input: Boolean) {
        val width = terminalLabelText.measureText(value) + 8f
        val rect = RectF(x - width / 2f, y - 7f, x + width / 2f, y + 7f)
        terminalLabelBackground.color = if (input) 0xFF145A91.toInt() else 0xFF9A4D12.toInt()
        canvas.drawRoundRect(rect, 4f, 4f, terminalLabelBackground)
        canvas.drawText(value, x, y + 3f, terminalLabelText)
    }

    private fun contactAt(x: Float, y: Float): Pair<BoardElement, Int>? {
        val radius = 22f / scale.coerceAtLeast(0.25f)
        val radiusSquared = radius * radius
        var best: Triple<BoardElement, Int, Float>? = null
        elements.asSequence()
            .filter { !isRailElement(it) }
            .forEach { element ->
                val count = element.terminalCount
                for (index in 0 until count) {
                    val point = terminalPoint(element, index)
                    val dx = point.first - x
                    val dy = point.second - y
                    val distanceSquared = dx * dx + dy * dy
                    if (distanceSquared <= radiusSquared &&
                        (best == null || distanceSquared < best!!.third)
                    ) {
                        best = Triple(element, index, distanceSquared)
                    }
                }
            }
        return best?.let { it.first to it.second }
    }

    private fun contactIndexNear(element: BoardElement, x: Float, y: Float): Int? {
        val contactCount = element.terminalCount
        val hitRadius = 18f / scale.coerceAtLeast(0.25f)
        val maxDistanceSquared = hitRadius * hitRadius
        var nearestIndex: Int? = null
        var nearestDistance = maxDistanceSquared
        for (index in 0 until contactCount) {
            val point = terminalPoint(element, index)
            val dx = point.first - x
            val dy = point.second - y
            val distance = dx * dx + dy * dy
            if (distance <= nearestDistance) {
                nearestDistance = distance
                nearestIndex = index
            }
        }
        return nearestIndex
    }

    private fun contactIndexAt(element: BoardElement, x: Float, y: Float): Int {
        val r = rawBounds(element)
        val radians = Math.toRadians(-element.rotation.toDouble())
        val dx = x - r.centerX()
        val dy = y - r.centerY()
        val localX = r.centerX() + (dx * kotlin.math.cos(radians) - dy * kotlin.math.sin(radians)).toFloat()
        val localY = r.centerY() + (dx * kotlin.math.sin(radians) + dy * kotlin.math.cos(radians)).toFloat()
        if (isNodeBusbar(element)) {
            return (((localX - r.left) / r.width()) * 6).toInt().coerceIn(0, 5)
        }
        val poles = element.poles.coerceIn(1, 8)
        val pole = (((localX - r.left) / r.width()) * poles).toInt().coerceIn(0, poles - 1)
        val bottom = kotlin.math.abs(localY - r.bottom) < kotlin.math.abs(localY - r.top)
        return pole * 2 + if (bottom) 1 else 0
    }

    private fun wireStrokeWidth(section: String): Float {
        val mm2 = section.replace(',', '.').toFloatOrNull()?.coerceIn(0.5f, 120f) ?: 2.5f
        return (2.2f + sqrt(mm2) * 1.25f).coerceIn(3.0f, 16f)
    }

    /**
     * Desenha uma ponteira tubular amarela na saída frontal do borne.
     * O eixo da ponteira acompanha a direção real do primeiro trecho do cabo.
     */
    private fun drawCableFerrule(
        canvas: Canvas,
        terminal: Pair<Float, Float>,
        exit: Pair<Float, Float>,
        cableColor: Int,
        cableWidth: Float
    ) {
        val dx = exit.first - terminal.first
        val dy = exit.second - terminal.second
        val length = kotlin.math.sqrt(dx * dx + dy * dy)
        if (length < 1f) return

        val angle = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
        val sleeveLength = min(12f, length * 0.72f)
        val halfWidth = (cableWidth * 0.62f + 2.2f).coerceIn(4.2f, 9.5f)
        val body = RectF(0f, -halfWidth, sleeveLength, halfWidth)
        val save = canvas.save()
        canvas.translate(terminal.first, terminal.second)
        canvas.rotate(angle)

        // O condutor até a próxima curva é desenhado pelo caminho arredondado
        // único; não desenhar aqui um prolongamento reto separado.
        // Corpo amarelo arredondado e contorno discreto, como uma ponteira isolada.
        canvas.drawRoundRect(body, halfWidth * 0.72f, halfWidth * 0.72f, ferrulePaint)
        canvas.drawRoundRect(body, halfWidth * 0.72f, halfWidth * 0.72f, ferruleEdgePaint)
        // Anel de prensagem na extremidade junto ao borne.
        canvas.drawRoundRect(
            RectF(1.2f, -halfWidth, 3.2f, halfWidth),
            1.2f, 1.2f, ferruleBandPaint
        )
        canvas.restoreToCount(save)
    }

    private fun wireAt(x: Float, y: Float): BoardWire? {
        val routes = routesSnapshot
        val hits = wires.mapNotNull { wire ->
            val route = routes[wire.id] ?: return@mapNotNull null
            val tolerance = maxOf(24f, wireStrokeWidth(wire.section) * .5f + 14f) / scale.coerceAtLeast(.25f)
            var nearestSquared = Float.POSITIVE_INFINITY
            route.points.zipWithNext().forEach { (a, b) ->
                val dx = b.x - a.x
                val dy = b.y - a.y
                val lengthSquared = dx * dx + dy * dy
                val t = if (lengthSquared <= .001f) 0f else
                    (((x - a.x) * dx + (y - a.y) * dy) / lengthSquared).coerceIn(0f, 1f)
                val px = a.x + t * dx
                val py = a.y + t * dy
                val ex = px - x
                val ey = py - y
                nearestSquared = min(nearestSquared, ex * ex + ey * ey)
            }
            if (nearestSquared <= tolerance * tolerance) wire to nearestSquared else null
        }
        val nearest = hits.minByOrNull { it.second } ?: return null
        // Se dois cabos passam muito próximos, manter o selecionado evita alternância acidental.
        return hits.firstOrNull { it.first.id == selectedWireId && it.second <= nearest.second + 36f }?.first
            ?: nearest.first
    }

    private fun drawBehindWireSegments(canvas: Canvas, route: WireRoute) {
        route.behindSegments.forEach { index ->
            if (index in 0 until route.points.lastIndex) {
                val a = route.points[index]
                val b = route.points[index + 1]
                val path = Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y) }
                canvas.drawPath(path, behindWirePaint)
                val midX = (a.x + b.x) / 2f
                val midY = (a.y + b.y) / 2f
                contactGlowPaint.alpha = 210
                canvas.drawCircle(midX, midY, 5f, contactGlowPaint)
            }
        }
    }

    /**
     * Desenha o percurso ortogonal com cotovelos arredondados.
     * O roteamento continua ortogonal para manter afastamentos e colisões previsíveis;
     * somente a representação gráfica suaviza cada mudança de direção.
     */
    private fun roundedWirePath(points: List<android.graphics.PointF>, radius: Float): Path {
        val path = Path()
        if (points.size < 2) return path
        path.moveTo(points.first().x, points.first().y)
        for (i in 1 until points.lastIndex) {
            val previous = points[i - 1]
            val corner = points[i]
            val next = points[i + 1]
            val inLength = kotlin.math.hypot((corner.x - previous.x).toDouble(), (corner.y - previous.y).toDouble()).toFloat()
            val outLength = kotlin.math.hypot((next.x - corner.x).toDouble(), (next.y - corner.y).toDouble()).toFloat()
            val r = WireRouteQuality.cornerRadius(inLength, outLength).coerceAtMost(max(12f, radius))
            if (r < .5f) {
                path.lineTo(corner.x, corner.y)
            } else {
                val inX = corner.x - (corner.x - previous.x) / inLength * r
                val inY = corner.y - (corner.y - previous.y) / inLength * r
                val outX = corner.x + (next.x - corner.x) / outLength * r
                val outY = corner.y + (next.y - corner.y) / outLength * r
                when (i) {
                    1 -> {
                        // A curva começa no próprio terminal: elimina o pequeno trecho
                        // reto entre a ponteira do disjuntor e a primeira curva.
                        path.quadTo(corner.x, corner.y, outX, outY)
                    }
                    points.lastIndex - 1 -> {
                        // Também suaviza a aproximação ao terminal de destino.
                        path.lineTo(inX, inY)
                        path.quadTo(corner.x, corner.y, next.x, next.y)
                    }
                    else -> {
                        path.lineTo(inX, inY)
                        path.quadTo(corner.x, corner.y, outX, outY)
                    }
                }
            }
        }
        path.lineTo(points.last().x, points.last().y)
        return path
    }

    private fun drawWireRoute(canvas: Canvas, route: WireRoute, foreground: Paint) {
        if (route.points.size < 2) return
        if (route.behindSegments.isEmpty()) {
            // Curva suave substitui cada quina de 90° sem mudar os pontos elétricos.
            canvas.drawPath(roundedWirePath(route.points, 24f), foreground)
            return
        }
        // Preserva as curvas nos trechos livres e mantém tracejado apenas no trecho
        // que inevitavelmente atravessa uma carcaça.
        behindWirePaint.color = (foreground.color and 0x00FFFFFF) or (118 shl 24)
        behindWirePaint.strokeWidth = foreground.strokeWidth
        var index = 0
        while (index < route.points.lastIndex) {
            if (index in route.behindSegments) {
                val segment = Path().apply {
                    moveTo(route.points[index].x, route.points[index].y)
                    lineTo(route.points[index + 1].x, route.points[index + 1].y)
                }
                canvas.drawPath(segment, behindWirePaint)
                index++
            } else {
                val first = index
                while (index < route.points.lastIndex && index !in route.behindSegments) index++
                val run = route.points.subList(first, index + 1)
                canvas.drawPath(roundedWirePath(run, 24f), foreground)
            }
        }
    }

    private fun wirePath(sx0: Float, sy0: Float, ex0: Float, ey0: Float, bendX: Float?, bendY: Float?, style: WireBendStyle): Path {
        val mid = bendX ?: ((sx0 + ex0) / 2)
        return when (style) {
            WireBendStyle.DIRECT -> Path().apply { moveTo(sx0, sy0); lineTo(ex0, ey0) }
            WireBendStyle.CURVED -> Path().apply { moveTo(sx0, sy0); cubicTo(bendX ?: mid, bendY ?: sy0, bendX ?: mid, bendY ?: ey0, ex0, ey0) }
            WireBendStyle.ORTHOGONAL -> Path().apply {
                moveTo(sx0, sy0)
                if (bendX != null && bendY != null) {
                    lineTo(bendX, sy0); lineTo(bendX, bendY); lineTo(ex0, bendY)
                } else {
                    lineTo(mid, sy0); lineTo(mid, ey0)
                }
                lineTo(ex0, ey0)
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(e)
        if (e.pointerCount > 1) {
            cancelPendingLongPress()
            pinch = true; moving = null; movingGroup = emptyList(); downElement = null
            panning = false; marqueeStart = null; marqueeEnd = null
            return true
        }
        val screenX = e.x
        val screenY = e.y
        val x = wx(screenX)
        val y = wy(screenY)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                cancelPendingLongPress()
                wireLongPressRunnable?.let { removeCallbacks(it) }; wireLongPressRunnable = null
                wireLongPressHandled = false
                val wireHit = if (wireMode) null else wireAt(x, y)
                if (wireHit != null) {
                    val wasAlreadySelected = selectedWireId == wireHit.id
                    wireDownId = wireHit.id
                    selectedWireId = wireHit.id
                    // Seleção no primeiro toque; não exige long-press preciso para abrir os controles.
                    onWireLongPress?.invoke(wireHit.copy())
                    if (wirePathEditMode && wasAlreadySelected) {
                        pushHistory()
                        dragStarted = false
                    }
                    lastX = x; lastY = y; lastScreenX = screenX; lastScreenY = screenY
                    invalidate()
                    return true
                }
                wireDownId = null
                lastX = x; lastY = y; lastScreenX = screenX; lastScreenY = screenY
                pinch = false; panning = false; touchMoved = false; mobileCheckPressed = false
                // Componentes ficam visualmente à frente dos trilhos: priorize-os no hit-test.
                // O trilho só recebe o toque quando nenhum elemento frontal ocupa a área.
                val hit = elements.asReversed().firstOrNull {
                    !isRailElement(it) && bounds(it).contains(x, y)
                } ?: elements.asReversed().firstOrNull {
                    isRailElement(it) && bounds(it).contains(x, y)
                }
                if (wireMode) {
                    val contact = contactAt(x, y)
                    contact?.let { (target, contactIndex) ->
                        if (wireStart == null) {
                            wireStart = target.id
                            wireStartContactIndex = contactIndex
                        } else if (wireStart != target.id) {
                            pushHistory()
                            wires.add(BoardWire(
                                fromId = wireStart!!, toId = target.id, color = wireColor, section = wireSection,
                                fromContactIndex = wireStartContactIndex, toContactIndex = contactIndex
                            ))
                            wireStart = null
                            wireStartContactIndex = 0
                            changed()
                        }
                    }
                    wirePreviewEndX = x; wirePreviewEndY = y
                    return true
                }

                val active = elements.firstOrNull { it.id == mobileElementId }
                if (active != null && isMobileCheckHit(active, x, y)) {
                    mobileCheckPressed = true
                    downElement = active
                    return true
                }

                if (hit != null) {
                    if (multiSelect && hit.id != mobileElementId) {
                        if (hit.id in selectedIds) selectedIds.remove(hit.id) else selectedIds.add(hit.id)
                    } else {
                        selectedIds.clear()
                        selectedIds.add(hit.id)
                    }
                    onSelectionChanged?.invoke(selectedElements())
                    downElement = hit
                    if (hit.id == mobileElementId && !hit.locked) {
                        moving = hit
                        movingGroup = listOf(hit)
                    } else {
                        moving = null
                        movingGroup = emptyList()
                        val candidate = hit
                        val activateMobileMode = Runnable {
                            if (downElement?.id == candidate.id && !touchMoved && !candidate.locked) {
                                mobileElementId = candidate.id
                                moving = candidate
                                movingGroup = listOf(candidate)
                                dragStarted = false
                                performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                                invalidate()
                            }
                        }
                        longPressRunnable = activateMobileMode
                        postDelayed(activateMobileMode, 520L)
                    }
                    dragStarted = false
                    invalidate()
                } else {
                    downElement = null
                    // Um toque em área vazia sempre limpa a seleção; o modo
                    // multisseleção só altera o comportamento ao tocar componentes.
                    if (selectedIds.isNotEmpty()) {
                        selectedIds.clear()
                        onSelectionChanged?.invoke(emptyList())
                    }
                    moving = null; movingGroup = emptyList()
                    marqueeStart = x to y; marqueeEnd = x to y
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (wireDownId != null && selectedWireId == wireDownId && wirePathEditMode) {
                    // Um toque simples apenas seleciona. O caminho só muda após arraste real.
                    if (kotlin.math.hypot((screenX - lastScreenX).toDouble(), (screenY - lastScreenY).toDouble()) <= touchSlop) {
                        return true
                    }
                    val activeWire = wires.firstOrNull { it.id == wireDownId }
                    if (activeWire != null) {
                        activeWire.bendX = x
                        activeWire.bendY = y
                        invalidateWireRouteCache()
                        dragStarted = true
                        invalidate()
                    }
                    return true
                }
                if (wireDownId != null) { if (abs(screenX-lastScreenX)+abs(screenY-lastScreenY) > touchSlop) { wireLongPressRunnable?.let { removeCallbacks(it) }; wireLongPressRunnable=null } ; return true }
                if (wireMode && wireStart != null) {
                    wirePreviewEndX = x; wirePreviewEndY = y; invalidate()
                    return true
                }
                val totalDx = screenX - lastScreenX
                val totalDy = screenY - lastScreenY
                if (abs(totalDx) + abs(totalDy) > touchSlop) {
                    touchMoved = true
                    if (downElement?.id != mobileElementId) cancelPendingLongPress()
                }

                if (!pinch && moving != null && moving?.id == mobileElementId) {
                    val dx = x - lastX
                    val dy = y - lastY
                    if (abs(dx) + abs(dy) > 0.1f && movingGroup.isNotEmpty()) {
                        if (!dragStarted) {
                            pushHistory()
                            dragStarted = true
                        }
                        val primary = moving!!
                        val targetX = primary.x + dx
                        val targetY = primary.y + dy
                        // Mantém o movimento contínuo enquanto o dedo está pressionado.
                        val moveX = targetX - primary.x
                        val moveY = targetY - primary.y
                        movingGroup.forEach { item ->
                            item.x += moveX
                            item.y += moveY
                        }
                        // Atualiza apenas os cabos ligados ao grupo; os demais permanecem no cache.
                        invalidateWireRoutesFor(movingGroup.mapTo(mutableSetOf()) { it.id })
                        requestDragPreview()
                        lastX = x; lastY = y
                        invalidate()
                    }
                } else if (!pinch && downElement == null && moving == null) {
                    if (kotlin.math.hypot(totalDx.toDouble(), totalDy.toDouble()) > 1.5) {
                        panning = true; marqueeStart = null; marqueeEnd = null
                        offsetX += totalDx; offsetY += totalDy
                        lastScreenX = screenX; lastScreenY = screenY
                        invalidate()
                    } else if (marqueeStart != null && !panning) {
                        marqueeEnd = x to y; invalidate()
                    }
                } else if (!pinch && downElement != null && moving == null &&
                    downElement?.id != mobileElementId && touchMoved
                ) {
                    // Permite pan iniciado sobre um componente; o arraste do
                    // componente só começa após o long-press.
                    panning = true
                    marqueeStart = null; marqueeEnd = null
                    offsetX += totalDx; offsetY += totalDy
                    lastScreenX = screenX; lastScreenY = screenY
                    invalidate()
                } else if (marqueeStart != null && !panning && downElement == null) {
                    marqueeEnd = x to y; invalidate()
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                cancelPendingLongPress()
                wireLongPressRunnable?.let { removeCallbacks(it) }; wireLongPressRunnable = null
                if (wireDownId != null) {
                    val edited = wireDownId != null && selectedWireId == wireDownId && wirePathEditMode && dragStarted
                    if (edited) changed()
                    wireDownId = null; wireLongPressHandled = false; dragStarted = false
                    return true
                }
                if (wireMode) {
                    wirePreviewEndX = x; wirePreviewEndY = y; invalidate()
                    return true
                }
                if (mobileCheckPressed) {
                    val active = downElement
                    if (active != null && isMobileCheckHit(active, x, y)) {
                        mobileElementId = null
                        snapRailId = null
                        moving = null; movingGroup = emptyList(); dragStarted = false
                        performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM)
                        changed()
                    }
                    mobileCheckPressed = false; downElement = null
                    invalidate()
                    return true
                }
                if (downElement == null && !panning) {
                    marqueeEnd?.let { end ->
                        marqueeStart?.let { start ->
                            val left = min(start.first, end.first); val top = min(start.second, end.second)
                            val right = max(start.first, end.first); val bottom = max(start.second, end.second)
                            if (abs(right - left) > 10 || abs(bottom - top) > 10) {
                                selectedIds.clear()
                                selectedIds.addAll(elements.filter { bounds(it).intersect(left, top, right, bottom) }.map { it.id })
                                onSelectionChanged?.invoke(selectedElements())
                            }
                        }
                    }
                }
                marqueeStart = null; marqueeEnd = null
                if (!pinch && !panning && downElement == null && moving == null && pendingKind != null) {
                    pushHistory()
                    val selectedKind = pendingKind!!
                    val matchingBreaker = if (selectedKind.name.startsWith("BUSBAR_COMB")) {
                        elements.asSequence()
                            .filter { it.type == ElementType.DEVICE && it.category == DeviceCategory.BREAKERS && it.poles == selectedKind.poles }
                            .minByOrNull { element ->
                                val dx = element.x + element.modules * MODULE_PX / 2f - x
                                val dy = element.y + DEVICE_HEIGHT_PX / 2f - y
                                dx * dx + dy * dy
                            }?.takeIf { element ->
                                val dx = element.x + element.modules * MODULE_PX / 2f - x
                                val dy = element.y + DEVICE_HEIGHT_PX / 2f - y
                                dx * dx + dy * dy <= 90f * 90f
                            }
                    } else null
                    val obj = BoardElement(
                        type = ElementType.DEVICE, kind = selectedKind,
                        x = matchingBreaker?.x ?: if (snapToGrid) (x / GRID_STEP_PX).roundToInt() * GRID_STEP_PX else x,
                        y = matchingBreaker?.let { it.y - 8f } ?: if (snapToRail) snapToRail(y) else if (snapToGrid) (y / GRID_STEP_PX).roundToInt() * GRID_STEP_PX else y,
                        poles = selectedKind.poles,
                        contactCount = if (selectedKind.category == DeviceCategory.BUSBARS) selectedKind.poles else 1,
                        ratedCurrent = selectedKind.ratedCurrent,
                        tripCurve = if (selectedKind.category == DeviceCategory.BREAKERS) TripCurve.C else TripCurve.NONE
                    )
                    elements.add(obj); selectedIds.clear(); selectedIds.add(obj.id); pendingKind = null
                    onPendingConsumed?.invoke(obj)
                    performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                    onSelectionChanged?.invoke(selectedElements()); changed()
                } else if (!pinch && !panning && downElement == null && moving == null &&
                    pendingElementType != null && pendingKind == null) {
                    pushHistory()
                    val obj = BoardElement(
                        type = pendingElementType!!,
                        x = if (snapToGrid) (x / MODULE_PX).roundToInt() * MODULE_PX else x,
                        y = if (snapToRail) snapToRail(y) else y,
                        moduleCount = when (pendingElementType) { ElementType.RAIL -> 12; ElementType.LOAD -> 2; else -> 1 },
                        poles = if (pendingElementType == ElementType.SOURCE) 2 else 1,
                        sourceVoltage = 220,
                        sourceSupplyType = SupplyType.MONOPHASE,
                        loadKind = pendingLoadKind
                    )
                    elements.add(obj); selectedIds.clear(); selectedIds.add(obj.id); pendingElementType = null
                    onPendingConsumed?.invoke(obj)
                    performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                    onSelectionChanged?.invoke(selectedElements()); changed()
                } else if (moving != null && dragStarted) {
                    val primary = moving!!
                    val snappedX = if (snapToGrid) (primary.x / GRID_STEP_PX).roundToInt() * GRID_STEP_PX else primary.x
                    val railY = if (snapToRail) snapElementToNearestRail(primary, snappedX, primary.y) else primary.y
                    val snappedY = if (snapToRail && snapRailId != null) railY
                        else if (snapToGrid) (primary.y / GRID_STEP_PX).roundToInt() * GRID_STEP_PX else primary.y
                    val dx = snappedX - primary.x
                    val dy = snappedY - primary.y
                    movingGroup.forEach { item -> item.x += dx; item.y += dy }
                    snapRailId = null
                    clearDragPreview()
                    changed()
                }
                moving = null; movingGroup = emptyList(); downElement = null
                dragStarted = false; pinch = false; panning = false
                invalidate()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                clearDragPreview()
                cancelPendingLongPress()
                wireLongPressRunnable?.let { removeCallbacks(it) }; wireLongPressRunnable = null; wireDownId = null
                moving = null; movingGroup = emptyList(); downElement = null
                mobileCheckPressed = false; pinch = false; panning = false
                marqueeStart = null; marqueeEnd = null
                invalidate()
                return true
            }
        }
        return true
    }

    private fun cancelPendingLongPress() {
        longPressRunnable?.let { removeCallbacks(it) }
        longPressRunnable = null
    }

    private fun isMobileCheckHit(element: BoardElement, x: Float, y: Float): Boolean {
        val r = rawBounds(element)
        val dx = x - r.centerX()
        val dy = y - r.centerY()
        val radians = Math.toRadians(-element.rotation.toDouble())
        val localX = r.centerX() + (dx * kotlin.math.cos(radians) - dy * kotlin.math.sin(radians)).toFloat()
        val localY = r.centerY() + (dx * kotlin.math.sin(radians) + dy * kotlin.math.cos(radians)).toFloat()
        val bx = r.right - 3f
        val by = r.top + 3f
        val hitRadius = 19f / scale.coerceAtLeast(.25f)
        return (localX - bx) * (localX - bx) + (localY - by) * (localY - by) <= hitRadius * hitRadius
    }

    private fun snapElementToNearestRail(element: BoardElement, targetX: Float, targetY: Float): Float {
        if (element.type != ElementType.DEVICE) {
            snapRailId = null
            return targetY
        }
        val deviceWidth = max(1, element.modules) * MODULE_PX
        val centerY = targetY + DEVICE_HEIGHT_PX / 2f
        val threshold = 42f / scale.coerceAtLeast(.25f)
        val nearest = elements.asSequence()
            .filter { isRailElement(it) && it.id != element.id }
            .map { rail ->
                val railBounds = rawBounds(rail)
                val overlaps = targetX < railBounds.right && targetX + deviceWidth > railBounds.left
                val railCenterY = railBounds.centerY()
                Triple(rail, abs(centerY - railCenterY), overlaps)
            }
            .filter { it.third && it.second <= threshold }
            .minByOrNull { it.second }
        if (nearest != null) {
            snapRailId = nearest.first.id
            val rail = rawBounds(nearest.first)
            return rail.centerY() - DEVICE_HEIGHT_PX / 2f
        }
        snapRailId = null
        return targetY
    }

    private fun snapToRail(y: Float): Float {
        val railGap = DEVICE_HEIGHT_PX + 18f
        return (y / railGap).roundToInt() * railGap
    }

    companion object {
        const val MODULE_PX = 40f
        const val GRID_STEP_PX = 10f
        const val COMB_BUSBAR_HEIGHT_PX = 26f
        const val NODE_BUSBAR_HEIGHT_PX = 38f
        const val SOURCE_HEIGHT_PX = 184f
        const val HEIGHT_PX = 184f
        const val DEVICE_HEIGHT_PX = 184f
        const val NON_DEVICE_HEIGHT_PX = 82f
    }
}
