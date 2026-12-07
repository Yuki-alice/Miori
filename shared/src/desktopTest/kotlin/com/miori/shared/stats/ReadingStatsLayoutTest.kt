package com.miori.shared.stats

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.LibraryOverviewStats
import com.miori.core.database.repository.ReadingPeriodStats
import com.miori.core.ui.theme.AppRootTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ReadingStatsLayoutTest {
    @Test
    fun narrowOverviewShowsFullMetricsInTwoRows() {
        val scene = ImageComposeScene(width = 360, height = 800, density = Density(1f, 1f)) {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                ReadingStatsScreen(
                    state = ReadingStatsUiState(
                        overview = LibraryOverviewStats(
                            totalReadingSecondsAllTime = 521_880L,
                            totalReadChapters = 326L,
                            totalChapters = 1280L,
                        ),
                        periodStats = ReadingPeriodStats(totalSeconds = 7_920L, activeDays = 5),
                    ),
                    contentPadding = PaddingValues(0.dp),
                    onAction = {},
                    onOpenDetail = {},
                )
            }
        }

        try {
            scene.render().close()
            scene.render().close()
            val nodes = scene.semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = false) }
            val metricTops = listOf("2h 12m", "5 天", "144h 58m", "326/1280").map { value ->
                val node = assertNotNull(nodes.firstOrNull { node ->
                    node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == value } == true
                }, "Missing metric $value")
                val getLayout = assertNotNull(node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action)
                val results = mutableListOf<TextLayoutResult>()
                assertTrue(getLayout(results))
                val layout = results.single()
                assertEquals(1, layout.lineCount, "Wrapped metric $value")
                assertEquals(value.length, layout.getLineEnd(0, visibleEnd = true), "Clipped metric $value")
                node.boundsInRoot.top
            }
            assertTrue(metricTops[0] < metricTops[2], "Long metrics should have a second row on a narrow screen")
        } finally {
            scene.close()
        }
    }
}
