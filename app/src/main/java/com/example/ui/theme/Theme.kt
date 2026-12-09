package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.model.AppThemeMode

@Immutable
data class NahiExtendedColors(
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val glassSurface: Color,
    val glassElevated: Color,
    val glassBorder: Color,
    val purpleAccent: Color,
    val blueAccent: Color,
    val cyanActive: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
)

private val DarkExtendedColors = NahiExtendedColors(
    isDark = true,
    backgroundTop = NightVoid,
    backgroundBottom = DeepNavy,
    glassSurface = CardNavy.copy(alpha = 0.88f),
    glassElevated = ElevatedNavy.copy(alpha = 0.92f),
    glassBorder = BorderSubtleDark.copy(alpha = 0.65f),
    purpleAccent = ElectricPurple,
    blueAccent = VividBlue,
    cyanActive = CyanPulse,
    success = EmeraldSuccess,
    warning = AmberWarning,
    error = CoralError,
    textPrimary = TextPrimaryDark,
    textSecondary = TextSecondaryDark,
    textMuted = TextMutedDark
)

private val LightExtendedColors = NahiExtendedColors(
    isDark = false,
    backgroundTop = CloudSurface,
    backgroundBottom = SoftLavenderTint.copy(alpha = 0.45f),
    glassSurface = PureWhiteCard.copy(alpha = 0.95f),
    glassElevated = SoftLavenderTint.copy(alpha = 0.55f),
    glassBorder = BorderSubtleLight,
    purpleAccent = ElectricPurpleLight,
    blueAccent = VividBlueLight,
    cyanActive = CyanLight,
    success = EmeraldSuccess,
    warning = AmberWarning,
    error = CoralError,
    textPrimary = TextPrimaryLight,
    textSecondary = TextSecondaryLight,
    textMuted = TextSecondaryLight.copy(alpha = 0.7f)
)

val LocalNahiColors = staticCompositionLocalOf { DarkExtendedColors }

private val NahiDarkColorScheme = darkColorScheme(
    primary = ElectricPurple,
    onPrimary = Color.White,
    primaryContainer = ElevatedNavy,
    onPrimaryContainer = TextPrimaryDark,
    secondary = VividBlue,
    onSecondary = Color.White,
    secondaryContainer = CardNavy,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = CyanPulse,
    onTertiary = Color.White,
    background = NightVoid,
    onBackground = TextPrimaryDark,
    surface = DeepNavy,
    onSurface = TextPrimaryDark,
    surfaceVariant = CardNavy,
    onSurfaceVariant = TextSecondaryDark,
    outline = BorderSubtleDark,
    error = CoralError,
    onError = Color.White
)

private val NahiLightColorScheme = lightColorScheme(
    primary = ElectricPurpleLight,
    onPrimary = Color.White,
    primaryContainer = SoftLavenderTint,
    onPrimaryContainer = TextPrimaryLight,
    secondary = VividBlueLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = TextPrimaryLight,
    tertiary = CyanLight,
    onTertiary = Color.White,
    background = CloudSurface,
    onBackground = TextPrimaryLight,
    surface = PureWhiteCard,
    onSurface = TextPrimaryLight,
    surfaceVariant = Color(0xFFEEF2FF),
    onSurfaceVariant = TextSecondaryLight,
    outline = BorderSubtleLight,
    error = CoralError,
    onError = Color.White
)

val NahiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NahiTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) NahiDarkColorScheme else NahiLightColorScheme
    val extendedColors = if (isDark) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalNahiColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NahiTypography,
            shapes = NahiShapes,
            content = content
        )
    }
}
