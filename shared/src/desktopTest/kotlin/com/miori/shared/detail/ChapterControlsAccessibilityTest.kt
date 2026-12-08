package com.miori.shared.detail

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.ui.theme.AppRootTheme
import com.miori.shared.detail.chapter.ChapterGroupHeader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ChapterControlsAccessibilityTest {
    @Test
    fun sortAndViewModeExposeFullTouchTargets() {
        val actions = mutableListOf<String>()
        val scene = ImageComposeScene(width = 360, height = 120, density = Density(1f)) {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                ChapterGroupHeader(
                    count = 3,
                    sortDescending = false,
                    viewMode = ChapterViewMode.LIST,
                    onToggleSort = { actions += "sort" },
                    onToggleViewMode = { actions += "view" },
                )
            }
        }
        try {
            repeat(4) { scene.render(it * 16_000_000L).close() }
            val controls = scene.semanticsOwners
                .flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }
                .filter { it.config.getOrNull(SemanticsActions.OnClick) != null }
            val sort = assertNotNull(controls.singleOrNull { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "正序" } == true
            })
            val viewMode = assertNotNull(controls.singleOrNull { node ->
                node.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("切换为宫格视图") == true
            })
            for (control in listOf(sort, viewMode)) {
                assertTrue(control.boundsInRoot.width >= 48f, "Control width is ${control.boundsInRoot.width}dp")
                assertTrue(control.boundsInRoot.height >= 48f, "Control height is ${control.boundsInRoot.height}dp")
                assertTrue(assertNotNull(control.config.getOrNull(SemanticsActions.OnClick)?.action)())
            }
            assertEquals(Role.Button, sort.config.getOrNull(SemanticsProperties.Role))
            assertEquals(listOf("sort", "view"), actions)
        } finally {
            scene.close()
        }
    }
}
