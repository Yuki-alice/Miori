package com.miori.shared.detail

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.FloatingToolbar
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Play
import top.yukonga.miuix.kmp.icon.extended.Recent
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ChapterGroupHeader(count: Int, sortDescending: Boolean) {
    val shape = if (count == 0) RoundedCornerShape(16.dp) else RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    Card(modifier = Modifier.fillMaxWidth().clip(shape), cornerRadius = 0.dp, insideMargin = PaddingValues(0.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "章节列表 ($count)",
                style = MiuixTheme.textStyles.title4,
                modifier = Modifier.weight(1f),
            )
            if (count > 0) {
                Text(
                    text = if (sortDescending) "倒序" else "正序",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        if (count > 0) HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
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
    lastInGroup: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onAction: (ComicDetailAction) -> Unit,
) {
    val modifier = Modifier.fillMaxWidth().then(
        if (lastInGroup) Modifier.clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)) else Modifier,
    )
    val textColor = MiuixTheme.colorScheme.onSurface.copy(alpha = if (chapter.isRead && !selected) 0.64f else 1f)

    Card(modifier = modifier, cornerRadius = 0.dp, insideMargin = PaddingValues(0.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .background(if (selected) MiuixTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick, onLongClickLabel = "多选章节")
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                verticalArrangement = Arrangement.spacedBy(3.dp),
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
        if (!lastInGroup) HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
    }
}

private fun chapterMetadata(chapter: ChapterRecord, mediaType: MediaType, cached: Boolean): String = buildString {
    when (chapter.storageType) {
        ChapterStorageType.EPUB -> append("EPUB 章节")
        ChapterStorageType.TXT -> append("TXT 分章")
        ChapterStorageType.ZIP_ARCHIVE -> append("${chapter.pageCount} 页 · CBZ/ZIP")
        ChapterStorageType.DIRECTORY -> append("${chapter.pageCount} 页")
        ChapterStorageType.REMOTE -> {
            append(
                when {
                    mediaType == MediaType.NOVEL -> "小说章节"
                    chapter.pageCount > 0 -> "${chapter.pageCount} 页"
                    else -> "在线章节"
                },
            )
            append(if (cached) " · 已缓存" else " · 在线")
        }
    }
    if (chapter.isRead) {
        append(" · 已读")
    } else if (chapter.lastPageRead > 0) {
        append(if (mediaType == MediaType.COMIC) " · 读至第 ${chapter.lastPageRead + 1} 页" else " · 已阅读部分")
    }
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
        DownloadStatus.QUEUED -> MiuixIcons.Recent
        DownloadStatus.PAUSED -> MiuixIcons.Play
        DownloadStatus.COMPLETED -> MiuixIcons.Ok
        DownloadStatus.FAILED -> MiuixIcons.Refresh
        else -> if (isRemote) MiuixIcons.Download else MiuixIcons.More
    }
    val description = when (status) {
        DownloadStatus.QUEUED -> "等待下载"
        DownloadStatus.DOWNLOADING -> "正在下载"
        DownloadStatus.PAUSED -> "下载已暂停"
        DownloadStatus.COMPLETED -> "已缓存"
        DownloadStatus.FAILED -> "下载失败"
        null -> if (isRemote) "未缓存" else "本地章节"
    }

    Box {
        IconButton(
            onClick = { showMenu = true },
            modifier = Modifier.size(48.dp).semantics { contentDescription = "章节操作 · $description" },
        ) {
            Box(
                modifier = Modifier.size(34.dp).clip(CircleShape).background(MiuixTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (status == DownloadStatus.DOWNLOADING) {
                    val progress = download.totalPages.takeIf { it > 0 }?.let {
                        (download.downloadedPages.toFloat() / it).coerceIn(0f, 1f)
                    }
                    CircularProgressIndicator(progress = progress, size = 22.dp, strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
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
                            ArrowPreference(title = "导出 CBZ", onClick = { dispatch(ComicDetailAction.ExportChapterCbz(chapter)) })
                        }
                        ArrowPreference(title = "删除缓存", onClick = { dispatch(ComicDetailAction.DeleteChapterDownload(chapter.id)) })
                    }
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED, DownloadStatus.PAUSED ->
                        ArrowPreference(title = "取消下载", onClick = { dispatch(ComicDetailAction.CancelChapterDownload(chapter.id)) })
                    DownloadStatus.FAILED, null ->
                        ArrowPreference(
                            title = if (status == DownloadStatus.FAILED) "重试下载" else "缓存章节",
                            onClick = { dispatch(ComicDetailAction.DownloadChapter(chapter.id)) },
                        )
                }
            }
            ArrowPreference(
                title = if (chapter.isRead) "标为未读" else "标为已读",
                onClick = { dispatch(ComicDetailAction.ToggleChapterRead(chapter)) },
            )
        }
    }
}

@Composable
internal fun MultiSelectActionBar(
    isRemote: Boolean,
    hasSelection: Boolean,
    onMarkRead: () -> Unit,
    onMarkUnread: () -> Unit,
    onMarkPreviousRead: () -> Unit,
    onDownload: () -> Unit,
) {
    FloatingToolbar(
        modifier = Modifier.padding(horizontal = 12.dp),
        outSidePadding = PaddingValues(0.dp),
        showDivider = false,
    ) {
        val buttonPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
        val textStyle = MiuixTheme.textStyles.body2
        Row(
            modifier = Modifier.widthIn(max = 448.dp).fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TextButton(
                text = "标已读",
                enabled = hasSelection,
                onClick = onMarkRead,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.weight(1f),
                insideMargin = buttonPadding,
                textStyle = textStyle,
            )
            TextButton(
                text = "标未读",
                enabled = hasSelection,
                onClick = onMarkUnread,
                modifier = Modifier.weight(1f),
                insideMargin = buttonPadding,
                textStyle = textStyle,
            )
            TextButton(
                text = "此前已读",
                enabled = hasSelection,
                onClick = onMarkPreviousRead,
                modifier = Modifier.weight(1f),
                insideMargin = buttonPadding,
                textStyle = textStyle,
            )
            if (isRemote) {
                TextButton(
                    text = "缓存",
                    enabled = hasSelection,
                    onClick = onDownload,
                    modifier = Modifier.weight(1f),
                    insideMargin = buttonPadding,
                    textStyle = textStyle,
                )
            }
        }
    }
}
