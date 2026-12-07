package com.miori.shared.detail

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.ChapterDownloadRecord
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.model.MediaStatus
import com.miori.core.model.MediaType
import com.miori.core.ui.theme.AppRootTheme
import kotlinx.coroutines.flow.emptyFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ComicDetailLayoutTest {
    @Test
    fun narrowReadingButtonRemainsReachableAfterScrollingChapters() = withDetail(
        width = 360,
        detail = state.copy(selectedSection = DetailSectionTab.CHAPTERS),
    ) { scene, reads ->
        assertTrue(scene.coverBounds().bottom < scene.chapterBounds().top)
        assertNotNull(scene.readingButton())
        scene.scrollToChapter()
        val read = assertNotNull(scene.readingButton(), "The reading button should stay visible while scrolling")
        assertTrue(assertNotNull(read.config.getOrNull(SemanticsActions.OnClick)?.action)())
        assertEquals(listOf("sample" to "chapter-2"), reads)
    }

    @Test
    fun expandedReadingButtonStaysInLeftPaneWhileChaptersScroll() = withDetail(width = 1120) { scene, _ ->
        val read = assertNotNull(scene.readingButton())
        assertTrue(read.boundsInRoot.right < scene.chapterBounds().left)
        assertTrue(scene.coverBounds().right < scene.chapterBounds().left)

        scene.scrollToChapter()

        assertEquals(read.boundsInRoot, assertNotNull(scene.readingButton()).boundsInRoot)
    }

    @Test
    fun cachedChapterMenuPreservesCbzExportAndDoesNotOpenReader() {
        val actions = mutableListOf<ComicDetailAction>()
        val cached = ChapterDownloadRecord(
            chapterId = chapters[0].id,
            mediaId = "sample",
            status = DownloadStatus.COMPLETED,
            totalPages = 20,
            downloadedPages = 20,
            localDir = null,
            sizeBytes = 0,
            errorMessage = null,
            updatedAt = 1L,
        )
        val remote = state.copy(
            media = assertNotNull(state.media).copy(sourceId = "sample.remote"),
            downloadsByChapterId = mapOf(cached.chapterId to cached),
        )
        withDetail(width = 1120, detail = remote, onAction = { actions.add(it) }) { scene, reads ->
            val trigger = assertNotNull(scene.nodes().firstOrNull {
                it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("章节操作 · 已缓存") == true
            })
            assertTrue(assertNotNull(trigger.config.getOrNull(SemanticsActions.OnClick)?.action)())
            scene.renderFrames(first = 5)
            val export = assertNotNull(scene.nodes().firstOrNull {
                it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == "导出 CBZ" } == true
            }, "Cached chapter should offer CBZ export")
            assertTrue(assertNotNull(export.config.getOrNull(SemanticsActions.OnClick)?.action)())
            assertEquals(listOf<ComicDetailAction>(ComicDetailAction.ExportChapterCbz(chapters[0])), actions)
            assertTrue(reads.isEmpty())
        }
    }

    @Test
    fun compactSelectionKeepsToolbarLabelsOnOneLine() {
        val selected = state.copy(
            media = assertNotNull(state.media).copy(sourceId = "sample.remote"),
            selectedChapterIds = setOf(chapters[0].id),
        )
        withDetail(width = 360, detail = selected) { scene, _ ->
            assertEquals(null, scene.readingButton())
            val text = assertNotNull(scene.semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = false) }
                .firstOrNull { node ->
                    node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "此前已读" } == true
                })
            val layoutAction = assertNotNull(text.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action)
            val results = mutableListOf<TextLayoutResult>()
            assertTrue(layoutAction(results))
            assertEquals(1, results.single().lineCount)
        }
    }

    private fun withDetail(
        width: Int,
        detail: ComicDetailUiState = state,
        onAction: (ComicDetailAction) -> Unit = {},
        verify: (ImageComposeScene, List<Pair<String, String>>) -> Unit,
    ) {
        val reads = mutableListOf<Pair<String, String>>()
        val scene = ImageComposeScene(width = width, height = 800, density = Density(1f)) {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                ComicDetailScreen(
                    state = detail,
                    effects = emptyFlow(),
                    onAction = onAction,
                    onBack = {},
                    onReadChapter = { mediaId, chapterId -> reads.add(mediaId to chapterId) },
                    onOpenTagSearch = { _, _, _ -> },
                    onOpenRecommendation = { _, _ -> },
                )
            }
        }
        try {
            scene.renderFrames()
            verify(scene, reads)
        } finally {
            scene.close()
        }
    }

    private fun ImageComposeScene.scrollToChapter() {
        val scroll = assertNotNull(nodes().firstNotNullOfOrNull {
            it.config.getOrNull(SemanticsActions.ScrollToIndex)?.action
        })
        assertTrue(scroll(12))
        renderFrames(first = 5)
    }

    private fun ImageComposeScene.renderFrames(first: Int = 0) {
        repeat(5) { render((first + it) * 16_000_000L).close() }
    }

    private fun ImageComposeScene.nodes() =
        semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }

    private fun ImageComposeScene.coverBounds() = assertNotNull(nodes().firstOrNull {
        it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("作品封面") == true
    }).boundsInRoot

    private fun ImageComposeScene.chapterBounds() = assertNotNull(nodes().firstOrNull {
        it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == "第 1 话 轨道站" } == true
    }).boundsInRoot

    private fun ImageComposeScene.readingButton() = nodes().firstOrNull { node ->
        node.boundsInRoot.height > 0 &&
            node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "阅读" } == true &&
            node.config.getOrNull(SemanticsActions.OnClick) != null
    }

    private val chapters = List(20) { index ->
        ChapterRecord(
            id = "chapter-${index + 1}",
            mediaId = "sample",
            externalId = "chapter-${index + 1}",
            title = "第 ${index + 1} 话 轨道站",
            groupName = null,
            chapterNumber = (index + 1).toDouble(),
            publishedAt = null,
            scanlator = null,
            pageCount = 20,
            sortIndex = index,
            lastPageRead = if (index == 1) 4 else 0,
            isRead = index == 0,
            readAt = null,
            localPath = null,
            storageType = ChapterStorageType.DIRECTORY,
        )
    }

    private val state = ComicDetailUiState(
        media = LibraryMediaRecord(
            id = "sample",
            sourceId = "local",
            externalId = "sample",
            mediaType = MediaType.COMIC,
            title = "星海漫游记",
            subtitle = null,
            coverUri = null,
            authors = listOf("星海工作室"),
            tags = emptyList(),
            tagGroups = emptyMap(),
            description = "旅人抵达一座沉寂多年的轨道站。",
            status = MediaStatus.ONGOING,
            inLibrary = true,
            addedAt = 1L,
            updatedAt = 1L,
            lastReadAt = 1L,
            localPath = null,
            localRootId = null,
            totalChapters = 20,
            unreadChapters = 19,
        ),
        allChapters = chapters,
        visibleChapters = chapters,
        resumeChapter = chapters[1],
    )
}
