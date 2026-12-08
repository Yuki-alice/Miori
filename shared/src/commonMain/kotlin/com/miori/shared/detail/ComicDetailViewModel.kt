package com.miori.shared.detail

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miori.core.database.repository.CategoryRecord
import com.miori.core.database.repository.ChapterDownloadRecord
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.MediaReadingRecordSummary
import com.miori.core.database.repository.ReadingStatsRepository
import com.miori.core.model.Comment
import com.miori.core.model.MediaItem
import com.miori.core.model.MediaType
import com.miori.core.model.PageRequest
import com.miori.core.model.PluginCapability
import com.miori.core.model.PluginException
import com.miori.core.model.PostCommentRequest
import com.miori.core.model.SourceFailure
import com.miori.core.model.TagSearchRoute
import com.miori.core.model.toSourceFailure
import com.miori.core.ui.components.resolveMessage
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager
import com.miori.shared.download.ChapterCbzExporter
import com.miori.shared.download.ChapterDownloadManager
import com.miori.shared.resources.Res
import com.miori.shared.resources.detail_added_library
import com.miori.shared.resources.detail_added_library_category
import com.miori.shared.resources.detail_all_download_queued
import com.miori.shared.resources.detail_chapter_cache_removed
import com.miori.shared.resources.detail_comment_action_failed
import com.miori.shared.resources.detail_comment_post_failed
import com.miori.shared.resources.detail_comment_posted
import com.miori.shared.resources.detail_comments_load_failed
import com.miori.shared.resources.detail_download_all_cached
import com.miori.shared.resources.detail_download_no_next_unread
import com.miori.shared.resources.detail_download_no_unread
import com.miori.shared.resources.detail_download_queued
import com.miori.shared.resources.detail_export_failed
import com.miori.shared.resources.detail_export_requires_cache
import com.miori.shared.resources.detail_exported_cbz
import com.miori.shared.resources.detail_marked_previous_read
import com.miori.shared.resources.detail_marked_read
import com.miori.shared.resources.detail_marked_unread
import com.miori.shared.resources.detail_next_unread_download_queued
import com.miori.shared.resources.detail_removed_library
import com.miori.shared.resources.detail_selected_download_queued
import com.miori.shared.resources.detail_unread_download_queued
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import okio.Path.Companion.toPath
import org.jetbrains.compose.resources.StringResource

enum class DetailSectionTab {
    INTRO,
    CHAPTERS,
    COMMENTS,
}

// Preserve the source grouping key independently of its display label.
internal const val DEFAULT_CHAPTER_GROUP = "正篇"

enum class ChapterViewMode {
    GRID,
    LIST,
}

@Immutable
data class ComicDetailUiState(
    val media: LibraryMediaRecord? = null,
    val allChapters: List<ChapterRecord> = emptyList(),
    val groups: List<String> = emptyList(),
    val selectedGroup: String? = null,
    val visibleChapters: List<ChapterRecord> = emptyList(),
    val sortDescending: Boolean = false,
    val chapterViewMode: ChapterViewMode = ChapterViewMode.LIST,
    val resumeChapter: ChapterRecord? = null,
    val categories: List<CategoryRecord> = emptyList(),
    val assignedCategoryIds: Set<String> = emptySet(),
    val showCategoryDialog: Boolean = false,
    val showReadingRecordDialog: Boolean = false,
    val readingRecord: MediaReadingRecordSummary = MediaReadingRecordSummary(),
    val downloadsByChapterId: Map<String, ChapterDownloadRecord> = emptyMap(),
    val selectedChapterIds: Set<String> = emptySet(),
    val isSelectingChapters: Boolean = false,
    val selectedSection: DetailSectionTab = DetailSectionTab.INTRO,
    val recommendations: List<MediaItem> = emptyList(),
    val comments: List<Comment> = emptyList(),
    val commentsPage: Int = 1,
    val commentsCursor: String? = null,
    val commentsHasNext: Boolean = false,
    val isLoadingComments: Boolean = false,
    val isPostingComment: Boolean = false,
    val commentDraft: String = "",
    val supportsComments: Boolean = false,
    val canPostComment: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val failure: SourceFailure? = null,
) {
    val isMultiSelectActive: Boolean get() = isSelectingChapters || selectedChapterIds.isNotEmpty()
}

sealed interface ComicDetailAction {
    data class SelectGroup(val group: String) : ComicDetailAction
    data object ToggleSortOrder : ComicDetailAction
    data object ToggleChapterViewMode : ComicDetailAction
    data class ToggleChapterRead(val chapter: ChapterRecord) : ComicDetailAction
    data object StartChapterSelection : ComicDetailAction
    data class ToggleChapterSelection(val chapterId: String) : ComicDetailAction
    data object SelectAllVisibleChapters : ComicDetailAction
    data object ClearChapterSelection : ComicDetailAction
    data class MarkSelectedChaptersRead(val isRead: Boolean) : ComicDetailAction
    data object MarkPreviousChaptersRead : ComicDetailAction
    data object DownloadSelectedChapters : ComicDetailAction
    data class ExportChapterCbz(val chapter: ChapterRecord) : ComicDetailAction
    data class SelectSection(val section: DetailSectionTab) : ComicDetailAction
    data object RefreshRemoteDetail : ComicDetailAction
    data object ToggleInLibrary : ComicDetailAction
    data class SetCategoryDialogVisible(val visible: Boolean) : ComicDetailAction
    data class SetReadingRecordDialogVisible(val visible: Boolean) : ComicDetailAction
    data class ToggleCategoryAssignment(val categoryId: String) : ComicDetailAction
    data class CreateAndAssignCategory(val name: String) : ComicDetailAction
    data class DownloadChapter(val chapterId: String) : ComicDetailAction
    data object DownloadAllUnread : ComicDetailAction
    data class DownloadNextUnread(val count: Int = 5) : ComicDetailAction
    data object DownloadAllChapters : ComicDetailAction
    data class CancelChapterDownload(val chapterId: String) : ComicDetailAction
    data class DeleteChapterDownload(val chapterId: String) : ComicDetailAction
    data class ClickTag(val namespace: String, val tag: String) : ComicDetailAction
    data object LoadComments : ComicDetailAction
    data object LoadMoreComments : ComicDetailAction
    data class CommentDraftChanged(val text: String) : ComicDetailAction
    data object SubmitComment : ComicDetailAction
    data class ToggleLikeComment(val comment: Comment) : ComicDetailAction
}

sealed interface ComicDetailEffect {
    data class OpenTagSearch(
        val sourceId: String,
        val query: String,
        val filters: Map<String, JsonElement>,
    ) : ComicDetailEffect

    class ShowMessage(val resource: StringResource, vararg val arguments: Any) : ComicDetailEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
class ComicDetailViewModel(
    initialMediaId: String?,
    private val initialSourceId: String?,
    private val initialExternalId: String?,
    private val initialMediaType: MediaType,
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    private val downloadManager: ChapterDownloadManager,
    private val pluginManager: PluginManager,
    private val recoveryUseCase: ExecutePluginWithRecoveryUseCase,
    private val cbzExporter: ChapterCbzExporter? = null,
    private val readingStatsRepository: ReadingStatsRepository? = null,
) : ViewModel() {

    private val resolvedMediaId = MutableStateFlow(initialMediaId)
    private val control = MutableStateFlow(DetailControlState())

    private val _effects = Channel<ComicDetailEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val mediaFlow = resolvedMediaId.flatMapLatest { id ->
        if (id == null) flowOf(null) else libraryRepository.observeMedia(id)
    }

    private val chaptersFlow = resolvedMediaId.flatMapLatest { id ->
        if (id == null) {
            flowOf(emptyList<ChapterRecord>() to null)
        } else {
            combine(libraryRepository.observeChapters(id), libraryRepository.observeLastReadChapterId(id)) {
                chapters, lastReadId -> chapters to lastReadId
            }
        }
    }

    private val categoryIdsFlow = resolvedMediaId.flatMapLatest { id ->
        if (id == null) flowOf(emptySet()) else libraryRepository.observeCategoryIdsForMedia(id)
    }

    private val downloadsFlow = resolvedMediaId.flatMapLatest { id ->
        if (id == null) {
            flowOf(emptyMap())
        } else {
            downloadRepository.observeDownloadsByMedia(id).map { list ->
                list.associateBy { it.chapterId }
            }
        }
    }

    private val readingRecordFlow = resolvedMediaId.flatMapLatest { id ->
        if (id == null || readingStatsRepository == null) {
            flowOf(MediaReadingRecordSummary())
        } else {
            readingStatsRepository.observeMediaReadingRecord(id)
        }
    }

    private val dbSnapshotFlow = combine(
        mediaFlow,
        chaptersFlow,
        libraryRepository.observeCategories(),
        categoryIdsFlow,
        downloadsFlow,
    ) { media, (chapters, lastReadChapterId), categories, assignedCats, downloads ->
        DbDetailSnapshot(
            media = media,
            chapters = chapters,
            lastReadChapterId = lastReadChapterId,
            categories = categories,
            assignedCategoryIds = assignedCats,
            downloadsByChapterId = downloads,
        )
    }

    val state: StateFlow<ComicDetailUiState> = combine(
        dbSnapshotFlow,
        readingRecordFlow,
        control,
    ) { dbSnap, readingRecord, ctrl ->
        val chapters = dbSnap.chapters
        val groups = chapters.map { it.groupName ?: DEFAULT_CHAPTER_GROUP }.distinct()
        val activeGroup = ctrl.selectedGroup?.takeIf { it in groups } ?: groups.firstOrNull()
        val groupFiltered = if (groups.size <= 1 || activeGroup == null) {
            chapters
        } else {
            chapters.filter { (it.groupName ?: DEFAULT_CHAPTER_GROUP) == activeGroup }
        }
        val displayed = if (ctrl.sortDescending) groupFiltered.reversed() else groupFiltered
        val resumeTarget = chapters.firstOrNull { it.id == dbSnap.lastReadChapterId }
            ?: chapters.firstOrNull { !it.isRead }
            ?: chapters.firstOrNull()
        val chapterIdSet = chapters.map { it.id }.toSet()
        val effectiveViewMode = ctrl.chapterViewModeOverride
            ?: if (dbSnap.media?.mediaType == MediaType.COMIC) ChapterViewMode.GRID else ChapterViewMode.LIST

        ComicDetailUiState(
            media = dbSnap.media,
            allChapters = chapters,
            groups = groups,
            selectedGroup = activeGroup,
            visibleChapters = displayed,
            sortDescending = ctrl.sortDescending,
            chapterViewMode = effectiveViewMode,
            resumeChapter = resumeTarget,
            categories = dbSnap.categories,
            assignedCategoryIds = dbSnap.assignedCategoryIds,
            showCategoryDialog = ctrl.showCategoryDialog,
            showReadingRecordDialog = ctrl.showReadingRecordDialog,
            readingRecord = readingRecord,
            downloadsByChapterId = dbSnap.downloadsByChapterId,
            selectedChapterIds = ctrl.selectedChapterIds.intersect(chapterIdSet),
            isSelectingChapters = ctrl.isSelectingChapters,
            selectedSection = ctrl.selectedSection,
            recommendations = ctrl.recommendations,
            comments = ctrl.comments,
            commentsPage = ctrl.commentsPage,
            commentsCursor = ctrl.commentsCursor,
            commentsHasNext = ctrl.commentsHasNext,
            isLoadingComments = ctrl.isLoadingComments,
            isPostingComment = ctrl.isPostingComment,
            commentDraft = ctrl.commentDraft,
            supportsComments = ctrl.supportsComments,
            canPostComment = ctrl.canPostComment,
            isRefreshing = ctrl.isRefreshing,
            error = ctrl.error,
            failure = ctrl.failure,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ComicDetailUiState(isRefreshing = initialMediaId == null),
    )

    init {
        bootstrapTarget(initialMediaId, initialSourceId, initialExternalId, initialMediaType)
    }

    private fun bootstrapTarget(
        mediaId: String?,
        sourceId: String?,
        externalId: String?,
        mediaType: MediaType,
    ) {
        viewModelScope.launch {
            if (mediaId != null) {
                val existing = libraryRepository.getMedia(mediaId)
                if (existing != null && existing.sourceId != "local") {
                    probeCapabilities(existing.sourceId)
                    if (existing.totalChapters == 0L) {
                        fetchRemoteDetail(existing.sourceId, existing.externalId, existing.mediaType)
                    }
                }
            } else if (!sourceId.isNullOrBlank() && !externalId.isNullOrBlank()) {
                val cached = libraryRepository.getMediaByExternalKey(sourceId, externalId)
                if (cached != null) {
                    resolvedMediaId.value = cached.id
                }
                probeCapabilities(sourceId)
                fetchRemoteDetail(sourceId, externalId, mediaType)
            }
        }
    }

    private suspend fun probeCapabilities(sourceId: String) {
        runCatching {
            val session = pluginManager.getSession(sourceId)
            val supportsComments = PluginCapability.COMMENTS in session.manifest.capabilities ||
                session.hasMethod("getComments")
            val canPost = supportsComments && session.hasMethod("postComment")
            supportsComments to canPost
        }.onSuccess { (comments, post) ->
            control.update { it.copy(supportsComments = comments, canPostComment = post) }
        }
    }

    fun onAction(action: ComicDetailAction) {
        when (action) {
            is ComicDetailAction.SelectGroup -> {
                control.update { it.clearChapterSelection().copy(selectedGroup = action.group) }
            }
            ComicDetailAction.ToggleSortOrder -> {
                control.update { it.copy(sortDescending = !it.sortDescending) }
            }
            ComicDetailAction.ToggleChapterViewMode -> {
                val currentMode = state.value.chapterViewMode
                val nextMode = if (currentMode == ChapterViewMode.GRID) ChapterViewMode.LIST else ChapterViewMode.GRID
                control.update { it.copy(chapterViewModeOverride = nextMode) }
            }
            is ComicDetailAction.ToggleChapterRead -> {
                viewModelScope.launch {
                    libraryRepository.setChapterRead(action.chapter.id, !action.chapter.isRead)
                }
            }
            ComicDetailAction.StartChapterSelection -> {
                control.update { it.copy(isSelectingChapters = true, selectedSection = DetailSectionTab.CHAPTERS) }
            }
            is ComicDetailAction.ToggleChapterSelection -> {
                control.update { current ->
                    val next = current.selectedChapterIds.toMutableSet().apply {
                        if (!add(action.chapterId)) remove(action.chapterId)
                    }
                    current.copy(selectedChapterIds = next)
                }
            }
            ComicDetailAction.SelectAllVisibleChapters -> {
                val visibleIds = state.value.visibleChapters.map { it.id }.toSet()
                control.update { it.copy(selectedChapterIds = visibleIds) }
            }
            ComicDetailAction.ClearChapterSelection -> {
                control.update { it.clearChapterSelection() }
            }
            is ComicDetailAction.MarkSelectedChaptersRead -> {
                val ids = state.value.selectedChapterIds.toList()
                if (ids.isEmpty()) return
                control.update { it.clearChapterSelection() }
                viewModelScope.launch {
                    libraryRepository.setChaptersRead(ids, action.isRead)
                    _effects.trySend(
                        ComicDetailEffect.ShowMessage(
                            if (action.isRead) Res.string.detail_marked_read else Res.string.detail_marked_unread,
                            ids.size,
                        ),
                    )
                }
            }
            ComicDetailAction.MarkPreviousChaptersRead -> {
                val s = state.value
                val firstSelectedId = s.selectedChapterIds.firstOrNull() ?: return
                val ordered = s.allChapters
                val targetSortIndex = ordered.firstOrNull { it.id == firstSelectedId }?.sortIndex ?: return
                val previousIds = ordered.filter { it.sortIndex <= targetSortIndex }.map { it.id }
                control.update { it.clearChapterSelection() }
                viewModelScope.launch {
                    libraryRepository.setChaptersRead(previousIds, true)
                    _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_marked_previous_read, previousIds.size))
                }
            }
            ComicDetailAction.DownloadSelectedChapters -> {
                val m = state.value.media ?: return
                val ids = state.value.selectedChapterIds.toList()
                control.update { it.clearChapterSelection() }
                if (ids.isEmpty()) return
                viewModelScope.launch {
                    downloadManager.enqueueChapters(m.id, ids)
                    _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_selected_download_queued, ids.size))
                }
            }
            is ComicDetailAction.ExportChapterCbz -> exportChapterCbz(action.chapter)
            is ComicDetailAction.SelectSection -> {
                control.update {
                    if (it.selectedSection == action.section) it else it.clearChapterSelection().copy(selectedSection = action.section)
                }
                if (action.section == DetailSectionTab.COMMENTS &&
                    control.value.comments.isEmpty() &&
                    !control.value.isLoadingComments
                ) {
                    loadComments(reset = true)
                }
            }
            ComicDetailAction.RefreshRemoteDetail -> {
                val m = state.value.media
                val src = m?.sourceId ?: initialSourceId
                val ext = m?.externalId ?: initialExternalId
                val type = m?.mediaType ?: initialMediaType
                if (!src.isNullOrBlank() && src != "local" && !ext.isNullOrBlank()) {
                    viewModelScope.launch { fetchRemoteDetail(src, ext, type) }
                }
            }
            ComicDetailAction.ToggleInLibrary -> {
                val m = state.value.media ?: return
                viewModelScope.launch {
                    val next = !m.inLibrary
                    libraryRepository.setInLibrary(m.id, next)
                    _effects.trySend(
                        ComicDetailEffect.ShowMessage(if (next) Res.string.detail_added_library else Res.string.detail_removed_library),
                    )
                }
            }
            is ComicDetailAction.SetCategoryDialogVisible -> {
                control.update { it.copy(showCategoryDialog = action.visible) }
            }
            is ComicDetailAction.SetReadingRecordDialogVisible -> {
                control.update { it.copy(showReadingRecordDialog = action.visible) }
            }
            is ComicDetailAction.ToggleCategoryAssignment -> {
                val m = state.value.media ?: return
                val adding = action.categoryId !in state.value.assignedCategoryIds
                val nextSet = state.value.assignedCategoryIds.toMutableSet().apply {
                    if (!add(action.categoryId)) remove(action.categoryId)
                }
                viewModelScope.launch {
                    libraryRepository.setMediaCategories(m.id, nextSet)
                    if (adding && !m.inLibrary) {
                        libraryRepository.setInLibrary(m.id, true)
                        _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_added_library_category))
                    }
                }
            }
            is ComicDetailAction.CreateAndAssignCategory -> {
                val m = state.value.media ?: return
                viewModelScope.launch {
                    val created = libraryRepository.createCategory(action.name)
                    if (created != null) {
                        val nextSet = state.value.assignedCategoryIds + created.id
                        libraryRepository.setMediaCategories(m.id, nextSet)
                        if (!m.inLibrary) {
                            libraryRepository.setInLibrary(m.id, true)
                            _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_added_library_category))
                        }
                    }
                }
            }
            is ComicDetailAction.DownloadChapter -> {
                val m = state.value.media ?: return
                viewModelScope.launch {
                    downloadManager.enqueueChapter(m.id, action.chapterId)
                    _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_download_queued))
                }
            }
            ComicDetailAction.DownloadAllUnread -> {
                val m = state.value.media ?: return
                if (m.sourceId == "local") return
                val unreadIds = state.value.allChapters.filter { !it.isRead }.map { it.id }
                if (unreadIds.isEmpty()) {
                    _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_download_no_unread))
                    return
                }
                viewModelScope.launch {
                    downloadManager.enqueueChapters(m.id, unreadIds)
                    _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_unread_download_queued, unreadIds.size))
                }
            }
            is ComicDetailAction.DownloadNextUnread -> {
                val m = state.value.media ?: return
                if (m.sourceId == "local") return
                val downloads = state.value.downloadsByChapterId
                val nextIds = state.value.allChapters
                    .sortedBy { it.sortIndex }
                    .filter { !it.isRead && downloads[it.id]?.status != DownloadStatus.COMPLETED }
                    .take(action.count.coerceAtLeast(1))
                    .map { it.id }
                if (nextIds.isEmpty()) {
                    _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_download_no_next_unread))
                    return
                }
                viewModelScope.launch {
                    downloadManager.enqueueChapters(m.id, nextIds)
                    _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_next_unread_download_queued, nextIds.size))
                }
            }
            ComicDetailAction.DownloadAllChapters -> {
                val m = state.value.media ?: return
                if (m.sourceId == "local") return
                val downloads = state.value.downloadsByChapterId
                val pendingIds = state.value.allChapters
                    .sortedBy { it.sortIndex }
                    .filter { downloads[it.id]?.status != DownloadStatus.COMPLETED }
                    .map { it.id }
                if (pendingIds.isEmpty()) {
                    _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_download_all_cached))
                    return
                }
                viewModelScope.launch {
                    downloadManager.enqueueChapters(m.id, pendingIds)
                    _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_all_download_queued, pendingIds.size))
                }
            }
            is ComicDetailAction.CancelChapterDownload -> {
                viewModelScope.launch { downloadManager.cancelDownload(action.chapterId) }
            }
            is ComicDetailAction.DeleteChapterDownload -> {
                viewModelScope.launch {
                    downloadManager.deleteDownloadedChapter(action.chapterId)
                    _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_chapter_cache_removed))
                }
            }
            is ComicDetailAction.ClickTag -> {
                val m = state.value.media ?: return
                if (m.sourceId == "local") return
                viewModelScope.launch {
                    val route = runCatching {
                        pluginManager.getSession(m.sourceId).resolveTagSearch(action.namespace, action.tag)
                    }.getOrNull() ?: TagSearchRoute(query = action.tag)
                    _effects.trySend(
                        ComicDetailEffect.OpenTagSearch(
                            sourceId = m.sourceId,
                            query = route.query,
                            filters = route.filters,
                        ),
                    )
                }
            }
            ComicDetailAction.LoadComments -> loadComments(reset = true)
            ComicDetailAction.LoadMoreComments -> {
                if (!control.value.isLoadingComments && control.value.commentsHasNext) {
                    loadComments(reset = false)
                }
            }
            is ComicDetailAction.CommentDraftChanged -> {
                control.update { it.copy(commentDraft = action.text) }
            }
            ComicDetailAction.SubmitComment -> submitComment()
            is ComicDetailAction.ToggleLikeComment -> toggleLikeComment(action.comment)
        }
    }

    private fun exportChapterCbz(chapter: ChapterRecord) {
        val exporter = cbzExporter ?: return
        val media = state.value.media ?: return
        val dl = state.value.downloadsByChapterId[chapter.id]
        val localDir = dl?.localDir?.takeIf { dl.status == DownloadStatus.COMPLETED }
        if (localDir.isNullOrBlank()) {
            _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_export_requires_cache))
            return
        }
        viewModelScope.launch {
            runCatching {
                exporter.exportChapterDirToCbz(
                    chapterDir = localDir.toPath(),
                    suggestedFileName = "${media.title}_${chapter.title}",
                )
            }.onSuccess { outPath ->
                _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_exported_cbz, outPath))
            }.onFailure { err ->
                _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_export_failed, err.message ?: err))
            }
        }
    }

    private suspend fun fetchRemoteDetail(sourceId: String, externalId: String, mediaType: MediaType) {
        control.update { it.copy(isRefreshing = true, error = null, failure = null) }
        runCatching {
            val detail = recoveryUseCase {
                pluginManager.getSession(sourceId).getDetail(externalId, mediaType)
            }
            val synced = libraryRepository.syncRemoteMediaDetail(sourceId, detail)
            synced.media to detail.recommendations
        }.onSuccess { (saved, recs) ->
            resolvedMediaId.value = saved.id
            control.update {
                it.copy(
                    isRefreshing = false,
                    recommendations = recs,
                    error = null,
                    failure = null,
                )
            }
        }.onFailure { err ->
            if (err is CancellationException) throw err
            val failure = err.toSourceFailure()
            control.update {
                it.copy(isRefreshing = false, error = failure.resolveMessage((err as? PluginException)?.retryAfterMs), failure = failure)
            }
        }
    }

    private fun loadComments(reset: Boolean) {
        val media = state.value.media ?: return
        if (media.sourceId == "local") return
        val nextPage = if (reset) 1 else control.value.commentsPage + 1
        val nextCursor = if (reset) null else control.value.commentsCursor

        viewModelScope.launch {
            control.update { it.copy(isLoadingComments = true) }
            runCatching {
                recoveryUseCase {
                    pluginManager.getSession(media.sourceId).getComments(
                        mediaId = media.externalId,
                        mediaType = media.mediaType,
                        req = PageRequest(page = nextPage, cursor = nextCursor),
                    )
                }
            }.onSuccess { paged ->
                control.update { current ->
                    val merged = if (reset) paged.items else (current.comments + paged.items).distinctBy { it.id }
                    current.copy(
                        comments = merged,
                        commentsPage = nextPage,
                        commentsCursor = paged.nextCursor,
                        commentsHasNext = paged.hasNext,
                        isLoadingComments = false,
                    )
                }
            }.onFailure { err ->
                control.update { it.copy(isLoadingComments = false) }
                _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_comments_load_failed, err.message.toString()))
            }
        }
    }

    private fun submitComment() {
        val media = state.value.media ?: return
        val content = control.value.commentDraft.trim()
        if (media.sourceId == "local" || content.isEmpty() || control.value.isPostingComment) return

        viewModelScope.launch {
            control.update { it.copy(isPostingComment = true) }
            runCatching {
                recoveryUseCase {
                    pluginManager.getSession(media.sourceId).postComment(
                        PostCommentRequest(
                            mediaId = media.externalId,
                            mediaType = media.mediaType,
                            content = content,
                        ),
                    )
                }
            }.onSuccess { created ->
                control.update { current ->
                    val updated = if (created != null) listOf(created) + current.comments else current.comments
                    current.copy(
                        comments = updated,
                        commentDraft = "",
                        isPostingComment = false,
                    )
                }
                if (created == null) {
                    loadComments(reset = true)
                }
                _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_comment_posted))
            }.onFailure { err ->
                control.update { it.copy(isPostingComment = false) }
                _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_comment_post_failed, err.message.toString()))
            }
        }
    }

    private fun toggleLikeComment(comment: Comment) {
        val media = state.value.media ?: return
        if (media.sourceId == "local") return
        val nextLiked = !(comment.isLiked ?: false)
        viewModelScope.launch {
            runCatching {
                recoveryUseCase {
                    pluginManager.getSession(media.sourceId).likeComment(comment.id, nextLiked)
                }
            }.onSuccess {
                control.update { current ->
                    val updated = current.comments.map { item ->
                        if (item.id == comment.id) {
                            val delta = if (nextLiked) 1 else -1
                            item.copy(
                                isLiked = nextLiked,
                                likeCount = ((item.likeCount ?: 0) + delta).coerceAtLeast(0),
                            )
                        } else {
                            item
                        }
                    }
                    current.copy(comments = updated)
                }
            }.onFailure { err ->
                _effects.trySend(ComicDetailEffect.ShowMessage(Res.string.detail_comment_action_failed, err.message.toString()))
            }
        }
    }

    private data class DbDetailSnapshot(
        val media: LibraryMediaRecord?,
        val chapters: List<ChapterRecord>,
        val lastReadChapterId: String?,
        val categories: List<CategoryRecord>,
        val assignedCategoryIds: Set<String>,
        val downloadsByChapterId: Map<String, ChapterDownloadRecord>,
    )

    private data class DetailControlState(
        val selectedGroup: String? = null,
        val sortDescending: Boolean = false,
        val chapterViewModeOverride: ChapterViewMode? = null,
        val showCategoryDialog: Boolean = false,
        val showReadingRecordDialog: Boolean = false,
        val selectedChapterIds: Set<String> = emptySet(),
        val isSelectingChapters: Boolean = false,
        val selectedSection: DetailSectionTab = DetailSectionTab.INTRO,
        val recommendations: List<MediaItem> = emptyList(),
        val comments: List<Comment> = emptyList(),
        val commentsPage: Int = 1,
        val commentsCursor: String? = null,
        val commentsHasNext: Boolean = false,
        val isLoadingComments: Boolean = false,
        val isPostingComment: Boolean = false,
        val commentDraft: String = "",
        val supportsComments: Boolean = false,
        val canPostComment: Boolean = false,
        val isRefreshing: Boolean = false,
        val error: String? = null,
        val failure: SourceFailure? = null,
    ) {
        fun clearChapterSelection(): DetailControlState = copy(selectedChapterIds = emptySet(), isSelectingChapters = false)
    }
}
