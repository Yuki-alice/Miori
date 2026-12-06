package com.miori.feature.comic.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.github.panpf.zoomimage.CoilZoomAsyncImage
import com.github.panpf.zoomimage.rememberCoilZoomState
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.ReaderBackground
import com.miori.core.database.repository.ReaderScaleType
import com.miori.core.database.repository.ReadingMode
import com.miori.core.database.repository.TapZoneMode
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.Comment
import com.miori.core.model.CommentSegment
import com.miori.core.model.ImageTransform
import com.miori.core.ui.effect.BlurredBar
import com.miori.core.ui.effect.ContinuousGlassBottomBar
import com.miori.core.ui.effect.rememberBarBackdrop
import com.miori.core.ui.theme.AppTheme
import com.miori.feature.comic.local.CroppedLocalPageModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Hide
import top.yukonga.miuix.kmp.icon.extended.ListView
import top.yukonga.miuix.kmp.icon.extended.Messages
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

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
                is ComicReaderEffect.ShowMessage -> toastMessage = effect.text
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
    val hudBarColor = if (readerBackdrop != null && blurStyle != TopBarBlurStyle.OFF) {
        Color.Transparent
    } else {
        MiuixTheme.colorScheme.surface.copy(alpha = 0.94f)
    }

    Box(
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (readerBackdrop != null) Modifier.layerBackdrop(readerBackdrop) else Modifier)
                .background(bgColor),
        ) {
            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            InfiniteProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "正在加载章节...",
                                color = if (state.preferences.background == ReaderBackground.WHITE) Color.Black else Color.White,
                                style = MiuixTheme.textStyles.body2,
                            )
                        }
                    }
                }
                state.error != null -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Card(modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(text = "无法打开章节", style = MiuixTheme.textStyles.title4)
                                Text(text = state.error, style = MiuixTheme.textStyles.body2)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    TextButton(
                                        text = "返回",
                                        onClick = onBack,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        text = "重试",
                                        onClick = { onAction(ComicReaderAction.ReloadChapter) },
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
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

        // Incognito banner pill when HUD is open or reading starts
        if (state.isIncognito && state.showHud) {
            Surface(
                color = MiuixTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 64.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Hide,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "无痕模式：不记录历史与进度",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }

        // Subtle Page Number Indicator when HUD is hidden
        if (!state.showHud && state.preferences.showPageNumber && state.totalPages > 0 && !state.isLoading) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(14.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                val badgeText = buildString {
                    append("${state.currentPageIndex + 1} / ${state.totalPages}")
                    if (state.isIncognito) append(" · 无痕")
                }
                Text(
                    text = badgeText,
                    color = Color.White,
                    style = MiuixTheme.textStyles.footnote1,
                )
            }
        }

        // Toast pill
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 96.dp),
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.82f),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(
                    text = toastMessage.orEmpty(),
                    color = Color.White,
                    style = MiuixTheme.textStyles.body2,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        // Top HUD Bar
        AnimatedVisibility(
            visible = state.showHud,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            BlurredBar(
                backdrop = readerBackdrop,
                style = blurStyle,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SmallTopAppBar(
                        title = state.mediaTitle,
                        color = hudBarColor,
                        subtitle = state.currentChapter?.title.orEmpty(),
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(imageVector = MiuixIcons.Back, contentDescription = "返回")
                            }
                        },
                        actions = {
                            if (state.isRemoteMedia) {
                                IconButton(onClick = { onAction(ComicReaderAction.ToggleCommentsDrawer) }) {
                                    Icon(imageVector = MiuixIcons.Messages, contentDescription = "章节评论")
                                }
                            }
                            IconButton(onClick = { onAction(ComicReaderAction.ToggleChapterDrawer) }) {
                                Icon(imageVector = MiuixIcons.ListView, contentDescription = "章节目录")
                            }
                            IconButton(onClick = { onAction(ComicReaderAction.ToggleSettingsSheet) }) {
                                Icon(imageVector = MiuixIcons.Tune, contentDescription = "阅读设置")
                            }
                        },
                    )
                    HorizontalDivider(color = AppTheme.semantic.dividerSubtle)
                }
            }
        }

        // Bottom HUD Bar
        AnimatedVisibility(
            visible = state.showHud && state.totalPages > 0,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            ReaderBottomHud(
                state = state,
                backdrop = readerBackdrop,
                blurStyle = blurStyle,
                onAction = onAction,
            )
        }

        // Reader Settings Overlay Sheet
        AnimatedVisibility(
            visible = state.showSettingsSheet,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            ReaderSettingsOverlay(state = state, onAction = onAction)
        }

        // Chapter Drawer Overlay
        AnimatedVisibility(
            visible = state.showChapterDrawer,
            enter = fadeIn() + slideInHorizontally { it },
            exit = fadeOut() + slideOutHorizontally { it },
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            ReaderChapterDrawer(
                chapters = state.chapters,
                currentIndex = state.currentChapterIndex,
                onSelect = { onAction(ComicReaderAction.SelectChapter(it.id)) },
                onDismiss = { onAction(ComicReaderAction.ToggleChapterDrawer) },
            )
        }

        // In-Reader Chapter Comments Drawer Overlay
        AnimatedVisibility(
            visible = state.showCommentsDrawer,
            enter = fadeIn() + slideInHorizontally { it },
            exit = fadeOut() + slideOutHorizontally { it },
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            ReaderChapterCommentsDrawer(
                chapterTitle = state.currentChapter?.title.orEmpty(),
                comments = state.chapterComments,
                isLoading = state.isLoadingComments,
                error = state.commentsError,
                onRefresh = { onAction(ComicReaderAction.RefreshComments) },
                onDismiss = { onAction(ComicReaderAction.ToggleCommentsDrawer) },
            )
        }

        // Page Context / Long-press Menu Overlay
        state.activePageMenuIndex?.let { targetIndex ->
            PageActionMenuDialog(
                pageIndex = targetIndex,
                doublePageEnabled = state.preferences.doublePageMode,
                autoCropEnabled = state.preferences.autoCropBorders,
                onSave = { onAction(ComicReaderAction.SavePage(targetIndex)) },
                onShare = { onAction(ComicReaderAction.SharePage(targetIndex)) },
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
                    LaunchedEffect(state.currentChapter?.id, targetSpreadIndex) {
                        if (pagerState.currentPage != targetSpreadIndex && targetSpreadIndex in spreads.indices) {
                            pagerState.scrollToPage(targetSpreadIndex)
                        }
                    }
                    LaunchedEffect(pagerState, spreads) {
                        snapshotFlow { pagerState.currentPage }
                            .distinctUntilChanged()
                            .collect { spreadIdx ->
                                val spread = spreads.getOrNull(spreadIdx) ?: return@collect
                                onAction(ComicReaderAction.PageChanged(spread.primaryPageIndex))
                            }
                    }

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
                                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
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
                    LaunchedEffect(state.currentChapter?.id, state.currentPageIndex) {
                        if (pagerState.currentPage != state.currentPageIndex && state.currentPageIndex in state.pages.indices) {
                            pagerState.scrollToPage(state.currentPageIndex)
                        }
                    }
                    LaunchedEffect(pagerState) {
                        snapshotFlow { pagerState.currentPage }
                            .distinctUntilChanged()
                            .collect { page -> onAction(ComicReaderAction.PageChanged(page)) }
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
                LaunchedEffect(state.currentChapter?.id, state.currentPageIndex) {
                    if (pagerState.currentPage != state.currentPageIndex && state.currentPageIndex in state.pages.indices) {
                        pagerState.scrollToPage(state.currentPageIndex)
                    }
                }
                LaunchedEffect(pagerState) {
                    snapshotFlow { pagerState.currentPage }
                        .distinctUntilChanged()
                        .collect { page -> onAction(ComicReaderAction.PageChanged(page)) }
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
                val listState = rememberLazyListState(
                    initialFirstVisibleItemIndex = state.currentPageIndex.coerceIn(0, (state.pages.size - 1).coerceAtLeast(0)),
                )
                val coroutineScope = rememberCoroutineScope()

                LaunchedEffect(state.currentChapter?.id, state.currentPageIndex) {
                    val target = state.currentPageIndex + if (state.hasPrevChapter) 1 else 0
                    if (!listState.isScrollInProgress && listState.firstVisibleItemIndex != target) {
                        listState.scrollToItem(target.coerceAtLeast(0))
                    }
                }

                LaunchedEffect(listState, state.hasPrevChapter) {
                    snapshotFlow { listState.firstVisibleItemIndex }
                        .distinctUntilChanged()
                        .collect { visible ->
                            val pageIdx = (visible - if (state.hasPrevChapter) 1 else 0)
                                .coerceIn(0, (state.pages.size - 1).coerceAtLeast(0))
                            onAction(ComicReaderAction.PageChanged(pageIdx))
                        }
                }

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
                                label = "上一话：${state.chapters[state.currentChapterIndex - 1].title}",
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
                                "点击继续下一话：${state.chapters[state.currentChapterIndex + 1].title}"
                            } else {
                                "已是最新一话"
                            },
                            enabled = state.hasNextChapter,
                            onClick = {
                                if (state.hasNextChapter) {
                                    onAction(ComicReaderAction.NextChapter)
                                    coroutineScope.launch { listState.scrollToItem(0) }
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
                        contentDescription = "第 ${item.index + 1} 页",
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
                        contentDescription = "第 ${item.index + 1} 页",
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
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Card(modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(text = "第 ${item.index + 1} 页解析失败", style = MiuixTheme.textStyles.title4)
                        Text(
                            text = item.error,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        TextButton(
                            text = "重试解析 (第 ${item.attempt + 1} 次)",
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    InfiniteProgressIndicator()
                    Text(
                        text = "正在解析第 ${item.index + 1} 页...",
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
            .padding(horizontal = 24.dp, vertical = 28.dp),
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

@Composable
private fun ReaderBottomHud(
    state: ComicReaderState,
    backdrop: LayerBackdrop?,
    blurStyle: TopBarBlurStyle,
    onAction: (ComicReaderAction) -> Unit,
) {
    ContinuousGlassBottomBar(
        backdrop = backdrop,
        style = blurStyle,
        modifier = Modifier.fillMaxWidth(),
    ) {
        val hudInk = MiuixTheme.colorScheme.onSurface
        CompositionLocalProvider(LocalContentColor provides hudInk) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = AppTheme.semantic.dividerSubtle)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = { onAction(ComicReaderAction.PrevChapter) },
                        enabled = state.hasPrevChapter,
                    ) {
                        Icon(
                            imageVector = MiuixIcons.ChevronBackward,
                            contentDescription = "上一话",
                            tint = hudInk.copy(alpha = if (state.hasPrevChapter) 1f else 0.38f),
                        )
                    }

                    val maxIndex = (state.totalPages - 1).coerceAtLeast(1).toFloat()
                    val isRtl = state.preferences.readingMode == ReadingMode.RTL
                    val sliderValue = if (isRtl) {
                        maxIndex - state.currentPageIndex.toFloat()
                    } else {
                        state.currentPageIndex.toFloat()
                    }

                    Slider(
                        value = sliderValue.coerceIn(0f, maxIndex),
                        onValueChange = { raw ->
                            val target = if (isRtl) (maxIndex - raw).roundToInt() else raw.roundToInt()
                            onAction(ComicReaderAction.JumpToPage(target))
                        },
                        valueRange = 0f..maxIndex,
                        enabled = state.totalPages > 1,
                        modifier = Modifier.weight(1f),
                    )

                    Text(
                        text = "${state.currentPageIndex + 1}/${state.totalPages}",
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.Medium,
                        color = hudInk,
                        modifier = Modifier.widthIn(min = 48.dp),
                    )

                    IconButton(
                        onClick = { onAction(ComicReaderAction.NextChapter) },
                        enabled = state.hasNextChapter,
                    ) {
                        Icon(
                            imageVector = MiuixIcons.ChevronForward,
                            contentDescription = "下一话",
                            tint = hudInk.copy(alpha = if (state.hasNextChapter) 1f else 0.38f),
                        )
                    }
                }

                // Quick Reading Mode Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ReadingMode.entries.forEach { mode ->
                        val selected = state.preferences.readingMode == mode
                        ModeChip(
                            label = if (mode == ReadingMode.RTL) "从右到左" else mode.label,
                            selected = selected,
                            onClick = { onAction(ComicReaderAction.UpdateReadingMode(mode)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReaderSettingsOverlay(
    state: ComicReaderState,
    onAction: (ComicReaderAction) -> Unit,
) {
    Surface(
        color = MiuixTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "阅读器设置", style = MiuixTheme.textStyles.title4)
                IconButton(onClick = { onAction(ComicReaderAction.ToggleSettingsSheet) }) {
                    Icon(imageVector = MiuixIcons.Close, contentDescription = "关闭")
                }
            }

            // Scope toggle: Global vs Per-Comic
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "仅对本作生效", style = MiuixTheme.textStyles.body1)
                    Text(
                        text = if (state.isPerComicOverride) "当前为独立配置（覆盖全局）" else "当前沿用全局默认配置",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Switch(
                    checked = state.isPerComicOverride,
                    onCheckedChange = { onAction(ComicReaderAction.TogglePerComicScope(it)) },
                )
            }

            SmallTitle(text = "阅读模式")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReadingMode.entries.forEach { mode ->
                    ModeChip(
                        label = mode.label,
                        selected = state.preferences.readingMode == mode,
                        onClick = { onAction(ComicReaderAction.UpdateReadingMode(mode)) },
                    )
                }
            }

            // Double page mode & Auto crop borders & Volume keys
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "双页拼排 (自动识别宽跨页单页展示)", style = MiuixTheme.textStyles.body1)
                    Text(
                        text = "适用于横屏、平板或桌面端水平翻页模式",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Switch(
                    checked = state.preferences.doublePageMode,
                    onCheckedChange = { onAction(ComicReaderAction.UpdateDoublePageMode(it)) },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "自动切白边 (Auto Crop)", style = MiuixTheme.textStyles.body1)
                    Text(
                        text = "自动裁除扫描图四周纯白/纯黑留白边距",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Switch(
                    checked = state.preferences.autoCropBorders,
                    onCheckedChange = { onAction(ComicReaderAction.UpdateAutoCropBorders(it)) },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "使用硬件音量键翻页", style = MiuixTheme.textStyles.body1)
                Switch(
                    checked = state.preferences.volumeKeyPaging,
                    onCheckedChange = { onAction(ComicReaderAction.UpdateVolumeKeyPaging(it)) },
                )
            }

            SmallTitle(text = "自定义暗化遮罩 (${(state.preferences.brightnessDim * 100).roundToInt()}%)")
            Slider(
                value = state.preferences.brightnessDim,
                onValueChange = { onAction(ComicReaderAction.UpdateBrightnessDim(it)) },
                valueRange = 0f..0.75f,
            )

            SmallTitle(text = "图片缩放")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReaderScaleType.entries.forEach { scale ->
                    ModeChip(
                        label = scale.label,
                        selected = state.preferences.scaleType == scale,
                        onClick = { onAction(ComicReaderAction.UpdateScaleType(scale)) },
                    )
                }
            }

            SmallTitle(text = "背景色")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReaderBackground.entries.forEach { bg ->
                    ModeChip(
                        label = bg.label,
                        selected = state.preferences.background == bg,
                        onClick = { onAction(ComicReaderAction.UpdateBackground(bg)) },
                    )
                }
            }

            SmallTitle(text = "点击热区")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TapZoneMode.entries.forEach { zone ->
                    ModeChip(
                        label = zone.label,
                        selected = state.preferences.tapZoneMode == zone,
                        onClick = { onAction(ComicReaderAction.UpdateTapZoneMode(zone)) },
                    )
                }
            }

            if (state.preferences.readingMode == ReadingMode.WEBTOON) {
                SmallTitle(text = "条漫两侧留白 (${state.preferences.webtoonPaddingDp} dp)")
                Slider(
                    value = state.preferences.webtoonPaddingDp.toFloat(),
                    onValueChange = { onAction(ComicReaderAction.UpdateWebtoonPadding(it.roundToInt())) },
                    valueRange = 0f..64f,
                )
            }

            SmallTitle(text = "前瞻预加载页数 (${state.preferences.preloadPages} 页)")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 3, 5).forEach { count ->
                    ModeChip(
                        label = "${count}页",
                        selected = state.preferences.preloadPages == count,
                        onClick = { onAction(ComicReaderAction.UpdatePreloadPages(count)) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "显示右下角页码角标", style = MiuixTheme.textStyles.body1)
                Switch(
                    checked = state.preferences.showPageNumber,
                    onCheckedChange = { onAction(ComicReaderAction.UpdateShowPageNumber(it)) },
                )
            }

            if (state.isPerComicOverride) {
                TextButton(
                    text = "重置为全局默认",
                    onClick = { onAction(ComicReaderAction.ResetPerComicOverride) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ReaderChapterDrawer(
    chapters: List<ChapterRecord>,
    currentIndex: Int,
    onSelect: (ChapterRecord) -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        color = MiuixTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(min = 260.dp, max = 340.dp)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "章节目录 (${chapters.size})", style = MiuixTheme.textStyles.title4)
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = MiuixIcons.Close, contentDescription = "关闭")
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(chapters, key = { _, ch -> ch.id }) { idx, ch ->
                    val isCurrent = idx == currentIndex
                    val bg = if (isCurrent) {
                        MiuixTheme.colorScheme.primaryContainer
                    } else {
                        MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .clickable { onSelect(ch) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            ch.groupName?.let { group ->
                                Text(
                                    text = group,
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            Text(
                                text = ch.title,
                                style = MiuixTheme.textStyles.body2,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                isCurrent -> "当前"
                                ch.isRead -> "已读"
                                ch.lastPageRead > 0 -> "P.${ch.lastPageRead + 1}"
                                else -> "${ch.pageCount}P"
                            },
                            style = MiuixTheme.textStyles.footnote2,
                            color = if (isCurrent) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderChapterCommentsDrawer(
    chapterTitle: String,
    comments: List<Comment>,
    isLoading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        color = MiuixTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(min = 280.dp, max = 380.dp)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "章节评论 (${comments.size})", style = MiuixTheme.textStyles.title4)
                    if (chapterTitle.isNotBlank()) {
                        Text(
                            text = chapterTitle,
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row {
                    IconButton(onClick = onRefresh) {
                        Icon(imageVector = MiuixIcons.Refresh, contentDescription = "刷新评论")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = MiuixIcons.Close, contentDescription = "关闭")
                    }
                }
            }

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        InfiniteProgressIndicator()
                    }
                }
                error != null -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(text = error, style = MiuixTheme.textStyles.body2)
                        TextButton(text = "重试", onClick = onRefresh)
                    }
                }
                comments.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "本章节暂无评论",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(comments, key = { it.id }) { comment ->
                            var revealSpoiler by remember(comment.id) { mutableStateOf(false) }
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = comment.author,
                                            style = MiuixTheme.textStyles.footnote1,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        comment.likeCount?.let { likes ->
                                            Text(
                                                text = "赞 $likes",
                                                style = MiuixTheme.textStyles.footnote2,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            )
                                        }
                                    }
                                    if (!comment.segments.isNullOrEmpty()) {
                                        comment.segments.orEmpty().forEach { seg ->
                                            when (seg) {
                                                is CommentSegment.Text -> Text(text = seg.text, style = MiuixTheme.textStyles.body2)
                                                is CommentSegment.Spoiler -> Text(
                                                    text = if (revealSpoiler) seg.text else "[点击展开剧透内容]",
                                                    style = MiuixTheme.textStyles.footnote1,
                                                    color = MiuixTheme.colorScheme.primary,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable { revealSpoiler = !revealSpoiler }
                                                        .padding(vertical = 2.dp),
                                                )
                                                is CommentSegment.Link -> Text(
                                                    text = seg.text.ifBlank { seg.url },
                                                    style = MiuixTheme.textStyles.footnote1,
                                                    color = MiuixTheme.colorScheme.primary,
                                                )
                                                is CommentSegment.Image -> Text(
                                                    text = "[图片]",
                                                    style = MiuixTheme.textStyles.footnote2,
                                                )
                                            }
                                        }
                                    } else {
                                        Text(text = comment.content, style = MiuixTheme.textStyles.body2)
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

@Composable
private fun PageActionMenuDialog(
    pageIndex: Int,
    doublePageEnabled: Boolean,
    autoCropEnabled: Boolean,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onToggleDoublePage: () -> Unit,
    onToggleAutoCrop: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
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
                Text(text = "第 ${pageIndex + 1} 页快捷操作", style = MiuixTheme.textStyles.title4)
                TextButton(
                    text = "保存原图到本地",
                    onClick = onSave,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    text = "分享当前页",
                    onClick = onShare,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    text = if (doublePageEnabled) "关闭双页拼排" else "开启双页拼排",
                    onClick = onToggleDoublePage,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    text = if (autoCropEnabled) "关闭自动切白边" else "开启自动切白边",
                    onClick = onToggleAutoCrop,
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
private fun ModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) {
        MiuixTheme.colorScheme.primary
    } else {
        MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }
    val fg = if (selected) {
        MiuixTheme.colorScheme.onPrimary
    } else {
        MiuixTheme.colorScheme.onSurface
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            style = MiuixTheme.textStyles.footnote1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
