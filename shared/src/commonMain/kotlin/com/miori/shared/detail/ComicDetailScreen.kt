package com.miori.shared.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.MediaItem
import com.miori.core.model.MediaType
import com.miori.core.model.SourceFailure
import com.miori.core.ui.components.AppErrorState
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.effect.rememberBarBackdrop
import com.miori.core.ui.effect.tabrow.AdaptiveTabRow
import com.miori.core.ui.layout.rememberWindowSizeTier
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.MotionTokens
import com.miori.core.ui.theme.rememberContentFade
import com.miori.shared.detail.chapter.MultiSelectActionBar
import com.miori.shared.detail.chapter.chaptersItems
import com.miori.shared.resources.Res
import com.miori.shared.resources.detail_comic_title
import com.miori.shared.resources.detail_load_failure
import com.miori.shared.resources.detail_loading
import com.miori.shared.resources.detail_novel_title
import com.miori.shared.resources.detail_retry
import com.miori.shared.resources.detail_section_chapters
import com.miori.shared.resources.detail_section_comments
import com.miori.shared.resources.detail_section_intro
import com.miori.shared.resources.detail_sign_in_again
import com.miori.shared.ui.WindowSizeTier
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.serialization.json.JsonElement
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
                is ComicDetailEffect.ShowMessage -> toast = getString(effect.resource, *effect.arguments)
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
                title = stringResource(Res.string.detail_load_failure),
                message = error,
                retryLabel = if (recoverWithSignIn == null) stringResource(Res.string.detail_retry) else stringResource(Res.string.detail_sign_in_again),
                onRetry = recoverWithSignIn ?: { onAction(ComicDetailAction.RefreshRemoteDetail) },
            )
        }
    }

    val media = state.media
    val isRemote = media != null && media.sourceId != "local"
    val fallbackTitle = if (media?.mediaType == MediaType.NOVEL) stringResource(Res.string.detail_novel_title) else stringResource(Res.string.detail_comic_title)
    val backdrop = rememberBarBackdrop(enabled = blurStyle != TopBarBlurStyle.OFF)
    val commentsAvailable = state.supportsComments && isRemote

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val tier = rememberWindowSizeTier(maxWidth)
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
                AnimatedVisibility(
                    visible = state.isMultiSelectActive,
                    enter = fadeIn(MotionTokens.tween()),
                    exit = fadeOut(MotionTokens.tween(MotionTokens.durationShort)),
                ) {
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
                            Box(Modifier.padding(AppSpacing.xxl).widthIn(max = AppContentWidth.statusCard).fillMaxWidth()) { failureCard() }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.tight),
                            ) {
                                InfiniteProgressIndicator()
                                Text(text = stringResource(Res.string.detail_loading), style = MiuixTheme.textStyles.body1)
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
                                    bottom = bottomInset + if (state.isMultiSelectActive) floatingInset else AppSpacing.m,
                                ),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.l),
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
                                        .padding(bottom = if (readTarget != null) 84.dp else AppSpacing.l),
                                    verticalArrangement = Arrangement.spacedBy(AppSpacing.tight),
                                ) {
                                    DetailHeroSection(
                                        media = media,
                                        state = state,
                                        isRemote = isRemote,
                                        expanded = true,
                                    )
                                    Column(
                                        modifier = Modifier.padding(horizontal = AppSpacing.l),
                                        verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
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
                                            .padding(end = AppSpacing.l, bottom = AppSpacing.m),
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
                            val sectionAlpha = rememberContentFade(rightSection)
                            val sectionModifier = Modifier.graphicsLayer { alpha = sectionAlpha.value }
                            LazyColumn(
                                state = expandedRightListState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .appVerticalScroll(),
                                overscrollEffect = null,
                                contentPadding = PaddingValues(
                                    start = AppSpacing.xs,
                                    end = AppSpacing.l,
                                    top = innerPadding.calculateTopPadding() + 68.dp,
                                    bottom = AppSpacing.xxl,
                                ),
                            ) {
                                if (commentsAvailable) {
                                    detailSectionItem {
                                        val rightTabs = listOf(DetailSectionTab.CHAPTERS, DetailSectionTab.COMMENTS)
                                        AdaptiveTabRow(
                                            tabs = rightTabs.map { it.localizedTitle },
                                            selectedTabIndex = rightTabs.indexOf(rightSection).coerceAtLeast(0),
                                            onTabSelected = { idx ->
                                                onAction(ComicDetailAction.SelectSection(rightTabs[idx]))
                                            },
                                            contentPadding = AppSpacing.none,
                                        )
                                    }
                                }
                                if (rightSection == DetailSectionTab.COMMENTS) {
                                    commentsItems(state = state, onAction = onAction, modifier = sectionModifier)
                                } else {
                                    chaptersItems(
                                        media = media,
                                        state = state,
                                        isRemote = isRemote,
                                        gridColumns = gridColumns,
                                        onAction = onAction,
                                        onReadChapter = onReadChapter,
                                        modifier = sectionModifier,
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
                        val sectionAlpha = rememberContentFade(activeTab)
                        val sectionModifier = Modifier.graphicsLayer { alpha = sectionAlpha.value }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = bottomInset + if (hasFloatingControls) floatingInset else AppSpacing.none),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            LazyColumn(
                                state = compactListState,
                                modifier = Modifier
                                    .then(if (tier == WindowSizeTier.MEDIUM) Modifier.widthIn(max = AppContentWidth.profile) else Modifier)
                                    .fillMaxSize()
                                    .appVerticalScroll(),
                                overscrollEffect = null,
                                contentPadding = PaddingValues(bottom = AppSpacing.xxl),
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
                                        modifier = Modifier.padding(horizontal = AppSpacing.l),
                                        verticalArrangement = Arrangement.spacedBy(AppSpacing.tight),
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
                                    Box(modifier = Modifier.padding(horizontal = AppSpacing.l, vertical = AppSpacing.tight)) {
                                        AdaptiveTabRow(
                                            tabs = visibleTabs.map { it.localizedTitle },
                                            selectedTabIndex = visibleTabs.indexOf(activeTab).coerceAtLeast(0),
                                            onTabSelected = { idx ->
                                                onAction(ComicDetailAction.SelectSection(visibleTabs[idx]))
                                            },
                                            contentPadding = AppSpacing.none,
                                        )
                                    }
                                }

                                when (activeTab) {
                                    DetailSectionTab.INTRO -> {
                                        item(key = "intro-content") {
                                            Box(modifier = sectionModifier.padding(horizontal = AppSpacing.l)) {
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
                                            modifier = sectionModifier,
                                        )
                                    }

                                    DetailSectionTab.COMMENTS -> {
                                        commentsItems(
                                            state = state,
                                            horizontalPadding = true,
                                            onAction = onAction,
                                            modifier = sectionModifier,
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

internal fun LazyListScope.detailSectionItem(
    horizontalPadding: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    item {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .then(if (horizontalPadding) Modifier.padding(horizontal = AppSpacing.l) else Modifier)
                .padding(bottom = AppSpacing.m),
        ) {
            content()
        }
    }
}

private val DetailSectionTab.localizedTitle: String
    @Composable get() = stringResource(
        when (this) {
            DetailSectionTab.INTRO -> Res.string.detail_section_intro
            DetailSectionTab.CHAPTERS -> Res.string.detail_section_chapters
            DetailSectionTab.COMMENTS -> Res.string.detail_section_comments
        },
    )
