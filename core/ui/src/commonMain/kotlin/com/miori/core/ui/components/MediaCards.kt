package com.miori.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miori.core.database.repository.LibraryBadgeFlags
import com.miori.core.database.repository.LibraryCardStyle
import com.miori.core.ui.theme.AppTheme
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

private val TransparentCardColors @Composable get() = CardDefaults.defaultColors(
    color = Color.Transparent,
    contentColor = MiuixTheme.colorScheme.onSurface,
)

private fun Modifier.secondaryClickMenu(
    key: Any?,
    onContextMenu: (() -> Unit)?,
): Modifier = if (onContextMenu == null) {
    this
} else {
    this.pointerInput(key) {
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
}

/**
 * Unified bookshelf & catalog grid card supporting outside-title grid, overlay-title grid,
 * compact list row, multi-select state, and desktop secondary click.
 */
@Composable
fun MediaGridCard(
    title: String,
    coverModel: Any?,
    author: String? = null,
    sourceBadge: SourceBadgeInfo? = null,
    unreadCount: Int = 0,
    cachedCount: Int = 0,
    isNovel: Boolean = false,
    readProgress: Float? = null,
    style: LibraryCardStyle = LibraryCardStyle.OUTSIDE_TITLE,
    badgeFlags: LibraryBadgeFlags = LibraryBadgeFlags(),
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onContextMenu: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = onContextMenu,
    modifier: Modifier = Modifier,
) {
    val menuModifier = modifier.secondaryClickMenu(title to coverModel, onContextMenu)
    when (style) {
        LibraryCardStyle.OUTSIDE_TITLE -> {
            Card(
                modifier = menuModifier.fillMaxWidth(),
                cornerRadius = 0.dp,
                insideMargin = PaddingValues(0.dp),
                colors = TransparentCardColors,
                pressFeedbackType = PressFeedbackType.Sink,
                onClick = onClick,
                onLongPress = onLongPress,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DecoratedCoverBox(
                        title = title,
                        coverModel = coverModel,
                        sourceBadge = sourceBadge,
                        unreadCount = unreadCount,
                        cachedCount = cachedCount,
                        isNovel = isNovel,
                        readProgress = readProgress,
                        badgeFlags = badgeFlags,
                        overlayTitle = false,
                        selected = selected,
                        selectionMode = selectionMode,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = title,
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                        color = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                        minLines = 2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (badgeFlags.showAuthor && !author.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = author,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        LibraryCardStyle.OVERLAY_TITLE -> {
            Card(
                modifier = menuModifier.fillMaxWidth(),
                cornerRadius = 0.dp,
                insideMargin = PaddingValues(0.dp),
                colors = TransparentCardColors,
                pressFeedbackType = PressFeedbackType.Sink,
                onClick = onClick,
                onLongPress = onLongPress,
            ) {
                DecoratedCoverBox(
                    title = title,
                    coverModel = coverModel,
                    sourceBadge = sourceBadge,
                    unreadCount = unreadCount,
                    cachedCount = cachedCount,
                    isNovel = isNovel,
                    readProgress = readProgress,
                    badgeFlags = badgeFlags,
                    overlayTitle = true,
                    selected = selected,
                    selectionMode = selectionMode,
                )
            }
        }

        LibraryCardStyle.COMPACT_LIST -> {
            val rowBg = if (selected) {
                MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)
            } else {
                MiuixTheme.colorScheme.surfaceContainer
            }
            Card(
                modifier = menuModifier.fillMaxWidth().then(
                    if (selected) {
                        Modifier.border(1.5.dp, MiuixTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                    } else {
                        Modifier
                    },
                ),
                cornerRadius = 14.dp,
                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                colors = CardDefaults.defaultColors(color = rowBg, contentColor = MiuixTheme.colorScheme.onSurface),
                pressFeedbackType = PressFeedbackType.Sink,
                onClick = onClick,
                onLongPress = onLongPress,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MediaCoverImage(
                        coverModel = coverModel,
                        contentDescription = title,
                        placeholderTitle = title,
                        modifier = Modifier.width(54.dp),
                        cornerRadius = 8.dp,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = title,
                            style = MiuixTheme.textStyles.body1,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (badgeFlags.showAuthor && !author.isNullOrBlank()) {
                            Text(
                                text = author,
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (badgeFlags.showReadProgress && readProgress != null && readProgress > 0f) {
                            Spacer(Modifier.height(2.dp))
                            CoverProgressBar(progress = readProgress, height = 3.dp)
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (selectionMode) {
                            SelectionIndicatorBadge(selected = selected)
                        } else {
                            if (badgeFlags.showUnread && unreadCount > 0) {
                                CoverPillBadge(
                                    text = unreadCount.toString(),
                                    background = MiuixTheme.colorScheme.primary,
                                    foreground = MiuixTheme.colorScheme.onPrimary,
                                )
                            }
                            if (badgeFlags.showSourceIcon && sourceBadge != null) {
                                SourceIconBadge(info = sourceBadge, size = 18.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact frameless cover card tailored for horizontal source shelves in Explore.
 */
@Composable
fun MediaCarouselCard(
    title: String,
    coverModel: Any?,
    badgeText: String? = null,
    width: Dp = 118.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.width(width),
        cornerRadius = 0.dp,
        insideMargin = PaddingValues(0.dp),
        colors = TransparentCardColors,
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onClick,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                MediaCoverImage(
                    coverModel = coverModel,
                    contentDescription = title,
                    placeholderTitle = title,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!badgeText.isNullOrBlank()) {
                    CoverPillBadge(
                        text = badgeText,
                        background = AppTheme.semantic.badgeMutedBg,
                        foreground = AppTheme.semantic.badgeMutedFg,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = MiuixTheme.textStyles.body2,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DecoratedCoverBox(
    title: String,
    coverModel: Any?,
    sourceBadge: SourceBadgeInfo?,
    unreadCount: Int,
    cachedCount: Int,
    isNovel: Boolean,
    readProgress: Float?,
    badgeFlags: LibraryBadgeFlags,
    overlayTitle: Boolean,
    selected: Boolean,
    selectionMode: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MediaCoverShape)
            .then(
                if (selected) {
                    Modifier.border(2.dp, MiuixTheme.colorScheme.primary, MediaCoverShape)
                } else {
                    Modifier
                },
            ),
    ) {
        MediaCoverImage(
            coverModel = coverModel,
            contentDescription = title,
            placeholderTitle = title,
            modifier = Modifier.fillMaxWidth(),
        )

        if (selected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.16f)),
            )
        }

        if (badgeFlags.showUnread && unreadCount > 0) {
            CoverPillBadge(
                text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                background = MiuixTheme.colorScheme.primary,
                foreground = MiuixTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
            )
        }

        if (selectionMode) {
            SelectionIndicatorBadge(
                selected = selected,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
            )
        } else if (badgeFlags.showSourceIcon && sourceBadge != null) {
            SourceIconBadge(
                info = sourceBadge,
                size = 20.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
            )
        }

        val showCached = badgeFlags.showCached && cachedCount > 0
        val showType = badgeFlags.showMediaType && isNovel
        if (!overlayTitle && (showCached || showType)) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(
                        start = 6.dp,
                        bottom = if (badgeFlags.showReadProgress && readProgress != null && readProgress > 0f) 9.dp else 6.dp,
                    ),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (showCached) {
                    CoverPillBadge(
                        text = cachedCount.toString(),
                        background = AppTheme.semantic.badgeMutedBg,
                        foreground = AppTheme.semantic.badgeMutedFg,
                    )
                }
                if (showType) {
                    CoverPillBadge(
                        text = "小说",
                        background = AppTheme.semantic.badgeMutedBg,
                        foreground = AppTheme.semantic.badgeMutedFg,
                    )
                }
            }
        }

        if (overlayTitle) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.78f),
                        ),
                    ),
            )
            Text(
                text = title,
                style = MiuixTheme.textStyles.body2,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(
                        start = 8.dp,
                        end = 8.dp,
                        bottom = if (badgeFlags.showReadProgress && readProgress != null && readProgress > 0f) 10.dp else 8.dp,
                    ),
            )
        }

        if (badgeFlags.showReadProgress && readProgress != null && readProgress > 0f) {
            CoverProgressBar(
                progress = readProgress,
                height = 3.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SelectionIndicatorBadge(
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(
                if (selected) MiuixTheme.colorScheme.primary else Color.Black.copy(alpha = 0.36f),
            )
            .border(
                width = 1.5.dp,
                color = if (selected) MiuixTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.85f),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = AppIcons.Ok,
                contentDescription = "已选中",
                tint = MiuixTheme.colorScheme.onPrimary,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

@Composable
private fun CoverProgressBar(
    progress: Float,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0.02f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(Color.Black.copy(alpha = 0.30f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .height(height)
                .background(MiuixTheme.colorScheme.primary),
        )
    }
}

@Composable
fun CoverPillBadge(
    text: String,
    background: Color,
    foreground: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .padding(horizontal = 5.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = foreground,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
