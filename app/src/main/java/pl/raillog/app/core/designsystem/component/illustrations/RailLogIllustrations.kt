package pl.raillog.app.core.designsystem.component.illustrations

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.raillog.app.core.designsystem.RailLogTheme

@Composable
fun RailsIllustration(modifier: Modifier = Modifier) {
    val colors = androidx.compose.material3.MaterialTheme.colorScheme
    val success = RailLogTheme.extendedColors.success
    Canvas(modifier.defaultMinSize(minWidth = 100.dp, minHeight = 72.dp).semantics {
        contentDescription = "Tory i semafor"
    }) {
        val stroke = 3.dp.toPx()
        val leftRail = Path().apply {
            moveTo(size.width * 0.27f, size.height)
            lineTo(size.width * 0.44f, size.height * 0.30f)
        }
        val rightRail = Path().apply {
            moveTo(size.width * 0.73f, size.height)
            lineTo(size.width * 0.56f, size.height * 0.30f)
        }
        drawPath(leftRail, colors.outline, style = Stroke(stroke, cap = StrokeCap.Round))
        drawPath(rightRail, colors.outline, style = Stroke(stroke, cap = StrokeCap.Round))
        for (index in 0..6) {
            val fraction = index / 6f
            val y = size.height * (0.40f + fraction * 0.56f)
            val halfWidth = size.width * (0.05f + fraction * 0.20f)
            drawLine(
                colors.outline.copy(alpha = 0.55f + fraction * 0.35f),
                Offset(size.width / 2f - halfWidth, y),
                Offset(size.width / 2f + halfWidth, y),
                strokeWidth = 2.dp.toPx()
            )
        }
        val signalX = size.width * 0.77f
        drawLine(colors.outline, Offset(signalX, size.height * 0.12f), Offset(signalX, size.height * 0.58f), strokeWidth = stroke)
        drawCircle(colors.outline, radius = 8.dp.toPx(), center = Offset(signalX, size.height * 0.20f))
        drawCircle(success, radius = 4.dp.toPx(), center = Offset(signalX, size.height * 0.20f))
    }
}

@Composable
fun CalendarIllustration(modifier: Modifier = Modifier) {
    val colors = androidx.compose.material3.MaterialTheme.colorScheme
    Canvas(modifier.defaultMinSize(minWidth = 92.dp, minHeight = 72.dp).semantics {
        contentDescription = "Kalendarz"
    }) {
        val stroke = 2.dp.toPx()
        drawRoundRect(colors.outline, topLeft = Offset(size.width * 0.12f, size.height * 0.15f),
            size = Size(size.width * 0.76f, size.height * 0.72f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()), style = Stroke(stroke))
        drawLine(colors.primary, Offset(size.width * 0.12f, size.height * 0.38f), Offset(size.width * 0.88f, size.height * 0.38f), strokeWidth = 4.dp.toPx())
        listOf(0.31f, 0.50f, 0.69f).forEach { x ->
            listOf(0.54f, 0.69f).forEach { y ->
                drawCircle(colors.outline.copy(alpha = 0.65f), radius = 2.2.dp.toPx(), center = Offset(size.width * x, size.height * y))
            }
        }
        drawCircle(colors.primary, radius = 4.dp.toPx(), center = Offset(size.width * 0.69f, size.height * 0.69f))
    }
}

@Composable
fun ChartIllustration(modifier: Modifier = Modifier) {
    val colors = androidx.compose.material3.MaterialTheme.colorScheme
    val overtime = RailLogTheme.extendedColors.chartOvertime
    Canvas(modifier.defaultMinSize(minWidth = 100.dp, minHeight = 72.dp).semantics {
        contentDescription = "Wykres służb"
    }) {
        for (index in 1..3) {
            val y = size.height * (index / 4f)
            drawLine(colors.outline.copy(alpha = 0.45f), Offset(size.width * 0.08f, y), Offset(size.width * 0.92f, y), strokeWidth = 1.dp.toPx())
        }
        val barWidth = size.width * 0.15f
        val base = size.height * 0.90f
        val bars = listOf(0.42f, 0.62f, 0.50f, 0.78f)
        bars.forEachIndexed { index, heightFraction ->
            val left = size.width * (0.13f + index * 0.20f)
            val barColor = if (index == bars.lastIndex) overtime else colors.primary
            drawRoundRect(
                barColor,
                topLeft = Offset(left, base - size.height * heightFraction),
                size = Size(barWidth, size.height * heightFraction),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
            )
        }
    }
}
