package com.miori.feature.comic.local

import com.miori.core.database.repository.ChapterRecord
import okio.FileSystem

expect class PlatformFileContext

expect class LocalFileAccessor(context: PlatformFileContext) {
    suspend fun scanRoot(rootUri: String): List<ScannedComic>
    suspend fun listChapterPages(chapter: ChapterRecord): List<LocalComicPageSource>
    suspend fun readZipEntryBytes(archivePath: String, entryName: String): ByteArray
}

expect fun platformOkioFileSystem(): FileSystem
