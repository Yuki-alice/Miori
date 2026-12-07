package com.miori.feature.novel.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import com.github.panpf.zoomimage.CoilZoomAsyncImage
import com.github.panpf.zoomimage.rememberCoilZoomState
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.NovelPreferences
import com.miori.core.database.repository.NovelReadingMode
import com.miori.core.database.repository.NovelTheme
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.Comment
import com.miori.core.model.ImageRequest
import com.miori.core.model.NovelBlock
import com.miori.core.ui.components.ObserveReaderPosition
import com.miori.core.ui.effect.BlurredBar
import com.miori.core.ui.effect.ContinuousGlassBottomBar
import com.miori.core.ui.effect.rememberBarBackdrop
import com.miori.core.ui.reader.KeepScreenOnEffect
import com.miori.core.ui.reader.VolumeKeyDirection
import com.miori.core.ui.reader.VolumeKeyEventBus
import com.miori.core.ui.theme.AppTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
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

private data class NovelThemePalette(
    val background: Color,
    val text: Color,
    val secondaryText: Color,
    val divider: Color,
)

private fun NovelTheme.palette(): NovelThemePalette = when (this) {
    NovelTheme.PAPER -> NovelThemePalette(
        background = Color(0xFFFBF7EE),
        text = Color(0xFF26231D),
        secondaryText = Color(0xFF6B655B),
        divider = Color(0xFFE0D7C6),
    )
    NovelTheme.SEPIA -> NovelThemePalette(
        background = Color(0xFFEEDFC4),
        text = Color(0xFF3B2F23),
        secondaryText = Color(0xFF6D5A47),
        divider = Color(0xFFD5BE99),
    )
    NovelTheme.DARK -> NovelThemePalette(
        background = Color(0xFF181A1E),
        text = Color(0xFFD5D8DC),
        secondaryText = Color(0xFF8B929B),
        divider = Color(0xFF2C3038),
    )
    NovelTheme.AMOLED -> NovelThemePalette(
        background = Color.Black,
        text = Color(0xFFC8CDD3),
        secondaryText = Color(0xFF7B818B),
        divider = Color(0xFF202226),
    )
}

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
                is NovelReaderEffect.ShowMessage -> toastMessage = eff.text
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

    Box(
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (readerBackdrop != null) Modifier.layerBackdrop(readerBackdrop) else Modifier)
                .background(palette.background),
        ) {
            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            InfiniteProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "正在排版小说章节...",
                                color = palette.text,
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
                                Text(text = "无法加载章节内容", style = MiuixTheme.textStyles.title4)
                                Text(text = state.error, style = MiuixTheme.textStyles.body2)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    TextButton(text = "返回", onClick = onBack, modifier = Modifier.weight(1f))
                                    TextButton(
                                        text = "重试",
                                        onClick = { onAction(NovelReaderAction.ReloadChapter) },
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            if (state.preferences.readingMode == NovelReadingMode.SCROLL) {
                                NovelScrollViewport(
                                    state = state,
                                    palette = palette,
                                    onAction = onAction,
                                )
                            } else {
                                NovelPagedViewport(
                                    state = state,
                                    palette = palette,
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
                                    .padding(horizontal = 20.dp, vertical = 8.dp),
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
                                    text = if (state.isIncognito) "$pct% · 无痕" else "$pct%",
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = palette.secondaryText,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Incognito notice pill inside HUD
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
                        text = "无痕模式：不记录阅读进度",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }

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
                color = Color.Black.copy(alpha = 0.8f),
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

        // Top HUD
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
                                IconButton(onClick = { onAction(NovelReaderAction.ToggleCommentsDrawer) }) {
                                    Icon(imageVector = MiuixIcons.Messages, contentDescription = "章节评论")
                                }
                            }
                            IconButton(onClick = { onAction(NovelReaderAction.ToggleChapterDrawer) }) {
                                Icon(imageVector = MiuixIcons.ListView, contentDescription = "章节目录")
                            }
                            IconButton(onClick = { onAction(NovelReaderAction.ToggleSettingsSheet) }) {
                                Icon(imageVector = MiuixIcons.Tune, contentDescription = "排版设置")
                            }
                        },
                    )
                    HorizontalDivider(color = AppTheme.semantic.dividerSubtle)
                }
            }
        }

        // Bottom HUD
        AnimatedVisibility(
            visible = state.showHud,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            NovelBottomHud(
                state = state,
                backdrop = readerBackdrop,
                blurStyle = blurStyle,
                onAction = onAction,
            )
        }

        // Settings Sheet
        AnimatedVisibility(
            visible = state.showSettingsSheet,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            NovelSettingsOverlay(state = state, onAction = onAction)
        }

        // Chapter Drawer
        AnimatedVisibility(
            visible = state.showChapterDrawer,
            enter = fadeIn() + slideInHorizontally { it },
            exit = fadeOut() + slideOutHorizontally { it },
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            NovelChapterDrawer(
                chapters = state.chapters,
                currentIndex = state.currentChapterIndex,
                onSelect = { onAction(NovelReaderAction.SelectChapter(it.id)) },
                onDismiss = { onAction(NovelReaderAction.ToggleChapterDrawer) },
            )
        }

        // Chapter Comments Drawer
        AnimatedVisibility(
            visible = state.showCommentsDrawer,
            enter = fadeIn() + slideInHorizontally { it },
            exit = fadeOut() + slideOutHorizontally { it },
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            NovelCommentsDrawer(
                chapterTitle = state.currentChapter?.title.orEmpty(),
                comments = state.chapterComments,
                isLoading = state.isLoadingComments,
                error = state.commentsError,
                onRefresh = { onAction(NovelReaderAction.RefreshComments) },
                onDismiss = { onAction(NovelReaderAction.ToggleCommentsDrawer) },
            )
        }

        // Fullscreen Zoomable Illustration Lightbox
        state.activeLightboxImage?.let { imgReq ->
            val zoomState = rememberCoilZoomState()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f)),
            ) {
                CoilZoomAsyncImage(
                    model = imgReq,
                    contentDescription = "小说插画大图预览",
                    zoomState = zoomState,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                    onTap = { onAction(NovelReaderAction.OpenImageLightbox(null)) },
                )
                IconButton(
                    onClick = { onAction(NovelReaderAction.OpenImageLightbox(null)) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp),
                ) {
                    Icon(
                        imageVector = MiuixIcons.Close,
                        contentDescription = "关闭插画",
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun NovelScrollViewport(
    state: NovelReaderState,
    palette: NovelThemePalette,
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
        val headingTop = with(density) { 8.dp.roundToPx() }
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
                .widthIn(max = 820.dp)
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
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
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
                                .padding(vertical = 8.dp)
                                .height(1.dp)
                                .background(palette.divider),
                        )
                    }
                    is NovelBlock.Image -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onAction(NovelReaderAction.OpenImageLightbox(block.image)) }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AsyncImage(
                                model = block.image,
                                contentDescription = block.caption ?: "小说插画 ${index + 1}",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp)),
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.divider.copy(alpha = 0.4f))
                            .padding(14.dp),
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
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(
                        text = "上一章",
                        enabled = state.hasPrevChapter,
                        onClick = { onAction(NovelReaderAction.PrevChapter) },
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = if (state.hasNextChapter) "下一章" else "已是终章",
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
            (minOf(maxWidth, 780.dp).roundToPx() - 2 * padding.roundToPx()).coerceAtLeast(1)
        }
        val footerHeightPx = measurer.measure("1 / 1", style = footerStyle).size.height
        val spacingPx = with(density) { spacing.roundToPx() }
        val pageHeightPx = with(density) {
            (maxHeight.roundToPx() - 2 * 12.dp.roundToPx() - footerHeightPx - spacingPx).coerceAtLeast(1)
        }
        val imageHeight = minOf(180.dp, with(density) { pageHeightPx.toDp() })
        val footerSpace = with(density) { footerHeightPx.toDp() } + spacing
        val imageHeightPx = with(density) { imageHeight.roundToPx() }
        val dividerHeightPx = with(density) { 1.dp.roundToPx() }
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
                    .widthIn(max = 780.dp)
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
                        Text(text = "（空白页）", color = palette.secondaryText)
                    }
                } else {
                    Box(Modifier.fillMaxSize().padding(horizontal = padding, vertical = 12.dp)) {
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
                                        Box(Modifier.fillMaxWidth().height(1.dp).background(palette.divider))
                                    }
                                    is NovelPageSegment.ImageSegment -> {
                                        AsyncImage(
                                            model = segment.block.image,
                                            contentDescription = segment.block.caption ?: "小说插画",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(imageHeight)
                                                .clip(RoundedCornerShape(10.dp))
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

@Composable
private fun NovelBottomHud(
    state: NovelReaderState,
    backdrop: LayerBackdrop?,
    blurStyle: TopBarBlurStyle,
    onAction: (NovelReaderAction) -> Unit,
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
                        onClick = { onAction(NovelReaderAction.PrevChapter) },
                        enabled = state.hasPrevChapter,
                    ) {
                        Icon(
                            imageVector = MiuixIcons.ChevronBackward,
                            contentDescription = "上一章",
                            tint = hudInk.copy(alpha = if (state.hasPrevChapter) 1f else 0.38f),
                        )
                    }

                    var seekRatio by remember(state.currentChapter?.id) { mutableStateOf<Float?>(null) }
                    Slider(
                        value = seekRatio ?: state.progressRatio,
                        onValueChange = { seekRatio = it },
                        onValueChangeFinished = {
                            seekRatio?.let { ratio ->
                                onAction(NovelReaderAction.SeekToCharOffset((ratio * (state.totalChars - 1)).roundToInt()))
                            }
                            seekRatio = null
                        },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f),
                    )

                    Text(
                        text = "${(state.progressRatio * 100).roundToInt()}%",
                        style = MiuixTheme.textStyles.footnote1,
                        color = hudInk,
                        modifier = Modifier.widthIn(min = 40.dp),
                    )

                    IconButton(
                        onClick = { onAction(NovelReaderAction.NextChapter) },
                        enabled = state.hasNextChapter,
                    ) {
                        Icon(
                            imageVector = MiuixIcons.ChevronForward,
                            contentDescription = "下一章",
                            tint = hudInk.copy(alpha = if (state.hasNextChapter) 1f else 0.38f),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NovelReadingMode.entries.forEach { mode ->
                        val selected = state.preferences.readingMode == mode
                        NovelChip(
                            label = mode.label,
                            selected = selected,
                            onClick = { onAction(NovelReaderAction.UpdateReadingMode(mode)) },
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
private fun NovelSettingsOverlay(
    state: NovelReaderState,
    onAction: (NovelReaderAction) -> Unit,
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
                .height(450.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "小说排版与护眼主题", style = MiuixTheme.textStyles.title4)
                IconButton(onClick = { onAction(NovelReaderAction.ToggleSettingsSheet) }) {
                    Icon(imageVector = MiuixIcons.Close, contentDescription = "关闭")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "仅对本书生效", style = MiuixTheme.textStyles.body1)
                    Text(
                        text = if (state.isPerBookOverride) "当前为本书独立排版" else "当前沿用全局默认设置",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Switch(
                    checked = state.isPerBookOverride,
                    onCheckedChange = { onAction(NovelReaderAction.TogglePerBookScope(it)) },
                )
            }

            SmallTitle(text = "阅读模式")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NovelReadingMode.entries.forEach { mode ->
                    NovelChip(
                        label = mode.label,
                        selected = state.preferences.readingMode == mode,
                        onClick = { onAction(NovelReaderAction.UpdateReadingMode(mode)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            SmallTitle(text = "护眼纸张与夜间配色")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NovelTheme.entries.forEach { theme ->
                    val pal = theme.palette()
                    val selected = state.preferences.theme == theme
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(pal.background)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MiuixTheme.colorScheme.primary else pal.divider,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { onAction(NovelReaderAction.UpdateTheme(theme)) }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = theme.label,
                            color = pal.text,
                            style = MiuixTheme.textStyles.footnote1,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }

            SmallTitle(text = "字体大小 (${state.preferences.fontSizeSp} sp)")
            Slider(
                value = state.preferences.fontSizeSp.toFloat(),
                onValueChange = { onAction(NovelReaderAction.UpdateFontSize(it.roundToInt())) },
                valueRange = 12f..32f,
            )

            val lineHeightLabel = "${(state.preferences.lineHeightMultiplier * 10).roundToInt() / 10.0}x"
            SmallTitle(text = "行距 ($lineHeightLabel)")
            Slider(
                value = state.preferences.lineHeightMultiplier,
                onValueChange = { onAction(NovelReaderAction.UpdateLineHeight(it)) },
                valueRange = 1.2f..2.2f,
            )

            SmallTitle(text = "段间距 (${state.preferences.paragraphSpacingDp} dp)")
            Slider(
                value = state.preferences.paragraphSpacingDp.toFloat(),
                onValueChange = { onAction(NovelReaderAction.UpdateParagraphSpacing(it.roundToInt())) },
                valueRange = 4f..32f,
            )

            SmallTitle(text = "左右页边距 (${state.preferences.paddingHorizontalDp} dp)")
            Slider(
                value = state.preferences.paddingHorizontalDp.toFloat(),
                onValueChange = { onAction(NovelReaderAction.UpdateHorizontalPadding(it.roundToInt())) },
                valueRange = 10f..44f,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "段首缩进两字符", style = MiuixTheme.textStyles.body1)
                Switch(
                    checked = state.preferences.firstLineIndent,
                    onCheckedChange = { onAction(NovelReaderAction.UpdateFirstLineIndent(it)) },
                )
            }

            if (state.isPerBookOverride) {
                TextButton(
                    text = "恢复全局排版默认",
                    onClick = { onAction(NovelReaderAction.ResetPerBookOverride) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun NovelChapterDrawer(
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
                        Text(
                            text = ch.title,
                            style = MiuixTheme.textStyles.body2,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                isCurrent -> "当前"
                                ch.isRead -> "已读"
                                ch.lastPageRead > 0 -> "续读"
                                else -> "未读"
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
private fun NovelCommentsDrawer(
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
                    Text(text = "本章书评 (${comments.size})", style = MiuixTheme.textStyles.title4)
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
                isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    InfiniteProgressIndicator()
                }
                error != null -> Column(Modifier.padding(16.dp)) {
                    Text(text = error, style = MiuixTheme.textStyles.body2)
                    TextButton(text = "重试", onClick = onRefresh)
                }
                comments.isEmpty() -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(text = "本章暂无书评", style = MiuixTheme.textStyles.body2)
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(comments, key = { _, c -> c.id }) { _, c ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(text = c.author, style = MiuixTheme.textStyles.footnote1, fontWeight = FontWeight.SemiBold)
                                Text(text = c.content, style = MiuixTheme.textStyles.body2)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NovelChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val fg = if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = fg, style = MiuixTheme.textStyles.footnote1)
    }
}
