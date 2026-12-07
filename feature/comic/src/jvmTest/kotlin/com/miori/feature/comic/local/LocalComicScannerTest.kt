package com.miori.feature.comic.local

import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.storage.LocalFileAccessor
import com.miori.core.storage.PlatformFileContext
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class LocalComicScannerTest {

    @Test
    fun `scans single-chapter folder and multi-chapter folder with CBZ in natural order`() = runTest {
        val root = Files.createTempDirectory("comic_scan_test").toFile()
        try {
            // 1. Single-chapter comic with ComicInfo.xml & cover.png & unordered image names
            val single = File(root, "RawFolder").apply { mkdirs() }
            File(single, "cover.png").writeBytes(byteArrayOf(1, 2, 3))
            File(single, "10.jpg").writeBytes(byteArrayOf(10))
            File(single, "2.jpg").writeBytes(byteArrayOf(2))
            File(single, ".hidden.jpg").writeBytes(byteArrayOf(99))
            File(single, "ComicInfo.xml").writeText(
                """
                <ComicInfo>
                  <Series>星海短篇集</Series>
                  <Writer>Author Alpha</Writer>
                  <Genre>Sci-Fi, Drama</Genre>
                  <Summary>Test XML summary</Summary>
                </ComicInfo>
                """.trimIndent(),
            )

            // 2. Multi-chapter comic with subdir Ch 1, CBZ Ch 2, subdir Ch 10
            val multi = File(root, "MultiSeries").apply { mkdirs() }
            File(multi, "Ch 1").apply {
                mkdirs()
                File(this, "001.png").writeBytes(byteArrayOf(1))
                File(this, "002.png").writeBytes(byteArrayOf(2))
            }
            File(multi, "Ch 10").apply {
                mkdirs()
                File(this, "1.webp").writeBytes(byteArrayOf(3))
            }
            val cbzFile = File(multi, "Ch 2.cbz")
            ZipOutputStream(cbzFile.outputStream()).use { zos ->
                zos.putNextEntry(ZipEntry("__MACOSX/._001.png"))
                zos.write(byteArrayOf(0))
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("10.png"))
                zos.write(byteArrayOf(10, 20))
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("2.png"))
                zos.write(byteArrayOf(2, 4))
                zos.closeEntry()
            }

            val fileContext = PlatformFileContext()
            val accessor = ComicFileAccessor(fileContext)
            val scanned = accessor.scanRoot(root.absolutePath)
            assertEquals(2, scanned.size)

            val multiComic = scanned.first { it.title == "MultiSeries" }
            assertEquals(listOf("Ch 1", "Ch 2", "Ch 10"), multiComic.chapters.map { it.title })
            assertEquals(ChapterStorageType.ZIP_ARCHIVE, multiComic.chapters[1].storageType)
            assertEquals(2, multiComic.chapters[1].pageCount)

            val cbzRecord = ChapterRecord(
                id = "c2",
                mediaId = "m1",
                externalId = multiComic.chapters[1].externalId,
                title = multiComic.chapters[1].title,
                groupName = null,
                chapterNumber = 2.0,
                publishedAt = null,
                scanlator = null,
                pageCount = 2,
                sortIndex = 1,
                lastPageRead = 0,
                isRead = false,
                readAt = null,
                localPath = multiComic.chapters[1].localPath,
                storageType = ChapterStorageType.ZIP_ARCHIVE,
            )
            val cbzPages = accessor.listChapterPages(cbzRecord)
            assertEquals(2, cbzPages.size)
            val entries = cbzPages.filterIsInstance<LocalComicPageSource.ZipEntryPage>().map { it.entryName }
            assertEquals(listOf("2.png", "10.png"), entries)

            val readBytes = LocalFileAccessor(fileContext).readZipEntryBytes(cbzFile.canonicalPath, "2.png")
            assertEquals(listOf<Byte>(2, 4), readBytes.toList())

            val singleComic = scanned.first { it.title == "星海短篇集" }
            assertEquals(listOf("Author Alpha"), singleComic.authors)
            assertEquals("Test XML summary", singleComic.description)
            assertTrue(singleComic.coverUri?.endsWith("cover.png") == true)
            assertEquals(1, singleComic.chapters.size)
            assertEquals(2, singleComic.chapters.first().pageCount)
        } finally {
            root.deleteRecursively()
        }
    }
}
