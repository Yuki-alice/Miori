package com.miori.shared.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.CategoryRecord
import com.miori.core.database.repository.LibraryCardStyle
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.LibraryMediaTypeFilter
import com.miori.core.database.repository.LibrarySortBy
import com.miori.core.model.MediaStatus
import com.miori.shared.ui.LibraryMediaCard
import com.miori.shared.ui.ResponsiveGridMatrix
import com.miori.shared.ui.WindowSizeTier
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberDirectoryPickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Filter
import top.yukonga.miuix.kmp.icon.extended.Hide
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    effects: Flow<LibraryEffect>,
    contentPadding: PaddingValues,
    onAction: (LibraryAction) -> Unit,
    onOpenComic: (String) -> Unit,
) {
    var bannerMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effects) {
        effects.collectLatest { eff ->
            when (eff) {
                is LibraryEffect.ShowMessage -> bannerMessage = eff.message
            }
        }
    }
    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            delay(2800)
            bannerMessage = null
        }
    }

    val directoryLauncher = rememberDirectoryPickerLauncher { directory ->
        if (directory != null) {
            onAction(LibraryAction.AddAndScanRoot(directory.path, directory.name))
        }
    }
    val novelFileLauncher = rememberFilePickerLauncher(
        type = FileKitType.File(extensions = listOf("epub", "txt")),
    ) { file ->
        if (file != null) {
            onAction(LibraryAction.ImportLocalNovel(file.path, file.name))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                SmallTopAppBar(
                    title = "Miori · 书架",
                    subtitle = if (state.totalLibraryCount > 0) "${state.items.size} / ${state.totalLibraryCount} 部" else "",
                    actions = {
                        IconButton(
                            onClick = { onAction(LibraryAction.SetSearchExpanded(!state.isSearchExpanded)) },
                        ) {
                            Icon(
                                imageVector = if (state.isSearchExpanded) MiuixIcons.Close else MiuixIcons.Search,
                                contentDescription = "搜索书架",
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { onAction(LibraryAction.SetFilterSheetVisible(!state.showFilterSheet)) },
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Filter,
                                    contentDescription = "筛选、排序与展示设置",
                                    tint = if (state.activeFilterCount > 0) {
                                        MiuixTheme.colorScheme.primary
                                    } else {
                                        MiuixTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                        IconButton(
                            onClick = { onAction(LibraryAction.SetOverflowMenuVisible(!state.showOverflowMenu)) },
                        ) {
                            Icon(imageVector = MiuixIcons.More, contentDescription = "书架更多操作")
                        }
                    },
                )
            },
        ) { innerTopPadding ->
            val effectiveBottomPadding = contentPadding.calculateBottomPadding()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerTopPadding.calculateTopPadding()),
            ) {
                if (state.isSearchExpanded) {
                    TextField(
                        value = state.searchQuery,
                        onValueChange = { onAction(LibraryAction.SearchQueryChanged(it)) },
                        label = "筛选书架标题或作者",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }

                if (state.isIncognito) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MiuixTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f))
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Hide,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "无痕阅读已开启：历史记录与阅读进度将不会保存",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                // Single lightweight Category Bar
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item {
                        CategoryFilterChip(
                            label = "全部 (${state.totalLibraryCount})",
                            selected = state.selectedCategoryFilter == CategoryFilter.All,
                            onClick = { onAction(LibraryAction.SelectCategoryFilter(CategoryFilter.All)) },
                        )
                    }
                    if (state.categories.isNotEmpty()) {
                        item {
                            CategoryFilterChip(
                                label = "未分类 (${state.uncategorizedCount})",
                                selected = state.selectedCategoryFilter == CategoryFilter.Uncategorized,
                                onClick = {
                                    onAction(LibraryAction.SelectCategoryFilter(CategoryFilter.Uncategorized))
                                },
                            )
                        }
                    }
                    items(state.categories, key = { it.id }) { cat ->
                        CategoryFilterChip(
                            label = "${cat.name} (${cat.mediaCount})",
                            selected = state.selectedCategoryFilter == CategoryFilter.ById(cat.id),
                            onClick = {
                                onAction(LibraryAction.SelectCategoryFilter(CategoryFilter.ById(cat.id)))
                            },
                        )
                    }
                    item {
                        CategoryFilterChip(
                            label = "+ 分类",
                            selected = false,
                            onClick = { onAction(LibraryAction.OpenCategoryManager) },
                        )
                    }
                }

                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val widthDp = maxWidth.value
                    val columns = remember(widthDp, state.cardStyle) {
                        ResponsiveGridMatrix.calculateColumns(
                            availableWidthDp = widthDp,
                            compactCards = state.cardStyle == LibraryCardStyle.OVERLAY_TITLE,
                        )
                    }

                    if (state.cardStyle == LibraryCardStyle.COMPACT_LIST && state.items.isNotEmpty()) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = effectiveBottomPadding + 20.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            statusBanners(state, bannerMessage)
                            items(state.items, key = { it.id }) { media ->
                                LibraryMediaCard(
                                    media = media,
                                    style = state.cardStyle,
                                    badgeFlags = state.badgeFlags,
                                    cachedChaptersCount = state.cachedCountsByMediaId[media.id] ?: 0,
                                    onClick = { onOpenComic(media.id) },
                                    onContextMenu = { onAction(LibraryAction.SetContextMenuMedia(media)) },
                                )
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = effectiveBottomPadding + 20.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            if (state.isScanning) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    ScanningBannerCard()
                                }
                            }
                            bannerMessage?.let { msg ->
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    MessageBannerCard(msg)
                                }
                            }
                            if (state.items.isEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    EmptyLibraryCard(
                                        totalCount = state.totalLibraryCount,
                                        hasActiveFilters = state.activeFilterCount > 0,
                                        onPickFolder = { directoryLauncher.launch() },
                                        onImportNovel = { novelFileLauncher.launch() },
                                        onResetFilters = { onAction(LibraryAction.ResetLibraryFilters) },
                                    )
                                }
                            } else {
                                items(state.items, key = { it.id }) { media ->
                                    LibraryMediaCard(
                                        media = media,
                                        style = state.cardStyle,
                                        badgeFlags = state.badgeFlags,
                                        cachedChaptersCount = state.cachedCountsByMediaId[media.id] ?: 0,
                                        onClick = { onOpenComic(media.id) },
                                        onContextMenu = { onAction(LibraryAction.SetContextMenuMedia(media)) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Overflow Menu Modal / Dropdown
        if (state.showOverflowMenu) {
            Dialog(
                onDismissRequest = { onAction(LibraryAction.SetOverflowMenuVisible(false)) },
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.22f))
                        .clickable { onAction(LibraryAction.SetOverflowMenuVisible(false)) }
                        .statusBarsPadding()
                        .padding(16.dp),
                    contentAlignment = Alignment.TopEnd,
                ) {
                    Surface(
                        color = MiuixTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .padding(top = 52.dp)
                            .widthIn(min = 210.dp, max = 260.dp)
                            .clickable(enabled = false) {},
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            TextButton(
                                text = "导入本地漫画目录",
                                onClick = {
                                    onAction(LibraryAction.SetOverflowMenuVisible(false))
                                    directoryLauncher.launch()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            TextButton(
                                text = "导入本地小说 (EPUB/TXT)",
                                onClick = {
                                    onAction(LibraryAction.SetOverflowMenuVisible(false))
                                    novelFileLauncher.launch()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            TextButton(
                                text = "手动输入路径",
                                onClick = { onAction(LibraryAction.OpenManualPathDialog) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            TextButton(
                                text = "管理书架分类",
                                onClick = { onAction(LibraryAction.OpenCategoryManager) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            TextButton(
                                text = "重新扫描本地目录 (${state.roots.size})",
                                enabled = !state.isScanning && state.roots.isNotEmpty(),
                                onClick = { onAction(LibraryAction.RescanAll) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        // Mihon 4-Section Filter / Sort / Display / Badges Overlay Sheet
        if (state.showFilterSheet) {
            LibraryFilterSheet(
                state = state,
                onAction = onAction,
                onDismiss = { onAction(LibraryAction.SetFilterSheetVisible(false)) },
            )
        }

        if (state.showAddPathDialog) {
            ManualPathModal(
                pathInput = state.manualPathInput,
                onChanged = { onAction(LibraryAction.ManualPathChanged(it)) },
                onConfirm = { onAction(LibraryAction.ConfirmManualPath) },
                onDismiss = { onAction(LibraryAction.CloseManualPathDialog) },
            )
        }

        if (state.showCategoryManager) {
            CategoryManagerModal(
                categories = state.categories,
                onCreate = { name -> onAction(LibraryAction.CreateCategory(name)) },
                onRename = { id, newName -> onAction(LibraryAction.RenameCategory(id, newName)) },
                onDelete = { id -> onAction(LibraryAction.DeleteCategory(id)) },
                onDismiss = { onAction(LibraryAction.CloseCategoryManager) },
            )
        }

        state.contextMenuMedia?.let { target ->
            CardContextMenuModal(
                media = target,
                onOpenDetail = {
                    onAction(LibraryAction.SetContextMenuMedia(null))
                    onOpenComic(target.id)
                },
                onMarkAllRead = {
                    onAction(LibraryAction.MarkAllChaptersRead(target.id, target.unreadChapters > 0L))
                },
                onDismiss = { onAction(LibraryAction.SetContextMenuMedia(null)) },
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.statusBanners(
    state: LibraryUiState,
    bannerMessage: String?,
) {
    if (state.isScanning) {
        item { ScanningBannerCard() }
    }
    bannerMessage?.let { msg ->
        item { MessageBannerCard(msg) }
    }
}

@Composable
private fun ScanningBannerCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InfiniteProgressIndicator()
            Text(text = "正在扫描与解析本地文件...", style = MiuixTheme.textStyles.body2)
        }
    }
}

@Composable
private fun MessageBannerCard(message: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = message,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyLibraryCard(
    totalCount: Int,
    hasActiveFilters: Boolean,
    onPickFolder: () -> Unit,
    onImportNovel: () -> Unit,
    onResetFilters: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = if (totalCount == 0) "书架暂无收藏" else "当前筛选或搜索条件下无匹配作品",
                style = MiuixTheme.textStyles.title4,
            )
            Text(
                text = if (totalCount == 0) {
                    "支持本地漫画目录与 CBZ/ZIP 归档、本地 EPUB/TXT 小说导入，也可前往「浏览」装入图源插件浏览在线漫画与轻小说。"
                } else {
                    "可以调整顶栏筛选菜单，或前往详情页为作品分配书架分类。"
                },
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (totalCount == 0) {
                    TextButton(
                        text = "导入本地漫画目录",
                        onClick = onPickFolder,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                    TextButton(
                        text = "导入 EPUB / TXT 小说",
                        onClick = onImportNovel,
                    )
                } else if (hasActiveFilters) {
                    TextButton(
                        text = "重置筛选条件",
                        onClick = onResetFilters,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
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
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
                .clickable(onClick = onDismiss),
        ) {
            val tier = WindowSizeTier.fromWidth(maxWidth)
            val sheetAlignment = if (tier == WindowSizeTier.COMPACT) Alignment.BottomCenter else Alignment.CenterEnd
            val sheetModifier = if (tier == WindowSizeTier.COMPACT) {
                Modifier.fillMaxWidth().heightIn(max = maxHeight * 0.78f)
            } else {
                Modifier.fillMaxHeight().widthIn(min = 340.dp, max = 420.dp)
            }

            Surface(
                color = MiuixTheme.colorScheme.surface,
                shape = if (tier == WindowSizeTier.COMPACT) {
                    RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                } else {
                    RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
                },
                modifier = sheetModifier
                    .align(sheetAlignment)
                    .clickable(enabled = false) {},
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = "筛选、排序与展示", style = MiuixTheme.textStyles.title4)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (state.activeFilterCount > 0) {
                            TextButton(
                                text = "重置",
                                onClick = { onAction(LibraryAction.ResetLibraryFilters) },
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(imageVector = MiuixIcons.Close, contentDescription = "关闭")
                        }
                    }
                }

                // Section 1: Filter
                SmallTitle(text = "1. 筛选")
                FilterToggleRow(
                    label = "仅看包含未读章节",
                    checked = state.unreadOnly,
                    onCheckedChange = { onAction(LibraryAction.SetUnreadOnly(it)) },
                )
                FilterToggleRow(
                    label = "仅看已离线缓存/本地作品",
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
                        CategoryFilterChip(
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
                    CategoryFilterChip(
                        label = "全部",
                        selected = state.statusFilter == null,
                        onClick = { onAction(LibraryAction.SetStatusFilter(null)) },
                    )
                    listOf(
                        MediaStatus.ONGOING.name to "连载中",
                        MediaStatus.COMPLETED.name to "已完结",
                    ).forEach { (key, label) ->
                        CategoryFilterChip(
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
                        CategoryFilterChip(
                            label = "全部图源",
                            selected = state.sourceFilter == null,
                            onClick = { onAction(LibraryAction.SetSourceFilter(null)) },
                        )
                        state.availableSources.forEach { src ->
                            CategoryFilterChip(
                                label = if (src == "local") "本地" else src.substringAfterLast('.'),
                                selected = state.sourceFilter == src,
                                onClick = { onAction(LibraryAction.SetSourceFilter(src)) },
                            )
                        }
                    }
                }

                // Section 2: Sort
                SmallTitle(text = "2. 排序 (再次点击切换升降序)")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LibrarySortBy.entries.forEach { sort ->
                        val active = state.sortBy == sort
                        val arrow = if (!active) "" else if (state.sortAscending) " ↑" else " ↓"
                        CategoryFilterChip(
                            label = sort.label + arrow,
                            selected = active,
                            onClick = { onAction(LibraryAction.SelectSort(sort)) },
                        )
                    }
                }

                // Section 3: Card Display Mode
                SmallTitle(text = "3. 展示模式")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LibraryCardStyle.entries.forEach { style ->
                        CategoryFilterChip(
                            label = style.label,
                            selected = state.cardStyle == style,
                            onClick = { onAction(LibraryAction.SetCardStyle(style)) },
                        )
                    }
                }

                // Section 4: Card Badges
                SmallTitle(text = "4. 封面角标显示")
                FilterToggleRow(
                    label = "未读章节数角标",
                    checked = state.badgeFlags.showUnread,
                    onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("unread", it)) },
                )
                FilterToggleRow(
                    label = "离线缓存数角标",
                    checked = state.badgeFlags.showCached,
                    onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("cached", it)) },
                )
                FilterToggleRow(
                    label = "图源名称标识",
                    checked = state.badgeFlags.showSource,
                    onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("source", it)) },
                )
                FilterToggleRow(
                    label = "媒体类型标签 (小说/漫画)",
                    checked = state.badgeFlags.showMediaType,
                    onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("mediaType", it)) },
                )

                Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun FilterToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MiuixTheme.textStyles.body2)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun CategoryFilterChip(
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
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            color = fg,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun ManualPathModal(
    pathInput: String,
    onChanged: (String) -> Unit,
    onConfirm: () -> Unit,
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
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {},
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(text = "输入本地漫画目录或 .epub/.txt 路径", style = MiuixTheme.textStyles.title4)
                TextField(
                    value = pathInput,
                    onValueChange = onChanged,
                    label = "例如 E:\\Comics 或 /sdcard/Books/demo.epub",
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(
                        text = "取消",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = "导入",
                        onClick = onConfirm,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun CardContextMenuModal(
    media: LibraryMediaRecord,
    onOpenDetail: () -> Unit,
    onMarkAllRead: () -> Unit,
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
                .clickable(onClick = onDismiss)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
        Card(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {},
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = media.title,
                    style = MiuixTheme.textStyles.title4,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                TextButton(
                    text = "打开作品详情",
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    onClick = onOpenDetail,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    text = if (media.unreadChapters > 0L) "全部章节标为已读" else "全部章节重置为未读",
                    onClick = onMarkAllRead,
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
}

@Composable
private fun CategoryManagerModal(
    categories: List<CategoryRecord>,
    onCreate: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingDraft by remember { mutableStateOf("") }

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
                .widthIn(max = 480.dp)
                .heightIn(max = 580.dp)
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
                    Text(text = "书架分类管理", style = MiuixTheme.textStyles.title4)
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = MiuixIcons.Close, contentDescription = "关闭")
                    }
                }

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
                        enabled = newName.isNotBlank(),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        onClick = {
                            onCreate(newName)
                            newName = ""
                        },
                    )
                }

                if (categories.isEmpty()) {
                    Text(
                        text = "暂无自定义分类，可在上方输入名称新建。",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(categories, key = { it.id }) { cat ->
                            if (editingId == cat.id) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TextField(
                                        value = editingDraft,
                                        onValueChange = { editingDraft = it },
                                        label = "新名称",
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        text = "保存",
                                        enabled = editingDraft.isNotBlank(),
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                        onClick = {
                                            onRename(cat.id, editingDraft)
                                            editingId = null
                                        },
                                    )
                                    TextButton(
                                        text = "取消",
                                        onClick = { editingId = null },
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cat.name,
                                            style = MiuixTheme.textStyles.body1,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            text = "${cat.mediaCount} 部作品",
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
        }
    }
}
