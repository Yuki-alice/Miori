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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.miori.core.database.repository.CategoryRecord
import com.miori.core.database.repository.LibraryCardStyle
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.LibraryMediaTypeFilter
import com.miori.core.database.repository.LibrarySortBy
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.MediaStatus
import com.miori.core.ui.components.AdaptiveTopAppBar
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.effect.tabrow.AdaptiveTabRow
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
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.AddFolder
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.ContactsBook
import top.yukonga.miuix.kmp.icon.extended.Filter
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.preference.ArrowPreference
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

    val categoryOptions = remember(state.categories) {
        buildList {
            add(CategoryFilter.All to "全部")
            add(CategoryFilter.Uncategorized to "未分类")
            state.categories.forEach { cat ->
                add(CategoryFilter.ById(cat.id) to cat.name)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                AdaptiveTopAppBar(
                    title = "书架",
                    useCompactBar = useCompactBar,
                    backdrop = backdrop,
                    blurStyle = blurStyle,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        IconButton(
                            onClick = { onAction(LibraryAction.SetImportDialogVisible(true)) },
                        ) {
                            Icon(
                                imageVector = MiuixIcons.AddFolder,
                                contentDescription = "导入本地作品",
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { onAction(LibraryAction.SetSearchExpanded(!state.isSearchExpanded)) },
                        ) {
                            Icon(
                                imageVector = if (state.isSearchExpanded) MiuixIcons.Close else MiuixIcons.Search,
                                contentDescription = "搜索书架",
                            )
                        }
                        IconButton(
                            onClick = { onAction(LibraryAction.SetFilterSheetVisible(!state.showFilterSheet)) },
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Filter,
                                contentDescription = "筛选、排序与展示",
                            )
                        }
                    },
                    bottomContent = if (state.isSearchExpanded) {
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
                    contentPadding = PaddingValues(top = combinedTop, bottom = combinedBottom),
                    topAppBarScrollBehavior = scrollBehavior,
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
                                bottom = combinedBottom + 24.dp,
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
                                item(key = "banner") { MessageBannerCard(bannerMessage!!) }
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
                                        onClick = { onOpenComic(media.id) },
                                        onContextMenu = { onAction(LibraryAction.SetContextMenuMedia(media)) },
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
                                bottom = combinedBottom + 24.dp,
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
                                    MessageBannerCard(bannerMessage!!)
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

        if (state.showImportDialog) {
            ImportSourceModal(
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
        }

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

        state.contextMenuMedia?.let { media ->
            CardContextMenuModal(
                media = media,
                onOpenDetail = {
                    onAction(LibraryAction.SetContextMenuMedia(null))
                    onOpenComic(media.id)
                },
                onMarkAllRead = {
                    onAction(LibraryAction.MarkAllChaptersRead(media.id, media.unreadChapters > 0L))
                },
                onDismiss = { onAction(LibraryAction.SetContextMenuMedia(null)) },
            )
        }

        if (state.showCategoryManager) {
            CategoryManagerModal(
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
private fun MessageBannerCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(
            text = message,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurface,
        )
    }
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
            icon = MiuixIcons.Search,
            actionLabel = "重置筛选与搜索",
            onAction = onReset,
        )
    } else {
        AppEmptyState(
            title = "书架还是空的",
            description = "点击左上角导入本地漫画目录或 EPUB/TXT 小说，也可从探索页收藏在线作品。",
            icon = MiuixIcons.ContactsBook,
            actionLabel = "导入本地作品",
            onAction = onImport,
        )
    }
}

@Composable
private fun ImportSourceModal(
    onImportComicFolder: () -> Unit,
    onImportNovel: () -> Unit,
    onOpenManualPath: () -> Unit,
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
            Surface(
                color = MiuixTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {},
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "导入本地作品",
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.SemiBold,
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(imageVector = MiuixIcons.Close, contentDescription = "关闭")
                        }
                    }
                    ArrowPreference(
                        title = "导入本地漫画目录",
                        summary = "选择包含 CBZ/ZIP 压缩包或图片章节的文件夹",
                        onClick = onImportComicFolder,
                    )
                    ArrowPreference(
                        title = "导入本地小说",
                        summary = "支持 .epub 与 .txt 格式文档解析分章",
                        onClick = onImportNovel,
                    )
                    ArrowPreference(
                        title = "手动输入目录或文件路径",
                        summary = "直接粘贴路径完成快速索引或导入",
                        onClick = onOpenManualPath,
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
                Modifier.fillMaxWidth().heightIn(max = maxHeight * 0.80f)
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

                    SmallTitle(text = "筛选")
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
                                val displayLabel = state.sourceBadges[src]?.displayName
                                    ?: if (src == "local") "本地" else src.substringAfterLast('.')
                                CategoryFilterChip(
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
                            CategoryFilterChip(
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
                            CategoryFilterChip(
                                label = style.label,
                                selected = state.cardStyle == style,
                                onClick = { onAction(LibraryAction.SetCardStyle(style)) },
                            )
                        }
                    }

                    SmallTitle(text = "附加信息显示")
                    FilterToggleRow(
                        label = "左上未读章节数",
                        checked = state.badgeFlags.showUnread,
                        onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("unread", it)) },
                    )
                    FilterToggleRow(
                        label = "右上来源图标",
                        checked = state.badgeFlags.showSourceIcon,
                        onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("sourceIcon", it)) },
                    )
                    FilterToggleRow(
                        label = "封面下方显示作者",
                        checked = state.badgeFlags.showAuthor,
                        onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("author", it)) },
                    )
                    FilterToggleRow(
                        label = "封面底部阅读进度条",
                        checked = state.badgeFlags.showReadProgress,
                        onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("readProgress", it)) },
                    )
                    FilterToggleRow(
                        label = "离线缓存章数角标",
                        checked = state.badgeFlags.showCached,
                        onCheckedChange = { onAction(LibraryAction.ToggleBadgeFlag("cached", it)) },
                    )
                    FilterToggleRow(
                        label = "媒体类型标签 (小说)",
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
    val fg = if (selected) {
        MiuixTheme.colorScheme.onPrimary
    } else {
        MiuixTheme.colorScheme.onSurface
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            color = fg,
            maxLines = 1,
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
                            colors = ButtonDefaults.textButtonColorsPrimary(),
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
                            modifier = Modifier.verticalScroll(rememberScrollState()),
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
                                                Text(text = cat.name, style = MiuixTheme.textStyles.body1)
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
                }
            }
        }
    }
}
