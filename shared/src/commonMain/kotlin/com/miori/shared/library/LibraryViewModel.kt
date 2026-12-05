package com.miori.shared.library

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
data class LibraryUiState(
    val items: List<LibraryMediaRecord> = emptyList(),
    val roots: List<LocalRootRecord> = emptyList(),
    val searchQuery: String = "",
    val isScanning: Boolean = false,
    val showAddPathDialog: Boolean = false,
    val manualPathInput: String = "",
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
        localControl,
    ) { media, roots, ctrl ->
        val query = ctrl.searchQuery.trim()
        val filtered = if (query.isEmpty()) {
            media
        } else {
            media.filter { item ->
                item.title.contains(query, ignoreCase = true) ||
                    item.authors.any { it.contains(query, ignoreCase = true) }
            }
        }
        LibraryUiState(
            items = filtered,
            roots = roots,
            searchQuery = ctrl.searchQuery,
            isScanning = ctrl.isScanning,
            showAddPathDialog = ctrl.showAddPathDialog,
            manualPathInput = ctrl.manualPathInput,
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
        val isScanning: Boolean = false,
        val showAddPathDialog: Boolean = false,
        val manualPathInput: String = "",
    )
}
