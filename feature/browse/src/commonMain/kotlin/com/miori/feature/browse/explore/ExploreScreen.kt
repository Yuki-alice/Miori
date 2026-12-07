package com.miori.feature.browse.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.MediaItem
import com.miori.core.ui.components.AdaptiveTopAppBar
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.appVerticalScroll
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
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
    onOpenSource: (sourceId: String, channelKey: String?) -> Unit,
    onOpenRemoteDetail: (sourceId: String, item: MediaItem) -> Unit,
    onSignInSource: ((sourceId: String, onSignedIn: () -> Unit) -> Unit)? = null,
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
                                imageVector = AppIcons.Channels,
                                contentDescription = "频道管理",
                            )
                        }
                        IconButton(onClick = onOpenPluginRepos) {
                            Icon(
                                imageVector = AppIcons.Store,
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
                                    description = "前往插件仓库安装并启用图源后，即可在此订阅和浏览频道内容。",
                                    icon = AppIcons.Store,
                                    actionLabel = "打开插件仓库",
                                    onAction = onOpenPluginRepos,
                                )
                            }

                            state.shelves.isEmpty() -> item {
                                AppEmptyState(
                                    title = "暂无订阅频道",
                                    description = "点击右上角频道管理按钮，选择要在探索页显示的图源频道。",
                                    icon = AppIcons.Channels,
                                    actionLabel = "管理订阅频道",
                                    onAction = { onAction(ExploreAction.SetSubscriptionSheetVisible(true)) },
                                )
                            }

                            else -> items(
                                items = state.shelves,
                                key = { "${it.subscription.sourceId}::${it.subscription.channelKey}" },
                            ) { shelf ->
                                val sub = shelf.subscription
                                ExploreShelfSection(
                                    shelf = shelf,
                                    cardWidthDp = if (useCompactBar) 128 else 116,
                                    onOpenShelf = {
                                        onOpenSource(sub.sourceId, sub.channelKey)
                                    },
                                    onRetryShelf = {
                                        onAction(ExploreAction.RefreshShelf(sub, allowChallenge = false))
                                    },
                                    onVerifyChallenge = {
                                        onAction(ExploreAction.RefreshShelf(sub, allowChallenge = true))
                                    },
                                    onSignIn = onSignInSource?.let { signIn ->
                                        {
                                            signIn(sub.sourceId) {
                                                onAction(ExploreAction.RefreshShelf(sub, allowChallenge = false))
                                            }
                                        }
                                    },
                                    onOpenItem = { item ->
                                        onOpenRemoteDetail(sub.sourceId, item)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            ExploreSubscriptionSheet(
                show = state.showSubscriptionSheet,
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
