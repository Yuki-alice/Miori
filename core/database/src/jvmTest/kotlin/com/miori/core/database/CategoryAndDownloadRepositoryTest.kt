package com.miori.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.DownloadStatus
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.model.Chapter
import com.miori.core.model.MediaDetail
import com.miori.core.model.MediaType
import com.miori.core.model.SourceFailure
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CategoryAndDownloadRepositoryTest {

    @Test
    fun `categories and update timeline sync new chapters cleanly`() = runTest {
        val db = createInMemoryAppDatabase()
        val library = LibraryRepository(db)

        val detail1 = MediaDetail(
            id = "series-100",
            mediaType = MediaType.COMIC,
            title = "Updates Test Series",
            chapters = listOf(
                Chapter(id = "ch-1", title = "第 1 话", number = 1.0),
                Chapter(id = "ch-2", title = "第 2 话", number = 2.0),
            ),
        )
        val firstSync = library.syncRemoteMediaDetail("org.sample.source", detail1)
        library.setInLibrary(firstSync.media.id, true)
        assertEquals(2, firstSync.newChapters.size)

        val oldCh1Discovered = library.getChapters(firstSync.media.id).first { it.externalId == "ch-1" }.discoveredAt
        assertTrue(oldCh1Discovered > 0L)

        // Categories CRUD & assignment
        val catAction = library.createCategory("热血连载")!!
        val catSciFi = library.createCategory("科幻")!!
        library.setMediaCategories(firstSync.media.id, setOf(catAction.id, catSciFi.id))
        assertEquals(1, library.getRemoteLibraryMedia(catAction.id).size)

        val catsAfterAssign = library.getCategories()
        assertEquals(1L, catsAfterAssign.first { it.id == catAction.id }.mediaCount)

        library.renameCategory(catSciFi.id, "星际科幻")
        assertEquals("星际科幻", library.getCategories().first { it.id == catSciFi.id }.name)

        // Second sync introduces ch-3 while preserving discovered_at on ch-1 & ch-2
        val detail2 = detail1.copy(
            chapters = detail1.chapters + Chapter(id = "ch-3", title = "第 3 话", number = 3.0),
        )
        val secondSync = library.syncRemoteMediaDetail("org.sample.source", detail2)
        assertEquals(1, secondSync.newChapters.size)
        assertEquals("ch-3", secondSync.newChapters.first().externalId)
        assertEquals(
            oldCh1Discovered,
            library.getChapters(firstSync.media.id).first { it.externalId == "ch-1" }.discoveredAt,
        )

        val timeline = library.observeUpdateTimeline().first()
        assertEquals(3, timeline.size)
        assertEquals("第 3 话", timeline.first().chapterTitle)

        // Deleting category cleanly cascades media_category link without removing media
        library.deleteCategory(catAction.id)
        assertEquals(setOf(catSciFi.id), library.observeCategoryIdsForMedia(firstSync.media.id).first())
        assertNotNull(library.getMedia(firstSync.media.id))
    }

    @Test
    fun `download repository tracks progress completion failure and cache summary`() = runTest {
        val db = createInMemoryAppDatabase()
        val library = LibraryRepository(db)
        val downloads = DownloadRepository(db)

        val sync = library.syncRemoteMediaDetail(
            sourceId = "org.sample.source",
            detail = MediaDetail(
                id = "dl-series",
                mediaType = MediaType.COMIC,
                title = "Download Test",
                chapters = listOf(
                    Chapter(id = "c1", title = "Ch 1", pageCount = 4),
                    Chapter(id = "c2", title = "Ch 2", pageCount = 3),
                ),
            ),
        )
        val chapters = library.getChapters(sync.media.id)
        val c1 = chapters[0]
        val c2 = chapters[1]

        downloads.enqueueDownload(c1.id, sync.media.id, totalPages = 4)
        downloads.enqueueDownload(c2.id, sync.media.id, totalPages = 3)
        assertEquals(2, downloads.getQueuedDownloads().size)

        downloads.updateProgress(c1.id, DownloadStatus.DOWNLOADING, totalPages = 4, downloadedPages = 2)
        downloads.markCompleted(c1.id, totalPages = 4, localDir = "/tmp/c1", sizeBytes = 4096L)
        downloads.markFailed(c2.id, SourceFailure.SIGN_IN_REQUIRED)
        assertEquals(SourceFailure.SIGN_IN_REQUIRED, downloads.getDownload(c2.id)?.failure)

        val summary = downloads.observeCacheSummary().first()
        assertEquals(1L, summary.completedChapters)
        assertEquals(4096L, summary.totalSizeBytes)

        assertEquals(DownloadStatus.COMPLETED, downloads.getDownload(c1.id)?.status)
        assertEquals(DownloadStatus.FAILED, downloads.getDownload(c2.id)?.status)

        downloads.deleteDownload(c1.id)
        assertNull(downloads.getDownload(c1.id))
        assertEquals(0L, downloads.observeCacheSummary().first().completedChapters)
    }

    @Test
    fun `schema migrates from v1 with typed download failures`() {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        driver.execute(null, "CREATE TABLE local_root (id TEXT NOT NULL PRIMARY KEY, uri TEXT NOT NULL UNIQUE, display_name TEXT NOT NULL, bookmark_data BLOB, added_at INTEGER NOT NULL, last_scanned_at INTEGER);", 0)
        driver.execute(null, "CREATE TABLE media (id TEXT NOT NULL PRIMARY KEY, source_id TEXT NOT NULL, external_id TEXT NOT NULL, media_type TEXT NOT NULL DEFAULT 'COMIC', title TEXT NOT NULL, subtitle TEXT, cover_uri TEXT, authors_json TEXT NOT NULL DEFAULT '[]', tags_json TEXT NOT NULL DEFAULT '[]', tag_groups_json TEXT NOT NULL DEFAULT '{}', description TEXT, status TEXT NOT NULL DEFAULT 'UNKNOWN', in_library INTEGER NOT NULL DEFAULT 1, added_at INTEGER NOT NULL, updated_at INTEGER NOT NULL, last_read_at INTEGER, local_path TEXT, local_root_id TEXT REFERENCES local_root(id) ON DELETE CASCADE, UNIQUE(source_id, external_id));", 0)
        driver.execute(null, "CREATE TABLE category (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL UNIQUE, sort_order INTEGER NOT NULL DEFAULT 0);", 0)
        driver.execute(null, "CREATE TABLE media_category (media_id TEXT NOT NULL REFERENCES media(id) ON DELETE CASCADE, category_id TEXT NOT NULL REFERENCES category(id) ON DELETE CASCADE, PRIMARY KEY(media_id, category_id));", 0)
        driver.execute(null, "CREATE TABLE chapter (id TEXT NOT NULL PRIMARY KEY, media_id TEXT NOT NULL REFERENCES media(id) ON DELETE CASCADE, external_id TEXT NOT NULL, title TEXT NOT NULL, group_name TEXT, chapter_number REAL, published_at INTEGER, scanlator TEXT, page_count INTEGER NOT NULL DEFAULT 0, sort_index INTEGER NOT NULL DEFAULT 0, last_page_read INTEGER NOT NULL DEFAULT 0, is_read INTEGER NOT NULL DEFAULT 0, read_at INTEGER, local_path TEXT, storage_type TEXT NOT NULL DEFAULT 'DIRECTORY', UNIQUE(media_id, external_id));", 0)
        driver.execute(null, "CREATE TABLE reader_preference (scope_id TEXT NOT NULL PRIMARY KEY, reading_mode TEXT NOT NULL DEFAULT 'LTR', scale_type TEXT NOT NULL DEFAULT 'FIT_SCREEN', background_theme TEXT NOT NULL DEFAULT 'BLACK', tap_zone_mode TEXT NOT NULL DEFAULT 'EDGE', show_page_number INTEGER NOT NULL DEFAULT 1, webtoon_padding_dp INTEGER NOT NULL DEFAULT 0, preload_pages INTEGER NOT NULL DEFAULT 3, keep_screen_on INTEGER NOT NULL DEFAULT 1);", 0)
        driver.execute(null, "PRAGMA user_version = 1;", 0)

        AppDatabase.Schema.migrate(driver, 1L, AppDatabase.Schema.version)
        driver.execute(null, "PRAGMA user_version = ${AppDatabase.Schema.version};", 0)

        val db = AppDatabase(driver)
        assertEquals(6L, AppDatabase.Schema.version)
        assertTrue(db.appDatabaseQueries.selectAllDownloads().executeAsList().isEmpty())
        assertTrue(db.appDatabaseQueries.selectAllAppSettings().executeAsList().isEmpty())
    }
}
