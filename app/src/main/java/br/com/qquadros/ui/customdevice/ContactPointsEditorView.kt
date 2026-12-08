package br.com.qquadros.ui.customdevice

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import br.com.qquadros.domain.model.ContactPoint
import kotlin.math.roundToInt

class ContactPointsEditorView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var moduleCount: Int = 1
        set(value) { field = value.coerceIn(1, 12); invalidate() }
    var contacts: MutableList<ContactPoint> = mutableListOf()
        set(value) { field = value; invalidate() }
    var onContactsChanged: (() -> Unit)? = null

    private val modulePx: Float get() = width.toFloat() / moduleCount.coerceAtLeast(1)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFFF7F9FC.toInt() }
    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = 0xFF34465C.toInt() }
    private val contactPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFFFF8A00.toInt() }
    private val contactStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = Color.WHITE }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 24f; color = Color.WHITE })

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val h = height.toFloat()
        for (i in 0 until moduleCount) {
            val left = i * modulePx
            val r = RectF(left + 4, 4, left + modulePx - 4, h - 4)
            c.drawRoundRect(r, 8f, 8f, fillPaint)
            c.drawRoundRect(r, 8f, 8f, edgePaint)
        }
        contacts.forEachIndexed { idx, cp ->
            contactPaint.color = if (cp.type == "IN") 0xFF1682D4.toInt() else 0xFFFF8A00.toInt()
            c.drawCircle(cp.x, cp.y, 16f, contactPaint)
            c.drawCircle(cp.x, cp.y, 16f, contactStroke)
            labelPaint.color = Color.WHITE
            c.drawText((idx + 1).toString(), cp.x, cp.y + 8, labelPaint)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val x = e.x; val y = e.y
                val hit = contacts.indexOfFirst { kotlin.math.abs(it.x - x) < 32 && kotlin.math.abs(it.y - y) < 32 }
                if (hit >= 0) {
                    contacts.removeAt(hit)
                } else {
                    val type = if (y < height / 2) "IN" else "OUT"
                    contacts.add(ContactPoint(x = x, y = y, type = type))
                }
                onContactsChanged?.invoke()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(e)
    }
}
