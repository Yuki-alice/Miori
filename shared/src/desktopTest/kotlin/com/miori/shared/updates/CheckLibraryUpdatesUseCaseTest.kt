package com.miori.shared.updates

import com.miori.core.database.createInMemoryAppDatabase
import com.miori.core.database.repository.AppSettingsRepository
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.Chapter
import com.miori.core.model.MediaDetail
import com.miori.core.model.MediaType
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.storage.PlatformFileContext
import com.miori.core.webview.WebViewBroker
import com.miori.core.webview.WebViewTaskRequest
import com.miori.core.webview.WebViewTaskResult
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager
import com.miori.shared.download.ChapterDownloadManager
import com.miori.shared.download.NetworkConnectivityChecker
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath

class CheckLibraryUpdatesUseCaseTest {

    @Test
    fun `discovers newly added remote chapters and populates update timeline`() = runTest {
        val db = createInMemoryAppDatabase()
        val library = LibraryRepository(db)
        val pluginRepo = PluginRepository(db)
        val network = ManagedNetworkClient(engine = MockEngine { respond("", HttpStatusCode.OK) })
        val webView = object : WebViewBroker {
            override suspend fun execute(request: WebViewTaskRequest) = WebViewTaskResult(cancelled = true)
        }
        val pluginManager = PluginManager(pluginRepo, network)
        val recovery = ExecutePluginWithRecoveryUseCase(network, webView)

        val script = """
            definePlugin({
              manifest: {
                id: "org.test.updater",
                name: "Updater Source",
                version: "1.0.0",
                apiVersion: 1,
                minAppVersion: "0.1.0",
                lang: "zh-CN",
                mediaTypes: ["comic"],
                capabilities: ["popular"]
              },
              async getDetail(ctx, id) {
                return {
                  id,
                  mediaType: "comic",
                  title: "Star Chronicle",
                  chapters: [
                    { id: "c1", title: "第 1 话", number: 1 },
                    { id: "c2", title: "第 2 话", number: 2 },
                    { id: "c3", title: "第 3 话 新上线", number: 3 }
                  ]
                };
              }
            });
        """.trimIndent()

        try {
            pluginManager.installFromScript(script)
            val saved = library.upsertRemoteMediaDetail(
                sourceId = "org.test.updater",
                detail = MediaDetail(
                    id = "s-1",
                    mediaType = MediaType.COMIC,
                    title = "Star Chronicle",
                    chapters = listOf(
                        Chapter(id = "c1", title = "第 1 话", number = 1.0),
                        Chapter(id = "c2", title = "第 2 话", number = 2.0),
                    ),
                ),
            )
            library.setInLibrary(saved.id, true)

            val useCase = CheckLibraryUpdatesUseCase(
                libraryRepository = library,
                pluginManager = pluginManager,
                recoveryUseCase = recovery,
            )
            val progressEvents = mutableListOf<LibraryUpdateProgress>()
            val summary = useCase.execute { progressEvents += it }

            assertEquals(1, summary.checkedCount)
            assertEquals(1, summary.newChaptersCount)
            assertTrue(summary.failures.isEmpty())
            assertTrue(progressEvents.isNotEmpty())

            val timeline = library.observeUpdateTimeline().first()
            assertEquals(3, timeline.size)
            assertEquals("第 3 话 新上线", timeline.first().chapterTitle)
        } finally {
            pluginManager.closeAll()
        }
    }

    @Test
    fun `auto downloads newly discovered chapters when setting enabled`() = runTest {
        val db = createInMemoryAppDatabase()
        val library = LibraryRepository(db)
        val downloadRepo = DownloadRepository(db)
        val settingsRepo = AppSettingsRepository(db)
        settingsRepo.update { it.copy(autoDownloadOnUpdate = true, autoDownloadWifiOnly = true) }

        val pluginRepo = PluginRepository(db)
        val network = ManagedNetworkClient(engine = MockEngine { respond("", HttpStatusCode.OK) })
        val webView = object : WebViewBroker {
            override suspend fun execute(request: WebViewTaskRequest) = WebViewTaskResult(cancelled = true)
        }
        val pluginManager = PluginManager(pluginRepo, network)
        val recovery = ExecutePluginWithRecoveryUseCase(network, webView)
        val cacheDir = Files.createTempDirectory("auto_dl_test").toFile()
        val downloadManager = ChapterDownloadManager(
            libraryRepository = library,
            downloadRepository = downloadRepo,
            pluginManager = pluginManager,
            recoveryUseCase = recovery,
            networkClient = network,
            downloadRoot = cacheDir.absolutePath.toPath(),
        )
        downloadManager.pauseQueue()

        val script = """
            definePlugin({
              manifest: {
                id: "org.test.autoupdate",
                name: "Auto Updater",
                version: "1.0.0",
                apiVersion: 1,
                minAppVersion: "0.1.0",
                lang: "zh-CN",
                mediaTypes: ["comic"],
                capabilities: ["popular"]
              },
              async getDetail(ctx, id) {
                return {
                  id,
                  mediaType: "comic",
                  title: "Star Chronicle",
                  chapters: [
                    { id: "c1", title: "第 1 话", number: 1 },
                    { id: "c2", title: "第 2 话 新话", number: 2 }
                  ]
                };
              }
            });
        """.trimIndent()

        try {
            pluginManager.installFromScript(script)
            val saved = library.upsertRemoteMediaDetail(
                sourceId = "org.test.autoupdate",
                detail = MediaDetail(
                    id = "s-auto",
                    mediaType = MediaType.COMIC,
                    title = "Star Chronicle",
                    chapters = listOf(Chapter(id = "c1", title = "第 1 话", number = 1.0)),
                ),
            )
            library.setInLibrary(saved.id, true)

            val useCase = CheckLibraryUpdatesUseCase(
                libraryRepository = library,
                pluginManager = pluginManager,
                recoveryUseCase = recovery,
                appSettingsRepository = settingsRepo,
                downloadManager = downloadManager,
                connectivityChecker = NetworkConnectivityChecker(PlatformFileContext()),
            )
            val summary = useCase.execute()
            assertEquals(1, summary.newChaptersCount)
            assertEquals(1, summary.autoQueuedCount)
            assertEquals(DownloadStatus.PAUSED, downloadRepo.getAllDownloads().single().status)
        } finally {
            downloadManager.close()
            pluginManager.closeAll()
            cacheDir.deleteRecursively()
        }
    }
}
