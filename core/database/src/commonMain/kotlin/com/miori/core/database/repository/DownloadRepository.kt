package com.miori.core.database.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import com.miori.core.database.AppDatabase
import com.miori.core.database.SelectAllDownloads
import com.miori.core.database.SelectDownloadByChapterId
import com.miori.core.database.SelectDownloadsByMediaId
import com.miori.core.database.SelectQueuedDownloads
import com.miori.core.model.MediaType
import com.miori.core.model.SourceFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock

class DownloadRepository(
    private val database: AppDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val queries get() = database.appDatabaseQueries

    fun observeAllDownloads(): Flow<List<ChapterDownloadRecord>> =
        queries.selectAllDownloads()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toRecord() } }

    fun observeDownloadsByMedia(mediaId: String): Flow<List<ChapterDownloadRecord>> =
        queries.selectDownloadsByMediaId(mediaId)
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toRecord() } }

    fun observeCacheSummary(): Flow<DownloadCacheSummary> =
        queries.selectDownloadCacheSummary()
            .asFlow()
            .mapToOne(ioDispatcher)
            .map { row ->
                DownloadCacheSummary(
                    completedChapters = row.completed_chapters,
                    totalSizeBytes = row.total_size_bytes ?: 0L,
                )
            }

    suspend fun getDownload(chapterId: String): ChapterDownloadRecord? = withContext(ioDispatcher) {
        queries.selectDownloadByChapterId(chapterId).executeAsOneOrNull()?.toRecord()
    }

    suspend fun getQueuedDownloads(): List<ChapterDownloadRecord> = withContext(ioDispatcher) {
        queries.selectQueuedDownloads().executeAsList().map { it.toRecord() }
    }

    suspend fun getAllDownloads(): List<ChapterDownloadRecord> = withContext(ioDispatcher) {
        queries.selectAllDownloads().executeAsList().map { it.toRecord() }
    }

    suspend fun enqueueDownload(
        chapterId: String,
        mediaId: String,
        totalPages: Int = 0,
        paused: Boolean = false,
    ) = withContext(ioDispatcher) {
        queries.upsertDownload(
            chapter_id = chapterId,
            media_id = mediaId,
            status = if (paused) DownloadStatus.PAUSED.name else DownloadStatus.QUEUED.name,
            total_pages = totalPages.toLong(),
            downloaded_pages = 0L,
            local_dir = null,
            size_bytes = 0L,
            error_message = null,
            updated_at = nowMillis(),
        )
    }

    suspend fun updateProgress(
        chapterId: String,
        status: DownloadStatus,
        totalPages: Int,
        downloadedPages: Int,
    ) = withContext(ioDispatcher) {
        queries.updateDownloadProgress(
            status = status.name,
            total_pages = totalPages.toLong(),
            downloaded_pages = downloadedPages.toLong(),
            updated_at = nowMillis(),
            chapter_id = chapterId,
        )
    }

    suspend fun markCompleted(
        chapterId: String,
        totalPages: Int,
        localDir: String,
        sizeBytes: Long,
    ) = withContext(ioDispatcher) {
        queries.markDownloadCompleted(
            total_pages = totalPages.toLong(),
            downloaded_pages = totalPages.toLong(),
            local_dir = localDir,
            size_bytes = sizeBytes,
            updated_at = nowMillis(),
            chapter_id = chapterId,
        )
    }

    suspend fun markFailed(chapterId: String, failure: SourceFailure) = withContext(ioDispatcher) {
        queries.markDownloadFailed(
            error_message = null,
            failure_code = failure.name,
            updated_at = nowMillis(),
            chapter_id = chapterId,
        )
    }

    suspend fun resetInFlightDownloads() = withContext(ioDispatcher) {
        queries.resetDownloadingToQueued(updated_at = nowMillis())
    }

    suspend fun pausePendingDownloads() = withContext(ioDispatcher) {
        queries.pausePendingDownloads(updated_at = nowMillis())
    }

    suspend fun resumePausedDownloads() = withContext(ioDispatcher) {
        queries.resumePausedDownloads(updated_at = nowMillis())
    }

    suspend fun <T : Any> readCompletedChapter(
        chapterId: String,
        read: (ChapterDownloadRecord) -> T?,
    ): T? = withContext(ioDispatcher) {
        val record = queries.selectDownloadByChapterId(chapterId).executeAsOneOrNull()?.toRecord()
        if (record?.status != DownloadStatus.COMPLETED) return@withContext null
        val content = try {
            read(record)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        if (content == null) {
            queries.invalidateCompletedDownload(
                updated_at = nowMillis(),
                chapter_id = chapterId,
                completed_at = record.updatedAt,
            )
        }
        content
    }

    suspend fun deleteDownload(chapterId: String) = withContext(ioDispatcher) {
        queries.deleteDownloadByChapterId(chapterId)
    }

    suspend fun deleteDownloadsByMedia(mediaId: String) = withContext(ioDispatcher) {
        queries.deleteDownloadsByMediaId(mediaId)
    }

    suspend fun deleteAllDownloads() = withContext(ioDispatcher) {
        queries.deleteAllDownloads()
    }

    private fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()
}

private fun SelectAllDownloads.toRecord() = ChapterDownloadRecord(
    chapterId = chapter_id,
    mediaId = media_id,
    status = parseDownloadStatus(status),
    totalPages = total_pages.toInt(),
    downloadedPages = downloaded_pages.toInt(),
    localDir = local_dir,
    sizeBytes = size_bytes,
    errorMessage = error_message,
    failure = parseSourceFailure(failure_code),
    updatedAt = updated_at,
    mediaTitle = media_title,
    chapterTitle = chapter_title,
    sourceId = source_id,
    mediaType = if (media_type.equals("novel", ignoreCase = true)) MediaType.NOVEL else MediaType.COMIC,
)

private fun SelectDownloadsByMediaId.toRecord() = ChapterDownloadRecord(
    chapterId = chapter_id,
    mediaId = media_id,
    status = parseDownloadStatus(status),
    totalPages = total_pages.toInt(),
    downloadedPages = downloaded_pages.toInt(),
    localDir = local_dir,
    sizeBytes = size_bytes,
    errorMessage = error_message,
    failure = parseSourceFailure(failure_code),
    updatedAt = updated_at,
    mediaTitle = media_title,
    chapterTitle = chapter_title,
    sourceId = source_id,
    mediaType = if (media_type.equals("novel", ignoreCase = true)) MediaType.NOVEL else MediaType.COMIC,
)

private fun SelectDownloadByChapterId.toRecord() = ChapterDownloadRecord(
    chapterId = chapter_id,
    mediaId = media_id,
    status = parseDownloadStatus(status),
    totalPages = total_pages.toInt(),
    downloadedPages = downloaded_pages.toInt(),
    localDir = local_dir,
    sizeBytes = size_bytes,
    errorMessage = error_message,
    failure = parseSourceFailure(failure_code),
    updatedAt = updated_at,
    mediaTitle = media_title,
    chapterTitle = chapter_title,
    sourceId = source_id,
    mediaType = if (media_type.equals("novel", ignoreCase = true)) MediaType.NOVEL else MediaType.COMIC,
)

private fun SelectQueuedDownloads.toRecord() = ChapterDownloadRecord(
    chapterId = chapter_id,
    mediaId = media_id,
    status = parseDownloadStatus(status),
    totalPages = total_pages.toInt(),
    downloadedPages = downloaded_pages.toInt(),
    localDir = local_dir,
    sizeBytes = size_bytes,
    errorMessage = error_message,
    failure = parseSourceFailure(failure_code),
    updatedAt = updated_at,
    mediaTitle = media_title,
    chapterTitle = chapter_title,
    sourceId = source_id,
    mediaType = if (media_type.equals("novel", ignoreCase = true)) MediaType.NOVEL else MediaType.COMIC,
)

private fun parseDownloadStatus(raw: String): DownloadStatus =
    DownloadStatus.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DownloadStatus.QUEUED

private fun parseSourceFailure(raw: String?): SourceFailure? = SourceFailure.entries.firstOrNull { it.name == raw }
