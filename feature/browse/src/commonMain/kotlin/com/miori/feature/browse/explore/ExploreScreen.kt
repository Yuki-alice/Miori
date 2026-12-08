package com.miori.feature.browse.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.MediaItem
import com.miori.core.ui.components.AdaptiveTopAppBar
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.layout.LocalWindowSizeTier
import com.miori.core.ui.layout.paneHorizontalPadding
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppSpacing
import com.miori.feature.browse.resources.Res
import com.miori.feature.browse.resources.browse_explore_channel_management
import com.miori.feature.browse.resources.browse_explore_manage_subscriptions
import com.miori.feature.browse.resources.browse_explore_missing_sources
import com.miori.feature.browse.resources.browse_explore_missing_sources_summary
import com.miori.feature.browse.resources.browse_explore_missing_subscriptions
import com.miori.feature.browse.resources.browse_explore_missing_subscriptions_summary
import com.miori.feature.browse.resources.browse_explore_title
import com.miori.feature.browse.resources.browse_open_plugin_repositories
import com.miori.feature.browse.resources.browse_plugin_repositories
import org.jetbrains.compose.resources.stringResource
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
    val panePadding = LocalWindowSizeTier.current.paneHorizontalPadding

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                AdaptiveTopAppBar(
                    title = stringResource(Res.string.browse_explore_title),
                    useCompactBar = useCompactBar,
                    backdrop = backdrop,
                    blurStyle = blurStyle,
                    scrollBehavior = scrollBehavior,
                    actions = {
                        IconButton(onClick = { onAction(ExploreAction.SetSubscriptionSheetVisible(true)) }) {
                            Icon(
                                imageVector = AppIcons.Channels,
                                contentDescription = stringResource(Res.string.browse_explore_channel_management),
                            )
                        }
                        IconButton(onClick = onOpenPluginRepos) {
                            Icon(
                                imageVector = AppIcons.Store,
                                contentDescription = stringResource(Res.string.browse_plugin_repositories),
                            )
                        }
                    },
                    bottomContent = { ExploreSearchBar(onClick = onOpenGlobalSearch, horizontalPadding = panePadding) },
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
                            .fillMaxWidth()
                            .wrapContentWidth(Alignment.CenterHorizontally)
                            .widthIn(max = AppContentWidth.wide)
                            .fillMaxSize()
                            .appVerticalScroll(scrollBehavior),
                        overscrollEffect = null,
                        contentPadding = PaddingValues(
                            top = combinedTop + if (state.shelves.isEmpty()) AppSpacing.l else AppSpacing.s,
                            bottom = combinedBottom + AppSpacing.xxl,
                        ),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.xl),
                    ) {
                        when {
                            state.visiblePlugins.isEmpty() -> item {
                                AppEmptyState(
                                    title = stringResource(Res.string.browse_explore_missing_sources),
                                    description = stringResource(Res.string.browse_explore_missing_sources_summary),
                                    icon = AppIcons.Store,
                                    actionLabel = stringResource(Res.string.browse_open_plugin_repositories),
                                    onAction = onOpenPluginRepos,
                                )
                            }

                            state.shelves.isEmpty() -> item {
                                AppEmptyState(
                                    title = stringResource(Res.string.browse_explore_missing_subscriptions),
                                    description = stringResource(Res.string.browse_explore_missing_subscriptions_summary),
                                    icon = AppIcons.Channels,
                                    actionLabel = stringResource(Res.string.browse_explore_manage_subscriptions),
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
                                    cardWidthDp = if (useCompactBar) 136 else 116,
                                    horizontalPadding = panePadding,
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
