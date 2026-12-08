package com.miori.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.miori.core.database.repository.ReaderBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Chrome palette for the immersive reader overlays.
 *
 * Reader HUD bars must not inherit the app theme: a light-theme user reading against a black page
 * would otherwise get a near-white glass bar glued to the bottom of the screen. Instead the bar
 * tint and ink follow the user's [ReaderBackground] so the chrome always matches the canvas.
 */
@Immutable
data class ReaderChrome(
    val barSurface: Color,
    val ink: Color,
    val divider: Color,
    val isDark: Boolean,
)

private val DarkReaderChrome = ReaderChrome(
    barSurface = Color(0xFF101216),
    ink = Color(0xFFE8E8EA),
    divider = Color.White.copy(alpha = 0.10f),
    isDark = true,
)

private val LightReaderChrome = ReaderChrome(
    barSurface = Color(0xFFFFFFFF),
    ink = Color(0xFF1A1C1E),
    divider = Color.Black.copy(alpha = 0.08f),
    isDark = false,
)

/**
 * Resolves the reader chrome palette for [background]. `SYSTEM` keeps following the app theme so
 * users who never changed the reader background see no visual change.
 */
@Composable
fun rememberReaderChrome(background: ReaderBackground): ReaderChrome {
    val colors = MiuixTheme.colorScheme
    val dividerSubtle = AppTheme.semantic.dividerSubtle
    return remember(background, colors, dividerSubtle) {
        when (background) {
            ReaderBackground.BLACK, ReaderBackground.DARK_GRAY -> DarkReaderChrome
            ReaderBackground.WHITE -> LightReaderChrome
            ReaderBackground.SYSTEM -> ReaderChrome(
                barSurface = colors.surface,
                ink = colors.onSurface,
                divider = dividerSubtle,
                isDark = colors.surface.luminance() < 0.5f,
            )
        }
    }
}
