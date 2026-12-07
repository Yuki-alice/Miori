package com.miori.shared.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.HistoryRecord
import com.miori.core.model.MediaType
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.MediaCoverImage
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.layout.ResponsiveGridMatrix
import com.miori.feature.comic.local.toCoilCoverModel
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun HistoryScreen(
    history: List<HistoryRecord>,
    contentPadding: PaddingValues,
    onResumeChapter: (mediaId: String, chapterId: String, mediaType: MediaType) -> Unit,
    onOpenDetail: (mediaId: String) -> Unit,
    onRemoveItem: (mediaId: String) -> Unit,
    onClearAll: () -> Unit,
    scrollBehavior: ScrollBehavior? = null,
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val listColumns = ResponsiveGridMatrix.calculateListColumns(maxWidth.value)

        LazyVerticalGrid(
            columns = GridCells.Fixed(listColumns),
            modifier = Modifier
                .widthIn(max = 1080.dp)
                .fillMaxSize()
                .appVerticalScroll(scrollBehavior),
            overscrollEffect = null,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 10.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (history.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "history-header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "最近阅读 (${history.size})",
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.SemiBold,
                        )
                        TextButton(text = "清空记录", onClick = onClearAll)
                    }
                }
            }

            if (history.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "history-empty") {
                    AppEmptyState(
                        title = "暂无阅读历史",
                        description = "打开任意漫画或小说并翻页后，阅读进度与历史记录会自动保存在本地。",
                        icon = AppIcons.Recent,
                    )
                }
            } else {
                items(items = history, key = { it.mediaId }) { record ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(12.dp),
                        pressFeedbackType = PressFeedbackType.Sink,
                        onClick = { onOpenDetail(record.mediaId) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MediaCoverImage(
                                coverModel = record.toCoilCoverModel(),
                                contentDescription = record.mediaTitle,
                                modifier = Modifier.width(54.dp),
                                cornerRadius = 8.dp,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = record.mediaTitle,
                                    style = MiuixTheme.textStyles.body1,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (record.mediaType == MediaType.NOVEL) {
                                        val progress = (record.lastPage.toLong() * 100 / (record.totalPages - 1).coerceAtLeast(1))
                                            .coerceIn(0, 100)
                                        "${record.chapterTitle} · $progress%"
                                    } else {
                                        "${record.chapterTitle} · 第 ${record.lastPage + 1}/${record.totalPages.coerceAtLeast(1)} 页"
                                    },
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    text = "续读",
                                    onClick = { onResumeChapter(record.mediaId, record.chapterId, record.mediaType) },
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                )
                                TextButton(
                                    text = "移除",
                                    onClick = { onRemoveItem(record.mediaId) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
