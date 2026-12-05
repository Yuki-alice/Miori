package com.miori.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.Chapter
import com.miori.core.model.ImageRequest
import com.miori.core.model.MediaDetail
import com.miori.core.model.MediaStatus
import com.miori.core.model.MediaType
import com.miori.core.model.PluginCapability
import com.miori.core.model.PluginManifest
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PluginRepositoryTest {

    @Test
    fun `plugin crud preserves settings and cascades kv deletion`() = runTest {
        val db = createInMemoryAppDatabase()
        val repo = PluginRepository(db)

        val subscribed = repo.upsertRepo("https://example.invalid/repo.json", "Demo Repo")
        assertEquals("Demo Repo", subscribed.name)
        assertEquals(1, repo.getRepos().size)

        val manifestV1 = PluginManifest(
            id = "org.test.source",
            name = "Test Source",
            version = "1.0.0",
            apiVersion = 1,
            minAppVersion = "0.1.0",
            lang = "zh-CN",
            mediaTypes = listOf(MediaType.COMIC),
            nsfw = false,
            capabilities = listOf(PluginCapability.POPULAR, PluginCapability.SEARCH),
        )
        repo.upsertPlugin(manifestV1, "definePlugin({})")
        repo.setPluginEnabled(manifestV1.id, false)
        repo.updatePluginSettings(manifestV1.id, mapOf("cdn" to JsonPrimitive("mirror-b")))
        repo.setKv(manifestV1.id, "cursor", "abc", isSecret = false)
        repo.setKv(manifestV1.id, "token", "secret-xyz", isSecret = true)

        assertEquals("abc", repo.getKv(manifestV1.id, "cursor", isSecret = false))
        assertEquals("secret-xyz", repo.getKv(manifestV1.id, "token", isSecret = true))
        assertNull(repo.getKv(manifestV1.id, "token", isSecret = false))
        assertTrue(repo.getEnabledPlugins().isEmpty())

        // Re-upserting newer version preserves disabled flag & settings
        val manifestV2 = manifestV1.copy(version = "1.1.0")
        val updated = repo.upsertPlugin(manifestV2, "definePlugin({ /* v2 */ })")
        assertEquals("1.1.0", updated.manifest.version)
        assertFalse(updated.enabled)
        assertEquals(JsonPrimitive("mirror-b"), updated.settingsJson["cdn"])

        // Deleting plugin cascades plugin_kv
        repo.deletePlugin(manifestV1.id)
        assertNull(repo.getPlugin(manifestV1.id))
        assertNull(repo.getKv(manifestV1.id, "cursor", isSecret = false))
        assertNull(repo.getKv(manifestV1.id, "token", isSecret = true))
    }

    @Test
    fun `remote media upsert preserves in_library and chapter progress`() = runTest {
        val db = createInMemoryAppDatabase()
        val library = LibraryRepository(db)

        val detailV1 = MediaDetail(
            id = "series-42",
            mediaType = MediaType.COMIC,
            title = "Remote Comic",
            cover = ImageRequest(
                url = "https://example.invalid/cover.jpg",
                headers = mapOf("Referer" to "https://example.invalid/"),
            ),
            authors = listOf("Author A"),
            tagGroups = mapOf("genre" to listOf("科幻", "冒险")),
            status = MediaStatus.ONGOING,
            chapters = listOf(
                Chapter(id = "ch-1", title = "第 1 话", group = "正篇", number = 1.0, pageCount = 20),
                Chapter(id = "ch-2", title = "第 2 话", group = "正篇", number = 2.0, pageCount = 18),
            ),
        )
        val saved = library.upsertRemoteMediaDetail("org.test.source", detailV1)
        assertFalse(saved.inLibrary)
        assertEquals("https://example.invalid/cover.jpg", saved.coverRequest?.url)

        val ch1 = library.getChapters(saved.id).first { it.externalId == "ch-1" }
        library.setInLibrary(saved.id, true)
        library.saveReadingProgress(saved.id, ch1.id, pageIndex = 9, totalPages = 20)

        // Sync updated remote metadata
        val detailV2 = detailV1.copy(
            title = "Remote Comic (Updated)",
            chapters = detailV1.chapters + Chapter(id = "ch-3", title = "第 3 话", group = "正篇", number = 3.0),
        )
        val refreshed = library.upsertRemoteMediaDetail("org.test.source", detailV2)
        assertTrue(refreshed.inLibrary)
        assertEquals("Remote Comic (Updated)", refreshed.title)

        val chapters = library.getChapters(refreshed.id)
        assertEquals(3, chapters.size)
        assertEquals(9, chapters.first { it.externalId == "ch-1" }.lastPageRead)
        assertEquals(1, library.observeLibraryMedia().let {
            db.appDatabaseQueries.selectLibraryMedia().executeAsList().size
        })
    }

    @Test
    fun `schema migrates cleanly from v1 to v2`() {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        // Simulate existing v1 database
        driver.execute(null, "CREATE TABLE local_root (id TEXT NOT NULL PRIMARY KEY, uri TEXT NOT NULL UNIQUE, display_name TEXT NOT NULL, bookmark_data BLOB, added_at INTEGER NOT NULL, last_scanned_at INTEGER);", 0)
        driver.execute(null, "CREATE TABLE media (id TEXT NOT NULL PRIMARY KEY, source_id TEXT NOT NULL, external_id TEXT NOT NULL, media_type TEXT NOT NULL DEFAULT 'COMIC', title TEXT NOT NULL, subtitle TEXT, cover_uri TEXT, authors_json TEXT NOT NULL DEFAULT '[]', tags_json TEXT NOT NULL DEFAULT '[]', tag_groups_json TEXT NOT NULL DEFAULT '{}', description TEXT, status TEXT NOT NULL DEFAULT 'UNKNOWN', in_library INTEGER NOT NULL DEFAULT 1, added_at INTEGER NOT NULL, updated_at INTEGER NOT NULL, last_read_at INTEGER, local_path TEXT, local_root_id TEXT REFERENCES local_root(id) ON DELETE CASCADE, UNIQUE(source_id, external_id));", 0)
        driver.execute(null, "CREATE TABLE chapter (id TEXT NOT NULL PRIMARY KEY, media_id TEXT NOT NULL REFERENCES media(id) ON DELETE CASCADE, external_id TEXT NOT NULL, title TEXT NOT NULL, group_name TEXT, chapter_number REAL, published_at INTEGER, scanlator TEXT, page_count INTEGER NOT NULL DEFAULT 0, sort_index INTEGER NOT NULL DEFAULT 0, last_page_read INTEGER NOT NULL DEFAULT 0, is_read INTEGER NOT NULL DEFAULT 0, read_at INTEGER, local_path TEXT, storage_type TEXT NOT NULL DEFAULT 'DIRECTORY', UNIQUE(media_id, external_id));", 0)
        driver.execute(null, "CREATE TABLE reader_preference (scope_id TEXT NOT NULL PRIMARY KEY, reading_mode TEXT NOT NULL DEFAULT 'LTR', scale_type TEXT NOT NULL DEFAULT 'FIT_SCREEN', background_theme TEXT NOT NULL DEFAULT 'BLACK', tap_zone_mode TEXT NOT NULL DEFAULT 'EDGE', show_page_number INTEGER NOT NULL DEFAULT 1, webtoon_padding_dp INTEGER NOT NULL DEFAULT 0, preload_pages INTEGER NOT NULL DEFAULT 3, keep_screen_on INTEGER NOT NULL DEFAULT 1);", 0)
        driver.execute(null, "PRAGMA user_version = 1;", 0)

        AppDatabase.Schema.migrate(driver, 1L, AppDatabase.Schema.version)
        driver.execute(null, "PRAGMA user_version = ${AppDatabase.Schema.version};", 0)

        val db = AppDatabase(driver)
        assertNotNull(db.appDatabaseQueries.selectAllPlugins().executeAsList())
        assertTrue(AppDatabase.Schema.version >= 2L)
    }
}
