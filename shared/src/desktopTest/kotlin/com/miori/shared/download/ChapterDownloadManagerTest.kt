package com.miori.shared.download

import com.miori.core.database.createInMemoryAppDatabase
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.Chapter
import com.miori.core.model.MediaDetail
import com.miori.core.model.MediaType
import com.miori.core.model.SourceFailure
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.storage.PlatformFileContext
import com.miori.core.webview.WebViewBroker
import com.miori.core.webview.WebViewTaskRequest
import com.miori.core.webview.WebViewTaskResult
import com.miori.feature.comic.local.ComicFileAccessor
import com.miori.feature.comic.reader.LocalChapterPageLoader
import com.miori.feature.comic.reader.ReaderPageItem
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager
import com.miori.shared.reader.CompositeChapterPageLoader
import com.miori.shared.reader.PluginChapterPageLoader
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath

class ChapterDownloadManagerTest {
    @Test
    fun `pausing preserves completed pages and cancellation removes a partial download`() = runTest {
        val db = createInMemoryAppDatabase()
        val library = LibraryRepository(db)
        val downloads = DownloadRepository(db)
        val firstPage = byteArrayOf(1, 2, 3)
        val firstPageRequests = AtomicInteger()
        val secondStarted = Channel<Unit>(Channel.UNLIMITED)
        val network = ManagedNetworkClient(engine = MockEngine { request ->
            if (request.url.encodedPath == "/second.png") {
                secondStarted.send(Unit)
                awaitCancellation()
            }
            firstPageRequests.incrementAndGet()
            respond(firstPage, headers = headersOf(HttpHeaders.ContentType, "image/png"))
        })
        val plugins = PluginManager(PluginRepository(db), network)
        val recovery = ExecutePluginWithRecoveryUseCase(network, object : WebViewBroker {
            override suspend fun execute(request: WebViewTaskRequest) = WebViewTaskResult(cancelled = true)
        })
        val root = Files.createTempDirectory("download_pause").toString().toPath()
        fun createManager() = ChapterDownloadManager(library, downloads, plugins, recovery, network, root)
        var manager = createManager()
        try {
            plugins.installFromScript(
                """
                definePlugin({
                  manifest: {
                    id: "org.test.pause", name: "Pause fixture", version: "1.0.0",
                    apiVersion: 1, minAppVersion: "0.1.0", lang: "en", mediaTypes: ["comic"], capabilities: []
                  },
                  async getComicPages() {
                    return ["first", "second"].map((page, index) => ({
                      index, image: { url: "https://example.invalid/" + page + ".png" }
                    }));
                  }
                });
                """.trimIndent(),
            )
            val media = library.upsertRemoteMediaDetail(
                "org.test.pause",
                MediaDetail("book", MediaType.COMIC, "Pause fixture", chapters = listOf(Chapter("chapter", "Chapter"))),
            )
            val chapter = library.getChapters(media.id).single()
            manager.enqueueChapter(media.id, chapter.id)
            secondStarted.receive()
            manager.pauseQueue()
            manager.awaitIdle()
            val paused = downloads.getDownload(chapter.id)
            assertEquals(DownloadStatus.PAUSED, paused?.status)
            assertEquals(1, paused?.downloadedPages)
            assertTrue(FileSystem.SYSTEM.exists(root / media.sourceId / media.id / chapter.id / "0000.png"))

            manager.close()
            manager = createManager()
            manager.awaitIdle()
            assertTrue(manager.isPaused.value)
            assertEquals(DownloadStatus.PAUSED, downloads.getDownload(chapter.id)?.status)

            manager.resumeQueue()
            secondStarted.receive()
            assertEquals(1, downloads.getDownload(chapter.id)?.downloadedPages)
            assertEquals(1, firstPageRequests.get())
            manager.cancelDownload(chapter.id)
            manager.awaitIdle()
            assertNull(downloads.getDownload(chapter.id))
            assertFalse(FileSystem.SYSTEM.exists(root / media.sourceId / media.id / chapter.id))
        } finally {
            manager.close()
            plugins.closeAll()
            network.close()
            FileSystem.SYSTEM.deleteRecursively(root, mustExist = false)
        }
    }

    @Test
    fun `downloads direct lazy and transformed pages atomically and reads back offline`() = runTest {
        val db = createInMemoryAppDatabase()
        val library = LibraryRepository(db)
        val downloads = DownloadRepository(db)
        val pluginRepo = PluginRepository(db)

        val rawPage1 = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3,
        )
        // XOR key 0x5A encoded payload for page 2
        val plainPage2 = byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 9, 8, 7, 6,
        )
        val xorKey = byteArrayOf(0x5A)
        val encryptedPage2 = ByteArray(plainPage2.size) { i ->
            (plainPage2[i].toInt() xor xorKey[i % xorKey.size].toInt()).toByte()
        }

        val firstPageRequests = AtomicInteger()
        val mockEngine = MockEngine { req ->
            when (req.url.encodedPath) {
                "/p1.png" -> {
                    firstPageRequests.incrementAndGet()
                    respond(rawPage1, headers = headersOf(HttpHeaders.ContentType, "image/png"))
                }
                "/p2.bin" -> respond(
                    content = encryptedPage2,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/octet-stream"),
                )
                else -> respond("missing", HttpStatusCode.NotFound)
            }
        }
        val network = ManagedNetworkClient(engine = mockEngine)
        val webView = object : WebViewBroker {
            override suspend fun execute(request: WebViewTaskRequest) = WebViewTaskResult(cancelled = true)
        }
        val pluginManager = PluginManager(pluginRepo, network)
        val recovery = ExecutePluginWithRecoveryUseCase(network, webView)

        val script = """
            definePlugin({
              manifest: {
                id: "org.test.dl",
                name: "DL Source",
                version: "1.0.0",
                apiVersion: 1,
                minAppVersion: "0.1.0",
                lang: "zh-CN",
                mediaTypes: ["comic"],
                capabilities: ["popular", "lazy_page_resolve"]
              },
              async getComicPages() {
                return [
                  { index: 1, pageRef: "lazy-p2" },
                  { index: 0, image: { url: "https://cdn.invalid/p1.png" } }
                ];
              },
              async resolveComicPage() {
                return {
                  url: "https://cdn.invalid/p2.bin",
                  transforms: [{ type: "xor_decrypt", keyHex: "5a" }]
                };
              }
            });
        """.trimIndent()

        val tempRoot = Files.createTempDirectory("dl_test_").toAbsolutePath().toString().toPath()
        val manager = ChapterDownloadManager(
            libraryRepository = library,
            downloadRepository = downloads,
            pluginManager = pluginManager,
            recoveryUseCase = recovery,
            networkClient = network,
            downloadRoot = tempRoot,
            fileSystem = FileSystem.SYSTEM,
        )

        try {
            pluginManager.installFromScript(script)
            val saved = library.upsertRemoteMediaDetail(
                sourceId = "org.test.dl",
                detail = MediaDetail(
                    id = "m-dl",
                    mediaType = MediaType.COMIC,
                    title = "Cacheable Comic",
                    chapters = listOf(Chapter(id = "ch-1", title = "第 1 话", pageCount = 2)),
                ),
            )
            val chapter = library.getChapters(saved.id).first()

            manager.enqueueChapter(saved.id, chapter.id)
            manager.awaitIdle()

            val record = downloads.getDownload(chapter.id)
            assertEquals(DownloadStatus.COMPLETED, record?.status)
            assertEquals(2, record?.downloadedPages)
            assertEquals((rawPage1.size + plainPage2.size).toLong(), record?.sizeBytes)

            val localDir = record!!.localDir!!.toPath()
            val files = FileSystem.SYSTEM.list(localDir).sortedBy { it.name }
            assertEquals(listOf("0000.png", "0001.jpg"), files.map { it.name })
            assertContentEquals(rawPage1, FileSystem.SYSTEM.read(files[0]) { readByteArray() })
            assertContentEquals(plainPage2, FileSystem.SYSTEM.read(files[1]) { readByteArray() })

            // Verify CompositeChapterPageLoader reads directly from cached local files offline
            val compositeLoader = CompositeChapterPageLoader(
                localLoader = LocalChapterPageLoader(ComicFileAccessor(PlatformFileContext())),
                pluginLoader = PluginChapterPageLoader(pluginManager, recovery),
                downloadRepository = downloads,
                fileSystem = FileSystem.SYSTEM,
            )
            val loadedPages = compositeLoader.loadPages(saved, chapter)
            assertEquals(2, loadedPages.size)
            assertTrue(loadedPages.all { it is ReaderPageItem.Local })

            FileSystem.SYSTEM.delete(files[1])
            val fallback = compositeLoader.loadPages(saved, chapter)
            assertEquals(2, fallback.size)
            assertIs<ReaderPageItem.RemoteDirect>(fallback.first())
            assertEquals(DownloadStatus.FAILED, downloads.getDownload(chapter.id)?.status)
            assertEquals(SourceFailure.CACHE_MISSING, downloads.getDownload(chapter.id)?.failure)

            manager.enqueueChapter(saved.id, chapter.id)
            manager.awaitIdle()
            assertEquals(DownloadStatus.COMPLETED, downloads.getDownload(chapter.id)?.status)
            assertContentEquals(plainPage2, FileSystem.SYSTEM.read(files[1]) { readByteArray() })
            assertEquals(1, firstPageRequests.get())

            // Deleting chapter clears disk & DB
            manager.deleteDownloadedChapter(chapter.id)
            assertNull(downloads.getDownload(chapter.id))
            assertFalse(FileSystem.SYSTEM.exists(localDir))
        } finally {
            manager.close()
            pluginManager.closeAll()
            runCatching { FileSystem.SYSTEM.deleteRecursively(tempRoot, mustExist = false) }
        }
    }
}
