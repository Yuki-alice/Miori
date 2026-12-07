package com.miori.feature.comic.local

import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.LocalChapterUpsertPayload
import com.miori.core.database.repository.LocalComicUpsertPayload
import com.miori.core.database.repository.LocalRootRecord

class ScanLocalLibraryUseCase(
    private val libraryRepository: LibraryRepository,
    private val fileAccessor: ComicFileAccessor,
) {
    suspend fun scanAllRoots(): Int {
        val roots = libraryRepository.getLocalRoots()
        var totalComics = 0
        for (root in roots) {
            totalComics += scanRoot(root)
        }
        return totalComics
    }

    suspend fun addAndScanRoot(
        uri: String,
        displayName: String,
    ): Pair<LocalRootRecord, Int> {
        val root = libraryRepository.upsertLocalRoot(uri = uri, displayName = displayName)
        val count = scanRoot(root)
        return root to count
    }

    suspend fun scanRoot(root: LocalRootRecord): Int {
        val scanned = fileAccessor.scanRoot(root.uri)
        val payloads = scanned.map { comic ->
            LocalComicUpsertPayload(
                externalId = comic.externalId,
                title = comic.title,
                subtitle = comic.subtitle,
                coverUri = comic.coverUri,
                authors = comic.authors,
                tags = comic.tags,
                tagGroups = comic.tagGroups,
                description = comic.description,
                status = comic.status,
                localPath = comic.localPath,
                chapters = comic.chapters.map { ch ->
                    LocalChapterUpsertPayload(
                        externalId = ch.externalId,
                        title = ch.title,
                        groupName = ch.groupName,
                        chapterNumber = ch.chapterNumber,
                        pageCount = ch.pageCount,
                        sortIndex = ch.sortIndex,
                        localPath = ch.localPath,
                        storageType = ch.storageType,
                    )
                },
            )
        }
        libraryRepository.syncLocalRootComics(root.id, payloads)
        return payloads.size
    }
}
