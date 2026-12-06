package com.miori.shared.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.ChapterDownloadRecord
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.effect.tabrow.AdaptiveTabRow
import com.miori.core.ui.layout.ResponsiveGridMatrix
import com.miori.shared.updates.UpdatesAction
import com.miori.shared.updates.UpdatesUiState
import com.miori.shared.updates.formatBytes
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun DownloadsScreen(
    updatesState: UpdatesUiState,
    cacheSummary: DownloadCacheSummary,
    contentPadding: PaddingValues,
    onAction: (UpdatesAction) -> Unit,
    onOpenDetail: (mediaId: String) -> Unit,
    onClearAll: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    val activeTasks = remember(updatesState.downloads) {
        updatesState.downloads.filter { it.status != DownloadStatus.COMPLETED }
    }
    val completedTasks = remember(updatesState.downloads) {
        updatesState.downloads.filter { it.status == DownloadStatus.COMPLETED }
    }
    val visibleTasks = if (selectedTab == 0) activeTasks else completedTasks

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val listColumns = ResponsiveGridMatrix.calculateListColumns(maxWidth.value)

        LazyVerticalGrid(
            columns = GridCells.Fixed(listColumns),
            modifier = Modifier
                .widthIn(max = 1080.dp)
                .fillMaxSize()
                .appVerticalScroll(),
            overscrollEffect = null,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 10.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "downloads-summary") {
                Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "已缓存 ${cacheSummary.completedChapters} 话 · ${formatBytes(cacheSummary.totalSizeBytes)}",
                                style = MiuixTheme.textStyles.headline2,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (activeTasks.isNotEmpty()) {
                                    "当前队列 ${activeTasks.size} 项任务"
                                } else {
                                    "当前下载队列空闲"
                                },
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (activeTasks.isNotEmpty()) {
                                TextButton(
                                    text = if (updatesState.isQueuePaused) "继续队列" else "暂停队列",
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                    onClick = { onAction(UpdatesAction.TogglePauseQueue) },
                                )
                            }
                            if (completedTasks.isNotEmpty() || cacheSummary.totalSizeBytes > 0L) {
                                TextButton(
                                    text = "清空全部",
                                    onClick = onClearAll,
                                )
                            }
                        }
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "downloads-tabs") {
                AdaptiveTabRow(
                    tabs = listOf(
                        "正在下载 (${activeTasks.size})",
                        "已下载 (${completedTasks.size})",
                    ),
                    selectedTabIndex = selectedTab,
                    onTabSelected = { selectedTab = it },
                    contentPadding = 0.dp,
                )
            }

            if (visibleTasks.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "downloads-empty") {
                    AppEmptyState(
                        title = if (selectedTab == 0) "当前没有正在下载的任务" else "暂无已完成缓存章节",
                        description = if (selectedTab == 0) {
                            "在作品详情页或追更动态中点击缓存后，任务将在此处实时显示进度。"
                        } else {
                            "已完成下载的章节会保留在此处，方便随时清理离线空间。"
                        },
                        icon = MiuixIcons.Download,
                    )
                }
            } else {
                items(items = visibleTasks, key = { it.chapterId }) { task ->
                    DownloadTaskCard(
                        task = task,
                        onOpenDetail = { onOpenDetail(task.mediaId) },
                        onRetry = { onAction(UpdatesAction.DownloadChapter(task.mediaId, task.chapterId)) },
                        onCancel = { onAction(UpdatesAction.CancelDownload(task.chapterId)) },
                        onDelete = { onAction(UpdatesAction.DeleteDownload(task.chapterId)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadTaskCard(
    task: ChapterDownloadRecord,
    onOpenDetail: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    val statusLabel = when (task.status) {
        DownloadStatus.QUEUED -> "等待中"
        DownloadStatus.DOWNLOADING -> "下载中 ${task.downloadedPages}/${task.totalPages.coerceAtLeast(1)}"
        DownloadStatus.PAUSED -> "已暂停 ${task.downloadedPages}/${task.totalPages.coerceAtLeast(1)}"
        DownloadStatus.FAILED -> "失败：${task.errorMessage ?: "请重试"}"
        DownloadStatus.COMPLETED -> "已完成 · ${formatBytes(task.sizeBytes)}"
    }
    val progress = if (task.totalPages > 0) {
        (task.downloadedPages.toFloat() / task.totalPages.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(14.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onOpenDetail,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = task.mediaTitle.ifBlank { task.mediaId },
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = task.chapterTitle.ifBlank { task.chapterId },
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = statusLabel,
                        style = MiuixTheme.textStyles.footnote1,
                        color = if (task.status == DownloadStatus.FAILED) {
                            MiuixTheme.colorScheme.error
                        } else {
                            MiuixTheme.colorScheme.onSurfaceVariantSummary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                when (task.status) {
                    DownloadStatus.FAILED -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                text = "重试",
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                onClick = onRetry,
                            )
                            TextButton(text = "移除", onClick = onDelete)
                        }
                    }
                    DownloadStatus.COMPLETED -> {
                        TextButton(text = "删除", onClick = onDelete)
                    }
                    else -> {
                        TextButton(text = "取消", onClick = onCancel)
                    }
                }
            }

            if (task.status != DownloadStatus.COMPLETED) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MiuixTheme.colorScheme.surfaceVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MiuixTheme.colorScheme.primary),
                    )
                }
            }
        }
    }
}
