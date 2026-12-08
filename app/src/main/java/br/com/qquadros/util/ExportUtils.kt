package br.com.qquadros.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.SceneCodec
import br.com.qquadros.ui.canvas.CanvasSnapshots
import java.io.File
import java.io.FileOutputStream

object ExportUtils {

    fun exportSceneImage(context: Context, scene: BoardScene, projectName: String): File {
        val bitmap = CanvasSnapshots.renderToBitmap(context, scene)
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "${projectName.ifBlank { "quadro" }}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        return file
    }

    fun exportSceneJson(scene: BoardScene, projectName: String): File {
        val json = SceneCodec.encode(scene)
        val dir = File(android.os.Environment.getExternalStorageDirectory(), "QQuadros").apply { mkdirs() }
        val file = File(dir, "${projectName.ifBlank { "quadro" }}_${System.currentTimeMillis()}.json")
        file.writeText(json)
        return file
    }

    fun importSceneJson(json: String): BoardScene = SceneCodec.decode(json)

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun generateQrBitmap(content: String, size: Int = 600): Bitmap {
        val writer = com.google.zxing.MultiFormatWriter()
        val matrix = writer.encode(content, com.google.zxing.BarcodeFormat.QR_CODE, size, size)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
        return bitmap
    }
}
