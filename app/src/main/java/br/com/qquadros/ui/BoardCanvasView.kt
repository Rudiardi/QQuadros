package br.com.qquadros.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import br.com.qquadros.domain.BoardObject
import br.com.qquadros.domain.DeviceKind
import kotlin.math.roundToInt

class BoardCanvasView(context: Context) : View(context) {
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE4E8EF.toInt(); strokeWidth = 1f }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF7F9FC.toInt(); style = Paint.Style.FILL }
    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF26364A.toInt(); style = Paint.Style.STROKE; strokeWidth = 3f }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF17283D.toInt(); textSize = 25f; textAlign = Paint.Align.CENTER; isFakeBoldText = true }
    private val railPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF9AA6B5.toInt(); strokeWidth = 10f }
    val objects = mutableListOf<BoardObject>()
    var pendingKind: DeviceKind? = null
        set(value) { field = value; invalidate() }
    private var dragging: BoardObject? = null
    private var downX = 0f
    private var downY = 0f
    private val modulePx = 52f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.WHITE)
        val step = modulePx
        var x = 0f
        while (x < width) { canvas.drawLine(x, 0f, x, height.toFloat(), gridPaint); x += step }
        var y = 0f
        while (y < height) { canvas.drawLine(0f, y, width.toFloat(), y, gridPaint); y += step }
        objects.filter { it.kind == DeviceKind.RAIL }.forEach {
            canvas.drawLine(it.x, it.y + 42f, it.x + it.kind.modules * modulePx, it.y + 42f, railPaint)
        }
        objects.filter { it.kind != DeviceKind.RAIL }.forEach { item ->
            val w = item.kind.modules * modulePx
            val rect = RectF(item.x, item.y, item.x + w, item.y + 86f)
            canvas.drawRoundRect(rect, 9f, 9f, bodyPaint)
            canvas.drawRoundRect(rect, 9f, 9f, edgePaint)
            canvas.drawText(item.label.ifBlank { item.kind.title }, rect.centerX(), rect.centerY() + 8f, textPaint)
        }
        if (pendingKind != null) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x553D79C7; style = Paint.Style.STROKE; strokeWidth = 4f }
            canvas.drawRect(20f, 20f, 20f + pendingKind!!.modules * modulePx, 106f, p)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x; downY = event.y
                dragging = objects.lastOrNull { event.x in it.x..(it.x + it.kind.modules * modulePx) && event.y in it.y..(it.y + 90f) }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                dragging?.let {
                    it.x = ((event.x - downX + it.x) / modulePx).roundToInt() * modulePx
                    it.y = ((event.y - downY + it.y) / modulePx).roundToInt() * modulePx
                    downX = event.x; downY = event.y; invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (dragging == null) pendingKind?.let { kind ->
                    val obj = BoardObject(kind = kind, x = (event.x / modulePx).roundToInt() * modulePx,
                        y = (event.y / modulePx).roundToInt() * modulePx)
                    objects.add(obj); pendingKind = null; performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                }
                dragging = null; invalidate(); return true
            }
        }
        return true
    }
}
