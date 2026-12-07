package com.miori.shared.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.model.MediaItem
import com.miori.core.model.MediaStatus
import com.miori.core.model.MediaType
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.AppTagPill
import com.miori.core.ui.components.MediaCoverImage
import com.miori.feature.comic.local.toCoilCoverModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
internal fun DetailHeroSection(
    media: LibraryMediaRecord,
    state: ComicDetailUiState,
    isRemote: Boolean,
    expanded: Boolean,
) {
    val isNovel = media.mediaType == MediaType.NOVEL
    val unit = if (isNovel) "章" else "话"
    val type = if (isNovel) "小说" else "漫画"
    val source = if (isRemote) media.sourceId.substringAfterLast('.') else "本地"
    val statusText = when (media.status) {
        MediaStatus.ONGOING -> "连载中"
        MediaStatus.COMPLETED -> "已完结"
        MediaStatus.HIATUS -> "暂停更新"
        MediaStatus.CANCELLED -> "已停更"
        MediaStatus.UNKNOWN -> ""
    }
    val metaLine = buildString {
        append("$type · $source")
        if (statusText.isNotEmpty()) append(" · $statusText")
    }
    val surface = MiuixTheme.colorScheme.surface
    val cover = media.toCoilCoverModel()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(surface)
            .clipToBounds(),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clipToBounds(),
        ) {
            if (cover != null) {
                AsyncImage(
                    model = cover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (isRuntimeShaderSupported()) Modifier.blur(28.dp) else Modifier),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to surface.copy(alpha = 0.68f),
                            0.45f to surface.copy(alpha = 0.86f),
                            1.0f to surface,
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 60.dp, start = 16.dp, end = 16.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaCoverImage(
                    coverModel = cover,
                    contentDescription = null,
                    modifier = Modifier
                        .width(if (expanded) 118.dp else 104.dp)
                        .semantics { contentDescription = "作品封面" },
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = media.title,
                        style = MiuixTheme.textStyles.title3,
                        fontWeight = FontWeight.Bold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (media.authors.isNotEmpty()) {
                        Text(
                            text = media.authors.joinToString(" · "),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "$metaLine\n共 ${media.totalChapters} $unit · 未读 ${media.unreadChapters} $unit",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    if (!isNovel) {
                        state.resumeChapter?.takeIf { it.lastPageRead > 0 && !it.isRead }?.let { chapter ->
                            Text(
                                text = "上次读到第 ${chapter.lastPageRead + 1} 页",
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DetailQuickActionsRow(
    media: LibraryMediaRecord,
    state: ComicDetailUiState,
    isRemote: Boolean,
    onAction: (ComicDetailAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDownloadMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DetailHeaderAction(
            icon = if (media.inLibrary) AppIcons.Bookmarked else AppIcons.Bookmark,
            label = if (media.inLibrary) "已在书架" else "加入书架",
            active = media.inLibrary,
            modifier = Modifier.weight(1f),
            onClick = { onAction(ComicDetailAction.ToggleInLibrary) },
        )

        val categoryLabel = if (state.assignedCategoryIds.isEmpty()) {
            "分类"
        } else {
            "分类 (${state.assignedCategoryIds.size})"
        }
        DetailHeaderAction(
            icon = AppIcons.Tags,
            label = categoryLabel,
            active = state.assignedCategoryIds.isNotEmpty(),
            modifier = Modifier.weight(1f),
            onClick = { onAction(ComicDetailAction.SetCategoryDialogVisible(true)) },
        )

        DetailHeaderAction(
            icon = AppIcons.ReadingRecord,
            label = "阅读记录",
            active = media.lastReadAt != null || state.readingRecord.totalSeconds > 0L,
            modifier = Modifier.weight(1f),
            onClick = { onAction(ComicDetailAction.SetReadingRecordDialogVisible(true)) },
        )

        Box(modifier = Modifier.weight(1f)) {
            DetailHeaderAction(
                icon = AppIcons.Download,
                label = "下载",
                enabled = isRemote,
                modifier = Modifier.fillMaxWidth(),
                onClick = { showDownloadMenu = true },
            )
            if (isRemote) {
                OverlayListPopup(
                    show = showDownloadMenu,
                    alignment = PopupPositionProvider.Align.TopEnd,
                    onDismissRequest = { showDownloadMenu = false },
                ) {
                    val options = listOf(
                        "下载未读" to ComicDetailAction.DownloadAllUnread,
                        "下载后续 5 章" to ComicDetailAction.DownloadNextUnread(5),
                        "下载全部" to ComicDetailAction.DownloadAllChapters,
                    )
                    ListPopupColumn {
                        options.forEachIndexed { index, (label, action) ->
                            DropdownImpl(
                                text = label,
                                optionSize = options.size,
                                isSelected = false,
                                index = index,
                                onSelectedIndexChange = {
                                    showDownloadMenu = false
                                    onAction(action)
                                },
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
internal fun DetailIntroContent(
    media: LibraryMediaRecord,
    recommendations: List<MediaItem>,
    isRemote: Boolean,
    onClickTag: (namespace: String, tag: String) -> Unit,
    onOpenRecommendation: (sourceId: String, item: MediaItem) -> Unit,
) {
    var expandDescription by rememberSaveable(media.id) { mutableStateOf(false) }
    var expandTags by rememberSaveable(media.id) { mutableStateOf(false) }

    val description = media.description?.trim().orEmpty()
    val tagGroups = remember(media.tagGroups, media.tags) {
        if (media.tagGroups.isNotEmpty()) {
            media.tagGroups.entries
                .filter { it.value.isNotEmpty() }
                .map { it.key to it.value }
        } else if (media.tags.isNotEmpty()) {
            listOf("标签" to media.tags)
        } else {
            emptyList()
        }
    }
    val totalTagsCount = remember(tagGroups) { tagGroups.sumOf { it.second.size } }
    val hasTruncatedTags = tagGroups.size > 2 || totalTagsCount > 10

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (description.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "简介",
                        style = MiuixTheme.textStyles.title4,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = description,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = if (expandDescription) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (description.length > 96 || description.count { it == '\n' } >= 3) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { expandDescription = !expandDescription }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (expandDescription) "收起简介" else "展开简介",
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                            )
                            Icon(
                                imageVector = if (expandDescription) AppIcons.ExpandLess else AppIcons.ExpandMore,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        if (tagGroups.isNotEmpty()) {
            val visibleGroups = if (expandTags) {
                tagGroups
            } else {
                var remaining = 10
                buildList {
                    for ((namespace, tags) in tagGroups.take(2)) {
                        if (remaining <= 0) break
                        val sliced = tags.take(remaining)
                        if (sliced.isNotEmpty()) {
                            add(namespace to sliced)
                            remaining -= sliced.size
                        }
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "标签",
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (hasTruncatedTags) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { expandTags = !expandTags }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = if (expandTags) "收起标签" else "展开全部 ($totalTagsCount)",
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                )
                                Icon(
                                    imageVector = if (expandTags) AppIcons.ExpandLess else AppIcons.ExpandMore,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    visibleGroups.forEach { (namespace, tags) ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (media.tagGroups.isNotEmpty()) {
                                Text(
                                    text = namespace,
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                tags.forEach { tag ->
                                    AppTagPill(
                                        label = tag,
                                        onClick = if (isRemote) {
                                            { onClickTag(namespace, tag) }
                                        } else {
                                            null
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (recommendations.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "相关推荐",
                        style = MiuixTheme.textStyles.title4,
                        fontWeight = FontWeight.SemiBold,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(recommendations, key = { "${it.mediaType}:${it.id}" }) { rec ->
                            Card(
                                modifier = Modifier.width(106.dp),
                                insideMargin = PaddingValues(0.dp),
                                pressFeedbackType = PressFeedbackType.Sink,
                                onClick = { onOpenRecommendation(media.sourceId, rec) },
                            ) {
                                Column {
                                    MediaCoverImage(
                                        coverModel = rec.cover,
                                        contentDescription = rec.title,
                                        modifier = Modifier.fillMaxWidth(),
                                        cornerRadius = 10.dp,
                                    )
                                    Text(
                                        text = rec.title,
                                        style = MiuixTheme.textStyles.footnote2,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                    )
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
internal fun DetailReadButton(onRead: () -> Unit) {
    FloatingActionButton(
        onClick = onRead,
        shape = RoundedCornerShape(16.dp),
        containerColor = MiuixTheme.colorScheme.primary,
    ) {
        Row(
            modifier = Modifier
                .height(56.dp)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.Book,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onPrimary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = "阅读",
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun DetailHeaderAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val color = when {
        !enabled -> MiuixTheme.colorScheme.onSurface.copy(alpha = 0.36f)
        active -> MiuixTheme.colorScheme.primary
        else -> MiuixTheme.colorScheme.onSurface
    }
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = color,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
