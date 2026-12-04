package pl.raillog.app.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class RailLogExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val warning: Color,
    val onWarning: Color,
    val glow: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val chartGrid: Color,
    val chartOvertime: Color
)

val DarkRailLogExtendedColors = RailLogExtendedColors(
    success = Color(0xFF7BD5A6),
    onSuccess = Color(0xFF002114),
    warning = Color(0xFFFFB951),
    onWarning = Color(0xFF281900),
    glow = GriffinRedLight.copy(alpha = 0.28f),
    heroGradientStart = Color(0xFF202938),
    heroGradientEnd = CarbonDarkBackground,
    chartGrid = Color(0xFF344154),
    chartOvertime = PantographAmber
)

val LightRailLogExtendedColors = RailLogExtendedColors(
    success = SignalGreenDark,
    onSuccess = Color(0xFF002114),
    warning = PantographAmberDark,
    onWarning = Color(0xFF281900),
    glow = GriffinRedDark.copy(alpha = 0.18f),
    heroGradientStart = Color(0xFFFFEBED),
    heroGradientEnd = Color(0xFFF1F5F9),
    chartGrid = Color(0xFFCBD5E1),
    chartOvertime = PantographAmberDark
)

val LocalRailLogExtendedColors = staticCompositionLocalOf { LightRailLogExtendedColors }
