package com.miori.shared.detail.chapter

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.effect.tabrow.AdaptiveTabRow
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.shared.detail.ChapterViewMode
import com.miori.shared.detail.ComicDetailAction
import com.miori.shared.detail.ComicDetailUiState
import com.miori.shared.detail.DEFAULT_CHAPTER_GROUP
import com.miori.shared.detail.detailSectionItem
import com.miori.shared.resources.Res
import com.miori.shared.resources.detail_chapter_count
import com.miori.shared.resources.detail_chapters_show_grid
import com.miori.shared.resources.detail_chapters_show_list
import com.miori.shared.resources.detail_main_chapter_group
import com.miori.shared.resources.detail_no_chapters
import com.miori.shared.resources.detail_no_chapters_local
import com.miori.shared.resources.detail_no_chapters_remote
import com.miori.shared.resources.detail_selection_cache
import com.miori.shared.resources.detail_selection_previous_read
import com.miori.shared.resources.detail_selection_read
import com.miori.shared.resources.detail_selection_unread
import com.miori.shared.resources.detail_sort_ascending
import com.miori.shared.resources.detail_sort_descending
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.FloatingToolbar
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun LazyListScope.chaptersItems(
    media: LibraryMediaRecord,
    state: ComicDetailUiState,
    isRemote: Boolean,
    gridColumns: Int,
    horizontalPadding: Boolean = false,
    onAction: (ComicDetailAction) -> Unit,
    onReadChapter: (mediaId: String, chapterId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.groups.size > 1) {
        detailSectionItem(horizontalPadding = horizontalPadding, modifier = modifier) {
            val selectedIdx = state.groups.indexOf(state.selectedGroup).coerceAtLeast(0)
            AdaptiveTabRow(
                tabs = state.groups.map { group ->
                    if (group == DEFAULT_CHAPTER_GROUP) stringResource(Res.string.detail_main_chapter_group) else group
                },
                selectedTabIndex = selectedIdx,
                onTabSelected = { idx -> onAction(ComicDetailAction.SelectGroup(state.groups[idx])) },
                contentPadding = AppSpacing.none,
            )
        }
    }

    item(key = "chapter-group-header") {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .then(if (horizontalPadding) Modifier.padding(horizontal = AppSpacing.l) else Modifier),
        ) {
            ChapterGroupHeader(
                count = state.visibleChapters.size,
                sortDescending = state.sortDescending,
                viewMode = state.chapterViewMode,
                onToggleSort = { onAction(ComicDetailAction.ToggleSortOrder) },
                onToggleViewMode = { onAction(ComicDetailAction.ToggleChapterViewMode) },
            )
        }
    }

    if (state.visibleChapters.isEmpty()) {
        detailSectionItem(horizontalPadding = horizontalPadding, modifier = modifier) {
            AppEmptyState(
                title = stringResource(Res.string.detail_no_chapters),
                description = if (isRemote) stringResource(Res.string.detail_no_chapters_remote) else stringResource(Res.string.detail_no_chapters_local),
                icon = AppIcons.Book,
            )
        }
    } else if (state.chapterViewMode == ChapterViewMode.GRID) {
        val rows = state.visibleChapters.chunked(gridColumns.coerceAtLeast(1))
        itemsIndexed(
            items = rows,
            key = { rowIdx, row -> "chapter-grid:$rowIdx:${row.firstOrNull()?.id.orEmpty()}" },
        ) { _, rowChapters ->
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .then(if (horizontalPadding) Modifier.padding(horizontal = AppSpacing.l) else Modifier),
            ) {
                ChapterGridRow(
                    chapters = rowChapters,
                    columns = gridColumns,
                    downloadsByChapterId = state.downloadsByChapterId,
                    isMultiSelectActive = state.isMultiSelectActive,
                    selectedChapterIds = state.selectedChapterIds,
                    onClickChapter = { chapter ->
                        if (state.isMultiSelectActive) {
                            onAction(ComicDetailAction.ToggleChapterSelection(chapter.id))
                        } else {
                            onReadChapter(media.id, chapter.id)
                        }
                    },
                    onLongClickChapter = { chapter ->
                        onAction(ComicDetailAction.ToggleChapterSelection(chapter.id))
                    },
                )
            }
        }
    } else {
        itemsIndexed(state.visibleChapters, key = { _, chapter -> "chapter:${chapter.id}" }) { index, chapter ->
            val download = state.downloadsByChapterId[chapter.id]
            val selected = chapter.id in state.selectedChapterIds
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .then(if (horizontalPadding) Modifier.padding(horizontal = AppSpacing.l) else Modifier),
            ) {
                ChapterListItem(
                    mediaType = media.mediaType,
                    chapter = chapter,
                    download = download,
                    isRemote = isRemote,
                    isMultiSelectActive = state.isMultiSelectActive,
                    selected = selected,
                    firstInGroup = index == 0,
                    lastInGroup = index == state.visibleChapters.lastIndex,
                    onClick = {
                        if (state.isMultiSelectActive) {
                            onAction(ComicDetailAction.ToggleChapterSelection(chapter.id))
                        } else {
                            onReadChapter(media.id, chapter.id)
                        }
                    },
                    onLongClick = { onAction(ComicDetailAction.ToggleChapterSelection(chapter.id)) },
                    onAction = onAction,
                )
            }
        }
    }
}

@Composable
internal fun ChapterGroupHeader(
    count: Int,
    sortDescending: Boolean,
    viewMode: ChapterViewMode,
    onToggleSort: () -> Unit,
    onToggleViewMode: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.xs, vertical = AppSpacing.compact),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.detail_chapter_count, count),
            style = MiuixTheme.textStyles.title4,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        if (count > 0) {
            Row(
                modifier = Modifier
                    .sizeIn(minWidth = AppSize.touchTarget, minHeight = AppSize.touchTarget)
                    .clip(RoundedCornerShape(AppRadius.thumbnail))
                    .clickable(role = Role.Button, onClick = onToggleSort)
                    .padding(horizontal = AppSpacing.s, vertical = AppSpacing.compact),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AppIcons.Sort,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(AppSize.inlineIcon),
                )
                Text(
                    text = if (sortDescending) stringResource(Res.string.detail_sort_descending) else stringResource(Res.string.detail_sort_ascending),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            IconButton(
                onClick = onToggleViewMode,
                modifier = Modifier.size(AppSize.touchTarget),
            ) {
                Icon(
                    imageVector = if (viewMode == ChapterViewMode.GRID) AppIcons.ListView else AppIcons.GridView,
                    contentDescription = if (viewMode == ChapterViewMode.GRID) stringResource(Res.string.detail_chapters_show_list) else stringResource(Res.string.detail_chapters_show_grid),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(AppSize.smallIcon),
                )
            }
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
        modifier = Modifier.padding(horizontal = AppSpacing.m),
        outSidePadding = PaddingValues(AppSpacing.none),
        showDivider = false,
    ) {
        val buttonPadding = PaddingValues(horizontal = AppSpacing.compact, vertical = AppSpacing.tight)
        val textStyle = MiuixTheme.textStyles.body2
        Row(
            modifier = Modifier.widthIn(max = AppContentWidth.chapterMenu).fillMaxWidth().padding(AppSpacing.s),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact),
        ) {
            TextButton(
                text = stringResource(Res.string.detail_selection_read),
                enabled = hasSelection,
                onClick = onMarkRead,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.weight(1f),
                insideMargin = buttonPadding,
                textStyle = textStyle,
            )
            TextButton(
                text = stringResource(Res.string.detail_selection_unread),
                enabled = hasSelection,
                onClick = onMarkUnread,
                modifier = Modifier.weight(1f),
                insideMargin = buttonPadding,
                textStyle = textStyle,
            )
            TextButton(
                text = stringResource(Res.string.detail_selection_previous_read),
                enabled = hasSelection,
                onClick = onMarkPreviousRead,
                modifier = Modifier.weight(1f),
                insideMargin = buttonPadding,
                textStyle = textStyle,
            )
            if (isRemote) {
                TextButton(
                    text = stringResource(Res.string.detail_selection_cache),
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
