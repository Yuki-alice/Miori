package com.miori.shared.reader

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.ComicPage
import com.miori.core.model.Comment
import com.miori.core.model.CommentSegment
import com.miori.core.model.NovelBlock
import com.miori.core.ui.theme.AppRootTheme
import com.miori.feature.comic.reader.ComicReaderScreen
import com.miori.feature.comic.reader.ComicReaderState
import com.miori.feature.comic.reader.ReaderPageItem
import com.miori.feature.novel.reader.NovelReaderScreen
import com.miori.feature.novel.reader.NovelReaderState
import kotlinx.coroutines.flow.emptyFlow
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ReaderOverlaysUiTest {
    @Test
    fun `comic reader settings, drawers, and page dialog render across compact and wide viewports`() {
        val baseState = ComicReaderState(
            mediaId = "comic-1",
            mediaTitle = "星海航线",
            isRemoteMedia = true,
            chapters = sampleChapters,
            currentChapterIndex = 1,
            pages = List(4) { index ->
                ReaderPageItem.RemoteLazy(index, ComicPage(index, pageRef = "page-$index"))
            },
            currentPageIndex = 0,
            isLoading = false,
            showHud = true,
        )

        listOf(390 to 844, 1024 to 768).forEach { (w, h) ->
            renderScene(w, h) {
                ComicReaderScreen(
                    state = baseState.copy(showSettingsSheet = true),
                    effects = emptyFlow(),
                    onAction = {},
                    onBack = {},
                    blurStyle = TopBarBlurStyle.OFF,
                )
            }.let { texts ->
                assertTrue(texts.any { it.contains("阅读器设置") }, "Missing settings panel on ${w}x$h")
                assertTrue(texts.any { it.contains("仅对本作生效") }, "Missing per-comic toggle on ${w}x$h")
            }

            renderScene(w, h) {
                ComicReaderScreen(
                    state = baseState.copy(showChapterDrawer = true),
                    effects = emptyFlow(),
                    onAction = {},
                    onBack = {},
                    blurStyle = TopBarBlurStyle.OFF,
                )
            }.let { texts ->
                assertTrue(texts.any { it.contains("章节目录 (3)") }, "Missing chapter drawer on ${w}x$h")
                assertTrue(texts.any { it.contains("定位") }, "Missing quick locate action on ${w}x$h")
            }

            renderScene(w, h) {
                ComicReaderScreen(
                    state = baseState.copy(activePageMenuIndex = 0),
                    effects = emptyFlow(),
                    onAction = {},
                    onBack = {},
                    blurStyle = TopBarBlurStyle.OFF,
                )
            }.let { texts ->
                assertTrue(texts.any { it.contains("第 1 页快捷操作") }, "Missing page dialog title on ${w}x$h")
                assertTrue(texts.any { it.contains("保存原图到本地") }, "Missing save action on ${w}x$h")
            }
        }
    }

    @Test
    fun `novel reader adaptive settings and rich segment comments render properly`() {
        val comments = listOf(
            Comment(
                id = "c-1",
                author = "读友甲",
                content = "",
                segments = listOf(
                    CommentSegment.Text("这一章伏笔回收不错 "),
                    CommentSegment.Spoiler("主角其实是船长"),
                ),
                likeCount = 12,
            ),
        )
        val baseState = NovelReaderState(
            mediaId = "novel-1",
            mediaTitle = "深空手记",
            isRemoteMedia = true,
            chapters = sampleChapters,
            currentChapterIndex = 0,
            blocks = listOf(NovelBlock.Paragraph("这是测试正文段落。")),
            totalChars = 10,
            isLoading = false,
            showHud = true,
            chapterComments = comments,
        )

        listOf(390 to 844, 1024 to 768).forEach { (w, h) ->
            renderScene(w, h) {
                NovelReaderScreen(
                    state = baseState.copy(showSettingsSheet = true),
                    effects = emptyFlow(),
                    onAction = {},
                    onBack = {},
                    blurStyle = TopBarBlurStyle.OFF,
                )
            }.let { texts ->
                assertTrue(texts.any { it.contains("小说排版与护眼主题") }, "Missing novel settings panel on ${w}x$h")
                assertTrue(texts.any { it.contains("段首缩进两字符") }, "Missing indent toggle on ${w}x$h")
            }

            val scene = ImageComposeScene(
                width = w,
                height = h,
                density = Density(1f),
            ) {
                AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                    NovelReaderScreen(
                        state = baseState.copy(showCommentsDrawer = true),
                        effects = emptyFlow(),
                        onAction = {},
                        onBack = {},
                        blurStyle = TopBarBlurStyle.OFF,
                    )
                }
            }
            try {
                scene.renderFrames()
                val nodes = scene.allNodes()
                val texts = nodes.flatMap { node ->
                    node.config.getOrNull(SemanticsProperties.Text)?.map { it.text }.orEmpty()
                }
                assertTrue(texts.any { it.contains("本章书评 (1)") }, "Missing novel comments header on ${w}x$h")
                val spoilerNode: SemanticsNode? = nodes.firstOrNull { node ->
                    node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "[点击展开剧透内容]" } == true
                }
                assertNotNull(spoilerNode, "Expected interactive spoiler segment in novel comments drawer")
                val clicked = spoilerNode.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true
                assertTrue(clicked)
                scene.renderFrames(first = 5)
                val revealed = scene.allNodes()
                    .flatMap { it.config.getOrNull(SemanticsProperties.Text)?.map { t -> t.text }.orEmpty() }
                assertTrue(revealed.any { it.contains("主角其实是船长") })
            } finally {
                scene.close()
            }
        }
    }

    private fun ImageComposeScene.renderFrames(first: Int = 0) {
        repeat(5) { render((first + it) * 16_000_000L).close() }
    }

    private fun ImageComposeScene.allNodes(): List<SemanticsNode> =
        semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = false) }

    private fun renderScene(
        width: Int,
        height: Int,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ): List<String> {
        val scene = ImageComposeScene(
            width = width,
            height = height,
            density = Density(1f),
        ) {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                content()
            }
        }
        return try {
            scene.renderFrames()
            scene.allNodes()
                .flatMap { node ->
                    node.config.getOrNull(SemanticsProperties.Text)?.map { it.text }.orEmpty()
                }
        } finally {
            scene.close()
        }
    }

    private val sampleChapters = listOf(
        ChapterRecord(
            id = "ch-1",
            mediaId = "media-1",
            externalId = "ch-1",
            title = "第 1 话 启航",
            groupName = null,
            chapterNumber = 1.0,
            publishedAt = null,
            scanlator = null,
            pageCount = 12,
            sortIndex = 0,
            lastPageRead = 11,
            isRead = true,
            readAt = null,
            localPath = null,
            storageType = ChapterStorageType.DIRECTORY,
        ),
        ChapterRecord(
            id = "ch-2",
            mediaId = "media-1",
            externalId = "ch-2",
            title = "第 2 话 航道",
            groupName = null,
            chapterNumber = 2.0,
            publishedAt = null,
            scanlator = null,
            pageCount = 16,
            sortIndex = 1,
            lastPageRead = 2,
            isRead = false,
            readAt = null,
            localPath = null,
            storageType = ChapterStorageType.DIRECTORY,
        ),
        ChapterRecord(
            id = "ch-3",
            mediaId = "media-1",
            externalId = "ch-3",
            title = "第 3 话 信标",
            groupName = null,
            chapterNumber = 3.0,
            publishedAt = null,
            scanlator = null,
            pageCount = 20,
            sortIndex = 2,
            lastPageRead = 0,
            isRead = false,
            readAt = null,
            localPath = null,
            storageType = ChapterStorageType.DIRECTORY,
        ),
    )
}
