package com.miori.shared.shell

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miori.core.database.repository.HistoryRecord
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.model.MediaItem
import com.miori.core.model.PageRequest
import com.miori.core.model.PluginManifest
import com.miori.plugin.engine.HostAppInfo
import com.miori.plugin.engine.QuickJsPluginSession
import com.miori.shared.di.PlatformDescriptor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination(val title: String) {
    LIBRARY("书架"),
    UPDATES("更新"),
    BROWSE("浏览"),
    HISTORY("历史"),
    SETTINGS("设置"),
}

sealed interface ShellRoute {
    data object MainTabs : ShellRoute
    data class ComicDetail(val mediaId: String) : ShellRoute
    data class ComicReader(val mediaId: String, val chapterId: String) : ShellRoute
}

@Immutable
data class EngineProbeState(
    val running: Boolean = false,
    val manifest: PluginManifest? = null,
    val items: List<MediaItem> = emptyList(),
    val detailSummary: String? = null,
    val error: String? = null,
)

@Immutable
data class AppShellState(
    val selectedDestination: AppDestination = AppDestination.LIBRARY,
    val backStack: List<ShellRoute> = listOf(ShellRoute.MainTabs),
    val platformName: String = "unknown",
    val darkModeOverride: Boolean? = null,
    val probe: EngineProbeState = EngineProbeState(),
    val history: List<HistoryRecord> = emptyList(),
    val globalReaderPrefs: ReaderPreferences = ReaderPreferences(),
) {
    val currentRoute: ShellRoute get() = backStack.lastOrNull() ?: ShellRoute.MainTabs
}

sealed interface AppShellAction {
    data class SelectDestination(val destination: AppDestination) : AppShellAction
    data class OpenComicDetail(val mediaId: String) : AppShellAction
    data class OpenComicReader(val mediaId: String, val chapterId: String) : AppShellAction
    data object NavigateBack : AppShellAction
    data object ToggleThemeMode : AppShellAction
    data object RunEngineProbe : AppShellAction
    data class UpdateGlobalReaderPrefs(val prefs: ReaderPreferences) : AppShellAction
    data class RemoveHistory(val mediaId: String) : AppShellAction
    data object ClearHistory : AppShellAction
}

class AppShellViewModel(
    private val platform: PlatformDescriptor,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    private val shellControl = MutableStateFlow(ShellControlState(platformName = platform.name))

    val state: StateFlow<AppShellState> = combine(
        shellControl,
        libraryRepository.observeHistory(),
        libraryRepository.observeReaderPreferences(null),
    ) { ctrl, history, (globalPrefs, _) ->
        AppShellState(
            selectedDestination = ctrl.selectedDestination,
            backStack = ctrl.backStack,
            platformName = ctrl.platformName,
            darkModeOverride = ctrl.darkModeOverride,
            probe = ctrl.probe,
            history = history,
            globalReaderPrefs = globalPrefs,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppShellState(platformName = platform.name),
    )

    fun onAction(action: AppShellAction) {
        when (action) {
            is AppShellAction.SelectDestination -> {
                shellControl.update {
                    it.copy(
                        selectedDestination = action.destination,
                        backStack = listOf(ShellRoute.MainTabs),
                    )
                }
            }
            is AppShellAction.OpenComicDetail -> {
                shellControl.update {
                    it.copy(backStack = it.backStack + ShellRoute.ComicDetail(action.mediaId))
                }
            }
            is AppShellAction.OpenComicReader -> {
                shellControl.update {
                    it.copy(backStack = it.backStack + ShellRoute.ComicReader(action.mediaId, action.chapterId))
                }
            }
            AppShellAction.NavigateBack -> {
                shellControl.update {
                    if (it.backStack.size > 1) {
                        it.copy(backStack = it.backStack.dropLast(1))
                    } else {
                        it
                    }
                }
            }
            AppShellAction.ToggleThemeMode -> {
                shellControl.update { current ->
                    val next = when (current.darkModeOverride) {
                        null -> true
                        true -> false
                        false -> null
                    }
                    current.copy(darkModeOverride = next)
                }
            }
            AppShellAction.RunEngineProbe -> runEngineProbe()
            is AppShellAction.UpdateGlobalReaderPrefs -> {
                viewModelScope.launch {
                    libraryRepository.saveReaderPreferences(ReaderPreferences.GLOBAL_SCOPE_ID, action.prefs)
                }
            }
            is AppShellAction.RemoveHistory -> {
                viewModelScope.launch { libraryRepository.removeHistory(action.mediaId) }
            }
            AppShellAction.ClearHistory -> {
                viewModelScope.launch { libraryRepository.clearHistory() }
            }
        }
    }

    private fun runEngineProbe() {
        if (shellControl.value.probe.running) return
        viewModelScope.launch {
            shellControl.update {
                it.copy(probe = EngineProbeState(running = true))
            }
            runCatching {
                QuickJsPluginSession.load(
                    scriptCode = EMBEDDED_PROBE_PLUGIN_JS,
                    scriptName = "engine_probe.js",
                    appInfo = HostAppInfo(platform = platform.name),
                ).use { session ->
                    session.init()
                    val popular = session.getPopular(PageRequest(page = 1))
                    val first = popular.items.firstOrNull()
                    val summary = if (first != null) {
                        val detail = session.getDetail(first.id, first.mediaType)
                        val pages = session.getComicPages(first.id, detail.chapters.first().id)
                        "章节数=${detail.chapters.size} | 分组=${detail.chapters.mapNotNull { it.group }.distinct().joinToString("/")} | 页数=${pages.size}"
                    } else {
                        null
                    }
                    EngineProbeState(
                        running = false,
                        manifest = session.manifest,
                        items = popular.items,
                        detailSummary = summary,
                    )
                }
            }.onSuccess { result ->
                shellControl.update { it.copy(probe = result) }
            }.onFailure { err ->
                shellControl.update {
                    it.copy(
                        probe = EngineProbeState(
                            running = false,
                            error = err.message ?: err.toString(),
                        ),
                    )
                }
            }
        }
    }

    private data class ShellControlState(
        val selectedDestination: AppDestination = AppDestination.LIBRARY,
        val backStack: List<ShellRoute> = listOf(ShellRoute.MainTabs),
        val platformName: String = "unknown",
        val darkModeOverride: Boolean? = null,
        val probe: EngineProbeState = EngineProbeState(),
    )
}

private val EMBEDDED_PROBE_PLUGIN_JS = """
definePlugin({
  manifest: {
    id: "org.miori.probe.inline",
    name: "Engine Probe",
    version: "1.0.0",
    apiVersion: 1,
    minAppVersion: "0.1.0",
    lang: "zh-CN",
    mediaTypes: ["comic", "novel"],
    nsfw: false,
    baseUrls: ["https://example.invalid"],
    capabilities: ["popular", "search"]
  },
  async getPopular(ctx) {
    const html = '<ul class="g"><li data-id="p1"><b>引擎探针示例漫画</b></li><li data-id="p2"><b>QuickJS + Ksoup + Crypto 验证通过</b></li></ul>';
    const doc = ctx.html.parse(html, "https://example.invalid");
    const digest = ctx.crypto.md5Hex("engine-probe").slice(0, 8);
    const items = doc.select("ul.g li").map((el) => ({
      id: el.attr("data-id"),
      mediaType: "comic",
      title: el.selectFirst("b").text,
      badge: "MD5:" + digest
    }));
    return { items, hasNext: false };
  },
  async getDetail(ctx, id, mediaType) {
    return {
      id,
      mediaType,
      title: "引擎探针示例漫画",
      tagGroups: { genre: ["科幻"] },
      chapters: [
        { id: "c1", title: "第 1 话", group: "正篇", number: 1 },
        { id: "c2", title: "番外篇", group: "番外", number: 1.5 }
      ]
    };
  },
  async getComicPages(ctx, id, chId) {
    return [{
      index: 0,
      image: {
        url: "https://example.invalid/" + id + "/" + chId + "/1.webp",
        transforms: [{ type: "vertical_tile_reverse", slices: 10, remainderMode: "bottom_to_first" }]
      }
    }];
  }
});
""".trimIndent()
