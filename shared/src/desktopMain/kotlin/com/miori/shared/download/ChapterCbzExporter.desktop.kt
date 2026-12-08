package com.miori.shared.download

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

        val outDir = File(System.getProperty("user.home"), "Downloads/Miori")
        if (!outDir.exists()) outDir.mkdirs()
        val base = suggestedFileName.replace(Regex("[^a-zA-Z0-9\\u4e00-\\u9fa5._-]"), "_")
            .removeSuffix(".cbz")
            .ifBlank { "chapter" }
        val target = File(outDir, "$base.cbz")

        ZipOutputStream(FileOutputStream(target)).use { zos ->
            images.forEach { file ->
                zos.putNextEntry(ZipEntry(file.name))
                file.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
        target.absolutePath
    }
}
