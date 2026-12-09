package com.miori.shared.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.miori.core.database.repository.ChapterDownloadRecord
import com.miori.core.database.repository.PluginRepository
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.MediaType
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.webview.WebViewBroker
import com.miori.feature.browse.explore.ExploreAction
import com.miori.feature.browse.explore.ExploreUiState
import com.miori.feature.browse.hub.BrowseHubAction
import com.miori.feature.browse.hub.BrowseHubDisplayMode
import com.miori.feature.browse.hub.BrowseHubScreen
import com.miori.feature.browse.hub.BrowseHubTab
import com.miori.feature.browse.hub.BrowseHubUiState
import com.miori.feature.browse.hub.pluginManagementTitle
import com.miori.feature.browse.source.DiscoveryChannel
import com.miori.feature.browse.source.SourceBrowseScreen
import com.miori.feature.browse.source.SourceBrowseViewModel
import com.miori.feature.comic.reader.ComicReaderScreen
import com.miori.feature.comic.reader.ComicReaderViewModel
import com.miori.feature.novel.reader.NovelReaderScreen
import com.miori.feature.novel.reader.NovelReaderViewModel
import com.miori.plugin.engine.PluginManager
import com.miori.shared.FullScreenSubPage
import com.miori.shared.MainTabsShell
import com.miori.shared.categories.CategoriesScreen
import com.miori.shared.detail.ComicDetailAction
import com.miori.shared.detail.ComicDetailScreen
import com.miori.shared.detail.ComicDetailViewModel
import com.miori.shared.di.ComicDetailRouteParams
import com.miori.shared.di.SourceBrowseRouteParams
import com.miori.shared.downloads.DownloadsScreen
import com.miori.shared.history.HistoryScreen
import com.miori.shared.library.LibraryAction
import com.miori.shared.library.LibraryEffect
import com.miori.shared.library.LibraryUiState
import com.miori.shared.resources.Res
import com.miori.shared.resources.about_third_party_licenses
import com.miori.shared.resources.shell_categories
import com.miori.shared.resources.shell_downloads
import com.miori.shared.resources.shell_history
import com.miori.shared.resources.shell_plugin_repositories
import com.miori.shared.resources.shell_reading_stats
import com.miori.shared.resources.shell_search
import com.miori.shared.resources.shell_storage
import com.miori.shared.resources.shell_updates
import com.miori.shared.settings.AboutLibrariesScreen
import com.miori.shared.settings.AboutPage
import com.miori.shared.settings.SettingsCategory
import com.miori.shared.settings.SettingsScreen
import com.miori.shared.settings.SettingsSubPageScreen
import com.miori.shared.settings.localizedTitle
import com.miori.shared.stats.ReadingStatsScreen
import com.miori.shared.stats.ReadingStatsViewModel
import com.miori.shared.stats.TrackReaderDuration
import com.miori.shared.storage.StorageScreen
import com.miori.shared.updates.UpdatesAction
import com.miori.shared.updates.UpdatesScreen
import com.miori.shared.updates.UpdatesUiState
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ShellDestinationContent(
    entry: ShellEntry,
    isActive: Boolean,
    useRail: Boolean,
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
    onToggleFullscreen: (() -> Unit)?,
    onSignIn: (sourceId: String, retry: () -> Unit) -> Unit,
) {
    val settings = shellState.appSettings
    val onBack = { onShellAction(AppShellAction.NavigateBack) }
    val signInToRetryDownload: (ChapterDownloadRecord) -> Unit = { task ->
        onSignIn(task.sourceId) {
            onUpdatesAction(UpdatesAction.DownloadChapter(task.mediaId, task.chapterId))
        }
    }

    when (val route = entry.route) {
        ShellRoute.MainTabs -> {
            MainTabsShell(
                useRail = useRail,
                shellState = shellState,
                libraryState = libraryState,
                libraryEffects = libraryEffects,
                exploreState = exploreState,
                onShellAction = onShellAction,
                onLibraryAction = onLibraryAction,
                onExploreAction = onExploreAction,
                onSignInSource = onSignIn,
            )
        }

        is ShellRoute.SourceBrowse -> {
            val browseParams = SourceBrowseRouteParams(
                sourceId = route.sourceId,
                initialQuery = route.initialQuery,
                initialFilters = route.initialFilters,
                initialChannelKey = route.initialChannelKey,
            )
            val sourceVm: SourceBrowseViewModel = koinViewModel(
                parameters = { parametersOf(browseParams) },
            )
            val sourceState by sourceVm.state.collectAsStateWithLifecycle()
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
                onBack = onBack,
                onOpenDetail = { item ->
                    onShellAction(AppShellAction.OpenRemoteDetail(route.sourceId, item.id, item.mediaType))
                },
                availableSources = visibleSources,
                isCurrentChannelSubscribed = isChannelSubscribed,
                useCompactBar = useRail,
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
            ShellSubPage(stringResource(Res.string.shell_search), useRail, settings.topBarBlurStyle, onBack) { pagePadding, scrollBehavior ->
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
                    scrollBehavior = scrollBehavior,
                )
            }
        }

        ShellRoute.PluginRepos, is ShellRoute.PluginPage -> {
            val managementPage = (route as? ShellRoute.PluginPage)?.page
            LaunchedEffect(Unit) {
                if (managementPage == null && browseHubState.selectedTab == BrowseHubTab.GLOBAL_SEARCH) {
                    onBrowseHubAction(BrowseHubAction.SelectTab(BrowseHubTab.SOURCES))
                }
            }
            val title = managementPage?.let { pluginManagementTitle(it, browseHubState) }
                ?: stringResource(Res.string.shell_plugin_repositories)
            ShellSubPage(title, useRail, settings.topBarBlurStyle, onBack) { pagePadding, scrollBehavior ->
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
                    scrollBehavior = scrollBehavior,
                    managementPage = managementPage,
                    onOpenManagementPage = { onShellAction(AppShellAction.OpenPluginPage(it)) },
                    isActive = isActive,
                )
            }
        }

        ShellRoute.ReadingStats -> {
            val statsVm: ReadingStatsViewModel = koinViewModel()
            val statsState by statsVm.state.collectAsStateWithLifecycle()
            ShellSubPage(stringResource(Res.string.shell_reading_stats), useRail, settings.topBarBlurStyle, onBack) { pagePadding, scrollBehavior ->
                ReadingStatsScreen(
                    state = statsState,
                    contentPadding = pagePadding,
                    onAction = statsVm::onAction,
                    onOpenDetail = { mediaId ->
                        onShellAction(AppShellAction.OpenComicDetail(mediaId))
                    },
                    scrollBehavior = scrollBehavior,
                )
            }
        }

        ShellRoute.History -> {
            ShellSubPage(stringResource(Res.string.shell_history), useRail, settings.topBarBlurStyle, onBack) { pagePadding, scrollBehavior ->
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
                    scrollBehavior = scrollBehavior,
                )
            }
        }

        ShellRoute.Updates -> {
            ShellSubPage(stringResource(Res.string.shell_updates), useRail, settings.topBarBlurStyle, onBack) { pagePadding, scrollBehavior ->
                UpdatesScreen(
                    state = updatesState,
                    contentPadding = pagePadding,
                    onAction = onUpdatesAction,
                    onSignIn = signInToRetryDownload,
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
                    scrollBehavior = scrollBehavior,
                )
            }
        }

        ShellRoute.Downloads -> {
            ShellSubPage(stringResource(Res.string.shell_downloads), useRail, settings.topBarBlurStyle, onBack) { pagePadding, scrollBehavior ->
                DownloadsScreen(
                    updatesState = updatesState,
                    cacheSummary = shellState.downloadCacheSummary,
                    contentPadding = pagePadding,
                    onAction = onUpdatesAction,
                    onSignIn = signInToRetryDownload,
                    onOpenDetail = { mediaId ->
                        onShellAction(AppShellAction.OpenComicDetail(mediaId))
                    },
                    onClearAll = { onShellAction(AppShellAction.ClearDownloadCache) },
                    scrollBehavior = scrollBehavior,
                )
            }
        }

        ShellRoute.Categories -> {
            ShellSubPage(stringResource(Res.string.shell_categories), useRail, settings.topBarBlurStyle, onBack) { pagePadding, scrollBehavior ->
                CategoriesScreen(
                    libraryState = libraryState,
                    contentPadding = pagePadding,
                    onAction = onLibraryAction,
                    scrollBehavior = scrollBehavior,
                )
            }
        }

        ShellRoute.Storage -> {
            ShellSubPage(stringResource(Res.string.shell_storage), useRail, settings.topBarBlurStyle, onBack) { pagePadding, scrollBehavior ->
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
                    scrollBehavior = scrollBehavior,
                )
            }
        }

        ShellRoute.Settings -> {
            SettingsScreen(
                appSettings = shellState.appSettings,
                globalPrefs = shellState.globalReaderPrefs,
                globalNovelPrefs = shellState.globalNovelPrefs,
                downloadCacheSummary = shellState.downloadCacheSummary,
                onOpenCategory = { category ->
                    onShellAction(AppShellAction.OpenSettingsCategory(category))
                },
                onSelectThemeMode = { mode -> onShellAction(AppShellAction.SetThemeMode(mode)) },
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
                onUpdateGlobalPrefs = { prefs ->
                    onShellAction(AppShellAction.UpdateGlobalReaderPrefs(prefs))
                },
                onUpdateGlobalNovelPrefs = { prefs ->
                    onShellAction(AppShellAction.UpdateGlobalNovelPrefs(prefs))
                },
                onUpdateAutoDownload = { enabled, wifiOnly ->
                    onShellAction(AppShellAction.UpdateAutoDownload(enabled, wifiOnly))
                },
                onToggleIncognito = { enabled -> onShellAction(AppShellAction.SetIncognitoMode(enabled)) },
                onToggleShowNsfw = { enabled -> onShellAction(AppShellAction.SetShowNsfw(enabled)) },
                onOpenStorage = { onShellAction(AppShellAction.OpenStorage) },
                onOpenLicenses = { onShellAction(AppShellAction.OpenAboutLicenses) },
                onBack = onBack,
                useCompactBar = useRail,
            )
        }

        is ShellRoute.SettingsDetail -> {
            if (route.category == SettingsCategory.ABOUT) {
                AboutPage(
                    blurStyle = settings.topBarBlurStyle,
                    onBack = onBack,
                    onOpenLicenses = { onShellAction(AppShellAction.OpenAboutLicenses) },
                )
            } else ShellSubPage(route.category.localizedTitle, useRail, settings.topBarBlurStyle, onBack) { pagePadding, scrollBehavior ->
                SettingsSubPageScreen(
                    category = route.category,
                    appSettings = shellState.appSettings,
                    globalPrefs = shellState.globalReaderPrefs,
                    globalNovelPrefs = shellState.globalNovelPrefs,
                    downloadCacheSummary = shellState.downloadCacheSummary,
                    contentPadding = pagePadding,
                    onSelectThemeMode = { mode -> onShellAction(AppShellAction.SetThemeMode(mode)) },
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
                    onUpdateGlobalPrefs = { prefs ->
                        onShellAction(AppShellAction.UpdateGlobalReaderPrefs(prefs))
                    },
                    onUpdateGlobalNovelPrefs = { prefs ->
                        onShellAction(AppShellAction.UpdateGlobalNovelPrefs(prefs))
                    },
                    onUpdateAutoDownload = { enabled, wifiOnly ->
                        onShellAction(AppShellAction.UpdateAutoDownload(enabled, wifiOnly))
                    },
                    onToggleIncognito = { enabled -> onShellAction(AppShellAction.SetIncognitoMode(enabled)) },
                    onToggleShowNsfw = { enabled -> onShellAction(AppShellAction.SetShowNsfw(enabled)) },
                    onOpenStorage = { onShellAction(AppShellAction.OpenStorage) },
                    scrollBehavior = scrollBehavior,
                )
            }
        }

        ShellRoute.AboutLicenses -> {
            ShellSubPage(stringResource(Res.string.about_third_party_licenses), useRail, settings.topBarBlurStyle, onBack) { pagePadding, scrollBehavior ->
                AboutLibrariesScreen(contentPadding = pagePadding, scrollBehavior = scrollBehavior)
            }
        }

        is ShellRoute.ComicDetail -> {
            val detailParams = ComicDetailRouteParams(
                mediaId = route.mediaId,
                sourceId = route.sourceId,
                externalId = route.externalId,
                mediaType = route.mediaType,
            )
            val detailVm: ComicDetailViewModel = koinViewModel(
                parameters = { parametersOf(detailParams) },
            )
            val detailState by detailVm.state.collectAsStateWithLifecycle()
            val sourceId = (detailState.media?.sourceId ?: route.sourceId)?.takeUnless { it == "local" }
            ComicDetailScreen(
                state = detailState,
                effects = detailVm.effects,
                onAction = detailVm::onAction,
                onBack = onBack,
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
                onSignIn = sourceId?.let { id ->
                    {
                        onSignIn(id) {
                            detailVm.onAction(ComicDetailAction.RefreshRemoteDetail)
                        }
                    }
                },
                blurStyle = settings.topBarBlurStyle,
            )
        }

        is ShellRoute.ComicReader -> {
            val readerVm: ComicReaderViewModel = koinViewModel(
                parameters = { parametersOf(route.mediaId, route.chapterId) },
            )
            val readerState by readerVm.state.collectAsStateWithLifecycle()
            TrackReaderDuration(
                mediaId = route.mediaId,
                active = isActive && readerState.currentChapter != null &&
                    !readerState.isLoading && readerState.error == null && !readerState.isIncognito,
            )
            ComicReaderScreen(
                state = readerState,
                effects = readerVm.effects,
                onAction = readerVm::onAction,
                onBack = onBack,
                onToggleFullscreen = onToggleFullscreen,
                blurStyle = settings.topBarBlurStyle,
            )
        }

        is ShellRoute.NovelReader -> {
            val novelVm: NovelReaderViewModel = koinViewModel(
                parameters = { parametersOf(route.mediaId, route.chapterId) },
            )
            val novelState by novelVm.state.collectAsStateWithLifecycle()
            TrackReaderDuration(
                mediaId = route.mediaId,
                active = isActive && novelState.currentChapter != null &&
                    !novelState.isLoading && novelState.error == null && !novelState.isIncognito,
            )
            NovelReaderScreen(
                state = novelState,
                effects = novelVm.effects,
                onAction = novelVm::onAction,
                onBack = onBack,
                onToggleFullscreen = onToggleFullscreen,
                blurStyle = settings.topBarBlurStyle,
            )
        }
    }
}

@Composable
private fun ShellSubPage(
    title: String,
    useRail: Boolean,
    blurStyle: TopBarBlurStyle,
    onBack: () -> Unit,
    content: @Composable (PaddingValues, ScrollBehavior) -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    FullScreenSubPage(
        title = title,
        useCompactBar = useRail,
        blurStyle = blurStyle,
        onBack = onBack,
        scrollBehavior = scrollBehavior,
    ) { pagePadding, backdrop ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                .background(MiuixTheme.colorScheme.surface),
        ) {
            content(pagePadding, scrollBehavior)
        }
    }
}
