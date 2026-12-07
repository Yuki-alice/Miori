package com.miori.feature.browse.explore

import androidx.lifecycle.ViewModelStore
import com.miori.core.database.createInMemoryAppDatabase
import com.miori.core.database.repository.AppSettingsRepository
import com.miori.core.database.repository.ExploreChannelSubscription
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.CookieItem
import com.miori.core.model.SourceFailure
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.webview.WebViewBroker
import com.miori.core.webview.WebViewTaskRequest
import com.miori.core.webview.WebViewTaskResult
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ExploreNonIntrusiveChallengeTest {
    @Test
    fun `initial explore load does not launch WebView on challenge, and manual refresh solves it`() = runBlocking {
        val db = createInMemoryAppDatabase()
        val pluginRepo = PluginRepository(db)
        val settingsRepo = AppSettingsRepository(db)
        val network = ManagedNetworkClient()
        val manager = PluginManager(pluginRepo, network)
        var webViewCalls = 0
        val webView = object : WebViewBroker {
            override suspend fun execute(request: WebViewTaskRequest): WebViewTaskResult {
                webViewCalls++
                return WebViewTaskResult(
                    cookies = listOf(
                        CookieItem(
                            name = "cf_clearance",
                            value = "verified",
                            domain = "example.com",
                            path = "/",
                        ),
                    ),
                )
            }
        }
        val viewModels = ViewModelStore()
        Dispatchers.setMain(Dispatchers.Default)

        try {
            val source = manager.installFromScript(challengeSource())
            val subscription = ExploreChannelSubscription(
                sourceId = source.manifest.id,
                channelKey = "popular",
                channelTitle = "热门",
            )
            settingsRepo.update {
                it.copy(
                    exploreSubscriptions = listOf(subscription),
                    exploreSubscriptionsConfigured = true,
                )
            }

            val viewModel = ExploreViewModel(
                pluginRepository = pluginRepo,
                pluginManager = manager,
                recoveryUseCase = ExecutePluginWithRecoveryUseCase(network, webView),
                appSettingsRepository = settingsRepo,
            )
            viewModels.put("explore", viewModel)

            withTimeout(10_000) {
                val blocked = viewModel.state.first { state ->
                    val shelf = state.shelves.firstOrNull()
                    shelf != null && !shelf.isLoading
                }
                val blockedShelf = blocked.shelves.single()
                assertEquals(0, webViewCalls)
                assertEquals(SourceFailure.CHALLENGE_REQUIRED, blockedShelf.failure)
                assertNotNull(blockedShelf.error)
                assertTrue(blockedShelf.error!!.contains("安全验证"))
                assertTrue(blockedShelf.items.isEmpty())

                viewModel.onAction(ExploreAction.RefreshShelf(subscription, allowChallenge = true))
                val recovered = viewModel.state.first { state ->
                    val shelf = state.shelves.firstOrNull()
                    shelf != null && !shelf.isLoading && shelf.items.isNotEmpty()
                }
                val recoveredShelf = recovered.shelves.single()
                assertEquals(1, webViewCalls)
                assertNull(recoveredShelf.failure)
                assertNull(recoveredShelf.error)
                assertEquals(listOf("work-1"), recoveredShelf.items.map { it.id })
            }
        } finally {
            viewModels.clear()
            Dispatchers.resetMain()
            manager.closeAll()
            network.close()
        }
    }

    private fun challengeSource() = """
        let calls = 0;
        definePlugin({
          manifest: {
            id: "org.sample.challenge.explore",
            name: "Challenge Explore",
            version: "1.0.0",
            minAppVersion: "0.1.0",
            lang: "zh-CN",
            mediaTypes: ["comic"],
            capabilities: ["popular"]
          },
          async getPopular(ctx, req) {
            calls += 1;
            if (calls <= 2) {
              throw ctx.errors.challengeRequired("https://example.com/cf", "Cloudflare verification needed");
            }
            return {
              items: [{ id: "work-1", mediaType: "comic", title: "已通过验证的作品" }],
              hasNext: false
            };
          }
        });
    """.trimIndent()
}
