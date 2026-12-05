package com.miori.plugin.engine.bridge

import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.ContractJson
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonElement

/**
 * Persistent [HostStorageBridge] backed by SQLDelight `plugin_kv` and an in-memory settings
 * snapshot synchronized with `installed_plugin.settings_json`.
 */
class DatabaseHostStorageBridge(
    private val pluginId: String,
    private val pluginRepository: PluginRepository,
    initialSettings: Map<String, JsonElement> = emptyMap(),
) : HostStorageBridge {

    @Volatile
    private var settingsSnapshot: Map<String, String> = initialSettings.mapValues { (_, v) ->
        ContractJson.encodeToString(v)
    }

    fun updateSettings(settings: Map<String, JsonElement>) {
        settingsSnapshot = settings.mapValues { (_, v) -> ContractJson.encodeToString(v) }
    }

    override suspend fun get(key: String): String? =
        pluginRepository.getKv(pluginId, key, isSecret = false)

    override suspend fun set(key: String, value: String) {
        pluginRepository.setKv(pluginId, key, value, isSecret = false)
    }

    override suspend fun remove(key: String) {
        pluginRepository.deleteKv(pluginId, key, isSecret = false)
    }

    override suspend fun getSecret(key: String): String? =
        pluginRepository.getKv(pluginId, key, isSecret = true)

    override suspend fun setSecret(key: String, value: String) {
        pluginRepository.setKv(pluginId, key, value, isSecret = true)
    }

    override suspend fun removeSecret(key: String) {
        pluginRepository.deleteKv(pluginId, key, isSecret = true)
    }

    override fun getSettingJson(key: String): String? = settingsSnapshot[key]
}
