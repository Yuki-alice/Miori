package com.miori.shared.di

import com.miori.core.database.AppDatabase
import com.miori.core.database.DatabaseDriverFactory
import com.miori.core.database.PlatformDatabaseContext
import com.miori.core.database.createAppDatabase
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.MediaType
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.network.PersistentCookieStore
import com.miori.core.network.PlatformNetworkContext
import com.miori.core.network.createCookiePersistence
import com.miori.core.webview.PlatformWebViewContext
import com.miori.core.webview.WebViewBroker
import com.miori.core.webview.createPlatformWebViewBroker
import com.miori.feature.browse.hub.BrowseHubViewModel
import com.miori.feature.browse.source.SourceBrowseViewModel
import com.miori.feature.comic.local.LocalFileAccessor
import com.miori.feature.comic.local.PlatformFileContext
import com.miori.feature.comic.local.ScanLocalLibraryUseCase
import com.miori.feature.comic.local.platformDownloadCacheDir
import com.miori.feature.comic.reader.ChapterPageLoader
import com.miori.feature.comic.reader.ComicReaderViewModel
import com.miori.feature.comic.reader.LocalChapterPageLoader
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.HostAppInfo
import com.miori.plugin.engine.PluginManager
import com.miori.shared.detail.ComicDetailViewModel
import com.miori.shared.download.ChapterDownloadManager
import com.miori.shared.library.LibraryViewModel
import com.miori.shared.reader.CompositeChapterPageLoader
import com.miori.shared.reader.PluginChapterPageLoader
import com.miori.shared.shell.AppShellViewModel
import com.miori.shared.updates.CheckLibraryUpdatesUseCase
import com.miori.shared.updates.UpdatesViewModel
import kotlinx.serialization.json.JsonElement
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

data class PlatformDescriptor(val name: String)

data class SourceBrowseRouteParams(
    val sourceId: String,
    val initialQuery: String? = null,
    val initialFilters: Map<String, JsonElement>? = null,
)

data class ComicDetailRouteParams(
    val mediaId: String? = null,
    val sourceId: String? = null,
    val externalId: String? = null,
    val mediaType: MediaType = MediaType.COMIC,
)

fun sharedAppModule(
    platformName: String,
    databaseContext: PlatformDatabaseContext,
    fileContext: PlatformFileContext,
    networkContext: PlatformNetworkContext,
    webViewContext: PlatformWebViewContext,
): Module = module {
    single { PlatformDescriptor(platformName) }
    single { databaseContext }
    single { fileContext }
    single { networkContext }
    single { webViewContext }

    single { DatabaseDriverFactory(get()) }
    single<AppDatabase> { createAppDatabase(get()) }
    single { LibraryRepository(get()) }
    single { PluginRepository(get()) }
    single { DownloadRepository(get()) }

    single { createCookiePersistence(get()) }
    single { PersistentCookieStore(get()) }
    single { ManagedNetworkClient(cookieStore = get()) }
    single<WebViewBroker> { createPlatformWebViewBroker(get()) }
    single { ExecutePluginWithRecoveryUseCase(get(), get()) }
    single { PluginManager(get(), get(), HostAppInfo(platform = platformName)) }

    single { LocalFileAccessor(get()) }
    single { ScanLocalLibraryUseCase(get(), get()) }
    single { CheckLibraryUpdatesUseCase(get(), get(), get()) }
    single {
        ChapterDownloadManager(
            libraryRepository = get(),
            downloadRepository = get(),
            pluginManager = get(),
            recoveryUseCase = get(),
            networkClient = get(),
            downloadRoot = platformDownloadCacheDir(get()),
        )
    }
    single { LocalChapterPageLoader(get()) }
    single { PluginChapterPageLoader(get(), get()) }
    single<ChapterPageLoader> { CompositeChapterPageLoader(get(), get(), get()) }

    viewModelOf(::AppShellViewModel)
    viewModelOf(::LibraryViewModel)
    viewModelOf(::UpdatesViewModel)
    viewModelOf(::BrowseHubViewModel)
    viewModel { (params: SourceBrowseRouteParams) ->
        SourceBrowseViewModel(
            sourceId = params.sourceId,
            initialQuery = params.initialQuery,
            initialFilters = params.initialFilters,
            pluginManager = get(),
            recoveryUseCase = get(),
        )
    }
    viewModel { (params: ComicDetailRouteParams) ->
        ComicDetailViewModel(
            initialMediaId = params.mediaId,
            initialSourceId = params.sourceId,
            initialExternalId = params.externalId,
            initialMediaType = params.mediaType,
            libraryRepository = get(),
            downloadRepository = get(),
            downloadManager = get(),
            pluginManager = get(),
            recoveryUseCase = get(),
        )
    }
    viewModel { (mediaId: String, chapterId: String) ->
        ComicReaderViewModel(mediaId, chapterId, get(), get())
    }
}
