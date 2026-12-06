package com.miori.shared.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AccentPalette
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.BottomNavLabelMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.LocalRootRecord
import com.miori.core.database.repository.NovelPreferences
import com.miori.core.database.repository.NovelReadingMode
import com.miori.core.database.repository.NovelTheme
import com.miori.core.database.repository.ReaderBackground
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.ReadingMode
import com.miori.core.database.repository.TapZoneMode
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.theme.AppTheme
import com.miori.core.ui.theme.seedColor
import com.miori.shared.updates.formatBytes
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.preference.SwitchPreference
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
    onSelectAccentPalette: (AccentPalette) -> Unit = {},
    onSelectTopBarBlurStyle: (TopBarBlurStyle) -> Unit = {},
    onSelectBottomNavStyle: (BottomNavStyle) -> Unit = {},
    onSelectBottomNavLabelMode: (BottomNavLabelMode) -> Unit = {},
) {
    val limitBytes = appSettings.cacheLimitMb.toLong() * 1024L * 1024L
    val overLimit = appSettings.cacheLimitMb > 0 && downloadCacheSummary.totalSizeBytes >= limitBytes

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize()
                .appVerticalScroll(),
            overscrollEffect = null,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 10.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "appearance-group") {
                Column {
                    SmallTitle(text = "外观与主题")
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SettingSectionLabel("色彩主题模式")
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

                            SettingSectionLabel("强调色方案")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AccentPalette.entries.forEach { palette ->
                                    AccentPaletteChip(
                                        palette = palette,
                                        selected = appSettings.accentPalette == palette,
                                        onClick = { onSelectAccentPalette(palette) },
                                    )
                                }
                            }

                            SettingSectionLabel("顶栏模糊风格")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TopBarBlurStyle.entries.forEach { blurStyle ->
                                    SettingChip(
                                        label = blurStyle.label,
                                        selected = appSettings.topBarBlurStyle == blurStyle,
                                        onClick = { onSelectTopBarBlurStyle(blurStyle) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "navigation-group") {
                Column {
                    SmallTitle(text = "导航栏样式")
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SettingSectionLabel("移动端底部导航样式 (宽屏自动切换左侧导轨)")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                BottomNavStyle.entries.forEach { navStyle ->
                                    SettingChip(
                                        label = navStyle.label,
                                        selected = appSettings.bottomNavStyle == navStyle,
                                        onClick = { onSelectBottomNavStyle(navStyle) },
                                    )
                                }
                            }

                            if (appSettings.bottomNavStyle != BottomNavStyle.FLOATING_MIUIX) {
                                SettingSectionLabel("底栏标签显示")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    BottomNavLabelMode.entries.forEach { labelMode ->
                                        SettingChip(
                                            label = labelMode.label,
                                            selected = appSettings.bottomNavLabelMode == labelMode,
                                            onClick = { onSelectBottomNavLabelMode(labelMode) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "privacy-group") {
                Column {
                    SmallTitle(text = "隐私与内容过滤")
                    Card(modifier = Modifier.fillMaxWidth()) {
                        SwitchPreference(
                            checked = appSettings.incognitoMode,
                            onCheckedChange = onToggleIncognito,
                            title = "无痕阅读模式",
                            summary = "开启后不记录观看历史、章节进度与阅读时长",
                        )
                        SwitchPreference(
                            checked = appSettings.showNsfw,
                            onCheckedChange = onToggleShowNsfw,
                            title = "显示 18+ / NSFW 图源与内容",
                            summary = "关闭时将在探索页、全局搜索与插件列表中隐藏标注 18+ 的图源",
                        )
                    }
                }
            }

            item(key = "cache-group") {
                Column {
                    SmallTitle(text = "追更与离线缓存")
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "已缓存 ${downloadCacheSummary.completedChapters} 话 · ${formatBytes(downloadCacheSummary.totalSizeBytes)}",
                                        style = MiuixTheme.textStyles.body1,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    if (overLimit) {
                                        Text(
                                            text = "已超出预设上限 (${appSettings.cacheLimitMb} MB)",
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = AppTheme.semantic.danger,
                                        )
                                    }
                                }
                                TextButton(
                                    text = "清空缓存",
                                    enabled = downloadCacheSummary.completedChapters > 0L || downloadCacheSummary.totalSizeBytes > 0L,
                                    onClick = onClearDownloadCache,
                                )
                            }

                            SwitchPreference(
                                checked = appSettings.autoDownloadOnUpdate,
                                onCheckedChange = { enabled ->
                                    onUpdateAutoDownload(enabled, appSettings.autoDownloadWifiOnly)
                                },
                                title = "追更发现新章节时自动加入下载队列",
                                summary = "检查更新发现新话后自动排队缓存",
                            )

                            if (appSettings.autoDownloadOnUpdate) {
                                SwitchPreference(
                                    checked = appSettings.autoDownloadWifiOnly,
                                    onCheckedChange = { wifiOnly -> onUpdateAutoDownload(true, wifiOnly) },
                                    title = "仅在 Wi-Fi 下自动下载更新",
                                    summary = "移动网络下暂停自动缓存入队",
                                )
                            }

                            SwitchPreference(
                                checked = appSettings.autoDeleteReadCache,
                                onCheckedChange = onToggleAutoDeleteReadCache,
                                title = "读完本话后自动清理本地缓存",
                                summary = "翻至章节末页并标记已读后释放空间",
                            )

                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SettingSectionLabel("缓存容量预警上限")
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
                }
            }

            item(key = "comic-reader-defaults") {
                Column {
                    SmallTitle(text = "默认漫画阅读器偏好")
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SettingSectionLabel("默认阅读模式")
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

                            SettingSectionLabel("默认背景色")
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

                            SettingSectionLabel("默认点击热区")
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
                        SwitchPreference(
                            checked = globalPrefs.doublePageMode,
                            onCheckedChange = { onUpdateGlobalPrefs(globalPrefs.copy(doublePageMode = it)) },
                            title = "默认启用双页拼排",
                            summary = "水平翻页时自动将宽跨页单独展示",
                        )
                        SwitchPreference(
                            checked = globalPrefs.autoCropBorders,
                            onCheckedChange = { onUpdateGlobalPrefs(globalPrefs.copy(autoCropBorders = it)) },
                            title = "默认自动切白边",
                            summary = "自动裁切扫描漫画四周纯白或纯黑留白",
                        )
                    }
                }
            }

            item(key = "novel-reader-defaults") {
                Column {
                    SmallTitle(text = "默认小说阅读器偏好")
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SettingSectionLabel("默认翻页形态")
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

                            SettingSectionLabel("默认纸张与护眼主题")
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
            }

            item(key = "local-roots-header") {
                SmallTitle(text = "已配置的本地资源目录 (${roots.size})")
            }

            if (roots.isEmpty()) {
                item(key = "local-roots-empty") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        BasicComponent(
                            title = "暂未添加本地目录",
                            summary = "可在书架左上角导入按钮或「我的 → 数据存储」中添加目录。",
                        )
                    }
                }
            } else {
                items(roots, key = { it.id }) { root ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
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
private fun SettingSectionLabel(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    )
}

@Composable
private fun AccentPaletteChip(
    palette: AccentPalette,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val seed = palette.seedColor()
    val bg = if (selected) {
        MiuixTheme.colorScheme.surfaceContainerHigh
    } else {
        MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }
    val borderWidth = if (selected) 1.5.dp else 1.dp
    val borderColor = if (selected) MiuixTheme.colorScheme.primary else Color.Transparent

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(width = borderWidth, color = borderColor, shape = RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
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
        )
        Text(
            text = palette.label,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = MiuixTheme.colorScheme.onSurface,
        )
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
