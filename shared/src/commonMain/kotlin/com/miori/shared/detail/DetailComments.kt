package com.miori.shared.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.miori.core.model.Comment
import com.miori.core.model.CommentSegment
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSpacing
import com.miori.shared.resources.Res
import com.miori.shared.resources.detail_comment_image
import com.miori.shared.resources.detail_comment_input
import com.miori.shared.resources.detail_comment_send
import com.miori.shared.resources.detail_comment_sending
import com.miori.shared.resources.detail_comment_spoiler
import com.miori.shared.resources.detail_comments_load_more
import com.miori.shared.resources.detail_comments_loading
import com.miori.shared.resources.detail_comments_reload
import com.miori.shared.resources.detail_no_comments
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun LazyListScope.commentsItems(
    state: ComicDetailUiState,
    horizontalPadding: Boolean = false,
    onAction: (ComicDetailAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.canPostComment) {
        detailSectionItem(horizontalPadding = horizontalPadding, modifier = modifier) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(AppSpacing.inset),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                ) {
                    TextField(
                        value = state.commentDraft,
                        onValueChange = { onAction(ComicDetailAction.CommentDraftChanged(it)) },
                        label = stringResource(Res.string.detail_comment_input),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            text = if (state.isPostingComment) stringResource(Res.string.detail_comment_sending) else stringResource(Res.string.detail_comment_send),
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
        detailSectionItem(horizontalPadding = horizontalPadding, modifier = modifier) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = AppSpacing.xxxl),
                contentAlignment = Alignment.Center,
            ) {
                InfiniteProgressIndicator()
            }
        }
    } else if (state.comments.isEmpty()) {
        detailSectionItem(horizontalPadding = horizontalPadding, modifier = modifier) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(AppSpacing.roomy),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.compact),
                ) {
                    Text(text = stringResource(Res.string.detail_no_comments), style = MiuixTheme.textStyles.title4)
                    TextButton(
                        text = stringResource(Res.string.detail_comments_reload),
                        onClick = { onAction(ComicDetailAction.LoadComments) },
                    )
                }
            }
        }
    } else {
        items(state.comments, key = { it.id }) { comment ->
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .then(if (horizontalPadding) Modifier.padding(horizontal = AppSpacing.l) else Modifier)
                    .padding(bottom = AppSpacing.m),
            ) {
                CommentCard(
                    comment = comment,
                    onToggleLike = { onAction(ComicDetailAction.ToggleLikeComment(comment)) },
                )
            }
        }

        if (state.commentsHasNext) {
            detailSectionItem(horizontalPadding = horizontalPadding, modifier = modifier) {
                TextButton(
                    text = if (state.isLoadingComments) stringResource(Res.string.detail_comments_loading) else stringResource(Res.string.detail_comments_load_more),
                    enabled = !state.isLoadingComments,
                    onClick = { onAction(ComicDetailAction.LoadMoreComments) },
                    modifier = Modifier.fillMaxWidth(),
                )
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
            modifier = Modifier.padding(AppSpacing.inset),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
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
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)) {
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
                                        .clip(RoundedCornerShape(AppRadius.thumbnail))
                                        .background(MiuixTheme.colorScheme.surfaceVariant)
                                        .clickable { revealed = !revealed }
                                        .padding(AppSpacing.tight),
                                ) {
                                    Text(
                                        text = if (revealed) seg.text else stringResource(Res.string.detail_comment_spoiler),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = if (revealed) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            }
                            is CommentSegment.Image -> {
                                AsyncImage(
                                    model = seg.image,
                                    contentDescription = stringResource(Res.string.detail_comment_image),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(AppRadius.thumbnail)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
