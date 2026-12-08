package com.miori.core.webview

import com.miori.core.model.ContractJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class WrySidecarProtocolTest {

    @Test
    fun `request and response JSON protocol matches Rust sidecar contract`() {
        val req = WebViewTaskRequest.OAuth2Pkce(
            url = "https://example.invalid/oauth",
            callbackUrlPrefix = "pixiv://account/login",
            userAgent = "TestAgent/1.0",
        )
        val encoded = WrySidecarWebViewBroker.encodeSidecarRequestJson(req)
        assertTrue(encoded.contains(""""type":"oauth2_pkce""""))
        assertTrue(encoded.contains(""""callbackUrlPrefix":"pixiv://account/login""""))
        val decoded = assertIs<WebViewTaskRequest.OAuth2Pkce>(ContractJson.decodeFromString<WebViewTaskRequest>(encoded))
        assertEquals("OAuth2 登录授权", decoded.title)

        val customTitle = req.copy(title = "Sign in")
        val encodedCustomTitle = WrySidecarWebViewBroker.encodeSidecarRequestJson(customTitle)
        val decodedCustomTitle = assertIs<WebViewTaskRequest.OAuth2Pkce>(
            ContractJson.decodeFromString<WebViewTaskRequest>(encodedCustomTitle),
        )
        assertEquals(customTitle.title, decodedCustomTitle.title)

        val sampleOutput = """
            debug log line ignored
            {"cookies":[{"name":"cf_clearance","value":"abc123","domain":"example.invalid","path":"/"}],"userAgent":"TestAgent/1.0","finalUrl":"https://example.invalid/","callbackUrl":"pixiv://account/login?code=xyz","cancelled":false}
        """.trimIndent()

        val parsed = WrySidecarWebViewBroker.parseSidecarResultJson(sampleOutput)
        assertFalse(parsed.cancelled)
        assertEquals("pixiv://account/login?code=xyz", parsed.callbackUrl)
        assertEquals("cf_clearance", parsed.cookies.first().name)
        assertEquals("abc123", parsed.cookies.first().value)
    }
}
