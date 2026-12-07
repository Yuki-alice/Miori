package com.miori.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.AdaptiveTopAppBar
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.effect.rememberBarBackdrop
import com.miori.core.ui.navigation.LandscapeNavigationChrome
import com.miori.core.ui.navigation.LocalLandscapeNavigationChrome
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
import com.miori.shared.shell.CompactBottomNavigationBar
import com.miori.shared.shell.FloatingVerticalNavigationRail
import com.miori.shared.shell.FloatingVerticalRailInset
import com.miori.shared.shell.StableStatusBarNavigationRail
import com.miori.shared.shell.icon
import kotlinx.coroutines.flow.Flow
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val RailAutoExpandBreakpoint = 1200.dp

private data class RailShortcut(
    val label: String,
    val icon: ImageVector,
    val action: AppShellAction,
)

/**
 * Unified L1 3-tab shell hoisting ONE [PagerState], ONE [SelectionCoordinator], and a
 * `movableContentOf` pager subtree so compact/wide resizes and nav-style changes preserve state.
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
    val shellBackdrop = rememberBarBackdrop(enabled = blurStyle != TopBarBlurStyle.OFF)

    val latestShellState by rememberUpdatedState(shellState)
    val latestLibraryState by rememberUpdatedState(libraryState)
    val latestLibraryEffects by rememberUpdatedState(libraryEffects)
    val latestExploreState by rememberUpdatedState(exploreState)
    val latestBlurStyle by rememberUpdatedState(blurStyle)
    val latestOnShellAction by rememberUpdatedState(onShellAction)
    val latestOnLibraryAction by rememberUpdatedState(onLibraryAction)
    val latestOnExploreAction by rememberUpdatedState(onExploreAction)
    val latestOnSignInSource by rememberUpdatedState(onSignInSource)

    val stablePager = remember {
        movableContentOf<PaddingValues, Boolean> { pagePadding, compactTopBar ->
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(pagePadding),
                overscrollEffect = null,
            ) { pageIndex ->
                L1DestinationPage(
                    destination = destinations[pageIndex],
                    shellState = latestShellState,
                    libraryState = latestLibraryState,
                    libraryEffects = latestLibraryEffects,
                    exploreState = latestExploreState,
                    useCompactBar = compactTopBar,
                    blurStyle = latestBlurStyle,
                    contentPadding = pagePadding,
                    onShellAction = latestOnShellAction,
                    onLibraryAction = latestOnLibraryAction,
                    onExploreAction = latestOnExploreAction,
                    onSignInSource = latestOnSignInSource,
                )
            }
        }
    }

    var userPrefersExpandedRail by rememberSaveable { mutableStateOf(true) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val shouldAutoExpandRail = useRail && maxWidth >= RailAutoExpandBreakpoint
        val selectedIndex = coordinator.selectedIndex

        if (useRail) {
            when (settings.bottomNavStyle) {
                BottomNavStyle.FLOATING_LIQUID_GLASS -> {
                    WideGlassRailLayout(
                        destinations = destinations,
                        selectedIndex = selectedIndex,
                        shouldAutoExpandRail = shouldAutoExpandRail,
                        userPrefersExpandedRail = userPrefersExpandedRail,
                        onUserPrefersExpandedChange = { userPrefersExpandedRail = it },
                        sharedBackdrop = shellBackdrop,
                        blurStyle = blurStyle,
                        onSelectDestination = coordinator::select,
                        onShellAction = onShellAction,
                        pagerContent = { stablePager(PaddingValues(0.dp), true) },
                    )
                }

                BottomNavStyle.FLOATING_MIUIX -> {
                    WideFloatingCapsuleRailLayout(
                        destinations = destinations,
                        selectedIndex = selectedIndex,
                        sharedBackdrop = shellBackdrop,
                        onSelectDestination = coordinator::select,
                        onOpenSettings = { onShellAction(AppShellAction.OpenSettings) },
                        pagerContent = { stablePager(PaddingValues(0.dp), true) },
                    )
                }

                BottomNavStyle.DOCKED -> {
                    WideDockedRailLayout(
                        destinations = destinations,
                        selectedIndex = selectedIndex,
                        shouldAutoExpandRail = shouldAutoExpandRail,
                        userPrefersExpandedRail = userPrefersExpandedRail,
                        onUserPrefersExpandedChange = { userPrefersExpandedRail = it },
                        onSelectDestination = coordinator::select,
                        onOpenSettings = { onShellAction(AppShellAction.OpenSettings) },
                        pagerContent = { stablePager(PaddingValues(0.dp), true) },
                    )
                }
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0),
                bottomBar = {
                    CompactBottomNavigationBar(
                        destinations = destinations,
                        selectedIndex = selectedIndex,
                        style = settings.bottomNavStyle,
                        labelMode = settings.bottomNavLabelMode,
                        blurStyle = blurStyle,
                        backdrop = shellBackdrop,
                        onSelect = coordinator::select,
                    )
                },
            ) { shellPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (shellBackdrop != null) Modifier.layerBackdrop(shellBackdrop) else Modifier)
                        .background(MiuixTheme.colorScheme.surface),
                ) {
                    stablePager(PaddingValues(bottom = shellPadding.calculateBottomPadding()), false)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WideGlassRailLayout(
    destinations: List<AppDestination>,
    selectedIndex: Int,
    shouldAutoExpandRail: Boolean,
    userPrefersExpandedRail: Boolean,
    onUserPrefersExpandedChange: (Boolean) -> Unit,
    sharedBackdrop: LayerBackdrop?,
    blurStyle: TopBarBlurStyle,
    onSelectDestination: (Int) -> Unit,
    onShellAction: (AppShellAction) -> Unit,
    pagerContent: @Composable () -> Unit,
) {
    val railState = rememberGlassNavigationRailState(
        initialExpanded = shouldAutoExpandRail && userPrefersExpandedRail,
    )
    LaunchedEffect(shouldAutoExpandRail) {
        if (!shouldAutoExpandRail) {
            railState.expanded = false
        } else if (userPrefersExpandedRail) {
            railState.expanded = true
        }
    }
    LaunchedEffect(railState.expanded, shouldAutoExpandRail) {
        if (shouldAutoExpandRail) {
            onUserPrefersExpandedChange(railState.expanded)
        }
    }

    val shortcuts = remember {
        listOf(
            RailShortcut("阅读历史", AppIcons.Recent, AppShellAction.OpenHistory),
            RailShortcut("追更动态", AppIcons.Update, AppShellAction.OpenUpdates),
            RailShortcut("离线下载", AppIcons.Download, AppShellAction.OpenDownloads),
            RailShortcut("插件管理", AppIcons.Plugin, AppShellAction.OpenPluginRepos),
            RailShortcut("应用设置", AppIcons.Settings, AppShellAction.OpenSettings),
        )
    }
    val primaryItems = remember(destinations, selectedIndex) {
        destinations.mapIndexed { idx, dest ->
            GlassNavigationItem(
                icon = dest.icon(selected = selectedIndex == idx),
                label = dest.title,
                contentDescription = dest.title,
            )
        }
    }
    val secondaryItems = remember(shortcuts) {
        shortcuts.map { shortcut ->
            GlassNavigationItem(
                icon = shortcut.icon,
                label = shortcut.label,
                contentDescription = shortcut.label,
            )
        }
    }

    val chrome = remember(railState) {
        val expandedOffset = {
            (GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) * railState.progress
        }
        LandscapeNavigationChrome(
            railStartInset = expandedOffset,
            centerObstructionStart = {
                if (!railState.expanded && railState.collapsedWidth > 0.dp) {
                    (railState.collapsedStart - expandedOffset()).coerceAtLeast(0.dp)
                } else {
                    Dp.Unspecified
                }
            },
        )
    }

    val activeBackdrop = if (blurStyle != TopBarBlurStyle.OFF) sharedBackdrop else null
    val secondaryOffset = primaryItems.size

    CompositionLocalProvider(LocalLandscapeNavigationChrome provides chrome) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (activeBackdrop != null) Modifier.layerBackdrop(activeBackdrop) else Modifier)
                    .background(MiuixTheme.colorScheme.surface)
                    .padding(start = chrome.railStartInset()),
            ) {
                pagerContent()
            }

            GlassNavigationRail(
                items = primaryItems,
                secondaryItems = secondaryItems,
                selectedIndex = selectedIndex,
                onSelect = { index ->
                    if (index < secondaryOffset) {
                        onSelectDestination(index)
                    } else {
                        shortcuts.getOrNull(index - secondaryOffset)?.let { onShellAction(it.action) }
                    }
                },
                backdrop = activeBackdrop,
                state = railState,
                expandContentDescription = "展开导航栏",
                collapseContentDescription = "收起导航栏",
            )
        }
    }
}

@Composable
private fun WideFloatingCapsuleRailLayout(
    destinations: List<AppDestination>,
    selectedIndex: Int,
    sharedBackdrop: LayerBackdrop?,
    onSelectDestination: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    pagerContent: @Composable () -> Unit,
) {
    val startSafeInsets = WindowInsets.displayCutout
        .union(WindowInsets.navigationBars)
        .only(WindowInsetsSides.Start)

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (sharedBackdrop != null) Modifier.layerBackdrop(sharedBackdrop) else Modifier)
                .background(MiuixTheme.colorScheme.surface)
                .windowInsetsPadding(startSafeInsets)
                .padding(start = FloatingVerticalRailInset),
        ) {
            pagerContent()
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .windowInsetsPadding(startSafeInsets)
                .padding(start = 12.dp),
        ) {
            FloatingVerticalNavigationRail(
                destinations = destinations,
                selectedIndex = selectedIndex,
                onSelectDestination = onSelectDestination,
                onOpenSettings = onOpenSettings,
                backdrop = sharedBackdrop,
            )
        }
    }
}

@Composable
private fun WideDockedRailLayout(
    destinations: List<AppDestination>,
    selectedIndex: Int,
    shouldAutoExpandRail: Boolean,
    userPrefersExpandedRail: Boolean,
    onUserPrefersExpandedChange: (Boolean) -> Unit,
    onSelectDestination: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    pagerContent: @Composable () -> Unit,
) {
    val railState = rememberNavigationRailState(
        initialValue = if (shouldAutoExpandRail && userPrefersExpandedRail) {
            NavigationRailValue.Expanded
        } else {
            NavigationRailValue.Collapsed
        },
    )
    LaunchedEffect(shouldAutoExpandRail) {
        if (!shouldAutoExpandRail) {
            railState.collapse()
        } else if (userPrefersExpandedRail) {
            railState.expand()
        }
    }
    LaunchedEffect(railState.currentValue, shouldAutoExpandRail) {
        if (shouldAutoExpandRail) {
            onUserPrefersExpandedChange(railState.isExpanded)
        }
    }

    val startConsumedInsets = WindowInsets.displayCutout
        .only(WindowInsetsSides.Start)
        .union(WindowInsets.navigationBars.only(WindowInsetsSides.Start))

    Row(modifier = Modifier.fillMaxSize()) {
        StableStatusBarNavigationRail(state = railState) {
            destinations.forEachIndexed { index, dest ->
                val isSelected = selectedIndex == index
                NavigationRailItem(
                    selected = isSelected,
                    onClick = { onSelectDestination(index) },
                    icon = dest.icon(selected = isSelected),
                    label = dest.title,
                )
            }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            NavigationRailItem(
                selected = false,
                onClick = onOpenSettings,
                icon = AppIcons.Settings,
                label = "设置",
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(MiuixTheme.colorScheme.surface)
                .consumeWindowInsets(startConsumedInsets),
        ) {
            pagerContent()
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
    blurStyle: TopBarBlurStyle,
    contentPadding: PaddingValues,
    onShellAction: (AppShellAction) -> Unit,
    onLibraryAction: (LibraryAction) -> Unit,
    onExploreAction: (ExploreAction) -> Unit,
    onSignInSource: ((sourceId: String, onSignedIn: () -> Unit) -> Unit)?,
) {
    val pageBackdrop = rememberBarBackdrop(enabled = blurStyle != TopBarBlurStyle.OFF)
    when (destination) {
        AppDestination.LIBRARY -> {
            LibraryScreen(
                state = libraryState,
                effects = libraryEffects,
                contentPadding = contentPadding,
                useCompactBar = useCompactBar,
                backdrop = pageBackdrop,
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
                backdrop = pageBackdrop,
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
                backdrop = pageBackdrop,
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
