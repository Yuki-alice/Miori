package com.miori.core.network

import com.miori.core.model.CookieItem
import io.ktor.client.plugins.cookies.CookiesStorage
import io.ktor.http.Cookie
import io.ktor.http.Url
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Shared multiplatform [CookiesStorage] supporting domain/path matching, persistence across
 * restarts, and seamless cookie import/export with platform WebViews.
 */
class PersistentCookieStore(
    private val persistence: CookiePersistence = InMemoryCookiePersistence(),
) : CookiesStorage {

    private val mutex = Mutex()
    private val entries = mutableListOf<CookieItem>()
    private var loaded = false

    private suspend fun ensureLoaded() {
        if (!loaded) {
            entries.clear()
            entries.addAll(persistence.load())
            loaded = true
        }
    }

    override suspend fun get(requestUrl: Url): List<Cookie> = mutex.withLock {
        ensureLoaded()
        matchingCookies(requestUrl).map { item ->
            Cookie(
                name = item.name,
                value = item.value,
                domain = item.domain ?: requestUrl.host,
                path = item.path ?: "/",
            )
        }
    }

    override suspend fun addCookie(requestUrl: Url, cookie: Cookie) {
        val domain = cookie.domain?.trimStart('.')?.lowercase() ?: requestUrl.host.lowercase()
        val path = cookie.path ?: "/"
        val item = CookieItem(
            name = cookie.name,
            value = cookie.value,
            domain = domain,
            path = path,
        )
        mutex.withLock {
            ensureLoaded()
            upsertLocked(item)
            persistence.save(entries.toList())
        }
    }

    suspend fun getCookieItems(url: String): List<CookieItem> {
        val parsed = Url(url)
        return mutex.withLock {
            ensureLoaded()
            matchingCookies(parsed)
        }
    }

    suspend fun setCookieItems(url: String, cookies: List<CookieItem>) {
        val parsed = Url(url)
        val defaultHost = parsed.host.lowercase()
        mutex.withLock {
            ensureLoaded()
            for (raw in cookies) {
                val item = CookieItem(
                    name = raw.name,
                    value = raw.value,
                    domain = raw.domain?.trimStart('.')?.lowercase() ?: defaultHost,
                    path = raw.path ?: "/",
                )
                upsertLocked(item)
            }
            persistence.save(entries.toList())
        }
    }

    suspend fun importFromWebView(url: String, cookies: List<CookieItem>) {
        setCookieItems(url, cookies)
    }

    suspend fun clearCookies(domain: String? = null) {
        mutex.withLock {
            ensureLoaded()
            if (domain == null) {
                entries.clear()
            } else {
                val target = domain.trimStart('.').lowercase()
                entries.removeAll { item ->
                    val d = item.domain?.trimStart('.')?.lowercase().orEmpty()
                    d == target || d.endsWith(".$target") || target.endsWith(".$d")
                }
            }
            persistence.save(entries.toList())
        }
    }

    override fun close() = Unit

    private fun upsertLocked(item: CookieItem) {
        val domain = item.domain?.trimStart('.')?.lowercase().orEmpty()
        val path = item.path ?: "/"
        entries.removeAll { existing ->
            existing.name == item.name &&
                (existing.domain?.trimStart('.')?.lowercase().orEmpty() == domain) &&
                ((existing.path ?: "/") == path)
        }
        if (item.value.isNotEmpty()) {
            entries.add(item)
        }
    }

    private fun matchingCookies(url: Url): List<CookieItem> {
        val reqHost = url.host.lowercase()
        val reqPath = url.encodedPath.ifEmpty { "/" }
        return entries.filter { item ->
            val cookieDomain = item.domain?.trimStart('.')?.lowercase().orEmpty()
            val domainMatch = cookieDomain.isEmpty() ||
                reqHost == cookieDomain ||
                reqHost.endsWith(".$cookieDomain")
            val cookiePath = item.path ?: "/"
            val pathMatch = reqPath == cookiePath ||
                reqPath.startsWith(if (cookiePath.endsWith("/")) cookiePath else "$cookiePath/") ||
                cookiePath == "/"
            domainMatch && pathMatch
        }
    }
}
