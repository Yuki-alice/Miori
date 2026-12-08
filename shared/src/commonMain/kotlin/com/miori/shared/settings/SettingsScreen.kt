package com.miori.shared.settings

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AccentPalette
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.BottomNavLabelMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.NovelPreferences
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.appVerticalScroll
import com.miori.shared.updates.formatBytes
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.preference.ArrowPreference

private val SettingsTwoPaneBreakpoint = 840.dp

@Composable
fun SettingsScreen(
    appSettings: AppSettings,
    globalPrefs: ReaderPreferences,
    globalNovelPrefs: NovelPreferences = NovelPreferences(),
    downloadCacheSummary: DownloadCacheSummary = DownloadCacheSummary(),
    platformName: String = "Desktop",
    contentPadding: PaddingValues,
    initialCategory: SettingsCategory = SettingsCategory.APPEARANCE,
    onOpenCategory: (SettingsCategory) -> Unit = {},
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
    var selectedCategory by rememberSaveable { mutableStateOf(initialCategory) }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isTwoPane = maxWidth >= SettingsTwoPaneBreakpoint
        if (isTwoPane) {
            val leftWidth = if (maxWidth >= 1040.dp) 360.dp else 320.dp
            Row(
                modifier = Modifier
                    .widthIn(max = 1240.dp)
                    .fillMaxSize(),
            ) {
                SettingsDirectoryPane(
                    appSettings = appSettings,
                    globalPrefs = globalPrefs,
                    globalNovelPrefs = globalNovelPrefs,
                    downloadCacheSummary = downloadCacheSummary,
                    platformName = platformName,
                    contentPadding = contentPadding,
                    twoPane = true,
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it },
                    onOpenStorage = onOpenStorage,
                    scrollBehavior = null,
                    modifier = Modifier
                        .width(leftWidth)
                        .fillMaxHeight(),
                )
                VerticalDivider()
                Crossfade(
                    targetState = selectedCategory,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    label = "settings-detail-pane",
                ) { activeCategory ->
                    SettingsSubPageScreen(
                        category = activeCategory,
                        appSettings = appSettings,
                        globalPrefs = globalPrefs,
                        globalNovelPrefs = globalNovelPrefs,
                        downloadCacheSummary = downloadCacheSummary,
                        platformName = platformName,
                        contentPadding = contentPadding,
                        showPaneTitle = true,
                        onSelectThemeMode = onSelectThemeMode,
                        onSelectAccentPalette = onSelectAccentPalette,
                        onSelectTopBarBlurStyle = onSelectTopBarBlurStyle,
                        onSelectBottomNavStyle = onSelectBottomNavStyle,
                        onSelectBottomNavLabelMode = onSelectBottomNavLabelMode,
                        onUpdateGlobalPrefs = onUpdateGlobalPrefs,
                        onUpdateGlobalNovelPrefs = onUpdateGlobalNovelPrefs,
                        onUpdateAutoDownload = onUpdateAutoDownload,
                        onToggleIncognito = onToggleIncognito,
                        onToggleShowNsfw = onToggleShowNsfw,
                        onOpenStorage = onOpenStorage,
                        scrollBehavior = scrollBehavior,
                    )
                }
            }
        } else {
            SettingsDirectoryPane(
                appSettings = appSettings,
                globalPrefs = globalPrefs,
                globalNovelPrefs = globalNovelPrefs,
                downloadCacheSummary = downloadCacheSummary,
                platformName = platformName,
                contentPadding = contentPadding,
                twoPane = false,
                selectedCategory = null,
                onSelectCategory = onOpenCategory,
                onOpenStorage = onOpenStorage,
                scrollBehavior = scrollBehavior,
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxSize(),
            )
        }
    }
}

@Composable
private fun SettingsDirectoryPane(
    appSettings: AppSettings,
    globalPrefs: ReaderPreferences,
    globalNovelPrefs: NovelPreferences,
    downloadCacheSummary: DownloadCacheSummary,
    platformName: String,
    contentPadding: PaddingValues,
    twoPane: Boolean,
    selectedCategory: SettingsCategory?,
    onSelectCategory: (SettingsCategory) -> Unit,
    onOpenStorage: (() -> Unit)?,
    scrollBehavior: ScrollBehavior?,
    modifier: Modifier = Modifier,
) {
    val updatesSummary = when {
        appSettings.autoDownloadOnUpdate && appSettings.autoDownloadWifiOnly -> "自动缓存新章节 · 仅 Wi-Fi"
        appSettings.autoDownloadOnUpdate -> "自动缓存新章节 · 全部网络"
        else -> "手动按需缓存"
    }
    val storageSummary = if (downloadCacheSummary.completedChapters > 0L) {
        "${downloadCacheSummary.completedChapters} 话已缓存 · ${formatBytes(downloadCacheSummary.totalSizeBytes)}"
    } else {
        "管理本地书源目录与缓存清理"
    }
    val privacySummary = buildString {
        append(if (appSettings.incognitoMode) "无痕阅读开启" else "正常记录历史")
        append(" · ")
        append(if (appSettings.showNsfw) "显示 18+ 图源" else "隐藏 18+ 图源")
    }

    LazyColumn(
        modifier = modifier.appVerticalScroll(scrollBehavior),
        overscrollEffect = null,
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp,
        ),
    ) {
        item(key = "personalization-title") {
            SmallTitle(text = "个性化")
        }
        item(key = "personalization-card") {
            SettingsDirectoryGroup(twoPane = twoPane) {
                SettingsDirectoryItem(
                    title = "外观与导航",
                    summary = "${appSettings.themeMode.label} · ${appSettings.accentPalette.label} · ${appSettings.bottomNavStyle.label}",
                    twoPane = twoPane,
                    selected = selectedCategory == SettingsCategory.APPEARANCE,
                    onClick = { onSelectCategory(SettingsCategory.APPEARANCE) },
                )
            }
        }

        item(key = "reading-title") {
            SmallTitle(text = "阅读体验")
        }
        item(key = "reading-card") {
            SettingsDirectoryGroup(twoPane = twoPane) {
                SettingsDirectoryItem(
                    title = "漫画阅读设置",
                    summary = "${globalPrefs.readingMode.label} · ${globalPrefs.background.label}",
                    twoPane = twoPane,
                    selected = selectedCategory == SettingsCategory.COMIC_READER,
                    onClick = { onSelectCategory(SettingsCategory.COMIC_READER) },
                )
                SettingsDirectoryItem(
                    title = "小说阅读设置",
                    summary = "${globalNovelPrefs.readingMode.label} · ${globalNovelPrefs.fontSizeSp} sp",
                    twoPane = twoPane,
                    selected = selectedCategory == SettingsCategory.NOVEL_READER,
                    onClick = { onSelectCategory(SettingsCategory.NOVEL_READER) },
                )
            }
        }

        item(key = "library-data-title") {
            SmallTitle(text = "书架与数据")
        }
        item(key = "library-data-card") {
            SettingsDirectoryGroup(twoPane = twoPane) {
                SettingsDirectoryItem(
                    title = "追更与缓存",
                    summary = updatesSummary,
                    twoPane = twoPane,
                    selected = selectedCategory == SettingsCategory.UPDATES_CACHE,
                    onClick = { onSelectCategory(SettingsCategory.UPDATES_CACHE) },
                )
                if (onOpenStorage != null) {
                    if (twoPane) {
                        SettingsActionRow(
                            title = "存储与缓存管理",
                            summary = storageSummary,
                            onClick = onOpenStorage,
                        )
                    } else {
                        ArrowPreference(
                            title = "存储与缓存管理",
                            summary = storageSummary,
                            onClick = onOpenStorage,
                        )
                    }
                }
                SettingsDirectoryItem(
                    title = "隐私与内容",
                    summary = privacySummary,
                    twoPane = twoPane,
                    selected = selectedCategory == SettingsCategory.PRIVACY,
                    onClick = { onSelectCategory(SettingsCategory.PRIVACY) },
                )
            }
        }

        item(key = "other-title") {
            SmallTitle(text = "其他")
        }
        item(key = "other-card") {
            SettingsDirectoryGroup(twoPane = twoPane) {
                SettingsDirectoryItem(
                    title = "关于 Miori",
                    summary = "跨平台离线与多源阅读器 · $platformName",
                    twoPane = twoPane,
                    selected = selectedCategory == SettingsCategory.ABOUT,
                    onClick = { onSelectCategory(SettingsCategory.ABOUT) },
                )
            }
        }
    }
}

@Composable
private fun SettingsDirectoryGroup(
    twoPane: Boolean,
    content: @Composable () -> Unit,
) {
    if (twoPane) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            content()
        }
    } else {
        SettingsCard {
            content()
        }
    }
}

@Composable
private fun SettingsDirectoryItem(
    title: String,
    summary: String,
    twoPane: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    if (twoPane) {
        SettingsSelectableRow(
            title = title,
            summary = summary,
            selected = selected,
            onClick = onClick,
        )
    } else {
        ArrowPreference(
            title = title,
            summary = summary,
            onClick = onClick,
        )
    }
}
