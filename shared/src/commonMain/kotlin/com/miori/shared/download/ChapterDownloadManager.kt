package com.miori.shared.download

import com.miori.core.database.repository.ChapterCacheFiles
import com.miori.core.database.repository.ChapterDownloadRecord
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.image.ImageTransformPipeline
import com.miori.core.image.decodeDataUriBytes
import com.miori.core.model.ContractJson
import com.miori.core.model.ImageRequest
import com.miori.core.model.MediaType
import com.miori.core.model.NovelBlock
import com.miori.core.model.toSourceFailure
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.storage.platformOkioFileSystem
import com.miori.feature.novel.parser.localizedNovelContentNormalizer
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager
import com.miori.shared.resources.Res
import com.miori.shared.resources.download_empty_image
import com.miori.shared.resources.download_missing_chapter
import com.miori.shared.resources.download_missing_media
import com.miori.shared.resources.download_no_pages
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import okio.FileSystem
import okio.Path
import org.jetbrains.compose.resources.getString

/**
 * Manages background chapter caching onto platform storage:
 * resolves direct/lazy page URLs, applies native image transforms prior to caching, writes page
 * files atomically for crash safety & resume, and tracks state in [DownloadRepository].
 */
class ChapterDownloadManager(
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    private val pluginManager: PluginManager,
    private val recoveryUseCase: ExecutePluginWithRecoveryUseCase,
    private val networkClient: ManagedNetworkClient,
    private val downloadRoot: Path,
    private val fileSystem: FileSystem = platformOkioFileSystem(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AutoCloseable {

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val wakeSignal = Channel<Unit>(Channel.CONFLATED)
    private val mutex = Mutex()
    private val cache = ChapterCacheFiles(fileSystem)

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private data class ActiveDownload(val chapterId: String, val job: Job)

    private var active: ActiveDownload? = null
    private val idleWaiters = mutableListOf<CompletableDeferred<Unit>>()

    init {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            mutex.withLock {
                downloadRepository.resetInFlightDownloads()
                _isPaused.value = downloadRepository.getAllDownloads().any { it.status == DownloadStatus.PAUSED }
                if (_isPaused.value) downloadRepository.pausePendingDownloads()
            }
            workerLoop()
        }
    }

    suspend fun enqueueChapter(mediaId: String, chapterId: String) {
        mutex.withLock {
            val chapter = libraryRepository.getChapter(chapterId) ?: return
            if (chapter.mediaId != mediaId || active?.chapterId == chapterId) return
            val existing = downloadRepository.getDownload(chapterId)
            when (existing?.status) {
                DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING, DownloadStatus.PAUSED -> return
                DownloadStatus.COMPLETED -> {
                    val media = libraryRepository.getMedia(mediaId) ?: return
                    val normalize = when (media.mediaType) {
                        MediaType.NOVEL -> localizedNovelContentNormalizer()
                        MediaType.COMIC -> null
                    }
                    val valid = downloadRepository.readCompletedChapter(chapterId) { record ->
                        if (normalize != null) {
                            cache.readNovel(record, normalize)?.let { Unit }
                        } else {
                            cache.readComicPages(record)?.let { Unit }
                        }
                    }
                    if (valid != null) return
                }
                else -> Unit
            }
            downloadRepository.enqueueDownload(chapterId, mediaId, chapter.pageCount, paused = _isPaused.value)
            wakeSignal.trySend(Unit)
        }
    }

    suspend fun enqueueChapters(mediaId: String, chapterIds: List<String>) {
        for (chapterId in chapterIds) enqueueChapter(mediaId, chapterId)
    }

    suspend fun pauseQueue() {
        mutex.withLock {
            withContext(NonCancellable) {
                _isPaused.value = true
                stopActive()
                downloadRepository.pausePendingDownloads()
                completeIdleWaiters()
            }
        }
    }

    suspend fun resumeQueue() {
        mutex.withLock {
            downloadRepository.resumePausedDownloads()
            _isPaused.value = false
            wakeSignal.trySend(Unit)
        }
    }

    suspend fun cancelDownload(chapterId: String) {
        mutex.withLock {
            withContext(ioDispatcher + NonCancellable) {
                if (active?.chapterId == chapterId) stopActive()
                val chapter = libraryRepository.getChapter(chapterId)
                val media = chapter?.let { libraryRepository.getMedia(it.mediaId) }
                if (chapter != null && media != null) {
                    fileSystem.deleteRecursively(chapterDir(media.sourceId, media.id, chapter.id), mustExist = false)
                }
                downloadRepository.deleteDownload(chapterId)
            }
        }
    }

    suspend fun deleteDownloadedChapter(chapterId: String) {
        cancelDownload(chapterId)
    }

    suspend fun clearAllDownloads() {
        mutex.withLock {
            withContext(ioDispatcher + NonCancellable) {
                stopActive()
                fileSystem.deleteRecursively(downloadRoot, mustExist = false)
                downloadRepository.deleteAllDownloads()
                completeIdleWaiters()
            }
        }
    }

    suspend fun awaitIdle() {
        val waiter = mutex.withLock {
            if (active == null && (_isPaused.value || downloadRepository.getQueuedDownloads().isEmpty())) return
            CompletableDeferred<Unit>().also { idleWaiters.add(it) }
        }
        try {
            waiter.await()
        } finally {
            withContext(NonCancellable) { mutex.withLock { idleWaiters.remove(waiter) } }
        }
    }

    private suspend fun stopActive() {
        active?.job?.cancelAndJoin()
        active = null
    }

    private suspend fun workerLoop() {
        while (true) {
            val job = mutex.withLock {
                val next = if (_isPaused.value) null else downloadRepository.getQueuedDownloads().firstOrNull()
                if (next == null) {
                    completeIdleWaiters()
                    null
                } else {
                    scheduleDownload(next)
                }
            }
            if (job == null) {
                if (wakeSignal.receiveCatching().isClosed) return
                continue
            }
            job.start()
            job.join()
            mutex.withLock {
                if (active?.job === job) active = null
            }
        }
    }

    private fun scheduleDownload(record: ChapterDownloadRecord): Job {
        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                executeDownload(record)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                downloadRepository.markFailed(record.chapterId, error.toSourceFailure())
            }
        }
        active = ActiveDownload(record.chapterId, job)
        return job
    }

    private fun completeIdleWaiters() {
        idleWaiters.forEach { it.complete(Unit) }
        idleWaiters.clear()
    }

    private suspend fun executeDownload(record: ChapterDownloadRecord) {
        val media = libraryRepository.getMedia(record.mediaId)
            ?: error(getString(Res.string.download_missing_media))
        val chapter = libraryRepository.getChapter(record.chapterId)
            ?: error(getString(Res.string.download_missing_chapter))

        downloadRepository.updateProgress(
            chapterId = chapter.id,
            status = DownloadStatus.DOWNLOADING,
            totalPages = record.totalPages.takeIf { it > 0 } ?: chapter.pageCount,
            downloadedPages = record.downloadedPages,
        )

        val targetDir = chapterDir(media.sourceId, media.id, chapter.id)
        fileSystem.createDirectories(targetDir)

        if (media.mediaType == MediaType.NOVEL) {
            executeNovelDownload(media.sourceId, media.externalId, chapter.id, chapter.externalId, targetDir)
            return
        }

        val pages = recoveryUseCase {
            pluginManager.getSession(media.sourceId)
                .getComicPages(media.externalId, chapter.externalId)
        }
        if (pages.isEmpty()) {
            error(getString(Res.string.download_no_pages))
        }

        var totalBytes = 0L
        val existingPages = cache.comicPages(targetDir)
        var downloaded = existingPages.keys.count { it in pages.indices }
        downloadRepository.updateProgress(
            chapterId = chapter.id,
            status = DownloadStatus.DOWNLOADING,
            totalPages = pages.size,
            downloadedPages = downloaded,
        )

        val orderedPages = pages.sortedBy { it.index }
        orderedPages.forEachIndexed { idx, page ->
            val existingFile = existingPages[idx]
            if (existingFile != null) {
                totalBytes += fileSystem.metadata(existingFile).size ?: 0L
            } else {
                val req = page.image ?: recoveryUseCase {
                    pluginManager.getSession(media.sourceId)
                        .resolveComicPage(page, attempt = 0, lastError = null)
                }
                val path = cacheImage(req, targetDir, idx.toString().padStart(4, '0'))
                totalBytes += fileSystem.metadata(path).size ?: 0L
                downloaded++
                downloadRepository.updateProgress(chapter.id, DownloadStatus.DOWNLOADING, pages.size, downloaded)
            }
        }

        existingPages.filterKeys { it >= pages.size }.values.forEach { fileSystem.delete(it) }
        downloadRepository.markCompleted(
            chapterId = chapter.id,
            totalPages = pages.size,
            localDir = targetDir.toString(),
            sizeBytes = totalBytes,
        )
    }

    private suspend fun executeNovelDownload(
        sourceId: String,
        externalMediaId: String,
        chapterId: String,
        externalChapterId: String,
        targetDir: Path,
    ) {
        val normalize = localizedNovelContentNormalizer()
        val content = normalize(recoveryUseCase {
            pluginManager.getSession(sourceId).getNovelChapter(externalMediaId, externalChapterId)
        })
        val blocks = content.blocks.orEmpty()
        val imageCount = blocks.count { it is NovelBlock.Image }
        val totalParts = imageCount + 1
        val existing = cache.novelImages(targetDir)
        var downloaded = existing.keys.count { it in 0 until imageCount }
        downloadRepository.updateProgress(chapterId, DownloadStatus.DOWNLOADING, totalParts, downloaded)
        var totalBytes = 0L
        var imageIndex = 0
        val cachedBlocks = blocks.map { block ->
            if (block !is NovelBlock.Image) return@map block
            val index = imageIndex++
            val file = existing[index] ?: cacheImage(
                block.image, targetDir, "img_" + index.toString().padStart(3, '0'),
            ).also {
                downloaded++
                downloadRepository.updateProgress(chapterId, DownloadStatus.DOWNLOADING, totalParts, downloaded)
            }
            totalBytes += fileSystem.metadata(file).size ?: 0L
            val normalizedFile = file.toString().replace('\\', '/')
            val fileUrl = if (normalizedFile.startsWith("/")) "file://$normalizedFile" else "file:///$normalizedFile"
            block.copy(image = ImageRequest(url = fileUrl))
        }
        existing.filterKeys { it >= imageIndex }.values.forEach { fileSystem.delete(it) }
        val json = ContractJson.encodeToString(content.copy(blocks = cachedBlocks)).encodeToByteArray()
        writeAtomically(targetDir, "content.json", json)
        downloadRepository.markCompleted(chapterId, totalParts, targetDir.toString(), totalBytes + json.size)
    }

    private suspend fun cacheImage(request: ImageRequest, directory: Path, basename: String): Path {
        val (raw, mimeType) = decodeDataUriBytes(request.url) ?: networkClient.downloadBytesWithFallback(
            urls = (listOf(request.url) + request.fallbackUrls).distinct(),
            method = request.method,
            headers = request.headers,
        )
        val bytes = ImageTransformPipeline.process(raw, request.transforms)
        check(bytes.isNotEmpty()) { getString(Res.string.download_empty_image) }
        return writeAtomically(directory, "$basename.${detectExtension(bytes, mimeType, request.url)}", bytes)
    }

    private fun writeAtomically(directory: Path, filename: String, bytes: ByteArray): Path {
        val temporary = directory / "$filename.tmp"
        val destination = directory / filename
        fileSystem.write(temporary) { write(bytes) }
        fileSystem.atomicMove(temporary, destination)
        return destination
    }

    private fun chapterDir(sourceId: String, mediaId: String, chapterId: String): Path {
        return downloadRoot / sanitizeSegment(sourceId) / sanitizeSegment(mediaId) / sanitizeSegment(chapterId)
    }

    private fun sanitizeSegment(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "unknown" }

    private fun detectExtension(bytes: ByteArray, mimeType: String?, url: String): String {
        if (bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() &&
            bytes[11] == 'P'.code.toByte()
        ) {
            return "webp"
        }
        if (bytes.size >= 4 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte()
        ) {
            return "png"
        }
        if (bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()
        ) {
            return "jpg"
        }
        return when (mimeType?.lowercase()) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "image/avif" -> "avif"
            "image/jpeg", "image/jpg" -> "jpg"
            else -> url.substringBefore('?').substringAfterLast('.', "jpg")
                .lowercase()
                .takeIf { it in setOf("jpg", "jpeg", "png", "webp", "gif", "avif") } ?: "jpg"
        }
    }

    override fun close() {
        wakeSignal.close()
        scope.cancel()
    }
}
