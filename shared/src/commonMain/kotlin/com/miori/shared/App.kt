package com.miori.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isBackPressed
import androidx.compose.ui.input.pointer.pointerInput
import coil3.compose.setSingletonImageLoaderFactory
import com.miori.core.database.PlatformDatabaseContext
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.MediaType
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.network.PlatformNetworkContext
import com.miori.core.webview.PlatformWebViewContext
import com.miori.core.webview.WebViewBroker
import com.miori.feature.browse.hub.BrowseHubAction
import com.miori.feature.browse.hub.BrowseHubScreen
import com.miori.feature.browse.hub.BrowseHubUiState
import com.miori.feature.browse.hub.BrowseHubViewModel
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
import com.miori.shared.detail.ComicDetailScreen
import com.miori.shared.detail.ComicDetailViewModel
import com.miori.shared.di.ComicDetailRouteParams
import com.miori.shared.di.SourceBrowseRouteParams
import com.miori.shared.di.sharedAppModule
import com.miori.shared.history.HistoryScreen
import com.miori.shared.library.LibraryAction
import com.miori.shared.library.LibraryEffect
import com.miori.shared.library.LibraryScreen
import com.miori.shared.library.LibraryUiState
import com.miori.shared.library.LibraryViewModel
import com.miori.shared.settings.SettingsScreen
import com.miori.shared.shell.AppDestination
import com.miori.shared.shell.AppShellAction
import com.miori.shared.shell.AppShellState
import com.miori.shared.shell.AppShellViewModel
import com.miori.shared.shell.ShellRoute
import com.miori.shared.ui.WindowSizeTier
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
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ContactsBook
import top.yukonga.miuix.kmp.icon.extended.ListView
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.darkColorScheme

@Composable
fun App(
    platformName: String,
    databaseContext: PlatformDatabaseContext,
    fileContext: PlatformFileContext,
    networkContext: PlatformNetworkContext,
    webViewContext: PlatformWebViewContext,
    onToggleFullscreen: (() -> Unit)? = null,
    onDarkThemeChanged: (Boolean) -> Unit = {},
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
        val updatesVm: UpdatesViewModel = koinViewModel()
        val browseHubVm: BrowseHubViewModel = koinViewModel()

        val shellState by shellVm.state.collectAsState()
        val libraryState by libraryVm.state.collectAsState()
        val updatesState by updatesVm.state.collectAsState()
        val browseHubState by browseHubVm.state.collectAsState()

        AppRootContent(
            shellState = shellState,
            libraryState = libraryState,
            libraryEffects = libraryVm.effects,
            updatesState = updatesState,
            browseHubState = browseHubState,
            pluginManager = pluginManager,
            pluginRepository = pluginRepository,
            networkClient = networkClient,
            webViewBroker = webViewBroker,
            onShellAction = shellVm::onAction,
            onLibraryAction = libraryVm::onAction,
            onUpdatesAction = updatesVm::onAction,
            onBrowseHubAction = browseHubVm::onAction,
            onToggleFullscreen = onToggleFullscreen,
            onDarkThemeChanged = onDarkThemeChanged,
        )
    }
}

@Composable
private fun AppRootTheme(
    themeMode: AppThemeMode,
    onDarkThemeChanged: (Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = when (themeMode) {
        AppThemeMode.DARK, AppThemeMode.AMOLED_DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }
    LaunchedEffect(effectiveDark) {
        onDarkThemeChanged(effectiveDark)
    }
    if (themeMode == AppThemeMode.AMOLED_DARK) {
        val amoledColors = remember {
            darkColorScheme(
                background = Color.Black,
                surface = Color(0xFF0D0E10),
                surfaceContainer = Color(0xFF0D0E10),
                surfaceContainerHigh = Color(0xFF141619),
                surfaceVariant = Color(0xFF181A1F),
            )
        }
        MiuixTheme(colors = amoledColors, content = content)
    } else {
        val colorMode = when (themeMode) {
            AppThemeMode.DARK -> ColorSchemeMode.Dark
            AppThemeMode.LIGHT -> ColorSchemeMode.Light
            AppThemeMode.SYSTEM, AppThemeMode.AMOLED_DARK -> ColorSchemeMode.System
        }
        val controller = remember(colorMode) { ThemeController(colorMode) }
        MiuixTheme(controller = controller, content = content)
    }
}

@Composable
private fun AppRootContent(
    shellState: AppShellState,
    libraryState: LibraryUiState,
    libraryEffects: Flow<LibraryEffect>,
    updatesState: UpdatesUiState,
    browseHubState: BrowseHubUiState,
    pluginManager: PluginManager,
    pluginRepository: PluginRepository,
    networkClient: ManagedNetworkClient,
    webViewBroker: WebViewBroker,
    onShellAction: (AppShellAction) -> Unit,
    onLibraryAction: (LibraryAction) -> Unit,
    onUpdatesAction: (UpdatesAction) -> Unit,
    onBrowseHubAction: (BrowseHubAction) -> Unit,
    onToggleFullscreen: (() -> Unit)? = null,
    onDarkThemeChanged: (Boolean) -> Unit = {},
) {
    AppRootTheme(themeMode = shellState.appSettings.themeMode, onDarkThemeChanged = onDarkThemeChanged) {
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
            val sizeTier = WindowSizeTier.fromWidth(maxWidth)
            when (val route = shellState.currentRoute) {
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
                    )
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
                    )
                }

                is ShellRoute.SourceBrowse -> {
                    val browseKey = "source:${route.sourceId}:${route.initialQuery.orEmpty()}:${route.initialFilters.hashCode()}"
                    val browseParams = SourceBrowseRouteParams(
                        sourceId = route.sourceId,
                        initialQuery = route.initialQuery,
                        initialFilters = route.initialFilters,
                    )
                    val sourceVm: SourceBrowseViewModel = koinViewModel(
                        key = browseKey,
                        parameters = { parametersOf(browseParams) },
                    )
                    val sourceState by sourceVm.state.collectAsState()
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
                    )
                }

                ShellRoute.MainTabs -> {
                    if (sizeTier == WindowSizeTier.COMPACT) {
                        CompactAppShell(
                            shellState = shellState,
                            libraryState = libraryState,
                            libraryEffects = libraryEffects,
                            updatesState = updatesState,
                            browseHubState = browseHubState,
                            pluginManager = pluginManager,
                            pluginRepository = pluginRepository,
                            networkClient = networkClient,
                            webViewBroker = webViewBroker,
                            onShellAction = onShellAction,
                            onLibraryAction = onLibraryAction,
                            onUpdatesAction = onUpdatesAction,
                            onBrowseHubAction = onBrowseHubAction,
                        )
                    } else {
                        WideAppShell(
                            expandedRail = sizeTier == WindowSizeTier.EXPANDED,
                            shellState = shellState,
                            libraryState = libraryState,
                            libraryEffects = libraryEffects,
                            updatesState = updatesState,
                            browseHubState = browseHubState,
                            pluginManager = pluginManager,
                            pluginRepository = pluginRepository,
                            networkClient = networkClient,
                            webViewBroker = webViewBroker,
                            onShellAction = onShellAction,
                            onLibraryAction = onLibraryAction,
                            onUpdatesAction = onUpdatesAction,
                            onBrowseHubAction = onBrowseHubAction,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactAppShell(
    shellState: AppShellState,
    libraryState: LibraryUiState,
    libraryEffects: Flow<LibraryEffect>,
    updatesState: UpdatesUiState,
    browseHubState: BrowseHubUiState,
    pluginManager: PluginManager,
    pluginRepository: PluginRepository,
    networkClient: ManagedNetworkClient,
    webViewBroker: WebViewBroker,
    onShellAction: (AppShellAction) -> Unit,
    onLibraryAction: (LibraryAction) -> Unit,
    onUpdatesAction: (UpdatesAction) -> Unit,
    onBrowseHubAction: (BrowseHubAction) -> Unit,
) {
    Scaffold(
        topBar = {
            if (shellState.selectedDestination != AppDestination.LIBRARY) {
                SmallTopAppBar(title = "Miori · ${shellState.selectedDestination.title}")
            }
        },
        bottomBar = {
            NavigationBar {
                AppDestination.entries.forEach { dest ->
                    NavigationBarItem(
                        selected = shellState.selectedDestination == dest,
                        onClick = { onShellAction(AppShellAction.SelectDestination(dest)) },
                        icon = dest.icon(),
                        label = dest.title,
                    )
                }
            }
        },
    ) { innerPadding ->
        DestinationContent(
            shellState = shellState,
            libraryState = libraryState,
            libraryEffects = libraryEffects,
            updatesState = updatesState,
            browseHubState = browseHubState,
            pluginManager = pluginManager,
            pluginRepository = pluginRepository,
            networkClient = networkClient,
            webViewBroker = webViewBroker,
            onShellAction = onShellAction,
            onLibraryAction = onLibraryAction,
            onUpdatesAction = onUpdatesAction,
            onBrowseHubAction = onBrowseHubAction,
            contentPadding = innerPadding,
        )
    }
}

@Composable
private fun WideAppShell(
    expandedRail: Boolean,
    shellState: AppShellState,
    libraryState: LibraryUiState,
    libraryEffects: Flow<LibraryEffect>,
    updatesState: UpdatesUiState,
    browseHubState: BrowseHubUiState,
    pluginManager: PluginManager,
    pluginRepository: PluginRepository,
    networkClient: ManagedNetworkClient,
    webViewBroker: WebViewBroker,
    onShellAction: (AppShellAction) -> Unit,
    onLibraryAction: (LibraryAction) -> Unit,
    onUpdatesAction: (UpdatesAction) -> Unit,
    onBrowseHubAction: (BrowseHubAction) -> Unit,
) {
    val railState = rememberNavigationRailState(
        initialValue = if (expandedRail) NavigationRailValue.Expanded else NavigationRailValue.Collapsed,
    )
    Row(modifier = Modifier.fillMaxSize()) {
        NavigationRail(
            modifier = Modifier
                .fillMaxHeight()
                .background(MiuixTheme.colorScheme.surface),
            state = railState,
        ) {
            AppDestination.entries.forEach { dest ->
                NavigationRailItem(
                    selected = shellState.selectedDestination == dest,
                    onClick = { onShellAction(AppShellAction.SelectDestination(dest)) },
                    icon = dest.icon(),
                    label = dest.title,
                )
            }
        }
        Scaffold(
            modifier = Modifier.weight(1f),
            topBar = {
                if (shellState.selectedDestination != AppDestination.LIBRARY) {
                    SmallTopAppBar(title = "Miori · ${shellState.selectedDestination.title}")
                }
            },
        ) { innerPadding ->
            DestinationContent(
                shellState = shellState,
                libraryState = libraryState,
                libraryEffects = libraryEffects,
                updatesState = updatesState,
                browseHubState = browseHubState,
                pluginManager = pluginManager,
                pluginRepository = pluginRepository,
                networkClient = networkClient,
                webViewBroker = webViewBroker,
                onShellAction = onShellAction,
                onLibraryAction = onLibraryAction,
                onUpdatesAction = onUpdatesAction,
                onBrowseHubAction = onBrowseHubAction,
                contentPadding = innerPadding,
            )
        }
    }
}

@Composable
private fun DestinationContent(
    shellState: AppShellState,
    libraryState: LibraryUiState,
    libraryEffects: Flow<LibraryEffect>,
    updatesState: UpdatesUiState,
    browseHubState: BrowseHubUiState,
    pluginManager: PluginManager,
    pluginRepository: PluginRepository,
    networkClient: ManagedNetworkClient,
    webViewBroker: WebViewBroker,
    onShellAction: (AppShellAction) -> Unit,
    onLibraryAction: (LibraryAction) -> Unit,
    onUpdatesAction: (UpdatesAction) -> Unit,
    onBrowseHubAction: (BrowseHubAction) -> Unit,
    contentPadding: PaddingValues,
) {
    when (shellState.selectedDestination) {
        AppDestination.LIBRARY -> {
            LibraryScreen(
                state = libraryState,
                effects = libraryEffects,
                contentPadding = contentPadding,
                onAction = onLibraryAction,
                onOpenComic = { mediaId ->
                    onShellAction(AppShellAction.OpenComicDetail(mediaId))
                },
            )
        }

        AppDestination.BROWSE -> {
            BrowseHubScreen(
                state = browseHubState,
                contentPadding = contentPadding,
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
            )
        }

        AppDestination.HISTORY -> {
            HistoryScreen(
                history = shellState.history,
                contentPadding = contentPadding,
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
                onClearAll = {
                    onShellAction(AppShellAction.ClearHistory)
                },
            )
        }

        AppDestination.SETTINGS -> {
            SettingsScreen(
                appSettings = shellState.appSettings,
                roots = libraryState.roots,
                globalPrefs = shellState.globalReaderPrefs,
                globalNovelPrefs = shellState.globalNovelPrefs,
                downloadCacheSummary = shellState.downloadCacheSummary,
                contentPadding = contentPadding,
                onSelectThemeMode = { mode -> onShellAction(AppShellAction.SetThemeMode(mode)) },
                onToggleIncognito = { enabled -> onShellAction(AppShellAction.SetIncognitoMode(enabled)) },
                onToggleShowNsfw = { enabled -> onShellAction(AppShellAction.SetShowNsfw(enabled)) },
                onUpdateAutoDownload = { enabled, wifiOnly ->
                    onShellAction(AppShellAction.UpdateAutoDownload(enabled, wifiOnly))
                },
                onToggleAutoDeleteReadCache = { enabled ->
                    onShellAction(AppShellAction.SetAutoDeleteReadCache(enabled))
                },
                onSelectCacheLimitMb = { limitMb -> onShellAction(AppShellAction.SetCacheLimitMb(limitMb)) },
                onDeleteRoot = { rootId -> onLibraryAction(LibraryAction.DeleteRoot(rootId)) },
                onUpdateGlobalPrefs = { prefs -> onShellAction(AppShellAction.UpdateGlobalReaderPrefs(prefs)) },
                onUpdateGlobalNovelPrefs = { prefs -> onShellAction(AppShellAction.UpdateGlobalNovelPrefs(prefs)) },
                onClearDownloadCache = { onShellAction(AppShellAction.ClearDownloadCache) },
            )
        }

        AppDestination.UPDATES -> {
            UpdatesScreen(
                state = updatesState,
                contentPadding = contentPadding,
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

private fun AppDestination.icon(): ImageVector = when (this) {
    AppDestination.LIBRARY -> MiuixIcons.ContactsBook
    AppDestination.UPDATES -> MiuixIcons.Refresh
    AppDestination.BROWSE -> MiuixIcons.Search
    AppDestination.HISTORY -> MiuixIcons.ListView
    AppDestination.SETTINGS -> MiuixIcons.Settings
}
