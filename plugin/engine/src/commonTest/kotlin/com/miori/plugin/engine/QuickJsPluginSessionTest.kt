package com.miori.plugin.engine

import com.miori.core.model.CookieItem
import com.miori.core.model.HttpRequestOptions
import com.miori.core.model.HttpResponse
import com.miori.core.model.ImageTransform
import com.miori.core.model.MediaType
import com.miori.core.model.PluginException
import com.miori.core.model.PageRequest
import com.miori.core.model.PluginErrorCode
import com.miori.plugin.engine.bridge.HostHttpBridge
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class QuickJsPluginSessionTest {

    private open class FakeHttpBridge : HostHttpBridge {
        override suspend fun request(options: HttpRequestOptions): HttpResponse {
            return HttpResponse(
                status = 200,
                finalUrl = options.url,
                headers = mapOf("content-type" to "text/html"),
                text = """
                    <html><body>
                      <article class="card" data-id="m-001">
                        <a href="/comic/m-001">Miori Demo Comic</a>
                      </article>
                    </body></html>
                """.trimIndent(),
            )
        }

        override suspend fun getCookies(url: String): List<CookieItem> = emptyList()
        override suspend fun setCookies(url: String, cookies: List<CookieItem>) = Unit
        override suspend fun clearCookies(domain: String?) = Unit
    }

    @Test
    fun `failed plugin calls diagnose HTTP status while handled responses stay available`() = runTest {
        val bridge = object : FakeHttpBridge() {
            override suspend fun request(options: HttpRequestOptions): HttpResponse {
                val status = options.url.substringAfterLast('/').toInt()
                return HttpResponse(status, options.url, mapOf("Retry-After" to "12"), "private fixture payload")
            }
        }
        val script = """
            definePlugin({
              manifest: {
                id: "org.test.failures", name: "Failure fixture", version: "1.0.0",
                apiVersion: 1, minAppVersion: "0.1.0", lang: "en", mediaTypes: ["comic"], capabilities: ["popular"]
              },
              async getPopular(ctx, request) {
                const response = await ctx.http.request({url: "https://example.invalid/" + request.page});
                if (response.status === 404) return {items: [], hasNext: false};
                throw new Error(response.text);
              }
            });
        """.trimIndent()

        QuickJsPluginSession.load(script, httpBridge = bridge).use { session ->
            val expected = mapOf(
                401 to "AUTH_EXPIRED",
                429 to "RATE_LIMITED",
                503 to "SOURCE_UNAVAILABLE",
            )
            for ((status, code) in expected) {
                val error = assertFailsWith<PluginException> { session.getPopular(PageRequest(page = status)) }
                assertEquals(code, error.code.name)
                assertEquals(if (status == 429) 12_000L else null, error.retryAfterMs)
                assertTrue("private fixture payload" !in error.message)
            }
            assertTrue(session.getPopular(PageRequest(page = 404)).items.isEmpty())
        }
    }

    @Test
    fun `loads demo plugin and executes http, html, crypto, and contract models`() = runTest {
        val script = """
            definePlugin({
              manifest: {
                id: "org.miori.mock",
                name: "Mock Source",
                version: "1.0.0",
                apiVersion: 1,
                minAppVersion: "0.1.0",
                lang: "zh-CN",
                mediaTypes: ["comic", "novel"],
                nsfw: false,
                baseUrls: ["https://example.invalid"],
                capabilities: ["popular", "search", "comments"]
              },
              async getPopular(ctx, req) {
                const res = await ctx.http.request({ url: "https://example.invalid/popular?p=" + req.page });
                const doc = ctx.html.parse(res.text, "https://example.invalid");
                const card = doc.selectFirst("article.card");
                const link = card.selectFirst("a");
                const sig = ctx.crypto.md5Hex("miori-check");
                const encrypted = ctx.crypto.aesEncrypt({
                  mode: "ECB",
                  padding: "PKCS7",
                  data: "hello-miori",
                  key: "1234567890123456",
                  outputEncoding: "base64"
                });
                const decrypted = ctx.crypto.aesDecrypt({
                  mode: "ECB",
                  padding: "PKCS7",
                  data: encrypted,
                  dataEncoding: "base64",
                  key: "1234567890123456",
                  outputEncoding: "utf8"
                });
                ctx.log.info("AES roundtrip: " + decrypted + " / md5=" + sig);
                return {
                  items: [{
                    id: card.attr("data-id"),
                    mediaType: "comic",
                    title: link.text + " [" + decrypted + "]",
                    badge: sig.slice(0, 6)
                  }],
                  hasNext: false
                };
              },
              async getDetail(ctx, mediaId, mediaType) {
                return {
                  id: mediaId,
                  mediaType: mediaType,
                  title: "Miori Demo Comic",
                  tagGroups: { genre: ["Sci-Fi", "Action"] },
                  chapters: [
                    { id: "ch-1", title: "Chapter 1", group: "Main", number: 1 }
                  ]
                };
              },
              async getComicPages(ctx, mediaId, chapterId) {
                return [{
                  index: 0,
                  image: {
                    url: "https://cdn.example.invalid/1.webp",
                    transforms: [
                      { type: "vertical_tile_reverse", slices: 10, remainderMode: "bottom_to_first" }
                    ]
                  }
                }];
              }
            });
        """.trimIndent()

        QuickJsPluginSession.load(script, httpBridge = FakeHttpBridge()).use { session ->
            assertEquals("org.miori.mock", session.manifest.id)
            val popular = session.getPopular(PageRequest(page = 1))
            assertEquals(1, popular.items.size)
            assertTrue(popular.items.first().title.contains("hello-miori"))

            val detail = session.getDetail("m-001", MediaType.COMIC)
            assertEquals("Main", detail.chapters.first().group)

            val pages = session.getComicPages("m-001", "ch-1")
            assertIs<ImageTransform.VerticalTileReverse>(pages.first().image?.transforms?.first())
        }
    }

    @Test
    fun `maps challengeRequired error cleanly to MioriPluginException`() = runTest {
        val script = """
            definePlugin({
              manifest: {
                id: "org.miori.cf",
                name: "CF Test",
                version: "1.0.0",
                apiVersion: 1,
                minAppVersion: "0.1.0",
                lang: "en",
                mediaTypes: ["comic"],
                nsfw: false,
                baseUrls: ["https://example.invalid"],
                capabilities: ["popular"]
              },
              async getPopular(ctx) {
                throw ctx.errors.challengeRequired("https://example.invalid/challenge", "CF Turnstile");
              },
              async getDetail() { return {}; }
            });
        """.trimIndent()

        QuickJsPluginSession.load(script, httpBridge = FakeHttpBridge()).use { session ->
            val ex = assertFailsWith<PluginException> {
                session.getPopular()
            }
            assertEquals(PluginErrorCode.CHALLENGE_REQUIRED, ex.code)
            assertEquals("https://example.invalid/challenge", ex.challengeUrl)
        }
    }

    @Test
    fun `preserves table context when selecting td inside extracted tr nodes`() = runTest {
        val script = """
            definePlugin({
              manifest: {
                id: "org.miori.table.test",
                name: "Table Select Test",
                version: "1.0.0",
                apiVersion: 1,
                minAppVersion: "0.1.0",
                lang: "en",
                mediaTypes: ["comic"],
                nsfw: false,
                baseUrls: ["https://example.invalid"],
                capabilities: ["popular"]
              },
              async getPopular(ctx) {
                const tableHtml = '<table class="itg"><tr><td class="gl3c"><a href="/g/101/abc/"><div class="glink">Gallery One</div></a></td></tr></table>';
                const doc = ctx.html.parse(tableHtml, "https://example.invalid");
                const items = doc.select("table.itg tr").map((tr) => {
                  const a = tr.selectFirst("td.gl3c a");
                  const t = tr.selectFirst(".glink");
                  return { id: a.absUrl("href"), mediaType: "comic", title: t.text };
                });
                return { items, hasNext: false };
              },
              async getDetail() { return {}; }
            });
        """.trimIndent()

        QuickJsPluginSession.load(script, httpBridge = FakeHttpBridge()).use { session ->
            val popular = session.getPopular(PageRequest(page = 1))
            assertEquals(1, popular.items.size)
            assertEquals("https://example.invalid/g/101/abc/", popular.items.first().id)
            assertEquals("Gallery One", popular.items.first().title)
        }
    }
}
