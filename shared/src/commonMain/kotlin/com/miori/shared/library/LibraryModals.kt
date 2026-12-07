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
        title = "导入本地作品",
        onDismissRequest = onDismiss,
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column {
                ArrowPreference(
                    title = "导入本地漫画目录",
                    summary = "选择包含 CBZ/ZIP 压缩包或图片章节的文件夹",
                    onClick = onImportComicFolder,
                )
                ArrowPreference(
                    title = "导入本地小说",
                    summary = "导入 EPUB 或 TXT 格式小说",
                    onClick = onImportNovel,
                )
                ArrowPreference(
                    title = "手动输入路径",
                    summary = "输入本地文件夹或小说路径直接导入",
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
        title = "筛选、排序与展示",
        endAction = {
            if (state.activeFilterCount > 0) {
                TextButton(
                    text = "重置",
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SmallTitle(text = "筛选")
            AppToggleRow(
                label = "仅看未读",
                checked = state.unreadOnly,
                onCheckedChange = { onAction(LibraryAction.SetUnreadOnly(it)) },
            )
            AppToggleRow(
                label = "仅看已缓存/本地",
                checked = state.downloadedOnly,
                onCheckedChange = { onAction(LibraryAction.SetDownloadedOnly(it)) },
            )

            Text(
                text = "媒体类型",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LibraryMediaTypeFilter.entries.forEach { mt ->
                    AppFilterChip(
                        label = mt.label,
                        selected = state.mediaTypeFilter == mt,
                        onClick = { onAction(LibraryAction.SetMediaTypeFilter(mt)) },
                    )
                }
            }

            Text(
                text = "连载状态",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppFilterChip(
                    label = "全部",
                    selected = state.statusFilter == null,
                    onClick = { onAction(LibraryAction.SetStatusFilter(null)) },
                )
                listOf(
                    MediaStatus.ONGOING.name to "连载中",
                    MediaStatus.COMPLETED.name to "已完结",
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
                    text = "按图源筛选",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppFilterChip(
                        label = "全部图源",
                        selected = state.sourceFilter == null,
                        onClick = { onAction(LibraryAction.SetSourceFilter(null)) },
                    )
                    state.availableSources.forEach { src ->
                        val displayLabel = state.sourceBadges[src]?.displayName
                            ?: if (src == "local") "本地" else src.substringAfterLast('.')
                        AppFilterChip(
                            label = displayLabel,
                            selected = state.sourceFilter == src,
                            onClick = { onAction(LibraryAction.SetSourceFilter(src)) },
                        )
                    }
                }
            }

            SmallTitle(text = "排序 (再次点击切换升降序)")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LibrarySortBy.entries.forEach { sort ->
                    val active = state.sortBy == sort
                    val arrow = if (!active) "" else if (state.sortAscending) " ↑" else " ↓"
                    AppFilterChip(
                        label = sort.label + arrow,
                        selected = active,
                        onClick = { onAction(LibraryAction.SelectSort(sort)) },
                    )
                }
            }

            SmallTitle(text = "展示模式")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LibraryCardStyle.entries.forEach { style ->
                    AppFilterChip(
                        label = style.label,
                        selected = state.cardStyle == style,
                        onClick = { onAction(LibraryAction.SetCardStyle(style)) },
                    )
                }
            }

            SmallTitle(text = "附加信息显示")
            AppToggleRow(
                label = "左上角未读数",
                checked = state.badgeFlags.showUnread,
                onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("unread", it)) },
            )
            AppToggleRow(
                label = "右上角来源图标",
                checked = state.badgeFlags.showSourceIcon,
                onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("sourceIcon", it)) },
            )
            AppToggleRow(
                label = "封面下方显示作者",
                checked = state.badgeFlags.showAuthor,
                onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("author", it)) },
            )
            AppToggleRow(
                label = "封面底部阅读进度条",
                checked = state.badgeFlags.showReadProgress,
                onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("readProgress", it)) },
            )
            AppToggleRow(
                label = "已缓存章数角标",
                checked = state.badgeFlags.showCached,
                onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("cached", it)) },
            )
            AppToggleRow(
                label = "类型角标",
                checked = state.badgeFlags.showMediaType,
                onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("mediaType", it)) },
            )

            Spacer(modifier = Modifier.height(6.dp))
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
        title = "手动输入路径",
        summary = "输入本地漫画目录或 .epub / .txt 文件路径",
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextField(
                value = pathInput,
                onValueChange = onChanged,
                label = "例如 E:\\Comics 或 /sdcard/Books/demo.epub",
                modifier = Modifier.fillMaxWidth(),
            )
            AppDialogActionRow(
                cancelText = "取消",
                confirmText = "导入",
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
        title = "加入分类",
        summary = "将已选的 $selectedCount 部作品加入目标书架分组",
        onDismissRequest = onDismiss,
        onDismissFinished = { quickName = "" },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = quickName,
                    onValueChange = { quickName = it },
                    label = "新建并加入分类",
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "新建",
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
                    text = "暂无自定义分类，可在上方直接新建。",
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
                text = "取消",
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    text = "打开作品详情",
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    onClick = { onOpenDetail(activeMedia) },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    text = if (activeMedia.unreadChapters > 0L) "全部章节标为已读" else "全部章节重置为未读",
                    onClick = { onMarkAllRead(activeMedia) },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    text = "多选管理",
                    onClick = { onStartMultiSelect(activeMedia) },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    text = "取消",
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
        title = "书架分类管理",
        onDismissRequest = onDismiss,
        onDismissFinished = {
            newName = ""
            editingId = null
            editingDraft = ""
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = "输入新分类名称",
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "新建",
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
                    text = "暂无自定义分类，你可以在上方新建一个分组。",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            } else {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    categories.forEach { cat ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (editingId == cat.id) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        TextField(
                                            value = editingDraft,
                                            onValueChange = { editingDraft = it },
                                            label = "分类名称",
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(
                                            text = "保存",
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
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            TextButton(
                                                text = "重命名",
                                                onClick = {
                                                    editingId = cat.id
                                                    editingDraft = cat.name
                                                },
                                            )
                                            TextButton(
                                                text = "删除",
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
                text = "完成",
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
        modifier = Modifier.padding(horizontal = 12.dp),
        outSidePadding = PaddingValues(0.dp),
        showDivider = false,
    ) {
        val buttonPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
        val textStyle = MiuixTheme.textStyles.body2
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TextButton(
                text = "分类",
                enabled = hasSelection,
                onClick = onAssignCategory,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.weight(1f),
                insideMargin = buttonPadding,
                textStyle = textStyle,
            )
            TextButton(
                text = "标已读",
                enabled = hasSelection,
                onClick = onMarkRead,
                modifier = Modifier.weight(1f),
                insideMargin = buttonPadding,
                textStyle = textStyle,
            )
            if (hasRemoteSelection) {
                TextButton(
                    text = "缓存",
                    enabled = hasSelection,
                    onClick = onDownloadUnread,
                    modifier = Modifier.weight(1f),
                    insideMargin = buttonPadding,
                    textStyle = textStyle,
                )
            }
            TextButton(
                text = "移出",
                enabled = hasSelection,
                onClick = onRemove,
                modifier = Modifier.weight(1f),
                insideMargin = buttonPadding,
                textStyle = textStyle,
            )
        }
    }
}
