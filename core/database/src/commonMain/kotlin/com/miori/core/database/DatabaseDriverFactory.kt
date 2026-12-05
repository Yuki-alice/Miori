package com.miori.core.database

import app.cash.sqldelight.db.SqlDriver

expect class PlatformDatabaseContext

expect class DatabaseDriverFactory(context: PlatformDatabaseContext) {
    fun createDriver(): SqlDriver
}

fun createAppDatabase(driverFactory: DatabaseDriverFactory): AppDatabase {
    return AppDatabase(driverFactory.createDriver())
}
