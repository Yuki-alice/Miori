package com.miori.shared.detail.chapter

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.ChapterDownloadRecord
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.model.MediaType
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.AppStroke
import com.miori.shared.detail.ComicDetailAction
import com.miori.shared.resources.Res
import com.miori.shared.resources.chapter_actions_description
import com.miori.shared.resources.chapter_archive_pages
import com.miori.shared.resources.chapter_cached
import com.miori.shared.resources.chapter_cancel_download
import com.miori.shared.resources.chapter_delete_cache
import com.miori.shared.resources.chapter_download
import com.miori.shared.resources.chapter_download_failed
import com.miori.shared.resources.chapter_download_paused
import com.miori.shared.resources.chapter_download_queued
import com.miori.shared.resources.chapter_downloading
import com.miori.shared.resources.chapter_epub
import com.miori.shared.resources.chapter_export_cbz
import com.miori.shared.resources.chapter_local
import com.miori.shared.resources.chapter_mark_read
import com.miori.shared.resources.chapter_mark_unread
import com.miori.shared.resources.chapter_metadata_join
import com.miori.shared.resources.chapter_not_cached
import com.miori.shared.resources.chapter_pages
import com.miori.shared.resources.chapter_partially_read
import com.miori.shared.resources.chapter_read
import com.miori.shared.resources.chapter_read_to_page
import com.miori.shared.resources.chapter_remote
import com.miori.shared.resources.chapter_remote_novel
import com.miori.shared.resources.chapter_retry_download
import com.miori.shared.resources.chapter_selected
import com.miori.shared.resources.chapter_txt
import com.miori.shared.resources.detail_multiselect_chapters
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ChapterGridRow(
    chapters: List<ChapterRecord>,
    columns: Int,
    downloadsByChapterId: Map<String, ChapterDownloadRecord>,
    isMultiSelectActive: Boolean,
    selectedChapterIds: Set<String>,
    onClickChapter: (ChapterRecord) -> Unit,
    onLongClickChapter: (ChapterRecord) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = AppSpacing.s),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
    ) {
        for (slot in 0 until columns) {
            val chapter = chapters.getOrNull(slot)
            if (chapter == null) {
                Spacer(modifier = Modifier.weight(1f))
            } else {
                ChapterGridTile(
                    chapter = chapter,
                    download = downloadsByChapterId[chapter.id],
                    isMultiSelectActive = isMultiSelectActive,
                    selected = chapter.id in selectedChapterIds,
                    onClick = { onClickChapter(chapter) },
                    onLongClick = { onLongClickChapter(chapter) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChapterGridTile(
    chapter: ChapterRecord,
    download: ChapterDownloadRecord?,
    isMultiSelectActive: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(AppRadius.chip)
    val bgColor = when {
        selected -> MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)
        else -> MiuixTheme.colorScheme.surfaceContainer
    }
    val borderColor = when {
        selected -> MiuixTheme.colorScheme.primary
        else -> MiuixTheme.colorScheme.outline.copy(alpha = 0.18f)
    }
    val textColor = MiuixTheme.colorScheme.onSurface.copy(alpha = if (chapter.isRead && !selected) 0.52f else 1f)
    val status = download?.status

    Box(
        modifier = modifier
            .heightIn(min = AppSize.touchTarget)
            .clip(shape)
            .background(bgColor)
            .border(width = if (selected) 1.2.dp else AppStroke.subtle, color = borderColor, shape = shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = stringResource(Res.string.detail_multiselect_chapters),
            )
            .padding(horizontal = AppSpacing.tight, vertical = AppSpacing.tight),
    ) {
        Text(
            text = chapter.title,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Medium,
            color = textColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(end = if (status != null || isMultiSelectActive) AppSpacing.inset else AppSpacing.none),
        )
        when {
            isMultiSelectActive && selected -> {
                Icon(
                    imageVector = AppIcons.Ok,
                    contentDescription = stringResource(Res.string.chapter_selected),
                    tint = MiuixTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(AppSize.checkIcon),
                )
            }
            status == DownloadStatus.DOWNLOADING -> {
                val progress = download.totalPages.takeIf { it > 0 }?.let {
                    (download.downloadedPages.toFloat() / it).coerceIn(0f, 1f)
                }
                CircularProgressIndicator(
                    progress = progress,
                    size = AppSize.badgeIcon,
                    strokeWidth = 1.6.dp,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
            status == DownloadStatus.COMPLETED -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(AppSize.statusDot)
                        .clip(CircleShape)
                        .background(MiuixTheme.colorScheme.primary),
                )
            }
            status == DownloadStatus.FAILED -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(AppSize.statusDot)
                        .clip(CircleShape)
                        .background(MiuixTheme.colorScheme.error),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChapterListItem(
    mediaType: MediaType,
    chapter: ChapterRecord,
    download: ChapterDownloadRecord?,
    isRemote: Boolean,
    isMultiSelectActive: Boolean,
    selected: Boolean,
    firstInGroup: Boolean,
    lastInGroup: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onAction: (ComicDetailAction) -> Unit,
) {
    val shape = when {
        firstInGroup && lastInGroup -> RoundedCornerShape(AppRadius.row)
        firstInGroup -> RoundedCornerShape(topStart = AppRadius.row, topEnd = AppRadius.row)
        lastInGroup -> RoundedCornerShape(bottomStart = AppRadius.row, bottomEnd = AppRadius.row)
        else -> RoundedCornerShape(AppRadius.square)
    }
    val textColor = MiuixTheme.colorScheme.onSurface.copy(alpha = if (chapter.isRead && !selected) 0.56f else 1f)

    Card(modifier = Modifier.fillMaxWidth().clip(shape), cornerRadius = AppRadius.square, insideMargin = PaddingValues(AppSpacing.none)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AppSize.chapterRow)
                .background(if (selected) MiuixTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick, onLongClickLabel = stringResource(Res.string.detail_multiselect_chapters))
                .padding(start = AppSpacing.l, end = AppSpacing.s, top = AppSpacing.s, bottom = AppSpacing.s),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isMultiSelectActive) {
                Checkbox(
                    state = if (selected) ToggleableState.On else ToggleableState.Off,
                    onClick = onClick,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.subtle),
            ) {
                Text(
                    text = chapter.title,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.Medium,
                    color = textColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = chapterMetadata(chapter, mediaType, download?.status == DownloadStatus.COMPLETED),
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            if (!isMultiSelectActive) {
                ChapterActionMenu(mediaType, chapter, download, isRemote, onAction)
            }
        }
        if (!lastInGroup) HorizontalDivider(modifier = Modifier.padding(horizontal = AppSpacing.l))
    }
}

@Composable
private fun chapterMetadata(chapter: ChapterRecord, mediaType: MediaType, cached: Boolean): String {
    val mediaSummary = when (chapter.storageType) {
        ChapterStorageType.EPUB -> stringResource(Res.string.chapter_epub)
        ChapterStorageType.TXT -> stringResource(Res.string.chapter_txt)
        ChapterStorageType.ZIP_ARCHIVE -> stringResource(Res.string.chapter_archive_pages, chapter.pageCount)
        ChapterStorageType.DIRECTORY -> stringResource(Res.string.chapter_pages, chapter.pageCount)
        ChapterStorageType.REMOTE -> {
            val remoteSummary = when {
                mediaType == MediaType.NOVEL -> stringResource(Res.string.chapter_remote_novel)
                chapter.pageCount > 0 -> stringResource(Res.string.chapter_pages, chapter.pageCount)
                else -> stringResource(Res.string.chapter_remote)
            }
            val cacheStatus = stringResource(if (cached) Res.string.chapter_cached else Res.string.chapter_not_cached)
            stringResource(Res.string.chapter_metadata_join, remoteSummary, cacheStatus)
        }
    }
    val readingStatus = when {
        chapter.isRead -> stringResource(Res.string.chapter_read)
        chapter.lastPageRead <= 0 -> return mediaSummary
        mediaType == MediaType.COMIC -> stringResource(Res.string.chapter_read_to_page, chapter.lastPageRead + 1)
        else -> stringResource(Res.string.chapter_partially_read)
    }
    return stringResource(Res.string.chapter_metadata_join, mediaSummary, readingStatus)
}

@Composable
private fun ChapterActionMenu(
    mediaType: MediaType,
    chapter: ChapterRecord,
    download: ChapterDownloadRecord?,
    isRemote: Boolean,
    onAction: (ComicDetailAction) -> Unit,
) {
    var showMenu by remember(chapter.id) { mutableStateOf(false) }
    val status = download?.status
    val icon = when (status) {
        DownloadStatus.QUEUED -> AppIcons.Waiting
        DownloadStatus.PAUSED -> AppIcons.Pause
        DownloadStatus.COMPLETED -> AppIcons.Ok
        DownloadStatus.FAILED -> AppIcons.Refresh
        else -> if (isRemote) AppIcons.Download else AppIcons.More
    }
    val description = when (status) {
        DownloadStatus.QUEUED -> stringResource(Res.string.chapter_download_queued)
        DownloadStatus.DOWNLOADING -> stringResource(Res.string.chapter_downloading)
        DownloadStatus.PAUSED -> stringResource(Res.string.chapter_download_paused)
        DownloadStatus.COMPLETED -> stringResource(Res.string.chapter_cached)
        DownloadStatus.FAILED -> stringResource(Res.string.chapter_download_failed)
        null -> if (isRemote) stringResource(Res.string.chapter_not_cached) else stringResource(Res.string.chapter_local)
    }

    val actionDescription = stringResource(Res.string.chapter_actions_description, description)
    Box {
        IconButton(
            onClick = { showMenu = true },
            modifier = Modifier.size(AppSize.touchTarget).semantics { contentDescription = actionDescription },
        ) {
            Box(
                modifier = Modifier.size(AppSize.progressButton).clip(CircleShape).background(MiuixTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (status == DownloadStatus.DOWNLOADING) {
                    val progress = download.totalPages.takeIf { it > 0 }?.let {
                        (download.downloadedPages.toFloat() / it).coerceIn(0f, 1f)
                    }
                    CircularProgressIndicator(progress = progress, size = AppSize.railIcon, strokeWidth = AppStroke.selected)
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(AppSize.smallIcon),
                        tint = when (status) {
                            DownloadStatus.COMPLETED -> MiuixTheme.colorScheme.primary
                            DownloadStatus.FAILED -> MiuixTheme.colorScheme.error
                            else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                        },
                    )
                }
            }
        }
        OverlayListPopup(
            show = showMenu,
            alignment = PopupPositionProvider.Align.End,
            onDismissRequest = { showMenu = false },
        ) {
            fun dispatch(action: ComicDetailAction) {
                showMenu = false
                onAction(action)
            }
            if (isRemote) {
                when (status) {
                    DownloadStatus.COMPLETED -> {
                        if (mediaType == MediaType.COMIC) {
                            ArrowPreference(title = stringResource(Res.string.chapter_export_cbz), onClick = { dispatch(ComicDetailAction.ExportChapterCbz(chapter)) })
                        }
                        ArrowPreference(title = stringResource(Res.string.chapter_delete_cache), onClick = { dispatch(ComicDetailAction.DeleteChapterDownload(chapter.id)) })
                    }
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED, DownloadStatus.PAUSED ->
                        ArrowPreference(title = stringResource(Res.string.chapter_cancel_download), onClick = { dispatch(ComicDetailAction.CancelChapterDownload(chapter.id)) })
                    DownloadStatus.FAILED, null ->
                        ArrowPreference(
                            title = if (status == DownloadStatus.FAILED) stringResource(Res.string.chapter_retry_download) else stringResource(Res.string.chapter_download),
                            onClick = { dispatch(ComicDetailAction.DownloadChapter(chapter.id)) },
                        )
                }
            }
            ArrowPreference(
                title = if (chapter.isRead) stringResource(Res.string.chapter_mark_unread) else stringResource(Res.string.chapter_mark_read),
                onClick = { dispatch(ComicDetailAction.ToggleChapterRead(chapter)) },
            )
        }
    }
}
