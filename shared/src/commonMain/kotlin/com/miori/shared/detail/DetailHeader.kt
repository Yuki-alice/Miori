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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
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
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.model.MediaType
import com.miori.core.ui.components.MediaCoverImage
import com.miori.feature.comic.local.toCoilCoverModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Folder
import top.yukonga.miuix.kmp.icon.extended.ListView
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Play
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MediaHeaderCard(
    media: LibraryMediaRecord,
    state: ComicDetailUiState,
    isRemote: Boolean,
    expanded: Boolean,
    onAction: (ComicDetailAction) -> Unit,
) {
    var expandDescription by rememberSaveable(media.id) { mutableStateOf(false) }
    val isNovel = media.mediaType == MediaType.NOVEL
    val unit = if (isNovel) "章" else "话"
    val type = if (isNovel) "小说" else "漫画"
    val source = if (isRemote) media.sourceId.substringAfterLast('.') else "本地"
    val surface = MiuixTheme.colorScheme.surfaceContainer
    val cover = media.toCoilCoverModel()

    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
        Box(modifier = Modifier.fillMaxWidth().background(surface)) {
            Box(modifier = Modifier.fillMaxWidth().height(if (expanded) 218.dp else 196.dp).clipToBounds()) {
                if (cover != null) {
                    AsyncImage(
                        model = cover,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().then(
                            if (isRuntimeShaderSupported()) Modifier.blur(22.dp) else Modifier,
                        ),
                    )
                }
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to surface.copy(alpha = 0.86f),
                            0.60f to surface.copy(alpha = 0.94f),
                            1f to surface,
                        ),
                    ),
                )
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MediaCoverImage(
                        coverModel = cover,
                        contentDescription = null,
                        modifier = Modifier
                            .width(if (expanded) 124.dp else 108.dp)
                            .semantics { contentDescription = "作品封面" },
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(text = media.title, style = MiuixTheme.textStyles.title3, fontWeight = FontWeight.Bold)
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
                            text = "$type · $source\n共 ${media.totalChapters} $unit · 未读 ${media.unreadChapters} $unit",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        if (!isNovel) {
                            state.resumeChapter?.takeIf { it.lastPageRead > 0 && !it.isRead }?.let { chapter ->
                                Text(
                                    text = "上次读到第 ${chapter.lastPageRead + 1} 页",
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (isRemote) {
                        DetailHeaderAction(
                            icon = if (media.inLibrary) MiuixIcons.Ok else MiuixIcons.Add,
                            label = if (media.inLibrary) "已在书架" else "加入书架",
                            modifier = Modifier.weight(1f),
                            onClick = { onAction(ComicDetailAction.ToggleInLibrary) },
                        )
                    }
                    if (media.inLibrary) {
                        DetailHeaderAction(
                            icon = MiuixIcons.Folder,
                            label = if (state.assignedCategoryIds.isEmpty()) "分类" else "分类 ${state.assignedCategoryIds.size}",
                            modifier = Modifier.weight(1f),
                            onClick = { onAction(ComicDetailAction.SetCategoryDialogVisible(true)) },
                        )
                    }
                    if (isRemote) {
                        DetailHeaderAction(
                            icon = MiuixIcons.Download,
                            label = "缓存未读",
                            modifier = Modifier.weight(1f),
                            onClick = { onAction(ComicDetailAction.DownloadAllUnread) },
                        )
                    }
                    DetailHeaderAction(
                        icon = MiuixIcons.ListView,
                        label = "多选",
                        modifier = Modifier.weight(1f),
                        enabled = state.visibleChapters.isNotEmpty(),
                        onClick = { onAction(ComicDetailAction.StartChapterSelection) },
                    )
                }

                media.description?.takeIf(String::isNotBlank)?.let { description ->
                    Text(
                        text = description,
                        style = MiuixTheme.textStyles.body2,
                        maxLines = if (expandDescription) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(onClickLabel = if (expandDescription) "收起简介" else "展开简介") {
                            expandDescription = !expandDescription
                        },
                    )
                }

                val tagGroups = media.tagGroups.ifEmpty {
                    if (media.tags.isEmpty()) emptyMap() else mapOf("tag" to media.tags)
                }
                for ((namespace, tags) in tagGroups) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                            for (tag in tags) {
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
        }
    }
}

@Composable
internal fun DetailReadButton(media: LibraryMediaRecord, target: ChapterRecord, onRead: () -> Unit) {
    val continuing = media.lastReadAt != null || (target.lastPageRead > 0 && !target.isRead)
    val label = if (continuing) "继续阅读" else "开始阅读"
    FloatingActionButton(onClick = onRead, containerColor = MiuixTheme.colorScheme.primary) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MiuixIcons.Play,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onPrimary,
                modifier = Modifier.size(20.dp),
            )
            Column {
                Text(
                    text = label,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onPrimary,
                )
                if (target.title.isNotBlank()) {
                    Text(
                        text = target.title,
                        modifier = Modifier.widthIn(max = 176.dp),
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailHeaderAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val color = MiuixTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f)
    Column(
        modifier = modifier
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = color,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TagChip(label: String, clickable: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MiuixTheme.colorScheme.surfaceVariant)
            .then(if (clickable) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    )
}
