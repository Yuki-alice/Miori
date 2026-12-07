package com.miori.plugin.engine

import com.miori.core.model.PluginErrorCode
import com.miori.core.model.PluginException
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.webview.WebViewBroker
import com.miori.core.webview.WebViewTaskRequest

/**
 * Executes a plugin operation and transparently recovers from Cloudflare/anti-bot challenges
 * by launching [WebViewBroker], importing solved cookies into [ManagedNetworkClient], and
 * replaying the operation once.
 */
class ExecutePluginWithRecoveryUseCase(
    private val networkClient: ManagedNetworkClient,
    private val webViewBroker: WebViewBroker,
) {
    suspend operator fun <T> invoke(
        allowInteractiveChallenge: Boolean = true,
        block: suspend () -> T,
    ): T {
        return try {
            block()
        } catch (ex: PluginException) {
            val challengeUrl = ex.challengeUrl
            if (ex.code != PluginErrorCode.CHALLENGE_REQUIRED || challengeUrl.isNullOrBlank() || !allowInteractiveChallenge) {
                throw ex
            }
            val result = webViewBroker.execute(
                WebViewTaskRequest.SolveChallenge(url = challengeUrl),
            )
            if (result.cancelled || result.cookies.isEmpty()) {
                throw ex
            }
            networkClient.cookieStore.importFromWebView(challengeUrl, result.cookies)
            block()
        }
    }
}
