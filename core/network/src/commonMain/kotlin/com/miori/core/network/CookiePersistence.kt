package com.miori.core.network

import com.miori.core.model.ContractJson
import com.miori.core.model.CookieItem
import kotlinx.serialization.encodeToString

interface CookiePersistence {
    suspend fun load(): List<CookieItem>
    suspend fun save(cookies: List<CookieItem>)
}

class InMemoryCookiePersistence(
    initial: List<CookieItem> = emptyList(),
) : CookiePersistence {
    private var snapshot: List<CookieItem> = initial
    override suspend fun load(): List<CookieItem> = snapshot
    override suspend fun save(cookies: List<CookieItem>) {
        snapshot = cookies
    }
}

expect class PlatformNetworkContext

expect fun createCookiePersistence(context: PlatformNetworkContext): CookiePersistence

internal fun encodeCookiesJson(cookies: List<CookieItem>): String = ContractJson.encodeToString(cookies)

internal fun decodeCookiesJson(raw: String): List<CookieItem> =
    runCatching { ContractJson.decodeFromString<List<CookieItem>>(raw) }.getOrDefault(emptyList())
