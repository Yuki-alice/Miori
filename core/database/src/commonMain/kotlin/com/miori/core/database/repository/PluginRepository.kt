package com.miori.core.database.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.miori.core.database.AppDatabase
import com.miori.core.database.Installed_plugin
import com.miori.core.database.Plugin_repo
import com.miori.core.model.ContractJson
import com.miori.core.model.PluginManifest
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonElement
import kotlin.time.Clock

class PluginRepository(
    private val database: AppDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val queries get() = database.appDatabaseQueries

    fun observeRepos(): Flow<List<PluginRepoRecord>> =
        queries.selectAllPluginRepos()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toRecord() } }

    suspend fun getRepos(): List<PluginRepoRecord> = withContext(ioDispatcher) {
        queries.selectAllPluginRepos().executeAsList().map { it.toRecord() }
    }

    suspend fun upsertRepo(
        url: String,
        name: String,
        lastSyncedAt: Long? = null,
    ): PluginRepoRecord = withContext(ioDispatcher) {
        val now = nowMillis()
        val id = stableId("repo", url)
        queries.upsertPluginRepo(
            id = id,
            url = url,
            name = name,
            added_at = now,
            last_synced_at = lastSyncedAt,
        )
        queries.selectAllPluginRepos().executeAsList().first { it.url == url }.toRecord()
    }

    suspend fun markRepoSynced(repoId: String, name: String) = withContext(ioDispatcher) {
        queries.updatePluginRepoSynced(last_synced_at = nowMillis(), name = name, id = repoId)
    }

    suspend fun deleteRepo(repoId: String) = withContext(ioDispatcher) {
        queries.deletePluginRepoById(repoId)
    }

    fun observePlugins(): Flow<List<InstalledPluginRecord>> =
        queries.selectAllPlugins()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toRecord() } }

    fun observeEnabledPlugins(): Flow<List<InstalledPluginRecord>> =
        queries.selectEnabledPlugins()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toRecord() } }

    suspend fun getAllPlugins(): List<InstalledPluginRecord> = withContext(ioDispatcher) {
        queries.selectAllPlugins().executeAsList().map { it.toRecord() }
    }

    suspend fun getEnabledPlugins(): List<InstalledPluginRecord> = withContext(ioDispatcher) {
        queries.selectEnabledPlugins().executeAsList().map { it.toRecord() }
    }

    suspend fun getPlugin(pluginId: String): InstalledPluginRecord? = withContext(ioDispatcher) {
        queries.selectPluginById(pluginId).executeAsOneOrNull()?.toRecord()
    }

    suspend fun upsertPlugin(
        manifest: PluginManifest,
        scriptCode: String,
        repoUrl: String? = null,
        scriptUrl: String? = null,
    ): InstalledPluginRecord = withContext(ioDispatcher) {
        val now = nowMillis()
        queries.upsertPlugin(
            id = manifest.id,
            name = manifest.name,
            version = manifest.version,
            api_version = manifest.apiVersion.toLong(),
            min_app_version = manifest.minAppVersion,
            lang = manifest.lang,
            media_types_json = ContractJson.encodeToString(manifest.mediaTypes),
            nsfw = if (manifest.nsfw) 1L else 0L,
            base_urls_json = ContractJson.encodeToString(manifest.baseUrls),
            icon_url = manifest.iconUrl,
            description = manifest.description,
            capabilities_json = ContractJson.encodeToString(manifest.capabilities),
            rate_limit_json = manifest.rateLimit?.let { ContractJson.encodeToString(it) },
            repo_url = repoUrl,
            script_url = scriptUrl,
            script_code = scriptCode,
            settings_json = "{}",
            enabled = 1L,
            installed_at = now,
            updated_at = now,
        )
        queries.selectPluginById(manifest.id).executeAsOne().toRecord()
    }

    suspend fun setPluginEnabled(pluginId: String, enabled: Boolean) = withContext(ioDispatcher) {
        queries.updatePluginEnabled(
            enabled = if (enabled) 1L else 0L,
            updated_at = nowMillis(),
            id = pluginId,
        )
    }

    suspend fun updatePluginSettings(
        pluginId: String,
        settings: Map<String, JsonElement>,
    ) = withContext(ioDispatcher) {
        queries.updatePluginSettings(
            settings_json = ContractJson.encodeToString(settings),
            updated_at = nowMillis(),
            id = pluginId,
        )
    }

    suspend fun deletePlugin(pluginId: String) = withContext(ioDispatcher) {
        queries.deletePluginById(pluginId)
    }

    suspend fun getKv(pluginId: String, key: String, isSecret: Boolean): String? =
        withContext(ioDispatcher) {
            queries.selectPluginKv(
                plugin_id = pluginId,
                key = key,
                is_secret = if (isSecret) 1L else 0L,
            ).executeAsOneOrNull()
        }

    suspend fun setKv(pluginId: String, key: String, value: String, isSecret: Boolean) =
        withContext(ioDispatcher) {
            queries.upsertPluginKv(
                plugin_id = pluginId,
                key = key,
                value_ = value,
                is_secret = if (isSecret) 1L else 0L,
            )
        }

    suspend fun deleteKv(pluginId: String, key: String, isSecret: Boolean) =
        withContext(ioDispatcher) {
            queries.deletePluginKv(
                plugin_id = pluginId,
                key = key,
                is_secret = if (isSecret) 1L else 0L,
            )
        }

    private fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

    private fun stableId(prefix: String, raw: String): String {
        val hash = raw.fold(1125899906842597L) { acc, c -> acc * 31L + c.code.toLong() }
        return "${prefix}_${hash.toULong().toString(16)}"
    }
}

private fun Plugin_repo.toRecord() = PluginRepoRecord(
    id = id,
    url = url,
    name = name,
    addedAt = added_at,
    lastSyncedAt = last_synced_at,
)

private fun Installed_plugin.toRecord(): InstalledPluginRecord {
    val manifest = PluginManifest(
        id = id,
        name = name,
        version = version,
        apiVersion = api_version.toInt(),
        minAppVersion = min_app_version,
        lang = lang,
        mediaTypes = runCatching {
            ContractJson.decodeFromString<List<com.miori.core.model.MediaType>>(media_types_json)
        }.getOrDefault(listOf(com.miori.core.model.MediaType.COMIC)),
        nsfw = nsfw == 1L,
        baseUrls = runCatching { ContractJson.decodeFromString<List<String>>(base_urls_json) }.getOrDefault(emptyList()),
        iconUrl = icon_url,
        description = description,
        capabilities = runCatching {
            ContractJson.decodeFromString<List<com.miori.core.model.PluginCapability>>(capabilities_json)
        }.getOrDefault(emptyList()),
        rateLimit = rate_limit_json?.let { runCatching { ContractJson.decodeFromString<com.miori.core.model.RateLimitConfig>(it) }.getOrNull() },
    )
    val settings = runCatching { ContractJson.decodeFromString<Map<String, JsonElement>>(settings_json) }
        .getOrDefault(emptyMap())
    return InstalledPluginRecord(
        manifest = manifest,
        repoUrl = repo_url,
        scriptUrl = script_url,
        scriptCode = script_code,
        settingsJson = settings,
        enabled = enabled == 1L,
        installedAt = installed_at,
        updatedAt = updated_at,
    )
}
