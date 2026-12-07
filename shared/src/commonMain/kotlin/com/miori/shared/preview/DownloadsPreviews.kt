package com.miori.shared.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.ChapterDownloadRecord
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.theme.AppRootTheme
import com.miori.shared.FullScreenSubPage
import com.miori.shared.downloads.DownloadTab
import com.miori.shared.downloads.DownloadsContent
import com.miori.shared.updates.UpdatesUiState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Preview(name = "正在下载 · 单列", widthDp = 360, heightDp = 800)
@Composable
private fun DownloadQueueNarrowPreview() {
    DownloadsPreview(initialTab = DownloadTab.QUEUE, useCompactBar = false)
}

@Preview(name = "已下载 · 单列", widthDp = 360, heightDp = 800)
@Composable
private fun CompletedDownloadsNarrowPreview() {
    DownloadsPreview(initialTab = DownloadTab.COMPLETED, useCompactBar = false)
}

@Preview(name = "正在下载 · 双列", widthDp = 720, heightDp = 800)
@Composable
private fun DownloadQueueMediumPreview() {
    DownloadsPreview(initialTab = DownloadTab.QUEUE, useCompactBar = true)
}

@Preview(name = "已下载 · 双列", widthDp = 720, heightDp = 800)
@Composable
private fun CompletedDownloadsMediumPreview() {
    DownloadsPreview(initialTab = DownloadTab.COMPLETED, useCompactBar = true)
}

@Preview(name = "正在下载 · 三列", widthDp = 1120, heightDp = 800)
@Composable
private fun DownloadQueueWidePreview() {
    DownloadsPreview(initialTab = DownloadTab.QUEUE, useCompactBar = true)
}

@Preview(name = "已下载 · 三列", widthDp = 1120, heightDp = 800)
@Composable
private fun CompletedDownloadsWidePreview() {
    DownloadsPreview(initialTab = DownloadTab.COMPLETED, useCompactBar = true)
}

@Composable
private fun DownloadsPreview(initialTab: DownloadTab, useCompactBar: Boolean) {
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    AppRootTheme(themeMode = AppThemeMode.LIGHT) {
        FullScreenSubPage(
            title = "离线下载",
            useCompactBar = useCompactBar,
            blurStyle = TopBarBlurStyle.GAUSSIAN,
            onBack = {},
        ) { pagePadding, backdrop ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                    .background(MiuixTheme.colorScheme.surface),
            ) {
                DownloadsContent(
                    updatesState = previewState,
                    cacheSummary = previewCache,
                    contentPadding = pagePadding,
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    onAction = {},
                    onOpenDetail = {},
                    onClearAll = {},
                )
            }
        }
    }
}

private val previewQueue = listOf(
    previewDownload("orbit", "星海漫游记", "第十二话 轨道站外的最后一封来信", DownloadStatus.DOWNLOADING, 46, 26),
    previewDownload("museum", "雨后博物馆", "第八话 二楼的访客", DownloadStatus.PAUSED, 32, 12),
    previewDownload(
        "train", "白昼列车", "第九话 越过无人站台之后", DownloadStatus.FAILED, 40, 9,
        error = "连接超时，未能获取剩余页面。网络恢复后可以重试。",
    ),
    previewDownload("coast", "海岸线以外", "第二话 退潮", DownloadStatus.QUEUED, 0, 0),
    previewDownload("garden", "玻璃花园", "第五话 夏末采集手记", DownloadStatus.QUEUED, 18, 0),
    previewDownload("atlas", "手绘星图", "第六话 南方天空", DownloadStatus.QUEUED, 0, 0),
)

private val previewCompleted = listOf(
    previewDownload("moon", "月面邮局", "第二话 月球背面的来信", DownloadStatus.COMPLETED, 24, 24, sizeMiB = 28),
    previewDownload("night", "长夜航线", "第三话 潮汐之间", DownloadStatus.COMPLETED, 31, 31, sizeMiB = 42),
    previewDownload("city", "城市天文台", "第七话 向北的夜空", DownloadStatus.COMPLETED, 20, 20, sizeMiB = 19),
    previewDownload("sky", "越过云层", "第五话 晨风", DownloadStatus.COMPLETED, 18, 18, sizeMiB = 23),
    previewDownload("log", "远航日志", "序章 启航", DownloadStatus.COMPLETED, 12, 12, sizeMiB = 11),
    previewDownload("fog", "山雾来信", "第一话 山路漫长", DownloadStatus.COMPLETED, 18, 18, sizeMiB = 24),
)

private val previewState = UpdatesUiState(downloads = previewQueue + previewCompleted)
private val previewCache = DownloadCacheSummary(
    completedChapters = previewCompleted.size.toLong(),
    totalSizeBytes = previewCompleted.sumOf { it.sizeBytes },
)

private fun previewDownload(
    id: String,
    mediaTitle: String,
    chapterTitle: String,
    status: DownloadStatus,
    totalPages: Int,
    downloadedPages: Int,
    sizeMiB: Long = 0,
    error: String? = null,
) = ChapterDownloadRecord(
    chapterId = "$id-chapter",
    mediaId = id,
    status = status,
    totalPages = totalPages,
    downloadedPages = downloadedPages,
    localDir = null,
    sizeBytes = sizeMiB * 1024 * 1024,
    errorMessage = error,
    updatedAt = 1L,
    mediaTitle = mediaTitle,
    chapterTitle = chapterTitle,
)
