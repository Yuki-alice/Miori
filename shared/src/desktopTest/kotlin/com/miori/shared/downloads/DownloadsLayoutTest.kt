package com.miori.shared.downloads

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.ChapterDownloadRecord
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.HistoryRecord
import com.miori.core.model.MediaType
import com.miori.core.model.SourceFailure
import com.miori.core.ui.theme.AppRootTheme
import com.miori.shared.history.HistoryScreen
import com.miori.shared.updates.UpdatesAction
import com.miori.shared.updates.UpdatesUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class DownloadsLayoutTest {
    @Test
    fun narrowQueueShowsTheWholeChapterTitleAboveItsActions() = withDownloads(width = 360) { scene ->
        val node = scene.findText(longChapterTitle)
        val getLayout = assertNotNull(node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action)
        val results = mutableListOf<TextLayoutResult>()
        assertTrue(getLayout(results))
        val layout = results.single()
        assertEquals(longChapterTitle.length, layout.getLineEnd(layout.lineCount - 1, visibleEnd = true))
        assertTrue(node.boundsInRoot.top < scene.findText("重试").boundsInRoot.top)
    }

    @Test
    fun mediumShowsTwoCardsPerRowOnBothTabs() = withDownloads(width = 640) { scene ->
        assertTwoColumns(scene.findText("等待下载一"), scene.findText("等待下载二"))

        scene.clickText("已下载 (3)")
        assertTwoColumns(scene.findText("已缓存一"), scene.findText("已缓存二"))
    }

    @Test
    fun expandedShowsThreeCardsPerRowOnBothTabs() = withDownloads(width = 1080) { scene ->
        val queue = listOf("等待下载一", "等待下载二", longChapterTitle).map { scene.findText(it) }
        assertOneRow(queue)

        scene.clickText("已下载 (3)")
        assertOneRow(listOf("已缓存一", "已缓存二", "已缓存三").map { scene.findText(it) })
    }

    @Test
    fun downloadsAndHistoryShareListColumnBreakpoints() {
        val titles = listOf("历史作品一", "历史作品二", "历史作品三")
        val history = titles.map { title ->
            HistoryRecord(
                mediaId = title,
                chapterId = "1",
                mediaTitle = title,
                mediaCoverUri = null,
                mediaType = MediaType.COMIC,
                sourceId = "local",
                chapterTitle = "第一话",
                chapterGroup = null,
                lastPage = 1,
                totalPages = 20,
                readAt = 0L,
            )
        }
        for ((width, expectedColumns) in listOf(620 to 1, 1050 to 2)) {
            val historyScene = ImageComposeScene(width = width, height = 800, density = Density(1f)) {
                AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                    HistoryScreen(
                        history = history,
                        contentPadding = PaddingValues(0.dp),
                        onResumeChapter = { _, _, _ -> },
                        onOpenDetail = {},
                        onRemoveItem = {},
                        onClearAll = {},
                    )
                }
            }
            try {
                historyScene.renderFrames()
                assertEquals(expectedColumns, historyScene.firstRowColumns(titles), "History at $width dp")
                withDownloads(width) { downloadsScene ->
                    val downloadTitles = listOf("等待下载一", "等待下载二", longChapterTitle)
                    assertEquals(expectedColumns, downloadsScene.firstRowColumns(downloadTitles), "Downloads at $width dp")
                }
            } finally {
                historyScene.close()
            }
        }
    }

    @Test
    fun tabsRemainReachableAndRememberTheirOwnScrollPositions() {
        val records = List(10) { record("队列任务$it", DownloadStatus.QUEUED) } +
            List(10) { record("已下载任务$it", DownloadStatus.COMPLETED) }
        withDownloads(width = 360, records = records) { scene ->
            val scrollTo = assertNotNull(scene.nodes().firstNotNullOfOrNull {
                it.config.getOrNull(SemanticsActions.ScrollToIndex)?.action
            })
            assertTrue(scrollTo(7))
            scene.renderFrames()
            assertTrue(scene.findText("队列任务6").boundsInRoot.height > 0)

            scene.clickText("已下载 (10)")
            assertTrue(scene.findText("已下载任务0").boundsInRoot.height > 0)

            scene.clickText("正在下载 (10)")
            assertTrue(scene.findText("队列任务6").boundsInRoot.height > 0)
        }
    }

    @Test
    fun queueAndCompletedCardsDispatchTheirDownloadActions() {
        val actions = mutableListOf<UpdatesAction>()
        withDownloads(width = 360, onAction = { actions.add(it) }) { scene ->
            scene.clickText("暂停队列")
            scene.clickText("重试")
            scene.clickText("已下载 (3)")
            scene.clickText("删除")

            assertEquals(
                listOf(
                    UpdatesAction.TogglePauseQueue,
                    UpdatesAction.DownloadChapter("sample", longChapterTitle),
                    UpdatesAction.DeleteDownload("已缓存一"),
                ),
                actions,
            )
        }
    }

    @Test
    fun expiredDownloadRequestsSignInForTheFailedChapter() {
        val task = record(longChapterTitle, DownloadStatus.FAILED).copy(
            sourceId = "org.sample.source",
            failure = SourceFailure.SIGN_IN_REQUIRED,
            errorMessage = "private legacy error",
        )
        val signInRequests = mutableListOf<ChapterDownloadRecord>()
        val actions = mutableListOf<UpdatesAction>()
        withDownloads(
            width = 360,
            records = listOf(task),
            onAction = { actions.add(it) },
            onSignIn = { signInRequests.add(it) },
        ) { scene ->
            assertTrue(scene.nodes().none { it.hasText("private legacy error") })
            scene.clickText("重新登录")
            assertEquals(listOf(task), signInRequests)
            assertTrue(actions.isEmpty())
        }
    }

    private fun withDownloads(
        width: Int,
        records: List<ChapterDownloadRecord> = downloads,
        onAction: (UpdatesAction) -> Unit = {},
        onSignIn: ((ChapterDownloadRecord) -> Unit)? = null,
        verify: (ImageComposeScene) -> Unit,
    ) {
        val scene = ImageComposeScene(width = width, height = 800, density = Density(1f)) {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                DownloadsScreen(
                    updatesState = UpdatesUiState(downloads = records),
                    cacheSummary = DownloadCacheSummary(completedChapters = 3, totalSizeBytes = 104_857_600L),
                    contentPadding = PaddingValues(0.dp),
                    onAction = onAction,
                    onOpenDetail = {},
                    onClearAll = {},
                    onSignIn = onSignIn,
                )
            }
        }

        try {
            scene.renderFrames()
            verify(scene)
        } finally {
            scene.close()
        }
    }

    private fun ImageComposeScene.renderFrames() {
        repeat(5) { frame -> render(frame * 16_000_000L).close() }
    }

    private fun ImageComposeScene.nodes(merged: Boolean = true): List<SemanticsNode> =
        semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = merged) }

    private fun ImageComposeScene.clickText(label: String) {
        val element = assertNotNull(nodes().firstOrNull { it.hasText(label) }, "Missing action: $label")
        val click = assertNotNull(element.config.getOrNull(SemanticsActions.OnClick)?.action)
        assertTrue(click())
        renderFrames()
    }

    private fun ImageComposeScene.findText(label: String): SemanticsNode =
        assertNotNull(nodes(merged = false).firstOrNull { it.hasText(label) }, "Missing text: $label")

    private fun ImageComposeScene.firstRowColumns(titles: List<String>): Int {
        val cards = titles.map { findText(it).boundsInRoot }
        val top = cards.first().top
        return cards.count { kotlin.math.abs(it.top - top) <= 1f }
    }

    private fun SemanticsNode.hasText(label: String): Boolean =
        config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true

    private fun assertTwoColumns(first: SemanticsNode, second: SemanticsNode) {
        assertTrue(first.boundsInRoot.left < second.boundsInRoot.left)
        assertEquals(first.boundsInRoot.top, second.boundsInRoot.top, absoluteTolerance = 1f)
    }

    private fun assertOneRow(cards: List<SemanticsNode>) {
        cards.zipWithNext().forEach { (first, second) -> assertTwoColumns(first, second) }
    }

    private fun record(title: String, status: DownloadStatus) = ChapterDownloadRecord(
        chapterId = title,
        mediaId = "sample",
        status = status,
        totalPages = 18,
        downloadedPages = if (status == DownloadStatus.COMPLETED) 18 else 0,
        localDir = null,
        sizeBytes = 9_437_184L,
        errorMessage = if (status == DownloadStatus.FAILED) "连接超时，请重新尝试。" else null,
        updatedAt = 0L,
        mediaTitle = "星海漫游记",
        chapterTitle = title,
    )

    private val longChapterTitle = "第十二话 轨道站外的最后一封来信"
    private val downloads = listOf(
        record("等待下载一", DownloadStatus.QUEUED),
        record("等待下载二", DownloadStatus.QUEUED),
        record(longChapterTitle, DownloadStatus.FAILED),
        record("已缓存一", DownloadStatus.COMPLETED),
        record("已缓存二", DownloadStatus.COMPLETED),
        record("已缓存三", DownloadStatus.COMPLETED),
    )
}
