package com.miori.feature.comic.local

import com.miori.core.storage.PlatformFileContext
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual class PageImageExporter actual constructor(
    private val context: PlatformFileContext,
) {
    actual suspend fun saveImage(bytes: ByteArray, fileName: String, mimeType: String): String =
        withContext(Dispatchers.IO) {
            val dir = File(System.getProperty("user.home"), "Downloads/Miori")
            if (!dir.exists()) dir.mkdirs()
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val target = File(dir, safeName)
            target.writeBytes(bytes)
            target.absolutePath
        }

    actual suspend fun shareImage(bytes: ByteArray, fileName: String, mimeType: String): Boolean {
        saveImage(bytes, fileName, mimeType)
        return false
    }
}
