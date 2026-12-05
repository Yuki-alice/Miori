package com.miori.plugin.engine

import com.miori.core.model.CookieItem
import com.miori.core.model.PageRequest
import com.miori.core.network.ManagedNetworkClient
import com.miori.plugin.engine.bridge.ManagedHostHttpBridge
import com.miori.core.webview.WebViewBroker
import com.miori.core.webview.WebViewTaskRequest
import com.miori.core.webview.WebViewTaskResult
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ExecutePluginWithRecoveryTest {

    @Test
    fun `challenge response launches WebViewBroker, imports cookies, and replays call`() = runTest {
        val engine = MockEngine { request ->
            val cookieHeader = request.headers["Cookie"].orEmpty()
            if (cookieHeader.contains("cf_clearance=solved_token")) {
                respond(
                    content = """{"title":"Recovered Comic"}""",
                    status = HttpStatusCode.OK,
                )
            } else {
                respond(
                    content = "<html><title>Just a moment...</title><div>cf-browser-verification</div></html>",
                    status = HttpStatusCode.Forbidden,
                    headers = headersOf("cf-mitigated" to listOf("challenge")),
                )
            }
        }

        val networkClient = ManagedNetworkClient(engine = engine)
        val fakeBroker = object : WebViewBroker {
            override suspend fun execute(request: WebViewTaskRequest): WebViewTaskResult {
                return WebViewTaskResult(
                    cookies = listOf(
                        CookieItem(
                            name = "cf_clearance",
                            value = "solved_token",
                            domain = "cf.example.invalid",
                            path = "/",
                        ),
                    ),
                    finalUrl = request.url,
                    cancelled = false,
                )
            }
        }

        val script = """
            definePlugin({
              manifest: {
                id: "org.miori.recovery.test",
                name: "Recovery Test",
                version: "1.0.0",
                apiVersion: 1,
                minAppVersion: "0.1.0",
                lang: "en",
                mediaTypes: ["comic"],
                nsfw: false,
                baseUrls: ["https://cf.example.invalid"],
                capabilities: ["popular"]
              },
              async getPopular(ctx, req) {
                const res = await ctx.http.request({ url: "https://cf.example.invalid/popular?p=" + req.page });
                const data = JSON.parse(res.text);
                return {
                  items: [{ id: "1", mediaType: "comic", title: data.title }],
                  hasNext: false
                };
              },
              async getDetail() { return {}; }
            });
        """.trimIndent()

        val bridge = ManagedHostHttpBridge("org.miori.recovery.test", null, networkClient)
        val useCase = ExecutePluginWithRecoveryUseCase(networkClient, fakeBroker)

        QuickJsPluginSession.load(script, httpBridge = bridge).use { session ->
            val result = useCase { session.getPopular(PageRequest(1)) }
            assertEquals(1, result.items.size)
            assertEquals("Recovered Comic", result.items.first().title)
        }
        networkClient.close()
    }
}
