package com.miori.shared.shell

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miori.core.database.repository.AccentPalette
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppSettingsRepository
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.BottomNavLabelMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.ExploreChannelSubscription
import com.miori.core.database.repository.HistoryRecord
import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.database.repository.LibraryOverviewStats
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.NovelPreferences
import com.miori.core.database.repository.PluginRepository
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.ReadingPeriodStats
import com.miori.core.database.repository.ReadingStatsRepository
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.MediaType
import com.miori.shared.di.PlatformDescriptor
import com.miori.shared.download.ChapterDownloadManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement

enum class AppDestination(val title: String) {
    LIBRARY("书架"),
    EXPLORE("探索"),
    PROFILE("我的"),
}

sealed interface ShellRoute {
    data object MainTabs : ShellRoute

    data class SourceBrowse(
        val sourceId: String,
        val initialQuery: String? = null,
        val initialFilters: Map<String, JsonElement>? = null,
        val initialChannelKey: String? = null,
    ) : ShellRoute

    data class GlobalSearch(val initialQuery: String = "") : ShellRoute
    data object PluginRepos : ShellRoute
    data object ReadingStats : ShellRoute
    data object History : ShellRoute
    data object Updates : ShellRoute
    data object Downloads : ShellRoute
    data object Categories : ShellRoute
    data object Storage : ShellRoute
    data object Settings : ShellRoute

    data class ComicDetail(
        val mediaId: String? = null,
        val sourceId: String? = null,
        val externalId: String? = null,
        val mediaType: MediaType = MediaType.COMIC,
    ) : ShellRoute

    data class ComicReader(val mediaId: String, val chapterId: String) : ShellRoute

    data class NovelReader(val mediaId: String, val chapterId: String) : ShellRoute
}

@Immutable
data class AppShellState(
    val selectedDestination: AppDestination = AppDestination.LIBRARY,
    val backStack: List<ShellRoute> = listOf(ShellRoute.MainTabs),
    val platformName: String = "unknown",
    val appSettings: AppSettings = AppSettings(),
    val history: List<HistoryRecord> = emptyList(),
    val globalReaderPrefs: ReaderPreferences = ReaderPreferences(),
    val globalNovelPrefs: NovelPreferences = NovelPreferences(),
    val downloadCacheSummary: DownloadCacheSummary = DownloadCacheSummary(),
    val installedPlugins: List<InstalledPluginRecord> = emptyList(),
    val libraryOverview: LibraryOverviewStats = LibraryOverviewStats(),
    val todayReadingSeconds: Long = 0L,
) {
    val currentRoute: ShellRoute get() = backStack.lastOrNull() ?: ShellRoute.MainTabs
}

sealed interface AppShellAction {
    data class SelectDestination(val destination: AppDestination) : AppShellAction
    data class OpenSourceBrowse(
        val sourceId: String,
        val initialQuery: String? = null,
        val initialFilters: Map<String, JsonElement>? = null,
        val initialChannelKey: String? = null,
    ) : AppShellAction

    data class ReplaceSourceBrowse(
        val sourceId: String,
        val initialChannelKey: String? = null,
    ) : AppShellAction

    data class OpenGlobalSearch(val initialQuery: String = "") : AppShellAction
    data object OpenPluginRepos : AppShellAction
    data object OpenReadingStats : AppShellAction
    data object OpenHistory : AppShellAction
    data object OpenUpdates : AppShellAction
    data object OpenDownloads : AppShellAction
    data object OpenCategories : AppShellAction
    data object OpenStorage : AppShellAction
    data object OpenSettings : AppShellAction

    data class OpenComicDetail(val mediaId: String) : AppShellAction
    data class OpenRemoteDetail(
        val sourceId: String,
        val externalId: String,
        val mediaType: MediaType = MediaType.COMIC,
    ) : AppShellAction

    data class OpenComicReader(val mediaId: String, val chapterId: String) : AppShellAction
    data class OpenNovelReader(val mediaId: String, val chapterId: String) : AppShellAction
    data object NavigateBack : AppShellAction
    data class SetThemeMode(val mode: AppThemeMode) : AppShellAction
    data class SetAccentPalette(val palette: AccentPalette) : AppShellAction
    data class SetTopBarBlurStyle(val style: TopBarBlurStyle) : AppShellAction
    data class SetBottomNavStyle(val style: BottomNavStyle) : AppShellAction
    data class SetBottomNavLabelMode(val mode: BottomNavLabelMode) : AppShellAction
    data class ToggleExploreChannelSubscription(val subscription: ExploreChannelSubscription) : AppShellAction
    data class SetIncognitoMode(val enabled: Boolean) : AppShellAction
    data class SetShowNsfw(val enabled: Boolean) : AppShellAction
    data class UpdateAutoDownload(val enabled: Boolean, val wifiOnly: Boolean) : AppShellAction
    data class SetAutoDeleteReadCache(val enabled: Boolean) : AppShellAction
    data class SetCacheLimitMb(val limitMb: Int) : AppShellAction
    data class UpdateGlobalReaderPrefs(val prefs: ReaderPreferences) : AppShellAction
    data class UpdateGlobalNovelPrefs(val prefs: NovelPreferences) : AppShellAction
    data class RemoveHistory(val mediaId: String) : AppShellAction
    data object ClearHistory : AppShellAction
    data object ClearDownloadCache : AppShellAction
}

class AppShellViewModel(
    platform: PlatformDescriptor,
    private val libraryRepository: LibraryRepository,
    downloadRepository: DownloadRepository,
    private val downloadManager: ChapterDownloadManager,
    private val appSettingsRepository: AppSettingsRepository,
    pluginRepository: PluginRepository,
    readingStatsRepository: ReadingStatsRepository,
) : ViewModel() {

    private val shellControl = MutableStateFlow(ShellControlState(platformName = platform.name))
    private val todayKey = ReadingStatsRepository.localDateKey()

    private val overviewAndTodayFlow = combine(
        readingStatsRepository.observeOverviewStats(),
        readingStatsRepository.observePeriodStats(todayKey, todayKey),
        pluginRepository.observePlugins(),
    ) { overview, todayPeriod, plugins ->
        Triple(overview, todayPeriod, plugins)
    }

    val state: StateFlow<AppShellState> = combine(
        shellControl,
        appSettingsRepository.observeSettings(),
        libraryRepository.observeHistory(),
        libraryRepository.observeReaderPreferences(null),
        libraryRepository.observeNovelPreferences(null),
        downloadRepository.observeCacheSummary(),
        overviewAndTodayFlow,
    ) { values ->
        val ctrl = values[0] as ShellControlState
        val settings = values[1] as AppSettings
        @Suppress("UNCHECKED_CAST")
        val history = values[2] as List<HistoryRecord>
        @Suppress("UNCHECKED_CAST")
        val (globalPrefs, _) = values[3] as Pair<ReaderPreferences, Boolean>
        @Suppress("UNCHECKED_CAST")
        val (globalNovelPrefs, _) = values[4] as Pair<NovelPreferences, Boolean>
        val cacheSummary = values[5] as DownloadCacheSummary
        @Suppress("UNCHECKED_CAST")
        val (overview, todayStats, plugins) = values[6] as Triple<
            LibraryOverviewStats,
            ReadingPeriodStats,
            List<InstalledPluginRecord>,
            >

        AppShellState(
            selectedDestination = ctrl.selectedDestination,
            backStack = ctrl.backStack,
            platformName = ctrl.platformName,
            appSettings = settings,
            history = history,
            globalReaderPrefs = globalPrefs,
            globalNovelPrefs = globalNovelPrefs,
            downloadCacheSummary = cacheSummary,
            installedPlugins = plugins,
            libraryOverview = overview,
            todayReadingSeconds = todayStats.totalSeconds,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppShellState(platformName = platform.name),
    )

    fun onAction(action: AppShellAction) {
        when (action) {
            is AppShellAction.SelectDestination -> {
                shellControl.update {
                    it.copy(
                        selectedDestination = action.destination,
                        backStack = listOf(ShellRoute.MainTabs),
                    )
                }
            }
            is AppShellAction.OpenSourceBrowse -> {
                pushRoute(
                    ShellRoute.SourceBrowse(
                        sourceId = action.sourceId,
                        initialQuery = action.initialQuery,
                        initialFilters = action.initialFilters,
                        initialChannelKey = action.initialChannelKey,
                    ),
                )
            }
            is AppShellAction.ReplaceSourceBrowse -> {
                shellControl.update { current ->
                    val replacement = ShellRoute.SourceBrowse(
                        sourceId = action.sourceId,
                        initialChannelKey = action.initialChannelKey,
                    )
                    val stack = if (current.backStack.lastOrNull() is ShellRoute.SourceBrowse) {
                        current.backStack.dropLast(1) + replacement
                    } else {
                        current.backStack + replacement
                    }
                    current.copy(backStack = stack)
                }
            }
            is AppShellAction.OpenGlobalSearch -> pushRoute(ShellRoute.GlobalSearch(action.initialQuery))
            AppShellAction.OpenPluginRepos -> pushRoute(ShellRoute.PluginRepos)
            AppShellAction.OpenReadingStats -> pushRoute(ShellRoute.ReadingStats)
            AppShellAction.OpenHistory -> pushRoute(ShellRoute.History)
            AppShellAction.OpenUpdates -> pushRoute(ShellRoute.Updates)
            AppShellAction.OpenDownloads -> pushRoute(ShellRoute.Downloads)
            AppShellAction.OpenCategories -> pushRoute(ShellRoute.Categories)
            AppShellAction.OpenStorage -> pushRoute(ShellRoute.Storage)
            AppShellAction.OpenSettings -> pushRoute(ShellRoute.Settings)

            is AppShellAction.OpenComicDetail -> {
                pushRoute(ShellRoute.ComicDetail(mediaId = action.mediaId))
            }
            is AppShellAction.OpenRemoteDetail -> {
                pushRoute(
                    ShellRoute.ComicDetail(
                        sourceId = action.sourceId,
                        externalId = action.externalId,
                        mediaType = action.mediaType,
                    ),
                )
            }
            is AppShellAction.OpenComicReader -> {
                pushRoute(ShellRoute.ComicReader(action.mediaId, action.chapterId))
            }
            is AppShellAction.OpenNovelReader -> {
                pushRoute(ShellRoute.NovelReader(action.mediaId, action.chapterId))
            }
            AppShellAction.NavigateBack -> {
                shellControl.update {
                    if (it.backStack.size > 1) {
                        it.copy(backStack = it.backStack.dropLast(1))
                    } else {
                        it
                    }
                }
            }
            is AppShellAction.SetThemeMode -> {
                viewModelScope.launch { appSettingsRepository.update { it.copy(themeMode = action.mode) } }
            }
            is AppShellAction.SetAccentPalette -> {
                viewModelScope.launch { appSettingsRepository.update { it.copy(accentPalette = action.palette) } }
            }
            is AppShellAction.SetTopBarBlurStyle -> {
                viewModelScope.launch { appSettingsRepository.update { it.copy(topBarBlurStyle = action.style) } }
            }
            is AppShellAction.SetBottomNavStyle -> {
                viewModelScope.launch { appSettingsRepository.update { it.copy(bottomNavStyle = action.style) } }
            }
            is AppShellAction.SetBottomNavLabelMode -> {
                viewModelScope.launch { appSettingsRepository.update { it.copy(bottomNavLabelMode = action.mode) } }
            }
            is AppShellAction.ToggleExploreChannelSubscription -> {
                viewModelScope.launch {
                    appSettingsRepository.update { current ->
                        val existing = current.exploreSubscriptions
                        val exists = existing.any {
                            it.sourceId == action.subscription.sourceId &&
                                it.channelKey == action.subscription.channelKey
                        }
                        val next = if (exists) {
                            existing.filterNot {
                                it.sourceId == action.subscription.sourceId &&
                                    it.channelKey == action.subscription.channelKey
                            }
                        } else {
                            existing + action.subscription
                        }
                        current.copy(exploreSubscriptions = next)
                    }
                }
            }
            is AppShellAction.SetIncognitoMode -> {
                viewModelScope.launch { appSettingsRepository.update { it.copy(incognitoMode = action.enabled) } }
            }
            is AppShellAction.SetShowNsfw -> {
                viewModelScope.launch { appSettingsRepository.update { it.copy(showNsfw = action.enabled) } }
            }
            is AppShellAction.UpdateAutoDownload -> {
                viewModelScope.launch {
                    appSettingsRepository.update {
                        it.copy(autoDownloadOnUpdate = action.enabled, autoDownloadWifiOnly = action.wifiOnly)
                    }
                }
            }
            is AppShellAction.SetAutoDeleteReadCache -> {
                viewModelScope.launch { appSettingsRepository.update { it.copy(autoDeleteReadCache = action.enabled) } }
            }
            is AppShellAction.SetCacheLimitMb -> {
                viewModelScope.launch { appSettingsRepository.update { it.copy(cacheLimitMb = action.limitMb) } }
            }
            is AppShellAction.UpdateGlobalReaderPrefs -> {
                viewModelScope.launch {
                    libraryRepository.saveReaderPreferences(ReaderPreferences.GLOBAL_SCOPE_ID, action.prefs)
                }
            }
            is AppShellAction.UpdateGlobalNovelPrefs -> {
                viewModelScope.launch {
                    libraryRepository.saveNovelPreferences(NovelPreferences.GLOBAL_SCOPE_ID, action.prefs)
                }
            }
            is AppShellAction.RemoveHistory -> {
                viewModelScope.launch { libraryRepository.removeHistory(action.mediaId) }
            }
            AppShellAction.ClearHistory -> {
                viewModelScope.launch { libraryRepository.clearHistory() }
            }
            AppShellAction.ClearDownloadCache -> {
                viewModelScope.launch { downloadManager.clearAllDownloads() }
            }
        }
    }

    private fun pushRoute(route: ShellRoute) {
        shellControl.update { current ->
            if (current.backStack.lastOrNull() == route) current
            else current.copy(backStack = current.backStack + route)
        }
    }

    private data class ShellControlState(
        val selectedDestination: AppDestination = AppDestination.LIBRARY,
        val backStack: List<ShellRoute> = listOf(ShellRoute.MainTabs),
        val platformName: String = "unknown",
    )
}
