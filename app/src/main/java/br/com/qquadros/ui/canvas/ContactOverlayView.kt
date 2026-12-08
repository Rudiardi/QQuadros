package br.com.qquadros.ui.canvas

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import br.com.qquadros.domain.model.BoardElement

class ContactOverlayView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var elements: List<BoardElement> = emptyList()
        set(value) { field = value; invalidate() })
    var selectedIds: Set<String> = emptySet()
        set(value) { field = value; invalidate() })
    var highlightContactIndex: Int = -1
        set(value) { field = value; invalidate() })
    var modulePx: Float = 52f
    var heightPx: Float = 82f

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = Color.WHITE }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 11f; color = Color.WHITE })

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        elements.forEach { e ->
            val left = e.x
            val top = e.y
            val right = e.x + e.modules.coerceAtLeast(1) * modulePx
            val bottom = e.y + heightPx
            val count = e.poles.coerceIn(1, 8)
            for (i in 0 until count) {
                val cx = left + 14f + i * 18f
                val isSelected = e.id in selectedIds
                fillPaint.color = when {
                    i == highlightContactIndex && isSelected -> 0xFF00E676.toInt()
                    isSelected -> 0xFF1682D4.toInt()
                    else -> 0xFFFF8A00.toInt()
                }
                c.drawCircle(cx, top + 13f, 6f, fillPaint)
                c.drawCircle(cx, top + 13f, 6f, strokePaint)
                c.drawCircle(cx, bottom - 8f, 6f, fillPaint)
                c.drawCircle(cx, bottom - 8f, 6f, strokePaint)
                if (count > 1) {
                    labelPaint.color = Color.WHITE
                    c.drawCircle(cx, top + 13f, 6f, fillPaint)
                    labelPaint.color = 0xFF222222.toInt()
                    c.drawText((i + 1).toString(), cx, top + 17f, labelPaint)
                }
            }
        }
    }
}
