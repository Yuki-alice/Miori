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
import androidx.compose.ui.unit.dp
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
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ExploreSearchBar(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val contentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary
            Icon(
                imageVector = AppIcons.Search,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = "搜索作品、作品号或链接",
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
    onOpenShelf: () -> Unit,
    onRetryShelf: () -> Unit,
    onVerifyChallenge: () -> Unit,
    onSignIn: (() -> Unit)?,
    onOpenItem: (MediaItem) -> Unit,
) {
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenShelf)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SourceIconBadge(info = badgeInfo, size = 22.dp)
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
                        .clip(RoundedCornerShape(8.dp))
                        .background(MiuixTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = shelf.subscription.channelTitle,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                    )
                }
            }
            Icon(
                imageVector = AppIcons.ChevronForward,
                contentDescription = "进入 ${manifest.name}",
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.size(18.dp),
            )
        }

        when {
            shelf.isLoading && shelf.items.isEmpty() -> {
                ExploreShelfSkeleton(cardWidth = cardWidthDp.dp)
            }

            shelf.error != null && shelf.items.isEmpty() -> {
                val (actionLabel, onRecover) = when {
                    shelf.failure == SourceFailure.SIGN_IN_REQUIRED && onSignIn != null ->
                        "去登录" to onSignIn
                    shelf.failure == SourceFailure.CHALLENGE_REQUIRED ->
                        "去验证" to onVerifyChallenge
                    else ->
                        "重试" to onRetryShelf
                }
                AppStatusBanner(
                    message = shelf.error,
                    isError = true,
                    actionLabel = actionLabel,
                    onAction = onRecover,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            shelf.items.isEmpty() -> {
                Text(
                    text = "该频道暂无内容",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            else -> {
                val rowState = rememberLazyListState()
                LazyRow(
                    state = rowState,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = shelf.items,
                        key = { "${it.mediaType}:${it.id}" },
                    ) { item ->
                        MediaCarouselCard(
                            title = item.title,
                            coverModel = item.cover,
                            width = cardWidthDp.dp,
                            onClick = { onOpenItem(item) },
                        )
                    }
                }
                ShelfHorizontalScrollBar(
                    listState = rowState,
                    modifier = Modifier.padding(horizontal = 16.dp),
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
        title = "频道订阅管理",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "支持同一图源同时订阅多个频道",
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
                        add(ExploreChannelOption(m.id, "popular", "热门"))
                    }
                    if (PluginCapability.LATEST in m.capabilities) {
                        add(ExploreChannelOption(m.id, "latest", "最新"))
                    }
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SourceIconBadge(info = badge, size = 20.dp)
                            Text(
                                text = m.name,
                                style = MiuixTheme.textStyles.headline2,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (m.id in loadingPlugins) {
                                InfiniteProgressIndicator(size = 14.dp)
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            options.forEach { opt ->
                                val selected = activeSubscriptions.any {
                                    it.sourceId == opt.sourceId && it.channelKey == opt.channelKey
                                }
                                AppFilterChip(
                                    label = opt.channelTitle,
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
