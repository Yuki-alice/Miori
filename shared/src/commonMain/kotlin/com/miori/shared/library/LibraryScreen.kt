package com.miori.shared.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.LibraryCardStyle
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.AdaptiveTopAppBar
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.AppStatusBanner
import com.miori.core.ui.components.CoverCardSkeleton
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.effect.tabrow.AdaptiveTabRow
import com.miori.core.ui.layout.CoverGridDefaults
import com.miori.core.ui.layout.LocalWindowSizeTier
import com.miori.core.ui.layout.paneHorizontalPadding
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.rememberContentFade
import com.miori.shared.resources.Res
import com.miori.shared.resources.library_all
import com.miori.shared.resources.library_empty
import com.miori.shared.resources.library_empty_search
import com.miori.shared.resources.library_empty_search_summary
import com.miori.shared.resources.library_empty_summary
import com.miori.shared.resources.library_exit_multiselect
import com.miori.shared.resources.library_filter_title
import com.miori.shared.resources.library_import_title
import com.miori.shared.resources.library_reset_filters
import com.miori.shared.resources.library_search
import com.miori.shared.resources.library_search_prompt
import com.miori.shared.resources.library_select_all
import com.miori.shared.resources.library_selected_count
import com.miori.shared.resources.library_title
import com.miori.shared.resources.library_uncategorized
import com.miori.shared.ui.LibraryMediaCard
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberDirectoryPickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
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
                is LibraryEffect.ShowMessage -> bannerMessage = getString(eff.resource, *eff.arguments)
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

    val allCategoriesLabel = stringResource(Res.string.library_all)
    val uncategorizedLabel = stringResource(Res.string.library_uncategorized)
    val categoryOptions = remember(state.categories, state.uncategorizedCount, allCategoriesLabel, uncategorizedLabel) {
        buildList {
            add(CategoryFilter.All to allCategoriesLabel)
            if (state.uncategorizedCount > 0) {
                add(CategoryFilter.Uncategorized to uncategorizedLabel)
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
                        stringResource(Res.string.library_selected_count, state.selectedMediaIds.size)
                    } else {
                        stringResource(Res.string.library_title)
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
                                    contentDescription = stringResource(Res.string.library_exit_multiselect),
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { onAction(LibraryAction.SetImportDialogVisible(true)) },
                            ) {
                                Icon(
                                    imageVector = AppIcons.AddFolder,
                                    contentDescription = stringResource(Res.string.library_import_title),
                                )
                            }
                        }
                    },
                    actions = {
                        if (state.isMultiSelectActive) {
                            TextButton(
                                text = stringResource(Res.string.library_select_all),
                                onClick = { onAction(LibraryAction.SelectAllVisible) },
                            )
                        } else {
                            IconButton(
                                onClick = { onAction(LibraryAction.SetSearchExpanded(!state.isSearchExpanded)) },
                            ) {
                                Icon(
                                    imageVector = if (state.isSearchExpanded) AppIcons.Close else AppIcons.Search,
                                    contentDescription = stringResource(Res.string.library_search),
                                )
                            }
                            IconButton(
                                onClick = { onAction(LibraryAction.SetFilterSheetVisible(!state.showFilterSheet)) },
                            ) {
                                Icon(
                                    imageVector = AppIcons.Filter,
                                    contentDescription = stringResource(Res.string.library_filter_title),
                                )
                            }
                        }
                    },
                    bottomContent = if (state.isSearchExpanded && !state.isMultiSelectActive) {
                        {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = AppSpacing.l, vertical = AppSpacing.compact),
                            ) {
                                TextField(
                                    value = state.searchQuery,
                                    onValueChange = { onAction(LibraryAction.SearchQueryChanged(it)) },
                                    label = stringResource(Res.string.library_search_prompt),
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
            val toolbarClearance = if (state.isMultiSelectActive) 84.dp else AppSpacing.none
            val hasRemoteSelection = state.items.any {
                it.id in state.selectedMediaIds && it.sourceId != "local"
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                    .background(MiuixTheme.colorScheme.surface),
            ) {
                val panePadding = LocalWindowSizeTier.current.paneHorizontalPadding
                PullToRefresh(
                    isRefreshing = state.isScanning,
                    onRefresh = { onAction(LibraryAction.RescanAll) },
                    contentPadding = PaddingValues(top = combinedTop, bottom = combinedBottom + toolbarClearance),
                ) {
                    LibraryCollection(
                        state = state,
                        categoryOptions = categoryOptions,
                        bannerMessage = bannerMessage,
                        contentPadding = PaddingValues(
                            start = panePadding,
                            end = panePadding,
                            top = combinedTop + AppSpacing.s,
                            bottom = combinedBottom + toolbarClearance + AppSpacing.xxl,
                        ),
                        scrollBehavior = scrollBehavior,
                        onAction = onAction,
                        onOpenComic = onOpenComic,
                    )
                }

                if (state.isMultiSelectActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = combinedBottom + AppSpacing.m),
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

private data class LibrarySection(val key: String, val content: @Composable () -> Unit)

@Composable
private fun LibraryCollection(
    state: LibraryUiState,
    categoryOptions: List<Pair<CategoryFilter, String>>,
    bannerMessage: String?,
    contentPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    onAction: (LibraryAction) -> Unit,
    onOpenComic: (String) -> Unit,
) {
    val scanningEmptyLibrary = state.isScanning && state.items.isEmpty()
    val contentAlpha = rememberContentFade(Triple(state.cardStyle, state.items.isEmpty(), scanningEmptyLibrary))
    val sections = buildList {
        if (state.categories.isNotEmpty()) {
            add(LibrarySection("category-tabs") {
                LibraryCategoryTabBar(
                    options = categoryOptions,
                    selectedFilter = state.selectedCategoryFilter,
                    onSelect = { onAction(LibraryAction.SelectCategoryFilter(it)) },
                )
            })
        }
        if (bannerMessage != null) {
            add(LibrarySection("banner") { AppStatusBanner(message = bannerMessage) })
        }
        if (state.items.isEmpty() && !scanningEmptyLibrary) {
            add(LibrarySection("empty") {
                LibraryEmptyView(
                    hasAnyMedia = state.totalLibraryCount > 0,
                    hasFilters = state.activeFilterCount > 0 || state.searchQuery.isNotBlank(),
                    onImport = { onAction(LibraryAction.SetImportDialogVisible(true)) },
                    onReset = {
                        onAction(LibraryAction.ResetLibraryFilters)
                        onAction(LibraryAction.SetSearchExpanded(false))
                    },
                )
            })
        }
    }
    val card: @Composable (LibraryMediaRecord) -> Unit = { media ->
        val toggleSelection = { onAction(LibraryAction.ToggleMediaSelection(media.id)) }
        LibraryMediaCard(
            media = media,
            style = state.cardStyle,
            badgeFlags = state.badgeFlags,
            cachedChaptersCount = state.cachedCountsByMediaId[media.id] ?: 0,
            sourceBadge = state.sourceBadges[media.sourceId],
            selected = media.id in state.selectedMediaIds,
            selectionMode = state.isMultiSelectActive,
            coverAspectRatio = CoverGridDefaults.aspectRatio(state.gridDensity),
            onClick = if (state.isMultiSelectActive) toggleSelection else {
                { onOpenComic(media.id) }
            },
            onContextMenu = { onAction(LibraryAction.SetContextMenuMedia(media)) },
            onLongPress = if (state.isMultiSelectActive) toggleSelection else {
                { onAction(LibraryAction.StartMultiSelect(media.id)) }
            },
        )
    }
    val collectionModifier = Modifier
        .fillMaxWidth()
        .wrapContentWidth(Alignment.CenterHorizontally)
        .widthIn(max = AppContentWidth.wide)
        .fillMaxSize()
        .graphicsLayer { alpha = contentAlpha.value }
        .appVerticalScroll(scrollBehavior)
    if (state.cardStyle == LibraryCardStyle.COMPACT_LIST && !scanningEmptyLibrary) {
        LazyColumn(
            modifier = collectionModifier,
            overscrollEffect = null,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.tight),
        ) {
            sections.forEach { section ->
                item(key = section.key) { section.content() }
            }
            items(items = state.items, key = { it.id }) { media -> card(media) }
        }
    } else {
        LazyVerticalGrid(
            columns = CoverGridDefaults.cells(
                tier = LocalWindowSizeTier.current,
                compactCards = state.cardStyle == LibraryCardStyle.OVERLAY_TITLE,
                density = state.gridDensity,
            ),
            modifier = collectionModifier,
            overscrollEffect = null,
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(CoverGridDefaults.horizontalGap(state.gridDensity)),
            verticalArrangement = Arrangement.spacedBy(CoverGridDefaults.verticalGap(state.gridDensity)),
        ) {
            sections.forEach { section ->
                item(span = { GridItemSpan(maxLineSpan) }, key = section.key) { section.content() }
            }
            if (scanningEmptyLibrary) {
                items(12) {
                    CoverCardSkeleton(
                        modifier = Modifier.fillMaxWidth().testTag("library-cover-skeleton"),
                        coverAspectRatio = CoverGridDefaults.aspectRatio(state.gridDensity),
                    )
                }
            } else {
                items(items = state.items, key = { it.id }) { media -> card(media) }
            }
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
        contentPadding = AppSpacing.none,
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
            title = stringResource(Res.string.library_empty_search),
            description = stringResource(Res.string.library_empty_search_summary),
            icon = AppIcons.Search,
            actionLabel = stringResource(Res.string.library_reset_filters),
            onAction = onReset,
        )
    } else {
        AppEmptyState(
            title = stringResource(Res.string.library_empty),
            description = stringResource(Res.string.library_empty_summary),
            icon = AppIcons.Book,
            actionLabel = stringResource(Res.string.library_import_title),
            onAction = onImport,
        )
    }
}
