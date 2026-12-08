package com.miori.core.webview

import co.touchlab.kermit.Logger
import com.miori.core.model.ContractJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.io.File
import java.util.ResourceBundle
import java.util.concurrent.TimeUnit

actual class PlatformWebViewContext(
    val helperExecutable: File? = null,
)

actual fun createPlatformWebViewBroker(context: PlatformWebViewContext): WebViewBroker =
    WrySidecarWebViewBroker(context.helperExecutable)

/**
 * Desktop [WebViewBroker] delegating challenges, logins, and OAuth2 callbacks to the lightweight
 * native Rust `wry` sidecar binary over stdin/stdout JSON-RPC.
 */
class WrySidecarWebViewBroker(
    private val explicitBinary: File? = null,
    private val timeoutSeconds: Long = 180L,
) : WebViewBroker {

    private val logger = Logger.withTag("WrySidecarWebViewBroker")

    override suspend fun execute(request: WebViewTaskRequest): WebViewTaskResult = withContext(Dispatchers.IO) {
        val binary = resolveHelperBinary()
            ?: return@withContext WebViewTaskResult(
                cancelled = true,
                error = "Desktop WebView helper binary not found. Build native/webview-helper with cargo build.",
            )

        val requestJson = encodeSidecarRequestJson(request)
        val process = ProcessBuilder(binary.absolutePath)
            .redirectErrorStream(false)
            .start()

        try {
            process.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(requestJson)
                writer.newLine()
                writer.flush()
            }

            val stdoutText = process.inputStream.bufferedReader(Charsets.UTF_8).readText()
            val stderrText = process.errorStream.bufferedReader(Charsets.UTF_8).readText()
            val exited = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
            if (!exited) {
                process.destroyForcibly()
                return@withContext WebViewTaskResult(
                    cancelled = true,
                    error = "Desktop WebView helper timed out after ${timeoutSeconds}s",
                )
            }

            if (stderrText.isNotBlank()) {
                logger.w { "webview-helper stderr: $stderrText" }
            }
            parseSidecarResultJson(stdoutText)
        } finally {
            if (process.isAlive) {
                process.destroyForcibly()
            }
        }
    }

    internal fun resolveHelperBinary(): File? {
        explicitBinary?.takeIf { it.isFile }?.let { return it }

        val isWindows = System.getProperty("os.name").orEmpty().lowercase().contains("win")
        val exeName = if (isWindows) "webview-helper.exe" else "webview-helper"
        val candidates = listOf(
            File("native/webview-helper/target/release/$exeName"),
            File("native/webview-helper/target/debug/$exeName"),
            File("../native/webview-helper/target/release/$exeName"),
            File("../native/webview-helper/target/debug/$exeName"),
            File(System.getProperty("user.home"), ".miori/bin/$exeName"),
        )
        return candidates.firstOrNull { it.isFile }
    }

    companion object {
        fun encodeSidecarRequestJson(request: WebViewTaskRequest): String {
            val messages = ResourceBundle.getBundle("com.miori.core.webview.messages")
            val translated = when (request) {
                is WebViewTaskRequest.SolveChallenge -> request.copy(
                    title = request.title ?: messages.getString("security_title"),
                )
                is WebViewTaskRequest.LoginCookies -> request.copy(
                    title = request.title ?: messages.getString("login_title"),
                )
                is WebViewTaskRequest.OAuth2Pkce -> request.copy(
                    title = request.title ?: messages.getString("oauth_title"),
                )
            }
            return ContractJson.encodeToString<WebViewTaskRequest>(translated)
        }

        fun parseSidecarResultJson(rawOutput: String): WebViewTaskResult {
            val line = rawOutput.lineSequence()
                .map { it.trim() }
                .lastOrNull { it.startsWith("{") && it.endsWith("}") }
                ?: return WebViewTaskResult(
                    cancelled = true,
                    error = "Empty or non-JSON response from webview-helper: ${rawOutput.take(200)}",
                )
            return runCatching {
                ContractJson.decodeFromString<WebViewTaskResult>(line)
            }.getOrElse { err ->
                WebViewTaskResult(
                    cancelled = true,
                    error = "Failed to decode webview-helper JSON: ${err.message}",
                )
            }
        }
    }
}
