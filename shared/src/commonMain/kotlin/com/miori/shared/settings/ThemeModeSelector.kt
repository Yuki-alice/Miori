package com.miori.shared.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ThemeModeSelector(
    themeMode: AppThemeMode,
    systemDark: Boolean,
    wide: Boolean,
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
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
        ) {
            ThemeModePreview(
                dark = false,
                wide = wide,
                isSelected = !isDarkSelected,
                onClick = { onThemeModeChange(AppThemeMode.LIGHT) },
                modifier = Modifier.weight(1f),
            )
            ThemeModePreview(
                dark = true,
                wide = wide,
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
    wide: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.semantics(mergeDescendants = true) {
            role = Role.RadioButton
            selected = isSelected
        },
        cornerRadius = AppRadius.themeTile,
        insideMargin = PaddingValues(vertical = AppSpacing.compact),
        colors = CardDefaults.defaultColors(color = Color.Transparent),
        onClick = onClick,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .squircleBorder(
                    width = AppSpacing.subtle,
                    color = if (isSelected) MiuixTheme.colorScheme.primary else Color.Transparent,
                    cornerRadius = AppRadius.themeTile,
                )
                .padding(AppSpacing.compact),
        ) {
            ThemeModeIllustration(dark = dark, wide = wide)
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

@Composable
private fun ThemeModeIllustration(
    dark: Boolean,
    wide: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(if (wide) 2f else 1f)
            .squircleClip(AppRadius.panel),
    ) {
        drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF406EFF), Color(0xFF55B9FA))),
        )
        val illustrationWidth = size.width * if (wide) 0.7f else 1f
        val start = (size.width - illustrationWidth) / 2f
        val unitX = illustrationWidth / 680f
        val unitY = size.height / 680f
        val cornerUnit = minOf(unitX, unitY)
        val panelColor = if (dark) {
            Color.Black.copy(alpha = 0.2f)
        } else {
            Color.White.copy(alpha = 0.2f)
        }
        val lineColor = if (dark) {
            Color.White.copy(alpha = 0.35f)
        } else {
            Color(0xFF285ABC).copy(alpha = 0.6f)
        }
        for (top in listOf(148f, 356f)) {
            drawRoundRect(
                color = panelColor,
                topLeft = Offset(start + 48f * unitX, top * unitY),
                size = Size(584f * unitX, 176f * unitY),
                cornerRadius = CornerRadius(44f * cornerUnit),
            )
            for ((offset, width) in listOf(52f to 460f, 100f to 312f)) {
                drawRoundRect(
                    color = lineColor,
                    topLeft = Offset(start + 112f * unitX, (top + offset) * unitY),
                    size = Size(width * unitX, 24f * unitY),
                    cornerRadius = CornerRadius(12f * cornerUnit),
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
