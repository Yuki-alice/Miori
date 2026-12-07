package com.miori.shared.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.LibraryCardStyle
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.AdaptiveTopAppBar
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.AppStatusBanner
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.effect.tabrow.AdaptiveTabRow
import com.miori.core.ui.layout.ResponsiveGridMatrix
import com.miori.shared.ui.LibraryMediaCard
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberDirectoryPickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    effects: Flow<LibraryEffect>,
    contentPadding: PaddingValues,
    useCompactBar: Boolean = false,
    backdrop: LayerBackdrop? = null,
    blurStyle: TopBarBlurStyle = TopBarBlurStyle.GAUSSIAN,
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

    val topBarState = rememberTopAppBarState()
    val scrollBehavior = MiuixScrollBehavior(topBarState)

    val categoryOptions = remember(state.categories, state.uncategorizedCount) {
        buildList {
            add(CategoryFilter.All to "全部")
            if (state.uncategorizedCount > 0) {
                add(CategoryFilter.Uncategorized to "未分类")
            }
            state.categories.forEach { cat ->
                add(CategoryFilter.ById(cat.id) to cat.name)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                AdaptiveTopAppBar(
                    title = if (state.isMultiSelectActive) {
                        "已选 ${state.selectedMediaIds.size} 部"
                    } else {
                        "书架"
                    },
                    useCompactBar = useCompactBar || state.isMultiSelectActive,
                    backdrop = backdrop,
                    blurStyle = blurStyle,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        if (state.isMultiSelectActive) {
                            IconButton(onClick = { onAction(LibraryAction.ClearSelection) }) {
                                Icon(
                                    imageVector = AppIcons.Close,
                                    contentDescription = "退出多选",
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { onAction(LibraryAction.SetImportDialogVisible(true)) },
                            ) {
                                Icon(
                                    imageVector = AppIcons.AddFolder,
                                    contentDescription = "导入本地作品",
                                )
                            }
                        }
                    },
                    actions = {
                        if (state.isMultiSelectActive) {
                            TextButton(
                                text = "全选",
                                onClick = { onAction(LibraryAction.SelectAllVisible) },
                            )
                        } else {
                            IconButton(
                                onClick = { onAction(LibraryAction.SetSearchExpanded(!state.isSearchExpanded)) },
                            ) {
                                Icon(
                                    imageVector = if (state.isSearchExpanded) AppIcons.Close else AppIcons.Search,
                                    contentDescription = "搜索书架",
                                )
                            }
                            IconButton(
                                onClick = { onAction(LibraryAction.SetFilterSheetVisible(!state.showFilterSheet)) },
                            ) {
                                Icon(
                                    imageVector = AppIcons.Filter,
                                    contentDescription = "筛选、排序与展示",
                                )
                            }
                        }
                    },
                    bottomContent = if (state.isSearchExpanded && !state.isMultiSelectActive) {
                        {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                            ) {
                                TextField(
                                    value = state.searchQuery,
                                    onValueChange = { onAction(LibraryAction.SearchQueryChanged(it)) },
                                    label = "搜索书架标题或作者",
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    } else {
                        null
                    },
                )
            },
        ) { innerPadding ->
            val combinedTop = innerPadding.calculateTopPadding()
            val combinedBottom = maxOf(
                innerPadding.calculateBottomPadding(),
                contentPadding.calculateBottomPadding(),
            )
            val toolbarClearance = if (state.isMultiSelectActive) 84.dp else 0.dp
            val hasRemoteSelection = state.items.any {
                it.id in state.selectedMediaIds && it.sourceId != "local"
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                    .background(MiuixTheme.colorScheme.surface),
            ) {
                val widthDp = maxWidth.value
                val compactCards = state.cardStyle == LibraryCardStyle.OVERLAY_TITLE
                val columns = ResponsiveGridMatrix.calculateColumns(
                    availableWidthDp = widthDp,
                    compactCards = compactCards,
                    horizontalPaddingDp = 32f,
                    spacingDp = 12f,
                )

                PullToRefresh(
                    isRefreshing = state.isScanning,
                    onRefresh = { onAction(LibraryAction.RescanAll) },
                    contentPadding = PaddingValues(top = combinedTop, bottom = combinedBottom + toolbarClearance),
                ) {
                    if (state.cardStyle == LibraryCardStyle.COMPACT_LIST) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .appVerticalScroll(scrollBehavior),
                            overscrollEffect = null,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = combinedTop + 8.dp,
                                bottom = combinedBottom + toolbarClearance + 24.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (state.categories.isNotEmpty()) {
                                item(key = "category-tabs") {
                                    LibraryCategoryTabBar(
                                        options = categoryOptions,
                                        selectedFilter = state.selectedCategoryFilter,
                                        onSelect = { onAction(LibraryAction.SelectCategoryFilter(it)) },
                                    )
                                }
                            }
                            if (bannerMessage != null) {
                                item(key = "banner") { AppStatusBanner(message = bannerMessage!!) }
                            }
                            if (state.items.isEmpty()) {
                                item(key = "empty") {
                                    LibraryEmptyView(
                                        hasAnyMedia = state.totalLibraryCount > 0,
                                        hasFilters = state.activeFilterCount > 0 || state.searchQuery.isNotBlank(),
                                        onImport = { onAction(LibraryAction.SetImportDialogVisible(true)) },
                                        onReset = {
                                            onAction(LibraryAction.ResetLibraryFilters)
                                            onAction(LibraryAction.SetSearchExpanded(false))
                                        },
                                    )
                                }
                            } else {
                                items(items = state.items, key = { it.id }) { media ->
                                    LibraryMediaCard(
                                        media = media,
                                        style = state.cardStyle,
                                        badgeFlags = state.badgeFlags,
                                        cachedChaptersCount = state.cachedCountsByMediaId[media.id] ?: 0,
                                        sourceBadge = state.sourceBadges[media.sourceId],
                                        selected = media.id in state.selectedMediaIds,
                                        selectionMode = state.isMultiSelectActive,
                                        onClick = {
                                            if (state.isMultiSelectActive) {
                                                onAction(LibraryAction.ToggleMediaSelection(media.id))
                                            } else {
                                                onOpenComic(media.id)
                                            }
                                        },
                                        onContextMenu = {
                                            onAction(LibraryAction.SetContextMenuMedia(media))
                                        },
                                        onLongPress = {
                                            if (state.isMultiSelectActive) {
                                                onAction(LibraryAction.ToggleMediaSelection(media.id))
                                            } else {
                                                onAction(LibraryAction.StartMultiSelect(media.id))
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            modifier = Modifier
                                .fillMaxSize()
                                .appVerticalScroll(scrollBehavior),
                            overscrollEffect = null,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = combinedTop + 8.dp,
                                bottom = combinedBottom + toolbarClearance + 24.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (state.categories.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "category-tabs") {
                                    LibraryCategoryTabBar(
                                        options = categoryOptions,
                                        selectedFilter = state.selectedCategoryFilter,
                                        onSelect = { onAction(LibraryAction.SelectCategoryFilter(it)) },
                                    )
                                }
                            }
                            if (bannerMessage != null) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "banner") {
                                    AppStatusBanner(message = bannerMessage!!)
                                }
                            }
                            if (state.items.isEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                                    LibraryEmptyView(
                                        hasAnyMedia = state.totalLibraryCount > 0,
                                        hasFilters = state.activeFilterCount > 0 || state.searchQuery.isNotBlank(),
                                        onImport = { onAction(LibraryAction.SetImportDialogVisible(true)) },
                                        onReset = {
                                            onAction(LibraryAction.ResetLibraryFilters)
                                            onAction(LibraryAction.SetSearchExpanded(false))
                                        },
                                    )
                                }
                            } else {
                                items(items = state.items, key = { it.id }) { media ->
                                    LibraryMediaCard(
                                        media = media,
                                        style = state.cardStyle,
                                        badgeFlags = state.badgeFlags,
                                        cachedChaptersCount = state.cachedCountsByMediaId[media.id] ?: 0,
                                        sourceBadge = state.sourceBadges[media.sourceId],
                                        selected = media.id in state.selectedMediaIds,
                                        selectionMode = state.isMultiSelectActive,
                                        onClick = {
                                            if (state.isMultiSelectActive) {
                                                onAction(LibraryAction.ToggleMediaSelection(media.id))
                                            } else {
                                                onOpenComic(media.id)
                                            }
                                        },
                                        onContextMenu = {
                                            onAction(LibraryAction.SetContextMenuMedia(media))
                                        },
                                        onLongPress = {
                                            if (state.isMultiSelectActive) {
                                                onAction(LibraryAction.ToggleMediaSelection(media.id))
                                            } else {
                                                onAction(LibraryAction.StartMultiSelect(media.id))
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.isMultiSelectActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = combinedBottom + 12.dp),
                    ) {
                        LibraryMultiSelectToolbar(
                            hasSelection = state.selectedMediaIds.isNotEmpty(),
                            hasRemoteSelection = hasRemoteSelection,
                            onAssignCategory = { onAction(LibraryAction.SetBatchCategoryDialogVisible(true)) },
                            onMarkRead = { onAction(LibraryAction.MarkSelectedRead(true)) },
                            onDownloadUnread = { onAction(LibraryAction.DownloadSelectedUnread) },
                            onRemove = { onAction(LibraryAction.RemoveSelectedFromLibrary) },
                        )
                    }
                }
            }

            LibraryImportSheet(
                show = state.showImportDialog,
                onImportComicFolder = {
                    onAction(LibraryAction.SetImportDialogVisible(false))
                    directoryLauncher.launch()
                },
                onImportNovel = {
                    onAction(LibraryAction.SetImportDialogVisible(false))
                    novelFileLauncher.launch()
                },
                onOpenManualPath = { onAction(LibraryAction.OpenManualPathDialog) },
                onDismiss = { onAction(LibraryAction.SetImportDialogVisible(false)) },
            )

            LibraryFilterSheet(
                show = state.showFilterSheet,
                state = state,
                onAction = onAction,
                onDismiss = { onAction(LibraryAction.SetFilterSheetVisible(false)) },
            )

            LibraryManualPathDialog(
                show = state.showAddPathDialog,
                pathInput = state.manualPathInput,
                onChanged = { onAction(LibraryAction.ManualPathChanged(it)) },
                onConfirm = { onAction(LibraryAction.ConfirmManualPath) },
                onDismiss = { onAction(LibraryAction.CloseManualPathDialog) },
            )

            LibraryBatchCategoryDialog(
                show = state.showBatchCategoryDialog,
                categories = state.categories,
                selectedCount = state.selectedMediaIds.size,
                onAssignCategory = { catId -> onAction(LibraryAction.AssignBatchCategory(catId)) },
                onCreateAndAssign = { name -> onAction(LibraryAction.CreateAndAssignBatchCategory(name)) },
                onDismiss = { onAction(LibraryAction.SetBatchCategoryDialogVisible(false)) },
            )

            LibraryContextMenuDialog(
                media = state.contextMenuMedia,
                onOpenDetail = { media ->
                    onAction(LibraryAction.SetContextMenuMedia(null))
                    onOpenComic(media.id)
                },
                onMarkAllRead = { media ->
                    onAction(LibraryAction.MarkAllChaptersRead(media.id, media.unreadChapters > 0L))
                },
                onStartMultiSelect = { media ->
                    onAction(LibraryAction.StartMultiSelect(media.id))
                },
                onDismiss = { onAction(LibraryAction.SetContextMenuMedia(null)) },
            )

            LibraryCategoryManagerDialog(
                show = state.showCategoryManager,
                categories = state.categories,
                onCreate = { onAction(LibraryAction.CreateCategory(it)) },
                onRename = { id, newName -> onAction(LibraryAction.RenameCategory(id, newName)) },
                onDelete = { onAction(LibraryAction.DeleteCategory(it)) },
                onDismiss = { onAction(LibraryAction.CloseCategoryManager) },
            )
        }
    }
}

@Composable
private fun LibraryCategoryTabBar(
    options: List<Pair<CategoryFilter, String>>,
    selectedFilter: CategoryFilter,
    onSelect: (CategoryFilter) -> Unit,
) {
    val selectedIndex = options.indexOfFirst { it.first == selectedFilter }.coerceAtLeast(0)
    AdaptiveTabRow(
        tabs = options.map { it.second },
        selectedTabIndex = selectedIndex,
        onTabSelected = { idx -> onSelect(options[idx].first) },
        contentPadding = 0.dp,
    )
}

@Composable
private fun LibraryEmptyView(
    hasAnyMedia: Boolean,
    hasFilters: Boolean,
    onImport: () -> Unit,
    onReset: () -> Unit,
) {
    if (hasAnyMedia && hasFilters) {
        AppEmptyState(
            title = "没有匹配的作品",
            description = "当前筛选或搜索条件下没有找到书架作品，可以重置筛选试试。",
            icon = AppIcons.Search,
            actionLabel = "重置筛选与搜索",
            onAction = onReset,
        )
    } else {
        AppEmptyState(
            title = "书架还是空的",
            description = "点击左上角导入本地漫画目录或 EPUB/TXT 小说，也可在探索页将在线作品加入书架。",
            icon = AppIcons.Book,
            actionLabel = "导入本地作品",
            onAction = onImport,
        )
    }
}
