package com.miori.feature.comic.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.miori.core.database.repository.ReaderBackground
import com.miori.core.database.repository.ReaderScaleType
import com.miori.core.database.repository.ReadingMode
import com.miori.core.database.repository.TapZoneMode
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.AppFilterChip
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.AppToggleRow
import com.miori.core.ui.effect.ContinuousGlassBottomBar
import com.miori.core.ui.reader.ReaderAdaptivePanel
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.ReaderChrome
import com.miori.core.ui.theme.localizedLabel
import com.miori.feature.comic.resources.Res
import com.miori.feature.comic.resources.comic_next_chapter
import com.miori.feature.comic.resources.comic_page_actions
import com.miori.feature.comic.resources.comic_page_cancel
import com.miori.feature.comic.resources.comic_page_disable_crop
import com.miori.feature.comic.resources.comic_page_disable_double
import com.miori.feature.comic.resources.comic_page_enable_crop
import com.miori.feature.comic.resources.comic_page_enable_double
import com.miori.feature.comic.resources.comic_page_save
import com.miori.feature.comic.resources.comic_page_share
import com.miori.feature.comic.resources.comic_previous_chapter
import com.miori.feature.comic.resources.comic_reading_mode_rtl_short
import com.miori.feature.comic.resources.comic_settings
import com.miori.feature.comic.resources.comic_settings_background
import com.miori.feature.comic.resources.comic_settings_crop
import com.miori.feature.comic.resources.comic_settings_crop_summary
import com.miori.feature.comic.resources.comic_settings_dim
import com.miori.feature.comic.resources.comic_settings_double_page
import com.miori.feature.comic.resources.comic_settings_double_page_summary
import com.miori.feature.comic.resources.comic_settings_layout_group
import com.miori.feature.comic.resources.comic_settings_local_scope
import com.miori.feature.comic.resources.comic_settings_local_scope_disabled
import com.miori.feature.comic.resources.comic_settings_local_scope_enabled
import com.miori.feature.comic.resources.comic_settings_mode_group
import com.miori.feature.comic.resources.comic_settings_paging_group
import com.miori.feature.comic.resources.comic_settings_preload
import com.miori.feature.comic.resources.comic_settings_preload_count
import com.miori.feature.comic.resources.comic_settings_reading_mode
import com.miori.feature.comic.resources.comic_settings_scale
import com.miori.feature.comic.resources.comic_settings_show_page
import com.miori.feature.comic.resources.comic_settings_tap_zone
import com.miori.feature.comic.resources.comic_settings_use_global
import com.miori.feature.comic.resources.comic_settings_volume_keys
import com.miori.feature.comic.resources.comic_settings_webtoon_padding
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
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
import top.yukonga.miuix.kmp.window.WindowDialog
import kotlin.math.roundToInt

@Composable
internal fun ComicBottomHud(
    state: ComicReaderState,
    backdrop: LayerBackdrop?,
    blurStyle: TopBarBlurStyle,
    chrome: ReaderChrome,
    onAction: (ComicReaderAction) -> Unit,
) {
    val baseColors = MiuixTheme.colorScheme
    MiuixTheme(
        colors = baseColors.copy(
            background = chrome.barSurface,
            surface = chrome.barSurface,
            surfaceContainer = if (chrome.isDark) Color(0xFF1A1D24) else baseColors.surfaceContainer,
            surfaceContainerHigh = if (chrome.isDark) Color(0xFF23272F) else baseColors.surfaceContainerHigh,
            onSurface = chrome.ink,
            onSurfaceVariantSummary = chrome.ink.copy(alpha = 0.72f),
        ),
        textStyles = MiuixTheme.textStyles,
    ) {
        ComicBottomHudContent(
            state = state,
            backdrop = backdrop,
            blurStyle = blurStyle,
            chrome = chrome,
            onAction = onAction,
        )
    }
}

@Composable
private fun ComicBottomHudContent(
    state: ComicReaderState,
    backdrop: LayerBackdrop?,
    blurStyle: TopBarBlurStyle,
    chrome: ReaderChrome,
    onAction: (ComicReaderAction) -> Unit,
) {
    ContinuousGlassBottomBar(
        backdrop = backdrop,
        style = blurStyle,
        surfaceColor = chrome.barSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        val hudInk = chrome.ink
        CompositionLocalProvider(LocalContentColor provides hudInk) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = chrome.divider)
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
                            onClick = { onAction(ComicReaderAction.PrevChapter) },
                            enabled = state.hasPrevChapter,
                        ) {
                            Icon(
                                imageVector = AppIcons.ChevronBackward,
                                contentDescription = stringResource(Res.string.comic_previous_chapter),
                                tint = hudInk.copy(alpha = if (state.hasPrevChapter) 1f else 0.38f),
                            )
                        }

                        val maxIndex = (state.totalPages - 1).coerceAtLeast(1).toFloat()
                        val isRtl = state.preferences.readingMode == ReadingMode.RTL
                        val sliderValue = if (isRtl) {
                            maxIndex - state.currentPageIndex.toFloat()
                        } else {
                            state.currentPageIndex.toFloat()
                        }

                        var seekValue by remember(state.currentChapter?.id, isRtl, maxIndex) {
                            mutableStateOf<Float?>(null)
                        }
                        val displayPage = seekValue?.let { raw ->
                            val target = if (isRtl) (maxIndex - raw).roundToInt() else raw.roundToInt()
                            target.coerceIn(0, (state.totalPages - 1).coerceAtLeast(0))
                        } ?: state.currentPageIndex

                        Slider(
                            value = (seekValue ?: sliderValue).coerceIn(0f, maxIndex),
                            onValueChange = { seekValue = it },
                            onValueChangeFinished = {
                                seekValue?.let { raw ->
                                    val target = if (isRtl) (maxIndex - raw).roundToInt() else raw.roundToInt()
                                    onAction(ComicReaderAction.JumpToPage(target))
                                }
                                seekValue = null
                            },
                            valueRange = 0f..maxIndex,
                            enabled = state.totalPages > 1,
                            modifier = Modifier.weight(1f),
                        )

                        Text(
                            text = "${displayPage + 1}/${state.totalPages}",
                            style = MiuixTheme.textStyles.footnote1,
                            fontWeight = FontWeight.Medium,
                            color = hudInk,
                            modifier = Modifier.widthIn(min = AppSize.touchTarget),
                        )

                        IconButton(
                            onClick = { onAction(ComicReaderAction.NextChapter) },
                            enabled = state.hasNextChapter,
                        ) {
                            Icon(
                                imageVector = AppIcons.ChevronForward,
                                contentDescription = stringResource(Res.string.comic_next_chapter),
                                tint = hudInk.copy(alpha = if (state.hasNextChapter) 1f else 0.38f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact),
                    ) {
                        ReadingMode.entries.forEach { mode ->
                            AppFilterChip(
                                label = if (mode == ReadingMode.RTL) stringResource(Res.string.comic_reading_mode_rtl_short) else mode.localizedLabel,
                                selected = state.preferences.readingMode == mode,
                                onClick = { onAction(ComicReaderAction.UpdateReadingMode(mode)) },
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
internal fun ComicSettingsPanel(
    visible: Boolean,
    isWide: Boolean,
    state: ComicReaderState,
    onAction: (ComicReaderAction) -> Unit,
) {
    ReaderAdaptivePanel(
        visible = visible,
        isWide = isWide,
        title = stringResource(Res.string.comic_settings),
        onDismiss = { onAction(ComicReaderAction.ToggleSettingsSheet) },
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SwitchPreference(
                    checked = state.isPerComicOverride,
                    onCheckedChange = { onAction(ComicReaderAction.TogglePerComicScope(it)) },
                    title = stringResource(Res.string.comic_settings_local_scope),
                    summary = if (state.isPerComicOverride) stringResource(Res.string.comic_settings_local_scope_enabled) else stringResource(Res.string.comic_settings_local_scope_disabled),
                )
                if (state.isPerComicOverride) {
                    TextButton(
                        text = stringResource(Res.string.comic_settings_use_global),
                        onClick = { onAction(ComicReaderAction.ResetPerComicOverride) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AppSpacing.l, vertical = AppSpacing.tight),
                    )
                }
            }
        }

        Column {
            SmallTitle(text = stringResource(Res.string.comic_settings_mode_group))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(AppSpacing.l),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
                ) {
                    Text(text = stringResource(Res.string.comic_settings_reading_mode), style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                    ) {
                        ReadingMode.entries.forEach { mode ->
                            AppFilterChip(
                                label = mode.localizedLabel,
                                selected = state.preferences.readingMode == mode,
                                onClick = { onAction(ComicReaderAction.UpdateReadingMode(mode)) },
                            )
                        }
                    }

                    Text(text = stringResource(Res.string.comic_settings_scale), style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                    ) {
                        ReaderScaleType.entries.forEach { scale ->
                            AppFilterChip(
                                label = scale.localizedLabel,
                                selected = state.preferences.scaleType == scale,
                                onClick = { onAction(ComicReaderAction.UpdateScaleType(scale)) },
                            )
                        }
                    }

                    Text(text = stringResource(Res.string.comic_settings_background), style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                    ) {
                        ReaderBackground.entries.forEach { bg ->
                            AppFilterChip(
                                label = bg.localizedLabel,
                                selected = state.preferences.background == bg,
                                onClick = { onAction(ComicReaderAction.UpdateBackground(bg)) },
                            )
                        }
                    }

                    Text(
                        text = stringResource(Res.string.comic_settings_dim, (state.preferences.brightnessDim * 100).roundToInt()),
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                    )
                    Slider(
                        value = state.preferences.brightnessDim,
                        onValueChange = { onAction(ComicReaderAction.UpdateBrightnessDim(it)) },
                        valueRange = 0f..0.75f,
                    )

                    if (state.preferences.readingMode == ReadingMode.WEBTOON) {
                        Text(
                            text = stringResource(Res.string.comic_settings_webtoon_padding, state.preferences.webtoonPaddingDp),
                            style = MiuixTheme.textStyles.body2,
                            fontWeight = FontWeight.Medium,
                        )
                        Slider(
                            value = state.preferences.webtoonPaddingDp.toFloat(),
                            onValueChange = { onAction(ComicReaderAction.UpdateWebtoonPadding(it.roundToInt())) },
                            valueRange = 0f..64f,
                        )
                    }
                }
            }
        }

        Column {
            SmallTitle(text = stringResource(Res.string.comic_settings_layout_group))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SwitchPreference(
                        checked = state.preferences.doublePageMode,
                        onCheckedChange = { onAction(ComicReaderAction.UpdateDoublePageMode(it)) },
                        title = stringResource(Res.string.comic_settings_double_page),
                        summary = stringResource(Res.string.comic_settings_double_page_summary),
                    )
                    SwitchPreference(
                        checked = state.preferences.autoCropBorders,
                        onCheckedChange = { onAction(ComicReaderAction.UpdateAutoCropBorders(it)) },
                        title = stringResource(Res.string.comic_settings_crop),
                        summary = stringResource(Res.string.comic_settings_crop_summary),
                    )
                }
            }
        }

        Column {
            SmallTitle(text = stringResource(Res.string.comic_settings_paging_group))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(AppSpacing.l),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
                ) {
                    Text(text = stringResource(Res.string.comic_settings_tap_zone), style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                    ) {
                        TapZoneMode.entries.forEach { zone ->
                            AppFilterChip(
                                label = zone.localizedLabel,
                                selected = state.preferences.tapZoneMode == zone,
                                onClick = { onAction(ComicReaderAction.UpdateTapZoneMode(zone)) },
                            )
                        }
                    }

                    Text(
                        text = stringResource(Res.string.comic_settings_preload, state.preferences.preloadPages),
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.s)) {
                        listOf(1, 2, 3, 5).forEach { count ->
                            AppFilterChip(
                                label = stringResource(Res.string.comic_settings_preload_count, count),
                                selected = state.preferences.preloadPages == count,
                                onClick = { onAction(ComicReaderAction.UpdatePreloadPages(count)) },
                            )
                        }
                    }

                    AppToggleRow(
                        label = stringResource(Res.string.comic_settings_volume_keys),
                        checked = state.preferences.volumeKeyPaging,
                        onCheckedChange = { onAction(ComicReaderAction.UpdateVolumeKeyPaging(it)) },
                    )
                    AppToggleRow(
                        label = stringResource(Res.string.comic_settings_show_page),
                        checked = state.preferences.showPageNumber,
                        onCheckedChange = { onAction(ComicReaderAction.UpdateShowPageNumber(it)) },
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(AppSpacing.compact))
    }
}

@Composable
internal fun ComicPageActionDialog(
    pageIndex: Int?,
    doublePageEnabled: Boolean,
    autoCropEnabled: Boolean,
    onSave: (Int) -> Unit,
    onShare: (Int) -> Unit,
    onToggleDoublePage: () -> Unit,
    onToggleAutoCrop: () -> Unit,
    onDismiss: () -> Unit,
) {
    WindowDialog(
        show = pageIndex != null,
        title = stringResource(Res.string.comic_page_actions, (pageIndex ?: 0) + 1),
        onDismissRequest = onDismiss,
    ) {
        val targetIndex = pageIndex ?: return@WindowDialog
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.s)) {
            TextButton(
                text = stringResource(Res.string.comic_page_save),
                onClick = { onSave(targetIndex) },
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                text = stringResource(Res.string.comic_page_share),
                onClick = { onShare(targetIndex) },
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                text = if (doublePageEnabled) stringResource(Res.string.comic_page_disable_double) else stringResource(Res.string.comic_page_enable_double),
                onClick = onToggleDoublePage,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                text = if (autoCropEnabled) stringResource(Res.string.comic_page_disable_crop) else stringResource(Res.string.comic_page_enable_crop),
                onClick = onToggleAutoCrop,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                text = stringResource(Res.string.comic_page_cancel),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
