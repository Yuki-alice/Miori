package com.miori.feature.comic.reader

import com.miori.core.database.createInMemoryAppDatabase
import com.miori.core.database.repository.AppSettingsRepository
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.model.Chapter
import com.miori.core.model.ComicPage
import com.miori.core.model.ImageRequest
import com.miori.core.model.MediaDetail
import com.miori.core.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class ComicReaderLazyResolutionTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `resolves lazy pages in lookahead window and retries failures`() = runTest {
        val db = createInMemoryAppDatabase()
        val library = LibraryRepository(db, testDispatcher)
        val saved = library.upsertRemoteMediaDetail(
            sourceId = "org.test.remote",
            detail = MediaDetail(
                id = "m-1",
                mediaType = MediaType.COMIC,
                title = "Lazy Test Comic",
                chapters = listOf(Chapter(id = "c-1", title = "Chapter 1")),
            ),
        )
        val ch1 = library.getChapters(saved.id).first()

        var failPage2Once = true
        val loader = object : ChapterPageLoader {
            override suspend fun loadPages(media: LibraryMediaRecord, chapter: ChapterRecord): List<ReaderPageItem> =
                listOf(
                    ReaderPageItem.RemoteDirect(0, ImageRequest(url = "https://img.invalid/0.jpg")),
                    ReaderPageItem.RemoteLazy(1, ComicPage(index = 1, pageRef = "ref-1")),
                    ReaderPageItem.RemoteLazy(2, ComicPage(index = 2, pageRef = "ref-2")),
                )

            override suspend fun resolveLazyPage(
                media: LibraryMediaRecord,
                page: ComicPage,
                attempt: Int,
                lastError: String?,
            ): ImageRequest {
                if (page.index == 2 && failPage2Once) {
                    failPage2Once = false
                    error("Node timeout")
                }
                return ImageRequest(url = "https://img.invalid/resolved/${page.pageRef}?a=$attempt")
            }
        }

        val vm = ComicReaderViewModel(saved.id, ch1.id, library, loader)
        advanceUntilIdle()

        val initialState = vm.state.value
        assertEquals(3, initialState.pages.size)
        val p1 = initialState.pages[1] as ReaderPageItem.RemoteLazy
        assertEquals("https://img.invalid/resolved/ref-1?a=0", p1.resolved?.url)

        val p2Failed = initialState.pages[2] as ReaderPageItem.RemoteLazy
        assertNull(p2Failed.resolved)
        assertNotNull(p2Failed.error)

        // Retry failed lazy page increments attempt and succeeds
        vm.onAction(ComicReaderAction.RetryPage(2))
        advanceUntilIdle()

        val p2Retried = vm.state.value.pages[2] as ReaderPageItem.RemoteLazy
        assertEquals(1, p2Retried.attempt)
        assertNull(p2Retried.error)
        assertEquals("https://img.invalid/resolved/ref-2?a=1", p2Retried.resolved?.url)
    }

    @Test
    fun `incognito mode skips progress writes and reports wide spreads`() = runTest {
        val db = createInMemoryAppDatabase()
        val library = LibraryRepository(db, testDispatcher)
        val settingsRepo = AppSettingsRepository(db, testDispatcher)
        settingsRepo.update { it.copy(incognitoMode = true) }

        val saved = library.upsertRemoteMediaDetail(
            sourceId = "org.test.remote",
            detail = MediaDetail(
                id = "m-incognito",
                mediaType = MediaType.COMIC,
                title = "Incognito Comic",
                chapters = listOf(Chapter(id = "c-1", title = "Chapter 1")),
            ),
        )
        val ch1 = library.getChapters(saved.id).first()
        val loader = object : ChapterPageLoader {
            override suspend fun loadPages(media: LibraryMediaRecord, chapter: ChapterRecord) = listOf(
                ReaderPageItem.RemoteDirect(0, ImageRequest(url = "https://img.invalid/0.jpg")),
                ReaderPageItem.RemoteDirect(1, ImageRequest(url = "https://img.invalid/1.jpg")),
            )

            override suspend fun resolveLazyPage(
                media: LibraryMediaRecord,
                page: ComicPage,
                attempt: Int,
                lastError: String?,
            ) = ImageRequest(url = "https://img.invalid/0.jpg")
        }

        val vm = ComicReaderViewModel(saved.id, ch1.id, library, loader, appSettingsRepository = settingsRepo)
        advanceUntilIdle()

        vm.onAction(ComicReaderAction.PageChanged(1))
        vm.onAction(ComicReaderAction.ReportPageSize(1, width = 1600, height = 900))
        advanceUntilIdle()

        val updatedChapter = library.getChapter(ch1.id)!!
        assertEquals(0, updatedChapter.lastPageRead)
        assertEquals(setOf(1), vm.state.value.widePageIndices)
    }
}
