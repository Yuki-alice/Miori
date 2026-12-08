package com.miori.feature.novel.reader

import com.miori.core.database.repository.ChapterCacheFiles
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.model.NovelBlock
import com.miori.core.model.NovelContent
import com.miori.core.model.NovelContentFormat
import com.miori.core.storage.LocalFileAccessor
import com.miori.core.storage.platformOkioFileSystem
import com.miori.feature.novel.parser.EpubParser
import com.miori.feature.novel.parser.TxtChapterSplitter
import com.miori.feature.novel.parser.decodeTextBytesWithFallback
import com.miori.feature.novel.parser.localizedNovelContentNormalizer
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager
import okio.FileSystem

/**
 * Unified novel chapter loader checking offline cached `content.json`, local `.epub` / `.txt`
 * files, and remote plugin `getNovelChapter`, normalizing HTML and plain text into [NovelBlock] lists.
 */
class NovelChapterLoader(
    private val fileAccessor: LocalFileAccessor,
    private val downloadRepository: DownloadRepository,
    private val pluginManager: PluginManager,
    private val recoveryUseCase: ExecutePluginWithRecoveryUseCase,
    fileSystem: FileSystem = platformOkioFileSystem(),
) {
    private val cache = ChapterCacheFiles(fileSystem)
    suspend fun loadChapter(
        media: LibraryMediaRecord,
        chapter: ChapterRecord,
    ): NovelContent {
        val normalize = localizedNovelContentNormalizer()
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
                downloadRepository.readCompletedChapter(chapter.id) { cache.readNovel(it, normalize) }
                    ?: recoveryUseCase {
                        pluginManager.getSession(media.sourceId)
                            .getNovelChapter(media.externalId, chapter.externalId)
                    }
            }
        }
        return normalize(raw)
    }
}
