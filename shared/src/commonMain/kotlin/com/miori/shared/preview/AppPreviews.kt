package com.miori.shared.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.CategoryRecord
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.LibraryBadgeFlags
import com.miori.core.database.repository.LibraryCardStyle
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.NovelPreferences
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.model.MediaStatus
import com.miori.core.model.MediaType
import com.miori.shared.detail.ComicDetailScreen
import com.miori.shared.detail.ComicDetailUiState
import com.miori.shared.library.LibraryFilterSheet
import com.miori.shared.library.LibraryScreen
import com.miori.shared.library.LibraryUiState
import com.miori.shared.settings.SettingsScreen
import com.miori.shared.ui.LibraryMediaCard
import com.miori.shared.updates.UpdatesScreen
import com.miori.shared.updates.UpdatesUiState
import kotlinx.coroutines.flow.emptyFlow
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.darkColorScheme

private fun sampleMediaList(): List<LibraryMediaRecord> = listOf(
    LibraryMediaRecord(
        id = "m-1",
        sourceId = "org.sample.showcase",
        externalId = "demo-001",
        mediaType = MediaType.COMIC,
        title = "星海漫游记 · Starlight Odyssey",
        subtitle = "科幻冒险",
        coverUri = null,
        authors = listOf("Studio Vega"),
        tags = listOf("科幻", "冒险"),
        tagGroups = mapOf("题材" to listOf("科幻", "冒险")),
        description = "跨平台科幻冒险示例漫画。",
        status = MediaStatus.ONGOING,
        inLibrary = true,
        addedAt = 1L,
        updatedAt = 2L,
        lastReadAt = 3L,
        localPath = null,
        localRootId = null,
        totalChapters = 12,
        unreadChapters = 4,
    ),
    LibraryMediaRecord(
        id = "m-2",
        sourceId = "local",
        externalId = "novel-1",
        mediaType = MediaType.NOVEL,
        title = "星海编年史 · Chronicle of Stars",
        subtitle = "EPUB 小说",
        coverUri = null,
        authors = listOf("Vega Press"),
        tags = listOf("科幻", "轻小说"),
        tagGroups = emptyMap(),
        description = "本地 EPUB 小说预览样本。",
        status = MediaStatus.COMPLETED,
        inLibrary = true,
        addedAt = 1L,
        updatedAt = 2L,
        lastReadAt = null,
        localPath = "/books/demo.epub",
        localRootId = null,
        totalChapters = 24,
        unreadChapters = 10,
    ),
)

@Preview
@Composable
private fun LibraryScreenLightPreview() {
    val state = LibraryUiState(
        items = sampleMediaList(),
        cachedCountsByMediaId = mapOf("m-1" to 3),
        totalLibraryCount = 2,
        categories = listOf(CategoryRecord("c1", "连载必看", 0, 1)),
        isIncognito = true,
    )
    MiuixTheme(controller = ThemeController(ColorSchemeMode.Light)) {
        LibraryScreen(
            state = state,
            effects = emptyFlow(),
            contentPadding = PaddingValues(0.dp),
            onAction = {},
            onOpenComic = {},
        )
    }
}

@Preview
@Composable
private fun LibraryFilterSheetAmoledPreview() {
    val amoled = darkColorScheme(
        background = Color.Black,
        surface = Color(0xFF0D0E10),
        surfaceContainer = Color(0xFF0D0E10),
        surfaceContainerHigh = Color(0xFF141619),
        surfaceVariant = Color(0xFF181A1F),
    )
    MiuixTheme(colors = amoled) {
        LibraryFilterSheet(
            state = LibraryUiState(
                items = sampleMediaList(),
                unreadOnly = true,
                cardStyle = LibraryCardStyle.OVERLAY_TITLE,
            ),
            onAction = {},
            onDismiss = {},
        )
    }
}

@Preview
@Composable
private fun MediaCardStylesPreview() {
    val media = sampleMediaList().first()
    MiuixTheme(controller = ThemeController(ColorSchemeMode.Light)) {
        Box(modifier = Modifier.size(width = 360.dp, height = 240.dp).padding(12.dp)) {
            LibraryMediaCard(
                media = media,
                style = LibraryCardStyle.OVERLAY_TITLE,
                badgeFlags = LibraryBadgeFlags(),
                cachedChaptersCount = 2,
                onClick = {},
                onContextMenu = {},
            )
        }
    }
}

@Preview
@Composable
private fun ComicDetailExpandedPreview() {
    val media = sampleMediaList().first()
    val state = ComicDetailUiState(
        media = media,
        visibleChapters = listOf(
            ChapterRecord(
                id = "c1",
                mediaId = media.id,
                externalId = "c1",
                title = "第 1 话 启程",
                groupName = "正篇",
                chapterNumber = 1.0,
                publishedAt = null,
                scanlator = null,
                pageCount = 22,
                sortIndex = 0,
                lastPageRead = 0,
                isRead = true,
                readAt = 1L,
                localPath = null,
                storageType = ChapterStorageType.REMOTE,
            ),
            ChapterRecord(
                id = "c2",
                mediaId = media.id,
                externalId = "c2",
                title = "第 2 话 轨道站",
                groupName = "正篇",
                chapterNumber = 2.0,
                publishedAt = null,
                scanlator = null,
                pageCount = 20,
                sortIndex = 1,
                lastPageRead = 5,
                isRead = false,
                readAt = null,
                localPath = null,
                storageType = ChapterStorageType.REMOTE,
            ),
        ),
        supportsComments = true,
    )
    MiuixTheme(controller = ThemeController(ColorSchemeMode.Dark)) {
        Box(modifier = Modifier.size(width = 1120.dp, height = 720.dp)) {
            ComicDetailScreen(
                state = state,
                effects = emptyFlow(),
                onAction = {},
                onBack = {},
                onReadChapter = { _, _ -> },
                onOpenTagSearch = { _, _, _ -> },
                onOpenRecommendation = { _, _ -> },
            )
        }
    }
}

@Preview
@Composable
private fun UpdatesScreenLightPreview() {
    MiuixTheme(controller = ThemeController(ColorSchemeMode.Light)) {
        UpdatesScreen(
            state = UpdatesUiState(),
            contentPadding = PaddingValues(0.dp),
            onAction = {},
            onReadChapter = { _, _, _ -> },
            onOpenDetail = {},
        )
    }
}

@Preview
@Composable
private fun SettingsAndUpdatesPreview() {
    MiuixTheme(controller = ThemeController(ColorSchemeMode.Dark)) {
        SettingsScreen(
            appSettings = AppSettings(
                themeMode = AppThemeMode.AMOLED_DARK,
                incognitoMode = true,
                showNsfw = false,
                autoDownloadOnUpdate = true,
            ),
            roots = emptyList(),
            globalPrefs = ReaderPreferences(),
            globalNovelPrefs = NovelPreferences(),
            downloadCacheSummary = DownloadCacheSummary(completedChapters = 6, totalSizeBytes = 128L * 1024L * 1024L),
            contentPadding = PaddingValues(0.dp),
            onSelectThemeMode = {},
            onToggleIncognito = {},
            onToggleShowNsfw = {},
            onUpdateAutoDownload = { _, _ -> },
            onToggleAutoDeleteReadCache = {},
            onSelectCacheLimitMb = {},
            onDeleteRoot = {},
            onUpdateGlobalPrefs = {},
            onClearDownloadCache = {},
        )
    }
}
