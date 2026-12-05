package com.miori.core.network

import com.miori.core.model.HttpCachePolicy
import com.miori.core.model.HttpRequestOptions
import com.miori.core.model.HttpResponse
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

    private val mutex = Mutex()
    private val entries = LinkedHashMap<String, Entry>()

    suspend fun getIfValid(options: HttpRequestOptions): HttpResponse? {
        if (!isCacheableRequest(options)) return null
        val key = buildCacheKey(options)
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

    suspend fun putIfCacheable(options: HttpRequestOptions, response: HttpResponse) {
        if (!isCacheableRequest(options) || response.status != 200) return
        val ttlSec = (options.cacheTtlSeconds ?: defaultTtlSeconds).coerceIn(1, maxTtlSeconds)
        val expiresAt = clockMs() + ttlSec * 1000L
        val key = buildCacheKey(options)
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
        return options.cachePolicy != HttpCachePolicy.NO_CACHE
    }

    private fun buildCacheKey(options: HttpRequestOptions): String {
        val sortedHeaders = options.headers.entries
            .sortedBy { it.key.lowercase() }
            .joinToString("&") { "${it.key.lowercase()}=${it.value}" }
        return "${options.url}|$sortedHeaders"
    }
}
