package com.miori.shared.library

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miori.core.database.repository.CategoryRecord
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.LocalRootRecord
import com.miori.feature.comic.local.ScanLocalLibraryUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
sealed interface CategoryFilter {
    data object All : CategoryFilter
    data object Uncategorized : CategoryFilter
    data class ById(val categoryId: String) : CategoryFilter
}

@Immutable
data class LibraryUiState(
    val items: List<LibraryMediaRecord> = emptyList(),
    val totalLibraryCount: Int = 0,
    val uncategorizedCount: Int = 0,
    val roots: List<LocalRootRecord> = emptyList(),
    val categories: List<CategoryRecord> = emptyList(),
    val mediaCategoryMap: Map<String, Set<String>> = emptyMap(),
    val selectedCategoryFilter: CategoryFilter = CategoryFilter.All,
    val searchQuery: String = "",
    val isScanning: Boolean = false,
    val showAddPathDialog: Boolean = false,
    val manualPathInput: String = "",
    val showCategoryManager: Boolean = false,
)

sealed interface LibraryAction {
    data class SearchQueryChanged(val query: String) : LibraryAction
    data class AddAndScanRoot(val uri: String, val displayName: String) : LibraryAction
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
}

sealed interface LibraryEffect {
    data class ShowMessage(val message: String) : LibraryEffect
}

class LibraryViewModel(
    private val libraryRepository: LibraryRepository,
    private val scanLocalLibraryUseCase: ScanLocalLibraryUseCase,
) : ViewModel() {

    private val localControl = MutableStateFlow(LibraryControlState())
    private val _effects = Channel<LibraryEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    val state: StateFlow<LibraryUiState> = combine(
        libraryRepository.observeLibraryMedia(),
        libraryRepository.observeLocalRoots(),
        libraryRepository.observeCategories(),
        libraryRepository.observeMediaCategoryMap(),
        localControl,
    ) { media, roots, categories, mediaCatMap, ctrl ->
        val validFilter = when (val f = ctrl.selectedCategoryFilter) {
            is CategoryFilter.ById -> if (categories.any { it.id == f.categoryId }) f else CategoryFilter.All
            else -> f
        }
        val byCategory = when (validFilter) {
            CategoryFilter.All -> media
            CategoryFilter.Uncategorized -> media.filter { mediaCatMap[it.id].isNullOrEmpty() }
            is CategoryFilter.ById -> media.filter { validFilter.categoryId in (mediaCatMap[it.id] ?: emptySet()) }
        }
        val query = ctrl.searchQuery.trim()
        val filtered = if (query.isEmpty()) {
            byCategory
        } else {
            byCategory.filter { item ->
                item.title.contains(query, ignoreCase = true) ||
                    item.authors.any { it.contains(query, ignoreCase = true) }
            }
        }
        val uncategorizedCount = media.count { mediaCatMap[it.id].isNullOrEmpty() }

        LibraryUiState(
            items = filtered,
            totalLibraryCount = media.size,
            uncategorizedCount = uncategorizedCount,
            roots = roots,
            categories = categories,
            mediaCategoryMap = mediaCatMap,
            selectedCategoryFilter = validFilter,
            searchQuery = ctrl.searchQuery,
            isScanning = ctrl.isScanning,
            showAddPathDialog = ctrl.showAddPathDialog,
            manualPathInput = ctrl.manualPathInput,
            showCategoryManager = ctrl.showCategoryManager,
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
            is LibraryAction.AddAndScanRoot -> addAndScanRoot(action.uri, action.displayName)
            LibraryAction.RescanAll -> rescanAll()
            is LibraryAction.DeleteRoot -> {
                viewModelScope.launch {
                    libraryRepository.deleteLocalRoot(action.rootId)
                    _effects.trySend(LibraryEffect.ShowMessage("已移除本地目录及索引"))
                }
            }
            LibraryAction.OpenManualPathDialog -> {
                localControl.update { it.copy(showAddPathDialog = true, manualPathInput = "") }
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
                    val name = path.trimEnd('/', '\\').substringAfterLast('/').substringAfterLast('\\')
                        .ifBlank { path }
                    addAndScanRoot(path, name)
                }
            }
            is LibraryAction.SelectCategoryFilter -> {
                localControl.update { it.copy(selectedCategoryFilter = action.filter) }
            }
            LibraryAction.OpenCategoryManager -> {
                localControl.update { it.copy(showCategoryManager = true) }
            }
            LibraryAction.CloseCategoryManager -> {
                localControl.update { it.copy(showCategoryManager = false) }
            }
            is LibraryAction.CreateCategory -> {
                viewModelScope.launch {
                    val created = libraryRepository.createCategory(action.name)
                    if (created != null) {
                        _effects.trySend(LibraryEffect.ShowMessage("已创建分类「${created.name}」"))
                    }
                }
            }
            is LibraryAction.RenameCategory -> {
                viewModelScope.launch {
                    libraryRepository.renameCategory(action.categoryId, action.newName)
                }
            }
            is LibraryAction.DeleteCategory -> {
                viewModelScope.launch {
                    libraryRepository.deleteCategory(action.categoryId)
                    _effects.trySend(LibraryEffect.ShowMessage("已删除分类"))
                }
            }
        }
    }

    private fun addAndScanRoot(uri: String, displayName: String) {
        if (localControl.value.isScanning) return
        viewModelScope.launch {
            localControl.update { it.copy(isScanning = true) }
            runCatching {
                scanLocalLibraryUseCase.addAndScanRoot(uri, displayName)
            }.onSuccess { (root, count) ->
                _effects.trySend(LibraryEffect.ShowMessage("已扫描「${root.displayName}」，发现 $count 部本地漫画"))
            }.onFailure { err ->
                _effects.trySend(LibraryEffect.ShowMessage("扫描失败: ${err.message}"))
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
                _effects.trySend(LibraryEffect.ShowMessage("刷新完成，共索引 $count 部本地漫画"))
            }.onFailure { err ->
                _effects.trySend(LibraryEffect.ShowMessage("刷新失败: ${err.message}"))
            }
            localControl.update { it.copy(isScanning = false) }
        }
    }

    private data class LibraryControlState(
        val searchQuery: String = "",
        val selectedCategoryFilter: CategoryFilter = CategoryFilter.All,
        val isScanning: Boolean = false,
        val showAddPathDialog: Boolean = false,
        val manualPathInput: String = "",
        val showCategoryManager: Boolean = false,
    )
}
