package com.miori.shared.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miori.core.model.MediaType
import com.miori.core.database.repository.ChapterDownloadRecord
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.model.SourceFailure
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.components.message
import com.miori.core.ui.effect.tabrow.AdaptiveTabRow
import com.miori.core.ui.layout.WindowSizeTier
import com.miori.shared.updates.UpdatesAction
import com.miori.shared.updates.UpdatesUiState
import com.miori.shared.updates.formatBytes
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

internal enum class DownloadTab(val label: String) {
    QUEUE("正在下载"),
    COMPLETED("已下载"),
}

@Composable
fun DownloadsScreen(
    updatesState: UpdatesUiState,
    cacheSummary: DownloadCacheSummary,
    contentPadding: PaddingValues,
    onAction: (UpdatesAction) -> Unit,
    onOpenDetail: (mediaId: String) -> Unit,
    onClearAll: () -> Unit,
    onSignIn: ((ChapterDownloadRecord) -> Unit)? = null,
    scrollBehavior: ScrollBehavior? = null,
) {
    var selectedTab by rememberSaveable { mutableStateOf(DownloadTab.QUEUE) }
    DownloadsContent(
        updatesState = updatesState,
        cacheSummary = cacheSummary,
        contentPadding = contentPadding,
        selectedTab = selectedTab,
        onSelectTab = { selectedTab = it },
        onAction = onAction,
        onOpenDetail = onOpenDetail,
        onClearAll = onClearAll,
        onSignIn = onSignIn,
        scrollBehavior = scrollBehavior,
    )
}

@Composable
internal fun DownloadsContent(
    updatesState: UpdatesUiState,
    cacheSummary: DownloadCacheSummary,
    contentPadding: PaddingValues,
    selectedTab: DownloadTab,
    onSelectTab: (DownloadTab) -> Unit,
    onAction: (UpdatesAction) -> Unit,
    onOpenDetail: (mediaId: String) -> Unit,
    onClearAll: () -> Unit,
    onSignIn: ((ChapterDownloadRecord) -> Unit)? = null,
    scrollBehavior: ScrollBehavior? = null,
) {
    val (completedTasks, queueTasks) = remember(updatesState.downloads) {
        updatesState.downloads.partition { it.status == DownloadStatus.COMPLETED }
    }
    val isQueueTab = selectedTab == DownloadTab.QUEUE
    val visibleTasks = if (isQueueTab) queueTasks else completedTasks
    val queueGridState = rememberLazyGridState()
    val completedGridState = rememberLazyGridState()

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val listColumns = when (WindowSizeTier.fromWidth(maxWidth)) {
            WindowSizeTier.COMPACT -> 1
            WindowSizeTier.MEDIUM -> 2
            WindowSizeTier.EXPANDED -> 3
        }

        Column(
            modifier = Modifier
                .widthIn(max = 1080.dp)
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = contentPadding.calculateTopPadding() + 10.dp),
        ) {
            AdaptiveTabRow(
                tabs = listOf(
                    "${DownloadTab.QUEUE.label} (${queueTasks.size})",
                    "${DownloadTab.COMPLETED.label} (${completedTasks.size})",
                ),
                selectedTabIndex = selectedTab.ordinal,
                onTabSelected = { onSelectTab(DownloadTab.entries[it]) },
                contentPadding = 0.dp,
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(listColumns),
                state = if (isQueueTab) queueGridState else completedGridState,
                modifier = Modifier.weight(1f).fillMaxWidth().appVerticalScroll(scrollBehavior),
                overscrollEffect = null,
                contentPadding = PaddingValues(top = 12.dp, bottom = contentPadding.calculateBottomPadding() + 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "downloads-summary") {
                    DownloadSummary(
                        cacheSummary = cacheSummary,
                        queueCount = queueTasks.size,
                        isPaused = updatesState.isQueuePaused,
                        canClear = completedTasks.isNotEmpty() || cacheSummary.totalSizeBytes > 0L,
                        onToggleQueue = { onAction(UpdatesAction.TogglePauseQueue) },
                        onClearAll = onClearAll,
                    )
                }

                if (visibleTasks.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "downloads-empty") {
                        AppEmptyState(
                            title = if (isQueueTab) "当前没有下载任务" else "暂无已下载章节",
                            description = if (isQueueTab) "在作品详情页或追更动态中缓存章节后，可在这里查看进度。" else "",
                            icon = AppIcons.Download,
                        )
                    }
                } else {
                    items(items = visibleTasks, key = { it.chapterId }) { task ->
                        DownloadTaskCard(
                            task = task,
                            onOpenDetail = { onOpenDetail(task.mediaId) },
                            onRetry = { onAction(UpdatesAction.DownloadChapter(task.mediaId, task.chapterId)) },
                            onSignIn = onSignIn.takeIf { task.failure == SourceFailure.SIGN_IN_REQUIRED }
                                ?.let { signIn -> { signIn(task) } },
                            onCancel = { onAction(UpdatesAction.CancelDownload(task.chapterId)) },
                            onDelete = { onAction(UpdatesAction.DeleteDownload(task.chapterId)) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloadSummary(
    cacheSummary: DownloadCacheSummary,
    queueCount: Int,
    isPaused: Boolean,
    canClear: Boolean,
    onToggleQueue: () -> Unit,
    onClearAll: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val minInlineWidth = with(LocalDensity.current) { 480.sp.toDp() }
            val hasActions = queueCount > 0 || canClear
            val keepActionsInline = maxWidth >= minInlineWidth

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = if (keepActionsInline) 2 else 1,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "已缓存 ${cacheSummary.completedChapters} 章 · ${formatBytes(cacheSummary.totalSizeBytes)}",
                        style = MiuixTheme.textStyles.headline2,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = when {
                            queueCount == 0 -> "当前下载队列空闲"
                            isPaused -> "队列已暂停 · $queueCount 项任务"
                            else -> "当前队列 $queueCount 项任务"
                        },
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                if (hasActions) {
                    FlowRow(
                        modifier = if (keepActionsInline) Modifier else Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (queueCount > 0) {
                            TextButton(
                                text = if (isPaused) "继续队列" else "暂停队列",
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                onClick = onToggleQueue,
                            )
                        }
                        if (canClear) {
                            TextButton(text = "清空全部", onClick = onClearAll)
                        }
                    }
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
    onSignIn: (() -> Unit)?,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    val pageCount = task.totalPages.coerceAtLeast(0)
    val pagesDownloaded = task.downloadedPages.coerceIn(0, pageCount)
    val progressUnit = if (task.mediaType == MediaType.NOVEL) "项" else "页"
    val progressLabel = if (pageCount > 0) " · $pagesDownloaded/$pageCount $progressUnit" else ""
    val statusLabel = when (task.status) {
        DownloadStatus.QUEUED -> "等待中"
        DownloadStatus.DOWNLOADING -> "下载中$progressLabel"
        DownloadStatus.PAUSED -> "已暂停$progressLabel"
        DownloadStatus.FAILED -> "下载失败"
        DownloadStatus.COMPLETED -> formatBytes(task.sizeBytes)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(14.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onOpenDetail,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (task.status == DownloadStatus.FAILED) {
                Text(
                    text = (task.failure ?: SourceFailure.UNEXPECTED).message(),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (task.status != DownloadStatus.COMPLETED && pageCount > 0) {
                val progress = pagesDownloaded.toFloat() / pageCount
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .progressSemantics(progress)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainerHigh),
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = statusLabel,
                    modifier = Modifier.weight(1f),
                    style = MiuixTheme.textStyles.footnote1,
                    color = if (task.status == DownloadStatus.FAILED) {
                        MiuixTheme.colorScheme.error
                    } else {
                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                    },
                )
                when (task.status) {
                    DownloadStatus.FAILED -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                text = if (onSignIn != null) "重新登录" else "重试",
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                onClick = onSignIn ?: onRetry,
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
        }
    }
}
