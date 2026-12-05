package com.miori.shared.download

import com.miori.feature.comic.local.LocalComicRules
import com.miori.feature.comic.local.NaturalOrderComparator
import com.miori.feature.comic.local.PlatformFileContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Path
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
        require(dir.exists() && dir.isDirectory) { "下载目录不存在: $chapterDir" }
        val images = dir.listFiles()
            ?.filter { it.isFile && LocalComicRules.isImageFile(it.name) }
            ?.sortedWith(compareBy(NaturalOrderComparator) { it.name })
            .orEmpty()
        require(images.isNotEmpty()) { "章节缓存中不包含图片文件" }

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
