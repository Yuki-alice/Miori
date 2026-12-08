package com.miori.feature.novel.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import com.github.panpf.zoomimage.CoilZoomAsyncImage
import com.github.panpf.zoomimage.rememberCoilZoomState
import com.miori.core.database.repository.NovelReadingMode
import com.miori.core.database.repository.NovelTheme
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.ImageRequest
import com.miori.core.ui.components.AppFilterChip
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.AppToggleRow
import com.miori.core.ui.effect.ContinuousGlassBottomBar
import com.miori.core.ui.reader.ReaderAdaptivePanel
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.AppStroke
import com.miori.core.ui.theme.AppTheme
import com.miori.core.ui.theme.MotionTokens
import com.miori.core.ui.theme.localizedLabel
import com.miori.feature.novel.resources.Res
import com.miori.feature.novel.resources.novel_illustration_close
import com.miori.feature.novel.resources.novel_illustration_lightbox
import com.miori.feature.novel.resources.novel_next_chapter
import com.miori.feature.novel.resources.novel_previous_chapter
import com.miori.feature.novel.resources.novel_settings
import com.miori.feature.novel.resources.novel_settings_font_size
import com.miori.feature.novel.resources.novel_settings_indent
import com.miori.feature.novel.resources.novel_settings_line_height
import com.miori.feature.novel.resources.novel_settings_local_scope
import com.miori.feature.novel.resources.novel_settings_local_scope_disabled
import com.miori.feature.novel.resources.novel_settings_local_scope_enabled
import com.miori.feature.novel.resources.novel_settings_margins
import com.miori.feature.novel.resources.novel_settings_paragraph_spacing
import com.miori.feature.novel.resources.novel_settings_reading_group
import com.miori.feature.novel.resources.novel_settings_reading_mode
import com.miori.feature.novel.resources.novel_settings_theme
import com.miori.feature.novel.resources.novel_settings_typography_group
import com.miori.feature.novel.resources.novel_settings_use_global
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

internal data class NovelThemePalette(
    val background: Color,
    val text: Color,
    val secondaryText: Color,
    val divider: Color,
)

internal fun NovelTheme.palette(): NovelThemePalette = when (this) {
    NovelTheme.PAPER -> NovelThemePalette(
        background = Color(0xFFFBF7EE),
        text = Color(0xFF26231D),
        secondaryText = Color(0xFF6B655B),
        divider = Color(0xFFE0D7C6),
    )
    NovelTheme.SEPIA -> NovelThemePalette(
        background = Color(0xFFEEDFC4),
        text = Color(0xFF3B2F23),
        secondaryText = Color(0xFF6D5A47),
        divider = Color(0xFFD5BE99),
    )
    NovelTheme.DARK -> NovelThemePalette(
        background = Color(0xFF181A1E),
        text = Color(0xFFD5D8DC),
        secondaryText = Color(0xFF8B929B),
        divider = Color(0xFF2C3038),
    )
    NovelTheme.AMOLED -> NovelThemePalette(
        background = Color.Black,
        text = Color(0xFFC8CDD3),
        secondaryText = Color(0xFF7B818B),
        divider = Color(0xFF202226),
    )
}

@Composable
internal fun NovelBottomHud(
    state: NovelReaderState,
    backdrop: LayerBackdrop?,
    blurStyle: TopBarBlurStyle,
    onAction: (NovelReaderAction) -> Unit,
) {
    ContinuousGlassBottomBar(
        backdrop = backdrop,
        style = blurStyle,
        modifier = Modifier.fillMaxWidth(),
    ) {
        val hudInk = MiuixTheme.colorScheme.onSurface
        CompositionLocalProvider(LocalContentColor provides hudInk) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = AppTheme.semantic.dividerSubtle)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = AppSpacing.l, vertical = AppSpacing.tight),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                    ) {
                        IconButton(
                            onClick = { onAction(NovelReaderAction.PrevChapter) },
                            enabled = state.hasPrevChapter,
                        ) {
                            Icon(
                                imageVector = AppIcons.ChevronBackward,
                                contentDescription = stringResource(Res.string.novel_previous_chapter),
                                tint = hudInk.copy(alpha = if (state.hasPrevChapter) 1f else 0.38f),
                            )
                        }

                        var seekRatio by remember(state.currentChapter?.id) { mutableStateOf<Float?>(null) }
                        val displayRatio = (seekRatio ?: state.progressRatio).coerceIn(0f, 1f)
                        Slider(
                            value = displayRatio,
                            onValueChange = { seekRatio = it },
                            onValueChangeFinished = {
                                seekRatio?.let { ratio ->
                                    onAction(NovelReaderAction.SeekToCharOffset((ratio * (state.totalChars - 1)).roundToInt()))
                                }
                                seekRatio = null
                            },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f),
                        )

                        Text(
                            text = "${(displayRatio * 100).roundToInt()}%",
                            style = MiuixTheme.textStyles.footnote1,
                            color = hudInk,
                            modifier = Modifier.widthIn(min = AppSize.compactControl),
                        )

                        IconButton(
                            onClick = { onAction(NovelReaderAction.NextChapter) },
                            enabled = state.hasNextChapter,
                        ) {
                            Icon(
                                imageVector = AppIcons.ChevronForward,
                                contentDescription = stringResource(Res.string.novel_next_chapter),
                                tint = hudInk.copy(alpha = if (state.hasNextChapter) 1f else 0.38f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                    ) {
                        NovelReadingMode.entries.forEach { mode ->
                            AppFilterChip(
                                label = mode.localizedLabel,
                                selected = state.preferences.readingMode == mode,
                                onClick = { onAction(NovelReaderAction.UpdateReadingMode(mode)) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NovelSettingsPanel(
    visible: Boolean,
    isWide: Boolean,
    state: NovelReaderState,
    onAction: (NovelReaderAction) -> Unit,
) {
    ReaderAdaptivePanel(
        visible = visible,
        isWide = isWide,
        title = stringResource(Res.string.novel_settings),
        onDismiss = { onAction(NovelReaderAction.ToggleSettingsSheet) },
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SwitchPreference(
                    checked = state.isPerBookOverride,
                    onCheckedChange = { onAction(NovelReaderAction.TogglePerBookScope(it)) },
                    title = stringResource(Res.string.novel_settings_local_scope),
                    summary = if (state.isPerBookOverride) stringResource(Res.string.novel_settings_local_scope_enabled) else stringResource(Res.string.novel_settings_local_scope_disabled),
                )
                if (state.isPerBookOverride) {
                    TextButton(
                        text = stringResource(Res.string.novel_settings_use_global),
                        onClick = { onAction(NovelReaderAction.ResetPerBookOverride) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AppSpacing.l, vertical = AppSpacing.tight),
                    )
                }
            }
        }

        Column {
            SmallTitle(text = stringResource(Res.string.novel_settings_reading_group))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(AppSpacing.l),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
                ) {
                    Text(text = stringResource(Res.string.novel_settings_reading_mode), style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                    ) {
                        NovelReadingMode.entries.forEach { mode ->
                            AppFilterChip(
                                label = mode.localizedLabel,
                                selected = state.preferences.readingMode == mode,
                                onClick = { onAction(NovelReaderAction.UpdateReadingMode(mode)) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Text(text = stringResource(Res.string.novel_settings_theme), style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.tight),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                    ) {
                        NovelTheme.entries.forEach { theme ->
                            val pal = theme.palette()
                            val selected = state.preferences.theme == theme
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(AppRadius.chip))
                                    .background(pal.background)
                                    .border(
                                        width = if (selected) AppStroke.selected else AppStroke.standard,
                                        color = if (selected) MiuixTheme.colorScheme.primary else pal.divider,
                                        shape = RoundedCornerShape(AppRadius.chip),
                                    )
                                    .clickable { onAction(NovelReaderAction.UpdateTheme(theme)) }
                                    .padding(horizontal = AppSpacing.inset, vertical = AppSpacing.interItem),
                            ) {
                                Text(
                                    text = theme.localizedLabel,
                                    color = pal.text,
                                    style = MiuixTheme.textStyles.footnote1,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }
            }
        }

        Column {
            SmallTitle(text = stringResource(Res.string.novel_settings_typography_group))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(AppSpacing.l),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.tight),
                ) {
                    Text(
                        text = stringResource(Res.string.novel_settings_font_size, state.preferences.fontSizeSp),
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                    )
                    Slider(
                        value = state.preferences.fontSizeSp.toFloat(),
                        onValueChange = { onAction(NovelReaderAction.UpdateFontSize(it.roundToInt())) },
                        valueRange = 12f..32f,
                    )

                    val lineHeightLabel = "${(state.preferences.lineHeightMultiplier * 10).roundToInt() / 10.0}x"
                    Text(
                        text = stringResource(Res.string.novel_settings_line_height, lineHeightLabel),
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                    )
                    Slider(
                        value = state.preferences.lineHeightMultiplier,
                        onValueChange = { onAction(NovelReaderAction.UpdateLineHeight(it)) },
                        valueRange = 1.2f..2.2f,
                    )

                    Text(
                        text = stringResource(Res.string.novel_settings_paragraph_spacing, state.preferences.paragraphSpacingDp),
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                    )
                    Slider(
                        value = state.preferences.paragraphSpacingDp.toFloat(),
                        onValueChange = { onAction(NovelReaderAction.UpdateParagraphSpacing(it.roundToInt())) },
                        valueRange = 4f..32f,
                    )

                    Text(
                        text = stringResource(Res.string.novel_settings_margins, state.preferences.paddingHorizontalDp),
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                    )
                    Slider(
                        value = state.preferences.paddingHorizontalDp.toFloat(),
                        onValueChange = { onAction(NovelReaderAction.UpdateHorizontalPadding(it.roundToInt())) },
                        valueRange = 10f..44f,
                    )

                    AppToggleRow(
                        label = stringResource(Res.string.novel_settings_indent),
                        checked = state.preferences.firstLineIndent,
                        onCheckedChange = { onAction(NovelReaderAction.UpdateFirstLineIndent(it)) },
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(AppSpacing.compact))
    }
}

@Composable
internal fun NovelIllustrationLightbox(
    image: ImageRequest?,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(
        visible = image != null,
        enter = fadeIn(MotionTokens.tween()),
        exit = fadeOut(MotionTokens.tween(MotionTokens.durationShort)),
    ) {
        val target = image ?: return@AnimatedVisibility
        val zoomState = rememberCoilZoomState()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f)),
        ) {
            CoilZoomAsyncImage(
                model = target,
                contentDescription = stringResource(Res.string.novel_illustration_lightbox),
                zoomState = zoomState,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
                onTap = { onDismiss() },
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(AppSpacing.l),
            ) {
                Icon(
                    imageVector = AppIcons.Close,
                    contentDescription = stringResource(Res.string.novel_illustration_close),
                    tint = Color.White,
                )
            }
        }
    }
}
