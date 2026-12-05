package com.miori.shared.detail

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.LibraryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class ComicDetailUiState(
    val media: LibraryMediaRecord? = null,
    val allChapters: List<ChapterRecord> = emptyList(),
    val groups: List<String> = emptyList(),
    val selectedGroup: String? = null,
    val visibleChapters: List<ChapterRecord> = emptyList(),
    val sortDescending: Boolean = false,
    val resumeChapter: ChapterRecord? = null,
)

sealed interface ComicDetailAction {
    data class SelectGroup(val group: String) : ComicDetailAction
    data object ToggleSortOrder : ComicDetailAction
    data class ToggleChapterRead(val chapter: ChapterRecord) : ComicDetailAction
}

class ComicDetailViewModel(
    private val mediaId: String,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    private val control = MutableStateFlow(DetailControlState())

    val state: StateFlow<ComicDetailUiState> = combine(
        libraryRepository.observeMedia(mediaId),
        libraryRepository.observeChapters(mediaId),
        control,
    ) { media, chapters, ctrl ->
        val groups = chapters.map { it.groupName ?: "正篇" }.distinct()
        val activeGroup = ctrl.selectedGroup?.takeIf { it in groups } ?: groups.firstOrNull()
        val groupFiltered = if (groups.size <= 1 || activeGroup == null) {
            chapters
        } else {
            chapters.filter { (it.groupName ?: "正篇") == activeGroup }
        }
        val displayed = if (ctrl.sortDescending) groupFiltered.reversed() else groupFiltered
        val resumeTarget = chapters.firstOrNull { !it.isRead } ?: chapters.firstOrNull()

        ComicDetailUiState(
            media = media,
            allChapters = chapters,
            groups = groups,
            selectedGroup = activeGroup,
            visibleChapters = displayed,
            sortDescending = ctrl.sortDescending,
            resumeChapter = resumeTarget,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ComicDetailUiState(),
    )

    fun onAction(action: ComicDetailAction) {
        when (action) {
            is ComicDetailAction.SelectGroup -> {
                control.update { it.copy(selectedGroup = action.group) }
            }
            ComicDetailAction.ToggleSortOrder -> {
                control.update { it.copy(sortDescending = !it.sortDescending) }
            }
            is ComicDetailAction.ToggleChapterRead -> {
                viewModelScope.launch {
                    libraryRepository.setChapterRead(action.chapter.id, !action.chapter.isRead)
                }
            }
        }
    }

    private data class DetailControlState(
        val selectedGroup: String? = null,
        val sortDescending: Boolean = false,
    )
}
