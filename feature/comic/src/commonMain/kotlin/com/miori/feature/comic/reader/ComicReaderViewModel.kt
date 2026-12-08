package com.miori.feature.comic.reader

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miori.core.database.repository.AppSettingsRepository
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.ReaderBackground
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.ReaderScaleType
import com.miori.core.database.repository.ReadingMode
import com.miori.core.database.repository.TapZoneMode
import com.miori.core.model.ChapterCommentsProvider
import com.miori.core.model.Comment
import com.miori.feature.comic.local.PageBytesResolver
import com.miori.feature.comic.local.PageImageExporter
import com.miori.feature.comic.resources.Res
import com.miori.feature.comic.resources.comic_chapter_switched
import com.miori.feature.comic.resources.comic_comments_failed
import com.miori.feature.comic.resources.comic_empty_chapter
import com.miori.feature.comic.resources.comic_export_failed
import com.miori.feature.comic.resources.comic_export_saved_file
import com.miori.feature.comic.resources.comic_export_saved_path
import com.miori.feature.comic.resources.comic_export_shared
import com.miori.feature.comic.resources.comic_export_unavailable
import com.miori.feature.comic.resources.comic_first_chapter
import com.miori.feature.comic.resources.comic_first_page
import com.miori.feature.comic.resources.comic_last_page
import com.miori.feature.comic.resources.comic_load_failed
import com.miori.feature.comic.resources.comic_load_pages_failed
import com.miori.feature.comic.resources.comic_local_comments_unsupported
import com.miori.feature.comic.resources.comic_missing_media_id
import com.miori.feature.comic.resources.comic_missing_readable_chapter
import com.miori.feature.comic.resources.comic_no_next_chapter
import com.miori.feature.comic.resources.comic_parse_image_failed
import com.miori.feature.comic.resources.comic_progress_save_failed
import com.miori.feature.comic.resources.comic_settings_reset
import kotlinx.coroutines.IO
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

@Immutable
data class ComicReaderState(
    val mediaId: String = "",
    val mediaTitle: String = "",
    val isRemoteMedia: Boolean = false,
    val chapters: List<ChapterRecord> = emptyList(),
    val currentChapterIndex: Int = -1,
    val pages: List<ReaderPageItem> = emptyList(),
    val currentPageIndex: Int = 0,
    val widePageIndices: Set<Int> = emptySet(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val preferences: ReaderPreferences = ReaderPreferences(),
    val isPerComicOverride: Boolean = false,
    val isIncognito: Boolean = false,
    val showHud: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showChapterDrawer: Boolean = false,
    val showCommentsDrawer: Boolean = false,
    val activePageMenuIndex: Int? = null,
    val chapterComments: List<Comment> = emptyList(),
    val isLoadingComments: Boolean = false,
    val commentsError: String? = null,
) {
    val currentChapter: ChapterRecord? get() = chapters.getOrNull(currentChapterIndex)
    val hasPrevChapter: Boolean get() = currentChapterIndex > 0
    val hasNextChapter: Boolean get() = currentChapterIndex in 0 until chapters.lastIndex
    val totalPages: Int get() = pages.size
}

sealed interface ComicReaderAction {
    data class PageChanged(val index: Int, val chapterId: String? = null) : ComicReaderAction
    data class JumpToPage(val index: Int) : ComicReaderAction
    data class RetryPage(val index: Int) : ComicReaderAction
    data class ReportPageSize(val index: Int, val width: Int, val height: Int) : ComicReaderAction
    data object ReloadChapter : ComicReaderAction
    data object NextPage : ComicReaderAction
    data object PrevPage : ComicReaderAction
    data object NextChapter : ComicReaderAction
    data object PrevChapter : ComicReaderAction
    data class SelectChapter(val chapterId: String) : ComicReaderAction
    data object ToggleHud : ComicReaderAction
    data object HideHud : ComicReaderAction
    data object ToggleSettingsSheet : ComicReaderAction
    data object ToggleChapterDrawer : ComicReaderAction
    data object ToggleCommentsDrawer : ComicReaderAction
    data object RefreshComments : ComicReaderAction
    data class OpenPageMenu(val index: Int?) : ComicReaderAction
    data class SavePage(val index: Int) : ComicReaderAction
    data class SharePage(val index: Int) : ComicReaderAction
    data class UpdateReadingMode(val mode: ReadingMode) : ComicReaderAction
    data class UpdateScaleType(val scaleType: ReaderScaleType) : ComicReaderAction
    data class UpdateBackground(val background: ReaderBackground) : ComicReaderAction
    data class UpdateTapZoneMode(val mode: TapZoneMode) : ComicReaderAction
    data class UpdateWebtoonPadding(val paddingDp: Int) : ComicReaderAction
    data class UpdatePreloadPages(val count: Int) : ComicReaderAction
    data class UpdateShowPageNumber(val show: Boolean) : ComicReaderAction
    data class UpdateDoublePageMode(val enabled: Boolean) : ComicReaderAction
    data class UpdateAutoCropBorders(val enabled: Boolean) : ComicReaderAction
    data class UpdateVolumeKeyPaging(val enabled: Boolean) : ComicReaderAction
    data class UpdateBrightnessDim(val dim: Float) : ComicReaderAction
    data class TogglePerComicScope(val perComic: Boolean) : ComicReaderAction
    data object ResetPerComicOverride : ComicReaderAction
}

sealed interface ComicReaderEffect {
    class ShowMessage(val resource: StringResource, vararg val arguments: Any) : ComicReaderEffect
}

class ComicReaderViewModel(
    private val mediaId: String,
    initialChapterId: String,
    private val libraryRepository: LibraryRepository,
    private val pageLoader: ChapterPageLoader,
    private val appSettingsRepository: AppSettingsRepository? = null,
    private val chapterCommentsProvider: ChapterCommentsProvider? = null,
    private val pageBytesResolver: PageBytesResolver? = null,
    private val pageImageExporter: PageImageExporter? = null,
    private val onChapterReadAutoCleanup: (suspend (String) -> Unit)? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(ComicReaderState(mediaId = mediaId, isLoading = true))
    val state: StateFlow<ComicReaderState> = _state.asStateFlow()

    private val _effects = Channel<ComicReaderEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private var loadedMedia: LibraryMediaRecord? = null
    private var chapterGeneration: Long = 0L
    private var autoDeleteOnRead: Boolean = false
    private val cleanedUpChapters = HashSet<String>()

    init {
        appSettingsRepository?.let { repo ->
            viewModelScope.launch {
                repo.observeSettings().collectLatest { settings ->
                    autoDeleteOnRead = settings.autoDeleteReadCache
                    _state.update { it.copy(isIncognito = settings.incognitoMode) }
                }
            }
        }
        loadSession(initialChapterId)
    }

    private fun loadSession(initialChapterId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            runCatching {
                val media = libraryRepository.getMedia(mediaId)
                    ?: error(getString(Res.string.comic_missing_media_id, mediaId))
                loadedMedia = media
                val chapters = libraryRepository.getChapters(mediaId)
                val targetIndex = chapters.indexOfFirst { it.id == initialChapterId }
                    .takeIf { it >= 0 } ?: 0
                val (prefs, isOverride) = libraryRepository.getReaderPreferences(mediaId)
                val currentIncognito = appSettingsRepository?.getSettings()?.incognitoMode ?: false
                autoDeleteOnRead = appSettingsRepository?.getSettings()?.autoDeleteReadCache ?: false

                _state.update {
                    it.copy(
                        mediaTitle = media.title,
                        isRemoteMedia = media.sourceId != "local",
                        chapters = chapters,
                        currentChapterIndex = targetIndex,
                        preferences = prefs,
                        isPerComicOverride = isOverride,
                        isIncognito = currentIncognito,
                    )
                }

                val chapter = chapters.getOrNull(targetIndex)
                    ?: error(getString(Res.string.comic_missing_readable_chapter))
                loadChapterInternal(targetIndex, chapter, jumpToLastPage = false)
            }.onFailure { err ->
                _state.update { it.copy(isLoading = false, error = err.message ?: getString(Res.string.comic_load_failed)) }
            }
        }
    }

    private suspend fun loadChapterInternal(
        chapterIndex: Int,
        chapter: ChapterRecord,
        jumpToLastPage: Boolean,
    ) {
        val generation = ++chapterGeneration
        val media = loadedMedia ?: libraryRepository.getMedia(mediaId)?.also { loadedMedia = it }
            ?: error(getString(Res.string.comic_missing_media_id, mediaId))

        _state.update {
            it.copy(
                currentChapterIndex = chapterIndex,
                isLoading = true,
                error = null,
                showChapterDrawer = false,
                showCommentsDrawer = false,
                activePageMenuIndex = null,
                widePageIndices = emptySet(),
                chapterComments = emptyList(),
                commentsError = null,
            )
        }
        val pages = runCatching { pageLoader.loadPages(media, chapter) }
            .getOrElse { err ->
                if (generation == chapterGeneration) {
                    _state.update {
                        it.copy(
                            pages = emptyList(),
                            currentPageIndex = 0,
                            isLoading = false,
                            error = err.message ?: getString(Res.string.comic_load_pages_failed),
                        )
                    }
                }
                return
            }

        if (generation != chapterGeneration) return

        if (pages.isEmpty()) {
            _state.update {
                it.copy(
                    pages = emptyList(),
                    currentPageIndex = 0,
                    isLoading = false,
                    error = getString(Res.string.comic_empty_chapter, chapter.title),
                )
            }
            return
        }
        val savedChapter = libraryRepository.getChapterForReading(chapter.id) ?: chapter
        if (generation != chapterGeneration) return
        val initialPage = if (jumpToLastPage) pages.lastIndex else savedChapter.lastPageRead.coerceIn(0, pages.lastIndex)
        _state.update {
            it.copy(
                pages = pages,
                currentPageIndex = initialPage,
                chapters = it.chapters.map { record -> if (record.id == savedChapter.id) savedChapter else record },
                isLoading = false,
                error = null,
            )
        }
        persistProgress(chapter.id, initialPage, pages.size, allowAutoDelete = false)
        ensureLazyPagesResolved(initialPage, generation)
    }

    fun onAction(action: ComicReaderAction) {
        when (action) {
            is ComicReaderAction.PageChanged -> handlePageChanged(action.index, action.chapterId)
            is ComicReaderAction.JumpToPage -> handlePageChanged(action.index)
            is ComicReaderAction.RetryPage -> retryPage(action.index)
            is ComicReaderAction.ReportPageSize -> {
                if (action.width > 0 && action.height > 0 && action.width > action.height * 1.05) {
                    _state.update { current ->
                        if (action.index in current.widePageIndices) {
                            current
                        } else {
                            current.copy(widePageIndices = current.widePageIndices + action.index)
                        }
                    }
                }
            }
            ComicReaderAction.ReloadChapter -> {
                val s = _state.value
                val ch = s.currentChapter ?: return
                viewModelScope.launch {
                    loadChapterInternal(s.currentChapterIndex, ch, jumpToLastPage = false)
                }
            }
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
                        activePageMenuIndex = null,
                        showSettingsSheet = if (!nextHud) false else it.showSettingsSheet,
                        showChapterDrawer = if (!nextHud) false else it.showChapterDrawer,
                        showCommentsDrawer = if (!nextHud) false else it.showCommentsDrawer,
                    )
                }
            }
            ComicReaderAction.HideHud -> {
                _state.update {
                    it.copy(
                        showHud = false,
                        showSettingsSheet = false,
                        showChapterDrawer = false,
                        showCommentsDrawer = false,
                        activePageMenuIndex = null,
                    )
                }
            }
            ComicReaderAction.ToggleSettingsSheet -> {
                _state.update {
                    it.copy(
                        showSettingsSheet = !it.showSettingsSheet,
                        showChapterDrawer = false,
                        showCommentsDrawer = false,
                        activePageMenuIndex = null,
                        showHud = true,
                    )
                }
            }
            ComicReaderAction.ToggleChapterDrawer -> {
                _state.update {
                    it.copy(
                        showChapterDrawer = !it.showChapterDrawer,
                        showSettingsSheet = false,
                        showCommentsDrawer = false,
                        activePageMenuIndex = null,
                        showHud = true,
                    )
                }
            }
            ComicReaderAction.ToggleCommentsDrawer -> {
                val next = !_state.value.showCommentsDrawer
                _state.update {
                    it.copy(
                        showCommentsDrawer = next,
                        showChapterDrawer = false,
                        showSettingsSheet = false,
                        activePageMenuIndex = null,
                        showHud = true,
                    )
                }
                if (next && _state.value.chapterComments.isEmpty() && !_state.value.isLoadingComments) {
                    loadChapterComments()
                }
            }
            ComicReaderAction.RefreshComments -> loadChapterComments()
            is ComicReaderAction.OpenPageMenu -> {
                _state.update { it.copy(activePageMenuIndex = action.index) }
            }
            is ComicReaderAction.SavePage -> exportPage(action.index, share = false)
            is ComicReaderAction.SharePage -> exportPage(action.index, share = true)
            is ComicReaderAction.UpdateReadingMode -> updatePrefs { it.copy(readingMode = action.mode) }
            is ComicReaderAction.UpdateScaleType -> updatePrefs { it.copy(scaleType = action.scaleType) }
            is ComicReaderAction.UpdateBackground -> updatePrefs { it.copy(background = action.background) }
            is ComicReaderAction.UpdateTapZoneMode -> updatePrefs { it.copy(tapZoneMode = action.mode) }
            is ComicReaderAction.UpdateWebtoonPadding -> updatePrefs {
                it.copy(webtoonPaddingDp = action.paddingDp.coerceIn(0, 64))
            }
            is ComicReaderAction.UpdatePreloadPages -> {
                updatePrefs { it.copy(preloadPages = action.count.coerceIn(1, 8)) }
                ensureLazyPagesResolved(_state.value.currentPageIndex, chapterGeneration)
            }
            is ComicReaderAction.UpdateShowPageNumber -> updatePrefs { it.copy(showPageNumber = action.show) }
            is ComicReaderAction.UpdateDoublePageMode -> updatePrefs { it.copy(doublePageMode = action.enabled) }
            is ComicReaderAction.UpdateAutoCropBorders -> updatePrefs { it.copy(autoCropBorders = action.enabled) }
            is ComicReaderAction.UpdateVolumeKeyPaging -> updatePrefs { it.copy(volumeKeyPaging = action.enabled) }
            is ComicReaderAction.UpdateBrightnessDim -> updatePrefs {
                it.copy(brightnessDim = action.dim.coerceIn(0f, 0.85f))
            }
            is ComicReaderAction.TogglePerComicScope -> handleToggleScope(action.perComic)
            ComicReaderAction.ResetPerComicOverride -> handleResetOverride()
        }
    }

    private fun handlePageChanged(index: Int, chapterId: String? = null) {
        val s = _state.value
        val chapter = s.currentChapter ?: return
        if (s.isLoading || s.error != null || s.pages.isEmpty() || (chapterId != null && chapter.id != chapterId)) return
        val clamped = index.coerceIn(0, s.pages.lastIndex)
        ensureLazyPagesResolved(clamped, chapterGeneration)
        if (clamped == s.currentPageIndex) return
        _state.update { it.copy(currentPageIndex = clamped) }
        persistProgress(chapter.id, clamped, s.pages.size)
    }

    private fun loadChapterComments() {
        val media = loadedMedia ?: return
        val chapter = _state.value.currentChapter ?: return
        val provider = chapterCommentsProvider ?: return
        if (media.sourceId == "local") {
            viewModelScope.launch {
                val message = getString(Res.string.comic_local_comments_unsupported)
                _state.update { it.copy(commentsError = message, isLoadingComments = false) }
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoadingComments = true, commentsError = null) }
            runCatching {
                provider.loadChapterComments(
                    sourceId = media.sourceId,
                    externalMediaId = media.externalId,
                    externalChapterId = chapter.externalId,
                    mediaType = media.mediaType,
                    page = 1,
                )
            }.onSuccess { comments ->
                _state.update { it.copy(chapterComments = comments, isLoadingComments = false) }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isLoadingComments = false,
                        commentsError = err.message ?: getString(Res.string.comic_comments_failed),
                    )
                }
            }
        }
    }

    private fun exportPage(index: Int, share: Boolean) {
        val s = _state.value
        val item = s.pages.getOrNull(index) ?: return
        val resolver = pageBytesResolver
        val exporter = pageImageExporter
        _state.update { it.copy(activePageMenuIndex = null) }
        if (resolver == null || exporter == null) {
            _effects.trySend(ComicReaderEffect.ShowMessage(Res.string.comic_export_unavailable))
            return
        }
        viewModelScope.launch {
            runCatching {
                val (bytes, ext) = resolver.resolveBytes(item)
                val safeTitle = s.mediaTitle.replace(Regex("[^a-zA-Z0-9\\u4e00-\\u9fa5_-]"), "_").ifBlank { "page" }
                val fileName = "${safeTitle}_p${index + 1}.$ext"
                val mime = when (ext) {
                    "jpg", "jpeg" -> "image/jpeg"
                    "webp" -> "image/webp"
                    "gif" -> "image/gif"
                    else -> "image/png"
                }
                if (share) {
                    val shared = exporter.shareImage(bytes, fileName, mime)
                    if (shared) {
                        ComicReaderEffect.ShowMessage(Res.string.comic_export_shared)
                    } else {
                        ComicReaderEffect.ShowMessage(Res.string.comic_export_saved_file, fileName)
                    }
                } else {
                    val path = exporter.saveImage(bytes, fileName, mime)
                    ComicReaderEffect.ShowMessage(Res.string.comic_export_saved_path, path)
                }
            }.onSuccess { message ->
                _effects.trySend(message)
            }.onFailure { err ->
                _effects.trySend(ComicReaderEffect.ShowMessage(Res.string.comic_export_failed, err.message ?: err))
            }
        }
    }

    private fun ensureLazyPagesResolved(centerIndex: Int, generation: Long) {
        val s = _state.value
        if (s.pages.isEmpty()) return
        val start = (centerIndex - 1).coerceAtLeast(0)
        val end = (centerIndex + s.preferences.preloadPages).coerceAtMost(s.pages.lastIndex)
        for (idx in start..end) {
            val item = s.pages.getOrNull(idx)
            if (item is ReaderPageItem.RemoteLazy &&
                item.resolved == null &&
                !item.isResolving &&
                item.error == null
            ) {
                launchLazyResolve(idx, attempt = item.attempt, lastError = null, generation = generation)
            }
        }
    }

    private fun retryPage(index: Int) {
        val s = _state.value
        val item = s.pages.getOrNull(index) ?: return
        when (item) {
            is ReaderPageItem.Local -> Unit
            is ReaderPageItem.RemoteDirect -> {
                _state.update { current ->
                    val list = current.pages.toMutableList()
                    val existing = list.getOrNull(index) as? ReaderPageItem.RemoteDirect ?: return@update current
                    list[index] = existing.copy(retryNonce = existing.retryNonce + 1)
                    current.copy(pages = list)
                }
            }
            is ReaderPageItem.RemoteLazy -> {
                if (item.isResolving) return
                val nextAttempt = if (item.resolved != null || item.error != null) item.attempt + 1 else item.attempt
                launchLazyResolve(
                    index = index,
                    attempt = nextAttempt,
                    lastError = item.error,
                    generation = chapterGeneration,
                )
            }
        }
    }

    private fun launchLazyResolve(
        index: Int,
        attempt: Int,
        lastError: String?,
        generation: Long,
    ) {
        val media = loadedMedia ?: return
        val currentItem = _state.value.pages.getOrNull(index) as? ReaderPageItem.RemoteLazy ?: return

        _state.update { stateNow ->
            val list = stateNow.pages.toMutableList()
            val slot = list.getOrNull(index) as? ReaderPageItem.RemoteLazy ?: return@update stateNow
            list[index] = slot.copy(isResolving = true, error = null, attempt = attempt)
            stateNow.copy(pages = list)
        }

        viewModelScope.launch {
            val resolved = runCatching {
                pageLoader.resolveLazyPage(
                    media = media,
                    page = currentItem.comicPage,
                    attempt = attempt,
                    lastError = lastError,
                )
            }
            if (generation != chapterGeneration) return@launch
            _state.update { stateNow ->
                val list = stateNow.pages.toMutableList()
                val slot = list.getOrNull(index) as? ReaderPageItem.RemoteLazy ?: return@update stateNow
                list[index] = resolved.fold(
                    onSuccess = { req ->
                        slot.copy(resolved = req, isResolving = false, error = null, attempt = attempt)
                    },
                    onFailure = { err ->
                        slot.copy(
                            isResolving = false,
                            error = err.message ?: getString(Res.string.comic_parse_image_failed),
                            attempt = attempt,
                        )
                    },
                )
                stateNow.copy(pages = list)
            }
        }
    }

    private fun stepPage(delta: Int) {
        val s = _state.value
        if (s.isLoading || s.error != null || s.pages.isEmpty()) return

        val stepDelta = if (s.preferences.doublePageMode &&
            (s.preferences.readingMode == ReadingMode.LTR || s.preferences.readingMode == ReadingMode.RTL)
        ) {
            val spreads = DoublePagePlanner.planSpreads(
                pageCount = s.pages.size,
                widePageIndices = s.widePageIndices,
                isRtl = s.preferences.readingMode == ReadingMode.RTL,
            )
            val currentSpreadIdx = DoublePagePlanner.spreadIndexForPage(spreads, s.currentPageIndex)
            val targetSpread = spreads.getOrNull(currentSpreadIdx + delta)
            if (targetSpread != null) {
                handlePageChanged(targetSpread.primaryPageIndex)
                return
            }
            if (delta > 0) s.pages.size else -1
        } else {
            s.currentPageIndex + delta
        }

        when {
            stepDelta in 0..s.pages.lastIndex -> handlePageChanged(stepDelta)
            stepDelta > s.pages.lastIndex -> {
                if (s.hasNextChapter) {
                    switchChapter(+1, jumpToLastPage = false)
                } else {
                    _effects.trySend(ComicReaderEffect.ShowMessage(Res.string.comic_last_page))
                }
            }
            stepDelta < 0 -> {
                if (s.hasPrevChapter) {
                    switchChapter(-1, jumpToLastPage = true)
                } else {
                    _effects.trySend(ComicReaderEffect.ShowMessage(Res.string.comic_first_page))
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
                ComicReaderEffect.ShowMessage(if (delta > 0) Res.string.comic_no_next_chapter else Res.string.comic_first_chapter),
            )
            return
        }
        viewModelScope.launch {
            loadChapterInternal(nextIdx, target, jumpToLastPage)
            _effects.trySend(ComicReaderEffect.ShowMessage(Res.string.comic_chapter_switched, target.title))
        }
    }

    private fun persistProgress(chapterId: String, pageIndex: Int, totalPages: Int, allowAutoDelete: Boolean = true) {
        if (_state.value.isIncognito) return
        val deleteAfterSave = allowAutoDelete && autoDeleteOnRead && totalPages > 0 && pageIndex >= totalPages - 1 &&
            cleanedUpChapters.add(chapterId)
        libraryRepository.enqueueReadingProgress(
            mediaId = mediaId,
            chapterId = chapterId,
            position = pageIndex,
            extent = totalPages,
            onSaved = { if (deleteAfterSave) onChapterReadAutoCleanup?.invoke(chapterId) },
            onFailure = { _effects.trySend(ComicReaderEffect.ShowMessage(Res.string.comic_progress_save_failed)) },
        )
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
            _effects.trySend(ComicReaderEffect.ShowMessage(Res.string.comic_settings_reset))
        }
    }
}
