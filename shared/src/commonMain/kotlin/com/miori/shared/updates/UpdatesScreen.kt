package com.miori.shared.updates

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.miori.core.database.repository.ChapterDownloadRecord
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.UpdateTimelineRecord
import com.miori.core.model.ImageRequest
import com.miori.core.model.MediaType
import com.miori.core.model.SourceFailure
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.components.message
import com.miori.core.ui.layout.ResponsiveGridMatrix
import com.miori.feature.comic.local.LocalComicPageSource
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.time.Clock
import kotlin.time.Instant

@Composable
fun UpdatesScreen(
    state: UpdatesUiState,
    contentPadding: PaddingValues,
    onAction: (UpdatesAction) -> Unit,
    onReadChapter: (mediaId: String, chapterId: String, mediaType: MediaType) -> Unit,
    onOpenDetail: (mediaId: String) -> Unit,
    onSignIn: ((ChapterDownloadRecord) -> Unit)? = null,
    scrollBehavior: ScrollBehavior? = null,
) {
    val grouped = remember(state.entries) {
        val tz = TimeZone.currentSystemDefault()
        val today = Clock.System.now().toLocalDateTime(tz).date
        val yesterday = today.minus(1, DateTimeUnit.DAY)
        state.entries.groupBy { entry ->
            val ts = when {
                entry.discoveredAt > 0L -> entry.discoveredAt
                entry.publishedAt != null && entry.publishedAt!! > 0L -> entry.publishedAt!!
                else -> 0L
            }
            if (ts <= 0L) {
                "更早"
            } else {
                val date = Instant.fromEpochMilliseconds(ts).toLocalDateTime(tz).date
                when (date) {
                    today -> "今天"
                    yesterday -> "昨天"
                    else -> date.toString()
                }
            }
        }
    }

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
                .appVerticalScroll(scrollBehavior),
            overscrollEffect = null,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 10.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "updates-header") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                text = if (state.progress.isRunning) {
                                    "检查中 (${state.progress.completed}/${state.progress.total})..."
                                } else {
                                    "检查书架更新"
                                },
                                enabled = !state.progress.isRunning,
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                onClick = { onAction(UpdatesAction.CheckUpdates()) },
                                modifier = Modifier.weight(1.3f),
                            )
                            val qBadge = if (state.activeDownloadCount > 0) " (${state.activeDownloadCount})" else ""
                            TextButton(
                                text = "下载队列$qBadge",
                                onClick = { onAction(UpdatesAction.SetQueueSheetVisible(true)) },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        if (state.progress.isRunning) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                InfiniteProgressIndicator()
                                Text(
                                    text = "正在检查：${state.progress.currentTitle.orEmpty()} · 新增 ${state.progress.newChaptersCount} 话",
                                    style = MiuixTheme.textStyles.footnote1,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        state.lastSummary?.let { summary ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = summary,
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    text = "关闭",
                                    onClick = { onAction(UpdatesAction.DismissSummary) },
                                )
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(UpdateFilter.entries) { f ->
                                UpdateChip(
                                    label = f.label,
                                    selected = state.selectedFilter == f,
                                    onClick = { onAction(UpdatesAction.SelectFilter(f)) },
                                )
                            }
                        }

                        if (state.categories.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    UpdateChip(
                                        label = "全部分类",
                                        selected = state.selectedCategoryId == null,
                                        onClick = { onAction(UpdatesAction.SelectCategory(null)) },
                                    )
                                }
                                items(state.categories, key = { it.id }) { cat ->
                                    UpdateChip(
                                        label = cat.name,
                                        selected = state.selectedCategoryId == cat.id,
                                        onClick = { onAction(UpdatesAction.SelectCategory(cat.id)) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (grouped.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "updates-empty") {
                    AppEmptyState(
                        title = "暂无追更动态",
                        description = "将在线作品加入书架后，点击「检查书架更新」即可查看最新章节汇总。",
                        icon = AppIcons.Update,
                    )
                }
            } else {
                grouped.forEach { (dateLabel, list) ->
                    item(span = { GridItemSpan(maxLineSpan) }, key = "header:$dateLabel") {
                        Text(
                            text = "$dateLabel (${list.size})",
                            style = MiuixTheme.textStyles.title4,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                    gridItems(list, key = { it.chapterId }) { entry ->
                        UpdateTimelineCard(
                            entry = entry,
                            onRead = { onReadChapter(entry.mediaId, entry.chapterId, entry.mediaType) },
                            onOpenDetail = { onOpenDetail(entry.mediaId) },
                            onDownload = { onAction(UpdatesAction.DownloadChapter(entry.mediaId, entry.chapterId)) },
                            onCancel = { onAction(UpdatesAction.CancelDownload(entry.chapterId)) },
                            onDeleteCache = { onAction(UpdatesAction.DeleteDownload(entry.chapterId)) },
                        )
                    }
                }
            }
        }

        if (state.showQueueSheet) {
            DownloadQueueModal(
                downloads = state.downloads,
                isPaused = state.isQueuePaused,
                onTogglePause = { onAction(UpdatesAction.TogglePauseQueue) },
                onCancelOrDelete = { chapterId -> onAction(UpdatesAction.CancelDownload(chapterId)) },
                onRetry = { mediaId, chapterId -> onAction(UpdatesAction.DownloadChapter(mediaId, chapterId)) },
                onSignIn = onSignIn,
                onClearAll = { onAction(UpdatesAction.ClearAllDownloads) },
                onDismiss = { onAction(UpdatesAction.SetQueueSheetVisible(false)) },
            )
        }
    }
}

@Composable
private fun UpdateTimelineCard(
    entry: UpdateTimelineRecord,
    onRead: () -> Unit,
    onOpenDetail: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDeleteCache: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (entry.isRead) 0.6f else 1f)
            .clickable(onClick = onRead),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(52.dp)
                    .aspectRatio(0.72f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MiuixTheme.colorScheme.surfaceVariant)
                    .clickable(onClick = onOpenDetail),
                contentAlignment = Alignment.Center,
            ) {
                val coverModel: Any? = entry.mediaCoverRequest
                    ?: entry.mediaCoverUri?.let {
                        if (entry.sourceId == "local") LocalComicPageSource.FilePage(it) else ImageRequest(url = it)
                    }
                if (coverModel != null) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = entry.mediaTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(text = entry.mediaTitle.take(2), style = MiuixTheme.textStyles.body2)
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = entry.mediaTitle,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        entry.chapterGroup?.let { append("[$it] ") }
                        append(entry.chapterTitle)
                    },
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(4.dp))
            when (entry.downloadStatus) {
                null -> TextButton(text = "缓存", onClick = onDownload)
                DownloadStatus.QUEUED -> TextButton(text = "排队", onClick = onCancel)
                DownloadStatus.DOWNLOADING -> TextButton(
                    text = "${entry.downloadedPages}/${entry.totalDownloadPages.coerceAtLeast(1)}",
                    onClick = onCancel,
                )
                DownloadStatus.PAUSED -> TextButton(text = "暂停", onClick = onCancel)
                DownloadStatus.COMPLETED -> TextButton(text = "已缓存", onClick = onDeleteCache)
                DownloadStatus.FAILED -> TextButton(text = "重试", onClick = onDownload)
            }
        }
    }
}

@Composable
private fun DownloadQueueModal(
    downloads: List<ChapterDownloadRecord>,
    isPaused: Boolean,
    onTogglePause: () -> Unit,
    onCancelOrDelete: (chapterId: String) -> Unit,
    onRetry: (mediaId: String, chapterId: String) -> Unit,
    onSignIn: ((ChapterDownloadRecord) -> Unit)?,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                color = MiuixTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(max = 520.dp)
                    .heightIn(max = 600.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {},
            ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = "离线下载队列 (${downloads.size})", style = MiuixTheme.textStyles.title4)
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = AppIcons.Close, contentDescription = "关闭")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        text = if (isPaused) "恢复队列" else "暂停队列",
                        onClick = onTogglePause,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = "清空全部缓存",
                        enabled = downloads.isNotEmpty(),
                        onClick = onClearAll,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (downloads.isEmpty()) {
                    Text(
                        text = "当前下载队列为空。",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(downloads, key = { it.chapterId }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.mediaTitle} · ${item.chapterTitle}",
                                        style = MiuixTheme.textStyles.body2,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val statusText = when (item.status) {
                                        DownloadStatus.QUEUED -> "等待下载..."
                                        DownloadStatus.DOWNLOADING -> {
                                            val unit = if (item.mediaType == MediaType.NOVEL) "项" else "页"
                                            "下载中 ${item.downloadedPages}/${item.totalPages.coerceAtLeast(1)} $unit"
                                        }
                                        DownloadStatus.PAUSED -> "已暂停"
                                        DownloadStatus.COMPLETED -> "已完成 · ${formatBytes(item.sizeBytes)}"
                                        DownloadStatus.FAILED -> (item.failure ?: SourceFailure.UNEXPECTED).message()
                                    }
                                    Text(
                                        text = statusText,
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = if (item.status == DownloadStatus.FAILED) {
                                            Color(0xFFD94A4A)
                                        } else {
                                            MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        },
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (item.status == DownloadStatus.FAILED) {
                                        val signIn = onSignIn.takeIf { item.failure == SourceFailure.SIGN_IN_REQUIRED }
                                        TextButton(
                                            text = if (signIn != null) "重新登录" else "重试",
                                            onClick = {
                                                if (signIn != null) signIn(item) else onRetry(item.mediaId, item.chapterId)
                                            },
                                        )
                                    }
                                    TextButton(
                                        text = if (item.status == DownloadStatus.COMPLETED) "删除" else "取消",
                                        onClick = { onCancelOrDelete(item.chapterId) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun UpdateChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) {
        MiuixTheme.colorScheme.primary
    } else {
        MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    }
    val fg = if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            color = fg,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

internal fun formatBytes(bytes: Long): String = when {
    bytes < 1024L -> "${bytes} B"
    bytes < 1024L * 1024L -> "${(bytes * 10L / 1024L) / 10.0} KB"
    else -> "${(bytes * 10L / (1024L * 1024L)) / 10.0} MB"
}
