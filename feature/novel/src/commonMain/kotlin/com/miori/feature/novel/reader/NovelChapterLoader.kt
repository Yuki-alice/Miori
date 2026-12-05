package com.miori.feature.novel.reader

import com.fleeksoft.ksoup.Ksoup
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.model.ContractJson
import com.miori.core.model.NovelBlock
import com.miori.core.model.NovelContent
import com.miori.core.model.NovelContentFormat
import com.miori.feature.comic.local.LocalFileAccessor
import com.miori.feature.comic.local.platformOkioFileSystem
import com.miori.feature.novel.parser.EpubParser
import com.miori.feature.novel.parser.TxtChapterSplitter
import com.miori.feature.novel.parser.decodeTextBytesWithFallback
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager
import okio.FileSystem
import okio.Path.Companion.toPath

/**
 * Unified novel chapter loader checking offline cached `content.json`, local `.epub` / `.txt`
 * files, and remote plugin `getNovelChapter`, normalizing HTML and plain text into [NovelBlock] lists.
 */
class NovelChapterLoader(
    private val fileAccessor: LocalFileAccessor,
    private val downloadRepository: DownloadRepository,
    private val pluginManager: PluginManager,
    private val recoveryUseCase: ExecutePluginWithRecoveryUseCase,
    private val fileSystem: FileSystem = platformOkioFileSystem(),
) {
    suspend fun loadChapter(
        media: LibraryMediaRecord,
        chapter: ChapterRecord,
    ): NovelContent {
        // 1. Offline cached novel content first
        val dl = downloadRepository.getDownload(chapter.id)
        if (dl?.status == DownloadStatus.COMPLETED && !dl.localDir.isNullOrBlank()) {
            val contentFile = dl.localDir!!.toPath() / "content.json"
            if (fileSystem.exists(contentFile)) {
                val rawJson = fileSystem.read(contentFile) { readUtf8() }
                val cached = ContractJson.decodeFromString<NovelContent>(rawJson)
                return normalizeContent(cached)
            }
        }

        // 2. Local EPUB / TXT or Remote Plugin
        val raw = when (chapter.storageType) {
            ChapterStorageType.EPUB -> {
                val spec = chapter.localPath.orEmpty()
                val sep = spec.lastIndexOf('#')
                val archivePath = if (sep > 0) spec.substring(0, sep) else media.localPath.orEmpty()
                val entryPath = if (sep > 0) spec.substring(sep + 1) else chapter.externalId
                val html = decodeTextBytesWithFallback(fileAccessor.readZipEntryBytes(archivePath, entryPath))
                EpubParser.parseChapterXhtml(archivePath, entryPath, html)
            }
            ChapterStorageType.TXT -> {
                val filePath = chapter.localPath ?: media.localPath.orEmpty()
                val text = decodeTextBytesWithFallback(fileAccessor.readFileBytes(filePath))
                val chapters = TxtChapterSplitter.splitChapters(text, fallbackTitle = media.title)
                val targetIndex = chapter.externalId.removePrefix("txt:").toIntOrNull()
                    ?: chapter.sortIndex
                val body = chapters.getOrNull(targetIndex)?.content
                    ?: chapters.firstOrNull { it.title == chapter.title }?.content
                    ?: ""
                NovelContent(
                    format = NovelContentFormat.BLOCKS,
                    blocks = listOf(NovelBlock.Heading(1, chapter.title)) +
                        body.split(Regex("""\n+""")).map { it.trim() }.filter { it.isNotEmpty() }
                            .map { NovelBlock.Paragraph(it) },
                )
            }
            ChapterStorageType.REMOTE,
            ChapterStorageType.DIRECTORY,
            ChapterStorageType.ZIP_ARCHIVE -> {
                recoveryUseCase {
                    pluginManager.getSession(media.sourceId)
                        .getNovelChapter(media.externalId, chapter.externalId)
                }
            }
        }
        return normalizeContent(raw)
    }

    internal fun normalizeContent(raw: NovelContent): NovelContent {
        val blocks = when (raw.format) {
            NovelContentFormat.BLOCKS -> raw.blocks.orEmpty()
            NovelContentFormat.HTML -> {
                val parsed = EpubParser.parseChapterXhtml("", "", raw.html.orEmpty())
                parsed.blocks.orEmpty()
            }
            NovelContentFormat.PLAIN_TEXT -> {
                val paragraphs = raw.text.orEmpty()
                    .replace("\r\n", "\n")
                    .split(Regex("""\n+"""))
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                paragraphs.map { NovelBlock.Paragraph(it) }
            }
        }
        return raw.copy(
            format = NovelContentFormat.BLOCKS,
            blocks = blocks.ifEmpty { listOf(NovelBlock.Paragraph("（本章节暂无正文内容）")) },
        )
    }
}
