package com.miori.shared.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.LibraryOverviewStats
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.theme.AppRootTheme
import com.miori.shared.FullScreenSubPage
import com.miori.shared.profile.ProfileScreen
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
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
    fun `settings hub renders sections and opens categories`() {
        val openedCategories = mutableListOf<SettingsCategory>()
        withScene(width = 420, height = 900, content = {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
                FullScreenSubPage(
                    title = "应用设置",
                    useCompactBar = false,
                    blurStyle = TopBarBlurStyle.OFF,
                    onBack = {},
                    scrollBehavior = scrollBehavior,
                ) { pagePadding, _ ->
                    SettingsScreen(
                        appSettings = AppSettings(bottomNavStyle = BottomNavStyle.FLOATING_MIUIX),
                        globalPrefs = ReaderPreferences(),
                        downloadCacheSummary = DownloadCacheSummary(completedChapters = 4, totalSizeBytes = 24_000_000L),
                        platformName = "Desktop",
                        contentPadding = pagePadding,
                        onOpenCategory = { openedCategories += it },
                        onOpenStorage = {},
                        scrollBehavior = scrollBehavior,
                    )
                }
            }
        }) { scene ->
            val nodes = scene.allNodes()
            val texts = nodes.flatMap { it.texts() }
            listOf("个性化", "阅读体验", "书架与数据", "其他").forEach { section ->
                assertTrue(texts.any { it == section }, "Expected settings section $section")
            }
            assertTrue(texts.any { it == "主题模式、强调色、模糊与导航样式" })
            assertTrue(texts.any { it == "阅读方向、背景色与点击翻页区域" })
            assertTrue(texts.any { it == "版本信息、架构与运行环境" })

            val appearanceRow = assertNotNull(
                nodes.firstOrNull { node ->
                    node.texts().any { it == "外观与导航" } &&
                        node.config.getOrNull(SemanticsActions.OnClick) != null
                },
            )
            assertTrue(appearanceRow.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)

            val aboutRow = assertNotNull(
                nodes.firstOrNull { node ->
                    node.texts().any { it == "关于 Miori" } &&
                        node.config.getOrNull(SemanticsActions.OnClick) != null
                },
            )
            assertTrue(aboutRow.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
            assertEquals(listOf(SettingsCategory.APPEARANCE, SettingsCategory.ABOUT), openedCategories)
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
            assertTrue(texts.any { it == "浅色" })
            assertTrue(texts.any { it == "深色" })
            assertTrue(texts.any { it == "跟随系统" })
            assertTrue(
                texts.any { it.contains("当前悬浮胶囊样式仅显示图标") },
                "Dependent nav label preference should stay visible with disabled summary",
            )

            val darkOption = assertNotNull(
                nodes.firstOrNull { node ->
                    node.texts().any { it == "深色" } &&
                        node.config.getOrNull(SemanticsActions.OnClick) != null
                },
            )
            assertTrue(darkOption.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
            assertEquals(listOf(AppThemeMode.DARK), selectedModes)
        }
    }

    @Test
    fun `updates cache and about sub-pages render dependent controls and info cleanly`() {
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
            assertTrue(texts.any { it.contains("存储与缓存管理") })
        }

        withScene(width = 420, height = 840, content = {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                SettingsSubPageScreen(
                    category = SettingsCategory.ABOUT,
                    appSettings = AppSettings(),
                    globalPrefs = ReaderPreferences(),
                    platformName = "Desktop",
                    contentPadding = PaddingValues(0.dp),
                )
            }
        }) { scene ->
            val texts = scene.allNodes().flatMap { it.texts() }
            assertTrue(texts.any { it == "Miori" })
            assertTrue(texts.any { it.contains("Compose Multiplatform") })
        }
    }

    @Test
    fun `settings screen uses two-pane list-detail layout on wide windows and switches detail pane`() {
        val openedCategories = mutableListOf<SettingsCategory>()
        val incognitoUpdates = mutableListOf<Boolean>()
        withScene(width = 1080, height = 800, content = {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
                FullScreenSubPage(
                    title = "应用设置",
                    useCompactBar = true,
                    blurStyle = TopBarBlurStyle.OFF,
                    onBack = {},
                    scrollBehavior = scrollBehavior,
                ) { pagePadding, _ ->
                    SettingsScreen(
                        appSettings = AppSettings(),
                        globalPrefs = ReaderPreferences(),
                        platformName = "Desktop",
                        contentPadding = pagePadding,
                        onOpenCategory = { openedCategories += it },
                        onToggleIncognito = { incognitoUpdates += it },
                        onOpenStorage = {},
                        scrollBehavior = scrollBehavior,
                    )
                }
            }
        }) { scene ->
            val nodes = scene.allNodes()
            val leftItem = assertNotNull(
                nodes.firstOrNull { node ->
                    node.texts().any { it == "外观与导航" } &&
                        node.config.getOrNull(SemanticsActions.OnClick) != null
                },
            )
            val rightFollowSystem = assertNotNull(
                nodes.firstOrNull { node -> node.texts().any { it == "跟随系统" } },
            )
            assertTrue(
                leftItem.boundsInRoot.right < rightFollowSystem.boundsInRoot.left,
                "Expected left directory item (${leftItem.boundsInRoot}) left of right detail (${rightFollowSystem.boundsInRoot})",
            )

            val privacyCategory = assertNotNull(
                nodes.firstOrNull { node ->
                    node.texts().any { it == "隐私与内容" } &&
                        node.config.getOrNull(SemanticsActions.OnClick) != null
                },
            )
            assertTrue(privacyCategory.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
            repeat(25) { idx -> scene.render((5 + idx) * 16_000_000L).close() }

            assertTrue(openedCategories.isEmpty(), "Two-pane directory selection should switch in place without route push")
            val switchedNodes = scene.allNodes()
            val switchedTexts = switchedNodes.flatMap { it.texts() }
            assertTrue(switchedTexts.any { it == "无痕阅读" }, "Expected privacy detail pane content")
            assertTrue(switchedTexts.any { it.contains("显示成人内容") })

            val incognitoRow = assertNotNull(
                switchedNodes.firstOrNull { node ->
                    node.texts().any { it == "无痕阅读" } &&
                        node.config.getOrNull(SemanticsActions.OnClick) != null
                },
            )
            assertTrue(incognitoRow.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
            assertEquals(listOf(true), incognitoUpdates)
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
