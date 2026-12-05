package com.miori.plugin.engine.bridge

import com.miori.core.model.CookieItem
import com.miori.core.model.HttpCachePolicy
import com.miori.core.model.HttpRequestOptions
import com.miori.core.model.HttpResponse
import io.ktor.client.HttpClient
import io.ktor.client.plugins.cookies.AcceptAllCookiesStorage
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.client.request.headers
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Cookie
import io.ktor.http.HttpMethod
import io.ktor.http.Parameters
import io.ktor.http.Url
import io.ktor.http.contentType
import io.ktor.http.formUrlEncode
import io.ktor.util.toMap
import kotlin.time.Clock

interface HostHttpBridge {
    suspend fun request(options: HttpRequestOptions): HttpResponse
    suspend fun getCookies(url: String): List<CookieItem>
    suspend fun setCookies(url: String, cookies: List<CookieItem>)
    suspend fun clearCookies(domain: String? = null)
    fun close() {}
}

class KtorHostHttpBridge(
    private val cookieStorage: AcceptAllCookiesStorage = AcceptAllCookiesStorage(),
    private val defaultCacheTtlSeconds: Int = 60,
    private val maxCacheTtlSeconds: Int = 86_400,
) : HostHttpBridge {

    private data class CacheEntry(
        val response: HttpResponse,
        val expiresAtMillis: Long,
    )

    private val cache = mutableMapOf<String, CacheEntry>()

    private val client = HttpClient {
        followRedirects = true
        install(HttpCookies) {
            storage = cookieStorage
        }
    }

    override suspend fun request(options: HttpRequestOptions): HttpResponse {
        val method = options.method.uppercase()
        val cacheKey = if (method == "GET") "${options.url}|${options.headers}" else null
        val now = Clock.System.now().toEpochMilliseconds()

        if (cacheKey != null && options.cachePolicy != HttpCachePolicy.NO_CACHE) {
            val cached = cache[cacheKey]
            if (cached != null && cached.expiresAtMillis > now) {
                return cached.response
            }
        }

        val response = client.request(options.url) {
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

        val responseHeaders = response.headers.toMap()
            .mapValues { (_, values) -> values.joinToString(", ") }
        val result = HttpResponse(
            status = response.status.value,
            finalUrl = response.call.request.url.toString(),
            headers = responseHeaders,
            text = response.bodyAsText(),
        )

        if (cacheKey != null && options.cachePolicy != HttpCachePolicy.NO_CACHE && result.status == 200) {
            val ttl = (options.cacheTtlSeconds ?: defaultCacheTtlSeconds).coerceIn(1, maxCacheTtlSeconds)
            cache[cacheKey] = CacheEntry(result, now + ttl * 1000L)
        }

        return result
    }

    override suspend fun getCookies(url: String): List<CookieItem> {
        return cookieStorage.get(Url(url)).map {
            CookieItem(name = it.name, value = it.value, domain = it.domain, path = it.path)
        }
    }

    override suspend fun setCookies(url: String, cookies: List<CookieItem>) {
        val parsed = Url(url)
        cookies.forEach { item ->
            cookieStorage.addCookie(
                parsed,
                Cookie(
                    name = item.name,
                    value = item.value,
                    domain = item.domain ?: parsed.host,
                    path = item.path ?: "/",
                ),
            )
        }
    }

    override suspend fun clearCookies(domain: String?) {
        // Step 0 in-memory storage; Phase 1 will plug persistent domain-scoped CookieJar
        cache.clear()
    }

    override fun close() {
        client.close()
        cache.clear()
    }
}
