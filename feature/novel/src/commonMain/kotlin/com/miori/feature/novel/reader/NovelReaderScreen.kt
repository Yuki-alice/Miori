package com.miori.feature.novel.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.miori.core.database.repository.NovelReadingMode
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.NovelBlock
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
import com.miori.core.ui.theme.AppStroke
import com.miori.core.ui.theme.MotionTokens
import com.miori.feature.novel.resources.Res
import com.miori.feature.novel.resources.novel_blank_page
import com.miori.feature.novel.resources.novel_chapter_continue
import com.miori.feature.novel.resources.novel_chapter_current
import com.miori.feature.novel.resources.novel_chapter_read
import com.miori.feature.novel.resources.novel_chapter_unread
import com.miori.feature.novel.resources.novel_comments_title
import com.miori.feature.novel.resources.novel_error_title
import com.miori.feature.novel.resources.novel_illustration
import com.miori.feature.novel.resources.novel_illustration_number
import com.miori.feature.novel.resources.novel_incognito_notice
import com.miori.feature.novel.resources.novel_incognito_percent
import com.miori.feature.novel.resources.novel_last_chapter_banner
import com.miori.feature.novel.resources.novel_loading
import com.miori.feature.novel.resources.novel_next_chapter
import com.miori.feature.novel.resources.novel_previous_chapter
import com.miori.feature.novel.resources.novel_typography_settings
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

@Composable
fun NovelReaderScreen(
    state: NovelReaderState,
    effects: Flow<NovelReaderEffect>,
    onAction: (NovelReaderAction) -> Unit,
    onBack: () -> Unit,
    onToggleFullscreen: (() -> Unit)? = null,
    blurStyle: TopBarBlurStyle = TopBarBlurStyle.GAUSSIAN,
) {
    KeepScreenOnEffect(enabled = true)

    DisposableEffect(Unit) {
        VolumeKeyEventBus.isIntercepting = true
        onDispose { VolumeKeyEventBus.isIntercepting = false }
    }

    var toastMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effects) {
        effects.collectLatest { eff ->
            when (eff) {
                is NovelReaderEffect.ShowMessage -> toastMessage = getString(eff.resource, *eff.arguments)
            }
        }
    }
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2200)
            toastMessage = null
        }
    }

    val palette = state.preferences.theme.palette()
    val readerBackdrop = rememberBarBackdrop(enabled = blurStyle != TopBarBlurStyle.OFF)
    val hudBarColor = if (readerBackdrop != null && blurStyle != TopBarBlurStyle.OFF) {
        Color.Transparent
    } else {
        MiuixTheme.colorScheme.surface.copy(alpha = 0.95f)
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    val pageTurnChannel = remember { Channel<Int>(Channel.CONFLATED) }
    val pageTurnFlow = remember(pageTurnChannel) { pageTurnChannel.receiveAsFlow() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.Escape -> {
                        when {
                            state.activeLightboxImage != null -> onAction(NovelReaderAction.OpenImageLightbox(null))
                            state.showSettingsSheet || state.showChapterDrawer || state.showCommentsDrawer || state.showHud ->
                                onAction(NovelReaderAction.HideHud)
                            else -> onBack()
                        }
                        true
                    }
                    Key.M -> {
                        onAction(NovelReaderAction.ToggleHud)
                        true
                    }
                    Key.F11 -> {
                        onToggleFullscreen?.invoke()
                        onToggleFullscreen != null
                    }
                    Key.DirectionRight, Key.Spacebar, Key.PageDown, Key.DirectionDown -> {
                        pageTurnChannel.trySend(+1)
                        true
                    }
                    Key.DirectionLeft, Key.PageUp, Key.DirectionUp -> {
                        pageTurnChannel.trySend(-1)
                        true
                    }
                    else -> false
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isBackPressed) {
                            onBack()
                            event.changes.forEach { it.consume() }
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
                .background(palette.background),
        ) {
            when {
                state.isLoading -> {
                    ReaderLoadingOverlay(
                        isLoading = true,
                        message = stringResource(Res.string.novel_loading),
                        contentColor = palette.text,
                    )
                }
                state.error != null -> {
                    ReaderErrorCard(
                        title = stringResource(Res.string.novel_error_title),
                        message = state.error,
                        onBack = onBack,
                        onRetry = { onAction(NovelReaderAction.ReloadChapter) },
                    )
                }
                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            if (state.preferences.readingMode == NovelReadingMode.SCROLL) {
                                NovelScrollViewport(
                                    state = state,
                                    palette = palette,
                                    pageTurnFlow = pageTurnFlow,
                                    onAction = onAction,
                                )
                            } else {
                                NovelPagedViewport(
                                    state = state,
                                    palette = palette,
                                    pageTurnFlow = pageTurnFlow,
                                    onAction = onAction,
                                )
                            }
                        }

                        // Docked footer indicator when HUD hidden so text never collides behind it or nav bar
                        if (!state.showHud) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.background)
                                    .navigationBarsPadding()
                                    .padding(horizontal = AppSpacing.xl, vertical = AppSpacing.s),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = state.currentChapter?.title.orEmpty(),
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = palette.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                val pct = (state.progressRatio * 100).roundToInt().coerceIn(0, 100)
                                Text(
                                    text = if (state.isIncognito) stringResource(Res.string.novel_incognito_percent, pct) else "$pct%",
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = palette.secondaryText,
                                )
                            }
                        }
                    }
                }
            }
        }

        ReaderIncognitoPill(
            visible = state.isIncognito && state.showHud,
            text = stringResource(Res.string.novel_incognito_notice),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp),
        )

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
            onOpenComments = { onAction(NovelReaderAction.ToggleCommentsDrawer) },
            onOpenChapters = { onAction(NovelReaderAction.ToggleChapterDrawer) },
            onOpenSettings = { onAction(NovelReaderAction.ToggleSettingsSheet) },
            settingsContentDescription = stringResource(Res.string.novel_typography_settings),
            modifier = Modifier.align(Alignment.TopCenter),
        )

        AnimatedVisibility(
            visible = state.showHud,
            enter = fadeIn(MotionTokens.tween()) + slideInVertically(MotionTokens.tween()) { it },
            exit = fadeOut(MotionTokens.tween(MotionTokens.durationShort)) + slideOutVertically(MotionTokens.tween()) { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            NovelBottomHud(
                state = state,
                backdrop = readerBackdrop,
                blurStyle = blurStyle,
                onAction = onAction,
            )
        }

        NovelSettingsPanel(
            visible = state.showSettingsSheet,
            isWide = isWide,
            state = state,
            onAction = onAction,
        )

        ReaderChapterDrawer(
            visible = state.showChapterDrawer,
            chapters = state.chapters,
            currentIndex = state.currentChapterIndex,
            onSelect = { onAction(NovelReaderAction.SelectChapter(it.id)) },
            onDismiss = { onAction(NovelReaderAction.ToggleChapterDrawer) },
            statusLabel = { ch, isCurrent ->
                when {
                    isCurrent -> stringResource(Res.string.novel_chapter_current)
                    ch.isRead -> stringResource(Res.string.novel_chapter_read)
                    ch.lastPageRead > 0 -> stringResource(Res.string.novel_chapter_continue)
                    else -> stringResource(Res.string.novel_chapter_unread)
                }
            },
        )

        ReaderCommentsDrawer(
            visible = state.showCommentsDrawer,
            title = stringResource(Res.string.novel_comments_title),
            chapterTitle = state.currentChapter?.title.orEmpty(),
            comments = state.chapterComments,
            isLoading = state.isLoadingComments,
            error = state.commentsError,
            onRefresh = { onAction(NovelReaderAction.RefreshComments) },
            onDismiss = { onAction(NovelReaderAction.ToggleCommentsDrawer) },
        )

        NovelIllustrationLightbox(
            image = state.activeLightboxImage,
            onDismiss = { onAction(NovelReaderAction.OpenImageLightbox(null)) },
        )
    }
}

@Composable
private fun NovelScrollViewport(
    state: NovelReaderState,
    palette: NovelThemePalette,
    pageTurnFlow: Flow<Int>,
    onAction: (NovelReaderAction) -> Unit,
) {
    val prefs = state.preferences
    val chapterId = state.currentChapter?.id
    val blocks = state.blocks
    val blockStartOffsets = remember(blocks) {
        var cursor = 0
        blocks.map { block -> cursor.also { cursor += block.readingLength } }
    }
    val initialItem = blockStartOffsets.indexOfLast { it <= state.currentCharOffset }.coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialItem)
    val textLayouts = remember(chapterId, blocks) { mutableStateMapOf<Int, NovelTextPosition>() }

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val density = LocalDensity.current
        val indent = if (prefs.firstLineIndent) "\u3000\u3000" else ""
        val headingTop = with(density) { AppSpacing.s.roundToPx() }
        val stepPx = with(density) { (maxHeight * 0.8f).toPx() }
        LaunchedEffect(pageTurnFlow, listState, stepPx) {
            pageTurnFlow.collect { dir ->
                listState.animateScrollBy(stepPx * dir)
            }
        }
        LaunchedEffect(listState, stepPx) {
            VolumeKeyEventBus.events.collect { dir ->
                val sign = if (dir == VolumeKeyDirection.DOWN) 1f else -1f
                listState.animateScrollBy(stepPx * sign)
            }
        }
        ObserveReaderPosition(
            listState, chapterId, blocks, constraints, density, prefs, state.seekRevision,
            restore = {
                val block = blocks.getOrNull(initialItem)
                if (block != null) {
                    val inside = state.currentCharOffset - blockStartOffsets[initialItem]
                    listState.scrollToItem(initialItem)
                    if (inside > 0 && (block is NovelBlock.Paragraph || block is NovelBlock.Heading)) {
                        val layout = snapshotFlow { textLayouts[initialItem] }.filterNotNull().first()
                        listState.scrollToItem(initialItem, layout.scrollForOffset(inside))
                    }
                }
            },
            settledPosition = {
                val index = listState.firstVisibleItemIndex
                if (listState.isScrollInProgress || index !in blocks.indices) {
                    null
                } else {
                    when (blocks[index]) {
                        is NovelBlock.Heading, is NovelBlock.Paragraph -> textLayouts[index]?.let {
                            blockStartOffsets[index] + it.offsetForScroll(listState.firstVisibleItemScrollOffset)
                        }
                        else -> blockStartOffsets[index]
                    }
                }
            },
            onSettled = { onAction(NovelReaderAction.UpdateCharOffset(it, chapterId)) },
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = AppContentWidth.settings)
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { onAction(NovelReaderAction.ToggleHud) }
                },
            contentPadding = PaddingValues(
                start = prefs.paddingHorizontalDp.dp,
                end = prefs.paddingHorizontalDp.dp,
                top = 48.dp,
                bottom = 64.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(prefs.paragraphSpacingDp.dp),
        ) {
            itemsIndexed(blocks) { index, block ->
                if (block is NovelBlock.Heading || block is NovelBlock.Paragraph) {
                    DisposableEffect(textLayouts, index) {
                        onDispose { textLayouts.remove(index) }
                    }
                }
                when (block) {
                    is NovelBlock.Heading -> {
                        val size = when (block.level) {
                            1 -> prefs.fontSizeSp + 6
                            2 -> prefs.fontSizeSp + 4
                            else -> prefs.fontSizeSp + 2
                        }
                        Text(
                            text = block.text,
                            fontSize = size.sp,
                            lineHeight = (size * prefs.lineHeightMultiplier).sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.text,
                            modifier = Modifier.padding(top = AppSpacing.s, bottom = AppSpacing.xs),
                            onTextLayout = { textLayouts[index] = NovelTextPosition(it, topPadding = headingTop) },
                        )
                    }
                    is NovelBlock.Paragraph -> {
                        Text(
                            text = indent + block.text,
                            fontSize = prefs.fontSizeSp.sp,
                            lineHeight = (prefs.fontSizeSp * prefs.lineHeightMultiplier).sp,
                            color = palette.text,
                            onTextLayout = { textLayouts[index] = NovelTextPosition(it, prefixLength = indent.length) },
                        )
                    }
                    is NovelBlock.Divider -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = AppSpacing.s)
                                .height(AppStroke.standard)
                                .background(palette.divider),
                        )
                    }
                    is NovelBlock.Image -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(AppRadius.chip))
                                .clickable { onAction(NovelReaderAction.OpenImageLightbox(block.image)) }
                                .padding(vertical = AppSpacing.xs),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.compact),
                        ) {
                            AsyncImage(
                                model = block.image,
                                contentDescription = block.caption ?: stringResource(Res.string.novel_illustration_number, index + 1),
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(AppRadius.chip)),
                            )
                            block.caption?.let { cap ->
                                Text(
                                    text = cap,
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = palette.secondaryText,
                                )
                            }
                        }
                    }
                }
            }

            state.notes?.takeIf { it.isNotBlank() }?.let { note ->
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(AppRadius.action))
                            .background(palette.divider.copy(alpha = 0.4f))
                            .padding(AppSpacing.inset),
                    ) {
                        Text(
                            text = note,
                            style = MiuixTheme.textStyles.footnote1,
                            color = palette.secondaryText,
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = AppSpacing.m),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.tight),
                ) {
                    TextButton(
                        text = stringResource(Res.string.novel_previous_chapter),
                        enabled = state.hasPrevChapter,
                        onClick = { onAction(NovelReaderAction.PrevChapter) },
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = if (state.hasNextChapter) stringResource(Res.string.novel_next_chapter) else stringResource(Res.string.novel_last_chapter_banner),
                        enabled = state.hasNextChapter,
                        colors = if (state.hasNextChapter) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
                        onClick = { onAction(NovelReaderAction.NextChapter) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private data class NovelTextPosition(
    val layout: TextLayoutResult,
    val prefixLength: Int = 0,
    val topPadding: Int = 0,
) {
    fun offsetForScroll(scroll: Int): Int {
        val line = layout.getLineForVerticalPosition((scroll - topPadding).coerceAtLeast(0).toFloat())
        return (layout.getLineStart(line) - prefixLength).coerceAtLeast(0)
    }

    fun scrollForOffset(offset: Int): Int {
        val layoutOffset = (offset + prefixLength).coerceAtMost(layout.layoutInput.text.length)
        return topPadding + kotlin.math.ceil(layout.getLineTop(layout.getLineForOffset(layoutOffset))).toInt()
    }
}

@Composable
private fun NovelPagedViewport(
    state: NovelReaderState,
    palette: NovelThemePalette,
    pageTurnFlow: Flow<Int>,
    onAction: (NovelReaderAction) -> Unit,
) {
    val prefs = state.preferences
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 36.dp, bottom = 36.dp),
    ) {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val bodyStyle = MiuixTheme.textStyles.main.copy(
            fontSize = prefs.fontSizeSp.sp,
            lineHeight = (prefs.fontSizeSp * prefs.lineHeightMultiplier).sp,
        )
        val headingSize = prefs.fontSizeSp + 4
        val headingStyle = bodyStyle.copy(
            fontSize = headingSize.sp,
            lineHeight = (headingSize * prefs.lineHeightMultiplier).sp,
            fontWeight = FontWeight.Bold,
        )
        val footerStyle = MiuixTheme.textStyles.footnote2
        val padding = prefs.paddingHorizontalDp.dp
        val spacing = (prefs.paragraphSpacingDp / 2).coerceAtLeast(4).dp
        val indent = if (prefs.firstLineIndent) "\u3000\u3000" else ""
        val contentWidthPx = with(density) {
            (minOf(maxWidth, AppContentWidth.novelReader).roundToPx() - 2 * padding.roundToPx()).coerceAtLeast(1)
        }
        val footerHeightPx = measurer.measure("1 / 1", style = footerStyle).size.height
        val spacingPx = with(density) { spacing.roundToPx() }
        val pageHeightPx = with(density) {
            (maxHeight.roundToPx() - 2 * AppSpacing.m.roundToPx() - footerHeightPx - spacingPx).coerceAtLeast(1)
        }
        val imageHeight = minOf(180.dp, with(density) { pageHeightPx.toDp() })
        val footerSpace = with(density) { footerHeightPx.toDp() } + spacing
        val imageHeightPx = with(density) { imageHeight.roundToPx() }
        val dividerHeightPx = with(density) { AppStroke.standard.roundToPx() }
        val pages = remember(
            state.blocks, measurer, bodyStyle, headingStyle, indent,
            contentWidthPx, pageHeightPx, spacingPx, imageHeightPx, dividerHeightPx,
        ) {
            NovelPaginator.paginate(state.blocks, pageHeightPx, spacingPx, imageHeightPx, dividerHeightPx) { text, level ->
                if (level == null) measurer.measureNovelLines(text, indent, bodyStyle, contentWidthPx)
                else measurer.measureNovelLines(text, "", headingStyle, contentWidthPx)
            }
        }
        val chapterId = state.currentChapter?.id
        val initialPage = NovelPaginator.pageIndexForCharOffset(pages, state.currentCharOffset)
        val pagerState = rememberPagerState(
            initialPage = initialPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0)),
            pageCount = { pages.size.coerceAtLeast(1) },
        )
        val scope = rememberCoroutineScope()

        LaunchedEffect(pageTurnFlow, pagerState, pages.size, state.hasNextChapter, state.hasPrevChapter) {
            pageTurnFlow.collect { dir ->
                val cur = pagerState.currentPage
                if (dir > 0) {
                    if (cur < pages.lastIndex) {
                        pagerState.animateScrollToPage(cur + 1)
                    } else if (state.hasNextChapter) {
                        onAction(NovelReaderAction.NextChapter)
                    }
                } else if (dir < 0) {
                    if (cur > 0) {
                        pagerState.animateScrollToPage(cur - 1)
                    } else if (state.hasPrevChapter) {
                        onAction(NovelReaderAction.PrevChapter)
                    }
                }
            }
        }

        LaunchedEffect(pagerState, pages.size, state.hasNextChapter, state.hasPrevChapter) {
            VolumeKeyEventBus.events.collect { dir ->
                val cur = pagerState.currentPage
                when (dir) {
                    VolumeKeyDirection.DOWN -> {
                        if (cur < pages.lastIndex) {
                            scope.launch { pagerState.animateScrollToPage(cur + 1) }
                        } else if (state.hasNextChapter) {
                            onAction(NovelReaderAction.NextChapter)
                        }
                    }
                    VolumeKeyDirection.UP -> {
                        if (cur > 0) {
                            scope.launch { pagerState.animateScrollToPage(cur - 1) }
                        } else if (state.hasPrevChapter) {
                            onAction(NovelReaderAction.PrevChapter)
                        }
                    }
                }
            }
        }

        ObserveReaderPosition(
            pagerState, chapterId, pages, state.seekRevision,
            restore = { pagerState.scrollToPage(initialPage) },
            settledPosition = {
                if (pagerState.isScrollInProgress) null else pages.getOrNull(pagerState.settledPage)?.startCharOffset
            },
            onSettled = { onAction(NovelReaderAction.UpdateCharOffset(it, chapterId)) },
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .widthIn(max = AppContentWidth.novelReader)
                    .fillMaxSize()
                    .pointerInput(pagerState.currentPage, pages.size, state.hasNextChapter, state.hasPrevChapter) {
                        detectTapGestures { offset ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val nx = offset.x / w
                            when {
                                nx < 0.30f -> {
                                    if (pagerState.currentPage > 0) {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                    } else if (state.hasPrevChapter) {
                                        onAction(NovelReaderAction.PrevChapter)
                                    }
                                }
                                nx > 0.70f -> {
                                    if (pagerState.currentPage < pages.lastIndex) {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                    } else if (state.hasNextChapter) {
                                        onAction(NovelReaderAction.NextChapter)
                                    }
                                }
                                else -> onAction(NovelReaderAction.ToggleHud)
                            }
                        }
                    },
            ) { pageIndex ->
                val page = pages.getOrNull(pageIndex)
                if (page == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = stringResource(Res.string.novel_blank_page), color = palette.secondaryText)
                    }
                } else {
                    Box(Modifier.fillMaxSize().padding(horizontal = padding, vertical = AppSpacing.m)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(bottom = footerSpace),
                            verticalArrangement = Arrangement.spacedBy(spacing),
                        ) {
                            page.segments.forEach { segment ->
                                when (segment) {
                                    is NovelPageSegment.TextSegment -> {
                                        val prefix = if (!segment.isHeading && segment.isFirstParagraphLine) indent else ""
                                        Text(
                                            text = prefix + segment.text.trimEnd('\n', '\r'),
                                            style = if (segment.isHeading) headingStyle else bodyStyle,
                                            color = palette.text,
                                        )
                                    }
                                    is NovelPageSegment.DividerSegment -> {
                                        Box(Modifier.fillMaxWidth().height(AppStroke.standard).background(palette.divider))
                                    }
                                    is NovelPageSegment.ImageSegment -> {
                                        AsyncImage(
                                            model = segment.block.image,
                                            contentDescription = segment.block.caption ?: stringResource(Res.string.novel_illustration),
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(imageHeight)
                                                .clip(RoundedCornerShape(AppRadius.chip))
                                                .clickable { onAction(NovelReaderAction.OpenImageLightbox(segment.block.image)) },
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "${pageIndex + 1} / ${pages.size}",
                            style = footerStyle,
                            color = palette.secondaryText,
                            modifier = Modifier.align(Alignment.BottomEnd),
                        )
                    }
                }
            }
        }
    }
}
