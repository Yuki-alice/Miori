package com.miori.shared

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isBackPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import coil3.compose.setSingletonImageLoaderFactory
import com.miori.core.database.PlatformDatabaseContext
import com.miori.core.database.repository.BottomNavLabelMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.PluginRepository
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.MediaType
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.network.PlatformNetworkContext
import com.miori.core.ui.components.AdaptiveTopAppBar
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.effect.BlurredFloatingNavigationBar
import com.miori.core.ui.effect.ContinuousGlassBottomBar
import com.miori.core.ui.effect.liquid.LiquidGlassNavigationBar
import com.miori.core.ui.effect.rememberBarBackdrop
import com.miori.core.ui.layout.shouldUseNavigationRail
import com.miori.core.ui.theme.AppRootTheme
import com.miori.core.webview.PlatformWebViewContext
import com.miori.core.webview.WebViewBroker
import com.miori.feature.browse.explore.ExploreAction
import com.miori.feature.browse.explore.ExploreScreen
import com.miori.feature.browse.explore.ExploreUiState
import com.miori.feature.browse.explore.ExploreViewModel
import com.miori.feature.browse.hub.BrowseHubAction
import com.miori.feature.browse.hub.BrowseHubDisplayMode
import com.miori.feature.browse.hub.BrowseHubScreen
import com.miori.feature.browse.hub.BrowseHubTab
import com.miori.feature.browse.hub.BrowseHubUiState
import com.miori.feature.browse.hub.BrowseHubViewModel
import com.miori.feature.browse.source.DiscoveryChannel
import com.miori.feature.browse.source.SourceBrowseScreen
import com.miori.feature.browse.source.SourceBrowseViewModel
import com.miori.feature.comic.local.LocalFileAccessor
import com.miori.feature.comic.local.PlatformFileContext
import com.miori.feature.comic.local.createComicImageLoader
import com.miori.feature.comic.reader.ComicReaderScreen
import com.miori.feature.comic.reader.ComicReaderViewModel
import com.miori.feature.novel.reader.NovelReaderScreen
import com.miori.feature.novel.reader.NovelReaderViewModel
import com.miori.plugin.engine.PluginManager
import com.miori.shared.categories.CategoriesScreen
import com.miori.shared.detail.ComicDetailScreen
import com.miori.shared.detail.ComicDetailViewModel
import com.miori.shared.di.ComicDetailRouteParams
import com.miori.shared.di.SourceBrowseRouteParams
import com.miori.shared.di.sharedAppModule
import com.miori.shared.downloads.DownloadsScreen
import com.miori.shared.history.HistoryScreen
import com.miori.shared.library.LibraryAction
import com.miori.shared.library.LibraryEffect
import com.miori.shared.library.LibraryScreen
import com.miori.shared.library.LibraryUiState
import com.miori.shared.library.LibraryViewModel
import com.miori.shared.profile.ProfileScreen
import com.miori.shared.settings.SettingsScreen
import com.miori.shared.shell.AppDestination
import com.miori.shared.shell.AppShellAction
import com.miori.shared.shell.AppShellState
import com.miori.shared.shell.AppShellViewModel
import com.miori.shared.shell.ShellRoute
import com.miori.shared.stats.ReadingStatsScreen
import com.miori.shared.stats.ReadingStatsViewModel
import com.miori.shared.storage.StorageScreen
import com.miori.shared.updates.UpdatesAction
import com.miori.shared.updates.UpdatesScreen
import com.miori.shared.updates.UpdatesUiState
import com.miori.shared.updates.UpdatesViewModel
import kotlinx.coroutines.flow.Flow
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinConfiguration
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarDisplayMode
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationItem
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Contacts
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.ListView
import top.yukonga.miuix.kmp.icon.extended.Recent
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun App(
    platformName: String,
    databaseContext: PlatformDatabaseContext,
    fileContext: PlatformFileContext,
    networkContext: PlatformNetworkContext,
    webViewContext: PlatformWebViewContext,
    onToggleFullscreen: (() -> Unit)? = null,
    onDarkThemeChanged: (Boolean) -> Unit = {},
    backHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit = { _, _ -> },
) {
    KoinApplication(
        configuration = koinConfiguration {
            modules(
                sharedAppModule(
                    platformName = platformName,
                    databaseContext = databaseContext,
                    fileContext = fileContext,
                    networkContext = networkContext,
                    webViewContext = webViewContext,
                ),
            )
        },
    ) {
        val fileAccessor: LocalFileAccessor = koinInject()
        val networkClient: ManagedNetworkClient = koinInject()
        val pluginManager: PluginManager = koinInject()
        val pluginRepository: PluginRepository = koinInject()
        val webViewBroker: WebViewBroker = koinInject()

        setSingletonImageLoaderFactory { context ->
            createComicImageLoader(context, fileAccessor, networkClient)
        }

        val shellVm: AppShellViewModel = koinViewModel()
        val libraryVm: LibraryViewModel = koinViewModel()
        val exploreVm: ExploreViewModel = koinViewModel()
        val updatesVm: UpdatesViewModel = koinViewModel()
        val browseHubVm: BrowseHubViewModel = koinViewModel()

        val shellState by shellVm.state.collectAsState()
        val libraryState by libraryVm.state.collectAsState()
        val exploreState by exploreVm.state.collectAsState()
        val updatesState by updatesVm.state.collectAsState()
        val browseHubState by browseHubVm.state.collectAsState()

        AppRootContent(
            shellState = shellState,
            libraryState = libraryState,
            libraryEffects = libraryVm.effects,
            exploreState = exploreState,
            updatesState = updatesState,
            browseHubState = browseHubState,
            pluginManager = pluginManager,
            pluginRepository = pluginRepository,
            networkClient = networkClient,
            webViewBroker = webViewBroker,
            onShellAction = shellVm::onAction,
            onLibraryAction = libraryVm::onAction,
            onExploreAction = exploreVm::onAction,
            onUpdatesAction = updatesVm::onAction,
            onBrowseHubAction = browseHubVm::onAction,
            onToggleFullscreen = onToggleFullscreen,
            onDarkThemeChanged = onDarkThemeChanged,
            backHandler = backHandler,
        )
    }
}

@Composable
private fun AppRootContent(
    shellState: AppShellState,
    libraryState: LibraryUiState,
    libraryEffects: Flow<LibraryEffect>,
    exploreState: ExploreUiState,
    updatesState: UpdatesUiState,
    browseHubState: BrowseHubUiState,
    pluginManager: PluginManager,
    pluginRepository: PluginRepository,
    networkClient: ManagedNetworkClient,
    webViewBroker: WebViewBroker,
    onShellAction: (AppShellAction) -> Unit,
    onLibraryAction: (LibraryAction) -> Unit,
    onExploreAction: (ExploreAction) -> Unit,
    onUpdatesAction: (UpdatesAction) -> Unit,
    onBrowseHubAction: (BrowseHubAction) -> Unit,
    onToggleFullscreen: (() -> Unit)? = null,
    onDarkThemeChanged: (Boolean) -> Unit = {},
    backHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit = { _, _ -> },
) {
    val settings = shellState.appSettings
    AppRootTheme(
        themeMode = settings.themeMode,
        accentPalette = settings.accentPalette,
        onDarkThemeChanged = onDarkThemeChanged,
    ) {
        backHandler(shellState.backStack.size > 1) {
            onShellAction(AppShellAction.NavigateBack)
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .pointerInput(shellState.backStack.size) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Press && event.buttons.isBackPressed &&
                                shellState.backStack.size > 1
                            ) {
                                onShellAction(AppShellAction.NavigateBack)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                },
        ) {
            val useRail = shouldUseNavigationRail(maxWidth, maxHeight)

            AnimatedContent(
                targetState = shellState.currentRoute,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "RootRouteHost",
            ) { route ->
                when (route) {
                    ShellRoute.MainTabs -> {
                        if (useRail) {
                            WideMainTabsShell(
                                shellState = shellState,
                                libraryState = libraryState,
                                libraryEffects = libraryEffects,
                                exploreState = exploreState,
                                onShellAction = onShellAction,
                                onLibraryAction = onLibraryAction,
                                onExploreAction = onExploreAction,
                            )
                        } else {
                            CompactMainTabsShell(
                                shellState = shellState,
                                libraryState = libraryState,
                                libraryEffects = libraryEffects,
                                exploreState = exploreState,
                                onShellAction = onShellAction,
                                onLibraryAction = onLibraryAction,
                                onExploreAction = onExploreAction,
                            )
                        }
                    }

                    is ShellRoute.SourceBrowse -> {
                        val browseKey = "source:${route.sourceId}:${route.initialQuery.orEmpty()}:${route.initialFilters.hashCode()}:${route.initialChannelKey.orEmpty()}"
                        val browseParams = SourceBrowseRouteParams(
                            sourceId = route.sourceId,
                            initialQuery = route.initialQuery,
                            initialFilters = route.initialFilters,
                            initialChannelKey = route.initialChannelKey,
                        )
                        val sourceVm: SourceBrowseViewModel = koinViewModel(
                            key = browseKey,
                            parameters = { parametersOf(browseParams) },
                        )
                        val sourceState by sourceVm.state.collectAsState()
                        val visibleSources = remember(shellState.installedPlugins, settings.showNsfw) {
                            shellState.installedPlugins.filter { plugin ->
                                plugin.enabled && (settings.showNsfw || !plugin.manifest.nsfw)
                            }
                        }
                        val currentChannelKey = when (val ch = sourceState.selectedChannel) {
                            DiscoveryChannel.Popular -> "popular"
                            DiscoveryChannel.Latest -> "latest"
                            is DiscoveryChannel.Feed -> "feed:${ch.feed.id}"
                            DiscoveryChannel.Search -> null
                        }
                        val isChannelSubscribed = currentChannelKey != null && settings.exploreSubscriptions.any {
                            it.sourceId == route.sourceId && it.channelKey == currentChannelKey
                        }
                        SourceBrowseScreen(
                            state = sourceState,
                            pluginManager = pluginManager,
                            pluginRepository = pluginRepository,
                            networkClient = networkClient,
                            webViewBroker = webViewBroker,
                            onAction = sourceVm::onAction,
                            onBack = { onShellAction(AppShellAction.NavigateBack) },
                            onOpenDetail = { item ->
                                onShellAction(AppShellAction.OpenRemoteDetail(route.sourceId, item.id, item.mediaType))
                            },
                            availableSources = visibleSources,
                            isCurrentChannelSubscribed = isChannelSubscribed,
                            blurStyle = settings.topBarBlurStyle,
                            onSwitchSource = { nextSourceId ->
                                onShellAction(AppShellAction.ReplaceSourceBrowse(nextSourceId))
                            },
                            onToggleSubscribeCurrentChannel = { subscription ->
                                onShellAction(AppShellAction.ToggleExploreChannelSubscription(subscription))
                            },
                        )
                    }

                    is ShellRoute.GlobalSearch -> {
                        LaunchedEffect(route.initialQuery) {
                            onBrowseHubAction(BrowseHubAction.SelectTab(BrowseHubTab.GLOBAL_SEARCH))
                            if (route.initialQuery.isNotBlank()) {
                                onBrowseHubAction(BrowseHubAction.UpdateGlobalQuery(route.initialQuery))
                            }
                        }
                        FullScreenSubPage(
                            title = "全局搜索",
                            useCompactBar = useRail,
                            blurStyle = settings.topBarBlurStyle,
                            onBack = { onShellAction(AppShellAction.NavigateBack) },
                        ) { pagePadding, pageBackdrop ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier)
                                    .background(MiuixTheme.colorScheme.surface),
                            ) {
                                BrowseHubScreen(
                                    state = browseHubState,
                                    contentPadding = pagePadding,
                                    pluginManager = pluginManager,
                                    pluginRepository = pluginRepository,
                                    networkClient = networkClient,
                                    webViewBroker = webViewBroker,
                                    onAction = onBrowseHubAction,
                                    onOpenSource = { sourceId, initialQuery ->
                                        onShellAction(AppShellAction.OpenSourceBrowse(sourceId, initialQuery))
                                    },
                                    onOpenRemoteDetail = { sourceId, item ->
                                        onShellAction(AppShellAction.OpenRemoteDetail(sourceId, item.id, item.mediaType))
                                    },
                                    displayMode = BrowseHubDisplayMode.SEARCH_ONLY,
                                )
                            }
                        }
                    }

                    ShellRoute.PluginRepos -> {
                        LaunchedEffect(Unit) {
                            if (browseHubState.selectedTab == BrowseHubTab.GLOBAL_SEARCH) {
                                onBrowseHubAction(BrowseHubAction.SelectTab(BrowseHubTab.SOURCES))
                            }
                        }
                        FullScreenSubPage(
                            title = "插件与仓库",
                            useCompactBar = useRail,
                            blurStyle = settings.topBarBlurStyle,
                            onBack = { onShellAction(AppShellAction.NavigateBack) },
                        ) { pagePadding, pageBackdrop ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier)
                                    .background(MiuixTheme.colorScheme.surface),
                            ) {
                                BrowseHubScreen(
                                    state = browseHubState,
                                    contentPadding = pagePadding,
                                    pluginManager = pluginManager,
                                    pluginRepository = pluginRepository,
                                    networkClient = networkClient,
                                    webViewBroker = webViewBroker,
                                    onAction = onBrowseHubAction,
                                    onOpenSource = { sourceId, initialQuery ->
                                        onShellAction(AppShellAction.OpenSourceBrowse(sourceId, initialQuery))
                                    },
                                    onOpenRemoteDetail = { sourceId, item ->
                                        onShellAction(AppShellAction.OpenRemoteDetail(sourceId, item.id, item.mediaType))
                                    },
                                    displayMode = BrowseHubDisplayMode.PLUGINS_AND_REPOS,
                                )
                            }
                        }
                    }

                    ShellRoute.ReadingStats -> {
                        val statsVm: ReadingStatsViewModel = koinViewModel()
                        val statsState by statsVm.state.collectAsState()
                        FullScreenSubPage(
                            title = "阅读统计",
                            useCompactBar = useRail,
                            blurStyle = settings.topBarBlurStyle,
                            onBack = { onShellAction(AppShellAction.NavigateBack) },
                        ) { pagePadding, pageBackdrop ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier)
                                    .background(MiuixTheme.colorScheme.surface),
                            ) {
                                ReadingStatsScreen(
                                    state = statsState,
                                    contentPadding = pagePadding,
                                    onAction = statsVm::onAction,
                                    onOpenDetail = { mediaId ->
                                        onShellAction(AppShellAction.OpenComicDetail(mediaId))
                                    },
                                )
                            }
                        }
                    }

                    ShellRoute.History -> {
                        FullScreenSubPage(
                            title = "观看历史",
                            useCompactBar = useRail,
                            blurStyle = settings.topBarBlurStyle,
                            onBack = { onShellAction(AppShellAction.NavigateBack) },
                        ) { pagePadding, pageBackdrop ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier)
                                    .background(MiuixTheme.colorScheme.surface),
                            ) {
                                HistoryScreen(
                                    history = shellState.history,
                                    contentPadding = pagePadding,
                                    onResumeChapter = { mediaId, chapterId, mediaType ->
                                        if (mediaType == MediaType.NOVEL) {
                                            onShellAction(AppShellAction.OpenNovelReader(mediaId, chapterId))
                                        } else {
                                            onShellAction(AppShellAction.OpenComicReader(mediaId, chapterId))
                                        }
                                    },
                                    onOpenDetail = { mediaId ->
                                        onShellAction(AppShellAction.OpenComicDetail(mediaId))
                                    },
                                    onRemoveItem = { mediaId ->
                                        onShellAction(AppShellAction.RemoveHistory(mediaId))
                                    },
                                    onClearAll = { onShellAction(AppShellAction.ClearHistory) },
                                )
                            }
                        }
                    }

                    ShellRoute.Updates -> {
                        FullScreenSubPage(
                            title = "追更动态",
                            useCompactBar = useRail,
                            blurStyle = settings.topBarBlurStyle,
                            onBack = { onShellAction(AppShellAction.NavigateBack) },
                        ) { pagePadding, pageBackdrop ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier)
                                    .background(MiuixTheme.colorScheme.surface),
                            ) {
                                UpdatesScreen(
                                    state = updatesState,
                                    contentPadding = pagePadding,
                                    onAction = onUpdatesAction,
                                    onReadChapter = { mediaId, chapterId, mediaType ->
                                        if (mediaType == MediaType.NOVEL) {
                                            onShellAction(AppShellAction.OpenNovelReader(mediaId, chapterId))
                                        } else {
                                            onShellAction(AppShellAction.OpenComicReader(mediaId, chapterId))
                                        }
                                    },
                                    onOpenDetail = { mediaId ->
                                        onShellAction(AppShellAction.OpenComicDetail(mediaId))
                                    },
                                )
                            }
                        }
                    }

                    ShellRoute.Downloads -> {
                        FullScreenSubPage(
                            title = "离线下载",
                            useCompactBar = useRail,
                            blurStyle = settings.topBarBlurStyle,
                            onBack = { onShellAction(AppShellAction.NavigateBack) },
                        ) { pagePadding, pageBackdrop ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier)
                                    .background(MiuixTheme.colorScheme.surface),
                            ) {
                                DownloadsScreen(
                                    updatesState = updatesState,
                                    cacheSummary = shellState.downloadCacheSummary,
                                    contentPadding = pagePadding,
                                    onAction = onUpdatesAction,
                                    onOpenDetail = { mediaId ->
                                        onShellAction(AppShellAction.OpenComicDetail(mediaId))
                                    },
                                    onClearAll = { onShellAction(AppShellAction.ClearDownloadCache) },
                                )
                            }
                        }
                    }

                    ShellRoute.Categories -> {
                        FullScreenSubPage(
                            title = "分类管理",
                            useCompactBar = useRail,
                            blurStyle = settings.topBarBlurStyle,
                            onBack = { onShellAction(AppShellAction.NavigateBack) },
                        ) { pagePadding, pageBackdrop ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier)
                                    .background(MiuixTheme.colorScheme.surface),
                            ) {
                                CategoriesScreen(
                                    libraryState = libraryState,
                                    contentPadding = pagePadding,
                                    onAction = onLibraryAction,
                                )
                            }
                        }
                    }

                    ShellRoute.Storage -> {
                        FullScreenSubPage(
                            title = "数据存储",
                            useCompactBar = useRail,
                            blurStyle = settings.topBarBlurStyle,
                            onBack = { onShellAction(AppShellAction.NavigateBack) },
                        ) { pagePadding, pageBackdrop ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier)
                                    .background(MiuixTheme.colorScheme.surface),
                            ) {
                                StorageScreen(
                                    appSettings = shellState.appSettings,
                                    roots = libraryState.roots,
                                    cacheSummary = shellState.downloadCacheSummary,
                                    contentPadding = pagePadding,
                                    onLibraryAction = onLibraryAction,
                                    onToggleAutoDeleteReadCache = { enabled ->
                                        onShellAction(AppShellAction.SetAutoDeleteReadCache(enabled))
                                    },
                                    onSelectCacheLimitMb = { limitMb ->
                                        onShellAction(AppShellAction.SetCacheLimitMb(limitMb))
                                    },
                                    onClearCache = { onShellAction(AppShellAction.ClearDownloadCache) },
                                )
                            }
                        }
                    }

                    ShellRoute.Settings -> {
                        FullScreenSubPage(
                            title = "设置",
                            useCompactBar = useRail,
                            blurStyle = settings.topBarBlurStyle,
                            onBack = { onShellAction(AppShellAction.NavigateBack) },
                        ) { pagePadding, pageBackdrop ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier)
                                    .background(MiuixTheme.colorScheme.surface),
                            ) {
                                SettingsScreen(
                                    appSettings = shellState.appSettings,
                                    roots = libraryState.roots,
                                    globalPrefs = shellState.globalReaderPrefs,
                                    globalNovelPrefs = shellState.globalNovelPrefs,
                                    downloadCacheSummary = shellState.downloadCacheSummary,
                                    contentPadding = pagePadding,
                                    onSelectThemeMode = { mode -> onShellAction(AppShellAction.SetThemeMode(mode)) },
                                    onToggleIncognito = { enabled -> onShellAction(AppShellAction.SetIncognitoMode(enabled)) },
                                    onToggleShowNsfw = { enabled -> onShellAction(AppShellAction.SetShowNsfw(enabled)) },
                                    onUpdateAutoDownload = { enabled, wifiOnly ->
                                        onShellAction(AppShellAction.UpdateAutoDownload(enabled, wifiOnly))
                                    },
                                    onToggleAutoDeleteReadCache = { enabled ->
                                        onShellAction(AppShellAction.SetAutoDeleteReadCache(enabled))
                                    },
                                    onSelectCacheLimitMb = { limitMb ->
                                        onShellAction(AppShellAction.SetCacheLimitMb(limitMb))
                                    },
                                    onDeleteRoot = { rootId -> onLibraryAction(LibraryAction.DeleteRoot(rootId)) },
                                    onUpdateGlobalPrefs = { prefs ->
                                        onShellAction(AppShellAction.UpdateGlobalReaderPrefs(prefs))
                                    },
                                    onUpdateGlobalNovelPrefs = { prefs ->
                                        onShellAction(AppShellAction.UpdateGlobalNovelPrefs(prefs))
                                    },
                                    onClearDownloadCache = { onShellAction(AppShellAction.ClearDownloadCache) },
                                    onSelectAccentPalette = { palette ->
                                        onShellAction(AppShellAction.SetAccentPalette(palette))
                                    },
                                    onSelectTopBarBlurStyle = { style ->
                                        onShellAction(AppShellAction.SetTopBarBlurStyle(style))
                                    },
                                    onSelectBottomNavStyle = { navStyle ->
                                        onShellAction(AppShellAction.SetBottomNavStyle(navStyle))
                                    },
                                    onSelectBottomNavLabelMode = { mode ->
                                        onShellAction(AppShellAction.SetBottomNavLabelMode(mode))
                                    },
                                )
                            }
                        }
                    }

                    is ShellRoute.ComicDetail -> {
                        val detailKey = "detail:${route.mediaId.orEmpty()}:${route.sourceId.orEmpty()}:${route.externalId.orEmpty()}"
                        val detailParams = ComicDetailRouteParams(
                            mediaId = route.mediaId,
                            sourceId = route.sourceId,
                            externalId = route.externalId,
                            mediaType = route.mediaType,
                        )
                        val detailVm: ComicDetailViewModel = koinViewModel(
                            key = detailKey,
                            parameters = { parametersOf(detailParams) },
                        )
                        val detailState by detailVm.state.collectAsState()
                        ComicDetailScreen(
                            state = detailState,
                            effects = detailVm.effects,
                            onAction = detailVm::onAction,
                            onBack = { onShellAction(AppShellAction.NavigateBack) },
                            onReadChapter = { mediaId, chapterId ->
                                val targetType = detailState.media?.mediaType ?: route.mediaType
                                if (targetType == MediaType.NOVEL) {
                                    onShellAction(AppShellAction.OpenNovelReader(mediaId, chapterId))
                                } else {
                                    onShellAction(AppShellAction.OpenComicReader(mediaId, chapterId))
                                }
                            },
                            onOpenTagSearch = { sourceId, query, filters ->
                                onShellAction(AppShellAction.OpenSourceBrowse(sourceId, query, filters))
                            },
                            onOpenRecommendation = { sourceId, item ->
                                onShellAction(AppShellAction.OpenRemoteDetail(sourceId, item.id, item.mediaType))
                            },
                            blurStyle = settings.topBarBlurStyle,
                        )
                    }

                    is ShellRoute.ComicReader -> {
                        val readerVm: ComicReaderViewModel = koinViewModel(
                            key = "reader:${route.mediaId}:${route.chapterId}",
                            parameters = { parametersOf(route.mediaId, route.chapterId) },
                        )
                        val readerState by readerVm.state.collectAsState()
                        ComicReaderScreen(
                            state = readerState,
                            effects = readerVm.effects,
                            onAction = readerVm::onAction,
                            onBack = { onShellAction(AppShellAction.NavigateBack) },
                            onToggleFullscreen = onToggleFullscreen,
                            blurStyle = settings.topBarBlurStyle,
                        )
                    }

                    is ShellRoute.NovelReader -> {
                        val novelVm: NovelReaderViewModel = koinViewModel(
                            key = "novel:${route.mediaId}:${route.chapterId}",
                            parameters = { parametersOf(route.mediaId, route.chapterId) },
                        )
                        val novelState by novelVm.state.collectAsState()
                        NovelReaderScreen(
                            state = novelState,
                            effects = novelVm.effects,
                            onAction = novelVm::onAction,
                            onBack = { onShellAction(AppShellAction.NavigateBack) },
                            onToggleFullscreen = onToggleFullscreen,
                            blurStyle = settings.topBarBlurStyle,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactMainTabsShell(
    shellState: AppShellState,
    libraryState: LibraryUiState,
    libraryEffects: Flow<LibraryEffect>,
    exploreState: ExploreUiState,
    onShellAction: (AppShellAction) -> Unit,
    onLibraryAction: (LibraryAction) -> Unit,
    onExploreAction: (ExploreAction) -> Unit,
) {
    val settings = shellState.appSettings
    val blurStyle = settings.topBarBlurStyle
    val needsBackdrop = blurStyle != TopBarBlurStyle.OFF || settings.bottomNavStyle != BottomNavStyle.DOCKED
    val sharedBackdrop = rememberBarBackdrop(enabled = needsBackdrop)

    Scaffold(
        bottomBar = {
            when (settings.bottomNavStyle) {
                BottomNavStyle.DOCKED -> {
                    val displayMode = when (settings.bottomNavLabelMode) {
                        BottomNavLabelMode.ICON_AND_TEXT -> NavigationBarDisplayMode.IconAndText
                        BottomNavLabelMode.SELECTED_ONLY -> NavigationBarDisplayMode.IconWithSelectedLabel
                        BottomNavLabelMode.ICON_ONLY -> NavigationBarDisplayMode.IconOnly
                    }
                    ContinuousGlassBottomBar(
                        backdrop = sharedBackdrop,
                        style = blurStyle,
                    ) {
                        NavigationBar(
                            color = Color.Transparent,
                            showDivider = blurStyle == TopBarBlurStyle.OFF,
                            mode = displayMode,
                        ) {
                            AppDestination.entries.forEach { dest ->
                                NavigationBarItem(
                                    selected = shellState.selectedDestination == dest,
                                    onClick = { onShellAction(AppShellAction.SelectDestination(dest)) },
                                    icon = dest.icon(),
                                    label = dest.title,
                                )
                            }
                        }
                    }
                }

                BottomNavStyle.FLOATING_MIUIX -> {
                    BlurredFloatingNavigationBar(backdrop = sharedBackdrop) {
                        AppDestination.entries.forEach { dest ->
                            FloatingNavigationBarItem(
                                selected = shellState.selectedDestination == dest,
                                onClick = { onShellAction(AppShellAction.SelectDestination(dest)) },
                                icon = dest.icon(),
                                label = dest.title,
                            )
                        }
                    }
                }

                BottomNavStyle.FLOATING_LIQUID_GLASS -> {
                    val navItems = remember {
                        AppDestination.entries.map { dest -> NavigationItem(label = dest.title, icon = dest.icon()) }
                    }
                    LiquidGlassNavigationBar(
                        items = navItems,
                        selectedIndex = shellState.selectedDestination.ordinal,
                        onItemClick = { index ->
                            onShellAction(AppShellAction.SelectDestination(AppDestination.entries[index]))
                        },
                        backdrop = sharedBackdrop,
                        isBlurActive = sharedBackdrop != null && blurStyle != TopBarBlurStyle.OFF,
                        labelMode = settings.bottomNavLabelMode,
                    )
                }
            }
        },
    ) { shellPadding ->
        L1DestinationContent(
            shellState = shellState,
            libraryState = libraryState,
            libraryEffects = libraryEffects,
            exploreState = exploreState,
            useCompactBar = false,
            backdrop = sharedBackdrop,
            blurStyle = blurStyle,
            contentPadding = PaddingValues(bottom = shellPadding.calculateBottomPadding()),
            onShellAction = onShellAction,
            onLibraryAction = onLibraryAction,
            onExploreAction = onExploreAction,
        )
    }
}

@Composable
private fun WideMainTabsShell(
    shellState: AppShellState,
    libraryState: LibraryUiState,
    libraryEffects: Flow<LibraryEffect>,
    exploreState: ExploreUiState,
    onShellAction: (AppShellAction) -> Unit,
    onLibraryAction: (LibraryAction) -> Unit,
    onExploreAction: (ExploreAction) -> Unit,
) {
    val blurStyle = shellState.appSettings.topBarBlurStyle
    val sharedBackdrop = rememberBarBackdrop(enabled = blurStyle != TopBarBlurStyle.OFF)

    Row(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .background(MiuixTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(80.dp)
                    .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Start + WindowInsetsSides.Bottom))
                    .selectableGroup()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppDestination.entries.forEach { dest ->
                    NavigationRailItem(
                        selected = shellState.selectedDestination == dest,
                        onClick = { onShellAction(AppShellAction.SelectDestination(dest)) },
                        icon = dest.icon(),
                        label = dest.title,
                    )
                }
                Spacer(Modifier.weight(1f))
                NavigationRailItem(
                    selected = false,
                    onClick = { onShellAction(AppShellAction.OpenSettings) },
                    icon = MiuixIcons.Settings,
                    label = "设置",
                )
            }
            VerticalDivider()
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            L1DestinationContent(
                shellState = shellState,
                libraryState = libraryState,
                libraryEffects = libraryEffects,
                exploreState = exploreState,
                useCompactBar = true,
                backdrop = sharedBackdrop,
                blurStyle = blurStyle,
                contentPadding = PaddingValues(0.dp),
                onShellAction = onShellAction,
                onLibraryAction = onLibraryAction,
                onExploreAction = onExploreAction,
            )
        }
    }
}

@Composable
private fun L1DestinationContent(
    shellState: AppShellState,
    libraryState: LibraryUiState,
    libraryEffects: Flow<LibraryEffect>,
    exploreState: ExploreUiState,
    useCompactBar: Boolean,
    backdrop: LayerBackdrop?,
    blurStyle: TopBarBlurStyle,
    contentPadding: PaddingValues,
    onShellAction: (AppShellAction) -> Unit,
    onLibraryAction: (LibraryAction) -> Unit,
    onExploreAction: (ExploreAction) -> Unit,
) {
    when (shellState.selectedDestination) {
        AppDestination.LIBRARY -> {
            LibraryScreen(
                state = libraryState,
                effects = libraryEffects,
                contentPadding = contentPadding,
                useCompactBar = useCompactBar,
                backdrop = backdrop,
                blurStyle = blurStyle,
                onAction = onLibraryAction,
                onOpenComic = { mediaId ->
                    onShellAction(AppShellAction.OpenComicDetail(mediaId))
                },
            )
        }

        AppDestination.EXPLORE -> {
            ExploreScreen(
                state = exploreState,
                contentPadding = contentPadding,
                useCompactBar = useCompactBar,
                backdrop = backdrop,
                blurStyle = blurStyle,
                onAction = onExploreAction,
                onOpenGlobalSearch = {
                    onShellAction(AppShellAction.OpenGlobalSearch())
                },
                onOpenPluginRepos = {
                    onShellAction(AppShellAction.OpenPluginRepos)
                },
                onOpenSource = { sourceId, channelKey ->
                    onShellAction(AppShellAction.OpenSourceBrowse(sourceId = sourceId, initialChannelKey = channelKey))
                },
                onOpenRemoteDetail = { sourceId, item ->
                    onShellAction(AppShellAction.OpenRemoteDetail(sourceId, item.id, item.mediaType))
                },
            )
        }

        AppDestination.PROFILE -> {
            ProfileScreen(
                platformName = shellState.platformName,
                incognitoMode = shellState.appSettings.incognitoMode,
                overview = shellState.libraryOverview,
                todayReadingSeconds = shellState.todayReadingSeconds,
                historyCount = shellState.history.size,
                categoriesCount = libraryState.categories.size,
                pluginsCount = shellState.installedPlugins.size,
                rootsCount = libraryState.roots.size,
                cacheSummary = shellState.downloadCacheSummary,
                contentPadding = contentPadding,
                useCompactBar = useCompactBar,
                backdrop = backdrop,
                blurStyle = blurStyle,
                onOpenReadingStats = { onShellAction(AppShellAction.OpenReadingStats) },
                onOpenHistory = { onShellAction(AppShellAction.OpenHistory) },
                onOpenUpdates = { onShellAction(AppShellAction.OpenUpdates) },
                onOpenDownloads = { onShellAction(AppShellAction.OpenDownloads) },
                onOpenCategories = { onShellAction(AppShellAction.OpenCategories) },
                onOpenPlugins = { onShellAction(AppShellAction.OpenPluginRepos) },
                onOpenStorage = { onShellAction(AppShellAction.OpenStorage) },
                onOpenSettings = { onShellAction(AppShellAction.OpenSettings) },
            )
        }
    }
}

@Composable
private fun FullScreenSubPage(
    title: String,
    useCompactBar: Boolean,
    blurStyle: TopBarBlurStyle,
    onBack: () -> Unit,
    content: @Composable (PaddingValues, LayerBackdrop?) -> Unit,
) {
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = MiuixScrollBehavior(topBarState)
    val backdrop = rememberBarBackdrop(enabled = blurStyle != TopBarBlurStyle.OFF)
    Scaffold(
        topBar = {
            AdaptiveTopAppBar(
                title = title,
                useCompactBar = useCompactBar,
                backdrop = backdrop,
                blurStyle = blurStyle,
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = MiuixIcons.Back, contentDescription = "返回")
                    }
                },
            )
        },
    ) { pagePadding ->
        content(pagePadding, backdrop)
    }
}

private fun AppDestination.icon(): ImageVector = when (this) {
    AppDestination.LIBRARY -> AppIcons.LibraryBookshelf
    AppDestination.EXPLORE -> MiuixIcons.Home
    AppDestination.PROFILE -> MiuixIcons.Contacts
}
