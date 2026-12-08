package com.miori.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isBackPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.setSingletonImageLoaderFactory
import com.miori.core.database.PlatformDatabaseContext
import com.miori.core.database.repository.PluginRepository
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.network.PlatformNetworkContext
import com.miori.core.storage.LocalFileAccessor
import com.miori.core.storage.PlatformFileContext
import com.miori.core.ui.layout.LocalCoverGridDensity
import com.miori.core.ui.layout.LocalWindowSizeTier
import com.miori.core.ui.layout.rememberUseNavigationRail
import com.miori.core.ui.layout.rememberWindowSizeTier
import com.miori.core.ui.theme.AppRootTheme
import com.miori.core.webview.PlatformWebViewContext
import com.miori.core.webview.WebViewBroker
import com.miori.feature.browse.explore.ExploreAction
import com.miori.feature.browse.explore.ExploreUiState
import com.miori.feature.browse.explore.ExploreViewModel
import com.miori.feature.browse.hub.BrowseHubAction
import com.miori.feature.browse.hub.BrowseHubUiState
import com.miori.feature.browse.hub.BrowseHubViewModel
import com.miori.feature.browse.plugin.PluginAuthDialog
import com.miori.feature.comic.local.createComicImageLoader
import com.miori.plugin.engine.PluginManager
import com.miori.shared.di.sharedAppModule
import com.miori.shared.library.LibraryAction
import com.miori.shared.library.LibraryEffect
import com.miori.shared.library.LibraryUiState
import com.miori.shared.library.LibraryViewModel
import com.miori.shared.shell.AppDestination
import com.miori.shared.shell.AppShellAction
import com.miori.shared.shell.AppShellState
import com.miori.shared.shell.AppShellViewModel
import com.miori.shared.shell.ShellDestinationContent
import com.miori.shared.shell.ShellEntry
import com.miori.shared.shell.ShellRoute
import com.miori.shared.shell.navigate
import com.miori.shared.updates.UpdatesAction
import com.miori.shared.updates.UpdatesUiState
import com.miori.shared.updates.UpdatesViewModel
import kotlinx.coroutines.flow.Flow
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.dsl.koinConfiguration
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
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

        val backStack = rememberNavBackStack(ShellEntry(ShellRoute.MainTabs))
        var selectedDestination by rememberSaveable { mutableStateOf(AppDestination.LIBRARY) }
        val shellState by shellVm.state.collectAsStateWithLifecycle()
        val libraryState by libraryVm.state.collectAsStateWithLifecycle()
        val exploreState by exploreVm.state.collectAsStateWithLifecycle()
        val updatesState by updatesVm.state.collectAsStateWithLifecycle()
        val browseHubState by browseHubVm.state.collectAsStateWithLifecycle()

        AppRootContent(
            shellState = shellState.copy(selectedDestination = selectedDestination),
            backStack = backStack,
            libraryState = libraryState,
            libraryEffects = libraryVm.effects,
            exploreState = exploreState,
            updatesState = updatesState,
            browseHubState = browseHubState,
            pluginManager = pluginManager,
            pluginRepository = pluginRepository,
            networkClient = networkClient,
            webViewBroker = webViewBroker,
            onShellAction = { action ->
                when (action) {
                    is AppShellAction.Navigation -> {
                        if (action is AppShellAction.SelectDestination) selectedDestination = action.destination
                        backStack.navigate(action)
                    }
                    is AppShellAction.Mutation -> shellVm.onAction(action)
                }
            },
            onLibraryAction = libraryVm::onAction,
            onExploreAction = exploreVm::onAction,
            onUpdatesAction = updatesVm::onAction,
            onBrowseHubAction = browseHubVm::onAction,
            onToggleFullscreen = onToggleFullscreen,
            onDarkThemeChanged = onDarkThemeChanged,
        )
    }
}

@Composable
private fun AppRootContent(
    shellState: AppShellState,
    backStack: NavBackStack,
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
) {
    val settings = shellState.appSettings
    var signInRequest by remember { mutableStateOf<SourceSignInRequest?>(null) }
    AppRootTheme(
        themeMode = settings.themeMode,
        accentPalette = settings.accentPalette,
        onDarkThemeChanged = onDarkThemeChanged,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .pointerInput(backStack.size) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Press && event.buttons.isBackPressed &&
                                backStack.size > 1
                            ) {
                                onShellAction(AppShellAction.NavigateBack)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                },
        ) {
            val useRail = rememberUseNavigationRail(maxWidth, maxHeight)

            CompositionLocalProvider(
                LocalWindowSizeTier provides rememberWindowSizeTier(maxWidth),
                LocalCoverGridDensity provides shellState.appSettings.coverGridDensity,
            ) {
                NavDisplay(backStack = backStack, modifier = Modifier.fillMaxSize()) {
                    entry<ShellEntry>(contentKey = { it.id }) { entry ->
                        ShellDestinationContent(
                            entry = entry,
                            isActive = backStack.lastOrNull() == entry,
                            useRail = useRail,
                            shellState = shellState,
                            libraryState = libraryState,
                            libraryEffects = libraryEffects,
                            exploreState = exploreState,
                            updatesState = updatesState,
                            browseHubState = browseHubState,
                            pluginManager = pluginManager,
                            pluginRepository = pluginRepository,
                            networkClient = networkClient,
                            webViewBroker = webViewBroker,
                            onShellAction = onShellAction,
                            onLibraryAction = onLibraryAction,
                            onExploreAction = onExploreAction,
                            onUpdatesAction = onUpdatesAction,
                            onBrowseHubAction = onBrowseHubAction,
                            onToggleFullscreen = onToggleFullscreen,
                            onSignIn = { sourceId, retry -> signInRequest = SourceSignInRequest(sourceId, retry) },
                        )
                    }
                }
            }
        }
        signInRequest?.let { request ->
            key(request.sourceId) {
                PluginAuthDialog(
                    pluginId = request.sourceId,
                    pluginName = shellState.installedPlugins
                        .firstOrNull { it.manifest.id == request.sourceId }?.manifest?.name ?: request.sourceId,
                    pluginManager = pluginManager,
                    networkClient = networkClient,
                    webViewBroker = webViewBroker,
                    onDismiss = { signInRequest = null },
                    onSignedIn = {
                        signInRequest = null
                        request.retry()
                    },
                )
            }
        }
    }
}

private data class SourceSignInRequest(val sourceId: String, val retry: () -> Unit)
