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
        set(value) { field = value; wireStart = null; selectedIds.clear(); invalidate() }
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
    private var dragStarted = false
    private var lastX = 0f
    private var lastY = 0f
    private var scale = 1f
    private var offsetX = 0f
    private var offsetY = 0f
    private var pinch = false
    private var wireStart: String? = null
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
        pushHistory()
        elements.removeAll { it.id in selectedIds }
        wires.removeAll { w -> w.fromId in selectedIds || w.toId in selectedIds }
        selectedIds.clear()
        onSelectionChanged?.invoke(emptyList())
        changed()
    }

    fun duplicateSelected() {
        if (selectedIds.isEmpty()) return
        pushHistory()
        val copies = elements.filter { it.id in selectedIds }.map {
            it.copy(id = java.util.UUID.randomUUID().toString(), x = it.x + MODULE_PX, y = it.y + MODULE_PX)
        }
        elements.addAll(copies)
        selectedIds.clear()
        selectedIds.addAll(copies.map { it.id })
        changed()
    }

    fun rotateSelected(angle: Float = 90f) {
        if (selectedIds.isEmpty()) return
        pushHistory()
        elements.filter { it.id in selectedIds }.forEach { it.rotation = (it.rotation + angle) % 360f }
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

    fun fitView() { scale = 1f; offsetX = 0f; offsetY = 0f; invalidate() }

    fun loadElements(items: List<BoardElement>, wireList: List<BoardWire>) {
        elements.clear(); elements.addAll(items.map { it.copy() })
        wires.clear(); wires.addAll(wireList.map { it.copy() })
        history.clear(); redoStack.clear()
        invalidate()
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
    private fun bounds(e: BoardElement) = RectF(e.x, e.y, e.x + max(1, e.modules) * MODULE_PX, e.y + HEIGHT_PX)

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
                val startX = a.x + a.modules * MODULE_PX / 2
                val startY = a.y + HEIGHT_PX
                val endX = b.x + b.modules * MODULE_PX / 2
                val endY = b.y + HEIGHT_PX
                wirePaint.color = runCatching { Color.parseColor(w.color) }.getOrDefault(0xFF2875C7.toInt())
                c.drawPath(wirePath(startX, startY, endX, endY, w.bendX, w.bendY, w.bendStyle), wirePaint)
            }
        }
        elements.forEach { e -> drawElement(c, e) }
        if (showContacts || wireMode) elements.forEach { e -> drawContacts(c, e) }
        if (wireMode && wireStart != null) {
            val start = byId[wireStart]
            if (start != null) {
                val sx0 = start.x + start.modules * MODULE_PX / 2
                val sy0 = start.y + HEIGHT_PX
                c.drawPath(wirePath(sx0, sy0, wirePreviewEndX, wirePreviewEndY, null, null, WireBendStyle.ORTHOGONAL), previewWirePaint)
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
        val r = bounds(e)
        when (e.type) {
            ElementType.RAIL -> drawDinRail(c, r)
            ElementType.TEXT_LABEL -> {
                bodyPaint.color = runCatching { Color.parseColor(e.color) }.getOrDefault(0xFFF7F9FC.toInt())
                c.drawRoundRect(r, 6f, 6f, bodyPaint)
                textPaint.color = textColor(); textPaint.textSize = e.textSize
                c.drawText(e.label.take(40), r.centerX(), r.centerY() + e.textSize / 3, textPaint)
            }
            ElementType.MARKING -> {
                bodyPaint.color = runCatching { Color.parseColor(e.color) }.getOrDefault(0xFFFFF9C4.toInt())
                c.drawRoundRect(r, 4f, 4f, bodyPaint)
                edgePaint.color = 0xFFF9A825.toInt(); c.drawRoundRect(r, 4f, 4f, edgePaint)
                textPaint.color = textColor(); textPaint.textSize = 13f
                c.drawText(e.label.take(20), r.centerX(), r.centerY() + 4f, textPaint)
            }
            else -> when (e.category) {
                DeviceCategory.BREAKERS -> drawBreaker(c, e, r)
                DeviceCategory.RESIDUAL -> drawResidual(c, e, r)
                DeviceCategory.SURGE -> drawSpd(c, e, r)
                DeviceCategory.BUSBARS -> drawBusbar(c, e, r)
                DeviceCategory.RAILS -> drawDinRail(c, r)
                else -> drawGeneric(c, e, r)
            }
        }
        if (e.id in selectedIds) {
            selectedPaint.color = 0xFF1682D4.toInt()
            val rr = RectF(r).apply { inset(-5f, -5f) }
            c.drawRoundRect(rr, 11f, 11f, selectedPaint)
        }
        if (e.locked) {
            contactPaint.color = 0xFFD32F2F.toInt()
            c.drawCircle(r.right - 10f, r.top + 10f, 6f, contactPaint)
        }
    }

    private fun drawDinRail(c: Canvas, r: RectF) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFFADB5BD.toInt() }
        val hole = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFF212529.toInt() }
        val body = RectF(r.left, r.centerY() - 11f, r.right, r.centerY() + 11f)
        c.drawRoundRect(body, 2f, 2f, fill)
        c.drawRect(r.left, r.centerY() - 15f, r.right, r.centerY() - 11f, fill)
        c.drawRect(r.left, r.centerY() + 11f, r.right, r.centerY() + 15f, fill)
        var hx = r.left + 6f
        while (hx + 28f < r.right) {
            c.drawRoundRect(RectF(hx, r.centerY() - 5f, hx + 28f, r.centerY() + 5f), 5f, 5f, hole)
            hx += MODULE_PX
        }
    }

    private fun drawBreaker(c: Canvas, e: BoardElement, r: RectF) {
        val poles = e.poles.coerceIn(1, 4)
        val modW = r.width() / poles
        bodyPaint.color = 0xFFF4F6F8.toInt()
        c.drawRoundRect(r, 5f, 5f, bodyPaint)
        edgePaint.color = 0xFF343A40.toInt(); edgePaint.strokeWidth = 2f
        c.drawRoundRect(r, 5f, 5f, edgePaint)
        for (i in 0 until poles) {
            val left = r.left + i * modW
            val midX = left + modW / 2
            if (i > 0) {
                edgePaint.strokeWidth = 1.2f; edgePaint.color = 0xFFCED4DA.toInt()
                c.drawLine(left, r.top + 8f, left, r.bottom - 8f, edgePaint)
            }
            drawScrewX(c, midX, r.top + 14f, 7f)
            contactPaint.color = 0xFFDC3545.toInt()
            c.drawRect(left + 6f, r.top + 28f, left + modW - 6f, r.top + 36f, contactPaint)
            val lever = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFF343A40.toInt() }
            val leverTop = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFF495057.toInt() }
            c.drawRoundRect(RectF(midX - modW * 0.22f, r.centerY() - 2f, midX + modW * 0.22f, r.centerY() + 22f), 5f, 5f, lever)
            c.drawRoundRect(RectF(midX - modW * 0.18f, r.centerY() - 10f, midX + modW * 0.18f, r.centerY() + 2f), 4f, 4f, leverTop)
            contactPaint.color = 0xFF28A745.toInt()
            c.drawRoundRect(RectF(midX - 7f, r.centerY() + 30f, midX + 7f, r.centerY() + 40f), 2f, 2f, contactPaint)
            drawScrewX(c, midX, r.bottom - 14f, 7f)
        }
    }

    private fun drawResidual(c: Canvas, e: BoardElement, r: RectF) {
        val poles = e.poles.coerceIn(1, 4)
        bodyPaint.color = 0xFFF4F6F8.toInt()
        c.drawRoundRect(r, 5f, 5f, bodyPaint)
        edgePaint.color = 0xFF343A40.toInt(); edgePaint.strokeWidth = 2f
        c.drawRoundRect(r, 5f, 5f, edgePaint)
        for (i in 0 until poles) {
            val mid = r.left + (i + 0.5f) * (r.width() / poles)
            if (poles == 1) drawScrewX(c, mid, r.top + 14f, 7f)
            else { drawScrewX(c, mid - 10f, r.top + 14f, 6.5f); drawScrewX(c, mid + 10f, r.top + 14f, 6.5f) }
        }
        contactPaint.color = 0xFFDC3545.toInt()
        c.drawRect(r.left + 6f, r.top + 28f, r.right - 6f, r.top + 36f, contactPaint)
        edgePaint.color = 0xFF6C757D.toInt(); edgePaint.strokeWidth = 1.6f
        c.drawCircle(r.left + 18f, r.top + 52f, 9f, edgePaint)
        textPaint.color = 0xFF495057.toInt(); textPaint.textSize = 10f
        c.drawText("T", r.left + 18f, r.top + 56f, textPaint)
        textPaint.textSize = 9f; c.drawText("TEST", r.left + 42f, r.top + 56f, textPaint)
        contactPaint.color = 0xFF28A745.toInt()
        c.drawRoundRect(RectF(r.right - 28f, r.top + 46f, r.right - 12f, r.top + 56f), 2f, 2f, contactPaint)
        val blue = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFF0D6EFD.toInt() }
        val blueTop = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFF3D8BFD.toInt() }
        val cx = r.centerX()
        c.drawRoundRect(RectF(cx - 20f, r.centerY() + 2f, cx + 20f, r.centerY() + 28f), 6f, 6f, blue)
        c.drawRoundRect(RectF(cx - 16f, r.centerY() - 8f, cx + 16f, r.centerY() + 6f), 5f, 5f, blueTop)
        for (i in 0 until poles) {
            val mid = r.left + (i + 0.5f) * (r.width() / poles)
            if (poles == 1) drawScrewX(c, mid, r.bottom - 14f, 7f)
            else { drawScrewX(c, mid - 10f, r.bottom - 14f, 6.5f); drawScrewX(c, mid + 10f, r.bottom - 14f, 6.5f) }
        }
    }

    private fun drawSpd(c: Canvas, e: BoardElement, r: RectF) {
        bodyPaint.color = 0xFFFFF8E1.toInt()
        c.drawRoundRect(r, 6f, 6f, bodyPaint)
        edgePaint.color = 0xFFF9A825.toInt(); edgePaint.strokeWidth = 2.2f
        c.drawRoundRect(r, 6f, 6f, edgePaint)
        contactPaint.color = 0xFFFF6F00.toInt()
        c.drawRect(r.left + 4f, r.top + 4f, r.right - 4f, r.top + 14f, contactPaint)
        textPaint.color = 0xFF1A2330.toInt(); textPaint.textSize = 12f
        c.drawText(e.label.ifBlank { "DPS" }, r.centerX(), r.centerY() + 4f, textPaint)
    }

    private fun drawBusbar(c: Canvas, e: BoardElement, r: RectF) {
        if (e.kind?.name?.contains("COMB") == true) {
            bodyPaint.color = 0xFFD4A017.toInt()
            c.drawRoundRect(r, 3f, 3f, bodyPaint)
            val poles = e.poles.coerceIn(1, 4)
            val step = r.width() / poles
            for (i in 0 until poles) {
                val tx = r.left + step * i + step * 0.35f
                c.drawRect(tx, r.top - 6f, tx + step * 0.3f, r.top + 2f, bodyPaint)
            }
        } else {
            bodyPaint.color = 0xFF37474F.toInt()
            c.drawRoundRect(r, 4f, 4f, bodyPaint)
            textPaint.color = Color.WHITE; textPaint.textSize = 11f
            c.drawText(e.label.ifBlank { e.kind?.title ?: "Barramento" }.take(14), r.centerX(), r.centerY() + 4f, textPaint)
        }
    }

    private fun drawGeneric(c: Canvas, e: BoardElement, r: RectF) {
        bodyPaint.color = runCatching { Color.parseColor(e.color) }.getOrDefault(0xFFF7F9FC.toInt())
        c.drawRoundRect(r, 9f, 9f, bodyPaint)
        edgePaint.color = 0xFF34465C.toInt(); c.drawRoundRect(r, 9f, 9f, edgePaint)
        textPaint.color = textColor(); textPaint.textSize = 14f
        c.drawText(e.label.ifBlank { e.kind?.title ?: e.category.title }.take(20), r.centerX(), r.centerY() + 4f, textPaint)
    }

    private fun drawScrewX(c: Canvas, cx: Float, cy: Float, radius: Float) {
        contactPaint.color = 0xFFADB5BD.toInt()
        c.drawCircle(cx, cy, radius, contactPaint)
        edgePaint.color = 0xFF6C757D.toInt(); edgePaint.strokeWidth = 1.4f
        c.drawCircle(cx, cy, radius, edgePaint)
        edgePaint.strokeWidth = 1.8f; edgePaint.color = 0xFF495057.toInt()
        val d = radius * 0.5f
        c.drawLine(cx - d, cy - d, cx + d, cy + d, edgePaint)
        c.drawLine(cx + d, cy - d, cx - d, cy + d, edgePaint)
    }

    private fun drawContacts(c: Canvas, e: BoardElement) {
        val r = bounds(e)
        val count = e.poles.coerceIn(1, 8)
        for (i in 0 until count) {
            val cx = r.left + 14f + i * 18f
            contactPaint.color = if (e.id in selectedIds) 0xFF1682D4.toInt() else 0xFFFF8A00.toInt()
            c.drawCircle(cx, r.top + 13f, 6f, contactPaint)
            c.drawCircle(cx, r.top + 13f, 6f, contactStrokePaint)
            c.drawCircle(cx, r.bottom - 8f, 6f, contactPaint)
            c.drawCircle(cx, r.bottom - 8f, 6f, contactStrokePaint)
        }
    }

    private fun wirePath(sx0: Float, sy0: Float, ex0: Float, ey0: Float, bendX: Float?, bendY: Float?, style: WireBendStyle): Path {
        val mid = bendX ?: ((sx0 + ex0) / 2)
        return when (style) {
            WireBendStyle.DIRECT -> Path().apply { moveTo(sx0, sy0); lineTo(ex0, ey0) }
            WireBendStyle.CURVED -> Path().apply { moveTo(sx0, sy0); cubicTo(mid, sy0, mid, ey0, ex0, ey0) }
            WireBendStyle.ORTHOGONAL -> Path().apply { moveTo(sx0, sy0); lineTo(mid, sy0); lineTo(mid, ey0); lineTo(ex0, ey0) }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(e)
        if (e.pointerCount > 1) { pinch = true; moving = null; panning = false; marqueeStart = null; marqueeEnd = null; return true }
        val screenX = e.x; val screenY = e.y
        val x = wx(screenX); val y = wy(screenY)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = x; lastY = y; lastScreenX = screenX; lastScreenY = screenY; pinch = false; panning = false
                val hit = elements.lastOrNull { bounds(it).contains(x, y) }
                if (wireMode) {
                    hit?.let {
                        if (wireStart == null) wireStart = it.id
                        else if (wireStart != it.id) {
                            pushHistory()
                            wires.add(BoardWire(fromId = wireStart!!, toId = it.id, color = wireColor, section = wireSection))
                            wireStart = null; changed()
                        }
                    }
                    wirePreviewEndX = x; wirePreviewEndY = y; return true
                }
                if (hit != null) {
                    if (multiSelect) { if (hit.id in selectedIds) selectedIds.remove(hit.id) else selectedIds.add(hit.id) }
                    else { selectedIds.clear(); selectedIds.add(hit.id) }
                    moving = hit; dragStarted = false
                    onSelectionChanged?.invoke(selectedElements()); invalidate()
                } else {
                    if (!multiSelect) { selectedIds.clear(); onSelectionChanged?.invoke(emptyList()) }
                    moving = null; marqueeStart = x to y; marqueeEnd = x to y; invalidate()
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (wireMode && wireStart != null) { wirePreviewEndX = x; wirePreviewEndY = y; invalidate(); return true }
                if (!pinch && moving != null) {
                    val dx = x - lastX; val dy = y - lastY
                    if (abs(dx) + abs(dy) > 1f) {
                        if (!dragStarted) { pushHistory(); dragStarted = true }
                        moving!!.x = if (snapToGrid) ((moving!!.x + dx) / MODULE_PX).roundToInt() * MODULE_PX else moving!!.x + dx
                        moving!!.y = if (snapToRail) snapToRail(moving!!.y + dy) else if (snapToGrid) ((moving!!.y + dy) / MODULE_PX).roundToInt() * MODULE_PX else moving!!.y + dy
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
                moving = null; dragStarted = false; pinch = false; panning = false; invalidate()
                return true
            }
            MotionEvent.ACTION_CANCEL -> { moving = null; pinch = false; panning = false; marqueeStart = null; marqueeEnd = null; return true }
        }
        return true
    }

    private fun snapToRail(y: Float): Float {
        val railGap = HEIGHT_PX + 18f
        return (y / railGap).roundToInt() * railGap
    }

    companion object {
        const val MODULE_PX = 52f
        const val HEIGHT_PX = 82f
    }
}
