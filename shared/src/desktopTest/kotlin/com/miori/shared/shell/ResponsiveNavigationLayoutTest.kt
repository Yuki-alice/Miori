package com.miori.shared.shell

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.theme.AppRootTheme
import com.miori.feature.browse.explore.ExploreUiState
import com.miori.shared.MainTabsShell
import com.miori.shared.library.LibraryUiState
import kotlinx.coroutines.flow.emptyFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ResponsiveNavigationLayoutTest {
    @Test
    fun `docked wide rail auto-collapses below 1200dp and auto-expands at 1280dp`() {
        val collapsedActions = mutableListOf<AppShellAction>()
        withShellScene(
            width = 1080,
            height = 760,
            useRail = true,
            style = BottomNavStyle.DOCKED,
            onShellAction = { collapsedActions += it },
        ) { collapsedNodes ->
            val collapsedRail = assertNotNull(
                collapsedNodes.firstOrNull { node ->
                    node.config.getOrNull(SemanticsProperties.TestTag) == "docked-navigation-rail"
                },
                "Expected docked-navigation-rail below 1200dp",
            )
            val collapsedWidth = collapsedRail.boundsInRoot.width
            assertTrue(
                collapsedWidth in 60f..120f,
                "Expected collapsed rail width in 60f..120f, got ${collapsedRail.boundsInRoot}",
            )
            val collapsedTexts = collapsedNodes.flatMap { it.texts() }
            assertTrue(
                collapsedTexts.any { it == "应用设置" },
                "Expected 应用设置 label in collapsed rail semantics tree, got $collapsedTexts",
            )
            val matchingNodesDump = collapsedNodes
                .filter { node -> node.texts().any { it == "应用设置" || it == "书架" } }
                .joinToString("\n") { node ->
                    "texts=${node.texts()}, descs=${node.descriptions()}, bounds=${node.boundsInRoot}, keys=${node.config.map { it.key.name }}"
                }
            val settingsNode = assertNotNull(
                collapsedNodes.firstOrNull { node ->
                    node.texts().any { it == "应用设置" } &&
                        node.config.getOrNull(SemanticsActions.OnClick) != null
                },
                "Expected clickable/selectable 应用设置 item in collapsed rail; matching nodes:\n$matchingNodesDump",
            )
            assertTrue(settingsNode.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
            assertTrue(collapsedActions.contains(AppShellAction.OpenSettings))
        }

        withShellScene(
            width = 1280,
            height = 800,
            useRail = true,
            style = BottomNavStyle.DOCKED,
        ) { expandedNodes ->
            val expandedRail = assertNotNull(
                expandedNodes.firstOrNull { node ->
                    node.config.getOrNull(SemanticsProperties.TestTag) == "docked-navigation-rail"
                },
                "Expected docked-navigation-rail at 1280dp",
            )
            assertTrue(
                expandedRail.boundsInRoot.width >= 200f,
                "Expected auto-expanded rail width >= 200f at 1280dp, got ${expandedRail.boundsInRoot}",
            )
            val expandedTexts = expandedNodes.flatMap { it.texts() }
            assertTrue(expandedTexts.any { it == "书架" }, "Expected 书架 in expanded rail")
            assertTrue(expandedTexts.any { it == "探索" }, "Expected 探索 in expanded rail")
            assertTrue(expandedTexts.any { it == "我的" }, "Expected 我的 in expanded rail")
            assertTrue(expandedTexts.any { it == "应用设置" }, "Expected 应用设置 in expanded rail")
        }
    }

    @Test
    fun `liquid glass wide layout renders GlassNavigationRail with secondary shortcuts`() {
        val actions = mutableListOf<AppShellAction>()
        val scene = createShellScene(
            width = 1280,
            height = 800,
            useRail = true,
            style = BottomNavStyle.FLOATING_LIQUID_GLASS,
            onShellAction = { actions += it },
        )
        try {
            scene.renderFrames()
            val nodes = scene.allNodes()
            val texts = nodes.flatMap { it.texts() }
            assertTrue(texts.any { it == "书架" })
            assertTrue(texts.any { it == "探索" })
            assertTrue(texts.any { it == "我的" })
            assertTrue(texts.any { it == "阅读历史" }, "Expected secondary shortcut 阅读历史 in GlassNavigationRail")
            assertTrue(texts.any { it == "应用设置" }, "Expected secondary shortcut 应用设置 in GlassNavigationRail")

            val settingsItem = assertNotNull(
                nodes.firstOrNull { node ->
                    node.texts().any { it == "应用设置" } &&
                        node.config.getOrNull(SemanticsActions.OnClick) != null
                },
                "Expected clickable 应用设置 shortcut in GlassNavigationRail",
            )
            assertTrue(settingsItem.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
            assertTrue(actions.contains(AppShellAction.OpenSettings))
        } finally {
            scene.close()
        }
    }

    @Test
    fun `floating miuix wide layout renders vertical floating rail and opens settings`() {
        val actions = mutableListOf<AppShellAction>()
        val scene = createShellScene(
            width = 1080,
            height = 760,
            useRail = true,
            style = BottomNavStyle.FLOATING_MIUIX,
            onShellAction = { actions += it },
        )
        try {
            scene.renderFrames()
            val nodes = scene.allNodes()
            val settingsButton = assertNotNull(
                nodes.firstOrNull { node ->
                    node.descriptions().any { it == "应用设置" } &&
                        node.config.getOrNull(SemanticsActions.OnClick) != null
                },
                "Expected Settings action on FloatingVerticalNavigationRail",
            )
            assertTrue(settingsButton.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
            assertTrue(actions.contains(AppShellAction.OpenSettings))
        } finally {
            scene.close()
        }
    }

    @Test
    fun `compact layout renders all three bottom bar styles cleanly`() {
        BottomNavStyle.entries.forEach { style ->
            withShellScene(
                width = 390,
                height = 844,
                useRail = false,
                style = style,
            ) { nodes ->
                assertTrue(
                    nodes.isNotEmpty(),
                    "Expected compact shell nodes for $style",
                )
            }
        }
    }

    @Test
    fun `all six styles and window forms expose the same ordered shortcut actions`() {
        val expected: List<Pair<String, AppShellAction>> = listOf(
            "阅读历史" to AppShellAction.OpenHistory,
            "追更动态" to AppShellAction.OpenUpdates,
            "离线下载" to AppShellAction.OpenDownloads,
            "插件管理" to AppShellAction.OpenPluginRepos,
            "应用设置" to AppShellAction.OpenSettings,
        )
        for (style in BottomNavStyle.entries) {
            for (wide in listOf(false, true)) {
                val actions = mutableListOf<AppShellAction>()
                val scene = createShellScene(
                    width = if (wide) 1280 else 390,
                    height = if (wide) 800 else 844,
                    useRail = wide,
                    style = style,
                    selectedDestination = if (wide) AppDestination.LIBRARY else AppDestination.PROFILE,
                    onShellAction = { actions += it },
                )
                try {
                    var frame = 0
                    fun render() {
                        repeat(30) { scene.render(frame++ * 16_000_000L).close() }
                    }
                    render()
                    val mode = "$style, wide=$wide"
                    for ((expectedLabel, _) in expected) {
                        if (!wide) {
                            val menu = assertNotNull(scene.allNodes().firstOrNull {
                                "快捷入口" in it.descriptions() && it.config.getOrNull(SemanticsActions.OnClick) != null
                            }, "Expected profile shortcuts menu for $mode")
                            assertTrue(menu.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
                            render()
                        }
                        val items = expected.map { (label, _) ->
                            val node = assertNotNull(
                                scene.allNodes().firstOrNull {
                                    (label in it.texts() || label in it.descriptions()) &&
                                        it.config.getOrNull(SemanticsActions.OnClick) != null &&
                                        (wide || generateSequence(it.parent) { node -> node.parent }.any { ancestor ->
                                            ancestor.config.getOrNull(SemanticsProperties.TestTag) == "shell-shortcuts-menu"
                                        })
                                },
                                "Expected clickable shortcut $label for $mode",
                            )
                            label to node
                        }
                        assertEquals(expected.map { it.first }, items.sortedBy { it.second.boundsInRoot.top }.map { it.first }, mode)
                        val action = items.single { it.first == expectedLabel }.second.config.getOrNull(SemanticsActions.OnClick)
                        assertTrue(action?.action?.invoke() == true, "$expectedLabel for $mode")
                        render()
                    }
                    assertEquals(expected.map { it.second }, actions, mode)
                } finally {
                    scene.close()
                }
            }
        }
    }

    @Test
    fun `progressive blur enabled shells render cleanly without reentrant backdrop recording`() {
        listOf(
            Triple(1280, 800, BottomNavStyle.FLOATING_LIQUID_GLASS),
            Triple(1080, 760, BottomNavStyle.FLOATING_MIUIX),
            Triple(390, 844, BottomNavStyle.FLOATING_LIQUID_GLASS),
        ).forEach { (width, height, style) ->
            withShellScene(
                width = width,
                height = height,
                useRail = width >= 600,
                style = style,
                blurStyle = TopBarBlurStyle.PROGRESSIVE,
            ) { nodes ->
                assertTrue(
                    nodes.flatMap { it.texts() }.any { it == "书架" },
                    "Expected rendered content with blur enabled for ${width}x${height} $style",
                )
            }
        }
    }

    private fun withShellScene(
        width: Int,
        height: Int,
        useRail: Boolean,
        style: BottomNavStyle,
        blurStyle: TopBarBlurStyle = TopBarBlurStyle.OFF,
        onShellAction: (AppShellAction) -> Unit = {},
        block: (List<SemanticsNode>) -> Unit,
    ) {
        val scene = createShellScene(
            width = width,
            height = height,
            useRail = useRail,
            style = style,
            blurStyle = blurStyle,
            onShellAction = onShellAction,
        )
        try {
            scene.renderFrames()
            block(scene.allNodes())
        } finally {
            scene.close()
        }
    }

    private fun createShellScene(
        width: Int,
        height: Int,
        useRail: Boolean,
        style: BottomNavStyle,
        blurStyle: TopBarBlurStyle = TopBarBlurStyle.OFF,
        onShellAction: (AppShellAction) -> Unit = {},
        selectedDestination: AppDestination = AppDestination.LIBRARY,
    ): ImageComposeScene = ImageComposeScene(
        width = width,
        height = height,
        density = Density(1f),
    ) {
        AppRootTheme(themeMode = AppThemeMode.LIGHT) {
            MainTabsShell(
                useRail = useRail,
                shellState = AppShellState(
                    selectedDestination = selectedDestination,
                    appSettings = AppSettings(
                        bottomNavStyle = style,
                        topBarBlurStyle = blurStyle,
                    ),
                ),
                libraryState = LibraryUiState(),
                libraryEffects = emptyFlow(),
                exploreState = ExploreUiState(),
                onShellAction = onShellAction,
                onLibraryAction = {},
                onExploreAction = {},
            )
        }
    }

    private fun ImageComposeScene.renderFrames(first: Int = 0) {
        repeat(5) { render((first + it) * 16_000_000L).close() }
    }

    private fun ImageComposeScene.allNodes(): List<SemanticsNode> =
        semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }

    private fun SemanticsNode.texts(): List<String> =
        config.getOrNull(SemanticsProperties.Text)?.map { it.text }.orEmpty()

    private fun SemanticsNode.descriptions(): List<String> =
        config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
}
