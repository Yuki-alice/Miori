package com.miori.feature.comic.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.database.repository.ReaderBackground
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.ReadingMode
import com.miori.core.model.ComicPage
import com.miori.core.model.ImageRequest
import com.miori.feature.comic.reader.ComicReaderScreen
import com.miori.feature.comic.reader.ComicReaderState
import com.miori.feature.comic.reader.ReaderPageItem
import kotlinx.coroutines.flow.emptyFlow
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

private fun sampleComicReaderState(
    showHud: Boolean = true,
    showSettings: Boolean = false,
): ComicReaderState = ComicReaderState(
    mediaId = "preview-comic-1",
    mediaTitle = "星海漫游记 · Starlight Odyssey",
    isRemoteMedia = true,
    chapters = listOf(
        ChapterRecord(
            id = "ch-1",
            mediaId = "preview-comic-1",
            externalId = "ch-1",
            title = "第 1 话 启程",
            groupName = "正篇",
            chapterNumber = 1.0,
            publishedAt = null,
            scanlator = null,
            pageCount = 18,
            sortIndex = 0,
            lastPageRead = 4,
            isRead = false,
            readAt = null,
            localPath = null,
            storageType = ChapterStorageType.REMOTE,
        ),
    ),
    currentChapterIndex = 0,
    pages = listOf(
        ReaderPageItem.RemoteDirect(0, ImageRequest(url = "https://example.invalid/p1.png")),
        ReaderPageItem.RemoteDirect(1, ImageRequest(url = "https://example.invalid/p2.png")),
    ),
    currentPageIndex = 0,
    isLoading = false,
    preferences = ReaderPreferences(
        readingMode = ReadingMode.RTL,
        background = ReaderBackground.BLACK,
        doublePageMode = true,
        autoCropBorders = true,
        brightnessDim = 0.2f,
    ),
    isIncognito = true,
    showHud = showHud,
    showSettingsSheet = showSettings,
)

@Preview
@Composable
private fun ComicReaderHudPreview() {
    MiuixTheme(controller = ThemeController(ColorSchemeMode.Dark)) {
        ComicReaderScreen(
            state = sampleComicReaderState(showHud = true, showSettings = false),
            effects = emptyFlow(),
            onAction = {},
            onBack = {},
        )
    }
}

@Preview(name = "漫画阅读器 · 浅色窄屏控制栏", widthDp = 360, heightDp = 800)
@Composable
private fun ComicReaderLightHudPreview() {
    val state = sampleComicReaderState()
    MiuixTheme(controller = ThemeController(ColorSchemeMode.Light)) {
        ComicReaderScreen(
            state = state.copy(
                chapters = state.chapters.map { it.copy(pageCount = 3) },
                pages = List(3) { index ->
                    ReaderPageItem.RemoteLazy(index, ComicPage(index = index, pageRef = "preview-$index"))
                },
                preferences = ReaderPreferences(background = ReaderBackground.BLACK),
            ),
            effects = emptyFlow(),
            onAction = {},
            onBack = {},
        )
    }
}

@Preview
@Composable
private fun ComicReaderSettingsOverlayPreview() {
    MiuixTheme(controller = ThemeController(ColorSchemeMode.Light)) {
        ComicReaderScreen(
            state = sampleComicReaderState(showHud = true, showSettings = true),
            effects = emptyFlow(),
            onAction = {},
            onBack = {},
        )
    }
}
