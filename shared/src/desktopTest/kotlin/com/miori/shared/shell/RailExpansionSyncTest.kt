package com.miori.shared.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.layout.WindowBreakpoints
import com.miori.core.ui.theme.AppRootTheme
import com.miori.feature.browse.explore.ExploreUiState
import com.miori.shared.MainTabsShell
import com.miori.shared.library.LibraryUiState
import kotlinx.coroutines.flow.emptyFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RailExpansionSyncTest {
    @Test
    fun windowResizesKeepManualPreferenceIndependentOfExpansion() {
        var autoExpand = false
        var railExpanded = false
        var prefersExpanded = true
        val preferenceWrites = mutableListOf<Boolean>()
        val sync = RailExpansionSync(autoExpand, railExpanded)

        fun processChange() {
            sync.update(
                autoExpand = autoExpand,
                railExpanded = railExpanded,
                userPrefersExpanded = prefersExpanded,
                onUserPrefersExpandedChange = {
                    prefersExpanded = it
                    preferenceWrites.add(it)
                },
                setRailExpanded = { railExpanded = it },
            )
        }

        fun resize(width: Int) {
            autoExpand = WindowBreakpoints.RailExpansion.isReached(width.dp, autoExpand)
            processChange()
            processChange() // The state observer sees the programmatic assignment, too.
        }

        listOf(1150, 1250, 1190, 1210, 1190, 1280, 1150, 1200, 1280).forEach(::resize)
        assertTrue(railExpanded)
        assertTrue(preferenceWrites.isEmpty())

        railExpanded = false
        processChange()
        listOf(1190, 1210, 1150, 1200, 1280).forEach(::resize)
        assertFalse(railExpanded)
        assertEquals(listOf(false), preferenceWrites)
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun collapsibleRailsHonorManualPreferenceAfterResizing() {
        for (style in listOf(BottomNavStyle.DOCKED, BottomNavStyle.FLOATING_LIQUID_GLASS)) {
            val width = mutableStateOf(1150.dp)
            val scene = ImageComposeScene(width = 1280, height = 800, density = Density(1f)) {
                AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                    Box(Modifier.width(width.value)) {
                        MainTabsShell(
                            useRail = true,
                            shellState = AppShellState(
                                appSettings = AppSettings(bottomNavStyle = style, topBarBlurStyle = TopBarBlurStyle.OFF),
                            ),
                            libraryState = LibraryUiState(),
                            libraryEffects = emptyFlow(),
                            exploreState = ExploreUiState(),
                            onShellAction = {},
                            onLibraryAction = {},
                            onExploreAction = {},
                        )
                    }
                }
            }
            try {
                var frame = 0L
                fun render() {
                    repeat(8) { scene.render(frame++ * 64_000_000L).close() }
                }
                fun toggle(expanded: Boolean): () -> Boolean {
                    val description = if (expanded) "收起导航栏" else "展开导航栏"
                    val action = scene.semanticsOwners
                        .flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }
                        .firstNotNullOfOrNull { node ->
                            if (description in node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()) {
                                node.config.getOrNull(SemanticsActions.OnClick)?.action
                            } else {
                                null
                            }
                        }
                    return assertNotNull(action, "Expected $description for $style at ${width.value}")
                }

                for ((resizeTo, expanded) in listOf(1150 to false, 1250 to false, 1280 to true, 1200 to true, 1150 to false, 1280 to true)) {
                    width.value = resizeTo.dp
                    render()
                    toggle(expanded)
                }
                assertTrue(toggle(expanded = true)())
                render()
                toggle(expanded = false)
                width.value = 1150.dp
                render()
                width.value = 1280.dp
                render()
                toggle(expanded = false)
            } finally {
                scene.close()
            }
        }
    }
}
