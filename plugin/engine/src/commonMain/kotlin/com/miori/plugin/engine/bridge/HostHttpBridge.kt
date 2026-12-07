package com.miori.plugin.engine.bridge

import com.miori.core.model.CookieItem
import com.miori.core.model.HttpRequestOptions
import com.miori.core.model.HttpResponse

interface HostHttpBridge {
    suspend fun request(options: HttpRequestOptions): HttpResponse
    suspend fun getCookies(url: String): List<CookieItem>
    suspend fun setCookies(url: String, cookies: List<CookieItem>)
    suspend fun clearCookies(domain: String? = null)
    fun close() {}
}
