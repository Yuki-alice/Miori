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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import com.miori.core.ui.theme.AppTheme
import kotlin.math.roundToInt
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

@Composable
internal fun ComicBottomHud(
    state: ComicReaderState,
    backdrop: LayerBackdrop?,
    blurStyle: TopBarBlurStyle,
    onAction: (ComicReaderAction) -> Unit,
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
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = { onAction(ComicReaderAction.PrevChapter) },
                            enabled = state.hasPrevChapter,
                        ) {
                            Icon(
                                imageVector = AppIcons.ChevronBackward,
                                contentDescription = "上一话",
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
                            modifier = Modifier.widthIn(min = 48.dp),
                        )

                        IconButton(
                            onClick = { onAction(ComicReaderAction.NextChapter) },
                            enabled = state.hasNextChapter,
                        ) {
                            Icon(
                                imageVector = AppIcons.ChevronForward,
                                contentDescription = "下一话",
                                tint = hudInk.copy(alpha = if (state.hasNextChapter) 1f else 0.38f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ReadingMode.entries.forEach { mode ->
                            AppFilterChip(
                                label = if (mode == ReadingMode.RTL) "从右到左" else mode.label,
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
        title = "阅读器设置",
        onDismiss = { onAction(ComicReaderAction.ToggleSettingsSheet) },
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SwitchPreference(
                    checked = state.isPerComicOverride,
                    onCheckedChange = { onAction(ComicReaderAction.TogglePerComicScope(it)) },
                    title = "仅对本作生效",
                    summary = if (state.isPerComicOverride) "当前为独立配置（覆盖全局）" else "当前沿用全局默认配置",
                )
                if (state.isPerComicOverride) {
                    TextButton(
                        text = "重置为全局默认",
                        onClick = { onAction(ComicReaderAction.ResetPerComicOverride) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }

        Column {
            SmallTitle(text = "阅读模式与画面")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(text = "阅读模式", style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReadingMode.entries.forEach { mode ->
                            AppFilterChip(
                                label = mode.label,
                                selected = state.preferences.readingMode == mode,
                                onClick = { onAction(ComicReaderAction.UpdateReadingMode(mode)) },
                            )
                        }
                    }

                    Text(text = "图片缩放", style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReaderScaleType.entries.forEach { scale ->
                            AppFilterChip(
                                label = scale.label,
                                selected = state.preferences.scaleType == scale,
                                onClick = { onAction(ComicReaderAction.UpdateScaleType(scale)) },
                            )
                        }
                    }

                    Text(text = "背景色", style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReaderBackground.entries.forEach { bg ->
                            AppFilterChip(
                                label = bg.label,
                                selected = state.preferences.background == bg,
                                onClick = { onAction(ComicReaderAction.UpdateBackground(bg)) },
                            )
                        }
                    }

                    Text(
                        text = "暗化遮罩 (${(state.preferences.brightnessDim * 100).roundToInt()}%)",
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
                            text = "条漫两侧留白 (${state.preferences.webtoonPaddingDp} dp)",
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
            SmallTitle(text = "排版与图像处理")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SwitchPreference(
                        checked = state.preferences.doublePageMode,
                        onCheckedChange = { onAction(ComicReaderAction.UpdateDoublePageMode(it)) },
                        title = "双页拼排",
                        summary = "适用于横屏、平板或桌面端水平翻页模式，自动识别宽跨页",
                    )
                    SwitchPreference(
                        checked = state.preferences.autoCropBorders,
                        onCheckedChange = { onAction(ComicReaderAction.UpdateAutoCropBorders(it)) },
                        title = "自动切白边",
                        summary = "自动裁除扫描图四周纯白/纯黑留白边距",
                    )
                }
            }
        }

        Column {
            SmallTitle(text = "翻页、热区与预加载")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(text = "点击热区", style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TapZoneMode.entries.forEach { zone ->
                            AppFilterChip(
                                label = zone.label,
                                selected = state.preferences.tapZoneMode == zone,
                                onClick = { onAction(ComicReaderAction.UpdateTapZoneMode(zone)) },
                            )
                        }
                    }

                    Text(
                        text = "前瞻预加载页数 (${state.preferences.preloadPages} 页)",
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3, 5).forEach { count ->
                            AppFilterChip(
                                label = "${count}页",
                                selected = state.preferences.preloadPages == count,
                                onClick = { onAction(ComicReaderAction.UpdatePreloadPages(count)) },
                            )
                        }
                    }

                    AppToggleRow(
                        label = "使用硬件音量键翻页",
                        checked = state.preferences.volumeKeyPaging,
                        onCheckedChange = { onAction(ComicReaderAction.UpdateVolumeKeyPaging(it)) },
                    )
                    AppToggleRow(
                        label = "显示右下角页码角标",
                        checked = state.preferences.showPageNumber,
                        onCheckedChange = { onAction(ComicReaderAction.UpdateShowPageNumber(it)) },
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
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
        title = "第 ${(pageIndex ?: 0) + 1} 页快捷操作",
        onDismissRequest = onDismiss,
    ) {
        val targetIndex = pageIndex ?: return@WindowDialog
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                text = "保存原图到本地",
                onClick = { onSave(targetIndex) },
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                text = "分享当前页",
                onClick = { onShare(targetIndex) },
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                text = if (doublePageEnabled) "关闭双页拼排" else "开启双页拼排",
                onClick = onToggleDoublePage,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                text = if (autoCropEnabled) "关闭自动切白边" else "开启自动切白边",
                onClick = onToggleAutoCrop,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                text = "取消",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
