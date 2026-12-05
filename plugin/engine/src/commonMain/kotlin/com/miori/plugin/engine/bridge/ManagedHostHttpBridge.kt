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
    private val sourceId: String,
    private val rateLimit: RateLimitConfig?,
    private val networkClient: ManagedNetworkClient,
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
}
