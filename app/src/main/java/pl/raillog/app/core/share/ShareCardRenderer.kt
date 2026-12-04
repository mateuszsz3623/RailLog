package pl.raillog.app.core.share

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import pl.raillog.app.core.designsystem.RailLogTheme
import java.io.File
import java.util.UUID

@Composable
fun ShareCardRenderer(
    content: ShareCardContent,
    format: ShareCardFormat,
    onExported: (Result<File>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current.applicationContext
    val graphicsLayer = rememberGraphicsLayer()
    val recordedFrame = remember(content, format) { CompletableDeferred<Unit>() }
    CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 1f)) {
        Box(
            modifier = modifier
                .requiredSize(format.widthPx.dp, format.heightPx.dp)
                .drawWithContent {
                    try {
                        graphicsLayer.record(size = IntSize(format.widthPx, format.heightPx)) {
                            this@drawWithContent.drawContent()
                        }
                        // Signal only after this request's complete card has been recorded.
                        if (!recordedFrame.isCompleted) recordedFrame.complete(Unit)
                    } catch (error: Exception) {
                        if (!recordedFrame.isCompleted) recordedFrame.completeExceptionally(error)
                    }
                }
                .background(Color.Transparent)
        ) {
            ShareCardArtwork(
                content = content,
                format = format,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    LaunchedEffect(content, format) {
        val result = try {
            recordedFrame.await()
            val image = graphicsLayer.toImageBitmap()
            val file = withContext(Dispatchers.IO) {
                ShareCardFiles.savePng(context, image.asAndroidBitmap())
            }
            Result.success(file)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Result.failure(error)
        }
        onExported(result)
    }
}

@Composable
private fun ShareCardArtwork(
    content: ShareCardContent,
    format: ShareCardFormat,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val extended = RailLogTheme.extendedColors
    val horizontalPadding = if (format == ShareCardFormat.STORY) 84.dp else 72.dp
    val verticalPadding = if (format == ShareCardFormat.STORY) 96.dp else 72.dp
    val titleSize = if (format == ShareCardFormat.STORY) 80.sp else 68.sp
    val valueSize = if (format == ShareCardFormat.STORY) 70.sp else 58.sp

    Column(
        modifier = modifier.background(
            Brush.linearGradient(listOf(extended.heroGradientStart, extended.heroGradientEnd))
        ).padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(26.dp)) {
            Text(
                text = "RAILLOG",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 30.sp,
                    letterSpacing = 7.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = colors.primary
            )
            Text(
                text = content.period,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 40.sp),
                color = colors.onSurfaceVariant
            )
            Text(
                text = content.title,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = titleSize,
                    lineHeight = titleSize * 1.12f,
                    fontWeight = FontWeight.Bold
                ),
                color = colors.onSurface
            )
        }

        if (format == ShareCardFormat.STORY) {
            Column(verticalArrangement = Arrangement.spacedBy(28.dp)) {
                content.metrics.forEach { metric ->
                    MetricBlock(metric = metric, valueSize = valueSize, compact = false)
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(36.dp)) {
                content.metrics.chunked(2).forEach { rowMetrics ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(32.dp)
                    ) {
                        rowMetrics.forEach { metric ->
                            MetricBlock(
                                metric = metric,
                                valueSize = valueSize,
                                compact = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowMetrics.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        Text(
            text = "RailLog · dziennik maszynisty",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 28.sp),
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun MetricBlock(
    metric: ShareCardMetric,
    valueSize: androidx.compose.ui.unit.TextUnit,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.60f),
                shape = RoundedCornerShape(if (compact) 28.dp else 36.dp)
            )
            .padding(horizontal = if (compact) 28.dp else 36.dp, vertical = if (compact) 24.dp else 30.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = metric.label.uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = if (compact) 26.sp else 30.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = metric.value,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = valueSize,
                lineHeight = valueSize * 1.15f,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = if (compact) 3 else 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal object ShareCardFiles {
    fun savePng(context: Context, bitmap: Bitmap): File {
        val directory = File(context.cacheDir, "share")
        if (!directory.exists() && !directory.mkdirs()) {
            throw IllegalStateException("Nie udało się utworzyć folderu udostępniania.")
        }
        val outputFile = File(directory, "raillog_share_${UUID.randomUUID()}.png")
        outputFile.outputStream().use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                throw IllegalStateException("Nie udało się zapisać obrazu PNG.")
            }
        }
        return outputFile
    }
}
