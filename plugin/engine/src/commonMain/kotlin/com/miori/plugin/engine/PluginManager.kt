package com.miori.plugin.engine

import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.database.repository.PluginRepoRecord
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.ContractJson
import com.miori.core.model.HttpCachePolicy
import com.miori.core.model.HttpRequestOptions
import com.miori.core.model.PluginErrorCode
import com.miori.core.model.PluginException
import com.miori.core.model.PluginRepoIndex
import com.miori.core.model.RepoPluginEntry
import com.miori.core.network.ManagedNetworkClient
import com.miori.plugin.engine.bridge.DatabaseHostStorageBridge
import com.miori.plugin.engine.bridge.ManagedHostHttpBridge
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonElement

/**
 * Manages installed source plugins, external repository subscriptions, persistent plugin storage,
 * and isolated [QuickJsPluginSession] lifecycles.
 */
class PluginManager(
    private val pluginRepository: PluginRepository,
    private val networkClient: ManagedNetworkClient,
    private val appInfo: HostAppInfo = HostAppInfo(),
) {
    private data class CachedEntry(
        val session: QuickJsPluginSession,
        val storageBridge: DatabaseHostStorageBridge,
        val updatedAt: Long,
    )

    private val mutex = Mutex()
    private val sessions = mutableMapOf<String, CachedEntry>()

    suspend fun getSession(pluginId: String): QuickJsPluginSession {
        val record = pluginRepository.getPlugin(pluginId)
            ?: throw PluginException(PluginErrorCode.CONTRACT_VIOLATION, "Plugin '$pluginId' is not installed")
        if (!record.enabled) {
            throw PluginException(PluginErrorCode.CONTRACT_VIOLATION, "Plugin '$pluginId' is disabled")
        }

        return mutex.withLock {
            val existing = sessions[pluginId]
            if (existing != null && existing.updatedAt == record.updatedAt) {
                return@withLock existing.session
            }
            existing?.session?.close()
            val storageBridge = DatabaseHostStorageBridge(
                pluginId = record.manifest.id,
                pluginRepository = pluginRepository,
                initialSettings = record.settingsJson,
            )
            val httpBridge = ManagedHostHttpBridge(
                sourceId = record.manifest.id,
                rateLimit = record.manifest.rateLimit,
                networkClient = networkClient,
            )
            val session = QuickJsPluginSession.load(
                scriptCode = record.scriptCode,
                scriptName = "${record.manifest.id}.js",
                appInfo = appInfo,
                httpBridge = httpBridge,
                storageBridge = storageBridge,
            )
            try {
                session.init()
            } catch (t: Throwable) {
                session.close()
                throw t
            }
            sessions[pluginId] = CachedEntry(
                session = session,
                storageBridge = storageBridge,
                updatedAt = record.updatedAt,
            )
            session
        }
    }

    suspend fun installFromScript(
        scriptCode: String,
        scriptName: String = "plugin.js",
        repoUrl: String? = null,
        scriptUrl: String? = null,
    ): InstalledPluginRecord {
        val probe = QuickJsPluginSession.load(
            scriptCode = scriptCode,
            scriptName = scriptName,
            appInfo = appInfo,
        )
        val manifest = try {
            probe.manifest
        } finally {
            probe.close()
        }
        val saved = pluginRepository.upsertPlugin(
            manifest = manifest,
            scriptCode = scriptCode,
            repoUrl = repoUrl,
            scriptUrl = scriptUrl,
        )
        evictSession(manifest.id)
        return saved
    }

    suspend fun installFromUrl(
        scriptUrl: String,
        repoUrl: String? = null,
    ): InstalledPluginRecord {
        val response = networkClient.requestText(
            sourceId = "__plugin_installer__",
            rateLimit = null,
            options = HttpRequestOptions(
                url = scriptUrl.trim(),
                cachePolicy = HttpCachePolicy.NO_CACHE,
            ),
        )
        if (response.status !in 200..299 || response.text.isBlank()) {
            throw PluginException(
                PluginErrorCode.NETWORK_ERROR,
                "Failed to download plugin from $scriptUrl (HTTP ${response.status})",
            )
        }
        return installFromScript(
            scriptCode = response.text,
            scriptName = scriptUrl.substringAfterLast('/').ifBlank { "plugin.js" },
            repoUrl = repoUrl,
            scriptUrl = scriptUrl.trim(),
        )
    }

    suspend fun subscribeAndFetchRepo(repoUrl: String): Pair<PluginRepoRecord, PluginRepoIndex> {
        val cleanUrl = repoUrl.trim()
        val index = fetchRepoIndex(cleanUrl)
        val repoName = index.name?.takeIf { it.isNotBlank() }
            ?: cleanUrl.substringAfter("://").substringBefore('/')
        val saved = pluginRepository.upsertRepo(
            url = cleanUrl,
            name = repoName,
            lastSyncedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
        )
        return saved to index
    }

    suspend fun fetchRepoIndex(repoUrl: String): PluginRepoIndex {
        val cleanUrl = repoUrl.trim()
        val response = networkClient.requestText(
            sourceId = "__plugin_repo__",
            rateLimit = null,
            options = HttpRequestOptions(
                url = cleanUrl,
                cachePolicy = HttpCachePolicy.NO_CACHE,
            ),
        )
        if (response.status !in 200..299) {
            throw PluginException(
                PluginErrorCode.NETWORK_ERROR,
                "Failed to fetch plugin repo $cleanUrl (HTTP ${response.status})",
            )
        }
        val raw = response.text.trim()
        return try {
            if (raw.startsWith("[")) {
                PluginRepoIndex(plugins = ContractJson.decodeFromString<List<RepoPluginEntry>>(raw))
            } else {
                ContractJson.decodeFromString<PluginRepoIndex>(raw)
            }
        } catch (t: Throwable) {
            throw PluginException(
                PluginErrorCode.CONTRACT_VIOLATION,
                "Invalid plugin repository index JSON: ${t.message}",
                cause = t,
            )
        }
    }

    suspend fun setPluginEnabled(pluginId: String, enabled: Boolean) {
        pluginRepository.setPluginEnabled(pluginId, enabled)
        if (!enabled) {
            evictSession(pluginId)
        }
    }

    suspend fun updatePluginSettings(pluginId: String, settings: Map<String, JsonElement>) {
        pluginRepository.updatePluginSettings(pluginId, settings)
        mutex.withLock {
            sessions[pluginId]?.storageBridge?.updateSettings(settings)
        }
    }

    suspend fun uninstallPlugin(pluginId: String) {
        evictSession(pluginId)
        pluginRepository.deletePlugin(pluginId)
    }

    suspend fun evictSession(pluginId: String) {
        mutex.withLock {
            sessions.remove(pluginId)?.session?.close()
        }
    }

    suspend fun closeAll() {
        mutex.withLock {
            sessions.values.forEach { it.session.close() }
            sessions.clear()
        }
    }
}
