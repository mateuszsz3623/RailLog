package pl.raillog.app.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.raillog.app.core.designsystem.GriffinRed
import pl.raillog.app.core.designsystem.LightGriffinRedBg
import pl.raillog.app.core.designsystem.LightGriffinRedBorder
import pl.raillog.app.core.designsystem.LightGriffinRedText
import pl.raillog.app.core.designsystem.LightPantographAmberBg
import pl.raillog.app.core.designsystem.LightPantographAmberBorder
import pl.raillog.app.core.designsystem.LightPantographAmberText
import pl.raillog.app.core.designsystem.LightSignalGreenBg
import pl.raillog.app.core.designsystem.LightSignalGreenBorder
import pl.raillog.app.core.designsystem.LightSignalGreenText
import pl.raillog.app.core.designsystem.PantographAmber
import pl.raillog.app.core.designsystem.SignalGreen

@Composable
fun StatusBadge(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = GriffinRed,
    backgroundColor: Color? = null,
    borderColor: Color? = null
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val (resolvedText, resolvedBg, resolvedBorder) = if (isDark) {
        Triple(color, backgroundColor ?: color.copy(alpha = 0.15f), borderColor ?: color.copy(alpha = 0.45f))
    } else {
        when {
            color == PantographAmber || color.red > 0.8f && color.green > 0.5f && color.blue < 0.2f -> Triple(
                LightPantographAmberText, backgroundColor ?: LightPantographAmberBg, borderColor ?: LightPantographAmberBorder
            )
            color == GriffinRed || color.red > 0.7f && color.green < 0.4f -> Triple(
                LightGriffinRedText, backgroundColor ?: LightGriffinRedBg, borderColor ?: LightGriffinRedBorder
            )
            color == SignalGreen || color.green > 0.6f && color.red < 0.2f -> Triple(
                LightSignalGreenText, backgroundColor ?: LightSignalGreenBg, borderColor ?: LightSignalGreenBorder
            )
            else -> Triple(color, backgroundColor ?: color.copy(alpha = 0.12f), borderColor ?: color.copy(alpha = 0.5f))
        }
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = resolvedBg,
        border = BorderStroke(1.dp, resolvedBorder),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            ),
            color = resolvedText,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

data class EmptyStateAction(val label: String, val onClick: () -> Unit)

@Composable
fun EmptyState(
    illustration: @Composable () -> Unit,
    title: String,
    message: String,
    primaryAction: EmptyStateAction,
    secondaryAction: EmptyStateAction? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        illustration()
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        RailLogHeroButton(text = primaryAction.label, onClick = primaryAction.onClick, modifier = Modifier.pressScale())
        if (secondaryAction != null) {
            RailLogSecondaryButton(text = secondaryAction.label, onClick = secondaryAction.onClick, modifier = Modifier.pressScale())
        }
    }
}
