package com.miori.core.network

import com.miori.core.model.CookieItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

actual class PlatformNetworkContext(
    val cookieFile: File = File(System.getProperty("user.home"), ".miori/cookies.json"),
)

actual fun createCookiePersistence(context: PlatformNetworkContext): CookiePersistence =
    JvmFileCookiePersistence(context.cookieFile)

private class JvmFileCookiePersistence(
    private val file: File,
) : CookiePersistence {
    override suspend fun load(): List<CookieItem> = withContext(Dispatchers.IO) {
        if (!file.isFile) return@withContext emptyList()
        decodeCookiesJson(file.readText(Charsets.UTF_8))
    }

    override suspend fun save(cookies: List<CookieItem>) = withContext(Dispatchers.IO) {
        file.parentFile?.mkdirs()
        file.writeText(encodeCookiesJson(cookies), Charsets.UTF_8)
    }
}
