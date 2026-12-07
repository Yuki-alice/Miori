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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.miori.core.database.repository.ExploreChannelSubscription
import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.MediaItem
import com.miori.core.model.PluginCapability
import com.miori.core.ui.components.AdaptiveTopAppBar
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.MediaCarouselCard
import com.miori.core.ui.components.ShelfHorizontalScrollBar
import com.miori.core.ui.components.SourceBadgeInfo
import com.miori.core.ui.components.SourceIconBadge
import com.miori.core.ui.components.appVerticalScroll
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ExploreScreen(
    state: ExploreUiState,
    contentPadding: PaddingValues,
    useCompactBar: Boolean = false,
    backdrop: LayerBackdrop? = null,
    blurStyle: TopBarBlurStyle = TopBarBlurStyle.GAUSSIAN,
    onAction: (ExploreAction) -> Unit,
    onOpenGlobalSearch: () -> Unit,
    onOpenPluginRepos: () -> Unit,
    onOpenSource: (sourceId: String, initialChannelKey: String) -> Unit,
    onOpenRemoteDetail: (sourceId: String, item: MediaItem) -> Unit,
) {
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = MiuixScrollBehavior(topBarState)

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                AdaptiveTopAppBar(
                    title = "探索",
                    useCompactBar = useCompactBar,
                    backdrop = backdrop,
                    blurStyle = blurStyle,
                    scrollBehavior = scrollBehavior,
                    actions = {
                        IconButton(onClick = { onAction(ExploreAction.SetSubscriptionSheetVisible(true)) }) {
                            Icon(
                                imageVector = MiuixIcons.Tune,
                                contentDescription = "订阅管理",
                            )
                        }
                        IconButton(onClick = onOpenPluginRepos) {
                            Icon(
                                imageVector = MiuixIcons.Download,
                                contentDescription = "插件仓库",
                            )
                        }
                    },
                    bottomContent = { ExploreSearchBar(onClick = onOpenGlobalSearch) },
                )
            },
        ) { innerPadding ->
            val combinedTop = innerPadding.calculateTopPadding()
            val combinedBottom = maxOf(
                innerPadding.calculateBottomPadding(),
                contentPadding.calculateBottomPadding(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                    .background(MiuixTheme.colorScheme.surface),
            ) {
                PullToRefresh(
                    isRefreshing = state.isRefreshingAny,
                    onRefresh = { onAction(ExploreAction.RefreshAll) },
                    contentPadding = PaddingValues(top = combinedTop, bottom = combinedBottom),
                    topAppBarScrollBehavior = scrollBehavior,
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .appVerticalScroll(scrollBehavior),
                        overscrollEffect = null,
                        contentPadding = PaddingValues(
                            top = combinedTop + if (state.shelves.isEmpty()) 16.dp else 8.dp,
                            bottom = combinedBottom + 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        when {
                            state.visiblePlugins.isEmpty() -> item {
                                AppEmptyState(
                                    title = "暂未安装可用图源",
                                    description = "前往插件仓库安装或启用源插件后，即可在此订阅频道预览。",
                                    icon = MiuixIcons.Download,
                                    actionLabel = "打开插件仓库",
                                    onAction = onOpenPluginRepos,
                                )
                            }

                            state.shelves.isEmpty() -> item {
                                AppEmptyState(
                                    title = "暂无订阅频道",
                                    description = "点击右上角调节按钮，选择要展示在探索页的图源频道。",
                                    icon = MiuixIcons.Tune,
                                    actionLabel = "管理订阅频道",
                                    onAction = { onAction(ExploreAction.SetSubscriptionSheetVisible(true)) },
                                )
                            }

                            else -> items(
                                items = state.shelves,
                                key = { "${it.subscription.sourceId}::${it.subscription.channelKey}" },
                            ) { shelf ->
                                ExploreShelfSection(
                                    shelf = shelf,
                                    cardWidthDp = if (useCompactBar) 128 else 116,
                                    onOpenShelf = {
                                        onOpenSource(shelf.subscription.sourceId, shelf.subscription.channelKey)
                                    },
                                    onRetryShelf = {
                                        onAction(ExploreAction.RefreshShelf(shelf.subscription))
                                    },
                                    onOpenItem = { item ->
                                        onOpenRemoteDetail(shelf.subscription.sourceId, item)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.showSubscriptionSheet) {
            ExploreSubscriptionModal(
                plugins = state.visiblePlugins,
                activeSubscriptions = state.activeSubscriptions,
                channelsCache = state.pluginChannelsCache,
                loadingPlugins = state.loadingChannelPlugins,
                onToggleOption = { option -> onAction(ExploreAction.ToggleSubscription(option)) },
                onDismiss = { onAction(ExploreAction.SetSubscriptionSheetVisible(false)) },
            )
        }
    }
}

@Composable
private fun ExploreSearchBar(onClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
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
                imageVector = MiuixIcons.Search,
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
private fun ExploreShelfSection(
    shelf: ExploreShelfState,
    cardWidthDp: Int,
    onOpenShelf: () -> Unit,
    onRetryShelf: () -> Unit,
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
                imageVector = MiuixIcons.ChevronForward,
                contentDescription = "进入 ${manifest.name}",
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.size(18.dp),
            )
        }

        when {
            shelf.isLoading && shelf.items.isEmpty() -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    InfiniteProgressIndicator()
                    Text(
                        text = "正在加载「${shelf.subscription.channelTitle}」...",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            shelf.error != null && shelf.items.isEmpty() -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = shelf.error,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = "重试",
                        onClick = onRetryShelf,
                    )
                }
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
private fun ExploreSubscriptionModal(
    plugins: List<InstalledPluginRecord>,
    activeSubscriptions: List<ExploreChannelSubscription>,
    channelsCache: Map<String, List<ExploreChannelOption>>,
    loadingPlugins: Set<String>,
    onToggleOption: (ExploreChannelOption) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 32.dp)
                .widthIn(max = 560.dp)
                .heightIn(max = 660.dp)
                .clip(RoundedCornerShape(22.dp)),
            color = MiuixTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "订阅频道管理",
                            style = MiuixTheme.textStyles.title3,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "支持同一图源同时订阅多个频道",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = MiuixIcons.Close, contentDescription = "关闭")
                    }
                }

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
                                    TextButton(
                                        text = opt.channelTitle,
                                        onClick = { onToggleOption(opt) },
                                        colors = if (selected) {
                                            ButtonDefaults.textButtonColorsPrimary()
                                        } else {
                                            ButtonDefaults.textButtonColors()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
