package com.miori.shared.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.miori.core.database.repository.CategoryRecord
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.SourceFailure
import com.miori.core.ui.components.AppErrorState
import com.miori.core.model.Comment
import com.miori.core.model.CommentSegment
import com.miori.core.model.MediaItem
import com.miori.core.model.MediaType
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.effect.BlurredBar
import com.miori.core.ui.effect.rememberBarBackdrop
import com.miori.shared.ui.WindowSizeTier
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.serialization.json.JsonElement
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Sort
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
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = MiuixScrollBehavior(topBarState)
    val backdrop = rememberBarBackdrop(enabled = blurStyle != TopBarBlurStyle.OFF)
    val barColor = if (backdrop != null && blurStyle != TopBarBlurStyle.OFF) {
        Color.Transparent
    } else {
        MiuixTheme.colorScheme.surface
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val tier = WindowSizeTier.fromWidth(maxWidth)
        val expanded = tier == WindowSizeTier.EXPANDED
        val readTarget = state.resumeChapter.takeUnless { state.isMultiSelectActive }
        Scaffold(
            topBar = {
                BlurredBar(backdrop = backdrop, style = blurStyle) {
                    SmallTopAppBar(
                        title = if (state.isMultiSelectActive) {
                            "已选 ${state.selectedChapterIds.size} 章"
                        } else {
                            media?.title ?: fallbackTitle
                        },
                        color = barColor,
                        scrollBehavior = scrollBehavior,
                        navigationIcon = {
                            IconButton(
                                onClick = {
                                    if (state.isMultiSelectActive) {
                                        onAction(ComicDetailAction.ClearChapterSelection)
                                    } else {
                                        onBack()
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = if (state.isMultiSelectActive) MiuixIcons.Close else MiuixIcons.Back,
                                    contentDescription = if (state.isMultiSelectActive) "退出多选" else "返回",
                                )
                            }
                        },
                        actions = {
                            if (state.isMultiSelectActive) {
                                TextButton(
                                    text = "全选",
                                    onClick = { onAction(ComicDetailAction.SelectAllVisibleChapters) },
                                )
                            } else {
                                if (isRemote) {
                                    IconButton(onClick = { onAction(ComicDetailAction.RefreshRemoteDetail) }) {
                                        Icon(imageVector = MiuixIcons.Refresh, contentDescription = "刷新远程详情")
                                    }
                                }
                                IconButton(onClick = { onAction(ComicDetailAction.ToggleSortOrder) }) {
                                    Icon(imageVector = MiuixIcons.Sort, contentDescription = "切换正倒序")
                                }
                            }
                        },
                    )
                }
            },
            floatingActionButton = {
                if (!expanded && media != null && readTarget != null) {
                    DetailReadButton(media, readTarget) { onReadChapter(media.id, readTarget.id) }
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
                return@Scaffold
            }

            val bottomInset = innerPadding.calculateBottomPadding()
            val floatingInset = 84.dp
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
                                start = 16.dp,
                                end = 16.dp,
                                top = innerPadding.calculateTopPadding() + 12.dp,
                                bottom = bottomInset + if (state.isMultiSelectActive) floatingInset else 12.dp,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .width(360.dp)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .appVerticalScroll()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                toast?.let { msg -> DetailToastCard(msg) }
                                if (state.isRefreshing) SyncingMetadataCard()
                                failureCard()
                                MediaHeaderCard(media, state, isRemote, expanded = true, onAction = onAction)
                            }
                            if (readTarget != null) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterEnd,
                                ) {
                                    DetailReadButton(media, readTarget) { onReadChapter(media.id, readTarget.id) }
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .appVerticalScroll(scrollBehavior),
                            overscrollEffect = null,
                            contentPadding = PaddingValues(bottom = 24.dp),
                        ) {
                            chaptersAndCommentsItems(
                                media = media,
                                state = state,
                                isRemote = isRemote,
                                onAction = onAction,
                                onReadChapter = onReadChapter,
                                onOpenRecommendation = onOpenRecommendation,
                            )
                        }
                    }
                } else {
                    val hasFloatingControls = state.isMultiSelectActive || readTarget != null
                    Box(
                        modifier = Modifier.fillMaxSize().padding(
                            bottom = bottomInset + if (hasFloatingControls) floatingInset else 0.dp,
                        ),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .then(if (tier == WindowSizeTier.MEDIUM) Modifier.widthIn(max = 760.dp) else Modifier)
                                .fillMaxSize()
                                .appVerticalScroll(scrollBehavior),
                            overscrollEffect = null,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = innerPadding.calculateTopPadding() + 12.dp,
                                bottom = 24.dp,
                            ),
                        ) {
                            toast?.let { msg -> detailSectionItem { DetailToastCard(msg) } }
                            if (state.isRefreshing) detailSectionItem { SyncingMetadataCard() }
                            if (state.error != null) detailSectionItem { failureCard() }
                            detailSectionItem {
                                MediaHeaderCard(media, state, isRemote, expanded = false, onAction = onAction)
                            }
                            chaptersAndCommentsItems(
                                media = media,
                                state = state,
                                isRemote = isRemote,
                                onAction = onAction,
                                onReadChapter = onReadChapter,
                                onOpenRecommendation = onOpenRecommendation,
                            )
                        }
                    }
                }
            }
        }

        if (state.showCategoryDialog) {
            AssignCategoryModal(
                categories = state.categories,
                assignedIds = state.assignedCategoryIds,
                onToggleCategory = { catId -> onAction(ComicDetailAction.ToggleCategoryAssignment(catId)) },
                onCreateAndAssign = { name -> onAction(ComicDetailAction.CreateAndAssignCategory(name)) },
                onDismiss = { onAction(ComicDetailAction.SetCategoryDialogVisible(false)) },
            )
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

private fun LazyListScope.detailSectionItem(content: @Composable () -> Unit) {
    item {
        Box(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) { content() }
    }
}

private fun LazyListScope.chaptersAndCommentsItems(
    media: LibraryMediaRecord,
    state: ComicDetailUiState,
    isRemote: Boolean,
    onAction: (ComicDetailAction) -> Unit,
    onReadChapter: (mediaId: String, chapterId: String) -> Unit,
    onOpenRecommendation: (sourceId: String, item: MediaItem) -> Unit,
) {
    if (state.supportsComments && isRemote) {
        detailSectionItem {
            val sectionTabs = DetailSectionTab.entries.map { it.title }
            TabRow(
                tabs = sectionTabs,
                selectedTabIndex = state.selectedSection.ordinal,
                onTabSelected = { idx ->
                    onAction(ComicDetailAction.SelectSection(DetailSectionTab.entries[idx]))
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    val showsChapters = state.selectedSection == DetailSectionTab.CHAPTERS || !state.supportsComments || !isRemote
    if (showsChapters) {
        if (state.groups.size > 1) {
            detailSectionItem {
                val selectedIdx = state.groups.indexOf(state.selectedGroup).coerceAtLeast(0)
                TabRow(
                    tabs = state.groups,
                    selectedTabIndex = selectedIdx,
                    onTabSelected = { idx -> onAction(ComicDetailAction.SelectGroup(state.groups[idx])) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item(key = "chapter-group-header") {
            ChapterGroupHeader(count = state.visibleChapters.size, sortDescending = state.sortDescending)
        }

        itemsIndexed(state.visibleChapters, key = { _, chapter -> "chapter:${chapter.id}" }) { index, chapter ->
            val download = state.downloadsByChapterId[chapter.id]
            val selected = chapter.id in state.selectedChapterIds
            ChapterListItem(
                mediaType = media.mediaType,
                chapter = chapter,
                download = download,
                isRemote = isRemote,
                isMultiSelectActive = state.isMultiSelectActive,
                selected = selected,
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
    } else {
        if (state.canPostComment) {
            detailSectionItem {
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
            detailSectionItem {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    InfiniteProgressIndicator()
                }
            }
        } else if (state.comments.isEmpty()) {
            detailSectionItem {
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
                Box(modifier = Modifier.padding(bottom = 12.dp)) {
                    CommentCard(
                        comment = comment,
                        onToggleLike = { onAction(ComicDetailAction.ToggleLikeComment(comment)) },
                    )
                }
            }

            if (state.commentsHasNext) {
                detailSectionItem {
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

    if (state.recommendations.isNotEmpty() && isRemote) {
        item {
            Column(
                modifier = Modifier.padding(top = if (showsChapters) 12.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = "相关推荐", style = MiuixTheme.textStyles.title4)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.recommendations, key = { "${it.mediaType}:${it.id}" }) { rec ->
                        Card(
                            modifier = Modifier
                                .width(120.dp)
                                .clickable { onOpenRecommendation(media.sourceId, rec) },
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.72f)
                                        .background(MiuixTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (rec.cover != null) {
                                        AsyncImage(
                                            model = rec.cover,
                                            contentDescription = rec.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Text(text = rec.title.take(2), style = MiuixTheme.textStyles.title4)
                                    }
                                }
                                Text(
                                    text = rec.title,
                                    style = MiuixTheme.textStyles.footnote2,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(8.dp),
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
private fun AssignCategoryModal(
    categories: List<CategoryRecord>,
    assignedIds: Set<String>,
    onToggleCategory: (String) -> Unit,
    onCreateAndAssign: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var quickName by remember { mutableStateOf("") }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = MiuixTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 440.dp)
                .heightIn(max = 520.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {},
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = "选择所属分类", style = MiuixTheme.textStyles.title4)
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = MiuixIcons.Close, contentDescription = "关闭")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextField(
                        value = quickName,
                        onValueChange = { quickName = it },
                        label = "快速新建并勾选分类",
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
                        text = "暂无书架分类，请在上方创建。",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(categories, key = { it.id }) { cat ->
                            val checked = cat.id in assignedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleCategory(cat.id) }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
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
            }
        }
    }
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
