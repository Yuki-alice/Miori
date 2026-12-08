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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.miori.core.database.repository.ChapterDownloadRecord
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.UpdateTimelineRecord
import com.miori.core.model.ImageRequest
import com.miori.core.model.MediaType
import com.miori.core.model.SourceFailure
import com.miori.core.ui.components.AppBottomSheet
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppFilterChip
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.components.message
import com.miori.core.ui.layout.ResponsiveGridMatrix
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSpacing
import com.miori.feature.comic.local.LocalComicPageSource
import com.miori.shared.resources.Res
import com.miori.shared.resources.detail_retry
import com.miori.shared.resources.detail_sign_in_again
import com.miori.shared.resources.downloads_cancel
import com.miori.shared.resources.downloads_delete
import com.miori.shared.resources.downloads_item_unit
import com.miori.shared.resources.downloads_page_unit
import com.miori.shared.resources.downloads_queue_pause
import com.miori.shared.resources.library_all
import com.miori.shared.resources.storage_bytes
import com.miori.shared.resources.storage_kilobytes
import com.miori.shared.resources.storage_megabytes
import com.miori.shared.resources.updates_all_categories
import com.miori.shared.resources.updates_cached
import com.miori.shared.resources.updates_check_library
import com.miori.shared.resources.updates_checking
import com.miori.shared.resources.updates_checking_work
import com.miori.shared.resources.updates_clear_cache
import com.miori.shared.resources.updates_close_notice
import com.miori.shared.resources.updates_complete
import com.miori.shared.resources.updates_download
import com.miori.shared.resources.updates_download_sheet_title
import com.miori.shared.resources.updates_downloading
import com.miori.shared.resources.updates_earlier
import com.miori.shared.resources.updates_empty
import com.miori.shared.resources.updates_empty_summary
import com.miori.shared.resources.updates_filter_unread
import com.miori.shared.resources.updates_pause
import com.miori.shared.resources.updates_paused
import com.miori.shared.resources.updates_queue_button
import com.miori.shared.resources.updates_queue_button_count
import com.miori.shared.resources.updates_queue_empty
import com.miori.shared.resources.updates_queued
import com.miori.shared.resources.updates_resume_queue
import com.miori.shared.resources.updates_today
import com.miori.shared.resources.updates_waiting
import com.miori.shared.resources.updates_yesterday
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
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
    val olderLabel = stringResource(Res.string.updates_earlier)
    val todayLabel = stringResource(Res.string.updates_today)
    val yesterdayLabel = stringResource(Res.string.updates_yesterday)
    val grouped = remember(state.entries, olderLabel, todayLabel, yesterdayLabel) {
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
                olderLabel
            } else {
                val date = Instant.fromEpochMilliseconds(ts).toLocalDateTime(tz).date
                when (date) {
                    today -> todayLabel
                    yesterday -> yesterdayLabel
                    else -> date.toString()
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val listColumns = ResponsiveGridMatrix.rememberListColumns(maxWidth)

        LazyVerticalGrid(
            columns = GridCells.Fixed(listColumns),
            modifier = Modifier
                .widthIn(max = AppContentWidth.activityList)
                .fillMaxSize()
                .appVerticalScroll(scrollBehavior),
            overscrollEffect = null,
            contentPadding = PaddingValues(
                start = AppSpacing.l,
                end = AppSpacing.l,
                top = contentPadding.calculateTopPadding() + AppSpacing.tight,
                bottom = contentPadding.calculateBottomPadding() + AppSpacing.xxl,
            ),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.m),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.tight),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "updates-header") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(AppSpacing.inset),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.tight),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                text = if (state.progress.isRunning) {
                                    stringResource(Res.string.updates_checking, state.progress.completed, state.progress.total)
                                } else {
                                    stringResource(Res.string.updates_check_library)
                                },
                                enabled = !state.progress.isRunning,
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                onClick = { onAction(UpdatesAction.CheckUpdates()) },
                                modifier = Modifier.weight(1.3f),
                            )
                            TextButton(
                                text = if (state.activeDownloadCount > 0) {
                                    stringResource(Res.string.updates_queue_button_count, state.activeDownloadCount)
                                } else {
                                    stringResource(Res.string.updates_queue_button)
                                },
                                onClick = { onAction(UpdatesAction.SetQueueSheetVisible(true)) },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        if (state.progress.isRunning) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.tight),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                InfiniteProgressIndicator()
                                Text(
                                    text = stringResource(Res.string.updates_checking_work, state.progress.currentTitle.orEmpty(), state.progress.newChaptersCount),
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
                                    text = stringResource(Res.string.updates_close_notice),
                                    onClick = { onAction(UpdatesAction.DismissSummary) },
                                )
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(AppSpacing.s)) {
                            items(UpdateFilter.entries) { f ->
                                AppFilterChip(
                                    label = f.localizedLabel,
                                    selected = state.selectedFilter == f,
                                    onClick = { onAction(UpdatesAction.SelectFilter(f)) },
                                )
                            }
                        }

                        if (state.categories.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(AppSpacing.s)) {
                                item {
                                    AppFilterChip(
                                        label = stringResource(Res.string.updates_all_categories),
                                        selected = state.selectedCategoryId == null,
                                        onClick = { onAction(UpdatesAction.SelectCategory(null)) },
                                    )
                                }
                                items(state.categories, key = { it.id }) { cat ->
                                    AppFilterChip(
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
                        title = stringResource(Res.string.updates_empty),
                        description = stringResource(Res.string.updates_empty_summary),
                        icon = AppIcons.Update,
                    )
                }
            } else {
                grouped.forEach { (dateLabel, list) ->
                    item(span = { GridItemSpan(maxLineSpan) }, key = "header:$dateLabel") {
                        Text(
                            text = "$dateLabel (${list.size})",
                            style = MiuixTheme.textStyles.title4,
                            modifier = Modifier.padding(horizontal = AppSpacing.xs, vertical = AppSpacing.xxs),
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

        DownloadQueueModal(
            show = state.showQueueSheet,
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
            .clickable(role = Role.Button, onClick = onRead),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.m),
        ) {
            Box(
                modifier = Modifier
                    .width(52.dp)
                    .aspectRatio(0.72f)
                    .clip(RoundedCornerShape(AppRadius.thumbnail))
                    .background(MiuixTheme.colorScheme.surfaceVariant)
                    .clickable(role = Role.Button, onClick = onOpenDetail),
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
                verticalArrangement = Arrangement.spacedBy(AppSpacing.subtle),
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

            Spacer(modifier = Modifier.width(AppSpacing.xs))
            when (entry.downloadStatus) {
                null -> TextButton(text = stringResource(Res.string.updates_download), onClick = onDownload)
                DownloadStatus.QUEUED -> TextButton(text = stringResource(Res.string.updates_queued), onClick = onCancel)
                DownloadStatus.DOWNLOADING -> TextButton(
                    text = "${entry.downloadedPages}/${entry.totalDownloadPages.coerceAtLeast(1)}",
                    onClick = onCancel,
                )
                DownloadStatus.PAUSED -> TextButton(text = stringResource(Res.string.updates_pause), onClick = onCancel)
                DownloadStatus.COMPLETED -> TextButton(text = stringResource(Res.string.updates_cached), onClick = onDeleteCache)
                DownloadStatus.FAILED -> TextButton(text = stringResource(Res.string.detail_retry), onClick = onDownload)
            }
        }
    }
}

@Composable
private fun DownloadQueueModal(
    show: Boolean,
    downloads: List<ChapterDownloadRecord>,
    isPaused: Boolean,
    onTogglePause: () -> Unit,
    onCancelOrDelete: (chapterId: String) -> Unit,
    onRetry: (mediaId: String, chapterId: String) -> Unit,
    onSignIn: ((ChapterDownloadRecord) -> Unit)?,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(
        show = show,
        title = stringResource(Res.string.updates_download_sheet_title, downloads.size),
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
            ) {
                TextButton(
                    text = if (isPaused) stringResource(Res.string.updates_resume_queue) else stringResource(Res.string.downloads_queue_pause),
                    onClick = onTogglePause,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = stringResource(Res.string.updates_clear_cache),
                    enabled = downloads.isNotEmpty(),
                    onClick = onClearAll,
                    modifier = Modifier.weight(1f),
                )
            }

            if (downloads.isEmpty()) {
                Text(
                    text = stringResource(Res.string.updates_queue_empty),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                ) {
                    items(downloads, key = { it.chapterId }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(AppRadius.chip))
                                .background(MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .padding(horizontal = AppSpacing.m, vertical = AppSpacing.tight),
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
                                    DownloadStatus.QUEUED -> stringResource(Res.string.updates_waiting)
                                    DownloadStatus.DOWNLOADING -> {
                                        val unit = if (item.mediaType == MediaType.NOVEL) stringResource(Res.string.downloads_item_unit) else stringResource(Res.string.downloads_page_unit)
                                        stringResource(Res.string.updates_downloading, item.downloadedPages, item.totalPages.coerceAtLeast(1), unit)
                                    }
                                    DownloadStatus.PAUSED -> stringResource(Res.string.updates_paused)
                                    DownloadStatus.COMPLETED -> stringResource(Res.string.updates_complete, formatBytes(item.sizeBytes))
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
                            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                                if (item.status == DownloadStatus.FAILED) {
                                    val signIn = onSignIn.takeIf { item.failure == SourceFailure.SIGN_IN_REQUIRED }
                                    TextButton(
                                        text = if (signIn != null) stringResource(Res.string.detail_sign_in_again) else stringResource(Res.string.detail_retry),
                                        onClick = {
                                            if (signIn != null) signIn(item) else onRetry(item.mediaId, item.chapterId)
                                        },
                                    )
                                }
                                TextButton(
                                    text = if (item.status == DownloadStatus.COMPLETED) stringResource(Res.string.downloads_delete) else stringResource(Res.string.downloads_cancel),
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

@Composable
internal fun formatBytes(bytes: Long): String = when {
    bytes < 1024L -> stringResource(Res.string.storage_bytes, bytes)
    bytes < 1024L * 1024L -> stringResource(Res.string.storage_kilobytes, (bytes * 10L / 1024L) / 10.0)
    else -> stringResource(Res.string.storage_megabytes, (bytes * 10L / (1024L * 1024L)) / 10.0)
}

private val UpdateFilter.localizedLabel: String
    @Composable get() = stringResource(
        when (this) {
            UpdateFilter.ALL -> Res.string.library_all
            UpdateFilter.UNREAD -> Res.string.updates_filter_unread
            UpdateFilter.DOWNLOADED -> Res.string.updates_cached
        },
    )
