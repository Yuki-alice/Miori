package com.miori.shared.settings

import androidx.compose.foundation.layout.PaddingValues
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

        val compactScene = ImageComposeScene(width = 390, height = 960, density = Density(1f)) {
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
        }
        try {
            compactScene.renderFrames()
            val nodes = compactScene.allNodes()
            val texts = nodes.flatMap { it.texts() }
            assertTrue(texts.any { it.contains("今日阅读时长") })
            assertTrue(texts.any { it.contains("已安装 4 个图源（3 个启用）") })

            val incognitoRow = nodes.firstOrNull { node ->
                node.texts().any { it == "无痕阅读" } &&
                    node.config.getOrNull(SemanticsActions.OnClick) != null
            }
            assertNotNull(incognitoRow, "Expected clickable incognito SwitchPreference row on compact profile")
            assertTrue(incognitoRow.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
            assertEquals(listOf(true), incognitoUpdates)
        } finally {
            compactScene.close()
        }

        val wideScene = ImageComposeScene(width = 1080, height = 760, density = Density(1f)) {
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
        }
        try {
            wideScene.renderFrames()
            val nodes = wideScene.allNodes()
            val statsTitle = assertNotNull(nodes.firstOrNull { it.texts().any { t -> t == "阅读数据统计" } })
            val historyItem = assertNotNull(nodes.firstOrNull { it.texts().any { t -> t == "阅读历史" } })
            assertTrue(
                statsTitle.boundsInRoot.right < historyItem.boundsInRoot.left,
                "Expected stats card (${statsTitle.boundsInRoot}) to sit to the left of right-pane menu (${historyItem.boundsInRoot})",
            )
        } finally {
            wideScene.close()
        }
    }

    @Test
    fun `settings screen keeps dependent controls visible when disabled and opens about dialog`() {
        val scene = ImageComposeScene(width = 420, height = 900, density = Density(1f)) {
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
                        appSettings = AppSettings(
                            bottomNavStyle = BottomNavStyle.FLOATING_MIUIX,
                            autoDownloadOnUpdate = false,
                        ),
                        globalPrefs = ReaderPreferences(),
                        downloadCacheSummary = DownloadCacheSummary(completedChapters = 4, totalSizeBytes = 24_000_000L),
                        platformName = "Desktop",
                        contentPadding = pagePadding,
                        onSelectThemeMode = {},
                        onToggleIncognito = {},
                        onToggleShowNsfw = {},
                        onUpdateAutoDownload = { _, _ -> },
                        onUpdateGlobalPrefs = {},
                        onOpenStorage = {},
                        scrollBehavior = scrollBehavior,
                    )
                }
            }
        }
        try {
            scene.renderFrames()
            val initialTexts = scene.allNodes().flatMap { it.texts() }
            assertTrue(
                initialTexts.any { it.contains("当前悬浮胶囊样式仅显示图标") },
                "Dependent nav label preference should stay visible with disabled summary",
            )
            assertFalse(initialTexts.any { it.contains("清空缓存") }, "Settings should not duplicate storage clear button")
            assertFalse(initialTexts.any { it.contains("暂未添加本地目录") }, "Settings should not duplicate local roots list")

            val scroll = assertNotNull(
                scene.allNodes().firstNotNullOfOrNull { it.config.getOrNull(SemanticsActions.ScrollToIndex)?.action },
            )
            assertTrue(scroll(6))
            scene.renderFrames(first = 5)

            val scrolledNodes = scene.allNodes()
            val scrolledTexts = scrolledNodes.flatMap { it.texts() }
            assertTrue(
                scrolledTexts.any { it.contains("开启自动缓存后生效") },
                "Dependent Wi-Fi auto-cache row should stay visible with prerequisite summary",
            )
            assertTrue(scrolledTexts.any { it.contains("存储与缓存管理") })

            val aboutRow = assertNotNull(
                scrolledNodes.firstOrNull { node ->
                    node.texts().any { it == "关于 Miori" } &&
                        node.config.getOrNull(SemanticsActions.OnClick) != null
                },
                "Expected clickable About Miori row",
            )
            assertTrue(aboutRow.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true)
            scene.renderFrames(first = 10)

            val dialogTexts = scene.allNodes().flatMap { it.texts() }
            assertTrue(
                dialogTexts.any { it.contains("Compose Multiplatform") },
                "Expected AboutAppDialog content to appear after clicking About row",
            )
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
