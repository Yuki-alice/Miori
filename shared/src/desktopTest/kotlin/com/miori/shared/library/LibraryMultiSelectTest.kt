package com.miori.shared.library

import androidx.lifecycle.ViewModelStore
import com.miori.core.database.AppDatabase
import com.miori.core.database.DatabaseDriverFactory
import com.miori.core.database.PlatformDatabaseContext
import com.miori.core.database.repository.AppSettingsRepository
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.model.Chapter
import com.miori.core.model.MediaDetail
import com.miori.core.model.MediaType
import com.miori.core.storage.PlatformFileContext
import com.miori.feature.comic.local.ComicFileAccessor
import com.miori.feature.comic.local.ScanLocalLibraryUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryMultiSelectTest {
    @Test
    fun `multi-select assigns batch category, marks read, and removes from library`() = runBlocking {
        val tempDir = Files.createTempDirectory("miori-library-multiselect-").toFile()
        val driver = DatabaseDriverFactory(PlatformDatabaseContext(tempDir.resolve("library.db"))).createDriver()
        val database = AppDatabase(driver)
        val library = LibraryRepository(database)
        val settings = AppSettingsRepository(database)
        val scanner = ScanLocalLibraryUseCase(library, ComicFileAccessor(PlatformFileContext()))
        val viewModels = ViewModelStore()
        Dispatchers.setMain(Dispatchers.Default)

        try {
            val media1 = library.upsertRemoteMediaDetail(
                sourceId = "demo.source",
                detail = MediaDetail(
                    id = "work-1",
                    mediaType = MediaType.COMIC,
                    title = "第一部作品",
                    chapters = listOf(
                        Chapter(id = "w1-c1", title = "第 1 话", number = 1.0),
                        Chapter(id = "w1-c2", title = "第 2 话", number = 2.0),
                    ),
                ),
            )
            val media2 = library.upsertRemoteMediaDetail(
                sourceId = "demo.source",
                detail = MediaDetail(
                    id = "work-2",
                    mediaType = MediaType.COMIC,
                    title = "第二部作品",
                    chapters = listOf(
                        Chapter(id = "w2-c1", title = "第 1 话", number = 1.0),
                    ),
                ),
            )
            library.setInLibrary(media1.id, true)
            library.setInLibrary(media2.id, true)

            val viewModel = LibraryViewModel(
                libraryRepository = library,
                scanLocalLibraryUseCase = scanner,
                appSettingsRepository = settings,
            )
            viewModels.put("library", viewModel)

            withTimeout(10_000) {
                viewModel.state.first { it.items.size == 2 }

                viewModel.onAction(LibraryAction.StartMultiSelect(media1.id))
                val started = viewModel.state.first { it.isMultiSelectActive }
                assertEquals(setOf(media1.id), started.selectedMediaIds)

                viewModel.onAction(LibraryAction.ToggleMediaSelection(media2.id))
                val bothSelected = viewModel.state.first { it.selectedMediaIds == setOf(media1.id, media2.id) }
                assertEquals(2, bothSelected.selectedMediaIds.size)

                viewModel.onAction(LibraryAction.SetBatchCategoryDialogVisible(true))
                viewModel.onAction(LibraryAction.CreateAndAssignBatchCategory("精选"))
                val assigned = viewModel.state.first { state ->
                    val cat = state.categories.firstOrNull { it.name == "精选" } ?: return@first false
                    !state.isMultiSelectActive &&
                        !state.showBatchCategoryDialog &&
                        state.mediaCategoryMap[media1.id].orEmpty().contains(cat.id) &&
                        state.mediaCategoryMap[media2.id].orEmpty().contains(cat.id)
                }
                val category = assigned.categories.first { it.name == "精选" }
                assertTrue(assigned.mediaCategoryMap[media1.id].orEmpty().contains(category.id))
                assertTrue(assigned.mediaCategoryMap[media2.id].orEmpty().contains(category.id))

                viewModel.onAction(LibraryAction.StartMultiSelect(media1.id))
                viewModel.onAction(LibraryAction.MarkSelectedRead(true))
                val afterMarkRead = viewModel.state.first { state ->
                    !state.isMultiSelectActive &&
                        state.items.firstOrNull { it.id == media1.id }?.unreadChapters == 0L
                }
                assertTrue(afterMarkRead.selectedMediaIds.isEmpty())
                val chapters1 = library.getChapters(media1.id)
                assertEquals(2, chapters1.size)
                assertTrue(chapters1.all { it.isRead })

                viewModel.onAction(LibraryAction.StartMultiSelect(media2.id))
                viewModel.onAction(LibraryAction.RemoveSelectedFromLibrary)
                val afterRemove = viewModel.state.first { !it.isMultiSelectActive && it.items.size == 1 }
                assertEquals(listOf(media1.id), afterRemove.items.map { it.id })
                assertFalse(library.getMedia(media2.id)?.inLibrary ?: true)
            }
        } finally {
            viewModels.clear()
            Dispatchers.resetMain()
            driver.close()
            tempDir.deleteRecursively()
        }
    }
}
