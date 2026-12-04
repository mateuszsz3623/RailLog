package pl.raillog.app.core.report

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import pl.raillog.app.R
import pl.raillog.app.domain.distance.KilometerAmounts
import java.math.BigInteger
import java.io.ByteArrayOutputStream
import java.time.format.DateTimeFormatter
import java.util.Locale

object MonthlyReportPdf {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 30f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2
    private const val TABLE_HEADER_HEIGHT = 27f

    private val ink = Color.rgb(32, 43, 55)
    private val muted = Color.rgb(96, 109, 123)
    private val accent = Color.rgb(18, 88, 125)
    private val rule = Color.rgb(210, 218, 225)
    private val pale = Color.rgb(239, 245, 248)
    private val stripe = Color.rgb(247, 249, 251)

    private data class PageLayout(
        val regular: Typeface,
        val bold: Typeface,
        val mono: Typeface,
        val columns: List<Column>,
        val pages: List<List<PdfRow>>
    )

    fun create(context: Context, report: MonthlyReport, personName: String? = null): ByteArray {
        val layout = prepareLayout(context, report)
        val document = PdfDocument()
        val output = ByteArrayOutputStream()
        try {
            layout.pages.forEachIndexed { index, rows ->
                val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, index + 1).create()
                val page = document.startPage(info)
                drawPage(page.canvas, report, rows, index, layout.pages.size, personName,
                    layout.regular, layout.bold, layout.mono, layout.columns)
                document.finishPage(page)
            }
            document.writeTo(output)
            return output.toByteArray()
        } finally {
            document.close()
            output.close()
        }
    }

    internal fun renderPreviewPage(context: Context, report: MonthlyReport, personName: String?, pageIndex: Int): Bitmap {
        val layout = prepareLayout(context, report)
        require(pageIndex in layout.pages.indices) { "Page index out of bounds" }
        return Bitmap.createBitmap(PAGE_WIDTH, PAGE_HEIGHT, Bitmap.Config.ARGB_8888).also { bitmap ->
            drawPage(Canvas(bitmap), report, layout.pages[pageIndex], pageIndex, layout.pages.size, personName,
                layout.regular, layout.bold, layout.mono, layout.columns)
        }
    }

    internal fun previewPageCount(context: Context, report: MonthlyReport): Int = prepareLayout(context, report).pages.size

    private fun prepareLayout(context: Context, report: MonthlyReport): PageLayout {
        val regular = runCatching { ResourcesCompat.getFont(context, R.font.inter_variable) }
            .getOrNull()?.let { Typeface.create(it, Typeface.NORMAL) } ?: Typeface.create("sans-serif", Typeface.NORMAL)
        val bold = Typeface.create(regular, Typeface.BOLD)
        val mono = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono_variable) }
            .getOrNull()?.let { Typeface.create(it, Typeface.NORMAL) } ?: Typeface.create("monospace", Typeface.NORMAL)
        val columns = columns(report.includesKilometers, report.includesAmounts)
        val preparedRows = report.rows.map { row ->
            val cells = columns.map { column ->
                wrap(row.value(column.key), column.width - 10f, 8.2f, typeface(column.key, regular, mono))
            }
            val lineCount = cells.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
            PdfRow(row, cells, maxOf(29f, lineCount * 10.2f + 12f))
        }
        return PageLayout(regular, bold, mono, columns, paginate(preparedRows, report, regular))
    }

    private fun drawPage(
        canvas: Canvas,
        report: MonthlyReport,
        rows: List<PdfRow>,
        pageIndex: Int,
        pageCount: Int,
        personName: String?,
        regular: Typeface,
        bold: Typeface,
        mono: Typeface,
        columns: List<Column>
    ) {
        canvas.drawColor(Color.WHITE)
        if (pageIndex == 0) drawFirstPageHeading(canvas, report, personName, regular, bold)
        else {
            text(canvas, "RailLog · Raport służb · ${MonthlyReportBuilder.titleMonth(report.month)} (ciąg dalszy)",
                MARGIN, 43f, 12f, bold, ink)
            line(canvas, MARGIN, 54f, PAGE_WIDTH - MARGIN, 54f, rule, 0.8f)
        }

        val tableTop = if (pageIndex == 0) 126f else 68f
        var y = drawTableHeader(canvas, tableTop, columns, regular, bold)
        if (rows.isEmpty()) {
            val height = 34f
            rect(canvas, MARGIN, y, PAGE_WIDTH - MARGIN, y + height, stripe)
            text(canvas, "Brak zapisanych służb w tym miesiącu.", MARGIN + 9f, y + 21f, 9.2f, regular, muted)
            y += height
        } else {
            rows.forEachIndexed { rowIndex, row ->
                val rowHeight = row.height
                rect(canvas, MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, if (rowIndex % 2 == 0) stripe else Color.WHITE)
                columns.forEachIndexed { columnIndex, column ->
                    row.cells[columnIndex].forEachIndexed { lineIndex, lineText ->
                        text(canvas, lineText, column.x + 5f, y + 15f + lineIndex * 10.2f, 8.2f, typeface(column.key, regular, mono), ink)
                    }
                }
                line(canvas, MARGIN, y + rowHeight, PAGE_WIDTH - MARGIN, y + rowHeight, rule, 0.55f)
                y += rowHeight
            }
        }

        if (pageIndex == pageCount - 1) drawSummary(canvas, report, y + 17f, regular, bold, mono)
        val footer = "Wygenerowano w RailLog · strona ${pageIndex + 1}/$pageCount"
        text(canvas, footer, MARGIN, PAGE_HEIGHT - 24f, 8f, regular, muted)
        line(canvas, MARGIN, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 36f, rule, 0.7f)
    }

    private fun drawFirstPageHeading(canvas: Canvas, report: MonthlyReport, personName: String?, regular: Typeface, bold: Typeface) {
        text(canvas, "RAILLOG  /  RAPORT MIESIĘCZNY", MARGIN, 31f, 8.5f, bold, accent)
        text(canvas, "RailLog · Raport służb · ${MonthlyReportBuilder.titleMonth(report.month)}",
            MARGIN, 57f, 16.4f, bold, ink)
        val name = personName?.trim()?.takeIf(String::isNotEmpty)
        if (name != null) text(canvas, name, MARGIN, 79f, 10.5f, regular, muted)
        text(canvas, "Zestawienie służb, czasu pracy i nadgodzin", MARGIN, if (name == null) 80f else 96f, 9f, regular, muted)
        line(canvas, MARGIN, 108f, PAGE_WIDTH - MARGIN, 108f, accent, 1.1f)
    }

    private data class Column(val key: String, val label: String, val width: Float, var x: Float = 0f)
    private data class PdfRow(val row: MonthlyReportRow, val cells: List<List<String>>, val height: Float)

    private fun paginate(rows: List<PdfRow>, report: MonthlyReport, regular: Typeface): List<List<PdfRow>> {
        if (rows.isEmpty()) return listOf(emptyList())
        val pages = mutableListOf<MutableList<PdfRow>>()
        var pageIndex = 0
        var used = 0f
        var current = mutableListOf<PdfRow>()
        rows.forEach { row ->
            val top = if (pageIndex == 0) 126f + TABLE_HEADER_HEIGHT else 68f + TABLE_HEADER_HEIGHT
            val maxHeight = PAGE_HEIGHT - 50f - summaryHeight(report, regular) - 17f - top
            if (current.isNotEmpty() && used + row.height > maxHeight) {
                pages += current
                current = mutableListOf()
                pageIndex++
                used = 0f
            }
            current += row
            used += row.height
        }
        if (current.isNotEmpty()) pages += current
        return pages
    }

    private fun typeface(key: String, regular: Typeface, mono: Typeface): Typeface =
        if (key in setOf("work", "overtime", "km", "fare")) mono else regular

    private fun columns(withKilometers: Boolean, withAmounts: Boolean): List<Column> {
        val widthsAndLabels = when {
            withAmounts -> listOf(
                "date" to ("Data" to 42f), "number" to ("Nr" to 32f), "times" to ("Od-do" to 58f),
                "work" to ("Czas" to 39f), "overtime" to ("Nadg." to 40f), "series" to ("Seria" to 58f),
                "route" to ("Trasa" to 106f), "trains" to ("Pociągi" to 56f), "km" to ("km" to 42f),
                "fare" to ("Kwota" to 58f)
            )
            withKilometers -> listOf(
                "date" to ("Data" to 48f), "number" to ("Nr" to 50f), "times" to ("Od-do" to 58f),
                "work" to ("Czas" to 42f), "overtime" to ("Nadg." to 45f), "series" to ("Seria" to 65f),
                "route" to ("Trasa" to 128f), "trains" to ("Pociągi" to 62f), "km" to ("km" to 37f)
            )
            else -> listOf(
                "date" to ("Data" to 48f), "number" to ("Nr" to 42f), "times" to ("Od-do" to 58f),
                "work" to ("Czas" to 46f), "overtime" to ("Nadg." to 48f), "series" to ("Seria" to 60f),
                "route" to ("Trasa" to 145f), "trains" to ("Pociągi" to 88f)
            )
        }
        var x = MARGIN
        return widthsAndLabels.map { (key, pair) ->
            Column(key, pair.first, pair.second, x).also { x += pair.second }
        }
    }

    private fun drawTableHeader(canvas: Canvas, top: Float, columns: List<Column>, regular: Typeface, bold: Typeface): Float {
        rect(canvas, MARGIN, top, PAGE_WIDTH - MARGIN, top + TABLE_HEADER_HEIGHT, accent)
        columns.forEach { column -> text(canvas, column.label, column.x + 5f, top + 18f, 8f, bold, Color.WHITE) }
        return top + TABLE_HEADER_HEIGHT
    }

    private fun drawSummary(canvas: Canvas, report: MonthlyReport, top: Float, regular: Typeface, bold: Typeface, mono: Typeface) {
        val bottom = minOf(top + summaryHeight(report, regular), PAGE_HEIGHT - 50f)
        rect(canvas, MARGIN, top, PAGE_WIDTH - MARGIN, bottom, pale)
        text(canvas, "PODSUMOWANIE MIESIĄCA", MARGIN + 10f, top + 19f, 9f, bold, accent)
        val firstY = top + 42f
        val secondY = top + 66f
        val col2 = MARGIN + CONTENT_WIDTH / 2f
        metric(canvas, "Służby", report.totals.dutyCount.toString(), MARGIN + 10f, firstY, regular, bold)
        metric(canvas, "Czas pracy", MonthlyReportBuilder.formatDuration(report.totals.workedMinutes), col2, firstY, regular, bold, mono)
        metric(canvas, "Nadgodziny", MonthlyReportBuilder.formatDuration(report.totals.overtimeMinutes), MARGIN + 10f, secondY, regular, bold, mono)
        metric(canvas, "Norma", MonthlyReportBuilder.formatNorm(report.totals.normMinutes), col2, secondY, regular, bold)
        if (report.includesKilometers) {
            text(canvas, "Kilometry: ${formatKm(report.totals.kilometers)} km", MARGIN + 10f, top + 88f, 8.5f, regular, ink)
        }
        if (report.includesAmounts && report.totals.amountGrosze != null) {
            summaryAmountLines(report, regular).forEachIndexed { index, amountLine ->
                text(canvas, amountLine, MARGIN + 10f, top + 108f + index * 10.2f, 8.5f, regular, ink)
            }
        }
    }

    private fun metric(canvas: Canvas, label: String, value: String, x: Float, y: Float, regular: Typeface, bold: Typeface, valueTypeface: Typeface = bold) {
        text(canvas, "$label: ", x, y, 8.4f, regular, muted)
        val labelWidth = measure("$label: ", 8.4f, regular)
        text(canvas, value, x + labelWidth, y, 9f, valueTypeface, ink)
    }

    private fun MonthlyReportRow.value(key: String): String = when (key) {
        "date" -> date.format(DateTimeFormatter.ofPattern("dd.MM"))
        "number" -> dutyNumber
        "times" -> if (startTime == "-" || endTime == "-") "-" else "$startTime-$endTime"
        "work" -> MonthlyReportBuilder.formatDuration(workedMinutes)
        "overtime" -> MonthlyReportBuilder.formatDuration(overtimeMinutes)
        "route" -> route
        "trains" -> trains
        "km" -> kilometers?.let(::formatKm) ?: "-"
        "series" -> vehicleSeries
        "fare" -> amountGrosze?.let(KilometerAmounts::format) ?: "-"
        else -> "-"
    }

    private fun wrap(value: String, maxWidth: Float, size: Float, typeface: Typeface): List<String> {
        if (value.isBlank()) return listOf("-")
        val lines = mutableListOf<String>()
        var current = ""
        value.split(Regex("\\s+")).forEach { word ->
            if (measure(word, size, typeface) > maxWidth) {
                if (current.isNotEmpty()) { lines += current; current = "" }
                var part = ""
                word.forEach { char ->
                    if (part.isNotEmpty() && measure(part + char, size, typeface) > maxWidth) {
                        lines += part
                        part = char.toString()
                    } else part += char
                }
                current = part
                return@forEach
            }
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (current.isNotEmpty() && measure(candidate, size, typeface) > maxWidth) {
                lines += current
                current = word
            } else current = candidate
        }
        if (current.isNotEmpty()) lines += current
        val complete = lines.ifEmpty { listOf("-") }
        if (complete.size <= 12) return complete
        return complete.take(12).toMutableList().also { truncated ->
            truncated[truncated.lastIndex] = ellipsize("${truncated.last()}...", maxWidth, size, typeface)
        }
    }

    private fun ellipsize(value: String, maxWidth: Float, size: Float, typeface: Typeface): String {
        var output = value
        while (output.isNotEmpty() && measure("$output...", size, typeface) > maxWidth) output = output.dropLast(1)
        return if (output.isEmpty()) "..." else "$output..."
    }

    private fun formatKm(km: Double): String = String.format(Locale("pl"), "%.1f", km)

    private fun summaryHeight(report: MonthlyReport, regular: Typeface): Float =
        if (report.includesAmounts && report.totals.amountGrosze != null) 122f + (summaryAmountLines(report, regular).size - 1).coerceAtLeast(0) * 10.2f else 101f

    private fun summaryAmountLines(report: MonthlyReport, regular: Typeface): List<String> {
        val amount = report.totals.amountGrosze ?: return emptyList()
        val rate = KilometerAmounts.format(BigInteger.valueOf(report.rateGrosz))
        return wrap("Stawka: $rate/km · Szacowana kwota: ${KilometerAmounts.format(amount)}", CONTENT_WIDTH - 20f, 8.5f, regular)
    }

    private fun text(canvas: Canvas, value: String, x: Float, y: Float, size: Float, typeface: Typeface, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.typeface = typeface
            this.color = color
        }
        canvas.drawText(value, x, y, paint)
    }

    private fun measure(value: String, size: Float, typeface: Typeface): Float =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.typeface = typeface }.measureText(value)

    private fun line(canvas: Canvas, startX: Float, startY: Float, stopX: Float, stopY: Float, color: Int, width: Float) {
        canvas.drawLine(startX, startY, stopX, stopY, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; strokeWidth = width })
    }

    private fun rect(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, color: Int) {
        canvas.drawRect(RectF(left, top, right, bottom), Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }
}
