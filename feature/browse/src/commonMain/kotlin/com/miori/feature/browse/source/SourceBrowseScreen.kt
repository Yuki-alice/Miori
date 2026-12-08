package com.miori.feature.browse.source

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.wrapContentWidth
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
import com.miori.core.database.repository.ExploreChannelSubscription
import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.database.repository.PluginRepository
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.MediaItem
import com.miori.core.model.PluginCapability
import com.miori.core.model.SourceFailure
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.ui.components.AdaptiveTopAppBar
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppErrorState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.CoverCardSkeleton
import com.miori.core.ui.components.MediaGridCard
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.effect.rememberBarBackdrop
import com.miori.core.ui.effect.tabrow.AdaptiveTabRow
import com.miori.core.ui.layout.CoverGridDefaults
import com.miori.core.ui.layout.LocalCoverGridDensity
import com.miori.core.ui.layout.LocalWindowSizeTier
import com.miori.core.ui.layout.paneHorizontalPadding
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.webview.WebViewBroker
import com.miori.feature.browse.filter.FilterSheetOverlay
import com.miori.feature.browse.plugin.PluginAuthDialog
import com.miori.feature.browse.plugin.PluginSettingsDialog
import com.miori.feature.browse.resources.Res
import com.miori.feature.browse.resources.browse_back
import com.miori.feature.browse.resources.browse_channel_latest
import com.miori.feature.browse.resources.browse_channel_popular
import com.miori.feature.browse.resources.browse_filter_title
import com.miori.feature.browse.resources.browse_retry
import com.miori.feature.browse.resources.browse_search
import com.miori.feature.browse.resources.browse_source_account
import com.miori.feature.browse.resources.browse_source_clear_filters
import com.miori.feature.browse.resources.browse_source_empty_summary
import com.miori.feature.browse.resources.browse_source_empty_title
import com.miori.feature.browse.resources.browse_source_error_title
import com.miori.feature.browse.resources.browse_source_filter_empty_summary
import com.miori.feature.browse.resources.browse_source_load_next_page
import com.miori.feature.browse.resources.browse_source_logged_in
import com.miori.feature.browse.resources.browse_source_more
import com.miori.feature.browse.resources.browse_source_next_page_failed
import com.miori.feature.browse.resources.browse_source_refresh
import com.miori.feature.browse.resources.browse_source_refresh_failed
import com.miori.feature.browse.resources.browse_source_reload
import com.miori.feature.browse.resources.browse_source_search
import com.miori.feature.browse.resources.browse_source_search_hint
import com.miori.feature.browse.resources.browse_source_settings
import com.miori.feature.browse.resources.browse_source_sign_in
import com.miori.feature.browse.resources.browse_source_sign_in_again
import com.miori.feature.browse.resources.browse_source_subscribe
import com.miori.feature.browse.resources.browse_source_switch
import com.miori.feature.browse.resources.browse_source_unsubscribe
import com.miori.feature.browse.resources.browse_verify
import com.miori.plugin.engine.PluginManager
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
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
    useCompactBar: Boolean = false,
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
        useCompactBar = useCompactBar,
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
    useCompactBar: Boolean = false,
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
    val loadNextPageLabel = stringResource(Res.string.browse_source_load_next_page, state.page + 1)
    val nextPageErrorTitle = stringResource(Res.string.browse_source_next_page_failed)
    val nextPageRetryLabel = recoveryLabel(state.nextPageFailure)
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
    val selectedChannelTitle = state.selectedChannel.localizedTitle()
    val currentSubscription = remember(state.sourceId, state.selectedChannel, selectedChannelTitle) {
        when (val ch = state.selectedChannel) {
            DiscoveryChannel.Popular -> ExploreChannelSubscription(state.sourceId, "popular", selectedChannelTitle)
            DiscoveryChannel.Latest -> ExploreChannelSubscription(state.sourceId, "latest", selectedChannelTitle)
            is DiscoveryChannel.Feed -> ExploreChannelSubscription(state.sourceId, "feed:${ch.feed.id}", selectedChannelTitle)
            DiscoveryChannel.Search -> null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                AdaptiveTopAppBar(
                    title = sourceTitle,
                    useCompactBar = useCompactBar,
                    backdrop = backdrop,
                    blurStyle = blurStyle,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(imageVector = AppIcons.Back, contentDescription = stringResource(Res.string.browse_back))
                        }
                    },
                    actions = {
                        if (canSwitchSource) {
                            IconButton(onClick = { showSourceSwitcher = true }) {
                                Icon(
                                    imageVector = AppIcons.Channels,
                                    contentDescription = stringResource(Res.string.browse_source_switch),
                                )
                            }
                        }
                        IconButton(onClick = { searchExpanded = !searchExpanded }) {
                            Icon(
                                imageVector = if (searchExpanded) AppIcons.Close else AppIcons.Search,
                                contentDescription = stringResource(Res.string.browse_source_search),
                            )
                        }
                        if (activeFilterDefs.isNotEmpty()) {
                            Box(contentAlignment = Alignment.Center) {
                                IconButton(onClick = { onAction(SourceBrowseAction.OpenFilterSheet) }) {
                                    Icon(
                                        imageVector = AppIcons.Filter,
                                        contentDescription = stringResource(Res.string.browse_filter_title),
                                    )
                                }
                                if (state.activeFilterCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = AppSpacing.xs, end = AppSpacing.xs)
                                            .clip(RoundedCornerShape(AppRadius.badge))
                                            .background(MiuixTheme.colorScheme.primary)
                                            .padding(horizontal = AppSpacing.xs, vertical = AppSpacing.hairline),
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
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(
                                    imageVector = AppIcons.More,
                                    contentDescription = stringResource(Res.string.browse_source_more),
                                )
                            }
                            OverlayListPopup(
                                show = showMoreMenu,
                                alignment = PopupPositionProvider.Align.TopEnd,
                                onDismissRequest = { showMoreMenu = false },
                            ) {
                                val supportsAuth = state.manifest?.let {
                                    PluginCapability.AUTH in it.capabilities
                                } == true
                                val canSubscribeCurrent = currentSubscription != null &&
                                    onToggleSubscribeCurrentChannel != null
                                val options = buildList<Pair<String, () -> Unit>> {
                                    if (supportsAuth) {
                                        val authTitle = if (state.authState?.loggedIn == true) {
                                            val account = state.authState.displayName ?: stringResource(Res.string.browse_source_logged_in)
                                            stringResource(Res.string.browse_source_account, account)
                                        } else {
                                            stringResource(Res.string.browse_source_sign_in)
                                        }
                                        add(authTitle to { onAction(SourceBrowseAction.SetAuthDialog(true)) })
                                    }
                                    add(stringResource(Res.string.browse_source_settings) to { onAction(SourceBrowseAction.SetSettingsDialog(true)) })
                                    if (canSubscribeCurrent) {
                                        val subLabel = if (isCurrentChannelSubscribed) {
                                            stringResource(Res.string.browse_source_unsubscribe, selectedChannelTitle)
                                        } else {
                                            stringResource(Res.string.browse_source_subscribe, selectedChannelTitle)
                                        }
                                        add(
                                            subLabel to {
                                                currentSubscription?.let { sub ->
                                                    onToggleSubscribeCurrentChannel?.invoke(sub)
                                                }
                                            },
                                        )
                                    }
                                    add(stringResource(Res.string.browse_source_refresh) to { onAction(SourceBrowseAction.Refresh) })
                                }
                                ListPopupColumn {
                                    options.forEachIndexed { index, (label, onSelect) ->
                                        DropdownImpl(
                                            text = label,
                                            optionSize = options.size,
                                            isSelected = false,
                                            index = index,
                                            onSelectedIndexChange = {
                                                showMoreMenu = false
                                                onSelect()
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    },
                    bottomContent = if (searchExpanded) {
                        {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = AppSpacing.l, vertical = AppSpacing.compact),
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextField(
                                    value = state.searchQuery,
                                    onValueChange = { onAction(SourceBrowseAction.SearchQueryChanged(it)) },
                                    label = stringResource(Res.string.browse_source_search_hint),
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    text = stringResource(Res.string.browse_search),
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                    onClick = { onAction(SourceBrowseAction.SubmitSearch) },
                                )
                            }
                        }
                    } else {
                        null
                    },
                )
            },
        ) { innerPadding ->
            val combinedTop = innerPadding.calculateTopPadding()
            val combinedBottom = innerPadding.calculateBottomPadding()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                    .background(MiuixTheme.colorScheme.surface),
            ) {
                val tier = LocalWindowSizeTier.current
                val gridDensity = LocalCoverGridDensity.current
                val panePadding = tier.paneHorizontalPadding
                PullToRefresh(
                    isRefreshing = state.isLoading && state.items.isNotEmpty(),
                    onRefresh = { onAction(SourceBrowseAction.Refresh) },
                    contentPadding = PaddingValues(top = combinedTop, bottom = combinedBottom),
                ) {
                    LazyVerticalGrid(
                        columns = CoverGridDefaults.cells(tier, density = gridDensity),
                        state = gridState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentWidth(Alignment.CenterHorizontally)
                            .widthIn(max = AppContentWidth.wide)
                            .fillMaxSize()
                            .appVerticalScroll(scrollBehavior),
                        overscrollEffect = null,
                        contentPadding = PaddingValues(
                            start = panePadding,
                            end = panePadding,
                            top = combinedTop + AppSpacing.s,
                            bottom = combinedBottom + AppSpacing.xxl,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(CoverGridDefaults.horizontalGap(gridDensity)),
                        verticalArrangement = Arrangement.spacedBy(CoverGridDefaults.verticalGap(gridDensity)),
                    ) {
                        if (state.channels.size > 1) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "channels") {
                                val selectedIdx = state.channels.indexOf(state.selectedChannel).coerceAtLeast(0)
                                AdaptiveTabRow(
                                    tabs = state.channels.map { it.localizedTitle() },
                                    selectedTabIndex = selectedIdx,
                                    onTabSelected = { idx ->
                                        onAction(SourceBrowseAction.SelectChannel(state.channels[idx]))
                                    },
                                    contentPadding = AppSpacing.none,
                                )
                            }
                        }

                        when {
                            state.isLoading && state.items.isEmpty() -> {
                                items(12) {
                                    CoverCardSkeleton(coverAspectRatio = CoverGridDefaults.aspectRatio(gridDensity))
                                }
                            }

                            state.error != null && state.items.isEmpty() -> {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "error") {
                                    AppErrorState(
                                        title = stringResource(Res.string.browse_source_error_title),
                                        message = state.error,
                                        retryLabel = recoveryLabel(state.failure),
                                        onRetry = { onAction(recoveryAction(state.failure, SourceBrowseAction.Refresh)) },
                                    )
                                }
                            }

                            state.items.isEmpty() -> {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                                    AppEmptyState(
                                        title = stringResource(Res.string.browse_source_empty_title),
                                        description = if (state.searchQuery.isNotBlank() || state.activeFilterCount > 0) {
                                            stringResource(Res.string.browse_source_filter_empty_summary)
                                        } else {
                                            stringResource(Res.string.browse_source_empty_summary)
                                        },
                                        icon = AppIcons.Search,
                                        actionLabel = if (state.searchQuery.isNotBlank() || state.activeFilterCount > 0) {
                                            stringResource(Res.string.browse_source_clear_filters)
                                        } else {
                                            stringResource(Res.string.browse_source_reload)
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
                                        coverAspectRatio = CoverGridDefaults.aspectRatio(gridDensity),
                                        onClick = { onOpenDetail(media) },
                                    )
                                }

                                state.error?.let { error ->
                                    item(span = { GridItemSpan(maxLineSpan) }, key = "refresh-error") {
                                        AppErrorState(
                                            title = stringResource(Res.string.browse_source_refresh_failed),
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
                                            modifier = Modifier.fillMaxWidth().padding(vertical = AppSpacing.s),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            when {
                                                state.isLoadingMore -> InfiniteProgressIndicator()
                                                nextPageError != null -> AppErrorState(
                                                    title = nextPageErrorTitle,
                                                    message = nextPageError,
                                                    retryLabel = nextPageRetryLabel,
                                                    onRetry = {
                                                        onAction(recoveryAction(state.nextPageFailure, SourceBrowseAction.LoadNextPage))
                                                    },
                                                )
                                                else -> TextButton(
                                                    text = loadNextPageLabel,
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

            SourceSwitcherSheet(
                show = showSourceSwitcher,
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

            FilterSheetOverlay(
                show = state.showFilterSheet,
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
private fun DiscoveryChannel.localizedTitle(): String = when (this) {
    DiscoveryChannel.Popular -> stringResource(Res.string.browse_channel_popular)
    DiscoveryChannel.Latest -> stringResource(Res.string.browse_channel_latest)
    is DiscoveryChannel.Feed -> feed.title
    DiscoveryChannel.Search -> stringResource(Res.string.browse_search)
}

@Composable
private fun recoveryLabel(failure: SourceFailure?): String = when (failure) {
    SourceFailure.SIGN_IN_REQUIRED -> stringResource(Res.string.browse_source_sign_in_again)
    SourceFailure.CHALLENGE_REQUIRED -> stringResource(Res.string.browse_verify)
    else -> stringResource(Res.string.browse_retry)
}

private fun recoveryAction(failure: SourceFailure?, retry: SourceBrowseAction): SourceBrowseAction =
    if (failure == SourceFailure.SIGN_IN_REQUIRED) SourceBrowseAction.SetAuthDialog(true) else retry
