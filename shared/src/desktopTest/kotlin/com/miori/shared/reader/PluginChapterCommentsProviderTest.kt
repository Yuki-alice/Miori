package com.miori.shared.reader

import com.miori.core.database.createInMemoryAppDatabase
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.MediaType
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.webview.WebViewBroker
import com.miori.core.webview.WebViewTaskRequest
import com.miori.core.webview.WebViewTaskResult
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PluginChapterCommentsProviderTest {
    @Test
    fun titleCommentsFallbackUsesTheReadersMediaType() = runTest {
        val network = ManagedNetworkClient()
        val plugins = PluginManager(PluginRepository(createInMemoryAppDatabase()), network)
        val webView = object : WebViewBroker {
            override suspend fun execute(request: WebViewTaskRequest) = WebViewTaskResult(cancelled = true)
        }
        try {
            val source = plugins.installFromScript(sourceScript)
            val provider = PluginChapterCommentsProvider(plugins, ExecutePluginWithRecoveryUseCase(network, webView))

            suspend fun commentId(mediaType: MediaType) = provider.loadChapterComments(
                source.manifest.id, "work", "chapter", mediaType, page = 2,
            ).single().id

            assertEquals("comic-2", commentId(MediaType.COMIC))
            assertEquals("novel-2", commentId(MediaType.NOVEL))
        } finally {
            plugins.closeAll()
            network.close()
        }
    }

    private val sourceScript = """
        definePlugin({
          manifest: {
            id: "org.sample.title.comments",
            name: "Title Comments",
            version: "1.0.0",
            minAppVersion: "0.1.0",
            lang: "en",
            mediaTypes: ["comic", "novel"],
            capabilities: ["comments"]
          },
          async getComments(ctx, mediaId, mediaType, request) {
            return {
              items: [{ id: mediaType + "-" + request.page, author: "Sample", content: "A comment" }],
              hasNext: false
            };
          }
        });
    """.trimIndent()
}
