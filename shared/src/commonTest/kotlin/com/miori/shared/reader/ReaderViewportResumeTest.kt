package com.miori.shared.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.database.repository.NovelReadingMode
import com.miori.core.database.repository.ReadingMode
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.ComicPage
import com.miori.core.model.NovelBlock
import com.miori.core.ui.theme.AppRootTheme
import com.miori.feature.comic.reader.ComicReaderAction
import com.miori.feature.comic.reader.ComicReaderScreen
import com.miori.feature.comic.reader.ComicReaderState
import com.miori.feature.comic.reader.ReaderPageItem
import com.miori.feature.novel.reader.NovelReaderAction
import com.miori.feature.novel.reader.NovelReaderScreen
import com.miori.feature.novel.reader.NovelReaderState
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReaderViewportResumeTest {
    @Test
    fun comicKeepsSecondPageOfSpreadWhenModesAndWindowChange() = runBlocking {
        var state by mutableStateOf(ComicReaderState(
            chapters = chapters,
            currentChapterIndex = 1,
            currentPageIndex = 3,
            isLoading = false,
            pages = List(8) { index -> ReaderPageItem.RemoteLazy(index, ComicPage(index, pageRef = "$index")) },
        ))
        val changes = mutableListOf<Int>()
        withReaderViewport(content = {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                ComicReaderScreen(state, emptyFlow(), { action ->
                    if (action is ComicReaderAction.PageChanged && action.index != state.currentPageIndex) {
                        changes += action.index
                        state = state.copy(currentPageIndex = action.index)
                    }
                }, onBack = {}, blurStyle = TopBarBlurStyle.OFF)
            }
        }) {
            settle()
            state = state.copy(preferences = state.preferences.copy(readingMode = ReadingMode.RTL, doublePageMode = true))
            settle()
            resize(330, 530)
            settle()
            state = state.copy(preferences = state.preferences.copy(readingMode = ReadingMode.WEBTOON))
            settle()
            assertEquals(3, state.currentPageIndex)
            assertEquals(emptyList(), changes)
        }
    }

    @Test
    fun novelKeepsCharacterInsideParagraphWhenModesAndWindowChange() = runBlocking {
        val paragraph = "中文 English mixed paragraph. ".repeat(90)
        var state by mutableStateOf(NovelReaderState(
            chapters = chapters,
            currentChapterIndex = 1,
            currentCharOffset = 410,
            totalChars = paragraph.length,
            isLoading = false,
            blocks = listOf(NovelBlock.Paragraph(paragraph)),
        ))
        val changes = mutableListOf<Int>()
        withReaderViewport(content = {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                NovelReaderScreen(state, emptyFlow(), { action ->
                    if (action is NovelReaderAction.UpdateCharOffset && action.charOffset != state.currentCharOffset) {
                        changes += action.charOffset
                        state = state.copy(currentCharOffset = action.charOffset)
                    }
                }, onBack = {}, blurStyle = TopBarBlurStyle.OFF)
            }
        }) {
            settle()
            state = state.copy(preferences = state.preferences.copy(readingMode = NovelReadingMode.PAGED))
            settle()
            resize(300, 560)
            settle()
            state = state.copy(preferences = state.preferences.copy(readingMode = NovelReadingMode.SCROLL))
            settle()
            assertEquals(410, state.currentCharOffset)
            assertEquals(emptyList(), changes)
            scrollDown()
            withTimeout(5_000) {
                while (state.currentCharOffset <= 410) settle()
            }
            assertTrue(changes.isNotEmpty())
        }
    }

    private val chapters = List(2) { index ->
        ChapterRecord(
            id = "chapter-$index", mediaId = "book", externalId = "$index", title = "Chapter $index",
            groupName = null, chapterNumber = null, publishedAt = null, scanlator = null, pageCount = 8,
            sortIndex = index, lastPageRead = 0, isRead = false, readAt = null, localPath = null,
            storageType = ChapterStorageType.REMOTE,
        )
    }
}

internal interface ReaderViewport {
    fun resize(width: Int, height: Int)
    suspend fun scrollDown()
    suspend fun settle()
}

internal expect suspend fun withReaderViewport(
    content: @Composable () -> Unit,
    verify: suspend ReaderViewport.() -> Unit,
)
