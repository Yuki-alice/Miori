package com.miori.core.network

import com.miori.core.model.CookieItem
import com.miori.core.model.HttpRequestOptions
import com.miori.core.model.HttpResponse
import com.miori.core.model.PluginErrorCode
import com.miori.core.model.PluginException
import com.miori.core.model.RateLimitConfig
import com.miori.core.model.sourceHttpFailure
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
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
import kotlinx.coroutines.CancellationException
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
    private val clientWithoutRedirects = client.config { followRedirects = false }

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
        val cookieRevision = cookieStore.revision()
        responseCache.getIfValid(options, sourceId, cookieRevision)?.let { return it }

        if (sourceId != null && rateLimit != null) {
            getOrCreateLimiter(sourceId, rateLimit).acquire()
        }

        val requestClient = if (options.followRedirects) client else clientWithoutRedirects
        val result = try {
            val response = requestClient.request(options.url) {
                method = HttpMethod.parse(options.method.uppercase())
                options.timeoutMs?.let { timeout { requestTimeoutMillis = it } }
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
            HttpResponse(
                status = response.status.value,
                finalUrl = response.call.request.url.toString(),
                headers = response.headers.toMap().mapValues { (_, values) -> values.joinToString(", ") },
                text = response.bodyAsText(),
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            throw PluginException(
                code = PluginErrorCode.NETWORK_ERROR,
                message = "Source HTTP request failed",
            )
        }

        if (CloudflareDetector.isChallenge(result.status, result.headers, result.text)) {
            throw PluginException(
                code = PluginErrorCode.CHALLENGE_REQUIRED,
                message = "Cloudflare challenge required for ${result.finalUrl}",
                challengeUrl = result.finalUrl,
            )
        }

        if (cookieRevision == cookieStore.revision()) {
            responseCache.putIfCacheable(options, result, sourceId, cookieRevision)
        }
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
        var sourceFailure: PluginException? = null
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
                if (sourceFailure == null) {
                    sourceFailure = sourceHttpFailure(res.status.value, res.headers[HttpHeaders.RetryAfter])
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Continue through this image's configured fallback hosts.
            }
        }
        throw sourceFailure ?: PluginException(
            code = PluginErrorCode.NETWORK_ERROR,
            message = "Image load failed on the configured hosts",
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
        clientWithoutRedirects.close()
        client.close()
    }
}
