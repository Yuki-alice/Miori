package com.miori.core.webview

import com.miori.core.model.CookieItem
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("type")
sealed interface WebViewTaskRequest {
    val url: String
    val userAgent: String?

    @Serializable
    @SerialName("solve_challenge")
    data class SolveChallenge(
        override val url: String,
        override val userAgent: String? = null,
        val targetCookieNames: List<String> = listOf("cf_clearance"),
        val title: String = "安全验证",
    ) : WebViewTaskRequest

    @Serializable
    @SerialName("login_cookies")
    data class LoginCookies(
        override val url: String,
        val targetDomain: String,
        val requiredCookies: List<String>,
        override val userAgent: String? = null,
        val title: String = "网页登录",
    ) : WebViewTaskRequest

    @Serializable
    @SerialName("oauth2_pkce")
    data class OAuth2Pkce(
        override val url: String,
        val callbackUrlPrefix: String,
        override val userAgent: String? = null,
        val title: String = "OAuth2 登录授权",
    ) : WebViewTaskRequest
}

@Serializable
data class WebViewTaskResult(
    val cookies: List<CookieItem> = emptyList(),
    val userAgent: String? = null,
    val finalUrl: String? = null,
    val callbackUrl: String? = null,
    val cancelled: Boolean = false,
    val error: String? = null,
)

interface WebViewBroker {
    suspend fun execute(request: WebViewTaskRequest): WebViewTaskResult
}

expect class PlatformWebViewContext

expect fun createPlatformWebViewBroker(context: PlatformWebViewContext): WebViewBroker
