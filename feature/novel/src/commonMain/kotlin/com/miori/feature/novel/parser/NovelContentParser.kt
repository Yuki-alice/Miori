package com.miori.feature.novel.parser

import com.miori.core.model.NovelBlock
import com.miori.core.model.NovelContent
import com.miori.core.model.NovelContentFormat

fun normalizeNovelContent(content: NovelContent): NovelContent {
    val blocks = when (content.format) {
        NovelContentFormat.BLOCKS -> content.blocks.orEmpty()
        NovelContentFormat.HTML -> EpubParser.parseChapterXhtml("", "", content.html.orEmpty()) { url ->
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
        blocks = blocks.ifEmpty { listOf(NovelBlock.Paragraph("（本章节暂无正文内容）")) },
        notes = content.notes,
    )
}
