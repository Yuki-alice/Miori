package com.miori.feature.browse.source

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.MediaItem
import com.miori.core.model.PluginCapability
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.webview.WebViewBroker
import com.miori.feature.browse.filter.FilterSheetOverlay
import com.miori.feature.browse.plugin.PluginAuthDialog
import com.miori.feature.browse.plugin.PluginSettingsDialog
import com.miori.plugin.engine.PluginManager
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SourceBrowseScreen(
    state: SourceBrowseUiState,
    pluginManager: PluginManager,
    pluginRepository: PluginRepository,
    networkClient: ManagedNetworkClient,
    webViewBroker: WebViewBroker,
    onAction: (SourceBrowseAction) -> Unit,
    onBack: () -> Unit,
    onOpenDetail: (MediaItem) -> Unit,
) {
    val activeFilterDefs = when (val ch = state.selectedChannel) {
        is DiscoveryChannel.Feed -> ch.feed.filters.ifEmpty { state.filterDefs }
        else -> state.filterDefs
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                SmallTopAppBar(
                    title = state.manifest?.name ?: state.sourceId,
                    subtitle = state.authState?.let {
                        if (it.loggedIn) "已登录: ${it.displayName.orEmpty()}" else "未登录"
                    }.orEmpty(),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(imageVector = MiuixIcons.Back, contentDescription = "返回")
                        }
                    },
                    actions = {
                        if (state.manifest != null && PluginCapability.AUTH in state.manifest.capabilities) {
                            TextButton(
                                text = if (state.authState?.loggedIn == true) "账号" else "登录",
                                onClick = { onAction(SourceBrowseAction.SetAuthDialog(true)) },
                            )
                        }
                        IconButton(onClick = { onAction(SourceBrowseAction.SetSettingsDialog(true)) }) {
                            Icon(imageVector = MiuixIcons.Settings, contentDescription = "图源设置")
                        }
                        IconButton(onClick = { onAction(SourceBrowseAction.Refresh) }) {
                            Icon(imageVector = MiuixIcons.Refresh, contentDescription = "刷新")
                        }
                    },
                )
            },
        ) { innerPadding ->
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 144.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 10.dp,
                    bottom = innerPadding.calculateBottomPadding() + 24.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Search Bar + Filter Trigger
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextField(
                            value = state.searchQuery,
                            onValueChange = { onAction(SourceBrowseAction.SearchQueryChanged(it)) },
                            label = "在当前图源搜索关键词...",
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = "搜索",
                            onClick = { onAction(SourceBrowseAction.SubmitSearch) },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                        if (activeFilterDefs.isNotEmpty()) {
                            val badge = if (state.activeFilterCount > 0) " (${state.activeFilterCount})" else ""
                            TextButton(
                                text = "筛选$badge",
                                onClick = { onAction(SourceBrowseAction.OpenFilterSheet) },
                            )
                        }
                    }
                }

                // Channel Tabs (Popular / Latest / Feeds / Search)
                if (state.channels.size > 1) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(state.channels) { ch ->
                                val selected = state.selectedChannel == ch
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (selected) {
                                                top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.primary
                                            } else {
                                                top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                            },
                                        )
                                        .clickable { onAction(SourceBrowseAction.SelectChannel(ch)) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = ch.title,
                                        color = if (selected) {
                                            top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onPrimary
                                        } else {
                                            top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onSurface
                                        },
                                        style = top.yukonga.miuix.kmp.theme.MiuixTheme.textStyles.footnote1,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                when {
                    state.isLoading -> {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    InfiniteProgressIndicator()
                                    Text(text = "正在拉取图源列表...", style = MiuixTheme.textStyles.body2)
                                }
                            }
                        }
                    }
                    state.error != null -> {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(text = "请求图源失败", style = MiuixTheme.textStyles.title4)
                                    Text(
                                        text = state.error,
                                        style = MiuixTheme.textStyles.body2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                    TextButton(
                                        text = "重试",
                                        onClick = { onAction(SourceBrowseAction.Refresh) },
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                    )
                                }
                            }
                        }
                    }
                    state.items.isEmpty() -> {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(text = "暂无匹配内容", style = MiuixTheme.textStyles.title4)
                                    if (state.searchQuery.isNotBlank() || state.activeFilterCount > 0) {
                                        TextButton(
                                            text = "清空关键词与筛选条件",
                                            onClick = { onAction(SourceBrowseAction.ClearSearch) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        items(state.items, key = { "${it.mediaType}:${it.id}" }) { media ->
                            RemoteMediaGridCard(
                                item = media,
                                onClick = { onOpenDetail(media) },
                            )
                        }

                        if (state.hasNext || state.isLoadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (state.isLoadingMore) {
                                        InfiniteProgressIndicator()
                                    } else {
                                        TextButton(
                                            text = "加载下一页 (第 ${state.page + 1} 页)",
                                            onClick = { onAction(SourceBrowseAction.LoadNextPage) },
                                            colors = ButtonDefaults.textButtonColorsPrimary(),
                                            modifier = Modifier.widthIn(min = 220.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.showFilterSheet) {
            FilterSheetOverlay(
                defs = activeFilterDefs,
                draftValues = state.draftFilters,
                onUpdateValues = { onAction(SourceBrowseAction.UpdateDraftFilters(it)) },
                onReset = { onAction(SourceBrowseAction.ResetDraftFilters) },
                onApply = { onAction(SourceBrowseAction.ApplyFilters) },
                onDismiss = { onAction(SourceBrowseAction.DismissFilterSheet) },
            )
        }

        if (state.showSettingsDialog) {
            PluginSettingsDialog(
                pluginId = state.sourceId,
                pluginName = state.manifest?.name ?: state.sourceId,
                pluginManager = pluginManager,
                pluginRepository = pluginRepository,
                onDismiss = { onAction(SourceBrowseAction.SetSettingsDialog(false)) },
            )
        }

        if (state.showAuthDialog) {
            PluginAuthDialog(
                pluginId = state.sourceId,
                pluginName = state.manifest?.name ?: state.sourceId,
                pluginManager = pluginManager,
                networkClient = networkClient,
                webViewBroker = webViewBroker,
                onAuthChanged = { onAction(SourceBrowseAction.AuthStateUpdated(it)) },
                onDismiss = { onAction(SourceBrowseAction.SetAuthDialog(false)) },
            )
        }
    }
}

@Composable
private fun RemoteMediaGridCard(
    item: MediaItem,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.72f)
                    .background(MiuixTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                if (item.cover != null) {
                    AsyncImage(
                        model = item.cover,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = item.title.take(2).uppercase(),
                        style = MiuixTheme.textStyles.title2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                item.badge?.let { badge ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MiuixTheme.colorScheme.primary)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = badge,
                            color = MiuixTheme.colorScheme.onPrimary,
                            style = MiuixTheme.textStyles.footnote2,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.title,
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = item.latestChapter ?: item.authors.firstOrNull() ?: item.tags.take(2).joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
