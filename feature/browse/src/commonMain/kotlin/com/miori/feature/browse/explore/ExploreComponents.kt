package com.miori.feature.browse.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.CoverGridDensity
import com.miori.core.database.repository.ExploreChannelSubscription
import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.model.MediaItem
import com.miori.core.model.PluginCapability
import com.miori.core.model.SourceFailure
import com.miori.core.ui.components.AppBottomSheet
import com.miori.core.ui.components.AppFilterChip
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.AppStatusBanner
import com.miori.core.ui.components.ExploreShelfSkeleton
import com.miori.core.ui.components.MediaCarouselCard
import com.miori.core.ui.components.ShelfHorizontalScrollBar
import com.miori.core.ui.components.SourceBadgeInfo
import com.miori.core.ui.components.SourceIconBadge
import com.miori.core.ui.layout.CoverGridDefaults
import com.miori.core.ui.layout.LocalCoverGridDensity
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.feature.browse.resources.Res
import com.miori.feature.browse.resources.browse_channel_latest
import com.miori.feature.browse.resources.browse_channel_popular
import com.miori.feature.browse.resources.browse_explore_empty_channel
import com.miori.feature.browse.resources.browse_explore_open_source
import com.miori.feature.browse.resources.browse_explore_search_hint
import com.miori.feature.browse.resources.browse_explore_subscriptions
import com.miori.feature.browse.resources.browse_explore_support_multiple_channels
import com.miori.feature.browse.resources.browse_retry
import com.miori.feature.browse.resources.browse_sign_in
import com.miori.feature.browse.resources.browse_verify
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ExploreSearchBar(
    onClick: () -> Unit,
    horizontalPadding: Dp = AppSpacing.l,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = AppSpacing.compact),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = AppContentWidth.wideCard)
                .fillMaxWidth()
                .heightIn(min = AppSize.touchTarget)
                .clip(RoundedCornerShape(AppRadius.row))
                .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = AppSpacing.inset, vertical = AppSpacing.tight),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.tight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val contentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary
            Icon(
                imageVector = AppIcons.Search,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(AppSize.actionIcon),
            )
            Text(
                text = stringResource(Res.string.browse_explore_search_hint),
                style = MiuixTheme.textStyles.body2,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun ExploreShelfSection(
    shelf: ExploreShelfState,
    cardWidthDp: Int,
    horizontalPadding: Dp = AppSpacing.l,
    onOpenShelf: () -> Unit,
    onRetryShelf: () -> Unit,
    onVerifyChallenge: () -> Unit,
    onSignIn: (() -> Unit)?,
    onOpenItem: (MediaItem) -> Unit,
) {
    val density = LocalCoverGridDensity.current
    val compactGrid = density == CoverGridDensity.COMPACT
    val coverWidth = if (compactGrid) CoverGridDefaults.compactMinCoverSize else cardWidthDp.dp
    val coverGap = if (compactGrid) CoverGridDefaults.horizontalGap(density) else AppSpacing.tight
    val coverAspectRatio = CoverGridDefaults.aspectRatio(density)
    val manifest = shelf.plugin.manifest
    val badgeInfo = remember(manifest) {
        SourceBadgeInfo(
            sourceId = manifest.id,
            displayName = manifest.name,
            iconUrl = manifest.iconUrl,
            baseUrls = manifest.baseUrls,
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onOpenShelf)
                .padding(horizontal = horizontalPadding, vertical = AppSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
            ) {
                SourceIconBadge(info = badgeInfo, size = AppSize.railIcon)
                Text(
                    text = manifest.name,
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(AppRadius.thumbnail))
                        .background(MiuixTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = AppSpacing.s, vertical = AppSpacing.xxs),
                ) {
                    Text(
                        text = channelTitle(shelf.subscription.channelKey, shelf.subscription.channelTitle),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                    )
                }
            }
            Icon(
                imageVector = AppIcons.ChevronForward,
                contentDescription = stringResource(Res.string.browse_explore_open_source, manifest.name),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.size(AppSize.smallIcon),
            )
        }

        when {
            shelf.isLoading && shelf.items.isEmpty() -> {
                ExploreShelfSkeleton(
                    cardWidth = coverWidth,
                    cardGap = coverGap,
                    coverAspectRatio = coverAspectRatio,
                )
            }

            shelf.error != null && shelf.items.isEmpty() -> {
                val (actionLabel, onRecover) = when {
                    shelf.failure == SourceFailure.SIGN_IN_REQUIRED && onSignIn != null ->
                        stringResource(Res.string.browse_sign_in) to onSignIn
                    shelf.failure == SourceFailure.CHALLENGE_REQUIRED ->
                        stringResource(Res.string.browse_verify) to onVerifyChallenge
                    else ->
                        stringResource(Res.string.browse_retry) to onRetryShelf
                }
                AppStatusBanner(
                    message = shelf.error,
                    isError = true,
                    actionLabel = actionLabel,
                    onAction = onRecover,
                    modifier = Modifier.padding(horizontal = horizontalPadding),
                )
            }

            shelf.items.isEmpty() -> {
                Text(
                    text = stringResource(Res.string.browse_explore_empty_channel),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = horizontalPadding, vertical = AppSpacing.s),
                )
            }

            else -> {
                val rowState = rememberLazyListState()
                LazyRow(
                    state = rowState,
                    contentPadding = PaddingValues(horizontal = horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(coverGap),
                ) {
                    items(
                        items = shelf.items,
                        key = { "${it.mediaType}:${it.id}" },
                    ) { item ->
                        MediaCarouselCard(
                            title = item.title,
                            coverModel = item.cover,
                            width = coverWidth,
                            coverAspectRatio = coverAspectRatio,
                            onClick = { onOpenItem(item) },
                        )
                    }
                }
                ShelfHorizontalScrollBar(
                    listState = rowState,
                    modifier = Modifier.padding(horizontal = horizontalPadding),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExploreSubscriptionSheet(
    show: Boolean,
    plugins: List<InstalledPluginRecord>,
    activeSubscriptions: List<ExploreChannelSubscription>,
    channelsCache: Map<String, List<ExploreChannelOption>>,
    loadingPlugins: Set<String>,
    onToggleOption: (ExploreChannelOption) -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(
        show = show,
        title = stringResource(Res.string.browse_explore_subscriptions),
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
        ) {
            Text(
                text = stringResource(Res.string.browse_explore_support_multiple_channels),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )

            plugins.forEach { plugin ->
                val m = plugin.manifest
                val badge = remember(m) {
                    SourceBadgeInfo(m.id, m.name, m.iconUrl, m.baseUrls)
                }
                val options = channelsCache[m.id] ?: buildList {
                    if (PluginCapability.POPULAR in m.capabilities || m.capabilities.isEmpty()) {
                        add(ExploreChannelOption(m.id, "popular", stringResource(Res.string.browse_channel_popular)))
                    }
                    if (PluginCapability.LATEST in m.capabilities) {
                        add(ExploreChannelOption(m.id, "latest", stringResource(Res.string.browse_channel_latest)))
                    }
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(AppSpacing.inset),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.tight)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                        ) {
                            SourceIconBadge(info = badge, size = AppSize.actionIcon)
                            Text(
                                text = m.name,
                                style = MiuixTheme.textStyles.headline2,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (m.id in loadingPlugins) {
                                InfiniteProgressIndicator(size = AppSize.captionIcon)
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                        ) {
                            options.forEach { opt ->
                                val selected = activeSubscriptions.any {
                                    it.sourceId == opt.sourceId && it.channelKey == opt.channelKey
                                }
                                AppFilterChip(
                                    label = channelTitle(opt.channelKey, opt.channelTitle),
                                    selected = selected,
                                    onClick = { onToggleOption(opt) },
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
private fun channelTitle(key: String, sourceTitle: String): String = when (key) {
    "popular" -> stringResource(Res.string.browse_channel_popular)
    "latest" -> stringResource(Res.string.browse_channel_latest)
    else -> sourceTitle
}
