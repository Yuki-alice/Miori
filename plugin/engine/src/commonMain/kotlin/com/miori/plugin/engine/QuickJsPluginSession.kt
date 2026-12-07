package com.miori.plugin.engine

import co.touchlab.kermit.Logger
import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.binding.asyncFunction
import com.dokar.quickjs.binding.define
import com.dokar.quickjs.binding.function
import com.miori.core.model.AuthScheme
import com.miori.core.model.AuthState
import com.miori.core.model.ComicPage
import com.miori.core.model.Comment
import com.miori.core.model.CookieItem
import com.miori.core.model.DeepLinkTarget
import com.miori.core.model.FeedDef
import com.miori.core.model.FilterDef
import com.miori.core.model.HttpRequestOptions
import com.miori.core.model.ImageRequest
import com.miori.core.model.MediaDetail
import com.miori.core.model.MediaItem
import com.miori.core.model.MediaType
import com.miori.core.model.NovelContent
import com.miori.core.model.ContractJson
import com.miori.core.model.PluginException
import com.miori.core.model.sourceHttpFailure
import com.miori.core.model.PageRequest
import com.miori.core.model.PagedResult
import com.miori.core.model.PluginErrorCode
import com.miori.core.model.PluginManifest
import com.miori.core.model.PostCommentRequest
import com.miori.core.model.SettingDef
import com.miori.core.model.TagSearchRoute
import com.miori.core.network.ManagedNetworkClient
import com.miori.plugin.engine.bridge.AesBridgeRequest
import com.miori.plugin.engine.bridge.HostCryptoBridge
import com.miori.plugin.engine.bridge.HostHtmlBridge
import com.miori.plugin.engine.bridge.HostHttpBridge
import com.miori.plugin.engine.bridge.HostStorageBridge
import com.miori.plugin.engine.bridge.InMemoryHostStorageBridge
import com.miori.plugin.engine.bridge.ManagedHostHttpBridge
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonElement

data class HostAppInfo(
    val version: String = "0.1.0-alpha",
    val platform: String = "desktop",
    val locale: String = "zh-CN",
)

/**
 * Isolated single-threaded QuickJS-kt runtime bound to a single source plugin instance.
 *
 * Thread-safety rule: ALL QuickJS native invocations are serialized on a dedicated
 * single-thread dispatcher (`limitedParallelism(1)`) to eliminate C-level concurrency crashes.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class QuickJsPluginSession private constructor(
    private val quickJs: QuickJs,
    private val dispatcher: CoroutineDispatcher,
    val manifest: PluginManifest,
    private val httpBridge: HostHttpBridge,
    private val ownHttpBridge: Boolean,
    private val pendingCalls: MutableMap<Long, CompletableDeferred<String>>,
) : AutoCloseable {

    private var closed = false
    private var nextCallId = 1L

    suspend fun init() {
        invokeVoid("init")
    }

    suspend fun hasMethod(method: String): Boolean = withContext(dispatcher) {
        check(!closed) { "QuickJsPluginSession '${manifest.id}' is already closed" }
        val result = quickJs.evaluate<Any?>("globalThis.__host_has_method(${ContractJson.encodeToString(method)});")
        result as? Boolean ?: (result?.toString()?.toBooleanStrictOrNull() ?: false)
    }

    suspend fun getPopular(req: PageRequest = PageRequest()): PagedResult<MediaItem> =
        invokeJson("getPopular", ContractJson.encodeToString(req))

    suspend fun getLatest(req: PageRequest = PageRequest()): PagedResult<MediaItem> =
        invokeJson("getLatest", ContractJson.encodeToString(req))

    suspend fun getFeeds(): List<FeedDef> =
        if (hasMethod("getFeeds")) invokeJson("getFeeds") else emptyList()

    suspend fun loadFeed(
        feedId: String,
        filters: Map<String, JsonElement> = emptyMap(),
        req: PageRequest = PageRequest(),
    ): PagedResult<MediaItem> = invokeJson(
        "loadFeed",
        ContractJson.encodeToString(feedId),
        ContractJson.encodeToString(filters),
        ContractJson.encodeToString(req),
    )

    suspend fun getSearchFilters(): List<FilterDef> =
        if (hasMethod("getSearchFilters")) invokeJson("getSearchFilters") else emptyList()

    suspend fun search(
        query: String,
        filters: Map<String, JsonElement> = emptyMap(),
        req: PageRequest = PageRequest(),
    ): PagedResult<MediaItem> = invokeJson(
        "search",
        ContractJson.encodeToString(query),
        ContractJson.encodeToString(filters),
        ContractJson.encodeToString(req),
    )

    suspend fun resolveTagSearch(namespace: String, tag: String): TagSearchRoute? {
        if (!hasMethod("resolveTagSearch")) return null
        val raw = invokeRaw(
            method = "resolveTagSearch",
            jsonArgs = listOf(ContractJson.encodeToString(namespace), ContractJson.encodeToString(tag)),
            passCtx = false,
        )
        if (raw == "null") return null
        return decodeJsonContract("resolveTagSearch", raw)
    }

    suspend fun resolveDeepLink(urlOrText: String): DeepLinkTarget? {
        if (!hasMethod("resolveDeepLink")) return null
        val raw = invokeRaw(
            method = "resolveDeepLink",
            jsonArgs = listOf(ContractJson.encodeToString(urlOrText)),
            passCtx = false,
        )
        if (raw == "null") return null
        return decodeJsonContract("resolveDeepLink", raw)
    }

    suspend fun getDetail(mediaId: String, mediaType: MediaType): MediaDetail = invokeJson(
        "getDetail",
        ContractJson.encodeToString(mediaId),
        ContractJson.encodeToString(mediaType),
    )

    suspend fun getComicPages(mediaId: String, chapterId: String): List<ComicPage> = invokeJson(
        "getComicPages",
        ContractJson.encodeToString(mediaId),
        ContractJson.encodeToString(chapterId),
    )

    suspend fun resolveComicPage(
        page: ComicPage,
        attempt: Int = 0,
        lastError: String? = null,
    ): ImageRequest = invokeJson(
        "resolveComicPage",
        ContractJson.encodeToString(page),
        attempt.toString(),
        ContractJson.encodeToString(lastError),
    )

    suspend fun getNovelChapter(mediaId: String, chapterId: String): NovelContent = invokeJson(
        "getNovelChapter",
        ContractJson.encodeToString(mediaId),
        ContractJson.encodeToString(chapterId),
    )

    suspend fun getComments(
        mediaId: String,
        mediaType: MediaType,
        req: PageRequest = PageRequest(),
        parentId: String? = null,
    ): PagedResult<Comment> = invokeJson(
        "getComments",
        ContractJson.encodeToString(mediaId),
        ContractJson.encodeToString(mediaType),
        ContractJson.encodeToString(req),
        ContractJson.encodeToString(parentId),
    )

    suspend fun getChapterComments(
        mediaId: String,
        chapterId: String,
        req: PageRequest = PageRequest(),
        parentId: String? = null,
    ): PagedResult<Comment> = invokeJson(
        "getChapterComments",
        ContractJson.encodeToString(mediaId),
        ContractJson.encodeToString(chapterId),
        ContractJson.encodeToString(req),
        ContractJson.encodeToString(parentId),
    )

    suspend fun postComment(req: PostCommentRequest): Comment? {
        val raw = invokeRaw("postComment", listOf(ContractJson.encodeToString(req)))
        if (raw == "null") return null
        return decodeJsonContract("postComment", raw)
    }

    suspend fun likeComment(commentId: String, liked: Boolean) {
        invokeVoid("likeComment", ContractJson.encodeToString(commentId), liked.toString())
    }

    suspend fun getSettings(): List<SettingDef> =
        if (hasMethod("getSettings")) invokeJson("getSettings") else emptyList()

    suspend fun onSettingAction(key: String): String? {
        if (!hasMethod("onSettingAction")) return null
        val raw = invokeRaw("onSettingAction", listOf(ContractJson.encodeToString(key)))
        if (raw == "null") return null
        return decodeJsonContract("onSettingAction", raw)
    }

    suspend fun getAuthSchemes(): List<AuthScheme> =
        if (hasMethod("getAuthSchemes")) invokeJson("getAuthSchemes") else emptyList()

    suspend fun getAuthState(): AuthState? {
        if (!hasMethod("getAuthState")) return null
        val raw = invokeRaw("getAuthState", emptyList())
        if (raw == "null") return null
        return decodeJsonContract("getAuthState", raw)
    }

    suspend fun buildOAuthUrl(): String = invokeJson("buildOAuthUrl")

    suspend fun login(payload: Map<String, String>): AuthState =
        invokeJson("login", ContractJson.encodeToString(payload))

    suspend fun logout() {
        invokeVoid("logout")
    }

    private suspend inline fun <reified T> invokeJson(method: String, vararg jsonArgs: String): T {
        val raw = invokeRaw(method, jsonArgs.toList())
        return decodeJsonContract(method, raw)
    }

    private inline fun <reified T> decodeJsonContract(method: String, raw: String): T {
        return try {
            ContractJson.decodeFromString<T>(raw)
        } catch (_: Exception) {
            throw PluginException(
                code = PluginErrorCode.CONTRACT_VIOLATION,
                message = "Source returned invalid JSON for $method()",
            )
        }
    }

    private suspend fun invokeVoid(method: String, vararg jsonArgs: String) {
        invokeRaw(method, jsonArgs.toList())
    }

    private suspend fun invokeRaw(
        method: String,
        jsonArgs: List<String>,
        passCtx: Boolean = true,
    ): String = withContext(dispatcher) {
        check(!closed) { "QuickJsPluginSession '${manifest.id}' is already closed" }
        val callId = nextCallId++
        val deferred = CompletableDeferred<String>()
        pendingCalls[callId] = deferred
        val argsArrayJson = "[${jsonArgs.joinToString(",")}]"
        val script = "globalThis.__host_invoke_to_host($callId, ${ContractJson.encodeToString(method)}, $argsArrayJson, $passCtx);"
        try {
            quickJs.evaluate<Any?>(script)
            deferred.await()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            throw if (error is PluginException) error else decodePluginFailure(error.message.orEmpty())
        } finally {
            pendingCalls.remove(callId)
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        quickJs.close()
        if (ownHttpBridge) {
            httpBridge.close()
        }
    }

    companion object {
        private val logger = Logger.withTag("PluginEngine")

        /**
         * Creates an isolated QuickJS-kt session, injects `HostContext`, loads the plugin bundle,
         * and validates its `PluginManifest`.
         */
        suspend fun load(
            scriptCode: String,
            scriptName: String = "plugin.js",
            appInfo: HostAppInfo = HostAppInfo(),
            httpBridge: HostHttpBridge? = null,
            storageBridge: HostStorageBridge = InMemoryHostStorageBridge(),
            isEsModule: Boolean = false,
        ): QuickJsPluginSession {
            val dispatcher = Dispatchers.Default.limitedParallelism(1)
            val resolvedHttp = httpBridge ?: ManagedHostHttpBridge(
                networkClient = ManagedNetworkClient(),
                ownsNetworkClient = true,
            )
            val ownHttp = httpBridge == null

            return withContext(dispatcher) {
                val qjs = QuickJs.create(jobDispatcher = dispatcher)
                val pendingCalls = mutableMapOf<Long, CompletableDeferred<String>>()
                try {
                    installHostBridge(qjs, appInfo, resolvedHttp, storageBridge, pendingCalls)
                    qjs.evaluate<Any?>(PLUGIN_BOOTSTRAP_JS, filename = "plugin_bootstrap.js")

                    if (isEsModule) {
                        qjs.evaluate<Any?>(scriptCode, filename = scriptName, asModule = true)
                    } else {
                        qjs.evaluate<Any?>(scriptCode, filename = scriptName)
                    }

                    val manifestJson = qjs.evaluate<String>("globalThis.__host_get_manifest();")
                    val manifest = ContractJson.decodeFromString<PluginManifest>(manifestJson)
                    validateManifest(manifest)

                    QuickJsPluginSession(
                        quickJs = qjs,
                        dispatcher = dispatcher,
                        manifest = manifest,
                        httpBridge = resolvedHttp,
                        ownHttpBridge = ownHttp,
                        pendingCalls = pendingCalls,
                    )
                } catch (t: Throwable) {
                    qjs.close()
                    if (ownHttp) resolvedHttp.close()
                    if (t is PluginException || t is CancellationException) throw t
                    throw PluginException(
                        code = PluginErrorCode.SCRIPT_EXECUTION_ERROR,
                        message = "Source could not be loaded or has an invalid manifest",
                    )
                }
            }
        }

        private fun validateManifest(manifest: PluginManifest) {
            if (manifest.id.isBlank()) {
                throw PluginException(PluginErrorCode.CONTRACT_VIOLATION, "manifest.id must not be blank")
            }
            if (manifest.name.isBlank()) {
                throw PluginException(PluginErrorCode.CONTRACT_VIOLATION, "manifest.name must not be blank")
            }
            if (manifest.apiVersion != 1) {
                throw PluginException(
                    PluginErrorCode.CONTRACT_VIOLATION,
                    "Unsupported manifest.apiVersion=${manifest.apiVersion}, expected 1",
                )
            }
            if (manifest.mediaTypes.isEmpty()) {
                throw PluginException(
                    PluginErrorCode.CONTRACT_VIOLATION,
                    "manifest.mediaTypes must declare at least one media type",
                )
            }
        }

        private fun installHostBridge(
            qjs: QuickJs,
            appInfo: HostAppInfo,
            http: HostHttpBridge,
            storage: HostStorageBridge,
            pendingCalls: MutableMap<Long, CompletableDeferred<String>>,
        ) {
            qjs.define("__host_native") {
                function("onInvokeSuccess") { args ->
                    val callId = (args[0] as Number).toLong()
                    val json = (args[1] as? String) ?: "null"
                    pendingCalls.remove(callId)?.complete(json)
                }
                function("onInvokeError") { args ->
                    val callId = (args[0] as Number).toLong()
                    val message = args[1] as? String ?: ""
                    val status = (args.getOrNull(2) as? Number)?.toInt()
                    val retryAfter = args.getOrNull(3) as? String
                    pendingCalls.remove(callId)?.completeExceptionally(decodePluginFailure(message, status, retryAfter))
                }
                function("appInfoJson") {
                    """{"version":${ContractJson.encodeToString(appInfo.version)},"platform":${ContractJson.encodeToString(appInfo.platform)},"locale":${ContractJson.encodeToString(appInfo.locale)}}"""
                }
                asyncFunction("httpRequest") { args ->
                    val reqJson = args[0] as String
                    val options = ContractJson.decodeFromString<HttpRequestOptions>(reqJson)
                    val res = try {
                        http.request(options)
                    } catch (ex: PluginException) {
                        throw RuntimeException(encodePluginException(ex), ex)
                    }
                    ContractJson.encodeToString(res)
                }
                asyncFunction("httpGetCookies") { args ->
                    val url = args[0] as String
                    ContractJson.encodeToString(http.getCookies(url))
                }
                asyncFunction("httpSetCookies") { args ->
                    val url = args[0] as String
                    val cookies = ContractJson.decodeFromString<List<CookieItem>>(args[1] as String)
                    http.setCookies(url, cookies)
                    "ok"
                }
                asyncFunction("httpClearCookies") { args ->
                    val domain = args.getOrNull(0) as? String
                    http.clearCookies(domain)
                    "ok"
                }
                function("htmlSelect") { args ->
                    HostHtmlBridge.selectJson(args[0] as String, args[1] as String, args[2] as String)
                }
                function("htmlText") { args ->
                    HostHtmlBridge.documentText(args[0] as String, args[1] as String)
                }
                function("md5Hex") { args -> HostCryptoBridge.md5Hex(args[0] as String) }
                function("sha256Hex") { args -> HostCryptoBridge.sha256Hex(args[0] as String) }
                function("sha256Base64Url") { args -> HostCryptoBridge.sha256Base64Url(args[0] as String) }
                function("hmacHex") { args ->
                    HostCryptoBridge.hmacHex(args[0] as String, args[1] as String, args[2] as String)
                }
                function("aesEncrypt") { args ->
                    HostCryptoBridge.aesEncrypt(ContractJson.decodeFromString<AesBridgeRequest>(args[0] as String))
                }
                function("aesDecrypt") { args ->
                    HostCryptoBridge.aesDecrypt(ContractJson.decodeFromString<AesBridgeRequest>(args[0] as String))
                }
                function("base64Encode") { args -> HostCryptoBridge.base64Encode(args[0] as String) }
                function("base64Decode") { args -> HostCryptoBridge.base64Decode(args[0] as String) }
                function("randomBytesHex") { args -> HostCryptoBridge.randomBytesHex((args[0] as Number).toInt()) }

                asyncFunction("storageGet") { args -> storage.get(args[0] as String) }
                asyncFunction("storageSet") { args ->
                    storage.set(args[0] as String, args[1] as String)
                    "ok"
                }
                asyncFunction("storageRemove") { args ->
                    storage.remove(args[0] as String)
                    "ok"
                }
                asyncFunction("secretGet") { args -> storage.getSecret(args[0] as String) }
                asyncFunction("secretSet") { args ->
                    storage.setSecret(args[0] as String, args[1] as String)
                    "ok"
                }
                asyncFunction("secretRemove") { args ->
                    storage.removeSecret(args[0] as String)
                    "ok"
                }
                function("settingGetJson") { args -> storage.getSettingJson(args[0] as String) }

                function("log") { args ->
                    val level = args[0] as String
                    when (level) {
                        "debug" -> logger.d { "Plugin debug event" }
                        "info" -> logger.i { "Plugin information event" }
                        "warn" -> logger.w { "Plugin warning event" }
                        "error" -> logger.e { "Plugin error event" }
                    }
                }
            }
        }

        private fun encodePluginException(ex: PluginException): String = when (ex.code) {
            PluginErrorCode.CHALLENGE_REQUIRED ->
                "PLUGIN_ERR::CHALLENGE_REQUIRED::${ex.challengeUrl.orEmpty()}|${ex.message}"
            PluginErrorCode.AUTH_EXPIRED ->
                "PLUGIN_ERR::AUTH_EXPIRED::"
            PluginErrorCode.RATE_LIMITED ->
                "PLUGIN_ERR::RATE_LIMITED::${ex.retryAfterMs?.toString().orEmpty()}"
            PluginErrorCode.NETWORK_ERROR ->
                "PLUGIN_ERR::NETWORK_ERROR::"
            PluginErrorCode.SOURCE_UNAVAILABLE ->
                "PLUGIN_ERR::SOURCE_UNAVAILABLE::"
            else -> "Source request failed"
        }
    }
}

private fun decodePluginFailure(message: String, status: Int? = null, retryAfter: String? = null): PluginException {
    return when {
        "PLUGIN_ERR::CHALLENGE_REQUIRED::" in message -> {
            val url = message.substringAfter("PLUGIN_ERR::CHALLENGE_REQUIRED::").substringBefore('|')
            PluginException(PluginErrorCode.CHALLENGE_REQUIRED, "Source challenge required", challengeUrl = url)
        }
        "PLUGIN_ERR::AUTH_EXPIRED::" in message ->
            PluginException(PluginErrorCode.AUTH_EXPIRED, "Source sign-in required")
        "PLUGIN_ERR::RATE_LIMITED::" in message -> PluginException(
            PluginErrorCode.RATE_LIMITED,
            "Rate limited by source",
            retryAfterMs = message.substringAfter("PLUGIN_ERR::RATE_LIMITED::").toLongOrNull(),
        )
        "PLUGIN_ERR::NETWORK_ERROR::" in message ->
            PluginException(PluginErrorCode.NETWORK_ERROR, "Source HTTP request failed")
        "PLUGIN_ERR::SOURCE_UNAVAILABLE::" in message ->
            PluginException(PluginErrorCode.SOURCE_UNAVAILABLE, "Source service unavailable")
        else -> status?.let { sourceHttpFailure(it, retryAfter) }
            ?: PluginException(PluginErrorCode.SCRIPT_EXECUTION_ERROR, "Source operation failed")
    }
}

private const val PLUGIN_BOOTSTRAP_JS = """
(function () {
  const native = globalThis.__host_native;

  function wrapNode(raw, baseUrl) {
    if (!raw) return null;
    return {
      tagName: raw.tagName,
      text: raw.text,
      ownText: raw.ownText,
      html: raw.html,
      attr(name) {
        return Object.prototype.hasOwnProperty.call(raw.attrs, name) ? raw.attrs[name] : null;
      },
      absUrl(attrName) {
        return Object.prototype.hasOwnProperty.call(raw.absAttrs, attrName) ? raw.absAttrs[attrName] : null;
      },
      select(cssQuery) {
        const list = JSON.parse(native.htmlSelect(raw.html, baseUrl, cssQuery));
        return list.map(n => wrapNode(n, baseUrl));
      },
      selectFirst(cssQuery) {
        const list = JSON.parse(native.htmlSelect(raw.html, baseUrl, cssQuery));
        return list.length > 0 ? wrapNode(list[0], baseUrl) : null;
      }
    };
  }

  const ctx = {
    app: JSON.parse(native.appInfoJson()),
    http: {
      async request(req) {
        const normalized = Object.assign({}, req);
        if (normalized.body && typeof normalized.body === "object") {
          normalized.formBody = normalized.body;
          delete normalized.body;
        }
        const raw = await native.httpRequest(JSON.stringify(normalized));
        return JSON.parse(raw);
      },
      async getCookies(url) {
        return JSON.parse(await native.httpGetCookies(url));
      },
      async setCookies(url, cookies) {
        await native.httpSetCookies(url, JSON.stringify(cookies));
      },
      async clearCookies(domain) {
        await native.httpClearCookies(domain ?? null);
      }
    },
    html: {
      parse(html, baseUrl) {
        const base = baseUrl || "";
        return {
          select(cssQuery) {
            const list = JSON.parse(native.htmlSelect(html, base, cssQuery));
            return list.map(n => wrapNode(n, base));
          },
          selectFirst(cssQuery) {
            const list = JSON.parse(native.htmlSelect(html, base, cssQuery));
            return list.length > 0 ? wrapNode(list[0], base) : null;
          },
          text() {
            return native.htmlText(html, base);
          }
        };
      }
    },
    crypto: {
      md5Hex: (s) => native.md5Hex(String(s)),
      sha256Hex: (s) => native.sha256Hex(String(s)),
      sha256Base64Url: (s) => native.sha256Base64Url(String(s)),
      hmacHex: (algo, key, data) => native.hmacHex(algo, String(key), String(data)),
      aesEncrypt: (opts) => native.aesEncrypt(JSON.stringify(opts)),
      aesDecrypt: (opts) => native.aesDecrypt(JSON.stringify(opts)),
      base64Encode: (s) => native.base64Encode(String(s)),
      base64Decode: (s) => native.base64Decode(String(s)),
      randomBytesHex: (len) => native.randomBytesHex(len)
    },
    storage: {
      get: (k) => native.storageGet(k),
      set: (k, v) => native.storageSet(k, String(v)),
      remove: (k) => native.storageRemove(k),
      getSecret: (k) => native.secretGet(k),
      setSecret: (k, v) => native.secretSet(k, String(v)),
      removeSecret: (k) => native.secretRemove(k),
      getSetting: (k) => {
        const raw = native.settingGetJson(k);
        return raw == null ? undefined : JSON.parse(raw);
      }
    },
    log: {
      debug: () => native.log("debug"),
      info: () => native.log("info"),
      warn: () => native.log("warn"),
      error: () => native.log("error")
    },
    errors: {
      challengeRequired: (url, msg) => new Error("PLUGIN_ERR::CHALLENGE_REQUIRED::" + url + "|" + (msg || "Challenge required")),
      authExpired: (msg) => new Error("PLUGIN_ERR::AUTH_EXPIRED::" + (msg || "Auth expired")),
      rateLimited: (retryAfterMs) => new Error("PLUGIN_ERR::RATE_LIMITED::" + (retryAfterMs ?? "")),
      networkError: (msg) => new Error("PLUGIN_ERR::NETWORK_ERROR::" + (msg || "Network error"))
    }
  };

  globalThis.__registered_plugin = null;
  globalThis.definePlugin = function (plugin) {
    globalThis.__registered_plugin = plugin;
    return plugin;
  };

  globalThis.__host_get_manifest = function () {
    const p = globalThis.__registered_plugin;
    if (!p || !p.manifest) {
      throw new Error("Plugin did not register itself via definePlugin(...)");
    }
    return JSON.stringify(p.manifest);
  };

  globalThis.__host_has_method = function (method) {
    const p = globalThis.__registered_plugin;
    return Boolean(p && typeof p[method] === "function");
  };

  globalThis.__host_invoke = async function (method, args, passCtx, callContext) {
    const p = globalThis.__registered_plugin;
    if (!p) throw new Error("No plugin registered");
    const fn = p[method];
    if (typeof fn !== "function") {
      if (method === "init") return "null";
      throw new Error("Plugin does not implement method: " + method);
    }
    const callArgs = passCtx === false ? args : [callContext || ctx, ...args];
    const res = await fn.apply(p, callArgs);
    return JSON.stringify(res === undefined ? null : res);
  };

  globalThis.__host_invoke_to_host = function (callId, method, args, passCtx) {
    let status;
    let retryAfter;
    const callContext = Object.assign({}, ctx, {
      http: Object.assign({}, ctx.http, {
        async request(req) {
          const response = await ctx.http.request(req);
          status = response.status;
          const retryHeader = Object.entries(response.headers || {})
            .find(([name]) => name.toLowerCase() === "retry-after");
          retryAfter = retryHeader ? retryHeader[1] : undefined;
          return response;
        }
      })
    });
    Promise.resolve()
      .then(() => globalThis.__host_invoke(method, args, passCtx, callContext))
      .then(
        (json) => native.onInvokeSuccess(callId, json),
        (err) => native.onInvokeError(callId, err && err.message ? String(err.message) : String(err), status ?? null, retryAfter ?? null)
      );
  };
})();
"""
