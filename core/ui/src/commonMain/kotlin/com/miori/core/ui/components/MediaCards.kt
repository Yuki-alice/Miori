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
import com.miori.core.ui.layout.CoverGridDefaults
import com.miori.core.ui.resources.Res
import com.miori.core.ui.resources.media_card_cached
import com.miori.core.ui.resources.media_card_meta_separator
import com.miori.core.ui.resources.media_card_novel
import com.miori.core.ui.resources.media_card_selected
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.AppStroke
import com.miori.core.ui.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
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
 * Collapses secondary card metadata (author, media type, cached chapter count) into a single
 * subtitle line so cover art never has to carry more than one status badge plus a progress bar.
 */
@Composable
private fun buildCardMetaText(
    badgeFlags: LibraryBadgeFlags,
    author: String?,
    isNovel: Boolean,
    cachedCount: Int,
): String = buildList {
    if (badgeFlags.showAuthor && !author.isNullOrBlank()) add(author)
    if (badgeFlags.showMediaType && isNovel) add(stringResource(Res.string.media_card_novel))
    if (badgeFlags.showCached && cachedCount > 0) add(stringResource(Res.string.media_card_cached, cachedCount))
}.joinToString(stringResource(Res.string.media_card_meta_separator))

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
    coverAspectRatio: Float = CoverGridDefaults.standardAspectRatio,
) {
    val menuModifier = modifier.secondaryClickMenu(title to coverModel, onContextMenu)
    when (style) {
        LibraryCardStyle.OUTSIDE_TITLE -> {
            Card(
                modifier = menuModifier.fillMaxWidth(),
                cornerRadius = AppRadius.square,
                insideMargin = PaddingValues(AppSpacing.none),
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
                        readProgress = readProgress,
                        badgeFlags = badgeFlags,
                        overlayTitle = false,
                        selected = selected,
                        selectionMode = selectionMode,
                        aspectRatio = coverAspectRatio,
                    )
                    Spacer(Modifier.height(AppSpacing.compact))
                    Text(
                        text = title,
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                        color = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                        minLines = 2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val metaText = buildCardMetaText(badgeFlags, author, isNovel, cachedCount)
                    if (metaText.isNotEmpty()) {
                        Spacer(Modifier.height(AppSpacing.xxs))
                        Text(
                            text = metaText,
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
                cornerRadius = AppRadius.square,
                insideMargin = PaddingValues(AppSpacing.none),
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
                    readProgress = readProgress,
                    badgeFlags = badgeFlags,
                    overlayTitle = true,
                    selected = selected,
                    selectionMode = selectionMode,
                    aspectRatio = coverAspectRatio,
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
                        Modifier.border(
                            width = AppStroke.emphasis,
                            color = MiuixTheme.colorScheme.primary,
                            shape = RoundedCornerShape(AppRadius.compactRow),
                        )
                    } else {
                        Modifier
                    },
                ),
                cornerRadius = AppRadius.compactRow,
                insideMargin = PaddingValues(horizontal = AppSpacing.m, vertical = AppSpacing.tight),
                colors = CardDefaults.defaultColors(color = rowBg, contentColor = MiuixTheme.colorScheme.onSurface),
                pressFeedbackType = PressFeedbackType.Sink,
                onClick = onClick,
                onLongPress = onLongPress,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.m),
                ) {
                    MediaCoverImage(
                        coverModel = coverModel,
                        contentDescription = title,
                        placeholderTitle = title,
                        modifier = Modifier.width(AppSize.thumbnailWidth),
                        cornerRadius = AppRadius.thumbnail,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.subtle),
                    ) {
                        Text(
                            text = title,
                            style = MiuixTheme.textStyles.body1,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val metaText = buildCardMetaText(badgeFlags, author, isNovel, cachedCount)
                        if (metaText.isNotEmpty()) {
                            Text(
                                text = metaText,
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (badgeFlags.showReadProgress && readProgress != null && readProgress > 0f) {
                            Spacer(Modifier.height(AppSpacing.xxs))
                            CoverProgressBar(progress = readProgress, height = AppSpacing.subtle)
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.compact),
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
                                SourceIconBadge(info = sourceBadge, size = AppSize.smallIcon)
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
    coverAspectRatio: Float = CoverGridDefaults.standardAspectRatio,
) {
    Card(
        modifier = modifier.width(width),
        cornerRadius = AppRadius.square,
        insideMargin = PaddingValues(AppSpacing.none),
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
                    aspectRatio = coverAspectRatio,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!badgeText.isNullOrBlank()) {
                    CoverPillBadge(
                        text = badgeText,
                        background = AppTheme.semantic.badgeMutedBg,
                        foreground = AppTheme.semantic.badgeMutedFg,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(AppSpacing.compact),
                    )
                }
            }
            Spacer(Modifier.height(AppSpacing.compact))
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
    readProgress: Float?,
    badgeFlags: LibraryBadgeFlags,
    overlayTitle: Boolean,
    selected: Boolean,
    selectionMode: Boolean,
    aspectRatio: Float,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MediaCoverShape)
            .then(
                if (selected) {
                    Modifier.border(AppStroke.selected, MiuixTheme.colorScheme.primary, MediaCoverShape)
                } else {
                    Modifier
                },
            ),
    ) {
        MediaCoverImage(
            coverModel = coverModel,
            contentDescription = title,
            placeholderTitle = title,
            aspectRatio = aspectRatio,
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
                    .padding(AppSpacing.compact),
            )
        }

        if (selectionMode) {
            SelectionIndicatorBadge(
                selected = selected,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(AppSpacing.compact),
            )
        } else if (badgeFlags.showSourceIcon && sourceBadge != null) {
            SourceIconBadge(
                info = sourceBadge,
                size = AppSize.actionIcon,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(AppSpacing.compact),
            )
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
                        start = AppSpacing.s,
                        end = AppSpacing.s,
                        bottom = if (badgeFlags.showReadProgress && readProgress != null && readProgress > 0f) AppSpacing.tight else AppSpacing.s,
                    ),
            )
        }

        if (badgeFlags.showReadProgress && readProgress != null && readProgress > 0f) {
            CoverProgressBar(
                progress = readProgress,
                height = AppSpacing.subtle,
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
            .size(AppSize.railIcon)
            .clip(CircleShape)
            .background(
                if (selected) MiuixTheme.colorScheme.primary else Color.Black.copy(alpha = 0.36f),
            )
            .border(
                width = AppStroke.emphasis,
                color = if (selected) MiuixTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.85f),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = AppIcons.Ok,
                contentDescription = stringResource(Res.string.media_card_selected),
                tint = MiuixTheme.colorScheme.onPrimary,
                modifier = Modifier.size(AppSize.checkIcon),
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
            .clip(RoundedCornerShape(AppRadius.badge))
            .background(background)
            .padding(horizontal = AppSpacing.close, vertical = AppSpacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = foreground,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
