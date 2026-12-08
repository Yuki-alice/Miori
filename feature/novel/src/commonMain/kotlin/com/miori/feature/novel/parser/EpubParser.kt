package com.miori.feature.novel.parser

import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Element
import com.miori.core.model.ImageRequest
import com.miori.core.model.NovelBlock
import com.miori.core.model.NovelContent
import com.miori.core.model.NovelContentFormat
import com.miori.feature.novel.resources.Res
import com.miori.feature.novel.resources.novel_import_fallback_chapter
import com.miori.feature.novel.resources.novel_import_invalid_epub
import com.miori.feature.novel.resources.novel_reader_empty_section
import org.jetbrains.compose.resources.getString

data class ParsedEpubChapter(
    val id: String,
    val title: String,
    val entryPath: String,
)

data class ParsedEpubBook(
    val title: String,
    val authors: List<String>,
    val description: String?,
    val coverUri: String?,
    val chapters: List<ParsedEpubChapter>,
)

/**
 * Pure-KMP EPUB 2/3 metadata, OPF spine, NCX/NAV TOC, and XHTML content parser backed by Ksoup.
 */
object EpubParser {

    suspend fun parseBook(
        archivePath: String,
        fallbackTitle: String,
        entries: Set<String>,
        readEntryBytes: suspend (String) -> ByteArray,
    ): ParsedEpubBook {
        val opfPath = findOpfPath(entries, readEntryBytes)
            ?: error(getString(Res.string.novel_import_invalid_epub))
        val opfXml = decodeTextBytesWithFallback(readEntryBytes(opfPath))
        val opfDoc = Ksoup.parseXml(opfXml)
        val opfDir = parentDir(opfPath)

        val title = opfDoc.selectFirst("metadata > dc|title, metadata > title, dc|title, title")?.text()?.trim()
            ?.takeIf { it.isNotEmpty() } ?: fallbackTitle
        val authors = opfDoc.select("metadata dc|creator, metadata creator, dc|creator")
            .map { it.text().trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        val description = opfDoc.selectFirst("metadata dc|description, metadata description, dc|description")?.text()?.trim()
            ?.takeIf { it.isNotEmpty() }

        val manifestById = mutableMapOf<String, ManifestItem>()
        var ncxId: String? = opfDoc.selectFirst("spine")?.attr("toc")?.takeIf { it.isNotBlank() }
        var navHref: String? = null
        var coverMetaId: String? = opfDoc.selectFirst("meta[name=cover]")?.attr("content")?.takeIf { it.isNotBlank() }

        opfDoc.select("manifest > item").forEach { item ->
            val id = item.attr("id")
            val href = item.attr("href")
            val mediaType = item.attr("media-type").lowercase()
            val properties = item.attr("properties").lowercase()
            if (id.isNotBlank() && href.isNotBlank()) {
                val resolvedPath = resolveRelativePath(opfDir, decodeHref(href))
                manifestById[id] = ManifestItem(
                    id = id,
                    path = resolvedPath,
                    mediaType = mediaType,
                    properties = properties,
                )
                if ("nav" in properties.split(' ')) {
                    navHref = resolvedPath
                }
                if (ncxId == null && mediaType == "application/x-dtbncx+xml") {
                    ncxId = id
                }
                if (coverMetaId == null && "cover-image" in properties.split(' ')) {
                    coverMetaId = id
                }
            }
        }

        val coverEntry = coverMetaId?.let { manifestById[it]?.path }
            ?: manifestById.values.firstOrNull {
                it.mediaType.startsWith("image/") && it.id.contains("cover", ignoreCase = true)
            }?.path
            ?: entries.firstOrNull { path ->
                val name = path.substringAfterLast('/').lowercase()
                name.startsWith("cover.") && path.substringAfterLast('.', "").lowercase() in IMAGE_EXTS
            }

        val tocTitles = mutableMapOf<String, String>()
        val ncxPath = ncxId?.let { manifestById[it]?.path }
        if (ncxPath != null && ncxPath in entries) {
            val ncxDir = parentDir(ncxPath)
            val ncxDoc = Ksoup.parseXml(decodeTextBytesWithFallback(readEntryBytes(ncxPath)))
            ncxDoc.select("navPoint, navpoint").forEach { np ->
                val label = np.selectFirst("navLabel > text, navlabel > text")?.text()?.trim()
                val src = np.selectFirst("content")?.attr("src")?.substringBefore('#')
                if (!label.isNullOrBlank() && !src.isNullOrBlank()) {
                    val resolved = resolveRelativePath(ncxDir, decodeHref(src))
                    tocTitles.putIfAbsent(resolved, label)
                }
            }
        }
        val resolvedNavHref = navHref
        if (resolvedNavHref != null && resolvedNavHref in entries) {
            val navDir = parentDir(resolvedNavHref)
            val navDoc = Ksoup.parse(decodeTextBytesWithFallback(readEntryBytes(resolvedNavHref)))
            navDoc.select("nav a[href]").forEach { a ->
                val label = a.text().trim()
                val href = a.attr("href").substringBefore('#')
                if (label.isNotEmpty() && href.isNotEmpty()) {
                    val resolved = resolveRelativePath(navDir, decodeHref(href))
                    tocTitles.putIfAbsent(resolved, label)
                }
            }
        }

        val chapters = mutableListOf<ParsedEpubChapter>()
        opfDoc.select("spine > itemref").forEachIndexed { idx, ref ->
            val idref = ref.attr("idref")
            val item = manifestById[idref] ?: return@forEachIndexed
            if (item.path !in entries) return@forEachIndexed
            val chapterTitle = tocTitles[item.path]
                ?: item.path.substringAfterLast('/').substringBeforeLast('.')
                    .takeIf { it.isNotBlank() && !it.equals("index", ignoreCase = true) }
                ?: getString(Res.string.novel_import_fallback_chapter, chapters.size + 1)
            chapters.add(
                ParsedEpubChapter(
                    id = item.id.ifBlank { "spine_$idx" },
                    title = chapterTitle,
                    entryPath = item.path,
                ),
            )
        }

        return ParsedEpubBook(
            title = title,
            authors = authors,
            description = description,
            coverUri = coverEntry?.let { "epub://$archivePath#$it" },
            chapters = chapters,
        )
    }

    suspend fun parseChapterXhtml(
        archivePath: String,
        chapterEntryPath: String,
        xhtml: String,
        imageUrl: ((String) -> String?)? = null,
    ): NovelContent = parseChapterXhtml(
        archivePath = archivePath,
        chapterEntryPath = chapterEntryPath,
        xhtml = xhtml,
        emptySection = getString(Res.string.novel_reader_empty_section),
        imageUrl = imageUrl,
    )

    internal fun parseChapterXhtml(
        archivePath: String,
        chapterEntryPath: String,
        xhtml: String,
        emptySection: String,
        imageUrl: ((String) -> String?)? = null,
    ): NovelContent {
        val doc = Ksoup.parse(xhtml)
        val body = doc.body()
        val chapterDir = parentDir(chapterEntryPath)
        val blocks = mutableListOf<NovelBlock>()

        fun resolveImage(href: String): String? {
            if (imageUrl != null) return imageUrl(href)
            val resolved = resolveRelativePath(chapterDir, decodeHref(href))
            return "epub://$archivePath#$resolved"
        }

        fun emitElement(el: Element) {
            val tag = el.tagName().lowercase()
            when (tag) {
                "h1", "h2", "h3", "h4", "h5", "h6" -> {
                    val text = el.text().trim()
                    if (text.isNotEmpty()) {
                        blocks.add(NovelBlock.Heading(level = tag.drop(1).toIntOrNull() ?: 2, text = text))
                    }
                }
                "hr" -> {
                    blocks.add(NovelBlock.Divider)
                }
                "img" -> {
                    val src = el.attr("src").takeIf { it.isNotBlank() } ?: return
                    val resolved = resolveImage(src) ?: return
                    val caption = el.attr("alt").trim().takeIf { it.isNotEmpty() }
                    blocks.add(
                        NovelBlock.Image(
                            image = ImageRequest(url = resolved),
                            caption = caption,
                        ),
                    )
                }
                "image" -> {
                    val href = el.attr("xlink:href").ifBlank { el.attr("href") }.takeIf { it.isNotBlank() } ?: return
                    val resolved = resolveImage(href) ?: return
                    blocks.add(NovelBlock.Image(image = ImageRequest(url = resolved)))
                }
                "p", "blockquote", "li", "pre" -> {
                    val imgs = el.select("img, image")
                    val text = el.text().trim()
                    if (text.isNotEmpty()) {
                        blocks.add(NovelBlock.Paragraph(text))
                    }
                    imgs.forEach { img -> emitElement(img) }
                }
                else -> {
                    val children = el.children()
                    if (children.isEmpty()) {
                        val own = el.text().trim()
                        if (own.isNotEmpty()) {
                            blocks.add(NovelBlock.Paragraph(own))
                        }
                    } else {
                        children.forEach { child -> emitElement(child) }
                    }
                }
            }
        }

        val topChildren = body.children()
        if (topChildren.isEmpty()) {
            val raw = body.text().trim()
            if (raw.isNotEmpty()) {
                blocks.add(NovelBlock.Paragraph(raw))
            }
        } else {
            topChildren.forEach { child -> emitElement(child) }
        }

        return NovelContent(
            format = NovelContentFormat.BLOCKS,
            blocks = blocks.ifEmpty {
                listOf(NovelBlock.Paragraph(body.text().trim().ifBlank { emptySection }))
            },
        )
    }

    private suspend fun findOpfPath(
        entries: Set<String>,
        readEntryBytes: suspend (String) -> ByteArray,
    ): String? {
        val container = entries.firstOrNull { it.equals("META-INF/container.xml", ignoreCase = true) }
        if (container != null) {
            val xml = decodeTextBytesWithFallback(readEntryBytes(container))
            val doc = Ksoup.parseXml(xml)
            val fullPath = doc.selectFirst("rootfile")?.attr("full-path")?.trim()
            if (!fullPath.isNullOrBlank() && fullPath in entries) return fullPath
        }
        return entries.firstOrNull { it.endsWith(".opf", ignoreCase = true) }
    }

    internal fun resolveRelativePath(baseDir: String, relativeHref: String): String {
        val clean = relativeHref.substringBefore('#').substringBefore('?').replace('\\', '/')
        if (clean.startsWith("/")) return clean.trimStart('/')
        val segments = mutableListOf<String>()
        if (baseDir.isNotBlank()) {
            baseDir.split('/').filter { it.isNotBlank() }.forEach { segments.add(it) }
        }
        clean.split('/').forEach { part ->
            when (part) {
                "", "." -> Unit
                ".." -> if (segments.isNotEmpty()) segments.removeAt(segments.lastIndex)
                else -> segments.add(part)
            }
        }
        return segments.joinToString("/")
    }

    private fun parentDir(path: String): String =
        path.replace('\\', '/').substringBeforeLast('/', "")

    private fun decodeHref(raw: String): String {
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '%' && i + 2 < raw.length) {
                val hex = raw.substring(i + 1, i + 3).toIntOrNull(16)
                if (hex != null) {
                    sb.append(hex.toChar())
                    i += 3
                    continue
                }
            }
            sb.append(ch)
            i++
        }
        return sb.toString()
    }

    private data class ManifestItem(
        val id: String,
        val path: String,
        val mediaType: String,
        val properties: String,
    )

    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "avif")
}
