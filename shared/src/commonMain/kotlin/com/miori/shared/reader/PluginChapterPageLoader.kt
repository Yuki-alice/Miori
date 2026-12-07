package com.miori.shared.reader

import com.miori.core.database.repository.ChapterCacheFiles
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.model.ComicPage
import com.miori.core.model.ImageRequest
import com.miori.core.storage.platformOkioFileSystem
import com.miori.feature.comic.local.LocalComicPageSource
import com.miori.feature.comic.reader.ChapterPageLoader
import com.miori.feature.comic.reader.LocalChapterPageLoader
import com.miori.feature.comic.reader.ReaderPageItem
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager
import okio.FileSystem

class PluginChapterPageLoader(
    private val pluginManager: PluginManager,
    private val recoveryUseCase: ExecutePluginWithRecoveryUseCase,
) : ChapterPageLoader {

    override suspend fun loadPages(
        media: LibraryMediaRecord,
        chapter: ChapterRecord,
    ): List<ReaderPageItem> {
        val rawPages = recoveryUseCase {
            pluginManager.getSession(media.sourceId)
                .getComicPages(media.externalId, chapter.externalId)
        }
        return rawPages.sortedBy { it.index }.map { page ->
            val direct = page.image
            if (direct != null) {
                ReaderPageItem.RemoteDirect(index = page.index, request = direct)
            } else {
                ReaderPageItem.RemoteLazy(index = page.index, comicPage = page)
            }
        }
    }

    override suspend fun resolveLazyPage(
        media: LibraryMediaRecord,
        page: ComicPage,
        attempt: Int,
        lastError: String?,
    ): ImageRequest {
        return recoveryUseCase {
            pluginManager.getSession(media.sourceId)
                .resolveComicPage(page = page, attempt = attempt, lastError = lastError)
        }
    }
}

class CompositeChapterPageLoader(
    private val localLoader: LocalChapterPageLoader,
    private val pluginLoader: PluginChapterPageLoader,
    private val downloadRepository: DownloadRepository,
    fileSystem: FileSystem = platformOkioFileSystem(),
) : ChapterPageLoader {
    private val cache = ChapterCacheFiles(fileSystem)

    override suspend fun loadPages(
        media: LibraryMediaRecord,
        chapter: ChapterRecord,
    ): List<ReaderPageItem> {
        if (media.sourceId == "local") {
            return localLoader.loadPages(media, chapter)
        }
        val cached = downloadRepository.readCompletedChapter(chapter.id, cache::readComicPages)
        if (cached != null) {
            return cached.mapIndexed { index, path ->
                ReaderPageItem.Local(index, LocalComicPageSource.FilePage(path.toString()))
            }
        }
        return pluginLoader.loadPages(media, chapter)
    }

    override suspend fun resolveLazyPage(
        media: LibraryMediaRecord,
        page: ComicPage,
        attempt: Int,
        lastError: String?,
    ): ImageRequest {
        return if (media.sourceId == "local") {
            localLoader.resolveLazyPage(media, page, attempt, lastError)
        } else {
            pluginLoader.resolveLazyPage(media, page, attempt, lastError)
        }
    }
}
