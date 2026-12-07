package com.miori.shared.detail

import androidx.lifecycle.ViewModelStore
import com.miori.core.database.AppDatabase
import com.miori.core.database.DatabaseDriverFactory
import com.miori.core.database.PlatformDatabaseContext
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.PluginRepository
import com.miori.core.database.repository.ReadingStatsRepository
import com.miori.core.model.Chapter
import com.miori.core.model.MediaDetail
import com.miori.core.model.MediaType
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.webview.WebViewBroker
import com.miori.core.webview.WebViewTaskRequest
import com.miori.core.webview.WebViewTaskResult
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager
import com.miori.shared.download.ChapterDownloadManager
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okio.Path.Companion.toPath
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ComicDetailViewModelTest {
    @Test
    fun `defaults to intro tab, auto-adds to library when assigning category, toggles chapter view, and downloads next 5 unread`() = runBlocking {
        val tempDir = Files.createTempDirectory("miori-detail-vm-test-").toFile()
        val driver = DatabaseDriverFactory(PlatformDatabaseContext(tempDir.resolve("detail.db"))).createDriver()
        val database = AppDatabase(driver)
        val library = LibraryRepository(database)
        val downloads = DownloadRepository(database)
        val stats = ReadingStatsRepository(database)
        val pluginsRepo = PluginRepository(database)
        val network = ManagedNetworkClient(
            engine = MockEngine {
                respond(ByteArray(0), headers = headersOf(HttpHeaders.ContentType, "image/png"))
            },
        )
        val pluginManager = PluginManager(pluginsRepo, network)
        val recovery = ExecutePluginWithRecoveryUseCase(
            network,
            object : WebViewBroker {
                override suspend fun execute(request: WebViewTaskRequest) = WebViewTaskResult(cancelled = true)
            },
        )
        val downloadManager = ChapterDownloadManager(
            libraryRepository = library,
            downloadRepository = downloads,
            pluginManager = pluginManager,
            recoveryUseCase = recovery,
            networkClient = network,
            downloadRoot = tempDir.absolutePath.toPath() / "downloads",
        )

        val chapters = (1..8).map { i ->
            Chapter(id = "ch-$i", title = "第 $i 话", pageCount = 10)
        }
        val media = library.upsertRemoteMediaDetail(
            sourceId = "org.test.detail",
            detail = MediaDetail(
                id = "work-1",
                mediaType = MediaType.COMIC,
                title = "详情测试用例",
                chapters = chapters,
            ),
        )
        val dbChapters = library.getChapters(media.id)
        library.setChapterRead(dbChapters[0].id, isRead = true)
        val category = assertNotNull(library.createCategory("追漫"))

        val store = ViewModelStore()
        val vm = withContext(Dispatchers.Main) {
            ComicDetailViewModel(
                initialMediaId = media.id,
                initialSourceId = null,
                initialExternalId = null,
                initialMediaType = MediaType.COMIC,
                libraryRepository = library,
                downloadRepository = downloads,
                downloadManager = downloadManager,
                pluginManager = pluginManager,
                recoveryUseCase = recovery,
                readingStatsRepository = stats,
            ).also { store.put("detail", it) }
        }

        try {
            val loaded = withTimeout(5_000) {
                vm.state.first { it.media != null && it.allChapters.size == 8 }
            }
            assertEquals(DetailSectionTab.INTRO, loaded.selectedSection)
            assertEquals(ChapterViewMode.GRID, loaded.chapterViewMode)
            assertEquals(false, loaded.media?.inLibrary)

            // Toggle chapter view mode GRID -> LIST
            vm.onAction(ComicDetailAction.ToggleChapterViewMode)
            val listState = withTimeout(5_000) {
                vm.state.first { it.chapterViewMode == ChapterViewMode.LIST }
            }
            assertEquals(ChapterViewMode.LIST, listState.chapterViewMode)

            // Assigning a category while not in library automatically adds the work to library
            vm.onAction(ComicDetailAction.ToggleCategoryAssignment(category.id))
            val inLibState = withTimeout(5_000) {
                vm.state.first { it.media?.inLibrary == true && category.id in it.assignedCategoryIds }
            }
            assertTrue(inLibState.media?.inLibrary == true)
            assertTrue(category.id in inLibState.assignedCategoryIds)

            // Download next 5 unread skips ch-1 (read) and enqueues ch-2..ch-6
            vm.onAction(ComicDetailAction.DownloadNextUnread(5))
            withTimeout(5_000) {
                while (downloads.observeDownloadsByMedia(media.id).first().size < 5) {
                    delay(15)
                }
            }
            val queuedIds = downloads.observeDownloadsByMedia(media.id).first()
                .map { it.chapterId }
                .toSet()
            assertEquals(dbChapters.subList(1, 6).map { it.id }.toSet(), queuedIds)
        } finally {
            withContext(Dispatchers.Main) { store.clear() }
            downloadManager.close()
            pluginManager.closeAll()
            network.close()
            driver.close()
            tempDir.deleteRecursively()
        }
    }
}
