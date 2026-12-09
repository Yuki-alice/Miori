package com.miori.shared.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AccentPalette
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.LibraryOverviewStats
import com.miori.core.database.repository.NovelPreferences
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.theme.AppRootTheme
import com.miori.shared.profile.ProfileScreen
import com.miori.shared.shell.AppShellAction
import com.miori.shared.shell.ShellEntry
import com.miori.shared.shell.ShellRoute
import com.miori.shared.shell.navigate
import java.io.File
import org.jetbrains.skia.EncodedImageFormat
import top.yukonga.miuix.kmp.nav.core.navBackStackOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ProfileAndSettingsLayoutTest {
    @Test
    fun `profile screen adapts from single column on compact to two columns on wide and toggles incognito`() {
        val incognitoUpdates = mutableListOf<Boolean>()
        val overview = LibraryOverviewStats(
            totalLibraryMedia = 14,
            totalReadChapters = 88,
            totalChapters = 160,
            totalReadingSecondsAllTime = 7200L,
        )

        withScene(width = 390, height = 960, content = {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                ProfileScreen(
                    platformName = "Desktop",
                    incognitoMode = false,
                    overview = overview,
                    todayReadingSeconds = 1800L,
                    historyCount = 5,
                    categoriesCount = 3,
                    pluginsCount = 4,
                    enabledPluginsCount = 3,
                    rootsCount = 1,
                    cacheSummary = DownloadCacheSummary(completedChapters = 6, totalSizeBytes = 12_000_000L),
                    contentPadding = PaddingValues(0.dp),
                    useCompactBar = false,
                    blurStyle = TopBarBlurStyle.OFF,
                    onToggleIncognito = { incognitoUpdates += it },
                    onOpenReadingStats = {},
                    onOpenHistory = {},
                    onOpenUpdates = {},
                    onOpenDownloads = {},
                    onOpenCategories = {},
                    onOpenPlugins = {},
                    onOpenStorage = {},
                    onOpenSettings = {},
                )
            }
        }) { scene ->
            val nodes = scene.allNodes()
            val texts = nodes.flatMap { it.texts() }
            assertTrue(texts.any { it == "今日阅读" })
            assertTrue(texts.any { it == "累计阅读" })
            assertTrue(texts.any { it == "书架藏书" })
            assertTrue(texts.any { it == "阅读总进度" })
            assertTrue(texts.any { it == "离线缓存" })
            assertTrue(texts.any { it == "离线下载" })
            assertTrue(texts.any { it == "观看历史" })
            assertTrue(texts.any { it == "插件管理" })
            assertTrue(texts.any { it == "存储管理" })
            assertFalse(texts.any { it.contains("已安装 4 个图源") })
            assertFalse(texts.any { it.contains("条最近记录") })
            assertFalse(texts.any { it.contains("个自定义分类") })
            assertFalse(texts.any { it.contains("正常记录本地阅读历史") })

            val scroll = assertNotNull(
                nodes.firstNotNullOfOrNull { it.config.getOrNull(SemanticsActions.ScrollToIndex)?.action },
            )
            assertTrue(scroll(4))
            scene.renderFrames(first = 5)

            val incognitoRow = scene.allNodes().firstOrNull { node ->
                node.texts().any { it == "无痕阅读" } &&
                    node.config.getOrNull(SemanticsActions.OnClick) != null
            }
            assertNotNull(incognitoRow, "Expected clickable incognito SwitchPreference row on compact profile")
            assertTrue(incognitoRow.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
            assertEquals(listOf(true), incognitoUpdates)
        }

        withScene(width = 1080, height = 760, content = {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                ProfileScreen(
                    platformName = "Desktop",
                    incognitoMode = false,
                    overview = overview,
                    todayReadingSeconds = 1800L,
                    historyCount = 5,
                    categoriesCount = 3,
                    pluginsCount = 4,
                    enabledPluginsCount = 3,
                    rootsCount = 1,
                    cacheSummary = DownloadCacheSummary(),
                    contentPadding = PaddingValues(0.dp),
                    useCompactBar = true,
                    blurStyle = TopBarBlurStyle.OFF,
                    onToggleIncognito = {},
                    onOpenReadingStats = {},
                    onOpenHistory = {},
                    onOpenUpdates = {},
                    onOpenDownloads = {},
                    onOpenCategories = {},
                    onOpenPlugins = {},
                    onOpenStorage = {},
                    onOpenSettings = {},
                )
            }
        }) { scene ->
            val nodes = scene.allNodes()
            val progressTitle = assertNotNull(nodes.firstOrNull { it.texts().any { t -> t == "阅读总进度" } })
            val historyItem = assertNotNull(nodes.firstOrNull { it.texts().any { t -> t == "观看历史" } })
            assertTrue(
                progressTitle.boundsInRoot.right < historyItem.boundsInRoot.left,
                "Expected progress card (${progressTitle.boundsInRoot}) left of right-pane menu (${historyItem.boundsInRoot})",
            )
        }
    }

    @Test
    fun `compact settings groups short labels under one settings header and opens categories`() {
        val openedCategories = mutableListOf<SettingsCategory>()
        var backPressed = false
        withScene(width = 420, height = 900, content = {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                SettingsScreen(
                    appSettings = AppSettings(topBarBlurStyle = TopBarBlurStyle.OFF),
                    globalPrefs = ReaderPreferences(),
                    onOpenCategory = { openedCategories += it },
                    onBack = { backPressed = true },
                )
            }
        }) { scene ->
            val nodes = scene.allNodes()
            val texts = nodes.flatMap { it.texts() }
            val labels = listOf("外观", "漫画阅读", "小说阅读", "下载与存储", "隐私与内容", "关于")
            assertEquals(labels, texts.filter { it in labels })
            assertTrue("设置" in texts)
            assertFalse("主题模式、强调色、模糊与导航样式" in texts)
            assertFalse("存储与缓存管理" in texts, "Storage now lives under downloads")
            scene.clickByText("外观")
            scene.clickByText("关于")
            assertEquals(listOf(SettingsCategory.APPEARANCE, SettingsCategory.ABOUT), openedCategories)
            val back = assertNotNull(nodes.firstOrNull {
                "返回" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() &&
                    it.config.getOrNull(SemanticsActions.OnClick) != null
            })
            assertTrue(back.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
            assertTrue(backPressed)
        }
    }

    @Test
    fun `appearance sub-page shows ThemeModeSelector and keeps nav label preference visible when disabled`() {
        val selectedModes = mutableListOf<AppThemeMode>()
        withScene(width = 420, height = 960, content = {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                SettingsSubPageScreen(
                    category = SettingsCategory.APPEARANCE,
                    appSettings = AppSettings(
                        themeMode = AppThemeMode.LIGHT,
                        bottomNavStyle = BottomNavStyle.FLOATING_MIUIX,
                    ),
                    globalPrefs = ReaderPreferences(),
                    contentPadding = PaddingValues(0.dp),
                    onSelectThemeMode = { selectedModes += it },
                )
            }
        }) { scene ->
            val nodes = scene.allNodes()
            val texts = nodes.flatMap { it.texts() }
            assertTrue(texts.any { it == "浅色模式" })
            assertTrue(texts.any { it == "深色模式" })
            assertTrue(texts.any { it == "跟随系统" })
            assertTrue(
                texts.any { it.contains("当前悬浮胶囊样式仅显示图标") },
                "Dependent nav label preference should stay visible with disabled summary",
            )

            val darkOption = assertNotNull(
                nodes.firstOrNull { node ->
                    node.texts().any { it == "深色模式" } &&
                        node.config.getOrNull(SemanticsActions.OnClick) != null
                },
            )
            assertTrue(darkOption.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
            assertEquals(listOf(AppThemeMode.DARK), selectedModes)
        }
    }

    @Test
    fun `downloads retain dependent controls and access to storage`() {
        withScene(width = 420, height = 840, content = {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                SettingsSubPageScreen(
                    category = SettingsCategory.UPDATES_CACHE,
                    appSettings = AppSettings(autoDownloadOnUpdate = false),
                    globalPrefs = ReaderPreferences(),
                    downloadCacheSummary = DownloadCacheSummary(completedChapters = 4, totalSizeBytes = 24_000_000L),
                    contentPadding = PaddingValues(0.dp),
                    onOpenStorage = {},
                )
            }
        }) { scene ->
            val texts = scene.allNodes().flatMap { it.texts() }
            assertTrue(
                texts.any { it.contains("开启自动缓存后生效") },
                "Dependent Wi-Fi auto-cache row should stay visible with prerequisite summary",
            )
            assertTrue("管理存储" in texts)
            scene.clickByText("管理存储")
        }

    }

    @Test
    fun `wide settings uses independent pane titles and keeps the active category in place`() {
        listOf(960, 1280).forEach { width ->
            val openedCategories = mutableListOf<SettingsCategory>()
            val incognitoUpdates = mutableListOf<Boolean>()
            withScene(width = width, height = 840, content = {
                AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                    SettingsScreen(
                        appSettings = AppSettings(themeMode = AppThemeMode.LIGHT, topBarBlurStyle = TopBarBlurStyle.OFF),
                        globalPrefs = ReaderPreferences(),
                        onOpenCategory = { openedCategories += it },
                        onToggleIncognito = { incognitoUpdates += it },
                        onOpenStorage = {},
                        onBack = {},
                    )
                }
            }) { scene ->
                scene.assertPaneHeaders("外观")
                if (width == 1280) scene.savePreview("settings-appearance", first = 30)
                val left = scene.clickableByText("外观")
                assertEquals(true, left.config.getOrNull(SemanticsProperties.Selected))
                scene.assertTabletDirectoryStructure(width)
                val rightFollowSystem = assertNotNull(scene.allNodes().firstOrNull { "跟随系统" in it.texts() })
                assertTrue(left.boundsInRoot.right < rightFollowSystem.boundsInRoot.left)
                scene.clickByText("隐私与内容")
                scene.renderFrames(first = 50)
                scene.assertPaneHeaders("隐私与内容")

                assertTrue(openedCategories.isEmpty(), "Two-pane category changes must not push another route")
                val selected = scene.clickableByText("隐私与内容")
                assertEquals(true, selected.config.getOrNull(SemanticsProperties.Selected))
                val switchedTexts = scene.allNodes().flatMap { it.texts() }
                assertEquals(2, switchedTexts.count { it == "隐私与内容" }, "Only directory label and pane title, no body heading")
                assertTrue(switchedTexts.any { it.contains("显示成人内容") })
                scene.clickByText("无痕阅读")
                assertEquals(listOf(true), incognitoUpdates)
                if (width == 1280) scene.savePreview("settings-privacy", first = 90)
            }
        }
    }

    @Test
    fun `tablet appearance and reader controls keep using the real preference values in both themes`() {
        listOf(1280, 960).forEach { width ->
            var settings by mutableStateOf(AppSettings(themeMode = AppThemeMode.LIGHT, topBarBlurStyle = TopBarBlurStyle.OFF))
            var comic by mutableStateOf(ReaderPreferences())
            var novel by mutableStateOf(NovelPreferences())
            val themeUpdates = mutableListOf<AppThemeMode>()
            withScene(width = width, height = if (width == 1280) 842 else 710, content = {
                AppRootTheme(themeMode = settings.themeMode, accentPalette = settings.accentPalette) {
                    SettingsScreen(
                        appSettings = settings,
                        globalPrefs = comic,
                        globalNovelPrefs = novel,
                        onSelectThemeMode = { themeUpdates += it; settings = settings.copy(themeMode = it) },
                        onSelectAccentPalette = { settings = settings.copy(accentPalette = it) },
                        onUpdateGlobalPrefs = { comic = it },
                        onUpdateGlobalNovelPrefs = { novel = it },
                        onToggleIncognito = { settings = settings.copy(incognitoMode = it) },
                        onBack = {},
                    )
                }
            }) { scene ->
                scene.assertTabletDirectoryStructure(width)
                assertTrue(scene.allNodes().any { "配色方案" in it.texts() })
                assertEquals(true, scene.clickableByText("浅色模式").config.getOrNull(SemanticsProperties.Selected))
                if (width == 1280) {
                    scene.savePreview("Miori-设置-1280-浅色", first = 30)
                    scene.clickByText("暮山紫")
                    assertEquals(AccentPalette.VIOLET, settings.accentPalette)
                    scene.renderFrames(first = 40)
                    scene.clickByText("晴空蓝")
                    assertEquals(AccentPalette.SKY, settings.accentPalette)
                }

                scene.clickByText("深色模式")
                scene.renderFrames(first = 50)
                assertEquals(AppThemeMode.DARK, settings.themeMode)
                assertEquals(true, scene.clickableByText("深色模式").config.getOrNull(SemanticsProperties.Selected))
                if (width == 960) scene.savePreview("Miori-设置-960-深色", first = 85)
                scene.clickByText("AMOLED 纯黑深色")
                assertEquals(AppThemeMode.AMOLED_DARK, settings.themeMode)
                scene.clickByText("跟随系统")
                assertEquals(listOf(AppThemeMode.DARK, AppThemeMode.AMOLED_DARK, AppThemeMode.SYSTEM), themeUpdates)
                scene.renderFrames(first = 92)
                scene.clickByText("深色模式")

                scene.clickByText("漫画阅读")
                scene.renderFrames(first = 105)
                assertTrue(scene.allNodes().any { "默认阅读模式" in it.texts() })
                val doublePageBefore = comic.doublePageMode
                scene.clickByText("双页拼排")
                assertEquals(!doublePageBefore, comic.doublePageMode)

                scene.clickByText("小说阅读")
                scene.renderFrames(first = 130)
                assertTrue(scene.allNodes().any { "默认正文字号" in it.texts() })
                val indentBefore = novel.firstLineIndent
                scene.clickByText("段首缩进两字符")
                assertEquals(!indentBefore, novel.firstLineIndent)

                scene.clickByText("隐私与内容")
                scene.renderFrames(first = 160)
                scene.clickByText("无痕阅读")
                assertTrue(settings.incognitoMode)
                if (width == 960) scene.savePreview("Miori-设置-960-隐私", first = 182)
            }
        }
    }

    @Test
    fun `compact entry back stack returns from storage and from the real About license entry`() {
        val stack = navBackStackOf(ShellEntry(ShellRoute.MainTabs))
        stack.navigate(AppShellAction.OpenSettings)
        var route: ShellRoute by mutableStateOf(ShellRoute.Settings)
        val onAction: (AppShellAction.Navigation) -> Unit = { action ->
            stack.navigate(action)
            route = (stack.last() as ShellEntry).route
        }
        withScene(width = 420, height = 860, content = {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                when (val active = route) {
                    ShellRoute.Settings -> SettingsScreen(
                        appSettings = AppSettings(topBarBlurStyle = TopBarBlurStyle.OFF),
                        globalPrefs = ReaderPreferences(),
                        onOpenCategory = { onAction(AppShellAction.OpenSettingsCategory(it)) },
                        onBack = { onAction(AppShellAction.NavigateBack) },
                    )
                    is ShellRoute.SettingsDetail -> if (active.category == SettingsCategory.ABOUT) {
                        AboutPage(
                            blurStyle = TopBarBlurStyle.OFF,
                            onBack = { onAction(AppShellAction.NavigateBack) },
                            onOpenLicenses = { onAction(AppShellAction.OpenAboutLicenses) },
                        )
                    } else {
                        SettingsSubPageScreen(
                            category = active.category,
                            appSettings = AppSettings(),
                            globalPrefs = ReaderPreferences(),
                            contentPadding = PaddingValues(),
                            onOpenStorage = { onAction(AppShellAction.OpenStorage) },
                        )
                    }
                    else -> Unit
                }
            }
        }) { scene ->
            scene.clickByText("下载与存储")
            scene.renderFrames(first = 20)
            assertEquals(ShellRoute.SettingsDetail(SettingsCategory.UPDATES_CACHE), route)
            scene.clickByText("管理存储")
            assertEquals(ShellRoute.Storage, route)
            onAction(AppShellAction.NavigateBack)
            assertEquals(ShellRoute.SettingsDetail(SettingsCategory.UPDATES_CACHE), route)
            onAction(AppShellAction.NavigateBack)
            scene.renderFrames(first = 40)
            scene.clickByText("关于")
            scene.renderFrames(first = 60)
            scene.clickByText("第三方开源许可")
            assertEquals(ShellRoute.AboutLicenses, route)
            onAction(AppShellAction.NavigateBack)
            scene.renderFrames(first = 80)
            val back = assertNotNull(scene.allNodes().firstOrNull {
                "返回" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() &&
                    it.config.getOrNull(SemanticsActions.OnClick) != null
            })
            assertTrue(back.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
            assertEquals(ShellRoute.Settings, route)
        }
    }

    private fun ImageComposeScene.assertTabletDirectoryStructure(width: Int) {
        val nodes = allNodes()
        val directory = assertNotNull(nodes.firstOrNull { it.config.getOrNull(SemanticsProperties.TestTag) == "settings-directory-header" })
        assertTrue(kotlin.math.abs(directory.boundsInRoot.width / width - 1f / 3f) < 0.02f)
        val groups = listOf(
            "APPEARANCE" to listOf("外观", "漫画阅读", "小说阅读"),
            "UPDATES_CACHE" to listOf("下载与存储", "隐私与内容"),
            "ABOUT" to listOf("关于"),
        )
        groups.forEach { (key, labels) ->
            val group = assertNotNull(nodes.firstOrNull { it.config.getOrNull(SemanticsProperties.TestTag) == "settings-directory-group-$key" })
            labels.map { clickableByText(it) }.forEach { row ->
                assertEquals(group.boundsInRoot.left, row.boundsInRoot.left)
                assertEquals(group.boundsInRoot.right, row.boundsInRoot.right)
                assertTrue(row.boundsInRoot.top >= group.boundsInRoot.top)
            }
            labels.map { clickableByText(it) }.zipWithNext().forEach { (previous, next) ->
                assertEquals(previous.boundsInRoot.bottom, next.boundsInRoot.top, "Rows in one card meet with no gap")
            }
        }
    }

    private fun ImageComposeScene.assertPaneHeaders(detailTitle: String) {
        val nodes = allNodes()
        val leftHeader = assertNotNull(nodes.firstOrNull {
            it.config.getOrNull(SemanticsProperties.TestTag) == "settings-directory-header"
        })
        val rightHeader = assertNotNull(nodes.firstOrNull {
            it.config.getOrNull(SemanticsProperties.TestTag) == "settings-detail-header"
        })
        assertNotNull(leftHeader.config.getOrNull(SemanticsProperties.Heading))
        assertNotNull(rightHeader.config.getOrNull(SemanticsProperties.Heading))
        assertTrue(leftHeader.boundsInRoot.right <= rightHeader.boundsInRoot.left)
        assertEquals(leftHeader.boundsInRoot.top, rightHeader.boundsInRoot.top)
        assertEquals(leftHeader.boundsInRoot.bottom, rightHeader.boundsInRoot.bottom)
        assertTrue(nodes.any { "设置" in it.texts() && it.boundsInRoot.bottom <= leftHeader.boundsInRoot.bottom })
        assertTrue(nodes.any {
            detailTitle in it.texts() &&
                it.boundsInRoot.left >= rightHeader.boundsInRoot.left &&
                it.boundsInRoot.bottom <= rightHeader.boundsInRoot.bottom
        })
    }

    private fun ImageComposeScene.clickableByText(text: String): SemanticsNode =
        assertNotNull(allNodes().firstOrNull {
            text in it.texts() && it.config.getOrNull(SemanticsActions.OnClick) != null
        }, "Expected clickable settings entry $text")

    private fun ImageComposeScene.clickByText(text: String) {
        assertTrue(clickableByText(text).config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
    }

    private fun ImageComposeScene.savePreview(name: String, first: Int) {
        val output = System.getenv("MIORI_SETTINGS_PREVIEW_DIR") ?: return
        render(first * 16_000_000L).use { image ->
            assertNotNull(image.encodeToData(EncodedImageFormat.PNG)).use { png ->
                File(output, "$name.png").writeBytes(png.bytes)
            }
        }
    }

    private fun withScene(
        width: Int,
        height: Int,
        content: @Composable () -> Unit,
        block: (ImageComposeScene) -> Unit,
    ) {
        val scene = ImageComposeScene(width = width, height = height, density = Density(1f)) {
            content()
        }
        try {
            scene.renderFrames()
            block(scene)
        } finally {
            scene.close()
        }
    }

    private fun ImageComposeScene.renderFrames(first: Int = 0) {
        repeat(5) { render((first + it) * 16_000_000L).close() }
    }

    private fun ImageComposeScene.allNodes(): List<SemanticsNode> =
        semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }

    private fun SemanticsNode.texts(): List<String> =
        config.getOrNull(SemanticsProperties.Text)?.map { it.text }.orEmpty()
}
