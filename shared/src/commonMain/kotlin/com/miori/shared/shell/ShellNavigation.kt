package com.miori.shared.shell

import com.miori.core.model.MediaType
import com.miori.feature.browse.hub.PluginManagementPage
import com.miori.shared.settings.SettingsCategory
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavKey
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Serializable
sealed interface ShellRoute {
    @Serializable
    data object MainTabs : ShellRoute

    @Serializable
    data class SourceBrowse(
        val sourceId: String,
        val initialQuery: String? = null,
        val initialFilters: Map<String, JsonElement>? = null,
        val initialChannelKey: String? = null,
    ) : ShellRoute

    @Serializable
    data class GlobalSearch(val initialQuery: String = "") : ShellRoute
    @Serializable
    data object PluginRepos : ShellRoute
    @Serializable
    data class PluginPage(val page: PluginManagementPage) : ShellRoute
    @Serializable
    data object ReadingStats : ShellRoute
    @Serializable
    data object History : ShellRoute
    @Serializable
    data object Updates : ShellRoute
    @Serializable
    data object Downloads : ShellRoute
    @Serializable
    data object Categories : ShellRoute
    @Serializable
    data object Storage : ShellRoute
    @Serializable
    data object Settings : ShellRoute
    @Serializable
    data object AboutLicenses : ShellRoute
    @Serializable
    data class SettingsDetail(val category: SettingsCategory) : ShellRoute

    @Serializable
    data class ComicDetail(
        val mediaId: String? = null,
        val sourceId: String? = null,
        val externalId: String? = null,
        val mediaType: MediaType = MediaType.COMIC,
    ) : ShellRoute

    @Serializable
    data class ComicReader(val mediaId: String, val chapterId: String) : ShellRoute

    @Serializable
    data class NovelReader(val mediaId: String, val chapterId: String) : ShellRoute
}

@OptIn(ExperimentalUuidApi::class)
@Serializable
internal data class ShellEntry(
    val route: ShellRoute,
    val id: String = Uuid.random().toString(),
) : NavKey

internal fun NavBackStack.navigate(action: AppShellAction.Navigation) {
    val current = (lastOrNull() as? ShellEntry)?.route
    val destination = when (action) {
        is AppShellAction.SelectDestination -> {
            if (size > 1) subList(1, size).clear()
            return
        }
        AppShellAction.NavigateBack -> {
            if (size > 1) removeLast()
            return
        }
        is AppShellAction.OpenSourceBrowse -> ShellRoute.SourceBrowse(
            sourceId = action.sourceId,
            initialQuery = action.initialQuery,
            initialFilters = action.initialFilters,
            initialChannelKey = action.initialChannelKey,
        )
        is AppShellAction.ReplaceSourceBrowse -> ShellRoute.SourceBrowse(
            sourceId = action.sourceId,
            initialChannelKey = action.initialChannelKey,
        )
        is AppShellAction.OpenGlobalSearch -> ShellRoute.GlobalSearch(action.initialQuery)
        AppShellAction.OpenPluginRepos -> ShellRoute.PluginRepos
        is AppShellAction.OpenPluginPage -> ShellRoute.PluginPage(action.page)
        AppShellAction.OpenReadingStats -> ShellRoute.ReadingStats
        AppShellAction.OpenHistory -> ShellRoute.History
        AppShellAction.OpenUpdates -> ShellRoute.Updates
        AppShellAction.OpenDownloads -> ShellRoute.Downloads
        AppShellAction.OpenCategories -> ShellRoute.Categories
        AppShellAction.OpenStorage -> ShellRoute.Storage
        AppShellAction.OpenSettings -> ShellRoute.Settings
        AppShellAction.OpenAboutLicenses -> ShellRoute.AboutLicenses
        is AppShellAction.OpenSettingsCategory -> ShellRoute.SettingsDetail(action.category)
        is AppShellAction.OpenComicDetail -> ShellRoute.ComicDetail(mediaId = action.mediaId)
        is AppShellAction.OpenRemoteDetail -> ShellRoute.ComicDetail(
            sourceId = action.sourceId,
            externalId = action.externalId,
            mediaType = action.mediaType,
        )
        is AppShellAction.OpenComicReader -> ShellRoute.ComicReader(action.mediaId, action.chapterId)
        is AppShellAction.OpenNovelReader -> ShellRoute.NovelReader(action.mediaId, action.chapterId)
    }
    if (destination == current) return
    val entry = ShellEntry(destination)
    if (action is AppShellAction.ReplaceSourceBrowse && current is ShellRoute.SourceBrowse) {
        this[lastIndex] = entry
    } else {
        add(entry)
    }
}
