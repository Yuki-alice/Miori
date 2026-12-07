package com.miori.feature.browse

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.model.MediaItem
import com.miori.core.model.MediaType
import com.miori.core.ui.theme.AppRootTheme
import com.miori.feature.browse.explore.ExploreScreen
import com.miori.feature.browse.explore.ExploreUiState
import com.miori.feature.browse.source.SourceBrowseAction
import com.miori.feature.browse.source.SourceBrowseContent
import com.miori.feature.browse.source.SourceBrowseUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class DiscoveryScreenTest {
    @Test
    fun exploreSearchBarOpensGlobalSearchWithoutInstalledSources() {
        var searchesOpened = 0
        val scene = ImageComposeScene(width = 360, height = 800, density = Density(1f)) {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                ExploreScreen(
                    state = ExploreUiState(),
                    contentPadding = PaddingValues(0.dp),
                    onAction = {},
                    onOpenGlobalSearch = { searchesOpened++ },
                    onOpenPluginRepos = {},
                    onOpenSource = { _, _ -> },
                    onOpenRemoteDetail = { _, _ -> },
                )
            }
        }

        try {
            scene.renderFrames()
            val search = assertNotNull(scene.clickAction("搜索作品、作品号或链接"))
            assertTrue(search())
            assertEquals(1, searchesOpened)
        } finally {
            scene.close()
        }
    }

    @Test
    fun visibleSourceFooterRequestsTheNextPageOnlyOnce() = withSource(itemCount = 2) { _, requests ->
        assertEquals(1, requests())
    }

    @Test
    fun sourceFooterRequestsNextPageAfterScrollingIntoView() = withSource(itemCount = 12) { scene, requests ->
        assertEquals(0, requests())

        val scrollToIndex = assertNotNull(
            scene.semanticsNodes().firstNotNullOfOrNull { node ->
                node.config.getOrNull(SemanticsActions.ScrollToIndex)?.action
            },
        )
        assertTrue(scrollToIndex(12))
        scene.renderFrames(firstFrame = 5)

        assertEquals(1, requests())
    }

    @Test
    fun failedPaginationKeepsResultsAndWaitsForRetry() = withSource(
        itemCount = 2,
        nextPageError = "连接超时",
    ) { scene, requests ->
        assertTrue(scene.hasText("第 1 本"))
        assertEquals(0, requests())

        val retry = assertNotNull(scene.clickAction("重试"))
        assertTrue(retry())
        assertEquals(1, requests())
    }

    private fun withSource(
        itemCount: Int,
        nextPageError: String? = null,
        verify: (ImageComposeScene, requests: () -> Int) -> Unit,
    ) {
        var nextPageRequests = 0
        val state = SourceBrowseUiState(
            sourceId = "sample",
            items = List(itemCount) { index ->
                MediaItem(id = "item-$index", mediaType = MediaType.COMIC, title = "第 ${index + 1} 本")
            },
            hasNext = true,
            isLoading = false,
            nextPageError = nextPageError,
        )
        val scene = ImageComposeScene(width = 360, height = 800, density = Density(1f)) {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                SourceBrowseContent(
                    state = state,
                    onAction = { if (it == SourceBrowseAction.LoadNextPage) nextPageRequests++ },
                    onBack = {},
                    onOpenDetail = {},
                )
            }
        }

        try {
            scene.renderFrames()
            verify(scene) { nextPageRequests }
        } finally {
            scene.close()
        }
    }

    private fun ImageComposeScene.renderFrames(firstFrame: Int = 0, frameCount: Int = 5) {
        repeat(frameCount) { frame -> render((firstFrame + frame) * 16_000_000L).close() }
    }

    private fun ImageComposeScene.semanticsNodes() =
        semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }

    private fun ImageComposeScene.textNode(label: String) = semanticsNodes().firstOrNull { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true
    }

    private fun ImageComposeScene.hasText(label: String): Boolean = textNode(label) != null

    private fun ImageComposeScene.clickAction(label: String): (() -> Boolean)? =
        textNode(label)?.config?.getOrNull(SemanticsActions.OnClick)?.action
}
