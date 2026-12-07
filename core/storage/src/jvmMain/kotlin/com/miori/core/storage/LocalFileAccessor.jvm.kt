package com.miori.core.storage

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import java.io.File
import java.util.zip.ZipFile

actual class PlatformFileContext

actual class LocalFileAccessor actual constructor(
    private val context: PlatformFileContext,
) {
    actual suspend fun readZipEntryBytes(archivePath: String, entryName: String): ByteArray =
        withContext(Dispatchers.IO) {
            val file = resolveLocalFile(archivePath)
            ZipFile(file).use { zip ->
                val entry = zip.getEntry(entryName)
                    ?: error("Zip entry not found: $entryName in $archivePath")
                zip.getInputStream(entry).use { it.readBytes() }
            }
        }

    actual suspend fun readFileBytes(path: String): ByteArray =
        withContext(Dispatchers.IO) {
            resolveLocalFile(path).readBytes()
        }

    actual suspend fun listZipEntries(archivePath: String): List<String> =
        withContext(Dispatchers.IO) {
            val file = resolveLocalFile(archivePath)
            runCatching {
                ZipFile(file).use { zip ->
                    zip.entries().asSequence()
                        .filter { !it.isDirectory }
                        .map { it.name }
                        .toList()
                }
            }.getOrDefault(emptyList())
        }

    private fun resolveLocalFile(uriOrPath: String): File {
        return if (uriOrPath.startsWith("file://")) {
            File(java.net.URI(uriOrPath))
        } else {
            File(uriOrPath)
        }
    }
}

actual fun platformOkioFileSystem(): FileSystem = FileSystem.SYSTEM

actual fun platformDownloadCacheDir(context: PlatformFileContext): Path =
    File(System.getProperty("user.home"), ".miori/downloads").absolutePath.toPath()
