package com.miori.feature.novel.parser

import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.LocalChapterUpsertPayload
import com.miori.core.database.repository.LocalComicUpsertPayload
import com.miori.core.model.MediaType
import com.miori.core.storage.LocalFileAccessor
import com.miori.feature.novel.resources.Res
import com.miori.feature.novel.resources.novel_import_empty_text
import com.miori.feature.novel.resources.novel_import_epub_no_chapters
import com.miori.feature.novel.resources.novel_import_untitled
import org.jetbrains.compose.resources.getString

/**
 * Imports local `.epub` and `.txt` novel files into the unified [LibraryRepository]
 * while preserving existing chapter reading offsets across re-imports.
 */
class ScanLocalNovelsUseCase(
    private val fileAccessor: LocalFileAccessor,
    private val libraryRepository: LibraryRepository,
) {
    suspend fun importFile(
        uriOrPath: String,
        displayName: String? = null,
    ): LibraryMediaRecord {
        val baseName = (displayName?.takeIf { it.isNotBlank() }
            ?: uriOrPath.trimEnd('/', '\\').substringAfterLast('/').substringAfterLast('\\'))
            .ifBlank { getString(Res.string.novel_import_untitled) }
        val lower = baseName.lowercase()
        val ext = uriOrPath.substringBefore('?').substringAfterLast('.', "").lowercase()
        val isEpub = lower.endsWith(".epub") || ext == "epub"

        val payload = if (isEpub) {
            val entries = fileAccessor.listZipEntries(uriOrPath).toSet()
            val book = EpubParser.parseBook(
                archivePath = uriOrPath,
                fallbackTitle = baseName.substringBeforeLast('.'),
                entries = entries,
                readEntryBytes = { entry -> fileAccessor.readZipEntryBytes(uriOrPath, entry) },
            )
            require(book.chapters.isNotEmpty()) { getString(Res.string.novel_import_epub_no_chapters) }
            LocalComicUpsertPayload(
                externalId = "novel:$uriOrPath",
                mediaType = MediaType.NOVEL,
                title = book.title,
                coverUri = book.coverUri,
                authors = book.authors,
                description = book.description,
                localPath = uriOrPath,
                chapters = book.chapters.mapIndexed { index, ch ->
                    LocalChapterUpsertPayload(
                        externalId = ch.entryPath,
                        title = ch.title,
                        chapterNumber = (index + 1).toDouble(),
                        pageCount = 1,
                        sortIndex = index,
                        localPath = "$uriOrPath#${ch.entryPath}",
                        storageType = ChapterStorageType.EPUB,
                    )
                },
            )
        } else {
            val bytes = fileAccessor.readFileBytes(uriOrPath)
            val text = decodeTextBytesWithFallback(bytes)
            val bookTitle = baseName.substringBeforeLast('.').ifBlank { baseName }
            val chapters = TxtChapterSplitter.splitChapters(text, fallbackTitle = bookTitle)
            require(chapters.isNotEmpty()) { getString(Res.string.novel_import_empty_text) }
            LocalComicUpsertPayload(
                externalId = "novel:$uriOrPath",
                mediaType = MediaType.NOVEL,
                title = bookTitle,
                localPath = uriOrPath,
                chapters = chapters.mapIndexed { index, ch ->
                    LocalChapterUpsertPayload(
                        externalId = "txt:$index",
                        title = ch.title,
                        chapterNumber = (index + 1).toDouble(),
                        pageCount = ch.content.length.coerceAtLeast(1),
                        sortIndex = index,
                        localPath = uriOrPath,
                        storageType = ChapterStorageType.TXT,
                    )
                },
            )
        }

        return libraryRepository.upsertLocalMedia(payload)
    }
}
