package com.miori.core.database.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.miori.core.database.AppDatabase
import com.miori.core.model.ContractJson
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString

class AppSettingsRepository(
    private val database: AppDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val queries get() = database.appDatabaseQueries
    private val updateMutex = Mutex()

    fun observeSettings(): Flow<AppSettings> =
        queries.selectAppSetting(SETTINGS_KEY)
            .asFlow()
            .mapToOneOrNull(ioDispatcher)
            .map { raw -> decodeSettings(raw) }

    suspend fun getSettings(): AppSettings = withContext(ioDispatcher) {
        val raw = queries.selectAppSetting(SETTINGS_KEY).executeAsOneOrNull()
        decodeSettings(raw)
    }

    suspend fun update(transform: (AppSettings) -> AppSettings): AppSettings =
        withContext(ioDispatcher) {
            updateMutex.withLock {
                val current = decodeSettings(queries.selectAppSetting(SETTINGS_KEY).executeAsOneOrNull())
                val next = transform(current)
                queries.upsertAppSetting(SETTINGS_KEY, ContractJson.encodeToString(next))
                next
            }
        }

    suspend fun getRawValue(key: String): String? = withContext(ioDispatcher) {
        queries.selectAppSetting(key).executeAsOneOrNull()
    }

    suspend fun setRawValue(key: String, value: String) = withContext(ioDispatcher) {
        queries.upsertAppSetting(key, value)
    }

    private fun decodeSettings(raw: String?): AppSettings {
        if (raw.isNullOrBlank()) return AppSettings()
        return runCatching { ContractJson.decodeFromString<AppSettings>(raw) }
            .getOrDefault(AppSettings())
    }

    companion object {
        private const val SETTINGS_KEY = "app_settings_json"
    }
}
