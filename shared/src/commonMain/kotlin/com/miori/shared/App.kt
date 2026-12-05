package com.miori.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import coil3.compose.setSingletonImageLoaderFactory
import com.miori.core.database.PlatformDatabaseContext
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.network.PlatformNetworkContext
import com.miori.core.webview.PlatformWebViewContext
import com.miori.feature.comic.local.LocalFileAccessor
import com.miori.feature.comic.local.PlatformFileContext
import com.miori.feature.comic.local.createComicImageLoader
import com.miori.feature.comic.reader.ComicReaderScreen
import com.miori.feature.comic.reader.ComicReaderViewModel
import com.miori.shared.detail.ComicDetailScreen
import com.miori.shared.detail.ComicDetailViewModel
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
import kotlinx.coroutines.flow.Flow
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinConfiguration
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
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

@Composable
fun App(
    platformName: String,
    databaseContext: PlatformDatabaseContext,
    fileContext: PlatformFileContext,
    networkContext: PlatformNetworkContext,
    webViewContext: PlatformWebViewContext,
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
        setSingletonImageLoaderFactory { context ->
            createComicImageLoader(context, fileAccessor, networkClient)
        }

        val shellVm: AppShellViewModel = koinViewModel()
        val libraryVm: LibraryViewModel = koinViewModel()
        val shellState by shellVm.state.collectAsState()
        val libraryState by libraryVm.state.collectAsState()

        AppRootContent(
            shellState = shellState,
            libraryState = libraryState,
            libraryEffects = libraryVm.effects,
            onShellAction = shellVm::onAction,
            onLibraryAction = libraryVm::onAction,
        )
    }
}

@Composable
private fun AppRootContent(
    shellState: AppShellState,
    libraryState: LibraryUiState,
    libraryEffects: Flow<LibraryEffect>,
    onShellAction: (AppShellAction) -> Unit,
    onLibraryAction: (LibraryAction) -> Unit,
) {
    val colorMode = when (shellState.darkModeOverride) {
        true -> ColorSchemeMode.Dark
        false -> ColorSchemeMode.Light
        null -> ColorSchemeMode.System
    }
    val controller = remember(colorMode) { ThemeController(colorMode) }

    MiuixTheme(controller = controller) {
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
                )
            }

            is ShellRoute.ComicDetail -> {
                val detailVm: ComicDetailViewModel = koinViewModel(
                    key = "detail:${route.mediaId}",
                    parameters = { parametersOf(route.mediaId) },
                )
                val detailState by detailVm.state.collectAsState()
                ComicDetailScreen(
                    state = detailState,
                    onAction = detailVm::onAction,
                    onBack = { onShellAction(AppShellAction.NavigateBack) },
                    onReadChapter = { chapterId ->
                        onShellAction(AppShellAction.OpenComicReader(route.mediaId, chapterId))
                    },
                )
            }

            ShellRoute.MainTabs -> {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MiuixTheme.colorScheme.background),
                ) {
                    val useNavigationRail = maxWidth >= 680.dp
                    if (useNavigationRail) {
                        WideAppShell(
                            shellState = shellState,
                            libraryState = libraryState,
                            libraryEffects = libraryEffects,
                            onShellAction = onShellAction,
                            onLibraryAction = onLibraryAction,
                        )
                    } else {
                        CompactAppShell(
                            shellState = shellState,
                            libraryState = libraryState,
                            libraryEffects = libraryEffects,
                            onShellAction = onShellAction,
                            onLibraryAction = onLibraryAction,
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
    onShellAction: (AppShellAction) -> Unit,
    onLibraryAction: (LibraryAction) -> Unit,
) {
    Scaffold(
        topBar = {
            SmallTopAppBar(title = "Miori · ${shellState.selectedDestination.title}")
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
            onShellAction = onShellAction,
            onLibraryAction = onLibraryAction,
            contentPadding = innerPadding,
        )
    }
}

@Composable
private fun WideAppShell(
    shellState: AppShellState,
    libraryState: LibraryUiState,
    libraryEffects: Flow<LibraryEffect>,
    onShellAction: (AppShellAction) -> Unit,
    onLibraryAction: (LibraryAction) -> Unit,
) {
    val railState = rememberNavigationRailState(initialValue = NavigationRailValue.Expanded)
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
                SmallTopAppBar(title = "Miori · ${shellState.selectedDestination.title}")
            },
        ) { innerPadding ->
            DestinationContent(
                shellState = shellState,
                libraryState = libraryState,
                libraryEffects = libraryEffects,
                onShellAction = onShellAction,
                onLibraryAction = onLibraryAction,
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
    onShellAction: (AppShellAction) -> Unit,
    onLibraryAction: (LibraryAction) -> Unit,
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

        AppDestination.HISTORY -> {
            HistoryScreen(
                history = shellState.history,
                contentPadding = contentPadding,
                onResumeChapter = { mediaId, chapterId ->
                    onShellAction(AppShellAction.OpenComicReader(mediaId, chapterId))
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
                darkModeOverride = shellState.darkModeOverride,
                roots = libraryState.roots,
                globalPrefs = shellState.globalReaderPrefs,
                contentPadding = contentPadding,
                onToggleThemeMode = { onShellAction(AppShellAction.ToggleThemeMode) },
                onDeleteRoot = { rootId -> onLibraryAction(LibraryAction.DeleteRoot(rootId)) },
                onUpdateGlobalPrefs = { prefs ->
                    onShellAction(AppShellAction.UpdateGlobalReaderPrefs(prefs))
                },
            )
        }

        AppDestination.BROWSE -> {
            BrowseProbePlaceholder(
                state = shellState,
                onAction = onShellAction,
                contentPadding = contentPadding,
            )
        }

        AppDestination.UPDATES -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = contentPadding.calculateTopPadding() + 12.dp,
                    bottom = contentPadding.calculateBottomPadding() + 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = "追更中心", style = MiuixTheme.textStyles.title4)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "多源章节差异检测与统一追更时间线将在此展示。",
                                style = MiuixTheme.textStyles.body2,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowseProbePlaceholder(
    state: AppShellState,
    onAction: (AppShellAction) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "QuickJS-kt 插件引擎探针 (${state.platformName})",
                        style = MiuixTheme.textStyles.title4,
                    )
                    Text(
                        text = "点击运行验证单线程 QuickJS 沙箱 + Ksoup + Crypto + 契约序列化。",
                        style = MiuixTheme.textStyles.body2,
                    )
                    TextButton(
                        text = if (state.probe.running) "运行中..." else "运行 QuickJS-kt 探针",
                        onClick = { onAction(AppShellAction.RunEngineProbe) },
                        enabled = !state.probe.running,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        state.probe.error?.let { err ->
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    BasicComponent(title = "探针执行失败", summary = err)
                }
            }
        }

        state.probe.manifest?.let { manifest ->
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    BasicComponent(
                        title = "已加载插件：${manifest.name} v${manifest.version}",
                        summary = buildString {
                            append("ID=${manifest.id} · 类型=${manifest.mediaTypes.joinToString("/")}")
                            state.probe.detailSummary?.let {
                                append("\n")
                                append(it)
                            }
                        },
                    )
                }
            }
        }

        items(state.probe.items, key = { it.id }) { media ->
            Card(modifier = Modifier.fillMaxWidth()) {
                BasicComponent(
                    title = media.title,
                    summary = "ID: ${media.id} · ${media.badge.orEmpty()}",
                )
            }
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
