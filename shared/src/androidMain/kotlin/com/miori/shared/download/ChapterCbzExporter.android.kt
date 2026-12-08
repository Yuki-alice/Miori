package com.miori.shared.download

import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.miori.core.storage.PlatformFileContext
import com.miori.feature.comic.local.LocalComicRules
import com.miori.feature.comic.local.NaturalOrderComparator
import com.miori.shared.resources.Res
import com.miori.shared.resources.cbz_missing_directory
import com.miori.shared.resources.cbz_no_images
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Path
import org.jetbrains.compose.resources.getString
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

actual class ChapterCbzExporter actual constructor(
    private val context: PlatformFileContext,
) {
    actual suspend fun exportChapterDirToCbz(
        chapterDir: Path,
        suggestedFileName: String,
    ): String = withContext(Dispatchers.IO) {
        val dir = File(chapterDir.toString())
        require(dir.exists() && dir.isDirectory) { getString(Res.string.cbz_missing_directory, chapterDir) }
        val images = dir.listFiles()
            ?.filter { it.isFile && LocalComicRules.isImageFile(it.name) }
            ?.sortedWith(compareBy(NaturalOrderComparator) { it.name })
            .orEmpty()
        require(images.isNotEmpty()) { getString(Res.string.cbz_no_images) }

        val base = suggestedFileName.replace(Regex("[^a-zA-Z0-9\\u4e00-\\u9fa5._-]"), "_")
            .removeSuffix(".cbz")
            .ifBlank { "chapter" }
        val fileName = "$base.cbz"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.androidContext.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/vnd.comicbook+zip")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Miori")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    ZipOutputStream(out).use { zos ->
                        images.forEach { file ->
                            zos.putNextEntry(ZipEntry(file.name))
                            file.inputStream().use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }
                val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
                return@withContext "Downloads/Miori/$fileName"
            }
        }

        val fallbackDir = File(context.androidContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Miori")
        if (!fallbackDir.exists()) fallbackDir.mkdirs()
        val outFile = File(fallbackDir, fileName)
        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            images.forEach { file ->
                zos.putNextEntry(ZipEntry(file.name))
                file.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
        outFile.absolutePath
    }
}
