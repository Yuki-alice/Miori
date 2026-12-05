package com.miori.shared.shell

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppSettingsRepository
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.HistoryRecord
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.NovelPreferences
import com.miori.core.database.repository.ReaderPreferences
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
    UPDATES("更新"),
    BROWSE("浏览"),
    HISTORY("历史"),
    SETTINGS("设置"),
}

sealed interface ShellRoute {
    data object MainTabs : ShellRoute

    data class SourceBrowse(
        val sourceId: String,
        val initialQuery: String? = null,
        val initialFilters: Map<String, JsonElement>? = null,
    ) : ShellRoute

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
) {
    val currentRoute: ShellRoute get() = backStack.lastOrNull() ?: ShellRoute.MainTabs
}

sealed interface AppShellAction {
    data class SelectDestination(val destination: AppDestination) : AppShellAction
    data class OpenSourceBrowse(
        val sourceId: String,
        val initialQuery: String? = null,
        val initialFilters: Map<String, JsonElement>? = null,
    ) : AppShellAction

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
) : ViewModel() {

    private val shellControl = MutableStateFlow(ShellControlState(platformName = platform.name))

    val state: StateFlow<AppShellState> = combine(
        shellControl,
        appSettingsRepository.observeSettings(),
        libraryRepository.observeHistory(),
        libraryRepository.observeReaderPreferences(null),
        libraryRepository.observeNovelPreferences(null),
        downloadRepository.observeCacheSummary(),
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

        AppShellState(
            selectedDestination = ctrl.selectedDestination,
            backStack = ctrl.backStack,
            platformName = ctrl.platformName,
            appSettings = settings,
            history = history,
            globalReaderPrefs = globalPrefs,
            globalNovelPrefs = globalNovelPrefs,
            downloadCacheSummary = cacheSummary,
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
                shellControl.update {
                    it.copy(
                        backStack = it.backStack + ShellRoute.SourceBrowse(
                            sourceId = action.sourceId,
                            initialQuery = action.initialQuery,
                            initialFilters = action.initialFilters,
                        ),
                    )
                }
            }
            is AppShellAction.OpenComicDetail -> {
                shellControl.update {
                    it.copy(backStack = it.backStack + ShellRoute.ComicDetail(mediaId = action.mediaId))
                }
            }
            is AppShellAction.OpenRemoteDetail -> {
                shellControl.update {
                    it.copy(
                        backStack = it.backStack + ShellRoute.ComicDetail(
                            sourceId = action.sourceId,
                            externalId = action.externalId,
                            mediaType = action.mediaType,
                        ),
                    )
                }
            }
            is AppShellAction.OpenComicReader -> {
                shellControl.update {
                    it.copy(backStack = it.backStack + ShellRoute.ComicReader(action.mediaId, action.chapterId))
                }
            }
            is AppShellAction.OpenNovelReader -> {
                shellControl.update {
                    it.copy(backStack = it.backStack + ShellRoute.NovelReader(action.mediaId, action.chapterId))
                }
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
                viewModelScope.launch {
                    appSettingsRepository.update { it.copy(autoDeleteReadCache = action.enabled) }
                }
            }
            is AppShellAction.SetCacheLimitMb -> {
                viewModelScope.launch {
                    appSettingsRepository.update { it.copy(cacheLimitMb = action.limitMb) }
                }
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

    private data class ShellControlState(
        val selectedDestination: AppDestination = AppDestination.LIBRARY,
        val backStack: List<ShellRoute> = listOf(ShellRoute.MainTabs),
        val platformName: String = "unknown",
    )
}
