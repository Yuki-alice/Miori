package com.miori.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.miori.core.database.repository.AccentPalette
import com.miori.core.database.repository.AppSettingsRepository
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.BottomNavLabelMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.ExploreChannelSubscription
import com.miori.core.database.repository.LibraryBadgeFlags
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.LocalChapterUpsertPayload
import com.miori.core.database.repository.LocalComicUpsertPayload
import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.database.repository.ReadingStatsRepository
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.MediaType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ReadingStatsAndMigrationTest {

    @Test
    fun `v1 schema migrates cleanly to latest v5 with reading_session support`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        // Create v1 baseline schema tables (one statement per execute call for JDBC SQLite)
        listOf(
            "CREATE TABLE local_root (id TEXT NOT NULL PRIMARY KEY, uri TEXT NOT NULL UNIQUE, display_name TEXT NOT NULL, bookmark_data BLOB, added_at INTEGER NOT NULL, last_scanned_at INTEGER);",
            "CREATE TABLE media (id TEXT NOT NULL PRIMARY KEY, source_id TEXT NOT NULL, external_id TEXT NOT NULL, media_type TEXT NOT NULL DEFAULT 'COMIC', title TEXT NOT NULL, subtitle TEXT, cover_uri TEXT, authors_json TEXT NOT NULL DEFAULT '[]', tags_json TEXT NOT NULL DEFAULT '[]', tag_groups_json TEXT NOT NULL DEFAULT '{}', description TEXT, status TEXT NOT NULL DEFAULT 'UNKNOWN', in_library INTEGER NOT NULL DEFAULT 1, added_at INTEGER NOT NULL, updated_at INTEGER NOT NULL, last_read_at INTEGER, local_path TEXT, local_root_id TEXT REFERENCES local_root(id) ON DELETE CASCADE, UNIQUE(source_id, external_id));",
            "CREATE TABLE category (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL UNIQUE, sort_order INTEGER NOT NULL DEFAULT 0);",
            "CREATE TABLE media_category (media_id TEXT NOT NULL REFERENCES media(id) ON DELETE CASCADE, category_id TEXT NOT NULL REFERENCES category(id) ON DELETE CASCADE, PRIMARY KEY(media_id, category_id));",
            "CREATE TABLE chapter (id TEXT NOT NULL PRIMARY KEY, media_id TEXT NOT NULL REFERENCES media(id) ON DELETE CASCADE, external_id TEXT NOT NULL, title TEXT NOT NULL, group_name TEXT, chapter_number REAL, published_at INTEGER, scanlator TEXT, page_count INTEGER NOT NULL DEFAULT 0, sort_index INTEGER NOT NULL DEFAULT 0, last_page_read INTEGER NOT NULL DEFAULT 0, is_read INTEGER NOT NULL DEFAULT 0, read_at INTEGER, local_path TEXT, storage_type TEXT NOT NULL DEFAULT 'DIRECTORY', UNIQUE(media_id, external_id));",
            "CREATE TABLE reading_history (media_id TEXT NOT NULL PRIMARY KEY REFERENCES media(id) ON DELETE CASCADE, chapter_id TEXT NOT NULL REFERENCES chapter(id) ON DELETE CASCADE, last_page INTEGER NOT NULL DEFAULT 0, total_pages INTEGER NOT NULL DEFAULT 0, read_at INTEGER NOT NULL);",
            "CREATE TABLE reader_preference (scope_id TEXT NOT NULL PRIMARY KEY, reading_mode TEXT NOT NULL DEFAULT 'LTR', scale_type TEXT NOT NULL DEFAULT 'FIT_SCREEN', background_theme TEXT NOT NULL DEFAULT 'BLACK', tap_zone_mode TEXT NOT NULL DEFAULT 'EDGE', show_page_number INTEGER NOT NULL DEFAULT 1, webtoon_padding_dp INTEGER NOT NULL DEFAULT 0, preload_pages INTEGER NOT NULL DEFAULT 3, keep_screen_on INTEGER NOT NULL DEFAULT 1);",
            "PRAGMA user_version = 1;",
        ).forEach { ddl -> driver.execute(null, ddl, 0) }

        AppDatabase.Schema.migrate(driver, 1L, AppDatabase.Schema.version)
        val db = AppDatabase(driver)
        val library = LibraryRepository(db, dispatcher)
        val stats = ReadingStatsRepository(db, dispatcher)

        val media = library.upsertLocalMedia(
            LocalComicUpsertPayload(
                externalId = "migrated-1",
                title = "Migrated Series",
                localPath = "/comics/migrated",
                chapters = listOf(
                    LocalChapterUpsertPayload("c1", "Ch 1", sortIndex = 0, localPath = "/comics/migrated/1", storageType = ChapterStorageType.DIRECTORY),
                ),
            ),
        )
        stats.recordDuration(media.id, deltaSeconds = 120L, nowMs = 1_700_000_000_000L, dateKey = "2026-12-06")
        val period = stats.observePeriodStats("2026-12-01", "2026-12-31").first()
        assertEquals(120L, period.totalSeconds)
        assertEquals(1, period.mediaBreakdown.size)
        assertEquals("Migrated Series", period.mediaBreakdown.first().title)
    }

    @Test
    fun `reading stats accumulates duration per day and aggregates overview`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val db = createInMemoryAppDatabase()
        val library = LibraryRepository(db, dispatcher)
        val stats = ReadingStatsRepository(db, dispatcher)

        val comic = library.upsertLocalMedia(
            LocalComicUpsertPayload(
                externalId = "comic-a",
                mediaType = MediaType.COMIC,
                title = "Comic Alpha",
                tags = listOf("Fantasy", "Adventure"),
                localPath = "/comics/a",
                chapters = listOf(
                    LocalChapterUpsertPayload("c1", "Ch 1", sortIndex = 0, localPath = "/comics/a/1", storageType = ChapterStorageType.DIRECTORY),
                    LocalChapterUpsertPayload("c2", "Ch 2", sortIndex = 1, localPath = "/comics/a/2", storageType = ChapterStorageType.DIRECTORY),
                ),
            ),
        )
        val novel = library.upsertLocalMedia(
            LocalComicUpsertPayload(
                externalId = "novel-b",
                mediaType = MediaType.NOVEL,
                title = "Novel Beta",
                tags = listOf("Fantasy"),
                localPath = "/novels/b.epub",
                chapters = listOf(
                    LocalChapterUpsertPayload("n1", "Vol 1", sortIndex = 0, localPath = "/novels/b.epub#1", storageType = ChapterStorageType.EPUB),
                ),
            ),
        )

        val comicChapters = library.getChapters(comic.id)
        library.setChaptersRead(comicChapters.map { it.id }, true)

        // Zero/negative durations are ignored
        stats.recordDuration(comic.id, 0L, dateKey = "2026-12-05")
        stats.recordDuration(comic.id, -5L, dateKey = "2026-12-05")

        // Accumulate across multiple calls and days
        stats.recordDuration(comic.id, 90L, nowMs = 1000L, dateKey = "2026-12-05")
        stats.recordDuration(comic.id, 45L, nowMs = 2000L, dateKey = "2026-12-05")
        stats.recordDuration(novel.id, 300L, nowMs = 3000L, dateKey = "2026-12-06")

        val period = stats.observePeriodStats("2026-12-01", "2026-12-07").first()
        assertEquals(435L, period.totalSeconds)
        assertEquals(2, period.activeDays)
        assertEquals(listOf("2026-12-05", "2026-12-06"), period.dailyTotals.map { it.dateKey })
        assertEquals(2, period.mediaBreakdown.size)
        // Sorted descending by total duration: Novel Beta (300s) before Comic Alpha (135s)
        assertEquals("Novel Beta", period.mediaBreakdown[0].title)
        assertEquals(300L, period.mediaBreakdown[0].durationSeconds)
        assertEquals("Comic Alpha", period.mediaBreakdown[1].title)
        assertEquals(135L, period.mediaBreakdown[1].durationSeconds)

        val overview = stats.observeOverviewStats().first()
        assertEquals(2, overview.totalLibraryMedia)
        assertEquals(1, overview.comicCount)
        assertEquals(1, overview.novelCount)
        assertEquals(1, overview.completedMediaCount)
        assertEquals(2L, overview.totalReadChapters)
        assertEquals(3L, overview.totalChapters)
        assertEquals(435L, overview.totalReadingSecondsAllTime)
        assertTrue(overview.topTags.first() == ("Fantasy" to 2))
    }

    @Test
    fun `extended appearance nav and explore settings persist cleanly`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val db = createInMemoryAppDatabase()
        val repo = AppSettingsRepository(db, dispatcher)

        val updated = repo.update {
            it.copy(
                themeMode = AppThemeMode.DARK,
                accentPalette = AccentPalette.VIOLET,
                topBarBlurStyle = TopBarBlurStyle.PROGRESSIVE,
                bottomNavStyle = BottomNavStyle.FLOATING_LIQUID_GLASS,
                bottomNavLabelMode = BottomNavLabelMode.SELECTED_ONLY,
                libraryBadgeFlags = LibraryBadgeFlags(
                    showUnread = true,
                    showSourceIcon = true,
                    showAuthor = true,
                    showReadProgress = true,
                ),
                exploreSubscriptions = listOf(
                    ExploreChannelSubscription("demo.source", "latest", "最新更新"),
                    ExploreChannelSubscription("demo.source", "popular", "热门排行"),
                ),
                exploreSubscriptionsConfigured = true,
            )
        }

        val reloaded = repo.getSettings()
        assertEquals(updated, reloaded)
        assertEquals(AccentPalette.VIOLET, reloaded.accentPalette)
        assertEquals(TopBarBlurStyle.PROGRESSIVE, reloaded.topBarBlurStyle)
        assertEquals(BottomNavStyle.FLOATING_LIQUID_GLASS, reloaded.bottomNavStyle)
        assertEquals(BottomNavLabelMode.SELECTED_ONLY, reloaded.bottomNavLabelMode)
        assertTrue(reloaded.libraryBadgeFlags.showAuthor)
        assertTrue(reloaded.libraryBadgeFlags.showReadProgress)
        assertEquals(2, reloaded.exploreSubscriptions.size)
        assertTrue(reloaded.exploreSubscriptionsConfigured)
    }
}
