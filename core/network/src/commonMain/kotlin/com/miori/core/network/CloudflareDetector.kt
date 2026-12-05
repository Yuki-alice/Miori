package com.miori.core.network

/**
 * Detects Cloudflare / Turnstile anti-bot challenge responses so the host can seamlessly
 * launch a WebView solver and replay the failed request.
 */
object CloudflareDetector {

    private val challengeMarkers = listOf(
        "just a moment...",
        "cf-browser-verification",
        "challenges.cloudflare.com",
        "__cf_chl_opt",
        "enable javascript and cookies to continue",
    )

    fun isChallenge(
        status: Int,
        headers: Map<String, String>,
        body: String,
    ): Boolean {
        if (status != 403 && status != 503 && status != 429) return false

        val mitigated = headers.entries
            .firstOrNull { it.key.equals("cf-mitigated", ignoreCase = true) }
            ?.value
        if (mitigated != null && mitigated.contains("challenge", ignoreCase = true)) {
            return true
        }

        val server = headers.entries
            .firstOrNull { it.key.equals("server", ignoreCase = true) }
            ?.value
        val lowerBody = body.lowercase()
        val hasMarker = challengeMarkers.any { lowerBody.contains(it) }
        if (hasMarker) return true

        return server != null &&
            server.contains("cloudflare", ignoreCase = true) &&
            lowerBody.contains("cloudflare") &&
            (lowerBody.contains("captcha") || lowerBody.contains("turnstile"))
    }
}
