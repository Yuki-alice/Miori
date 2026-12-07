package com.miori.feature.novel.reader

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import com.miori.core.model.NovelBlock
import kotlin.math.ceil

@Immutable
sealed interface NovelPageSegment {
    val startCharOffset: Int

    @Immutable
    data class TextSegment(
        val text: String,
        val isHeading: Boolean,
        val headingLevel: Int = 1,
        override val startCharOffset: Int,
        val isFirstParagraphLine: Boolean = true,
    ) : NovelPageSegment

    @Immutable
    data class ImageSegment(
        val block: NovelBlock.Image,
        override val startCharOffset: Int,
    ) : NovelPageSegment

    @Immutable
    data class DividerSegment(
        override val startCharOffset: Int,
    ) : NovelPageSegment
}

@Immutable
data class NovelPage(
    val pageIndex: Int,
    val startCharOffset: Int,
    val endCharOffset: Int,
    val segments: List<NovelPageSegment>,
)

internal data class NovelMeasuredLine(val endOffset: Int, val bottomPx: Int)

internal val NovelBlock.readingLength: Int
    get() = when (this) {
        is NovelBlock.Heading -> text.length
        is NovelBlock.Paragraph -> text.length
        is NovelBlock.Image, is NovelBlock.Divider -> 1
    }

internal fun TextMeasurer.measureNovelLines(
    text: String,
    indent: String,
    style: TextStyle,
    widthPx: Int,
): List<NovelMeasuredLine> {
    val layout = measure(indent + text, style = style, constraints = Constraints(maxWidth = widthPx))
    return (0 until layout.lineCount).mapNotNull { index ->
        val endOffset = (layout.getLineEnd(index) - indent.length).coerceIn(0, text.length)
        val bottom = if (index == layout.lineCount - 1) layout.size.height else ceil(layout.getLineBottom(index)).toInt()
        NovelMeasuredLine(endOffset, bottom).takeIf { endOffset > 0 }
    }.distinctBy { it.endOffset }
}

/** Packs measured lines and non-text blocks while keeping offsets in the original chapter text. */
internal object NovelPaginator {

    fun paginate(
        blocks: List<NovelBlock>,
        pageHeightPx: Int,
        spacingPx: Int,
        imageHeightPx: Int,
        dividerHeightPx: Int,
        measure: (text: String, headingLevel: Int?) -> List<NovelMeasuredLine>,
    ): List<NovelPage> {
        val pages = mutableListOf<NovelPage>()
        val segments = mutableListOf<NovelPageSegment>()
        var usedHeight = 0
        var pageStart = 0
        var offset = 0

        fun gap() = if (segments.isEmpty()) 0 else spacingPx

        fun finishPage(endOffset: Int) {
            if (segments.isEmpty()) return
            pages += NovelPage(pages.size, pageStart, endOffset, segments.toList())
            segments.clear()
            usedHeight = 0
            pageStart = endOffset
        }

        fun addSegment(segment: NovelPageSegment, heightPx: Int) {
            usedHeight += gap() + heightPx
            segments += segment
        }

        fun addText(text: String, headingLevel: Int?) {
            if (text.isEmpty()) return
            val lines = measure(text, headingLevel)
            var firstLine = 0
            var textStart = 0
            while (firstLine < lines.size) {
                val previousBottom = lines.getOrNull(firstLine - 1)?.bottomPx ?: 0
                val available = pageHeightPx - usedHeight - gap()
                var endLine = firstLine
                while (endLine < lines.size && lines[endLine].bottomPx - previousBottom <= available) endLine++
                if (endLine == firstLine) {
                    if (segments.isNotEmpty()) {
                        finishPage(offset + textStart)
                        continue
                    }
                    endLine++
                }

                val lastLine = lines[endLine - 1]
                addSegment(
                    NovelPageSegment.TextSegment(
                        text = text.substring(textStart, lastLine.endOffset),
                        isHeading = headingLevel != null,
                        headingLevel = headingLevel ?: 1,
                        startCharOffset = offset + textStart,
                        isFirstParagraphLine = textStart == 0,
                    ),
                    lastLine.bottomPx - previousBottom,
                )
                textStart = lastLine.endOffset
                firstLine = endLine
                if (firstLine < lines.size) finishPage(offset + textStart)
            }
            offset += text.length
        }

        for (block in blocks) {
            when (block) {
                is NovelBlock.Heading -> addText(block.text, block.level)
                is NovelBlock.Paragraph -> addText(block.text, null)
                is NovelBlock.Image -> {
                    if (usedHeight + gap() + imageHeightPx > pageHeightPx) finishPage(offset)
                    addSegment(NovelPageSegment.ImageSegment(block, offset), imageHeightPx)
                    offset++
                }
                is NovelBlock.Divider -> {
                    if (usedHeight + gap() + dividerHeightPx > pageHeightPx) finishPage(offset)
                    addSegment(NovelPageSegment.DividerSegment(offset), dividerHeightPx)
                    offset++
                }
            }
        }
        finishPage(offset)
        return pages
    }

    fun pageIndexForCharOffset(pages: List<NovelPage>, charOffset: Int): Int =
        pages.indexOfLast { it.startCharOffset <= charOffset }.coerceAtLeast(0)
}
