package com.miori.core.storage

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import java.io.File
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream

actual class PlatformFileContext(val androidContext: Context)

actual class LocalFileAccessor actual constructor(
    private val context: PlatformFileContext,
) {
    private val resolver: ContentResolver get() = context.androidContext.contentResolver

    actual suspend fun readZipEntryBytes(archivePath: String, entryName: String): ByteArray =
        withContext(Dispatchers.IO) {
            if (!archivePath.startsWith("content://")) {
                return@withContext ZipFile(File(archivePath)).use { zip ->
                    val entry = zip.getEntry(entryName)
                        ?: error("Zip entry not found: $entryName")
                    zip.getInputStream(entry).use { it.readBytes() }
                }
            }
            val uri = Uri.parse(archivePath)
            resolver.openInputStream(uri)?.use { stream ->
                ZipInputStream(stream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && entry.name == entryName) {
                            return@withContext zis.readBytes()
                        }
                        entry = zis.nextEntry
                    }
                }
            }
            error("Zip entry not found: $entryName in $archivePath")
        }

    actual suspend fun readFileBytes(path: String): ByteArray =
        withContext(Dispatchers.IO) {
            if (path.startsWith("content://")) {
                resolver.openInputStream(Uri.parse(path))?.use { it.readBytes() }
                    ?: error("Unable to open content URI: $path")
            } else {
                File(path).readBytes()
            }
        }

    actual suspend fun listZipEntries(archivePath: String): List<String> =
        withContext(Dispatchers.IO) {
            if (!archivePath.startsWith("content://")) {
                return@withContext runCatching {
                    ZipFile(File(archivePath)).use { zip ->
                        zip.entries().asSequence()
                            .filter { !it.isDirectory }
                            .map { it.name }
                            .toList()
                    }
                }.getOrDefault(emptyList())
            }
            runCatching {
                val names = mutableListOf<String>()
                resolver.openInputStream(Uri.parse(archivePath))?.use { stream ->
                    ZipInputStream(stream).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            if (!entry.isDirectory) {
                                names.add(entry.name)
                            }
                            entry = zis.nextEntry
                        }
                    }
                }
                names
            }.getOrDefault(emptyList())
        }
}

actual fun platformOkioFileSystem(): FileSystem = FileSystem.SYSTEM

actual fun platformDownloadCacheDir(context: PlatformFileContext): Path =
    File(context.androidContext.filesDir, "downloads").absolutePath.toPath()
