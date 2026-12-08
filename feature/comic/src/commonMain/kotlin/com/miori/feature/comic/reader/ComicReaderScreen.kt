package com.miori.feature.comic.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isBackPressed
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isForwardPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.github.panpf.zoomimage.CoilZoomAsyncImage
import com.github.panpf.zoomimage.rememberCoilZoomState
import com.miori.core.database.repository.ReaderBackground
import com.miori.core.database.repository.ReaderScaleType
import com.miori.core.database.repository.ReadingMode
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.ImageTransform
import com.miori.core.ui.components.ObserveReaderPosition
import com.miori.core.ui.effect.rememberBarBackdrop
import com.miori.core.ui.layout.WindowBreakpoints
import com.miori.core.ui.layout.rememberBreakpointReached
import com.miori.core.ui.reader.KeepScreenOnEffect
import com.miori.core.ui.reader.ReaderChapterDrawer
import com.miori.core.ui.reader.ReaderCommentsDrawer
import com.miori.core.ui.reader.ReaderErrorCard
import com.miori.core.ui.reader.ReaderIncognitoPill
import com.miori.core.ui.reader.ReaderLoadingOverlay
import com.miori.core.ui.reader.ReaderToastPill
import com.miori.core.ui.reader.ReaderTopHudBar
import com.miori.core.ui.reader.VolumeKeyDirection
import com.miori.core.ui.reader.VolumeKeyEventBus
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.MotionTokens
import com.miori.core.ui.theme.rememberReaderChrome
import com.miori.feature.comic.local.CroppedLocalPageModel
import com.miori.feature.comic.resources.Res
import com.miori.feature.comic.resources.comic_chapter_comments
import com.miori.feature.comic.resources.comic_chapter_current
import com.miori.feature.comic.resources.comic_chapter_last_page
import com.miori.feature.comic.resources.comic_chapter_page_count
import com.miori.feature.comic.resources.comic_chapter_read
import com.miori.feature.comic.resources.comic_error_title
import com.miori.feature.comic.resources.comic_incognito_badge
import com.miori.feature.comic.resources.comic_incognito_notice
import com.miori.feature.comic.resources.comic_last_chapter_banner
import com.miori.feature.comic.resources.comic_loading
import com.miori.feature.comic.resources.comic_next_chapter_banner
import com.miori.feature.comic.resources.comic_page_badge
import com.miori.feature.comic.resources.comic_page_number
import com.miori.feature.comic.resources.comic_page_parse_failed
import com.miori.feature.comic.resources.comic_page_parsing
import com.miori.feature.comic.resources.comic_page_retry_parse
import com.miori.feature.comic.resources.comic_previous_chapter_banner
import com.miori.feature.comic.resources.comic_reading_settings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ComicReaderScreen(
    state: ComicReaderState,
    effects: Flow<ComicReaderEffect>,
    onAction: (ComicReaderAction) -> Unit,
    onBack: () -> Unit,
    onToggleFullscreen: (() -> Unit)? = null,
    blurStyle: TopBarBlurStyle = TopBarBlurStyle.GAUSSIAN,
) {
    KeepScreenOnEffect(enabled = state.preferences.keepScreenOn)

    DisposableEffect(state.preferences.volumeKeyPaging) {
        VolumeKeyEventBus.isIntercepting = state.preferences.volumeKeyPaging
        onDispose {
            VolumeKeyEventBus.isIntercepting = false
        }
    }

    LaunchedEffect(state.preferences.volumeKeyPaging) {
        if (!state.preferences.volumeKeyPaging) return@LaunchedEffect
        VolumeKeyEventBus.events.collect { dir ->
            when (dir) {
                VolumeKeyDirection.UP -> onAction(ComicReaderAction.PrevPage)
                VolumeKeyDirection.DOWN -> onAction(ComicReaderAction.NextPage)
            }
        }
    }

    var toastMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effects) {
        effects.collectLatest { effect ->
            when (effect) {
                is ComicReaderEffect.ShowMessage -> toastMessage = getString(effect.resource, *effect.arguments)
            }
        }
    }
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2200)
            toastMessage = null
        }
    }

    // Lookahead preloading of neighboring resolved pages via Coil 3
    val platformContext = LocalPlatformContext.current
    LaunchedEffect(state.currentPageIndex, state.pages, state.preferences.preloadPages, state.preferences.autoCropBorders) {
        if (state.pages.isEmpty()) return@LaunchedEffect
        val imageLoader = SingletonImageLoader.get(platformContext)
        val start = (state.currentPageIndex - 1).coerceAtLeast(0)
        val end = (state.currentPageIndex + state.preferences.preloadPages).coerceAtMost(state.pages.lastIndex)
        for (i in start..end) {
            val model = resolveCoilModel(state.pages[i], state.preferences.autoCropBorders) ?: continue
            if (i != state.currentPageIndex) {
                imageLoader.enqueue(
                    ImageRequest.Builder(platformContext)
                        .data(model)
                        .build(),
                )
            }
        }
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val bgColor = when (state.preferences.background) {
        ReaderBackground.BLACK -> Color.Black
        ReaderBackground.DARK_GRAY -> Color(0xFF1A1B1E)
        ReaderBackground.WHITE -> Color.White
        ReaderBackground.SYSTEM -> MiuixTheme.colorScheme.background
    }
    val readerBackdrop = rememberBarBackdrop(enabled = blurStyle != TopBarBlurStyle.OFF)
    val readerChrome = rememberReaderChrome(state.preferences.background)
    val hudBarColor = if (readerBackdrop != null && blurStyle != TopBarBlurStyle.OFF) {
        Color.Transparent
    } else {
        readerChrome.barSurface.copy(alpha = 0.94f)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.Escape -> {
                        if (state.activePageMenuIndex != null) {
                            onAction(ComicReaderAction.OpenPageMenu(null))
                        } else if (state.showSettingsSheet || state.showChapterDrawer || state.showCommentsDrawer || state.showHud) {
                            onAction(ComicReaderAction.HideHud)
                        } else {
                            onBack()
                        }
                        true
                    }
                    Key.M -> {
                        onAction(ComicReaderAction.ToggleHud)
                        true
                    }
                    Key.F11 -> {
                        onToggleFullscreen?.invoke()
                        onToggleFullscreen != null
                    }
                    Key.DirectionRight -> {
                        val isRtl = state.preferences.readingMode == ReadingMode.RTL
                        onAction(if (isRtl) ComicReaderAction.PrevPage else ComicReaderAction.NextPage)
                        true
                    }
                    Key.DirectionLeft -> {
                        val isRtl = state.preferences.readingMode == ReadingMode.RTL
                        onAction(if (isRtl) ComicReaderAction.NextPage else ComicReaderAction.PrevPage)
                        true
                    }
                    Key.Spacebar, Key.PageDown, Key.DirectionDown -> {
                        onAction(ComicReaderAction.NextPage)
                        true
                    }
                    Key.PageUp, Key.DirectionUp -> {
                        onAction(ComicReaderAction.PrevPage)
                        true
                    }
                    else -> false
                }
            }
            .pointerInput(state.preferences.readingMode, state.currentPageIndex) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Press -> {
                                if (event.buttons.isBackPressed) {
                                    onBack()
                                    event.changes.forEach { it.consume() }
                                } else if (event.buttons.isForwardPressed) {
                                    onAction(ComicReaderAction.NextChapter)
                                    event.changes.forEach { it.consume() }
                                } else if (event.buttons.isSecondaryPressed) {
                                    onAction(ComicReaderAction.OpenPageMenu(state.currentPageIndex))
                                    event.changes.forEach { it.consume() }
                                }
                            }
                            PointerEventType.Scroll -> {
                                if (state.preferences.readingMode != ReadingMode.WEBTOON &&
                                    !event.keyboardModifiers.isCtrlPressed
                                ) {
                                    val deltaY = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                                    if (deltaY > 0.1f) {
                                        onAction(ComicReaderAction.NextPage)
                                        event.changes.forEach { it.consume() }
                                    } else if (deltaY < -0.1f) {
                                        onAction(ComicReaderAction.PrevPage)
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            },
    ) {
        val isWide = rememberBreakpointReached(maxWidth, WindowBreakpoints.ReaderControls)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (readerBackdrop != null) Modifier.layerBackdrop(readerBackdrop) else Modifier)
                .background(bgColor),
        ) {
            when {
                state.isLoading -> {
                    ReaderLoadingOverlay(
                        isLoading = true,
                        message = stringResource(Res.string.comic_loading),
                        contentColor = if (state.preferences.background == ReaderBackground.WHITE) Color.Black else Color.White,
                    )
                }
                state.error != null -> {
                    ReaderErrorCard(
                        title = stringResource(Res.string.comic_error_title),
                        message = state.error,
                        onBack = onBack,
                        onRetry = { onAction(ComicReaderAction.ReloadChapter) },
                    )
                }
                else -> {
                    ReaderViewport(
                        state = state,
                        onAction = onAction,
                    )
                }
            }
        }

        // Custom brightness dim scrim filter
        if (state.preferences.brightnessDim > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = state.preferences.brightnessDim.coerceIn(0f, 0.85f))),
            )
        }

        ReaderIncognitoPill(
            visible = state.isIncognito && state.showHud,
            text = stringResource(Res.string.comic_incognito_notice),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp),
        )

        // Subtle Page Number Indicator when HUD is hidden
        if (!state.showHud && state.preferences.showPageNumber && state.totalPages > 0 && !state.isLoading) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(AppSpacing.inset)
                    .clip(RoundedCornerShape(AppRadius.chip))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = AppSpacing.tight, vertical = AppSpacing.xs),
            ) {
                val badgeText = stringResource(
                    if (state.isIncognito) Res.string.comic_incognito_badge else Res.string.comic_page_badge,
                    state.currentPageIndex + 1,
                    state.totalPages,
                )
                Text(
                    text = badgeText,
                    color = Color.White,
                    style = MiuixTheme.textStyles.footnote1,
                )
            }
        }

        ReaderToastPill(
            message = toastMessage,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 96.dp),
        )

        ReaderTopHudBar(
            visible = state.showHud,
            title = state.mediaTitle,
            subtitle = state.currentChapter?.title.orEmpty(),
            isRemoteMedia = state.isRemoteMedia,
            backdrop = readerBackdrop,
            blurStyle = blurStyle,
            hudBarColor = hudBarColor,
            onBack = onBack,
            onOpenComments = { onAction(ComicReaderAction.ToggleCommentsDrawer) },
            onOpenChapters = { onAction(ComicReaderAction.ToggleChapterDrawer) },
            onOpenSettings = { onAction(ComicReaderAction.ToggleSettingsSheet) },
            settingsContentDescription = stringResource(Res.string.comic_reading_settings),
            modifier = Modifier.align(Alignment.TopCenter),
            chrome = readerChrome,
        )

        AnimatedVisibility(
            visible = state.showHud && state.totalPages > 0,
            enter = fadeIn(MotionTokens.tween()) + slideInVertically(MotionTokens.tween()) { it },
            exit = fadeOut(MotionTokens.tween(MotionTokens.durationShort)) + slideOutVertically(MotionTokens.tween()) { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            ComicBottomHud(
                state = state,
                backdrop = readerBackdrop,
                blurStyle = blurStyle,
                chrome = readerChrome,
                onAction = onAction,
            )
        }

        ComicSettingsPanel(
            visible = state.showSettingsSheet,
            isWide = isWide,
            state = state,
            onAction = onAction,
        )

        ReaderChapterDrawer(
            visible = state.showChapterDrawer,
            chapters = state.chapters,
            currentIndex = state.currentChapterIndex,
            onSelect = { onAction(ComicReaderAction.SelectChapter(it.id)) },
            onDismiss = { onAction(ComicReaderAction.ToggleChapterDrawer) },
            statusLabel = { ch, isCurrent ->
                when {
                    isCurrent -> stringResource(Res.string.comic_chapter_current)
                    ch.isRead -> stringResource(Res.string.comic_chapter_read)
                    ch.lastPageRead > 0 -> stringResource(Res.string.comic_chapter_last_page, ch.lastPageRead + 1)
                    else -> stringResource(Res.string.comic_chapter_page_count, ch.pageCount)
                }
            },
        )

        ReaderCommentsDrawer(
            visible = state.showCommentsDrawer,
            title = stringResource(Res.string.comic_chapter_comments),
            chapterTitle = state.currentChapter?.title.orEmpty(),
            comments = state.chapterComments,
            isLoading = state.isLoadingComments,
            error = state.commentsError,
            onRefresh = { onAction(ComicReaderAction.RefreshComments) },
            onDismiss = { onAction(ComicReaderAction.ToggleCommentsDrawer) },
        )

        ComicPageActionDialog(
            pageIndex = state.activePageMenuIndex,
            doublePageEnabled = state.preferences.doublePageMode,
            autoCropEnabled = state.preferences.autoCropBorders,
            onSave = { onAction(ComicReaderAction.SavePage(it)) },
            onShare = { onAction(ComicReaderAction.SharePage(it)) },
            onToggleDoublePage = {
                onAction(ComicReaderAction.UpdateDoublePageMode(!state.preferences.doublePageMode))
                onAction(ComicReaderAction.OpenPageMenu(null))
            },
            onToggleAutoCrop = {
                onAction(ComicReaderAction.UpdateAutoCropBorders(!state.preferences.autoCropBorders))
                onAction(ComicReaderAction.OpenPageMenu(null))
            },
            onDismiss = { onAction(ComicReaderAction.OpenPageMenu(null)) },
        )
    }
}

private fun resolveCoilModel(item: ReaderPageItem, autoCrop: Boolean): Any? {
    if (!autoCrop) return item.coilModel
    return when (item) {
        is ReaderPageItem.Local -> CroppedLocalPageModel(item.source)
        is ReaderPageItem.RemoteDirect -> item.request.copy(
            transforms = item.request.transforms + ImageTransform.AutoCropBorders(),
        )
        is ReaderPageItem.RemoteLazy -> item.resolved?.let { req ->
            req.copy(transforms = req.transforms + ImageTransform.AutoCropBorders())
        }
    }
}

@Composable
private fun ReaderViewport(
    state: ComicReaderState,
    onAction: (ComicReaderAction) -> Unit,
) {
    val contentScale = when (state.preferences.scaleType) {
        ReaderScaleType.FIT_SCREEN -> ContentScale.Fit
        ReaderScaleType.FIT_WIDTH -> ContentScale.FillWidth
        ReaderScaleType.FIT_HEIGHT -> ContentScale.FillHeight
        ReaderScaleType.ORIGINAL -> ContentScale.None
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val chapterId = state.currentChapter?.id
        val density = LocalDensity.current
        val viewportWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val viewportHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        val handleTap: (Float, Float) -> Unit = { xPx, yPx ->
            if (state.showSettingsSheet || state.showChapterDrawer || state.showCommentsDrawer || state.activePageMenuIndex != null) {
                onAction(ComicReaderAction.HideHud)
            } else {
                val action = TapZoneResolver.resolve(
                    nx = (xPx / viewportWidthPx).coerceIn(0f, 1f),
                    ny = (yPx / viewportHeightPx).coerceIn(0f, 1f),
                    tapZoneMode = state.preferences.tapZoneMode,
                    readingMode = state.preferences.readingMode,
                )
                when (action) {
                    TapAction.PREV_PAGE -> onAction(ComicReaderAction.PrevPage)
                    TapAction.NEXT_PAGE -> onAction(ComicReaderAction.NextPage)
                    TapAction.TOGGLE_HUD -> onAction(ComicReaderAction.ToggleHud)
                }
            }
        }

        when (state.preferences.readingMode) {
            ReadingMode.LTR, ReadingMode.RTL -> {
                val isRtl = state.preferences.readingMode == ReadingMode.RTL
                if (state.preferences.doublePageMode) {
                    val spreads = remember(state.pages.size, state.widePageIndices, isRtl) {
                        DoublePagePlanner.planSpreads(state.pages.size, state.widePageIndices, isRtl)
                    }
                    val targetSpreadIndex = remember(spreads, state.currentPageIndex) {
                        DoublePagePlanner.spreadIndexForPage(spreads, state.currentPageIndex)
                    }
                    val pagerState = rememberPagerState(
                        initialPage = targetSpreadIndex.coerceIn(0, (spreads.size - 1).coerceAtLeast(0)),
                        pageCount = { spreads.size },
                    )
                    ObserveComicPager(
                        pagerState, chapterId, targetSpreadIndex, constraints, spreads.size, spreads,
                    ) { page -> onAction(ComicReaderAction.PageChanged(page, chapterId)) }

                    HorizontalPager(
                        state = pagerState,
                        reverseLayout = isRtl,
                        beyondViewportPageCount = 1,
                        modifier = Modifier.fillMaxSize(),
                    ) { spreadIndex ->
                        val spread = spreads[spreadIndex]
                        when (spread) {
                            is ReaderSpread.Single -> {
                                ReaderPageSlot(
                                    item = state.pages[spread.pageIndex],
                                    autoCrop = state.preferences.autoCropBorders,
                                    contentScale = contentScale,
                                    webtoonMode = false,
                                    modifier = Modifier.fillMaxSize(),
                                    onTap = handleTap,
                                    onLongPress = { onAction(ComicReaderAction.OpenPageMenu(spread.pageIndex)) },
                                    onImageSize = { w, h ->
                                        onAction(ComicReaderAction.ReportPageSize(spread.pageIndex, w, h))
                                    },
                                    onRetry = { onAction(ComicReaderAction.RetryPage(spread.pageIndex)) },
                                )
                            }
                            is ReaderSpread.Pair -> {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ReaderPageSlot(
                                        item = state.pages[spread.leftPageIndex],
                                        autoCrop = state.preferences.autoCropBorders,
                                        contentScale = ContentScale.Fit,
                                        webtoonMode = false,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        onTap = handleTap,
                                        onLongPress = { onAction(ComicReaderAction.OpenPageMenu(spread.leftPageIndex)) },
                                        onImageSize = { w, h ->
                                            onAction(ComicReaderAction.ReportPageSize(spread.leftPageIndex, w, h))
                                        },
                                        onRetry = { onAction(ComicReaderAction.RetryPage(spread.leftPageIndex)) },
                                    )
                                    ReaderPageSlot(
                                        item = state.pages[spread.rightPageIndex],
                                        autoCrop = state.preferences.autoCropBorders,
                                        contentScale = ContentScale.Fit,
                                        webtoonMode = false,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        onTap = handleTap,
                                        onLongPress = { onAction(ComicReaderAction.OpenPageMenu(spread.rightPageIndex)) },
                                        onImageSize = { w, h ->
                                            onAction(ComicReaderAction.ReportPageSize(spread.rightPageIndex, w, h))
                                        },
                                        onRetry = { onAction(ComicReaderAction.RetryPage(spread.rightPageIndex)) },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val pagerState = rememberPagerState(
                        initialPage = state.currentPageIndex.coerceIn(0, (state.pages.size - 1).coerceAtLeast(0)),
                        pageCount = { state.pages.size },
                    )
                    ObserveComicPager(pagerState, chapterId, state.currentPageIndex, constraints, state.pages.size) {
                        page -> onAction(ComicReaderAction.PageChanged(page, chapterId))
                    }

                    HorizontalPager(
                        state = pagerState,
                        reverseLayout = isRtl,
                        beyondViewportPageCount = 1,
                        modifier = Modifier.fillMaxSize(),
                    ) { pageIndex ->
                        ReaderPageSlot(
                            item = state.pages[pageIndex],
                            autoCrop = state.preferences.autoCropBorders,
                            contentScale = contentScale,
                            webtoonMode = false,
                            modifier = Modifier.fillMaxSize(),
                            onTap = handleTap,
                            onLongPress = { onAction(ComicReaderAction.OpenPageMenu(pageIndex)) },
                            onImageSize = { w, h -> onAction(ComicReaderAction.ReportPageSize(pageIndex, w, h)) },
                            onRetry = { onAction(ComicReaderAction.RetryPage(pageIndex)) },
                        )
                    }
                }
            }

            ReadingMode.VERTICAL_PAGER -> {
                val pagerState = rememberPagerState(
                    initialPage = state.currentPageIndex.coerceIn(0, (state.pages.size - 1).coerceAtLeast(0)),
                    pageCount = { state.pages.size },
                )
                ObserveComicPager(pagerState, chapterId, state.currentPageIndex, constraints, state.pages.size) {
                    page -> onAction(ComicReaderAction.PageChanged(page, chapterId))
                }

                VerticalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize(),
                ) { pageIndex ->
                    ReaderPageSlot(
                        item = state.pages[pageIndex],
                        autoCrop = state.preferences.autoCropBorders,
                        contentScale = contentScale,
                        webtoonMode = false,
                        modifier = Modifier.fillMaxSize(),
                        onTap = handleTap,
                        onLongPress = { onAction(ComicReaderAction.OpenPageMenu(pageIndex)) },
                        onImageSize = { w, h -> onAction(ComicReaderAction.ReportPageSize(pageIndex, w, h)) },
                        onRetry = { onAction(ComicReaderAction.RetryPage(pageIndex)) },
                    )
                }
            }

            ReadingMode.WEBTOON -> {
                val firstPageItem = if (state.hasPrevChapter) 1 else 0
                val targetItem = state.currentPageIndex + firstPageItem
                val listState = rememberLazyListState(initialFirstVisibleItemIndex = targetItem)
                ObserveReaderPosition(
                    listState, chapterId, targetItem, constraints, state.preferences.webtoonPaddingDp, state.pages.size,
                    restore = {
                        if (listState.firstVisibleItemIndex != targetItem) listState.scrollToItem(targetItem)
                    },
                    settledPosition = {
                        val page = listState.firstVisibleItemIndex - firstPageItem
                        page.takeIf { !listState.isScrollInProgress && it in state.pages.indices }
                    },
                    onSettled = { onAction(ComicReaderAction.PageChanged(it, chapterId)) },
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = state.preferences.webtoonPaddingDp.dp)
                        .pointerInput(state.preferences.tapZoneMode) {
                            detectTapGestures(
                                onTap = { offset -> handleTap(offset.x, offset.y) },
                                onLongPress = { onAction(ComicReaderAction.OpenPageMenu(state.currentPageIndex)) },
                            )
                        },
                ) {
                    if (state.hasPrevChapter) {
                        item(key = "prev_chapter_banner") {
                            ChapterTransitionBanner(
                                label = stringResource(Res.string.comic_previous_chapter_banner, state.chapters[state.currentChapterIndex - 1].title),
                                onClick = { onAction(ComicReaderAction.PrevChapter) },
                            )
                        }
                    }

                    itemsIndexed(
                        items = state.pages,
                        key = { index, item -> "$index:${item.index}" },
                    ) { index, pageItem ->
                        ReaderPageSlot(
                            item = pageItem,
                            autoCrop = state.preferences.autoCropBorders,
                            contentScale = ContentScale.FillWidth,
                            webtoonMode = true,
                            modifier = Modifier.fillMaxWidth(),
                            onTap = handleTap,
                            onLongPress = { onAction(ComicReaderAction.OpenPageMenu(index)) },
                            onImageSize = { w, h -> onAction(ComicReaderAction.ReportPageSize(index, w, h)) },
                            onRetry = { onAction(ComicReaderAction.RetryPage(index)) },
                        )
                    }

                    item(key = "next_chapter_banner") {
                        ChapterTransitionBanner(
                            label = if (state.hasNextChapter) {
                                stringResource(Res.string.comic_next_chapter_banner, state.chapters[state.currentChapterIndex + 1].title)
                            } else {
                                stringResource(Res.string.comic_last_chapter_banner)
                            },
                            enabled = state.hasNextChapter,
                            onClick = {
                                if (state.hasNextChapter) {
                                    onAction(ComicReaderAction.NextChapter)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ObserveComicPager(
    pagerState: PagerState,
    chapterId: String?,
    targetPage: Int,
    viewport: Constraints,
    pageCount: Int,
    spreads: List<ReaderSpread>? = null,
    onSettled: (Int) -> Unit,
) {
    ObserveReaderPosition(
        pagerState, chapterId, targetPage, viewport, pageCount, spreads,
        restore = {
            if (targetPage in 0 until pageCount && (pagerState.settledPage != targetPage || pagerState.isScrollInProgress)) {
                pagerState.scrollToPage(targetPage)
            }
        },
        settledPosition = {
            val index = pagerState.settledPage
            if (pagerState.isScrollInProgress || index !in 0 until pageCount) null
            else if (spreads != null) spreads[index].primaryPageIndex else index
        },
        onSettled = onSettled,
    )
}

@Composable
private fun ReaderPageSlot(
    item: ReaderPageItem,
    autoCrop: Boolean,
    contentScale: ContentScale,
    webtoonMode: Boolean,
    modifier: Modifier = Modifier,
    onTap: (Float, Float) -> Unit,
    onLongPress: () -> Unit,
    onImageSize: (Int, Int) -> Unit,
    onRetry: () -> Unit,
) {
    val retryNonce = when (item) {
        is ReaderPageItem.RemoteDirect -> item.retryNonce
        is ReaderPageItem.RemoteLazy -> item.attempt
        is ReaderPageItem.Local -> 0
    }
    val model = resolveCoilModel(item, autoCrop)
    when {
        model != null -> {
            key(item.index, retryNonce, model) {
                if (webtoonMode) {
                    AsyncImage(
                        model = model,
                        contentDescription = stringResource(Res.string.comic_page_number, item.index + 1),
                        contentScale = contentScale,
                        onSuccess = { success ->
                            val img = success.result.image
                            onImageSize(img.width, img.height)
                        },
                        modifier = modifier,
                    )
                } else {
                    val zoomState = rememberCoilZoomState()
                    CoilZoomAsyncImage(
                        model = model,
                        contentDescription = stringResource(Res.string.comic_page_number, item.index + 1),
                        zoomState = zoomState,
                        contentScale = contentScale,
                        onSuccess = { success ->
                            val img = success.result.image
                            onImageSize(img.width, img.height)
                        },
                        modifier = modifier,
                        onTap = { offset -> onTap(offset.x, offset.y) },
                        onLongPress = { onLongPress() },
                    )
                }
            }
        }
        item is ReaderPageItem.RemoteLazy && item.error != null -> {
            Box(
                modifier = modifier
                    .then(if (webtoonMode) Modifier.height(260.dp) else Modifier)
                    .padding(AppSpacing.xxl),
                contentAlignment = Alignment.Center,
            ) {
                Card(modifier = Modifier.widthIn(max = AppContentWidth.readerDialog).fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(AppSpacing.l),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.tight),
                    ) {
                        Text(text = stringResource(Res.string.comic_page_parse_failed, item.index + 1), style = MiuixTheme.textStyles.title4)
                        Text(
                            text = item.error,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        TextButton(
                            text = stringResource(Res.string.comic_page_retry_parse, item.attempt + 1),
                            onClick = onRetry,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        else -> {
            Box(
                modifier = modifier.then(if (webtoonMode) Modifier.height(260.dp) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.tight),
                ) {
                    InfiniteProgressIndicator()
                    Text(
                        text = stringResource(Res.string.comic_page_parsing, item.index + 1),
                        color = Color.White,
                        style = MiuixTheme.textStyles.footnote1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChapterTransitionBanner(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.xxl, vertical = AppSpacing.section),
        contentAlignment = Alignment.Center,
    ) {
        TextButton(
            text = label,
            onClick = onClick,
            enabled = enabled,
            colors = if (enabled) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
