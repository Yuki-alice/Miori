package com.miori.core.database

import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.LocalChapterUpsertPayload
import com.miori.core.database.repository.LocalComicUpsertPayload
import com.miori.core.database.repository.ReaderBackground
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.ReadingMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LibraryRepositoryTest {

    @Test
    fun `rescanning preserves reading progress and updates history`() = runTest {
        val db = createInMemoryAppDatabase()
        val repo = LibraryRepository(db)

        val root = repo.upsertLocalRoot(uri = "/comics", displayName = "Comics")
        repo.syncLocalRootComics(
            rootId = root.id,
            comics = listOf(
                LocalComicUpsertPayload(
                    externalId = "series_a",
                    title = "Series A",
                    authors = listOf("Author X"),
                    localPath = "/comics/Series A",
                    chapters = listOf(
                        LocalChapterUpsertPayload(
                            externalId = "ch_1",
                            title = "Ch 1",
                            pageCount = 10,
                            sortIndex = 0,
                            localPath = "/comics/Series A/Ch 1",
                            storageType = ChapterStorageType.DIRECTORY,
                        ),
                        LocalChapterUpsertPayload(
                            externalId = "ch_2",
                            title = "Ch 2",
                            pageCount = 12,
                            sortIndex = 1,
                            localPath = "/comics/Series A/Ch 2.cbz",
                            storageType = ChapterStorageType.ZIP_ARCHIVE,
                        ),
                    ),
                ),
            ),
        )

        val library = repo.observeLibraryMedia().first()
        assertEquals(1, library.size)
        val media = library.first()
        assertEquals(2L, media.totalChapters)
        assertEquals(2L, media.unreadChapters)

        val chapters = repo.getChapters(media.id)
        repo.saveReadingProgress(media.id, chapters[0].id, pageIndex = 9, totalPages = 10)

        // Rescan same comic with updated chapter 2 pageCount
        repo.syncLocalRootComics(
            rootId = root.id,
            comics = listOf(
                LocalComicUpsertPayload(
                    externalId = "series_a",
                    title = "Series A (Updated)",
                    authors = listOf("Author X"),
                    localPath = "/comics/Series A",
                    chapters = listOf(
                        LocalChapterUpsertPayload(
                            externalId = "ch_1",
                            title = "Ch 1",
                            pageCount = 10,
                            sortIndex = 0,
                            localPath = "/comics/Series A/Ch 1",
                            storageType = ChapterStorageType.DIRECTORY,
                        ),
                        LocalChapterUpsertPayload(
                            externalId = "ch_2",
                            title = "Ch 2",
                            pageCount = 15,
                            sortIndex = 1,
                            localPath = "/comics/Series A/Ch 2.cbz",
                            storageType = ChapterStorageType.ZIP_ARCHIVE,
                        ),
                    ),
                ),
            ),
        )

        val afterRescan = repo.getMedia(media.id)!!
        assertEquals("Series A (Updated)", afterRescan.title)
        assertEquals(1L, afterRescan.unreadChapters)

        val updatedChapters = repo.getChapters(media.id)
        assertTrue(updatedChapters[0].isRead)
        assertEquals(9, updatedChapters[0].lastPageRead)
        assertFalse(updatedChapters[1].isRead)
        assertEquals(15, updatedChapters[1].pageCount)

        val history = repo.observeHistory().first()
        assertEquals(1, history.size)
        assertEquals(chapters[0].id, history.first().chapterId)
    }

    @Test
    fun `per-comic reader preferences override global defaults cleanly`() = runTest {
        val db = createInMemoryAppDatabase()
        val repo = LibraryRepository(db)

        repo.saveReaderPreferences(
            ReaderPreferences.GLOBAL_SCOPE_ID,
            ReaderPreferences(readingMode = ReadingMode.RTL, background = ReaderBackground.DARK_GRAY),
        )

        val root = repo.upsertLocalRoot("/comics", "Comics")
        repo.syncLocalRootComics(
            root.id,
            listOf(
                LocalComicUpsertPayload(
                    externalId = "s1",
                    title = "Webtoon 1",
                    localPath = "/comics/Webtoon 1",
                    chapters = emptyList(),
                ),
            ),
        )
        val mediaId = repo.observeLibraryMedia().first().first().id

        val (inherited, isOverride1) = repo.getReaderPreferences(mediaId)
        assertFalse(isOverride1)
        assertEquals(ReadingMode.RTL, inherited.readingMode)
        assertEquals(ReaderBackground.DARK_GRAY, inherited.background)

        repo.saveReaderPreferences(
            mediaId,
            inherited.copy(readingMode = ReadingMode.WEBTOON, webtoonPaddingDp = 16),
        )
        val (overridden, isOverride2) = repo.getReaderPreferences(mediaId)
        assertTrue(isOverride2)
        assertEquals(ReadingMode.WEBTOON, overridden.readingMode)
        assertEquals(16, overridden.webtoonPaddingDp)

        repo.clearPerComicPreferences(mediaId)
        val (reverted, isOverride3) = repo.getReaderPreferences(mediaId)
        assertFalse(isOverride3)
        assertEquals(ReadingMode.RTL, reverted.readingMode)
    }
}
