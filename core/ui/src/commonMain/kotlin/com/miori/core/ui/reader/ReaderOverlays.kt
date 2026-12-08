package com.miori.core.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.Comment
import com.miori.core.model.CommentSegment
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.AppStatusBanner
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.effect.BlurredBar
import com.miori.core.ui.resources.Res
import com.miori.core.ui.resources.reader_back
import com.miori.core.ui.resources.reader_change_chapter_order
import com.miori.core.ui.resources.reader_chapter_comments
import com.miori.core.ui.resources.reader_chapter_list
import com.miori.core.ui.resources.reader_chapter_list_count
import com.miori.core.ui.resources.reader_chapter_order_ascending
import com.miori.core.ui.resources.reader_chapter_order_descending
import com.miori.core.ui.resources.reader_close
import com.miori.core.ui.resources.reader_comment_image_tag
import com.miori.core.ui.resources.reader_comment_spoiler
import com.miori.core.ui.resources.reader_comments_refresh
import com.miori.core.ui.resources.reader_empty_chapters
import com.miori.core.ui.resources.reader_empty_chapters_summary
import com.miori.core.ui.resources.reader_likes_count
import com.miori.core.ui.resources.reader_no_comments
import com.miori.core.ui.resources.reader_no_comments_summary
import com.miori.core.ui.resources.reader_retry
import com.miori.core.ui.resources.reader_settings
import com.miori.core.ui.resources.reader_show_current
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.AppTheme
import com.miori.core.ui.theme.MotionTokens
import com.miori.core.ui.theme.ReaderChrome
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ReaderScrim(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(MotionTokens.tween()),
        exit = fadeOut(MotionTokens.tween(MotionTokens.durationShort)),
        modifier = modifier.fillMaxSize(),
    ) {
        val interaction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f))
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onDismiss,
                ),
        )
    }
}

@Composable
fun ReaderTopHudBar(
    visible: Boolean,
    title: String,
    subtitle: String,
    isRemoteMedia: Boolean,
    backdrop: LayerBackdrop?,
    blurStyle: TopBarBlurStyle,
    hudBarColor: Color,
    onBack: () -> Unit,
    onOpenComments: () -> Unit,
    onOpenChapters: () -> Unit,
    onOpenSettings: () -> Unit,
    settingsContentDescription: String = stringResource(Res.string.reader_settings),
    modifier: Modifier = Modifier,
    chrome: ReaderChrome? = null,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(MotionTokens.tween()) + slideInVertically(MotionTokens.tween()) { -it },
        exit = fadeOut(MotionTokens.tween(MotionTokens.durationShort)) + slideOutVertically(MotionTokens.tween()) { -it },
        modifier = modifier,
    ) {
        val barContent: @Composable () -> Unit = {
            BlurredBar(
                backdrop = backdrop,
                style = blurStyle,
                modifier = Modifier.fillMaxWidth(),
                surfaceColor = chrome?.barSurface ?: MiuixTheme.colorScheme.surface,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SmallTopAppBar(
                        title = title,
                        color = hudBarColor,
                        subtitle = subtitle,
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(imageVector = AppIcons.Back, contentDescription = stringResource(Res.string.reader_back))
                            }
                        },
                        actions = {
                            if (isRemoteMedia) {
                                IconButton(onClick = onOpenComments) {
                                    Icon(imageVector = AppIcons.Messages, contentDescription = stringResource(Res.string.reader_chapter_comments))
                                }
                            }
                            IconButton(onClick = onOpenChapters) {
                                Icon(imageVector = AppIcons.ListView, contentDescription = stringResource(Res.string.reader_chapter_list))
                            }
                            IconButton(onClick = onOpenSettings) {
                                Icon(imageVector = AppIcons.Tune, contentDescription = settingsContentDescription)
                            }
                        },
                    )
                    HorizontalDivider(color = chrome?.divider ?: AppTheme.semantic.dividerSubtle)
                }
            }
        }
        if (chrome == null) {
            barContent()
        } else {
            val baseColors = MiuixTheme.colorScheme
            MiuixTheme(
                colors = baseColors.copy(
                    background = chrome.barSurface,
                    surface = chrome.barSurface,
                    onSurface = chrome.ink,
                    onSurfaceVariantSummary = chrome.ink.copy(alpha = 0.72f),
                ),
                textStyles = MiuixTheme.textStyles,
            ) {
                barContent()
            }
        }
    }
}

@Composable
fun ReaderIncognitoPill(
    visible: Boolean,
    text: String,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(MotionTokens.tween()),
        exit = fadeOut(MotionTokens.tween(MotionTokens.durationShort)),
        modifier = modifier,
    ) {
        Surface(
            color = MiuixTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(AppRadius.panel),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = AppSpacing.m, vertical = AppSpacing.compact),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AppIcons.Hide,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(AppSize.inlineIcon),
                )
                Text(
                    text = text,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
fun ReaderToastPill(
    message: String?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(MotionTokens.tween()),
        exit = fadeOut(MotionTokens.tween(MotionTokens.durationShort)),
        modifier = modifier,
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.82f),
            shape = RoundedCornerShape(AppRadius.panel),
        ) {
            Text(
                text = message.orEmpty(),
                color = Color.White,
                style = MiuixTheme.textStyles.body2,
                modifier = Modifier.padding(horizontal = AppSpacing.l, vertical = AppSpacing.s),
            )
        }
    }
}

@Composable
fun ReaderLoadingOverlay(
    isLoading: Boolean,
    message: String,
    contentColor: Color,
    delayMillis: Long = 180L,
    modifier: Modifier = Modifier,
) {
    var showIndicator by remember { mutableStateOf(false) }
    LaunchedEffect(isLoading) {
        if (!isLoading) {
            showIndicator = false
        } else {
            delay(delayMillis)
            showIndicator = true
        }
    }
    if (isLoading && showIndicator) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                InfiniteProgressIndicator()
                Spacer(modifier = Modifier.height(AppSpacing.m))
                Text(
                    text = message,
                    color = contentColor,
                    style = MiuixTheme.textStyles.body2,
                )
            }
        }
    }
}

@Composable
fun ReaderErrorCard(
    title: String,
    message: String,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(AppSpacing.xxl),
        contentAlignment = Alignment.Center,
    ) {
        Card(modifier = Modifier.widthIn(max = AppContentWidth.statusCard).fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(AppSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
            ) {
                Text(text = title, style = MiuixTheme.textStyles.title4)
                Text(text = message, style = MiuixTheme.textStyles.body2)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.tight),
                ) {
                    TextButton(
                        text = stringResource(Res.string.reader_back),
                        onClick = onBack,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = stringResource(Res.string.reader_retry),
                        onClick = onRetry,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
fun ReaderAdaptivePanel(
    visible: Boolean,
    isWide: Boolean,
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        ReaderScrim(visible = visible, onDismiss = onDismiss)
        val noRipple = remember { MutableInteractionSource() }
        if (isWide) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(MotionTokens.tween()) + slideInHorizontally(MotionTokens.tween()) { it },
                exit = fadeOut(MotionTokens.tween(MotionTokens.durationShort)) + slideOutHorizontally(MotionTokens.tween()) { it },
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                Surface(
                    color = MiuixTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(min = 320.dp, max = AppContentWidth.readerSidePanel)
                        .clickable(interactionSource = noRipple, indication = null) {},
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        VerticalDivider(color = AppTheme.semantic.dividerSubtle)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .navigationBarsPadding(),
                        ) {
                            PanelHeader(title = title, onDismiss = onDismiss)
                            HorizontalDivider(color = AppTheme.semantic.dividerSubtle)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = AppSpacing.l, vertical = AppSpacing.inset),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.inset),
                                content = content,
                            )
                        }
                    }
                }
            }
        } else {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(MotionTokens.tween()) + slideInVertically(MotionTokens.tween()) { it },
                exit = fadeOut(MotionTokens.tween(MotionTokens.durationShort)) + slideOutVertically(MotionTokens.tween()) { it },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Surface(
                    color = MiuixTheme.colorScheme.surface,
                    shape = RoundedCornerShape(topStart = AppRadius.panel, topEnd = AppRadius.panel),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = AppContentWidth.wideCard)
                        .navigationBarsPadding()
                        .clickable(interactionSource = noRipple, indication = null) {},
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = AppSpacing.tight, bottom = AppSpacing.xxs),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(AppRadius.indicator))
                                    .background(MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.28f)),
                            )
                        }
                        PanelHeader(title = title, onDismiss = onDismiss)
                        HorizontalDivider(color = AppTheme.semantic.dividerSubtle)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 520.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = AppSpacing.l, vertical = AppSpacing.inset),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.inset),
                            content = content,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelHeader(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.l, vertical = AppSpacing.tight),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            actions()
            IconButton(onClick = onDismiss) {
                Icon(imageVector = AppIcons.Close, contentDescription = stringResource(Res.string.reader_close))
            }
        }
    }
}

@Composable
fun ReaderSideDrawer(
    visible: Boolean,
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    headerActions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        ReaderScrim(visible = visible, onDismiss = onDismiss)
        val noRipple = remember { MutableInteractionSource() }
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(MotionTokens.tween()) + slideInHorizontally(MotionTokens.tween()) { it },
            exit = fadeOut(MotionTokens.tween(MotionTokens.durationShort)) + slideOutHorizontally(MotionTokens.tween()) { it },
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            Surface(
                color = MiuixTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(min = 280.dp, max = AppContentWidth.readerSidePanel)
                    .clickable(interactionSource = noRipple, indication = null) {},
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    VerticalDivider(color = AppTheme.semantic.dividerSubtle)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                    ) {
                        PanelHeader(
                            title = title,
                            subtitle = subtitle,
                            onDismiss = onDismiss,
                            actions = headerActions,
                        )
                        HorizontalDivider(color = AppTheme.semantic.dividerSubtle)
                        Column(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            content = content,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReaderChapterDrawer(
    visible: Boolean,
    chapters: List<ChapterRecord>,
    currentIndex: Int,
    onSelect: (ChapterRecord) -> Unit,
    onDismiss: () -> Unit,
    statusLabel: @Composable (chapter: ChapterRecord, isCurrent: Boolean) -> String,
) {
    var reversed by rememberSaveable { mutableStateOf(false) }
    val indexedChapters = remember(chapters, reversed) {
        val pairs = chapters.mapIndexed { idx, ch -> idx to ch }
        if (reversed) pairs.asReversed() else pairs
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val targetDisplayIndex = remember(indexedChapters, currentIndex) {
        indexedChapters.indexOfFirst { (idx, _) -> idx == currentIndex }
    }

    LaunchedEffect(visible, currentIndex, reversed) {
        if (visible && targetDisplayIndex >= 0) {
            listState.scrollToItem(targetDisplayIndex)
        }
    }

    ReaderSideDrawer(
        visible = visible,
        title = stringResource(Res.string.reader_chapter_list_count, chapters.size),
        subtitle = if (reversed) stringResource(Res.string.reader_chapter_order_descending) else stringResource(Res.string.reader_chapter_order_ascending),
        onDismiss = onDismiss,
        headerActions = {
            if (targetDisplayIndex >= 0) {
                TextButton(
                    text = stringResource(Res.string.reader_show_current),
                    onClick = {
                        scope.launch { listState.animateScrollToItem(targetDisplayIndex) }
                    },
                )
            }
            IconButton(onClick = { reversed = !reversed }) {
                Icon(
                    imageVector = AppIcons.Sort,
                    contentDescription = stringResource(Res.string.reader_change_chapter_order),
                )
            }
        },
    ) {
        if (chapters.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AppEmptyState(
                    title = stringResource(Res.string.reader_empty_chapters),
                    description = stringResource(Res.string.reader_empty_chapters_summary),
                    icon = AppIcons.ListView,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .appVerticalScroll(),
                overscrollEffect = null,
                contentPadding = PaddingValues(horizontal = AppSpacing.m, vertical = AppSpacing.tight),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.compact),
            ) {
                items(indexedChapters, key = { (_, ch) -> ch.id }) { (idx, ch) ->
                    val isCurrent = idx == currentIndex
                    val bg = if (isCurrent) {
                        MiuixTheme.colorScheme.primaryContainer
                    } else {
                        MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(AppRadius.chip))
                            .background(bg)
                            .clickable { onSelect(ch) }
                            .padding(horizontal = AppSpacing.m, vertical = AppSpacing.tight),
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
                        Spacer(modifier = Modifier.width(AppSpacing.s))
                        Text(
                            text = statusLabel(ch, isCurrent),
                            style = MiuixTheme.textStyles.footnote2,
                            color = if (isCurrent) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReaderCommentsDrawer(
    visible: Boolean,
    title: String,
    chapterTitle: String,
    comments: List<Comment>,
    isLoading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    ReaderSideDrawer(
        visible = visible,
        title = "$title (${comments.size})",
        subtitle = chapterTitle,
        onDismiss = onDismiss,
        headerActions = {
            IconButton(onClick = onRefresh) {
                Icon(imageVector = AppIcons.Refresh, contentDescription = stringResource(Res.string.reader_comments_refresh))
            }
        },
    ) {
        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    InfiniteProgressIndicator()
                }
            }
            error != null -> {
                Box(modifier = Modifier.fillMaxWidth().padding(AppSpacing.l)) {
                    AppStatusBanner(
                        message = error,
                        isError = true,
                        actionLabel = stringResource(Res.string.reader_retry),
                        onAction = onRefresh,
                    )
                }
            }
            comments.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AppEmptyState(
                        title = stringResource(Res.string.reader_no_comments),
                        description = stringResource(Res.string.reader_no_comments_summary),
                        icon = AppIcons.Messages,
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .appVerticalScroll(),
                    overscrollEffect = null,
                    contentPadding = PaddingValues(horizontal = AppSpacing.m, vertical = AppSpacing.tight),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                ) {
                    items(comments, key = { it.id }) { comment ->
                        var revealSpoiler by remember(comment.id) { mutableStateOf(false) }
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(AppSpacing.m),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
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
                                            text = stringResource(Res.string.reader_likes_count, likes),
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                }
                                val segs = comment.segments
                                if (!segs.isNullOrEmpty()) {
                                    segs.forEach { seg ->
                                        when (seg) {
                                            is CommentSegment.Text -> Text(
                                                text = seg.text,
                                                style = MiuixTheme.textStyles.body2,
                                            )
                                            is CommentSegment.Spoiler -> Text(
                                                text = if (revealSpoiler) seg.text else stringResource(Res.string.reader_comment_spoiler),
                                                style = MiuixTheme.textStyles.footnote1,
                                                color = MiuixTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(AppRadius.badge))
                                                    .clickable { revealSpoiler = !revealSpoiler }
                                                    .padding(vertical = AppSpacing.xxs),
                                            )
                                            is CommentSegment.Link -> Text(
                                                text = seg.text.ifBlank { seg.url },
                                                style = MiuixTheme.textStyles.footnote1,
                                                color = MiuixTheme.colorScheme.primary,
                                            )
                                            is CommentSegment.Image -> Text(
                                                text = stringResource(Res.string.reader_comment_image_tag),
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
