package com.miori.shared.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.LibraryOverviewStats
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.AdaptiveTopAppBar
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.layout.WindowBreakpoints
import com.miori.core.ui.layout.rememberBreakpointReached
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppSpacing
import com.miori.shared.resources.Res
import com.miori.shared.resources.profile_settings
import com.miori.shared.resources.profile_settings_summary
import com.miori.shared.resources.profile_title
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ProfileScreen(
    platformName: String,
    incognitoMode: Boolean,
    overview: LibraryOverviewStats,
    todayReadingSeconds: Long,
    historyCount: Int,
    categoriesCount: Int,
    pluginsCount: Int,
    rootsCount: Int,
    cacheSummary: DownloadCacheSummary,
    contentPadding: PaddingValues,
    useCompactBar: Boolean = false,
    backdrop: LayerBackdrop? = null,
    blurStyle: TopBarBlurStyle = TopBarBlurStyle.GAUSSIAN,
    enabledPluginsCount: Int = pluginsCount,
    appearanceSummary: String = stringResource(Res.string.profile_settings_summary),
    onToggleIncognito: ((Boolean) -> Unit)? = null,
    onOpenReadingStats: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenSettings: () -> Unit,
    shortcutMenu: (@Composable () -> Unit)? = null,
) {
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = MiuixScrollBehavior(topBarState)

    Scaffold(
        topBar = {
            AdaptiveTopAppBar(
                title = stringResource(Res.string.profile_title),
                useCompactBar = useCompactBar,
                backdrop = backdrop,
                blurStyle = blurStyle,
                scrollBehavior = scrollBehavior,
                actions = {
                    shortcutMenu?.invoke()
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = AppIcons.Settings,
                            contentDescription = stringResource(Res.string.profile_settings),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        val combinedTop = innerPadding.calculateTopPadding()
        val combinedBottom = maxOf(
            innerPadding.calculateBottomPadding(),
            contentPadding.calculateBottomPadding(),
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                .background(MiuixTheme.colorScheme.surface),
            contentAlignment = Alignment.TopCenter,
        ) {
            val isWide = rememberBreakpointReached(maxWidth, WindowBreakpoints.TwoPane)
            if (isWide) {
                Row(
                    modifier = Modifier
                        .widthIn(max = AppContentWidth.wideProfile)
                        .fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.inset),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .appVerticalScroll(),
                        overscrollEffect = null,
                        contentPadding = PaddingValues(
                            start = AppSpacing.m,
                            end = AppSpacing.none,
                            top = combinedTop + AppSpacing.roomy,
                            bottom = combinedBottom + AppSpacing.section,
                        ),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.inset),
                    ) {
                        item(key = "account-header") {
                            ProfileAccountHeader(
                                platformName = platformName,
                                incognitoMode = incognitoMode,
                                pluginsCount = pluginsCount,
                                enabledPluginsCount = enabledPluginsCount,
                            )
                        }
                        item(key = "account-overview") {
                            ProfileOverviewCard(
                                todaySeconds = todayReadingSeconds,
                                overview = overview,
                                cacheSummary = cacheSummary,
                                onClick = onOpenReadingStats,
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight()
                            .appVerticalScroll(scrollBehavior),
                        overscrollEffect = null,
                        contentPadding = PaddingValues(
                            start = AppSpacing.none,
                            end = AppSpacing.m,
                            top = combinedTop + AppSpacing.roomy,
                            bottom = combinedBottom + AppSpacing.section,
                        ),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.inset),
                    ) {
                        item(key = "content-group") {
                            ProfileContentGroup(
                                onOpenReadingStats = onOpenReadingStats,
                                onOpenUpdates = onOpenUpdates,
                                onOpenDownloads = onOpenDownloads,
                                onOpenHistory = onOpenHistory,
                            )
                        }
                        item(key = "management-group") {
                            ProfileManagementGroup(
                                onOpenCategories = onOpenCategories,
                                onOpenPlugins = onOpenPlugins,
                                onOpenStorage = onOpenStorage,
                            )
                        }
                        item(key = "other-group") {
                            ProfileOtherGroup(
                                incognitoMode = incognitoMode,
                                onToggleIncognito = onToggleIncognito,
                                onOpenSettings = onOpenSettings,
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = AppContentWidth.profile)
                        .appVerticalScroll(scrollBehavior),
                    overscrollEffect = null,
                    contentPadding = PaddingValues(
                        start = AppSpacing.m,
                        end = AppSpacing.m,
                        top = combinedTop + AppSpacing.roomy,
                        bottom = combinedBottom + AppSpacing.section,
                    ),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.inset),
                ) {
                    item(key = "account-header") {
                        ProfileAccountHeader(
                            platformName = platformName,
                            incognitoMode = incognitoMode,
                            pluginsCount = pluginsCount,
                            enabledPluginsCount = enabledPluginsCount,
                        )
                    }
                    item(key = "account-overview") {
                        ProfileOverviewCard(
                            todaySeconds = todayReadingSeconds,
                            overview = overview,
                            cacheSummary = cacheSummary,
                            onClick = onOpenReadingStats,
                        )
                    }
                    item(key = "content-group") {
                        ProfileContentGroup(
                            onOpenReadingStats = onOpenReadingStats,
                            onOpenUpdates = onOpenUpdates,
                            onOpenDownloads = onOpenDownloads,
                            onOpenHistory = onOpenHistory,
                        )
                    }
                    item(key = "management-group") {
                        ProfileManagementGroup(
                            onOpenCategories = onOpenCategories,
                            onOpenPlugins = onOpenPlugins,
                            onOpenStorage = onOpenStorage,
                        )
                    }
                    item(key = "other-group") {
                        ProfileOtherGroup(
                            incognitoMode = incognitoMode,
                            onToggleIncognito = onToggleIncognito,
                            onOpenSettings = onOpenSettings,
                        )
                    }
                }
            }
        }
    }
}
