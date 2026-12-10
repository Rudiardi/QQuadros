package br.com.qquadros.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import br.com.qquadros.domain.calc.CalculationReport
import br.com.qquadros.domain.calc.BomCalculator
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.SceneCodec
import br.com.qquadros.ui.canvas.CanvasSnapshots
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
        copyToPublicDownloads(context, file, fileName, "application/json")
        return file
    }


    data class BomLine(val description: String, val quantity: Double, val unit: String, val detail: String = "")

    fun exportCircuitsCsv(context: Context, scene: BoardScene, report: CalculationReport, projectName: String): File {
        val out = StringBuilder()
        fun row(vararg values: String) {
            out.append(values.joinToString(";") { value ->
                "\"" + value.replace("\"", "\"\"").replace("\n", " ") + "\""
            }).append("\r\n")
        }
        row("QQuadros - Lista de circuitos", projectName)
        row("Tensão", scene.voltage.toString() + " V", "Alimentação", scene.supplyType.title)
        row("LISTA DE CIRCUITOS")
        row("Nº", "Carga", "Potência (W)", "Fase", "IB (A)", "Disjuntor atual (A)", "Sugerido (A)", "Seção ampacidade (mm²)", "Seção queda (mm²)", "ΔV (%)", "Seção final (mm²)")
        report.circuits.forEach { circuit ->
            row(circuit.number.toString(), circuit.load.loadName.ifBlank { circuit.load.loadKind.title },
                circuit.powerW.toString(), circuit.load.phase.name, fmtCsv(circuit.designCurrentA),
                circuit.protection.ratedCurrent.toString(), circuit.suggestedBreakerA?.toString().orEmpty(),
                fmtCsv(circuit.ampacitySectionMm2), circuit.voltageDropSectionMm2?.let(::fmtCsv).orEmpty(),
                circuit.voltageDropPercent?.let(::fmtCsv).orEmpty(), fmtCsv(circuit.finalSectionMm2))
        }
        row()
        row("BOM - LISTA DE MATERIAIS")
        row("Descrição", "Quantidade", "Unidade", "Detalhes")
        buildBom(scene, report).forEach { item -> row(item.description, fmtCsv(item.quantity), item.unit, item.detail) }
        val name = "${safeFileName(projectName)}_circuitos_BOM_${System.currentTimeMillis()}.csv"
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, name)
        file.writeBytes(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + out.toString().toByteArray(Charsets.UTF_8))
        copyToPublicDownloads(context, file, name, "text/csv")
        return file
    }

    fun exportEngineeringPdf(context: Context, scene: BoardScene, report: CalculationReport, projectName: String): File {
        val document = PdfDocument()
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(26, 17, 75); textSize = 18f; typeface = Typeface.create("sans-serif", Typeface.BOLD) }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(35, 35, 50); textSize = 9f }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(115, 117, 138); textSize = 8f }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(225, 227, 236); strokeWidth = 0.8f }
        val date = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")).format(Date())
        var pageNumber = 1
        fun startPage() = document.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create())
        var page = startPage()
        var canvas = page.canvas
        canvas.drawText(projectName.take(60), 28f, 38f, titlePaint)
        canvas.drawText("QQuadros • Relatório técnico • $date", 28f, 56f, mutedPaint)
        canvas.drawText("Alimentação: ${scene.supplyType.title} • ${scene.voltage} V", 28f, 72f, bodyPaint)
        canvas.drawLine(28f, 84f, 567f, 84f, linePaint)
        val bitmap = CanvasSnapshots.renderToBitmap(context, scene)
        val imageBounds = RectF(28f, 102f, 567f, 810f)
        val scale = minOf(imageBounds.width() / bitmap.width, imageBounds.height() / bitmap.height)
        val imageWidth = bitmap.width * scale
        val imageHeight = bitmap.height * scale
        val destination = RectF(imageBounds.centerX() - imageWidth / 2f, imageBounds.centerY() - imageHeight / 2f,
            imageBounds.centerX() + imageWidth / 2f, imageBounds.centerY() + imageHeight / 2f)
        canvas.drawBitmap(bitmap, null, destination, Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true })
        bitmap.recycle()
        document.finishPage(page)

        // Folha vetorial: equivalência esquemática do quadro montado, separada da vista física.
        page = startPage()
        canvas = page.canvas
        val schematicTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(26, 17, 75); textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val symbolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK; style = Paint.Style.STROKE; strokeWidth = 1.6f
            strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }
        val symbolFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.FILL }
        val symbolText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK; textSize = 7f; textAlign = Paint.Align.CENTER
        }
        canvas.drawText("DIAGRAMA DE CONEXÕES DO QUADRO", 28f, 38f, schematicTitle)
        canvas.drawText("Representação esquemática vetorial • Símbolos simplificados com identificação na legenda",
            28f, 54f, mutedPaint)
        val drawable = scene.elements.filter { it.type != ElementType.RAIL }
        if (drawable.isNotEmpty()) {
            val minX = drawable.minOf { it.x }
            val minY = drawable.minOf { it.y }
            val maxX = drawable.maxOf { it.x + it.modules * BoardElement.MODULE_PX }
            val maxY = drawable.maxOf { it.y + BoardElement.HEIGHT_PX }
            val area = RectF(42f, 92f, 553f, 670f)
            val sx = area.width() / (maxX - minX).coerceAtLeast(1f)
            val sy = area.height() / (maxY - minY).coerceAtLeast(1f)
            val factor = minOf(sx, sy).coerceAtMost(1.8f)
            val drawW = (maxX - minX) * factor
            val drawH = (maxY - minY) * factor
            val originX = area.centerX() - drawW / 2f - minX * factor
            val originY = area.centerY() - drawH / 2f - minY * factor
            fun mapPoint(x: Double, y: Double) = (originX + x.toFloat() * factor) to (originY + y.toFloat() * factor)
            // Condutores primeiro: ficam por trás dos símbolos, com nós e terminações fiéis à cena.
            scene.wires.forEach { wire ->
                val from = scene.elements.firstOrNull { it.id == wire.fromId } ?: return@forEach
                val to = scene.elements.firstOrNull { it.id == wire.toId } ?: return@forEach
                val a = terminalXY(from, wire.fromContactIndex)
                val b = terminalXY(to, wire.toContactIndex)
                val p1 = mapPoint(a.first, a.second)
                val p2 = mapPoint(b.first, b.second)
                val wirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = runCatching { Color.parseColor(wire.color) }.getOrDefault(Color.BLACK)
                    style = Paint.Style.STROKE; strokeWidth = 1.1f; strokeCap = Paint.Cap.ROUND
                }
                val midX = (p1.first + p2.first) / 2f
                val path = android.graphics.Path().apply {
                    moveTo(p1.first, p1.second)
                    lineTo(midX, p1.second)
                    lineTo(midX, p2.second)
                    lineTo(p2.first, p2.second)
                }
                canvas.drawPath(path, wirePaint)
            }
            drawable.forEach { element ->
                val centerX = originX + (element.x + element.modules * BoardElement.MODULE_PX / 2f) * factor
                val centerY = originY + (element.y + BoardElement.HEIGHT_PX / 2f) * factor
                val w = (28f + (element.poles - 1).coerceAtLeast(0) * 5f).coerceAtMost(48f)
                val h = 34f
                val symbol = RectF(centerX - w / 2f, centerY - h / 2f, centerX + w / 2f, centerY + h / 2f)
                when {
                    element.type == ElementType.SOURCE -> {
                        canvas.drawCircle(centerX, centerY, 15f, symbolPaint)
                        canvas.drawText("~", centerX, centerY + 4f, schematicTitle.apply { textSize = 15f })
                        schematicTitle.textSize = 16f
                    }
                    element.type == ElementType.LOAD -> {
                        canvas.drawCircle(centerX, centerY, 15f, symbolPaint)
                        canvas.drawText("M", centerX, centerY + 3f, symbolText.apply { textSize = 10f })
                        symbolText.textSize = 7f
                    }
                    element.category.name == "BUSBARS" -> {
                        canvas.drawLine(centerX - w / 2f, centerY, centerX + w / 2f, centerY, symbolPaint)
                        for (n in 0 until element.terminalCount.coerceAtMost(6)) {
                            val tx = centerX - w / 2f + (n + .5f) * w / element.terminalCount.coerceAtMost(6)
                            canvas.drawLine(tx, centerY - 5f, tx, centerY + 5f, symbolPaint)
                        }
                    }
                    else -> {
                        canvas.drawRect(symbol, symbolPaint)
                        canvas.drawLine(centerX - w * .28f, centerY + 7f, centerX + w * .18f, centerY - 7f, symbolPaint)
                        canvas.drawCircle(centerX - w * .28f, centerY + 7f, 1.8f, symbolFill)
                        canvas.drawCircle(centerX + w * .18f, centerY - 7f, 1.8f, symbolPaint)
                        if (element.category.name == "RESIDUAL") {
                            canvas.drawCircle(centerX + w * .28f, centerY - 10f, 3f, symbolPaint)
                        }
                        if (element.category.name == "CONTACTORS" || element.category.name == "CONTROLS") {
                            canvas.drawCircle(centerX, centerY + 12f, 4f, symbolPaint)
                        }
                    }
                }
                val designation = element.label.ifBlank { element.kind?.title ?: element.type.name }
                canvas.drawText(designation.take(24), centerX, symbol.bottom + 11f, symbolText)
            }
        } else {
            canvas.drawText("Nenhum componente disponível para representar.", 42f, 100f, bodyPaint)
        }
        canvas.drawLine(28f, 704f, 567f, 704f, linePaint)
        canvas.drawText("LEGENDA: retângulo = dispositivo de proteção/comando; círculo M = motor/carga; ~ = alimentação; linha = condutor conectado.",
            28f, 720f, mutedPaint)
        canvas.drawText("Símbolos esquemáticos simplificados do QQuadros. Consulte a legenda e confira o projeto conforme normas aplicáveis.",
            28f, 734f, mutedPaint)
        canvas.drawText("Alimentação: ${scene.supplyType.title} • ${scene.voltage} V    Condutores representados conforme conexões cadastradas.",
            28f, 748f, mutedPaint)
        document.finishPage(page)

        page = startPage()
        canvas = page.canvas
        var y = 38f
        fun heading(text: String) {
            titlePaint.textSize = 14f
            canvas.drawText(text, 28f, y, titlePaint)
            y += 22f
        }
        fun ensureSpace(height: Float) {
            if (y + height > 810f) {
                document.finishPage(page)
                page = startPage()
                canvas = page.canvas
                y = 38f
                canvas.drawText("$projectName • Relatório técnico", 28f, 22f, mutedPaint)
            }
        }
        heading("Lista de circuitos")
        report.circuits.forEach { circuit ->
            ensureSpace(48f)
            bodyPaint.textSize = 10f
            bodyPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText("Circuito ${circuit.number} • ${circuit.load.loadName.ifBlank { circuit.load.loadKind.title }}", 28f, y, bodyPaint)
            y += 14f
            bodyPaint.textSize = 8f
            bodyPaint.typeface = Typeface.DEFAULT
            canvas.drawText("P=${circuit.powerW} W   IB=${fmtPdf(circuit.designCurrentA)} A   Proteção=${circuit.protection.ratedCurrent} A → ${circuit.suggestedBreakerA ?: "—"} A", 36f, y, bodyPaint)
            y += 12f
            canvas.drawText("Ampacidade=${fmtPdf(circuit.ampacitySectionMm2)} mm²   Queda=${circuit.voltageDropSectionMm2?.let { fmtPdf(it) + " mm²" } ?: "—"} / ${circuit.voltageDropPercent?.let { fmtPdf(it) + "%" } ?: "—"}   Final=${fmtPdf(circuit.finalSectionMm2)} mm²", 36f, y, bodyPaint)
            y += 10f
            canvas.drawLine(28f, y, 567f, y, linePaint)
            y += 8f
        }
        report.phaseBalance?.let { balance ->
            ensureSpace(48f)
            heading("Equilíbrio de fases")
            canvas.drawText("L1=${fmtPdf(balance.l1W)} W   L2=${fmtPdf(balance.l2W)} W   L3=${fmtPdf(balance.l3W)} W   Desequilíbrio=${fmtPdf(balance.imbalancePercent)}%", 28f, y, bodyPaint)
            y += 18f
        }
        ensureSpace(30f)
        heading("Lista de materiais (BOM)")
        buildBom(scene, report).forEach { item ->
            ensureSpace(24f)
            canvas.drawText(item.description.take(70), 28f, y, bodyPaint)
            canvas.drawText("${fmtPdf(item.quantity)} ${item.unit}   ${item.detail}".take(70), 330f, y, mutedPaint)
            y += 17f
        }
        if (report.disconnectedLoads.isNotEmpty()) {
            ensureSpace(30f)
            heading("Cargas desconectadas / sem proteção")
            report.disconnectedLoads.forEach { load ->
                ensureSpace(18f)
                canvas.drawText("• ${load.loadName.ifBlank { load.loadKind.title }} — ${load.loadPowerW ?: "potência não informada"} W", 28f, y, bodyPaint)
                y += 16f
            }
        }
        document.finishPage(page)
        val fileName = "${safeFileName(projectName)}_relatorio_${System.currentTimeMillis()}.pdf"
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    /** Renderiza a primeira página para a pré-visualização dentro do aplicativo. */
    fun renderPdfPreview(file: File, maxWidth: Int = 1100): Bitmap {
        val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        descriptor.use { fd ->
            PdfRenderer(fd).use { renderer ->
                val page = renderer.openPage(0)
                page.use {
                    val width = maxWidth.coerceAtLeast(400)
                    val height = (width.toFloat() * it.height / it.width).toInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    it.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    return bitmap
                }
            }
        }
    }

    /** Salva explicitamente o PDF em Downloads (MediaStore nas versões atuais). */
    fun savePdfToDownloads(context: Context, file: File) {
        copyToPublicDownloads(context, file, file.name, "application/pdf")
    }

    private fun buildBom(scene: BoardScene, report: CalculationReport): List<BomLine> =
        BomCalculator.calculate(scene, report).map { BomLine(it.description, it.quantity, it.unit, it.detail) }

    private fun terminalXY(element: br.com.qquadros.domain.model.BoardElement, contact: Int): Pair<Double, Double> {
        val poles = element.poles.coerceIn(1, 8)
        val pole = (contact / 2).coerceIn(0, poles - 1)
        val x = element.x + (pole + 0.5) * (element.modules * BoardElement.MODULE_PX / poles)
        val y = element.y + if (contact % 2 == 0) 8.0 else 74.0
        return x.toDouble() to y.toDouble()
    }
    private fun distance(x1: Double, y1: Double, x2: Double, y2: Double): Double {
        val dx = x2 - x1
        val dy = y2 - y1
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }
    private fun fmtCsv(value: Double): String = String.format(Locale("pt", "BR"), "%.2f", value)
    private fun fmtPdf(value: Double): String = String.format(Locale("pt", "BR"), "%.2f", value)

    /** Remove caracteres inválidos para nomes de arquivo no Android. */
    private fun safeFileName(name: String): String =
        name.replace(Regex("[^A-Za-z0-9\\-_ ]"), "_").trim().ifBlank { "quadro" }

    private fun copyToPublicDownloads(context: Context, source: File, displayName: String, mimeType: String = "application/json") {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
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
