package com.miori.shared.reader

import androidx.test.platform.app.InstrumentationRegistry
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.miori.core.database.AppDatabase
import com.miori.core.storage.PlatformFileContext
import java.io.File
import java.util.UUID
import okio.Path.Companion.toPath

internal actual fun createResumeTestStorage(): ResumeTestStorage {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val name = "reader-resume-${UUID.randomUUID()}"
    val directory = File(context.cacheDir, name).apply { mkdirs() }
    return object : ResumeTestStorage {
        override val path = directory.absolutePath.toPath()
        override val fileContext = PlatformFileContext(context)
        override fun openDatabase() = AndroidSqliteDriver(AppDatabase.Schema, context, name)
        override fun close() {
            context.deleteDatabase(name)
            directory.deleteRecursively()
        }
    }
}
