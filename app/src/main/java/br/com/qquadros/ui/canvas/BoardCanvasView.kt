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

    private fun sx(x: Float) = x * scale + offsetX
    private fun sy(y: Float) = y * scale + offsetY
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

        if (showContacts || wireMode) {
            elements.forEach { e -> drawContacts(c, e) }
        }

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
                val left = min(start.first, end.first)
                val top = min(start.second, end.second)
                val right = max(start.first, end.first)
                val bottom = max(start.second, end.second)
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
                textPaint.color = textColor()
                textPaint.textSize = e.textSize
                c.drawText(e.label.take(40), r.centerX(), r.centerY() + e.textSize / 3, textPaint)
            }
            ElementType.MARKING -> {
                bodyPaint.color = runCatching { Color.parseColor(e.color) }.getOrDefault(0xFFFFF9C4.toInt())
                c.drawRoundRect(r, 4f, 4f, bodyPaint)
                edgePaint.color = 0xFFF9A825.toInt()
                c.drawRoundRect(r, 4f, 4f, edgePaint)
                textPaint.color = textColor()
                textPaint.textSize = 13f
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
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (theme == CanvasTheme.LIGHT) 0xFF9AA5B1.toInt() else 0xFF6A7785.toInt()
        }
        val hole = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (theme == CanvasTheme.LIGHT) 0xFFE8ECF0.toInt() else 0xFF2A3544.toInt()
        }
        val body = RectF(r.left, r.centerY() - 10f, r.right, r.centerY() + 10f)
        c.drawRoundRect(body, 3f, 3f, fill)
        c.drawRect(r.left, r.centerY() - 14f, r.right, r.centerY() - 10f, fill)
        c.drawRect(r.left, r.centerY() + 10f, r.right, r.centerY() + 14f, fill)
        var hx = r.left + MODULE_PX * 0.3f
        while (hx < r.right - 8f) {
            c.drawRoundRect(RectF(hx, r.centerY() - 4f, hx + MODULE_PX * 0.45f, r.centerY() + 4f), 3f, 3f, hole)
            hx += MODULE_PX
        }
    }

    private fun drawBreaker(c: Canvas, e: BoardElement, r: RectF) {
        val poles = e.poles.coerceIn(1, 4)
        val modW = r.width() / poles
        bodyPaint.color = runCatching { Color.parseColor(e.color) }.getOrDefault(0xFFF5F7FA.toInt())
        c.drawRoundRect(r, 6f, 6f, bodyPaint)
        edgePaint.color = 0xFF2C3A4A.toInt()
        edgePaint.strokeWidth = 2f
        c.drawRoundRect(r, 6f, 6f, edgePaint)
        val lever = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFF2A2E33.toInt() }
        for (i in 0 until poles) {
            val left = r.left + i * modW
            if (i > 0) {
                edgePaint.strokeWidth = 1.2f
                edgePaint.color = 0xFFB0BEC5.toInt()
                c.drawLine(left, r.top + 6f, left, r.bottom - 6f, edgePaint)
            }
            drawScrew(c, left + modW * 0.35f, r.top + 12f)
            drawScrew(c, left + modW * 0.65f, r.top + 12f)
            c.drawRoundRect(RectF(left + modW * 0.28f, r.centerY() - 6f, left + modW * 0.72f, r.centerY() + 14f), 3f, 3f, lever)
            contactPaint.color = 0xFF2E7D32.toInt()
            c.drawRoundRect(RectF(left + modW * 0.35f, r.centerY() - 18f, left + modW * 0.65f, r.centerY() - 10f), 2f, 2f, contactPaint)
            drawScrew(c, left + modW * 0.35f, r.bottom - 12f)
            drawScrew(c, left + modW * 0.65f, r.bottom - 12f)
        }
        textPaint.color = 0xFF1A2330.toInt()
        textPaint.textSize = if (r.width() < 70) 11f else 13f
        c.drawText(if (e.label.isNotBlank()) e.label else "${e.ratedCurrent}A", r.centerX(), r.top + 28f, textPaint)
        textPaint.textSize = 10f
        c.drawText(e.tripCurve.name, r.centerX(), r.bottom - 22f, textPaint)
    }

    private fun drawResidual(c: Canvas, e: BoardElement, r: RectF) {
        bodyPaint.color = 0xFFF5F7FA.toInt()
        c.drawRoundRect(r, 6f, 6f, bodyPaint)
        edgePaint.color = 0xFF2C3A4A.toInt()
        edgePaint.strokeWidth = 2f
        c.drawRoundRect(r, 6f, 6f, edgePaint)
        val test = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFF1565C0.toInt() }
        c.drawRoundRect(RectF(r.centerX() - 14f, r.centerY() - 4f, r.centerX() + 14f, r.centerY() + 16f), 4f, 4f, test)
        textPaint.color = Color.WHITE
        textPaint.textSize = 9f
        c.drawText("T", r.centerX(), r.centerY() + 10f, textPaint)
        val lever = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFF2A2E33.toInt() }
        c.drawRoundRect(RectF(r.left + 10f, r.centerY() - 8f, r.left + 28f, r.centerY() + 12f), 3f, 3f, lever)
        val poles = e.poles.coerceIn(1, 4)
        for (i in 0 until poles) {
            val cx = r.left + 12f + i * ((r.width() - 24f) / poles)
            drawScrew(c, cx, r.top + 11f)
            drawScrew(c, cx, r.bottom - 11f)
        }
        textPaint.color = 0xFF1A2330.toInt()
        textPaint.textSize = 11f
        c.drawText(e.label.ifBlank { "DR ${e.ratedCurrent}A" }.take(16), r.centerX(), r.top + 26f, textPaint)
        textPaint.textSize = 9f
        c.drawText("${e.rcdType.name} ${e.sensitivityMa}mA", r.centerX(), r.bottom - 20f, textPaint)
    }

    private fun drawSpd(c: Canvas, e: BoardElement, r: RectF) {
        bodyPaint.color = 0xFFFFF8E1.toInt()
        c.drawRoundRect(r, 6f, 6f, bodyPaint)
        edgePaint.color = 0xFFF9A825.toInt()
        edgePaint.strokeWidth = 2.2f
        c.drawRoundRect(r, 6f, 6f, edgePaint)
        contactPaint.color = 0xFFFF6F00.toInt()
        c.drawRect(r.left + 4f, r.top + 4f, r.right - 4f, r.top + 14f, contactPaint)
        textPaint.color = 0xFF1A2330.toInt()
        textPaint.textSize = 12f
        c.drawText(e.label.ifBlank { "DPS" }, r.centerX(), r.centerY() + 4f, textPaint)
        textPaint.textSize = 10f
        c.drawText("Up ${e.upVoltage}V", r.centerX(), r.bottom - 14f, textPaint)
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
            textPaint.color = Color.WHITE
            textPaint.textSize = 11f
            c.drawText(e.label.ifBlank { e.kind?.title ?: "Barramento" }.take(14), r.centerX(), r.centerY() + 4f, textPaint)
        }
    }

    private fun drawGeneric(c: Canvas, e: BoardElement, r: RectF) {
        bodyPaint.color = runCatching { Color.parseColor(e.color) }.getOrDefault(0xFFF7F9FC.toInt())
        c.drawRoundRect(r, 9f, 9f, bodyPaint)
        edgePaint.color = if (theme == CanvasTheme.LIGHT) 0xFF34465C.toInt() else 0xFF5B6B82.toInt()
        c.drawRoundRect(r, 9f, 9f, edgePaint)
        textPaint.color = textColor()
        textPaint.textSize = if (r.width() < 90) 13f else 16f
        c.drawText(e.label.ifBlank { e.kind?.title ?: e.category.title }.take(20), r.centerX(), r.centerY() + 4f, textPaint)
    }

    private fun drawScrew(c: Canvas, cx: Float, cy: Float) {
        contactPaint.color = 0xFF90A4AE.toInt()
        c.drawCircle(cx, cy, 5f, contactPaint)
        edgePaint.color = 0xFF546E7A.toInt()
        edgePaint.strokeWidth = 1.2f
        c.drawCircle(cx, cy, 5f, edgePaint)
        c.drawLine(cx - 3f, cy, cx + 3f, cy, edgePaint)
        c.drawLine(cx, cy - 3f, cx, cy + 3f, edgePaint)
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
        if (e.pointerCount > 1) {
            pinch = true; moving = null; panning = false; marqueeStart = null; marqueeEnd = null
            return true
        }
        val screenX = e.x; val screenY = e.y
        val x = wx(screenX); val y = wy(screenY)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = x; lastY = y; lastScreenX = screenX; lastScreenY = screenY
                pinch = false; panning = false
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
            MotionEvent.ACTION_CANCEL -> {
                moving = null; pinch = false; panning = false; marqueeStart = null; marqueeEnd = null; return true
            }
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
