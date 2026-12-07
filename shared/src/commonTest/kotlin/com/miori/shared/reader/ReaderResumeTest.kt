package com.miori.shared.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import app.cash.sqldelight.db.SqlDriver
import com.miori.core.database.AppDatabase
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.NovelReadingMode
import com.miori.core.database.repository.PluginRepository
import com.miori.core.database.repository.ReadingMode
import com.miori.core.model.Chapter
import com.miori.core.model.MediaDetail
import com.miori.core.model.MediaType
import com.miori.core.model.NovelBlock
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.storage.LocalFileAccessor
import com.miori.core.storage.PlatformFileContext
import com.miori.core.webview.WebViewBroker
import com.miori.core.webview.WebViewTaskRequest
import com.miori.core.webview.WebViewTaskResult
import com.miori.feature.comic.local.ComicFileAccessor
import com.miori.feature.comic.reader.ComicReaderAction
import com.miori.feature.comic.reader.ComicReaderViewModel
import com.miori.feature.comic.reader.LocalChapterPageLoader
import com.miori.feature.comic.reader.ReaderPageItem
import com.miori.feature.novel.reader.NovelChapterLoader
import com.miori.feature.novel.reader.NovelReaderAction
import com.miori.feature.novel.reader.NovelReaderViewModel
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager
import com.miori.shared.download.ChapterDownloadManager
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okio.Path

internal interface ResumeTestStorage : AutoCloseable {
    val path: Path
    val fileContext: PlatformFileContext
    fun openDatabase(): SqlDriver
}
internal expect fun createResumeTestStorage(): ResumeTestStorage

@OptIn(ExperimentalAtomicApi::class)
class ReaderResumeTest {
    @Test
    fun comicResumesSavedPageAfterChapterChangeAndOfflineReopen() = runBlocking {
        createResumeTestStorage().use { storage ->
            val requests = AtomicInt(0)
            val (mediaId, first, second) = ReaderFixture(storage, requests, online = true).useFixture {
                val (mediaId, first, second) = install(MediaType.COMIC)
                download(mediaId, first)
                withReader({ ComicReaderViewModel(mediaId, second, library, comicLoader) }) { reader ->
                    val initial = reader.state.first { !it.isLoading }
                    assertIs<ReaderPageItem.RemoteDirect>(initial.pages.first())
                    onMain {
                        reader.onAction(ComicReaderAction.JumpToPage(4))
                        reader.onAction(ComicReaderAction.UpdateReadingMode(ReadingMode.WEBTOON))
                        reader.onAction(ComicReaderAction.JumpToPage(2))
                        reader.onAction(ComicReaderAction.PrevChapter)
                    }
                    val firstState = reader.state.first { !it.isLoading && it.currentChapter?.id == first }
                    assertIs<ReaderPageItem.Local>(firstState.pages.first())
                    onMain {
                        reader.onAction(ComicReaderAction.JumpToPage(3))
                        reader.onAction(ComicReaderAction.NextChapter)
                    }
                    val returned = reader.state.first { !it.isLoading && it.currentChapter?.id == second }
                    assertEquals(2, returned.currentPageIndex)
                    onMain { reader.onAction(ComicReaderAction.PrevChapter) }
                    reader.state.first { !it.isLoading && it.currentChapter?.id == first }
                    onMain {
                        reader.onAction(ComicReaderAction.JumpToPage(1))
                        reader.onAction(ComicReaderAction.PageChanged(0, chapterId = second))
                    }
                }
                awaitOffset(first, 1)
                Book(mediaId, first, second)
            }
            ReaderFixture(storage, requests, online = true).useFixture {
                assertEquals(first, library.observeLastReadChapterId(mediaId).first())
                withReader({ ComicReaderViewModel(mediaId, second, library, comicLoader) }) { reader ->
                    val reopened = reader.state.first { !it.isLoading }
                    assertEquals(2, reopened.currentPageIndex)
                    assertIs<ReaderPageItem.RemoteDirect>(reopened.pages.first())
                }
                library.getChapterForReading(second)
            }
            val onlineRequests = requests.load()
            assertTrue(onlineRequests > 0)
            ReaderFixture(storage, requests, online = false).useFixture {
                withReader({ ComicReaderViewModel(mediaId, first, library, comicLoader) }) { reader ->
                    val reopened = reader.state.first { !it.isLoading }
                    assertEquals(1, reopened.currentPageIndex)
                    assertIs<ReaderPageItem.Local>(reopened.pages.first())
                }
                assertEquals(2, library.getChapter(second)?.lastPageRead)
            }
            assertEquals(onlineRequests, requests.load())
        }
    }

    @Test
    fun novelResumesCharacterOffsetAfterModeChapterAndOfflineReopen() = runBlocking {
        createResumeTestStorage().use { storage ->
            val requests = AtomicInt(0)
            val (mediaId, first, second) = ReaderFixture(storage, requests, online = true).useFixture {
                val (mediaId, first, second) = install(MediaType.NOVEL)
                download(mediaId, first)
                withReader({ NovelReaderViewModel(mediaId, second, library, novelLoader) }) { reader ->
                    assertTrue(reader.state.first { !it.isLoading }.totalChars > 200)
                    onMain {
                        reader.onAction(NovelReaderAction.UpdateCharOffset(170))
                        reader.onAction(NovelReaderAction.UpdateReadingMode(NovelReadingMode.PAGED))
                        reader.onAction(NovelReaderAction.UpdateCharOffset(127))
                        reader.onAction(NovelReaderAction.PrevChapter)
                    }
                    reader.state.first { !it.isLoading && it.currentChapter?.id == first }
                    onMain {
                        reader.onAction(NovelReaderAction.UpdateCharOffset(87))
                        reader.onAction(NovelReaderAction.NextChapter)
                    }
                    assertEquals(127, reader.state.first { !it.isLoading && it.currentChapter?.id == second }.currentCharOffset)
                    onMain { reader.onAction(NovelReaderAction.PrevChapter) }
                    assertEquals(87, reader.state.first { !it.isLoading && it.currentChapter?.id == first }.currentCharOffset)
                    onMain {
                        reader.onAction(NovelReaderAction.UpdateCharOffset(119))
                        reader.onAction(NovelReaderAction.UpdateCharOffset(0, chapterId = second))
                    }
                }
                awaitOffset(first, 119)
                Book(mediaId, first, second)
            }
            ReaderFixture(storage, requests, online = true).useFixture {
                assertEquals(first, library.observeLastReadChapterId(mediaId).first())
                withReader({ NovelReaderViewModel(mediaId, second, library, novelLoader) }) { reader ->
                    val reopened = reader.state.first { !it.isLoading }
                    assertEquals(127, reopened.currentCharOffset)
                    assertTrue(reopened.blocks.isNotEmpty())
                }
                library.getChapterForReading(second)
            }
            val onlineRequests = requests.load()
            assertTrue(onlineRequests > 0)
            ReaderFixture(storage, requests, online = false).useFixture {
                withReader({ NovelReaderViewModel(mediaId, first, library, novelLoader) }) { reader ->
                    val reopened = reader.state.first { !it.isLoading }
                    assertEquals(119, reopened.currentCharOffset)
                    assertTrue(reopened.blocks.isNotEmpty())
                    assertTrue(reopened.blocks.filterIsInstance<NovelBlock.Image>().single().image.url.startsWith("file://"))
                }
                assertEquals(127, library.getChapter(second)?.lastPageRead)
            }
            assertEquals(onlineRequests, requests.load())
        }
    }

    private data class Book(val mediaId: String, val first: String, val second: String)

    private class ReaderFixture(storage: ResumeTestStorage, requests: AtomicInt, online: Boolean) {
        private val driver = storage.openDatabase()
        private val db = AppDatabase(driver)
        val library = LibraryRepository(db)
        private val downloads = DownloadRepository(db)
        private val network = ManagedNetworkClient(engine = MockEngine { request ->
            check(online) { "Offline resume requested ${request.url.encodedPath}" }
            val requestNumber = requests.addAndFetch(1)
            if (request.url.encodedPath.endsWith(".png")) {
                respond(byteArrayOf(1, 2, 3), headers = headersOf(HttpHeaders.ContentType, "image/png"))
            } else {
                respond("request $requestNumber")
            }
        })
        private val plugins = PluginManager(PluginRepository(db), network)
        private val recovery = ExecutePluginWithRecoveryUseCase(network, object : WebViewBroker {
            override suspend fun execute(request: WebViewTaskRequest) = WebViewTaskResult(cancelled = true)
        })
        private val files = LocalFileAccessor(storage.fileContext)
        val comicLoader = CompositeChapterPageLoader(
            LocalChapterPageLoader(ComicFileAccessor(storage.fileContext)), PluginChapterPageLoader(plugins, recovery), downloads,
        )
        val novelLoader = NovelChapterLoader(files, downloads, plugins, recovery)
        private val downloadManager = ChapterDownloadManager(
            library, downloads, plugins, recovery, network, storage.path / "downloads",
        )

        suspend fun install(type: MediaType): Book {
            plugins.installFromScript(SOURCE)
            val book = library.upsertRemoteMediaDetail(
                "org.test.resume",
                MediaDetail("test-book", type, "Resume fixture", chapters = listOf(
                    Chapter("first", "First", pageCount = 5),
                    Chapter("second", "Second", pageCount = 5),
                )),
            )
            val chapters = library.getChapters(book.id)
            return Book(book.id, chapters[0].id, chapters[1].id)
        }

        suspend fun download(mediaId: String, chapterId: String) {
            downloadManager.enqueueChapter(mediaId, chapterId)
            withTimeout(15_000) { downloadManager.awaitIdle() }
            assertEquals(DownloadStatus.COMPLETED, downloads.getDownload(chapterId)?.status)
        }

        suspend fun awaitOffset(chapterId: String, offset: Int) {
            withTimeout(5_000) {
                while (library.getChapter(chapterId)?.lastPageRead != offset) delay(10)
            }
        }

        suspend fun <T> useFixture(block: suspend ReaderFixture.() -> T): T = try {
            withTimeout(30_000) { block() }
        } finally {
            downloadManager.close()
            plugins.closeAll()
            network.close()
            driver.close()
        }
    }

    private suspend fun <T> onMain(block: () -> T): T = withContext(Dispatchers.Main) { block() }

    private suspend fun <V : ViewModel> withReader(factory: () -> V, block: suspend (V) -> Unit) {
        val store = ViewModelStore()
        val reader = onMain { factory().also { store.put("reader", it) } }
        try {
            block(reader)
        } finally {
            onMain { store.clear() }
        }
    }

    private companion object {
        val SOURCE = """
            definePlugin({
              manifest: {
                id: "org.test.resume", name: "Resume Source", version: "1.0.0",
                apiVersion: 1, minAppVersion: "0.1.0", lang: "en", mediaTypes: ["comic", "novel"],
                capabilities: []
              },
              async getComicPages(ctx) {
                await ctx.http.request({ url: "https://example.invalid/comic", cachePolicy: "no_cache" });
                return [0, 1, 2, 3, 4].map(index => ({
                  index, image: { url: "https://example.invalid/" + index + ".png" }
                }));
              },
              async getNovelChapter(ctx) {
                await ctx.http.request({ url: "https://example.invalid/novel", cachePolicy: "no_cache" });
                return { format: "html", html: "<p>" + "中英 mixed 🙂 paragraph ".repeat(32) +
                  "</p><img src='https://example.invalid/illustration.png' alt='Illustration'>" };
              }
            });
        """.trimIndent()
    }
}
