package br.com.qquadros.ui.canvas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.widget.FrameLayout
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.BoardWire
import br.com.qquadros.domain.model.CanvasTheme

object CanvasSnapshots {

    fun renderToBitmap(context: Context, scene: BoardScene, widthPx: Int = 1080, heightPx: Int = 1920): Bitmap {
        val view = BoardCanvasView(context)
        view.elements.clear(); view.elements.addAll(scene.elements)
        view.wires.clear(); view.wires.addAll(scene.wires)
        view.theme = scene.theme
        view.showGrid = scene.showGrid
        view.layout(0, 0, widthPx, heightPx)
        view.showContacts = false
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(if (scene.theme == CanvasTheme.LIGHT) Color.WHITE else 0xFF172333.toInt())
        view.draw(c)
        return bmp
    }
}
