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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.miori.core.database.repository.ChapterStorageType
import com.miori.feature.comic.local.LocalComicPageSource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Sort
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComicDetailScreen(
    state: ComicDetailUiState,
    onAction: (ComicDetailAction) -> Unit,
    onBack: () -> Unit,
    onReadChapter: (chapterId: String) -> Unit,
) {
    val media = state.media
    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = media?.title ?: "漫画详情",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = MiuixIcons.Back, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { onAction(ComicDetailAction.ToggleSortOrder) }) {
                        Icon(imageVector = MiuixIcons.Sort, contentDescription = "切换正倒序")
                    }
                },
            )
        },
    ) { innerPadding ->
        if (media == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "正在加载详情...", style = MiuixTheme.textStyles.body1)
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header Card
            item {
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
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MiuixTheme.colorScheme.surfaceVariant),
                            ) {
                                val cover = media.coverUri?.let { LocalComicPageSource.FilePage(it) }
                                if (cover != null) {
                                    AsyncImage(
                                        model = cover,
                                        contentDescription = media.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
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
                                Text(
                                    text = "共 ${media.totalChapters} 话 · 未读 ${media.unreadChapters} 话",
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }

                        media.description?.let { desc ->
                            Text(
                                text = desc,
                                style = MiuixTheme.textStyles.body2,
                            )
                        }

                        if (media.tags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                media.tags.forEach { tag ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MiuixTheme.colorScheme.surfaceVariant)
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                    ) {
                                        Text(text = tag, style = MiuixTheme.textStyles.footnote2)
                                    }
                                }
                            }
                        }

                        state.resumeChapter?.let { target ->
                            val cta = if (target.lastPageRead > 0 && !target.isRead) {
                                "继续阅读 · ${target.title} (P.${target.lastPageRead + 1})"
                            } else if (media.lastReadAt != null) {
                                "继续阅读 · ${target.title}"
                            } else {
                                "开始阅读 · ${target.title}"
                            }
                            TextButton(
                                text = cta,
                                onClick = { onReadChapter(target.id) },
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            // Chapter Group Tabs (only if multiple groups exist)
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

            // Chapter Count Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "章节列表 (${state.visibleChapters.size})",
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
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (chapter.isRead) 0.58f else 1f)
                        .clickable { onReadChapter(chapter.id) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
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
                                append("${chapter.pageCount} 页")
                                if (chapter.storageType == ChapterStorageType.ZIP_ARCHIVE) append(" · CBZ/ZIP")
                                if (chapter.lastPageRead > 0 && !chapter.isRead) {
                                    append(" · 读至 P.${chapter.lastPageRead + 1}")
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
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            text = if (chapter.isRead) "标为未读" else "标为已读",
                            onClick = { onAction(ComicDetailAction.ToggleChapterRead(chapter)) },
                        )
                    }
                }
            }
        }
    }
}
