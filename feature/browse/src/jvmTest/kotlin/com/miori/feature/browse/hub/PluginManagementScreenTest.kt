package com.miori.feature.browse.hub

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import com.miori.core.database.createInMemoryAppDatabase
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.database.repository.PluginRepoRecord
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.MediaType
import com.miori.core.model.PluginManifest
import com.miori.core.model.RepoPluginEntry
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.ui.components.AdaptiveTopAppBar
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.theme.AppRootTheme
import com.miori.core.webview.WebViewBroker
import com.miori.core.webview.WebViewTaskRequest
import com.miori.core.webview.WebViewTaskResult
import com.miori.plugin.engine.PluginManager
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.jetbrains.skia.EncodedImageFormat
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold

@OptIn(ExperimentalComposeUiApi::class)
class PluginManagementScreenTest {
    private var frameTimeNanos = 0L

    @Test
    fun installedBodyAndGearOpenSeparatePagesWithoutListActions() {
        for (width in listOf(390, 1200)) {
            val pending = plugin("pending", "Aurora Comics")
            val regular = plugin("regular", "Harbor Books", enabled = false)
            val state = mutableStateOf(
                BrowseHubUiState(
                    plugins = listOf(regular, pending),
                    outdatedPlugins = mapOf("pending" to entry("pending", pending.manifest.name)),
                ),
            )
            withScene(width, state) { scene, actions, opened ->
                scene.renderFrames()
                assertTrue(scene.hasText("搜索已安装插件"))
                assertTrue(scene.hasText("Harbor Books"))
                assertFalse(scene.hasText("启用图源"))
                assertFalse(scene.hasText("更新至 2.0"))
                scene.saveFixturePreview("installed-$width")
                click(scene.requireText("Aurora Comics"))
                scene.renderFrames()
                assertTrue(scene.hasText("源信息"))
                assertFalse(scene.hasText("启用图源"))
                assertTrue(scene.hasText("已启用"))
                click(scene.requireText("更新至 2.0"))
                assertEquals(BrowseHubAction.InstallFromUrl(entry("pending", pending.manifest.name).scriptUrl, pending.repoUrl), actions.single())
                click(scene.requireText("进入浏览"))
                assertEquals(listOf("pending"), opened)
                scene.saveFixturePreview("source-info-$width")

                click(scene.requireDescription("返回"))
                scene.renderFrames()
                click(scene.requireDescription("Harbor Books 的源设置"))
                scene.renderFrames()
                assertTrue(scene.hasText("源设置"))
                assertTrue(scene.hasText("Harbor Books"))
                assertTrue(scene.hasText("启用图源"))
                assertFalse(scene.hasText("进入浏览"))
                click(scene.requireText("启用图源"))
                assertEquals(BrowseHubAction.TogglePluginEnabled("regular", true), actions.last())
                state.value = state.value.copy(plugins = listOf(regular.copy(enabled = true), pending))
                scene.renderFrames()
                assertTrue(scene.hasText("调整由此插件提供的选项"))
                scene.saveFixturePreview("source-settings-$width")
                click(scene.requireText("插件配置"))
                assertEquals(BrowseHubAction.OpenPluginSettings(regular.copy(enabled = true)), actions.last())
            }
        }
    }

    @Test
    fun repositoryOpensDedicatedCatalogAndReflectsInstallationInBothScreens() {
        val repo = PluginRepoRecord("sample", "https://example.invalid/repo.json", "Sample repository", 0, 0)
        val other = repo.copy(id = "other", url = "https://example.invalid/other.json", name = "Second repository")
        val available = entry("sample-plugin", "Paper Trail")
        for (width in listOf(390, 1200)) {
            val state = mutableStateOf(
                BrowseHubUiState(
                    selectedTab = BrowseHubTab.REPOS,
                    repos = listOf(repo, other),
                    repoEntries = mapOf(repo.url to listOf(available), other.url to listOf(entry("other-plugin", "Hidden Catalog"))),
                ),
            )
            withScene(width, state) { scene, actions, _ ->
                scene.renderFrames()
                assertTrue(scene.hasText(other.name))
                assertTrue(scene.hasText("导入本地 .js 文件"))
                assertFalse(scene.hasText(available.name))
                scene.saveFixturePreview("repositories-$width")
                click(scene.requireText(repo.name))
                scene.renderFrames()
                assertTrue(scene.hasText(available.name))
                assertTrue(scene.hasText("搜索此仓库的插件"))
                assertFalse(scene.hasText(other.name))
                assertFalse(scene.hasText("导入本地 .js 文件"))
                assertFalse(scene.hasText("Hidden Catalog"))
                scene.saveFixturePreview("catalog-$width")

                click(scene.requireText(available.name))
                scene.renderFrames()
                assertTrue(scene.hasText("源信息"))
                click(scene.requireText("安装"))
                assertEquals(BrowseHubAction.InstallFromUrl(available.scriptUrl, repo.url), actions.single())
                val installed = plugin(available.id, available.name)
                state.value = state.value.copy(plugins = listOf(installed.copy(manifest = installed.manifest.copy(version = available.version))))
                scene.renderFrames()
                assertTrue(scene.hasText("已安装"))
                assertTrue(scene.hasText("管理已安装图源"))
                assertFalse(scene.hasText("安装"))
                scene.saveFixturePreview("catalog-source-installed-$width")

                click(scene.requireDescription("返回"))
                scene.renderFrames()
                assertTrue(scene.hasText("已安装"))
                assertFalse(scene.hasText("安装"))
                click(scene.requireDescription("返回"))
                scene.renderFrames()
                assertTrue(scene.hasText(other.name))
                assertFalse(scene.hasText(available.name))
            }
        }
    }

    @Test
    fun rootTabsAndFilterInteractWithoutMixingInstalledAndAvailableSources() {
        val repo = PluginRepoRecord("sample", "https://example.invalid/repo.json", "Sample repository", 0, 0)
        val state = mutableStateOf(
            BrowseHubUiState(
                plugins = listOf(plugin("pending", "Aurora Comics"), plugin("regular", "Harbor Books")),
                repos = listOf(repo),
                repoEntries = mapOf(repo.url to listOf(entry("paper-trail", "Paper Trail"))),
            ),
        )
        withScene(390, state) { scene, actions, _ ->
            scene.renderFrames()
            val setText = scene.nodes().firstNotNullOfOrNull { it.config.getOrNull(SemanticsActions.SetText)?.action }
            assertTrue(assertNotNull(setText).invoke(AnnotatedString("harbor")))
            scene.renderFrames()
            assertTrue(scene.hasText("Harbor Books"))
            assertFalse(scene.hasText("Aurora Comics"))
            assertFalse(scene.hasText("Paper Trail"))

            click(scene.requireText("仓库"))
            scene.renderFrames()
            assertEquals(BrowseHubAction.SelectTab(BrowseHubTab.REPOS), actions.single())
            assertTrue(scene.hasText(repo.name))
            assertFalse(scene.hasText("Harbor Books"))
            assertFalse(scene.hasText("Paper Trail"))
        }
    }

    private fun withScene(
        width: Int,
        state: MutableState<BrowseHubUiState>,
        verify: (ImageComposeScene, List<BrowseHubAction>, List<String>) -> Unit,
    ) {
        val network = ManagedNetworkClient()
        val repository = PluginRepository(createInMemoryAppDatabase())
        val manager = PluginManager(repository, network)
        val webView = object : WebViewBroker {
            override suspend fun execute(request: WebViewTaskRequest) = WebViewTaskResult(cancelled = true)
        }
        val actions = mutableListOf<BrowseHubAction>()
        val opened = mutableListOf<String>()
        val pages = mutableStateListOf<PluginManagementPage>()
        val scene = ImageComposeScene(width = width, height = 900, density = Density(1f)) {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                val route = pages.lastOrNull()
                Scaffold(
                    topBar = {
                        AdaptiveTopAppBar(
                            title = route?.let { pluginManagementTitle(it, state.value) } ?: "插件管理",
                            useCompactBar = width > 600,
                            navigationIcon = {
                                if (route != null) {
                                    IconButton(onClick = { pages.removeAt(pages.lastIndex) }) {
                                        Icon(AppIcons.Back, contentDescription = "返回")
                                    }
                                }
                            },
                        )
                    },
                ) { padding ->
                    BrowseHubScreen(
                        state = state.value,
                        contentPadding = padding,
                        pluginManager = manager,
                        pluginRepository = repository,
                        networkClient = network,
                        webViewBroker = webView,
                        onAction = { action ->
                            actions.add(action)
                            if (action is BrowseHubAction.SelectTab) {
                                state.value = state.value.copy(selectedTab = action.tab)
                            }
                        },
                        onOpenSource = { id, _ -> opened.add(id) },
                        onOpenRemoteDetail = { _, _ -> },
                        displayMode = BrowseHubDisplayMode.PLUGINS_AND_REPOS,
                        managementPage = route,
                        onOpenManagementPage = { pages.add(it) },
                    )
                }
            }
        }
        try {
            frameTimeNanos = 0L
            verify(scene, actions, opened)
        } finally {
            scene.close()
            network.close()
        }
    }

    private fun ImageComposeScene.renderFrames() {
        repeat(25) {
            frameTimeNanos += 16_000_000L
            render(frameTimeNanos).close()
        }
    }

    private fun ImageComposeScene.nodes() =
        semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }

    private fun ImageComposeScene.hasText(text: String) =
        nodes().any { it.config.getOrNull(SemanticsProperties.Text)?.any { label -> label.text == text } == true }

    private fun ImageComposeScene.requireText(text: String) =
        assertNotNull(nodes().firstOrNull { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true
        }, text)

    private fun ImageComposeScene.requireDescription(text: String) =
        assertNotNull(nodes().firstOrNull { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(text) == true &&
                node.config.getOrNull(SemanticsActions.OnClick) != null
        }, text)

    private fun click(node: SemanticsNode) {
        assertTrue(assertNotNull(node.config.getOrNull(SemanticsActions.OnClick)?.action).invoke())
    }

    private fun ImageComposeScene.saveFixturePreview(name: String) {
        val directory = System.getenv("MIORI_PLUGIN_PREVIEW_DIR") ?: return
        frameTimeNanos += 16_000_000L
        render(frameTimeNanos).use { image ->
            image.encodeToData(EncodedImageFormat.PNG)?.use { png ->
                File(directory, "$name.png").writeBytes(png.bytes)
            }
        }
    }

    private fun entry(id: String, name: String) = RepoPluginEntry(
        id = id, name = name, version = "2.0", scriptUrl = "https://example.invalid/$id.js",
    )

    private fun plugin(id: String, name: String, enabled: Boolean = true) = InstalledPluginRecord(
        manifest = PluginManifest(
            id = id,
            name = name,
            version = "1.0",
            minAppVersion = "0.1.0",
            lang = "en",
            mediaTypes = listOf(MediaType.COMIC),
        ),
        repoUrl = "https://example.invalid/repo.json",
        scriptUrl = null,
        scriptCode = "",
        enabled = enabled,
        installedAt = 0,
        updatedAt = 0,
    )
}
