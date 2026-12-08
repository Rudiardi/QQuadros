package br.com.qquadros.ui.customdevice

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.util.AttributeSet
import android.view.View

class ContactLoupeView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var photoPath: String? = null
        set(value) { field = value; bitmap = value?.let { BitmapFactory.decodeFile(it) }; invalidate() }
    var loupeX: Float = -1f
        set(value) { field = value; invalidate() }
    var loupeY: Float = -1f
        set(value) { field = value; invalidate() }
    var zoomFactor: Float = 2.5f

    private var bitmap: Bitmap? = null
    private val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f; color = 0xFF1682D4.toInt() }
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFECEFF4.toInt() }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val bmp = bitmap ?: return
        c.drawPaint(bg)
        if (loupeX < 0 || loupeY < 0) {
            val scale = minOf(width.toFloat() / bmp.width, height.toFloat() / bmp.height)
            val sw = bmp.width * scale; val sh = bmp.height * scale
            val left = (width - sw) / 2f; val top = (height - sh) / 2f
            c.drawBitmap(bmp, null, Rect(left.toInt(), top.toInt(), (left + sw).toInt(), (top + sh).toInt()), null)
            return
        }
        val srcSize = (minOf(width, height) / zoomFactor).toInt().coerceAtMost(bmp.width).coerceAtMost(bmp.height)
        val sx = (loupeX - srcSize / 2f).toInt().coerceIn(0, bmp.width - srcSize)
        val sy = (loupeY - srcSize / 2f).toInt().coerceIn(0, bmp.height - srcSize)
        val src = Rect(sx, sy, sx + srcSize, sy + srcSize)
        val dst = Rect(0, 0, width, height)
        c.drawBitmap(bmp, src, dst, null)
        c.drawRect(dst, frame)
    }
}
