package com.miori.shared.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.theme.AppRootTheme
import com.miori.shared.shell.AppShellAction
import com.miori.shared.shell.ShellEntry
import com.miori.shared.shell.ShellRoute
import com.miori.shared.shell.navigate
import java.io.File
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.nav.core.navBackStackOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class AboutPageTest {
    @Test
    fun bundledDesktopVersionAndLicensesAreNonEmptyAndDoNotListTestOrBuildTools() = runBlocking {
        val version = readBundledAppVersion()
        assertTrue(version.matches(Regex("""\d+\.\d+\.\d+.*""")))
        val libs = readBundledLibraries()
        assertTrue(libs.libraries.size > 30)
        assertTrue(libs.libraries.any { it.uniqueId.startsWith("com.mikepenz:aboutlibraries-core") })
        assertTrue(libs.libraries.any { it.uniqueId.startsWith("top.yukonga.miuix.kmp:miuix-ui") })
        assertFalse(libs.libraries.any { it.uniqueId.contains("junit") || it.uniqueId.contains("gradle-plugin") })
        assertTrue(libs.libraries.all { it.licenses.isNotEmpty() })
        assertTrue(libs.libraries.flatMap { it.licenses }.all { !it.licenseContent.isNullOrBlank() })
    }

    @Test
    fun desktopSettingsOpensAboutAndRoutesIntoBundledLicenses() {
        val version = runBlocking { readBundledAppVersion() }
        val bundled = runBlocking { readBundledLibraries() }
        val first = bundled.libraries.sortedWith(compareBy({ it.name.lowercase() }, { it.uniqueId })).first()
        val route = mutableStateOf<ShellRoute>(ShellRoute.Settings)
        val stack = navBackStackOf(ShellEntry(ShellRoute.MainTabs))
        stack.navigate(AppShellAction.OpenSettings)

        val scene = ImageComposeScene(width = 1280, height = 840, density = Density(1f)) {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                Scaffold {
                    if (route.value == ShellRoute.AboutLicenses) {
                        AboutLibrariesScreen(contentPadding = PaddingValues(), loadLibraries = { bundled })
                    } else {
                        SettingsScreen(
                            appSettings = AppSettings(),
                            globalPrefs = ReaderPreferences(),
                            contentPadding = PaddingValues(),
                            onBack = {},
                            onOpenLicenses = {
                                stack.navigate(AppShellAction.OpenAboutLicenses)
                                route.value = (stack.last() as ShellEntry).route
                            },
                        )
                    }
                }
            }
        }
        try {
            val rendering = Rendering(scene)
            rendering.untilText("关于", clickable = true)
            rendering.click("关于")
            rendering.untilText("v$version")
            rendering.assertWideAboutHasNoHeader()
            rendering.save("Miori-宽屏关于-浅色无顶栏标题")
            rendering.click("第三方开源许可")
            assertEquals(ShellRoute.AboutLicenses, route.value)
            rendering.untilText(first.name, clickable = true)
            rendering.save("about-licenses")
            rendering.click(first.name)
            rendering.untilText("关闭", clickable = true)
            rendering.save("about-license-detail")
            rendering.click("关闭")
            stack.navigate(AppShellAction.NavigateBack)
            assertEquals(ShellRoute.Settings, (stack.last() as ShellEntry).route)
        } finally {
            scene.close()
        }
    }

    @Test
    fun wideAboutShowsTheTitleOnlyAfterScrollingAndClearsTheVersionFromUiAndPixels() {
        val version = runBlocking { readBundledAppVersion() }
        listOf(960 to 540, 1280 to 840).forEach { (width, height) ->
            val scene = ImageComposeScene(width = width, height = height, density = Density(1f)) {
                AppRootTheme(themeMode = AppThemeMode.DARK) {
                    SettingsScreen(
                        appSettings = AppSettings(themeMode = AppThemeMode.DARK),
                        globalPrefs = ReaderPreferences(),
                        onBack = {},
                    )
                }
            }
            try {
                val rendering = Rendering(scene)
                rendering.untilText("关于", clickable = true)
                assertTrue(rendering.hasDetailHeader())
                rendering.click("关于")
                rendering.untilText("v$version")
                rendering.assertWideAboutHasNoHeader()
                rendering.untilText("项目地址", clickable = true)
                rendering.untilText("第三方开源许可", clickable = true)
                val versionBounds = rendering.boundsOf("v$version")
                if (width == 1280) {
                    assertTrue(rendering.paintedColorCount(versionBounds) > 2, "The expanded version is painted")
                    rendering.save("Miori-宽屏关于-上滑前")
                }

                rendering.swipeWideAbout(up = true, versionLabel = "v$version")
                rendering.untilText("关于应用")
                assertFalse(rendering.hasText("v$version"), "The collapsed version must leave the semantics tree")
                assertTrue(rendering.bottomOf("关于应用") < rendering.topOf("项目地址"), "The title can't cover the first action")
                if (width == 1280) {
                    assertEquals(1, rendering.paintedColorCount(versionBounds), "The old version pixels have been cleared")
                    rendering.save("Miori-宽屏关于-上滑后")
                }

                rendering.swipeWideAbout(up = false, versionLabel = "v$version")
                rendering.untilText("v$version")
                assertFalse(rendering.hasText("关于应用"), "Reversing the scroll hides the title again")

                rendering.click("外观")
                rendering.untilText("配色方案")
                rendering.renderFrames()
                assertTrue(rendering.hasDetailHeader(), "Appearance should get its own visible title back")
                assertFalse(rendering.hasPaneTitle("关于"), "A stale About pane must not remain announced")
                if (width == 1280) rendering.save("Miori-宽屏外观-保留标题对照")
                rendering.click("关于")
                rendering.untilText("v$version")
                rendering.assertWideAboutHasNoHeader()
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun compactAboutShowsOnlyTheBrandVersionAndTwoWorkingOptions() {
        val version = runBlocking { readBundledAppVersion() }
        var openedUrl: String? = null
        var openedLicenses = false
        var wentBack = false
        val uriHandler = object : UriHandler {
            override fun openUri(uri: String) {
                openedUrl = uri
            }
        }
        val scene = ImageComposeScene(width = 390, height = 844, density = Density(1f)) {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                    AboutPage(
                        blurStyle = TopBarBlurStyle.OFF,
                        onBack = { wentBack = true },
                        onOpenLicenses = { openedLicenses = true },
                    )
                }
            }
        }
        try {
            val rendering = Rendering(scene)
            rendering.untilText("v$version")
            assertFalse(rendering.hasText("关于应用"))
            assertTrue(rendering.hasText("Miori"))
            assertTrue(rendering.hasText("GitHub"))
            listOf("应用信息", "运行平台", "技术栈", "数据与隐私", "跨平台离线与多源阅读器")
                .forEach { assertFalse(rendering.hasText(it), "Unexpected About item: $it") }
            rendering.click("项目地址")
            assertEquals("https://github.com/Yuki-alice/Miori", openedUrl)
            rendering.click("第三方开源许可")
            assertTrue(openedLicenses)
            rendering.assertAboutComposition(version)
            rendering.save("miori-about-compact-light")
            val before = rendering.topOf("项目地址")
            rendering.scrollToActions()
            rendering.renderFrames()
            assertTrue(rendering.topOf("项目地址") < before, "The card should move up into the compact app bar")
            assertFalse(rendering.hasText("v$version"), "A collapsed version must no longer be present in the About UI")
            assertTrue(rendering.hasText("关于应用"))
            rendering.click("第三方开源许可")
            rendering.save("miori-about-compact-scroll")
            rendering.clickDescription("返回")
            assertTrue(wentBack)

        } finally {
            scene.close()
        }
    }

    @Test
    fun darkAboutKeepsTheSameFrostedGroupAndRealVersion() {
        val version = runBlocking { readBundledAppVersion() }
        val scene = ImageComposeScene(width = 390, height = 844, density = Density(1f)) {
            AppRootTheme(themeMode = AppThemeMode.DARK) {
                AboutPage(blurStyle = TopBarBlurStyle.PROGRESSIVE, onBack = {}, onOpenLicenses = {})
            }
        }
        try {
            val rendering = Rendering(scene)
            rendering.untilText("v$version")
            rendering.assertAboutComposition(version)
            rendering.save("miori-about-compact-dark")
        } finally {
            scene.close()
        }
    }

    @Test
    fun shorterLandscapeAboutKeepsBothActionsInTheFirstViewport() {
        val version = runBlocking { readBundledAppVersion() }
        val scene = ImageComposeScene(width = 850, height = 420, density = Density(1f)) {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                AboutPage(blurStyle = TopBarBlurStyle.OFF, onBack = {}, onOpenLicenses = {})
            }
        }
        try {
            val rendering = Rendering(scene)
            rendering.untilText("v$version")
            rendering.untilText("第三方开源许可", clickable = true)
            assertTrue(rendering.topOf("项目地址") > rendering.topOf("v$version"))
            assertTrue(rendering.bottomOf("第三方开源许可") <= 420f)
            rendering.save("miori-about-landscape-light")
        } finally {
            scene.close()
        }
    }

    private class Rendering(private val scene: ImageComposeScene) {
        private var time = 0L

        private fun nodes() = scene.semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }

        fun hasText(label: String, clickable: Boolean = false): Boolean = nodes().any { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true &&
                (!clickable || node.config.getOrNull(SemanticsActions.OnClick)?.action != null)
        }

        fun untilText(label: String, clickable: Boolean = false) {
            repeat(120) {
                time += 16_000_000L
                scene.render(time).close()
                if (hasText(label, clickable)) return
                Thread.sleep(10)
            }
            save("about-test-failure")
            val seen = nodes().mapNotNull { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.map { it.text }?.takeIf { it.isNotEmpty() }?.let {
                    it.joinToString(", ") + " [click=" + (node.config.getOrNull(SemanticsActions.OnClick)?.action != null) + "]"
                }
            }.take(20)
            assertTrue(hasText(label, clickable), "Expected $label in the About UI. Visible: $seen")
        }

        fun boundsOf(label: String) = assertNotNull(nodes().firstOrNull { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true
        }, label).boundsInRoot

        fun topOf(label: String): Float = boundsOf(label).top

        fun bottomOf(label: String): Float = boundsOf(label).bottom

        fun hasDetailHeader() = nodes().any {
            it.config.getOrNull(SemanticsProperties.TestTag) == "settings-detail-header"
        }

        fun hasPaneTitle(title: String) = nodes().any {
            it.config.getOrNull(SemanticsProperties.PaneTitle) == title
        }

        fun assertWideAboutHasNoHeader() {
            assertFalse(hasDetailHeader(), "About must not render the fixed detail app bar")
            assertFalse(hasText("关于应用"), "The About title starts hidden")
            assertTrue(nodes().any {
                it.config.getOrNull(SemanticsProperties.TestTag) == "settings-directory-header"
            }, "The left Settings header stays")
            val pane = assertNotNull(nodes().firstOrNull {
                it.config.getOrNull(SemanticsProperties.PaneTitle) == "关于"
            }, "Screen readers must still identify the About pane")
            val scroll = assertNotNull(nodes().firstOrNull {
                it.boundsInRoot.left >= pane.boundsInRoot.left &&
                    it.config.getOrNull(SemanticsActions.ScrollToIndex)?.action != null
            }, "The wide About scroll container stays in the right pane")
            assertEquals(pane.boundsInRoot.top, scroll.boundsInRoot.top, "No blank app-bar band on initial layout")
            assertEquals(1, nodes().count {
                it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == "关于" } == true
            }, "The only visible About label should be the left directory row")
        }

        fun assertAboutComposition(version: String) {
            val firstAction = topOf("项目地址")
            val nextAction = topOf("第三方开源许可")
            assertTrue(firstAction > topOf("v$version") + 110f, "Keep the hero and actions visually separate")
            assertTrue(nextAction - firstAction in 45f..76f, "The two actions should be adjacent rows of one card")
            assertTrue(firstAction > 425f, "On a regular screen, put the card in the lower portion of the page")
        }

        fun scrollToActions() {
            val target = assertNotNull(nodes().firstNotNullOfOrNull {
                it.config.getOrNull(SemanticsActions.ScrollToIndex)?.action
            }, "No scrollable About action card")
            assertTrue(target(1))
        }

        fun swipeWideAbout(up: Boolean, versionLabel: String) {
            val pane = assertNotNull(nodes().firstOrNull {
                it.config.getOrNull(SemanticsProperties.PaneTitle) == "关于"
            }).boundsInRoot
            val nearTop = pane.top + pane.height * 0.14f
            val nearBottom = pane.bottom - pane.height * 0.08f
            val from = if (up) nearBottom else nearTop
            val to = if (up) nearTop else nearBottom
            fun pointer(type: PointerEventType, y: Float) {
                time += 16_000_000L
                scene.sendPointerEvent(
                    type,
                    Offset(pane.center.x, y),
                    type = PointerType.Touch,
                    timeMillis = time / 1_000_000,
                )
                scene.render(time).close()
                if (hasText("关于应用")) {
                    assertFalse(hasText(versionLabel), "The version and collapsed title must never appear together")
                }
            }
            pointer(PointerEventType.Press, from)
            repeat(10) { pointer(PointerEventType.Move, from + (to - from) * (it + 1) / 10) }
            pointer(PointerEventType.Release, to)
            renderFrames()
        }

        fun paintedColorCount(rect: Rect): Int = scene.render(time).use { image ->
            Bitmap.makeFromImage(image).use { bitmap ->
                buildSet {
                    for (y in rect.top.toInt() until rect.bottom.toInt()) {
                        for (x in rect.left.toInt() until rect.right.toInt()) add(bitmap.getColor(x, y))
                    }
                }.size
            }
        }

        fun renderFrames() {
            repeat(24) {
                time += 16_000_000L
                scene.render(time).close()
            }
        }

        fun clickDescription(label: String) {
            val node = assertNotNull(nodes().firstOrNull {
                it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true &&
                    it.config.getOrNull(SemanticsActions.OnClick)?.action != null
            }, label)
            assertTrue(assertNotNull(node.config.getOrNull(SemanticsActions.OnClick)?.action).invoke())
        }

        fun click(label: String) {
            val node = assertNotNull(nodes().firstOrNull { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true &&
                    node.config.getOrNull(SemanticsActions.OnClick)?.action != null
            }, label)
            assertTrue(assertNotNull(node.config.getOrNull(SemanticsActions.OnClick)?.action).invoke())
        }

        fun save(name: String) {
            val directory = System.getenv("MIORI_ABOUT_PREVIEW_DIR") ?: return
            repeat(24) {
                time += 16_000_000L
                scene.render(time).close()
            }
            time += 16_000_000L
            scene.render(time).use { image ->
                assertNotNull(image.encodeToData(EncodedImageFormat.PNG)).use { png ->
                    File(directory, "$name.png").writeBytes(png.bytes)
                }
            }
        }
    }
}
