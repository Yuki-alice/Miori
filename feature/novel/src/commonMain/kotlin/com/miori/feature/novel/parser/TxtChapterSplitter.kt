package com.miori.feature.novel.parser

import com.miori.feature.novel.resources.Res
import com.miori.feature.novel.resources.novel_import_fallback_chapter
import com.miori.feature.novel.resources.novel_import_prologue
import com.miori.feature.novel.resources.novel_import_text_full
import org.jetbrains.compose.resources.getString

data class ParsedTxtChapter(
    val title: String,
    val content: String,
)

/**
 * Splits plain-text novels into ordered chapters using Chinese & English heading heuristics,
 * falling back to clean paragraph-boundary chunking when no chapter headings exist.
 */
object TxtChapterSplitter {

    private val CHAPTER_HEADING_REGEX = Regex(
        """^\s*(第[零一二三四五六七八九十百千万两0-9]{1,8}[章节回卷集部篇](?:[\s：:\-—·.]+[^\r\n]{0,40})?|Chapter\s+[0-9]+(?:[\s：:\-—·.]+[^\r\n]{0,40})?|序章(?:\s+[^\r\n]{0,30})?|楔子(?:\s+[^\r\n]{0,30})?|尾声(?:\s+[^\r\n]{0,30})?|番外(?:\s+[^\r\n]{0,30})?)\s*$""",
        RegexOption.IGNORE_CASE,
    )

    suspend fun splitChapters(
        rawText: String,
        fallbackTitle: String? = null,
        fallbackChunkChars: Int = 6_000,
    ): List<ParsedTxtChapter> {
        val normalized = rawText.replace("\r\n", "\n").replace('\r', '\n')
        if (normalized.isBlank()) return emptyList()

        val lines = normalized.split('\n')
        val chapters = mutableListOf<ParsedTxtChapter>()
        var currentTitle: String? = null
        val buffer = StringBuilder()

        suspend fun flushCurrent() {
            val body = buffer.toString().trim()
            if (body.isNotEmpty()) {
                chapters.add(
                    ParsedTxtChapter(
                        title = currentTitle ?: getString(Res.string.novel_import_prologue),
                        content = body,
                    ),
                )
            }
            buffer.clear()
        }

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.length <= 56 && CHAPTER_HEADING_REGEX.matches(trimmed)) {
                flushCurrent()
                currentTitle = trimmed
            } else {
                if (buffer.isNotEmpty()) buffer.append('\n')
                buffer.append(line)
            }
        }
        flushCurrent()

        if (chapters.size > 1 || (chapters.size == 1 && currentTitle != null)) {
            return chapters
        }

        // No headings matched -> chunk by paragraph boundaries
        val paragraphs = normalized.split(Regex("""\n\s*\n+"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (paragraphs.isEmpty()) {
            return listOf(ParsedTxtChapter(title = fallbackTitle ?: getString(Res.string.novel_import_text_full), content = normalized.trim()))
        }

        val chunked = mutableListOf<ParsedTxtChapter>()
        val chunkBuilder = StringBuilder()
        var chunkIdx = 1
        for (para in paragraphs) {
            if (chunkBuilder.isNotEmpty() && chunkBuilder.length + para.length > fallbackChunkChars) {
                chunked.add(ParsedTxtChapter(title = getString(Res.string.novel_import_fallback_chapter, chunkIdx), content = chunkBuilder.toString().trim()))
                chunkBuilder.clear()
                chunkIdx++
            }
            if (chunkBuilder.isNotEmpty()) chunkBuilder.append("\n\n")
            chunkBuilder.append(para)
        }
        if (chunkBuilder.isNotEmpty()) {
            val title = if (chunked.isEmpty()) {
                fallbackTitle ?: getString(Res.string.novel_import_text_full)
            } else {
                getString(Res.string.novel_import_fallback_chapter, chunkIdx)
            }
            chunked.add(ParsedTxtChapter(title = title, content = chunkBuilder.toString().trim()))
        }
        return chunked
    }
}
