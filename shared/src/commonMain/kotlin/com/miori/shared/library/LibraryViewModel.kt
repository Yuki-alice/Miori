package com.miori.shared.library

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppSettingsRepository
import com.miori.core.database.repository.CategoryRecord
import com.miori.core.database.repository.CoverGridDensity
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.database.repository.LibraryBadgeFlags
import com.miori.core.database.repository.LibraryCardStyle
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.LibraryMediaTypeFilter
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.LibrarySortBy
import com.miori.core.database.repository.LocalRootRecord
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.MediaType
import com.miori.core.ui.components.SourceBadgeInfo
import com.miori.feature.comic.local.ScanLocalLibraryUseCase
import com.miori.shared.download.ChapterDownloadManager
import com.miori.shared.resources.Res
import com.miori.shared.resources.library_category_created
import com.miori.shared.resources.library_category_deleted
import com.miori.shared.resources.library_downloader_unavailable
import com.miori.shared.resources.library_novel_import_failed
import com.miori.shared.resources.library_novel_import_unavailable
import com.miori.shared.resources.library_novel_imported
import com.miori.shared.resources.library_refresh_complete
import com.miori.shared.resources.library_refresh_failed
import com.miori.shared.resources.library_root_removed
import com.miori.shared.resources.library_root_scanned
import com.miori.shared.resources.library_scan_failed
import com.miori.shared.resources.library_selection_added_to_category
import com.miori.shared.resources.library_selection_added_to_new_category
import com.miori.shared.resources.library_selection_download_queued
import com.miori.shared.resources.library_selection_marked_read
import com.miori.shared.resources.library_selection_marked_unread
import com.miori.shared.resources.library_selection_no_downloadable
import com.miori.shared.resources.library_selection_removed
import com.miori.shared.resources.library_source_local
import com.miori.shared.resources.library_work_marked_read
import com.miori.shared.resources.library_work_marked_unread
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

fun interface LocalNovelImporter {
    suspend fun importLocalNovel(fileUriOrPath: String, displayName: String?): LibraryMediaRecord
}

@Immutable
sealed interface CategoryFilter {
    data object All : CategoryFilter
    data object Uncategorized : CategoryFilter
    data class ById(val categoryId: String) : CategoryFilter
}

@Immutable
data class LibraryUiState(
    val items: List<LibraryMediaRecord> = emptyList(),
    val cachedCountsByMediaId: Map<String, Int> = emptyMap(),
    val sourceBadges: Map<String, SourceBadgeInfo> = emptyMap(),
    val availableSources: List<String> = emptyList(),
    val totalLibraryCount: Int = 0,
    val uncategorizedCount: Int = 0,
    val roots: List<LocalRootRecord> = emptyList(),
    val categories: List<CategoryRecord> = emptyList(),
    val mediaCategoryMap: Map<String, Set<String>> = emptyMap(),
    val selectedCategoryFilter: CategoryFilter = CategoryFilter.All,
    val searchQuery: String = "",
    val isSearchExpanded: Boolean = false,
    val isScanning: Boolean = false,
    val isIncognito: Boolean = false,
    val showImportDialog: Boolean = false,
    val showFilterSheet: Boolean = false,
    val showOverflowMenu: Boolean = false,
    val showAddPathDialog: Boolean = false,
    val manualPathInput: String = "",
    val showCategoryManager: Boolean = false,
    val contextMenuMedia: LibraryMediaRecord? = null,
    val selectedMediaIds: Set<String> = emptySet(),
    val isSelecting: Boolean = false,
    val showBatchCategoryDialog: Boolean = false,
    val cardStyle: LibraryCardStyle = LibraryCardStyle.OUTSIDE_TITLE,
    val gridDensity: CoverGridDensity = CoverGridDensity.STANDARD,
    val sortBy: LibrarySortBy = LibrarySortBy.LAST_READ,
    val sortAscending: Boolean = false,
    val badgeFlags: LibraryBadgeFlags = LibraryBadgeFlags(),
    val unreadOnly: Boolean = false,
    val downloadedOnly: Boolean = false,
    val mediaTypeFilter: LibraryMediaTypeFilter = LibraryMediaTypeFilter.ALL,
    val statusFilter: String? = null,
    val sourceFilter: String? = null,
) {
    val activeFilterCount: Int
        get() = listOfNotNull(
            unreadOnly.takeIf { it },
            downloadedOnly.takeIf { it },
            (mediaTypeFilter != LibraryMediaTypeFilter.ALL).takeIf { it },
            statusFilter,
            sourceFilter,
        ).size

    val isMultiSelectActive: Boolean
        get() = isSelecting || selectedMediaIds.isNotEmpty()
}

sealed interface LibraryAction {
    data class SearchQueryChanged(val query: String) : LibraryAction
    data class SetSearchExpanded(val expanded: Boolean) : LibraryAction
    data class SetImportDialogVisible(val visible: Boolean) : LibraryAction
    data class SetFilterSheetVisible(val visible: Boolean) : LibraryAction
    data class SetOverflowMenuVisible(val visible: Boolean) : LibraryAction
    data class AddAndScanRoot(val uri: String, val displayName: String) : LibraryAction
    data class ImportLocalNovel(val uriOrPath: String, val displayName: String?) : LibraryAction
    data object RescanAll : LibraryAction
    data class DeleteRoot(val rootId: String) : LibraryAction
    data object OpenManualPathDialog : LibraryAction
    data object CloseManualPathDialog : LibraryAction
    data class ManualPathChanged(val path: String) : LibraryAction
    data object ConfirmManualPath : LibraryAction
    data class SelectCategoryFilter(val filter: CategoryFilter) : LibraryAction
    data object OpenCategoryManager : LibraryAction
    data object CloseCategoryManager : LibraryAction
    data class CreateCategory(val name: String) : LibraryAction
    data class RenameCategory(val categoryId: String, val newName: String) : LibraryAction
    data class DeleteCategory(val categoryId: String) : LibraryAction
    data class SetCardStyle(val style: LibraryCardStyle) : LibraryAction
    data class SetGridDensity(val density: CoverGridDensity) : LibraryAction
    data class SelectSort(val sortBy: LibrarySortBy) : LibraryAction
    data class ToggleBadgeFlag(val flag: String, val enabled: Boolean) : LibraryAction
    data class SetUnreadOnly(val enabled: Boolean) : LibraryAction
    data class SetDownloadedOnly(val enabled: Boolean) : LibraryAction
    data class SetMediaTypeFilter(val filter: LibraryMediaTypeFilter) : LibraryAction
    data class SetStatusFilter(val status: String?) : LibraryAction
    data class SetSourceFilter(val sourceId: String?) : LibraryAction
    data object ResetLibraryFilters : LibraryAction
    data class SetContextMenuMedia(val media: LibraryMediaRecord?) : LibraryAction
    data class MarkAllChaptersRead(val mediaId: String, val isRead: Boolean) : LibraryAction
    data class StartMultiSelect(val initialMediaId: String? = null) : LibraryAction
    data class ToggleMediaSelection(val mediaId: String) : LibraryAction
    data object SelectAllVisible : LibraryAction
    data object ClearSelection : LibraryAction
    data class SetBatchCategoryDialogVisible(val visible: Boolean) : LibraryAction
    data class AssignBatchCategory(val categoryId: String) : LibraryAction
    data class CreateAndAssignBatchCategory(val name: String) : LibraryAction
    data class MarkSelectedRead(val isRead: Boolean) : LibraryAction
    data object DownloadSelectedUnread : LibraryAction
    data object RemoveSelectedFromLibrary : LibraryAction
}

sealed interface LibraryEffect {
    class ShowMessage(val resource: StringResource, vararg val arguments: Any) : LibraryEffect
}

class LibraryViewModel(
    private val libraryRepository: LibraryRepository,
    private val scanLocalLibraryUseCase: ScanLocalLibraryUseCase,
    private val appSettingsRepository: AppSettingsRepository? = null,
    downloadRepository: DownloadRepository? = null,
    private val localNovelImporter: LocalNovelImporter? = null,
    pluginRepository: PluginRepository? = null,
    private val downloadManager: ChapterDownloadManager? = null,
) : ViewModel() {

    private val localControl = MutableStateFlow(LibraryControlState())
    private val _effects = Channel<LibraryEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val settingsFlow = appSettingsRepository?.observeSettings() ?: flowOf(AppSettings())
    private val downloadsFlow = downloadRepository?.observeAllDownloads() ?: flowOf(emptyList())
    private val pluginsFlow = pluginRepository?.observePlugins() ?: flowOf(emptyList())

    val state: StateFlow<LibraryUiState> = combine(
        libraryRepository.observeLibraryMedia(),
        libraryRepository.observeLocalRoots(),
        libraryRepository.observeCategories(),
        libraryRepository.observeMediaCategoryMap(),
        downloadsFlow,
        settingsFlow,
        pluginsFlow,
        localControl,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val media = values[0] as List<LibraryMediaRecord>
        @Suppress("UNCHECKED_CAST")
        val roots = values[1] as List<LocalRootRecord>
        @Suppress("UNCHECKED_CAST")
        val categories = values[2] as List<CategoryRecord>
        @Suppress("UNCHECKED_CAST")
        val mediaCatMap = values[3] as Map<String, Set<String>>
        @Suppress("UNCHECKED_CAST")
        val downloads = values[4] as List<com.miori.core.database.repository.ChapterDownloadRecord>
        val settings = values[5] as AppSettings
        @Suppress("UNCHECKED_CAST")
        val plugins = values[6] as List<InstalledPluginRecord>
        val ctrl = values[7] as LibraryControlState

        val cachedCounts = downloads
            .filter { it.status == DownloadStatus.COMPLETED }
            .groupingBy { it.mediaId }
            .eachCount()

        val sourceBadgeMap = buildMap {
            put("local", SourceBadgeInfo(sourceId = "local", displayName = getString(Res.string.library_source_local)))
            plugins.forEach { plugin ->
                val m = plugin.manifest
                put(
                    m.id,
                    SourceBadgeInfo(
                        sourceId = m.id,
                        displayName = m.name,
                        iconUrl = m.iconUrl,
                        baseUrls = m.baseUrls,
                    ),
                )
            }
        }

        val validFilter = when (val f = ctrl.selectedCategoryFilter) {
            is CategoryFilter.ById -> if (categories.any { it.id == f.categoryId }) f else CategoryFilter.All
            else -> f
        }
        val byCategory = when (validFilter) {
            CategoryFilter.All -> media
            CategoryFilter.Uncategorized -> media.filter { mediaCatMap[it.id].isNullOrEmpty() }
            is CategoryFilter.ById -> media.filter { validFilter.categoryId in (mediaCatMap[it.id] ?: emptySet()) }
        }

        val filteredByTraits = byCategory.filter { item ->
            val unreadMatch = !settings.libraryUnreadOnly || item.unreadChapters > 0L
            val dlCount = cachedCounts[item.id] ?: 0
            val dlMatch = !settings.libraryDownloadedOnly || item.sourceId == "local" || dlCount > 0
            val mediaMatch = when (settings.libraryMediaTypeFilter) {
                LibraryMediaTypeFilter.ALL -> true
                LibraryMediaTypeFilter.COMIC -> item.mediaType == MediaType.COMIC
                LibraryMediaTypeFilter.NOVEL -> item.mediaType == MediaType.NOVEL
            }
            val statusMatch = settings.libraryStatusFilter == null || item.status.name == settings.libraryStatusFilter
            val sourceMatch = settings.librarySourceFilter == null || item.sourceId == settings.librarySourceFilter
            unreadMatch && dlMatch && mediaMatch && statusMatch && sourceMatch
        }

        val query = ctrl.searchQuery.trim()
        val afterSearch = if (query.isEmpty()) {
            filteredByTraits
        } else {
            filteredByTraits.filter { item ->
                item.title.contains(query, ignoreCase = true) ||
                    item.authors.any { it.contains(query, ignoreCase = true) }
            }
        }

        val comparator: Comparator<LibraryMediaRecord> = when (settings.librarySortBy) {
            LibrarySortBy.LAST_READ -> compareBy { it.lastReadAt ?: it.updatedAt }
            LibrarySortBy.UPDATED_AT -> compareBy { it.updatedAt }
            LibrarySortBy.UNREAD_COUNT -> compareBy { it.unreadChapters }
            LibrarySortBy.TITLE -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            LibrarySortBy.ADDED_AT -> compareBy { it.addedAt }
        }
        val sorted = if (settings.librarySortAscending) {
            afterSearch.sortedWith(comparator)
        } else {
            afterSearch.sortedWith(comparator.reversed())
        }

        val mediaIds = media.map { it.id }.toSet()

        LibraryUiState(
            items = sorted,
            cachedCountsByMediaId = cachedCounts,
            sourceBadges = sourceBadgeMap,
            availableSources = media.map { it.sourceId }.distinct().sorted(),
            totalLibraryCount = media.size,
            uncategorizedCount = media.count { mediaCatMap[it.id].isNullOrEmpty() },
            roots = roots,
            categories = categories,
            mediaCategoryMap = mediaCatMap,
            selectedCategoryFilter = validFilter,
            searchQuery = ctrl.searchQuery,
            isSearchExpanded = ctrl.isSearchExpanded,
            isScanning = ctrl.isScanning,
            isIncognito = settings.incognitoMode,
            showImportDialog = ctrl.showImportDialog,
            showFilterSheet = ctrl.showFilterSheet,
            showOverflowMenu = ctrl.showOverflowMenu,
            showAddPathDialog = ctrl.showAddPathDialog,
            manualPathInput = ctrl.manualPathInput,
            showCategoryManager = ctrl.showCategoryManager,
            contextMenuMedia = ctrl.contextMenuMedia,
            selectedMediaIds = ctrl.selectedMediaIds.intersect(mediaIds),
            isSelecting = ctrl.isSelecting,
            showBatchCategoryDialog = ctrl.showBatchCategoryDialog,
            cardStyle = settings.libraryCardStyle,
            gridDensity = settings.coverGridDensity,
            sortBy = settings.librarySortBy,
            sortAscending = settings.librarySortAscending,
            badgeFlags = settings.libraryBadgeFlags,
            unreadOnly = settings.libraryUnreadOnly,
            downloadedOnly = settings.libraryDownloadedOnly,
            mediaTypeFilter = settings.libraryMediaTypeFilter,
            statusFilter = settings.libraryStatusFilter,
            sourceFilter = settings.librarySourceFilter,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState(),
    )

    fun onAction(action: LibraryAction) {
        when (action) {
            is LibraryAction.SearchQueryChanged -> {
                localControl.update { it.copy(searchQuery = action.query) }
            }
            is LibraryAction.SetSearchExpanded -> {
                localControl.update {
                    it.copy(
                        isSearchExpanded = action.expanded,
                        searchQuery = if (!action.expanded) "" else it.searchQuery,
                    )
                }
            }
            is LibraryAction.SetImportDialogVisible -> {
                localControl.update {
                    it.copy(showImportDialog = action.visible, showFilterSheet = false, showOverflowMenu = false)
                }
            }
            is LibraryAction.SetFilterSheetVisible -> {
                localControl.update {
                    it.copy(showFilterSheet = action.visible, showImportDialog = false, showOverflowMenu = false)
                }
            }
            is LibraryAction.SetOverflowMenuVisible -> {
                localControl.update {
                    it.copy(showOverflowMenu = action.visible, showFilterSheet = false)
                }
            }
            is LibraryAction.AddAndScanRoot -> {
                localControl.update { it.copy(showOverflowMenu = false, showImportDialog = false) }
                addAndScanRoot(action.uri, action.displayName)
            }
            is LibraryAction.ImportLocalNovel -> importLocalNovel(action.uriOrPath, action.displayName)
            LibraryAction.RescanAll -> {
                localControl.update { it.copy(showOverflowMenu = false, showImportDialog = false) }
                rescanAll()
            }
            is LibraryAction.DeleteRoot -> {
                viewModelScope.launch {
                    libraryRepository.deleteLocalRoot(action.rootId)
                    _effects.trySend(LibraryEffect.ShowMessage(Res.string.library_root_removed))
                }
            }
            LibraryAction.OpenManualPathDialog -> {
                localControl.update {
                    it.copy(
                        showAddPathDialog = true,
                        showImportDialog = false,
                        showOverflowMenu = false,
                        manualPathInput = "",
                    )
                }
            }
            LibraryAction.CloseManualPathDialog -> {
                localControl.update { it.copy(showAddPathDialog = false) }
            }
            is LibraryAction.ManualPathChanged -> {
                localControl.update { it.copy(manualPathInput = action.path) }
            }
            LibraryAction.ConfirmManualPath -> {
                val path = localControl.value.manualPathInput.trim()
                if (path.isNotEmpty()) {
                    localControl.update { it.copy(showAddPathDialog = false) }
                    val lower = path.lowercase()
                    val name = path.trimEnd('/', '\\').substringAfterLast('/').substringAfterLast('\\')
                        .ifBlank { path }
                    if ((lower.endsWith(".epub") || lower.endsWith(".txt")) && localNovelImporter != null) {
                        importLocalNovel(path, name)
                    } else {
                        addAndScanRoot(path, name)
                    }
                }
            }
            is LibraryAction.SelectCategoryFilter -> {
                localControl.update { it.copy(selectedCategoryFilter = action.filter) }
            }
            LibraryAction.OpenCategoryManager -> {
                localControl.update { it.copy(showCategoryManager = true, showOverflowMenu = false) }
            }
            LibraryAction.CloseCategoryManager -> {
                localControl.update { it.copy(showCategoryManager = false) }
            }
            is LibraryAction.CreateCategory -> {
                viewModelScope.launch {
                    val created = libraryRepository.createCategory(action.name)
                    if (created != null) {
                        _effects.trySend(LibraryEffect.ShowMessage(Res.string.library_category_created, created.name))
                    }
                }
            }
            is LibraryAction.RenameCategory -> {
                viewModelScope.launch { libraryRepository.renameCategory(action.categoryId, action.newName) }
            }
            is LibraryAction.DeleteCategory -> {
                viewModelScope.launch {
                    libraryRepository.deleteCategory(action.categoryId)
                    _effects.trySend(LibraryEffect.ShowMessage(Res.string.library_category_deleted))
                }
            }
            is LibraryAction.SetCardStyle -> updateSettings { it.copy(libraryCardStyle = action.style) }
            is LibraryAction.SetGridDensity -> updateSettings { it.copy(coverGridDensity = action.density) }
            is LibraryAction.SelectSort -> updateSettings { current ->
                if (current.librarySortBy == action.sortBy) {
                    current.copy(librarySortAscending = !current.librarySortAscending)
                } else {
                    current.copy(
                        librarySortBy = action.sortBy,
                        librarySortAscending = action.sortBy == LibrarySortBy.TITLE,
                    )
                }
            }
            is LibraryAction.ToggleBadgeFlag -> updateSettings { current ->
                val b = current.libraryBadgeFlags
                val next = when (action.flag) {
                    "unread" -> b.copy(showUnread = action.enabled)
                    "sourceIcon" -> b.copy(showSourceIcon = action.enabled)
                    "author" -> b.copy(showAuthor = action.enabled)
                    "readProgress" -> b.copy(showReadProgress = action.enabled)
                    "cached" -> b.copy(showCached = action.enabled)
                    "source" -> b.copy(showSource = action.enabled)
                    "mediaType" -> b.copy(showMediaType = action.enabled)
                    else -> b
                }
                current.copy(libraryBadgeFlags = next)
            }
            is LibraryAction.SetUnreadOnly -> updateSettings { it.copy(libraryUnreadOnly = action.enabled) }
            is LibraryAction.SetDownloadedOnly -> updateSettings { it.copy(libraryDownloadedOnly = action.enabled) }
            is LibraryAction.SetMediaTypeFilter -> updateSettings { it.copy(libraryMediaTypeFilter = action.filter) }
            is LibraryAction.SetStatusFilter -> updateSettings { it.copy(libraryStatusFilter = action.status) }
            is LibraryAction.SetSourceFilter -> updateSettings { it.copy(librarySourceFilter = action.sourceId) }
            LibraryAction.ResetLibraryFilters -> updateSettings {
                it.copy(
                    libraryUnreadOnly = false,
                    libraryDownloadedOnly = false,
                    libraryMediaTypeFilter = LibraryMediaTypeFilter.ALL,
                    libraryStatusFilter = null,
                    librarySourceFilter = null,
                )
            }
            is LibraryAction.SetContextMenuMedia -> {
                localControl.update { it.copy(contextMenuMedia = action.media) }
            }
            is LibraryAction.MarkAllChaptersRead -> {
                localControl.update { it.copy(contextMenuMedia = null) }
                viewModelScope.launch {
                    val chapters = libraryRepository.getChapters(action.mediaId)
                    libraryRepository.setChaptersRead(chapters.map { it.id }, action.isRead)
                    _effects.trySend(
                        LibraryEffect.ShowMessage(if (action.isRead) Res.string.library_work_marked_read else Res.string.library_work_marked_unread),
                    )
                }
            }
            is LibraryAction.StartMultiSelect -> {
                localControl.update { current ->
                    current.copy(
                        contextMenuMedia = null,
                        isSelecting = true,
                        selectedMediaIds = if (action.initialMediaId != null) {
                            current.selectedMediaIds + action.initialMediaId
                        } else {
                            current.selectedMediaIds
                        },
                    )
                }
            }
            is LibraryAction.ToggleMediaSelection -> {
                localControl.update { current ->
                    val next = current.selectedMediaIds.toMutableSet().apply {
                        if (!add(action.mediaId)) remove(action.mediaId)
                    }
                    current.copy(
                        selectedMediaIds = next,
                        isSelecting = next.isNotEmpty(),
                    )
                }
            }
            LibraryAction.SelectAllVisible -> {
                val visibleIds = state.value.items.map { it.id }.toSet()
                localControl.update { it.copy(selectedMediaIds = visibleIds, isSelecting = visibleIds.isNotEmpty()) }
            }
            LibraryAction.ClearSelection -> {
                localControl.update { it.clearSelection() }
            }
            is LibraryAction.SetBatchCategoryDialogVisible -> {
                localControl.update { it.copy(showBatchCategoryDialog = action.visible) }
            }
            is LibraryAction.AssignBatchCategory -> {
                val selectedIds = state.value.selectedMediaIds.toList()
                val currentMap = state.value.mediaCategoryMap
                if (selectedIds.isEmpty()) return
                localControl.update { it.copy(showBatchCategoryDialog = false).clearSelection() }
                viewModelScope.launch {
                    selectedIds.forEach { mediaId ->
                        val existing = currentMap[mediaId] ?: emptySet()
                        libraryRepository.setMediaCategories(mediaId, existing + action.categoryId)
                    }
                    _effects.trySend(LibraryEffect.ShowMessage(Res.string.library_selection_added_to_category, selectedIds.size))
                }
            }
            is LibraryAction.CreateAndAssignBatchCategory -> {
                val selectedIds = state.value.selectedMediaIds.toList()
                val currentMap = state.value.mediaCategoryMap
                val name = action.name.trim()
                if (selectedIds.isEmpty() || name.isEmpty()) return
                localControl.update { it.copy(showBatchCategoryDialog = false).clearSelection() }
                viewModelScope.launch {
                    val created = libraryRepository.createCategory(name)
                    if (created != null) {
                        selectedIds.forEach { mediaId ->
                            val existing = currentMap[mediaId] ?: emptySet()
                            libraryRepository.setMediaCategories(mediaId, existing + created.id)
                        }
                        _effects.trySend(LibraryEffect.ShowMessage(Res.string.library_selection_added_to_new_category, created.name, selectedIds.size))
                    }
                }
            }
            is LibraryAction.MarkSelectedRead -> {
                val selectedIds = state.value.selectedMediaIds.toList()
                if (selectedIds.isEmpty()) return
                localControl.update { it.clearSelection() }
                viewModelScope.launch {
                    selectedIds.forEach { mediaId ->
                        val chapters = libraryRepository.getChapters(mediaId)
                        if (chapters.isNotEmpty()) {
                            libraryRepository.setChaptersRead(chapters.map { it.id }, action.isRead)
                        }
                    }
                    _effects.trySend(
                        LibraryEffect.ShowMessage(
                            if (action.isRead) Res.string.library_selection_marked_read else Res.string.library_selection_marked_unread,
                            selectedIds.size,
                        ),
                    )
                }
            }
            LibraryAction.DownloadSelectedUnread -> {
                val dm = downloadManager ?: run {
                    _effects.trySend(LibraryEffect.ShowMessage(Res.string.library_downloader_unavailable))
                    return
                }
                val selectedItems = state.value.items.filter { it.id in state.value.selectedMediaIds }
                if (selectedItems.isEmpty()) return
                localControl.update { it.clearSelection() }
                viewModelScope.launch {
                    var enqueuedCount = 0
                    selectedItems.filter { it.sourceId != "local" }.forEach { media ->
                        val unreadIds = libraryRepository.getChapters(media.id)
                            .filter { !it.isRead }
                            .map { it.id }
                        if (unreadIds.isNotEmpty()) {
                            dm.enqueueChapters(media.id, unreadIds)
                            enqueuedCount += unreadIds.size
                        }
                    }
                    _effects.trySend(
                        LibraryEffect.ShowMessage(
                            if (enqueuedCount > 0) {
                                Res.string.library_selection_download_queued
                            } else {
                                Res.string.library_selection_no_downloadable
                            },
                            enqueuedCount,
                        ),
                    )
                }
            }
            LibraryAction.RemoveSelectedFromLibrary -> {
                val selectedIds = state.value.selectedMediaIds.toList()
                if (selectedIds.isEmpty()) return
                localControl.update { it.clearSelection() }
                viewModelScope.launch {
                    selectedIds.forEach { mediaId ->
                        libraryRepository.setInLibrary(mediaId, false)
                    }
                    _effects.trySend(LibraryEffect.ShowMessage(Res.string.library_selection_removed, selectedIds.size))
                }
            }
        }
    }

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val repo = appSettingsRepository ?: return
        viewModelScope.launch { repo.update(transform) }
    }

    private fun importLocalNovel(uriOrPath: String, displayName: String?) {
        val importer = localNovelImporter ?: run {
            _effects.trySend(LibraryEffect.ShowMessage(Res.string.library_novel_import_unavailable))
            return
        }
        viewModelScope.launch {
            localControl.update { it.copy(isScanning = true, showImportDialog = false, showOverflowMenu = false) }
            runCatching {
                importer.importLocalNovel(uriOrPath, displayName)
            }.onSuccess { saved ->
                _effects.trySend(LibraryEffect.ShowMessage(Res.string.library_novel_imported, saved.title, saved.totalChapters))
            }.onFailure { err ->
                _effects.trySend(LibraryEffect.ShowMessage(Res.string.library_novel_import_failed, err.message ?: err))
            }
            localControl.update { it.copy(isScanning = false) }
        }
    }

    private fun addAndScanRoot(uri: String, displayName: String) {
        if (localControl.value.isScanning) return
        viewModelScope.launch {
            localControl.update { it.copy(isScanning = true) }
            runCatching {
                scanLocalLibraryUseCase.addAndScanRoot(uri, displayName)
            }.onSuccess { (root, count) ->
                _effects.trySend(LibraryEffect.ShowMessage(Res.string.library_root_scanned, root.displayName, count))
            }.onFailure { err ->
                _effects.trySend(LibraryEffect.ShowMessage(Res.string.library_scan_failed, err.message.toString()))
            }
            localControl.update { it.copy(isScanning = false) }
        }
    }

    private fun rescanAll() {
        if (localControl.value.isScanning) return
        viewModelScope.launch {
            localControl.update { it.copy(isScanning = true) }
            runCatching {
                scanLocalLibraryUseCase.scanAllRoots()
            }.onSuccess { count ->
                _effects.trySend(LibraryEffect.ShowMessage(Res.string.library_refresh_complete, count))
            }.onFailure { err ->
                _effects.trySend(LibraryEffect.ShowMessage(Res.string.library_refresh_failed, err.message.toString()))
            }
            localControl.update { it.copy(isScanning = false) }
        }
    }

    private data class LibraryControlState(
        val searchQuery: String = "",
        val isSearchExpanded: Boolean = false,
        val selectedCategoryFilter: CategoryFilter = CategoryFilter.All,
        val isScanning: Boolean = false,
        val showImportDialog: Boolean = false,
        val showFilterSheet: Boolean = false,
        val showOverflowMenu: Boolean = false,
        val showAddPathDialog: Boolean = false,
        val manualPathInput: String = "",
        val showCategoryManager: Boolean = false,
        val showBatchCategoryDialog: Boolean = false,
        val contextMenuMedia: LibraryMediaRecord? = null,
        val selectedMediaIds: Set<String> = emptySet(),
        val isSelecting: Boolean = false,
    ) {
        fun clearSelection(): LibraryControlState = copy(
            selectedMediaIds = emptySet(),
            isSelecting = false,
            showBatchCategoryDialog = false,
        )
    }
}
