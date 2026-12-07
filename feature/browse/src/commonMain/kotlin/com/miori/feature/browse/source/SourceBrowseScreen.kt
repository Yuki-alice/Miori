package com.miori.feature.browse.source

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.miori.core.database.repository.ExploreChannelSubscription
import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.database.repository.PluginRepository
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.SourceFailure
import com.miori.core.model.MediaItem
import com.miori.core.model.PluginCapability
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppErrorState
import com.miori.core.ui.components.AppLoadingState
import com.miori.core.ui.components.MediaGridCard
import com.miori.core.ui.components.SourceBadgeInfo
import com.miori.core.ui.components.SourceIconBadge
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.effect.BlurredBar
import com.miori.core.ui.effect.rememberBarBackdrop
import com.miori.core.ui.effect.tabrow.AdaptiveTabRow
import com.miori.core.ui.layout.ResponsiveGridMatrix
import com.miori.core.webview.WebViewBroker
import com.miori.feature.browse.filter.FilterSheetOverlay
import com.miori.feature.browse.plugin.PluginAuthDialog
import com.miori.feature.browse.plugin.PluginSettingsDialog
import com.miori.plugin.engine.PluginManager
import kotlinx.coroutines.flow.first
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Filter
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SourceBrowseScreen(
    state: SourceBrowseUiState,
    pluginManager: PluginManager,
    pluginRepository: PluginRepository,
    networkClient: ManagedNetworkClient,
    webViewBroker: WebViewBroker,
    onAction: (SourceBrowseAction) -> Unit,
    onBack: () -> Unit,
    onOpenDetail: (MediaItem) -> Unit,
    availableSources: List<InstalledPluginRecord> = emptyList(),
    isCurrentChannelSubscribed: Boolean = false,
    blurStyle: TopBarBlurStyle = TopBarBlurStyle.GAUSSIAN,
    onSwitchSource: (String) -> Unit = {},
    onToggleSubscribeCurrentChannel: ((ExploreChannelSubscription) -> Unit)? = null,
) {
    SourceBrowseContent(
        state = state,
        onAction = onAction,
        onBack = onBack,
        onOpenDetail = onOpenDetail,
        availableSources = availableSources,
        isCurrentChannelSubscribed = isCurrentChannelSubscribed,
        blurStyle = blurStyle,
        onSwitchSource = onSwitchSource,
        onToggleSubscribeCurrentChannel = onToggleSubscribeCurrentChannel,
    ) { sourceTitle ->
        if (state.showSettingsDialog) {
            PluginSettingsDialog(
                pluginId = state.sourceId,
                pluginName = sourceTitle,
                pluginManager = pluginManager,
                pluginRepository = pluginRepository,
                onDismiss = { onAction(SourceBrowseAction.SetSettingsDialog(false)) },
            )
        }

        if (state.showAuthDialog) {
            PluginAuthDialog(
                pluginId = state.sourceId,
                pluginName = sourceTitle,
                pluginManager = pluginManager,
                networkClient = networkClient,
                webViewBroker = webViewBroker,
                onAuthChanged = { onAction(SourceBrowseAction.AuthStateUpdated(it)) },
                onSignedIn = { onAction(SourceBrowseAction.SignedIn) },
                onDismiss = { onAction(SourceBrowseAction.SetAuthDialog(false)) },
            )
        }
    }
}

@Composable
internal fun SourceBrowseContent(
    state: SourceBrowseUiState,
    onAction: (SourceBrowseAction) -> Unit,
    onBack: () -> Unit,
    onOpenDetail: (MediaItem) -> Unit,
    availableSources: List<InstalledPluginRecord> = emptyList(),
    isCurrentChannelSubscribed: Boolean = false,
    blurStyle: TopBarBlurStyle = TopBarBlurStyle.GAUSSIAN,
    onSwitchSource: (String) -> Unit = {},
    onToggleSubscribeCurrentChannel: ((ExploreChannelSubscription) -> Unit)? = null,
    pluginDialogs: @Composable (sourceTitle: String) -> Unit = {},
) {
    val activeFilterDefs = when (val ch = state.selectedChannel) {
        is DiscoveryChannel.Feed -> ch.feed.filters.ifEmpty { state.filterDefs }
        else -> state.filterDefs
    }

    var searchExpanded by remember(state.sourceId) { mutableStateOf(state.searchQuery.isNotBlank()) }
    var showSourceSwitcher by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    val gridState = key(state.sourceId, state.selectedChannel) { rememberLazyGridState() }
    val dispatch by rememberUpdatedState(onAction)
    val paginationKey = "pagination:${state.page}:${state.items.size}"
    val autoLoadNextPage = state.canAutoLoadNextPage
    LaunchedEffect(gridState, paginationKey, autoLoadNextPage) {
        if (autoLoadNextPage) {
            snapshotFlow {
                gridState.layoutInfo.visibleItemsInfo.any { it.key == paginationKey }
            }.first { it }
            dispatch(SourceBrowseAction.LoadNextPage)
        }
    }

    val topBarState = rememberTopAppBarState()
    val scrollBehavior = MiuixScrollBehavior(topBarState)
    val backdrop = rememberBarBackdrop(enabled = blurStyle != TopBarBlurStyle.OFF)
    val sourceTitle = state.manifest?.name ?: state.sourceId
    val canSwitchSource = availableSources.count { it.enabled } > 1
    val currentSubscription = remember(state.sourceId, state.selectedChannel) {
        when (val ch = state.selectedChannel) {
            DiscoveryChannel.Popular -> ExploreChannelSubscription(state.sourceId, "popular", "热门")
            DiscoveryChannel.Latest -> ExploreChannelSubscription(state.sourceId, "latest", "最新")
            is DiscoveryChannel.Feed -> ExploreChannelSubscription(state.sourceId, "feed:${ch.feed.id}", ch.feed.title)
            DiscoveryChannel.Search -> null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                BlurredBar(backdrop = backdrop, style = blurStyle) {
                    Column {
                        val topBarColor = if (backdrop != null && blurStyle != TopBarBlurStyle.OFF) {
                            Color.Transparent
                        } else {
                            MiuixTheme.colorScheme.surface
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(topBarColor)
                                .statusBarsPadding()
                                .height(56.dp)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = onBack) {
                                Icon(imageVector = MiuixIcons.Back, contentDescription = "返回")
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = canSwitchSource) { showSourceSwitcher = true }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = sourceTitle,
                                    style = MiuixTheme.textStyles.title3,
                                    fontWeight = FontWeight.Medium,
                                    color = MiuixTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { searchExpanded = !searchExpanded }) {
                                Icon(
                                    imageVector = if (searchExpanded) MiuixIcons.Close else MiuixIcons.Search,
                                    contentDescription = "源内搜索",
                                )
                            }
                            if (activeFilterDefs.isNotEmpty()) {
                                Box(contentAlignment = Alignment.Center) {
                                    IconButton(onClick = { onAction(SourceBrowseAction.OpenFilterSheet) }) {
                                        Icon(
                                            imageVector = MiuixIcons.Filter,
                                            contentDescription = "筛选条件",
                                        )
                                    }
                                    if (state.activeFilterCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 4.dp, end = 4.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MiuixTheme.colorScheme.primary)
                                                .padding(horizontal = 4.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                text = state.activeFilterCount.toString(),
                                                color = MiuixTheme.colorScheme.onPrimary,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(
                                    imageVector = MiuixIcons.More,
                                    contentDescription = "更多图源选项",
                                )
                            }
                        }

                        if (searchExpanded) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextField(
                                    value = state.searchQuery,
                                    onValueChange = { onAction(SourceBrowseAction.SearchQueryChanged(it)) },
                                    label = "在当前图源搜索...",
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    text = "搜索",
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                    onClick = { onAction(SourceBrowseAction.SubmitSearch) },
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            val combinedTop = innerPadding.calculateTopPadding()
            val combinedBottom = innerPadding.calculateBottomPadding()
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                    .background(MiuixTheme.colorScheme.surface),
            ) {
                val columns = ResponsiveGridMatrix.calculateColumns(
                    availableWidthDp = maxWidth.value,
                    compactCards = false,
                    horizontalPaddingDp = 32f,
                    spacingDp = 12f,
                )
                PullToRefresh(
                    isRefreshing = state.isLoading && state.items.isNotEmpty(),
                    onRefresh = { onAction(SourceBrowseAction.Refresh) },
                    contentPadding = PaddingValues(top = combinedTop, bottom = combinedBottom),
                    topAppBarScrollBehavior = scrollBehavior,
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        state = gridState,
                        modifier = Modifier
                            .fillMaxSize()
                            .appVerticalScroll(scrollBehavior),
                        overscrollEffect = null,
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = combinedTop + 8.dp,
                            bottom = combinedBottom + 24.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (state.channels.size > 1) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "channels") {
                                val selectedIdx = state.channels.indexOf(state.selectedChannel).coerceAtLeast(0)
                                AdaptiveTabRow(
                                    tabs = state.channels.map { it.title },
                                    selectedTabIndex = selectedIdx,
                                    onTabSelected = { idx ->
                                        onAction(SourceBrowseAction.SelectChannel(state.channels[idx]))
                                    },
                                    contentPadding = 0.dp,
                                )
                            }
                        }

                        when {
                            state.isLoading && state.items.isEmpty() -> {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "loading") {
                                    AppLoadingState(label = "正在拉取「${state.selectedChannel.title}」...")
                                }
                            }

                            state.error != null && state.items.isEmpty() -> {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "error") {
                                    AppErrorState(
                                        title = "请求图源失败",
                                        message = state.error,
                                        retryLabel = recoveryLabel(state.failure),
                                        onRetry = { onAction(recoveryAction(state.failure, SourceBrowseAction.Refresh)) },
                                    )
                                }
                            }

                            state.items.isEmpty() -> {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                                    AppEmptyState(
                                        title = "暂无匹配内容",
                                        description = if (state.searchQuery.isNotBlank() || state.activeFilterCount > 0) {
                                            "可以尝试清空搜索词或重置筛选条件。"
                                        } else {
                                            "当前频道暂无内容返回。"
                                        },
                                        icon = MiuixIcons.Search,
                                        actionLabel = if (state.searchQuery.isNotBlank() || state.activeFilterCount > 0) {
                                            "清空筛选"
                                        } else {
                                            "重新加载"
                                        },
                                        onAction = {
                                            if (state.searchQuery.isNotBlank() || state.activeFilterCount > 0) {
                                                onAction(SourceBrowseAction.ClearSearch)
                                            } else {
                                                onAction(SourceBrowseAction.Refresh)
                                            }
                                        },
                                    )
                                }
                            }

                            else -> {
                                items(state.items, key = { "${it.mediaType}:${it.id}" }) { media ->
                                    MediaGridCard(
                                        title = media.title,
                                        coverModel = media.cover,
                                        onClick = { onOpenDetail(media) },
                                    )
                                }

                                state.error?.let { error ->
                                    item(span = { GridItemSpan(maxLineSpan) }, key = "refresh-error") {
                                        AppErrorState(
                                            title = "刷新列表失败",
                                            message = error,
                                            retryLabel = recoveryLabel(state.failure),
                                            onRetry = { onAction(recoveryAction(state.failure, SourceBrowseAction.Refresh)) },
                                        )
                                    }
                                }

                                if (state.canLoadNextPage || state.isLoadingMore) {
                                    item(span = { GridItemSpan(maxLineSpan) }, key = paginationKey) {
                                        val nextPageError = state.nextPageError
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            when {
                                                state.isLoadingMore -> InfiniteProgressIndicator()
                                                nextPageError != null -> AppErrorState(
                                                    title = "加载下一页失败",
                                                    message = nextPageError,
                                                    retryLabel = recoveryLabel(state.nextPageFailure),
                                                    onRetry = {
                                                        onAction(recoveryAction(state.nextPageFailure, SourceBrowseAction.LoadNextPage))
                                                    },
                                                )
                                                else -> TextButton(
                                                    text = "加载下一页 (第 ${state.page + 1} 页)",
                                                    onClick = { onAction(SourceBrowseAction.LoadNextPage) },
                                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                                    modifier = Modifier.widthIn(min = 220.dp),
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
        }

        if (showSourceSwitcher) {
            SourceSwitcherModal(
                sources = availableSources.filter { it.enabled },
                currentSourceId = state.sourceId,
                onSelect = { sourceId ->
                    showSourceSwitcher = false
                    if (sourceId != state.sourceId) {
                        onSwitchSource(sourceId)
                    }
                },
                onDismiss = { showSourceSwitcher = false },
            )
        }

        if (showMoreMenu) {
            SourceMoreMenuModal(
                supportsAuth = state.manifest?.let { PluginCapability.AUTH in it.capabilities } == true,
                authLoggedIn = state.authState?.loggedIn == true,
                authName = state.authState?.displayName,
                canSubscribeCurrent = currentSubscription != null && onToggleSubscribeCurrentChannel != null,
                isSubscribed = isCurrentChannelSubscribed,
                channelTitle = state.selectedChannel.title,
                onOpenAuth = {
                    showMoreMenu = false
                    onAction(SourceBrowseAction.SetAuthDialog(true))
                },
                onOpenSettings = {
                    showMoreMenu = false
                    onAction(SourceBrowseAction.SetSettingsDialog(true))
                },
                onToggleSubscribe = {
                    showMoreMenu = false
                    currentSubscription?.let { sub -> onToggleSubscribeCurrentChannel?.invoke(sub) }
                },
                onRefresh = {
                    showMoreMenu = false
                    onAction(SourceBrowseAction.Refresh)
                },
                onDismiss = { showMoreMenu = false },
            )
        }

        if (state.showFilterSheet) {
            FilterSheetOverlay(
                defs = activeFilterDefs,
                draftValues = state.draftFilters,
                onUpdateValues = { onAction(SourceBrowseAction.UpdateDraftFilters(it)) },
                onReset = { onAction(SourceBrowseAction.ResetDraftFilters) },
                onApply = { onAction(SourceBrowseAction.ApplyFilters) },
                onDismiss = { onAction(SourceBrowseAction.DismissFilterSheet) },
            )
        }

        pluginDialogs(sourceTitle)
    }
}

@Composable
private fun SourceSwitcherModal(
    sources: List<InstalledPluginRecord>,
    currentSourceId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
                .clickable(onClick = onDismiss)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                color = MiuixTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .heightIn(max = 520.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {},
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "切换浏览图源",
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.SemiBold,
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(imageVector = MiuixIcons.Close, contentDescription = "关闭")
                        }
                    }

                    sources.forEach { plugin ->
                        val m = plugin.manifest
                        val selected = m.id == currentSourceId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) {
                                        MiuixTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MiuixTheme.colorScheme.surfaceContainer
                                    },
                                )
                                .clickable { onSelect(m.id) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SourceIconBadge(
                                info = SourceBadgeInfo(m.id, m.name, m.iconUrl, m.baseUrls),
                                size = 24.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = m.name,
                                    style = MiuixTheme.textStyles.body1,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                )
                                Text(
                                    text = "${m.lang} · v${m.version}",
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = MiuixIcons.Ok,
                                    contentDescription = "当前图源",
                                    tint = MiuixTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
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
private fun SourceMoreMenuModal(
    supportsAuth: Boolean,
    authLoggedIn: Boolean,
    authName: String?,
    canSubscribeCurrent: Boolean,
    isSubscribed: Boolean,
    channelTitle: String,
    onOpenAuth: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
                .clickable(onClick = onDismiss)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                color = MiuixTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {},
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (supportsAuth) {
                        ArrowPreference(
                            title = if (authLoggedIn) "账号管理" else "登录源账号",
                            summary = if (authLoggedIn) "已登录：${authName ?: "当前用户"}" else "登录以解锁完整权限或书架同步",
                            onClick = onOpenAuth,
                        )
                    }
                    ArrowPreference(
                        title = "图源设置",
                        summary = "配置镜像域名、画质或插件偏好",
                        onClick = onOpenSettings,
                    )
                    if (canSubscribeCurrent) {
                        ArrowPreference(
                            title = if (isSubscribed) "取消「$channelTitle」在探索页的订阅" else "订阅「$channelTitle」到探索页",
                            summary = if (isSubscribed) "当前频道已展示在探索页横滑展示栏" else "添加到探索页作为横滑推荐来源",
                            onClick = onToggleSubscribe,
                        )
                    }
                    ArrowPreference(
                        title = "刷新当前列表",
                        onClick = onRefresh,
                    )
                }
            }
        }
    }
}


private fun recoveryLabel(failure: SourceFailure?): String =
    if (failure == SourceFailure.SIGN_IN_REQUIRED) "重新登录" else "重试"

private fun recoveryAction(failure: SourceFailure?, retry: SourceBrowseAction): SourceBrowseAction =
    if (failure == SourceFailure.SIGN_IN_REQUIRED) SourceBrowseAction.SetAuthDialog(true) else retry
