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
import androidx.compose.foundation.layout.sizeIn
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
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.feature.comic.local.toCoilCoverModel
import com.miori.shared.resources.Res
import com.miori.shared.resources.detail_add_to_library
import com.miori.shared.resources.detail_categories
import com.miori.shared.resources.detail_categories_count
import com.miori.shared.resources.detail_chapter_totals
import com.miori.shared.resources.detail_comic_chapter_unit
import com.miori.shared.resources.detail_comic_type
import com.miori.shared.resources.detail_cover_description
import com.miori.shared.resources.detail_download
import com.miori.shared.resources.detail_download_all
import com.miori.shared.resources.detail_download_next_five
import com.miori.shared.resources.detail_download_unread
import com.miori.shared.resources.detail_in_library
import com.miori.shared.resources.detail_intro_collapse
import com.miori.shared.resources.detail_intro_expand
import com.miori.shared.resources.detail_intro_title
import com.miori.shared.resources.detail_last_page_read
import com.miori.shared.resources.detail_local_source
import com.miori.shared.resources.detail_novel_chapter_unit
import com.miori.shared.resources.detail_novel_type
import com.miori.shared.resources.detail_read
import com.miori.shared.resources.detail_reading_record
import com.miori.shared.resources.detail_recommendations
import com.miori.shared.resources.detail_status_cancelled
import com.miori.shared.resources.detail_status_completed
import com.miori.shared.resources.detail_status_hiatus
import com.miori.shared.resources.detail_status_ongoing
import com.miori.shared.resources.detail_tags
import com.miori.shared.resources.detail_tags_collapse
import com.miori.shared.resources.detail_tags_expand
import com.miori.shared.resources.detail_type_and_source
import com.miori.shared.resources.detail_type_source_status
import org.jetbrains.compose.resources.stringResource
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

/** Shared height of the floating detail top bar, kept in sync with [DetailHeroSection] clearance. */
internal val DetailHeroTopBarHeight = AppSize.headerAction

/** Breathing room between the floating top bar and the hero content below it. */
private val DetailHeroTopBarGap = AppSpacing.xs

@Composable
internal fun DetailHeroSection(
    media: LibraryMediaRecord,
    state: ComicDetailUiState,
    isRemote: Boolean,
    expanded: Boolean,
) {
    val isNovel = media.mediaType == MediaType.NOVEL
    val unit = if (isNovel) stringResource(Res.string.detail_novel_chapter_unit) else stringResource(Res.string.detail_comic_chapter_unit)
    val type = if (isNovel) stringResource(Res.string.detail_novel_type) else stringResource(Res.string.detail_comic_type)
    val source = if (isRemote) media.sourceId.substringAfterLast('.') else stringResource(Res.string.detail_local_source)
    val statusText = when (media.status) {
        MediaStatus.ONGOING -> stringResource(Res.string.detail_status_ongoing)
        MediaStatus.COMPLETED -> stringResource(Res.string.detail_status_completed)
        MediaStatus.HIATUS -> stringResource(Res.string.detail_status_hiatus)
        MediaStatus.CANCELLED -> stringResource(Res.string.detail_status_cancelled)
        MediaStatus.UNKNOWN -> ""
    }
    val metaLine = if (statusText.isEmpty()) {
        stringResource(Res.string.detail_type_and_source, type, source)
    } else {
        stringResource(Res.string.detail_type_source_status, type, source, statusText)
    }
    val coverDescription = stringResource(Res.string.detail_cover_description)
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
                .padding(
                    top = DetailHeroTopBarHeight + DetailHeroTopBarGap,
                    start = AppSpacing.l,
                    end = AppSpacing.l,
                    bottom = AppSpacing.inset,
                ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.inset),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaCoverImage(
                    coverModel = cover,
                    contentDescription = null,
                    modifier = Modifier
                        .width(if (expanded) 118.dp else 104.dp)
                        .semantics { contentDescription = coverDescription },
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.compact),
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
                        text = stringResource(Res.string.detail_chapter_totals, metaLine, media.totalChapters, unit, media.unreadChapters, unit),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    if (!isNovel) {
                        state.resumeChapter?.takeIf { it.lastPageRead > 0 && !it.isRead }?.let { chapter ->
                            Text(
                                text = stringResource(Res.string.detail_last_page_read, chapter.lastPageRead + 1),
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
            .padding(horizontal = AppSpacing.m, vertical = AppSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DetailHeaderAction(
            icon = if (media.inLibrary) AppIcons.Bookmarked else AppIcons.Bookmark,
            label = if (media.inLibrary) stringResource(Res.string.detail_in_library) else stringResource(Res.string.detail_add_to_library),
            active = media.inLibrary,
            modifier = Modifier.weight(1f),
            onClick = { onAction(ComicDetailAction.ToggleInLibrary) },
        )

        val categoryLabel = if (state.assignedCategoryIds.isEmpty()) {
            stringResource(Res.string.detail_categories)
        } else {
            stringResource(Res.string.detail_categories_count, state.assignedCategoryIds.size)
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
            label = stringResource(Res.string.detail_reading_record),
            active = media.lastReadAt != null || state.readingRecord.totalSeconds > 0L,
            modifier = Modifier.weight(1f),
            onClick = { onAction(ComicDetailAction.SetReadingRecordDialogVisible(true)) },
        )

        Box(modifier = Modifier.weight(1f)) {
            DetailHeaderAction(
                icon = AppIcons.Download,
                label = stringResource(Res.string.detail_download),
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
                        stringResource(Res.string.detail_download_unread) to ComicDetailAction.DownloadAllUnread,
                        stringResource(Res.string.detail_download_next_five) to ComicDetailAction.DownloadNextUnread(5),
                        stringResource(Res.string.detail_download_all) to ComicDetailAction.DownloadAllChapters,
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

    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.m)) {
        if (description.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(AppSpacing.l)) {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.s)) {
                    Text(
                        text = stringResource(Res.string.detail_intro_title),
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
                                .sizeIn(minWidth = AppSize.touchTarget, minHeight = AppSize.touchTarget)
                                .clip(RoundedCornerShape(AppRadius.thumbnail))
                                .clickable(role = Role.Button) { expandDescription = !expandDescription }
                                .padding(horizontal = AppSpacing.xs, vertical = AppSpacing.xxs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                        ) {
                            Text(
                                text = if (expandDescription) stringResource(Res.string.detail_intro_collapse) else stringResource(Res.string.detail_intro_expand),
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                            )
                            Icon(
                                imageVector = if (expandDescription) AppIcons.ExpandLess else AppIcons.ExpandMore,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.primary,
                                modifier = Modifier.size(AppSize.inlineIcon),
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

            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(AppSpacing.l)) {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.m)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.detail_tags),
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (hasTruncatedTags) {
                            Row(
                                modifier = Modifier
                                    .sizeIn(minWidth = AppSize.touchTarget, minHeight = AppSize.touchTarget)
                                    .clip(RoundedCornerShape(AppRadius.thumbnail))
                                    .clickable(role = Role.Button) { expandTags = !expandTags }
                                    .padding(horizontal = AppSpacing.compact, vertical = AppSpacing.xxs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.subtle),
                            ) {
                                Text(
                                    text = if (expandTags) stringResource(Res.string.detail_tags_collapse) else stringResource(Res.string.detail_tags_expand, totalTagsCount),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                )
                                Icon(
                                    imageVector = if (expandTags) AppIcons.ExpandLess else AppIcons.ExpandMore,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.primary,
                                    modifier = Modifier.size(AppSize.inlineIcon),
                                )
                            }
                        }
                    }

                    visibleGroups.forEach { (namespace, tags) ->
                        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)) {
                            if (media.tagGroups.isNotEmpty()) {
                                Text(
                                    text = namespace,
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.compact),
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
            Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(AppSpacing.l)) {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.tight)) {
                    Text(
                        text = stringResource(Res.string.detail_recommendations),
                        style = MiuixTheme.textStyles.title4,
                        fontWeight = FontWeight.SemiBold,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(AppSpacing.tight)) {
                        items(recommendations, key = { "${it.mediaType}:${it.id}" }) { rec ->
                            Card(
                                modifier = Modifier.width(106.dp),
                                insideMargin = PaddingValues(AppSpacing.none),
                                pressFeedbackType = PressFeedbackType.Sink,
                                onClick = { onOpenRecommendation(media.sourceId, rec) },
                            ) {
                                Column {
                                    MediaCoverImage(
                                        coverModel = rec.cover,
                                        contentDescription = rec.title,
                                        modifier = Modifier.fillMaxWidth(),
                                        cornerRadius = AppRadius.chip,
                                    )
                                    Text(
                                        text = rec.title,
                                        style = MiuixTheme.textStyles.footnote2,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = AppSpacing.compact, vertical = AppSpacing.compact),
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
        shape = RoundedCornerShape(AppRadius.row),
        containerColor = MiuixTheme.colorScheme.primary,
    ) {
        Row(
            modifier = Modifier
                .height(AppSize.headerAction)
                .padding(horizontal = AppSpacing.xl),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.tight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.Book,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onPrimary,
                modifier = Modifier.size(AppSize.actionIcon),
            )
            Text(
                text = stringResource(Res.string.detail_read),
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
            .heightIn(min = AppSize.headerAction)
            .clip(RoundedCornerShape(AppRadius.action))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = AppSpacing.xs, vertical = AppSpacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.xs, Alignment.CenterVertically),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(AppSize.actionIcon))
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
