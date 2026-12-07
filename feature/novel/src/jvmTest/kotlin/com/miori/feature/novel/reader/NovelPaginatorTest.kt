package com.miori.feature.novel.reader

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.miori.core.model.ImageRequest
import com.miori.core.model.NovelBlock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class NovelPaginatorTest {
    @Test
    fun `pagination never splits a supplementary character between two pages`() {
        val paragraph = "甲".repeat(39) + "🙂" + "乙".repeat(10)
        val pages = paginate(listOf(NovelBlock.Paragraph(paragraph)), widthPx = 160, heightPx = 40)
        val segments = pages.flatMap { it.segments }.filterIsInstance<NovelPageSegment.TextSegment>()

        assertTrue(pages.size > 1)
        assertFalse(segments.any { it.text.last().isHighSurrogate() || it.text.first().isLowSurrogate() })
        assertEquals(paragraph, segments.joinToString("") { it.text })
    }

    @Test
    fun `measured width and font scale reflow mixed text without changing the reading offset`() {
        val heading = "序章"
        val p1 = "宽字形 WW 和窄字形 iii。".repeat(14)
        val p2 = "继续阅读 End of chapter。".repeat(8)
        val blocks = listOf(
            NovelBlock.Heading(1, heading),
            NovelBlock.Paragraph(p1),
            NovelBlock.Image(ImageRequest(url = "https://example.invalid/fig.png"), caption = "图 1"),
            NovelBlock.Paragraph(p2),
        )
        val wide = paginate(blocks, widthPx = 390, heightPx = 150)
        val narrow = paginate(blocks, widthPx = 120, heightPx = 150)
        val largeText = paginate(blocks, widthPx = 390, heightPx = 150, fontScale = 1.8f)

        assertTrue(narrow.size > wide.size)
        assertTrue(largeText.size > wide.size)
        for (pages in listOf(wide, narrow, largeText)) {
            val segments = pages.flatMap { it.segments }
            val reconstructed = segments.filterIsInstance<NovelPageSegment.TextSegment>()
                .filterNot { it.isHeading }.joinToString("") { it.text }
            assertEquals(p1 + p2, reconstructed)
            val imageOffset = heading.length + p1.length
            assertEquals(imageOffset, segments.filterIsInstance<NovelPageSegment.ImageSegment>().single().startCharOffset)
            val page = pages[NovelPaginator.pageIndexForCharOffset(pages, imageOffset + 12)]
            assertTrue(imageOffset + 12 in page.startCharOffset until page.endCharOffset)
        }
    }

    private fun paginate(
        blocks: List<NovelBlock>,
        widthPx: Int,
        heightPx: Int,
        fontScale: Float = 1f,
    ): List<NovelPage> {
        lateinit var pages: List<NovelPage>
        val scene = ImageComposeScene(widthPx, heightPx, density = Density(1f, fontScale)) {
            val measurer = rememberTextMeasurer()
            pages = NovelPaginator.paginate(blocks, heightPx, 6, 68, 1) { text, level ->
                val style = if (level == null) {
                    TextStyle(fontSize = 16.sp, lineHeight = 22.sp)
                } else {
                    TextStyle(fontSize = 20.sp)
                }
                measurer.measureNovelLines(text, if (level == null) "　　" else "", style, widthPx)
            }
        }
        try {
            scene.render(0L).close()
        } finally {
            scene.close()
        }
        return pages
    }
}
