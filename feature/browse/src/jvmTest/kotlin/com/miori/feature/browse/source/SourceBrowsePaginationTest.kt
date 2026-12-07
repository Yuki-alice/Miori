package com.miori.feature.browse.source

import androidx.lifecycle.ViewModelStore
import com.miori.core.database.createInMemoryAppDatabase
import com.miori.core.database.repository.PluginRepository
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
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SourceBrowsePaginationTest {
    @Test
    fun retryContinuesTheSubmittedQueryAndRepeatedCursorPausesAutoPaging() = runTest {
        withSource { viewModel, _ ->
            val first = viewModel.state.first { !it.isLoading }
            assertEquals(listOf("orbit-1"), first.items.map { it.id })
            assertTrue(first.canAutoLoadNextPage)

            viewModel.onAction(SourceBrowseAction.SearchQueryChanged("unsent draft"))
            viewModel.onAction(SourceBrowseAction.LoadNextPage)

            val failed = viewModel.state.first { it.nextPageError != null }
            assertEquals(listOf("orbit-1"), failed.items.map { it.id })
            assertEquals("continuation", failed.nextCursor)
            assertTrue(failed.canLoadNextPage)
            assertFalse(failed.canAutoLoadNextPage)

            viewModel.onAction(SourceBrowseAction.LoadNextPage)
            val retried = viewModel.state.first { it.page == 2 && !it.isLoadingMore }
            assertEquals(listOf("orbit-1", "orbit-2"), retried.items.map { it.id })
            assertTrue(retried.canLoadNextPage)
            assertFalse(retried.canAutoLoadNextPage)
        }
    }

    @Test
    fun signInResumesTheFailedPageAndKeepsTheSubmittedQuery() = runTest {
        withSource(requireLogin = true) { viewModel, manager ->
            val first = viewModel.state.first { !it.isLoading }
            assertEquals(listOf("orbit-1"), first.items.map { it.id })

            viewModel.onAction(SourceBrowseAction.SearchQueryChanged("unsent draft"))
            viewModel.onAction(SourceBrowseAction.LoadNextPage)
            val failed = viewModel.state.first { it.nextPageFailure != null }
            assertEquals(SourceFailure.SIGN_IN_REQUIRED, failed.nextPageFailure)
            assertEquals(listOf("orbit-1"), failed.items.map { it.id })
            assertEquals("continuation", failed.nextCursor)

            viewModel.onAction(SourceBrowseAction.SetAuthDialog(true))
            val refreshed = manager.getSession(sourceId).login(emptyMap())
            assertTrue(refreshed.loggedIn)
            viewModel.onAction(SourceBrowseAction.AuthStateUpdated(refreshed))
            viewModel.onAction(SourceBrowseAction.SignedIn)

            val retried = viewModel.state.first { it.page == 2 && !it.isLoadingMore }
            assertEquals(listOf("orbit-1", "orbit-2"), retried.items.map { it.id })
            assertFalse(retried.showAuthDialog)
            assertNull(retried.nextPageFailure)
        }
    }

    private suspend fun TestScope.withSource(
        requireLogin: Boolean = false,
        verify: suspend (SourceBrowseViewModel, PluginManager) -> Unit,
    ) {
        val network = ManagedNetworkClient()
        val manager = PluginManager(PluginRepository(createInMemoryAppDatabase()), network)
        val webView = object : WebViewBroker {
            override suspend fun execute(request: WebViewTaskRequest) = WebViewTaskResult(cancelled = true)
        }
        val viewModels = ViewModelStore()
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        try {
            val source = manager.installFromScript(pagedSource(requireLogin))
            val viewModel = SourceBrowseViewModel(
                sourceId = source.manifest.id,
                initialQuery = "orbit",
                pluginManager = manager,
                recoveryUseCase = ExecutePluginWithRecoveryUseCase(network, webView),
            )
            viewModels.put("source", viewModel)
            verify(viewModel, manager)
        } finally {
            viewModels.clear()
            Dispatchers.resetMain()
            manager.closeAll()
            network.close()
        }
    }

    private val sourceId = "org.sample.paged.discovery"

    private fun pagedSource(requireLogin: Boolean) = """
        let failed = false;
        let signedIn = false;
        definePlugin({
          manifest: {
            id: "$sourceId",
            name: "Paged Discovery",
            version: "1.0.0",
            minAppVersion: "0.1.0",
            lang: "zh-CN",
            mediaTypes: ["comic"],
            capabilities: ["search"]
          },
          async login(ctx, payload) {
            signedIn = true;
            return { loggedIn: true };
          },
          async search(ctx, query, filters, request) {
            if (request.page === 2 && $requireLogin && !signedIn) {
              throw ctx.errors.authExpired();
            }
            if (request.page === 2 && !$requireLogin && !failed) {
              failed = true;
              throw new Error("Temporary failure");
            }
            const id = query + "-" + request.page;
            return {
              items: [{ id, mediaType: "comic", title: id }],
              hasNext: true,
              nextCursor: "continuation"
            };
          }
        });
    """.trimIndent()
}
