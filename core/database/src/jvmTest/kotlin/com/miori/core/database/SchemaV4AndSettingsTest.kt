package com.miori.core.database

import com.miori.core.database.repository.AppSettingsRepository
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.database.repository.CoverGridDensity
import com.miori.core.database.repository.LibraryCardStyle
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.LocalChapterUpsertPayload
import com.miori.core.database.repository.LocalComicUpsertPayload
import com.miori.core.database.repository.NovelPreferences
import com.miori.core.database.repository.NovelReadingMode
import com.miori.core.database.repository.NovelTheme
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.model.MediaType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SchemaV4AndSettingsTest {

    @Test
    fun `app settings persist theme incognito nsfw and card style`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val db = createInMemoryAppDatabase()
        val repo = AppSettingsRepository(db, dispatcher)

        val initial = repo.observeSettings().first()
        assertEquals(AppThemeMode.SYSTEM, initial.themeMode)
        assertFalse(initial.incognitoMode)
        assertFalse(initial.showNsfw)

        val updated = repo.update {
            it.copy(
                themeMode = AppThemeMode.AMOLED_DARK,
                incognitoMode = true,
                showNsfw = true,
                libraryCardStyle = LibraryCardStyle.OVERLAY_TITLE,
                autoDownloadOnUpdate = true,
                autoDeleteReadCache = true,
            )
        }
        assertEquals(AppThemeMode.AMOLED_DARK, updated.themeMode)
        assertEquals(updated, repo.getSettings())
    }

    @Test
    fun `cover grid density defaults for saved settings and persists separately from card style`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = AppSettingsRepository(createInMemoryAppDatabase(), dispatcher)
        repo.setRawValue("app_settings_json", """{"libraryCardStyle":"OVERLAY_TITLE"}""")

        val existing = repo.getSettings()
        assertEquals(CoverGridDensity.STANDARD, existing.coverGridDensity)
        assertEquals(LibraryCardStyle.OVERLAY_TITLE, existing.libraryCardStyle)

        repo.update { it.copy(coverGridDensity = CoverGridDensity.COMPACT) }
        val saved = repo.getSettings()
        assertEquals(CoverGridDensity.COMPACT, saved.coverGridDensity)
        assertEquals(LibraryCardStyle.OVERLAY_TITLE, saved.libraryCardStyle)
    }

    @Test
    fun `reader and novel preferences support v4 columns and per-book overrides`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val db = createInMemoryAppDatabase()
        val library = LibraryRepository(db, dispatcher)

        library.saveReaderPreferences(
            ReaderPreferences.GLOBAL_SCOPE_ID,
            ReaderPreferences(
                doublePageMode = true,
                autoCropBorders = true,
                volumeKeyPaging = true,
                brightnessDim = 0.35f,
            ),
        )
        val (loadedReader, isOverride) = library.getReaderPreferences("some_media")
        assertFalse(isOverride)
        assertTrue(loadedReader.doublePageMode)
        assertTrue(loadedReader.autoCropBorders)
        assertTrue(loadedReader.volumeKeyPaging)
        assertEquals(0.35f, loadedReader.brightnessDim)

        library.saveNovelPreferences(
            "novel_1",
            NovelPreferences(
                readingMode = NovelReadingMode.PAGED,
                fontSizeSp = 22,
                lineHeightMultiplier = 1.85f,
                paragraphSpacingDp = 16,
                paddingHorizontalDp = 24,
                firstLineIndent = false,
                theme = NovelTheme.SEPIA,
            ),
        )
        val (bookNovelPrefs, isBookOverride) = library.getNovelPreferences("novel_1")
        assertTrue(isBookOverride)
        assertEquals(NovelReadingMode.PAGED, bookNovelPrefs.readingMode)
        assertEquals(22, bookNovelPrefs.fontSizeSp)
        assertEquals(NovelTheme.SEPIA, bookNovelPrefs.theme)

        library.clearPerBookNovelPreferences("novel_1")
        val (fallbackNovel, stillOverride) = library.getNovelPreferences("novel_1")
        assertFalse(stillOverride)
        assertEquals(NovelTheme.PAPER, fallbackNovel.theme)
    }

    @Test
    fun `standalone local novel upsert preserves chapter reading progress`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val db = createInMemoryAppDatabase()
        val library = LibraryRepository(db, dispatcher)

        val payload = LocalComicUpsertPayload(
            externalId = "novel:/books/demo.epub",
            mediaType = MediaType.NOVEL,
            title = "Demo Novel",
            authors = listOf("Author X"),
            localPath = "/books/demo.epub",
            chapters = listOf(
                LocalChapterUpsertPayload(
                    externalId = "ch-1",
                    title = "第一章",
                    sortIndex = 0,
                    localPath = "/books/demo.epub#ch1.xhtml",
                    storageType = ChapterStorageType.EPUB,
                ),
            ),
        )
        val saved = library.upsertLocalMedia(payload)
        assertEquals(MediaType.NOVEL, saved.mediaType)
        val ch = library.getChapters(saved.id).single()
        library.saveReadingProgress(saved.id, ch.id, pageIndex = 12, totalPages = 30)

        library.upsertLocalMedia(payload.copy(title = "Demo Novel v2"))
        val reloaded = library.getChapters(saved.id).single()
        assertEquals(12, reloaded.lastPageRead)
    }
}
