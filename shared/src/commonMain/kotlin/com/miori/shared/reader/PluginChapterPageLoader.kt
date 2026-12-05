package com.miori.shared.reader

import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.model.ComicPage
import com.miori.core.model.ImageRequest
import com.miori.feature.comic.reader.ChapterPageLoader
import com.miori.feature.comic.reader.LocalChapterPageLoader
import com.miori.feature.comic.reader.ReaderPageItem
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager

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
        return rawPages.map { page ->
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
) : ChapterPageLoader {

    private fun select(media: LibraryMediaRecord): ChapterPageLoader =
        if (media.sourceId == "local") localLoader else pluginLoader

    override suspend fun loadPages(
        media: LibraryMediaRecord,
        chapter: ChapterRecord,
    ): List<ReaderPageItem> = select(media).loadPages(media, chapter)

    override suspend fun resolveLazyPage(
        media: LibraryMediaRecord,
        page: ComicPage,
        attempt: Int,
        lastError: String?,
    ): ImageRequest = select(media).resolveLazyPage(media, page, attempt, lastError)
}
