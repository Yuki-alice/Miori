package com.miori.feature.browse.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.model.DeepLinkTarget
import com.miori.core.model.FilterDef
import com.miori.core.model.FilterOption
import com.miori.core.model.MediaType
import com.miori.core.model.PluginCapability
import com.miori.core.model.PluginManifest
import com.miori.core.model.RepoPluginEntry
import com.miori.core.ui.theme.AppSpacing
import com.miori.feature.browse.filter.FilterSheetOverlay
import com.miori.feature.browse.hub.BrowseHubTab
import com.miori.feature.browse.hub.BrowseHubUiState
import com.miori.feature.browse.hub.DeepLinkMatch
import com.miori.feature.browse.hub.localizedTitle
import kotlinx.serialization.json.JsonPrimitive
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

@Preview
@Composable
private fun FilterSheetOverlayLightPreview() {
    val defs = listOf(
        FilterDef.Header(id = "h1", label = "基础筛选"),
        FilterDef.Select(
            id = "status",
            label = "连载状态",
            options = listOf(
                FilterOption("all", "全部"),
                FilterOption("ongoing", "连载中"),
                FilterOption("completed", "已完结"),
            ),
            default = "all",
        ),
        FilterDef.Group(
            id = "tags",
            label = "题材标签 (三态)",
            collapsed = false,
            children = listOf(
                FilterDef.TriState(id = "t1", label = "科幻", default = 1),
                FilterDef.TriState(id = "t2", label = "悬疑", default = 2),
                FilterDef.TriState(id = "t3", label = "机甲", default = 0),
            ),
        ),
    )
    val values = mapOf(
        "t1" to JsonPrimitive(1),
        "t2" to JsonPrimitive(2),
    )
    MiuixTheme(controller = ThemeController(ColorSchemeMode.Light)) {
        Scaffold {
            FilterSheetOverlay(
                defs = defs,
                draftValues = values,
                onUpdateValues = {},
                onReset = {},
                onApply = {},
                onDismiss = {},
            )
        }
    }
}

@Preview
@Composable
private fun BrowseGovernanceSummaryPreview() {
    val plugin = InstalledPluginRecord(
        manifest = PluginManifest(
            id = "org.sample.offline.showcase",
            name = "离线示例源",
            version = "1.0.0",
            apiVersion = 1,
            minAppVersion = "0.1.0",
            lang = "zh-CN",
            mediaTypes = listOf(MediaType.COMIC, MediaType.NOVEL),
            capabilities = listOf(PluginCapability.POPULAR, PluginCapability.SEARCH),
        ),
        repoUrl = null,
        scriptUrl = null,
        scriptCode = "",
        enabled = true,
        installedAt = 1L,
        updatedAt = 1L,
    )
    val state = BrowseHubUiState(
        selectedTab = BrowseHubTab.SOURCES,
        plugins = listOf(plugin),
        hiddenNsfwCount = 1,
        outdatedPlugins = mapOf(
            plugin.manifest.id to RepoPluginEntry(
                id = plugin.manifest.id,
                name = plugin.manifest.name,
                version = "1.2.0",
                scriptUrl = "https://repo.invalid/plugin.js",
            ),
        ),
        deepLinkMatches = listOf(
            DeepLinkMatch(plugin, DeepLinkTarget(mediaId = "demo-001", mediaType = MediaType.COMIC)),
        ),
    )
    MiuixTheme(controller = ThemeController(ColorSchemeMode.Light)) {
        Column(
            modifier = Modifier.padding(AppSpacing.l),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
        ) {
            TabRow(
                tabs = BrowseHubTab.entries.map { it.localizedTitle() },
                selectedTabIndex = state.selectedTab.ordinal,
                onTabSelected = {},
            )
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(AppSpacing.inset), verticalArrangement = Arrangement.spacedBy(AppSpacing.s)) {
                    Text(
                        text = "${plugin.manifest.name} · v${plugin.manifest.version} -> 有更新 v1.2.0",
                        style = MiuixTheme.textStyles.title4,
                    )
                    Text(
                        text = "已隐藏 ${state.hiddenNsfwCount} 个 18+ 图源 · 深链直达已匹配 ${state.deepLinkMatches.size} 项",
                        style = MiuixTheme.textStyles.footnote1,
                    )
                    TextButton(
                        text = "一键更新全部过期插件",
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        onClick = {},
                    )
                }
            }
        }
    }
}
