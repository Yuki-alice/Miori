package com.miori.feature.novel.parser

import java.nio.charset.Charset
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TxtChapterSplitterTest {

    @Test
    fun `splits Chinese and English chapter headings and decodes UTF8 and GBK`() = runTest {
        val raw = """
            作者序：一段引子内容

            第一章 初见星海
            夜空寂静。

            第2章 轨道共振
            脉冲信号出现。

            Chapter 3 Finale
            Journey complete.
        """.trimIndent()

        val chapters = TxtChapterSplitter.splitChapters(raw, fallbackTitle = "Demo")
        assertEquals(4, chapters.size)
        assertEquals("序 / 引言", chapters[0].title)
        assertEquals("第一章 初见星海", chapters[1].title)
        assertEquals("第2章 轨道共振", chapters[2].title)
        assertEquals("Chapter 3 Finale", chapters[3].title)

        val utf8Bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "你好世界".toByteArray(Charsets.UTF_8)
        assertEquals("你好世界", decodeTextBytesWithFallback(utf8Bom))

        val gbkBytes = "星海编年史测试文本".toByteArray(Charset.forName("GB18030"))
        assertEquals("星海编年史测试文本", decodeTextBytesWithFallback(gbkBytes))
    }

    @Test
    fun `falls back to clean paragraph chunks when no headings match`() = runTest {
        val para = "这是一段没有任何章节标题的正文内容。"
        val longText = List(40) { para }.joinToString("\n\n")
        val chunks = TxtChapterSplitter.splitChapters(longText, fallbackTitle = "LongNovel", fallbackChunkChars = 250)
        assertTrue(chunks.size >= 3)
        assertEquals("第 1 节", chunks.first().title)
    }
}
