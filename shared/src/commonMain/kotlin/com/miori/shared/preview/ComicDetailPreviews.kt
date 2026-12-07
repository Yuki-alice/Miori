@file:OptIn(coil3.annotation.ExperimentalCoilApi::class)

package com.miori.shared.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import coil3.ColorImage
import coil3.compose.AsyncImagePainter
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import coil3.decode.DataSource
import coil3.request.SuccessResult
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.ChapterDownloadRecord
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.model.ImageRequest
import com.miori.core.model.MediaStatus
import com.miori.core.model.MediaType
import com.miori.core.ui.theme.AppRootTheme
import com.miori.shared.detail.ComicDetailScreen
import com.miori.shared.detail.ComicDetailUiState
import kotlinx.coroutines.flow.emptyFlow

@Preview(name = "作品详情 · 窄屏单列", widthDp = 360, heightDp = 800)
@Composable
private fun ComicDetailNarrowPreview() {
    DetailPreview(previewComic)
}

@Preview(name = "作品详情 · 宽屏左右分栏", widthDp = 1120, heightDp = 800)
@Composable
private fun ComicDetailExpandedPreview() {
    DetailPreview(previewComic)
}

@Preview(name = "作品详情 · 窄屏多选", widthDp = 360, heightDp = 800)
@Composable
private fun ComicDetailSelectionPreview() {
    DetailPreview(previewComic.copy(selectedChapterIds = setOf("chapter-1", "chapter-2")))
}

@Preview(name = "本地小说详情 · 窄屏单列", widthDp = 360, heightDp = 800)
@Composable
private fun NovelDetailNarrowPreview() {
    DetailPreview(previewNovel)
}

@Composable
private fun DetailPreview(state: ComicDetailUiState) {
    AppRootTheme(themeMode = AppThemeMode.LIGHT) {
        CompositionLocalProvider(
            LocalInspectionMode provides true,
            LocalAsyncImagePreviewHandler provides sampleCoverHandler,
        ) {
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

private val sampleCoverHandler = AsyncImagePreviewHandler { _, request ->
    AsyncImagePainter.State.Success(
        painter = SampleCoverPainter,
        result = SuccessResult(
            image = ColorImage(color = 0xFF152D48.toInt(), width = 216, height = 300),
            request = request,
            dataSource = DataSource.MEMORY,
        ),
    )
}

private object SampleCoverPainter : Painter() {
    override val intrinsicSize = Size(216f, 300f)

    override fun DrawScope.onDraw() {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF0C1830), Color(0xFF22647A), Color(0xFFD69B73))))
        val planet = Offset(size.width * 0.64f, size.height * 0.38f)
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFFF0C2), Color(0xFFDD8B62)), center = planet, radius = size.width * 0.36f),
            radius = size.width * 0.25f,
            center = planet,
        )
        for (index in 0 until 22) {
            val x = ((index * 37 + 3) % 103) / 103f * size.width
            val y = ((index * 21 + 7) % 91) / 91f * size.height * 0.68f
            drawCircle(Color(0xFFDDECF4).copy(alpha = 0.72f), radius = size.width / 125f, center = Offset(x, y))
        }
        drawLine(
            color = Color(0xFFE2ECD2).copy(alpha = 0.70f),
            start = Offset(0f, size.height * 0.78f),
            end = Offset(size.width, size.height * 0.65f),
            strokeWidth = size.width / 70f,
        )
    }
}

private val comicChapters = listOf(
    "沿着沉默的轨道返航",
    "轨道站外的最后一封来信",
    "低温舱的边界",
    "临时航线",
    "等待日出",
    "潮汐信号",
    "倒计时",
    "夜航日志",
).mapIndexed { index, title ->
    previewChapter(index, "星海漫游记", "第 ${index + 1} 话 $title", ChapterStorageType.REMOTE).copy(
        isRead = index == 0,
        lastPageRead = if (index == 1) 6 else 0,
    )
}

private val previewComic = ComicDetailUiState(
    media = previewMedia(
        title = "星海漫游记",
        type = MediaType.COMIC,
        sourceId = "preview.starlight",
        description = "一艘邮船抵达多年无人回应的轨道站。旧信、星图和陌生的无线电信号指向同一段被遗忘的航程。" +
            "当返航窗口即将关闭，船员必须决定是否循着信号驶向轨道之外。",
        chapterCount = comicChapters.size,
    ).copy(lastReadAt = 1L, unreadChapters = comicChapters.size.toLong() - 1L),
    allChapters = comicChapters,
    visibleChapters = comicChapters,
    resumeChapter = comicChapters[1],
    groups = listOf("正篇", "番外"),
    selectedGroup = "正篇",
    assignedCategoryIds = setOf("reading"),
    supportsComments = true,
    downloadsByChapterId = mapOf(
        "chapter-1" to previewDownload("chapter-1", DownloadStatus.COMPLETED, 24),
        "chapter-2" to previewDownload("chapter-2", DownloadStatus.DOWNLOADING, 14),
        "chapter-3" to previewDownload("chapter-3", DownloadStatus.FAILED, 0),
    ),
)

private val novelChapters = listOf("港口来信", "冬夜列车", "城外的灯").mapIndexed { index, title ->
    previewChapter(index, "夜航信笺", "第 ${index + 1} 章 $title", ChapterStorageType.EPUB)
}

private val previewNovel = ComicDetailUiState(
    media = previewMedia(
        title = "夜航信笺",
        type = MediaType.NOVEL,
        sourceId = "local",
        description = "冬夜列车带来一封没有署名的信。书店店主随信中的线索走向海港。",
        chapterCount = novelChapters.size,
    ),
    allChapters = novelChapters,
    visibleChapters = novelChapters,
    resumeChapter = novelChapters.first(),
)

private fun previewMedia(
    title: String,
    type: MediaType,
    sourceId: String,
    description: String,
    chapterCount: Int,
) = LibraryMediaRecord(
    id = title,
    sourceId = sourceId,
    externalId = "sample",
    mediaType = type,
    title = title,
    subtitle = null,
    coverUri = null,
    coverRequest = ImageRequest(url = "https://example.invalid/preview-cover.png"),
    authors = listOf("林屿"),
    tags = emptyList(),
    tagGroups = mapOf("题材" to listOf("科幻", "冒险")),
    description = description,
    status = MediaStatus.ONGOING,
    inLibrary = true,
    addedAt = 1L,
    updatedAt = 1L,
    lastReadAt = null,
    localPath = null,
    localRootId = null,
    totalChapters = chapterCount.toLong(),
    unreadChapters = chapterCount.toLong(),
)

private fun previewChapter(index: Int, mediaId: String, title: String, storageType: ChapterStorageType) = ChapterRecord(
    id = "chapter-${index + 1}",
    mediaId = mediaId,
    externalId = "chapter-${index + 1}",
    title = title,
    groupName = "正篇",
    chapterNumber = (index + 1).toDouble(),
    publishedAt = null,
    scanlator = null,
    pageCount = if (storageType == ChapterStorageType.REMOTE) 24 else 0,
    sortIndex = index,
    lastPageRead = 0,
    isRead = false,
    readAt = null,
    localPath = null,
    storageType = storageType,
)

private fun previewDownload(chapterId: String, status: DownloadStatus, pages: Int) = ChapterDownloadRecord(
    chapterId = chapterId,
    mediaId = "星海漫游记",
    status = status,
    totalPages = 24,
    downloadedPages = pages,
    localDir = null,
    sizeBytes = 0,
    errorMessage = null,
    updatedAt = 1L,
)
