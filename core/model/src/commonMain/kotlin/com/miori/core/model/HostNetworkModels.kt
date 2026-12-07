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
    SOURCE_UNAVAILABLE,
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

enum class SourceFailure {
    SIGN_IN_REQUIRED,
    CHALLENGE_REQUIRED,
    RATE_LIMITED,
    NETWORK_UNAVAILABLE,
    SOURCE_UNAVAILABLE,
    CACHE_MISSING,
    UNEXPECTED,
}

fun Throwable.toSourceFailure(): SourceFailure = when ((this as? PluginException)?.code) {
    PluginErrorCode.AUTH_EXPIRED -> SourceFailure.SIGN_IN_REQUIRED
    PluginErrorCode.CHALLENGE_REQUIRED -> SourceFailure.CHALLENGE_REQUIRED
    PluginErrorCode.RATE_LIMITED -> SourceFailure.RATE_LIMITED
    PluginErrorCode.NETWORK_ERROR -> SourceFailure.NETWORK_UNAVAILABLE
    PluginErrorCode.SOURCE_UNAVAILABLE -> SourceFailure.SOURCE_UNAVAILABLE
    else -> SourceFailure.UNEXPECTED
}

fun sourceHttpFailure(status: Int, retryAfter: String? = null): PluginException? = when (status) {
    401 -> PluginException(PluginErrorCode.AUTH_EXPIRED, "Source sign-in required")
    429 -> PluginException(
        PluginErrorCode.RATE_LIMITED,
        "Rate limited by source",
        retryAfterMs = retryAfter?.trim()?.toLongOrNull()?.takeIf { it in 0L..86_400L }?.times(1_000L),
    )
    in 500..599 -> PluginException(PluginErrorCode.SOURCE_UNAVAILABLE, "Source returned HTTP $status")
    else -> null
}
