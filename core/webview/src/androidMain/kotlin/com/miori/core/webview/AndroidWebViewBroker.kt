package com.miori.core.webview

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CompletableDeferred
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

actual class PlatformWebViewContext(val androidContext: Context)

actual fun createPlatformWebViewBroker(context: PlatformWebViewContext): WebViewBroker =
    AndroidWebViewBroker(context.androidContext)

internal object WebViewPendingSessionRegistry {
    data class Session(
        val request: WebViewTaskRequest,
        val deferred: CompletableDeferred<WebViewTaskResult>,
    )

    private val sessions = ConcurrentHashMap<String, Session>()

    fun register(request: WebViewTaskRequest): Pair<String, CompletableDeferred<WebViewTaskResult>> {
        val id = UUID.randomUUID().toString()
        val deferred = CompletableDeferred<WebViewTaskResult>()
        sessions[id] = Session(request, deferred)
        return id to deferred
    }

    fun get(id: String): Session? = sessions[id]

    fun complete(id: String, result: WebViewTaskResult) {
        sessions.remove(id)?.deferred?.complete(result)
    }

    fun cancel(id: String) {
        sessions.remove(id)?.deferred?.complete(WebViewTaskResult(cancelled = true))
    }
}

class AndroidWebViewBroker(
    private val context: Context,
) : WebViewBroker {

    override suspend fun execute(request: WebViewTaskRequest): WebViewTaskResult {
        val (sessionId, deferred) = WebViewPendingSessionRegistry.register(request)
        val intent = Intent(context, WebViewChallengeActivity::class.java).apply {
            putExtra(WebViewChallengeActivity.EXTRA_SESSION_ID, sessionId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return deferred.await()
    }
}
