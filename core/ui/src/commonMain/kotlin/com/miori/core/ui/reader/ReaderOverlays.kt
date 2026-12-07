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
import com.miori.core.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
        enter = fadeIn(),
        exit = fadeOut(),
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
    settingsContentDescription: String = "阅读设置",
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier,
    ) {
        BlurredBar(
            backdrop = backdrop,
            style = blurStyle,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SmallTopAppBar(
                    title = title,
                    color = hudBarColor,
                    subtitle = subtitle,
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(imageVector = AppIcons.Back, contentDescription = "返回")
                        }
                    },
                    actions = {
                        if (isRemoteMedia) {
                            IconButton(onClick = onOpenComments) {
                                Icon(imageVector = AppIcons.Messages, contentDescription = "章节评论")
                            }
                        }
                        IconButton(onClick = onOpenChapters) {
                            Icon(imageVector = AppIcons.ListView, contentDescription = "章节目录")
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(imageVector = AppIcons.Tune, contentDescription = settingsContentDescription)
                        }
                    },
                )
                HorizontalDivider(color = AppTheme.semantic.dividerSubtle)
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
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            color = MiuixTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(20.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AppIcons.Hide,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(16.dp),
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
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.82f),
            shape = RoundedCornerShape(20.dp),
        ) {
            Text(
                text = message.orEmpty(),
                color = Color.White,
                style = MiuixTheme.textStyles.body2,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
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
                Spacer(modifier = Modifier.height(12.dp))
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
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(text = title, style = MiuixTheme.textStyles.title4)
                Text(text = message, style = MiuixTheme.textStyles.body2)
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
                enter = fadeIn() + slideInHorizontally { it },
                exit = fadeOut() + slideOutHorizontally { it },
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                Surface(
                    color = MiuixTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(min = 320.dp, max = 380.dp)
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
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                content = content,
                            )
                        }
                    }
                }
            }
        } else {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Surface(
                    color = MiuixTheme.colorScheme.surface,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .navigationBarsPadding()
                        .clickable(interactionSource = noRipple, indication = null) {},
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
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
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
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
            .padding(horizontal = 16.dp, vertical = 10.dp),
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
                Icon(imageVector = AppIcons.Close, contentDescription = "关闭")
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
            enter = fadeIn() + slideInHorizontally { it },
            exit = fadeOut() + slideOutHorizontally { it },
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            Surface(
                color = MiuixTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(min = 280.dp, max = 380.dp)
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
    statusLabel: (chapter: ChapterRecord, isCurrent: Boolean) -> String,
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
        title = "章节目录 (${chapters.size})",
        subtitle = if (reversed) "倒序排列" else "正序排列",
        onDismiss = onDismiss,
        headerActions = {
            if (targetDisplayIndex >= 0) {
                TextButton(
                    text = "定位",
                    onClick = {
                        scope.launch { listState.animateScrollToItem(targetDisplayIndex) }
                    },
                )
            }
            IconButton(onClick = { reversed = !reversed }) {
                Icon(
                    imageVector = AppIcons.Sort,
                    contentDescription = "切换章节排序",
                )
            }
        },
    ) {
        if (chapters.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AppEmptyState(
                    title = "暂无章节",
                    description = "未找到可阅读的章节列表。",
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
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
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
                Icon(imageVector = AppIcons.Refresh, contentDescription = "刷新评论")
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
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    AppStatusBanner(
                        message = error,
                        isError = true,
                        actionLabel = "重试",
                        onAction = onRefresh,
                    )
                }
            }
            comments.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AppEmptyState(
                        title = "暂无评论",
                        description = "当前章节还没有读者评论。",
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
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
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
                                val segs = comment.segments
                                if (!segs.isNullOrEmpty()) {
                                    segs.forEach { seg ->
                                        when (seg) {
                                            is CommentSegment.Text -> Text(
                                                text = seg.text,
                                                style = MiuixTheme.textStyles.body2,
                                            )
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
