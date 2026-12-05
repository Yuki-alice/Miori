package com.miori.core.network

import com.miori.core.model.CookieItem
import com.miori.core.model.HttpRequestOptions
import com.miori.core.model.HttpResponse
import com.miori.core.model.PluginErrorCode
import com.miori.core.model.PluginException
import com.miori.core.model.RateLimitConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.client.request.headers
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.formUrlEncode
import io.ktor.util.toMap
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Unified managed HTTP stack shared across plugins and image loaders:
 * - Persistent multi-domain CookieJar
 * - Per-source token-bucket rate limiting
 * - Declarative TTL response caching
 * - Cloudflare challenge detection
 * - Automatic CDN failover for binary image downloads
 */
class ManagedNetworkClient(
    val cookieStore: PersistentCookieStore = PersistentCookieStore(),
    val responseCache: HttpResponseCache = HttpResponseCache(),
    engine: HttpClientEngine? = null,
) : AutoCloseable {

    private val rateLimiterMutex = Mutex()
    private val rateLimiters = mutableMapOf<String, TokenBucketRateLimiter>()

    private val client: HttpClient = if (engine != null) {
        HttpClient(engine) { configureClient() }
    } else {
        HttpClient { configureClient() }
    }

    private fun io.ktor.client.HttpClientConfig<*>.configureClient() {
        followRedirects = true
        install(HttpCookies) {
            storage = cookieStore
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            connectTimeoutMillis = 15_000
        }
    }

    suspend fun requestText(
        sourceId: String?,
        rateLimit: RateLimitConfig?,
        options: HttpRequestOptions,
    ): HttpResponse {
        responseCache.getIfValid(options)?.let { return it }

        if (sourceId != null && rateLimit != null) {
            getOrCreateLimiter(sourceId, rateLimit).acquire()
        }

        val method = options.method.uppercase()
        val response = try {
            client.request(options.url) {
                this.method = HttpMethod.parse(method)
                headers {
                    options.headers.forEach { (k, v) -> append(k, v) }
                }
                when {
                    options.formBody != null -> {
                        contentType(ContentType.Application.FormUrlEncoded)
                        val encoded = Parameters.build {
                            options.formBody!!.forEach { (k, v) -> append(k, v) }
                        }.formUrlEncode()
                        setBody(encoded)
                    }
                    options.body != null -> {
                        setBody(options.body!!)
                    }
                }
            }
        } catch (t: Throwable) {
            throw PluginException(
                code = PluginErrorCode.NETWORK_ERROR,
                message = "HTTP request failed for ${options.url}: ${t.message}",
                cause = t,
            )
        }

        val responseHeaders = response.headers.toMap()
            .mapValues { (_, values) -> values.joinToString(", ") }
        val finalUrl = response.call.request.url.toString()
        val text = response.bodyAsText()

        if (CloudflareDetector.isChallenge(response.status.value, responseHeaders, text)) {
            throw PluginException(
                code = PluginErrorCode.CHALLENGE_REQUIRED,
                message = "Cloudflare challenge required for $finalUrl",
                challengeUrl = finalUrl,
            )
        }

        val result = HttpResponse(
            status = response.status.value,
            finalUrl = finalUrl,
            headers = responseHeaders,
            text = text,
        )
        responseCache.putIfCacheable(options, result)
        return result
    }

    /**
     * Downloads raw binary bytes (typically comic images), automatically failing over across [urls]
     * on transport failures or HTTP 4xx/5xx responses.
     */
    suspend fun downloadBytesWithFallback(
        urls: List<String>,
        method: String = "GET",
        headers: Map<String, String> = emptyMap(),
    ): Pair<ByteArray, String?> {
        require(urls.isNotEmpty()) { "At least one URL is required" }
        var lastError: Throwable? = null
        for (url in urls) {
            try {
                val res = client.request(url) {
                    this.method = HttpMethod.parse(method.uppercase())
                    headers {
                        headers.forEach { (k, v) -> append(k, v) }
                    }
                }
                if (res.status.value in 200..299) {
                    val contentType = res.headers[HttpHeaders.ContentType]
                        ?.substringBefore(';')
                        ?.trim()
                    return res.bodyAsBytes() to contentType
                }
                lastError = PluginException(
                    code = PluginErrorCode.NETWORK_ERROR,
                    message = "HTTP ${res.status.value} downloading $url",
                )
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw PluginException(
            code = PluginErrorCode.NETWORK_ERROR,
            message = "All image hosts failed (${urls.size}): ${lastError?.message}",
            cause = lastError,
        )
    }

    suspend fun getCookies(url: String): List<CookieItem> = cookieStore.getCookieItems(url)

    suspend fun setCookies(url: String, cookies: List<CookieItem>) = cookieStore.setCookieItems(url, cookies)

    suspend fun clearCookies(domain: String? = null) {
        cookieStore.clearCookies(domain)
        responseCache.clear()
    }

    private suspend fun getOrCreateLimiter(
        sourceId: String,
        config: RateLimitConfig,
    ): TokenBucketRateLimiter = rateLimiterMutex.withLock {
        rateLimiters.getOrPut(sourceId) { TokenBucketRateLimiter(config) }
    }

    override fun close() {
        client.close()
    }
}
