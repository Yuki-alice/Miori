package com.miori.shared.reader

import com.miori.core.database.DatabaseDriverFactory
import com.miori.core.database.PlatformDatabaseContext
import com.miori.core.storage.PlatformFileContext
import java.nio.file.Files
import okio.Path.Companion.toPath

internal actual fun createResumeTestStorage(): ResumeTestStorage {
    val directory = Files.createTempDirectory("reader-resume-").toFile()
    return object : ResumeTestStorage {
        override val path = directory.absolutePath.toPath()
        override val fileContext = PlatformFileContext()
        override fun openDatabase() =
            DatabaseDriverFactory(PlatformDatabaseContext(directory.resolve("reader.db"))).createDriver()
        override fun close() { directory.deleteRecursively() }
    }
}
