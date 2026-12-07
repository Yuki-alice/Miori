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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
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
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun CompactMainTabsShell(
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
                    val selectedDest = shellState.selectedDestination
                    val navItems = remember(settings.bottomNavLabelMode, selectedDest) {
                        AppDestination.entries.map { dest ->
                            val label = when (settings.bottomNavLabelMode) {
                                BottomNavLabelMode.ICON_AND_TEXT -> dest.title
                                BottomNavLabelMode.SELECTED_ONLY -> if (selectedDest == dest) dest.title else null
                                BottomNavLabelMode.ICON_ONLY -> null
                            }
                            GlassNavigationItem(
                                icon = dest.icon(),
                                label = label,
                                contentDescription = dest.title,
                            )
                        }
                    }
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        GlassNavigationBar(
                            items = navItems,
                            selectedIndex = selectedDest.ordinal,
                            onSelect = { index ->
                                onShellAction(AppShellAction.SelectDestination(AppDestination.entries[index]))
                            },
                            backdrop = if (blurStyle != TopBarBlurStyle.OFF) sharedBackdrop else null,
                        )
                    }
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
internal fun WideMainTabsShell(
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
                    icon = AppIcons.Settings,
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
internal fun FullScreenSubPage(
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
                        Icon(imageVector = AppIcons.Back, contentDescription = "返回")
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
    AppDestination.EXPLORE -> AppIcons.Home
    AppDestination.PROFILE -> AppIcons.Contacts
}
