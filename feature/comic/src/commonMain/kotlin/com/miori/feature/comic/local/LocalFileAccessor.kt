package com.miori.feature.comic.local

import com.miori.core.database.repository.ChapterRecord
import okio.FileSystem
import okio.Path

expect class PlatformFileContext

expect class LocalFileAccessor(context: PlatformFileContext) {
    suspend fun scanRoot(rootUri: String): List<ScannedComic>
    suspend fun listChapterPages(chapter: ChapterRecord): List<LocalComicPageSource>
    suspend fun readZipEntryBytes(archivePath: String, entryName: String): ByteArray
    suspend fun readFileBytes(path: String): ByteArray
    suspend fun listZipEntries(archivePath: String): List<String>
}

expect fun platformOkioFileSystem(): FileSystem

expect fun platformDownloadCacheDir(context: PlatformFileContext): Path
