package com.miori.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class HttpCachePolicy {
    @SerialName("default") DEFAULT,
    @SerialName("no_cache") NO_CACHE,
    @SerialName("prefer_cache") PREFER_CACHE,
}

@Serializable
data class HttpRequestOptions(
    val url: String,
    val method: String = "GET",
    val headers: Map<String, String> = emptyMap(),
    val body: String? = null,
    val formBody: Map<String, String>? = null,
    val timeoutMs: Long? = null,
    val followRedirects: Boolean = true,
    val cachePolicy: HttpCachePolicy = HttpCachePolicy.DEFAULT,
    val cacheTtlSeconds: Int? = null,
)

@Serializable
data class HttpResponse(
    val status: Int,
    val finalUrl: String,
    val headers: Map<String, String> = emptyMap(),
    val text: String,
)

@Serializable
data class CookieItem(
    val name: String,
    val value: String,
    val domain: String? = null,
    val path: String? = null,
)

enum class PluginErrorCode {
    CHALLENGE_REQUIRED,
    AUTH_EXPIRED,
    RATE_LIMITED,
    NETWORK_ERROR,
    CONTRACT_VIOLATION,
    SCRIPT_EXECUTION_ERROR,
}

class PluginException(
    val code: PluginErrorCode,
    override val message: String,
    val challengeUrl: String? = null,
    val retryAfterMs: Long? = null,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
