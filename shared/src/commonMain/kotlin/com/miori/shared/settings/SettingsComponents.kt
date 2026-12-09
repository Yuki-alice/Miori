package com.miori.shared.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AccentPalette
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.AppStroke
import com.miori.core.ui.theme.localizedLabel
import com.miori.core.ui.theme.seedColor
import com.miori.shared.resources.Res
import com.miori.shared.resources.settings_accent_color
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.m)
            .padding(bottom = AppSpacing.m),
        content = { content() },
    )
}

@Composable
internal fun SettingsDirectoryRow(
    category: SettingsCategory,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val isDark = colors.surface.luminance() < 0.5f
    val highlighted = lerp(colors.surfaceContainer, colors.onSurface, if (isDark) 0.09f else 0.085f)
    val (icon, tint) = when (category) {
        SettingsCategory.APPEARANCE -> AppIcons.Tune to Color(0xFFDB9822)
        SettingsCategory.COMIC_READER -> AppIcons.Book to Color(0xFF527BE5)
        SettingsCategory.NOVEL_READER -> AppIcons.ReadingRecord to Color(0xFF946BDC)
        SettingsCategory.UPDATES_CACHE -> AppIcons.Download to Color(0xFF22A975)
        SettingsCategory.PRIVACY -> AppIcons.Hide to Color(0xFF5B7FE5)
        SettingsCategory.ABOUT -> AppIcons.Info to Color(0xFF78849C)
    }
    Row(
        modifier = Modifier.fillMaxWidth()
            .background(if (selected) highlighted else Color.Transparent)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .heightIn(min = AppSize.headerAction)
            .padding(horizontal = AppSpacing.l, vertical = AppSpacing.compact),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.inset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(AppSize.emblem)
                .clip(RoundedCornerShape(AppRadius.badge + AppSpacing.hairline))
                .background(tint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(AppSize.smallIcon))
        }
        Text(
            text = category.localizedTitle,
            style = MiuixTheme.textStyles.body1,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun SettingsActionRow(
    title: String,
    summary: String?,
    onClick: () -> Unit,
) {
    val rowShape = RoundedCornerShape(AppRadius.row)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = AppSpacing.l, vertical = AppSpacing.inset),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xxs),
        ) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!summary.isNullOrBlank()) {
                Text(
                    text = summary,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = AppIcons.ChevronForward,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(AppSize.inlineIcon),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AccentPalettePreferenceRow(
    selected: AccentPalette,
    onSelect: (AccentPalette) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.l, vertical = AppSpacing.m),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.tight),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.settings_accent_color),
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Text(
                text = selected.localizedLabel,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
        ) {
            AccentPalette.entries.forEach { palette ->
                val active = palette == selected
                val seed = palette.seedColor()
                val bg = if (active) {
                    MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)
                } else {
                    MiuixTheme.colorScheme.surfaceContainerHigh
                }
                val shape = RoundedCornerShape(AppRadius.chip)
                Row(
                    modifier = Modifier
                        .clip(shape)
                        .background(bg)
                        .then(
                            if (active) {
                                Modifier.border(AppStroke.standard, MiuixTheme.colorScheme.primary.copy(alpha = 0.55f), shape)
                            } else {
                                Modifier
                            },
                        )
                        .clickable { onSelect(palette) }
                        .padding(horizontal = AppSpacing.tight, vertical = AppSpacing.narrow),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact),
                ) {
                    Box(
                        modifier = Modifier
                            .size(AppSize.inlineIcon)
                            .clip(CircleShape)
                            .then(
                                if (seed != null) {
                                    Modifier.background(seed)
                                } else {
                                    Modifier.background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF3478F6), Color(0xFF10B981), Color(0xFFE14B7B)),
                                        ),
                                    )
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (active) {
                            Icon(
                                imageVector = AppIcons.Ok,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                    Text(
                        text = palette.localizedLabel,
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (active) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
