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
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.LibraryOverviewStats
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.AdaptiveTopAppBar
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.appVerticalScroll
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
    appearanceSummary: String = "主题、导航栏、阅读器与隐私",
    onToggleIncognito: ((Boolean) -> Unit)? = null,
    onOpenReadingStats: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = MiuixScrollBehavior(topBarState)

    Scaffold(
        topBar = {
            AdaptiveTopAppBar(
                title = "我的",
                useCompactBar = useCompactBar,
                backdrop = backdrop,
                blurStyle = blurStyle,
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = AppIcons.Settings,
                            contentDescription = "应用设置",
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
            val isWide = maxWidth >= 840.dp
            if (isWide) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 1120.dp)
                        .fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .appVerticalScroll(),
                        overscrollEffect = null,
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 0.dp,
                            top = combinedTop + 18.dp,
                            bottom = combinedBottom + 28.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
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
                            start = 0.dp,
                            end = 12.dp,
                            top = combinedTop + 18.dp,
                            bottom = combinedBottom + 28.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item(key = "content-group") {
                            ProfileContentGroup(
                                historyCount = historyCount,
                                cacheSummary = cacheSummary,
                                onOpenReadingStats = onOpenReadingStats,
                                onOpenUpdates = onOpenUpdates,
                                onOpenDownloads = onOpenDownloads,
                                onOpenHistory = onOpenHistory,
                            )
                        }
                        item(key = "management-group") {
                            ProfileManagementGroup(
                                categoriesCount = categoriesCount,
                                pluginsCount = pluginsCount,
                                enabledPluginsCount = enabledPluginsCount,
                                rootsCount = rootsCount,
                                cacheSummary = cacheSummary,
                                onOpenCategories = onOpenCategories,
                                onOpenPlugins = onOpenPlugins,
                                onOpenStorage = onOpenStorage,
                            )
                        }
                        item(key = "other-group") {
                            ProfileOtherGroup(
                                incognitoMode = incognitoMode,
                                appearanceSummary = appearanceSummary,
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
                        .widthIn(max = 760.dp)
                        .appVerticalScroll(scrollBehavior),
                    overscrollEffect = null,
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = combinedTop + 18.dp,
                        bottom = combinedBottom + 28.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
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
                            historyCount = historyCount,
                            cacheSummary = cacheSummary,
                            onOpenReadingStats = onOpenReadingStats,
                            onOpenUpdates = onOpenUpdates,
                            onOpenDownloads = onOpenDownloads,
                            onOpenHistory = onOpenHistory,
                        )
                    }
                    item(key = "management-group") {
                        ProfileManagementGroup(
                            categoriesCount = categoriesCount,
                            pluginsCount = pluginsCount,
                            enabledPluginsCount = enabledPluginsCount,
                            rootsCount = rootsCount,
                            cacheSummary = cacheSummary,
                            onOpenCategories = onOpenCategories,
                            onOpenPlugins = onOpenPlugins,
                            onOpenStorage = onOpenStorage,
                        )
                    }
                    item(key = "other-group") {
                        ProfileOtherGroup(
                            incognitoMode = incognitoMode,
                            appearanceSummary = appearanceSummary,
                            onToggleIncognito = onToggleIncognito,
                            onOpenSettings = onOpenSettings,
                        )
                    }
                }
            }
        }
    }
}
