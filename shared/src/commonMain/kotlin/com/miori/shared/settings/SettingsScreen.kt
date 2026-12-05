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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.LocalRootRecord
import com.miori.core.database.repository.NovelPreferences
import com.miori.core.database.repository.NovelReadingMode
import com.miori.core.database.repository.NovelTheme
import com.miori.core.database.repository.ReaderBackground
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.ReadingMode
import com.miori.core.database.repository.TapZoneMode
import com.miori.shared.updates.formatBytes
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    appSettings: AppSettings,
    roots: List<LocalRootRecord>,
    globalPrefs: ReaderPreferences,
    globalNovelPrefs: NovelPreferences = NovelPreferences(),
    downloadCacheSummary: DownloadCacheSummary,
    contentPadding: PaddingValues,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleIncognito: (Boolean) -> Unit,
    onToggleShowNsfw: (Boolean) -> Unit,
    onUpdateAutoDownload: (enabled: Boolean, wifiOnly: Boolean) -> Unit,
    onToggleAutoDeleteReadCache: (Boolean) -> Unit,
    onSelectCacheLimitMb: (Int) -> Unit,
    onDeleteRoot: (String) -> Unit,
    onUpdateGlobalPrefs: (ReaderPreferences) -> Unit,
    onUpdateGlobalNovelPrefs: (NovelPreferences) -> Unit = {},
    onClearDownloadCache: () -> Unit,
) {
    val limitBytes = appSettings.cacheLimitMb.toLong() * 1024L * 1024L
    val overLimit = appSettings.cacheLimitMb > 0 && downloadCacheSummary.totalSizeBytes >= limitBytes

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 20.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Appearance & Theme
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(text = "外观与隐私安全", style = MiuixTheme.textStyles.title4)

                        SmallTitle(text = "色彩主题模式")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                SettingChip(
                                    label = mode.label,
                                    selected = appSettings.themeMode == mode,
                                    onClick = { onSelectThemeMode(mode) },
                                )
                            }
                        }

                        SettingSwitchRow(
                            title = "无痕阅读模式",
                            summary = "开启后不记录阅读历史与章节阅读进度",
                            checked = appSettings.incognitoMode,
                            onCheckedChange = onToggleIncognito,
                        )

                        SettingSwitchRow(
                            title = "显示 18+ / NSFW 图源与内容",
                            summary = "关闭时将在浏览中心和聚合搜索中隐藏声明为 18+ 的图源",
                            checked = appSettings.showNsfw,
                            onCheckedChange = onToggleShowNsfw,
                        )
                    }
                }
            }

            // Offline Cache & Updates Governance
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "追更与离线下载缓存", style = MiuixTheme.textStyles.title4)
                                Text(
                                    text = "已缓存 ${downloadCacheSummary.completedChapters} 话 · 占用 ${formatBytes(downloadCacheSummary.totalSizeBytes)}",
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = if (overLimit) Color(0xFFD94A4A) else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            TextButton(
                                text = "清空缓存",
                                enabled = downloadCacheSummary.completedChapters > 0L || downloadCacheSummary.totalSizeBytes > 0L,
                                onClick = onClearDownloadCache,
                            )
                        }

                        if (overLimit) {
                            Text(
                                text = "提醒：当前离线缓存已超出预设上限 (${appSettings.cacheLimitMb} MB)，建议清理已读章节缓存。",
                                style = MiuixTheme.textStyles.footnote1,
                                color = Color(0xFFD94A4A),
                                fontWeight = FontWeight.Medium,
                            )
                        }

                        SettingSwitchRow(
                            title = "追更发现新章节时自动加入下载队列",
                            summary = "在更新检查发现新章节后自动排队缓存",
                            checked = appSettings.autoDownloadOnUpdate,
                            onCheckedChange = { enabled ->
                                onUpdateAutoDownload(enabled, appSettings.autoDownloadWifiOnly)
                            },
                        )

                        if (appSettings.autoDownloadOnUpdate) {
                            SettingSwitchRow(
                                title = "仅在 Wi-Fi 下自动下载更新",
                                summary = "Android 移动网络下暂停自动缓存入队",
                                checked = appSettings.autoDownloadWifiOnly,
                                onCheckedChange = { wifiOnly ->
                                    onUpdateAutoDownload(true, wifiOnly)
                                },
                            )
                        }

                        SettingSwitchRow(
                            title = "阅读完本话后自动清理本地下载缓存",
                            summary = "翻至章节末页并退出无痕时自动释放空间",
                            checked = appSettings.autoDeleteReadCache,
                            onCheckedChange = onToggleAutoDeleteReadCache,
                        )

                        SmallTitle(text = "缓存容量预警上限")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(512, 1024, 2048, 4096).forEach { limitMb ->
                                SettingChip(
                                    label = if (limitMb >= 1024) "${limitMb / 1024} GB" else "$limitMb MB",
                                    selected = appSettings.cacheLimitMb == limitMb,
                                    onClick = { onSelectCacheLimitMb(limitMb) },
                                )
                            }
                        }
                    }
                }
            }

            // Global Comic Reader Defaults
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(text = "全局漫画阅读默认设置", style = MiuixTheme.textStyles.title4)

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

                        SettingSwitchRow(
                            title = "默认启用双页拼排",
                            summary = "水平翻页时自动将宽跨页单独展示",
                            checked = globalPrefs.doublePageMode,
                            onCheckedChange = { onUpdateGlobalPrefs(globalPrefs.copy(doublePageMode = it)) },
                        )

                        SettingSwitchRow(
                            title = "默认自动切白边",
                            summary = "自动裁切扫描漫画四周纯白或纯黑留白",
                            checked = globalPrefs.autoCropBorders,
                            onCheckedChange = { onUpdateGlobalPrefs(globalPrefs.copy(autoCropBorders = it)) },
                        )
                    }
                }
            }

            // Global Novel Reader Defaults
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(text = "全局小说阅读默认设置", style = MiuixTheme.textStyles.title4)

                        SmallTitle(text = "默认翻页形态")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            NovelReadingMode.entries.forEach { mode ->
                                SettingChip(
                                    label = mode.label,
                                    selected = globalNovelPrefs.readingMode == mode,
                                    onClick = { onUpdateGlobalNovelPrefs(globalNovelPrefs.copy(readingMode = mode)) },
                                )
                            }
                        }

                        SmallTitle(text = "默认纸张与护眼主题")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            NovelTheme.entries.forEach { theme ->
                                SettingChip(
                                    label = theme.label,
                                    selected = globalNovelPrefs.theme == theme,
                                    onClick = { onUpdateGlobalNovelPrefs(globalNovelPrefs.copy(theme = theme)) },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = "默认字号：${globalNovelPrefs.fontSizeSp} sp", style = MiuixTheme.textStyles.body2)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    text = "A-",
                                    enabled = globalNovelPrefs.fontSizeSp > 12,
                                    onClick = {
                                        onUpdateGlobalNovelPrefs(
                                            globalNovelPrefs.copy(fontSizeSp = (globalNovelPrefs.fontSizeSp - 2).coerceAtLeast(12)),
                                        )
                                    },
                                )
                                TextButton(
                                    text = "A+",
                                    enabled = globalNovelPrefs.fontSizeSp < 32,
                                    onClick = {
                                        onUpdateGlobalNovelPrefs(
                                            globalNovelPrefs.copy(fontSizeSp = (globalNovelPrefs.fontSizeSp + 2).coerceAtMost(32)),
                                        )
                                    },
                                )
                            }
                        }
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
                            summary = "可在「书架」页右上角菜单中选择本地目录或手动输入路径导入。",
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
}

@Composable
private fun SettingSwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MiuixTheme.textStyles.body1)
            Text(
                text = summary,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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
