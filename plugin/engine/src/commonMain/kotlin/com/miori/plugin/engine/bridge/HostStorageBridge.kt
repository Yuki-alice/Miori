package com.miori.plugin.engine.bridge

interface HostStorageBridge {
    suspend fun get(key: String): String?
    suspend fun set(key: String, value: String)
    suspend fun remove(key: String)
    suspend fun getSecret(key: String): String?
    suspend fun setSecret(key: String, value: String)
    suspend fun removeSecret(key: String)
    fun getSettingJson(key: String): String?
}

class InMemoryHostStorageBridge(
    private val initialSettingsJson: Map<String, String> = emptyMap(),
) : HostStorageBridge {
    private val data = mutableMapOf<String, String>()
    private val secrets = mutableMapOf<String, String>()
    private val settings = initialSettingsJson.toMutableMap()

    override suspend fun get(key: String): String? = data[key]
    override suspend fun set(key: String, value: String) { data[key] = value }
    override suspend fun remove(key: String) { data.remove(key) }
    override suspend fun getSecret(key: String): String? = secrets[key]
    override suspend fun setSecret(key: String, value: String) { secrets[key] = value }
    override suspend fun removeSecret(key: String) { secrets.remove(key) }
    override fun getSettingJson(key: String): String? = settings[key]
}
