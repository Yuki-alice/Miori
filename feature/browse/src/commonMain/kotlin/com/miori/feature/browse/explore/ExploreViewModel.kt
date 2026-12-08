package com.miori.feature.browse.explore

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppSettingsRepository
import com.miori.core.database.repository.ExploreChannelSubscription
import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.MediaItem
import com.miori.core.model.PageRequest
import com.miori.core.model.PluginCapability
import com.miori.core.model.SourceFailure
import com.miori.core.model.toSourceFailure
import com.miori.core.ui.components.resolveMessage
import com.miori.feature.browse.resources.Res
import com.miori.feature.browse.resources.browse_channel_latest
import com.miori.feature.browse.resources.browse_channel_popular
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

@Immutable
data class ExploreChannelOption(
    val sourceId: String,
    val channelKey: String,
    val channelTitle: String,
)

@Immutable
data class ExploreShelfState(
    val subscription: ExploreChannelSubscription,
    val plugin: InstalledPluginRecord,
    val items: List<MediaItem> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val failure: SourceFailure? = null,
)

@Immutable
data class ExploreUiState(
    val visiblePlugins: List<InstalledPluginRecord> = emptyList(),
    val activeSubscriptions: List<ExploreChannelSubscription> = emptyList(),
    val explicitSubscriptions: List<ExploreChannelSubscription> = emptyList(),
    val usingAutoDefaults: Boolean = true,
    val shelves: List<ExploreShelfState> = emptyList(),
    val isRefreshingAny: Boolean = false,
    val showSubscriptionSheet: Boolean = false,
    val pluginChannelsCache: Map<String, List<ExploreChannelOption>> = emptyMap(),
    val loadingChannelPlugins: Set<String> = emptySet(),
)

sealed interface ExploreAction {
    data object RefreshAll : ExploreAction
    data class RefreshShelf(
        val subscription: ExploreChannelSubscription,
        val allowChallenge: Boolean = false,
    ) : ExploreAction
    data class SetSubscriptionSheetVisible(val visible: Boolean) : ExploreAction
    data class ToggleSubscription(val option: ExploreChannelOption) : ExploreAction
    data class LoadChannelsForPlugin(val pluginId: String) : ExploreAction
}

class ExploreViewModel(
    private val pluginRepository: PluginRepository,
    private val pluginManager: PluginManager,
    private val recoveryUseCase: ExecutePluginWithRecoveryUseCase,
    private val appSettingsRepository: AppSettingsRepository,
) : ViewModel() {

    private val control = MutableStateFlow(ExploreControlState())
    private val shelfCache = MutableStateFlow<Map<ShelfKey, ShelfCacheEntry>>(emptyMap())

    private val activeTargetFlow = combine(
        pluginRepository.observePlugins(),
        appSettingsRepository.observeSettings(),
    ) { plugins, settings ->
        val showNsfw = settings.showNsfw
        val enabledVisible = plugins.filter { plugin ->
            plugin.enabled && (showNsfw || !plugin.manifest.nsfw)
        }
        val pluginMap = enabledVisible.associateBy { it.manifest.id }
        val explicit = settings.exploreSubscriptions
        val usingAuto = explicit.isEmpty()
        val active = if (usingAuto) {
            enabledVisible.take(MAX_AUTO_DEFAULT_SOURCES).mapNotNull { plugin ->
                defaultOptionFor(plugin)?.let { opt ->
                    ExploreChannelSubscription(
                        sourceId = opt.sourceId,
                        channelKey = opt.channelKey,
                        channelTitle = opt.channelTitle,
                    )
                }
            }
        } else {
            explicit.filter { it.sourceId in pluginMap }
        }
        ActiveExploreTargets(
            visiblePlugins = enabledVisible,
            explicitSubscriptions = explicit,
            activeSubscriptions = active,
            usingAutoDefaults = usingAuto,
        )
    }

    init {
        viewModelScope.launch {
            activeTargetFlow
                .map { it.activeSubscriptions to it.visiblePlugins.map { p -> p.manifest.id } }
                .distinctUntilChanged()
                .collect { (subs, _) ->
                    val missing = subs.filter { sub ->
                        ShelfKey(sub.sourceId, sub.channelKey) !in shelfCache.value
                    }
                    if (missing.isNotEmpty()) {
                        loadShelves(missing)
                    }
                }
        }
    }

    val state: StateFlow<ExploreUiState> = combine(
        activeTargetFlow,
        shelfCache,
        control,
    ) { targets, cache, ctrl ->
        val pluginMap = targets.visiblePlugins.associateBy { it.manifest.id }
        val shelves = targets.activeSubscriptions.mapNotNull { sub ->
            val plugin = pluginMap[sub.sourceId] ?: return@mapNotNull null
            val entry = cache[ShelfKey(sub.sourceId, sub.channelKey)]
            ExploreShelfState(
                subscription = sub,
                plugin = plugin,
                items = entry?.items.orEmpty(),
                isLoading = entry?.isLoading ?: true,
                error = entry?.error,
                failure = entry?.failure,
            )
        }
        ExploreUiState(
            visiblePlugins = targets.visiblePlugins,
            activeSubscriptions = targets.activeSubscriptions,
            explicitSubscriptions = targets.explicitSubscriptions,
            usingAutoDefaults = targets.usingAutoDefaults,
            shelves = shelves,
            isRefreshingAny = ctrl.isRefreshingAll || shelves.any { it.isLoading },
            showSubscriptionSheet = ctrl.showSubscriptionSheet,
            pluginChannelsCache = ctrl.pluginChannelsCache,
            loadingChannelPlugins = ctrl.loadingChannelPlugins,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExploreUiState(),
    )

    fun onAction(action: ExploreAction) {
        when (action) {
            ExploreAction.RefreshAll -> {
                val subs = state.value.activeSubscriptions
                if (subs.isEmpty()) return
                viewModelScope.launch {
                    control.update { it.copy(isRefreshingAll = true) }
                    loadShelves(subs, allowInteractiveChallenge = false)
                    control.update { it.copy(isRefreshingAll = false) }
                }
            }
            is ExploreAction.RefreshShelf -> {
                viewModelScope.launch {
                    loadShelves(listOf(action.subscription), allowInteractiveChallenge = action.allowChallenge)
                }
            }
            is ExploreAction.SetSubscriptionSheetVisible -> {
                control.update { it.copy(showSubscriptionSheet = action.visible) }
                if (action.visible) {
                    state.value.visiblePlugins.forEach { plugin ->
                        loadChannelsIfNeeded(plugin)
                    }
                }
            }
            is ExploreAction.ToggleSubscription -> {
                viewModelScope.launch {
                    val snapshot = state.value
                    val baseList = if (snapshot.usingAutoDefaults) {
                        snapshot.activeSubscriptions
                    } else {
                        snapshot.explicitSubscriptions
                    }
                    val target = ExploreChannelSubscription(
                        sourceId = action.option.sourceId,
                        channelKey = action.option.channelKey,
                        channelTitle = action.option.channelTitle,
                    )
                    val exists = baseList.any {
                        it.sourceId == target.sourceId && it.channelKey == target.channelKey
                    }
                    val updated = if (exists) {
                        baseList.filterNot {
                            it.sourceId == target.sourceId && it.channelKey == target.channelKey
                        }
                    } else {
                        baseList + target
                    }
                    appSettingsRepository.update { settings ->
                        settings.copy(exploreSubscriptions = updated)
                    }
                }
            }
            is ExploreAction.LoadChannelsForPlugin -> {
                val plugin = state.value.visiblePlugins.firstOrNull { it.manifest.id == action.pluginId }
                if (plugin != null) {
                    loadChannelsIfNeeded(plugin)
                }
            }
        }
    }

    private fun loadChannelsIfNeeded(plugin: InstalledPluginRecord) {
        val pluginId = plugin.manifest.id
        if (pluginId in control.value.pluginChannelsCache || pluginId in control.value.loadingChannelPlugins) {
            return
        }
        viewModelScope.launch {
            control.update { it.copy(loadingChannelPlugins = it.loadingChannelPlugins + pluginId) }
            val caps = plugin.manifest.capabilities
            val baseOptions = buildList {
                if (PluginCapability.POPULAR in caps || caps.isEmpty()) {
                    add(ExploreChannelOption(pluginId, "popular", getString(Res.string.browse_channel_popular)))
                }
                if (PluginCapability.LATEST in caps) {
                    add(ExploreChannelOption(pluginId, "latest", getString(Res.string.browse_channel_latest)))
                }
            }
            val feedOptions = runCatching {
                recoveryUseCase(allowInteractiveChallenge = false) {
                    pluginManager.getSession(pluginId).getFeeds().map { feed ->
                        ExploreChannelOption(
                            sourceId = pluginId,
                            channelKey = "feed:${feed.id}",
                            channelTitle = feed.title,
                        )
                    }
                }
            }.getOrDefault(emptyList())
            val combined = (baseOptions + feedOptions).distinctBy { it.channelKey }
            control.update { current ->
                current.copy(
                    pluginChannelsCache = current.pluginChannelsCache + (pluginId to combined),
                    loadingChannelPlugins = current.loadingChannelPlugins - pluginId,
                )
            }
        }
    }

    private suspend fun loadShelves(
        subscriptions: List<ExploreChannelSubscription>,
        allowInteractiveChallenge: Boolean = false,
    ) {
        if (subscriptions.isEmpty()) return
        shelfCache.update { current ->
            val next = current.toMutableMap()
            for (sub in subscriptions) {
                val key = ShelfKey(sub.sourceId, sub.channelKey)
                val existing = next[key]
                next[key] = ShelfCacheEntry(
                    items = existing?.items.orEmpty(),
                    isLoading = true,
                    error = null,
                    failure = null,
                )
            }
            next
        }

        coroutineScope {
            subscriptions.map { sub ->
                async {
                    val key = ShelfKey(sub.sourceId, sub.channelKey)
                    val result = runCatching {
                        recoveryUseCase(allowInteractiveChallenge = allowInteractiveChallenge) {
                            val session = pluginManager.getSession(sub.sourceId)
                            val req = PageRequest(page = 1)
                            when {
                                sub.channelKey == "popular" -> session.getPopular(req)
                                sub.channelKey == "latest" -> session.getLatest(req)
                                sub.channelKey.startsWith("feed:") -> {
                                    session.loadFeed(sub.channelKey.removePrefix("feed:"), emptyMap(), req)
                                }
                                else -> session.getPopular(req)
                            }
                        }
                    }
                    val failure = result.exceptionOrNull()?.toSourceFailure()
                    val error = failure?.resolveMessage()
                    shelfCache.update { current ->
                        current + (
                            key to result.fold(
                                onSuccess = { paged ->
                                    ShelfCacheEntry(
                                        items = paged.items.take(SHELF_PREVIEW_LIMIT),
                                        isLoading = false,
                                        error = null,
                                        failure = null,
                                    )
                                },
                                onFailure = {
                                    ShelfCacheEntry(
                                        items = current[key]?.items.orEmpty(),
                                        isLoading = false,
                                        error = error,
                                        failure = failure,
                                    )
                                },
                            )
                            )
                    }
                }
            }.awaitAll()
        }
    }

    companion object {
        private const val SHELF_PREVIEW_LIMIT = 12
        private const val MAX_AUTO_DEFAULT_SOURCES = 3

        private suspend fun defaultOptionFor(plugin: InstalledPluginRecord): ExploreChannelOption? {
            val id = plugin.manifest.id
            val caps = plugin.manifest.capabilities
            return when {
                PluginCapability.POPULAR in caps || caps.isEmpty() ->
                    ExploreChannelOption(id, "popular", getString(Res.string.browse_channel_popular))
                PluginCapability.LATEST in caps ->
                    ExploreChannelOption(id, "latest", getString(Res.string.browse_channel_latest))
                else -> null
            }
        }
    }

    private data class ShelfKey(val sourceId: String, val channelKey: String)

    private data class ShelfCacheEntry(
        val items: List<MediaItem> = emptyList(),
        val isLoading: Boolean = true,
        val error: String? = null,
        val failure: SourceFailure? = null,
    )

    private data class ActiveExploreTargets(
        val visiblePlugins: List<InstalledPluginRecord>,
        val explicitSubscriptions: List<ExploreChannelSubscription>,
        val activeSubscriptions: List<ExploreChannelSubscription>,
        val usingAutoDefaults: Boolean,
    )

    private data class ExploreControlState(
        val isRefreshingAll: Boolean = false,
        val showSubscriptionSheet: Boolean = false,
        val pluginChannelsCache: Map<String, List<ExploreChannelOption>> = emptyMap(),
        val loadingChannelPlugins: Set<String> = emptySet(),
    )
}
