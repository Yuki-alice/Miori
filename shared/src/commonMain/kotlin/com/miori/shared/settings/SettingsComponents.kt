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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AccentPalette
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.BottomNavLabelMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.NovelPreferences
import com.miori.core.database.repository.NovelReadingMode
import com.miori.core.database.repository.NovelTheme
import com.miori.core.database.repository.ReaderBackground
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.ReadingMode
import com.miori.core.database.repository.TapZoneMode
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.AppModalDialog
import com.miori.core.ui.theme.AppTheme
import com.miori.core.ui.theme.seedColor
import com.miori.shared.updates.formatBytes
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AppearanceSettingsSection(
    appSettings: AppSettings,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectAccentPalette: (AccentPalette) -> Unit,
    onSelectTopBarBlurStyle: (TopBarBlurStyle) -> Unit,
) {
    Column {
        SmallTitle(text = "外观与主题")
        Card(modifier = Modifier.fillMaxWidth()) {
            OverlayDropdownPreference(
                items = AppThemeMode.entries.map { it.label },
                selectedIndex = AppThemeMode.entries.indexOf(appSettings.themeMode).coerceAtLeast(0),
                title = "主题模式",
                summary = "选择浅色、深色、AMOLED 纯黑或跟随系统",
                onSelectedIndexChange = { idx ->
                    AppThemeMode.entries.getOrNull(idx)?.let(onSelectThemeMode)
                },
            )
            HorizontalDivider(color = AppTheme.semantic.dividerSubtle)
            AccentPalettePreferenceRow(
                selected = appSettings.accentPalette,
                onSelect = onSelectAccentPalette,
            )
            HorizontalDivider(color = AppTheme.semantic.dividerSubtle)
            OverlayDropdownPreference(
                items = TopBarBlurStyle.entries.map { it.label },
                selectedIndex = TopBarBlurStyle.entries.indexOf(appSettings.topBarBlurStyle).coerceAtLeast(0),
                title = "顶栏模糊效果",
                summary = "调整页面顶栏与阅读控制栏的实时模糊样式",
                onSelectedIndexChange = { idx ->
                    TopBarBlurStyle.entries.getOrNull(idx)?.let(onSelectTopBarBlurStyle)
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccentPalettePreferenceRow(
    selected: AccentPalette,
    onSelect: (AccentPalette) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "主题强调色",
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Text(
                text = selected.label,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AccentPalette.entries.forEach { palette ->
                val active = palette == selected
                val seed = palette.seedColor()
                val bg = if (active) {
                    MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)
                } else {
                    MiuixTheme.colorScheme.surfaceContainerHigh
                }
                val shape = RoundedCornerShape(10.dp)
                Row(
                    modifier = Modifier
                        .clip(shape)
                        .background(bg)
                        .then(
                            if (active) {
                                Modifier.border(1.dp, MiuixTheme.colorScheme.primary.copy(alpha = 0.55f), shape)
                            } else {
                                Modifier
                            },
                        )
                        .clickable { onSelect(palette) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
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
                        text = palette.label,
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (active) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
internal fun NavigationSettingsSection(
    appSettings: AppSettings,
    onSelectBottomNavStyle: (BottomNavStyle) -> Unit,
    onSelectBottomNavLabelMode: (BottomNavLabelMode) -> Unit,
) {
    val labelSupported = appSettings.bottomNavStyle != BottomNavStyle.FLOATING_MIUIX
    Column {
        SmallTitle(text = "导航栏")
        Card(modifier = Modifier.fillMaxWidth()) {
            OverlayDropdownPreference(
                items = BottomNavStyle.entries.map { it.label },
                selectedIndex = BottomNavStyle.entries.indexOf(appSettings.bottomNavStyle).coerceAtLeast(0),
                title = "导航栏样式",
                summary = "窄屏显示底部导航，宽屏自动适配为对应侧边栏",
                onSelectedIndexChange = { idx ->
                    BottomNavStyle.entries.getOrNull(idx)?.let(onSelectBottomNavStyle)
                },
            )
            OverlayDropdownPreference(
                items = BottomNavLabelMode.entries.map { it.label },
                selectedIndex = BottomNavLabelMode.entries.indexOf(appSettings.bottomNavLabelMode).coerceAtLeast(0),
                title = "导航文字显示",
                summary = if (labelSupported) {
                    "控制移动端底栏标签展示方式"
                } else {
                    "当前悬浮胶囊样式仅显示图标"
                },
                enabled = labelSupported,
                onSelectedIndexChange = { idx ->
                    BottomNavLabelMode.entries.getOrNull(idx)?.let(onSelectBottomNavLabelMode)
                },
            )
        }
    }
}

@Composable
internal fun ComicDefaultsSettingsSection(
    globalPrefs: ReaderPreferences,
    onUpdateGlobalPrefs: (ReaderPreferences) -> Unit,
) {
    Column {
        SmallTitle(text = "漫画阅读默认设置")
        Card(modifier = Modifier.fillMaxWidth()) {
            OverlayDropdownPreference(
                items = ReadingMode.entries.map { it.label },
                selectedIndex = ReadingMode.entries.indexOf(globalPrefs.readingMode).coerceAtLeast(0),
                title = "默认阅读模式",
                onSelectedIndexChange = { idx ->
                    ReadingMode.entries.getOrNull(idx)?.let {
                        onUpdateGlobalPrefs(globalPrefs.copy(readingMode = it))
                    }
                },
            )
            OverlayDropdownPreference(
                items = ReaderBackground.entries.map { it.label },
                selectedIndex = ReaderBackground.entries.indexOf(globalPrefs.background).coerceAtLeast(0),
                title = "阅读背景色",
                onSelectedIndexChange = { idx ->
                    ReaderBackground.entries.getOrNull(idx)?.let {
                        onUpdateGlobalPrefs(globalPrefs.copy(background = it))
                    }
                },
            )
            OverlayDropdownPreference(
                items = TapZoneMode.entries.map { it.label },
                selectedIndex = TapZoneMode.entries.indexOf(globalPrefs.tapZoneMode).coerceAtLeast(0),
                title = "点击翻页热区",
                onSelectedIndexChange = { idx ->
                    TapZoneMode.entries.getOrNull(idx)?.let {
                        onUpdateGlobalPrefs(globalPrefs.copy(tapZoneMode = it))
                    }
                },
            )
            SwitchPreference(
                checked = globalPrefs.doublePageMode,
                onCheckedChange = { onUpdateGlobalPrefs(globalPrefs.copy(doublePageMode = it)) },
                title = "双页拼排",
                summary = "宽屏水平翻页时自动合并显示双页，跨页图单独展示",
            )
            SwitchPreference(
                checked = globalPrefs.autoCropBorders,
                onCheckedChange = { onUpdateGlobalPrefs(globalPrefs.copy(autoCropBorders = it)) },
                title = "自动裁切白边",
                summary = "自动去除漫画页面四周空白边缘",
            )
        }
    }
}

@Composable
internal fun NovelDefaultsSettingsSection(
    globalNovelPrefs: NovelPreferences,
    onUpdateGlobalNovelPrefs: (NovelPreferences) -> Unit,
) {
    Column {
        SmallTitle(text = "小说阅读默认设置")
        Card(modifier = Modifier.fillMaxWidth()) {
            OverlayDropdownPreference(
                items = NovelReadingMode.entries.map { it.label },
                selectedIndex = NovelReadingMode.entries.indexOf(globalNovelPrefs.readingMode).coerceAtLeast(0),
                title = "默认翻页方式",
                onSelectedIndexChange = { idx ->
                    NovelReadingMode.entries.getOrNull(idx)?.let {
                        onUpdateGlobalNovelPrefs(globalNovelPrefs.copy(readingMode = it))
                    }
                },
            )
            OverlayDropdownPreference(
                items = NovelTheme.entries.map { it.label },
                selectedIndex = NovelTheme.entries.indexOf(globalNovelPrefs.theme).coerceAtLeast(0),
                title = "护眼纸张主题",
                onSelectedIndexChange = { idx ->
                    NovelTheme.entries.getOrNull(idx)?.let {
                        onUpdateGlobalNovelPrefs(globalNovelPrefs.copy(theme = it))
                    }
                },
            )
            SliderPreference(
                value = globalNovelPrefs.fontSizeSp.toFloat(),
                onValueChange = { raw ->
                    onUpdateGlobalNovelPrefs(globalNovelPrefs.copy(fontSizeSp = raw.roundToInt().coerceIn(12, 32)))
                },
                title = "默认正文字号",
                summary = "可在单部小说阅读器内单独微调",
                valueText = "${globalNovelPrefs.fontSizeSp} sp",
                valueRange = 12f..32f,
                steps = 19,
            )
            SwitchPreference(
                checked = globalNovelPrefs.firstLineIndent,
                onCheckedChange = { onUpdateGlobalNovelPrefs(globalNovelPrefs.copy(firstLineIndent = it)) },
                title = "段首缩进两字符",
                summary = "正文段落默认添加中文首行缩进",
            )
        }
    }
}

@Composable
internal fun UpdatesPolicySettingsSection(
    appSettings: AppSettings,
    cacheSummary: DownloadCacheSummary,
    onUpdateAutoDownload: (enabled: Boolean, wifiOnly: Boolean) -> Unit,
    onOpenStorage: (() -> Unit)? = null,
) {
    Column {
        SmallTitle(text = "追更与缓存策略")
        Card(modifier = Modifier.fillMaxWidth()) {
            SwitchPreference(
                checked = appSettings.autoDownloadOnUpdate,
                onCheckedChange = { enabled ->
                    onUpdateAutoDownload(enabled, appSettings.autoDownloadWifiOnly)
                },
                title = "发现新章节时自动缓存",
                summary = "检查更新后自动排队下载新章节",
            )
            SwitchPreference(
                checked = appSettings.autoDownloadWifiOnly,
                onCheckedChange = { wifiOnly ->
                    onUpdateAutoDownload(appSettings.autoDownloadOnUpdate, wifiOnly)
                },
                enabled = appSettings.autoDownloadOnUpdate,
                title = "仅 Wi-Fi 下自动缓存",
                summary = if (appSettings.autoDownloadOnUpdate) {
                    "使用移动数据时暂停自动下载"
                } else {
                    "开启自动缓存后生效"
                },
            )
            if (onOpenStorage != null) {
                ArrowPreference(
                    title = "存储与缓存管理",
                    summary = if (cacheSummary.completedChapters > 0) {
                        "${cacheSummary.completedChapters} 话已缓存 · ${formatBytes(cacheSummary.totalSizeBytes)}"
                    } else {
                        "管理本地书源目录、缓存上限与清理"
                    },
                    onClick = onOpenStorage,
                )
            }
        }
    }
}

@Composable
internal fun PrivacySettingsSection(
    appSettings: AppSettings,
    onToggleIncognito: (Boolean) -> Unit,
    onToggleShowNsfw: (Boolean) -> Unit,
) {
    Column {
        SmallTitle(text = "隐私与内容")
        Card(modifier = Modifier.fillMaxWidth()) {
            SwitchPreference(
                checked = appSettings.incognitoMode,
                onCheckedChange = onToggleIncognito,
                title = "无痕阅读",
                summary = "不记录阅读历史、进度与时长",
            )
            SwitchPreference(
                checked = appSettings.showNsfw,
                onCheckedChange = onToggleShowNsfw,
                title = "显示成人内容 (18+)",
                summary = "关闭后在探索、搜索与插件列表中隐藏标注 18+ 的图源",
            )
        }
    }
}

@Composable
internal fun AboutSettingsSection(
    platformName: String,
    onOpenAbout: () -> Unit,
) {
    Column {
        SmallTitle(text = "关于")
        Card(modifier = Modifier.fillMaxWidth()) {
            ArrowPreference(
                title = "关于 Miori",
                summary = "跨平台离线与多源阅读器 · $platformName",
                onClick = onOpenAbout,
            )
        }
    }
}

@Composable
internal fun AboutAppDialog(
    show: Boolean,
    platformName: String,
    onDismiss: () -> Unit,
) {
    AppModalDialog(
        show = show,
        title = "关于 Miori",
        summary = "跨平台离线与多源阅读器",
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "运行平台：$platformName",
                    style = MiuixTheme.textStyles.body2,
                )
                Text(
                    text = "核心栈：Compose Multiplatform · Miuix · SQLDelight · QuickJS",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Text(
                    text = "采用本地优先存储与独立 JS 插件沙盒，本地书架、记录与阅读统计完全保留在你的设备中。",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            TextButton(
                text = "关闭",
                colors = ButtonDefaults.textButtonColorsPrimary(),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
