package br.com.qquadros.ui.canvas

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.CanvasTheme
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.LoadKind
import br.com.qquadros.domain.model.SupplyType
import kotlin.math.max

/** Desenhos vetoriais individuais para os componentes elétricos do quadro. */
object DeviceVectorRenderer {
        private const val RED = 0xFFD52B36.toInt()
    private const val INK = 0xFF202A33.toInt()

    fun previewBitmap(kind: DeviceKind): Bitmap {
        val width = max(1, kind.modules) * 40
        val bitmap = Bitmap.createBitmap(width, 184, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        draw(canvas, BoardElement(kind = kind, poles = kind.poles, ratedCurrent = kind.ratedCurrent),
            RectF(0f, 0f, width.toFloat(), 184f), CanvasTheme.LIGHT, INK)
        return bitmap
    }

    fun draw(canvas: Canvas, e: BoardElement, r: RectF, theme: CanvasTheme, textColor: Int) {
        // Grade interna normalizada; a caixa externa usa 40x184 px por módulo DIN.
        val logicalWidth = max(1, e.modules) * 52f
        // Fonte e carga usam a mesma malha geométrica 52x82 dos dispositivos
        // DIN; o Canvas externo aplica a altura física comum de 184 px.
        val logicalHeight = when {
            e.type == ElementType.DEVICE && e.category == DeviceCategory.BUSBARS && e.kind?.name?.startsWith("BUSBAR_COMB") == true -> 26f
            e.type == ElementType.DEVICE && e.poles <= 6 && (e.kind == DeviceKind.BUSBAR_NEUTRAL || e.kind == DeviceKind.BUSBAR_GROUND) -> 38f
            else -> 82f
        }
        canvas.save()
        canvas.translate(r.left, r.top)
        canvas.scale(r.width() / logicalWidth, r.height() / logicalHeight)
        val local = RectF(0f, 0f, logicalWidth, logicalHeight)
        when (e.type) {
            ElementType.RAIL -> drawRail(canvas, local)
            ElementType.MARKING -> drawMarking(canvas, e, local)
            ElementType.TEXT_LABEL -> drawTextLabel(canvas, e, local, textColor)
            ElementType.CUSTOM_DEVICE -> drawCustom(canvas, e, local)
            ElementType.DISTRIBUTION_BLOCK -> drawDistributionBlock(canvas, e, local)
            ElementType.LOAD -> drawLoad(canvas, e, local)
            ElementType.SOURCE -> drawSource(canvas, e, local)
            ElementType.BUSBAR -> drawBusbar(canvas, e, local)
            ElementType.DEVICE -> when (e.category) {
                DeviceCategory.BREAKERS -> if (e.kind?.name?.startsWith("SWITCH_DISC") == true) drawSwitchDisconnector(canvas, e, local) else drawBreaker(canvas, e, local)
                DeviceCategory.RESIDUAL -> drawResidual(canvas, e, local)
                DeviceCategory.SURGE -> drawSurge(canvas, e, local)
                DeviceCategory.CONTACTORS -> drawContactor(canvas, e, local)
                DeviceCategory.CONTROLS -> drawControlDevice(canvas, e, local)
                DeviceCategory.METERS -> drawMeter(canvas, e, local)
                DeviceCategory.INDICATORS -> if (e.kind?.name == "VOLTMETER" || e.kind?.name == "AMMETER") drawMeter(canvas, e, local) else drawIndicator(canvas, e, local)
                DeviceCategory.BUSBARS -> if (e.kind?.name == "DISTRIBUTION_BLOCK") drawDistributionBlock(canvas, e, local) else drawBusbar(canvas, e, local)
                DeviceCategory.RAILS -> drawRail(canvas, local)
                else -> drawAccessory(canvas, e, local, textColor)
            }
        }
        canvas.restore()
    }

    private fun drawSource(canvas: Canvas, e: BoardElement, r: RectF) {
        body(canvas, r, 4f, 0xFFF3F6F8.toInt())
        val poles = e.poles.coerceIn(2, 4)
        val cell = r.width() / poles
        for (i in 0 until poles) {
            val left = r.left + i * cell
            val right = left + cell
            val cx = (left + right) / 2f
            if (i > 0) {
                canvas.drawLine(left, r.top + 4f, left, r.bottom - 4f, stroke(0xFFB7C0C7.toInt(), 1.1f))
                canvas.drawLine(left + 2f, r.top + 5f, left + 2f, r.bottom - 5f, stroke(Color.WHITE, .8f))
            }
            canvas.drawRoundRect(RectF(left + 4f, r.top + 3f, right - 4f, r.top + 15f), 2f, 2f, fill(0xFFE0E4E7.toInt()))
            canvas.drawRoundRect(RectF(left + 4f, r.bottom - 15f, right - 4f, r.bottom - 3f), 2f, 2f, fill(0xFFE0E4E7.toInt()))
            screw(canvas, cx, r.top + 8f, 4.1f)
            screw(canvas, cx, r.bottom - 8f, 4.1f)
            terminal(canvas, cx, r.top + 8f, 3.5f)
            terminal(canvas, cx, r.bottom - 8f, 3.5f)
        }

        label(canvas, "REDE", r.centerX(), r.top + 22f, 9f, 0xFF26364A.toInt(), true, r.width() - 14f)
        val cx = r.centerX()
        val cy = r.top + 43f
        hardwareOval(canvas, cx - 17f, cy, 10f, fill(0xFFE7F1FF.toInt()))
        val bolt = scaledPath(listOf(
            cx * GEOMETRY_SCALE_X - 2f to cy * GEOMETRY_SCALE_Y - 7f,
            cx * GEOMETRY_SCALE_X - 7f to cy * GEOMETRY_SCALE_Y + 1f,
            cx * GEOMETRY_SCALE_X - 3f to cy * GEOMETRY_SCALE_Y + 1f,
            cx * GEOMETRY_SCALE_X - 5f to cy * GEOMETRY_SCALE_Y + 7f,
            cx * GEOMETRY_SCALE_X to cy * GEOMETRY_SCALE_Y - 2f,
            cx * GEOMETRY_SCALE_X - 4f to cy * GEOMETRY_SCALE_Y - 2f
        ), close = true)
        canvas.drawPath(bolt, fill(0xFF2563EB.toInt()))
        label(canvas, "${e.sourceVoltage} V", cx + 9f, r.top + 46f, 9.5f, 0xFF174EA6.toInt(), true, r.width() * .48f)

        val chip = RectF(r.left + 13f, r.bottom - 14f, r.right - 13f, r.bottom - 2f)
        canvas.drawRoundRect(chip, 5f, 5f, fill(0xFFE7EEF5.toInt()))
        canvas.drawRoundRect(chip, 5f, 5f, stroke(0xFFD2DCE5.toInt(), .8f))
        label(canvas, if (e.sourceSupplyType == SupplyType.THREE_PHASE) "3F + N" else "F + N",
            cx, r.bottom - 4f, 7.2f, 0xFF34465A.toInt(), true, chip.width() - 6f)
    }

    private fun drawLoad(canvas: Canvas, e: BoardElement, r: RectF) {
        body(canvas, r, 4f, 0xFFF4F6F8.toInt())
        val accent = when (e.loadKind) {
            LoadKind.LIGHTING -> 0xFFD69A27.toInt()
            LoadKind.OUTLETS -> 0xFF2875C7.toInt()
            LoadKind.SHOWER -> 0xFFD52B36.toInt()
            LoadKind.AIR_CONDITIONER -> 0xFF37A0C9.toInt()
            LoadKind.MOTOR -> 0xFF26966A.toInt()
            LoadKind.OTHER -> 0xFF7A8791.toInt()
        }
        val poles = e.poles.coerceIn(1, 4)
        val cell = r.width() / poles
        for (i in 0 until poles) {
            val left = r.left + i * cell
            val right = left + cell
            val terminalX = (left + right) / 2f
            if (i > 0) canvas.drawLine(left, r.top + 4f, left, r.bottom - 4f, stroke(0xFFB7C0C7.toInt(), 1f))
            canvas.drawRoundRect(RectF(left + 4f, r.top + 3f, right - 4f, r.top + 15f), 2f, 2f, fill(0xFFE0E4E7.toInt()))
            canvas.drawRoundRect(RectF(left + 4f, r.bottom - 15f, right - 4f, r.bottom - 3f), 2f, 2f, fill(0xFFE0E4E7.toInt()))
            screw(canvas, terminalX, r.top + 8f, 4f)
            screw(canvas, terminalX, r.bottom - 8f, 4f)
            terminal(canvas, terminalX, r.top + 8f, 3.5f)
            terminal(canvas, terminalX, r.bottom - 8f, 3.5f)
        }

        canvas.drawRoundRect(
            RectF(r.left + 2f, r.top + 17f, r.left + 6f, r.bottom - 17f),
            2f, 2f, fill(accent)
        )
        val cx = r.centerX()
        val cy = r.top + 34f
        val iconPaint = stroke(accent, 2f).apply {
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        hardwareOval(canvas, cx, cy, 13f, fill((accent and 0x00FFFFFF) or (0x20 shl 24)))
        when (e.loadKind) {
            LoadKind.LIGHTING -> {
                hardwareOval(canvas, cx, cy - 1f, 6f, iconPaint)
                drawScaledLine(canvas, cx - 3f, cy - 3f, cx + 3f, cy + 3f, iconPaint)
                drawScaledLine(canvas, cx + 3f, cy - 3f, cx - 3f, cy + 3f, iconPaint)
                drawScaledLine(canvas, cx - 3f, cy + 5f, cx + 3f, cy + 5f, iconPaint)
                drawScaledLine(canvas, cx - 2f, cy + 8f, cx + 2f, cy + 8f, iconPaint)
                drawScaledLine(canvas, cx, cy - 12f, cx, cy - 9f, iconPaint)
                drawScaledLine(canvas, cx - 9f, cy - 7f, cx - 7f, cy - 5f, iconPaint)
                drawScaledLine(canvas, cx + 9f, cy - 7f, cx + 7f, cy - 5f, iconPaint)
            }
            LoadKind.OUTLETS -> {
                hardwareOval(canvas, cx, cy, 7f, iconPaint)
                hardwareOval(canvas, cx - 2.5f, cy - 1.5f, 1.25f, fill(accent))
                hardwareOval(canvas, cx + 2.5f, cy - 1.5f, 1.25f, fill(accent))
                drawScaledLine(canvas, cx, cy + 2f, cx, cy + 5f, iconPaint)
            }
            LoadKind.SHOWER -> {
                drawScaledLine(canvas, cx - 7f, cy - 5f, cx + 5f, cy - 5f, iconPaint)
                drawScaledLine(canvas, cx + 5f, cy - 5f, cx + 7f, cy + 1f, iconPaint)
                drawScaledLine(canvas, cx - 7f, cy - 5f, cx - 7f, cy, iconPaint)
                for (i in -2..2) drawScaledLine(canvas, cx + i * 2.7f, cy + 3f, cx + i * 2.7f, cy + 9f, iconPaint)
            }
            LoadKind.AIR_CONDITIONER -> {
                drawScaledRect(canvas, cx - 9f, cy - 6f, cx + 9f, cy + 5f, iconPaint)
                for (i in -1..1) drawScaledLine(canvas, cx + i * 5f, cy - 3f, cx + i * 5f, cy + 2f, iconPaint)
                drawScaledLine(canvas, cx - 5f, cy + 8f, cx + 5f, cy + 8f, iconPaint)
            }
            LoadKind.MOTOR -> {
                hardwareOval(canvas, cx, cy, 8f, iconPaint)
                val motorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accent; textSize = 11f; textAlign = Paint.Align.CENTER
                    typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
                }
                drawHorizontalText(canvas, "M", cx, cy + 4f, motorPaint, 12f)
            }
            LoadKind.OTHER -> {
                drawScaledRect(canvas, cx - 7f, cy - 5f, cx + 7f, cy + 7f, iconPaint)
                drawScaledLine(canvas, cx - 3f, cy - 5f, cx - 3f, cy - 10f, iconPaint)
                drawScaledLine(canvas, cx + 3f, cy - 5f, cx + 3f, cy - 10f, iconPaint)
                drawScaledLine(canvas, cx, cy + 7f, cx, cy + 11f, iconPaint)
            }
        }

        val title = e.loadName.ifBlank { e.label.ifBlank { e.loadKind.title } }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF202A33.toInt()
            textSize = 8.2f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
        }
        val maxWidth = r.width() - 14f
        var fitted = title
        while (fitted.isNotEmpty() && titlePaint.measureText(fitted) > maxWidth) fitted = fitted.dropLast(1)
        if (fitted != title && fitted.length > 2) fitted = fitted.dropLast(1) + "…"
        drawHorizontalText(canvas, fitted, cx, r.top + 58f, titlePaint, maxWidth)

        val powerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF174EA6.toInt()
            textSize = 7.5f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
        }
        drawHorizontalText(canvas, e.loadPowerW?.let { "$it W" } ?: "Pendente",
            cx, r.top + 69f, powerPaint, maxWidth)
        label(canvas, "CARGA", cx, r.bottom - 1.5f, 6.5f, 0xFF52616D.toInt(), true, maxWidth)
    }

    private fun drawScaledLine(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, paint: Paint) {
        // Os pontos de entrada usam centro lógico e deslocamentos visuais;
        // preserva o centro após a escala e neutraliza a deformação do vetor.
        val centerX = (x1 + x2) * .5f * GEOMETRY_SCALE_X
        val centerY = (y1 + y2) * .5f * GEOMETRY_SCALE_Y
        val halfX = (x2 - x1) * .5f
        val halfY = (y2 - y1) * .5f
        canvas.drawPath(scaledPath(listOf(
            (centerX - halfX) to (centerY - halfY),
            (centerX + halfX) to (centerY + halfY)
        )), paint)
    }

    private fun drawScaledRect(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, paint: Paint) {
        val centerX = (left + right) * .5f * GEOMETRY_SCALE_X
        val centerY = (top + bottom) * .5f * GEOMETRY_SCALE_Y
        val halfWidth = (right - left) * .5f
        val halfHeight = (bottom - top) * .5f
        canvas.drawPath(scaledPath(listOf(
            (centerX - halfWidth) to (centerY - halfHeight),
            (centerX + halfWidth) to (centerY - halfHeight),
            (centerX + halfWidth) to (centerY + halfHeight),
            (centerX - halfWidth) to (centerY + halfHeight)
        ), close = true), paint)
    }

    /** Os pontos recebidos estão em coordenadas visuais; pré-distorce cada vértice. */
    private fun scaledPath(points: List<Pair<Float, Float>>, close: Boolean = false): Path {
        val path = Path()
        if (points.isEmpty()) return path
        val first = DeviceGeometryMath.preDistort(points.first().first, points.first().second)
        path.moveTo(first.first, first.second)
        points.drop(1).forEach { point ->
            val corrected = DeviceGeometryMath.preDistort(point.first, point.second)
            path.lineTo(corrected.first, corrected.second)
        }
        if (close) path.close()
        return path
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; this.color = color }
    private fun stroke(color: Int, width: Float = 1.5f) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = width; this.color = color
    }

    private fun body(canvas: Canvas, r: RectF, radius: Float = 4f, baseColor: Int = Color.WHITE) {
        val p = fill(Color.WHITE)
        p.shader = LinearGradient(r.left, r.top, r.right, r.bottom,
            intArrayOf(lighten(baseColor, .18f), baseColor, darken(baseColor, .10f)), null, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(r, radius, radius, p)
        p.shader = null
        canvas.drawRoundRect(r, radius, radius, stroke(0xFF65717B.toInt(), 1.8f))
        canvas.drawLine(r.left + 3f, r.top + 2f, r.right - 3f, r.top + 2f, stroke(Color.WHITE, 1f))
    }

    private fun lighten(color: Int, amount: Float): Int = Color.rgb(
        (Color.red(color) + (255 - Color.red(color)) * amount).toInt().coerceIn(0, 255),
        (Color.green(color) + (255 - Color.green(color)) * amount).toInt().coerceIn(0, 255),
        (Color.blue(color) + (255 - Color.blue(color)) * amount).toInt().coerceIn(0, 255)
    )

    private fun darken(color: Int, amount: Float): Int = Color.rgb(
        (Color.red(color) * (1f - amount)).toInt().coerceIn(0, 255),
        (Color.green(color) * (1f - amount)).toInt().coerceIn(0, 255),
        (Color.blue(color) * (1f - amount)).toInt().coerceIn(0, 255)
    )

    private fun deviceColor(e: BoardElement, fallback: Int): Int =
        runCatching { Color.parseColor(e.color) }.getOrDefault(fallback)

    // O Canvas usa uma transformação não uniforme para respeitar 40x184 por módulo.
    // Compensamos os raios para parafusos e bornes continuarem circulares na tela.
    private fun hardwareOval(canvas: Canvas, x: Float, y: Float, radius: Float, paint: Paint) {
        val rx = radius / DeviceGeometryMath.SCALE_X
        val ry = radius / DeviceGeometryMath.SCALE_Y
        canvas.drawOval(RectF(x - rx, y - ry, x + rx, y + ry), paint)
    }

    private fun screw(canvas: Canvas, x: Float, y: Float, radius: Float = 5f) {
        hardwareOval(canvas, x, y, radius, fill(0xFF66727C.toInt()))
        hardwareOval(canvas, x, y, radius - 1f, fill(0xFFCAD0D5.toInt()))
        hardwareOval(canvas, x, y, radius - 1f, stroke(0xFF59636B.toInt(), .9f))
        val dx = radius * .52f / DeviceGeometryMath.SCALE_X
        val dy = radius * .52f / DeviceGeometryMath.SCALE_Y
        val p = stroke(0xFF46515A.toInt(), 1.3f)
        canvas.drawLine(x - dx, y - dy, x + dx, y + dy, p)
        canvas.drawLine(x - dx, y + dy, x + dx, y - dy, p)
        hardwareOval(canvas, x, y, 1f, fill(0xFF66727C.toInt()))
    }

    private fun terminal(canvas: Canvas, x: Float, y: Float, radius: Float = 5.3f) {
        hardwareOval(canvas, x, y, radius + 1f, fill(0xFF626D75.toInt()))
        hardwareOval(canvas, x, y, radius, fill(0xFF222A30.toInt()))
        hardwareOval(canvas, x, y, radius - 1.4f, fill(0xFF89949C.toInt()))
        val half = radius * .48f / (40f / 52f)
        canvas.drawLine(x - half, y, x + half, y, stroke(0xFF303940.toInt(), 1.2f))
    }

    // A geometria dos dispositivos usa escala não uniforme (40/52 no eixo X
    // e 184/82 no eixo Y). O texto precisa neutralizar essa escala para que
    // a fonte mantenha proporções normais na tela.
    private const val GEOMETRY_SCALE_X = DeviceGeometryMath.SCALE_X
    private const val GEOMETRY_SCALE_Y = DeviceGeometryMath.SCALE_Y

    private fun drawHorizontalText(
        canvas: Canvas,
        value: String,
        x: Float,
        baseline: Float,
        paint: Paint,
        maxWidth: Float = Float.MAX_VALUE
    ) {
        if (value.isBlank()) return
        val text = value.trim()
        val fittedPaint = Paint(paint)
        val measuredWidth = fittedPaint.measureText(text)
        if (measuredWidth > maxWidth && maxWidth > 0f) {
            fittedPaint.textSize *= maxWidth / measuredWidth
        }
        canvas.save()
        canvas.scale(1f / GEOMETRY_SCALE_X, 1f / GEOMETRY_SCALE_Y, x, baseline)
        canvas.drawText(text, x, baseline, fittedPaint)
        canvas.restore()
    }

    private fun label(
        canvas: Canvas,
        value: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int = INK,
        bold: Boolean = true,
        maxWidth: Float = 48f
    ) {
        if (value.isBlank()) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            textAlign = Paint.Align.CENTER
            typeface = if (bold) Typeface.create("sans-serif-condensed", Typeface.BOLD)
                else Typeface.create("sans-serif", Typeface.NORMAL)
        }
        drawHorizontalText(canvas, value.take(22), x, y, p, maxWidth)
    }

    private fun drawRail(canvas: Canvas, r: RectF) {
        val metal = fill(0xFF9EA8B0.toInt())
        metal.shader = LinearGradient(r.left, r.top, r.left, r.bottom,
            intArrayOf(0xFFE6E9EC.toInt(), 0xFF8B969F.toInt(), 0xFFBEC5CA.toInt()), null, Shader.TileMode.CLAMP)
        val body = RectF(r.left, r.centerY() - 11f, r.right, r.centerY() + 11f)
        canvas.drawRoundRect(body, 2f, 2f, metal)
        canvas.drawRect(r.left, r.centerY() - 15f, r.right, r.centerY() - 10f, metal)
        canvas.drawRect(r.left, r.centerY() + 10f, r.right, r.centerY() + 15f, metal)
        metal.shader = null
        var x = r.left + 5f
        while (x + 28f < r.right) {
            val hole = RectF(x, r.centerY() - 5f, x + 28f, r.centerY() + 5f)
            canvas.drawRoundRect(hole, 4f, 4f, fill(0xFF252B30.toInt()))
            canvas.drawRoundRect(RectF(hole.left + 2f, hole.top + 1f, hole.right - 2f, hole.bottom - 1f), 3f, 3f, fill(0xFF4C555C.toInt()))
            x += 52f
        }
        canvas.drawLine(r.left, r.centerY() - 14f, r.right, r.centerY() - 14f, stroke(0xFFE9ECEF.toInt(), 1f))
    }

    private fun drawBreaker(canvas: Canvas, e: BoardElement, r: RectF) {
        val poles = e.poles.coerceIn(1, 4)
        val cell = r.width() / poles
        body(canvas, r, baseColor = deviceColor(e, 0xFFF4F6F8.toInt()))
        for (i in 0 until poles) {
            val left = r.left + i * cell
            val right = left + cell
            val cx = (left + right) / 2f
            if (i > 0) {
                canvas.drawLine(left, r.top + 4f, left, r.bottom - 4f, stroke(0xFFB7C0C7.toInt(), 1.1f))
                canvas.drawLine(left + 2f, r.top + 5f, left + 2f, r.bottom - 5f, stroke(Color.WHITE, .8f))
            }
            // Rebaixos de acesso aos bornes e parafusos metálicos.
            val shroudTop = RectF(left + 4f, r.top + 3f, right - 4f, r.top + 15f)
            val shroudBottom = RectF(left + 4f, r.bottom - 15f, right - 4f, r.bottom - 3f)
            canvas.drawRoundRect(shroudTop, 2f, 2f, fill(0xFFE0E4E7.toInt()))
            canvas.drawRoundRect(shroudBottom, 2f, 2f, fill(0xFFE0E4E7.toInt()))
            screw(canvas, cx, r.top + 8f, 4.2f)
            screw(canvas, cx, r.bottom - 8f, 4.2f)
            canvas.drawRoundRect(RectF(left + 4f, r.top + 18f, right - 4f, r.top + 29f), 2f, 2f, fill(0xFF343D45.toInt()))
            val poleLabel = when {
                e.kind?.name?.contains("1PN") == true && i == 1 -> "N"
                e.poles == 4 && i == 3 -> "N"
                else -> "L" + (i + 1)
            }
            label(canvas, poleLabel, cx, r.top + 26f, 6.2f, Color.WHITE)
            // Etiqueta técnica gravada no frontal.
            canvas.drawRoundRect(RectF(left + 5f, r.top + 32f, right - 5f, r.top + 43f), 1.5f, 1.5f, fill(0xFFE5E8EA.toInt()))
            label(canvas, e.tripCurve.name + e.ratedCurrent, cx, r.top + 40f, if (cell < 48f) 8f else 10f)
            label(canvas, "230/400V  6kA", cx, r.top + 47f, 4.8f, 0xFF66727B.toInt(), false)
            val leverW = (cell * .43f).coerceAtLeast(13f)
            val lever = RectF(cx - leverW / 2f, r.top + 54f, cx + leverW / 2f, r.top + 73f)
            canvas.drawRoundRect(RectF(lever.left - 2.5f, lever.top - 2f, lever.right + 2.5f, lever.bottom + 2f), 4f, 4f, fill(0xFFB8C0C6.toInt()))
            canvas.drawRoundRect(lever, 3f, 3f, fill(0xFF252D34.toInt()))
            canvas.drawRoundRect(RectF(lever.left + 2f, lever.top + 2f, lever.right - 2f, lever.top + 7f), 2f, 2f, fill(0xFF75818A.toInt()))
            canvas.drawLine(lever.left + 3f, lever.top + 10f, lever.right - 3f, lever.top + 10f, stroke(0xFF9BA4AA.toInt(), .8f))
            label(canvas, "I  ON", cx, r.bottom - 1.5f, 5.5f, 0xFF45515A.toInt(), false)
        }
        canvas.drawRoundRect(RectF(r.left + 2f, r.top + 2f, r.right - 2f, r.bottom - 2f), 3f, 3f, stroke(0xFF87919A.toInt(), .7f))
    }

    private fun drawSwitchDisconnector(canvas: Canvas, e: BoardElement, r: RectF) {
        body(canvas, r, 4f, deviceColor(e, 0xFFF2F4F5.toInt()))
        val poles = e.poles.coerceIn(1, 4)
        val cell = r.width() / poles
        for (i in 0 until poles) {
            val cx = r.left + (i + .5f) * cell
            terminal(canvas, cx, r.top + 8f, 5f)
            terminal(canvas, cx, r.bottom - 8f, 5f)
            canvas.drawRoundRect(RectF(cx - 10f, r.top + 25f, cx + 10f, r.bottom - 19f), 4f, 4f, fill(0xFF303941.toInt()))
            canvas.drawRoundRect(RectF(cx - 7f, r.top + 29f, cx + 7f, r.centerY() + 8f), 3f, 3f, fill(0xFFDA3038.toInt()))
            label(canvas, if (i == 0) "I" else "O", cx, r.top + 19f, 7f, 0xFF3E4951.toInt())
            if (i > 0) canvas.drawLine(r.left + i * cell, r.top + 4f, r.left + i * cell, r.bottom - 4f, stroke(0xFFBBC3C9.toInt(), 1f))
        }
        label(canvas, "SECCIONADOR", r.centerX(), r.bottom - 2f, 6f, 0xFF4B5760.toInt())
    }

    private fun drawResidual(canvas: Canvas, e: BoardElement, r: RectF) {
        body(canvas, r, 4f, deviceColor(e, 0xFFF4F6F8.toInt()))
        val poles = e.poles.coerceIn(2, 4)
        val cell = r.width() / poles
        for (i in 0 until poles) {
            val cx = r.left + (i + .5f) * cell
            terminal(canvas, cx, r.top + 8f, 5f)
            terminal(canvas, cx, r.bottom - 8f, 5f)
            if (i > 0) canvas.drawLine(r.left + i * cell, r.top + 4f, r.left + i * cell, r.bottom - 4f, stroke(0xFFBBC3C9.toInt(), 1f))
        }
        canvas.drawRect(r.left + 3f, r.top + 18f, r.right - 3f, r.top + 27f, fill(RED))
        label(canvas, if (e.kind?.name?.startsWith("RCBO") == true) "RCBO" else "RCCB", r.centerX(), r.top + 25f, 7f, Color.WHITE)
        label(canvas, e.ratedCurrent.toString() + "A  " + e.rcdType.name, r.centerX(), r.top + 37f, 8f)
        if (e.kind?.name?.startsWith("AFDD") == true) {
            val ax = r.centerX()
            hardwareOval(canvas, ax, r.centerY() + 5f, 10f, stroke(0xFFB56B24.toInt(), 1.5f))
            canvas.drawLine(ax - 7f, r.centerY() - 2f, ax + 7f, r.centerY() + 12f, stroke(0xFFB56B24.toInt(), 1.5f))
            label(canvas, "ARC", ax, r.bottom - 16f, 6f, 0xFF8A561F.toInt())
        }
        val bx = r.left + 17f
        hardwareOval(canvas, bx, r.centerY() + 7f, 8f, fill(0xFF1769AA.toInt()))
        hardwareOval(canvas, bx, r.centerY() + 7f, 8f, stroke(0xFF0D4779.toInt(), 1f))
        label(canvas, "T", bx, r.centerY() + 10f, 9f, Color.WHITE)
        label(canvas, "TEST", bx + 20f, r.centerY() + 10f, 6f, 0xFF53616B.toInt())
        val cx = r.right - 17f
        canvas.drawRoundRect(RectF(cx - 7f, r.centerY() - 2f, cx + 7f, r.centerY() + 20f), 3f, 3f, fill(0xFF25313A.toInt()))
        canvas.drawRoundRect(RectF(cx - 5f, r.centerY() - 1f, cx + 5f, r.centerY() + 6f), 2f, 2f, fill(0xFF89949C.toInt()))
        label(canvas, e.sensitivityMa.toString() + "mA", r.centerX(), r.bottom - 16f, 7f, 0xFF4A5660.toInt())
    }

    private fun drawSurge(canvas: Canvas, e: BoardElement, r: RectF) {
        val poles = e.poles.coerceIn(1, 4)
        val cell = r.width() / poles
        body(canvas, r, 3f, RED)
        for (i in 0 until poles) {
            val left = r.left + i * cell
            val cx = left + cell / 2f
            if (i > 0) canvas.drawLine(left, r.top + 3f, left, r.bottom - 3f, stroke(0xFFB6C0C7.toInt(), 1f))
            terminal(canvas, cx, r.top + 8f, 4.7f)
            terminal(canvas, cx, r.bottom - 8f, 4.7f)
            val capColor = when (i) { 0 -> 0xFFFFE1E3.toInt(); 1 -> 0xFFFFCDD2.toInt(); 2 -> 0xFFEF9A9A.toInt(); else -> 0xFFFFD6D9.toInt() }
            val cap = RectF(left + 4f, r.top + 18f, left + cell - 4f, r.bottom - 16f)
            canvas.drawRoundRect(cap, 3f, 3f, fill(capColor))
            canvas.drawRoundRect(cap, 3f, 3f, stroke(0xFF65727B.toInt(), 1f))
            // Cartucho substituível e sua linha de extração.
            canvas.drawLine(cap.left + 2f, cap.top + 4f, cap.right - 2f, cap.top + 4f, stroke(0xFF9BA5AC.toInt(), 1f))
            canvas.drawRoundRect(RectF(cap.left + 3f, cap.top + 9f, cap.right - 3f, cap.top + 25f), 2f, 2f, fill(0xFF252D33.toInt()))
            val status = if (e.label.contains("FIM", true) || e.label.contains("FALHA", true)) 0xFFE23C43.toInt() else 0xFF35A85B.toInt()
            canvas.drawRoundRect(RectF(cap.left + 5f, cap.top + 11f, cap.right - 5f, cap.top + 23f), 1.5f, 1.5f, fill(status))
            label(canvas, if (i == poles - 1 && poles > 1) "N" else "L" + (i + 1), cx, r.bottom - 19f, 6f, 0xFF3C4850.toInt())
            label(canvas, "T2", cx, cap.bottom - 3f, 5f, 0xFF53616B.toInt(), false)
        }
        label(canvas, "DPS", r.centerX(), r.top + 15f, 7f, Color.WHITE)
        label(canvas, "Up " + e.upVoltage + "V", r.centerX(), r.bottom - 2f, 6f, 0xFF7A1119.toInt(), false)
    }

    private fun drawContactor(canvas: Canvas, e: BoardElement, r: RectF) {
        body(canvas, r, 3f)
        val poles = e.poles.coerceIn(1, 4)
        val cell = r.width() / poles
        label(canvas, "CONTACTOR", r.centerX(), r.top + 11f, 7f)
        // Ranhuras de ventilação moldadas na tampa frontal.
        for (i in 0..3) {
            val yy = r.top + 20f + i * 4f
            canvas.drawLine(r.left + 4f, yy, r.left + 12f, yy, stroke(0xFF9AA4AB.toInt(), 1.2f))
            canvas.drawLine(r.right - 12f, yy, r.right - 4f, yy, stroke(0xFF9AA4AB.toInt(), 1.2f))
        }
        for (i in 0 until poles) {
            val cx = r.left + (i + .5f) * cell
            terminal(canvas, cx, r.top + 8f, 4.6f)
            terminal(canvas, cx, r.bottom - 8f, 4.6f)
            label(canvas, "L" + (i + 1), cx, r.top + 19f, 5.5f, 0xFF59656E.toInt(), false)
            label(canvas, "T" + (i + 1), cx, r.bottom - 17f, 5.5f, 0xFF59656E.toInt(), false)
            val path = Path().apply {
                moveTo(cx - 7f, r.top + 27f); lineTo(cx - 7f, r.centerY() - 4f)
                lineTo(cx + 7f, r.centerY() + 4f); lineTo(cx + 7f, r.bottom - 27f)
            }
            canvas.drawPath(path, stroke(0xFF37434C.toInt(), 1.2f))
            hardwareOval(canvas, cx - 7f, r.top + 27f, 2f, fill(0xFF37434C.toInt()))
            hardwareOval(canvas, cx + 7f, r.bottom - 27f, 2f, fill(0xFF37434C.toInt()))
        }
        canvas.drawRoundRect(RectF(r.centerX() - 13f, r.centerY() - 11f, r.centerX() + 13f, r.centerY() + 11f), 3f, 3f, fill(0xFFE2E6E9.toInt()))
        canvas.drawRoundRect(RectF(r.centerX() - 13f, r.centerY() - 11f, r.centerX() + 13f, r.centerY() + 11f), 3f, 3f, stroke(0xFF6C7780.toInt()))
        label(canvas, "A1", r.left + 9f, r.top + 17f, 5.5f)
        label(canvas, "A2", r.right - 9f, r.bottom - 17f, 5.5f)
    }

    private fun drawMeter(canvas: Canvas, e: BoardElement, r: RectF) {
        body(canvas, r, 4f)
        val poles = e.poles.coerceIn(1, 4)
        for (i in 0 until poles) {
            val cx = r.left + (i + .5f) * (r.width() / poles)
            terminal(canvas, cx, r.top + 7f, 4.2f)
            terminal(canvas, cx, r.bottom - 7f, 4.2f)
        }
        val screen = RectF(r.left + 7f, r.top + 19f, r.right - 7f, r.top + 48f)
        canvas.drawRoundRect(screen, 3f, 3f, fill(0xFF243C3A.toInt()))
        canvas.drawRoundRect(RectF(screen.left + 2f, screen.top + 2f, screen.right - 2f, screen.bottom - 2f), 2f, 2f, fill(0xFFB9D0B6.toInt()))
        val display = when { e.kind?.name?.contains("VOLT") == true -> "230.0 V"; e.kind?.name?.contains("AMM") == true -> "016.0 A"; e.kind?.name == "PHASE_RELAY" -> "L1 L2 L3"; e.kind?.name?.contains("GUARDMOTOR") == true -> "MOTOR"; e.kind?.name == "TIMER" -> "00:30"; else -> "888.88" }
        label(canvas, display, screen.centerX(), screen.centerY() + 4f, if (r.width() < 130f) 8f else 11f, 0xFF1E352C.toInt())
        label(canvas, if (e.kind?.name?.contains("VOLT") == true) "VOLT" else if (e.kind?.name?.contains("AMM") == true) "AMP" else "kWh",
            r.centerX(), r.top + 15f, 7f)
        for (i in 0..1) hardwareOval(canvas, r.centerX() - 7f + i * 14f, r.bottom - 20f, 3f, fill(0xFF65717A.toInt()))
        label(canvas, if (e.voltageSystem.name == "TRIPHASE") "3~" else "1~", r.centerX(), r.bottom - 9f, 6f)
    }

    private fun drawIndicator(canvas: Canvas, e: BoardElement, r: RectF) {
        body(canvas, r, 4f)
        val colors = when (e.kind) {
            DeviceKind.INDICATOR_BLUE -> listOf(0xFF1688D4.toInt())
            DeviceKind.INDICATOR_RED -> listOf(0xFFD93442.toInt())
            DeviceKind.INDICATOR_GREEN -> listOf(0xFF2C9A57.toInt())
            DeviceKind.INDICATOR_WHITE -> listOf(0xFFF7F7F0.toInt())
            DeviceKind.INDICATOR_YELLOW -> listOf(0xFFFFC928.toInt())
            DeviceKind.INDICATOR_2_RG -> listOf(0xFF2C9A57.toInt(), 0xFFD93442.toInt())
            DeviceKind.INDICATOR_3PH, DeviceKind.INDICATOR_3 -> listOf(0xFFD93442.toInt(), 0xFFFFC928.toInt(), 0xFF2C9A57.toInt())
            else -> listOf(0xFFD93442.toInt(), 0xFF2C9A57.toInt(), 0xFF1688D4.toInt())
        }
        val kindCount = when { e.kind?.name?.startsWith("INDICATOR_3") == true -> 3; e.kind?.name?.startsWith("INDICATOR_2") == true -> 2; else -> e.indicatorCount }
        val count = kindCount.coerceIn(1, 3).coerceAtMost(colors.size)
        val spacing = r.width() / (count + 1)
        for (i in 0 until count) {
            val cx = r.left + spacing * (i + 1)
            val cy = r.centerY() + 2f
            hardwareOval(canvas, cx, cy + 1f, 12f, fill(0xFF3B454D.toInt()))
            hardwareOval(canvas, cx, cy, 10f, fill(colors[i]))
            hardwareOval(canvas, cx - 2f, cy - 3f, 3f, fill(0x88FFFFFF.toInt()))
            hardwareOval(canvas, cx, cy, 10f, stroke(0xFF4E5961.toInt(), 1f))
        }
        label(canvas, e.label.ifBlank { "INDICADOR" }, r.centerX(), r.bottom - 3f, 5.5f, 0xFF5A6670.toInt())
    }

    private fun drawBusbar(canvas: Canvas, e: BoardElement, r: RectF) {
        val name = e.kind?.name.orEmpty()
        when {
            name == "BUSBAR_NEUTRAL" || name == "BUSBAR_GROUND" -> {
                val isGround = name == "BUSBAR_GROUND"
                val bodyColor = if (isGround) 0xFF25834C.toInt() else 0xFF1678C8.toInt()
                val darkColor = if (isGround) 0xFF145A35.toInt() else 0xFF104E82.toInt()
                if (e.poles > 6) {
                    // Compatibilidade visual com quadros antigos já salvos (8 pares de bornes).
                    canvas.drawRoundRect(r, 4f, 4f, fill(bodyColor))
                    canvas.drawRoundRect(r, 4f, 4f, stroke(darkColor, 1.8f))
                    val legacyCount = e.poles.coerceIn(2, 8)
                    val legacyPitch = r.width() / legacyCount
                    for (i in 0 until legacyCount) {
                        val cx = r.left + legacyPitch * (i + .5f)
                        for (cy in listOf(r.top + 8f, r.bottom - 8f)) {
                            canvas.drawRoundRect(RectF(cx - 9f, cy - 7f, cx + 9f, cy + 7f), 2.5f, 2.5f, fill(darken(bodyColor, .18f)))
                            screw(canvas, cx, cy, 4.2f)
                        }
                        canvas.drawLine(cx, r.top + 27f, cx, r.bottom - 27f, stroke(0x55FFFFFF, 1f))
                    }
                    label(canvas, if (isGround) "PE • TERRA" else "N • NEUTRO",
                        r.centerX(), r.centerY() + 3f, 7f, Color.WHITE, true, r.width() - 10f)
                    return
                }
                // Barra compacta tipo pente: seis bornes igualmente espaçados,
                // todos na mesma face e ligados à mesma peça condutora interna.
                val count = 6
                val pitch = r.width() / count
                val rail = RectF(r.left + 3f, r.top + 7f, r.right - 3f, r.bottom - 1f)
                canvas.drawRoundRect(rail, 4f, 4f, fill(bodyColor))
                canvas.drawRoundRect(rail, 4f, 4f, stroke(darkColor, 1.5f))
                canvas.drawRoundRect(
                    RectF(r.left + 7f, r.top + 13f, r.right - 7f, r.top + 19f),
                    2f, 2f, fill(0xFFC5CDD2.toInt())
                )
                for (i in 0 until count) {
                    val cx = r.left + pitch * (i + .5f)
                    // Dentes/terminais saem somente pelo lado superior do pente.
                    canvas.drawRoundRect(
                        RectF(cx - 4.5f, r.top + 1f, cx + 4.5f, r.top + 11f),
                        2f, 2f, fill(0xFFD7DEE3.toInt())
                    )
                    canvas.drawRoundRect(
                        RectF(cx - 7f, r.top + 4f, cx + 7f, r.top + 10f),
                        2f, 2f, fill(darken(bodyColor, .18f))
                    )
                    screw(canvas, cx, r.top + 7f, 3.6f)
                }
                label(canvas, if (isGround) "PE" else "N",
                    r.centerX(), r.bottom - 7f, 7f, Color.WHITE, true, r.width() - 10f)
            }
            name.contains("COMB") -> {
                canvas.drawRoundRect(RectF(r.left + 2f, r.centerY() - 5f, r.right - 2f, r.centerY() + 5f), 2f, 2f, fill(0xFFC18A2C.toInt()))
                val poles = e.poles.coerceIn(1, 4)
                val step = r.width() / poles
                for (i in 0 until poles) {
                    val x = r.left + step * (i + .5f)
                    canvas.drawRoundRect(RectF(x - 2.4f, r.centerY(), x + 2.4f, r.bottom - 1f), 1.2f, 1.2f, fill(0xFFD5A33D.toInt()))
                    terminal(canvas, x, r.top + 2.5f, 2.6f)
                    terminal(canvas, x, r.bottom - 2.5f, 2.6f)
                }
            }
            name.contains("CLAMP") -> {
                canvas.drawRoundRect(r, 4f, 4f, fill(0xFF286B9A.toInt()))
                val count = e.contactCount.coerceIn(2, 26)
                val step = r.width() / count
                for (i in 0 until count) {
                    val cx = r.left + step * (i + .5f)
                    canvas.drawRoundRect(RectF(cx - 3f, r.top + 8f, cx + 3f, r.bottom - 8f), 2f, 2f, fill(0xFFDAE0E4.toInt()))
                    screw(canvas, cx, r.centerY(), 2.5f)
                    terminal(canvas, cx, r.top + 8f, 3.5f)
                    terminal(canvas, cx, r.bottom - 8f, 3.5f)
                }
            }
            else -> {
                canvas.drawRoundRect(r, 3f, 3f, fill(0xFFB7C0C6.toInt()))
                val count = max(2, e.contactCount.coerceIn(2, 26))
                val step = r.width() / count
                for (i in 0 until count) {
                    val cx = r.left + step * (i + .5f)
                    hardwareOval(canvas, cx, r.centerY(), 4f, fill(0xFF3A454D.toInt()))
                    screw(canvas, cx, r.centerY(), 3f)
                    terminal(canvas, cx, r.top + 8f, 3.5f)
                    terminal(canvas, cx, r.bottom - 8f, 3.5f)
                }
            }
        }
    }

    private fun drawControlDevice(canvas: Canvas, e: BoardElement, r: RectF) {
        body(canvas, r, 4f, 0xFFF1F3F6.toInt())
        val name = e.kind?.name.orEmpty()
        val cx = r.centerX()
        val cy = r.centerY() - 2f
        val ink = 0xFF34465A.toInt()
        val line = stroke(ink, 2.2f).apply { strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        label(canvas, e.kind?.title ?: "COMANDO", cx, r.top + 12f, 6.5f, ink, true, r.width() - 6f)
        when {
            name.contains("TIMER") -> {
                hardwareOval(canvas, cx, cy, 13f, stroke(0xFF5A31F4.toInt(), 2f))
                canvas.drawLine(cx, cy, cx, cy - 8f, line)
                canvas.drawLine(cx, cy, cx + 7f, cy + 4f, line)
                label(canvas, "T", cx, cy + 4f, 10f, 0xFF5A31F4.toInt())
            }
            name.contains("RELAY") -> {
                canvas.drawRoundRect(RectF(cx - 13f, cy - 11f, cx + 13f, cy + 11f), 3f, 3f, stroke(0xFF5A31F4.toInt(), 2f))
                canvas.drawLine(cx - 8f, cy + 5f, cx + 7f, cy - 5f, line)
                hardwareOval(canvas, cx - 8f, cy + 5f, 2f, fill(ink))
                hardwareOval(canvas, cx + 8f, cy - 5f, 2f, fill(ink))
            }
            name.contains("SELECTOR") -> {
                hardwareOval(canvas, cx, cy, 12f, stroke(ink, 2f))
                canvas.drawLine(cx, cy, cx + 8f, cy - 8f, line)
                hardwareOval(canvas, cx, cy, 2.5f, fill(ink))
            }
            else -> {
                hardwareOval(canvas, cx, cy, 11f, stroke(ink, 2f))
                canvas.drawLine(cx - 7f, cy + 6f, cx + 7f, cy - 6f, line)
                if (name.endsWith("_NC")) canvas.drawLine(cx - 9f, cy - 10f, cx + 9f, cy + 10f, stroke(0xFFD04444.toInt(), 1.8f))
            }
        }
        val terminals = e.poles.coerceIn(1, 4)
        val step = r.width() / terminals
        for (i in 0 until terminals) {
            val tx = r.left + step * (i + .5f)
            terminal(canvas, tx, r.top + 7f, 3.7f)
            terminal(canvas, tx, r.bottom - 7f, 3.7f)
        }
        label(canvas, if (name.endsWith("_NC")) "NF" else if (name.endsWith("_NO")) "NA" else "COMANDO",
            cx, r.bottom - 1f, 5.5f, 0xFF65717B.toInt(), false)
    }

    private fun drawDistributionBlock(canvas: Canvas, e: BoardElement, r: RectF) {
        canvas.drawRoundRect(r, 5f, 5f, fill(0xFF344B5B.toInt()))
        canvas.drawRoundRect(r, 5f, 5f, stroke(0xFF1E303D.toInt(), 1.8f))
        val count = e.contactCount.coerceIn(2, 12)
        val step = r.width() / count
        for (i in 0 until count) {
            val cx = r.left + step * (i + .5f)
            terminal(canvas, cx, r.top + 8f, 3.5f)
            terminal(canvas, cx, r.bottom - 8f, 3.5f)
        }
        label(canvas, "DISTRIBUIÇÃO", r.centerX(), r.centerY() + 3f, 7f, Color.WHITE)
    }

    private fun drawMarking(canvas: Canvas, e: BoardElement, r: RectF) {
        canvas.drawRoundRect(r, 3f, 3f, fill(0xFFFFF3C4.toInt()))
        canvas.drawRoundRect(r, 3f, 3f, stroke(0xFFD39A28.toInt(), 1.2f))
        canvas.drawRect(r.left + 3f, r.top + 3f, r.left + 7f, r.bottom - 3f, fill(0xFFD39A28.toInt()))
        label(canvas, e.label.ifBlank { "CIRCUITO" }, r.centerX() + 2f, r.centerY() + 4f, 9f, 0xFF3C3423.toInt())
    }

    private fun drawTextLabel(canvas: Canvas, e: BoardElement, r: RectF, textColor: Int) {
        val background = runCatching { Color.parseColor(e.color) }.getOrDefault(0xFFF7F9FC.toInt())
        canvas.drawRoundRect(r, 3f, 3f, fill(background))
        when (e.labelStyle.name) {
            "GRID" -> { var x = r.left + 8f; while (x < r.right) { canvas.drawLine(x, r.top, x, r.bottom, stroke(0x55708090, .6f)); x += 12f } }
            "STRIPES" -> { var y = r.top + 7f; while (y < r.bottom) { canvas.drawLine(r.left + 3f, y, r.right - 3f, y, stroke(0x55708090, .8f)); y += 8f } }
            else -> Unit
        }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (background == Color.WHITE || background == 0xFFF7F9FC.toInt()) textColor else INK
            textSize = e.textSize.coerceIn(7f, 28f)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val maxTextWidth = (r.width() * GEOMETRY_SCALE_X - 8f).coerceAtLeast(12f)
        val words = e.label.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val lines = mutableListOf<String>()
        var currentLine = ""
        for (word in words) {
            val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
            if (p.measureText(candidate) <= maxTextWidth || currentLine.isEmpty()) {
                currentLine = candidate
            } else {
                lines += currentLine
                currentLine = word
            }
        }
        if (currentLine.isNotEmpty()) lines += currentLine

        val visibleLines = lines.take(2)
        val lineHeight = p.textSize * 1.15f
        val firstBaseline = r.centerY() - (visibleLines.size - 1) * lineHeight / 2f + p.textSize / 3f
        visibleLines.forEachIndexed { index, line ->
            drawHorizontalText(canvas, line, r.centerX(), firstBaseline + index * lineHeight, p, maxTextWidth)
        }
    }

    private fun drawCustom(canvas: Canvas, e: BoardElement, r: RectF) {
        body(canvas, r, 4f)
        val inset = RectF(r.left + 5f, r.top + 17f, r.right - 5f, r.bottom - 17f)
        canvas.drawRoundRect(inset, 3f, 3f, fill(0xFFE6E9EC.toInt()))
        canvas.drawRoundRect(inset, 3f, 3f, stroke(0xFF87929B.toInt(), 1f))
        canvas.drawLine(inset.left + 5f, inset.centerY(), inset.right - 5f, inset.centerY(), stroke(0xFF6A7780.toInt(), 1.5f))
        label(canvas, e.label.ifBlank { "CUSTOM" }, r.centerX(), r.top + 12f, 7f)
        val count = e.contactCount.coerceIn(1, 8)
        for (i in 0 until count) {
            val cx = r.left + (i + .5f) * (r.width() / count)
            terminal(canvas, cx, r.top + 7f, 3.8f); terminal(canvas, cx, r.bottom - 7f, 3.8f)
        }
    }

    private fun drawAccessory(canvas: Canvas, e: BoardElement, r: RectF, textColor: Int) {
        body(canvas, r, 4f)
        label(canvas, e.label.ifBlank { e.kind?.title ?: e.category.title }, r.centerX(), r.centerY() + 3f, 8f, textColor)
        val poles = e.poles.coerceIn(1, 4)
        for (i in 0 until poles) {
            val cx = r.left + (i + .5f) * (r.width() / poles)
            terminal(canvas, cx, r.top + 8f, 4f); terminal(canvas, cx, r.bottom - 8f, 4f)
        }
    }
}
