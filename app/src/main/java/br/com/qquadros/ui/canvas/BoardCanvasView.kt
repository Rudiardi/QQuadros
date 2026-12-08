package br.com.qquadros.ui.canvas

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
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
import br.com.qquadros.domain.model.TripCurve
import br.com.qquadros.domain.model.WireBendStyle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class BoardCanvasView(context: Context) : View(context) {

    val elements = mutableListOf<BoardElement>()
    val wires = mutableListOf<BoardWire>()

    var pendingKind: DeviceKind? = null
        set(value) { field = value; invalidate() }
    var pendingElementType: ElementType? = null
        set(value) { field = value; invalidate() }
    var wireMode = false
        set(value) { field = value; wireStart = null; wireStartContactIndex = 0; selectedIds.clear(); invalidate() }
    var showGrid = true
        set(value) { field = value; invalidate() }
    var snapToGrid = true
    var snapToRail = true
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
    var onSelectionChanged: ((List<BoardElement>) -> Unit)? = null

    val selectedIds = mutableSetOf<String>()
    private var moving: BoardElement? = null
    private var movingGroup: List<BoardElement> = emptyList()
    private var dragStarted = false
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

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            scale = (scale * detector.scaleFactor).coerceIn(0.25f, 5f)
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
    private val selectedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f }
    private val contactPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val contactStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = Color.WHITE }
    private val marqueePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = 0xFF1682D4.toInt() }
    private val marqueeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0x221682D4 }
    private val previewWirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 4f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = 0x882875C7.toInt() }

    fun undo() { if (history.isNotEmpty()) { redoStack.addLast(snapshot()); restore(history.removeLast()); changed() } }
    fun redo() { if (redoStack.isNotEmpty()) { history.addLast(snapshot()); restore(redoStack.removeLast()); changed() } }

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

    fun loadElements(items: List<BoardElement>, wireList: List<BoardWire>) {
        elements.clear(); elements.addAll(items.map { it.copy() })
        wires.clear(); wires.addAll(wireList.map { it.copy() })
        history.clear(); redoStack.clear()
        fitView()
    }

    private fun snapshot(): String = br.com.qquadros.domain.model.SceneCodec.encode(
        br.com.qquadros.domain.model.BoardScene(elements = elements, wires = wires, theme = theme, showGrid = showGrid)
    )
    private fun pushHistory() {
        history.addLast(snapshot())
        while (history.size > 80) history.removeFirst()
        redoStack.clear()
    }
    private fun restore(raw: String) {
        val scene = br.com.qquadros.domain.model.SceneCodec.decode(raw)
        elements.clear(); elements.addAll(scene.elements)
        wires.clear(); wires.addAll(scene.wires)
        invalidate()
    }
    private fun changed() { invalidate(); onSceneChanged?.invoke() }

    private fun wx(x: Float) = (x - offsetX) / scale
    private fun wy(y: Float) = (y - offsetY) / scale
    private fun rawBounds(e: BoardElement): RectF {
        val h = if (e.type == ElementType.DEVICE) DEVICE_HEIGHT_PX else NON_DEVICE_HEIGHT_PX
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
            val step = MODULE_PX
            var x = -offsetX / scale % step
            while (x < width / scale + step) { c.drawLine(x, 0f, x, height / scale, gridPaint); x += step }
            var y = -offsetY / scale % step
            while (y < height / scale + step) { c.drawLine(0f, y, width / scale, y, gridPaint); y += step }
        }
        val byId = elements.associateBy { it.id }
        wires.forEach { w ->
            val a = byId[w.fromId]; val b = byId[w.toId]
            if (a != null && b != null) {
                val start = terminalPoint(a, w.fromContactIndex)
                val end = terminalPoint(b, w.toContactIndex)
                val startX = start.first
                val startY = start.second
                val endX = end.first
                val endY = end.second
                wirePaint.color = runCatching { Color.parseColor(w.color) }.getOrDefault(0xFF2875C7.toInt())
                c.drawPath(wirePath(startX, startY, endX, endY, w.bendX, w.bendY, w.bendStyle), wirePaint)
            }
        }
        elements.forEach { e -> drawElement(c, e) }
        if (showContacts || wireMode) elements.forEach { e -> drawContacts(c, e) }
        if (wireMode && wireStart != null) {
            val start = byId[wireStart]
            if (start != null) {
                val origin = terminalPoint(start, wireStartContactIndex)
                c.drawPath(wirePath(origin.first, origin.second, wirePreviewEndX, wirePreviewEndY, null, null, WireBendStyle.ORTHOGONAL), previewWirePaint)
            }
        }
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

    private fun drawElement(c: Canvas, e: BoardElement) {
        val r = rawBounds(e)
        c.save()
        c.rotate(e.rotation, r.centerX(), r.centerY())
        DeviceVectorRenderer.draw(c, e, r, theme, textColor())
        if (e.id in selectedIds) {
            selectedPaint.color = 0xFF1682D4.toInt()
            val rr = RectF(r).apply { inset(-5f, -5f) }
            c.drawRoundRect(rr, 7f, 7f, selectedPaint)
        }
        if (e.locked) {
            contactPaint.color = 0xFFD32F2F.toInt()
            c.drawCircle(r.right - 10f, r.top + 10f, 6f, contactPaint)
        }
        c.restore()
    }

    private fun drawContacts(c: Canvas, e: BoardElement) {
        val r = rawBounds(e)
        val count = e.poles.coerceIn(1, 8)
        c.save()
        c.rotate(e.rotation, r.centerX(), r.centerY())
        for (i in 0 until count) {
            val cx = r.left + (i + .5f) * (r.width() / count)
            contactPaint.color = if (e.id in selectedIds) 0xFF1682D4.toInt() else 0xFFFF8A00.toInt()
            val terminalMargin = r.height() * (8f / 82f)
            c.drawCircle(cx, r.top + terminalMargin, 6f, contactPaint)
            c.drawCircle(cx, r.top + terminalMargin, 6f, contactStrokePaint)
            c.drawCircle(cx, r.bottom - terminalMargin, 6f, contactPaint)
            c.drawCircle(cx, r.bottom - terminalMargin, 6f, contactStrokePaint)
        }
        c.restore()
    }

    private fun terminalPoint(element: BoardElement, contactIndex: Int): Pair<Float, Float> {
        val r = rawBounds(element)
        val poles = element.poles.coerceIn(1, 8)
        val pole = (contactIndex / 2).coerceIn(0, poles - 1)
        val x = r.left + (pole + .5f) * (r.width() / poles)
        val terminalMargin = r.height() * (8f / 82f)
        val y = if (contactIndex % 2 == 0) r.top + terminalMargin else r.bottom - terminalMargin
        val radians = Math.toRadians(element.rotation.toDouble())
        val dx = x - r.centerX()
        val dy = y - r.centerY()
        return Pair(
            r.centerX() + (dx * kotlin.math.cos(radians) - dy * kotlin.math.sin(radians)).toFloat(),
            r.centerY() + (dx * kotlin.math.sin(radians) + dy * kotlin.math.cos(radians)).toFloat()
        )
    }

    private fun contactIndexNear(element: BoardElement, x: Float, y: Float): Int? {
        val contactCount = element.poles.coerceIn(1, 8) * 2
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
        val poles = element.poles.coerceIn(1, 8)
        val pole = (((localX - r.left) / r.width()) * poles).toInt().coerceIn(0, poles - 1)
        val bottom = kotlin.math.abs(localY - r.bottom) < kotlin.math.abs(localY - r.top)
        return pole * 2 + if (bottom) 1 else 0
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
        if (e.pointerCount > 1) { pinch = true; moving = null; movingGroup = emptyList(); panning = false; marqueeStart = null; marqueeEnd = null; return true }
        val screenX = e.x; val screenY = e.y
        val x = wx(screenX); val y = wy(screenY)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = x; lastY = y; lastScreenX = screenX; lastScreenY = screenY; pinch = false; panning = false
                val hit = elements.lastOrNull { bounds(it).contains(x, y) }
                if (wireMode) {
                    // No modo de fiação, só aceita toques próximos de um borne real.
                    // Evita criar conexões acidentais ao tocar no corpo do dispositivo.
                    val contact = elements.asReversed().firstNotNullOfOrNull { element ->
                        contactIndexNear(element, x, y)?.let { index -> element to index }
                    }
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
                    wirePreviewEndX = x; wirePreviewEndY = y; return true
                }
                if (hit != null) {
                    if (multiSelect) { if (hit.id in selectedIds) selectedIds.remove(hit.id) else selectedIds.add(hit.id) }
                    else { selectedIds.clear(); selectedIds.add(hit.id) }
                    moving = hit
                    movingGroup = elements.filter { it.id in selectedIds && !it.locked }
                    dragStarted = false
                    onSelectionChanged?.invoke(selectedElements()); invalidate()
                } else {
                    if (!multiSelect) { selectedIds.clear(); onSelectionChanged?.invoke(emptyList()) }
                    moving = null; movingGroup = emptyList(); marqueeStart = x to y; marqueeEnd = x to y; invalidate()
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (wireMode && wireStart != null) { wirePreviewEndX = x; wirePreviewEndY = y; invalidate(); return true }
                if (!pinch && moving != null) {
                    val dx = x - lastX; val dy = y - lastY
                    if (movingGroup.isNotEmpty() && abs(dx) + abs(dy) > 1f) {
                        if (!dragStarted) { pushHistory(); dragStarted = true }
                        val primary = moving!!
                        val moveX = if (snapToGrid) ((primary.x + dx) / MODULE_PX).roundToInt() * MODULE_PX - primary.x else dx
                        val moveY = if (snapToRail) snapToRail(primary.y + dy) - primary.y
                            else if (snapToGrid) ((primary.y + dy) / MODULE_PX).roundToInt() * MODULE_PX - primary.y else dy
                        movingGroup.forEach { item -> item.x += moveX; item.y += moveY }
                        lastX = x; lastY = y; invalidate()
                    }
                } else if (!pinch && moving == null && pendingKind == null && pendingElementType == null) {
                    val sdx = screenX - lastScreenX; val sdy = screenY - lastScreenY
                    if (abs(sdx) + abs(sdy) > 2f) {
                        panning = true; marqueeStart = null; marqueeEnd = null
                        offsetX += sdx; offsetY += sdy; lastScreenX = screenX; lastScreenY = screenY; invalidate()
                    } else if (marqueeStart != null && !panning) { marqueeEnd = x to y; invalidate() }
                } else if (marqueeStart != null && !panning) { marqueeEnd = x to y; invalidate() }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (wireMode) { wirePreviewEndX = x; wirePreviewEndY = y; invalidate(); return true }
                if (!panning) {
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
                if (!pinch && !panning && moving == null && pendingKind != null) {
                    pushHistory()
                    val obj = BoardElement(
                        type = ElementType.DEVICE, kind = pendingKind,
                        x = if (snapToGrid) (x / MODULE_PX).roundToInt() * MODULE_PX else x,
                        y = if (snapToRail) snapToRail(y) else if (snapToGrid) (y / MODULE_PX).roundToInt() * MODULE_PX else y,
                        poles = pendingKind!!.poles, ratedCurrent = pendingKind!!.ratedCurrent,
                        tripCurve = if (pendingKind!!.category == DeviceCategory.BREAKERS) TripCurve.C else TripCurve.NONE
                    )
                    elements.add(obj); selectedIds.clear(); selectedIds.add(obj.id); pendingKind = null
                    performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                    onSelectionChanged?.invoke(selectedElements()); changed()
                } else if (!pinch && !panning && pendingElementType != null && pendingKind == null) {
                    pushHistory()
                    val obj = BoardElement(
                        type = pendingElementType!!,
                        x = if (snapToGrid) (x / MODULE_PX).roundToInt() * MODULE_PX else x,
                        y = if (snapToRail) snapToRail(y) else y,
                        moduleCount = if (pendingElementType == ElementType.RAIL) 12 else 1
                    )
                    elements.add(obj); selectedIds.clear(); selectedIds.add(obj.id); pendingElementType = null
                    performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                    onSelectionChanged?.invoke(selectedElements()); changed()
                } else if (moving != null && dragStarted) changed()
                moving = null; movingGroup = emptyList(); dragStarted = false; pinch = false; panning = false; invalidate()
                return true
            }
            MotionEvent.ACTION_CANCEL -> { moving = null; movingGroup = emptyList(); pinch = false; panning = false; marqueeStart = null; marqueeEnd = null; return true }
        }
        return true
    }

    private fun snapToRail(y: Float): Float {
        val railGap = DEVICE_HEIGHT_PX + 18f
        return (y / railGap).roundToInt() * railGap
    }

    companion object {
        const val MODULE_PX = 40f
        const val HEIGHT_PX = 184f
        const val DEVICE_HEIGHT_PX = 184f
        const val NON_DEVICE_HEIGHT_PX = 82f
    }
}
