package com.miori.shared.download

import com.miori.feature.comic.local.PlatformFileContext
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChapterCbzExporterTest {

    @Test
    fun `exports downloaded chapter images into valid natural-ordered cbz archive`() = runTest {
        val tempDir = Files.createTempDirectory("cbz_export_test").toFile()
        val exporter = ChapterCbzExporter(PlatformFileContext())
        var exportedFile: File? = null
        try {
            File(tempDir, "0001.png").writeBytes(byteArrayOf(1, 2, 3))
            File(tempDir, "0002.png").writeBytes(byteArrayOf(4, 5, 6))
            File(tempDir, "notes.txt").writeText("ignore")

            val outPath = exporter.exportChapterDirToCbz(
                chapterDir = tempDir.absolutePath.toPath(),
                suggestedFileName = "Test_Series_Ch1",
            )
            exportedFile = File(outPath)
            assertTrue(exportedFile.exists())
            assertTrue(outPath.endsWith(".cbz"))

            ZipFile(exportedFile).use { zip ->
                val names = zip.entries().asSequence().map { it.name }.toList()
                assertEquals(listOf("0001.png", "0002.png"), names)
            }
        } finally {
            tempDir.deleteRecursively()
            exportedFile?.delete()
        }
    }
}
