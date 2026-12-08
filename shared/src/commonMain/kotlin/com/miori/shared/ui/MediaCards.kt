package com.miori.shared.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.miori.core.database.repository.LibraryBadgeFlags
import com.miori.core.database.repository.LibraryCardStyle
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.model.MediaType
import com.miori.core.ui.components.MediaGridCard
import com.miori.core.ui.components.SourceBadgeInfo
import com.miori.core.ui.layout.CoverGridDefaults
import com.miori.feature.comic.local.toCoilCoverModel
import com.miori.shared.resources.Res
import com.miori.shared.resources.library_source_local
import org.jetbrains.compose.resources.stringResource

@Composable
fun LibraryMediaCard(
    media: LibraryMediaRecord,
    style: LibraryCardStyle,
    badgeFlags: LibraryBadgeFlags,
    cachedChaptersCount: Int,
    onClick: () -> Unit,
    onContextMenu: () -> Unit,
    sourceBadge: SourceBadgeInfo? = null,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onLongPress: (() -> Unit)? = onContextMenu,
    modifier: Modifier = Modifier,
    coverAspectRatio: Float = CoverGridDefaults.standardAspectRatio,
) {
    val resolvedBadge = sourceBadge ?: SourceBadgeInfo(
        sourceId = media.sourceId,
        displayName = if (media.sourceId == "local") stringResource(Res.string.library_source_local) else media.sourceId.substringAfterLast('.'),
    )
    val progress = if (media.totalChapters > 0L && media.unreadChapters < media.totalChapters) {
        ((media.totalChapters - media.unreadChapters).toFloat() / media.totalChapters.toFloat()).coerceIn(0f, 1f)
    } else {
        null
    }
    MediaGridCard(
        title = media.title,
        coverModel = media.toCoilCoverModel(),
        author = media.authors.firstOrNull(),
        sourceBadge = resolvedBadge,
        unreadCount = media.unreadChapters.toInt(),
        cachedCount = cachedChaptersCount,
        isNovel = media.mediaType == MediaType.NOVEL,
        readProgress = progress,
        style = style,
        badgeFlags = badgeFlags,
        selected = selected,
        selectionMode = selectionMode,
        onClick = onClick,
        onContextMenu = onContextMenu,
        onLongPress = onLongPress,
        modifier = modifier,
        coverAspectRatio = coverAspectRatio,
    )
}
