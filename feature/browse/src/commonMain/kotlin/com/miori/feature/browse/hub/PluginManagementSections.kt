package com.miori.feature.browse.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.database.repository.PluginRepoRecord
import com.miori.core.model.PluginCapability
import com.miori.core.model.RepoPluginEntry
import com.miori.core.ui.components.AppDialogActionRow
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.AppModalDialog
import com.miori.core.ui.components.SourceBadgeInfo
import com.miori.core.ui.components.SourceIconBadge
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.feature.browse.resources.Res
import com.miori.feature.browse.resources.browse_hub_add_repository
import com.miori.feature.browse.resources.browse_cancel
import com.miori.feature.browse.resources.browse_hub_catalog_entry_missing
import com.miori.feature.browse.resources.browse_hub_catalog_missing
import com.miori.feature.browse.resources.browse_hub_catalog_navigate
import com.miori.feature.browse.resources.browse_hub_catalog_plugin_info
import com.miori.feature.browse.resources.browse_hub_catalog_search
import com.miori.feature.browse.resources.browse_hub_catalog_title
import com.miori.feature.browse.resources.browse_hub_catalog_unsynced
import com.miori.feature.browse.resources.browse_hub_delete
import com.miori.feature.browse.resources.browse_hub_hidden_adult_sources
import com.miori.feature.browse.resources.browse_hub_import_group
import com.miori.feature.browse.resources.browse_hub_import_local_script
import com.miori.feature.browse.resources.browse_hub_install
import com.miori.feature.browse.resources.browse_hub_install_demo
import com.miori.feature.browse.resources.browse_hub_install_options_summary
import com.miori.feature.browse.resources.browse_hub_install_url
import com.miori.feature.browse.resources.browse_hub_installed
import com.miori.feature.browse.resources.browse_hub_mature_plugin_metadata
import com.miori.feature.browse.resources.browse_hub_no_installed_plugins
import com.miori.feature.browse.resources.browse_hub_no_matching_plugins
import com.miori.feature.browse.resources.browse_hub_no_repositories
import com.miori.feature.browse.resources.browse_hub_no_repositories_summary
import com.miori.feature.browse.resources.browse_hub_open_source
import com.miori.feature.browse.resources.browse_hub_paste_script
import com.miori.feature.browse.resources.browse_hub_plugin_actions
import com.miori.feature.browse.resources.browse_hub_plugin_metadata
import com.miori.feature.browse.resources.browse_hub_plugin_search
import com.miori.feature.browse.resources.browse_hub_repo_empty
import com.miori.feature.browse.resources.browse_hub_repo_entry_count
import com.miori.feature.browse.resources.browse_hub_repo_subscriptions
import com.miori.feature.browse.resources.browse_hub_repository_remove_summary
import com.miori.feature.browse.resources.browse_hub_repository_remove_title
import com.miori.feature.browse.resources.browse_hub_settings_for_source
import com.miori.feature.browse.resources.browse_hub_sign_in
import com.miori.feature.browse.resources.browse_hub_source_configuration
import com.miori.feature.browse.resources.browse_hub_source_configuration_desc
import com.miori.feature.browse.resources.browse_hub_source_configuration_disabled
import com.miori.feature.browse.resources.browse_hub_source_description
import com.miori.feature.browse.resources.browse_hub_source_disabled
import com.miori.feature.browse.resources.browse_hub_source_enabled
import com.miori.feature.browse.resources.browse_hub_source_general
import com.miori.feature.browse.resources.browse_hub_source_group
import com.miori.feature.browse.resources.browse_hub_source_identifier_label
import com.miori.feature.browse.resources.browse_hub_source_info
import com.miori.feature.browse.resources.browse_hub_source_language_label
import com.miori.feature.browse.resources.browse_hub_source_management
import com.miori.feature.browse.resources.browse_hub_source_missing
import com.miori.feature.browse.resources.browse_hub_source_origin_label
import com.miori.feature.browse.resources.browse_hub_source_review_manage
import com.miori.feature.browse.resources.browse_hub_source_settings
import com.miori.feature.browse.resources.browse_hub_source_toggle
import com.miori.feature.browse.resources.browse_hub_source_uninstall_summary
import com.miori.feature.browse.resources.browse_hub_source_uninstall_title
import com.miori.feature.browse.resources.browse_hub_source_version_label
import com.miori.feature.browse.resources.browse_hub_sync
import com.miori.feature.browse.resources.browse_hub_uninstall
import com.miori.feature.browse.resources.browse_hub_update_all
import com.miori.feature.browse.resources.browse_hub_update_to
import com.miori.feature.browse.resources.browse_hub_updates_available
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SearchClearButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.menu.OverlayIconDropdownMenu
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Serializable
sealed interface PluginManagementPage {
    @Serializable
    data class SourceInfo(val pluginId: String) : PluginManagementPage

    @Serializable
    data class SourceSettings(val pluginId: String) : PluginManagementPage

    @Serializable
    data class RepositoryCatalog(val repoId: String) : PluginManagementPage

    @Serializable
    data class CatalogSource(val repoId: String, val pluginId: String) : PluginManagementPage
}

@Composable
fun pluginManagementTitle(page: PluginManagementPage, state: BrowseHubUiState): String = when (page) {
    is PluginManagementPage.SourceInfo, is PluginManagementPage.CatalogSource ->
        stringResource(Res.string.browse_hub_source_info)
    is PluginManagementPage.SourceSettings -> stringResource(Res.string.browse_hub_source_settings)
    is PluginManagementPage.RepositoryCatalog -> state.repos.find { it.id == page.repoId }?.name
        ?: stringResource(Res.string.browse_hub_catalog_title)
}

private fun matchingWords(query: String) = query.trim().split(Regex("\\s+")).filter(String::isNotEmpty)

private fun List<String>.matches(fields: List<String>) =
    all { word -> fields.any { it.contains(word, ignoreCase = true) } }

internal fun filterInstalledPlugins(plugins: List<InstalledPluginRecord>, query: String): List<InstalledPluginRecord> {
    val words = matchingWords(query)
    return plugins.filter {
        val manifest = it.manifest
        words.matches(listOf(manifest.name, manifest.id, manifest.lang, manifest.version))
    }
}

internal fun filterRepositoryPlugins(entries: List<RepoPluginEntry>, query: String): List<RepoPluginEntry> {
    val words = matchingWords(query)
    return entries.filter { words.matches(listOf(it.name, it.id, it.lang, it.version, it.description.orEmpty())) }
}

internal fun LazyListScope.installedPluginSections(
    state: BrowseHubUiState,
    queryState: TextFieldState,
    onOpenPage: (PluginManagementPage) -> Unit,
) {
    if (state.plugins.isNotEmpty()) {
        item("plugin-search") {
            PluginFilter(queryState, stringResource(Res.string.browse_hub_plugin_search))
        }
    }

    if (state.hiddenNsfwCount > 0) {
        item("plugin-hidden-count") {
            Text(
                text = stringResource(Res.string.browse_hub_hidden_adult_sources, state.hiddenNsfwCount),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = AppSpacing.l, vertical = AppSpacing.s),
            )
        }
    }

    val filtered = filterInstalledPlugins(state.plugins, queryState.text.toString())
    if (filtered.isEmpty()) {
        item("plugin-empty") {
            AppEmptyState(
                title = stringResource(
                    if (state.plugins.isEmpty()) Res.string.browse_hub_no_installed_plugins
                    else Res.string.browse_hub_no_matching_plugins,
                ),
                description = if (state.plugins.isEmpty()) stringResource(Res.string.browse_hub_install_options_summary) else "",
                icon = if (state.plugins.isEmpty()) AppIcons.Plugin else AppIcons.Search,
            )
        }
        return
    }

    groupTitle("installed-heading", Res.string.browse_hub_source_group)
    items(filtered.size, key = { "installed:${filtered[it].manifest.id}" }, contentType = { "installed" }) { index ->
        val plugin = filtered[index]
        val manifest = plugin.manifest
        val subtitle = stringResource(
            if (manifest.nsfw) Res.string.browse_hub_mature_plugin_metadata else Res.string.browse_hub_plugin_metadata,
            manifest.id, manifest.version, manifest.lang,
        )
        GroupedPluginRow(index, filtered.lastIndex) {
            BasicComponent(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(start = AppSpacing.l, end = AppSpacing.xs, top = AppSpacing.s, bottom = AppSpacing.s),
                startAction = { PluginIdentityBadge(plugin) },
                onClick = { onOpenPage(PluginManagementPage.SourceInfo(manifest.id)) },
                onClickLabel = stringResource(Res.string.browse_hub_source_info),
                role = Role.Button,
                endActions = {
                    IconButton(
                        modifier = Modifier.size(AppSize.touchTarget),
                        onClick = { onOpenPage(PluginManagementPage.SourceSettings(manifest.id)) },
                    ) {
                        Icon(
                            imageVector = AppIcons.Settings,
                            contentDescription = stringResource(Res.string.browse_hub_settings_for_source, manifest.name),
                        )
                    }
                },
            ) {
                Text(
                    text = manifest.name,
                    style = MiuixTheme.textStyles.headline2,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

internal fun LazyListScope.pluginRepositorySections(
    state: BrowseHubUiState,
    onOpenPage: (PluginManagementPage) -> Unit,
    onAction: (BrowseHubAction) -> Unit,
    onPickFile: () -> Unit,
) {
    item("repo-title") {
        Row(
            Modifier.fillMaxWidth().padding(bottom = AppSpacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SmallTitle(
                modifier = Modifier.weight(1f),
                text = stringResource(Res.string.browse_hub_repo_subscriptions),
            )
            TextButton(
                text = stringResource(Res.string.browse_hub_add_repository),
                enabled = !state.isBusy,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                onClick = { onAction(BrowseHubAction.SetAddRepoDialog(true)) },
            )
        }
    }
    if (state.repos.isEmpty()) {
        item("repo-empty") {
            AppEmptyState(
                title = stringResource(Res.string.browse_hub_no_repositories),
                description = stringResource(Res.string.browse_hub_no_repositories_summary),
                icon = AppIcons.Plugin,
            )
        }
    }
    items(state.repos.size, key = { "repo:${state.repos[it].id}" }, contentType = { "repo" }) { index ->
        val repo = state.repos[index]
        GroupedPluginRow(index, state.repos.lastIndex) {
            RepositoryRow(
                repo = repo,
                count = state.repoEntries[repo.url]?.size,
                busy = state.isBusy,
                onOpen = { onOpenPage(PluginManagementPage.RepositoryCatalog(repo.id)) },
                onAction = onAction,
            )
        }
    }
    if (state.outdatedPlugins.isNotEmpty()) {
        groupTitle("repo-maintenance-title", Res.string.browse_hub_source_management)
        item("repo-maintenance") {
            Card(Modifier.fillMaxWidth()) {
                BasicComponent(
                    title = stringResource(Res.string.browse_hub_update_all),
                    summary = stringResource(Res.string.browse_hub_updates_available, state.outdatedPlugins.size),
                    onClick = { onAction(BrowseHubAction.UpdateAllOutdatedPlugins) },
                    enabled = !state.isBusy,
                    role = Role.Button,
                    endActions = { ForwardIcon() },
                )
            }
        }
    }

    groupTitle("repo-import-title", Res.string.browse_hub_import_group)
    item("repo-import-options") {
        Card(Modifier.fillMaxWidth()) {
            Column {
                val actions = listOf(
                    stringResource(Res.string.browse_hub_import_local_script) to onPickFile,
                    stringResource(Res.string.browse_hub_install_url) to { onAction(BrowseHubAction.SetInstallUrlDialog(true)) },
                    stringResource(Res.string.browse_hub_paste_script) to { onAction(BrowseHubAction.SetPasteScriptDialog(true)) },
                    stringResource(Res.string.browse_hub_install_demo) to { onAction(BrowseHubAction.InstallDemoPlugin) },
                )
                actions.forEachIndexed { index, (label, action) ->
                    if (index != 0) GroupDivider()
                    BasicComponent(
                        title = label,
                        onClick = action,
                        enabled = !state.isBusy,
                        role = Role.Button,
                        endActions = { ForwardIcon() },
                    )
                }
            }
        }
    }
}

@Composable
private fun RepositoryRow(
    repo: PluginRepoRecord,
    count: Int?,
    busy: Boolean,
    onOpen: () -> Unit,
    onAction: (BrowseHubAction) -> Unit,
) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    val sync = stringResource(Res.string.browse_hub_sync)
    val remove = stringResource(Res.string.browse_hub_delete)
    BasicComponent(
        title = repo.name,
        summary = count?.let { stringResource(Res.string.browse_hub_repo_entry_count, it) }
            ?: stringResource(Res.string.browse_hub_catalog_navigate),
        insideMargin = PaddingValues(start = AppSpacing.l, end = AppSpacing.xs, top = AppSpacing.s, bottom = AppSpacing.s),
        startAction = { Icon(imageVector = AppIcons.Plugin, contentDescription = null, modifier = Modifier.size(AppSize.railIcon)) },
        onClick = onOpen,
        onClickLabel = stringResource(Res.string.browse_hub_catalog_navigate),
        role = Role.Button,
        endActions = {
            ForwardIcon()
            val items = mutableListOf<DropdownItem>()
            if (!busy) items.add(DropdownItem(text = sync, onClick = { onAction(BrowseHubAction.SyncRepo(repo.url)) }))
            items.add(DropdownItem(text = remove, onClick = { confirming = true }))
            PluginActionsMenu(stringResource(Res.string.browse_hub_plugin_actions, repo.name), items)
        },
    )
    if (confirming) {
        ConfirmRemoval(
            title = stringResource(Res.string.browse_hub_repository_remove_title, repo.name),
            summary = stringResource(Res.string.browse_hub_repository_remove_summary),
            confirmLabel = remove,
            onCancel = { confirming = false },
            onConfirm = { confirming = false; onAction(BrowseHubAction.DeleteRepo(repo.id)) },
        )
    }
}

internal fun LazyListScope.managementPageSections(
    page: PluginManagementPage,
    state: BrowseHubUiState,
    catalogSearch: TextFieldState,
    onOpenPage: (PluginManagementPage) -> Unit,
    onAction: (BrowseHubAction) -> Unit,
    onOpenSource: (String) -> Unit,
) {
    when (page) {
        is PluginManagementPage.SourceInfo -> {
            val plugin = state.plugins.firstOrNull { it.manifest.id == page.pluginId }
            if (plugin == null) {
                unavailable(Res.string.browse_hub_source_missing)
            } else {
                item("source-info") {
                    InstalledSourceInfo(
                        plugin = plugin,
                        displayOrigin = state.repos.firstOrNull { it.url == plugin.repoUrl }?.name ?: plugin.repoUrl,
                        update = state.outdatedPlugins[page.pluginId],
                        busy = state.isBusy,
                        onOpenSettings = { onOpenPage(PluginManagementPage.SourceSettings(page.pluginId)) },
                        onBrowse = { onOpenSource(page.pluginId) },
                        onAction = onAction,
                    )
                }
            }
        }
        is PluginManagementPage.SourceSettings -> {
            val plugin = state.plugins.firstOrNull { it.manifest.id == page.pluginId }
            if (plugin == null) {
                unavailable(Res.string.browse_hub_source_missing)
            } else {
                item("source-settings") { PluginSettingsSections(plugin = plugin, busy = state.isBusy, onAction = onAction) }
            }
        }
        is PluginManagementPage.RepositoryCatalog -> {
            val repo = state.repos.firstOrNull { it.id == page.repoId }
            if (repo == null) {
                unavailable(Res.string.browse_hub_catalog_missing)
            } else {
                repositoryCatalog(repo, state, catalogSearch, onOpenPage, onAction)
            }
        }
        is PluginManagementPage.CatalogSource -> {
            val repo = state.repos.firstOrNull { it.id == page.repoId }
            val entry = repo?.let { state.repoEntries[it.url] }?.firstOrNull { it.id == page.pluginId }
            if (repo == null || entry == null) {
                unavailable(Res.string.browse_hub_catalog_entry_missing)
            } else {
                val installed = state.plugins.firstOrNull { it.manifest.id == entry.id }
                item("catalog-source") {
                    CatalogSourceInfo(repo, entry, installed, state.isBusy, onOpenPage, onAction)
                }
            }
        }
    }
}

@Composable
private fun InstalledSourceInfo(
    plugin: InstalledPluginRecord,
    displayOrigin: String?,
    update: RepoPluginEntry?,
    busy: Boolean,
    onOpenSettings: () -> Unit,
    onBrowse: () -> Unit,
    onAction: (BrowseHubAction) -> Unit,
) {
    val manifest = plugin.manifest
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.s)) {
        SourceHeading(
            title = manifest.name,
            status = stringResource(if (plugin.enabled) Res.string.browse_hub_source_enabled else Res.string.browse_hub_source_disabled),
            badge = { PluginIdentityBadge(plugin, prominent = true) },
        )
        SourceMetadata(manifest.id, manifest.version, manifest.lang, displayOrigin)
        SourceDescription(manifest.description)
        SmallTitle(text = stringResource(Res.string.browse_hub_source_management))
        Card(Modifier.fillMaxWidth()) {
            Column {
                if (update != null) {
                    BasicComponent(
                        title = stringResource(Res.string.browse_hub_update_to, update.version),
                        enabled = !busy,
                        onClick = { onAction(BrowseHubAction.InstallFromUrl(update.scriptUrl, plugin.repoUrl)) },
                        role = Role.Button,
                        endActions = { ForwardIcon() },
                    )
                    GroupDivider()
                }
                BasicComponent(
                    title = stringResource(Res.string.browse_hub_open_source),
                    enabled = plugin.enabled,
                    onClick = onBrowse,
                    role = Role.Button,
                    endActions = { ForwardIcon() },
                )
                GroupDivider()
                BasicComponent(
                    title = stringResource(Res.string.browse_hub_source_settings),
                    onClick = onOpenSettings,
                    role = Role.Button,
                    endActions = { ForwardIcon() },
                )
            }
        }
    }
}

@Composable
private fun PluginSettingsSections(
    plugin: InstalledPluginRecord,
    busy: Boolean,
    onAction: (BrowseHubAction) -> Unit,
) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    val manifest = plugin.manifest
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.s)) {
        SourceHeading(title = manifest.name, badge = { PluginIdentityBadge(plugin, prominent = true) })
        SmallTitle(text = stringResource(Res.string.browse_hub_source_general))
        Card(Modifier.fillMaxWidth()) {
            Column {
                SwitchPreference(
                    title = stringResource(Res.string.browse_hub_source_toggle),
                    checked = plugin.enabled,
                    onCheckedChange = { onAction(BrowseHubAction.TogglePluginEnabled(manifest.id, it)) },
                )
                GroupDivider()
                BasicComponent(
                    title = stringResource(Res.string.browse_hub_source_configuration),
                    summary = stringResource(
                        if (plugin.enabled) Res.string.browse_hub_source_configuration_desc
                        else Res.string.browse_hub_source_configuration_disabled,
                    ),
                    enabled = plugin.enabled,
                    onClick = { onAction(BrowseHubAction.OpenPluginSettings(plugin)) },
                    role = Role.Button,
                    endActions = { ForwardIcon() },
                )
                if (PluginCapability.AUTH in manifest.capabilities) {
                    GroupDivider()
                    BasicComponent(
                        title = stringResource(Res.string.browse_hub_sign_in),
                        enabled = plugin.enabled,
                        onClick = { onAction(BrowseHubAction.OpenPluginAuth(plugin)) },
                        role = Role.Button,
                        endActions = { ForwardIcon() },
                    )
                }
            }
        }
        SmallTitle(text = stringResource(Res.string.browse_hub_source_management))
        Card(Modifier.fillMaxWidth()) {
            BasicComponent(
                title = stringResource(Res.string.browse_hub_uninstall),
                enabled = !busy,
                onClick = { confirming = true },
                role = Role.Button,
                endActions = { ForwardIcon() },
            )
        }
    }
    if (confirming) {
        ConfirmRemoval(
            title = stringResource(Res.string.browse_hub_source_uninstall_title, manifest.name),
            summary = stringResource(Res.string.browse_hub_source_uninstall_summary),
            confirmLabel = stringResource(Res.string.browse_hub_uninstall),
            onCancel = { confirming = false },
            onConfirm = { confirming = false; onAction(BrowseHubAction.UninstallPlugin(manifest.id)) },
        )
    }
}

private fun LazyListScope.repositoryCatalog(
    repo: PluginRepoRecord,
    state: BrowseHubUiState,
    search: TextFieldState,
    onOpenPage: (PluginManagementPage) -> Unit,
    onAction: (BrowseHubAction) -> Unit,
) {
    val entries = state.repoEntries[repo.url].orEmpty()
    val installed = state.plugins.associateBy { it.manifest.id }
    item("catalog-header") {
        Row(
            Modifier.fillMaxWidth().padding(bottom = AppSpacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
        ) {
            Column(Modifier.weight(1f).padding(horizontal = AppSpacing.l)) {
                Text(
                    text = stringResource(Res.string.browse_hub_catalog_title),
                    style = MiuixTheme.textStyles.headline2,
                )
                Text(
                    text = repo.url,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(
                text = stringResource(Res.string.browse_hub_sync),
                enabled = !state.isBusy,
                onClick = { onAction(BrowseHubAction.SyncRepo(repo.url)) },
            )
        }
    }
    if (entries.isNotEmpty()) {
        item("catalog-search") { PluginFilter(search, stringResource(Res.string.browse_hub_catalog_search)) }
    }
    val visible = filterRepositoryPlugins(entries, search.text.toString())
    if (visible.isEmpty()) {
        unavailable(
            when {
                repo.url !in state.repoEntries -> Res.string.browse_hub_catalog_unsynced
                entries.isEmpty() -> Res.string.browse_hub_repo_empty
                else -> Res.string.browse_hub_no_matching_plugins
            },
        )
        return
    }
    groupTitle("catalog-heading", Res.string.browse_hub_source_group)
    items(visible.size, key = { "entry:${visible[it].id}:${visible[it].version}:$it" }, contentType = { "catalog-entry" }) { index ->
        val entry = visible[index]
        val existing = installed[entry.id]
        GroupedPluginRow(index, visible.lastIndex) {
            BasicComponent(
                title = entry.name,
                summary = stringResource(
                    if (entry.nsfw) Res.string.browse_hub_mature_plugin_metadata else Res.string.browse_hub_plugin_metadata,
                    entry.id, entry.version, entry.lang,
                ),
                startAction = { CatalogIdentityBadge(entry) },
                onClick = { onOpenPage(PluginManagementPage.CatalogSource(repo.id, entry.id)) },
                onClickLabel = stringResource(Res.string.browse_hub_catalog_plugin_info),
                role = Role.Button,
                endActions = {
                    if (existing == null || existing.manifest.version != entry.version) {
                        CatalogInstallButton(repo, entry, existing, state.isBusy, onAction)
                    } else {
                        Text(
                            text = stringResource(Res.string.browse_hub_installed),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun CatalogSourceInfo(
    repo: PluginRepoRecord,
    entry: RepoPluginEntry,
    existing: InstalledPluginRecord?,
    busy: Boolean,
    onOpenPage: (PluginManagementPage) -> Unit,
    onAction: (BrowseHubAction) -> Unit,
) {
    val installedAtVersion = existing?.manifest?.version == entry.version
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.s)) {
        SourceHeading(
            title = entry.name,
            status = if (installedAtVersion) stringResource(Res.string.browse_hub_installed) else null,
            badge = { CatalogIdentityBadge(entry, prominent = true) },
        )
        SourceMetadata(entry.id, entry.version, entry.lang, repo.name)
        SourceDescription(entry.description)
        if (!installedAtVersion) {
            CatalogInstallButton(repo, entry, existing, busy, onAction, Modifier.fillMaxWidth())
        }
        if (existing != null) {
            Card(Modifier.fillMaxWidth()) {
                BasicComponent(
                    title = stringResource(Res.string.browse_hub_source_review_manage),
                    onClick = { onOpenPage(PluginManagementPage.SourceInfo(entry.id)) },
                    role = Role.Button,
                    endActions = { ForwardIcon() },
                )
            }
        }
    }
}

@Composable
private fun CatalogInstallButton(
    repo: PluginRepoRecord,
    entry: RepoPluginEntry,
    existing: InstalledPluginRecord?,
    busy: Boolean,
    onAction: (BrowseHubAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        text = if (existing == null) stringResource(Res.string.browse_hub_install)
            else stringResource(Res.string.browse_hub_update_to, entry.version),
        enabled = !busy,
        colors = ButtonDefaults.textButtonColorsPrimary(),
        onClick = { onAction(BrowseHubAction.InstallFromUrl(entry.scriptUrl, repo.url)) },
        modifier = modifier,
    )
}

@Composable
private fun SourceHeading(title: String, status: String? = null, badge: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(AppSpacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.m),
    ) {
        badge()
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MiuixTheme.textStyles.title2, maxLines = 3, overflow = TextOverflow.Ellipsis)
            status?.let { Text(it, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary) }
        }
    }
}

@Composable
private fun SourceMetadata(id: String, version: String, language: String, origin: String?) {
    Card(Modifier.fillMaxWidth()) {
        Column {
            val rows = buildList {
                add(stringResource(Res.string.browse_hub_source_version_label) to version)
                add(stringResource(Res.string.browse_hub_source_language_label) to language)
                add(stringResource(Res.string.browse_hub_source_identifier_label) to id)
                if (origin != null) add(stringResource(Res.string.browse_hub_source_origin_label) to origin)
            }
            rows.forEachIndexed { index, (label, summary) ->
                if (index != 0) GroupDivider()
                BasicComponent(title = label, summary = summary)
            }
        }
    }
}

@Composable
private fun SourceDescription(description: String?) {
    if (description.isNullOrBlank()) return
    SmallTitle(text = stringResource(Res.string.browse_hub_source_description))
    Card(Modifier.fillMaxWidth()) {
        Text(
            text = description,
            style = MiuixTheme.textStyles.body2,
            modifier = Modifier.padding(AppSpacing.l),
        )
    }
}

@Composable
private fun PluginFilter(state: TextFieldState, label: String) {
    TextField(
        state = state,
        modifier = Modifier.fillMaxWidth().padding(bottom = AppSpacing.s),
        label = label,
        useLabelAsPlaceholder = true,
        lineLimits = TextFieldLineLimits.SingleLine,
        leadingIcon = { Icon(imageVector = AppIcons.Search, contentDescription = null) },
        trailingIcon = if (state.text.isEmpty()) null else {
            { SearchClearButton(onClick = { state.edit { replace(0, length, "") } }) }
        },
    )
}

@Composable
private fun PluginIdentityBadge(plugin: InstalledPluginRecord, prominent: Boolean = false) {
    val manifest = plugin.manifest
    SourceIconBadge(
        info = SourceBadgeInfo(manifest.id, manifest.name, manifest.iconUrl, manifest.baseUrls),
        size = if (prominent) AppSize.touchTarget else AppSize.railIcon,
    )
}

@Composable
private fun CatalogIdentityBadge(entry: RepoPluginEntry, prominent: Boolean = false) {
    SourceIconBadge(
        info = SourceBadgeInfo(entry.id, entry.name, entry.iconUrl, emptyList()),
        size = if (prominent) AppSize.touchTarget else AppSize.railIcon,
    )
}

private fun LazyListScope.groupTitle(key: String, text: StringResource) {
    item(key) {
        SmallTitle(
            text = stringResource(text),
            modifier = Modifier.padding(top = AppSpacing.s),
        )
    }
}

private fun LazyListScope.unavailable(text: StringResource) {
    item("unavailable") { AppEmptyState(title = stringResource(text), icon = AppIcons.Plugin) }
}

@Composable
private fun GroupedPluginRow(index: Int, lastIndex: Int, content: @Composable () -> Unit) {
    val top = if (index == 0) AppRadius.row else AppRadius.square
    val bottom = if (index == lastIndex) AppRadius.row else AppRadius.square
    Card(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(top, top, bottom, bottom)),
        cornerRadius = AppRadius.square,
    ) {
        content()
        if (index != lastIndex) GroupDivider()
    }
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(modifier = Modifier.padding(horizontal = AppSpacing.l))
}

@Composable
private fun ForwardIcon() {
    Icon(
        imageVector = AppIcons.ChevronForward,
        contentDescription = null,
        modifier = Modifier.size(AppSize.actionIcon),
        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    )
}

@Composable
private fun PluginActionsMenu(label: String, items: List<DropdownItem>) {
    OverlayIconDropdownMenu(entry = DropdownEntry(items = items), collapseOnSelection = true) {
        Icon(imageVector = AppIcons.More, contentDescription = label)
    }
}

@Composable
private fun ConfirmRemoval(
    title: String,
    summary: String,
    confirmLabel: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    AppModalDialog(show = true, title = title, summary = summary, onDismissRequest = onCancel) {
        AppDialogActionRow(
            cancelText = stringResource(Res.string.browse_cancel),
            confirmText = confirmLabel,
            onCancel = onCancel,
            onConfirm = onConfirm,
        )
    }
}
