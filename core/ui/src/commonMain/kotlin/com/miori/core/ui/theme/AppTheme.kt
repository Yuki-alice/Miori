package com.miori.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.miori.core.database.repository.AccentPalette
import com.miori.core.database.repository.AppThemeMode
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

@Immutable
data class AppSemanticColors(
    val success: Color,
    val warning: Color,
    val danger: Color,
    val novelAccent: Color,
    val scrim: Color,
    val dividerSubtle: Color,
    val badgeMutedBg: Color,
    val badgeMutedFg: Color,
)

private val LightSemanticColors = AppSemanticColors(
    success = Color(0xFF16A34A),
    warning = Color(0xFFD97706),
    danger = Color(0xFFD94A4A),
    novelAccent = Color(0xFF2563EB),
    scrim = Color.Black.copy(alpha = 0.34f),
    dividerSubtle = Color.Black.copy(alpha = 0.065f),
    badgeMutedBg = Color(0xFF14161A).copy(alpha = 0.64f),
    badgeMutedFg = Color.White,
)

private val DarkSemanticColors = AppSemanticColors(
    success = Color(0xFF22C55E),
    warning = Color(0xFFF59E0B),
    danger = Color(0xFFEF5350),
    novelAccent = Color(0xFF60A5FA),
    scrim = Color.Black.copy(alpha = 0.56f),
    dividerSubtle = Color.White.copy(alpha = 0.075f),
    badgeMutedBg = Color(0xFF101216).copy(alpha = 0.72f),
    badgeMutedFg = Color.White,
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

object AppTheme {
    val semantic: AppSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSemanticColors.current
}

fun AccentPalette.seedColor(): Color? = when (this) {
    AccentPalette.SKY -> Color(0xFF3478F6)
    AccentPalette.TEAL -> Color(0xFF0D9488)
    AccentPalette.VIOLET -> Color(0xFF6D5CE7)
    AccentPalette.AMBER -> Color(0xFFD97706)
    AccentPalette.ROSE -> Color(0xFFE14B7B)
    AccentPalette.MONET -> null
}

@Composable
fun AppRootTheme(
    themeMode: AppThemeMode,
    accentPalette: AccentPalette = AccentPalette.SKY,
    onDarkThemeChanged: (Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = when (themeMode) {
        AppThemeMode.DARK, AppThemeMode.AMOLED_DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }
    LaunchedEffect(effectiveDark) {
        onDarkThemeChanged(effectiveDark)
    }

    val useMonetEngine = accentPalette != AccentPalette.SKY
    val keyColor = accentPalette.seedColor()
    val colorMode = when {
        themeMode == AppThemeMode.AMOLED_DARK -> {
            if (useMonetEngine) ColorSchemeMode.MonetDark else ColorSchemeMode.Dark
        }
        themeMode == AppThemeMode.DARK -> {
            if (useMonetEngine) ColorSchemeMode.MonetDark else ColorSchemeMode.Dark
        }
        themeMode == AppThemeMode.LIGHT -> {
            if (useMonetEngine) ColorSchemeMode.MonetLight else ColorSchemeMode.Light
        }
        else -> {
            if (useMonetEngine) ColorSchemeMode.MonetSystem else ColorSchemeMode.System
        }
    }

    val controller = remember(colorMode, keyColor, effectiveDark) {
        ThemeController(
            colorSchemeMode = colorMode,
            keyColor = keyColor,
            colorSpec = ThemeColorSpec.Spec2025,
            paletteStyle = ThemePaletteStyle.TonalSpot,
            isDark = effectiveDark,
        )
    }

    val semanticColors = if (effectiveDark) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        if (themeMode == AppThemeMode.AMOLED_DARK) {
            val baseColors = controller.currentColors()
            val amoledColors = remember(baseColors) {
                baseColors.copy(
                    background = Color.Black,
                    surface = Color.Black,
                    surfaceContainer = Color(0xFF101216),
                    surfaceContainerHigh = Color(0xFF181B21),
                    surfaceContainerHighest = Color(0xFF20242C),
                    surfaceVariant = Color(0xFF1C2028),
                )
            }
            MiuixTheme(colors = amoledColors, content = content)
        } else {
            MiuixTheme(controller = controller, content = content)
        }
    }
}
