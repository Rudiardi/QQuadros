package br.com.qquadros.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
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
        val file = File(dir, "${safeFileName(projectName)}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        return file
    }

    /**
     * Exporta o JSON da cena para o cache e copia para a pasta Downloads pública.
     *
     * API 29+: MediaStore.Downloads (não exige permissão de armazenamento com
     * scoped storage). API 28: caminho legado. Se a cópia pública falhar, a
     * exportação continua válida — o arquivo permanece no cache e pode ser
     * compartilhado via FileProvider.
     */
    fun exportSceneJson(context: Context, scene: BoardScene, projectName: String): File {
        val json = SceneCodec.encode(scene)
        val fileName = "${safeFileName(projectName)}_${System.currentTimeMillis()}.json"
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(json)
        copyToPublicDownloads(context, file, fileName)
        return file
    }

    /** Remove caracteres inválidos para nomes de arquivo no Android. */
    private fun safeFileName(name: String): String =
        name.replace(Regex("[^A-Za-z0-9\\-_ ]"), "_").trim().ifBlank { "quadro" }

    private fun copyToPublicDownloads(context: Context, source: File, displayName: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/json")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
                resolver.openOutputStream(uri)?.use { out ->
                    source.inputStream().use { it.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                @Suppress("DEPRECATION")
                val publicDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "QQuadros"
                )
                publicDir.mkdirs()
                source.copyTo(File(publicDir, displayName), overwrite = true)
            }
        } catch (_: Exception) {
            // Silencioso de propósito: o arquivo no cache já atende o compartilhamento.
        }
    }

    /** Retorna null quando o JSON está corrompido ou em formato incompatível. */
    fun importSceneJson(json: String): BoardScene? = SceneCodec.decodeOrNull(json)

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    /**
     * Gera o bitmap do QR code; retorna null quando o conteúdo não cabe em um
     * QR único (evita crash por WriterException). Sets em bloco via setPixels,
     * ordens de magnitude mais rápido que setPixel por coordenada.
     */
    fun generateQrBitmap(content: String, size: Int = 600): Bitmap? {
        return try {
            val matrix = com.google.zxing.MultiFormatWriter()
                .encode(content, com.google.zxing.BarcodeFormat.QR_CODE, size, size)
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(size * size)
            for (y in 0 until size) {
                val offset = y * size
                for (x in 0 until size) {
                    pixels[offset + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
                }
            }
            bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
            bitmap
        } catch (_: Exception) {
            null
        }
    }
}
