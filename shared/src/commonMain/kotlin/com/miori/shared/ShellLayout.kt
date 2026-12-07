package com.miori.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.BottomNavLabelMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.AdaptiveTopAppBar
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.effect.BlurredFloatingNavigationBar
import com.miori.core.ui.effect.ContinuousGlassBottomBar
import com.miori.core.ui.effect.rememberBarBackdrop
import com.miori.core.ui.navigation.SelectionCoordinator
import com.miori.core.ui.navigation.rememberSelectionCoordinator
import com.miori.feature.browse.explore.ExploreAction
import com.miori.feature.browse.explore.ExploreScreen
import com.miori.feature.browse.explore.ExploreUiState
import com.miori.shared.library.LibraryAction
import com.miori.shared.library.LibraryEffect
import com.miori.shared.library.LibraryScreen
import com.miori.shared.library.LibraryUiState
import com.miori.shared.profile.ProfileScreen
import com.miori.shared.shell.AppDestination
import com.miori.shared.shell.AppShellAction
import com.miori.shared.shell.AppShellState
import kotlinx.coroutines.flow.Flow
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarDisplayMode
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Unified L1 3-tab shell hoisting ONE [PagerState] and ONE [SelectionCoordinator] above
 * compact/wide responsive branching so window resizes preserve active page and scroll state.
 */
@Composable
internal fun MainTabsShell(
    useRail: Boolean,
    shellState: AppShellState,
    libraryState: LibraryUiState,
    libraryEffects: Flow<LibraryEffect>,
    exploreState: ExploreUiState,
    onShellAction: (AppShellAction) -> Unit,
    onLibraryAction: (LibraryAction) -> Unit,
    onExploreAction: (ExploreAction) -> Unit,
    onSignInSource: ((sourceId: String, onSignedIn: () -> Unit) -> Unit)? = null,
) {
    val destinations = remember { AppDestination.entries }
    val pagerState = rememberPagerState(
        initialPage = shellState.selectedDestination.ordinal.coerceIn(0, destinations.lastIndex),
        pageCount = { destinations.size },
    )
    val coordinator = rememberSelectionCoordinator(pagerState) { index ->
        val dest = destinations[index]
        if (shellState.selectedDestination != dest) {
            onShellAction(AppShellAction.SelectDestination(dest))
        }
    }

    LaunchedEffect(shellState.selectedDestination) {
        val targetIndex = shellState.selectedDestination.ordinal
        if (coordinator.selectedIndex != targetIndex) {
            coordinator.select(targetIndex)
        }
    }

    val settings = shellState.appSettings
    val blurStyle = settings.topBarBlurStyle
    val needsBackdrop = blurStyle != TopBarBlurStyle.OFF ||
        (!useRail && settings.bottomNavStyle != BottomNavStyle.DOCKED)
    val sharedBackdrop = rememberBarBackdrop(enabled = needsBackdrop)

    if (useRail) {
        WideMainTabsLayout(
            destinations = destinations,
            pagerState = pagerState,
            coordinator = coordinator,
            sharedBackdrop = sharedBackdrop,
            blurStyle = blurStyle,
            shellState = shellState,
            libraryState = libraryState,
            libraryEffects = libraryEffects,
            exploreState = exploreState,
            onShellAction = onShellAction,
            onLibraryAction = onLibraryAction,
            onExploreAction = onExploreAction,
            onSignInSource = onSignInSource,
        )
    } else {
        CompactMainTabsLayout(
            destinations = destinations,
            pagerState = pagerState,
            coordinator = coordinator,
            sharedBackdrop = sharedBackdrop,
            blurStyle = blurStyle,
            shellState = shellState,
            libraryState = libraryState,
            libraryEffects = libraryEffects,
            exploreState = exploreState,
            onShellAction = onShellAction,
            onLibraryAction = onLibraryAction,
            onExploreAction = onExploreAction,
            onSignInSource = onSignInSource,
        )
    }
}

@Composable
private fun CompactMainTabsLayout(
    destinations: List<AppDestination>,
    pagerState: PagerState,
    coordinator: SelectionCoordinator,
    sharedBackdrop: LayerBackdrop?,
    blurStyle: TopBarBlurStyle,
    shellState: AppShellState,
    libraryState: LibraryUiState,
    libraryEffects: Flow<LibraryEffect>,
    exploreState: ExploreUiState,
    onShellAction: (AppShellAction) -> Unit,
    onLibraryAction: (LibraryAction) -> Unit,
    onExploreAction: (ExploreAction) -> Unit,
    onSignInSource: ((sourceId: String, onSignedIn: () -> Unit) -> Unit)?,
) {
    val settings = shellState.appSettings
    val selectedIndex = coordinator.selectedIndex

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.BottomCenter,
            ) {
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
                                destinations.forEachIndexed { index, dest ->
                                    val isSelected = selectedIndex == index
                                    NavigationBarItem(
                                        selected = isSelected,
                                        onClick = { coordinator.select(index) },
                                        icon = dest.icon(selected = isSelected),
                                        label = dest.title,
                                    )
                                }
                            }
                        }
                    }

                    BottomNavStyle.FLOATING_MIUIX -> {
                        BlurredFloatingNavigationBar(backdrop = sharedBackdrop) {
                            destinations.forEachIndexed { index, dest ->
                                val isSelected = selectedIndex == index
                                FloatingNavigationBarItem(
                                    selected = isSelected,
                                    onClick = { coordinator.select(index) },
                                    icon = dest.icon(selected = isSelected),
                                    label = dest.title,
                                )
                            }
                        }
                    }

                    BottomNavStyle.FLOATING_LIQUID_GLASS -> {
                        val navItems = remember(settings.bottomNavLabelMode, selectedIndex) {
                            destinations.mapIndexed { index, dest ->
                                val isSelected = selectedIndex == index
                                val label = when (settings.bottomNavLabelMode) {
                                    BottomNavLabelMode.ICON_AND_TEXT -> dest.title
                                    BottomNavLabelMode.SELECTED_ONLY -> if (isSelected) dest.title else null
                                    BottomNavLabelMode.ICON_ONLY -> null
                                }
                                GlassNavigationItem(
                                    icon = dest.icon(selected = isSelected),
                                    label = label,
                                    contentDescription = dest.title,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 44.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            GlassNavigationBar(
                                items = navItems,
                                selectedIndex = selectedIndex,
                                onSelect = { index -> coordinator.select(index) },
                                backdrop = if (blurStyle != TopBarBlurStyle.OFF) sharedBackdrop else null,
                                modifier = Modifier.widthIn(max = 264.dp),
                            )
                        }
                    }
                }
            }
        },
    ) { shellPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.surface),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(shellPadding),
                overscrollEffect = null,
            ) { pageIndex ->
                L1DestinationPage(
                    destination = destinations[pageIndex],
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
                    onSignInSource = onSignInSource,
                )
            }
        }
    }
}

@Composable
private fun WideMainTabsLayout(
    destinations: List<AppDestination>,
    pagerState: PagerState,
    coordinator: SelectionCoordinator,
    sharedBackdrop: LayerBackdrop?,
    blurStyle: TopBarBlurStyle,
    shellState: AppShellState,
    libraryState: LibraryUiState,
    libraryEffects: Flow<LibraryEffect>,
    exploreState: ExploreUiState,
    onShellAction: (AppShellAction) -> Unit,
    onLibraryAction: (LibraryAction) -> Unit,
    onExploreAction: (ExploreAction) -> Unit,
    onSignInSource: ((sourceId: String, onSignedIn: () -> Unit) -> Unit)?,
) {
    val selectedIndex = coordinator.selectedIndex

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
                destinations.forEachIndexed { index, dest ->
                    val isSelected = selectedIndex == index
                    NavigationRailItem(
                        selected = isSelected,
                        onClick = { coordinator.select(index) },
                        icon = dest.icon(selected = isSelected),
                        label = dest.title,
                    )
                }
                Spacer(Modifier.weight(1f))
                NavigationRailItem(
                    selected = false,
                    onClick = { onShellAction(AppShellAction.OpenSettings) },
                    icon = AppIcons.Settings,
                    label = "设置",
                )
            }
            VerticalDivider()
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(MiuixTheme.colorScheme.surface),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                overscrollEffect = null,
            ) { pageIndex ->
                L1DestinationPage(
                    destination = destinations[pageIndex],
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
                    onSignInSource = onSignInSource,
                )
            }
        }
    }
}

@Composable
private fun L1DestinationPage(
    destination: AppDestination,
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
    onSignInSource: ((sourceId: String, onSignedIn: () -> Unit) -> Unit)?,
) {
    when (destination) {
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
                onSignInSource = onSignInSource,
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
                enabledPluginsCount = shellState.installedPlugins.count { it.enabled },
                appearanceSummary = "${shellState.appSettings.themeMode.label} · ${shellState.appSettings.bottomNavStyle.label}",
                onToggleIncognito = { enabled -> onShellAction(AppShellAction.SetIncognitoMode(enabled)) },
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
internal fun FullScreenSubPage(
    title: String,
    useCompactBar: Boolean,
    blurStyle: TopBarBlurStyle,
    onBack: () -> Unit,
    scrollBehavior: ScrollBehavior = MiuixScrollBehavior(rememberTopAppBarState()),
    content: @Composable (PaddingValues, LayerBackdrop?) -> Unit,
) {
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
                        Icon(imageVector = AppIcons.Back, contentDescription = "返回")
                    }
                },
            )
        },
    ) { pagePadding ->
        content(pagePadding, backdrop)
    }
}

private fun AppDestination.icon(selected: Boolean): ImageVector = when (this) {
    AppDestination.LIBRARY -> if (selected) AppIcons.BookSelected else AppIcons.Book
    AppDestination.EXPLORE -> if (selected) AppIcons.CompassSelected else AppIcons.Compass
    AppDestination.PROFILE -> if (selected) AppIcons.ProfileSelected else AppIcons.Profile
}
