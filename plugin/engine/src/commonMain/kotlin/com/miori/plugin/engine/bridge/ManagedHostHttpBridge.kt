package com.miori.plugin.engine.bridge

import com.miori.core.model.CookieItem
import com.miori.core.model.HttpRequestOptions
import com.miori.core.model.HttpResponse
import com.miori.core.model.RateLimitConfig
import com.miori.core.network.ManagedNetworkClient

/**
 * Connects QuickJS plugin `ctx.http` calls directly to [ManagedNetworkClient], providing
 * shared CookieJar persistence, per-source rate limiting, TTL caching, and Cloudflare detection.
 */
class ManagedHostHttpBridge(
    private val sourceId: String? = null,
    private val rateLimit: RateLimitConfig? = null,
    private val networkClient: ManagedNetworkClient,
    private val ownsNetworkClient: Boolean = false,
) : HostHttpBridge {

    override suspend fun request(options: HttpRequestOptions): HttpResponse =
        networkClient.requestText(sourceId = sourceId, rateLimit = rateLimit, options = options)

    override suspend fun getCookies(url: String): List<CookieItem> =
        networkClient.getCookies(url)

    override suspend fun setCookies(url: String, cookies: List<CookieItem>) {
        networkClient.setCookies(url, cookies)
    }

    override suspend fun clearCookies(domain: String?) {
        networkClient.clearCookies(domain)
    }

    override fun close() {
        if (ownsNetworkClient) networkClient.close()
    }
}
