package com.miori.core.database.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.miori.core.database.AppDatabase
import com.miori.core.database.Chapter
import com.miori.core.database.Local_root
import com.miori.core.database.Novel_preference
import com.miori.core.database.Reader_preference
import com.miori.core.database.SelectAllCategories
import com.miori.core.database.SelectHistoryWithMediaAndChapter
import com.miori.core.database.SelectLibraryMedia
import com.miori.core.database.SelectMediaByExternalKeyWithCounts
import com.miori.core.database.SelectMediaById
import com.miori.core.database.SelectRemoteLibraryMedia
import com.miori.core.database.SelectRemoteLibraryMediaByCategory
import com.miori.core.database.SelectUpdateTimeline
import com.miori.core.model.ContractJson
import com.miori.core.model.ImageRequest
import com.miori.core.model.MediaDetail
import com.miori.core.model.MediaStatus
import com.miori.core.model.MediaType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlin.time.Clock

class LibraryRepository(
    private val database: AppDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val queries get() = database.appDatabaseQueries
    private val progressScope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val progressWrites = Mutex()

    fun observeLocalRoots(): Flow<List<LocalRootRecord>> =
        queries.selectAllRoots()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toRecord() } }

    suspend fun getLocalRoots(): List<LocalRootRecord> = withContext(ioDispatcher) {
        queries.selectAllRoots().executeAsList().map { it.toRecord() }
    }

    suspend fun upsertLocalRoot(
        uri: String,
        displayName: String,
        bookmarkData: ByteArray? = null,
    ): LocalRootRecord = withContext(ioDispatcher) {
        val now = nowMillis()
        val id = stableId("root", uri)
        queries.upsertRoot(
            id = id,
            uri = uri,
            display_name = displayName,
            bookmark_data = bookmarkData,
            added_at = now,
            last_scanned_at = null,
        )
        queries.selectAllRoots().executeAsList().first { it.uri == uri }.toRecord()
    }

    suspend fun markRootScanned(rootId: String) = withContext(ioDispatcher) {
        queries.updateRootScannedAt(last_scanned_at = nowMillis(), id = rootId)
    }

    suspend fun deleteLocalRoot(rootId: String) = withContext(ioDispatcher) {
        queries.deleteRootById(rootId)
    }

    fun observeLibraryMedia(): Flow<List<LibraryMediaRecord>> =
        queries.selectLibraryMedia()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toRecord() } }

    fun observeMedia(mediaId: String): Flow<LibraryMediaRecord?> =
        queries.selectMediaById(mediaId)
            .asFlow()
            .mapToOneOrNull(ioDispatcher)
            .map { it?.toRecord() }

    suspend fun getMedia(mediaId: String): LibraryMediaRecord? = withContext(ioDispatcher) {
        queries.selectMediaById(mediaId).executeAsOneOrNull()?.toRecord()
    }

    suspend fun getMediaByExternalKey(sourceId: String, externalId: String): LibraryMediaRecord? =
        withContext(ioDispatcher) {
            queries.selectMediaByExternalKeyWithCounts(sourceId, externalId)
                .executeAsOneOrNull()
                ?.toRecord()
        }

    suspend fun setInLibrary(mediaId: String, inLibrary: Boolean) = withContext(ioDispatcher) {
        queries.updateInLibrary(in_library = if (inLibrary) 1L else 0L, id = mediaId)
    }

    suspend fun getRemoteLibraryMedia(categoryId: String? = null): List<LibraryMediaRecord> =
        withContext(ioDispatcher) {
            if (categoryId == null) {
                queries.selectRemoteLibraryMedia().executeAsList().map { it.toRecord() }
            } else {
                queries.selectRemoteLibraryMediaByCategory(categoryId).executeAsList().map { it.toRecord() }
            }
        }

    fun observeUpdateTimeline(limit: Long = 200L): Flow<List<UpdateTimelineRecord>> =
        queries.selectUpdateTimeline(limit)
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toRecord() } }

    // ========================================================================
    // Categories
    // ========================================================================

    fun observeCategories(): Flow<List<CategoryRecord>> =
        queries.selectAllCategories()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toRecord() } }

    suspend fun getCategories(): List<CategoryRecord> = withContext(ioDispatcher) {
        queries.selectAllCategories().executeAsList().map { it.toRecord() }
    }

    fun observeMediaCategoryMap(): Flow<Map<String, Set<String>>> =
        queries.selectAllMediaCategoryLinks()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows ->
                rows.groupBy(
                    keySelector = { it.media_id },
                    valueTransform = { it.category_id },
                ).mapValues { (_, ids) -> ids.toSet() }
            }

    fun observeCategoryIdsForMedia(mediaId: String): Flow<Set<String>> =
        queries.selectCategoryIdsByMediaId(mediaId)
            .asFlow()
            .mapToList(ioDispatcher)
            .map { it.toSet() }

    suspend fun createCategory(name: String): CategoryRecord? = withContext(ioDispatcher) {
        val clean = name.trim()
        if (clean.isEmpty()) return@withContext null
        val existing = queries.selectAllCategories().executeAsList()
        val match = existing.firstOrNull { it.name.equals(clean, ignoreCase = true) }
        if (match != null) return@withContext match.toRecord()
        val id = stableId("cat", "${clean.lowercase()}_${nowMillis()}")
        val nextOrder = (existing.maxOfOrNull { it.sort_order } ?: -1L) + 1L
        queries.insertCategory(id = id, name = clean, sort_order = nextOrder)
        queries.selectAllCategories().executeAsList().firstOrNull { it.id == id }?.toRecord()
    }

    suspend fun renameCategory(categoryId: String, newName: String) = withContext(ioDispatcher) {
        val clean = newName.trim()
        if (clean.isNotEmpty()) {
            queries.renameCategory(name = clean, id = categoryId)
        }
    }

    suspend fun deleteCategory(categoryId: String) = withContext(ioDispatcher) {
        queries.deleteCategoryById(categoryId)
    }

    suspend fun setMediaCategories(mediaId: String, categoryIds: Set<String>) =
        withContext(ioDispatcher) {
            database.transaction {
                queries.deleteMediaCategoriesByMediaId(mediaId)
                categoryIds.forEach { catId ->
                    queries.insertMediaCategory(media_id = mediaId, category_id = catId)
                }
            }
        }

    // ========================================================================
    // Chapters & History
    // ========================================================================

    fun observeChapters(mediaId: String): Flow<List<ChapterRecord>> =
        queries.selectChaptersByMediaId(mediaId)
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toRecord() } }

    suspend fun getChapters(mediaId: String): List<ChapterRecord> = withContext(ioDispatcher) {
        queries.selectChaptersByMediaId(mediaId).executeAsList().map { it.toRecord() }
    }

    suspend fun getChapter(chapterId: String): ChapterRecord? = withContext(ioDispatcher) {
        queries.selectChapterById(chapterId).executeAsOneOrNull()?.toRecord()
    }

    fun observeHistory(): Flow<List<HistoryRecord>> =
        queries.selectHistoryWithMediaAndChapter()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toRecord() } }

    suspend fun removeHistory(mediaId: String) = withContext(ioDispatcher) {
        queries.deleteHistoryByMediaId(mediaId)
    }

    suspend fun clearHistory() = withContext(ioDispatcher) {
        queries.clearHistory()
    }

    /**
     * Synchronizes all scanned local comics under [rootId] inside a single transaction,
     * preserving existing reading progress (`last_page_read`, `is_read`, `read_at`).
     */
    suspend fun syncLocalRootComics(
        rootId: String,
        comics: List<LocalComicUpsertPayload>,
    ) = withContext(ioDispatcher) {
        val now = nowMillis()
        database.transaction {
            val activeMediaIds = HashSet<String>(comics.size)
            for (comic in comics) {
                val existingMedia = queries.selectMediaByExternalKey("local", comic.externalId).executeAsOneOrNull()
                val mediaId = existingMedia?.id ?: stableId("local", comic.externalId)
                activeMediaIds.add(mediaId)

                queries.upsertMedia(
                    id = mediaId,
                    source_id = "local",
                    external_id = comic.externalId,
                    media_type = comic.mediaType.name,
                    title = comic.title,
                    subtitle = comic.subtitle,
                    cover_uri = comic.coverUri,
                    authors_json = ContractJson.encodeToString(comic.authors),
                    tags_json = ContractJson.encodeToString(comic.tags),
                    tag_groups_json = ContractJson.encodeToString(comic.tagGroups),
                    description = comic.description,
                    status = comic.status.name,
                    in_library = existingMedia?.in_library ?: 1L,
                    added_at = existingMedia?.added_at ?: now,
                    updated_at = now,
                    last_read_at = existingMedia?.last_read_at,
                    local_path = comic.localPath,
                    local_root_id = rootId,
                    cover_request_json = null,
                )

                val existingChapters = queries.selectChaptersByMediaId(mediaId).executeAsList()
                val existingByExternal = existingChapters.associateBy { it.external_id }
                val activeChapterIds = HashSet<String>(comic.chapters.size)

                for (ch in comic.chapters) {
                    val prev = existingByExternal[ch.externalId]
                    val chapterId = prev?.id ?: stableId(mediaId, ch.externalId)
                    activeChapterIds.add(chapterId)
                    queries.upsertChapter(
                        id = chapterId,
                        media_id = mediaId,
                        external_id = ch.externalId,
                        title = ch.title,
                        group_name = ch.groupName,
                        chapter_number = ch.chapterNumber,
                        published_at = prev?.published_at,
                        scanlator = prev?.scanlator,
                        page_count = ch.pageCount.toLong(),
                        sort_index = ch.sortIndex.toLong(),
                        last_page_read = prev?.last_page_read ?: 0L,
                        is_read = prev?.is_read ?: 0L,
                        read_at = prev?.read_at,
                        local_path = ch.localPath,
                        storage_type = ch.storageType.name,
                        discovered_at = prev?.discovered_at ?: now,
                    )
                }

                for (old in existingChapters) {
                    if (old.id !in activeChapterIds) {
                        queries.deleteChapterById(old.id)
                    }
                }
            }

            val existingRootMediaIds = queries.selectLocalMediaIdsByRoot(rootId).executeAsList()
            for (oldMediaId in existingRootMediaIds) {
                if (oldMediaId !in activeMediaIds) {
                    queries.deleteMediaById(oldMediaId)
                }
            }
            queries.updateRootScannedAt(last_scanned_at = now, id = rootId)
        }
    }

    /**
     * Upserts a standalone local comic or novel without tying its lifetime to a scanned folder root.
     */
    suspend fun upsertLocalMedia(payload: LocalComicUpsertPayload): LibraryMediaRecord =
        withContext(ioDispatcher) {
            val now = nowMillis()
            val mediaId = database.transactionWithResult {
                val existingMedia = queries.selectMediaByExternalKey("local", payload.externalId).executeAsOneOrNull()
                val resolvedId = existingMedia?.id ?: stableId("local", payload.externalId)
                queries.upsertMedia(
                    id = resolvedId,
                    source_id = "local",
                    external_id = payload.externalId,
                    media_type = payload.mediaType.name,
                    title = payload.title,
                    subtitle = payload.subtitle,
                    cover_uri = payload.coverUri,
                    authors_json = ContractJson.encodeToString(payload.authors),
                    tags_json = ContractJson.encodeToString(payload.tags),
                    tag_groups_json = ContractJson.encodeToString(payload.tagGroups),
                    description = payload.description,
                    status = payload.status.name,
                    in_library = existingMedia?.in_library ?: 1L,
                    added_at = existingMedia?.added_at ?: now,
                    updated_at = now,
                    last_read_at = existingMedia?.last_read_at,
                    local_path = payload.localPath,
                    local_root_id = null,
                    cover_request_json = null,
                )

                val existingChapters = queries.selectChaptersByMediaId(resolvedId).executeAsList()
                val existingByExternal = existingChapters.associateBy { it.external_id }
                val activeChapterIds = HashSet<String>(payload.chapters.size)

                for (ch in payload.chapters) {
                    val prev = existingByExternal[ch.externalId]
                    val chapterId = prev?.id ?: stableId(resolvedId, ch.externalId)
                    activeChapterIds.add(chapterId)
                    queries.upsertChapter(
                        id = chapterId,
                        media_id = resolvedId,
                        external_id = ch.externalId,
                        title = ch.title,
                        group_name = ch.groupName,
                        chapter_number = ch.chapterNumber,
                        published_at = prev?.published_at,
                        scanlator = prev?.scanlator,
                        page_count = ch.pageCount.toLong(),
                        sort_index = ch.sortIndex.toLong(),
                        last_page_read = prev?.last_page_read ?: 0L,
                        is_read = prev?.is_read ?: 0L,
                        read_at = prev?.read_at,
                        local_path = ch.localPath,
                        storage_type = ch.storageType.name,
                        discovered_at = prev?.discovered_at ?: now,
                    )
                }

                for (old in existingChapters) {
                    if (old.id !in activeChapterIds) {
                        queries.deleteChapterById(old.id)
                    }
                }
                resolvedId
            }
            queries.selectMediaById(mediaId).executeAsOne().toRecord()
        }

    suspend fun upsertRemoteMediaDetail(
        sourceId: String,
        detail: MediaDetail,
    ): LibraryMediaRecord = syncRemoteMediaDetail(sourceId, detail).media

    /**
     * Upserts remote media metadata and chapter list into the local database inside a single
     * transaction, preserving `in_library`, reading progress, and existing `discovered_at`
     * timestamps while returning any newly discovered chapters.
     */
    suspend fun syncRemoteMediaDetail(
        sourceId: String,
        detail: MediaDetail,
    ): RemoteSyncResult = withContext(ioDispatcher) {
        val now = nowMillis()
        val (mediaId, newChapterIds) = database.transactionWithResult {
            val existingMedia = queries.selectMediaByExternalKey(sourceId, detail.id).executeAsOneOrNull()
            val resolvedId = existingMedia?.id ?: stableId("remote", "$sourceId::${detail.id}")
            val mergedAuthors = (detail.authors + detail.artists).distinct()
            val coverJson = detail.cover?.let { ContractJson.encodeToString(it) }

            queries.upsertMedia(
                id = resolvedId,
                source_id = sourceId,
                external_id = detail.id,
                media_type = detail.mediaType.name,
                title = detail.title,
                subtitle = detail.subtitle,
                cover_uri = detail.cover?.url,
                authors_json = ContractJson.encodeToString(mergedAuthors),
                tags_json = ContractJson.encodeToString(detail.tags),
                tag_groups_json = ContractJson.encodeToString(detail.tagGroups),
                description = detail.description,
                status = detail.status.name,
                in_library = existingMedia?.in_library ?: 0L,
                added_at = existingMedia?.added_at ?: now,
                updated_at = detail.updatedAt ?: now,
                last_read_at = existingMedia?.last_read_at,
                local_path = null,
                local_root_id = null,
                cover_request_json = coverJson,
            )

            val existingChapters = queries.selectChaptersByMediaId(resolvedId).executeAsList()
            val existingByExternal = existingChapters.associateBy { it.external_id }
            val activeChapterIds = HashSet<String>(detail.chapters.size)
            val discoveredNewIds = mutableListOf<String>()

            detail.chapters.forEachIndexed { index, ch ->
                val prev = existingByExternal[ch.id]
                val chapterId = prev?.id ?: stableId(resolvedId, ch.id)
                activeChapterIds.add(chapterId)
                if (prev == null) {
                    discoveredNewIds.add(chapterId)
                }
                queries.upsertChapter(
                    id = chapterId,
                    media_id = resolvedId,
                    external_id = ch.id,
                    title = ch.title,
                    group_name = ch.group,
                    chapter_number = ch.number,
                    published_at = ch.publishedAt,
                    scanlator = ch.scanlator,
                    page_count = (ch.pageCount ?: prev?.page_count?.toInt() ?: 0).toLong(),
                    sort_index = index.toLong(),
                    last_page_read = prev?.last_page_read ?: 0L,
                    is_read = prev?.is_read ?: 0L,
                    read_at = prev?.read_at,
                    local_path = null,
                    storage_type = ChapterStorageType.REMOTE.name,
                    discovered_at = prev?.discovered_at ?: now,
                )
            }

            for (old in existingChapters) {
                if (old.id !in activeChapterIds) {
                    queries.deleteChapterById(old.id)
                }
            }
            resolvedId to discoveredNewIds.toSet()
        }
        val media = queries.selectMediaById(mediaId).executeAsOne().toRecord()
        val newChapters = if (newChapterIds.isEmpty()) {
            emptyList()
        } else {
            queries.selectChaptersByMediaId(mediaId).executeAsList()
                .filter { it.id in newChapterIds }
                .map { it.toRecord() }
        }
        RemoteSyncResult(media = media, newChapters = newChapters)
    }

    suspend fun getChapterForReading(chapterId: String): ChapterRecord? =
        progressWrites.withLock { getChapter(chapterId) }

    fun observeLastReadChapterId(mediaId: String): Flow<String?> =
        queries.selectLastReadChapterId(mediaId).asFlow().mapToOneOrNull(ioDispatcher)

    // Register writes on the caller's turn, then finish them independently of the reader route.
    fun enqueueReadingProgress(
        mediaId: String,
        chapterId: String,
        position: Int,
        extent: Int,
        onSaved: suspend () -> Unit = {},
        onFailure: (Exception) -> Unit,
    ) {
        progressScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                saveReadingProgress(mediaId, chapterId, position, extent)
                onSaved()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                onFailure(error)
            }
        }
    }

    suspend fun saveReadingProgress(
        mediaId: String,
        chapterId: String,
        pageIndex: Int,
        totalPages: Int,
    ) = progressWrites.withLock {
        withContext(ioDispatcher) {
            val now = nowMillis()
            val safePage = pageIndex.coerceIn(0, if (totalPages > 0) totalPages - 1 else Int.MAX_VALUE)
            val completed = totalPages > 0 && safePage >= totalPages - 1
            database.transaction {
                val previous = queries.selectChapterById(chapterId).executeAsOneOrNull()
                if (previous?.media_id != mediaId) return@transaction
                queries.updateChapterProgress(
                    last_page_read = safePage.toLong(),
                    is_read = if (completed || previous.is_read == 1L) 1L else 0L,
                    read_at = now,
                    id = chapterId,
                )
                queries.updateMediaLastReadAt(last_read_at = now, id = mediaId)
                queries.upsertHistory(
                    media_id = mediaId,
                    chapter_id = chapterId,
                    last_page = safePage.toLong(),
                    total_pages = totalPages.coerceAtLeast(0).toLong(),
                    read_at = now,
                )
            }
        }
    }

    suspend fun setChapterRead(chapterId: String, isRead: Boolean) = withContext(ioDispatcher) {
        queries.markChapterRead(
            is_read = if (isRead) 1L else 0L,
            read_at = if (isRead) nowMillis() else null,
            id = chapterId,
        )
    }

    suspend fun setChaptersRead(chapterIds: List<String>, isRead: Boolean) = withContext(ioDispatcher) {
        if (chapterIds.isEmpty()) return@withContext
        val flag = if (isRead) 1L else 0L
        val readAt = if (isRead) nowMillis() else null
        database.transaction {
            chapterIds.forEach { chapterId ->
                queries.markChapterRead(
                    is_read = flag,
                    read_at = readAt,
                    id = chapterId,
                )
            }
        }
    }

    fun observeReaderPreferences(mediaId: String? = null): Flow<Pair<ReaderPreferences, Boolean>> {
        val globalFlow = queries.selectPreferenceByScope(ReaderPreferences.GLOBAL_SCOPE_ID)
            .asFlow()
            .mapToOneOrNull(ioDispatcher)
        if (mediaId == null) {
            return globalFlow.map { row -> (row?.toPrefs() ?: ReaderPreferences()) to false }
        }
        val mediaFlow = queries.selectPreferenceByScope(mediaId)
            .asFlow()
            .mapToOneOrNull(ioDispatcher)
        return combine(globalFlow, mediaFlow) { globalRow, mediaRow ->
            if (mediaRow != null) {
                mediaRow.toPrefs() to true
            } else {
                (globalRow?.toPrefs() ?: ReaderPreferences()) to false
            }
        }
    }

    suspend fun getReaderPreferences(mediaId: String? = null): Pair<ReaderPreferences, Boolean> =
        withContext(ioDispatcher) {
            if (mediaId != null) {
                val perComic = queries.selectPreferenceByScope(mediaId).executeAsOneOrNull()
                if (perComic != null) return@withContext perComic.toPrefs() to true
            }
            val global = queries.selectPreferenceByScope(ReaderPreferences.GLOBAL_SCOPE_ID).executeAsOneOrNull()
            (global?.toPrefs() ?: ReaderPreferences()) to false
        }

    suspend fun saveReaderPreferences(
        scopeId: String,
        prefs: ReaderPreferences,
    ) = progressWrites.withLock {
        withContext(ioDispatcher) {
            queries.upsertPreference(
                scope_id = scopeId,
                reading_mode = prefs.readingMode.name,
                scale_type = prefs.scaleType.name,
                background_theme = prefs.background.name,
                tap_zone_mode = prefs.tapZoneMode.name,
                show_page_number = if (prefs.showPageNumber) 1L else 0L,
                webtoon_padding_dp = prefs.webtoonPaddingDp.toLong(),
                preload_pages = prefs.preloadPages.toLong(),
                keep_screen_on = if (prefs.keepScreenOn) 1L else 0L,
                double_page_mode = if (prefs.doublePageMode) 1L else 0L,
                auto_crop_borders = if (prefs.autoCropBorders) 1L else 0L,
                volume_key_paging = if (prefs.volumeKeyPaging) 1L else 0L,
                brightness_dim = prefs.brightnessDim.toDouble(),
            )
        }
    }

    suspend fun clearPerComicPreferences(mediaId: String) = progressWrites.withLock {
        withContext(ioDispatcher) {
            if (mediaId != ReaderPreferences.GLOBAL_SCOPE_ID) {
                queries.deletePreferenceByScope(mediaId)
            }
        }
    }

    fun observeNovelPreferences(mediaId: String? = null): Flow<Pair<NovelPreferences, Boolean>> {
        val globalFlow = queries.selectNovelPreferenceByScope(NovelPreferences.GLOBAL_SCOPE_ID)
            .asFlow()
            .mapToOneOrNull(ioDispatcher)
        if (mediaId == null) {
            return globalFlow.map { row -> (row?.toPrefs() ?: NovelPreferences()) to false }
        }
        val mediaFlow = queries.selectNovelPreferenceByScope(mediaId)
            .asFlow()
            .mapToOneOrNull(ioDispatcher)
        return combine(globalFlow, mediaFlow) { globalRow, mediaRow ->
            if (mediaRow != null) {
                mediaRow.toPrefs() to true
            } else {
                (globalRow?.toPrefs() ?: NovelPreferences()) to false
            }
        }
    }

    suspend fun getNovelPreferences(mediaId: String? = null): Pair<NovelPreferences, Boolean> =
        withContext(ioDispatcher) {
            if (mediaId != null) {
                val perBook = queries.selectNovelPreferenceByScope(mediaId).executeAsOneOrNull()
                if (perBook != null) return@withContext perBook.toPrefs() to true
            }
            val global = queries.selectNovelPreferenceByScope(NovelPreferences.GLOBAL_SCOPE_ID).executeAsOneOrNull()
            (global?.toPrefs() ?: NovelPreferences()) to false
        }

    suspend fun saveNovelPreferences(
        scopeId: String,
        prefs: NovelPreferences,
    ) = progressWrites.withLock {
        withContext(ioDispatcher) {
            queries.upsertNovelPreference(
                scope_id = scopeId,
                reading_mode = prefs.readingMode.name,
                font_size_sp = prefs.fontSizeSp.toLong(),
                line_height_mult = prefs.lineHeightMultiplier.toDouble(),
                paragraph_spacing_dp = prefs.paragraphSpacingDp.toLong(),
                padding_horizontal_dp = prefs.paddingHorizontalDp.toLong(),
                first_line_indent = if (prefs.firstLineIndent) 1L else 0L,
                theme = prefs.theme.name,
            )
        }
    }

    suspend fun clearPerBookNovelPreferences(mediaId: String) = progressWrites.withLock {
        withContext(ioDispatcher) {
            if (mediaId != NovelPreferences.GLOBAL_SCOPE_ID) {
                queries.deleteNovelPreferenceByScope(mediaId)
            }
        }
    }

    private fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

    private fun stableId(prefix: String, raw: String): String {
        val hash = raw.fold(1125899906842597L) { acc, c -> acc * 31L + c.code.toLong() }
        return "${prefix}_${hash.toULong().toString(16)}"
    }
}

private fun Local_root.toRecord() = LocalRootRecord(
    id = id,
    uri = uri,
    displayName = display_name,
    addedAt = added_at,
    lastScannedAt = last_scanned_at,
)

private fun SelectLibraryMedia.toRecord() = LibraryMediaRecord(
    id = id,
    sourceId = source_id,
    externalId = external_id,
    mediaType = parseEnumOrDefault(media_type, MediaType.COMIC),
    title = title,
    subtitle = subtitle,
    coverUri = cover_uri,
    coverRequest = cover_request_json?.let { decodeJsonOrDefault<ImageRequest?>(it, null) },
    authors = decodeJsonOrDefault(authors_json, emptyList()),
    tags = decodeJsonOrDefault(tags_json, emptyList()),
    tagGroups = decodeJsonOrDefault(tag_groups_json, emptyMap()),
    description = description,
    status = parseEnumOrDefault(status, MediaStatus.UNKNOWN),
    inLibrary = in_library == 1L,
    addedAt = added_at,
    updatedAt = updated_at,
    lastReadAt = last_read_at,
    localPath = local_path,
    localRootId = local_root_id,
    totalChapters = total_chapters,
    unreadChapters = unread_chapters,
)

private fun SelectMediaById.toRecord() = LibraryMediaRecord(
    id = id,
    sourceId = source_id,
    externalId = external_id,
    mediaType = parseEnumOrDefault(media_type, MediaType.COMIC),
    title = title,
    subtitle = subtitle,
    coverUri = cover_uri,
    coverRequest = cover_request_json?.let { decodeJsonOrDefault<ImageRequest?>(it, null) },
    authors = decodeJsonOrDefault(authors_json, emptyList()),
    tags = decodeJsonOrDefault(tags_json, emptyList()),
    tagGroups = decodeJsonOrDefault(tag_groups_json, emptyMap()),
    description = description,
    status = parseEnumOrDefault(status, MediaStatus.UNKNOWN),
    inLibrary = in_library == 1L,
    addedAt = added_at,
    updatedAt = updated_at,
    lastReadAt = last_read_at,
    localPath = local_path,
    localRootId = local_root_id,
    totalChapters = total_chapters,
    unreadChapters = unread_chapters,
)

private fun SelectMediaByExternalKeyWithCounts.toRecord() = LibraryMediaRecord(
    id = id,
    sourceId = source_id,
    externalId = external_id,
    mediaType = parseEnumOrDefault(media_type, MediaType.COMIC),
    title = title,
    subtitle = subtitle,
    coverUri = cover_uri,
    coverRequest = cover_request_json?.let { decodeJsonOrDefault<ImageRequest?>(it, null) },
    authors = decodeJsonOrDefault(authors_json, emptyList()),
    tags = decodeJsonOrDefault(tags_json, emptyList()),
    tagGroups = decodeJsonOrDefault(tag_groups_json, emptyMap()),
    description = description,
    status = parseEnumOrDefault(status, MediaStatus.UNKNOWN),
    inLibrary = in_library == 1L,
    addedAt = added_at,
    updatedAt = updated_at,
    lastReadAt = last_read_at,
    localPath = local_path,
    localRootId = local_root_id,
    totalChapters = total_chapters,
    unreadChapters = unread_chapters,
)

private fun SelectRemoteLibraryMedia.toRecord() = LibraryMediaRecord(
    id = id,
    sourceId = source_id,
    externalId = external_id,
    mediaType = parseEnumOrDefault(media_type, MediaType.COMIC),
    title = title,
    subtitle = subtitle,
    coverUri = cover_uri,
    coverRequest = cover_request_json?.let { decodeJsonOrDefault<ImageRequest?>(it, null) },
    authors = decodeJsonOrDefault(authors_json, emptyList()),
    tags = decodeJsonOrDefault(tags_json, emptyList()),
    tagGroups = decodeJsonOrDefault(tag_groups_json, emptyMap()),
    description = description,
    status = parseEnumOrDefault(status, MediaStatus.UNKNOWN),
    inLibrary = in_library == 1L,
    addedAt = added_at,
    updatedAt = updated_at,
    lastReadAt = last_read_at,
    localPath = local_path,
    localRootId = local_root_id,
    totalChapters = total_chapters,
    unreadChapters = unread_chapters,
)

private fun SelectRemoteLibraryMediaByCategory.toRecord() = LibraryMediaRecord(
    id = id,
    sourceId = source_id,
    externalId = external_id,
    mediaType = parseEnumOrDefault(media_type, MediaType.COMIC),
    title = title,
    subtitle = subtitle,
    coverUri = cover_uri,
    coverRequest = cover_request_json?.let { decodeJsonOrDefault<ImageRequest?>(it, null) },
    authors = decodeJsonOrDefault(authors_json, emptyList()),
    tags = decodeJsonOrDefault(tags_json, emptyList()),
    tagGroups = decodeJsonOrDefault(tag_groups_json, emptyMap()),
    description = description,
    status = parseEnumOrDefault(status, MediaStatus.UNKNOWN),
    inLibrary = in_library == 1L,
    addedAt = added_at,
    updatedAt = updated_at,
    lastReadAt = last_read_at,
    localPath = local_path,
    localRootId = local_root_id,
    totalChapters = total_chapters,
    unreadChapters = unread_chapters,
)

private fun SelectAllCategories.toRecord() = CategoryRecord(
    id = id,
    name = name,
    sortOrder = sort_order.toInt(),
    mediaCount = media_count,
)

private fun SelectUpdateTimeline.toRecord() = UpdateTimelineRecord(
    mediaId = media_id,
    sourceId = source_id,
    mediaType = parseEnumOrDefault(media_type, MediaType.COMIC),
    mediaTitle = media_title,
    mediaCoverUri = media_cover_uri,
    mediaCoverRequest = media_cover_request_json?.let { decodeJsonOrDefault<ImageRequest?>(it, null) },
    chapterId = chapter_id,
    chapterTitle = chapter_title,
    chapterGroup = chapter_group,
    isRead = is_read == 1L,
    lastPageRead = last_page_read.toInt(),
    pageCount = page_count.toInt(),
    discoveredAt = discovered_at,
    publishedAt = published_at,
    downloadStatus = download_status?.let { parseEnumOrDefault(it, DownloadStatus.QUEUED) },
    downloadedPages = downloaded_pages?.toInt() ?: 0,
    totalDownloadPages = total_download_pages?.toInt() ?: 0,
)

private fun Chapter.toRecord() = ChapterRecord(
    id = id,
    mediaId = media_id,
    externalId = external_id,
    title = title,
    groupName = group_name,
    chapterNumber = chapter_number,
    publishedAt = published_at,
    scanlator = scanlator,
    pageCount = page_count.toInt(),
    sortIndex = sort_index.toInt(),
    lastPageRead = last_page_read.toInt(),
    isRead = is_read == 1L,
    readAt = read_at,
    localPath = local_path,
    storageType = parseEnumOrDefault(storage_type, ChapterStorageType.DIRECTORY),
    discoveredAt = discovered_at,
)

private fun SelectHistoryWithMediaAndChapter.toRecord() = HistoryRecord(
    mediaId = media_id,
    chapterId = chapter_id,
    mediaTitle = media_title,
    mediaCoverUri = media_cover_uri,
    mediaCoverRequest = media_cover_request_json?.let { decodeJsonOrDefault<ImageRequest?>(it, null) },
    mediaType = parseEnumOrDefault(media_type, MediaType.COMIC),
    sourceId = source_id,
    chapterTitle = chapter_title,
    chapterGroup = chapter_group,
    lastPage = last_page.toInt(),
    totalPages = total_pages.toInt(),
    readAt = read_at,
)

private fun Reader_preference.toPrefs() = ReaderPreferences(
    readingMode = parseEnumOrDefault(reading_mode, ReadingMode.LTR),
    scaleType = parseEnumOrDefault(scale_type, ReaderScaleType.FIT_SCREEN),
    background = parseEnumOrDefault(background_theme, ReaderBackground.BLACK),
    tapZoneMode = parseEnumOrDefault(tap_zone_mode, TapZoneMode.EDGE),
    showPageNumber = show_page_number == 1L,
    webtoonPaddingDp = webtoon_padding_dp.toInt(),
    preloadPages = preload_pages.toInt(),
    keepScreenOn = keep_screen_on == 1L,
    doublePageMode = double_page_mode == 1L,
    autoCropBorders = auto_crop_borders == 1L,
    volumeKeyPaging = volume_key_paging == 1L,
    brightnessDim = brightness_dim.toFloat().coerceIn(0f, 0.85f),
)

private fun Novel_preference.toPrefs() = NovelPreferences(
    readingMode = parseEnumOrDefault(reading_mode, NovelReadingMode.SCROLL),
    fontSizeSp = font_size_sp.toInt().coerceIn(12, 36),
    lineHeightMultiplier = line_height_mult.toFloat().coerceIn(1.1f, 2.5f),
    paragraphSpacingDp = paragraph_spacing_dp.toInt().coerceIn(0, 48),
    paddingHorizontalDp = padding_horizontal_dp.toInt().coerceIn(8, 64),
    firstLineIndent = first_line_indent == 1L,
    theme = parseEnumOrDefault(theme, NovelTheme.PAPER),
)

private inline fun <reified T : Enum<T>> parseEnumOrDefault(raw: String, fallback: T): T =
    enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: fallback

private inline fun <reified T> decodeJsonOrDefault(raw: String, fallback: T): T =
    runCatching { ContractJson.decodeFromString<T>(raw) }.getOrDefault(fallback)
