package pl.raillog.app.core.designsystem.component.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.raillog.app.core.designsystem.RailLogMotion
import pl.raillog.app.core.designsystem.RailLogTheme
import pl.raillog.app.domain.distance.KmFormat
import pl.raillog.app.core.designsystem.MonoFamily
import java.time.LocalDate
import java.time.Year
import java.time.format.TextStyle as MonthTextStyle
import java.util.Locale

/** overtimeValue is included in value, so it only colors a portion of the total bar. */
data class BarEntry(val label: String, val value: Float, val overtimeValue: Float = 0f)

@Composable
fun BarChart(bars: List<BarEntry>, modifier: Modifier = Modifier.fillMaxWidth().height(220.dp), unit: String? = null, accessibilityLabel: String = "Wykres słupkowy") {
    val colors = androidx.compose.material3.MaterialTheme.colorScheme
    val extended = RailLogTheme.extendedColors
    val maximum = bars.maxOfOrNull { it.value.takeIf(Float::isFinite)?.coerceAtLeast(0f) ?: 0f } ?: 0f
    val progress = remember { Animatable(0f) }
    LaunchedEffect(bars) { progress.animateTo(1f, tween(650, easing = RailLogMotion.emphasized)) }
    val textMeasurer = rememberTextMeasurer()
    val summary = if (bars.isEmpty()) "$accessibilityLabel, brak danych" else "$accessibilityLabel${unit?.let { ", jednostka $it"}.orEmpty()}: " + bars.joinToString { bar ->
        val value = bar.value.coerceAtLeast(0f)
        "${bar.label}: ${if (unit == "km") KmFormat.format(value.toDouble()) else "${value.toInt()}${unit?.let { u -> " $u" }.orEmpty()}"}"
    }
    Canvas(modifier.semantics { contentDescription = summary }) {
        val labelHeight = 24.dp.toPx()
        val top = 8.dp.toPx()
        val plotBottom = size.height - labelHeight
        val plotHeight = (plotBottom - top).coerceAtLeast(1f)
        repeat(4) { i ->
            val y = top + plotHeight * i / 3f
            drawLine(extended.chartGrid, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
        if (bars.isNotEmpty()) {
            val slot = size.width / bars.size
            val barWidth = (slot * .52f).coerceAtMost(36.dp.toPx())
            bars.forEachIndexed { index, bar ->
                val value = bar.value.takeIf(Float::isFinite)?.coerceAtLeast(0f) ?: 0f
                val overtime = bar.overtimeValue.takeIf(Float::isFinite)?.coerceIn(0f, value) ?: 0f
                val totalHeight = if (maximum > 0f) plotHeight * value / maximum * progress.value else 0f
                val x = slot * index + (slot - barWidth) / 2f
                val y = plotBottom - totalHeight
                if (totalHeight > 0f) {
                    val radius = minOf(barWidth * .25f, 10.dp.toPx(), totalHeight / 2f)
                    val basePath = Path().apply {
                        moveTo(x, plotBottom); lineTo(x, y + radius); quadraticTo(x, y, x + radius, y)
                        lineTo(x + barWidth - radius, y); quadraticTo(x + barWidth, y, x + barWidth, y + radius)
                        lineTo(x + barWidth, plotBottom); close()
                    }
                    drawPath(basePath, colors.primary)
                    val overtimeHeight = plotHeight * overtime / maximum * progress.value
                    if (overtimeHeight > 0f) {
                        clipPath(basePath) {
                            drawRect(extended.chartOvertime, Offset(x, y), Size(barWidth, overtimeHeight))
                        }
                    }
                }
                val labelLayout = textMeasurer.measure(bar.label, TextStyle(color = colors.onSurfaceVariant, fontFamily = MonoFamily, fontSize = 10.sp, fontWeight = FontWeight.Medium))
                drawText(labelLayout, topLeft = Offset((slot * index + (slot - labelLayout.size.width) / 2f).coerceAtLeast(0f), plotBottom + (labelHeight - labelLayout.size.height) / 2f))
            }
        }
    }
}

@Composable
fun RingGauge(progress: Float, centerText: String, label: String, modifier: Modifier = Modifier) {
    val colors = androidx.compose.material3.MaterialTheme.colorScheme
    val target = progress.takeIf(Float::isFinite)?.coerceIn(0f, 1f) ?: 0f
    val animated = remember { Animatable(0f) }
    LaunchedEffect(target) { animated.animateTo(target, tween(700, easing = RailLogMotion.emphasized)) }
    Canvas(modifier.size(160.dp).semantics {
        contentDescription = "$label: $centerText, ${(target * 100).toInt()}%"
    }) {
        val stroke = 12.dp.toPx()
        val inset = stroke / 2
        val arcSize = Size(size.width - stroke, size.height - stroke)
        drawArc(colors.surfaceContainerHighest, 135f, 270f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        if (animated.value > 0f) drawArc(Brush.sweepGradient(listOf(colors.primary.copy(alpha = .55f), colors.primary, colors.primary)), 135f, 270f * animated.value, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            val main = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = colors.onSurface.toArgb(); textAlign = android.graphics.Paint.Align.CENTER; textSize = 24.dp.toPx(); typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL) }
            val small = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = colors.onSurfaceVariant.toArgb(); textAlign = android.graphics.Paint.Align.CENTER; textSize = 12.dp.toPx() }
            native.drawText(centerText, size.width / 2f, size.height / 2f, main)
            native.drawText(label, size.width / 2f, size.height / 2f + 22.dp.toPx(), small)
        }
    }
}

@Composable
fun YearHeatmap(year: Int, valuesByDate: Map<LocalDate, Int>, modifier: Modifier = Modifier.fillMaxWidth().height(128.dp)) {
    val colors = androidx.compose.material3.MaterialTheme.colorScheme
    val locale = Locale.forLanguageTag("pl-PL")
    val textMeasurer = rememberTextMeasurer()
    val validValues = valuesByDate.filterKeys { it.year == year }
    val total = validValues.values.sumOf { it.coerceAtLeast(0) }
    Canvas(modifier.height(128.dp).semantics {
        contentDescription = "Aktywność w roku $year: ${validValues.size} dni, łączna wartość $total"
    }) {
        val left = 32.dp.toPx(); val top = 22.dp.toPx(); val gap = 2.dp.toPx()
        val cell = minOf((size.width - left - 52 * gap) / 53f, (size.height - top - 4.dp.toPx()) / 7f - gap).coerceAtLeast(1f)
        val maxValue = validValues.values.maxOrNull()?.coerceAtLeast(1) ?: 1
        val palette = listOf(colors.surfaceContainerHighest, colors.primary.copy(alpha = .25f), colors.primary.copy(alpha = .45f), colors.primary.copy(alpha = .7f), colors.primary)
        Year.of(year).length().let { days ->
            for (dayOfYear in 1..days) {
                val date = LocalDate.ofYearDay(year, dayOfYear)
                val col = (dayOfYear - 1) / 7
                val row = (dayOfYear - 1) % 7
                val value = validValues[date]?.coerceAtLeast(0) ?: 0
                val level = if (value == 0) 0 else (1 + (value.toFloat() / maxValue * 3f).toInt()).coerceIn(1, 4)
                val x = left + col * (cell + gap); val y = top + row * (cell + gap)
                drawRoundRect(palette[level], Offset(x, y), Size(cell, cell), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
                if (date.dayOfMonth == 1) {
                    val name = date.month.getDisplayName(MonthTextStyle.SHORT, locale).replaceFirstChar { it.titlecase(locale) }
                    val layout = textMeasurer.measure(name, TextStyle(color = colors.onSurfaceVariant, fontFamily = MonoFamily, fontSize = 9.sp))
                    drawText(layout, topLeft = Offset(x, 12.dp.toPx() - layout.size.height))
                }
            }
        }
    }
}

@Composable
fun Sparkline(values: List<Float>, modifier: Modifier = Modifier.fillMaxWidth().height(64.dp)) {
    val colors = androidx.compose.material3.MaterialTheme.colorScheme
    val summary = when {
        values.isEmpty() -> "Wykres liniowy, brak danych"
        else -> "Wykres liniowy: ${values.size} wartości, od ${values.first()} do ${values.last()}"
    }
    Canvas(modifier.height(64.dp).semantics { contentDescription = summary }) {
        val data = values.map { it.takeIf(Float::isFinite) ?: 0f }
        if (data.isEmpty()) return@Canvas
        val inset = 4.dp.toPx(); val width = (size.width - inset * 2).coerceAtLeast(1f); val height = (size.height - inset * 2).coerceAtLeast(1f)
        val minValue = data.minOrNull() ?: 0f; val rawRange = (data.maxOrNull() ?: 0f) - minValue
        val range = if (rawRange.isFinite() && rawRange > 0f) rawRange else 1f
        val points = data.mapIndexed { index, value ->
            val x = if (data.size == 1) size.width / 2 else inset + width * index / (data.size - 1)
            val y = inset + height * (1f - (value - minValue) / range)
            Offset(x, y)
        }
        val line = Path().apply { moveTo(points.first().x, points.first().y); points.drop(1).forEach { lineTo(it.x, it.y) } }
        if (data.size > 1) {
            val area = Path().apply { addPath(line); lineTo(points.last().x, size.height - inset); lineTo(points.first().x, size.height - inset); close() }
            drawPath(area, Brush.verticalGradient(listOf(colors.primary.copy(alpha = .28f), colors.primary.copy(alpha = 0f)), startY = inset, endY = size.height))
            drawPath(line, colors.primary, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
        } else drawCircle(colors.primary, 3.dp.toPx(), points.first())
    }
}
