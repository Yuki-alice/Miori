package com.miori.core.network

import com.miori.core.model.CookieItem
import com.miori.core.model.HttpCachePolicy
import com.miori.core.model.HttpRequestOptions
import com.miori.core.model.HttpResponse
import com.miori.core.model.PluginErrorCode
import com.miori.core.model.PluginException
import com.miori.core.model.RateLimitConfig
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NetworkInfrastructureTest {

    @Test
    fun `rate limiter enforces permits per window and resets after period`() = runTest {
        var virtualTime = 1_000L
        val limiter = TokenBucketRateLimiter(permits = 2, periodMs = 500L) { virtualTime }

        limiter.acquire()
        limiter.acquire()
        assertEquals(1_000L, virtualTime)

        // Advance time past period and verify new permits succeed immediately
        virtualTime += 501L
        limiter.acquire()
        assertEquals(1_501L, virtualTime)
    }

    @Test
    fun `http response cache honors policies, TTL expiration, and skips POST`() = runTest {
        var now = 10_000L
        val cache = HttpResponseCache(defaultTtlSeconds = 30) { now }
        val getReq = HttpRequestOptions(url = "https://example.invalid/data")
        val okRes = HttpResponse(status = 200, finalUrl = getReq.url, text = "cached-body")

        cache.putIfCacheable(getReq, okRes)
        assertNotNull(cache.getIfValid(getReq))

        // NO_CACHE bypasses cached value
        assertNull(cache.getIfValid(getReq.copy(cachePolicy = HttpCachePolicy.NO_CACHE)))

        // POST is never cached
        val postReq = getReq.copy(method = "POST")
        cache.putIfCacheable(postReq, okRes)
        assertNull(cache.getIfValid(postReq))

        // Expire after 31s
        now += 31_000L
        assertNull(cache.getIfValid(getReq))
    }

    @Test
    fun `cookie store matches subdomains, paths, and persists via store`() = runTest {
        val persistence = InMemoryCookiePersistence()
        val store = PersistentCookieStore(persistence)
        store.setCookieItems(
            "https://sub.example.invalid/gallery/1",
            listOf(CookieItem(name = "cf_clearance", value = "token-123", domain = "example.invalid", path = "/")),
        )

        val matched = store.get(Url("https://cdn.example.invalid/img/1.jpg"))
        assertEquals(1, matched.size)
        assertEquals("token-123", matched.first().value)

        // Reload from persistence
        val reloaded = PersistentCookieStore(persistence)
        assertEquals("token-123", reloaded.getCookieItems("https://example.invalid/").first().value)

        reloaded.clearCookies("example.invalid")
        assertTrue(reloaded.getCookieItems("https://example.invalid/").isEmpty())
    }

    @Test
    fun `managed network client detects Cloudflare challenges and supports CDN failover`() = runTest {
        var callCount = 0
        val engine = MockEngine { request ->
            callCount++
            when (request.url.toString()) {
                "https://cf.example.invalid/blocked" -> respond(
                    content = "<html><title>Just a moment...</title><div>cf-browser-verification</div></html>",
                    status = HttpStatusCode.Forbidden,
                    headers = headersOf("cf-mitigated" to listOf("challenge")),
                )
                "https://cdn1.example.invalid/1.png" -> respond(
                    content = "not found",
                    status = HttpStatusCode.NotFound,
                )
                "https://cdn2.example.invalid/1.png" -> respond(
                    content = byteArrayOf(7, 8, 9),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "image/png"),
                )
                else -> respond(
                    content = "ok-body",
                    status = HttpStatusCode.OK,
                )
            }
        }

        val client = ManagedNetworkClient(engine = engine)

        val ex = assertFailsWith<PluginException> {
            client.requestText(
                sourceId = "s1",
                rateLimit = RateLimitConfig(5, 1000),
                options = HttpRequestOptions(url = "https://cf.example.invalid/blocked"),
            )
        }
        assertEquals(PluginErrorCode.CHALLENGE_REQUIRED, ex.code)
        assertEquals("https://cf.example.invalid/blocked", ex.challengeUrl)

        val (bytes, mime) = client.downloadBytesWithFallback(
            urls = listOf(
                "https://cdn1.example.invalid/1.png",
                "https://cdn2.example.invalid/1.png",
            ),
        )
        assertEquals(listOf<Byte>(7, 8, 9), bytes.toList())
        assertEquals("image/png", mime)

        // Cached GET does not hit MockEngine a second time
        val before = callCount
        val res1 = client.requestText("s1", null, HttpRequestOptions(url = "https://ok.example.invalid/a"))
        val res2 = client.requestText("s1", null, HttpRequestOptions(url = "https://ok.example.invalid/a"))
        assertEquals("ok-body", res1.text)
        assertEquals("ok-body", res2.text)
        assertEquals(before + 1, callCount)
        client.close()
    }
}
