package com.miori.feature.novel.reader

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miori.core.database.repository.AppSettingsRepository
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.NovelPreferences
import com.miori.core.database.repository.NovelReadingMode
import com.miori.core.database.repository.NovelTheme
import com.miori.core.model.ChapterCommentsProvider
import com.miori.core.model.Comment
import com.miori.core.model.ImageRequest
import com.miori.core.model.NovelBlock
import com.miori.feature.novel.resources.Res
import com.miori.feature.novel.resources.novel_chapter_switched
import com.miori.feature.novel.resources.novel_comments_failed
import com.miori.feature.novel.resources.novel_first_chapter
import com.miori.feature.novel.resources.novel_last_chapter
import com.miori.feature.novel.resources.novel_load_chapter_failed
import com.miori.feature.novel.resources.novel_load_failed
import com.miori.feature.novel.resources.novel_local_comments_unsupported
import com.miori.feature.novel.resources.novel_missing_media
import com.miori.feature.novel.resources.novel_missing_media_id
import com.miori.feature.novel.resources.novel_missing_readable_chapter
import com.miori.feature.novel.resources.novel_progress_save_failed
import com.miori.feature.novel.resources.novel_settings_reset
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
data class NovelReaderState(
    val mediaId: String = "",
    val mediaTitle: String = "",
    val isRemoteMedia: Boolean = false,
    val chapters: List<ChapterRecord> = emptyList(),
    val currentChapterIndex: Int = -1,
    val blocks: List<NovelBlock> = emptyList(),
    val notes: String? = null,
    val totalChars: Int = 1,
    val currentCharOffset: Int = 0,
    val seekRevision: Int = 0,
    val isLoading: Boolean = true,
    val error: String? = null,
    val preferences: NovelPreferences = NovelPreferences(),
    val isPerBookOverride: Boolean = false,
    val isIncognito: Boolean = false,
    val showHud: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showChapterDrawer: Boolean = false,
    val showCommentsDrawer: Boolean = false,
    val chapterComments: List<Comment> = emptyList(),
    val isLoadingComments: Boolean = false,
    val commentsError: String? = null,
    val activeLightboxImage: ImageRequest? = null,
) {
    val currentChapter: ChapterRecord? get() = chapters.getOrNull(currentChapterIndex)
    val hasPrevChapter: Boolean get() = currentChapterIndex > 0
    val hasNextChapter: Boolean get() = currentChapterIndex in 0 until chapters.lastIndex
    val progressRatio: Float
        get() = if (totalChars <= 1) 1f else (currentCharOffset.toFloat() / (totalChars - 1)).coerceIn(0f, 1f)
}

sealed interface NovelReaderAction {
    data class UpdateCharOffset(val charOffset: Int, val chapterId: String? = null) : NovelReaderAction
    data class SeekToCharOffset(val charOffset: Int) : NovelReaderAction
    data object ReloadChapter : NovelReaderAction
    data object NextChapter : NovelReaderAction
    data object PrevChapter : NovelReaderAction
    data class SelectChapter(val chapterId: String) : NovelReaderAction
    data object ToggleHud : NovelReaderAction
    data object HideHud : NovelReaderAction
    data object ToggleSettingsSheet : NovelReaderAction
    data object ToggleChapterDrawer : NovelReaderAction
    data object ToggleCommentsDrawer : NovelReaderAction
    data object RefreshComments : NovelReaderAction
    data class OpenImageLightbox(val image: ImageRequest?) : NovelReaderAction
    data class UpdateReadingMode(val mode: NovelReadingMode) : NovelReaderAction
    data class UpdateFontSize(val sizeSp: Int) : NovelReaderAction
    data class UpdateLineHeight(val mult: Float) : NovelReaderAction
    data class UpdateParagraphSpacing(val spacingDp: Int) : NovelReaderAction
    data class UpdateHorizontalPadding(val paddingDp: Int) : NovelReaderAction
    data class UpdateFirstLineIndent(val indent: Boolean) : NovelReaderAction
    data class UpdateTheme(val theme: NovelTheme) : NovelReaderAction
    data class TogglePerBookScope(val perBook: Boolean) : NovelReaderAction
    data object ResetPerBookOverride : NovelReaderAction
}

sealed interface NovelReaderEffect {
    class ShowMessage(val resource: StringResource, vararg val arguments: Any) : NovelReaderEffect
}

class NovelReaderViewModel(
    private val mediaId: String,
    initialChapterId: String,
    private val libraryRepository: LibraryRepository,
    private val chapterLoader: NovelChapterLoader,
    private val appSettingsRepository: AppSettingsRepository? = null,
    private val chapterCommentsProvider: ChapterCommentsProvider? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(NovelReaderState(mediaId = mediaId, isLoading = true))
    val state: StateFlow<NovelReaderState> = _state.asStateFlow()

    private val _effects = Channel<NovelReaderEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private var loadedMedia: LibraryMediaRecord? = null
    private var generation: Long = 0L

    init {
        appSettingsRepository?.let { repo ->
            viewModelScope.launch {
                repo.observeSettings().collectLatest { settings ->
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
                    ?: error(getString(Res.string.novel_missing_media_id, mediaId))
                loadedMedia = media
                val chapters = libraryRepository.getChapters(mediaId)
                val targetIndex = chapters.indexOfFirst { it.id == initialChapterId }.takeIf { it >= 0 } ?: 0
                val (prefs, isOverride) = libraryRepository.getNovelPreferences(mediaId)
                val incognito = appSettingsRepository?.getSettings()?.incognitoMode ?: false

                _state.update {
                    it.copy(
                        mediaTitle = media.title,
                        isRemoteMedia = media.sourceId != "local",
                        chapters = chapters,
                        currentChapterIndex = targetIndex,
                        preferences = prefs,
                        isPerBookOverride = isOverride,
                        isIncognito = incognito,
                    )
                }

                val chapter = chapters.getOrNull(targetIndex) ?: error(getString(Res.string.novel_missing_readable_chapter))
                loadChapterInternal(targetIndex, chapter)
            }.onFailure { err ->
                _state.update { it.copy(isLoading = false, error = err.message ?: getString(Res.string.novel_load_failed)) }
            }
        }
    }

    private suspend fun loadChapterInternal(chapterIndex: Int, chapter: ChapterRecord) {
        val gen = ++generation
        val media = loadedMedia ?: libraryRepository.getMedia(mediaId)?.also { loadedMedia = it }
            ?: error(getString(Res.string.novel_missing_media))

        _state.update {
            it.copy(
                currentChapterIndex = chapterIndex,
                isLoading = true,
                error = null,
                showChapterDrawer = false,
                showCommentsDrawer = false,
                activeLightboxImage = null,
                chapterComments = emptyList(),
                commentsError = null,
            )
        }

        val loaded = runCatching { chapterLoader.loadChapter(media, chapter) }
            .getOrElse { err ->
                if (gen == generation) {
                    _state.update {
                        it.copy(
                            blocks = emptyList(),
                            isLoading = false,
                            error = err.message ?: getString(Res.string.novel_load_chapter_failed),
                        )
                    }
                }
                return
            }

        if (gen != generation) return

        val blocks = loaded.blocks.orEmpty()
        val totalChars = blocks.sumOf { it.readingLength }.coerceAtLeast(1)
        val savedChapter = libraryRepository.getChapterForReading(chapter.id) ?: chapter
        if (gen != generation) return
        val initialOffset = savedChapter.lastPageRead.coerceIn(0, totalChars - 1)

        _state.update {
            it.copy(
                blocks = blocks,
                notes = loaded.notes,
                totalChars = totalChars,
                currentCharOffset = initialOffset,
                chapters = it.chapters.map { record -> if (record.id == savedChapter.id) savedChapter else record },
                isLoading = false,
                error = null,
            )
        }
        persistProgress(chapter.id, initialOffset, totalChars)
    }

    fun onAction(action: NovelReaderAction) {
        when (action) {
            is NovelReaderAction.UpdateCharOffset -> updatePosition(action.charOffset, action.chapterId)
            is NovelReaderAction.SeekToCharOffset -> updatePosition(action.charOffset, seek = true)
            NovelReaderAction.ReloadChapter -> {
                val s = _state.value
                val ch = s.currentChapter ?: return
                viewModelScope.launch { loadChapterInternal(s.currentChapterIndex, ch) }
            }
            NovelReaderAction.NextChapter -> switchChapter(+1)
            NovelReaderAction.PrevChapter -> switchChapter(-1)
            is NovelReaderAction.SelectChapter -> {
                val idx = _state.value.chapters.indexOfFirst { it.id == action.chapterId }
                if (idx >= 0) {
                    viewModelScope.launch { loadChapterInternal(idx, _state.value.chapters[idx]) }
                }
            }
            NovelReaderAction.ToggleHud -> {
                _state.update {
                    val next = !it.showHud
                    it.copy(
                        showHud = next,
                        showSettingsSheet = if (!next) false else it.showSettingsSheet,
                        showChapterDrawer = if (!next) false else it.showChapterDrawer,
                        showCommentsDrawer = if (!next) false else it.showCommentsDrawer,
                    )
                }
            }
            NovelReaderAction.HideHud -> {
                _state.update {
                    it.copy(
                        showHud = false,
                        showSettingsSheet = false,
                        showChapterDrawer = false,
                        showCommentsDrawer = false,
                    )
                }
            }
            NovelReaderAction.ToggleSettingsSheet -> {
                _state.update {
                    it.copy(
                        showSettingsSheet = !it.showSettingsSheet,
                        showChapterDrawer = false,
                        showCommentsDrawer = false,
                        showHud = true,
                    )
                }
            }
            NovelReaderAction.ToggleChapterDrawer -> {
                _state.update {
                    it.copy(
                        showChapterDrawer = !it.showChapterDrawer,
                        showSettingsSheet = false,
                        showCommentsDrawer = false,
                        showHud = true,
                    )
                }
            }
            NovelReaderAction.ToggleCommentsDrawer -> {
                val next = !_state.value.showCommentsDrawer
                _state.update {
                    it.copy(
                        showCommentsDrawer = next,
                        showChapterDrawer = false,
                        showSettingsSheet = false,
                        showHud = true,
                    )
                }
                if (next && _state.value.chapterComments.isEmpty() && !_state.value.isLoadingComments) {
                    loadChapterComments()
                }
            }
            NovelReaderAction.RefreshComments -> loadChapterComments()
            is NovelReaderAction.OpenImageLightbox -> {
                _state.update { it.copy(activeLightboxImage = action.image) }
            }
            is NovelReaderAction.UpdateReadingMode -> updatePrefs { it.copy(readingMode = action.mode) }
            is NovelReaderAction.UpdateFontSize -> updatePrefs { it.copy(fontSizeSp = action.sizeSp.coerceIn(12, 34)) }
            is NovelReaderAction.UpdateLineHeight -> updatePrefs {
                it.copy(lineHeightMultiplier = action.mult.coerceIn(1.2f, 2.4f))
            }
            is NovelReaderAction.UpdateParagraphSpacing -> updatePrefs {
                it.copy(paragraphSpacingDp = action.spacingDp.coerceIn(4, 36))
            }
            is NovelReaderAction.UpdateHorizontalPadding -> updatePrefs {
                it.copy(paddingHorizontalDp = action.paddingDp.coerceIn(10, 48))
            }
            is NovelReaderAction.UpdateFirstLineIndent -> updatePrefs { it.copy(firstLineIndent = action.indent) }
            is NovelReaderAction.UpdateTheme -> updatePrefs { it.copy(theme = action.theme) }
            is NovelReaderAction.TogglePerBookScope -> handleToggleScope(action.perBook)
            NovelReaderAction.ResetPerBookOverride -> handleResetOverride()
        }
    }

    private fun updatePosition(offset: Int, chapterId: String? = null, seek: Boolean = false) {
        val s = _state.value
        val chapter = s.currentChapter ?: return
        if (s.isLoading || s.error != null || (chapterId != null && chapter.id != chapterId)) return
        val clamped = offset.coerceIn(0, s.totalChars - 1)
        if (!seek && clamped == s.currentCharOffset) return
        _state.update {
            it.copy(currentCharOffset = clamped, seekRevision = if (seek) it.seekRevision + 1 else it.seekRevision)
        }
        if (clamped != s.currentCharOffset) persistProgress(chapter.id, clamped, s.totalChars)
    }

    private fun switchChapter(delta: Int) {
        val s = _state.value
        val nextIdx = s.currentChapterIndex + delta
        val target = s.chapters.getOrNull(nextIdx)
        if (target == null) {
            _effects.trySend(
                NovelReaderEffect.ShowMessage(if (delta > 0) Res.string.novel_last_chapter else Res.string.novel_first_chapter),
            )
            return
        }
        viewModelScope.launch {
            loadChapterInternal(nextIdx, target)
            _effects.trySend(NovelReaderEffect.ShowMessage(Res.string.novel_chapter_switched, target.title))
        }
    }

    private fun persistProgress(chapterId: String, charOffset: Int, totalChars: Int) {
        if (_state.value.isIncognito) return
        libraryRepository.enqueueReadingProgress(
            mediaId = mediaId,
            chapterId = chapterId,
            position = charOffset,
            extent = totalChars,
            onFailure = { _effects.trySend(NovelReaderEffect.ShowMessage(Res.string.novel_progress_save_failed)) },
        )
    }

    private fun loadChapterComments() {
        val media = loadedMedia ?: return
        val chapter = _state.value.currentChapter ?: return
        val provider = chapterCommentsProvider ?: return
        if (media.sourceId == "local") {
            viewModelScope.launch {
                val message = getString(Res.string.novel_local_comments_unsupported)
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
            }.onSuccess { list ->
                _state.update { it.copy(chapterComments = list, isLoadingComments = false) }
            }.onFailure { err ->
                _state.update {
                    it.copy(isLoadingComments = false, commentsError = err.message ?: getString(Res.string.novel_comments_failed))
                }
            }
        }
    }

    private fun updatePrefs(transform: (NovelPreferences) -> NovelPreferences) {
        val s = _state.value
        val updated = transform(s.preferences)
        _state.update { it.copy(preferences = updated) }
        val scopeId = if (s.isPerBookOverride) mediaId else NovelPreferences.GLOBAL_SCOPE_ID
        viewModelScope.launch {
            libraryRepository.saveNovelPreferences(scopeId, updated)
        }
    }

    private fun handleToggleScope(perBook: Boolean) {
        val s = _state.value
        viewModelScope.launch {
            if (perBook) {
                libraryRepository.saveNovelPreferences(mediaId, s.preferences)
                _state.update { it.copy(isPerBookOverride = true) }
            } else {
                libraryRepository.clearPerBookNovelPreferences(mediaId)
                val (globalPrefs, _) = libraryRepository.getNovelPreferences(null)
                _state.update { it.copy(isPerBookOverride = false, preferences = globalPrefs) }
            }
        }
    }

    private fun handleResetOverride() {
        viewModelScope.launch {
            libraryRepository.clearPerBookNovelPreferences(mediaId)
            val (globalPrefs, _) = libraryRepository.getNovelPreferences(null)
            _state.update { it.copy(isPerBookOverride = false, preferences = globalPrefs) }
            _effects.trySend(NovelReaderEffect.ShowMessage(Res.string.novel_settings_reset))
        }
    }
}
