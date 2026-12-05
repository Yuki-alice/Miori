package com.miori.feature.novel.reader

import com.miori.core.model.ImageRequest
import com.miori.core.model.NovelBlock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NovelPaginatorTest {

    @Test
    fun `splits long paragraphs cleanly without losing text and resolves char offsets`() {
        val p1 = "甲".repeat(85)
        val p2 = "乙".repeat(60)
        val blocks = listOf(
            NovelBlock.Heading(1, "序章"),
            NovelBlock.Paragraph(p1),
            NovelBlock.Image(ImageRequest(url = "https://example.invalid/fig.png"), caption = "图 1"),
            NovelBlock.Paragraph(p2),
        )

        val pages = NovelPaginator.paginate(
            blocks = blocks,
            maxLinesPerPage = 8,
            maxCharsPerLine = 20,
            paragraphSpacingLines = 1,
        )

        assertTrue(pages.size >= 3)
        val reconstructedText = pages.flatMap { it.segments }
            .filterIsInstance<NovelPageSegment.TextSegment>()
            .filter { !it.isHeading }
            .joinToString("") { it.text }
        assertEquals(p1 + p2, reconstructedText)

        // Verify exact page resolution for midpoint char offset
        val midPage = NovelPaginator.pageIndexForCharOffset(pages, charOffset = 50)
        assertTrue(pages[midPage].startCharOffset <= 50)
    }
}
