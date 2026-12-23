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
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

data class PrintSetuExtendedColors(
    val isDark: Boolean,
    val inputBackground: Color,
    val cardBorder: Color,
    val strongBorder: Color,
    val textMuted: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val orangeAccent: Color,
    val keyAccent: Color,
    val codeBackground: Color,
    val codeText: Color
)

private val DarkExtended = PrintSetuExtendedColors(
    isDark = true,
    inputBackground = DarkInput,
    cardBorder = DarkOutline,
    strongBorder = DarkOutlineStrong,
    textMuted = DarkTextMuted,
    success = SuccessDark,
    successContainer = SuccessDarkContainer,
    warning = WarningDark,
    warningContainer = WarningDarkContainer,
    danger = DangerDark,
    dangerContainer = DangerDarkContainer,
    orangeAccent = OrangeAccentDark,
    keyAccent = IndigoKeyDark,
    codeBackground = Color(0xFF050811),
    codeText = Color(0xFF7DD3FC)
)

private val LightExtended = PrintSetuExtendedColors(
    isDark = false,
    inputBackground = LightInput,
    cardBorder = LightOutline,
    strongBorder = LightOutlineStrong,
    textMuted = LightTextMuted,
    success = SuccessLight,
    successContainer = SuccessLightContainer,
    warning = WarningLight,
    warningContainer = WarningLightContainer,
    danger = DangerLight,
    dangerContainer = DangerLightContainer,
    orangeAccent = OrangeAccentLight,
    keyAccent = IndigoKeyLight,
    codeBackground = Color(0xFF0F172A),
    codeText = Color(0xFF7DD3FC)
)

val LocalPrintSetuColors = staticCompositionLocalOf { DarkExtended }

object PrintSetuTheme {
    val colors: PrintSetuExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPrintSetuColors.current
}

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = TealButton,
    onSecondary = Color.White,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = DarkOutlineStrong,
    error = DangerDark,
    onError = Color(0xFF2B080A),
    errorContainer = DangerDarkContainer,
    onErrorContainer = DangerDark
)

private val LightColors = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = TealButton,
    onSecondary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = LightOutlineStrong,
    error = DangerLight,
    onError = Color.White,
    errorContainer = DangerLightContainer,
    onErrorContainer = DangerLight
)

val PrintSetuShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun PrintSetuAdminTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val extended = if (darkTheme) DarkExtended else LightExtended

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalPrintSetuColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PrintSetuTypography,
            shapes = PrintSetuShapes,
            content = content
        )
    }
}
