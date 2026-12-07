package com.miori.shared.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.miori.core.database.repository.CategoryRecord
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.Comment
import com.miori.core.model.CommentSegment
import com.miori.core.model.MediaItem
import com.miori.core.model.MediaType
import com.miori.core.model.SourceFailure
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppErrorState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.effect.BlurredBar
import com.miori.core.ui.effect.rememberBarBackdrop
import com.miori.core.ui.effect.tabrow.AdaptiveTabRow
import com.miori.shared.profile.formatReadingDuration
import com.miori.shared.ui.WindowSizeTier
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonElement
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.time.Instant

@Composable
fun ComicDetailScreen(
    state: ComicDetailUiState,
    effects: Flow<ComicDetailEffect>,
    onAction: (ComicDetailAction) -> Unit,
    onBack: () -> Unit,
    onReadChapter: (mediaId: String, chapterId: String) -> Unit,
    onOpenTagSearch: (sourceId: String, query: String, filters: Map<String, JsonElement>) -> Unit,
    onOpenRecommendation: (sourceId: String, item: MediaItem) -> Unit,
    blurStyle: TopBarBlurStyle = TopBarBlurStyle.GAUSSIAN,
    onSignIn: (() -> Unit)? = null,
) {
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effects) {
        effects.collectLatest { effect ->
            when (effect) {
                is ComicDetailEffect.OpenTagSearch -> {
                    onOpenTagSearch(effect.sourceId, effect.query, effect.filters)
                }
                is ComicDetailEffect.ShowMessage -> toast = effect.text
            }
        }
    }
    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2500)
            toast = null
        }
    }

    val recoverWithSignIn = onSignIn.takeIf { state.failure == SourceFailure.SIGN_IN_REQUIRED }
    val failureCard: @Composable () -> Unit = {
        state.error?.let { error ->
            AppErrorState(
                title = "详情加载失败",
                message = error,
                retryLabel = if (recoverWithSignIn == null) "重试" else "重新登录",
                onRetry = recoverWithSignIn ?: { onAction(ComicDetailAction.RefreshRemoteDetail) },
            )
        }
    }

    val media = state.media
    val isRemote = media != null && media.sourceId != "local"
    val fallbackTitle = if (media?.mediaType == MediaType.NOVEL) "小说详情" else "漫画详情"
    val backdrop = rememberBarBackdrop(enabled = blurStyle != TopBarBlurStyle.OFF)
    val commentsAvailable = state.supportsComments && isRemote

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val tier = WindowSizeTier.fromWidth(maxWidth)
        val expanded = tier == WindowSizeTier.EXPANDED
        val gridColumns = when (tier) {
            WindowSizeTier.COMPACT -> 3
            WindowSizeTier.MEDIUM, WindowSizeTier.EXPANDED -> 4
        }
        val readTarget = state.resumeChapter.takeUnless { state.isMultiSelectActive }

        val compactListState = rememberLazyListState()
        val expandedLeftScrollState = rememberScrollState()
        val expandedRightListState = rememberLazyListState()
        val collapseThresholdPx = with(LocalDensity.current) { 120.dp.toPx() }.coerceAtLeast(1f)
        val collapseFraction by remember(expanded, collapseThresholdPx) {
            derivedStateOf {
                if (expanded) {
                    val left = (expandedLeftScrollState.value / collapseThresholdPx).coerceIn(0f, 1f)
                    val right = if (expandedRightListState.firstVisibleItemIndex > 0) {
                        1f
                    } else {
                        (expandedRightListState.firstVisibleItemScrollOffset / collapseThresholdPx).coerceIn(0f, 1f)
                    }
                    maxOf(left, right)
                } else {
                    if (compactListState.firstVisibleItemIndex > 0) {
                        1f
                    } else {
                        (compactListState.firstVisibleItemScrollOffset / collapseThresholdPx).coerceIn(0f, 1f)
                    }
                }
            }
        }

        Scaffold(
            floatingActionButton = {
                if (!expanded && media != null && readTarget != null) {
                    DetailReadButton { onReadChapter(media.id, readTarget.id) }
                }
            },
            floatingToolbar = {
                if (state.isMultiSelectActive) {
                    MultiSelectActionBar(
                        isRemote = isRemote,
                        hasSelection = state.selectedChapterIds.isNotEmpty(),
                        onMarkRead = { onAction(ComicDetailAction.MarkSelectedChaptersRead(true)) },
                        onMarkUnread = { onAction(ComicDetailAction.MarkSelectedChaptersRead(false)) },
                        onMarkPreviousRead = { onAction(ComicDetailAction.MarkPreviousChaptersRead) },
                        onDownload = { onAction(ComicDetailAction.DownloadSelectedChapters) },
                    )
                }
            },
        ) { innerPadding ->
            if (media == null) {
                Box(modifier = Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface)) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(innerPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (state.error != null) {
                            Box(Modifier.padding(24.dp).widthIn(max = 420.dp).fillMaxWidth()) { failureCard() }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                InfiniteProgressIndicator()
                                Text(text = "正在加载详情...", style = MiuixTheme.textStyles.body1)
                            }
                        }
                    }
                    DetailHeroTopBar(
                        title = fallbackTitle,
                        collapseFraction = 1f,
                        isMultiSelectActive = false,
                        selectedCount = 0,
                        isRemote = false,
                        inLibrary = false,
                        hasChapters = false,
                        backdrop = backdrop,
                        blurStyle = blurStyle,
                        onBack = onBack,
                        onAction = onAction,
                    )
                }
                return@Scaffold
            }

            val bottomInset = innerPadding.calculateBottomPadding()
            val floatingInset = 88.dp

            Box(modifier = Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                        .background(MiuixTheme.colorScheme.surface),
                ) {
                    if (expanded) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    bottom = bottomInset + if (state.isMultiSelectActive) floatingInset else 12.dp,
                                ),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(384.dp)
                                    .fillMaxHeight(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .appVerticalScroll()
                                        .verticalScroll(expandedLeftScrollState)
                                        .padding(bottom = if (readTarget != null) 84.dp else 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    DetailHeroSection(
                                        media = media,
                                        state = state,
                                        isRemote = isRemote,
                                        expanded = true,
                                    )
                                    Column(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        DetailQuickActionsRow(
                                            media = media,
                                            state = state,
                                            isRemote = isRemote,
                                            onAction = onAction,
                                        )
                                        toast?.let { msg -> DetailToastCard(msg) }
                                        if (state.isRefreshing) SyncingMetadataCard()
                                        failureCard()
                                        DetailIntroContent(
                                            media = media,
                                            recommendations = if (isRemote) state.recommendations else emptyList(),
                                            isRemote = isRemote,
                                            onClickTag = { ns, tag ->
                                                onAction(ComicDetailAction.ClickTag(ns, tag))
                                            },
                                            onOpenRecommendation = onOpenRecommendation,
                                        )
                                    }
                                }
                                if (readTarget != null) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 16.dp, bottom = 12.dp),
                                    ) {
                                        DetailReadButton { onReadChapter(media.id, readTarget.id) }
                                    }
                                }
                            }

                            val rightSection = if (commentsAvailable && state.selectedSection == DetailSectionTab.COMMENTS) {
                                DetailSectionTab.COMMENTS
                            } else {
                                DetailSectionTab.CHAPTERS
                            }
                            LazyColumn(
                                state = expandedRightListState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .appVerticalScroll(),
                                overscrollEffect = null,
                                contentPadding = PaddingValues(
                                    start = 4.dp,
                                    end = 16.dp,
                                    top = innerPadding.calculateTopPadding() + 68.dp,
                                    bottom = 24.dp,
                                ),
                            ) {
                                if (commentsAvailable) {
                                    detailSectionItem {
                                        val rightTabs = listOf(DetailSectionTab.CHAPTERS, DetailSectionTab.COMMENTS)
                                        AdaptiveTabRow(
                                            tabs = rightTabs.map { it.title },
                                            selectedTabIndex = rightTabs.indexOf(rightSection).coerceAtLeast(0),
                                            onTabSelected = { idx ->
                                                onAction(ComicDetailAction.SelectSection(rightTabs[idx]))
                                            },
                                            contentPadding = 0.dp,
                                        )
                                    }
                                }
                                if (rightSection == DetailSectionTab.COMMENTS) {
                                    commentsItems(state = state, onAction = onAction)
                                } else {
                                    chaptersItems(
                                        media = media,
                                        state = state,
                                        isRemote = isRemote,
                                        gridColumns = gridColumns,
                                        onAction = onAction,
                                        onReadChapter = onReadChapter,
                                    )
                                }
                            }
                        }
                    } else {
                        val hasFloatingControls = state.isMultiSelectActive || readTarget != null
                        val visibleTabs = remember(commentsAvailable) {
                            if (commentsAvailable) {
                                listOf(DetailSectionTab.INTRO, DetailSectionTab.CHAPTERS, DetailSectionTab.COMMENTS)
                            } else {
                                listOf(DetailSectionTab.INTRO, DetailSectionTab.CHAPTERS)
                            }
                        }
                        val activeTab = if (state.selectedSection == DetailSectionTab.COMMENTS && !commentsAvailable) {
                            DetailSectionTab.INTRO
                        } else {
                            state.selectedSection
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = bottomInset + if (hasFloatingControls) floatingInset else 0.dp),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            LazyColumn(
                                state = compactListState,
                                modifier = Modifier
                                    .then(if (tier == WindowSizeTier.MEDIUM) Modifier.widthIn(max = 760.dp) else Modifier)
                                    .fillMaxSize()
                                    .appVerticalScroll(),
                                overscrollEffect = null,
                                contentPadding = PaddingValues(bottom = 24.dp),
                            ) {
                                item(key = "hero") {
                                    DetailHeroSection(
                                        media = media,
                                        state = state,
                                        isRemote = isRemote,
                                        expanded = false,
                                    )
                                }

                                item(key = "quick-actions") {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        DetailQuickActionsRow(
                                            media = media,
                                            state = state,
                                            isRemote = isRemote,
                                            onAction = onAction,
                                        )
                                        toast?.let { msg -> DetailToastCard(msg) }
                                        if (state.isRefreshing) SyncingMetadataCard()
                                        if (state.error != null) failureCard()
                                    }
                                }

                                item(key = "section-tabs") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                        AdaptiveTabRow(
                                            tabs = visibleTabs.map { it.title },
                                            selectedTabIndex = visibleTabs.indexOf(activeTab).coerceAtLeast(0),
                                            onTabSelected = { idx ->
                                                onAction(ComicDetailAction.SelectSection(visibleTabs[idx]))
                                            },
                                            contentPadding = 0.dp,
                                        )
                                    }
                                }

                                when (activeTab) {
                                    DetailSectionTab.INTRO -> {
                                        item(key = "intro-content") {
                                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                                DetailIntroContent(
                                                    media = media,
                                                    recommendations = if (isRemote) state.recommendations else emptyList(),
                                                    isRemote = isRemote,
                                                    onClickTag = { ns, tag ->
                                                        onAction(ComicDetailAction.ClickTag(ns, tag))
                                                    },
                                                    onOpenRecommendation = onOpenRecommendation,
                                                )
                                            }
                                        }
                                    }

                                    DetailSectionTab.CHAPTERS -> {
                                        chaptersItems(
                                            media = media,
                                            state = state,
                                            isRemote = isRemote,
                                            gridColumns = gridColumns,
                                            horizontalPadding = true,
                                            onAction = onAction,
                                            onReadChapter = onReadChapter,
                                        )
                                    }

                                    DetailSectionTab.COMMENTS -> {
                                        commentsItems(
                                            state = state,
                                            horizontalPadding = true,
                                            onAction = onAction,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                DetailHeroTopBar(
                    title = media.title,
                    collapseFraction = collapseFraction,
                    isMultiSelectActive = state.isMultiSelectActive,
                    selectedCount = state.selectedChapterIds.size,
                    isRemote = isRemote,
                    inLibrary = media.inLibrary,
                    hasChapters = state.visibleChapters.isNotEmpty(),
                    backdrop = backdrop,
                    blurStyle = blurStyle,
                    onBack = onBack,
                    onAction = onAction,
                )
            }

            AssignCategoryDialog(
                show = state.showCategoryDialog,
                categories = state.categories,
                assignedIds = state.assignedCategoryIds,
                onToggleCategory = { catId -> onAction(ComicDetailAction.ToggleCategoryAssignment(catId)) },
                onCreateAndAssign = { name -> onAction(ComicDetailAction.CreateAndAssignCategory(name)) },
                onDismiss = { onAction(ComicDetailAction.SetCategoryDialogVisible(false)) },
            )

            ReadingRecordDialog(
                show = state.showReadingRecordDialog,
                media = media,
                state = state,
                onDismiss = { onAction(ComicDetailAction.SetReadingRecordDialogVisible(false)) },
            )
        }
    }
}

@Composable
private fun DetailHeroTopBar(
    title: String,
    collapseFraction: Float,
    isMultiSelectActive: Boolean,
    selectedCount: Int,
    isRemote: Boolean,
    inLibrary: Boolean,
    hasChapters: Boolean,
    backdrop: LayerBackdrop?,
    blurStyle: TopBarBlurStyle,
    onBack: () -> Unit,
    onAction: (ComicDetailAction) -> Unit,
) {
    var showMoreMenu by remember { mutableStateOf(false) }
    val barAlpha = if (isMultiSelectActive) 1f else collapseFraction.coerceIn(0f, 1f)
    val iconBackdropAlpha = ((1f - barAlpha) * 0.42f).coerceIn(0f, 0.42f)

    Box(modifier = Modifier.fillMaxWidth()) {
        if (barAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .alpha(barAlpha),
            ) {
                BlurredBar(backdrop = backdrop, style = blurStyle) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .height(56.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MiuixTheme.colorScheme.surface.copy(alpha = iconBackdropAlpha)),
            ) {
                IconButton(
                    onClick = {
                        if (isMultiSelectActive) {
                            onAction(ComicDetailAction.ClearChapterSelection)
                        } else {
                            onBack()
                        }
                    },
                ) {
                    Icon(
                        imageVector = if (isMultiSelectActive) AppIcons.Close else AppIcons.Back,
                        contentDescription = if (isMultiSelectActive) "退出多选" else "返回",
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isMultiSelectActive) "已选 $selectedCount 章" else title,
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.alpha(if (isMultiSelectActive) 1f else barAlpha),
                )
            }

            if (isMultiSelectActive) {
                TextButton(
                    text = "全选",
                    onClick = { onAction(ComicDetailAction.SelectAllVisibleChapters) },
                )
            } else {
                Box {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MiuixTheme.colorScheme.surface.copy(alpha = iconBackdropAlpha)),
                    ) {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(
                                imageVector = AppIcons.More,
                                contentDescription = "更多",
                            )
                        }
                    }
                    OverlayListPopup(
                        show = showMoreMenu,
                        alignment = PopupPositionProvider.Align.TopEnd,
                        onDismissRequest = { showMoreMenu = false },
                    ) {
                        val menuOptions = buildList {
                            if (isRemote) {
                                add("刷新详情" to ComicDetailAction.RefreshRemoteDetail)
                            }
                            if (hasChapters) {
                                add("多选章节" to ComicDetailAction.StartChapterSelection)
                            }
                            add(
                                (if (inLibrary) "移出书架" else "加入书架") to ComicDetailAction.ToggleInLibrary,
                            )
                        }
                        ListPopupColumn {
                            menuOptions.forEachIndexed { index, (label, action) ->
                                DropdownImpl(
                                    text = label,
                                    optionSize = menuOptions.size,
                                    isSelected = false,
                                    index = index,
                                    onSelectedIndexChange = {
                                        showMoreMenu = false
                                        onAction(action)
                                    },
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
private fun DetailToastCard(message: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = message,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun SyncingMetadataCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            InfiniteProgressIndicator()
            Text(text = "正在同步远程元数据...", style = MiuixTheme.textStyles.footnote1)
        }
    }
}

private fun LazyListScope.detailSectionItem(
    horizontalPadding: Boolean = false,
    content: @Composable () -> Unit,
) {
    item {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (horizontalPadding) Modifier.padding(horizontal = 16.dp) else Modifier)
                .padding(bottom = 12.dp),
        ) {
            content()
        }
    }
}

private fun LazyListScope.chaptersItems(
    media: LibraryMediaRecord,
    state: ComicDetailUiState,
    isRemote: Boolean,
    gridColumns: Int,
    horizontalPadding: Boolean = false,
    onAction: (ComicDetailAction) -> Unit,
    onReadChapter: (mediaId: String, chapterId: String) -> Unit,
) {
    if (state.groups.size > 1) {
        detailSectionItem(horizontalPadding = horizontalPadding) {
            val selectedIdx = state.groups.indexOf(state.selectedGroup).coerceAtLeast(0)
            AdaptiveTabRow(
                tabs = state.groups,
                selectedTabIndex = selectedIdx,
                onTabSelected = { idx -> onAction(ComicDetailAction.SelectGroup(state.groups[idx])) },
                contentPadding = 0.dp,
            )
        }
    }

    item(key = "chapter-group-header") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (horizontalPadding) Modifier.padding(horizontal = 16.dp) else Modifier),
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
        detailSectionItem(horizontalPadding = horizontalPadding) {
            AppEmptyState(
                title = "暂无章节",
                description = if (isRemote) "下拉或点击右上角更多菜单刷新远程详情。" else "未扫描到可读章节。",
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
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (horizontalPadding) Modifier.padding(horizontal = 16.dp) else Modifier),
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
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (horizontalPadding) Modifier.padding(horizontal = 16.dp) else Modifier),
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

private fun LazyListScope.commentsItems(
    state: ComicDetailUiState,
    horizontalPadding: Boolean = false,
    onAction: (ComicDetailAction) -> Unit,
) {
    if (state.canPostComment) {
        detailSectionItem(horizontalPadding = horizontalPadding) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextField(
                        value = state.commentDraft,
                        onValueChange = { onAction(ComicDetailAction.CommentDraftChanged(it)) },
                        label = "发表评论...",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            text = if (state.isPostingComment) "发送中..." else "发送评论",
                            enabled = !state.isPostingComment && state.commentDraft.isNotBlank(),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            onClick = { onAction(ComicDetailAction.SubmitComment) },
                        )
                    }
                }
            }
        }
    }

    if (state.isLoadingComments && state.comments.isEmpty()) {
        detailSectionItem(horizontalPadding = horizontalPadding) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                InfiniteProgressIndicator()
            }
        }
    } else if (state.comments.isEmpty()) {
        detailSectionItem(horizontalPadding = horizontalPadding) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(text = "暂无评论", style = MiuixTheme.textStyles.title4)
                    TextButton(
                        text = "重新加载",
                        onClick = { onAction(ComicDetailAction.LoadComments) },
                    )
                }
            }
        }
    } else {
        items(state.comments, key = { it.id }) { comment ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (horizontalPadding) Modifier.padding(horizontal = 16.dp) else Modifier)
                    .padding(bottom = 12.dp),
            ) {
                CommentCard(
                    comment = comment,
                    onToggleLike = { onAction(ComicDetailAction.ToggleLikeComment(comment)) },
                )
            }
        }

        if (state.commentsHasNext) {
            detailSectionItem(horizontalPadding = horizontalPadding) {
                TextButton(
                    text = if (state.isLoadingComments) "加载中..." else "加载更多评论",
                    enabled = !state.isLoadingComments,
                    onClick = { onAction(ComicDetailAction.LoadMoreComments) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun AssignCategoryDialog(
    show: Boolean,
    categories: List<CategoryRecord>,
    assignedIds: Set<String>,
    onToggleCategory: (String) -> Unit,
    onCreateAndAssign: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var quickName by remember { mutableStateOf("") }
    OverlayDialog(
        show = show,
        title = "选择所属分类",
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
                    label = "新建并勾选分类",
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "添加",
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
                    text = "暂无书架分类，可在上方直接新建。",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(categories, key = { it.id }) { cat ->
                        val checked = cat.id in assignedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleCategory(cat.id) }
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Checkbox(
                                state = if (checked) ToggleableState.On else ToggleableState.Off,
                                onClick = { onToggleCategory(cat.id) },
                            )
                            Text(text = cat.name, style = MiuixTheme.textStyles.body1)
                        }
                    }
                }
            }

            TextButton(
                text = "完成",
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.fillMaxWidth(),
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun ReadingRecordDialog(
    show: Boolean,
    media: LibraryMediaRecord,
    state: ComicDetailUiState,
    onDismiss: () -> Unit,
) {
    val isNovel = media.mediaType == MediaType.NOVEL
    val unit = if (isNovel) "章" else "话"
    val readCount = (media.totalChapters - media.unreadChapters).coerceAtLeast(0L)
    val lastReadMs = maxOf(state.readingRecord.lastSessionAt ?: 0L, media.lastReadAt ?: 0L).takeIf { it > 0L }
    val lastChapter = state.resumeChapter

    OverlayDialog(
        show = show,
        title = "阅读记录",
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ReadingRecordRow(
                label = "累计阅读时长",
                value = formatReadingDuration(state.readingRecord.totalSeconds),
            )
            ReadingRecordRow(
                label = "阅读天数",
                value = "${state.readingRecord.activeDays} 天",
            )
            ReadingRecordRow(
                label = "已读进度",
                value = "$readCount / ${media.totalChapters} $unit",
            )
            if (lastChapter != null && media.lastReadAt != null) {
                ReadingRecordRow(
                    label = "最近章节",
                    value = lastChapter.title,
                )
                if (!isNovel && lastChapter.lastPageRead > 0 && !lastChapter.isRead) {
                    ReadingRecordRow(
                        label = "当前页码",
                        value = "第 ${lastChapter.lastPageRead + 1} 页",
                    )
                }
            }
            ReadingRecordRow(
                label = "最近阅读时间",
                value = lastReadMs?.let(::formatTimestampCompact) ?: "暂无记录",
            )
            Spacer(modifier = Modifier.height(4.dp))
            TextButton(
                text = "关闭",
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.fillMaxWidth(),
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun ReadingRecordRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = value,
                style = MiuixTheme.textStyles.body2,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        HorizontalDivider()
    }
}

private fun formatTimestampCompact(epochMs: Long): String {
    val dt = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(TimeZone.currentSystemDefault())
    val hh = dt.hour.toString().padStart(2, '0')
    val mm = dt.minute.toString().padStart(2, '0')
    return "${dt.date} $hh:$mm"
}

@Composable
private fun CommentCard(
    comment: Comment,
    onToggleLike: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = comment.author,
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.SemiBold,
                )
                comment.likeCount?.let { likes ->
                    TextButton(
                        text = "${if (comment.isLiked == true) "♥" else "♡"} $likes",
                        onClick = onToggleLike,
                    )
                }
            }

            val segments = comment.segments
            if (segments.isNullOrEmpty()) {
                Text(text = comment.content, style = MiuixTheme.textStyles.body2)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    segments.forEach { seg ->
                        when (seg) {
                            is CommentSegment.Text -> {
                                Text(text = seg.text, style = MiuixTheme.textStyles.body2)
                            }
                            is CommentSegment.Link -> {
                                Text(
                                    text = "${seg.text} (${seg.url})",
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.primary,
                                )
                            }
                            is CommentSegment.Spoiler -> {
                                var revealed by remember(comment.id, seg.text) { mutableStateOf(false) }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MiuixTheme.colorScheme.surfaceVariant)
                                        .clickable { revealed = !revealed }
                                        .padding(10.dp),
                                ) {
                                    Text(
                                        text = if (revealed) seg.text else "剧透内容 · 点击展开查看",
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = if (revealed) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            }
                            is CommentSegment.Image -> {
                                AsyncImage(
                                    model = seg.image,
                                    contentDescription = "评论图片",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
