package com.miori.shared.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.CategoryRecord
import com.miori.core.database.repository.CoverGridDensity
import com.miori.core.database.repository.LibraryCardStyle
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.LibraryMediaTypeFilter
import com.miori.core.database.repository.LibrarySortBy
import com.miori.core.model.MediaStatus
import com.miori.core.ui.components.AppBottomSheet
import com.miori.core.ui.components.AppDialogActionRow
import com.miori.core.ui.components.AppFilterChip
import com.miori.core.ui.components.AppModalDialog
import com.miori.core.ui.components.AppToggleRow
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.localizedLabel
import com.miori.shared.resources.Res
import com.miori.shared.resources.library_add_category
import com.miori.shared.resources.library_add_category_summary
import com.miori.shared.resources.library_all
import com.miori.shared.resources.library_badge_author
import com.miori.shared.resources.library_badge_cached
import com.miori.shared.resources.library_badge_progress
import com.miori.shared.resources.library_badge_source
import com.miori.shared.resources.library_badge_type
import com.miori.shared.resources.library_badge_unread
import com.miori.shared.resources.library_badges_group
import com.miori.shared.resources.library_cached_only
import com.miori.shared.resources.library_cancel
import com.miori.shared.resources.library_category_name
import com.miori.shared.resources.library_delete_category
import com.miori.shared.resources.library_display_style
import com.miori.shared.resources.library_done
import com.miori.shared.resources.library_filter
import com.miori.shared.resources.library_filter_title
import com.miori.shared.resources.library_grid_compact
import com.miori.shared.resources.library_grid_density
import com.miori.shared.resources.library_grid_standard
import com.miori.shared.resources.library_import_comic
import com.miori.shared.resources.library_import_comic_summary
import com.miori.shared.resources.library_import_confirm
import com.miori.shared.resources.library_import_manual
import com.miori.shared.resources.library_import_manual_summary
import com.miori.shared.resources.library_import_novel
import com.miori.shared.resources.library_import_novel_summary
import com.miori.shared.resources.library_import_title
import com.miori.shared.resources.library_manage_categories
import com.miori.shared.resources.library_manage_multiple
import com.miori.shared.resources.library_mark_work_read
import com.miori.shared.resources.library_mark_work_unread
import com.miori.shared.resources.library_media_type
import com.miori.shared.resources.library_new_and_add_category
import com.miori.shared.resources.library_new_category
import com.miori.shared.resources.library_new_category_name
import com.miori.shared.resources.library_no_categories
import com.miori.shared.resources.library_no_categories_short
import com.miori.shared.resources.library_open_detail
import com.miori.shared.resources.library_path_example
import com.miori.shared.resources.library_path_summary
import com.miori.shared.resources.library_rename_category
import com.miori.shared.resources.library_reset
import com.miori.shared.resources.library_save_category
import com.miori.shared.resources.library_selection_cache
import com.miori.shared.resources.library_selection_category
import com.miori.shared.resources.library_selection_mark_read
import com.miori.shared.resources.library_selection_remove
import com.miori.shared.resources.library_serialization_status
import com.miori.shared.resources.library_sort_ascending
import com.miori.shared.resources.library_sort_descending
import com.miori.shared.resources.library_sort_order
import com.miori.shared.resources.library_source_filter
import com.miori.shared.resources.library_source_local
import com.miori.shared.resources.library_sources_all
import com.miori.shared.resources.library_status_completed
import com.miori.shared.resources.library_status_ongoing
import com.miori.shared.resources.library_unread_only
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.FloatingToolbar
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun LibraryImportSheet(
    show: Boolean,
    onImportComicFolder: () -> Unit,
    onImportNovel: () -> Unit,
    onOpenManualPath: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(
        show = show,
        title = stringResource(Res.string.library_import_title),
        onDismissRequest = onDismiss,
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column {
                ArrowPreference(
                    title = stringResource(Res.string.library_import_comic),
                    summary = stringResource(Res.string.library_import_comic_summary),
                    onClick = onImportComicFolder,
                )
                ArrowPreference(
                    title = stringResource(Res.string.library_import_novel),
                    summary = stringResource(Res.string.library_import_novel_summary),
                    onClick = onImportNovel,
                )
                ArrowPreference(
                    title = stringResource(Res.string.library_import_manual),
                    summary = stringResource(Res.string.library_import_manual_summary),
                    onClick = onOpenManualPath,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryFilterSheet(
    state: LibraryUiState,
    onAction: (LibraryAction) -> Unit,
    onDismiss: () -> Unit,
    show: Boolean = true,
) {
    AppBottomSheet(
        show = show,
        title = stringResource(Res.string.library_filter_title),
        endAction = {
            if (state.activeFilterCount > 0) {
                TextButton(
                    text = stringResource(Res.string.library_reset),
                    onClick = { onAction(LibraryAction.ResetLibraryFilters) },
                )
            }
        },
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.tight),
        ) {
            SmallTitle(text = stringResource(Res.string.library_filter))
            AppToggleRow(
                label = stringResource(Res.string.library_unread_only),
                checked = state.unreadOnly,
                onCheckedChange = { onAction(LibraryAction.SetUnreadOnly(it)) },
            )
            AppToggleRow(
                label = stringResource(Res.string.library_cached_only),
                checked = state.downloadedOnly,
                onCheckedChange = { onAction(LibraryAction.SetDownloadedOnly(it)) },
            )

            Text(
                text = stringResource(Res.string.library_media_type),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
            ) {
                LibraryMediaTypeFilter.entries.forEach { mt ->
                    AppFilterChip(
                        label = mt.localizedLabel,
                        selected = state.mediaTypeFilter == mt,
                        onClick = { onAction(LibraryAction.SetMediaTypeFilter(mt)) },
                    )
                }
            }

            Text(
                text = stringResource(Res.string.library_serialization_status),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
            ) {
                AppFilterChip(
                    label = stringResource(Res.string.library_all),
                    selected = state.statusFilter == null,
                    onClick = { onAction(LibraryAction.SetStatusFilter(null)) },
                )
                listOf(
                    MediaStatus.ONGOING.name to stringResource(Res.string.library_status_ongoing),
                    MediaStatus.COMPLETED.name to stringResource(Res.string.library_status_completed),
                ).forEach { (key, label) ->
                    AppFilterChip(
                        label = label,
                        selected = state.statusFilter == key,
                        onClick = { onAction(LibraryAction.SetStatusFilter(key)) },
                    )
                }
            }

            if (state.availableSources.size > 1) {
                Text(
                    text = stringResource(Res.string.library_source_filter),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                ) {
                    AppFilterChip(
                        label = stringResource(Res.string.library_sources_all),
                        selected = state.sourceFilter == null,
                        onClick = { onAction(LibraryAction.SetSourceFilter(null)) },
                    )
                    state.availableSources.forEach { src ->
                        val displayLabel = state.sourceBadges[src]?.displayName
                            ?: if (src == "local") stringResource(Res.string.library_source_local) else src.substringAfterLast('.')
                        AppFilterChip(
                            label = displayLabel,
                            selected = state.sourceFilter == src,
                            onClick = { onAction(LibraryAction.SetSourceFilter(src)) },
                        )
                    }
                }
            }

            SmallTitle(text = stringResource(Res.string.library_sort_order))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
            ) {
                LibrarySortBy.entries.forEach { sort ->
                    val active = state.sortBy == sort
                    val sortLabel = sort.localizedLabel
                    val label = when {
                        !active -> sortLabel
                        state.sortAscending -> stringResource(Res.string.library_sort_ascending, sortLabel)
                        else -> stringResource(Res.string.library_sort_descending, sortLabel)
                    }
                    AppFilterChip(
                        label = label,
                        selected = active,
                        onClick = { onAction(LibraryAction.SelectSort(sort)) },
                    )
                }
            }

            SmallTitle(text = stringResource(Res.string.library_display_style))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
            ) {
                LibraryCardStyle.entries.forEach { style ->
                    AppFilterChip(
                        label = style.localizedLabel,
                        selected = state.cardStyle == style,
                        onClick = { onAction(LibraryAction.SetCardStyle(style)) },
                    )
                }
            }

            SmallTitle(text = stringResource(Res.string.library_grid_density))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
            ) {
                CoverGridDensity.entries.forEach { density ->
                    AppFilterChip(
                        label = when (density) {
                            CoverGridDensity.STANDARD -> stringResource(Res.string.library_grid_standard)
                            CoverGridDensity.COMPACT -> stringResource(Res.string.library_grid_compact)
                        },
                        selected = state.gridDensity == density,
                        onClick = { onAction(LibraryAction.SetGridDensity(density)) },
                    )
                }
            }

            SmallTitle(text = stringResource(Res.string.library_badges_group))
            AppToggleRow(
                label = stringResource(Res.string.library_badge_unread),
                checked = state.badgeFlags.showUnread,
                onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("unread", it)) },
            )
            AppToggleRow(
                label = stringResource(Res.string.library_badge_source),
                checked = state.badgeFlags.showSourceIcon,
                onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("sourceIcon", it)) },
            )
            AppToggleRow(
                label = stringResource(Res.string.library_badge_author),
                checked = state.badgeFlags.showAuthor,
                onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("author", it)) },
            )
            AppToggleRow(
                label = stringResource(Res.string.library_badge_progress),
                checked = state.badgeFlags.showReadProgress,
                onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("readProgress", it)) },
            )
            AppToggleRow(
                label = stringResource(Res.string.library_badge_cached),
                checked = state.badgeFlags.showCached,
                onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("cached", it)) },
            )
            AppToggleRow(
                label = stringResource(Res.string.library_badge_type),
                checked = state.badgeFlags.showMediaType,
                onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("mediaType", it)) },
            )

            Spacer(modifier = Modifier.height(AppSpacing.compact))
        }
    }
}

@Composable
internal fun LibraryManualPathDialog(
    show: Boolean,
    pathInput: String,
    onChanged: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppModalDialog(
        show = show,
        title = stringResource(Res.string.library_import_manual),
        summary = stringResource(Res.string.library_path_summary),
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.m)) {
            TextField(
                value = pathInput,
                onValueChange = onChanged,
                label = stringResource(Res.string.library_path_example),
                modifier = Modifier.fillMaxWidth(),
            )
            AppDialogActionRow(
                cancelText = stringResource(Res.string.library_cancel),
                confirmText = stringResource(Res.string.library_import_confirm),
                onCancel = onDismiss,
                onConfirm = onConfirm,
                confirmEnabled = pathInput.isNotBlank(),
            )
        }
    }
}

@Composable
internal fun LibraryBatchCategoryDialog(
    show: Boolean,
    categories: List<CategoryRecord>,
    selectedCount: Int,
    onAssignCategory: (String) -> Unit,
    onCreateAndAssign: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var quickName by remember { mutableStateOf("") }
    AppModalDialog(
        show = show,
        title = stringResource(Res.string.library_add_category),
        summary = stringResource(Res.string.library_add_category_summary, selectedCount),
        onDismissRequest = onDismiss,
        onDismissFinished = { quickName = "" },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.m)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = quickName,
                    onValueChange = { quickName = it },
                    label = stringResource(Res.string.library_new_and_add_category),
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = stringResource(Res.string.library_new_category),
                    enabled = quickName.isNotBlank(),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    onClick = {
                        onCreateAndAssign(quickName)
                        quickName = ""
                    },
                )
            }

            if (categories.isEmpty()) {
                Text(
                    text = stringResource(Res.string.library_no_categories_short),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            } else {
                Column(
                    modifier = Modifier
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            categories.forEach { cat ->
                                ArrowPreference(
                                    title = cat.name,
                                    onClick = { onAssignCategory(cat.id) },
                                )
                            }
                        }
                    }
                }
            }

            TextButton(
                text = stringResource(Res.string.library_cancel),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun LibraryContextMenuDialog(
    media: LibraryMediaRecord?,
    onOpenDetail: (LibraryMediaRecord) -> Unit,
    onMarkAllRead: (LibraryMediaRecord) -> Unit,
    onStartMultiSelect: (LibraryMediaRecord) -> Unit,
    onDismiss: () -> Unit,
) {
    val activeMedia = media
    AppModalDialog(
        show = activeMedia != null,
        title = activeMedia?.title.orEmpty(),
        onDismissRequest = onDismiss,
    ) {
        if (activeMedia != null) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.s)) {
                TextButton(
                    text = stringResource(Res.string.library_open_detail),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    onClick = { onOpenDetail(activeMedia) },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    text = if (activeMedia.unreadChapters > 0L) stringResource(Res.string.library_mark_work_read) else stringResource(Res.string.library_mark_work_unread),
                    onClick = { onMarkAllRead(activeMedia) },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    text = stringResource(Res.string.library_manage_multiple),
                    onClick = { onStartMultiSelect(activeMedia) },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    text = stringResource(Res.string.library_cancel),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
internal fun LibraryCategoryManagerDialog(
    show: Boolean,
    categories: List<CategoryRecord>,
    onCreate: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingDraft by remember { mutableStateOf("") }

    AppModalDialog(
        show = show,
        title = stringResource(Res.string.library_manage_categories),
        onDismissRequest = onDismiss,
        onDismissFinished = {
            newName = ""
            editingId = null
            editingDraft = ""
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.m)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = stringResource(Res.string.library_new_category_name),
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = stringResource(Res.string.library_new_category),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    enabled = newName.isNotBlank(),
                    onClick = {
                        val trimmed = newName.trim()
                        if (trimmed.isNotEmpty()) {
                            onCreate(trimmed)
                            newName = ""
                        }
                    },
                )
            }

            if (categories.isEmpty()) {
                Text(
                    text = stringResource(Res.string.library_no_categories),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            } else {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                ) {
                    categories.forEach { cat ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(AppSpacing.m),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                            ) {
                                if (editingId == cat.id) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        TextField(
                                            value = editingDraft,
                                            onValueChange = { editingDraft = it },
                                            label = stringResource(Res.string.library_category_name),
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(
                                            text = stringResource(Res.string.library_save_category),
                                            colors = ButtonDefaults.textButtonColorsPrimary(),
                                            onClick = {
                                                val trimmed = editingDraft.trim()
                                                if (trimmed.isNotEmpty()) {
                                                    onRename(cat.id, trimmed)
                                                }
                                                editingId = null
                                            },
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = cat.name,
                                            style = MiuixTheme.textStyles.body1,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact)) {
                                            TextButton(
                                                text = stringResource(Res.string.library_rename_category),
                                                onClick = {
                                                    editingId = cat.id
                                                    editingDraft = cat.name
                                                },
                                            )
                                            TextButton(
                                                text = stringResource(Res.string.library_delete_category),
                                                onClick = { onDelete(cat.id) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            TextButton(
                text = stringResource(Res.string.library_done),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun LibraryMultiSelectToolbar(
    hasSelection: Boolean,
    hasRemoteSelection: Boolean,
    onAssignCategory: () -> Unit,
    onMarkRead: () -> Unit,
    onDownloadUnread: () -> Unit,
    onRemove: () -> Unit,
) {
    FloatingToolbar(
        modifier = Modifier.padding(horizontal = AppSpacing.m),
        outSidePadding = PaddingValues(AppSpacing.none),
        showDivider = false,
    ) {
        val buttonPadding = PaddingValues(horizontal = AppSpacing.compact, vertical = AppSpacing.tight)
        val textStyle = MiuixTheme.textStyles.body2
        Row(
            modifier = Modifier
                .widthIn(max = AppContentWidth.bulkActionMenu)
                .fillMaxWidth()
                .padding(AppSpacing.s),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact),
        ) {
            TextButton(
                text = stringResource(Res.string.library_selection_category),
                enabled = hasSelection,
                onClick = onAssignCategory,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.weight(1f),
                insideMargin = buttonPadding,
                textStyle = textStyle,
            )
            TextButton(
                text = stringResource(Res.string.library_selection_mark_read),
                enabled = hasSelection,
                onClick = onMarkRead,
                modifier = Modifier.weight(1f),
                insideMargin = buttonPadding,
                textStyle = textStyle,
            )
            if (hasRemoteSelection) {
                TextButton(
                    text = stringResource(Res.string.library_selection_cache),
                    enabled = hasSelection,
                    onClick = onDownloadUnread,
                    modifier = Modifier.weight(1f),
                    insideMargin = buttonPadding,
                    textStyle = textStyle,
                )
            }
            TextButton(
                text = stringResource(Res.string.library_selection_remove),
                enabled = hasSelection,
                onClick = onRemove,
                modifier = Modifier.weight(1f),
                insideMargin = buttonPadding,
                textStyle = textStyle,
            )
        }
    }
}
