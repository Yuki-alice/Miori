package com.miori.shared.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.CoverGridDensity
import com.miori.core.database.repository.LibraryCardStyle
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.MediaStatus
import com.miori.core.model.MediaType
import com.miori.core.ui.layout.LocalWindowSizeTier
import com.miori.core.ui.layout.WindowSizeTier
import com.miori.core.ui.theme.AppRootTheme
import kotlinx.coroutines.flow.emptyFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class LibraryGridLayoutTest {
    @Test
    fun `default and compact grids render the expected number of covers per row`() {
        val items = (1..16).map(::media)
        val cases = listOf(Triple(390, 2, 2), Triple(720, 4, 5), Triple(1200, 7, 8))
        for ((width, standardColumns, compactColumns) in cases) {
            for ((density, expected) in listOf(
                CoverGridDensity.STANDARD to standardColumns,
                CoverGridDensity.COMPACT to compactColumns,
            )) {
                val scene = libraryScene(width) { LibraryUiState(items = items, gridDensity = density) }
                try {
                    scene.renderFrames()
                    val cards = scene.nodes().filter { node ->
                        node.config.getOrNull(SemanticsProperties.Text)
                            ?.any { it.text.startsWith("Fixture ") } == true
                    }
                    val firstRow = cards.minOf { it.boundsInRoot.top }
                    assertEquals(expected, cards.count { it.boundsInRoot.top == firstRow }, "$width dp $density")
                } finally {
                    scene.close()
                }
            }
        }
    }

    @Test
    fun `an empty scan shows cover placeholders and swaps them out when results arrive`() {
        val state = mutableStateOf(LibraryUiState(isScanning = true, cardStyle = LibraryCardStyle.COMPACT_LIST))
        val scene = libraryScene(390) { state.value }
        try {
            scene.renderFrames()
            assertTrue(scene.hasSkeleton())

            state.value = state.value.copy(isScanning = false, items = listOf(media(1)))
            scene.renderFrames(first = 32)
            assertFalse(scene.hasSkeleton())
            assertTrue(scene.nodes().any { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "Fixture 1" } == true
            })
        } finally {
            scene.close()
        }
    }

    private fun libraryScene(width: Int, state: () -> LibraryUiState) = ImageComposeScene(
        width = width,
        height = 900,
        density = Density(1f),
    ) {
        AppRootTheme(themeMode = AppThemeMode.LIGHT) {
            CompositionLocalProvider(LocalWindowSizeTier provides WindowSizeTier.fromWidth(width.dp)) {
                LibraryScreen(
                    state = state(),
                    effects = emptyFlow(),
                    contentPadding = PaddingValues(),
                    blurStyle = TopBarBlurStyle.OFF,
                    onAction = {},
                    onOpenComic = {},
                )
            }
        }
    }

    private fun ImageComposeScene.renderFrames(first: Int = 0) {
        repeat(28) { render((first + it) * 16_000_000L).close() }
    }

    private fun ImageComposeScene.nodes() =
        semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }

    private fun ImageComposeScene.hasSkeleton() =
        nodes().any { it.config.getOrNull(SemanticsProperties.TestTag) == "library-cover-skeleton" }

    private fun media(number: Int) = LibraryMediaRecord(
        id = "fixture-$number",
        sourceId = "source",
        externalId = number.toString(),
        mediaType = MediaType.COMIC,
        title = "Fixture $number",
        subtitle = null,
        coverUri = null,
        authors = emptyList(),
        tags = emptyList(),
        tagGroups = emptyMap(),
        description = null,
        status = MediaStatus.UNKNOWN,
        inLibrary = true,
        addedAt = 0,
        updatedAt = 0,
        lastReadAt = null,
        localPath = null,
        localRootId = null,
    )
}
