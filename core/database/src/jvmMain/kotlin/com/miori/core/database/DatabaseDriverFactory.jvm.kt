package com.miori.core.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import java.util.Properties

actual class PlatformDatabaseContext(
    val dbFile: File = File(System.getProperty("user.home"), ".miori/miori.db"),
)

actual class DatabaseDriverFactory actual constructor(
    private val context: PlatformDatabaseContext,
) {
    actual fun createDriver(): SqlDriver {
        context.dbFile.parentFile?.mkdirs()
        val driver = JdbcSqliteDriver(
            url = "jdbc:sqlite:${context.dbFile.absolutePath}",
            properties = Properties().apply {
                put("foreign_keys", "true")
                put("busy_timeout", "5000")
                put("journal_mode", "WAL")
            },
        )
        initializeSchemaIfNeeded(driver)
        return driver
    }
}

fun createInMemoryAppDatabase(): AppDatabase {
    val driver = JdbcSqliteDriver(
        url = JdbcSqliteDriver.IN_MEMORY,
        properties = Properties().apply {
            put("foreign_keys", "true")
            put("busy_timeout", "5000")
        },
    )
    initializeSchemaIfNeeded(driver)
    return AppDatabase(driver)
}

private fun initializeSchemaIfNeeded(driver: SqlDriver) {
    driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
    val version = driver.executeQuery(
        identifier = null,
        sql = "PRAGMA user_version;",
        mapper = { cursor ->
            val value = if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L
            QueryResult.Value(value)
        },
        parameters = 0,
    ).value
    if (version == 0L) {
        AppDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA user_version = ${AppDatabase.Schema.version};", 0)
    } else if (version < AppDatabase.Schema.version) {
        AppDatabase.Schema.migrate(driver, version, AppDatabase.Schema.version)
        driver.execute(null, "PRAGMA user_version = ${AppDatabase.Schema.version};", 0)
    }
}
