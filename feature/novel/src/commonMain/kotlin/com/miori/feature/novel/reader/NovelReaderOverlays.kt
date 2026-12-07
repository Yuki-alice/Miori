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
import androidx.compose.ui.unit.dp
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
import com.miori.core.ui.theme.AppTheme
import kotlin.math.roundToInt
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
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = { onAction(NovelReaderAction.PrevChapter) },
                            enabled = state.hasPrevChapter,
                        ) {
                            Icon(
                                imageVector = AppIcons.ChevronBackward,
                                contentDescription = "上一章",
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
                            modifier = Modifier.widthIn(min = 40.dp),
                        )

                        IconButton(
                            onClick = { onAction(NovelReaderAction.NextChapter) },
                            enabled = state.hasNextChapter,
                        ) {
                            Icon(
                                imageVector = AppIcons.ChevronForward,
                                contentDescription = "下一章",
                                tint = hudInk.copy(alpha = if (state.hasNextChapter) 1f else 0.38f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NovelReadingMode.entries.forEach { mode ->
                            AppFilterChip(
                                label = mode.label,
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
        title = "小说排版与护眼主题",
        onDismiss = { onAction(NovelReaderAction.ToggleSettingsSheet) },
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SwitchPreference(
                    checked = state.isPerBookOverride,
                    onCheckedChange = { onAction(NovelReaderAction.TogglePerBookScope(it)) },
                    title = "仅对本书生效",
                    summary = if (state.isPerBookOverride) "当前为本书独立排版" else "当前沿用全局默认设置",
                )
                if (state.isPerBookOverride) {
                    TextButton(
                        text = "恢复全局排版默认",
                        onClick = { onAction(NovelReaderAction.ResetPerBookOverride) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }

        Column {
            SmallTitle(text = "阅读模式与护眼纸张")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(text = "阅读模式", style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NovelReadingMode.entries.forEach { mode ->
                            AppFilterChip(
                                label = mode.label,
                                selected = state.preferences.readingMode == mode,
                                onClick = { onAction(NovelReaderAction.UpdateReadingMode(mode)) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Text(text = "护眼纸张与夜间配色", style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NovelTheme.entries.forEach { theme ->
                            val pal = theme.palette()
                            val selected = state.preferences.theme == theme
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pal.background)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MiuixTheme.colorScheme.primary else pal.divider,
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable { onAction(NovelReaderAction.UpdateTheme(theme)) }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                            ) {
                                Text(
                                    text = theme.label,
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
            SmallTitle(text = "字体、行距与版心")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "字体大小 (${state.preferences.fontSizeSp} sp)",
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
                        text = "行距 ($lineHeightLabel)",
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                    )
                    Slider(
                        value = state.preferences.lineHeightMultiplier,
                        onValueChange = { onAction(NovelReaderAction.UpdateLineHeight(it)) },
                        valueRange = 1.2f..2.2f,
                    )

                    Text(
                        text = "段间距 (${state.preferences.paragraphSpacingDp} dp)",
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                    )
                    Slider(
                        value = state.preferences.paragraphSpacingDp.toFloat(),
                        onValueChange = { onAction(NovelReaderAction.UpdateParagraphSpacing(it.roundToInt())) },
                        valueRange = 4f..32f,
                    )

                    Text(
                        text = "左右页边距 (${state.preferences.paddingHorizontalDp} dp)",
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                    )
                    Slider(
                        value = state.preferences.paddingHorizontalDp.toFloat(),
                        onValueChange = { onAction(NovelReaderAction.UpdateHorizontalPadding(it.roundToInt())) },
                        valueRange = 10f..44f,
                    )

                    AppToggleRow(
                        label = "段首缩进两字符",
                        checked = state.preferences.firstLineIndent,
                        onCheckedChange = { onAction(NovelReaderAction.UpdateFirstLineIndent(it)) },
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
internal fun NovelIllustrationLightbox(
    image: ImageRequest?,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(
        visible = image != null,
        enter = fadeIn(),
        exit = fadeOut(),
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
                contentDescription = "小说插画大图预览",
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
                    .padding(16.dp),
            ) {
                Icon(
                    imageVector = AppIcons.Close,
                    contentDescription = "关闭插画",
                    tint = Color.White,
                )
            }
        }
    }
}
