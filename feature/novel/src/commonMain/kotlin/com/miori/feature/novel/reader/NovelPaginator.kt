package com.miori.feature.novel.reader

import androidx.compose.runtime.Immutable
import com.miori.core.model.NovelBlock
import kotlin.math.max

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

/**
 * Splits structured [NovelBlock] content into viewport-fitted [NovelPage] slices without cutting
 * half-lines across page boundaries and tracking cumulative character offsets for exact
 * scroll <-> paged resume synchronization.
 */
object NovelPaginator {

    fun paginate(
        blocks: List<NovelBlock>,
        maxLinesPerPage: Int,
        maxCharsPerLine: Int,
        paragraphSpacingLines: Int = 1,
    ): List<NovelPage> {
        if (blocks.isEmpty()) return emptyList()
        val safeLinesPerPage = maxLinesPerPage.coerceAtLeast(4)
        val safeCharsPerLine = maxCharsPerLine.coerceAtLeast(10)

        val pages = mutableListOf<NovelPage>()
        var currentSegments = mutableListOf<NovelPageSegment>()
        var usedLines = 0
        var pageStartChar = 0
        var charCursor = 0

        fun flushPage(endChar: Int) {
            if (currentSegments.isNotEmpty()) {
                pages.add(
                    NovelPage(
                        pageIndex = pages.size,
                        startCharOffset = pageStartChar,
                        endCharOffset = endChar,
                        segments = currentSegments.toList(),
                    ),
                )
                currentSegments = mutableListOf()
                usedLines = 0
                pageStartChar = endChar
            }
        }

        for (block in blocks) {
            when (block) {
                is NovelBlock.Divider -> {
                    val cost = 2
                    if (usedLines + cost > safeLinesPerPage && currentSegments.isNotEmpty()) {
                        flushPage(charCursor)
                    }
                    currentSegments.add(NovelPageSegment.DividerSegment(startCharOffset = charCursor))
                    usedLines += cost
                    charCursor += 1
                }

                is NovelBlock.Image -> {
                    val imgLineCost = max(6, safeLinesPerPage / 2)
                    if (usedLines + imgLineCost > safeLinesPerPage && currentSegments.isNotEmpty()) {
                        flushPage(charCursor)
                    }
                    currentSegments.add(NovelPageSegment.ImageSegment(block = block, startCharOffset = charCursor))
                    usedLines += imgLineCost
                    charCursor += 1
                }

                is NovelBlock.Heading -> {
                    val wrapped = wrapTextToLines(block.text, (safeCharsPerLine * 0.85f).toInt().coerceAtLeast(8))
                    val cost = wrapped.size + 1
                    if (usedLines + cost > safeLinesPerPage && currentSegments.isNotEmpty()) {
                        flushPage(charCursor)
                    }
                    currentSegments.add(
                        NovelPageSegment.TextSegment(
                            text = block.text,
                            isHeading = true,
                            headingLevel = block.level,
                            startCharOffset = charCursor,
                        ),
                    )
                    usedLines += cost
                    charCursor += block.text.length
                }

                is NovelBlock.Paragraph -> {
                    val wrappedLines = wrapTextToLines(block.text, safeCharsPerLine)
                    var lineCursor = 0
                    var blockCharCursor = charCursor
                    var isFirstSlice = true

                    while (lineCursor < wrappedLines.size) {
                        val remainingLines = safeLinesPerPage - usedLines
                        if (remainingLines <= 0) {
                            flushPage(blockCharCursor)
                            continue
                        }
                        val takeCount = minOf(remainingLines, wrappedLines.size - lineCursor)
                        val chunk = wrappedLines.subList(lineCursor, lineCursor + takeCount).joinToString("")
                        currentSegments.add(
                            NovelPageSegment.TextSegment(
                                text = chunk.trimEnd('\n'),
                                isHeading = false,
                                startCharOffset = blockCharCursor,
                                isFirstParagraphLine = isFirstSlice,
                            ),
                        )
                        isFirstSlice = false
                        blockCharCursor += chunk.length
                        lineCursor += takeCount
                        usedLines += takeCount

                        if (lineCursor < wrappedLines.size) {
                            flushPage(blockCharCursor)
                        }
                    }
                    usedLines = (usedLines + paragraphSpacingLines).coerceAtMost(safeLinesPerPage)
                    charCursor += block.text.length
                }
            }
        }
        flushPage(charCursor)
        return pages
    }

    fun pageIndexForCharOffset(pages: List<NovelPage>, charOffset: Int): Int {
        if (pages.isEmpty()) return 0
        val idx = pages.indexOfLast { it.startCharOffset <= charOffset }
        return if (idx >= 0) idx else 0
    }

    internal fun wrapTextToLines(text: String, maxCharsPerLine: Int): List<String> {
        if (text.isEmpty()) return listOf("")
        val lines = mutableListOf<String>()
        var i = 0
        while (i < text.length) {
            var end = (i + maxCharsPerLine).coerceAtMost(text.length)
            // Keep ASCII word intact where easy
            if (end < text.length && text[end].isLetterOrDigit() && text[end - 1].isLetterOrDigit()) {
                val lastSpace = text.lastIndexOf(' ', startIndex = end)
                if (lastSpace > i + maxCharsPerLine / 2) {
                    end = lastSpace + 1
                }
            }
            lines.add(text.substring(i, end))
            i = end
        }
        return lines
    }
}
