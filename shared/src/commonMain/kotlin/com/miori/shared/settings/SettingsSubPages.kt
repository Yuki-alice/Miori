package com.miori.shared.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.miori.core.ui.components.appVerticalScroll
import com.miori.shared.updates.formatBytes
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Serializable
enum class SettingsCategory(val title: String) {
    APPEARANCE("外观与导航"),
    COMIC_READER("漫画阅读设置"),
    NOVEL_READER("小说阅读设置"),
    UPDATES_CACHE("追更与缓存"),
    PRIVACY("隐私与内容"),
    ABOUT("关于 Miori"),
}

@Composable
fun SettingsSubPageScreen(
    category: SettingsCategory,
    appSettings: AppSettings,
    globalPrefs: ReaderPreferences,
    globalNovelPrefs: NovelPreferences = NovelPreferences(),
    downloadCacheSummary: DownloadCacheSummary = DownloadCacheSummary(),
    platformName: String = "Desktop",
    contentPadding: PaddingValues,
    showPaneTitle: Boolean = false,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onSelectAccentPalette: (AccentPalette) -> Unit = {},
    onSelectTopBarBlurStyle: (TopBarBlurStyle) -> Unit = {},
    onSelectBottomNavStyle: (BottomNavStyle) -> Unit = {},
    onSelectBottomNavLabelMode: (BottomNavLabelMode) -> Unit = {},
    onUpdateGlobalPrefs: (ReaderPreferences) -> Unit = {},
    onUpdateGlobalNovelPrefs: (NovelPreferences) -> Unit = {},
    onUpdateAutoDownload: (enabled: Boolean, wifiOnly: Boolean) -> Unit = { _, _ -> },
    onToggleIncognito: (Boolean) -> Unit = {},
    onToggleShowNsfw: (Boolean) -> Unit = {},
    onOpenStorage: (() -> Unit)? = null,
    scrollBehavior: ScrollBehavior? = null,
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val wide = maxWidth >= 600.dp
        val paneTitle = if (showPaneTitle) category.title else null
        val listModifier = Modifier
            .widthIn(max = 820.dp)
            .fillMaxSize()
            .appVerticalScroll(scrollBehavior)
        val listContentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp,
        )

        when (category) {
            SettingsCategory.APPEARANCE -> {
                AppearanceSettingsPage(
                    appSettings = appSettings,
                    wide = wide,
                    paneTitle = paneTitle,
                    modifier = listModifier,
                    contentPadding = listContentPadding,
                    onSelectThemeMode = onSelectThemeMode,
                    onSelectAccentPalette = onSelectAccentPalette,
                    onSelectTopBarBlurStyle = onSelectTopBarBlurStyle,
                    onSelectBottomNavStyle = onSelectBottomNavStyle,
                    onSelectBottomNavLabelMode = onSelectBottomNavLabelMode,
                )
            }

            SettingsCategory.COMIC_READER -> {
                ComicReaderSettingsPage(
                    globalPrefs = globalPrefs,
                    paneTitle = paneTitle,
                    modifier = listModifier,
                    contentPadding = listContentPadding,
                    onUpdateGlobalPrefs = onUpdateGlobalPrefs,
                )
            }

            SettingsCategory.NOVEL_READER -> {
                NovelReaderSettingsPage(
                    globalNovelPrefs = globalNovelPrefs,
                    paneTitle = paneTitle,
                    modifier = listModifier,
                    contentPadding = listContentPadding,
                    onUpdateGlobalNovelPrefs = onUpdateGlobalNovelPrefs,
                )
            }

            SettingsCategory.UPDATES_CACHE -> {
                UpdatesCacheSettingsPage(
                    appSettings = appSettings,
                    cacheSummary = downloadCacheSummary,
                    paneTitle = paneTitle,
                    modifier = listModifier,
                    contentPadding = listContentPadding,
                    onUpdateAutoDownload = onUpdateAutoDownload,
                    onOpenStorage = onOpenStorage,
                )
            }

            SettingsCategory.PRIVACY -> {
                PrivacySettingsPage(
                    appSettings = appSettings,
                    paneTitle = paneTitle,
                    modifier = listModifier,
                    contentPadding = listContentPadding,
                    onToggleIncognito = onToggleIncognito,
                    onToggleShowNsfw = onToggleShowNsfw,
                )
            }

            SettingsCategory.ABOUT -> {
                AboutSettingsPage(
                    platformName = platformName,
                    paneTitle = paneTitle,
                    modifier = listModifier,
                    contentPadding = listContentPadding,
                )
            }
        }
    }
}

private fun LazyListScope.detailPaneHeader(paneTitle: String?) {
    if (paneTitle != null) {
        item(key = "detail-pane-header") {
            Text(
                text = paneTitle,
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun AppearanceSettingsPage(
    appSettings: AppSettings,
    wide: Boolean,
    paneTitle: String?,
    modifier: Modifier,
    contentPadding: PaddingValues,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectAccentPalette: (AccentPalette) -> Unit,
    onSelectTopBarBlurStyle: (TopBarBlurStyle) -> Unit,
    onSelectBottomNavStyle: (BottomNavStyle) -> Unit,
    onSelectBottomNavLabelMode: (BottomNavLabelMode) -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val darkVisible = appSettings.themeMode == AppThemeMode.DARK ||
        appSettings.themeMode == AppThemeMode.AMOLED_DARK ||
        (appSettings.themeMode == AppThemeMode.SYSTEM && systemDark)
    val navLabelSupported = appSettings.bottomNavStyle != BottomNavStyle.FLOATING_MIUIX

    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        overscrollEffect = null,
    ) {
        detailPaneHeader(paneTitle)
        item(key = "theme-selector") {
            ThemeModeSelector(
                themeMode = appSettings.themeMode,
                systemDark = systemDark,
                wide = wide,
                onThemeModeChange = onSelectThemeMode,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            )
        }
        item(key = "theme-follow-system") {
            SettingsCard {
                SwitchPreference(
                    title = "跟随系统",
                    checked = appSettings.themeMode == AppThemeMode.SYSTEM,
                    onCheckedChange = { checked ->
                        onSelectThemeMode(themeModeFollowingSystem(checked, systemDark))
                    },
                )
                AnimatedVisibility(
                    visible = darkVisible,
                    enter = fadeIn(tween(200)) + expandVertically(tween(250)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(200)),
                ) {
                    SwitchPreference(
                        title = "AMOLED 纯黑深色",
                        summary = "深色模式下使用 #000000 纯黑背景",
                        checked = appSettings.themeMode == AppThemeMode.AMOLED_DARK,
                        onCheckedChange = { checked ->
                            onSelectThemeMode(if (checked) AppThemeMode.AMOLED_DARK else AppThemeMode.DARK)
                        },
                    )
                }
            }
        }
        item(key = "appearance-title") {
            SmallTitle(text = "视觉样式")
        }
        item(key = "appearance-card") {
            SettingsCard {
                AccentPalettePreferenceRow(
                    selected = appSettings.accentPalette,
                    onSelect = onSelectAccentPalette,
                )
                OverlayDropdownPreference(
                    items = TopBarBlurStyle.entries.map { it.label },
                    selectedIndex = TopBarBlurStyle.entries.indexOf(appSettings.topBarBlurStyle).coerceAtLeast(0),
                    title = "顶栏模糊效果",
                    summary = "调整页面顶栏、悬浮栏与阅读控制栏的实时模糊",
                    onSelectedIndexChange = { idx ->
                        TopBarBlurStyle.entries.getOrNull(idx)?.let(onSelectTopBarBlurStyle)
                    },
                )
            }
        }
        item(key = "navigation-title") {
            SmallTitle(text = "导航栏")
        }
        item(key = "navigation-card") {
            SettingsCard {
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
                    summary = if (navLabelSupported) {
                        "控制移动端底栏标签展示方式"
                    } else {
                        "当前悬浮胶囊样式仅显示图标"
                    },
                    enabled = navLabelSupported,
                    onSelectedIndexChange = { idx ->
                        BottomNavLabelMode.entries.getOrNull(idx)?.let(onSelectBottomNavLabelMode)
                    },
                )
            }
        }
    }
}

@Composable
private fun ComicReaderSettingsPage(
    globalPrefs: ReaderPreferences,
    paneTitle: String?,
    modifier: Modifier,
    contentPadding: PaddingValues,
    onUpdateGlobalPrefs: (ReaderPreferences) -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        overscrollEffect = null,
    ) {
        detailPaneHeader(paneTitle)
        item(key = "comic-mode-title") {
            SmallTitle(text = "阅读方式")
        }
        item(key = "comic-mode-card") {
            SettingsCard {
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
            }
        }
        item(key = "comic-display-title") {
            SmallTitle(text = "画面排布")
        }
        item(key = "comic-display-card") {
            SettingsCard {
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
}

@Composable
private fun NovelReaderSettingsPage(
    globalNovelPrefs: NovelPreferences,
    paneTitle: String?,
    modifier: Modifier,
    contentPadding: PaddingValues,
    onUpdateGlobalNovelPrefs: (NovelPreferences) -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        overscrollEffect = null,
    ) {
        detailPaneHeader(paneTitle)
        item(key = "novel-mode-title") {
            SmallTitle(text = "阅读与主题")
        }
        item(key = "novel-mode-card") {
            SettingsCard {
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
            }
        }
        item(key = "novel-typography-title") {
            SmallTitle(text = "正文排版")
        }
        item(key = "novel-typography-card") {
            SettingsCard {
                SliderPreference(
                    value = globalNovelPrefs.fontSizeSp.toFloat(),
                    onValueChange = { raw ->
                        onUpdateGlobalNovelPrefs(
                            globalNovelPrefs.copy(fontSizeSp = raw.roundToInt().coerceIn(12, 32)),
                        )
                    },
                    title = "默认正文字号",
                    summary = "可在单部小说阅读器内单独微调",
                    valueText = "${globalNovelPrefs.fontSizeSp} sp",
                    valueRange = 12f..32f,
                    steps = 19,
                )
                SwitchPreference(
                    checked = globalNovelPrefs.firstLineIndent,
                    onCheckedChange = {
                        onUpdateGlobalNovelPrefs(globalNovelPrefs.copy(firstLineIndent = it))
                    },
                    title = "段首缩进两字符",
                    summary = "正文段落默认添加中文首行缩进",
                )
            }
        }
    }
}

@Composable
private fun UpdatesCacheSettingsPage(
    appSettings: AppSettings,
    cacheSummary: DownloadCacheSummary,
    paneTitle: String?,
    modifier: Modifier,
    contentPadding: PaddingValues,
    onUpdateAutoDownload: (enabled: Boolean, wifiOnly: Boolean) -> Unit,
    onOpenStorage: (() -> Unit)?,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        overscrollEffect = null,
    ) {
        detailPaneHeader(paneTitle)
        item(key = "updates-title") {
            SmallTitle(text = "自动缓存策略")
        }
        item(key = "updates-card") {
            SettingsCard {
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
            }
        }
        if (onOpenStorage != null) {
            item(key = "storage-title") {
                SmallTitle(text = "空间管理")
            }
            item(key = "storage-card") {
                SettingsCard {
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
}

@Composable
private fun PrivacySettingsPage(
    appSettings: AppSettings,
    paneTitle: String?,
    modifier: Modifier,
    contentPadding: PaddingValues,
    onToggleIncognito: (Boolean) -> Unit,
    onToggleShowNsfw: (Boolean) -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        overscrollEffect = null,
    ) {
        detailPaneHeader(paneTitle)
        item(key = "privacy-title") {
            SmallTitle(text = "阅读隐私")
        }
        item(key = "privacy-card") {
            SettingsCard {
                SwitchPreference(
                    checked = appSettings.incognitoMode,
                    onCheckedChange = onToggleIncognito,
                    title = "无痕阅读",
                    summary = "不记录阅读历史、进度与时长",
                )
            }
        }
        item(key = "content-rating-title") {
            SmallTitle(text = "内容分级")
        }
        item(key = "content-rating-card") {
            SettingsCard {
                SwitchPreference(
                    checked = appSettings.showNsfw,
                    onCheckedChange = onToggleShowNsfw,
                    title = "显示成人内容 (18+)",
                    summary = "关闭后在探索、搜索与插件列表中隐藏标注 18+ 的图源",
                )
            }
        }
    }
}

@Composable
private fun AboutSettingsPage(
    platformName: String,
    paneTitle: String?,
    modifier: Modifier,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        overscrollEffect = null,
    ) {
        detailPaneHeader(paneTitle)
        item(key = "about-hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .squircleClip(20.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF406EFF), Color(0xFF55B9FA)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.BookSelected,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Miori",
                    style = MiuixTheme.textStyles.title1,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "跨平台离线与多源阅读器",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        item(key = "about-info-title") {
            SmallTitle(text = "应用信息")
        }
        item(key = "about-info-card") {
            SettingsCard {
                BasicComponent(
                    title = "运行平台",
                    summary = platformName,
                )
                BasicComponent(
                    title = "技术栈",
                    summary = "Compose Multiplatform · Miuix · SQLDelight · QuickJS",
                )
                BasicComponent(
                    title = "数据与隐私",
                    summary = "本地优先存储与独立 JS 插件沙盒，本地书架、记录与统计完全保留在你的设备中",
                )
            }
        }
    }
}
