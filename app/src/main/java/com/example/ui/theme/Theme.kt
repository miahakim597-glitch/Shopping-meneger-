package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class HakimColors(
    val royalRed: Color,
    val onRoyalRed: Color,
    val royalRedSoft: Color,
    val navyBlue: Color,
    val onNavyBlue: Color,
    val navySoft: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val cardBorder: Color,
    val mutedText: Color,
    val isDark: Boolean,
)

val LightHakimColors = HakimColors(
    royalRed = RoyalRed,
    onRoyalRed = PureWhite,
    royalRedSoft = RoyalRedContainer,
    navyBlue = NavyBlue,
    onNavyBlue = PureWhite,
    navySoft = NavyBlueContainer,
    success = EmeraldGreen,
    successSoft = EmeraldContainer,
    warning = AmberWarning,
    warningSoft = AmberContainer,
    danger = CrimsonDanger,
    dangerSoft = CrimsonContainer,
    cardBorder = LightGrayBorder,
    mutedText = MutedSlate,
    isDark = false,
)

val DarkHakimColors = HakimColors(
    royalRed = Color(0xFFFF4D67),
    onRoyalRed = PureWhite,
    royalRedSoft = Color(0xFF42121D),
    navyBlue = Color(0xFF3B6FD4),
    onNavyBlue = PureWhite,
    navySoft = Color(0xFF192B4D),
    success = Color(0xFF4ADE80),
    successSoft = Color(0xFF113521),
    warning = Color(0xFFFBBF24),
    warningSoft = Color(0xFF3D2A0D),
    danger = Color(0xFFF87171),
    dangerSoft = Color(0xFF3F1519),
    cardBorder = DarkBorder,
    mutedText = Color(0xFF94A3B8),
    isDark = true,
)

val LocalHakimColors = staticCompositionLocalOf { LightHakimColors }

private val LightColorScheme = lightColorScheme(
    primary = NavyBlue,
    onPrimary = PureWhite,
    primaryContainer = NavyBlueContainer,
    onPrimaryContainer = NavyBlue,
    secondary = RoyalRed,
    onSecondary = PureWhite,
    secondaryContainer = RoyalRedContainer,
    onSecondaryContainer = RoyalRedDark,
    tertiary = RoyalRed,
    onTertiary = PureWhite,
    background = SoftWhite,
    onBackground = DarkSlateText,
    surface = PureWhite,
    onSurface = DarkSlateText,
    surfaceVariant = LightGraySurface,
    onSurfaceVariant = MutedSlate,
    outline = LightGrayBorder,
    error = CrimsonDanger,
    onError = PureWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonDanger,
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF6096FF),
    onPrimary = DarkBackground,
    primaryContainer = Color(0xFF192B4D),
    onPrimaryContainer = Color(0xFFDCE7FF),
    secondary = Color(0xFFFF5A73),
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFF4D1521),
    onSecondaryContainer = Color(0xFFFFD9DF),
    tertiary = Color(0xFFFF5A73),
    onTertiary = PureWhite,
    background = DarkBackground,
    onBackground = PureWhite,
    surface = DarkSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = DarkBorder,
    error = Color(0xFFF87171),
    onError = DarkBackground,
    errorContainer = Color(0xFF451A1E),
    onErrorContainer = Color(0xFFFECACA),
)

val HakimShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun HakimShopTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val hakimColors = if (darkTheme) DarkHakimColors else LightHakimColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalHakimColors provides hakimColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HakimTypography,
            shapes = HakimShapes,
            content = content,
        )
    }
}
