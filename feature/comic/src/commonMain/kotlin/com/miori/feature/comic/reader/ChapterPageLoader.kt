package com.miori.feature.comic.reader

import androidx.compose.runtime.Immutable
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.model.ComicPage
import com.miori.core.model.ImageRequest
import com.miori.feature.comic.local.ComicFileAccessor
import com.miori.feature.comic.local.LocalComicPageSource

/**
 * Unified reader page abstraction spanning local filesystem/archive pages, direct remote
 * [ImageRequest] pages, and two-step lazy pages resolved on demand via plugins.
 */
@Immutable
sealed interface ReaderPageItem {
    val index: Int
    val coilModel: Any?

    @Immutable
    data class Local(
        override val index: Int,
        val source: LocalComicPageSource,
    ) : ReaderPageItem {
        override val coilModel: Any = source
    }

    @Immutable
    data class RemoteDirect(
        override val index: Int,
        val request: ImageRequest,
        val retryNonce: Int = 0,
    ) : ReaderPageItem {
        override val coilModel: Any = request
    }

    @Immutable
    data class RemoteLazy(
        override val index: Int,
        val comicPage: ComicPage,
        val resolved: ImageRequest? = null,
        val isResolving: Boolean = false,
        val error: String? = null,
        val attempt: Int = 0,
    ) : ReaderPageItem {
        override val coilModel: Any? = resolved
    }
}

interface ChapterPageLoader {
    suspend fun loadPages(media: LibraryMediaRecord, chapter: ChapterRecord): List<ReaderPageItem>

    suspend fun resolveLazyPage(
        media: LibraryMediaRecord,
        page: ComicPage,
        attempt: Int,
        lastError: String?,
    ): ImageRequest
}

class LocalChapterPageLoader(
    private val fileAccessor: ComicFileAccessor,
) : ChapterPageLoader {
    override suspend fun loadPages(
        media: LibraryMediaRecord,
        chapter: ChapterRecord,
    ): List<ReaderPageItem> = fileAccessor.listChapterPages(chapter).mapIndexed { idx, source ->
        ReaderPageItem.Local(index = idx, source = source)
    }

    override suspend fun resolveLazyPage(
        media: LibraryMediaRecord,
        page: ComicPage,
        attempt: Int,
        lastError: String?,
    ): ImageRequest = page.image
        ?: error("Local chapter loader does not support lazy remote page resolution")
}
