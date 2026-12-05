package com.miori.shared.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.miori.core.database.repository.LibraryBadgeFlags
import com.miori.core.database.repository.LibraryCardStyle
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.model.MediaType
import com.miori.feature.comic.local.toCoilCoverModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryMediaCard(
    media: LibraryMediaRecord,
    style: LibraryCardStyle,
    badgeFlags: LibraryBadgeFlags,
    cachedChaptersCount: Int,
    onClick: () -> Unit,
    onContextMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactiveModifier = modifier
        .pointerInput(media.id) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                        onContextMenu()
                        event.changes.forEach { it.consume() }
                    }
                }
            }
        }
        .combinedClickable(
            onClick = onClick,
            onLongClick = onContextMenu,
        )

    when (style) {
        LibraryCardStyle.OUTSIDE_TITLE -> {
            Card(modifier = interactiveModifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CoverWithBadgesBox(
                        media = media,
                        badgeFlags = badgeFlags,
                        cachedChaptersCount = cachedChaptersCount,
                        overlayTitle = false,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = media.title,
                            style = MiuixTheme.textStyles.body2,
                            fontWeight = FontWeight.Medium,
                            minLines = 2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val sub = buildString {
                            if (badgeFlags.showSource) {
                                append(if (media.sourceId == "local") "本地" else media.sourceId.substringAfterLast('.'))
                            } else if (media.totalChapters > 0) {
                                append("共 ${media.totalChapters} 话")
                            }
                            if (badgeFlags.showMediaType && media.mediaType == MediaType.NOVEL) {
                                if (isNotEmpty()) append(" · ")
                                append("小说")
                            }
                        }
                        Text(
                            text = sub.ifBlank { " " },
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        LibraryCardStyle.OVERLAY_TITLE -> {
            Card(modifier = interactiveModifier.fillMaxWidth()) {
                CoverWithBadgesBox(
                    media = media,
                    badgeFlags = badgeFlags,
                    cachedChaptersCount = cachedChaptersCount,
                    overlayTitle = true,
                )
            }
        }

        LibraryCardStyle.COMPACT_LIST -> {
            Card(modifier = interactiveModifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(54.dp)
                            .aspectRatio(0.72f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MiuixTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        val coverModel = media.toCoilCoverModel()
                        if (coverModel != null) {
                            AsyncImage(
                                model = coverModel,
                                contentDescription = media.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                text = media.title.take(2).uppercase(),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = media.title,
                            style = MiuixTheme.textStyles.body1,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val infoLine = buildString {
                            if (media.authors.isNotEmpty()) {
                                append(media.authors.first())
                                append(" · ")
                            }
                            append("共 ${media.totalChapters} 话")
                            if (badgeFlags.showMediaType) {
                                append(" · ")
                                append(if (media.mediaType == MediaType.NOVEL) "小说" else "漫画")
                            }
                            if (badgeFlags.showSource) {
                                append(" · ")
                                append(if (media.sourceId == "local") "本地" else media.sourceId.substringAfterLast('.'))
                            }
                        }
                        Text(
                            text = infoLine,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (badgeFlags.showCached && cachedChaptersCount > 0) {
                            BadgePill(
                                text = "${cachedChaptersCount}离线",
                                containerColor = MiuixTheme.colorScheme.secondaryContainer,
                                contentColor = MiuixTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        if (badgeFlags.showUnread && media.unreadChapters > 0) {
                            BadgePill(
                                text = "${media.unreadChapters}",
                                containerColor = MiuixTheme.colorScheme.primary,
                                contentColor = MiuixTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverWithBadgesBox(
    media: LibraryMediaRecord,
    badgeFlags: LibraryBadgeFlags,
    cachedChaptersCount: Int,
    overlayTitle: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.72f)
            .background(MiuixTheme.colorScheme.surfaceVariant),
    ) {
        val coverModel = media.toCoilCoverModel()
        if (coverModel != null) {
            AsyncImage(
                model = coverModel,
                contentDescription = media.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = media.title.take(2).uppercase(),
                    style = MiuixTheme.textStyles.title2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }

        // Top badges row (cached / type left, unread right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopStart)
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (badgeFlags.showCached && cachedChaptersCount > 0) {
                    BadgePill(
                        text = "${cachedChaptersCount}缓存",
                        containerColor = MiuixTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                        contentColor = MiuixTheme.colorScheme.onSecondaryContainer,
                    )
                }
                if (badgeFlags.showMediaType && media.mediaType == MediaType.NOVEL) {
                    BadgePill(
                        text = "小说",
                        containerColor = Color(0xFF2B6CB0).copy(alpha = 0.92f),
                        contentColor = Color.White,
                    )
                }
            }

            if (badgeFlags.showUnread && media.unreadChapters > 0) {
                BadgePill(
                    text = media.unreadChapters.toString(),
                    containerColor = MiuixTheme.colorScheme.primary,
                    contentColor = MiuixTheme.colorScheme.onPrimary,
                )
            }
        }

        if (overlayTitle) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
                        ),
                    )
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = media.title,
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (badgeFlags.showSource) {
                        Text(
                            text = if (media.sourceId == "local") "本地" else media.sourceId.substringAfterLast('.'),
                            style = MiuixTheme.textStyles.footnote2,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgePill(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(containerColor)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MiuixTheme.textStyles.footnote2,
            fontWeight = FontWeight.Bold,
        )
    }
}
