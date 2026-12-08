package com.miori.feature.browse.hub

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppSettingsRepository
import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.database.repository.PluginRepoRecord
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.DeepLinkTarget
import com.miori.core.model.MediaItem
import com.miori.core.model.PageRequest
import com.miori.core.model.PluginCapability
import com.miori.core.model.RepoPluginEntry
import com.miori.feature.browse.resources.Res
import com.miori.feature.browse.resources.browse_hub_partial_update
import com.miori.feature.browse.resources.browse_hub_plugin_download_failed
import com.miori.feature.browse.resources.browse_hub_plugin_install_failed
import com.miori.feature.browse.resources.browse_hub_plugin_installed
import com.miori.feature.browse.resources.browse_hub_repository_removed
import com.miori.feature.browse.resources.browse_hub_search_failed
import com.miori.feature.browse.resources.browse_hub_search_no_sources
import com.miori.feature.browse.resources.browse_hub_sync_failed
import com.miori.feature.browse.resources.browse_hub_synced_repository
import com.miori.feature.browse.resources.browse_hub_uninstalled_plugin
import com.miori.feature.browse.resources.browse_hub_updated_plugins
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.OfflineDemoPluginScript
import com.miori.plugin.engine.PluginManager
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

enum class BrowseHubTab {
    SOURCES,
    GLOBAL_SEARCH,
    REPOS,
}

@Immutable
data class SourceSearchGroup(
    val plugin: InstalledPluginRecord,
    val isLoading: Boolean = false,
    val items: List<MediaItem> = emptyList(),
    val error: String? = null,
)

@Immutable
data class DeepLinkMatch(
    val plugin: InstalledPluginRecord,
    val target: DeepLinkTarget,
)

@Immutable
data class BrowseHubUiState(
    val selectedTab: BrowseHubTab = BrowseHubTab.SOURCES,
    val plugins: List<InstalledPluginRecord> = emptyList(),
    val hiddenNsfwCount: Int = 0,
    val showNsfw: Boolean = false,
    val repos: List<PluginRepoRecord> = emptyList(),
    val repoEntries: Map<String, List<RepoPluginEntry>> = emptyMap(),
    val outdatedPlugins: Map<String, RepoPluginEntry> = emptyMap(),
    val globalQuery: String = "",
    val deepLinkMatches: List<DeepLinkMatch> = emptyList(),
    val globalResults: List<SourceSearchGroup> = emptyList(),
    val isBusy: Boolean = false,
    val message: String? = null,
    val showAddRepoDialog: Boolean = false,
    val showInstallUrlDialog: Boolean = false,
    val showPasteScriptDialog: Boolean = false,
    val activeSettingsPlugin: InstalledPluginRecord? = null,
    val activeAuthPlugin: InstalledPluginRecord? = null,
)

sealed interface BrowseHubAction {
    data class SelectTab(val tab: BrowseHubTab) : BrowseHubAction
    data class TogglePluginEnabled(val pluginId: String, val enabled: Boolean) : BrowseHubAction
    data class UninstallPlugin(val pluginId: String) : BrowseHubAction
    data object InstallDemoPlugin : BrowseHubAction
    data class InstallFromScript(val scriptCode: String, val fileName: String = "local.js") : BrowseHubAction
    data class InstallFromUrl(val scriptUrl: String, val repoUrl: String? = null) : BrowseHubAction
    data object UpdateAllOutdatedPlugins : BrowseHubAction
    data class SubscribeRepo(val repoUrl: String) : BrowseHubAction
    data class SyncRepo(val repoUrl: String) : BrowseHubAction
    data class DeleteRepo(val repoId: String) : BrowseHubAction
    data class UpdateGlobalQuery(val query: String) : BrowseHubAction
    data object SubmitGlobalSearch : BrowseHubAction
    data class SetAddRepoDialog(val visible: Boolean) : BrowseHubAction
    data class SetInstallUrlDialog(val visible: Boolean) : BrowseHubAction
    data class SetPasteScriptDialog(val visible: Boolean) : BrowseHubAction
    data class OpenPluginSettings(val plugin: InstalledPluginRecord?) : BrowseHubAction
    data class OpenPluginAuth(val plugin: InstalledPluginRecord?) : BrowseHubAction
    data object DismissMessage : BrowseHubAction
}

class BrowseHubViewModel(
    private val pluginRepository: PluginRepository,
    private val pluginManager: PluginManager,
    private val recoveryUseCase: ExecutePluginWithRecoveryUseCase,
    appSettingsRepository: AppSettingsRepository? = null,
) : ViewModel() {

    private val control = MutableStateFlow(ControlState())
    private val settingsFlow = appSettingsRepository?.observeSettings() ?: flowOf(AppSettings())

    val state: StateFlow<BrowseHubUiState> = combine(
        pluginRepository.observePlugins(),
        pluginRepository.observeRepos(),
        settingsFlow,
        control,
    ) { plugins, repos, settings, ctrl ->
        val showNsfw = settings.showNsfw
        val visiblePlugins = if (showNsfw) plugins else plugins.filter { !it.manifest.nsfw }
        val hiddenNsfwCount = plugins.size - visiblePlugins.size
        val filteredRepoEntries = if (showNsfw) {
            ctrl.repoEntries
        } else {
            ctrl.repoEntries.mapValues { (_, list) -> list.filter { !it.nsfw } }
        }
        val outdated = buildOutdatedMap(visiblePlugins, filteredRepoEntries)

        BrowseHubUiState(
            selectedTab = ctrl.selectedTab,
            plugins = visiblePlugins,
            hiddenNsfwCount = hiddenNsfwCount,
            showNsfw = showNsfw,
            repos = repos,
            repoEntries = filteredRepoEntries,
            outdatedPlugins = outdated,
            globalQuery = ctrl.globalQuery,
            deepLinkMatches = ctrl.deepLinkMatches,
            globalResults = ctrl.globalResults,
            isBusy = ctrl.isBusy,
            message = ctrl.message,
            showAddRepoDialog = ctrl.showAddRepoDialog,
            showInstallUrlDialog = ctrl.showInstallUrlDialog,
            showPasteScriptDialog = ctrl.showPasteScriptDialog,
            activeSettingsPlugin = ctrl.activeSettingsPlugin,
            activeAuthPlugin = ctrl.activeAuthPlugin,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BrowseHubUiState(),
    )

    fun onAction(action: BrowseHubAction) {
        when (action) {
            is BrowseHubAction.SelectTab -> control.update { it.copy(selectedTab = action.tab) }
            is BrowseHubAction.TogglePluginEnabled -> {
                viewModelScope.launch {
                    pluginManager.setPluginEnabled(action.pluginId, action.enabled)
                }
            }
            is BrowseHubAction.UninstallPlugin -> {
                viewModelScope.launch {
                    pluginManager.uninstallPlugin(action.pluginId)
                    val message = getString(Res.string.browse_hub_uninstalled_plugin, action.pluginId)
                    control.update { it.copy(message = message) }
                }
            }
            BrowseHubAction.InstallDemoPlugin -> {
                installScript(OfflineDemoPluginScript.code, "offline_showcase.js")
            }
            is BrowseHubAction.InstallFromScript -> {
                installScript(action.scriptCode, action.fileName)
            }
            is BrowseHubAction.InstallFromUrl -> {
                installUrl(action.scriptUrl, action.repoUrl)
            }
            BrowseHubAction.UpdateAllOutdatedPlugins -> updateAllOutdated()
            is BrowseHubAction.SubscribeRepo -> syncRepo(action.repoUrl, closeDialog = true)
            is BrowseHubAction.SyncRepo -> syncRepo(action.repoUrl, closeDialog = false)
            is BrowseHubAction.DeleteRepo -> {
                viewModelScope.launch {
                    pluginRepository.deleteRepo(action.repoId)
                    val message = getString(Res.string.browse_hub_repository_removed)
                    control.update { it.copy(message = message) }
                }
            }
            is BrowseHubAction.UpdateGlobalQuery -> {
                control.update { it.copy(globalQuery = action.query) }
            }
            BrowseHubAction.SubmitGlobalSearch -> runGlobalSearch()
            is BrowseHubAction.SetAddRepoDialog -> {
                control.update { it.copy(showAddRepoDialog = action.visible) }
            }
            is BrowseHubAction.SetInstallUrlDialog -> {
                control.update { it.copy(showInstallUrlDialog = action.visible) }
            }
            is BrowseHubAction.SetPasteScriptDialog -> {
                control.update { it.copy(showPasteScriptDialog = action.visible) }
            }
            is BrowseHubAction.OpenPluginSettings -> {
                control.update { it.copy(activeSettingsPlugin = action.plugin) }
            }
            is BrowseHubAction.OpenPluginAuth -> {
                control.update { it.copy(activeAuthPlugin = action.plugin) }
            }
            BrowseHubAction.DismissMessage -> {
                control.update { it.copy(message = null) }
            }
        }
    }

    private fun buildOutdatedMap(
        plugins: List<InstalledPluginRecord>,
        repoEntries: Map<String, List<RepoPluginEntry>>,
    ): Map<String, RepoPluginEntry> {
        if (repoEntries.isEmpty()) return emptyMap()
        val entriesById = mutableMapOf<String, RepoPluginEntry>()
        repoEntries.values.flatten().forEach { entry ->
            val currentBest = entriesById[entry.id]
            if (currentBest == null || VersionComparator.isNewer(entry.version, currentBest.version)) {
                entriesById[entry.id] = entry
            }
        }
        val outdated = mutableMapOf<String, RepoPluginEntry>()
        for (plugin in plugins) {
            val remote = entriesById[plugin.manifest.id] ?: continue
            if (VersionComparator.isNewer(remote.version, plugin.manifest.version)) {
                outdated[plugin.manifest.id] = remote
            }
        }
        return outdated
    }

    private fun updateAllOutdated() {
        val currentOutdated = state.value.outdatedPlugins
        if (currentOutdated.isEmpty()) return
        val repoUrlByPluginId = mutableMapOf<String, String>()
        state.value.repoEntries.forEach { (repoUrl, entries) ->
            entries.forEach { entry ->
                repoUrlByPluginId.putIfAbsent(entry.id, repoUrl)
            }
        }
        viewModelScope.launch {
            control.update { it.copy(isBusy = true, message = null) }
            var successCount = 0
            var failCount = 0
            for ((pluginId, entry) in currentOutdated) {
                val ok = runCatching {
                    pluginManager.installFromUrl(entry.scriptUrl, repoUrlByPluginId[pluginId])
                }.isSuccess
                if (ok) successCount++ else failCount++
            }
            val message = if (failCount == 0) {
                getString(Res.string.browse_hub_updated_plugins, successCount)
            } else {
                getString(Res.string.browse_hub_partial_update, successCount, failCount)
            }
            control.update { it.copy(isBusy = false, message = message) }
        }
    }

    private fun installScript(scriptCode: String, fileName: String) {
        viewModelScope.launch {
            control.update { it.copy(isBusy = true, message = null) }
            runCatching {
                pluginManager.installFromScript(scriptCode, scriptName = fileName)
            }.onSuccess { installed ->
                val message = getString(Res.string.browse_hub_plugin_installed, installed.manifest.name, installed.manifest.version)
                control.update {
                    it.copy(
                        isBusy = false,
                        showPasteScriptDialog = false,
                        message = message,
                    )
                }
            }.onFailure { err ->
                val message = getString(Res.string.browse_hub_plugin_install_failed, err.message ?: err)
                control.update { it.copy(isBusy = false, message = message) }
            }
        }
    }

    private fun installUrl(scriptUrl: String, repoUrl: String?) {
        if (scriptUrl.isBlank()) return
        viewModelScope.launch {
            control.update { it.copy(isBusy = true, message = null) }
            runCatching {
                pluginManager.installFromUrl(scriptUrl, repoUrl)
            }.onSuccess { installed ->
                val message = getString(Res.string.browse_hub_plugin_installed, installed.manifest.name, installed.manifest.version)
                control.update {
                    it.copy(
                        isBusy = false,
                        showInstallUrlDialog = false,
                        message = message,
                    )
                }
            }.onFailure { err ->
                val message = getString(Res.string.browse_hub_plugin_download_failed, err.message ?: err)
                control.update { it.copy(isBusy = false, message = message) }
            }
        }
    }

    private fun syncRepo(repoUrl: String, closeDialog: Boolean) {
        if (repoUrl.isBlank()) return
        viewModelScope.launch {
            control.update { it.copy(isBusy = true, message = null) }
            runCatching {
                pluginManager.subscribeAndFetchRepo(repoUrl)
            }.onSuccess { (repo, index) ->
                val message = getString(Res.string.browse_hub_synced_repository, repo.name, index.plugins.size)
                control.update { current ->
                    current.copy(
                        isBusy = false,
                        showAddRepoDialog = if (closeDialog) false else current.showAddRepoDialog,
                        repoEntries = current.repoEntries + (repo.url to index.plugins),
                        message = message,
                    )
                }
            }.onFailure { err ->
                val message = getString(Res.string.browse_hub_sync_failed, err.message ?: err)
                control.update { it.copy(isBusy = false, message = message) }
            }
        }
    }

    private fun runGlobalSearch() {
        val query = control.value.globalQuery.trim()
        if (query.isEmpty()) return
        val allowNsfw = state.value.showNsfw
        viewModelScope.launch {
            val allEnabled = pluginRepository.getEnabledPlugins()
                .filter { allowNsfw || !it.manifest.nsfw }
            val searchable = allEnabled.filter {
                PluginCapability.SEARCH in it.manifest.capabilities || it.manifest.capabilities.isEmpty()
            }
            if (allEnabled.isEmpty()) {
                val message = getString(Res.string.browse_hub_search_no_sources)
                control.update { it.copy(message = message) }
                return@launch
            }
            control.update {
                it.copy(
                    deepLinkMatches = emptyList(),
                    globalResults = searchable.map { p -> SourceSearchGroup(plugin = p, isLoading = true) },
                )
            }

            // Concurrently check resolveDeepLink & text search
            val deepLinks = coroutineScope {
                allEnabled.map { plugin ->
                    async {
                        val target = runCatching {
                            pluginManager.getSession(plugin.manifest.id).resolveDeepLink(query)
                        }.getOrNull()
                        if (target != null) DeepLinkMatch(plugin, target) else null
                    }
                }.awaitAll().filterNotNull()
            }
            control.update { it.copy(deepLinkMatches = deepLinks) }

            val updated = coroutineScope {
                searchable.map { plugin ->
                    async {
                        val result = runCatching {
                            recoveryUseCase {
                                val session = pluginManager.getSession(plugin.manifest.id)
                                session.search(query = query, req = PageRequest(page = 1))
                            }
                        }
                        result.fold(
                            onSuccess = { paged ->
                                SourceSearchGroup(plugin = plugin, isLoading = false, items = paged.items)
                            },
                            onFailure = { err ->
                                SourceSearchGroup(
                                    plugin = plugin,
                                    isLoading = false,
                                    error = err.message ?: getString(Res.string.browse_hub_search_failed),
                                )
                            },
                        )
                    }
                }.awaitAll()
            }
            control.update { it.copy(globalResults = updated) }
        }
    }

    private data class ControlState(
        val selectedTab: BrowseHubTab = BrowseHubTab.SOURCES,
        val repoEntries: Map<String, List<RepoPluginEntry>> = emptyMap(),
        val globalQuery: String = "",
        val deepLinkMatches: List<DeepLinkMatch> = emptyList(),
        val globalResults: List<SourceSearchGroup> = emptyList(),
        val isBusy: Boolean = false,
        val message: String? = null,
        val showAddRepoDialog: Boolean = false,
        val showInstallUrlDialog: Boolean = false,
        val showPasteScriptDialog: Boolean = false,
        val activeSettingsPlugin: InstalledPluginRecord? = null,
        val activeAuthPlugin: InstalledPluginRecord? = null,
    )
}
