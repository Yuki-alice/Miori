package com.miori.feature.novel.parser

import com.miori.core.database.createInMemoryAppDatabase
import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.model.MediaType
import com.miori.core.model.NovelBlock
import com.miori.core.model.NovelContent
import com.miori.core.model.NovelContentFormat
import com.miori.core.storage.LocalFileAccessor
import com.miori.core.storage.PlatformFileContext
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class EpubParserTest {

    @Test
    fun `empty novel content preserves the localized fallback for each format`() = runTest {
        val normalize = localizedNovelContentNormalizer()
        val emptyText = normalize(NovelContent(format = NovelContentFormat.PLAIN_TEXT))
        val emptyHtml = normalize(NovelContent(format = NovelContentFormat.HTML))

        assertEquals(listOf(NovelBlock.Paragraph("（本章节暂无正文内容）")), emptyText.blocks)
        assertEquals(listOf(NovelBlock.Paragraph("（本节无正文内容）")), emptyHtml.blocks)
    }

    @Test
    fun `parses valid epub container opf ncx spine xhtml and inline images`() = runTest {
        val tempDir = Files.createTempDirectory("epub_test").toFile()
        val epubFile = File(tempDir, "sample.epub")
        try {
            ZipOutputStream(FileOutputStream(epubFile)).use { zip ->
                fun put(name: String, content: String) {
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(content.toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                }
                put("mimetype", "application/epub+zip")
                put(
                    "META-INF/container.xml",
                    """
                    <?xml version="1.0"?>
                    <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                      <rootfiles>
                        <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
                      </rootfiles>
                    </container>
                    """.trimIndent(),
                )
                put(
                    "OEBPS/content.opf",
                    """
                    <?xml version="1.0" encoding="utf-8"?>
                    <package xmlns="http://www.idpf.org/2007/opf" version="2.0">
                      <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                        <dc:title>星海航线</dc:title>
                        <dc:creator>Vega Author</dc:creator>
                        <dc:description>测试 EPUB 元数据简介</dc:description>
                        <meta name="cover" content="cover-img"/>
                      </metadata>
                      <manifest>
                        <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
                        <item id="cover-img" href="images/cover.png" media-type="image/png"/>
                        <item id="ch1" href="text/ch1.xhtml" media-type="application/xhtml+xml"/>
                        <item id="ch2" href="text/ch2.xhtml" media-type="application/xhtml+xml"/>
                      </manifest>
                      <spine toc="ncx">
                        <itemref idref="ch1"/>
                        <itemref idref="ch2"/>
                      </spine>
                    </package>
                    """.trimIndent(),
                )
                put(
                    "OEBPS/toc.ncx",
                    """
                    <?xml version="1.0" encoding="utf-8"?>
                    <ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">
                      <navMap>
                        <navPoint id="p1" playOrder="1">
                          <navLabel><text>第一章 启航</text></navLabel>
                          <content src="text/ch1.xhtml"/>
                        </navPoint>
                        <navPoint id="p2" playOrder="2">
                          <navLabel><text>第二章 星图</text></navLabel>
                          <content src="text/ch2.xhtml"/>
                        </navPoint>
                      </navMap>
                    </ncx>
                    """.trimIndent(),
                )
                put(
                    "OEBPS/text/ch1.xhtml",
                    """
                    <html><body>
                      <h1>第一章 启航</h1>
                      <p>飞船离开近地轨道。</p>
                      <hr/>
                      <img src="../images/cover.png" alt="插画一"/>
                    </body></html>
                    """.trimIndent(),
                )
                put(
                    "OEBPS/text/ch2.xhtml",
                    """
                    <html><body>
                      <p>第二章正文内容。</p>
                    </body></html>
                    """.trimIndent(),
                )
                zip.putNextEntry(ZipEntry("OEBPS/images/cover.png"))
                zip.write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))
                zip.closeEntry()
            }

            val fileAccessor = LocalFileAccessor(PlatformFileContext())
            val db = createInMemoryAppDatabase()
            val library = LibraryRepository(db)
            val importer = ScanLocalNovelsUseCase(fileAccessor, library)

            val saved = importer.importFile(epubFile.absolutePath, epubFile.name)
            assertEquals(MediaType.NOVEL, saved.mediaType)
            assertEquals("星海航线", saved.title)
            assertEquals(listOf("Vega Author"), saved.authors)
            assertEquals("epub://${epubFile.absolutePath}#OEBPS/images/cover.png", saved.coverUri)

            val chapters = library.getChapters(saved.id)
            assertEquals(2, chapters.size)
            assertEquals("第一章 启航", chapters[0].title)
            assertEquals("第二章 星图", chapters[1].title)
            assertEquals(ChapterStorageType.EPUB, chapters[0].storageType)

            val xhtml = fileAccessor.readZipEntryBytes(epubFile.absolutePath, "OEBPS/text/ch1.xhtml").decodeToString()
            val content = EpubParser.parseChapterXhtml(epubFile.absolutePath, "OEBPS/text/ch1.xhtml", xhtml)
            val blocks = assertNotNull(content.blocks)
            assertTrue(blocks.any { it is NovelBlock.Heading && it.text == "第一章 启航" })
            assertTrue(blocks.any { it is NovelBlock.Paragraph && it.text == "飞船离开近地轨道。" })
            assertTrue(blocks.any { it is NovelBlock.Divider })
            val img = blocks.filterIsInstance<NovelBlock.Image>().single()
            assertEquals("epub://${epubFile.absolutePath}#OEBPS/images/cover.png", img.image.url)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
