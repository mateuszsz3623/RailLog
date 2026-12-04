package pl.raillog.app.core.designsystem.component

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pl.raillog.app.core.designsystem.RailLogShapes
import pl.raillog.app.core.designsystem.RailLogTheme
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Composable
fun BentoCard(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    onClick: (() -> Unit)? = null,
    corner: Dp = 20.dp,
    content: @Composable () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardShape = RoundedCornerShape(corner)
    val cardColors = CardDefaults.cardColors(
        containerColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    )
    val cardBorder = if (isDark) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val cardElevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    if (onClick != null) {
        val view = LocalView.current
        Card(
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            },
            shape = cardShape,
            colors = cardColors,
            border = cardBorder,
            elevation = cardElevation,
            modifier = modifier
        ) { CardContentWithAccent(accentColor, content) }
    } else {
        Card(
            shape = cardShape,
            colors = cardColors,
            border = cardBorder,
            elevation = cardElevation,
            modifier = modifier
        ) { CardContentWithAccent(accentColor, content) }
    }
}

/** Compatibility card retained for existing screens. */
@Composable
fun TechnicalCard(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    BentoCard(modifier = modifier, accentColor = accentColor, onClick = onClick, content = content)
}

@Composable
private fun CardContentWithAccent(accentColor: Color?, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().drawBehind {
            if (accentColor != null) {
                drawRect(accentColor, topLeft = Offset.Zero, size = Size(3.5.dp.toPx(), size.height))
            }
        }
    ) { content() }
}

@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val extended = RailLogTheme.extendedColors
    val shape = RailLogShapes.extraLarge
    val edgeColor = if (colors.surface.luminance() < 0.5f) colors.onSurface else colors.surfaceBright
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceContainerHigh)
            .drawBehind {
                val glow = extended.glow
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(glow, glow.copy(alpha = 0f)),
                        center = Offset(size.width, 0f),
                        radius = size.minDimension * 1.25f
                    )
                )
            }
            .border(
                BorderStroke(
                    1.dp,
                    Brush.verticalGradient(
                        colors = listOf(edgeColor.copy(alpha = 0.12f), edgeColor.copy(alpha = 0f)),
                        startY = 0f,
                        endY = Float.POSITIVE_INFINITY
                    )
                ),
                shape
            )
            .padding(20.dp)
    ) { content() }
}

@Composable
fun Skeleton(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RailLogShapes.small
) {
    val transition = rememberInfiniteTransition(label = "skeleton-shimmer")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "skeleton-shimmer-progress"
    ).value
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(shape)
            .background(scheme.surfaceContainerHighest)
            .drawBehind {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(scheme.surfaceContainerHighest, scheme.surfaceBright, scheme.surfaceContainerHighest),
                        start = Offset(size.width * (progress - 0.5f), 0f),
                        end = Offset(size.width * (progress + 0.5f), size.height),
                        tileMode = TileMode.Mirror
                    ),
                    cornerRadius = CornerRadius(8.dp.toPx())
                )
            }
    )
}

@Composable
fun SkeletonCard(modifier: Modifier = Modifier, lines: Int = 3) {
    Surface(
        modifier = modifier,
        shape = RailLogShapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Skeleton(Modifier.fillMaxWidth(0.52f).height(18.dp), RailLogShapes.small)
            repeat(lines.coerceAtLeast(1)) { index ->
                Skeleton(Modifier.fillMaxWidth(if (index == lines - 1) 0.7f else 1f).height(12.dp))
            }
        }
    }
}

@Composable
fun FormSectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold, fontSize = 12.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(vertical = 4.dp)
    )
}
