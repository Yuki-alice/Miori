package com.miori.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerScope
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.AdaptiveTopAppBar
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.effect.rememberBarBackdrop
import com.miori.core.ui.layout.WindowBreakpoints
import com.miori.core.ui.layout.rememberBreakpointReached
import com.miori.core.ui.navigation.LandscapeNavigationChrome
import com.miori.core.ui.navigation.LocalLandscapeNavigationChrome
import com.miori.core.ui.navigation.SelectionCoordinator
import com.miori.core.ui.navigation.rememberSelectionCoordinator
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.localizedLabel
import com.miori.feature.browse.explore.ExploreAction
import com.miori.feature.browse.explore.ExploreScreen
import com.miori.feature.browse.explore.ExploreUiState
import com.miori.shared.library.LibraryAction
import com.miori.shared.library.LibraryEffect
import com.miori.shared.library.LibraryScreen
import com.miori.shared.library.LibraryUiState
import com.miori.shared.profile.ProfileScreen
import com.miori.shared.resources.Res
import com.miori.shared.resources.settings_appearance_summary
import com.miori.shared.resources.shell_back
import com.miori.shared.resources.shell_collapse_navigation
import com.miori.shared.resources.shell_expand_navigation
import com.miori.shared.shell.AppDestination
import com.miori.shared.shell.AppShellAction
import com.miori.shared.shell.AppShellState
import com.miori.shared.shell.CompactBottomNavigationBar
import com.miori.shared.shell.FloatingVerticalNavigationRail
import com.miori.shared.shell.FloatingVerticalRailInset
import com.miori.shared.shell.ShellShortcut
import com.miori.shared.shell.StableStatusBarNavigationRail
import com.miori.shared.shell.SyncRailExpansion
import com.miori.shared.shell.icon
import com.miori.shared.shell.localizedTitle
import com.miori.shared.shell.rememberSettingsRailShortcuts
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
            MainTabPager(state = pagerState, contentPadding = pagePadding) { pageIndex ->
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
        val shouldAutoExpandRail = rememberBreakpointReached(maxWidth, WindowBreakpoints.RailExpansion)
        val selectedIndex = coordinator.selectedIndex

        if (useRail) {
            val railShortcuts = rememberSettingsRailShortcuts()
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
                        shortcuts = railShortcuts,
                        onShellAction = onShellAction,
                        pagerContent = { stablePager(PaddingValues(AppSpacing.none), true) },
                    )
                }

                BottomNavStyle.FLOATING_MIUIX -> {
                    WideFloatingCapsuleRailLayout(
                        destinations = destinations,
                        selectedIndex = selectedIndex,
                        sharedBackdrop = shellBackdrop,
                        onSelectDestination = coordinator::select,
                        shortcuts = railShortcuts,
                        onShellAction = onShellAction,
                        pagerContent = { stablePager(PaddingValues(AppSpacing.none), true) },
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
                        shortcuts = railShortcuts,
                        onShellAction = onShellAction,
                        pagerContent = { stablePager(PaddingValues(AppSpacing.none), true) },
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

/** Keep the outgoing or incoming page opaque, including on a direct multi-page jump. */
@Composable
internal fun MainTabPager(
    state: PagerState,
    contentPadding: PaddingValues,
    pageContent: @Composable PagerScope.(Int) -> Unit,
) {
    HorizontalPager(
        state = state,
        modifier = Modifier.fillMaxSize().consumeWindowInsets(contentPadding),
        overscrollEffect = null,
        pageContent = pageContent,
    )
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
    shortcuts: List<ShellShortcut>,
    onShellAction: (AppShellAction) -> Unit,
    pagerContent: @Composable () -> Unit,
) {
    val railState = rememberGlassNavigationRailState(
        initialExpanded = shouldAutoExpandRail && userPrefersExpandedRail,
    )
    SyncRailExpansion(
        railState = railState,
        autoExpand = shouldAutoExpandRail,
        userPrefersExpanded = userPrefersExpandedRail,
        onUserPrefersExpandedChange = onUserPrefersExpandedChange,
        isRailExpanded = { railState.expanded },
        setRailExpanded = { railState.expanded = it },
    )

    val titles = destinations.map { it.localizedTitle }
    val primaryItems = remember(destinations, selectedIndex, titles) {
        destinations.mapIndexed { idx, dest ->
            GlassNavigationItem(
                icon = dest.icon(selected = selectedIndex == idx),
                label = titles[idx],
                contentDescription = titles[idx],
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
                if (!railState.expanded && railState.collapsedWidth > AppSpacing.none) {
                    (railState.collapsedStart - expandedOffset()).coerceAtLeast(AppSpacing.none)
                } else {
                    Dp.Unspecified
                }
            },
            titleAlpha = { railState.progress },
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

            val safeInsets = WindowInsets.systemBars.union(WindowInsets.captionBar).union(WindowInsets.displayCutout)
            BoxWithConstraints(Modifier.matchParentSize().windowInsetsPadding(safeInsets)) {
                // The pinned glass rail has a fixed row cadence and no footer slot. Use its
                // scrollable secondary row only when a very short viewport cannot fit a pinned footer.
                val minimumFooterHeight = AppSize.headerAction + AppSize.touchTarget * (destinations.size + 1) +
                    AppSpacing.section * 2
                val useScrollableSettings = maxHeight < minimumFooterHeight
                GlassNavigationRail(
                    items = primaryItems,
                    secondaryItems = if (useScrollableSettings) secondaryItems else emptyList(),
                    selectedIndex = selectedIndex,
                    onSelect = { index ->
                        if (index < secondaryOffset) {
                            onSelectDestination(index)
                        } else if (useScrollableSettings) {
                            shortcuts.getOrNull(index - secondaryOffset)?.let { onShellAction(it.action) }
                        }
                    },
                    backdrop = activeBackdrop,
                    state = railState,
                    defaultWindowInsetsPadding = false,
                    expandContentDescription = stringResource(Res.string.shell_expand_navigation),
                    collapseContentDescription = stringResource(Res.string.shell_collapse_navigation),
                )
                val panelSettled by remember(railState) {
                    derivedStateOf { railState.expanded && railState.progress >= 0.98f }
                }
                if (panelSettled && !useScrollableSettings) {
                    shortcuts.firstOrNull()?.let { shortcut ->
                        Column(
                            Modifier
                                .align(Alignment.BottomStart)
                                .padding(
                                    start = GlassNavigationRailDefaults.Margin,
                                    bottom = GlassNavigationRailDefaults.Margin + AppSpacing.m,
                                )
                                .width(GlassNavigationRailDefaults.ExpandedWidth)
                                .padding(horizontal = AppSpacing.m),
                        ) {
                            HorizontalDivider(Modifier.padding(horizontal = AppSpacing.m))
                            BasicComponent(
                                modifier = Modifier.fillMaxWidth().heightIn(min = AppSize.touchTarget),
                                insideMargin = PaddingValues(horizontal = AppSpacing.inset, vertical = AppSpacing.s),
                                startAction = { Icon(imageVector = shortcut.icon, contentDescription = null) },
                                role = Role.Button,
                                onClick = { onShellAction(shortcut.action) },
                            ) {
                                Text(text = shortcut.label, style = MiuixTheme.textStyles.body1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WideFloatingCapsuleRailLayout(
    destinations: List<AppDestination>,
    selectedIndex: Int,
    sharedBackdrop: LayerBackdrop?,
    onSelectDestination: (Int) -> Unit,
    shortcuts: List<ShellShortcut>,
    onShellAction: (AppShellAction) -> Unit,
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
                .windowInsetsPadding(startSafeInsets.union(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical)))
                .padding(start = AppSpacing.m),
        ) {
            FloatingVerticalNavigationRail(
                destinations = destinations,
                selectedIndex = selectedIndex,
                onSelectDestination = onSelectDestination,
                shortcuts = shortcuts,
                onShortcut = onShellAction,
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
    shortcuts: List<ShellShortcut>,
    onShellAction: (AppShellAction) -> Unit,
    pagerContent: @Composable () -> Unit,
) {
    val railState = rememberNavigationRailState(
        initialValue = if (shouldAutoExpandRail && userPrefersExpandedRail) {
            NavigationRailValue.Expanded
        } else {
            NavigationRailValue.Collapsed
        },
    )
    SyncRailExpansion(
        railState = railState,
        autoExpand = shouldAutoExpandRail,
        userPrefersExpanded = userPrefersExpandedRail,
        onUserPrefersExpandedChange = onUserPrefersExpandedChange,
        isRailExpanded = { railState.isExpanded },
        setRailExpanded = { expanded -> if (expanded) railState.expand() else railState.collapse() },
    )

    val startConsumedInsets = WindowInsets.displayCutout
        .only(WindowInsetsSides.Start)
        .union(WindowInsets.navigationBars.only(WindowInsetsSides.Start))

    Row(modifier = Modifier.fillMaxSize()) {
        StableStatusBarNavigationRail(
            state = railState,
            footer = {
                HorizontalDivider(modifier = Modifier.padding(horizontal = AppSpacing.l, vertical = AppSpacing.s))
                shortcuts.forEach { shortcut ->
                    NavigationRailItem(
                        selected = false,
                        onClick = { onShellAction(shortcut.action) },
                        icon = shortcut.icon,
                        label = shortcut.label,
                    )
                }
            },
        ) {
            destinations.forEachIndexed { index, dest ->
                val isSelected = selectedIndex == index
                NavigationRailItem(
                    selected = isSelected,
                    onClick = { onSelectDestination(index) },
                    icon = dest.icon(selected = isSelected),
                    label = dest.localizedTitle,
                )
            }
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
                appearanceSummary = stringResource(
                    Res.string.settings_appearance_summary,
                    shellState.appSettings.themeMode.localizedLabel,
                    shellState.appSettings.bottomNavStyle.localizedLabel,
                ),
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
                        Icon(imageVector = AppIcons.Back, contentDescription = stringResource(Res.string.shell_back))
                    }
                },
            )
        },
    ) { pagePadding ->
        content(pagePadding, backdrop)
    }
}
