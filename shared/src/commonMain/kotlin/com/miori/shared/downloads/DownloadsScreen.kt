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
import com.miori.core.database.repository.ChapterDownloadRecord
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.model.MediaType
import com.miori.core.model.SourceFailure
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.components.message
import com.miori.core.ui.effect.tabrow.AdaptiveTabRow
import com.miori.core.ui.layout.ResponsiveGridMatrix
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSpacing
import com.miori.shared.resources.Res
import com.miori.shared.resources.detail_retry
import com.miori.shared.resources.detail_sign_in_again
import com.miori.shared.resources.downloads_cache_summary
import com.miori.shared.resources.downloads_cancel
import com.miori.shared.resources.downloads_clear
import com.miori.shared.resources.downloads_completed_empty
import com.miori.shared.resources.downloads_completed_tab
import com.miori.shared.resources.downloads_delete
import com.miori.shared.resources.downloads_empty_summary
import com.miori.shared.resources.downloads_item_unit
import com.miori.shared.resources.downloads_page_unit
import com.miori.shared.resources.downloads_queue_count
import com.miori.shared.resources.downloads_queue_empty
import com.miori.shared.resources.downloads_queue_idle
import com.miori.shared.resources.downloads_queue_pause
import com.miori.shared.resources.downloads_queue_paused
import com.miori.shared.resources.downloads_queue_resume
import com.miori.shared.resources.downloads_queue_tab
import com.miori.shared.resources.downloads_remove
import com.miori.shared.resources.downloads_task_downloading
import com.miori.shared.resources.downloads_task_failed
import com.miori.shared.resources.downloads_task_paused
import com.miori.shared.resources.downloads_task_progress
import com.miori.shared.resources.downloads_task_queued
import com.miori.shared.updates.UpdatesAction
import com.miori.shared.updates.UpdatesUiState
import com.miori.shared.updates.formatBytes
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

internal enum class DownloadTab {
    QUEUE,
    COMPLETED,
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
        val listColumns = ResponsiveGridMatrix.rememberListColumns(maxWidth)

        Column(
            modifier = Modifier
                .widthIn(max = AppContentWidth.activityList)
                .fillMaxSize()
                .padding(start = AppSpacing.l, end = AppSpacing.l, top = contentPadding.calculateTopPadding() + AppSpacing.tight),
        ) {
            AdaptiveTabRow(
                tabs = listOf(
                    stringResource(Res.string.downloads_queue_tab, queueTasks.size),
                    stringResource(Res.string.downloads_completed_tab, completedTasks.size),
                ),
                selectedTabIndex = selectedTab.ordinal,
                onTabSelected = { onSelectTab(DownloadTab.entries[it]) },
                contentPadding = AppSpacing.none,
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(listColumns),
                state = if (isQueueTab) queueGridState else completedGridState,
                modifier = Modifier.weight(1f).fillMaxWidth().appVerticalScroll(scrollBehavior),
                overscrollEffect = null,
                contentPadding = PaddingValues(top = AppSpacing.m, bottom = contentPadding.calculateBottomPadding() + AppSpacing.xxl),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.m),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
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
                            title = if (isQueueTab) stringResource(Res.string.downloads_queue_empty) else stringResource(Res.string.downloads_completed_empty),
                            description = if (isQueueTab) stringResource(Res.string.downloads_empty_summary) else "",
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
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(AppSpacing.l)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val minInlineWidth = with(LocalDensity.current) { 480.sp.toDp() }
            val hasActions = queueCount > 0 || canClear
            val keepActionsInline = maxWidth >= minInlineWidth

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = if (keepActionsInline) 2 else 1,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.l),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.subtle),
                ) {
                    Text(
                        text = stringResource(Res.string.downloads_cache_summary, cacheSummary.completedChapters, formatBytes(cacheSummary.totalSizeBytes)),
                        style = MiuixTheme.textStyles.headline2,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = when {
                            queueCount == 0 -> stringResource(Res.string.downloads_queue_idle)
                            isPaused -> stringResource(Res.string.downloads_queue_paused, queueCount)
                            else -> stringResource(Res.string.downloads_queue_count, queueCount)
                        },
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                if (hasActions) {
                    FlowRow(
                        modifier = if (keepActionsInline) Modifier else Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.s, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                    ) {
                        if (queueCount > 0) {
                            TextButton(
                                text = if (isPaused) stringResource(Res.string.downloads_queue_resume) else stringResource(Res.string.downloads_queue_pause),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                onClick = onToggleQueue,
                            )
                        }
                        if (canClear) {
                            TextButton(text = stringResource(Res.string.downloads_clear), onClick = onClearAll)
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
    val progressUnit = if (task.mediaType == MediaType.NOVEL) stringResource(Res.string.downloads_item_unit) else stringResource(Res.string.downloads_page_unit)
    val status = when (task.status) {
        DownloadStatus.QUEUED -> stringResource(Res.string.downloads_task_queued)
        DownloadStatus.DOWNLOADING -> stringResource(Res.string.downloads_task_downloading)
        DownloadStatus.PAUSED -> stringResource(Res.string.downloads_task_paused)
        DownloadStatus.FAILED -> stringResource(Res.string.downloads_task_failed)
        DownloadStatus.COMPLETED -> formatBytes(task.sizeBytes)
    }
    val statusLabel = if (pageCount > 0 && (task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.PAUSED)) {
        stringResource(Res.string.downloads_task_progress, status, pagesDownloaded, pageCount, progressUnit)
    } else {
        status
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(AppSpacing.inset),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onOpenDetail,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.s)) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.subtle)) {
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
                        .clip(RoundedCornerShape(AppRadius.indicator))
                        .background(MiuixTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .clip(RoundedCornerShape(AppRadius.indicator))
                            .background(MiuixTheme.colorScheme.primary),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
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
                        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                            TextButton(
                                text = if (onSignIn != null) stringResource(Res.string.detail_sign_in_again) else stringResource(Res.string.detail_retry),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                onClick = onSignIn ?: onRetry,
                            )
                            TextButton(text = stringResource(Res.string.downloads_remove), onClick = onDelete)
                        }
                    }
                    DownloadStatus.COMPLETED -> {
                        TextButton(text = stringResource(Res.string.downloads_delete), onClick = onDelete)
                    }
                    else -> {
                        TextButton(text = stringResource(Res.string.downloads_cancel), onClick = onCancel)
                    }
                }
            }
        }
    }
}
