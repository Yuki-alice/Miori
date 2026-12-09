package com.miori.feature.browse.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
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
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.MediaItem
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.ui.components.AppDialogActionRow
import com.miori.core.ui.components.AppModalDialog
import com.miori.core.ui.components.MediaCarouselCard
import com.miori.core.ui.components.ShelfHorizontalScrollBar
import com.miori.core.ui.components.SourceBadgeInfo
import com.miori.core.ui.components.SourceIconBadge
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.effect.tabrow.AdaptiveTabRow
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.webview.WebViewBroker
import com.miori.feature.browse.plugin.PluginAuthDialog
import com.miori.feature.browse.plugin.PluginSettingsDialog
import com.miori.feature.browse.resources.Res
import com.miori.feature.browse.resources.browse_acknowledge
import com.miori.feature.browse.resources.browse_cancel
import com.miori.feature.browse.resources.browse_hub_busy
import com.miori.feature.browse.resources.browse_hub_confirm_download
import com.miori.feature.browse.resources.browse_hub_confirm_subscription
import com.miori.feature.browse.resources.browse_hub_deep_link_item_id
import com.miori.feature.browse.resources.browse_hub_deep_link_results
import com.miori.feature.browse.resources.browse_hub_global_search
import com.miori.feature.browse.resources.browse_hub_global_search_summary
import com.miori.feature.browse.resources.browse_hub_group_error
import com.miori.feature.browse.resources.browse_hub_install_from_script_url
import com.miori.feature.browse.resources.browse_hub_install_pasted_script
import com.miori.feature.browse.resources.browse_hub_no_results
import com.miori.feature.browse.resources.browse_hub_open_deep_link
import com.miori.feature.browse.resources.browse_hub_query_hint
import com.miori.feature.browse.resources.browse_hub_repository_url_hint
import com.miori.feature.browse.resources.browse_hub_script_url_hint
import com.miori.feature.browse.resources.browse_hub_searching
import com.miori.feature.browse.resources.browse_hub_source_media_type
import com.miori.feature.browse.resources.browse_hub_subscribe_repository
import com.miori.feature.browse.resources.browse_hub_tab_repos
import com.miori.feature.browse.resources.browse_hub_tab_search
import com.miori.feature.browse.resources.browse_hub_tab_sources
import com.miori.feature.browse.resources.browse_hub_verify_install
import com.miori.feature.browse.resources.browse_hub_view_all_results
import com.miori.feature.browse.resources.browse_search
import com.miori.plugin.engine.PluginManager
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readString
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

enum class BrowseHubDisplayMode {
    ALL,
    SEARCH_ONLY,
    PLUGINS_AND_REPOS,
}

@Composable
internal fun BrowseHubTab.localizedTitle(): String = stringResource(
    when (this) {
        BrowseHubTab.SOURCES -> Res.string.browse_hub_tab_sources
        BrowseHubTab.GLOBAL_SEARCH -> Res.string.browse_hub_tab_search
        BrowseHubTab.REPOS -> Res.string.browse_hub_tab_repos
    },
)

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
    managementPage: PluginManagementPage? = null,
    onOpenManagementPage: (PluginManagementPage) -> Unit = {},
    isActive: Boolean = true,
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

    val installedSearch = rememberTextFieldState()
    val catalogSearch = rememberTextFieldState()
    val managesPlugins = managementPage != null || effectiveTab != BrowseHubTab.GLOBAL_SEARCH

    Box(
        modifier = Modifier.fillMaxSize().then(
            if (managesPlugins) Modifier.background(MiuixTheme.colorScheme.surface) else Modifier,
        ),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .then(if (managesPlugins) Modifier.widthIn(max = AppContentWidth.settings) else Modifier)
                .fillMaxSize()
                .appVerticalScroll(scrollBehavior),
            overscrollEffect = null,
            contentPadding = PaddingValues(
                start = AppSpacing.l,
                end = AppSpacing.l,
                top = contentPadding.calculateTopPadding() + AppSpacing.m,
                bottom = contentPadding.calculateBottomPadding() + AppSpacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(if (managesPlugins) AppSpacing.none else AppSpacing.m),
        ) {
            if (managementPage == null && visibleTabs.size > 1) {
                item {
                    val selectedIdx = visibleTabs.indexOf(effectiveTab).coerceAtLeast(0)
                    val titles = visibleTabs.map { it.localizedTitle() }
                    val onTabSelected: (Int) -> Unit = { idx ->
                        onAction(BrowseHubAction.SelectTab(visibleTabs[idx]))
                    }
                    val tabModifier = Modifier.padding(bottom = if (managesPlugins) AppSpacing.m else AppSpacing.none)
                    if (displayMode == BrowseHubDisplayMode.PLUGINS_AND_REPOS) {
                        TabRowWithContour(
                            tabs = titles,
                            selectedTabIndex = selectedIdx,
                            onTabSelected = onTabSelected,
                            modifier = tabModifier,
                        )
                    } else {
                        AdaptiveTabRow(
                            tabs = titles,
                            selectedTabIndex = selectedIdx,
                            onTabSelected = onTabSelected,
                            modifier = tabModifier,
                            contentPadding = AppSpacing.none,
                        )
                    }
                }
            }

            if (state.isBusy) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(AppSpacing.inset),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.m),
                        ) {
                            InfiniteProgressIndicator()
                            Text(text = stringResource(Res.string.browse_hub_busy), style = MiuixTheme.textStyles.body2)
                        }
                    }
                }
            }

            state.message?.let { msg ->
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = AppSpacing.inset, vertical = AppSpacing.tight),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = msg,
                                style = MiuixTheme.textStyles.body2,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(text = stringResource(Res.string.browse_acknowledge), onClick = { onAction(BrowseHubAction.DismissMessage) })
                        }
                    }
                }
            }

            if (managementPage != null) {
                managementPageSections(
                    page = managementPage,
                    state = state,
                    catalogSearch = catalogSearch,
                    onOpenPage = onOpenManagementPage,
                    onAction = onAction,
                    onOpenSource = { onOpenSource(it, null) },
                )
                return@LazyColumn
            }

            when (effectiveTab) {
                BrowseHubTab.SOURCES -> installedPluginSections(
                    state = state,
                    queryState = installedSearch,
                    onOpenPage = onOpenManagementPage,
                )

                BrowseHubTab.GLOBAL_SEARCH -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.s)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextField(
                                    value = state.globalQuery,
                                    onValueChange = { onAction(BrowseHubAction.UpdateGlobalQuery(it)) },
                                    label = stringResource(Res.string.browse_hub_query_hint),
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    text = stringResource(Res.string.browse_search),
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
                                    modifier = Modifier.padding(AppSpacing.inset),
                                    verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                                ) {
                                    Text(
                                        text = stringResource(Res.string.browse_hub_deep_link_results),
                                        style = MiuixTheme.textStyles.title4,
                                        color = MiuixTheme.colorScheme.primary,
                                    )
                                    state.deepLinkMatches.forEach { match ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(AppRadius.chip))
                                                .background(MiuixTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                                .padding(horizontal = AppSpacing.m, vertical = AppSpacing.s),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(
                                                        Res.string.browse_hub_source_media_type,
                                                        match.plugin.manifest.name,
                                                        match.target.mediaType.name,
                                                    ),
                                                    style = MiuixTheme.textStyles.body2,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                                Text(
                                                    text = stringResource(Res.string.browse_hub_deep_link_item_id, match.target.mediaId),
                                                    style = MiuixTheme.textStyles.footnote2,
                                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                )
                                            }
                                            TextButton(
                                                text = stringResource(Res.string.browse_hub_open_deep_link),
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
                                    modifier = Modifier.padding(AppSpacing.l),
                                    verticalArrangement = Arrangement.spacedBy(AppSpacing.compact),
                                ) {
                                    Text(text = stringResource(Res.string.browse_hub_global_search), style = MiuixTheme.textStyles.title4)
                                    Text(
                                        text = stringResource(Res.string.browse_hub_global_search_summary),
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
                                    modifier = Modifier.padding(AppSpacing.inset),
                                    verticalArrangement = Arrangement.spacedBy(AppSpacing.tight),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            val pm = group.plugin.manifest
                                            SourceIconBadge(
                                                info = SourceBadgeInfo(pm.id, pm.name, pm.iconUrl, pm.baseUrls),
                                                size = AppSize.actionIcon,
                                            )
                                            Text(
                                                text = pm.name,
                                                style = MiuixTheme.textStyles.title4,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        TextButton(
                                            text = stringResource(Res.string.browse_hub_view_all_results),
                                            onClick = {
                                                onOpenSource(group.plugin.manifest.id, state.globalQuery.trim())
                                            },
                                        )
                                    }

                                    when {
                                        group.isLoading -> {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                InfiniteProgressIndicator()
                                                Text(text = stringResource(Res.string.browse_hub_searching), style = MiuixTheme.textStyles.footnote1)
                                            }
                                        }
                                        group.error != null -> {
                                            Text(
                                                text = stringResource(Res.string.browse_hub_group_error, group.error),
                                                style = MiuixTheme.textStyles.footnote1,
                                                color = Color(0xFFD94A4A),
                                            )
                                        }
                                        group.items.isEmpty() -> {
                                            Text(
                                                text = stringResource(Res.string.browse_hub_no_results),
                                                style = MiuixTheme.textStyles.footnote1,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            )
                                        }
                                        else -> {
                                            val rowState = rememberLazyListState()
                                            LazyRow(
                                                state = rowState,
                                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.tight),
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

                BrowseHubTab.REPOS -> pluginRepositorySections(
                    state = state,
                    onOpenPage = onOpenManagementPage,
                    onAction = onAction,
                    onPickFile = { jsPickerLauncher.launch() },
                )
            }
        }

        InputUrlModal(
            show = isActive && state.showAddRepoDialog,
            title = stringResource(Res.string.browse_hub_subscribe_repository),
            label = stringResource(Res.string.browse_hub_repository_url_hint),
            confirmText = stringResource(Res.string.browse_hub_confirm_subscription),
            onConfirm = { url -> onAction(BrowseHubAction.SubscribeRepo(url)) },
            onDismiss = { onAction(BrowseHubAction.SetAddRepoDialog(false)) },
        )

        InputUrlModal(
            show = isActive && state.showInstallUrlDialog,
            title = stringResource(Res.string.browse_hub_install_from_script_url),
            label = stringResource(Res.string.browse_hub_script_url_hint),
            confirmText = stringResource(Res.string.browse_hub_confirm_download),
            onConfirm = { url -> onAction(BrowseHubAction.InstallFromUrl(url)) },
            onDismiss = { onAction(BrowseHubAction.SetInstallUrlDialog(false)) },
        )

        InputUrlModal(
            show = isActive && state.showPasteScriptDialog,
            title = stringResource(Res.string.browse_hub_install_pasted_script),
            label = "definePlugin({ manifest: ... })",
            confirmText = stringResource(Res.string.browse_hub_verify_install),
            onConfirm = { code -> onAction(BrowseHubAction.InstallFromScript(code, "pasted.js")) },
            onDismiss = { onAction(BrowseHubAction.SetPasteScriptDialog(false)) },
        )

        state.activeSettingsPlugin?.takeIf { isActive }?.let { plugin ->
            PluginSettingsDialog(
                pluginId = plugin.manifest.id,
                pluginName = plugin.manifest.name,
                pluginManager = pluginManager,
                pluginRepository = pluginRepository,
                onDismiss = { onAction(BrowseHubAction.OpenPluginSettings(null)) },
            )
        }

        state.activeAuthPlugin?.takeIf { isActive }?.let { plugin ->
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

@Composable
private fun InputUrlModal(
    show: Boolean,
    title: String,
    label: String,
    confirmText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    AppModalDialog(
        show = show,
        title = title,
        onDismissRequest = onDismiss,
        onDismissFinished = { input = "" },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.m)) {
            TextField(
                value = input,
                onValueChange = { input = it },
                label = label,
                modifier = Modifier.fillMaxWidth(),
            )
            AppDialogActionRow(
                cancelText = stringResource(Res.string.browse_cancel),
                confirmText = confirmText,
                onCancel = onDismiss,
                onConfirm = { onConfirm(input.trim()) },
                confirmEnabled = input.isNotBlank(),
            )
        }
    }
}
