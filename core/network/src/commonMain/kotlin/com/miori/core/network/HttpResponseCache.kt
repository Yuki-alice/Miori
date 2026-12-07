package com.miori.core.network

import com.miori.core.model.HttpCachePolicy
import com.miori.core.model.HttpRequestOptions
import com.miori.core.model.HttpResponse
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

/**
 * Thread-safe bounded LRU + TTL cache for read-only HTTP GET 200 responses.
 */
class HttpResponseCache(
    private val maxEntries: Int = 256,
    private val defaultTtlSeconds: Int = 60,
    private val maxTtlSeconds: Int = 86_400,
    private val clockMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    private data class Entry(
        val response: HttpResponse,
        val expiresAtMs: Long,
    )

    private data class Key(
        val sourceId: String?,
        val cookieRevision: Long,
        val url: String,
        val followRedirects: Boolean,
        val headers: List<Pair<String, String>>,
    )

    private val mutex = Mutex()
    private val entries = LinkedHashMap<Key, Entry>()

    suspend fun getIfValid(
        options: HttpRequestOptions,
        sourceId: String? = null,
        cookieRevision: Long = 0L,
    ): HttpResponse? {
        if (!isCacheableRequest(options)) return null
        val key = buildCacheKey(options, sourceId, cookieRevision)
        val now = clockMs()
        return mutex.withLock {
            val hit = entries.remove(key) ?: return@withLock null
            if (hit.expiresAtMs > now) {
                // Re-insert to preserve LRU recency
                entries[key] = hit
                hit.response
            } else {
                null
            }
        }
    }

    suspend fun putIfCacheable(
        options: HttpRequestOptions,
        response: HttpResponse,
        sourceId: String? = null,
        cookieRevision: Long = 0L,
    ) {
        if (!isCacheableRequest(options) || response.status != 200) return
        if (response.headers.keys.any { it.equals(HttpHeaders.SetCookie, ignoreCase = true) }) return
        val cacheControl = response.headers.entries.firstOrNull {
            it.key.equals(HttpHeaders.CacheControl, ignoreCase = true)
        }?.value.orEmpty()
        if (cacheControl.split(',').any { it.substringBefore('=').trim().lowercase() in uncachedDirectives }) return
        val ttlSec = (options.cacheTtlSeconds ?: defaultTtlSeconds).coerceIn(1, maxTtlSeconds)
        val expiresAt = clockMs() + ttlSec * 1000L
        val key = buildCacheKey(options, sourceId, cookieRevision)
        mutex.withLock {
            entries.remove(key)
            entries[key] = Entry(response, expiresAt)
            while (entries.size > maxEntries) {
                val eldestKey = entries.keys.firstOrNull() ?: break
                entries.remove(eldestKey)
            }
        }
    }

    suspend fun clear() {
        mutex.withLock { entries.clear() }
    }

    private fun isCacheableRequest(options: HttpRequestOptions): Boolean {
        if (!options.method.equals("GET", ignoreCase = true)) return false
        return options.cachePolicy != HttpCachePolicy.NO_CACHE &&
            options.headers.keys.none { it.lowercase() in credentialHeaders }
    }

    private fun buildCacheKey(options: HttpRequestOptions, sourceId: String?, cookieRevision: Long): Key {
        val sortedHeaders = options.headers.entries
            .map { it.key.lowercase() to it.value }
            .sortedBy { it.first }
        return Key(sourceId, cookieRevision, options.url, options.followRedirects, sortedHeaders)
    }

    private companion object {
        val uncachedDirectives = setOf("no-store", "no-cache", "private")
        val credentialHeaders = setOf("authorization", "proxy-authorization", "cookie")
    }
}
