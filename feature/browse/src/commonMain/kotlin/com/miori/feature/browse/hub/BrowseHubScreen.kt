package com.miori.feature.browse.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.MediaItem
import com.miori.core.model.PluginCapability
import com.miori.core.model.RepoPluginEntry
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.ui.components.MediaCarouselCard
import com.miori.core.ui.components.ShelfHorizontalScrollBar
import com.miori.core.ui.components.SourceBadgeInfo
import com.miori.core.ui.components.SourceIconBadge
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.effect.tabrow.AdaptiveTabRow
import com.miori.core.webview.WebViewBroker
import com.miori.feature.browse.plugin.PluginAuthDialog
import com.miori.feature.browse.plugin.PluginSettingsDialog
import com.miori.plugin.engine.PluginManager
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readString
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

enum class BrowseHubDisplayMode {
    ALL,
    SEARCH_ONLY,
    PLUGINS_AND_REPOS,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowseHubScreen(
    state: BrowseHubUiState,
    contentPadding: PaddingValues,
    pluginManager: PluginManager,
    pluginRepository: PluginRepository,
    networkClient: ManagedNetworkClient,
    webViewBroker: WebViewBroker,
    onAction: (BrowseHubAction) -> Unit,
    onOpenSource: (sourceId: String, initialQuery: String?) -> Unit,
    onOpenRemoteDetail: (sourceId: String, item: MediaItem) -> Unit,
    displayMode: BrowseHubDisplayMode = BrowseHubDisplayMode.ALL,
    scrollBehavior: ScrollBehavior? = null,
) {
    val scope = rememberCoroutineScope()
    val jsPickerLauncher = rememberFilePickerLauncher(
        type = FileKitType.File(extensions = listOf("js")),
    ) { file ->
        if (file != null) {
            scope.launch {
                val text = file.readString()
                onAction(BrowseHubAction.InstallFromScript(text, file.name))
            }
        }
    }

    val visibleTabs = remember(displayMode) {
        when (displayMode) {
            BrowseHubDisplayMode.ALL -> BrowseHubTab.entries
            BrowseHubDisplayMode.SEARCH_ONLY -> listOf(BrowseHubTab.GLOBAL_SEARCH)
            BrowseHubDisplayMode.PLUGINS_AND_REPOS -> listOf(BrowseHubTab.SOURCES, BrowseHubTab.REPOS)
        }
    }
    val effectiveTab = when (displayMode) {
        BrowseHubDisplayMode.SEARCH_ONLY -> BrowseHubTab.GLOBAL_SEARCH
        BrowseHubDisplayMode.PLUGINS_AND_REPOS ->
            if (state.selectedTab == BrowseHubTab.REPOS) BrowseHubTab.REPOS else BrowseHubTab.SOURCES
        BrowseHubDisplayMode.ALL -> state.selectedTab
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .appVerticalScroll(scrollBehavior),
            overscrollEffect = null,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 20.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (visibleTabs.size > 1) {
                item {
                    val selectedIdx = visibleTabs.indexOf(effectiveTab).coerceAtLeast(0)
                    AdaptiveTabRow(
                        tabs = visibleTabs.map { it.title },
                        selectedTabIndex = selectedIdx,
                        onTabSelected = { idx -> onAction(BrowseHubAction.SelectTab(visibleTabs[idx])) },
                        contentPadding = 0.dp,
                    )
                }
            }

            if (state.isBusy) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            InfiniteProgressIndicator()
                            Text(text = "正在处理插件或仓库请求...", style = MiuixTheme.textStyles.body2)
                        }
                    }
                }
            }

            state.message?.let { msg ->
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = msg,
                                style = MiuixTheme.textStyles.body2,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(text = "知道了", onClick = { onAction(BrowseHubAction.DismissMessage) })
                        }
                    }
                }
            }

            when (effectiveTab) {
                BrowseHubTab.SOURCES -> {
                    if (state.hiddenNsfwCount > 0) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "已按全局开关过滤隐藏 ${state.hiddenNsfwCount} 个 18+ 图源，可在「设置」中调整。",
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }

                    if (state.outdatedPlugins.isNotEmpty()) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "发现 ${state.outdatedPlugins.size} 个图源插件可更新",
                                            style = MiuixTheme.textStyles.body2,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "已与已订阅仓库最新索引版本比对",
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                    TextButton(
                                        text = "一键全部更新",
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                        onClick = { onAction(BrowseHubAction.UpdateAllOutdatedPlugins) },
                                    )
                                }
                            }
                        }
                    }

                    if (state.plugins.isEmpty()) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(text = "尚未安装图源插件", style = MiuixTheme.textStyles.title4)
                                    Text(
                                        text = "可以通过外部仓库 URL、本地 .js 插件脚本安装，或先装入内置的纯离线演示插件以体验浏览、多态筛选、评论与懒加载阅读流程。",
                                        style = MiuixTheme.textStyles.body2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        TextButton(
                                            text = "安装离线演示插件",
                                            onClick = { onAction(BrowseHubAction.InstallDemoPlugin) },
                                            colors = ButtonDefaults.textButtonColorsPrimary(),
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(
                                            text = "导入 .js 文件",
                                            onClick = { jsPickerLauncher.launch() },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(state.plugins, key = { it.manifest.id }) { plugin ->
                            val outdatedEntry = state.outdatedPlugins[plugin.manifest.id]
                            InstalledPluginCard(
                                plugin = plugin,
                                outdatedEntry = outdatedEntry,
                                onOpen = { onOpenSource(plugin.manifest.id, null) },
                                onUpdate = outdatedEntry?.let { entry ->
                                    { onAction(BrowseHubAction.InstallFromUrl(entry.scriptUrl, plugin.repoUrl)) }
                                },
                                onToggleEnabled = { enabled ->
                                    onAction(BrowseHubAction.TogglePluginEnabled(plugin.manifest.id, enabled))
                                },
                                onOpenSettings = { onAction(BrowseHubAction.OpenPluginSettings(plugin)) },
                                onOpenAuth = { onAction(BrowseHubAction.OpenPluginAuth(plugin)) },
                                onUninstall = { onAction(BrowseHubAction.UninstallPlugin(plugin.manifest.id)) },
                            )
                        }
                    }
                }

                BrowseHubTab.GLOBAL_SEARCH -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextField(
                                    value = state.globalQuery,
                                    onValueChange = { onAction(BrowseHubAction.UpdateGlobalQuery(it)) },
                                    label = "关键词 / 作品号 / 链接 URL",
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    text = "搜索",
                                    onClick = { onAction(BrowseHubAction.SubmitGlobalSearch) },
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                )
                            }
                        }
                    }

                    if (state.deepLinkMatches.isNotEmpty()) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "深链直达匹配作品",
                                        style = MiuixTheme.textStyles.title4,
                                        color = MiuixTheme.colorScheme.primary,
                                    )
                                    state.deepLinkMatches.forEach { match ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MiuixTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${match.plugin.manifest.name} · ${match.target.mediaType.name}",
                                                    style = MiuixTheme.textStyles.body2,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                                Text(
                                                    text = "作品 ID: ${match.target.mediaId}",
                                                    style = MiuixTheme.textStyles.footnote2,
                                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                )
                                            }
                                            TextButton(
                                                text = "直达作品",
                                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                                onClick = {
                                                    onOpenRemoteDetail(
                                                        match.plugin.manifest.id,
                                                        MediaItem(
                                                            id = match.target.mediaId,
                                                            mediaType = match.target.mediaType,
                                                            title = match.target.mediaId,
                                                        ),
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.globalResults.isEmpty()) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(text = "跨源聚合搜索", style = MiuixTheme.textStyles.title4)
                                    Text(
                                        text = "输入关键词后将并发检索所有已启用的图源，并按源分组横向展示结果。",
                                        style = MiuixTheme.textStyles.body2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            }
                        }
                    } else {
                        items(state.globalResults, key = { it.plugin.manifest.id }) { group ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            val pm = group.plugin.manifest
                                            SourceIconBadge(
                                                info = SourceBadgeInfo(pm.id, pm.name, pm.iconUrl, pm.baseUrls),
                                                size = 20.dp,
                                            )
                                            Text(
                                                text = pm.name,
                                                style = MiuixTheme.textStyles.title4,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        TextButton(
                                            text = "查看全部",
                                            onClick = {
                                                onOpenSource(group.plugin.manifest.id, state.globalQuery.trim())
                                            },
                                        )
                                    }

                                    when {
                                        group.isLoading -> {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                InfiniteProgressIndicator()
                                                Text(text = "正在检索...", style = MiuixTheme.textStyles.footnote1)
                                            }
                                        }
                                        group.error != null -> {
                                            Text(
                                                text = "检索失败：${group.error}",
                                                style = MiuixTheme.textStyles.footnote1,
                                                color = Color(0xFFD94A4A),
                                            )
                                        }
                                        group.items.isEmpty() -> {
                                            Text(
                                                text = "无匹配结果",
                                                style = MiuixTheme.textStyles.footnote1,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            )
                                        }
                                        else -> {
                                            val rowState = rememberLazyListState()
                                            LazyRow(
                                                state = rowState,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                items(group.items, key = { "${group.plugin.manifest.id}:${it.id}" }) { item ->
                                                    MediaCarouselCard(
                                                        title = item.title,
                                                        coverModel = item.cover,
                                                        width = 116.dp,
                                                        onClick = { onOpenRemoteDetail(group.plugin.manifest.id, item) },
                                                    )
                                                }
                                            }
                                            ShelfHorizontalScrollBar(listState = rowState)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                BrowseHubTab.REPOS -> {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(text = "快速安装插件", style = MiuixTheme.textStyles.title4)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    TextButton(
                                        text = "添加仓库 URL",
                                        onClick = { onAction(BrowseHubAction.SetAddRepoDialog(true)) },
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                    )
                                    TextButton(
                                        text = "从脚本 URL 安装",
                                        onClick = { onAction(BrowseHubAction.SetInstallUrlDialog(true)) },
                                    )
                                    TextButton(
                                        text = "导入本地 .js 文件",
                                        onClick = { jsPickerLauncher.launch() },
                                    )
                                    TextButton(
                                        text = "粘贴 JS 代码",
                                        onClick = { onAction(BrowseHubAction.SetPasteScriptDialog(true)) },
                                    )
                                    TextButton(
                                        text = "装入离线演示插件",
                                        onClick = { onAction(BrowseHubAction.InstallDemoPlugin) },
                                    )
                                }
                            }
                        }
                    }

                    if (state.repos.isEmpty()) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                BasicComponent(
                                    title = "暂无订阅的插件仓库",
                                    summary = "主应用保持零硬编码图源合规性；点击上方“添加仓库 URL”即可拉取第三方仓库清单。",
                                )
                            }
                        }
                    } else {
                        items(state.repos, key = { it.id }) { repo ->
                            val entries = state.repoEntries[repo.url].orEmpty()
                            val installedMap = state.plugins.associateBy { it.manifest.id }
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = repo.name, style = MiuixTheme.textStyles.title4)
                                            Text(
                                                text = repo.url,
                                                style = MiuixTheme.textStyles.footnote2,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            TextButton(
                                                text = "同步",
                                                onClick = { onAction(BrowseHubAction.SyncRepo(repo.url)) },
                                            )
                                            TextButton(
                                                text = "删除",
                                                onClick = { onAction(BrowseHubAction.DeleteRepo(repo.id)) },
                                            )
                                        }
                                    }

                                    entries.forEach { entry ->
                                        val existing = installedMap[entry.id]
                                        val actionLabel = when {
                                            existing == null -> "安装"
                                            existing.manifest.version != entry.version -> "更新至 ${entry.version}"
                                            else -> "已安装"
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${entry.name} · v${entry.version}",
                                                    style = MiuixTheme.textStyles.body2,
                                                    fontWeight = FontWeight.Medium,
                                                )
                                                entry.description?.let { desc ->
                                                    Text(
                                                        text = desc,
                                                        style = MiuixTheme.textStyles.footnote2,
                                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            TextButton(
                                                text = actionLabel,
                                                enabled = actionLabel != "已安装",
                                                colors = if (actionLabel != "已安装") {
                                                    ButtonDefaults.textButtonColorsPrimary()
                                                } else {
                                                    ButtonDefaults.textButtonColors()
                                                },
                                                onClick = {
                                                    onAction(BrowseHubAction.InstallFromUrl(entry.scriptUrl, repo.url))
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.showAddRepoDialog) {
            InputUrlModal(
                title = "订阅外部插件仓库",
                label = "仓库索引 JSON URL (https://.../repo.json)",
                confirmText = "同步并订阅",
                onConfirm = { url -> onAction(BrowseHubAction.SubscribeRepo(url)) },
                onDismiss = { onAction(BrowseHubAction.SetAddRepoDialog(false)) },
            )
        }

        if (state.showInstallUrlDialog) {
            InputUrlModal(
                title = "从脚本 URL 安装插件",
                label = "单文件插件脚本 URL (https://.../plugin.js)",
                confirmText = "下载并安装",
                onConfirm = { url -> onAction(BrowseHubAction.InstallFromUrl(url)) },
                onDismiss = { onAction(BrowseHubAction.SetInstallUrlDialog(false)) },
            )
        }

        if (state.showPasteScriptDialog) {
            InputUrlModal(
                title = "粘贴插件 JS 代码安装",
                label = "definePlugin({ manifest: ... })",
                confirmText = "验证并安装",
                onConfirm = { code -> onAction(BrowseHubAction.InstallFromScript(code, "pasted.js")) },
                onDismiss = { onAction(BrowseHubAction.SetPasteScriptDialog(false)) },
            )
        }

        state.activeSettingsPlugin?.let { plugin ->
            PluginSettingsDialog(
                pluginId = plugin.manifest.id,
                pluginName = plugin.manifest.name,
                pluginManager = pluginManager,
                pluginRepository = pluginRepository,
                onDismiss = { onAction(BrowseHubAction.OpenPluginSettings(null)) },
            )
        }

        state.activeAuthPlugin?.let { plugin ->
            PluginAuthDialog(
                pluginId = plugin.manifest.id,
                pluginName = plugin.manifest.name,
                pluginManager = pluginManager,
                networkClient = networkClient,
                webViewBroker = webViewBroker,
                onDismiss = { onAction(BrowseHubAction.OpenPluginAuth(null)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InstalledPluginCard(
    plugin: InstalledPluginRecord,
    outdatedEntry: RepoPluginEntry? = null,
    onOpen: () -> Unit,
    onUpdate: (() -> Unit)? = null,
    onToggleEnabled: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAuth: () -> Unit,
    onUninstall: () -> Unit,
) {
    val m = plugin.manifest
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = plugin.enabled, onClick = onOpen),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SourceIconBadge(
                            info = SourceBadgeInfo(m.id, m.name, m.iconUrl, m.baseUrls),
                            size = 20.dp,
                        )
                        Text(
                            text = m.name,
                            style = MiuixTheme.textStyles.title4,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (outdatedEntry != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MiuixTheme.colorScheme.primary)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "有更新 v${outdatedEntry.version}",
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = MiuixTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                    Text(
                        text = "${m.id} · v${m.version} · ${m.lang}${if (m.nsfw) " · 18+" else ""}",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Switch(
                    checked = plugin.enabled,
                    onCheckedChange = onToggleEnabled,
                )
            }

            m.description?.let { desc ->
                Text(
                    text = desc,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (plugin.enabled) {
                    TextButton(
                        text = "进入浏览",
                        onClick = onOpen,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                    if (outdatedEntry != null && onUpdate != null) {
                        TextButton(
                            text = "更新至 ${outdatedEntry.version}",
                            onClick = onUpdate,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                    TextButton(text = "设置", onClick = onOpenSettings)
                    if (PluginCapability.AUTH in m.capabilities) {
                        TextButton(text = "账号登录", onClick = onOpenAuth)
                    }
                }
                TextButton(text = "卸载", onClick = onUninstall)
            }
        }
    }
}

@Composable
private fun InputUrlModal(
    title: String,
    label: String,
    confirmText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                color = MiuixTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {},
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(text = title, style = MiuixTheme.textStyles.title4)
                    TextField(
                        value = input,
                        onValueChange = { input = it },
                        label = label,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TextButton(
                            text = "取消",
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = confirmText,
                            enabled = input.isNotBlank(),
                            onClick = { onConfirm(input.trim()) },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
