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
import com.miori.core.database.repository.HistoryRecord
import com.miori.core.model.MediaType
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.MediaCoverImage
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.layout.ResponsiveGridMatrix
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.feature.comic.local.toCoilCoverModel
import com.miori.shared.resources.Res
import com.miori.shared.resources.history_clear
import com.miori.shared.resources.history_continue
import com.miori.shared.resources.history_empty
import com.miori.shared.resources.history_empty_summary
import com.miori.shared.resources.history_last_page
import com.miori.shared.resources.history_recent_count
import com.miori.shared.resources.history_remove
import org.jetbrains.compose.resources.stringResource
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
        val listColumns = ResponsiveGridMatrix.rememberListColumns(maxWidth)

        LazyVerticalGrid(
            columns = GridCells.Fixed(listColumns),
            modifier = Modifier
                .widthIn(max = AppContentWidth.activityList)
                .fillMaxSize()
                .appVerticalScroll(scrollBehavior),
            overscrollEffect = null,
            contentPadding = PaddingValues(
                start = AppSpacing.l,
                end = AppSpacing.l,
                top = contentPadding.calculateTopPadding() + AppSpacing.tight,
                bottom = contentPadding.calculateBottomPadding() + AppSpacing.xxl,
            ),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.m),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.tight),
        ) {
            if (history.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "history-header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.history_recent_count, history.size),
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.SemiBold,
                        )
                        TextButton(text = stringResource(Res.string.history_clear), onClick = onClearAll)
                    }
                }
            }

            if (history.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "history-empty") {
                    AppEmptyState(
                        title = stringResource(Res.string.history_empty),
                        description = stringResource(Res.string.history_empty_summary),
                        icon = AppIcons.Recent,
                    )
                }
            } else {
                items(items = history, key = { it.mediaId }) { record ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(AppSpacing.m),
                        pressFeedbackType = PressFeedbackType.Sink,
                        onClick = { onOpenDetail(record.mediaId) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.m),
                        ) {
                            MediaCoverImage(
                                coverModel = record.toCoilCoverModel(),
                                contentDescription = record.mediaTitle,
                                modifier = Modifier.width(AppSize.thumbnailWidth),
                                cornerRadius = AppRadius.thumbnail,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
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
                                        stringResource(Res.string.history_last_page, record.chapterTitle, record.lastPage + 1, record.totalPages.coerceAtLeast(1))
                                    },
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                                TextButton(
                                    text = stringResource(Res.string.history_continue),
                                    onClick = { onResumeChapter(record.mediaId, record.chapterId, record.mediaType) },
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                )
                                TextButton(
                                    text = stringResource(Res.string.history_remove),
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
