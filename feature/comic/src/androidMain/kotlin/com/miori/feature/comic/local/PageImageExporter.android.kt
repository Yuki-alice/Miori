package com.miori.feature.comic.local

import android.content.ContentValues
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.miori.core.storage.PlatformFileContext
import com.miori.feature.comic.resources.Res
import com.miori.feature.comic.resources.comic_export_share_chooser
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString

actual class PageImageExporter actual constructor(
    private val context: PlatformFileContext,
) {
    actual suspend fun saveImage(bytes: ByteArray, fileName: String, mimeType: String): String =
        withContext(Dispatchers.IO) {
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val resolver = context.androidContext.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Miori")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { it.write(bytes) }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                    resolver.update(uri, done, null, null)
                }
                return@withContext "Pictures/Miori/$safeName"
            }
            val fallbackDir = File(context.androidContext.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "Miori")
            if (!fallbackDir.exists()) fallbackDir.mkdirs()
            val outFile = File(fallbackDir, safeName)
            outFile.writeBytes(bytes)
            outFile.absolutePath
        }

    actual suspend fun shareImage(bytes: ByteArray, fileName: String, mimeType: String): Boolean =
        withContext(Dispatchers.IO) {
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val resolver = context.androidContext.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Miori")
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext false
            resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: return@withContext false
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, getString(Res.string.comic_export_share_chooser)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.androidContext.startActivity(chooser)
            true
        }
}
