package com.miori.shared.updates

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miori.core.database.repository.CategoryRecord
import com.miori.core.database.repository.ChapterDownloadRecord
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.UpdateTimelineRecord
import com.miori.shared.download.ChapterDownloadManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class UpdateFilter(val label: String) {
    ALL("全部"),
    UNREAD("仅未读"),
    DOWNLOADED("已缓存"),
}

@Immutable
data class UpdatesUiState(
    val entries: List<UpdateTimelineRecord> = emptyList(),
    val categories: List<CategoryRecord> = emptyList(),
    val selectedCategoryId: String? = null,
    val selectedFilter: UpdateFilter = UpdateFilter.ALL,
    val downloads: List<ChapterDownloadRecord> = emptyList(),
    val isQueuePaused: Boolean = false,
    val showQueueSheet: Boolean = false,
    val progress: LibraryUpdateProgress = LibraryUpdateProgress(),
    val lastSummary: String? = null,
) {
    val activeDownloadCount: Int
        get() = downloads.count {
            it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING
        }
}

sealed interface UpdatesAction {
    data class CheckUpdates(val categoryId: String? = null) : UpdatesAction
    data class SelectCategory(val categoryId: String?) : UpdatesAction
    data class SelectFilter(val filter: UpdateFilter) : UpdatesAction
    data class SetQueueSheetVisible(val visible: Boolean) : UpdatesAction
    data class DownloadChapter(val mediaId: String, val chapterId: String) : UpdatesAction
    data class CancelDownload(val chapterId: String) : UpdatesAction
    data class DeleteDownload(val chapterId: String) : UpdatesAction
    data object TogglePauseQueue : UpdatesAction
    data object ClearAllDownloads : UpdatesAction
    data object DismissSummary : UpdatesAction
}

class UpdatesViewModel(
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    private val checkLibraryUpdatesUseCase: CheckLibraryUpdatesUseCase,
    private val downloadManager: ChapterDownloadManager,
) : ViewModel() {

    private val control = MutableStateFlow(ControlState())

    val state: StateFlow<UpdatesUiState> = combine(
        libraryRepository.observeUpdateTimeline(250L),
        libraryRepository.observeCategories(),
        libraryRepository.observeMediaCategoryMap(),
        downloadRepository.observeAllDownloads(),
        downloadManager.isPaused,
        control,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val timeline = values[0] as List<UpdateTimelineRecord>
        @Suppress("UNCHECKED_CAST")
        val categories = values[1] as List<CategoryRecord>
        @Suppress("UNCHECKED_CAST")
        val mediaCatMap = values[2] as Map<String, Set<String>>
        @Suppress("UNCHECKED_CAST")
        val downloads = values[3] as List<ChapterDownloadRecord>
        val paused = values[4] as Boolean
        val ctrl = values[5] as ControlState

        val validCategory = ctrl.selectedCategoryId?.takeIf { id -> categories.any { it.id == id } }
        val byCategory = if (validCategory == null) {
            timeline
        } else {
            timeline.filter { validCategory in (mediaCatMap[it.mediaId] ?: emptySet()) }
        }
        val filtered = when (ctrl.selectedFilter) {
            UpdateFilter.ALL -> byCategory
            UpdateFilter.UNREAD -> byCategory.filter { !it.isRead }
            UpdateFilter.DOWNLOADED -> byCategory.filter { it.downloadStatus == DownloadStatus.COMPLETED }
        }

        UpdatesUiState(
            entries = filtered,
            categories = categories,
            selectedCategoryId = validCategory,
            selectedFilter = ctrl.selectedFilter,
            downloads = downloads,
            isQueuePaused = paused,
            showQueueSheet = ctrl.showQueueSheet,
            progress = ctrl.progress,
            lastSummary = ctrl.lastSummary,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UpdatesUiState(),
    )

    fun onAction(action: UpdatesAction) {
        when (action) {
            is UpdatesAction.CheckUpdates -> {
                val targetCat = action.categoryId ?: control.value.selectedCategoryId
                startCheckUpdates(targetCat)
            }
            is UpdatesAction.SelectCategory -> {
                control.update { it.copy(selectedCategoryId = action.categoryId) }
            }
            is UpdatesAction.SelectFilter -> {
                control.update { it.copy(selectedFilter = action.filter) }
            }
            is UpdatesAction.SetQueueSheetVisible -> {
                control.update { it.copy(showQueueSheet = action.visible) }
            }
            is UpdatesAction.DownloadChapter -> {
                viewModelScope.launch {
                    downloadManager.enqueueChapter(action.mediaId, action.chapterId)
                }
            }
            is UpdatesAction.CancelDownload -> {
                viewModelScope.launch { downloadManager.cancelDownload(action.chapterId) }
            }
            is UpdatesAction.DeleteDownload -> {
                viewModelScope.launch { downloadManager.deleteDownloadedChapter(action.chapterId) }
            }
            UpdatesAction.TogglePauseQueue -> {
                viewModelScope.launch {
                    if (downloadManager.isPaused.value) {
                        downloadManager.resumeQueue()
                    } else {
                        downloadManager.pauseQueue()
                    }
                }
            }
            UpdatesAction.ClearAllDownloads -> {
                viewModelScope.launch { downloadManager.clearAllDownloads() }
            }
            UpdatesAction.DismissSummary -> {
                control.update { it.copy(lastSummary = null) }
            }
        }
    }

    private fun startCheckUpdates(categoryId: String?) {
        if (control.value.progress.isRunning) return
        viewModelScope.launch {
            val summary = checkLibraryUpdatesUseCase.execute(categoryId = categoryId) { prog ->
                control.update { it.copy(progress = prog) }
            }
            val msg = buildString {
                if (summary.checkedCount == 0) {
                    append("书架中暂无在线漫画可检查更新")
                } else {
                    append("已检查 ${summary.checkedCount} 部作品，发现 ${summary.newChaptersCount} 个新章节")
                    if (summary.failures.isNotEmpty()) {
                        append("（${summary.failures.size} 部检查失败）")
                    }
                }
            }
            control.update {
                it.copy(
                    progress = LibraryUpdateProgress(isRunning = false),
                    lastSummary = msg,
                )
            }
        }
    }

    private data class ControlState(
        val selectedCategoryId: String? = null,
        val selectedFilter: UpdateFilter = UpdateFilter.ALL,
        val showQueueSheet: Boolean = false,
        val progress: LibraryUpdateProgress = LibraryUpdateProgress(),
        val lastSummary: String? = null,
    )
}
