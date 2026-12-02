package pl.raillog.app.core.designsystem

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = GriffinRedLight,
    onPrimary = Color(0xFF3B0008),
    primaryContainer = Color(0xFF6E101C),
    onPrimaryContainer = Color(0xFFFFDADB),
    inversePrimary = GriffinRedDark,
    secondary = PantographAmber,
    onSecondary = Color(0xFF241600),
    secondaryContainer = Color(0xFF4B3300),
    onSecondaryContainer = Color(0xFFFFDEA6),
    tertiary = SignalGreen,
    onTertiary = Color(0xFF002114),
    tertiaryContainer = Color(0xFF075638),
    onTertiaryContainer = Color(0xFF9AF2C3),
    background = CarbonDarkBackground,
    onBackground = CarbonDarkTextPrimary,
    surface = CarbonDarkSurface,
    onSurface = CarbonDarkTextPrimary,
    surfaceVariant = CarbonDarkSurfaceElevated,
    onSurfaceVariant = CarbonDarkTextSecondary,
    surfaceTint = GriffinRedLight,
    inverseSurface = Color(0xFFE2E8F0),
    inverseOnSurface = Color(0xFF0A0E14),
    error = GriffinErrorDark,
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8995A6),
    outlineVariant = CarbonDarkBorderSubtle,
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF303A4A),
    surfaceContainerLowest = CarbonDarkBackground,
    surfaceContainerLow = Color(0xFF10151D),
    surfaceContainer = CarbonDarkSurfaceContainer,
    surfaceContainerHigh = CarbonDarkSurfaceContainerHigh,
    surfaceContainerHighest = CarbonDarkSurfaceContainerHighest,
    surfaceDim = Color(0xFF0A0E14),
    primaryFixed = Color(0xFFFFDADB),
    primaryFixedDim = Color(0xFFFFB4BA),
    onPrimaryFixed = Color(0xFF410009),
    onPrimaryFixedVariant = Color(0xFF8F001A),
    secondaryFixed = Color(0xFFFFDEA6),
    secondaryFixedDim = Color(0xFFFFB951),
    onSecondaryFixed = Color(0xFF281900),
    onSecondaryFixedVariant = Color(0xFF5C4300),
    tertiaryFixed = Color(0xFF9AF2C3),
    tertiaryFixedDim = Color(0xFF7BD5A6),
    onTertiaryFixed = Color(0xFF002114),
    onTertiaryFixedVariant = Color(0xFF005231)
)

private val LightColorScheme = lightColorScheme(
    primary = GriffinRedDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDADB),
    onPrimaryContainer = Color(0xFF410009),
    inversePrimary = GriffinRedLight,
    secondary = PantographAmberDark,
    onSecondary = Color(0xFF281900),
    secondaryContainer = Color(0xFFFFDEA6),
    onSecondaryContainer = Color(0xFF281900),
    tertiary = SignalGreenDark,
    onTertiary = Color(0xFF002114),
    tertiaryContainer = Color(0xFF9AF2C3),
    onTertiaryContainer = Color(0xFF002114),
    background = TechnicalLightBackground,
    onBackground = TechnicalLightTextPrimary,
    surface = TechnicalLightSurface,
    onSurface = TechnicalLightTextPrimary,
    surfaceVariant = TechnicalLightSurfaceContainerHigh,
    onSurfaceVariant = TechnicalLightTextSecondary,
    surfaceTint = GriffinRedDark,
    inverseSurface = TechnicalLightTextPrimary,
    inverseOnSurface = Color(0xFFF8FAFC),
    error = GriffinError,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF64748B),
    outlineVariant = TechnicalLightBorder,
    scrim = Color(0xFF000000),
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFCFDFE),
    surfaceContainer = TechnicalLightSurfaceContainer,
    surfaceContainerHigh = TechnicalLightSurfaceContainerHigh,
    surfaceContainerHighest = TechnicalLightSurfaceContainerHighest,
    surfaceDim = TechnicalLightSurfaceContainerHighest,
    primaryFixed = Color(0xFFFFDADB),
    primaryFixedDim = Color(0xFFFFB4BA),
    onPrimaryFixed = Color(0xFF410009),
    onPrimaryFixedVariant = Color(0xFF8F001A),
    secondaryFixed = Color(0xFFFFDEA6),
    secondaryFixedDim = Color(0xFFFFB951),
    onSecondaryFixed = Color(0xFF281900),
    onSecondaryFixedVariant = Color(0xFF5C4300),
    tertiaryFixed = Color(0xFF9AF2C3),
    tertiaryFixedDim = Color(0xFF7BD5A6),
    onTertiaryFixed = Color(0xFF002114),
    onTertiaryFixedVariant = Color(0xFF005231)
)

object RailLogTheme {
    val extendedColors: RailLogExtendedColors
        @Composable get() = LocalRailLogExtendedColors.current

    @Composable
    operator fun invoke(
        darkTheme: Boolean = isSystemInDarkTheme(),
        content: @Composable () -> Unit
    ) {
        val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
        val extendedColors = if (darkTheme) DarkRailLogExtendedColors else LightRailLogExtendedColors
        val view = LocalView.current
        if (!view.isInEditMode) {
            SideEffect {
                val window = (view.context as? Activity)?.window ?: return@SideEffect
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }

        CompositionLocalProvider(LocalRailLogExtendedColors provides extendedColors) {
            MaterialTheme(
                colorScheme = colorScheme,
                typography = Typography,
                shapes = RailLogShapes,
                content = content
            )
        }
    }

    @Composable
    operator fun invoke(
        themeMode: AppThemeMode,
        content: @Composable () -> Unit
    ) {
        val darkTheme = when (themeMode) {
            AppThemeMode.DARK -> true
            AppThemeMode.LIGHT -> false
            AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        }
        invoke(darkTheme = darkTheme, content = content)
    }
}
