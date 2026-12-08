package com.miori.core.webview

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.miori.core.model.CookieItem

class WebViewChallengeActivity : Activity() {

    private var sessionId: String? = null
    private var request: WebViewTaskRequest? = null
    private lateinit var webView: WebView
    private var completed = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sid = intent.getStringExtra(EXTRA_SESSION_ID)
        val session = sid?.let { WebViewPendingSessionRegistry.get(it) }
        if (sid == null || session == null) {
            finish()
            return
        }
        sessionId = sid
        request = session.request

        title = when (val req = session.request) {
            is WebViewTaskRequest.SolveChallenge -> req.title ?: getString(R.string.webview_security_title)
            is WebViewTaskRequest.LoginCookies -> req.title ?: getString(R.string.webview_login_title)
            is WebViewTaskRequest.OAuth2Pkce -> req.title ?: getString(R.string.webview_oauth_title)
        }

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)

        webView = WebView(this).apply {
            cookieManager.setAcceptThirdPartyCookies(this, true)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            session.request.userAgent?.let { settings.userAgentString = it }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, urlReq: WebResourceRequest?): Boolean {
                    val targetUrl = urlReq?.url?.toString() ?: return false
                    return handleNavigationUrl(targetUrl)
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    url?.let { handleNavigationUrl(it) }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (url != null) {
                        checkCompletionOnPageFinished(url)
                    }
                }
            }
        }
        setContentView(webView)
        webView.loadUrl(session.request.url)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menu.add(0, MENU_DONE, 0, R.string.webview_done).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == MENU_DONE) {
            finishWithCurrentCookies(webView.url ?: request?.url.orEmpty())
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun handleNavigationUrl(targetUrl: String): Boolean {
        val req = request as? WebViewTaskRequest.OAuth2Pkce ?: return false
        if (targetUrl.startsWith(req.callbackUrlPrefix)) {
            completeOnce(
                WebViewTaskResult(
                    cookies = readCookiesForUrl(req.url),
                    userAgent = webView.settings.userAgentString,
                    finalUrl = targetUrl,
                    callbackUrl = targetUrl,
                ),
            )
            return true
        }
        return false
    }

    private fun checkCompletionOnPageFinished(currentUrl: String) {
        val req = request ?: return
        val cookies = readCookiesForUrl(currentUrl)
        val cookieNames = cookies.map { it.name }.toSet()
        when (req) {
            is WebViewTaskRequest.SolveChallenge -> {
                if (req.targetCookieNames.isNotEmpty() && req.targetCookieNames.all { it in cookieNames }) {
                    finishWithCurrentCookies(currentUrl)
                }
            }
            is WebViewTaskRequest.LoginCookies -> {
                val domainCookies = readCookiesForUrl("https://${req.targetDomain}/")
                val names = domainCookies.map { it.name }.toSet()
                if (req.requiredCookies.isNotEmpty() && req.requiredCookies.all { it in names }) {
                    completeOnce(
                        WebViewTaskResult(
                            cookies = domainCookies,
                            userAgent = webView.settings.userAgentString,
                            finalUrl = currentUrl,
                        ),
                    )
                }
            }
            is WebViewTaskRequest.OAuth2Pkce -> Unit
        }
    }

    private fun finishWithCurrentCookies(url: String) {
        completeOnce(
            WebViewTaskResult(
                cookies = readCookiesForUrl(url),
                userAgent = webView.settings.userAgentString,
                finalUrl = url,
            ),
        )
    }

    private fun readCookiesForUrl(url: String): List<CookieItem> {
        val raw = CookieManager.getInstance().getCookie(url) ?: return emptyList()
        val host = android.net.Uri.parse(url).host
        return raw.split(';')
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) return@mapNotNull null
                val name = pair.substring(0, idx).trim()
                val value = pair.substring(idx + 1).trim()
                if (name.isEmpty()) null else CookieItem(name = name, value = value, domain = host, path = "/")
            }
    }

    private fun completeOnce(result: WebViewTaskResult) {
        if (completed) return
        completed = true
        CookieManager.getInstance().flush()
        sessionId?.let { WebViewPendingSessionRegistry.complete(it, result) }
        finish()
    }

    override fun onDestroy() {
        if (!completed) {
            sessionId?.let { WebViewPendingSessionRegistry.cancel(it) }
        }
        if (::webView.isInitialized) {
            webView.destroy()
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_SESSION_ID = "session_id"
        private const val MENU_DONE = 1001
    }
}
