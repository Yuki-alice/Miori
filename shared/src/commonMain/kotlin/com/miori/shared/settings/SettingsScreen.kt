package com.miori.shared.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.LocalRootRecord
import com.miori.core.database.repository.ReaderBackground
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.ReadingMode
import com.miori.core.database.repository.TapZoneMode
import com.miori.shared.updates.formatBytes
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    darkModeOverride: Boolean?,
    roots: List<LocalRootRecord>,
    globalPrefs: ReaderPreferences,
    downloadCacheSummary: DownloadCacheSummary,
    contentPadding: PaddingValues,
    onToggleThemeMode: () -> Unit,
    onDeleteRoot: (String) -> Unit,
    onUpdateGlobalPrefs: (ReaderPreferences) -> Unit,
    onClearDownloadCache: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            val modeLabel = when (darkModeOverride) {
                true -> "深色模式"
                false -> "浅色模式"
                null -> "跟随系统"
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                BasicComponent(
                    title = "主题外观",
                    summary = "当前：$modeLabel（点击切换）",
                    onClick = onToggleThemeMode,
                )
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(text = "全局阅读器默认设置", style = MiuixTheme.textStyles.title4)

                    SmallTitle(text = "默认阅读模式")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReadingMode.entries.forEach { mode ->
                            SettingChip(
                                label = mode.label,
                                selected = globalPrefs.readingMode == mode,
                                onClick = { onUpdateGlobalPrefs(globalPrefs.copy(readingMode = mode)) },
                            )
                        }
                    }

                    SmallTitle(text = "默认背景色")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReaderBackground.entries.forEach { bg ->
                            SettingChip(
                                label = bg.label,
                                selected = globalPrefs.background == bg,
                                onClick = { onUpdateGlobalPrefs(globalPrefs.copy(background = bg)) },
                            )
                        }
                    }

                    SmallTitle(text = "默认点击热区")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TapZoneMode.entries.forEach { zone ->
                            SettingChip(
                                label = zone.label,
                                selected = globalPrefs.tapZoneMode == zone,
                                onClick = { onUpdateGlobalPrefs(globalPrefs.copy(tapZoneMode = zone)) },
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "离线章节下载缓存", style = MiuixTheme.textStyles.title4)
                        Text(
                            text = "已缓存 ${downloadCacheSummary.completedChapters} 话 · 占用 ${formatBytes(downloadCacheSummary.totalSizeBytes)}",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    TextButton(
                        text = "清空缓存",
                        enabled = downloadCacheSummary.completedChapters > 0L || downloadCacheSummary.totalSizeBytes > 0L,
                        onClick = onClearDownloadCache,
                    )
                }
            }
        }

        item {
            Text(
                text = "已配置的本地漫画目录 (${roots.size})",
                style = MiuixTheme.textStyles.title4,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        if (roots.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    BasicComponent(
                        title = "暂未添加本地目录",
                        summary = "可在「书架」页通过系统文件夹选择器或路径输入添加本地漫画目录。",
                    )
                }
            }
        } else {
            items(roots, key = { it.id }) { root ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = root.displayName, style = MiuixTheme.textStyles.body1)
                            Text(
                                text = root.uri,
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextButton(text = "移除", onClick = { onDeleteRoot(root.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val fg = if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(text = label, color = fg, style = MiuixTheme.textStyles.footnote1)
    }
}
