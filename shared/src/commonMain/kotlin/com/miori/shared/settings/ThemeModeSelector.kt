package com.miori.shared.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSpacing
import com.miori.shared.resources.Res
import com.miori.shared.resources.settings_theme_dark
import com.miori.shared.resources.settings_theme_light
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ThemeModeSelector(
    themeMode: AppThemeMode,
    systemDark: Boolean,
    onThemeModeChange: (AppThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDarkSelected = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK, AppThemeMode.AMOLED_DARK -> true
        AppThemeMode.SYSTEM -> systemDark
    }
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.m),
        ) {
            ThemeModePreview(
                dark = false,
                isSelected = !isDarkSelected,
                onClick = { onThemeModeChange(AppThemeMode.LIGHT) },
                modifier = Modifier.weight(1f),
            )
            ThemeModePreview(
                dark = true,
                isSelected = isDarkSelected,
                onClick = {
                    val target = if (themeMode == AppThemeMode.AMOLED_DARK) {
                        AppThemeMode.AMOLED_DARK
                    } else {
                        AppThemeMode.DARK
                    }
                    onThemeModeChange(target)
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ThemeModePreview(
    dark: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.selectable(
            selected = isSelected,
            role = Role.RadioButton,
            onClick = onClick,
        ),
        cornerRadius = AppRadius.row,
        insideMargin = PaddingValues(bottom = AppSpacing.xs),
        colors = CardDefaults.defaultColors(color = Color.Transparent),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.64f)
                .border(
                    width = AppSpacing.subtle,
                    color = if (isSelected) MiuixTheme.colorScheme.primary else Color.Transparent,
                    shape = RoundedCornerShape(AppRadius.row),
                )
                .padding(AppSpacing.compact),
        ) {
            ThemeModeIllustration(dark = dark, modifier = Modifier.matchParentSize())
        }
        Text(
            text = if (dark) stringResource(Res.string.settings_theme_dark) else stringResource(Res.string.settings_theme_light),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = AppSpacing.s),
            color = if (isSelected) {
                MiuixTheme.colorScheme.primary
            } else {
                MiuixTheme.colorScheme.onSurfaceSecondary
            },
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

/** The same wallpaper sits behind both samples; only the settings cards change theme. */
@Composable
private fun ThemeModeIllustration(dark: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.clip(RoundedCornerShape(AppRadius.action))) {
        val width = size.width
        val height = size.height
        drawRect(Brush.linearGradient(listOf(Color(0xFF263F7C), Color(0xFF443483), Color(0xFF252B73))))
        drawRect(Brush.radialGradient(listOf(Color(0xFF6E9CD7), Color.Transparent), Offset(width * 0.12f, 0f), width * 0.74f))
        drawRect(Brush.radialGradient(listOf(Color(0xFFD39EAD), Color.Transparent), Offset(width * 0.39f, height * 1.2f), width * 0.67f))
        drawRect(Brush.radialGradient(listOf(Color(0xFF8173CB), Color.Transparent), Offset(width * 0.82f, height * 0.66f), width * 0.51f))
        val card = if (dark) Color(0xD8211D32) else Color(0xD8E8E3F3)
        val ink = if (dark) Color(0xFF8C83AB) else Color(0xFF8B7EAA)
        repeat(2) { index ->
            val top = height * (0.21f + 0.33f * index)
            drawRoundRect(
                color = card,
                topLeft = Offset(width * 0.09f, top),
                size = Size(width * 0.82f, height * 0.275f),
                cornerRadius = CornerRadius(height * 0.047f),
            )
            for ((offset, span) in listOf(0.073f to 0.255f, 0.155f to 0.706f)) {
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(width * 0.147f, top + height * offset),
                    size = Size(width * span, height * 0.046f),
                    cornerRadius = CornerRadius(height * 0.024f),
                )
            }
        }
    }
}

internal fun themeModeFollowingSystem(followSystem: Boolean, systemDark: Boolean): AppThemeMode =
    if (followSystem) {
        AppThemeMode.SYSTEM
    } else if (systemDark) {
        AppThemeMode.DARK
    } else {
        AppThemeMode.LIGHT
    }
