package br.com.qquadros.ui.customdevice

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.max

class PhotoEditorView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var photoPath: String? = null
        set(value) { field = value; bitmap = value?.let { decodeSampled(it, width, height) }; invalidate() }
    var rotationDeg: Float = 0f
        set(value) { field = value; invalidate() }
    var onRotationChanged: ((Float) -> Unit)? = null

    private var bitmap: Bitmap? = null
    private val border = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = 0xFF1682D4.toInt() }
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFFECEFF4.toInt() }
    private val hint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 28f; color = 0xFF90A4AE.toInt() }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        c.drawPaint(bg)
        val bmp = bitmap
        if (bmp == null) {
            c.drawText("Sem foto", width / 2f, height / 2f, hint)
            return
        }
        c.save()
        c.rotate(rotationDeg, width / 2f, height / 2f)
        val scale = minOf(width.toFloat() / bmp!!.width, height.toFloat() / bmp!!.height) * 0.9f
        val sw = bmp!!.width * scale; val sh = bmp!!.height * scale
        val left = (width - sw) / 2f; val top = (height - sh) / 2f
        val dst = RectF(left, top, left + sw, top + sh)
        c.drawBitmap(bmp!!, null, dst, null)
        c.drawRoundRect(dst, 8f, 8f, border)
        c.restore()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                rotationDeg = (rotationDeg + 90f) % 360f
                onRotationChanged?.invoke(rotationDeg)
                return true
            }
        }
        return super.onTouchEvent(e)
    }

    private fun decodeSampled(path: String, reqW: Int, reqH: Int): Bitmap {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        var sample = 1
        var halfH = opts.outHeight / 2; var halfW = opts.outWidth / 2
        while (halfH / sample >= max(1, reqH) && halfW / sample >= max(1, reqW)) sample *= 2
        val full = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(path, full) ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    }
}
