package com.miori.feature.comic.local

import com.miori.core.database.repository.HistoryRecord
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.model.ImageRequest

/**
 * Resolves the appropriate Coil 3 model for both local files and remote plugin [ImageRequest]s.
 */
fun LibraryMediaRecord.toCoilCoverModel(): Any? = when {
    coverRequest != null -> coverRequest
    sourceId == "local" && !coverUri.isNullOrBlank() -> LocalComicPageSource.FilePage(coverUri!!)
    !coverUri.isNullOrBlank() -> ImageRequest(url = coverUri!!)
    else -> null
}

fun HistoryRecord.toCoilCoverModel(): Any? = when {
    mediaCoverRequest != null -> mediaCoverRequest
    sourceId == "local" && !mediaCoverUri.isNullOrBlank() -> LocalComicPageSource.FilePage(mediaCoverUri!!)
    !mediaCoverUri.isNullOrBlank() -> ImageRequest(url = mediaCoverUri!!)
    else -> null
}
