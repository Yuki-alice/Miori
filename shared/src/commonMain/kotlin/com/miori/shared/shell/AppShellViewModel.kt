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
import com.miori.feature.browse.hub.PluginManagementPage
import com.miori.shared.di.PlatformDescriptor
import com.miori.shared.download.ChapterDownloadManager
import com.miori.shared.settings.SettingsCategory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement

enum class AppDestination {
    LIBRARY,
    EXPLORE,
    PROFILE,
}

@Immutable
data class AppShellState(
    val selectedDestination: AppDestination = AppDestination.LIBRARY,
    val platformName: String = "unknown",
    val appSettings: AppSettings = AppSettings(),
    val history: List<HistoryRecord> = emptyList(),
    val globalReaderPrefs: ReaderPreferences = ReaderPreferences(),
    val globalNovelPrefs: NovelPreferences = NovelPreferences(),
    val downloadCacheSummary: DownloadCacheSummary = DownloadCacheSummary(),
    val installedPlugins: List<InstalledPluginRecord> = emptyList(),
    val libraryOverview: LibraryOverviewStats = LibraryOverviewStats(),
    val todayReadingSeconds: Long = 0L,
)

sealed interface AppShellAction {
    sealed interface Navigation : AppShellAction
    sealed interface Mutation : AppShellAction

    data class SelectDestination(val destination: AppDestination) : Navigation
    data class OpenSourceBrowse(
        val sourceId: String,
        val initialQuery: String? = null,
        val initialFilters: Map<String, JsonElement>? = null,
        val initialChannelKey: String? = null,
    ) : Navigation

    data class ReplaceSourceBrowse(
        val sourceId: String,
        val initialChannelKey: String? = null,
    ) : Navigation

    data class OpenGlobalSearch(val initialQuery: String = "") : Navigation
    data object OpenPluginRepos : Navigation
    data class OpenPluginPage(val page: PluginManagementPage) : Navigation
    data object OpenReadingStats : Navigation
    data object OpenHistory : Navigation
    data object OpenUpdates : Navigation
    data object OpenDownloads : Navigation
    data object OpenCategories : Navigation
    data object OpenStorage : Navigation
    data object OpenSettings : Navigation
    data object OpenAboutLicenses : Navigation
    data class OpenSettingsCategory(val category: SettingsCategory) : Navigation

    data class OpenComicDetail(val mediaId: String) : Navigation
    data class OpenRemoteDetail(
        val sourceId: String,
        val externalId: String,
        val mediaType: MediaType = MediaType.COMIC,
    ) : Navigation

    data class OpenComicReader(val mediaId: String, val chapterId: String) : Navigation
    data class OpenNovelReader(val mediaId: String, val chapterId: String) : Navigation
    data object NavigateBack : Navigation
    data class SetThemeMode(val mode: AppThemeMode) : Mutation
    data class SetAccentPalette(val palette: AccentPalette) : Mutation
    data class SetTopBarBlurStyle(val style: TopBarBlurStyle) : Mutation
    data class SetBottomNavStyle(val style: BottomNavStyle) : Mutation
    data class SetBottomNavLabelMode(val mode: BottomNavLabelMode) : Mutation
    data class ToggleExploreChannelSubscription(val subscription: ExploreChannelSubscription) : Mutation
    data class SetIncognitoMode(val enabled: Boolean) : Mutation
    data class SetShowNsfw(val enabled: Boolean) : Mutation
    data class UpdateAutoDownload(val enabled: Boolean, val wifiOnly: Boolean) : Mutation
    data class SetAutoDeleteReadCache(val enabled: Boolean) : Mutation
    data class SetCacheLimitMb(val limitMb: Int) : Mutation
    data class UpdateGlobalReaderPrefs(val prefs: ReaderPreferences) : Mutation
    data class UpdateGlobalNovelPrefs(val prefs: NovelPreferences) : Mutation
    data class RemoveHistory(val mediaId: String) : Mutation
    data object ClearHistory : Mutation
    data object ClearDownloadCache : Mutation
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

    private val todayKey = ReadingStatsRepository.localDateKey()

    private val overviewAndTodayFlow = combine(
        readingStatsRepository.observeOverviewStats(),
        readingStatsRepository.observePeriodStats(todayKey, todayKey),
        pluginRepository.observePlugins(),
    ) { overview, todayPeriod, plugins ->
        Triple(overview, todayPeriod, plugins)
    }

    val state: StateFlow<AppShellState> = combine(
        appSettingsRepository.observeSettings(),
        libraryRepository.observeHistory(),
        libraryRepository.observeReaderPreferences(null),
        libraryRepository.observeNovelPreferences(null),
        downloadRepository.observeCacheSummary(),
        overviewAndTodayFlow,
    ) { values ->
        val settings = values[0] as AppSettings
        @Suppress("UNCHECKED_CAST")
        val history = values[1] as List<HistoryRecord>
        @Suppress("UNCHECKED_CAST")
        val (globalPrefs, _) = values[2] as Pair<ReaderPreferences, Boolean>
        @Suppress("UNCHECKED_CAST")
        val (globalNovelPrefs, _) = values[3] as Pair<NovelPreferences, Boolean>
        val cacheSummary = values[4] as DownloadCacheSummary
        @Suppress("UNCHECKED_CAST")
        val (overview, todayStats, plugins) = values[5] as Triple<
            LibraryOverviewStats,
            ReadingPeriodStats,
            List<InstalledPluginRecord>,
            >

        AppShellState(
            platformName = platform.name,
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

    fun onAction(action: AppShellAction.Mutation) {
        when (action) {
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
}
