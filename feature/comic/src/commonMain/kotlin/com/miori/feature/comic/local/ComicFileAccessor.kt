package com.miori.feature.comic.local

import com.miori.core.database.repository.ChapterRecord
import com.miori.core.storage.PlatformFileContext

expect class ComicFileAccessor(context: PlatformFileContext) {
    suspend fun scanRoot(rootUri: String): List<ScannedComic>
    suspend fun listChapterPages(chapter: ChapterRecord): List<LocalComicPageSource>
}
