package com.miori.shared.download

import com.miori.core.database.repository.ChapterDownloadRecord
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.image.ImageTransformPipeline
import com.miori.core.image.decodeDataUriBytes
import com.miori.core.model.ContractJson
import com.miori.core.model.MediaType
import com.miori.core.model.NovelBlock
import com.miori.core.network.ManagedNetworkClient
import com.miori.feature.comic.local.platformOkioFileSystem
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.encodeToString
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okio.FileSystem
import okio.Path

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
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AutoCloseable {

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val wakeSignal = Channel<Unit>(Channel.CONFLATED)
    private val mutex = Mutex()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private var activeChapterId: String? = null
    private var activeJob: Job? = null
    private var idleWaiters = mutableListOf<CompletableDeferred<Unit>>()

    init {
        scope.launch {
            downloadRepository.resetInFlightDownloads()
            workerLoop()
        }
    }

    suspend fun enqueueChapter(mediaId: String, chapterId: String) {
        val chapter = libraryRepository.getChapter(chapterId) ?: return
        val existing = downloadRepository.getDownload(chapterId)
        if (existing?.status == DownloadStatus.COMPLETED && !existing.localDir.isNullOrBlank()) {
            return
        }
        downloadRepository.enqueueDownload(
            chapterId = chapterId,
            mediaId = mediaId,
            totalPages = chapter.pageCount,
        )
        wakeSignal.trySend(Unit)
    }

    suspend fun enqueueChapters(mediaId: String, chapterIds: List<String>) {
        for (chapterId in chapterIds) {
            enqueueChapter(mediaId, chapterId)
        }
    }

    suspend fun pauseQueue() {
        _isPaused.value = true
        mutex.withLock {
            activeJob?.cancel()
            activeJob = null
        }
        downloadRepository.resetInFlightDownloads()
    }

    fun resumeQueue() {
        _isPaused.value = false
        wakeSignal.trySend(Unit)
    }

    suspend fun cancelDownload(chapterId: String) {
        val toDeleteDir = downloadRepository.getDownload(chapterId)?.localDir
        mutex.withLock {
            if (activeChapterId == chapterId) {
                activeJob?.cancel()
                activeJob = null
            }
        }
        downloadRepository.deleteDownload(chapterId)
        toDeleteDir?.let { deleteDirectoryRecursively(downloadRoot.resolve(it)) }
        val media = downloadRepository.getDownload(chapterId)
        if (media == null) {
            // Also clean deterministic chapter folder if created before completion
            libraryRepository.getChapter(chapterId)?.let { ch ->
                libraryRepository.getMedia(ch.mediaId)?.let { m ->
                    deleteDirectoryRecursively(chapterDir(m.sourceId, m.id, ch.id))
                }
            }
        }
    }

    suspend fun deleteDownloadedChapter(chapterId: String) {
        cancelDownload(chapterId)
    }

    suspend fun clearAllDownloads() {
        mutex.withLock {
            activeJob?.cancel()
            activeJob = null
            activeChapterId = null
        }
        downloadRepository.deleteAllDownloads()
        deleteDirectoryRecursively(downloadRoot)
    }

    suspend fun awaitIdle() {
        val waiter = CompletableDeferred<Unit>()
        mutex.withLock {
            val hasPending = activeJob?.isActive == true ||
                (!_isPaused.value && downloadRepository.getQueuedDownloads().isNotEmpty())
            if (!hasPending) {
                waiter.complete(Unit)
            } else {
                idleWaiters.add(waiter)
            }
        }
        waiter.await()
    }

    private suspend fun workerLoop() {
        while (true) {
            if (_isPaused.value) {
                notifyIdleIfDone()
                if (wakeSignal.receiveCatching().isClosed) break
                continue
            }

            val next = downloadRepository.getQueuedDownloads().firstOrNull()
            if (next == null) {
                notifyIdleIfDone()
                if (wakeSignal.receiveCatching().isClosed) break
                continue
            }

            val job = scope.launch {
                runCatching {
                    executeDownload(next)
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    downloadRepository.markFailed(
                        chapterId = next.chapterId,
                        errorMessage = err.message ?: "下载失败",
                    )
                }
            }
            mutex.withLock {
                activeChapterId = next.chapterId
                activeJob = job
            }
            try {
                job.join()
            } finally {
                mutex.withLock {
                    if (activeJob === job) {
                        activeJob = null
                        activeChapterId = null
                    }
                }
            }
        }
    }

    private suspend fun notifyIdleIfDone() {
        val toComplete = mutex.withLock {
            val done = activeJob?.isActive != true &&
                (_isPaused.value || downloadRepository.getQueuedDownloads().isEmpty())
            if (done && idleWaiters.isNotEmpty()) {
                idleWaiters.toList().also { idleWaiters.clear() }
            } else {
                emptyList()
            }
        }
        toComplete.forEach { it.complete(Unit) }
    }

    private suspend fun executeDownload(record: ChapterDownloadRecord) {
        val media = libraryRepository.getMedia(record.mediaId)
            ?: error("找不到关联漫画记录")
        val chapter = libraryRepository.getChapter(record.chapterId)
            ?: error("找不到关联章节记录")

        downloadRepository.updateProgress(
            chapterId = chapter.id,
            status = DownloadStatus.DOWNLOADING,
            totalPages = chapter.pageCount,
            downloadedPages = 0,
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
            error("章节不包含任何可下载页面")
        }

        var totalBytes = 0L
        downloadRepository.updateProgress(
            chapterId = chapter.id,
            status = DownloadStatus.DOWNLOADING,
            totalPages = pages.size,
            downloadedPages = 0,
        )

        val orderedPages = pages.sortedBy { it.index }
        orderedPages.forEachIndexed { idx, page ->
            val existingFile = findExistingPageFile(targetDir, idx)
            if (existingFile != null) {
                totalBytes += fileSystem.metadata(existingFile).size ?: 0L
            } else {
                val req = page.image ?: recoveryUseCase {
                    pluginManager.getSession(media.sourceId)
                        .resolveComicPage(page, attempt = 0, lastError = null)
                }
                val (rawBytes, mimeType) = decodeDataUriBytes(req.url) ?: run {
                    val urls = (listOf(req.url) + req.fallbackUrls).distinct()
                    networkClient.downloadBytesWithFallback(
                        urls = urls,
                        method = req.method,
                        headers = req.headers,
                    )
                }
                val finalBytes = ImageTransformPipeline.process(rawBytes, req.transforms)
                val ext = detectExtension(finalBytes, mimeType, req.url)
                val paddedIndex = idx.toString().padStart(4, '0')
                val tmpPath = targetDir / "$paddedIndex.tmp"
                val finalPath = targetDir / "$paddedIndex.$ext"

                fileSystem.write(tmpPath) { write(finalBytes) }
                fileSystem.atomicMove(tmpPath, finalPath)
                totalBytes += finalBytes.size.toLong()
            }

            downloadRepository.updateProgress(
                chapterId = chapter.id,
                status = DownloadStatus.DOWNLOADING,
                totalPages = pages.size,
                downloadedPages = idx + 1,
            )
        }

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
        val rawContent = recoveryUseCase {
            pluginManager.getSession(sourceId).getNovelChapter(externalMediaId, externalChapterId)
        }
        var totalBytes = 0L
        var imgCounter = 0
        val rewrittenBlocks = rawContent.blocks?.map { block ->
            if (block is NovelBlock.Image) {
                val req = block.image
                val (rawImgBytes, mime) = decodeDataUriBytes(req.url) ?: networkClient.downloadBytesWithFallback(
                    urls = (listOf(req.url) + req.fallbackUrls).distinct(),
                    method = req.method,
                    headers = req.headers,
                )
                val finalImgBytes = ImageTransformPipeline.process(rawImgBytes, req.transforms)
                val ext = detectExtension(finalImgBytes, mime, req.url)
                val fileName = "img_${imgCounter.toString().padStart(3, '0')}.$ext"
                imgCounter++
                val tmpImg = targetDir / "$fileName.tmp"
                val finalImg = targetDir / fileName
                fileSystem.write(tmpImg) { write(finalImgBytes) }
                fileSystem.atomicMove(tmpImg, finalImg)
                totalBytes += finalImgBytes.size.toLong()
                block.copy(image = req.copy(url = "file://${finalImg.toString().replace('\\', '/')}"))
            } else {
                block
            }
        }
        val finalContent = rawContent.copy(blocks = rewrittenBlocks)
        val jsonBytes = ContractJson.encodeToString(finalContent).encodeToByteArray()
        val tmpJson = targetDir / "content.json.tmp"
        val finalJson = targetDir / "content.json"
        fileSystem.write(tmpJson) { write(jsonBytes) }
        fileSystem.atomicMove(tmpJson, finalJson)
        totalBytes += jsonBytes.size.toLong()

        downloadRepository.markCompleted(
            chapterId = chapterId,
            totalPages = 1,
            localDir = targetDir.toString(),
            sizeBytes = totalBytes,
        )
    }

    private fun chapterDir(sourceId: String, mediaId: String, chapterId: String): Path {
        return downloadRoot / sanitizeSegment(sourceId) / sanitizeSegment(mediaId) / sanitizeSegment(chapterId)
    }

    private fun sanitizeSegment(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "unknown" }

    private fun findExistingPageFile(dir: Path, idx: Int): Path? {
        val prefix = idx.toString().padStart(4, '0') + "."
        if (!fileSystem.exists(dir)) return null
        return fileSystem.list(dir).firstOrNull { path ->
            path.name.startsWith(prefix) && !path.name.endsWith(".tmp")
        }
    }

    private fun deleteDirectoryRecursively(path: Path) {
        if (!fileSystem.exists(path)) return
        try {
            fileSystem.deleteRecursively(path, mustExist = false)
        } catch (_: Throwable) {
        }
    }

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
