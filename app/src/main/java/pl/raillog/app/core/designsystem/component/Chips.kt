package pl.raillog.app.core.designsystem.component

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.raillog.app.core.designsystem.GriffinRed
import pl.raillog.app.core.designsystem.LightGriffinRedBg
import pl.raillog.app.core.designsystem.LightGriffinRedBorder
import pl.raillog.app.core.designsystem.LightGriffinRedText
import pl.raillog.app.core.designsystem.RailLogShapes

@Composable
fun QuickChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    leadingIcon: ImageVector? = null,
    accentColor: Color = GriffinRed
) {
    val view = LocalView.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val backgroundColor = if (isSelected) {
        if (isDark) accentColor.copy(alpha = 0.15f) else LightGriffinRedBg
    } else MaterialTheme.colorScheme.surfaceVariant
    val borderColor = if (isSelected) {
        if (isDark) accentColor else LightGriffinRedBorder
    } else if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
    val textColor = if (isSelected) {
        if (isDark) accentColor else LightGriffinRedText
    } else MaterialTheme.colorScheme.onSurface

    Surface(
        shape = RailLogShapes.small,
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (isDark || isSelected) 0.dp else 1.dp,
        modifier = modifier.minimumInteractiveComponentSize().height(36.dp)
            .semantics { selected = isSelected }
            .clickable(role = Role.Button) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(imageVector = leadingIcon, contentDescription = null, tint = textColor, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.SemiBold),
                color = textColor
            )
        }
    }
}
