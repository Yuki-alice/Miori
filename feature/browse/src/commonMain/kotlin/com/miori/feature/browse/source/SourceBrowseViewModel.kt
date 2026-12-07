package com.miori.feature.browse.source

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miori.core.model.PluginException
import com.miori.core.model.SourceFailure
import com.miori.core.model.toSourceFailure
import com.miori.core.ui.components.message
import com.miori.core.model.AuthState
import com.miori.core.model.FeedDef
import com.miori.core.model.FilterDef
import com.miori.core.model.MediaItem
import com.miori.core.model.PageRequest
import com.miori.core.model.PagedResult
import com.miori.core.model.PluginCapability
import com.miori.core.model.PluginManifest
import com.miori.feature.browse.filter.FilterStateReducer
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement

@Immutable
sealed interface DiscoveryChannel {
    val title: String

    data object Popular : DiscoveryChannel {
        override val title: String = "热门"
    }

    data object Latest : DiscoveryChannel {
        override val title: String = "最新"
    }

    data class Feed(val feed: FeedDef) : DiscoveryChannel {
        override val title: String = feed.title
    }

    data object Search : DiscoveryChannel {
        override val title: String = "搜索"
    }
}

@Immutable
data class SourceBrowseUiState(
    val sourceId: String = "",
    val manifest: PluginManifest? = null,
    val channels: List<DiscoveryChannel> = emptyList(),
    val selectedChannel: DiscoveryChannel = DiscoveryChannel.Popular,
    val searchQuery: String = "",
    val filterDefs: List<FilterDef> = emptyList(),
    val appliedFilters: Map<String, JsonElement> = emptyMap(),
    val draftFilters: Map<String, JsonElement> = emptyMap(),
    val showFilterSheet: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showAuthDialog: Boolean = false,
    val authState: AuthState? = null,
    val items: List<MediaItem> = emptyList(),
    val page: Int = 1,
    val nextCursor: String? = null,
    val hasNext: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
    val nextPageError: String? = null,
    val failure: SourceFailure? = null,
    val nextPageFailure: SourceFailure? = null,
    val isAutoPagingPaused: Boolean = false,
) {
    val activeFilterCount: Int
        get() = FilterStateReducer.activeFilterCount(filterDefs, appliedFilters)

    internal val canLoadNextPage: Boolean
        get() = hasNext && items.isNotEmpty() && !isLoading && !isLoadingMore && error == null

    internal val canAutoLoadNextPage: Boolean
        get() = canLoadNextPage && nextPageError == null && !isAutoPagingPaused
}

sealed interface SourceBrowseAction {
    data class SelectChannel(val channel: DiscoveryChannel) : SourceBrowseAction
    data class SearchQueryChanged(val query: String) : SourceBrowseAction
    data object SubmitSearch : SourceBrowseAction
    data object ClearSearch : SourceBrowseAction
    data object OpenFilterSheet : SourceBrowseAction
    data object DismissFilterSheet : SourceBrowseAction
    data class UpdateDraftFilters(val values: Map<String, JsonElement>) : SourceBrowseAction
    data object ResetDraftFilters : SourceBrowseAction
    data object ApplyFilters : SourceBrowseAction
    data object Refresh : SourceBrowseAction
    data object LoadNextPage : SourceBrowseAction
    data class SetSettingsDialog(val visible: Boolean) : SourceBrowseAction
    data class SetAuthDialog(val visible: Boolean) : SourceBrowseAction
    data class AuthStateUpdated(val authState: AuthState?) : SourceBrowseAction
    data object SignedIn : SourceBrowseAction
}

class SourceBrowseViewModel(
    private val sourceId: String,
    private val initialQuery: String? = null,
    private val initialFilters: Map<String, JsonElement>? = null,
    private val pluginManager: PluginManager,
    private val recoveryUseCase: ExecutePluginWithRecoveryUseCase,
    private val initialChannelKey: String? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(
        SourceBrowseUiState(
            sourceId = sourceId,
            searchQuery = initialQuery.orEmpty(),
        ),
    )
    val state: StateFlow<SourceBrowseUiState> = _state.asStateFlow()

    private var requestGeneration = 0L
    private var pagingQuery = initialQuery.orEmpty().trim()

    init {
        initializeSource()
    }

    private fun initializeSource() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, failure = null) }
            runCatching {
                recoveryUseCase {
                    val session = pluginManager.getSession(sourceId)
                    val manifest = session.manifest
                    val feeds = session.getFeeds()
                    val filterDefs = session.getSearchFilters()
                    val auth = if (PluginCapability.AUTH in manifest.capabilities) {
                        runCatching { session.getAuthState() }.getOrNull()
                    } else {
                        null
                    }
                    Quad(manifest, feeds, filterDefs, auth)
                }
            }.onSuccess { (manifest, feeds, filterDefs, auth) ->
                val channels = buildList {
                    val caps = manifest.capabilities
                    if (PluginCapability.POPULAR in caps || caps.isEmpty()) add(DiscoveryChannel.Popular)
                    if (PluginCapability.LATEST in caps) add(DiscoveryChannel.Latest)
                    feeds.forEach { add(DiscoveryChannel.Feed(it)) }
                    if (PluginCapability.SEARCH in caps || filterDefs.isNotEmpty() || !initialQuery.isNullOrBlank()) {
                        add(DiscoveryChannel.Search)
                    }
                }.ifEmpty { listOf(DiscoveryChannel.Popular) }

                val defaults = FilterStateReducer.defaultValues(filterDefs)
                val mergedInitial = if (!initialFilters.isNullOrEmpty()) {
                    defaults + initialFilters
                } else {
                    defaults
                }
                val startInSearch = !initialQuery.isNullOrBlank() || !initialFilters.isNullOrEmpty()
                val startChannel = if (startInSearch && DiscoveryChannel.Search in channels) {
                    DiscoveryChannel.Search
                } else {
                    resolveChannelByKey(channels, initialChannelKey) ?: channels.first()
                }

                _state.update {
                    it.copy(
                        manifest = manifest,
                        channels = channels,
                        selectedChannel = startChannel,
                        filterDefs = filterDefs,
                        appliedFilters = mergedInitial,
                        draftFilters = mergedInitial,
                        authState = auth,
                    )
                }
                loadPage(reset = true)
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _state.update {
                    it.copy(isLoading = false, error = failureMessage(err), failure = err.toSourceFailure())
                }
            }
        }
    }

    fun onAction(action: SourceBrowseAction) {
        when (action) {
            is SourceBrowseAction.SelectChannel -> {
                _state.update { it.copy(selectedChannel = action.channel) }
                loadPage(reset = true)
            }
            is SourceBrowseAction.SearchQueryChanged -> {
                _state.update { it.copy(searchQuery = action.query) }
            }
            SourceBrowseAction.SubmitSearch -> {
                _state.update {
                    val targetChannel = if (DiscoveryChannel.Search in it.channels) {
                        DiscoveryChannel.Search
                    } else {
                        it.selectedChannel
                    }
                    it.copy(selectedChannel = targetChannel)
                }
                loadPage(reset = true)
            }
            SourceBrowseAction.ClearSearch -> {
                val defaults = FilterStateReducer.defaultValues(_state.value.filterDefs)
                _state.update {
                    it.copy(
                        searchQuery = "",
                        appliedFilters = defaults,
                        draftFilters = defaults,
                    )
                }
                loadPage(reset = true)
            }
            SourceBrowseAction.OpenFilterSheet -> {
                _state.update { it.copy(showFilterSheet = true, draftFilters = it.appliedFilters) }
            }
            SourceBrowseAction.DismissFilterSheet -> {
                _state.update { it.copy(showFilterSheet = false) }
            }
            is SourceBrowseAction.UpdateDraftFilters -> {
                _state.update { it.copy(draftFilters = action.values) }
            }
            SourceBrowseAction.ResetDraftFilters -> {
                val defaults = FilterStateReducer.defaultValues(_state.value.filterDefs)
                _state.update { it.copy(draftFilters = defaults) }
            }
            SourceBrowseAction.ApplyFilters -> {
                _state.update {
                    val current = it.selectedChannel
                    val nextChannel = if (current is DiscoveryChannel.Feed && current.feed.filters.isNotEmpty()) {
                        current
                    } else if (DiscoveryChannel.Search in it.channels) {
                        DiscoveryChannel.Search
                    } else {
                        current
                    }
                    it.copy(
                        appliedFilters = it.draftFilters,
                        selectedChannel = nextChannel,
                        showFilterSheet = false,
                    )
                }
                loadPage(reset = true)
            }
            SourceBrowseAction.Refresh -> retrySource()
            SourceBrowseAction.LoadNextPage -> {
                if (_state.value.canLoadNextPage) {
                    loadPage(reset = false)
                }
            }
            is SourceBrowseAction.SetSettingsDialog -> {
                _state.update { it.copy(showSettingsDialog = action.visible) }
            }
            is SourceBrowseAction.SetAuthDialog -> {
                _state.update { it.copy(showAuthDialog = action.visible) }
            }
            is SourceBrowseAction.AuthStateUpdated -> {
                _state.update { it.copy(authState = action.authState) }
            }
            SourceBrowseAction.SignedIn -> {
                val retryNextPage = _state.value.nextPageFailure == SourceFailure.SIGN_IN_REQUIRED
                _state.update { it.copy(showAuthDialog = false) }
                if (retryNextPage) loadPage(reset = false) else retrySource()
            }
        }
    }

    private fun retrySource() {
        if (_state.value.manifest == null) initializeSource() else loadPage(reset = true)
    }

    private fun failureMessage(error: Throwable): String =
        error.toSourceFailure().message((error as? PluginException)?.retryAfterMs)

    private fun loadPage(reset: Boolean) {
        val snapshot = _state.value
        val targetPage = if (reset) 1 else snapshot.page + 1
        val targetCursor = if (reset) null else snapshot.nextCursor
        if (reset) pagingQuery = snapshot.searchQuery.trim()
        val query = pagingQuery
        val gen = ++requestGeneration

        _state.update {
            if (reset) {
                it.copy(
                    isLoading = true, isLoadingMore = false, error = null, nextPageError = null,
                    failure = null, nextPageFailure = null, isAutoPagingPaused = false,
                )
            } else {
                it.copy(isLoadingMore = true, nextPageError = null, nextPageFailure = null)
            }
        }

        viewModelScope.launch {
            val res = runCatching {
                recoveryUseCase {
                    val session = pluginManager.getSession(sourceId)
                    val req = PageRequest(page = targetPage, cursor = targetCursor)
                    fetchByChannel(session, snapshot.selectedChannel, query, snapshot.appliedFilters, req)
                }
            }

            if (gen != requestGeneration) return@launch

            res.onSuccess { paged ->
                _state.update { current ->
                    val combined = if (reset) {
                        paged.items
                    } else {
                        (current.items + paged.items).distinctBy { "${it.mediaType}:${it.id}" }
                    }
                    val addedItems = combined.size > current.items.size
                    val repeatedCursor = targetCursor != null && paged.nextCursor == targetCursor
                    current.copy(
                        items = combined,
                        page = targetPage,
                        nextCursor = paged.nextCursor,
                        hasNext = paged.hasNext,
                        isLoading = false,
                        isLoadingMore = false,
                        error = null,
                        nextPageError = null,
                        failure = null,
                        nextPageFailure = null,
                        isAutoPagingPaused = !reset && (!addedItems || repeatedCursor),
                    )
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _state.update { current ->
                    if (reset) {
                        current.copy(isLoading = false, error = failureMessage(err), failure = err.toSourceFailure())
                    } else {
                        current.copy(isLoadingMore = false, nextPageError = failureMessage(err), nextPageFailure = err.toSourceFailure())
                    }
                }
            }
        }
    }

    private suspend fun fetchByChannel(
        session: com.miori.plugin.engine.QuickJsPluginSession,
        channel: DiscoveryChannel,
        query: String,
        filters: Map<String, JsonElement>,
        req: PageRequest,
    ): PagedResult<MediaItem> = when (channel) {
        DiscoveryChannel.Popular -> session.getPopular(req)
        DiscoveryChannel.Latest -> session.getLatest(req)
        is DiscoveryChannel.Feed -> session.loadFeed(channel.feed.id, filters, req)
        DiscoveryChannel.Search -> session.search(query.trim(), filters, req)
    }

    private fun resolveChannelByKey(
        channels: List<DiscoveryChannel>,
        key: String?,
    ): DiscoveryChannel? {
        if (key.isNullOrBlank()) return null
        return when {
            key == "popular" -> channels.firstOrNull { it == DiscoveryChannel.Popular }
            key == "latest" -> channels.firstOrNull { it == DiscoveryChannel.Latest }
            key == "search" -> channels.firstOrNull { it == DiscoveryChannel.Search }
            key.startsWith("feed:") -> {
                val feedId = key.removePrefix("feed:")
                channels.firstOrNull { it is DiscoveryChannel.Feed && it.feed.id == feedId }
            }
            else -> channels.firstOrNull { it is DiscoveryChannel.Feed && it.feed.id == key }
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
