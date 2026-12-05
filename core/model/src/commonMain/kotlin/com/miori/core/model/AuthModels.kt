package com.miori.core.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

@Serializable
data class CookieField(
    val key: String,
    val label: String,
    val required: Boolean = true,
    val secret: Boolean = false,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("type")
sealed interface AuthScheme {
    @Serializable
    @SerialName("credentials")
    data class Credentials(
        val usernameLabel: String? = null,
        val passwordLabel: String? = null,
        val registerUrl: String? = null,
    ) : AuthScheme

    @Serializable
    @SerialName("cookie_input")
    data class CookieInput(
        val fields: List<CookieField>,
        val helpText: String? = null,
    ) : AuthScheme

    @Serializable
    @SerialName("webview_cookie")
    data class WebViewCookie(
        val loginUrl: String,
        val targetDomain: String,
        val requiredCookies: List<String>,
    ) : AuthScheme

    @Serializable
    @SerialName("oauth2_pkce")
    data class OAuth2Pkce(
        val callbackUrlPrefix: String,
    ) : AuthScheme
}

@Serializable
data class AuthState(
    val loggedIn: Boolean,
    val displayName: String? = null,
    val avatar: ImageRequest? = null,
    val expiresAt: Long? = null,
)
