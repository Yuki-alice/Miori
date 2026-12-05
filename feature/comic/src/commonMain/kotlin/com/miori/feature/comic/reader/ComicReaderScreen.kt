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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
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
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.ListView
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

@Composable
fun ComicReaderScreen(
    state: ComicReaderState,
    effects: kotlinx.coroutines.flow.Flow<ComicReaderEffect>,
    onAction: (ComicReaderAction) -> Unit,
    onBack: () -> Unit,
) {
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
            delay(2000)
            toastMessage = null
        }
    }

    // Lookahead preloading of neighboring resolved pages via Coil 3
    val platformContext = LocalPlatformContext.current
    LaunchedEffect(state.currentPageIndex, state.pages, state.preferences.preloadPages) {
        if (state.pages.isEmpty()) return@LaunchedEffect
        val imageLoader = SingletonImageLoader.get(platformContext)
        val start = (state.currentPageIndex - 1).coerceAtLeast(0)
        val end = (state.currentPageIndex + state.preferences.preloadPages).coerceAtMost(state.pages.lastIndex)
        for (i in start..end) {
            val model = state.pages[i].coilModel ?: continue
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
                        if (state.showSettingsSheet || state.showChapterDrawer || state.showHud) {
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
            },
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
                Text(
                    text = "${state.currentPageIndex + 1} / ${state.totalPages}",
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
                .padding(top = 68.dp),
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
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
            Surface(
                color = MiuixTheme.colorScheme.surface.copy(alpha = 0.94f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SmallTopAppBar(
                    title = state.mediaTitle,
                    subtitle = state.currentChapter?.title.orEmpty(),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(imageVector = MiuixIcons.Back, contentDescription = "返回")
                        }
                    },
                    actions = {
                        IconButton(onClick = { onAction(ComicReaderAction.ToggleChapterDrawer) }) {
                            Icon(imageVector = MiuixIcons.ListView, contentDescription = "章节目录")
                        }
                        IconButton(onClick = { onAction(ComicReaderAction.ToggleSettingsSheet) }) {
                            Icon(imageVector = MiuixIcons.Tune, contentDescription = "阅读设置")
                        }
                    },
                )
            }
        }

        // Bottom HUD Bar
        AnimatedVisibility(
            visible = state.showHud && state.totalPages > 0,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            ReaderBottomHud(state = state, onAction = onAction)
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
            if (state.showSettingsSheet || state.showChapterDrawer) {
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
                    reverseLayout = state.preferences.readingMode == ReadingMode.RTL,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize(),
                ) { pageIndex ->
                    ReaderPageSlot(
                        item = state.pages[pageIndex],
                        contentScale = contentScale,
                        webtoonMode = false,
                        modifier = Modifier.fillMaxSize(),
                        onTap = handleTap,
                        onRetry = { onAction(ComicReaderAction.RetryPage(pageIndex)) },
                    )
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
                        contentScale = contentScale,
                        webtoonMode = false,
                        modifier = Modifier.fillMaxSize(),
                        onTap = handleTap,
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
                            detectTapGestures { offset ->
                                handleTap(offset.x, offset.y)
                            }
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
                            contentScale = ContentScale.FillWidth,
                            webtoonMode = true,
                            modifier = Modifier.fillMaxWidth(),
                            onTap = handleTap,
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
    contentScale: ContentScale,
    webtoonMode: Boolean,
    modifier: Modifier = Modifier,
    onTap: (Float, Float) -> Unit,
    onRetry: () -> Unit,
) {
    val retryNonce = when (item) {
        is ReaderPageItem.RemoteDirect -> item.retryNonce
        is ReaderPageItem.RemoteLazy -> item.attempt
        is ReaderPageItem.Local -> 0
    }
    val model = item.coilModel
    when {
        model != null -> {
            key(item.index, retryNonce, model) {
                if (webtoonMode) {
                    AsyncImage(
                        model = model,
                        contentDescription = "第 ${item.index + 1} 页",
                        contentScale = contentScale,
                        modifier = modifier,
                    )
                } else {
                    val zoomState = rememberCoilZoomState()
                    CoilZoomAsyncImage(
                        model = model,
                        contentDescription = "第 ${item.index + 1} 页",
                        zoomState = zoomState,
                        contentScale = contentScale,
                        modifier = modifier,
                        onTap = { offset -> onTap(offset.x, offset.y) },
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
    onAction: (ComicReaderAction) -> Unit,
) {
    Surface(
        color = MiuixTheme.colorScheme.surface.copy(alpha = 0.94f),
        modifier = Modifier.fillMaxWidth(),
    ) {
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
                    Icon(imageVector = MiuixIcons.ChevronBackward, contentDescription = "上一话")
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
                    modifier = Modifier.widthIn(min = 48.dp),
                )

                IconButton(
                    onClick = { onAction(ComicReaderAction.NextChapter) },
                    enabled = state.hasNextChapter,
                ) {
                    Icon(imageVector = MiuixIcons.ChevronForward, contentDescription = "下一话")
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
                        label = mode.label,
                        selected = selected,
                        onClick = { onAction(ComicReaderAction.UpdateReadingMode(mode)) },
                        modifier = Modifier.weight(1f),
                    )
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
