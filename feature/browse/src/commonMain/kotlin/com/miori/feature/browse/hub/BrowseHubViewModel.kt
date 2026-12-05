package com.miori.feature.browse.hub

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.database.repository.PluginRepoRecord
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.MediaItem
import com.miori.core.model.PageRequest
import com.miori.core.model.PluginCapability
import com.miori.core.model.RepoPluginEntry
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BrowseHubTab(val title: String) {
    SOURCES("已装图源"),
    GLOBAL_SEARCH("全局搜索"),
    REPOS("仓库与安装"),
}

@Immutable
data class SourceSearchGroup(
    val plugin: InstalledPluginRecord,
    val isLoading: Boolean = false,
    val items: List<MediaItem> = emptyList(),
    val error: String? = null,
)

@Immutable
data class BrowseHubUiState(
    val selectedTab: BrowseHubTab = BrowseHubTab.SOURCES,
    val plugins: List<InstalledPluginRecord> = emptyList(),
    val repos: List<PluginRepoRecord> = emptyList(),
    val repoEntries: Map<String, List<RepoPluginEntry>> = emptyMap(),
    val globalQuery: String = "",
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
) : ViewModel() {

    private val control = MutableStateFlow(ControlState())

    val state: StateFlow<BrowseHubUiState> = combine(
        pluginRepository.observePlugins(),
        pluginRepository.observeRepos(),
        control,
    ) { plugins, repos, ctrl ->
        BrowseHubUiState(
            selectedTab = ctrl.selectedTab,
            plugins = plugins,
            repos = repos,
            repoEntries = ctrl.repoEntries,
            globalQuery = ctrl.globalQuery,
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
                    control.update { it.copy(message = "已卸载图源：${action.pluginId}") }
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
            is BrowseHubAction.SubscribeRepo -> syncRepo(action.repoUrl, closeDialog = true)
            is BrowseHubAction.SyncRepo -> syncRepo(action.repoUrl, closeDialog = false)
            is BrowseHubAction.DeleteRepo -> {
                viewModelScope.launch {
                    pluginRepository.deleteRepo(action.repoId)
                    control.update { it.copy(message = "已移除订阅仓库") }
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

    private fun installScript(scriptCode: String, fileName: String) {
        viewModelScope.launch {
            control.update { it.copy(isBusy = true, message = null) }
            runCatching {
                pluginManager.installFromScript(scriptCode, scriptName = fileName)
            }.onSuccess { installed ->
                control.update {
                    it.copy(
                        isBusy = false,
                        showPasteScriptDialog = false,
                        message = "已安装图源：${installed.manifest.name} v${installed.manifest.version}",
                    )
                }
            }.onFailure { err ->
                control.update {
                    it.copy(isBusy = false, message = "安装失败：${err.message ?: err}")
                }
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
                control.update {
                    it.copy(
                        isBusy = false,
                        showInstallUrlDialog = false,
                        message = "已安装图源：${installed.manifest.name} v${installed.manifest.version}",
                    )
                }
            }.onFailure { err ->
                control.update {
                    it.copy(isBusy = false, message = "下载安装失败：${err.message ?: err}")
                }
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
                control.update { current ->
                    current.copy(
                        isBusy = false,
                        showAddRepoDialog = if (closeDialog) false else current.showAddRepoDialog,
                        repoEntries = current.repoEntries + (repo.url to index.plugins),
                        message = "已同步仓库「${repo.name}」，包含 ${index.plugins.size} 个插件",
                    )
                }
            }.onFailure { err ->
                control.update {
                    it.copy(isBusy = false, message = "仓库同步失败：${err.message ?: err}")
                }
            }
        }
    }

    private fun runGlobalSearch() {
        val query = control.value.globalQuery.trim()
        if (query.isEmpty()) return
        viewModelScope.launch {
            val enabled = pluginRepository.getEnabledPlugins()
                .filter { PluginCapability.SEARCH in it.manifest.capabilities || it.manifest.capabilities.isEmpty() }
            if (enabled.isEmpty()) {
                control.update { it.copy(message = "请先安装并启用至少一个支持搜索的图源插件") }
                return@launch
            }
            control.update {
                it.copy(
                    globalResults = enabled.map { p -> SourceSearchGroup(plugin = p, isLoading = true) },
                )
            }

            val updated = coroutineScope {
                enabled.map { plugin ->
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
                                    error = err.message ?: "搜索失败",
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
