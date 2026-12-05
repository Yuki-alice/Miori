package com.miori.feature.comic.reader

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.ReaderBackground
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.ReaderScaleType
import com.miori.core.database.repository.ReadingMode
import com.miori.core.database.repository.TapZoneMode
import com.miori.feature.comic.local.LocalComicPageSource
import com.miori.feature.comic.local.LocalFileAccessor
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class ComicReaderState(
    val mediaId: String = "",
    val mediaTitle: String = "",
    val chapters: List<ChapterRecord> = emptyList(),
    val currentChapterIndex: Int = -1,
    val pages: List<LocalComicPageSource> = emptyList(),
    val currentPageIndex: Int = 0,
    val isLoading: Boolean = true,
    val error: String? = null,
    val preferences: ReaderPreferences = ReaderPreferences(),
    val isPerComicOverride: Boolean = false,
    val showHud: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showChapterDrawer: Boolean = false,
) {
    val currentChapter: ChapterRecord? get() = chapters.getOrNull(currentChapterIndex)
    val hasPrevChapter: Boolean get() = currentChapterIndex > 0
    val hasNextChapter: Boolean get() = currentChapterIndex in 0 until chapters.lastIndex
    val totalPages: Int get() = pages.size
}

sealed interface ComicReaderAction {
    data class PageChanged(val index: Int) : ComicReaderAction
    data class JumpToPage(val index: Int) : ComicReaderAction
    data object NextPage : ComicReaderAction
    data object PrevPage : ComicReaderAction
    data object NextChapter : ComicReaderAction
    data object PrevChapter : ComicReaderAction
    data class SelectChapter(val chapterId: String) : ComicReaderAction
    data object ToggleHud : ComicReaderAction
    data object HideHud : ComicReaderAction
    data object ToggleSettingsSheet : ComicReaderAction
    data object ToggleChapterDrawer : ComicReaderAction
    data class UpdateReadingMode(val mode: ReadingMode) : ComicReaderAction
    data class UpdateScaleType(val scaleType: ReaderScaleType) : ComicReaderAction
    data class UpdateBackground(val background: ReaderBackground) : ComicReaderAction
    data class UpdateTapZoneMode(val mode: TapZoneMode) : ComicReaderAction
    data class UpdateWebtoonPadding(val paddingDp: Int) : ComicReaderAction
    data class UpdatePreloadPages(val count: Int) : ComicReaderAction
    data class UpdateShowPageNumber(val show: Boolean) : ComicReaderAction
    data class TogglePerComicScope(val perComic: Boolean) : ComicReaderAction
    data object ResetPerComicOverride : ComicReaderAction
}

sealed interface ComicReaderEffect {
    data class ShowMessage(val text: String) : ComicReaderEffect
}

class ComicReaderViewModel(
    private val mediaId: String,
    initialChapterId: String,
    private val libraryRepository: LibraryRepository,
    private val fileAccessor: LocalFileAccessor,
) : ViewModel() {

    private val _state = MutableStateFlow(ComicReaderState(mediaId = mediaId, isLoading = true))
    val state: StateFlow<ComicReaderState> = _state.asStateFlow()

    private val _effects = Channel<ComicReaderEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        loadSession(initialChapterId)
    }

    private fun loadSession(initialChapterId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            runCatching {
                val media = libraryRepository.getMedia(mediaId)
                    ?: error("漫画记录不存在: $mediaId")
                val chapters = libraryRepository.getChapters(mediaId)
                val targetIndex = chapters.indexOfFirst { it.id == initialChapterId }
                    .takeIf { it >= 0 } ?: 0
                val (prefs, isOverride) = libraryRepository.getReaderPreferences(mediaId)

                _state.update {
                    it.copy(
                        mediaTitle = media.title,
                        chapters = chapters,
                        currentChapterIndex = targetIndex,
                        preferences = prefs,
                        isPerComicOverride = isOverride,
                    )
                }

                val chapter = chapters.getOrNull(targetIndex)
                    ?: error("没有可阅读的章节")
                loadChapterInternal(targetIndex, chapter, jumpToLastPage = false)
            }.onFailure { err ->
                _state.update { it.copy(isLoading = false, error = err.message ?: "加载失败") }
            }
        }
    }

    private suspend fun loadChapterInternal(
        chapterIndex: Int,
        chapter: ChapterRecord,
        jumpToLastPage: Boolean,
    ) {
        _state.update {
            it.copy(
                currentChapterIndex = chapterIndex,
                isLoading = true,
                error = null,
                showChapterDrawer = false,
            )
        }
        val pages = fileAccessor.listChapterPages(chapter)
        if (pages.isEmpty()) {
            _state.update {
                it.copy(
                    pages = emptyList(),
                    currentPageIndex = 0,
                    isLoading = false,
                    error = "当前章节中没有图片 (${chapter.title})",
                )
            }
            return
        }
        val initialPage = when {
            jumpToLastPage -> pages.lastIndex
            chapter.isRead -> 0
            else -> chapter.lastPageRead.coerceIn(0, pages.lastIndex)
        }
        _state.update {
            it.copy(
                pages = pages,
                currentPageIndex = initialPage,
                isLoading = false,
                error = null,
            )
        }
        persistProgress(chapter.id, initialPage, pages.size)
    }

    fun onAction(action: ComicReaderAction) {
        when (action) {
            is ComicReaderAction.PageChanged -> handlePageChanged(action.index)
            is ComicReaderAction.JumpToPage -> handlePageChanged(action.index)
            ComicReaderAction.NextPage -> stepPage(+1)
            ComicReaderAction.PrevPage -> stepPage(-1)
            ComicReaderAction.NextChapter -> switchChapter(+1, jumpToLastPage = false)
            ComicReaderAction.PrevChapter -> switchChapter(-1, jumpToLastPage = false)
            is ComicReaderAction.SelectChapter -> {
                val idx = _state.value.chapters.indexOfFirst { it.id == action.chapterId }
                if (idx >= 0) {
                    val ch = _state.value.chapters[idx]
                    viewModelScope.launch { loadChapterInternal(idx, ch, jumpToLastPage = false) }
                }
            }
            ComicReaderAction.ToggleHud -> {
                _state.update {
                    val nextHud = !it.showHud
                    it.copy(
                        showHud = nextHud,
                        showSettingsSheet = if (!nextHud) false else it.showSettingsSheet,
                        showChapterDrawer = if (!nextHud) false else it.showChapterDrawer,
                    )
                }
            }
            ComicReaderAction.HideHud -> {
                _state.update {
                    it.copy(showHud = false, showSettingsSheet = false, showChapterDrawer = false)
                }
            }
            ComicReaderAction.ToggleSettingsSheet -> {
                _state.update {
                    it.copy(
                        showSettingsSheet = !it.showSettingsSheet,
                        showChapterDrawer = false,
                        showHud = true,
                    )
                }
            }
            ComicReaderAction.ToggleChapterDrawer -> {
                _state.update {
                    it.copy(
                        showChapterDrawer = !it.showChapterDrawer,
                        showSettingsSheet = false,
                        showHud = true,
                    )
                }
            }
            is ComicReaderAction.UpdateReadingMode -> updatePrefs { it.copy(readingMode = action.mode) }
            is ComicReaderAction.UpdateScaleType -> updatePrefs { it.copy(scaleType = action.scaleType) }
            is ComicReaderAction.UpdateBackground -> updatePrefs { it.copy(background = action.background) }
            is ComicReaderAction.UpdateTapZoneMode -> updatePrefs { it.copy(tapZoneMode = action.mode) }
            is ComicReaderAction.UpdateWebtoonPadding -> updatePrefs {
                it.copy(webtoonPaddingDp = action.paddingDp.coerceIn(0, 64))
            }
            is ComicReaderAction.UpdatePreloadPages -> updatePrefs {
                it.copy(preloadPages = action.count.coerceIn(1, 8))
            }
            is ComicReaderAction.UpdateShowPageNumber -> updatePrefs { it.copy(showPageNumber = action.show) }
            is ComicReaderAction.TogglePerComicScope -> handleToggleScope(action.perComic)
            ComicReaderAction.ResetPerComicOverride -> handleResetOverride()
        }
    }

    private fun handlePageChanged(index: Int) {
        val s = _state.value
        if (s.pages.isEmpty()) return
        val clamped = index.coerceIn(0, s.pages.lastIndex)
        if (clamped == s.currentPageIndex) return
        _state.update { it.copy(currentPageIndex = clamped) }
        val chapter = s.currentChapter ?: return
        persistProgress(chapter.id, clamped, s.pages.size)
    }

    private fun stepPage(delta: Int) {
        val s = _state.value
        if (s.pages.isEmpty()) return
        val next = s.currentPageIndex + delta
        when {
            next in 0..s.pages.lastIndex -> handlePageChanged(next)
            next > s.pages.lastIndex -> {
                if (s.hasNextChapter) {
                    switchChapter(+1, jumpToLastPage = false)
                } else {
                    _effects.trySend(ComicReaderEffect.ShowMessage("已经是最后一页"))
                }
            }
            next < 0 -> {
                if (s.hasPrevChapter) {
                    switchChapter(-1, jumpToLastPage = true)
                } else {
                    _effects.trySend(ComicReaderEffect.ShowMessage("已经是第一页"))
                }
            }
        }
    }

    private fun switchChapter(delta: Int, jumpToLastPage: Boolean) {
        val s = _state.value
        val nextIdx = s.currentChapterIndex + delta
        val target = s.chapters.getOrNull(nextIdx)
        if (target == null) {
            _effects.trySend(
                ComicReaderEffect.ShowMessage(if (delta > 0) "没有下一话了" else "已经是第一话"),
            )
            return
        }
        viewModelScope.launch {
            loadChapterInternal(nextIdx, target, jumpToLastPage)
            _effects.trySend(ComicReaderEffect.ShowMessage("已切换到：${target.title}"))
        }
    }

    private fun persistProgress(chapterId: String, pageIndex: Int, totalPages: Int) {
        viewModelScope.launch {
            libraryRepository.saveReadingProgress(
                mediaId = mediaId,
                chapterId = chapterId,
                pageIndex = pageIndex,
                totalPages = totalPages,
            )
        }
    }

    private fun updatePrefs(transform: (ReaderPreferences) -> ReaderPreferences) {
        val s = _state.value
        val updated = transform(s.preferences)
        _state.update { it.copy(preferences = updated) }
        val scopeId = if (s.isPerComicOverride) mediaId else ReaderPreferences.GLOBAL_SCOPE_ID
        viewModelScope.launch {
            libraryRepository.saveReaderPreferences(scopeId, updated)
        }
    }

    private fun handleToggleScope(perComic: Boolean) {
        val s = _state.value
        viewModelScope.launch {
            if (perComic) {
                libraryRepository.saveReaderPreferences(mediaId, s.preferences)
                _state.update { it.copy(isPerComicOverride = true) }
            } else {
                libraryRepository.clearPerComicPreferences(mediaId)
                val (globalPrefs, _) = libraryRepository.getReaderPreferences(null)
                _state.update { it.copy(isPerComicOverride = false, preferences = globalPrefs) }
            }
        }
    }

    private fun handleResetOverride() {
        viewModelScope.launch {
            libraryRepository.clearPerComicPreferences(mediaId)
            val (globalPrefs, _) = libraryRepository.getReaderPreferences(null)
            _state.update { it.copy(isPerComicOverride = false, preferences = globalPrefs) }
            _effects.trySend(ComicReaderEffect.ShowMessage("已恢复为全局默认阅读设置"))
        }
    }
}
