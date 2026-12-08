package com.miori.feature.novel.parser

import com.miori.core.model.NovelBlock
import com.miori.core.model.NovelContent
import com.miori.core.model.NovelContentFormat
import com.miori.feature.novel.resources.Res
import com.miori.feature.novel.resources.novel_reader_empty_chapter
import com.miori.feature.novel.resources.novel_reader_empty_section
import org.jetbrains.compose.resources.getString

suspend fun localizedNovelContentNormalizer(): (NovelContent) -> NovelContent {
    val emptyChapter = getString(Res.string.novel_reader_empty_chapter)
    val emptySection = getString(Res.string.novel_reader_empty_section)
    return { content -> normalizeNovelContent(content, emptyChapter, emptySection) }
}

private fun normalizeNovelContent(
    content: NovelContent,
    emptyChapter: String,
    emptySection: String,
): NovelContent {
    val blocks = when (content.format) {
        NovelContentFormat.BLOCKS -> content.blocks.orEmpty()
        NovelContentFormat.HTML -> EpubParser.parseChapterXhtml("", "", content.html.orEmpty(), emptySection) { url ->
            url.takeIf { it.startsWith("https://") || it.startsWith("http://") || it.startsWith("data:") }
        }.blocks.orEmpty()
        NovelContentFormat.PLAIN_TEXT -> content.text.orEmpty()
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { NovelBlock.Paragraph(it) }
    }
    return NovelContent(
        format = NovelContentFormat.BLOCKS,
        blocks = blocks.ifEmpty { listOf(NovelBlock.Paragraph(emptyChapter)) },
        notes = content.notes,
    )
}
