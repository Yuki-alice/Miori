package com.miori.shared.detail

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import com.miori.core.database.repository.ChapterDownloadRecord
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.Comment
import com.miori.core.model.CommentSegment
import com.miori.core.model.MediaItem
import com.miori.core.model.MediaType
import com.miori.core.ui.components.MediaCoverShape
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.effect.BlurredBar
import com.miori.core.ui.effect.ContinuousGlassBottomBar
import com.miori.core.ui.effect.rememberBarBackdrop
import com.miori.feature.comic.local.toCoilCoverModel
import com.miori.shared.ui.WindowSizeTier
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.serialization.json.JsonElement
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.HorizontalDivider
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
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Sort
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalLayoutApi::class)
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

    Box(modifier = Modifier.fillMaxSize()) {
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
            bottomBar = {
                if (state.isMultiSelectActive) {
                    MultiSelectActionBar(
                        isRemote = isRemote,
                        backdrop = backdrop,
                        blurStyle = blurStyle,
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
                        Card(modifier = Modifier.padding(24.dp).widthIn(max = 420.dp).fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(text = "详情加载失败", style = MiuixTheme.textStyles.title4)
                                Text(text = state.error, style = MiuixTheme.textStyles.body2)
                                TextButton(
                                    text = "重试",
                                    onClick = { onAction(ComicDetailAction.RefreshRemoteDetail) },
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                )
                            }
                        }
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

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                    .background(MiuixTheme.colorScheme.surface),
            ) {
                val tier = WindowSizeTier.fromWidth(maxWidth)
                if (tier == WindowSizeTier.EXPANDED) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = innerPadding.calculateTopPadding() + 12.dp,
                                bottom = innerPadding.calculateBottomPadding() + 12.dp,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .width(360.dp)
                                .fillMaxHeight()
                                .appVerticalScroll()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            toast?.let { msg -> DetailToastCard(msg) }
                            if (state.isRefreshing) SyncingMetadataCard()
                            MediaHeaderCard(
                                media = media,
                                state = state,
                                isRemote = isRemote,
                                onAction = onAction,
                                onReadChapter = onReadChapter,
                            )
                        }

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .appVerticalScroll(scrollBehavior),
                            overscrollEffect = null,
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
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
                                bottom = innerPadding.calculateBottomPadding() + 24.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            toast?.let { msg -> item { DetailToastCard(msg) } }
                            if (state.isRefreshing) item { SyncingMetadataCard() }
                            item {
                                MediaHeaderCard(
                                    media = media,
                                    state = state,
                                    isRemote = isRemote,
                                    onAction = onAction,
                                    onReadChapter = onReadChapter,
                                )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MediaHeaderCard(
    media: LibraryMediaRecord,
    state: ComicDetailUiState,
    isRemote: Boolean,
    onAction: (ComicDetailAction) -> Unit,
    onReadChapter: (mediaId: String, chapterId: String) -> Unit,
) {
    var expandDescription by remember(media.id) { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier
                        .width(108.dp)
                        .aspectRatio(0.72f)
                        .clip(MediaCoverShape)
                        .background(MiuixTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    val cover = media.toCoilCoverModel()
                    if (cover != null) {
                        AsyncImage(
                            model = cover,
                            contentDescription = media.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            text = media.title.take(2).uppercase(),
                            style = MiuixTheme.textStyles.title2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = media.title,
                        style = MiuixTheme.textStyles.title3,
                        fontWeight = FontWeight.Bold,
                    )
                    if (media.authors.isNotEmpty()) {
                        Text(
                            text = media.authors.joinToString(" · "),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    val typeLabel = if (media.mediaType == MediaType.NOVEL) "小说" else "漫画"
                    val unit = if (media.mediaType == MediaType.NOVEL) "章" else "话"
                    Text(
                        text = "$typeLabel · ${if (media.sourceId == "local") "本地" else media.sourceId.substringAfterLast('.')} · 共 ${media.totalChapters} $unit · 未读 ${media.unreadChapters} $unit",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            media.description?.let { desc ->
                if (desc.isNotBlank()) {
                    Text(
                        text = desc,
                        style = MiuixTheme.textStyles.body2,
                        maxLines = if (expandDescription) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { expandDescription = !expandDescription },
                    )
                }
            }

            if (media.tagGroups.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    media.tagGroups.forEach { (namespace, tags) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = namespace,
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                tags.forEach { tag ->
                                    TagChip(
                                        label = tag,
                                        clickable = isRemote,
                                        onClick = { onAction(ComicDetailAction.ClickTag(namespace, tag)) },
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (media.tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    media.tags.forEach { tag ->
                        TagChip(
                            label = tag,
                            clickable = isRemote,
                            onClick = { onAction(ComicDetailAction.ClickTag("tag", tag)) },
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isRemote) {
                    TextButton(
                        text = if (media.inLibrary) "已在书架" else "加入书架",
                        onClick = { onAction(ComicDetailAction.ToggleInLibrary) },
                    )
                    TextButton(
                        text = "下载未读",
                        onClick = { onAction(ComicDetailAction.DownloadAllUnread) },
                    )
                }
                if (media.inLibrary) {
                    val catBadge = if (state.assignedCategoryIds.isNotEmpty()) {
                        " (${state.assignedCategoryIds.size})"
                    } else {
                        ""
                    }
                    TextButton(
                        text = "分类$catBadge",
                        onClick = { onAction(ComicDetailAction.SetCategoryDialogVisible(true)) },
                    )
                }
            }

            state.resumeChapter?.let { target ->
                val cta = if (target.lastPageRead > 0 && !target.isRead) {
                    if (media.mediaType == MediaType.NOVEL) {
                        "继续阅读 · ${target.title}"
                    } else {
                        "继续阅读 · ${target.title} (P.${target.lastPageRead + 1})"
                    }
                } else if (media.lastReadAt != null) {
                    "继续阅读 · ${target.title}"
                } else {
                    "开始阅读 · ${target.title}"
                }
                TextButton(
                    text = cta,
                    onClick = { onReadChapter(media.id, target.id) },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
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
        item {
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

    if (state.selectedSection == DetailSectionTab.CHAPTERS || !state.supportsComments || !isRemote) {
        if (state.groups.size > 1) {
            item {
                val selectedIdx = state.groups.indexOf(state.selectedGroup).coerceAtLeast(0)
                TabRow(
                    tabs = state.groups,
                    selectedTabIndex = selectedIdx,
                    onTabSelected = { idx -> onAction(ComicDetailAction.SelectGroup(state.groups[idx])) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "章节列表 (${state.visibleChapters.size}) · 长按可多选",
                    style = MiuixTheme.textStyles.title4,
                )
                Text(
                    text = if (state.sortDescending) "倒序" else "正序",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }

        items(state.visibleChapters, key = { it.id }) { chapter ->
            val download = state.downloadsByChapterId[chapter.id]
            val selected = chapter.id in state.selectedChapterIds
            ChapterListItemCard(
                media = media,
                chapter = chapter,
                download = download,
                isRemote = isRemote,
                isMultiSelectActive = state.isMultiSelectActive,
                selected = selected,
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
            item {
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
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    InfiniteProgressIndicator()
                }
            }
        } else if (state.comments.isEmpty()) {
            item {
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
                CommentCard(
                    comment = comment,
                    onToggleLike = { onAction(ComicDetailAction.ToggleLikeComment(comment)) },
                )
            }

            if (state.commentsHasNext) {
                item {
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChapterListItemCard(
    media: LibraryMediaRecord,
    chapter: ChapterRecord,
    download: ChapterDownloadRecord?,
    isRemote: Boolean,
    isMultiSelectActive: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onAction: (ComicDetailAction) -> Unit,
) {
    val cardModifier = Modifier
        .fillMaxWidth()
        .alpha(if (chapter.isRead && !selected) 0.58f else 1f)
        .then(
            if (selected) {
                Modifier.border(2.dp, MiuixTheme.colorScheme.primary, RoundedCornerShape(14.dp))
            } else {
                Modifier
            },
        )
        .combinedClickable(onClick = onClick, onLongClick = onLongClick)

    Card(modifier = cardModifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isMultiSelectActive) {
                Checkbox(
                    state = if (selected) ToggleableState.On else ToggleableState.Off,
                    onClick = onClick,
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = chapter.title,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = buildString {
                    when (chapter.storageType) {
                        ChapterStorageType.EPUB -> append("EPUB 章节")
                        ChapterStorageType.TXT -> append("TXT 分章")
                        ChapterStorageType.ZIP_ARCHIVE -> append("${chapter.pageCount} 页 · CBZ/ZIP")
                        ChapterStorageType.DIRECTORY -> append("${chapter.pageCount} 页")
                        ChapterStorageType.REMOTE -> {
                            if (media.mediaType == MediaType.NOVEL) {
                                append("小说章节")
                            } else if (chapter.pageCount > 0) {
                                append("${chapter.pageCount} 页")
                            } else {
                                append("在线章节")
                            }
                            if (download?.status == DownloadStatus.COMPLETED) {
                                append(" · 已缓存离线")
                            } else {
                                append(" · 在线")
                            }
                        }
                    }
                    if (chapter.lastPageRead > 0 && !chapter.isRead) {
                        if (media.mediaType == MediaType.COMIC) {
                            append(" · 读至 P.${chapter.lastPageRead + 1}")
                        } else {
                            append(" · 已阅读部分")
                        }
                    } else if (chapter.isRead) {
                        append(" · 已读")
                    }
                }
                Text(
                    text = meta,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            if (!isMultiSelectActive) {
                Spacer(modifier = Modifier.width(6.dp))
                if (isRemote) {
                    if (download?.status == DownloadStatus.COMPLETED && media.mediaType == MediaType.COMIC) {
                        TextButton(
                            text = "导出CBZ",
                            onClick = { onAction(ComicDetailAction.ExportChapterCbz(chapter)) },
                        )
                    }
                    ChapterDownloadAction(
                        download = download,
                        onStart = { onAction(ComicDetailAction.DownloadChapter(chapter.id)) },
                        onCancel = { onAction(ComicDetailAction.CancelChapterDownload(chapter.id)) },
                        onDelete = { onAction(ComicDetailAction.DeleteChapterDownload(chapter.id)) },
                    )
                }
                TextButton(
                    text = if (chapter.isRead) "标未读" else "标已读",
                    onClick = { onAction(ComicDetailAction.ToggleChapterRead(chapter)) },
                )
            }
        }
    }
}

@Composable
private fun MultiSelectActionBar(
    isRemote: Boolean,
    backdrop: LayerBackdrop?,
    blurStyle: TopBarBlurStyle,
    onMarkRead: () -> Unit,
    onMarkUnread: () -> Unit,
    onMarkPreviousRead: () -> Unit,
    onDownload: () -> Unit,
) {
    ContinuousGlassBottomBar(
        backdrop = backdrop,
        style = blurStyle,
    ) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    text = "标已读",
                    onClick = onMarkRead,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "标未读",
                    onClick = onMarkUnread,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "此前已读",
                    onClick = onMarkPreviousRead,
                    modifier = Modifier.weight(1f),
                )
                if (isRemote) {
                    TextButton(
                        text = "下载",
                        onClick = onDownload,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChapterDownloadAction(
    download: ChapterDownloadRecord?,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    when (download?.status) {
        null -> TextButton(text = "缓存", onClick = onStart)
        DownloadStatus.QUEUED -> TextButton(text = "排队·取消", onClick = onCancel)
        DownloadStatus.DOWNLOADING -> TextButton(
            text = "${download.downloadedPages}/${download.totalPages.coerceAtLeast(1)}·取消",
            onClick = onCancel,
        )
        DownloadStatus.PAUSED -> TextButton(text = "暂停·取消", onClick = onCancel)
        DownloadStatus.COMPLETED -> TextButton(text = "删缓存", onClick = onDelete)
        DownloadStatus.FAILED -> TextButton(text = "重试", onClick = onStart)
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
private fun TagChip(
    label: String,
    clickable: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MiuixTheme.colorScheme.surfaceVariant)
            .then(if (clickable) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            text = if (clickable) "# $label" else label,
            style = MiuixTheme.textStyles.footnote2,
            color = if (clickable) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
        )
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
