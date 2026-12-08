package br.com.qquadros.ui.canvas

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View

class WirePreviewView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var startX: Float = 0f
    var startY: Float = 0f
    var endX: Float = 0f
    var endY: Float = 0f
    var color: Int = Color.parseColor("#2875C7")
    var visible: Boolean = false

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        strokeCap = Paint.Cap.ROUND
        color = 0x882875C7.toInt()
    }

    fun update(startX: Float, startY: Float, endX: Float, endY: Float) {
        this.startX = startX; this.startY = startY; this.endX = endX; this.endY = endY
        visible = true; invalidate()
    }

    fun hide() { visible = false; invalidate() }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        if (!visible) return
        paint.color = (color and 0x00FFFFFF) or 0x88000000.toInt()
        val mid = (startX + endX) / 2
        val path = Path().apply {
            moveTo(startX, startY); lineTo(mid, startY); lineTo(mid, endY); lineTo(endX, endY)
        }
        c.drawPath(path, paint)
        paint.color = color
        c.drawCircle(startX, startY, 6f, paint)
        c.drawCircle(endX, endY, 6f, paint)
    }
}
