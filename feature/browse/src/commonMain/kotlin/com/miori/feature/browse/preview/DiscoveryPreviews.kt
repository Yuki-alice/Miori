package com.miori.feature.browse.preview

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.ExploreChannelSubscription
import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.model.FeedDef
import com.miori.core.model.FilterDef
import com.miori.core.model.MediaItem
import com.miori.core.model.MediaType
import com.miori.core.model.PluginCapability
import com.miori.core.model.PluginManifest
import com.miori.core.ui.effect.rememberBarBackdrop
import com.miori.core.ui.theme.AppRootTheme
import com.miori.core.ui.theme.AppSpacing
import com.miori.feature.browse.explore.ExploreScreen
import com.miori.feature.browse.explore.ExploreShelfState
import com.miori.feature.browse.explore.ExploreUiState
import com.miori.feature.browse.source.DiscoveryChannel
import com.miori.feature.browse.source.SourceBrowseContent
import com.miori.feature.browse.source.SourceBrowseUiState
import kotlinx.serialization.json.JsonPrimitive

@Preview(name = "探索货架 · 窄屏", widthDp = 360, heightDp = 800)
@Composable
private fun ExploreNarrowPreview() {
    ExplorePreview(useCompactBar = false)
}

@Preview(name = "探索货架 · 宽屏", widthDp = 1120, heightDp = 800)
@Composable
private fun ExploreWidePreview() {
    ExplorePreview(useCompactBar = true)
}

@Preview(name = "探索 · 未安装图源", widthDp = 360, heightDp = 800)
@Composable
private fun ExploreEmptyPreview() {
    ExplorePreview(useCompactBar = false, state = ExploreUiState())
}

@Preview(name = "单源发现 · 窄屏", widthDp = 360, heightDp = 800)
@Composable
private fun SourceBrowseNarrowPreview() {
    SourceBrowsePreview()
}

@Preview(name = "单源发现 · 宽屏", widthDp = 1120, heightDp = 800)
@Composable
private fun SourceBrowseWidePreview() {
    SourceBrowsePreview()
}

@Preview(name = "单源发现 · 分页重试", widthDp = 360, heightDp = 800)
@Composable
private fun SourceBrowseRetryPreview() {
    SourceBrowsePreview(
        state = previewSourceState.copy(
            items = previewSourceState.items.take(2),
            nextPageError = "连接超时，请稍后重试。",
        ),
    )
}

@Composable
private fun ExplorePreview(useCompactBar: Boolean, state: ExploreUiState = previewExploreState) {
    AppRootTheme(themeMode = AppThemeMode.LIGHT) {
        ExploreScreen(
            state = state,
            contentPadding = PaddingValues(AppSpacing.none),
            useCompactBar = useCompactBar,
            backdrop = rememberBarBackdrop(),
            onAction = {},
            onOpenGlobalSearch = {},
            onOpenPluginRepos = {},
            onOpenSource = { _, _ -> },
            onOpenRemoteDetail = { _, _ -> },
        )
    }
}

@Composable
private fun SourceBrowsePreview(state: SourceBrowseUiState = previewSourceState) {
    AppRootTheme(themeMode = AppThemeMode.LIGHT) {
        SourceBrowseContent(
            state = state,
            onAction = {},
            onBack = {},
            onOpenDetail = {},
            availableSources = previewSources,
            isCurrentChannelSubscribed = true,
            onToggleSubscribeCurrentChannel = {},
        )
    }
}

private fun previewPlugin(id: String, name: String) = InstalledPluginRecord(
    manifest = PluginManifest(
        id = id,
        name = name,
        version = "1.0.0",
        minAppVersion = "0.1.0",
        lang = "zh-CN",
        mediaTypes = listOf(MediaType.COMIC),
        capabilities = listOf(
            PluginCapability.POPULAR,
            PluginCapability.LATEST,
            PluginCapability.SEARCH,
            PluginCapability.FEEDS,
        ),
    ),
    repoUrl = null,
    scriptUrl = null,
    scriptCode = "",
    installedAt = 1L,
    updatedAt = 1L,
)

private val previewSource = previewPlugin("preview.starlight", "星海漫画与插画图书馆 · Starlight Library")
private val previewSources = listOf(previewSource, previewPlugin("preview.horizon", "远岸漫画"))
private val previewFeed = FeedDef(id = "editors", title = "每周编辑精选与新作推荐")
private val previewItems = listOf(
    "星海漫游记",
    "月面邮局的最后一封来信",
    "长夜航线",
    "海岸线以外",
    "城市天文台",
    "雨后博物馆",
    "白昼列车",
    "手绘星图",
    "越过云层",
    "远航日志",
    "玻璃花园",
    "山雾来信",
).mapIndexed { index, title -> MediaItem(id = "preview-${index + 1}", mediaType = MediaType.COMIC, title = title) }

private val previewSubscriptions = listOf(
    ExploreChannelSubscription(previewSource.manifest.id, "feed:${previewFeed.id}", previewFeed.title),
    ExploreChannelSubscription(previewSource.manifest.id, "latest", "最新"),
    ExploreChannelSubscription(previewSources.last().manifest.id, "popular", "热门"),
)

private val previewExploreState = ExploreUiState(
    visiblePlugins = previewSources,
    activeSubscriptions = previewSubscriptions,
    shelves = listOf(
        ExploreShelfState(previewSubscriptions[0], previewSource, previewItems, isLoading = false),
        ExploreShelfState(previewSubscriptions[1], previewSource, previewItems.asReversed(), isLoading = false),
        ExploreShelfState(previewSubscriptions[2], previewSources.last(), previewItems.take(4), isLoading = false),
    ),
)

private val previewSourceState = SourceBrowseUiState(
    sourceId = previewSource.manifest.id,
    manifest = previewSource.manifest,
    channels = listOf(DiscoveryChannel.Popular, DiscoveryChannel.Latest, DiscoveryChannel.Feed(previewFeed)),
    selectedChannel = DiscoveryChannel.Feed(previewFeed),
    filterDefs = listOf(FilterDef.CheckBox(id = "completed", label = "只看已完结")),
    appliedFilters = mapOf("completed" to JsonPrimitive(true)),
    items = previewItems,
    hasNext = true,
    isLoading = false,
)
