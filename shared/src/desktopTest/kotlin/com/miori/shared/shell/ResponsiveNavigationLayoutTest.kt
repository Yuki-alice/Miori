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
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.File
import javax.imageio.ImageIO
import org.jetbrains.skia.EncodedImageFormat
import top.yukonga.miuix.kmp.nav.core.navBackStackOf
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
                collapsedTexts.any { it == "设置" },
                "Expected 设置 label in collapsed rail semantics tree, got $collapsedTexts",
            )
            val matchingNodesDump = collapsedNodes
                .filter { node -> node.texts().any { it == "设置" || it == "书架" } }
                .joinToString("\n") { node ->
                    "texts=${node.texts()}, descs=${node.descriptions()}, bounds=${node.boundsInRoot}, keys=${node.config.map { it.key.name }}"
                }
            val settingsNode = assertNotNull(
                collapsedNodes.firstOrNull { node ->
                    node.texts().any { it == "设置" } &&
                        node.config.getOrNull(SemanticsActions.OnClick) != null
                },
                "Expected clickable/selectable 设置 item in collapsed rail; matching nodes:\n$matchingNodesDump",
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
            assertTrue(expandedTexts.any { it == "设置" }, "Expected 设置 in expanded rail")
        }
    }

    @Test
    fun `liquid glass wide layout renders GlassNavigationRail with a Settings shortcut`() {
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
            assertFalse(texts.any { it == "阅读历史" }, "Wide glass rail must not expose 阅读历史")
            assertTrue(texts.any { it == "设置" }, "Expected secondary shortcut 设置 in GlassNavigationRail")

            val settingsItem = assertNotNull(
                nodes.firstOrNull { node ->
                    node.texts().any { it == "设置" } &&
                        node.config.getOrNull(SemanticsActions.OnClick) != null
                },
                "Expected clickable 设置 shortcut in GlassNavigationRail",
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
                    node.descriptions().any { it == "设置" } &&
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
    fun `all wide rails keep three primary destinations and only Settings as a shortcut`() {
        val primaryLabels = listOf("书架", "探索", "我的")
        val secondaryLabels = listOf("阅读历史", "追更动态", "离线下载", "插件管理", "设置")
        val navigationLabels = primaryLabels + secondaryLabels
        for (style in BottomNavStyle.entries) {
            val actions = mutableListOf<AppShellAction>()
            val backStack = navBackStackOf(ShellEntry(ShellRoute.MainTabs))
            val scene = createShellScene(
                width = 1280,
                height = 800,
                useRail = true,
                style = style,
                onShellAction = {
                    actions += it
                    if (it is AppShellAction.Navigation) backStack.navigate(it)
                },
            )
            try {
                scene.renderFrames()
                val railItems = scene.allNodes().mapNotNull { node ->
                    val label = navigationLabels.firstOrNull { it in node.texts() || it in node.descriptions() }
                    if (label != null &&
                        node.boundsInRoot.left < 96f &&
                        node.config.getOrNull(SemanticsActions.OnClick) != null
                    ) {
                        label to node
                    } else {
                        null
                    }
                }.sortedBy { it.second.boundsInRoot.top }
                assertEquals(primaryLabels + "设置", railItems.map { it.first }, style.name)

                fun click(label: String) {
                    val node = railItems.single { it.first == label }.second
                    assertTrue(node.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true, "$label for $style")
                }
                click("设置")
                assertEquals(listOf<AppShellAction>(AppShellAction.OpenSettings), actions, style.name)
                assertEquals(ShellRoute.Settings, (backStack.last() as ShellEntry).route)
                backStack.navigate(AppShellAction.NavigateBack)
                assertEquals(ShellRoute.MainTabs, (backStack.last() as ShellEntry).route)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun `compact Profile keeps only the top Settings button and its real route`() {
        for (style in BottomNavStyle.entries) {
            val actions = mutableListOf<AppShellAction>()
            val backStack = navBackStackOf(ShellEntry(ShellRoute.MainTabs))
            val scene = createShellScene(
                width = 390,
                height = 844,
                useRail = false,
                style = style,
                selectedDestination = AppDestination.PROFILE,
                onShellAction = {
                    actions += it
                    if (it is AppShellAction.Navigation) backStack.navigate(it)
                },
            )
            try {
                scene.renderFrames()
                val nodes = scene.allNodes()
                assertFalse(nodes.any { "快捷入口" in it.descriptions() }, style.name)
                val headerActions = nodes.filter { node ->
                    node.boundsInRoot.top < 55f &&
                        node.boundsInRoot.right > 300f &&
                        node.config.getOrNull(SemanticsActions.OnClick)?.action != null
                }
                val settings = headerActions.single()
                assertTrue("应用设置" in settings.descriptions(), style.name)
                for (label in listOf("追更动态", "离线下载", "观看历史")) {
                    assertTrue(nodes.any { label in it.texts() }, "Profile content action $label for $style")
                }
                assertTrue(settings.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
                assertEquals(listOf<AppShellAction>(AppShellAction.OpenSettings), actions, style.name)
                assertEquals(ShellRoute.Settings, (backStack.last() as ShellEntry).route)
                if (style == BottomNavStyle.DOCKED) {
                    System.getenv("MIORI_PROFILE_PREVIEW_DIR")?.let { directory ->
                        scene.render(240_000_000L).use { image ->
                            assertNotNull(image.encodeToData(EncodedImageFormat.PNG)).use { png ->
                                File(directory, "Miori-我的页-顶栏仅设置.png").writeBytes(png.bytes)
                            }
                        }
                    }
                }
            } finally {
                scene.close()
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

    @Test
    fun `wide rail visual fixtures cover expanded and collapsed glass and docked modes`() {
        val previewDir = System.getenv("MIORI_WIDE_RAIL_PREVIEW_DIR") ?: return
        for (style in listOf(BottomNavStyle.FLOATING_LIQUID_GLASS, BottomNavStyle.DOCKED)) {
            for (width in listOf(1080, 1280)) {
                val scene = createShellScene(width, 800, true, style)
                try {
                    scene.renderFrames()
                    scene.render(96_000_000L).use { image ->
                        image.encodeToData(EncodedImageFormat.PNG)?.use { png ->
                            File(previewDir, "${style.name.lowercase()}-$width.png").writeBytes(png.bytes)
                        }
                    }
                } finally {
                    scene.close()
                }
            }
        }
    }

    @Test
    fun `fixed rail anchors Settings at the bottom and spaces primary destinations uniformly`() {
        for (width in listOf(1080, 1280)) {
            withShellScene(width, 800, true, BottomNavStyle.DOCKED) { nodes ->
                assertTrue(requireRailAction(nodes, "设置").boundsInRoot.bottom in 736f..800f, "fixed rail at $width")
                assertUniformPrimarySpacing(nodes)
            }
        }
    }

    @Test
    fun `glass footer hides with the left page title when switching to the centred capsule`() {
        val scene = createShellScene(1280, 800, true, BottomNavStyle.FLOATING_LIQUID_GLASS)
        try {
            var frame = 0L
            fun render(frames: Int) = repeat(frames) { scene.render(frame++ * 16_000_000L).close() }

            render(10)
            val expanded = scene.allNodes()
            assertTrue(requireRailAction(expanded, "设置").boundsInRoot.bottom in 736f..800f)
            assertUniformPrimarySpacing(expanded)
            assertTrue(
                expanded.any { node ->
                    "书架" in node.texts() && node.boundsInRoot.left > 260f &&
                        node.boundsInRoot.bottom in 16f..52f &&
                        node.config.getOrNull(SemanticsActions.OnClick) == null
                },
                "Expanded glass should retain the page title distinct from the rail",
            )

            val collapse = requireRailAction(expanded, "收起导航栏")
            assertTrue(collapse.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
            render(60)
            val collapsed = scene.allNodes()
            assertFalse(collapsed.any { "设置" in it.texts() || "设置" in it.descriptions() })
            requireRailAction(collapsed, "展开导航栏")
            for (label in listOf("书架", "探索", "我的")) {
                assertTrue(
                    collapsed.any { node ->
                        (label in node.texts() || label in node.descriptions()) &&
                            node.boundsInRoot.left > 320f && node.boundsInRoot.bottom in 16f..52f
                    },
                    "$label should remain accessible in the centred capsule",
                )
            }
            val collapsedFrame = scene.captureFrame(frame * 16_000_000L)
            assertTrue(collapsedFrame.inkCount(left = 16, top = 12, right = 49, bottom = 36) > 0, "The leading control stays visible")
            assertEquals(
                0,
                collapsedFrame.inkCount(left = 60, top = 12, right = 150, bottom = 36),
                "Collapsed glass should not visibly draw the redundant left-hand page title",
            )
        } finally {
            scene.close()
        }
    }

    private fun requireRailAction(nodes: List<SemanticsNode>, label: String): SemanticsNode =
        assertNotNull(nodes.firstOrNull { node ->
            (label in node.texts() || label in node.descriptions()) &&
                node.config.getOrNull(SemanticsActions.OnClick) != null
        }, label)

    private fun assertUniformPrimarySpacing(nodes: List<SemanticsNode>) {
        val centres = listOf("书架", "探索", "我的").map { requireRailAction(nodes, it).boundsInRoot.center.y }
        val firstGap = centres[1] - centres[0]
        val secondGap = centres[2] - centres[1]
        assertTrue(firstGap >= 40f && abs(firstGap - secondGap) <= 1.5f, "Expected even, separate rows; got $centres")
    }

    private fun ImageComposeScene.captureFrame(nanos: Long): BufferedImage =
        render(nanos).use { image ->
            assertNotNull(image.encodeToData(EncodedImageFormat.PNG)).use { png ->
                ImageIO.read(ByteArrayInputStream(png.bytes))
            }
        }

    private fun BufferedImage.inkCount(left: Int, top: Int, right: Int, bottom: Int): Int =
        (top until bottom).sumOf { y ->
            (left until right).count { x ->
                val pixel = getRGB(x, y)
                (pixel ushr 16 and 255) < 125 && (pixel ushr 8 and 255) < 125 && (pixel and 255) < 125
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
