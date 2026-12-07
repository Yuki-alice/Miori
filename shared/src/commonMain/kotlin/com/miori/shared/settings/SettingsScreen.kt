package com.miori.shared.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.NovelPreferences
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.ui.components.appVerticalScroll
import com.miori.shared.updates.formatBytes
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.preference.ArrowPreference

@Composable
fun SettingsScreen(
    appSettings: AppSettings,
    globalPrefs: ReaderPreferences,
    globalNovelPrefs: NovelPreferences = NovelPreferences(),
    downloadCacheSummary: DownloadCacheSummary = DownloadCacheSummary(),
    platformName: String = "Desktop",
    contentPadding: PaddingValues,
    onOpenCategory: (SettingsCategory) -> Unit = {},
    onOpenStorage: (() -> Unit)? = null,
    scrollBehavior: ScrollBehavior? = null,
) {
    val updatesSummary = when {
        appSettings.autoDownloadOnUpdate && appSettings.autoDownloadWifiOnly -> "自动缓存新章节 · 仅 Wi-Fi"
        appSettings.autoDownloadOnUpdate -> "自动缓存新章节 · 全部网络"
        else -> "手动按需缓存"
    }
    val storageSummary = if (downloadCacheSummary.completedChapters > 0) {
        "${downloadCacheSummary.completedChapters} 话已缓存 · ${formatBytes(downloadCacheSummary.totalSizeBytes)}"
    } else {
        "管理本地书源目录与缓存清理"
    }
    val privacySummary = buildString {
        append(if (appSettings.incognitoMode) "无痕阅读开启" else "正常记录历史")
        append(" · ")
        append(if (appSettings.showNsfw) "显示 18+ 图源" else "隐藏 18+ 图源")
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .appVerticalScroll(scrollBehavior),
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
                SettingsCard {
                    ArrowPreference(
                        title = "外观与导航",
                        summary = "${appSettings.themeMode.label} · ${appSettings.accentPalette.label} · ${appSettings.bottomNavStyle.label}",
                        onClick = { onOpenCategory(SettingsCategory.APPEARANCE) },
                    )
                }
            }

            item(key = "reading-title") {
                SmallTitle(text = "阅读体验")
            }
            item(key = "reading-card") {
                SettingsCard {
                    ArrowPreference(
                        title = "漫画阅读设置",
                        summary = "${globalPrefs.readingMode.label} · ${globalPrefs.background.label}",
                        onClick = { onOpenCategory(SettingsCategory.COMIC_READER) },
                    )
                    ArrowPreference(
                        title = "小说阅读设置",
                        summary = "${globalNovelPrefs.readingMode.label} · ${globalNovelPrefs.fontSizeSp} sp",
                        onClick = { onOpenCategory(SettingsCategory.NOVEL_READER) },
                    )
                }
            }

            item(key = "library-data-title") {
                SmallTitle(text = "书架与数据")
            }
            item(key = "library-data-card") {
                SettingsCard {
                    ArrowPreference(
                        title = "追更与缓存",
                        summary = updatesSummary,
                        onClick = { onOpenCategory(SettingsCategory.UPDATES_CACHE) },
                    )
                    if (onOpenStorage != null) {
                        ArrowPreference(
                            title = "存储与缓存管理",
                            summary = storageSummary,
                            onClick = onOpenStorage,
                        )
                    }
                    ArrowPreference(
                        title = "隐私与内容",
                        summary = privacySummary,
                        onClick = { onOpenCategory(SettingsCategory.PRIVACY) },
                    )
                }
            }

            item(key = "other-title") {
                SmallTitle(text = "其他")
            }
            item(key = "other-card") {
                SettingsCard {
                    ArrowPreference(
                        title = "关于 Miori",
                        summary = "跨平台离线与多源阅读器 · $platformName",
                        onClick = { onOpenCategory(SettingsCategory.ABOUT) },
                    )
                }
            }
        }
    }
}
